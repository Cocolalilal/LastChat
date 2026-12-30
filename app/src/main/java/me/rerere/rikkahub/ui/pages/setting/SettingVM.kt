package me.rerere.rikkahub.ui.pages.setting

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.ai.models.ModelCatalogSnapshot
import me.rerere.rikkahub.data.ai.models.ModelCatalogService
import me.rerere.rikkahub.data.ai.models.ModelCatalogStatus
import me.rerere.rikkahub.data.ai.models.ModelMetadataResolver
import me.rerere.rikkahub.data.ai.models.mergeCatalogIntoSettings
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.data.repository.AppStorageRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.utils.IconStorageManager
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.NvidiaModelHealth

class SettingVM internal constructor(
    private val settingsStore: SettingsStore,
    private val appScope: me.rerere.rikkahub.AppScope,
    private val mcpManager: McpManager,
    private val context: Context,
    private val platformHttpClient: PlatformHttpClient,
    private val appStorageRepository: AppStorageRepository,
    private val modelCatalogService: ModelCatalogService,
    private val modelMetadataResolver: ModelMetadataResolver,
    private val memoryRepository: MemoryRepository,
    private val localModelStore: me.rerere.locallm.LocalModelStore,
    private val localModelInstall: me.rerere.locallm.ModelInstall,
    private val liteRtRuntime: me.rerere.locallm.LiteRtRuntime,
    private val liteRtEmbedder: me.rerere.locallm.LiteRtEmbedder,
    private val sherpaModelStore: me.rerere.asr.local.SherpaModelStore,
    private val sherpaModelInstall: me.rerere.asr.local.SherpaModelInstall,
    private val sherpaSttRuntime: me.rerere.asr.local.SherpaSttRuntime,
    private val nvidiaHealth: me.rerere.rikkahub.service.nvidia.NvidiaModelHealthService,
) :
    ViewModel() {
    val settings: StateFlow<Settings> = settingsStore.settingsFlow
    val modelCatalogStatus: StateFlow<ModelCatalogStatus> = modelCatalogService.status
    val modelCatalogSnapshot: StateFlow<ModelCatalogSnapshot?> = modelCatalogService.snapshotFlow

    private val skillEditWriter = SkillEditWriter(context, settingsStore, appScope)

    fun saveSkillEdit(
        skill: me.rerere.rikkahub.data.model.Skill,
        create: Boolean = false,
        synchronizePackage: Boolean = true,
        onSaved: () -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) = skillEditWriter.save(skill, create, synchronizePackage, onSaved, onError)

    internal fun invalidateNvidiaHealthForDeletion(provider: me.rerere.ai.provider.ProviderSetting) {
        nvidiaHealth.connectionEdited(provider, null)
        if (provider.isNvidiaNim()) cancelNvidiaSetup(provider.id)
    }

    fun deleteProvider(provider: me.rerere.ai.provider.ProviderSetting) {
        invalidateNvidiaHealthForDeletion(provider)
        viewModelScope.launch {
            if (provider is me.rerere.ai.provider.ProviderSetting.LiteRtLocal) {
                withContext(Dispatchers.IO) {
                    runCatching { liteRtRuntime.unload() }
                    runCatching { liteRtEmbedder.unload() }
                    runCatching { sherpaSttRuntime.unload() }
                    localModelStore.current().forEach { model ->
                        runCatching { localModelInstall.delete(model) }
                    }
                    localModelStore.clear()
                    sherpaModelStore.current().forEach { model ->
                        runCatching { sherpaModelInstall.delete(model) }
                    }
                    sherpaModelStore.clear()
                }
            }
            val current = settings.value
            me.rerere.ai.provider.NvidiaAttemptHistory.ledger.removeProvider(provider.id)
            updateSettings { current -> current.copy(providers = current.providers.filter { it.id != provider.id }) }
        }
    }

    private val _pendingProviderEdit = kotlinx.coroutines.flow.MutableStateFlow<me.rerere.ai.provider.ProviderSetting?>(null)

    /** The provider being edited on the detail page, ahead of its debounced save. */
    val pendingProviderEdit: StateFlow<me.rerere.ai.provider.ProviderSetting?> = _pendingProviderEdit
    private var providerSaveJob: Job? = null
    private var pendingProviderBase: me.rerere.ai.provider.ProviderSetting? = null

    private val _nvidiaSetup = kotlinx.coroutines.flow.MutableStateFlow<Map<kotlin.uuid.Uuid, NvidiaSetupState>>(emptyMap())
    internal val nvidiaSetup: StateFlow<Map<kotlin.uuid.Uuid, NvidiaSetupState>> = _nvidiaSetup
    private val nvidiaSetupJobs = mutableMapOf<kotlin.uuid.Uuid, Job>()
    private val nvidiaSetupRuns = mutableMapOf<kotlin.uuid.Uuid, Any>()

    private fun cancelNvidiaSetup(id: kotlin.uuid.Uuid) {
        nvidiaSetupRuns.remove(id)
        nvidiaSetupJobs.remove(id)?.cancel()
        if (_nvidiaSetup.value[id]?.phase == NvidiaSetupPhase.LOADING)
            _nvidiaSetup.value = _nvidiaSetup.value + (id to NvidiaSetupState(NvidiaSetupPhase.CHANGED))
    }

    /** Called on Main by the explicit model-list refresh. Flush any already
     * edited draft first; the ordered transform rechecks the latest connection. */
    internal fun applyProviderCatalogRefresh(
        providerId: kotlin.uuid.Uuid,
        revision: NvidiaModelHealth.Revision,
        catalog: List<me.rerere.ai.provider.Model>,
    ): Boolean {
        if (!NvidiaModelHealth.isCurrent(revision)) return false
        enqueueProviderFlush()
        fun current() = settings.value.providers.filterIsInstance<me.rerere.ai.provider.ProviderSetting.OpenAI>()
            .singleOrNull { it.id == providerId }
        if (!NvidiaModelHealth.matches(revision, current())) return false
        settingsStore.enqueueUpdate { latest -> latest.applyNvidiaCatalogRefresh(providerId, revision, catalog) }
        return NvidiaModelHealth.matches(revision, current())
    }

    /** Explicit key-save or Setup button. Persist the key first, then use exactly NVIDIA's
     * read-only model listing. AppScope keeps the setup alive when leaving the settings page. */
    internal fun setupNvidiaProvider(
        providerId: kotlin.uuid.Uuid,
        assistantId: kotlin.uuid.Uuid,
        preservePreviousChoice: Boolean,
        listModels: suspend (me.rerere.ai.provider.ProviderSetting.OpenAI) -> List<me.rerere.ai.provider.Model>,
    ) {
        val run = Any()
        nvidiaSetupRuns[providerId] = run
        nvidiaSetupJobs[providerId]?.cancel()
        val before = settings.value
        val selectedBefore = before.setupSelectedModel(assistantId)
        val flush = enqueueProviderFlush()
        val revision = settings.value.providers.filterIsInstance<me.rerere.ai.provider.ProviderSetting.OpenAI>()
            .firstOrNull { it.id == providerId }?.let(NvidiaModelHealth::capture)
        fun publish(state: NvidiaSetupState) {
            if (nvidiaSetupRuns[providerId] === run)
                _nvidiaSetup.value = _nvidiaSetup.value + (providerId to state)
        }
        publish(NvidiaSetupState(NvidiaSetupPhase.LOADING))
        nvidiaSetupJobs[providerId] = appScope.launch(Dispatchers.Main.immediate) {
            try {
                flush?.await()
                val saved = settings.value
                val provider = saved.providers.filterIsInstance<me.rerere.ai.provider.ProviderSetting.OpenAI>()
                    .firstOrNull { it.id == providerId }
                if (provider == null || (!provider.isNvidiaNim() || !provider.hasSetupKey())) {
                    publish(NvidiaSetupState(NvidiaSetupPhase.NEED_KEY))
                    return@launch
                }
                if (!NvidiaModelHealth.matches(revision, provider)) {
                    publish(NvidiaSetupState(NvidiaSetupPhase.CHANGED))
                    return@launch
                }
                val selected = saved.setupSelectedModel(assistantId)
                val preserve = preservePreviousChoice ||
                    (selected != selectedBefore && (
                        saved.assistants.find { it.id == assistantId }?.chatModelId != null ||
                        saved.providers.any { p -> p.id != providerId && p.enabled &&
                            p.models.any { it.id == selected } }
                        ))
                val fetched = withContext(Dispatchers.IO + checkNotNull(revision)) {
                    fetchNvidiaSetupCatalog(listModels = {
                        if (!NvidiaModelHealth.matches(revision, provider))
                            throw kotlinx.coroutines.CancellationException("NVIDIA connection changed")
                        listModels(provider)
                    })
                }
                if (!NvidiaModelHealth.matches(revision, provider)) {
                    publish(NvidiaSetupState(NvidiaSetupPhase.CHANGED))
                    return@launch
                }
                fetched.failure?.let {
                    publish(NvidiaSetupState(it))
                    return@launch
                }
                // A pending edit in this screen must reach the queue before applying
                // network results so a newer key/choice cannot be overwritten accidentally.
                flushProviderEdit()
                val (latestBeforeApply, after) = settingsStore.enqueueUpdate { latest ->
                    latest.applyNvidiaAutomaticSetup(provider, assistantId, selected, preserve, fetched.models, revision)
                }.await()
                val current = after.providers.filterIsInstance<me.rerere.ai.provider.ProviderSetting.OpenAI>()
                    .firstOrNull { it.id == providerId }
                val beforeApply = latestBeforeApply.providers.filterIsInstance<me.rerere.ai.provider.ProviderSetting.OpenAI>()
                    .firstOrNull { it.id == providerId }
                if (beforeApply == null || !provider.sameNvidiaSetupConnection(beforeApply) ||
                    current == null || !NvidiaModelHealth.matches(revision, current) ||
                    current.nvidiaAutoCandidates != fetched.models ||
                    after.assistants.none { it.id == assistantId }) {
                    publish(NvidiaSetupState(NvidiaSetupPhase.CHANGED))
                } else {
                    val automatic = current.enabled && current.models.any { model ->
                        model.isNvidiaAuto() && model.id == after.setupSelectedModel(assistantId)
                    }
                    publish(NvidiaSetupState(
                        if (automatic) NvidiaSetupPhase.AUTO_SELECTED else NvidiaSetupPhase.MANUAL_PRESERVED,
                        fetched.models.size,
                    ))
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                // Do not leave a canceled connection showing Loading, or let a
                // superseded job overwrite the newer setup's progress.
                publish(NvidiaSetupState(NvidiaSetupPhase.CHANGED))
                throw cancel
            } catch (_: Exception) {
                // Never display a raw network/storage exception (it can contain secrets).
                publish(NvidiaSetupState(NvidiaSetupPhase.SAVE_FAILED))
            }
        }
    }

    /**
     * Typing in provider fields (API key, base URL, headers…) updates local state at once and is
     * saved after a short pause, applied to the latest settings so other changes aren't lost.
     */
    fun editProvider(provider: me.rerere.ai.provider.ProviderSetting) {
        val old = _pendingProviderEdit.value?.takeIf { it.id == provider.id }
            ?: settings.value.providers.firstOrNull { it.id == provider.id }
        nvidiaHealth.connectionEdited(old, provider)
        if ((old?.isNvidiaNim() == true || provider.isNvidiaNim()) &&
            !NvidiaModelHealth.sameConnection(old, provider)) cancelNvidiaSetup(provider.id)
        if (_pendingProviderEdit.value?.id != provider.id) {
            flushProviderEditNow()
            pendingProviderBase = settingsStore.settingsFlow.value.providers.firstOrNull { it.id == provider.id }
        }
        _pendingProviderEdit.value = provider
        providerSaveJob?.cancel()
        // Draft changes and the debounce handoff stay on Main. A background timer could
        // cancel a newer edit's save job while trying to flush the preceding snapshot.
        providerSaveJob = viewModelScope.launch {
            delay(PROVIDER_SAVE_DEBOUNCE_MS)
            enqueueProviderFlush()
        }
    }

    suspend fun flushProviderEdit() {
        enqueueProviderFlush()?.await()
    }

    private fun enqueueProviderFlush(): kotlinx.coroutines.Deferred<Pair<Settings, Settings>>? {
        val pending = _pendingProviderEdit.value ?: return null
        providerSaveJob?.cancel()
        val base = pendingProviderBase ?: pending
        val result = settingsStore.enqueueUpdate { latest ->
            latest.copy(providers = latest.providers.map {
                if (it.id == pending.id) me.rerere.rikkahub.data.datastore.mergeProviderEdit(base, pending, it) else it
            })
        }
        _pendingProviderEdit.compareAndSet(pending, null)
        return result
    }

    /** Saves a pending provider edit now (leaving the screen, app backgrounded). Survives the ViewModel. */
    fun flushProviderEditNow() {
        enqueueProviderFlush()
    }

    /** Drops the pending edit because the caller is saving a newer copy of the same provider. */
    fun supersedeProviderEdit() {
        providerSaveJob?.cancel()
        _pendingProviderEdit.value = null
    }

    override fun onCleared() {
        flushProviderEditNow()
        super.onCleared()
    }

    /**
     * Whole-snapshot save. Only the fields that differ from the snapshot the screen is showing
     * are applied to the latest settings (see [mergeSettingsEdit]), so nothing saved meanwhile
     * is overwritten. Prefer the transform overload.
     */
    fun updateSettings(
        newSettings: Settings,
        afterPersist: (() -> Unit)? = null,
        base: Settings = settings.value,
    ) = updateSettings(afterPersist) { latest -> me.rerere.rikkahub.data.datastore.mergeSettingsEdit(base, newSettings, latest) }

    /**
     * Applies [transform] to the latest stored settings through the store's ordered queue, so
     * quick successive changes from any screen all land and a change made while leaving the
     * screen still persists.
     */
    fun updateSettings(
        afterPersist: (() -> Unit)? = null,
        onError: ((Throwable) -> Unit)? = null,
        transform: (Settings) -> Settings,
    ) {
        val result = settingsStore.enqueueUpdate(transform)
        appScope.launch(Dispatchers.Main.immediate) {
            val (oldSettings, newSettings) = try {
                result.await()
            } catch (error: Throwable) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                onError?.invoke(error)
                return@launch
            }
            afterPersist?.invoke()
            val oldProviderIds = oldSettings.providers.map { it.id }.toSet()
            val newProviderIds = newSettings.providers.map { it.id }.toSet()
            if (oldProviderIds != newProviderIds) {
                launch(Dispatchers.IO) { cleanupUnusedIcons(newSettings) }
            }
        }
    }

    /**
     * Clean up icons that are no longer used by any model/provider.
     */
    private fun cleanupUnusedIcons(settings: Settings) {
        val iconManager = IconStorageManager.getInstance(context, platformHttpClient)
        
        // Collect all icon keys that are still in use
        val usedKeys = mutableSetOf<String>()
        
        for (provider in settings.providers) {
            // Add provider icon key (for both light and dark mode)
            val providerSlug = provider.name.lowercase().replace(" ", "-").replace("_", "-")
            usedKeys.add(IconStorageManager.generateIconKey(providerSlug, null, true))
            usedKeys.add(IconStorageManager.generateIconKey(providerSlug, null, false))
            
            // Add model icon keys
            for (model in provider.models) {
                val modelName = model.displayName.ifBlank { model.modelId }
                usedKeys.add(IconStorageManager.generateIconKey(model.providerSlug, modelName, true))
                usedKeys.add(IconStorageManager.generateIconKey(model.providerSlug, modelName, false))
                
                // Also add URL-based keys if model has iconUrl
                if (!model.iconUrl.isNullOrBlank()) {
                    usedKeys.add("url_${model.iconUrl.hashCode()}_dark")
                    usedKeys.add("url_${model.iconUrl.hashCode()}_light")
                }
            }
        }
        
        iconManager.cleanupUnusedIcons(usedKeys)
    }

    private val pendingFileCleanupJobs = java.util.concurrent.ConcurrentHashMap<String, Job>()

    fun cleanupFilesIfUnreferenced(
        fileRefs: Collection<String>,
        delayMs: Long = 0L,
        cleanupKey: String? = null,
    ) {
        if (cleanupKey != null) {
            cancelUnreferencedFileCleanup(cleanupKey)
        }
        if (fileRefs.isEmpty()) {
            return
        }
        val job = viewModelScope.launch(Dispatchers.IO) {
            try {
                if (delayMs > 0L) {
                    delay(delayMs)
                }
                appStorageRepository.deleteFilesIfUnreferenced(fileRefs)
            } finally {
                if (cleanupKey != null) {
                    pendingFileCleanupJobs.remove(cleanupKey, coroutineContext[Job])
                }
            }
        }
        if (cleanupKey != null) {
            pendingFileCleanupJobs[cleanupKey] = job
        }
    }

    fun cancelUnreferencedFileCleanup(cleanupKey: String) {
        pendingFileCleanupJobs.remove(cleanupKey)?.cancel()
    }

    fun refreshModelCatalog(
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                val status = modelCatalogService.refreshCatalog()
                modelCatalogService.snapshotOrNull()?.let { snapshot ->
                    settingsStore.update { latest ->
                        mergeCatalogIntoSettings(
                            settings = latest,
                            snapshot = snapshot,
                            resolver = modelMetadataResolver,
                        )
                    }
                }
                status
            }.onSuccess {
                onSuccess()
            }.onFailure {
                onError(it)
            }
        }
    }

    fun regenerateMemoryEmbeddings(
        onComplete: (success: Int, failure: Int) -> Unit = { _, _ -> },
        onError: (Throwable) -> Unit = {},
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                var success = 0
                var failure = 0
                settings.value.assistants.forEach { assistant ->
                    val (assistantSuccess, assistantFailure) = memoryRepository.regenerateEmbeddings(
                        assistantId = assistant.id.toString(),
                        onProgress = { _, _ -> },
                    )
                    success += assistantSuccess
                    failure += assistantFailure
                }
                success to failure
            }.onSuccess { (success, failure) ->
                withContext(Dispatchers.Main) {
                    onComplete(success, failure)
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) {
                    onError(error)
                }
            }
        }
    }
}

private const val PROVIDER_SAVE_DEBOUNCE_MS = 400L
