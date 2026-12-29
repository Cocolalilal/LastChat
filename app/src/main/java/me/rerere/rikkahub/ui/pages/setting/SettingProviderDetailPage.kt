package me.rerere.rikkahub.ui.pages.setting

import me.rerere.rikkahub.utils.plus
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import me.rerere.rikkahub.ui.hooks.rememberSwipeNeighborState
import me.rerere.rikkahub.ui.hooks.rememberReorderableItems
import me.rerere.rikkahub.ui.hooks.reorderedByKeys

import me.rerere.rikkahub.ui.theme.LocalDarkMode

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import me.rerere.rikkahub.ui.components.ui.HapticSwitch
import me.rerere.rikkahub.ui.components.ui.DebouncedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.util.fastFilter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.NvidiaKeyInputException
import me.rerere.ai.provider.buildEffectiveApiKeyPool
import me.rerere.ai.provider.legacyApiKey
import me.rerere.ai.provider.NvidiaModelHealth
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.util.KeyRequestException
import me.rerere.ai.provider.hasNvidiaContent
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.supportsNvidiaOmniAudio
import me.rerere.ai.provider.supportsNvidiaVideo
import me.rerere.rikkahub.service.nvidia.ProbeRow
import me.rerere.rikkahub.service.nvidia.ProbeStatus
import me.rerere.ai.provider.isNvidiaTextCandidate
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.ImageGenerationMethod
import me.rerere.ai.provider.Provider
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.ContextLimitSource
import me.rerere.ai.provider.providers.isLikelyOllama
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.registry.ModelIdNormalizer
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.models.ModelMetadataResolver
import me.rerere.rikkahub.ui.components.ai.ModelAbilityTag
import me.rerere.rikkahub.ui.components.ai.ModelModalityTag
import me.rerere.rikkahub.ui.components.ai.ModelPrivacyTag
import me.rerere.rikkahub.ui.components.ai.ModelSelector
import me.rerere.rikkahub.ui.components.ai.ModelTypeTag
import me.rerere.rikkahub.ui.components.ai.ProviderBalanceText
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.EmptyStateCard
import me.rerere.rikkahub.ui.components.ui.ProviderIcon
import me.rerere.rikkahub.ui.components.ui.ModelIcon
import me.rerere.rikkahub.ui.components.ui.ShareSheet
import me.rerere.rikkahub.ui.components.ui.SiliconFlowPowerByIcon
import me.rerere.rikkahub.ui.components.ui.Tag
import me.rerere.rikkahub.ui.components.ui.TagType
import me.rerere.rikkahub.ui.components.ui.ToastType
import me.rerere.rikkahub.ui.components.ui.TagsInput
import me.rerere.rikkahub.ui.components.ui.ItemPosition
import me.rerere.rikkahub.ui.components.ui.PhysicsSwipeToDelete
import me.rerere.rikkahub.ui.components.ui.LastChatDestructiveConfirmDialog
import me.rerere.rikkahub.ui.components.ui.rememberShareSheetState
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.components.ui.lobeHubIconUri
import me.rerere.rikkahub.ui.pages.assistant.detail.CustomBodies
import me.rerere.rikkahub.ui.pages.assistant.detail.CustomHeaders
import me.rerere.rikkahub.ui.pages.setting.components.CustomIconSelector
import me.rerere.rikkahub.ui.pages.setting.components.ModelReasoningConfigEditor
import me.rerere.rikkahub.ui.pages.setting.components.ProviderUsageCard
import me.rerere.rikkahub.ui.pages.setting.components.SubscriptionAccountCard
import me.rerere.rikkahub.ui.pages.setting.components.ProviderConfigure
import me.rerere.rikkahub.ui.pages.setting.components.SettingProviderBalanceOption
import me.rerere.rikkahub.utils.UiState
import me.rerere.rikkahub.utils.ImageUtils
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import me.rerere.rikkahub.ui.hooks.AppReorderableItem
import me.rerere.rikkahub.ui.hooks.rememberAppReorderableLazyListState
import kotlin.uuid.Uuid
import me.rerere.rikkahub.data.model.Tag as DataTag
import me.rerere.rikkahub.ui.components.ui.FormItem
import me.rerere.rikkahub.ui.pages.backup.ExportKeySelectionDialog

internal fun resolveProviderModel(
    resolver: ModelMetadataResolver,
    provider: ProviderSetting,
    model: Model,
): Model {
    return resolver.applyToModel(
        model = model,
        providerHint = provider,
    )
}

internal fun resolveProviderModels(
    resolver: ModelMetadataResolver,
    provider: ProviderSetting,
    models: List<Model>,
): List<Model> {
    return resolver.applyToModels(
        models = models,
        providerHint = provider,
    )
}

internal fun modelsReferToSameApiModel(savedModel: Model, apiModel: Model): Boolean {
    val savedKeys = savedModel.matchKeys()
    val apiKeys = apiModel.matchKeys()
    if (savedKeys.isEmpty() || apiKeys.isEmpty() || savedKeys.intersect(apiKeys).isEmpty()) {
        return false
    }

    if (savedModel.qualifiers() != apiModel.qualifiers()) {
        return false
    }

    if (savedModel.privacyTier != null && apiModel.privacyTier != null && savedModel.privacyTier != apiModel.privacyTier) {
        return false
    }

    val savedSlug = savedModel.providerSlug?.normalizeModelMatchToken()
    val apiSlug = apiModel.providerSlug?.normalizeModelMatchToken()
    return savedSlug == null || apiSlug == null || savedSlug == apiSlug
}

private fun Model.qualifiers(): Set<String> {
    return buildSet {
        addAll(ModelIdNormalizer.extractModelTagTokens(modelId))
        modelId.lowercase().split(Regex("[\\-_:\\/\\s()]+")).forEach { token ->
            if (token in ModelIdNormalizer.removableSuffixes) {
                add(token)
            }
        }
        canonicalModelId?.lowercase()?.split(Regex("[\\-_:\\/\\s()]+"))?.forEach { token ->
            if (token in ModelIdNormalizer.removableSuffixes) {
                add(token)
            }
        }
    }
}

private fun Model.matchKeys(): Set<String> {
    return buildSet {
        modelId.takeIf { it.isNotBlank() }?.let {
            add(it.lowercase())
            add(ModelIdNormalizer.preprocess(it))
            add(ModelIdNormalizer.canonicalize(it))
        }
        canonicalModelId?.takeIf { it.isNotBlank() }?.let {
            add(it.lowercase())
            add(ModelIdNormalizer.canonicalize(modelId, it))
            add(ModelIdNormalizer.preprocess(it))
        }
    }.filterTo(linkedSetOf()) { it.isNotBlank() }
}

private fun String.normalizeModelMatchToken(): String {
    return lowercase()
        .replace('_', '-')
        .replace('.', '-')
}

private fun ProviderSetting.apiModelCacheKey(): String {
    return when (this) {
        is ProviderSetting.OpenAI -> listOf(
            "openai",
            id.toString(),
            baseUrl,
            chatCompletionsPath,
            useResponseApi.toString(),
            subscriptionAccountVersion.toString(),
            apiKey.hashCode().toString(),
            apiKeyPool.map { it.id to it.enabled }.hashCode().toString(),
        )

        is ProviderSetting.Google -> listOf(
            "google",
            id.toString(),
            baseUrl,
            vertexAI.toString(),
            location,
            projectId,
            apiKey.hashCode().toString(),
            apiKeyPool.map { it.id to it.enabled }.hashCode().toString(),
        )

        is ProviderSetting.Claude -> listOf(
            "claude",
            id.toString(),
            baseUrl,
            apiKey.hashCode().toString(),
            apiKeyPool.map { it.id to it.enabled }.hashCode().toString(),
        )

        is ProviderSetting.ComfyUI -> listOf(
            "comfyui",
            id.toString(),
            baseUrl,
            workflowJson.hashCode().toString(),
        )

        is ProviderSetting.LiteRtLocal -> listOf(
            "litert_local",
            id.toString(),
            models.size.toString(),
        )
    }.joinToString("|")
}

private fun ProviderSetting.canFetchApiModels(): Boolean {
    return when (this) {
        is ProviderSetting.OpenAI -> subscriptionAccount != null || apiKeyPool.any { it.enabled } || apiKey.isNotBlank() || isLikelyOllama()
        is ProviderSetting.Google -> if (vertexAI) {
            serviceAccountEmail.isNotBlank() && privateKey.isNotBlank() && projectId.isNotBlank()
        } else {
            apiKeyPool.any { it.enabled } || apiKey.isNotBlank()
        }
        is ProviderSetting.Claude -> apiKeyPool.any { it.enabled } || apiKey.isNotBlank()
        is ProviderSetting.ComfyUI -> workflowJson.isNotBlank()
        is ProviderSetting.LiteRtLocal -> false // on-device: no remote model list
    }
}

internal fun syncFreshModelMetadata(
    freshModels: List<Model>,
    currentProvider: ProviderSetting,
): ProviderSetting {
    val updatedModels = currentProvider.models.map { savedModel ->
        val freshModel = freshModels.firstOrNull { apiModel ->
            modelsReferToSameApiModel(savedModel, apiModel)
        }
        if (freshModel != null) {
            val preserveManualContext = savedModel.contextLimitSource == ContextLimitSource.MANUAL ||
                (savedModel.contextLimitSource == null && savedModel.contextWindowTokens != null)
            savedModel.copy(
                canonicalModelId = freshModel.canonicalModelId ?: savedModel.canonicalModelId,
                iconUrl = freshModel.iconUrl,
                providerSlug = freshModel.providerSlug,
                contextWindowTokens = if (preserveManualContext) {
                    savedModel.contextWindowTokens
                } else {
                    freshModel.contextWindowTokens ?: savedModel.contextWindowTokens
                },
                maxInputTokens = if (preserveManualContext) {
                    savedModel.maxInputTokens
                } else {
                    freshModel.maxInputTokens ?: savedModel.maxInputTokens
                },
                maxOutputTokens = if (preserveManualContext) {
                    savedModel.maxOutputTokens
                } else {
                    freshModel.maxOutputTokens ?: savedModel.maxOutputTokens
                },
                contextLimitSource = if (preserveManualContext) {
                    ContextLimitSource.MANUAL
                } else {
                    freshModel.contextLimitSource ?: savedModel.contextLimitSource
                },
                privacyTier = freshModel.privacyTier ?: savedModel.privacyTier,
            )
        } else {
            savedModel
        }
    }
    return currentProvider.copyProvider(models = updatedModels)
}

private data class ApiModelSource(
    val cacheKey: String,
    val canFetchModels: Boolean,
)

@Composable
private fun rememberApiModelSource(provider: ProviderSetting): ApiModelSource {
    return ApiModelSource(
        cacheKey = provider.apiModelCacheKey(),
        canFetchModels = provider.canFetchApiModels(),
    )
}

private fun iconFileExtension(context: android.content.Context, uri: android.net.Uri): String {
    val mimeType = context.contentResolver.getType(uri)?.lowercase()
    return when {
        mimeType == "image/svg+xml" -> "svg"
        mimeType == "image/png" -> "png"
        mimeType == "image/jpeg" -> "jpg"
        mimeType == "image/webp" -> "webp"
        !mimeType.isNullOrBlank() -> android.webkit.MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mimeType)
            ?.takeIf { it.isNotBlank() }
            ?: "png"
        else -> uri.lastPathSegment
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.takeIf { it.length in 2..5 }
            ?: "png"
    }
}

