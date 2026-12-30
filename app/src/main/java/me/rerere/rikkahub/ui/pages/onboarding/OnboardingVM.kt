package me.rerere.rikkahub.ui.pages.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import me.rerere.ai.provider.ApiKeyEntry
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.rikkahub.data.datastore.DEFAULT_PROVIDERS
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.data.ai.models.ModelCatalogSnapshot
import me.rerere.rikkahub.data.ai.models.ModelMetadataResolver
import me.rerere.rikkahub.data.ai.models.ModelCatalogService
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.ui.pages.setting.components.ProviderPreset
import me.rerere.rikkahub.ui.pages.setting.components.toProviderPresets
import me.rerere.rikkahub.ui.pages.setting.components.toProviderSetting
import me.rerere.rikkahub.ui.pages.setting.components.withSpecialProviderPresets
import me.rerere.search.SearchServiceOptions
import kotlin.uuid.Uuid

class OnboardingVM(
    private val settingsStore: SettingsStore,
    private val providerManager: ProviderManager,
    private val modelCatalogService: ModelCatalogService,
    private val modelMetadataResolver: ModelMetadataResolver,
) : ViewModel() {
    internal var accountSetupDraft: ProviderSetting.OpenAI? = null
    internal var resumeAccountSetup: Boolean = false

    val settings: StateFlow<Settings> = settingsStore.settingsFlow

    val modelCatalogSnapshot: StateFlow<ModelCatalogSnapshot?> = modelCatalogService.snapshotFlow

    fun providerPresets(snapshot: ModelCatalogSnapshot?): List<ProviderPreset> {
        return (snapshot?.toProviderPresets() ?: emptyList())
            .withSpecialProviderPresets()
            .filterNot { it.type == ProviderSetting.ComfyUI::class }
            .prioritizeSetupProviders()
    }

    fun skipSetup(onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                settingsStore.update { it.copy(setupCompleted = true) }
            }
            onDone()
        }
    }

    /** Local persistence only. NVIDIA validates and discovers available models at actual use. */
    fun saveNvidiaKeyDirect(input: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val key = input.trim()
                .replaceFirst(Regex("^(?:Authorization:[ \t]*)?Bearer[ \t]+", RegexOption.IGNORE_CASE), "")
            if (key.equals("Bearer", ignoreCase = true) || !Regex("[A-Za-z0-9._~+/=-]+").matches(key)) {
                onDone(false)
                return@launch
            }
            try {
                settingsStore.update { current ->
                    current.withOnboardingNvidiaKey(key)
                }
                onDone(true)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                onDone(false)
            }
        }
    }

    fun saveManualProvider(
        provider: ProviderSetting,
        selectedModels: List<Model>,
        roleModels: SetupRoleModels,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val configuredProvider = provider.copyProvider(
                    enabled = true,
                    models = selectedModels,
                )
                settingsStore.update { current -> current.copy(
                    setupCompleted = true,
                    providers = listOf(configuredProvider),
                    chatModelId = roleModels.chat ?: current.chatModelId,
                    titleModelId = roleModels.title ?: current.titleModelId,
                    summarizerModelId = roleModels.summarizer,
                    ocrModelId = roleModels.ocr ?: current.ocrModelId,
                ) }
            }
            onDone()
        }
    }

    fun fetchModels(provider: ProviderSetting, onResult: (List<Model>) -> Unit) {
        viewModelScope.launch {
            val models = withContext(Dispatchers.IO) {
                fetchProviderModels(provider)
            }
            onResult(models)
        }
    }

    fun providerWithKey(provider: ProviderSetting, apiKey: String): ProviderSetting {
        return when (provider) {
            is ProviderSetting.OpenAI -> provider.copy(apiKey = apiKey)
            is ProviderSetting.Google -> provider.copy(apiKey = apiKey)
            is ProviderSetting.Claude -> provider.copy(apiKey = apiKey)
            is ProviderSetting.ComfyUI -> provider
            is ProviderSetting.LiteRtLocal -> provider
        }
    }

    fun presetToProvider(preset: ProviderPreset): ProviderSetting {
        return preset.toProviderSetting()
    }

    private suspend fun fetchProviderModels(provider: ProviderSetting): List<Model> {
        return runCatching {
            providerManager.getProviderByType(provider)
                .listModels(provider)
                .map { model ->
                    modelMetadataResolver.applyToModel(model, providerHint = provider)
                }
                .sortedBy { model -> model.displayName.ifBlank { model.modelId } }
        }.getOrElse {
            emptyList()
        }
    }


}

/** Account providers and OpenCode are available before the bundled catalog finishes loading. */
internal fun List<ProviderPreset>.prioritizeSetupProviders(): List<ProviderPreset> {
    fun priority(preset: ProviderPreset): Int = when {
        me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint.from(preset.baseUrl)?.go == true -> 0
        preset.subscriptionAccount == me.rerere.ai.provider.SubscriptionAccountType.CHATGPT -> 1
        preset.subscriptionAccount == me.rerere.ai.provider.SubscriptionAccountType.GROK -> 2
        else -> 3
    }
    return sortedBy(::priority).map { preset ->
        val rank = priority(preset)
        if (rank < 3) preset.copy(setupRecommended = true, setupOrder = rank - 100) else preset
    }
}

data class SetupRoleModels(
    val chat: Uuid? = null,
    val title: Uuid? = null,
    val summarizer: Uuid? = null,
    val ocr: Uuid? = null,
)

/** Preserve all existing settings and model IDs; add only the explicitly supplied key.
 * The seed and the saved NVIDIA provider share a stable ID whenever available. */
internal fun Settings.withOnboardingNvidiaKey(key: String): Settings {
    val seed = DEFAULT_PROVIDERS.filterIsInstance<ProviderSetting.OpenAI>().first { it.isNvidiaNim() }
    val provider = providers.filterIsInstance<ProviderSetting.OpenAI>()
        .firstOrNull { it.id == seed.id && it.isNvidiaNim() }
        ?: providers.filterIsInstance<ProviderSetting.OpenAI>().firstOrNull { it.isNvidiaNim() }
        ?: seed
    val automatic = provider.models.firstOrNull { it.isNvidiaAuto() } ?: nvidiaAutoModel()
    val keyEntry = ApiKeyEntry(name = "NVIDIA NIM", key = key, exportable = false)
    val updated = provider.copy(
        enabled = true,
        models = if (provider.models.any { it.isNvidiaAuto() }) provider.models else provider.models + automatic,
        // Direct Save is an explicit replacement, not a request to rotate accounts.
        // Retain previous encrypted entries and IDs, but keep only the new key enabled;
        // a sticky active-key selection must not continue using the old account.
        // The provider copy also drops the transient hydrated pool; SettingsStore
        // rehydrates enabled entries only after securely persisting the new key.
        apiKeyPool = listOf(keyEntry) + provider.apiKeyPool.map { it.copy(enabled = false) },
    )
    return copy(
        setupCompleted = true,
        providers = if (providers.any { it.id == provider.id }) {
            providers.map { if (it.id == provider.id) updated else it }
        } else providers + updated,
        chatModelId = automatic.id,
        titleModelId = automatic.id,
        assistants = assistants.map { if (it.id == assistantId) it.copy(chatModelId = automatic.id) else it },
    )
}