private object ApiModelListCache {
    private val lock = Any()
    private val modelsByProvider = mutableMapOf<Any, List<Model>>()

    private fun pruneNvidia() {
        modelsByProvider.keys.removeAll { key ->
            key is NvidiaModelHealth.Revision && !NvidiaModelHealth.isCurrent(key)
        }
    }

    fun get(key: Any?): List<Model>? = synchronized(lock) {
        pruneNvidia()
        key?.let { modelsByProvider[it] }
    }

    fun put(key: Any?, models: List<Model>) = synchronized(lock) {
        pruneNvidia()
        if (key != null && (key !is NvidiaModelHealth.Revision || NvidiaModelHealth.isCurrent(key)))
            modelsByProvider[key] = models
    }
}

@Composable
fun SettingProviderDetailPage(id: Uuid, recoveryAssistantId: Uuid? = null, vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val pendingEdit by vm.pendingProviderEdit.collectAsStateWithLifecycle()
    val storedProvider = settings.providers.find { it.id == id } ?: return
    // Show the unsaved edit while its debounced save is pending, so both tabs build on it.
    val provider = pendingEdit?.takeIf { it.id == id } ?: storedProvider
    val providerLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(id, providerLifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE ||
                event == androidx.lifecycle.Lifecycle.Event.ON_STOP) vm.flushProviderEditNow()
        }
        providerLifecycle.lifecycle.addObserver(observer)
        onDispose {
            providerLifecycle.lifecycle.removeObserver(observer)
            vm.flushProviderEditNow()
        }
    }
    val pager = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val context = LocalContext.current
    var savingResetJob by remember { mutableStateOf<Job?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val requestedAssistant = recoveryAssistantId?.let { target -> settings.assistants.find { it.id == target } }
    val activeAssistant = requestedAssistant ?: settings.getCurrentAssistant()
    // A removed origin must not silently redirect recovery to an unrelated global assistant.
    val targetAssistantId = recoveryAssistantId ?: activeAssistant.id
    val activeModelId = activeAssistant.chatModelId ?: settings.chatModelId
    val autoIsActive = provider.enabled && provider.models.any { it.isNvidiaAuto() && it.id == activeModelId }
    val providerManager = koinInject<ProviderManager>()
    val setupStates by vm.nvidiaSetup.collectAsStateWithLifecycle()
    val startNvidiaSetup = { preserve: Boolean ->
        vm.setupNvidiaProvider(id, targetAssistantId, preserve) { savedProvider ->
            providerManager.getProviderByType(savedProvider).listModels(savedProvider)
        }
    }
    val onEdit = { newProvider: ProviderSetting ->
        isSaving = true
        savingResetJob?.cancel()
        val savedKey = newProvider.hasNewNvidiaSecretComparedWith(provider)
        val preserve = settings.preserveChatDuringNvidiaSetup(targetAssistantId, id)
        vm.editProvider(newProvider)
        if (savedKey) startNvidiaSetup(preserve)
        savingResetJob = scope.launch {
            delay(600)
            isSaving = false
        }
    }
    val useAutomatic = {
        // Save a just-pasted key before selecting Auto. No test, old message resend or other
        // assistant change is triggered by this button.
        vm.flushProviderEditNow()
        vm.updateSettings(afterPersist = {
            toaster.show(context.getString(R.string.nim_auto_chosen), type = ToastType.Success)
        }, onError = {
            toaster.show(context.getString(R.string.nim_auto_not_saved), type = ToastType.Error)
        }) { latest -> latest.activateNvidiaAuto(id, targetAssistantId) }
    }
    val onDelete = {
        vm.flushProviderEditNow()
        val deletedId = provider.id
        vm.invalidateNvidiaHealthForDeletion(provider)
        me.rerere.ai.provider.NvidiaAttemptHistory.ledger.removeProvider(deletedId)
        vm.updateSettings { latest -> latest.copy(providers = latest.providers.filterNot { it.id == deletedId }) }
        navController.popBackStack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    BackButton()
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProviderIcon(provider = provider, modifier = Modifier.size(22.dp))
                        Text(text = provider.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    val shareSheetState = rememberShareSheetState()
                    ShareSheet(shareSheetState)

                    val secretKeyManager = koinInject<me.rerere.rikkahub.data.datastore.SecretKeyManager>()
                    var showExportKeyDialog by remember { mutableStateOf(false) }

                    if (showExportKeyDialog) {
                        ExportKeySelectionDialog(
                            providers = listOf(provider),
                            title = stringResource(R.string.backup_export_select_keys_title),
                            description = stringResource(R.string.backup_export_select_keys_desc),
                            onDismiss = { showExportKeyDialog = false },
                            onConfirm = { selectedKeyIds ->
                                showExportKeyDialog = false
                                val exportedPool = provider.apiKeyPool.map { entry ->
                                    val secret = if (entry.id in selectedKeyIds) {
                                        secretKeyManager.getPoolApiKey(provider.id, entry.id, entry.key)
                                    } else ""
                                    entry.copy(key = secret)
                                }
                                val exportedProvider = when (provider) {
                                    is ProviderSetting.OpenAI -> provider.copy(apiKeyPool = exportedPool)
                                    is ProviderSetting.Google -> provider.copy(apiKeyPool = exportedPool)
                                    is ProviderSetting.Claude -> provider.copy(apiKeyPool = exportedPool)
                                    else -> provider
                                }
                                shareSheetState.show(exportedProvider)
                            }
                        )
                    }

                    ConnectionTesterButton(provider, activeModelId, autoIsActive, useAutomatic)

                    IconButton(
                        onClick = {
                            if (provider.apiKeyPool.isNotEmpty()) {
                                showExportKeyDialog = true
                            } else {
                                shareSheetState.show(provider)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Share, null)
                    }
                }
            )
        },
        bottomBar = {
            val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .then(
                                        if (pager.currentPage == 0)
                                            Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                                        else Modifier.clickable {
                                            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Tick)
                                            scope.launch { pager.animateScrollToPage(0) }
                                        }
                                    )
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.setting_provider_page_configuration),
                                    tint = if (pager.currentPage == 0)
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .then(
                                        if (pager.currentPage == 1)
                                            Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                                        else Modifier.clickable {
                                            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Tick)
                                            scope.launch { pager.animateScrollToPage(1) }
                                        }
                                    )
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewModule,
                                    contentDescription = stringResource(R.string.setting_provider_page_models),
                                    tint = if (pager.currentPage == 1)
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
        }
    ) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(contentPadding)
            ) { page ->
                when {
                    page == 0 -> {
                        SettingProviderConfigPage(
                            provider = provider,
                            providerTags = settings.providerTags,
                            setupState = setupStates[id],
                            onNvidiaSetup = {
                                startNvidiaSetup(settings.preserveChatDuringNvidiaSetup(targetAssistantId, id))
                            },
                            onUseNvidiaAuto = useAutomatic,
                            autoIsActive = autoIsActive,
                            onEdit = {
                                onEdit(it)
                            },
                            onUpdateTags = { providerWithNewTags, updatedTags ->
                                // Update the provider first
                                val updatedProviders = settings.providers.map {
                                    if (it.id == providerWithNewTags.id) providerWithNewTags else it
                                }
                                
                                // Auto-cleanup: Filter out tags that are no longer used by any provider
                                val usedTagIds = updatedProviders.flatMap { it.tags }.toSet()
                                val cleanedTags = updatedTags.filter { tag -> tag.id in usedTagIds }
                                
                                val newSettings = settings.copy(
                                    providers = updatedProviders,
                                    providerTags = cleanedTags
                                )
                                vm.supersedeProviderEdit()
                                vm.updateSettings(newSettings, base = settings)
                            },
                            contentPadding = contentPadding,
                            isSaving = isSaving
                        )
                    }

                    page == 1 -> {
                        SettingProviderModelPage(
                            provider = provider, autoIsActive = autoIsActive, useAutomatic = useAutomatic,
                            onEdit = onEdit,
                            onNvidiaCatalogRefresh = { revision, models ->
                                vm.applyProviderCatalogRefresh(provider.id, revision, models)
                            },
                            contentPadding = contentPadding
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingProviderConfigPage(
    provider: ProviderSetting,
    providerTags: List<DataTag>,
    setupState: NvidiaSetupState?,
    onNvidiaSetup: () -> Unit,
    onUseNvidiaAuto: () -> Unit,
    autoIsActive: Boolean,
    onEdit: (ProviderSetting) -> Unit,
    onUpdateTags: (ProviderSetting, List<DataTag>) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    isSaving: Boolean
) {
    // The parent owns the pending draft and its save handoff. A second local copy
    // synchronized by LaunchedEffect could replay an older provider after a tap.
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                ProviderConfigure(
                    provider = provider,
                    modifier = Modifier.padding(16.dp),
                    showSavingIndicator = isSaving,
                    showSubscriptionAccount = false,
                    onEdit = {
                        onEdit(it)
                    }
                )
            }
            
            (provider as? ProviderSetting.OpenAI)?.takeIf { it.subscriptionAccount != null }?.let { subscription ->
                SubscriptionAccountCard(subscription) {
                    onEdit(it)
                }
            }

            (provider as? ProviderSetting.OpenAI)?.takeIf {
                it.subscriptionAccount == null && me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint.from(it.baseUrl) != null
            }?.let { ProviderUsageCard(it) }

            if (provider.isNvidiaNim()) {
                NvidiaAutomaticSetupCard(
                    state = setupState,
                    hasKey = provider.hasSetupKey(),
                    autoIsActive = autoIsActive,
                    onSetup = onNvidiaSetup,
                    onUseAuto = onUseNvidiaAuto,
                )
                NvidiaHistorySettings(provider.id)
            }

            // Tags section
            Card(
                shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormItem(
                        label = {
                            Text(stringResource(R.string.assistant_page_tags))
                        },
                    ) {
                        TagsInput(
                            value = provider.tags,
                            tags = providerTags,
                            onValueChange = { tagIds, updatedTags ->
                                // Update the shared provider draft with new tag IDs
                                val updatedProvider = provider.copyProvider(tags = tagIds)
                                // Update both provider and global tags
                                onUpdateTags(updatedProvider, updatedTags)
                            },
                        )
                    }
                }
            }

            if (provider is ProviderSetting.OpenAI &&
                (provider as ProviderSetting.OpenAI).subscriptionAccount == null) {
                SettingProviderBalanceOption(
                    provider = provider,
                    balanceOption = provider.balanceOption,
                    onEdit = { 
                        val updated = provider.copyProvider(balanceOption = it)
                        onEdit(updated)  // Auto-save like other config fields
                    }
                )
                ProviderBalanceText(providerSetting = provider, style = MaterialTheme.typography.labelSmall)
            }

            // SiliconFlow icon
            if (provider is ProviderSetting.OpenAI && provider.baseUrl.contains("siliconflow.cn")) {
                SiliconFlowPowerByIcon(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 16.dp)
                )
            }
        }
        
        // Bottom fade gradient
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )
    }
}

@Composable
private fun NvidiaAutomaticSetupCard(
    state: NvidiaSetupState?,
    hasKey: Boolean,
    autoIsActive: Boolean,
    onSetup: () -> Unit,
    onUseAuto: () -> Unit,
) {
    Card(
        shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.nim_setup_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.nim_setup_explain), style = MaterialTheme.typography.bodySmall)
            val message = when (state?.phase) {
                null -> if (hasKey) null else stringResource(R.string.nim_setup_key)
                NvidiaSetupPhase.LOADING -> stringResource(R.string.nim_setup_loading)
                NvidiaSetupPhase.AUTO_SELECTED -> stringResource(R.string.nim_setup_auto, state?.count ?: 0)
                NvidiaSetupPhase.MANUAL_PRESERVED -> stringResource(R.string.nim_setup_manual, state?.count ?: 0)
                NvidiaSetupPhase.NO_CHAT -> stringResource(R.string.nim_setup_no_chat)
                NvidiaSetupPhase.NEED_KEY -> stringResource(R.string.nim_setup_key)
                NvidiaSetupPhase.AUTH_ERROR -> stringResource(R.string.nim_setup_auth)
                NvidiaSetupPhase.RATE_LIMIT -> stringResource(R.string.nim_setup_rate)
                NvidiaSetupPhase.UNAVAILABLE -> stringResource(R.string.nim_setup_unavailable)
                NvidiaSetupPhase.SAVE_FAILED -> stringResource(R.string.nim_setup_save_failed)
                NvidiaSetupPhase.CHANGED -> stringResource(R.string.nim_setup_changed)
            }
            if (state?.phase == NvidiaSetupPhase.LOADING) LinearProgressIndicator(Modifier.fillMaxWidth())
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            OutlinedButton(
                onClick = onSetup,
                enabled = hasKey && state?.phase != NvidiaSetupPhase.LOADING,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.nim_setup_refresh)) }
            if (hasKey && !autoIsActive && state?.phase == NvidiaSetupPhase.MANUAL_PRESERVED) {
                TextButton(onClick = onUseAuto, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.nim_setup_switch))
                }
            }
        }
    }
}

@Composable
private fun SettingProviderModelPage(
    provider: ProviderSetting, autoIsActive: Boolean, useAutomatic: () -> Unit,
    onEdit: (ProviderSetting) -> Unit,
    onNvidiaCatalogRefresh: (NvidiaModelHealth.Revision, List<Model>) -> Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    ModelList(
        providerSetting = provider, autoIsActive = autoIsActive, useAutomatic = useAutomatic,
        onUpdateProvider = onEdit,
        onNvidiaCatalogRefresh = onNvidiaCatalogRefresh,
        contentPadding = contentPadding
    )
}

@Composable
private fun ConnectionTesterButton(provider: ProviderSetting, activeModelId: Uuid?, autoIsActive: Boolean, useAutomatic: () -> Unit) {
    var showTestDialog by remember { mutableStateOf(false) }
    var showAllTests by remember { mutableStateOf(false) }
    val providerManager = koinInject<ProviderManager>()
    IconButton(
        onClick = {
            showTestDialog = true
        }
    ) {
        Icon(Icons.Rounded.NetworkCheck, stringResource(R.string.setting_provider_page_test_connection))
    }
    if (showTestDialog) {
        var model by remember(provider, activeModelId) {
            mutableStateOf(provider.connectionTestSelection(activeModelId))
        }
        val hostedNvidia = provider.isNvidiaNim()
        val mode = connectionTestMode(
            hostedNvidia = hostedNvidia,
            hasKey = provider.buildEffectiveApiKeyPool().isNotEmpty() || provider.legacyApiKey().isNotBlank(),
            hasChatModel = model != null,
        )
        // Cancel an old request on model/provider change or dialog dismissal.
        val testScope = androidx.compose.runtime.key(provider, model?.id) { rememberCoroutineScope() }
        var testState: UiState<Int?> by remember(provider, model?.id) { mutableStateOf(UiState.Idle) }
        var lastMode by remember(provider, model?.id) { mutableStateOf(mode) }
        fun startCheck(requestedMode: ConnectionTestMode) {
            if (testState is UiState.Loading) return
            val selected = model
            lastMode = requestedMode
            testState = UiState.Loading
            testScope.launch {
                try {
                    val api = providerManager.getProviderByType(provider)
                    val count = runConnectionCheck(
                        mode = requestedMode,
                        listModels = { api.listModels(provider).size },
                        testChat = {
                            val target = checkNotNull(selected)
                            val result = api.generateText(
                                providerSetting = provider,
                                messages = listOf(UIMessage.user("Reply with the word OK.")),
                                params = TextGenerationParams(model = target, maxTokens = if (hostedNvidia)
                                    minOf(target.maxOutputTokens?.coerceAtLeast(1) ?: 512, 512) else null),
                            )
                            if (hostedNvidia && !result.hasNvidiaContent()) throw NvidiaCheckEmptyReply()
                        },
                    )
                    testState = UiState.Success(count)
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    testState = UiState.Error(failure)
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showTestDialog = false },
            title = {
                Text(stringResource(R.string.setting_provider_page_test_connection))
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ModelSelector(
                        modelId = model?.id,
                        providers = listOf(provider),
                        type = ModelType.CHAT,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        model = it
                    }
                    if (provider is ProviderSetting.OpenAI && hostedNvidia) {
                        if (mode == ConnectionTestMode.CHAT) {
                            OutlinedButton(
                                onClick = { startCheck(ConnectionTestMode.CATALOG) },
                                enabled = testState !is UiState.Loading,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.nim_check_catalog_button)) }
                        }
                        OutlinedButton(
                            enabled = mode != ConnectionTestMode.NEED_KEY && testState !is UiState.Loading,
                            onClick = {
                                showTestDialog = false
                                showAllTests = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Test all text models") }
                    }
                    val hint = when (mode) {
                        ConnectionTestMode.NEED_KEY -> R.string.nim_check_need_key
                        ConnectionTestMode.NEED_MODEL -> R.string.nim_check_need_model
                        ConnectionTestMode.CATALOG -> R.string.nim_check_catalog_hint
                        ConnectionTestMode.CHAT -> if (hostedNvidia) R.string.nim_check_chat_hint else null
                    }
                    if (hint != null) Text(stringResource(hint), style = MaterialTheme.typography.bodyMedium)
                    when (val result = testState) {
                        is UiState.Loading -> {
                            LinearWavyProgressIndicator()
                        }

                        is UiState.Success -> {
                            Text(
                                text = result.data?.let { stringResource(R.string.nim_check_catalog_result, it) }
                                    ?: stringResource(R.string.setting_provider_page_test_success),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        is UiState.Error -> {
                            Text(
                                text = if (hostedNvidia) stringResource(nvidiaCheckErrorText(result.error, lastMode))
                                    else result.error.message ?: stringResource(R.string.nim_check_unknown),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 10
                            )
                            if (hostedNvidia && !autoIsActive && lastMode == ConnectionTestMode.CHAT &&
                                generateSequence(result.error) { it.cause }.take(8).any {
                                    it is me.rerere.ai.provider.NvidiaDeploymentNotFound
                                }) {
                                Button(onClick = useAutomatic, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.nim_use_auto))
                                }
                            }
                        }

                        else -> {}
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showTestDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = (mode == ConnectionTestMode.CATALOG || mode == ConnectionTestMode.CHAT) &&
                        testState !is UiState.Loading,
                    onClick = {
                        startCheck(mode)
                    }
                ) {
                    Text(stringResource(when {
                        mode == ConnectionTestMode.CATALOG -> R.string.nim_check_catalog_button
                        hostedNvidia && mode == ConnectionTestMode.CHAT -> R.string.nim_check_chat_button
                        else -> R.string.setting_provider_page_test
                    }))
                }
            }
        )
    }
    if (showAllTests && provider is ProviderSetting.OpenAI && provider.isNvidiaNim()) {
        NvidiaModelHealthDialog(provider = provider, onDismiss = { showAllTests = false })
    }
}

/** Do not display a remote body/URL or user-pasted input for managed NVIDIA checks. */
private class NvidiaCheckEmptyReply : IllegalStateException()

private fun nvidiaCheckErrorText(error: Throwable, mode: ConnectionTestMode): Int {
    val causes = generateSequence(error) { it.cause }.take(8).toList()
    if (causes.any { it is NvidiaCheckEmptyReply }) return R.string.nim_check_no_text
    if (causes.any { it is NvidiaKeyInputException }) return R.string.nim_check_bad_format
    val status = causes.filterIsInstance<KeyRequestException>().firstOrNull()?.statusCode
    return when (status ?: 0) {
        401 -> R.string.nim_check_401
        403 -> R.string.nim_check_403
        404, 410 -> if (mode == ConnectionTestMode.CATALOG) R.string.nim_check_catalog_404 else R.string.nim_check_404
        402, 429 -> R.string.nim_check_quota
        in 500..599 -> R.string.nim_check_server
        else -> if (causes.any { it is java.io.InterruptedIOException }) R.string.nim_check_timeout
            else if (causes.any { it is java.io.IOException }) R.string.nim_check_network
            else R.string.nim_check_unknown
    }
}

@Composable
private fun NvidiaModelHealthDialog(
    provider: ProviderSetting.OpenAI,
    onDismiss: () -> Unit,
) {
    val service = koinInject<me.rerere.rikkahub.service.nvidia.NvidiaModelHealthService>()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scans by service.scans.collectAsStateWithLifecycle()
    val foregroundId by service.foreground.collectAsStateWithLifecycle()
    val id = provider.id.toString()
    val scan = scans[id]
    val running = scan?.running == true
    val busyElsewhere = scans.any { (other, state) -> other != id && state.running }
    val rows = scan?.rows ?: run {
        (provider.models + provider.nvidiaAutoCandidates).filter { it.isNvidiaTextCandidate() }
            .distinctBy { it.modelId }.sortedBy { it.modelId }.map { ProbeRow(it) }
    }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(15_000)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("NVIDIA model health") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tests real API text replies, two models at a time. Image/audio/video and tools are listed from metadata, not tested. Uses your NVIDIA API allowance.",
                    style = MaterialTheme.typography.bodySmall)
                if (running) {
                    LinearProgressIndicator(progress = {
                        if (rows.isEmpty()) 0f else (scan?.completed ?: 0).toFloat() / rows.size
                    }, modifier = Modifier.fillMaxWidth())
                    Text(if (foregroundId == (id to scan?.runId)) "Running in background • Close without canceling"
                        else "Running • Closing the window does not cancel. Android may interrupt the app.",
                        style = MaterialTheme.typography.labelSmall)
                }
                if (busyElsewhere) Text("Another NVIDIA scan is running. Stop it or wait before starting another.",
                    style = MaterialTheme.typography.bodySmall)
                if (scan?.discovering == true) Text("Refreshing model list…", style = MaterialTheme.typography.labelMedium)
                if (scan?.discoveryFailed == true && scan.stopReason == null) Text(
                    if (scan.discoveryStatus == ProbeStatus.UNAVAILABLE)
                        "Model list endpoint returned HTTP 404. Expected hosted base: https://integrate.api.nvidia.com/v1 and /models. Testing saved models only."
                    else "Could not refresh the model list. Testing saved models only.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                when (scan?.stopReason) {
                    ProbeStatus.AUTH_ERROR -> Text("Paused: NVIDIA denied access. Check the API key/account and restart manually.",
                        color = MaterialTheme.colorScheme.error)
                    ProbeStatus.RATE_LIMITED -> Text("Paused: NVIDIA rate or credit limit reached. Wait until the provider allows more requests.",
                        color = MaterialTheme.colorScheme.error)
                    else -> Unit
                }
                if (scan?.cancelled == true) Text("Stopped. Completed checks are kept; remaining models were not tested.",
                    style = MaterialTheme.typography.bodySmall)
                if (!running && scan != null && !scan.discoveryFailed && scan.stopReason == null && rows.isEmpty()) {
                    Text(stringResource(R.string.nim_no_chat_deployments))
                }
                if (rows.isNotEmpty()) Text("${scan?.completed ?: 0} / ${rows.size} tested", style = MaterialTheme.typography.labelLarge)
                if (!running && rows.isNotEmpty() && rows.all { it.status == ProbeStatus.UNAVAILABLE }) Text(
                    "Every tested model returned Not Found (404/410). Check exact API model IDs and the hosted /v1/chat/completions endpoint. These are not timeout failures.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(rows, key = { it.model.modelId }) { row ->
                        val stale = row.checkedAt?.let { now - it >= 5 * 60_000 } == true
                        val label = when (row.status) {
                            ProbeStatus.WAITING -> if (running) "Queued" else "Not tested"
                            ProbeStatus.TESTING -> "Testing…"
                            ProbeStatus.RETRYING -> "Retrying once…"
                            ProbeStatus.WORKING -> "Working — text replied"
                            ProbeStatus.REASONING_ONLY -> "Responded — reasoning only"
                            ProbeStatus.EMPTY_RESPONSE -> "Replied without visible text"
                            ProbeStatus.AUTH_ERROR -> "Access denied / key error"
                            ProbeStatus.RATE_LIMITED -> "Rate limit / credits"
                            ProbeStatus.TIMEOUT -> "Timed out — not confirmed offline"
                            ProbeStatus.REQUEST_REJECTED -> "API rejected test request"
                            ProbeStatus.UNAVAILABLE -> "Model / endpoint not found"
                            ProbeStatus.TEMPORARY_ERROR -> "Temporary network/server error"
                            ProbeStatus.UNKNOWN_ERROR -> "Could not confirm — unknown error"
                            ProbeStatus.STOPPED -> "Not completed"
                        }
                        val model = row.model
                        val caps = buildList {
                            add("Text")
                            if (Modality.IMAGE in model.inputModalities) add("Image")
                            if (Modality.AUDIO in model.inputModalities || model.modelId.supportsNvidiaOmniAudio()) add("Audio")
                            if (model.supportsNvidiaVideo()) add("Video")
                            if (ModelAbility.TOOL in model.abilities) add("Tools")
                        }.joinToString(" · ")
                        Column(Modifier.fillMaxWidth()) {
                            Text(model.modelId, style = MaterialTheme.typography.bodySmall)
                            Text(caps, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(buildString {
                                append(if (stale) "Stale • $label" else label)
                                row.latencyMs?.let { append(" · "); append(it / 1000); append("s") }
                            }, color = when {
                                stale -> MaterialTheme.colorScheme.onSurfaceVariant
                                row.status == ProbeStatus.WORKING -> MaterialTheme.colorScheme.primary
                                row.status in setOf(ProbeStatus.AUTH_ERROR, ProbeStatus.RATE_LIMITED, ProbeStatus.UNAVAILABLE,
                                    ProbeStatus.REQUEST_REJECTED) -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (service.start(provider)) {
                    service.scans.value[id]?.let { started ->
                        me.rerere.rikkahub.service.nvidia.NvidiaProbeForegroundService.keepRunning(context, id, started.runId)
                    }
                }
            }, enabled = !running && !busyElsewhere) { Text("Test all") }
        },
        dismissButton = {
            Row {
                if (running) TextButton(onClick = { service.cancel(provider) }) { Text("Stop tests") }
                TextButton(onClick = onDismiss) { Text(if (running) "Hide" else "Close") }
            }
        },
    )
}

@Composable
private fun ModelList(
    providerSetting: ProviderSetting, autoIsActive: Boolean, useAutomatic: () -> Unit,
    onUpdateProvider: (ProviderSetting) -> Unit,
    onNvidiaCatalogRefresh: (NvidiaModelHealth.Revision, List<Model>) -> Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val providerManager = koinInject<ProviderManager>()
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(true) }
    val lazyListState = rememberLazyListState()
    val modelOrder = rememberReorderableItems(providerSetting.models, key = { it.id }, eagerCommit = true) { order ->
        onUpdateProvider(providerSetting.copyProvider(models = providerSetting.models.reorderedByKeys(order) { it.id }))
    }
    val reorderableLazyListState = rememberAppReorderableLazyListState(
        lazyListState, modelOrder,
        scrollThresholdPadding = contentPadding + PaddingValues(bottom = 104.dp),
    )
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
    val modelMetadataResolver = koinInject<ModelMetadataResolver>()
    val hostedNvidia = providerSetting is ProviderSetting.OpenAI && providerSetting.isNvidiaNim()
    val nvidiaProvider = (providerSetting as? ProviderSetting.OpenAI)?.takeIf { hostedNvidia }
    // A pool entry keeps its UUID when the secret is replaced. Key UI state by a
    // process-local revision, not UUID/enable flags or raw/small-hash key values.
    val nvidiaRevision = if (nvidiaProvider != null) {
        val change by NvidiaModelHealth.connectionChanges.collectAsStateWithLifecycle()
        remember(nvidiaProvider, change) { NvidiaModelHealth.capture(nvidiaProvider) }
    } else null
    val apiModelSource = if (hostedNvidia) ApiModelSource("", providerSetting.canFetchApiModels())
        else rememberApiModelSource(providerSetting)
    val apiModelCacheKey: Any? = if (hostedNvidia) nvidiaRevision else apiModelSource.cacheKey
    var modelList by remember(apiModelCacheKey) { mutableStateOf(ApiModelListCache.get(apiModelCacheKey)) }
    var isReloadingModels by remember(apiModelCacheKey) { mutableStateOf(false) }
    var reloadModelsError by remember(apiModelCacheKey) { mutableStateOf<String?>(null) }

    fun reloadApiModels() {
        if (isReloadingModels || !apiModelSource.canFetchModels || apiModelCacheKey == null) return
        val revision = nvidiaRevision
        if (hostedNvidia && !NvidiaModelHealth.matches(revision, nvidiaProvider)) return
        // Capture before dispatch. A delayed job must not acquire a new ticket.
        isReloadingModels = true
        reloadModelsError = null
        scope.launch {
            try {
                val freshModels = withContext(if (revision == null) Dispatchers.IO else Dispatchers.IO + revision) {
                    providerManager.getProviderByType(providerSetting)
                        .listModels(providerSetting)
                        .sortedBy { it.modelId }
                        .toList()
                }.let { models ->
                    resolveProviderModels(modelMetadataResolver, providerSetting, models)
                }
                if (hostedNvidia) {
                    if (!NvidiaModelHealth.matches(revision, nvidiaProvider) ||
                        !onNvidiaCatalogRefresh(checkNotNull(revision), freshModels) ||
                        !NvidiaModelHealth.isCurrent(revision)) return@launch
                    ApiModelListCache.put(revision, freshModels)
                    modelList = freshModels
                } else {
                    // Unchanged non-NVIDIA flow.
                    ApiModelListCache.put(apiModelCacheKey, freshModels)
                    modelList = freshModels
                    val syncedProvider = syncFreshModelMetadata(
                        freshModels = freshModels,
                        currentProvider = providerSetting,
                    )
                    if (syncedProvider != providerSetting) onUpdateProvider(syncedProvider)
                }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                // A stale response must not populate the next connection's list or error.
                if (!hostedNvidia) reloadModelsError = cancel.message ?: cancel::class.simpleName
                throw cancel
            } catch (error: Exception) {
                if (!hostedNvidia || NvidiaModelHealth.isCurrent(revision))
                    reloadModelsError = if (hostedNvidia) "Could not refresh NVIDIA models. Check the connection and retry."
                    else error.message ?: error::class.simpleName
            } finally {
                isReloadingModels = false
            }
        }
    }

    LaunchedEffect(apiModelCacheKey, apiModelSource.canFetchModels) {
        if (modelList == null && apiModelSource.canFetchModels && apiModelCacheKey != null) {
            reloadApiModels()
        }
    }

    val swipeNeighbors = rememberSwipeNeighborState()
    var pendingDeleteModel by remember { mutableStateOf<me.rerere.ai.provider.Model?>(null) }
    
    
    val canDelete = true

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .floatingToolbarVerticalNestedScroll(
                    expanded = expanded,
                    onExpand = { expanded = true },
                    onCollapse = { expanded = false },
                ),
            contentPadding = contentPadding + PaddingValues(horizontal = 16.dp, vertical = 8.dp) + PaddingValues(bottom = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            state = lazyListState
        ) {


            if (providerSetting is ProviderSetting.OpenAI && providerSetting.isNvidiaNim()) {
                item(key = "nvidia-automatic") {
                    val installed = providerSetting.models.any { it.isNvidiaAuto() }
                    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.nvidia_app_token_quota), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.nvidia_provider_token_notice), style = MaterialTheme.typography.bodySmall)
                            Text("Automatic", style = MaterialTheme.typography.titleMedium)
                            Text("Selects compatible NVIDIA models for text and photo/video analysis. Media input is not image or video generation. " +
                                "Still-image generation uses a separately configured route in Image settings. " +
                                "Prioritizes Nemotron and working models, uses bounded retry, and supports web search when the assistant's configured search is enabled. " +
                                "Parallel text requests may use extra API quota.",
                                style = MaterialTheme.typography.bodySmall)
                            Button(onClick = useAutomatic, enabled = !autoIsActive &&
                                (providerSetting.buildEffectiveApiKeyPool().isNotEmpty() || providerSetting.legacyApiKey().isNotBlank()),
                                modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(if (autoIsActive) R.string.nim_auto_active else R.string.nim_use_auto))
                            }
                            if (!installed) {
                                Button(onClick = {
                                    onUpdateProvider(providerSetting.copy(
                                        models = providerSetting.models + nvidiaAutoModel(),
                                        nvidiaAutoCandidates = modelList.orEmpty().filter { it.isNvidiaTextCandidate() },
                                    ))
                                }, enabled = !isReloadingModels, modifier = Modifier.fillMaxWidth()) {
                                    Text("Add Automatic model")
                                }
                            }
                        }
                    }
                }
            }

            // 模型列表
            itemsIndexed(modelOrder.items, key = { _, item -> item.id }) { index, item ->
                val position = when {
                    modelOrder.items.size == 1 -> ItemPosition.ONLY
                    index == 0 -> ItemPosition.FIRST
                    index == modelOrder.items.lastIndex -> ItemPosition.LAST
                    else -> ItemPosition.MIDDLE
                }
                
                val neighborOffset = swipeNeighbors.offsetFor(index, modelOrder.items) { it.id }
                
                AppReorderableItem(
                    state = reorderableLazyListState,
                    key = item.id
                ) { isDragging ->

                    ModelCard(
                        model = item,
                        position = position,
                        canDelete = canDelete,
                        neighborOffset = neighborOffset,
                        onDragProgress = { offset, unlocked -> swipeNeighbors.update(item.id, offset, unlocked) },
                        onDragEnd = { swipeNeighbors.end(item.id) },
                        onDelete = {
                            pendingDeleteModel = item
                        },
                        onEdit = { editedModel ->
                            onUpdateProvider(providerSetting.editModel(editedModel))
                        },
                        parentProvider = providerSetting,
                        dragHandle = {
                            IconButton(
                                onClick = {},
                                modifier = Modifier.longPressDraggableHandle(
                                    onDragStarted = {
                                        haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                                    },
                                    onDragStopped = {
                                        haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Thud)
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier,
                    )
                }
            }
            
            // Empty state for saved models
            if (providerSetting.models.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxHeight(0.8f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Cloud,
                            title = stringResource(R.string.setting_provider_page_no_models),
                            description = stringResource(R.string.setting_provider_page_add_models_hint),
                        )
                    }
                }
            }
        }
        // Bottom fade gradient
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )
        
        // Stacked FABs for adding models
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .offset(y = -ScreenOffset),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Model picker FAB (gray, like lorebook toggle button)
            ModelPickerFab(
                models = modelList.orEmpty(),
                modelsLoaded = modelList != null,
                canReload = apiModelSource.canFetchModels,
                selectedModels = providerSetting.models,
                isLoading = isReloadingModels,
                reloadError = reloadModelsError,
                onReload = ::reloadApiModels,
                onAddModel = {
                    onUpdateProvider(providerSetting.addModel(it))
                },
                onRemoveModel = {
                    onUpdateProvider(providerSetting.delModel(it))
                },
                onAddModels = { models ->
                    var updated = providerSetting
                    models.forEach { model ->
                        updated = updated.addModel(model)
                    }
                    onUpdateProvider(updated)
                },
                onRemoveModels = { models ->
                    var updated = providerSetting
                    models.forEach { model ->
                        updated = updated.delModel(model)
                    }
                    onUpdateProvider(updated)
                },
                parentProvider = providerSetting,
                onInstallModel = null,
            )
            
            AddNewModelFab(
                onAddModel = {
                    onUpdateProvider(providerSetting.addModel(it))
                },
                parentProvider = providerSetting
            )
        }
    }

    pendingDeleteModel?.let { model ->
        LastChatDestructiveConfirmDialog(
            title = stringResource(R.string.setting_provider_delete_model_title),
            consequence = stringResource(R.string.setting_provider_delete_model_consequence),
            onDismiss = { pendingDeleteModel = null },
            onConfirm = {
                pendingDeleteModel = null
                onUpdateProvider(providerSetting.delModel(model))
            },
        )
    }
}



@Composable
private fun LocalHuggingFaceInstallFab(
    isDownloading: Boolean,
    onInstallUrl: (String) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()

    FloatingActionButton(
        onClick = {
            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
            showSheet = true
        },
        shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.local_llm_install_url_action))
    }

    if (showSheet) {
        ModalBottomSheet(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.local_llm_install_url_action),
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.local_llm_install_url_label)) },
                    supportingText = { Text(stringResource(R.string.local_llm_install_url_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(
                        onClick = { showSheet = false },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            onInstallUrl(url)
                            url = ""
                            showSheet = false
                        },
                        enabled = url.isNotBlank() && !isDownloading,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.local_llm_install_url_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelSettingsForm(
    model: Model,
    onModelChange: (Model) -> Unit,
    isEdit: Boolean,
    parentProvider: ProviderSetting? = null
) {
    val pagerState = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val providerManager = koinInject<ProviderManager>()
    val toaster = LocalToaster.current
    val context = LocalContext.current
    var isProbingCapabilities by remember(model.id, parentProvider?.id) { mutableStateOf(false) }
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val extension = iconFileExtension(context, uri)
            val copiedUri = withContext(Dispatchers.IO) {
                ImageUtils.copyImageToInternalStorage(
                    context = context,
                    sourceUri = uri,
                    fileName = "model_icon_${model.id}.$extension",
                )
            }
            copiedUri?.let { iconUri ->
                onModelChange(model.copy(customIconUri = iconUri.toString()))
            }
        }
    }

    fun setModelId(id: String) {
        onModelChange(model.copy(modelId = id, canonicalModelId = null))
    }

    Column {
        SecondaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color.Transparent,
        ) {
            Tab(
                selected = pagerState.currentPage == 0,
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(0)
                    }
                },
                text = { Text(stringResource(R.string.setting_provider_page_basic_settings)) }
            )
            Tab(
                selected = pagerState.currentPage == 1,
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(1)
                    }
                },
                text = { Text(stringResource(R.string.setting_provider_page_advanced_settings)) }
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> {
                    // 基本设置页面
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(
                            value = model.modelId,
                            onValueChange = {
                                if (!isEdit) {
                                    setModelId(it.trim())
                                }
                            },
                            label = { Text(stringResource(R.string.setting_provider_page_model_id)) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                if (!isEdit) {
                                    Text(stringResource(R.string.setting_provider_page_model_id_placeholder))
                                }
                            },
                            enabled = !isEdit,
                            shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                        )

                        // Display name with catalog icon preview
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CustomIconSelector(
                                customIconUri = model.customIconUri,
                                onPickFile = {
                                    imagePickerLauncher.launch(arrayOf("image/*", "image/svg+xml"))
                                },
                                onPickLobeHubIcon = { slug ->
                                    onModelChange(model.copy(customIconUri = lobeHubIconUri(slug)))
                                },
                                onReset = {
                                    onModelChange(model.copy(customIconUri = null))
                                },
                            ) { iconModifier ->
                                ModelIcon(
                                    model = model,
                                    provider = parentProvider,
                                    modifier = iconModifier,
                                )
                            }
                            OutlinedTextField(
                                value = model.displayName,
                                onValueChange = {
                                    onModelChange(model.copy(displayName = it))
                                },
                                label = { Text(stringResource(if (isEdit) R.string.setting_provider_page_model_name else R.string.setting_provider_page_model_display_name)) },
                                modifier = Modifier.weight(1f),
                                placeholder = {
                                    if (!isEdit) {
                                        Text(stringResource(R.string.setting_provider_page_model_display_name_placeholder))
                                    }
                                },
                                shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                            )
                        }

                        ModelTypeSelector(
                            selectedType = model.type,
                            onTypeSelected = {
                                onModelChange(model.copy(type = it))
                            }
                        )

                        if (model.type == ModelType.STT) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ModelSttOptionsForm(
                                sttOptions = model.sttOptions,
                                onUpdate = {
                                    onModelChange(model.copy(sttOptions = it))
                                }
                            )
                        }


                        if (model.type == ModelType.CHAT && parentProvider != null) {
                            ModelCapabilityProbeButton(
                                enabled = model.modelId.isNotBlank(),
                                isLoading = isProbingCapabilities,
                                onClick = {
                                    scope.launch {
                                        isProbingCapabilities = true
                                        runCatching {
                                            probeModelCapabilities(
                                                providerManager = providerManager,
                                                provider = parentProvider,
                                                model = model,
                                            )
                                        }.onSuccess { probedCapabilities ->
                                            if (probedCapabilities == null) {
                                                toaster.show(
                                                    context.getString(R.string.setting_provider_page_probe_capabilities_no_data),
                                                    type = ToastType.Info,
                                                )
                                            } else {
                                                val updatedModel = model.copy(
                                                    inputModalities = probedCapabilities.inputModalities,
                                                    outputModalities = probedCapabilities.outputModalities,
                                                    abilities = probedCapabilities.abilities,
                                                )
                                                if (
                                                    updatedModel.inputModalities == model.inputModalities &&
                                                    updatedModel.outputModalities == model.outputModalities &&
                                                    updatedModel.abilities == model.abilities
                                                ) {
                                                    toaster.show(
                                                        context.getString(R.string.setting_provider_page_probe_capabilities_unchanged),
                                                        type = ToastType.Info,
                                                    )
                                                } else {
                                                    onModelChange(updatedModel)
                                                    toaster.show(
                                                        context.getString(R.string.setting_provider_page_probe_capabilities_success),
                                                        type = ToastType.Success,
                                                    )
                                                }
                                            }
                                        }.onFailure { error ->
                                            toaster.show(
                                                context.getString(
                                                    R.string.setting_provider_page_probe_capabilities_error,
                                                    error.message ?: context.getString(R.string.backup_page_unknown_error),
                                                ),
                                                type = ToastType.Error,
                                            )
                                        }
                                        isProbingCapabilities = false
                                    }
                                },
                            )
                        }

                        // Image Generation Method selector (only for IMAGE type)
                        if (model.type == ModelType.IMAGE) {
                            ImageGenerationMethodSelector(
                                selectedMethod = model.imageGenerationMethod,
                                onMethodSelected = {
                                    onModelChange(model.copy(imageGenerationMethod = it))
                                },
                                supportsImageInput = model.inputModalities.contains(Modality.IMAGE),
                                onImageInputChanged = { supportsImage ->
                                    val newInputModalities = if (supportsImage) {
                                        model.inputModalities + Modality.IMAGE
                                    } else {
                                        model.inputModalities - Modality.IMAGE
                                    }
                                    onModelChange(model.copy(inputModalities = newInputModalities))
                                }
                            )
                        }

                        ModelModalitySelector(
                            model = model,
                            inputModalities = model.inputModalities,
                            onUpdateInputModalities = {
                                onModelChange(model.copy(inputModalities = it))
                            },
                            outputModalities = model.outputModalities,
                            onUpdateOutputModalities = {
                                onModelChange(model.copy(outputModalities = it))
                            }
                        )

                        if (model.type == ModelType.CHAT) {
                            ModalAbilitySelector(
                                abilities = model.abilities,
                                onUpdateAbilities = {
                                    onModelChange(model.copy(abilities = it))
                                }
                            )
                        }

                        if (model.type == ModelType.CHAT) {
                            ModelContextLimits(
                                model = model,
                                onModelChange = onModelChange,
                            )
                            BackendModelToggle(
                                backend = model.backend,
                                onBackendChange = {
                                    onModelChange(model.copy(backend = it))
                                }
                            )
                        }
                    }
                }

                1 -> {
                    // 高级设置页面
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProviderOverrideSettings(
                            providerOverride = model.providerOverwrite,
                            onUpdateProviderOverride = { providerOverride ->
                                onModelChange(model.copy(providerOverwrite = providerOverride))
                            },
                            parentProvider = parentProvider
                        )

                        CustomHeaders(
                            headers = model.customHeaders,
                            onUpdate = { headers ->
                                onModelChange(model.copy(customHeaders = headers))
                            }
                        )

                        CustomBodies(
                            customBodies = model.customBodies,
                            onUpdate = { bodies ->
                                onModelChange(model.copy(customBodies = bodies))
                            }
                        )

                        if (model.type == ModelType.CHAT) {
                            ModelReasoningConfigEditor(
                                model = model,
                                onModelChange = onModelChange,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelPickerFab(
    models: List<Model>,
    modelsLoaded: Boolean,
    canReload: Boolean,
    selectedModels: List<Model>,
    isLoading: Boolean,
    reloadError: String?,
    onReload: () -> Unit,
    onAddModel: (Model) -> Unit,
    onRemoveModel: (Model) -> Unit,
    onAddModels: (List<Model>) -> Unit,
    onRemoveModels: (List<Model>) -> Unit,
    parentProvider: ProviderSetting,
    onInstallModel: ((Model) -> Unit)? = null,
) {
    var showPicker by remember { mutableStateOf(false) }
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
    val modelMetadataResolver = koinInject<ModelMetadataResolver>()

    LaunchedEffect(showPicker, modelsLoaded, canReload, isLoading, reloadError) {
        if (showPicker && !modelsLoaded && canReload && !isLoading && reloadError == null) {
            onReload()
        }
    }
    
    FloatingActionButton(
        onClick = { 
            showPicker = true
            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Tick)
        },
        shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Icon(
            Icons.Rounded.Widgets,
            contentDescription = stringResource(R.string.setting_provider_page_add_from_list)
        )
    }
    
    if (showPicker) {
        ModalBottomSheet(
containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
            onDismissRequest = { showPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            var filterText by remember { mutableStateOf("") }
            val filterKeywords = filterText.split(" ").filter { it.isNotBlank() }
            val resolvedModels = remember(models, parentProvider) {
                resolveProviderModels(modelMetadataResolver, parentProvider, models)
            }
            val filteredModels = resolvedModels.fastFilter {
                if (filterKeywords.isEmpty()) {
                    true
                } else {
                    filterKeywords.all { keyword ->
                        it.modelId.contains(keyword, ignoreCase = true) ||
                        it.displayName.contains(keyword, ignoreCase = true)
                    }
                }
            }
            val allFilteredSelected = filteredModels.isNotEmpty() && filteredModels.all { model ->
                selectedModels.any { selected -> modelsReferToSameApiModel(selected, model) }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(500.dp)
                    .padding(8.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                            onClick = {
                                haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                                if (allFilteredSelected) {
                                    val modelsToRemove = filteredModels.mapNotNull { model ->
                                        selectedModels.firstOrNull { selected -> modelsReferToSameApiModel(selected, model) }
                                    }
                                    if (modelsToRemove.isNotEmpty()) {
                                        onRemoveModels(modelsToRemove)
                                    }
                                } else {
                                    val modelsToAdd = filteredModels.filter { model ->
                                        !selectedModels.any { selected -> modelsReferToSameApiModel(selected, model) }
                                    }
                                    if (modelsToAdd.isNotEmpty()) {
                                        onAddModels(modelsToAdd)
                                    }
                                }
                            },
                            modifier = Modifier.height(40.dp),
                        ) {
                            Text(stringResource(if (allFilteredSelected) R.string.deselect_all else R.string.select_all))
                        }
                        if (isLoading) {
                            LinearWavyProgressIndicator(modifier = Modifier.weight(1f))
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = {
                                haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                                onReload()
                            },
                            enabled = canReload && !isLoading,
                            modifier = Modifier.height(40.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.setting_provider_page_reload_models))
                        }
                }
                reloadError?.let { error ->
                        Text(
                            text = stringResource(R.string.setting_provider_page_reload_models_error, error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (filteredModels.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(
                                        if (canReload) R.string.setting_provider_page_no_models_with_api_key
                                        else R.string.setting_provider_page_no_models_no_api_key
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                    items(filteredModels) { model ->
                        val selectedModel = selectedModels.firstOrNull { selected -> modelsReferToSameApiModel(selected, model) }
                        val isSelected = selectedModel != null
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val scale by animateFloatAsState(
                            targetValue = if (isPressed) 0.98f else 1f,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
                            label = "api_model_card_scale",
                        )
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                ) {
                                    haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                                    if (isSelected) {
                                        onRemoveModel(selectedModel ?: model)
                                    } else {
                                        onAddModel(model)
                                    }
                                },
                            shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                containerColor = if (me.rerere.rikkahub.ui.theme.LocalDarkMode.current) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                            ) {
                                ModelIcon(
                                    model = model,
                                    provider = parentProvider,
                                    modifier = Modifier.size(32.dp)
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = model.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = model.modelId,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        ModelTypeTag(model = model)
                                        ModelModalityTag(model = model)
                                        ModelAbilityTag(model = model)
                                        ModelPrivacyTag(model = model)
                                    }
                                }
                                ModelSelectionCircle(selected = isSelected)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    label = { Text(stringResource(R.string.setting_provider_page_filter_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.setting_provider_page_filter_example)) },
                    singleLine = true,
                    shape = me.rerere.rikkahub.ui.theme.AppShapes.SearchField,
                )
            }
        }
    }
}

@Composable
private fun AddNewModelFab(
    onAddModel: (Model) -> Unit,
    parentProvider: ProviderSetting
) {
    val dialogState = useEditState<Model> { onAddModel(it) }
    val scope = rememberCoroutineScope()
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
    val modelMetadataResolver = koinInject<ModelMetadataResolver>()
    
    FloatingActionButton(
        onClick = { 
            dialogState.open(Model())
            haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
        },
        shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge
    ) {
        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.setting_provider_page_add_model))
    }
    
    if (dialogState.isEditing) {
        dialogState.currentState?.let { modelState ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                onDismissRequest = {
                    dialogState.dismiss()
                },
                sheetState = sheetState,
                sheetGesturesEnabled = false,
                dragHandle = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                dialogState.dismiss()
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null)
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.95f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.setting_provider_page_add_model),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        ModelSettingsForm(
                            model = modelState,
                            onModelChange = { dialogState.currentState = it },
                            isEdit = false,
                            parentProvider = parentProvider
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        OutlinedButton(
                            onClick = {
                                dialogState.dismiss()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = {
                                if (modelState.modelId.isNotBlank()) {
                                    dialogState.currentState = modelMetadataResolver.applyToModel(
                                        model = modelState,
                                        providerHint = parentProvider,
                                    )
                                    dialogState.confirm()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.setting_provider_page_add))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelSelectionCircle(selected: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f),
        label = "model_selection_circle_scale",
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(MaterialTheme.colorScheme.primary)
                } else {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    )
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ModelPicker(
    models: List<Model>,
    selectedModels: List<Model>,
    onModelSelected: (Model) -> Unit,
    onModelDeselected: (Model) -> Unit,
    onModelsSelected: (List<Model>) -> Unit = {},
    onModelsDeselected: (List<Model>) -> Unit = {},
    parentProvider: ProviderSetting
) {
    var showModal by remember { mutableStateOf(false) }
    val modelMetadataResolver = koinInject<ModelMetadataResolver>()
    if (showModal) {
        ModalBottomSheet(
containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
            onDismissRequest = { showModal = false },
            sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true
            )
        ) {
            var filterText by remember { mutableStateOf("") }
            val filterKeywords = filterText.split(" ").filter { it.isNotBlank() }
            val filteredModels = models.fastFilter {
                if (filterKeywords.isEmpty()) {
                    true
                } else {
                    filterKeywords.all { keyword ->
                        it.modelId.contains(keyword, ignoreCase = true) ||
                            it.displayName.contains(keyword, ignoreCase = true) ||
                            it.privacyTier?.name?.contains(keyword, ignoreCase = true) == true
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(500.dp)
                    .padding(8.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Select All / Deselect All - show only one based on selection state
                val allFilteredSelected = filteredModels.isNotEmpty() && filteredModels.all { model ->
                    selectedModels.any { selected -> modelsReferToSameApiModel(selected, model) }
                }
                
                if (allFilteredSelected) {
                    // All filtered models are selected, show Deselect All
                    TextButton(onClick = {
                        val modelsToRemove = filteredModels.mapNotNull { model ->
                            selectedModels.firstOrNull { selected -> modelsReferToSameApiModel(selected, model) }
                        }
                        if (modelsToRemove.isNotEmpty()) {
                            onModelsDeselected(modelsToRemove)
                        }
                    }) {
                        Text(stringResource(R.string.deselect_all))
                    }
                } else {
                    // Not all selected, show Select All
                    TextButton(onClick = {
                        val modelsToAdd = filteredModels.filter { model ->
                            !selectedModels.any { selected -> modelsReferToSameApiModel(selected, model) }
                        }.map { model ->
                            resolveProviderModel(modelMetadataResolver, parentProvider, model)
                        }
                        if (modelsToAdd.isNotEmpty()) {
                            onModelsSelected(modelsToAdd)
                        }
                    }) {
                        Text(stringResource(R.string.select_all))
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(8.dp),
                ) {
                    // Empty state for API model list
                    if (models.isEmpty()) {
                        item {
                            // Check if provider has an API key
                            val hasApiKey = when (parentProvider) {
                                is ProviderSetting.OpenAI -> parentProvider.apiKeyPool.any { it.enabled } || parentProvider.apiKey.isNotBlank()
                                is ProviderSetting.Google -> parentProvider.apiKeyPool.any { it.enabled } || parentProvider.apiKey.isNotBlank()
                                is ProviderSetting.Claude -> parentProvider.apiKeyPool.any { it.enabled } || parentProvider.apiKey.isNotBlank()
                                is ProviderSetting.ComfyUI -> parentProvider.workflowJson.isNotBlank()
                                is ProviderSetting.LiteRtLocal -> true
                            }
                            
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(
                                        if (hasApiKey) R.string.setting_provider_page_no_models_with_api_key
                                        else R.string.setting_provider_page_no_models_no_api_key
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                    items(filteredModels) {
                        Card(
                            shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(
                                    8.dp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                            ) {
                                ModelIcon(
                                    model = it,
                                    provider = parentProvider,
                                    modifier = Modifier.size(32.dp)
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(
                                        4.dp
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = it.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = it.modelId,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        val modelMeta = remember(it) {
                                            resolveProviderModel(modelMetadataResolver, parentProvider, it)
                                        }
                                        ModelTypeTag(
                                            model = modelMeta,
                                        )
                                        ModelModalityTag(
                                            model = modelMeta,
                                        )
                                        ModelAbilityTag(
                                            model = modelMeta,
                                        )
                                        ModelPrivacyTag(
                                            model = modelMeta,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val selectedModel = selectedModels.firstOrNull { model -> modelsReferToSameApiModel(model, it) }
                                        if (selectedModel != null) {
                                            // 从selectedModels中计算出要删除的model，因为删除需要id匹配，而不是ModelId
                                            onModelDeselected(selectedModel)
                                        } else {
                                            onModelSelected(resolveProviderModel(modelMetadataResolver, parentProvider, it))
                                        }
                                    }
                                ) {
                                    ModelSelectionCircle(
                                        selected = selectedModels.any { model -> modelsReferToSameApiModel(model, it) }
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = filterText,
                    onValueChange = {
                        filterText = it
                    },
                    label = { Text(stringResource(R.string.setting_provider_page_filter_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(stringResource(R.string.setting_provider_page_filter_example))
                    },
                    singleLine = true,
                    shape = me.rerere.rikkahub.ui.theme.AppShapes.SearchField,
                )
            }
        }
    }
    BadgedBox(
        badge = {
            if (models.isNotEmpty()) {
                Badge {
                    Text(models.size.toString())
                }
            }
        }
    ) {
        IconButton(
            onClick = {
                showModal = true
            }
        ) {
            Icon(Icons.Rounded.Widgets, null)
        }
    }
}

private data class ProbedModelCapabilities(
    val inputModalities: List<Modality>,
    val outputModalities: List<Modality>,
    val abilities: List<ModelAbility>,
)

private const val CAPABILITY_PROBE_TOOL_NAME = "lastchat_capability_probe_tool"
private const val CAPABILITY_PROBE_IMAGE_DATA_URI =
    "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aF9sAAAAASUVORK5CYII="

private suspend fun probeModelCapabilities(
    providerManager: ProviderManager,
    provider: ProviderSetting,
    model: Model,
): ProbedModelCapabilities? {
    return when (provider) {
        is ProviderSetting.OpenAI -> probeModelCapabilities(
            providerInstance = providerManager.getProviderByType(provider),
            provider = provider,
            model = model,
        )

        is ProviderSetting.Google -> probeModelCapabilities(
            providerInstance = providerManager.getProviderByType(provider),
            provider = provider,
            model = model,
        )

        is ProviderSetting.Claude -> probeModelCapabilities(
            providerInstance = providerManager.getProviderByType(provider),
            provider = provider,
            model = model,
        )

        is ProviderSetting.ComfyUI -> null
        is ProviderSetting.LiteRtLocal -> null
    }
}

private suspend fun <T : ProviderSetting> probeModelCapabilities(
    providerInstance: Provider<T>,
    provider: T,
    model: Model,
): ProbedModelCapabilities? {
    val apiModel = runCatching { providerInstance.listModels(provider).findExactModel(model.modelId) }
        .getOrNull()

    ensureModelResponds(
        providerInstance = providerInstance,
        provider = provider,
        model = model,
    )

    val supportsVisionInput = apiModel?.inputModalities?.contains(Modality.IMAGE) == true ||
        runCatching {
            probeVisionInputSupport(
                providerInstance = providerInstance,
                provider = provider,
                model = model,
            )
        }.getOrDefault(false)

    val supportsToolCalling = apiModel?.abilities?.contains(ModelAbility.TOOL) == true ||
        runCatching {
            probeToolSupport(
                providerInstance = providerInstance,
                provider = provider,
                model = model,
            )
        }.getOrDefault(false)

    val supportsReasoning = apiModel?.abilities?.contains(ModelAbility.REASONING) == true ||
        runCatching {
            probeReasoningSupport(
                providerInstance = providerInstance,
                provider = provider,
                model = model,
            )
        }.getOrDefault(false)

    val hasExternalSignal = apiModel != null || supportsVisionInput || supportsToolCalling || supportsReasoning
    if (!hasExternalSignal) {
        return null
    }

    val inputModalities = linkedSetOf<Modality>().apply {
        addAll(model.inputModalities.ifEmpty { listOf(Modality.TEXT) })
        add(Modality.TEXT)
        addAll(apiModel?.inputModalities.orEmpty())
        if (supportsVisionInput) {
            add(Modality.IMAGE)
        }
    }.toList()

    val outputModalities = linkedSetOf<Modality>().apply {
        addAll(model.outputModalities.ifEmpty { listOf(Modality.TEXT) })
        add(Modality.TEXT)
        addAll(apiModel?.outputModalities.orEmpty())
    }.toList()

    val abilities = linkedSetOf<ModelAbility>().apply {
        addAll(model.abilities)
        addAll(apiModel?.abilities.orEmpty())
        if (supportsToolCalling) {
            add(ModelAbility.TOOL)
        }
        if (supportsReasoning) {
            add(ModelAbility.REASONING)
        }
    }.toList()

    return ProbedModelCapabilities(
        inputModalities = inputModalities,
        outputModalities = outputModalities,
        abilities = abilities,
    )
}

private suspend fun <T : ProviderSetting> ensureModelResponds(
    providerInstance: Provider<T>,
    provider: T,
    model: Model,
) {
    providerInstance.generateText(
        providerSetting = provider,
        messages = listOf(UIMessage.user("Reply with OK only.")),
        params = TextGenerationParams(
            model = model.copy(abilities = emptyList()),
            maxTokens = 8,
            thinkingBudget = 0,
            customHeaders = model.customHeaders,
            customBody = model.customBodies,
        ),
    )
}

private suspend fun <T : ProviderSetting> probeToolSupport(
    providerInstance: Provider<T>,
    provider: T,
    model: Model,
): Boolean {
    val response = providerInstance.generateText(
        providerSetting = provider,
        messages = listOf(
            UIMessage.system("You are testing tool support. Call the provided tool immediately and do not answer with plain text."),
            UIMessage.user("Call the capability probe tool now."),
        ),
        params = TextGenerationParams(
            model = model.copy(
                abilities = (model.abilities + ModelAbility.TOOL).distinct(),
            ),
            maxTokens = 32,
            tools = listOf(
                Tool(
                    name = CAPABILITY_PROBE_TOOL_NAME,
                    description = "Simple capability probe tool.",
                    parameters = {
                        InputSchema.Obj(
                            properties = JsonObject(emptyMap()),
                            required = emptyList(),
                        )
                    },
                    execute = { JsonNull },
                )
            ),
            thinkingBudget = 0,
            customHeaders = model.customHeaders,
            customBody = model.customBodies + buildToolProbeCustomBodies(provider),
        ),
    )

    return response.primaryMessage()
        ?.parts
        ?.filterIsInstance<UIMessagePart.ToolCall>()
        ?.any { it.toolName == CAPABILITY_PROBE_TOOL_NAME }
        ?: false
}

private suspend fun <T : ProviderSetting> probeReasoningSupport(
    providerInstance: Provider<T>,
    provider: T,
    model: Model,
): Boolean {
    val response = providerInstance.generateText(
        providerSetting = provider,
        messages = listOf(UIMessage.user("Reply with the single word OK.")),
        params = TextGenerationParams(
            model = model.copy(
                abilities = (model.abilities + ModelAbility.REASONING).distinct(),
            ),
            maxTokens = 32,
            thinkingBudget = ReasoningLevel.LOW.budgetTokens,
            customHeaders = model.customHeaders,
            customBody = model.customBodies,
        ),
    )

    return response.primaryMessage()
        ?.parts
        ?.any { part ->
            part is UIMessagePart.Reasoning && part.reasoning.isNotBlank()
        }
        ?: false
}

private suspend fun <T : ProviderSetting> probeVisionInputSupport(
    providerInstance: Provider<T>,
    provider: T,
    model: Model,
): Boolean {
    providerInstance.generateText(
        providerSetting = provider,
        messages = listOf(
            UIMessage(
                role = me.rerere.ai.core.MessageRole.USER,
                parts = listOf(
                    UIMessagePart.Text("Reply with OK only."),
                    UIMessagePart.Image(CAPABILITY_PROBE_IMAGE_DATA_URI),
                ),
            )
        ),
        params = TextGenerationParams(
            model = model,
            maxTokens = 8,
            thinkingBudget = 0,
            customHeaders = model.customHeaders,
            customBody = model.customBodies,
        ),
    )

    return true
}

private fun List<Model>.findExactModel(modelId: String): Model? {
    return firstOrNull { it.modelId == modelId }
        ?: firstOrNull { it.modelId.equals(modelId, ignoreCase = true) }
}

private fun MessageChunk.primaryMessage() = choices.firstOrNull()?.message ?: choices.firstOrNull()?.delta

private fun buildToolProbeCustomBodies(provider: ProviderSetting): List<CustomBody> {
    return when (provider) {
        is ProviderSetting.OpenAI -> listOf(
            CustomBody(
                key = "tool_choice",
                value = JsonPrimitive("required"),
            )
        )

        is ProviderSetting.Claude -> listOf(
            CustomBody(
                key = "tool_choice",
                value = buildJsonObject {
                    put("type", "any")
                },
            )
        )

        is ProviderSetting.Google -> listOf(
            CustomBody(
                key = "toolConfig",
                value = buildJsonObject {
                    put("functionCallingConfig", buildJsonObject {
                        put("mode", "ANY")
                    })
                },
            )
        )

        is ProviderSetting.ComfyUI -> emptyList()
        is ProviderSetting.LiteRtLocal -> emptyList()
    }
}

@Composable
private fun ModelCapabilityProbeButton(
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && !isLoading && isPressed) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f),
        label = "probeCapabilityScale",
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = {
                haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop)
                onClick()
            },
            enabled = enabled && !isLoading,
            shape = me.rerere.rikkahub.ui.theme.AppShapes.ButtonPill,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NetworkCheck,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(
                        if (isLoading) {
                            R.string.setting_provider_page_probe_capabilities_loading
                        } else {
                            R.string.setting_provider_page_probe_capabilities
                        }
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }

        if (isLoading) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.setting_provider_page_probe_capabilities_progress),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ModelContextLimits(
    model: Model,
    onModelChange: (Model) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DebouncedTextField(
            value = model.contextWindowTokens?.toString().orEmpty(),
            onValueChange = { value ->
                val manualLimit = value.toIntOrNull()?.takeIf { it > 0 }
                onModelChange(
                    model.copy(
                        contextWindowTokens = manualLimit,
                        maxInputTokens = null,
                        maxOutputTokens = null,
                        contextLimitSource = ContextLimitSource.MANUAL.takeIf { manualLimit != null },
                    )
                )
            },
            stateKey = "context_window_${model.id}",
            label = stringResource(R.string.setting_provider_page_context_window),
            placeholder = stringResource(R.string.setting_provider_page_optional_number),
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (Modality.IMAGE in model.inputModalities) {
            DebouncedTextField(
                value = model.maxImagesInContext?.toString().orEmpty(),
                onValueChange = { value ->
                    onModelChange(model.copy(maxImagesInContext = value.toIntOrNull()?.takeIf { it > 0 }))
                },
                stateKey = "max_context_images_${model.id}",
                label = stringResource(R.string.setting_provider_page_max_context_images),
                placeholder = stringResource(R.string.setting_provider_page_optional_number),
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

}

@Composable
private fun BackendModelToggle(
    backend: Boolean,
    onBackendChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                stringResource(R.string.setting_provider_page_backend_model),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                stringResource(R.string.setting_provider_page_backend_model_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HapticSwitch(
            checked = backend,
            onCheckedChange = onBackendChange
        )
    }
}

@Composable
private fun ModelTypeSelector(
    selectedType: ModelType,
    onTypeSelected: (ModelType) -> Unit
) {
    Text(
        stringResource(R.string.setting_provider_page_model_type),
        style = MaterialTheme.typography.titleSmall
    )
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        ModelType.entries.forEachIndexed { index, type ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index, ModelType.entries.size),
                label = {
                    Text(
                        text = stringResource(
                            when (type) {
                                ModelType.CHAT -> R.string.setting_provider_page_chat_model
                                ModelType.EMBEDDING -> R.string.setting_provider_page_embedding_model
                                ModelType.IMAGE -> R.string.setting_provider_page_image_model
                                ModelType.STT -> R.string.setting_provider_page_stt_model
                            }
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 8.sp,
                            maxFontSize = 14.sp,
                            stepSize = 1.sp
                        )
                    )
                },
                selected = selectedType == type,
                onClick = { onTypeSelected(type) }
            )
        }
    }
}

@Composable
private fun ImageGenerationMethodSelector(
    selectedMethod: ImageGenerationMethod?,
    onMethodSelected: (ImageGenerationMethod) -> Unit,
    supportsImageInput: Boolean = false,
    onImageInputChanged: (Boolean) -> Unit = {}
) {
    Text(
        stringResource(R.string.setting_provider_page_image_method),
        style = MaterialTheme.typography.titleSmall
    )
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth()
    ) {
        ImageGenerationMethod.entries.forEachIndexed { index, method ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index, ImageGenerationMethod.entries.size),
                label = {
                    Text(
                        text = stringResource(
                            when (method) {
                                ImageGenerationMethod.DIFFUSION -> R.string.setting_provider_page_image_method_diffusion
                                ImageGenerationMethod.MULTIMODAL -> R.string.setting_provider_page_image_method_multimodal
                            }
                        )
                    )
                },
                selected = selectedMethod == method,
                onClick = { onMethodSelected(method) }
            )
        }
    }

    // Image input toggle (for image-to-image generation)
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.setting_provider_page_image_input),
            style = MaterialTheme.typography.bodyMedium
        )
        HapticSwitch(
            checked = supportsImageInput,
            onCheckedChange = onImageInputChanged
        )
    }
}

@Composable
private fun ModelModalitySelector(
    model: Model,
    inputModalities: List<Modality>,
    onUpdateInputModalities: (List<Modality>) -> Unit,
    outputModalities: List<Modality>,
    onUpdateOutputModalities: (List<Modality>) -> Unit
) {
    if (model.type == ModelType.CHAT) {
        val selectableInputModalities = Modality.entries.filter { it != Modality.AUDIO }
        val selectableOutputModalities = Modality.entries.filter { it != Modality.AUDIO }

        Text(
            stringResource(R.string.setting_provider_page_input_modality),
            style = MaterialTheme.typography.titleSmall
        )
        MultiChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
        ) {
            selectableInputModalities.forEachIndexed { index, modality ->
                SegmentedButton(
                    checked = modality in inputModalities,
                    shape = SegmentedButtonDefaults.itemShape(index, selectableInputModalities.size),
                    onCheckedChange = {
                        if (it) {
                            onUpdateInputModalities(inputModalities + modality)
                        } else {
                            onUpdateInputModalities(inputModalities - modality)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(
                            when (modality) {
                                Modality.TEXT -> R.string.setting_provider_page_text
                                Modality.IMAGE -> R.string.setting_provider_page_image
                                Modality.AUDIO -> R.string.setting_provider_page_audio
                            }
                        )
                    )
                }
            }
        }

        Text(
            stringResource(R.string.setting_provider_page_output_modality),
            style = MaterialTheme.typography.titleSmall
        )
        MultiChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth(),
        ) {
            selectableOutputModalities.forEachIndexed { index, modality ->
                SegmentedButton(
                    checked = modality in outputModalities,
                    shape = SegmentedButtonDefaults.itemShape(index, selectableOutputModalities.size),
                    onCheckedChange = {
                        if (it) {
                            onUpdateOutputModalities(outputModalities + modality)
                        } else {
                            onUpdateOutputModalities(outputModalities - modality)
                        }
                    }
                ) {
                    Text(
                        text = stringResource(
                            when (modality) {
                                Modality.TEXT -> R.string.setting_provider_page_text
                                Modality.IMAGE -> R.string.setting_provider_page_image
                                Modality.AUDIO -> R.string.setting_provider_page_audio
                            }
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ModalAbilitySelector(
    abilities: List<ModelAbility>,
    onUpdateAbilities: (List<ModelAbility>) -> Unit
) {
    Text(
        stringResource(R.string.setting_provider_page_abilities),
        style = MaterialTheme.typography.titleSmall
    )
    MultiChoiceSegmentedButtonRow(
        modifier = Modifier.fillMaxWidth(),
    ) {
        ModelAbility.entries.forEachIndexed { index, ability ->
            SegmentedButton(
                checked = ability in abilities,
                shape = SegmentedButtonDefaults.itemShape(index, ModelAbility.entries.size),
                onCheckedChange = {
                    if (it) {
                        onUpdateAbilities(abilities + ability)
                    } else {
                        onUpdateAbilities(abilities - ability)
                    }
                },
                label = {
                    Text(
                        text = stringResource(
                            when (ability) {
                                ModelAbility.TOOL -> R.string.setting_provider_page_tool
                                ModelAbility.REASONING -> R.string.setting_provider_page_reasoning
                            }
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun LocalLiteRtModelIdentitySheet(
    model: Model,
    onModelChange: (Model) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    parentProvider: ProviderSetting,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val extension = iconFileExtension(context, uri)
            val copiedUri = withContext(Dispatchers.IO) {
                ImageUtils.copyImageToInternalStorage(
                    context = context,
                    sourceUri = uri,
                    fileName = "model_icon_${model.id}.$extension",
                )
            }
            copiedUri?.let { iconUri ->
                onModelChange(model.copy(customIconUri = iconUri.toString()))
            }
        }
    }

    ModalBottomSheet(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        scope.launch {
                            sheetState.hide()
                            onDismiss()
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(Icons.Rounded.Close, null)
                }
                Text(
                    text = stringResource(R.string.local_llm_edit_identity_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CustomIconSelector(
                    customIconUri = model.customIconUri,
                    onPickFile = {
                        imagePickerLauncher.launch(arrayOf("image/*", "image/svg+xml"))
                    },
                    onPickLobeHubIcon = { slug ->
                        onModelChange(model.copy(customIconUri = lobeHubIconUri(slug)))
                    },
                    onReset = {
                        onModelChange(model.copy(customIconUri = null))
                    },
                ) { iconModifier ->
                    ModelIcon(
                        model = model,
                        provider = parentProvider,
                        modifier = iconModifier,
                    )
                }
                OutlinedTextField(
                    value = model.displayName,
                    onValueChange = { onModelChange(model.copy(displayName = it)) },
                    label = { Text(stringResource(R.string.setting_provider_page_model_display_name)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = onConfirm,
                    enabled = model.displayName.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.confirm))
                }
            }
        }
    }
}

@Composable
private fun ModelCard(
    model: Model,
    position: ItemPosition,
    canDelete: Boolean,
    neighborOffset: Float,
    onDragProgress: (Float, Boolean) -> Unit,
    onDragEnd: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (Model) -> Unit,
    parentProvider: ProviderSetting,
    dragHandle: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val dialogState = useEditState<Model> {
        onEdit(it)
    }
    val scope = rememberCoroutineScope()


    if (dialogState.isEditing) {
        dialogState.currentState?.let { editingModel ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                onDismissRequest = {
                    dialogState.dismiss()
                },
                sheetState = sheetState,
                sheetGesturesEnabled = false,
                dragHandle = null,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.95f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    sheetState.hide()
                                    dialogState.dismiss()
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterStart)
                        ) {
                            Icon(Icons.Rounded.Close, null)
                        }
                        Text(
                            text = stringResource(R.string.setting_provider_page_edit_model),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        ModelSettingsForm(
                            model = editingModel,
                            onModelChange = { dialogState.currentState = it },
                            isEdit = true,
                            parentProvider = parentProvider
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        OutlinedButton(
                            onClick = {
                                dialogState.dismiss()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = {
                                if (editingModel.displayName.isNotBlank()) {
                                    dialogState.confirm()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.confirm))
                        }
                    }
                }
            }
        }
    }

    PhysicsSwipeToDelete(
        position = position,
        deleteEnabled = canDelete,
        neighborOffset = neighborOffset,
        onDragProgress = onDragProgress,
        onDragEnd = onDragEnd,
        onDelete = onDelete,
        modifier = modifier.fillMaxWidth()
    ) { _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(0.dp))
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                )
                .clickable {
                    dialogState.open(model.copy())
                }
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModelIcon(
                model = model,
                provider = parentProvider,
                modifier = Modifier.size(32.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (model.providerOverwrite != null) {
                        Tag(type = TagType.INFO) {
                            Text(
                                model.providerOverwrite?.let { it::class.simpleName } ?: model.providerOverwrite?.name
                                ?: "ProviderOverwrite"
                            )
                        }
                    }
                    ModelTypeTag(model = model)
                    ModelModalityTag(model = model)
                    ModelAbilityTag(model = model)
                    ModelPrivacyTag(model = model)
                }
            }
            dragHandle()
        }
    }
}

@Composable
private fun BuiltInToolsSettings(
    tools: Set<BuiltInTools>,
    onUpdateTools: (Set<BuiltInTools>) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.setting_page_built_in_tools),
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = stringResource(R.string.setting_page_built_in_tools_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val availableTools = listOf(
            BuiltInTools.Search to Pair(
                stringResource(R.string.setting_page_built_in_tools_search),
                stringResource(R.string.setting_page_built_in_tools_search_desc)
            ),
            BuiltInTools.UrlContext to Pair(
                stringResource(R.string.setting_page_built_in_tools_url_context),
                stringResource(R.string.setting_page_built_in_tools_url_context_desc)
            )
        )

        availableTools.forEach { (tool, info) ->
            val (title, description) = info
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HapticSwitch(
                        checked = tool in tools,
                        onCheckedChange = { checked ->
                            if (checked) {
                                onUpdateTools(tools + tool)
                            } else {
                                onUpdateTools(tools - tool)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderOverrideSettings(
    providerOverride: ProviderSetting?,
    onUpdateProviderOverride: (ProviderSetting?) -> Unit,
    parentProvider: ProviderSetting?
) {
    var showProviderConfig by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ProviderSetting?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.setting_provider_page_provider_override),
            style = MaterialTheme.typography.titleSmall
        )

        Text(
            text = stringResource(R.string.setting_provider_page_provider_override_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (providerOverride != null) {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = me.rerere.rikkahub.ui.theme.AppShapes.CardLarge,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProviderIcon(
                            provider = providerOverride,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "${providerOverride.name} (Override)",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                editingProvider = providerOverride
                                showProviderConfig = true
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.a11y_edit_provider_override)
                            )
                        }
                        IconButton(
                            onClick = {
                                onUpdateProviderOverride(null)
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.a11y_remove_provider_override)
                            )
                        }
                    }
                }
            }
        } else {
            Button(
                onClick = {
                    editingProvider = parentProvider?.copyProvider(
                        id = Uuid.random(),
                        builtIn = false,
                        models = emptyList(), // 这里必须设置为空，不然会导致循环依赖JSON
                    )
                    showProviderConfig = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.setting_provider_page_add_provider_override))
            }
        }

        // Provider configuration modal
        if (showProviderConfig && editingProvider != null) {
            ModalBottomSheet(
containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                onDismissRequest = {
                    showProviderConfig = false
                    editingProvider = null
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                var internalProvider by remember(editingProvider) { mutableStateOf(editingProvider!!) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.9f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.setting_provider_page_configure_provider_override),
                        style = MaterialTheme.typography.titleLarge,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProviderConfigure(
                            provider = internalProvider,
                            onEdit = { internalProvider = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        TextButton(
                            onClick = {
                                showProviderConfig = false
                                editingProvider = null
                            },
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        TextButton(
                            onClick = {
                                onUpdateProviderOverride(internalProvider)
                                showProviderConfig = false
                                editingProvider = null
                            },
                        ) {
                            Text(stringResource(R.string.setting_provider_page_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelSttOptionsForm(
    sttOptions: me.rerere.ai.provider.SttOptions?,
    onUpdate: (me.rerere.ai.provider.SttOptions) -> Unit
) {
    val options = sttOptions ?: me.rerere.ai.provider.SttOptions()
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = options.language,
            onValueChange = { onUpdate(options.copy(language = it)) },
            label = { Text(stringResource(R.string.setting_provider_page_stt_language)) },
            supportingText = { Text(stringResource(R.string.setting_provider_page_stt_language_desc)) },
            modifier = Modifier.fillMaxWidth(),
            shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
        )
        OutlinedTextField(
            value = options.prompt,
            onValueChange = { onUpdate(options.copy(prompt = it)) },
            label = { Text(stringResource(R.string.setting_provider_page_stt_prompt)) },
            supportingText = { Text(stringResource(R.string.setting_provider_page_stt_prompt_desc)) },
            modifier = Modifier.fillMaxWidth(),
            shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
        )
        OutlinedTextField(
            value = options.responseFormat,
            onValueChange = { onUpdate(options.copy(responseFormat = it)) },
            label = { Text(stringResource(R.string.setting_provider_page_stt_response_format)) },
            supportingText = { Text(stringResource(R.string.setting_provider_page_stt_response_format_desc)) },
            modifier = Modifier.fillMaxWidth(),
            shape = me.rerere.rikkahub.ui.theme.AppShapes.InputField,
        )
    }
}
