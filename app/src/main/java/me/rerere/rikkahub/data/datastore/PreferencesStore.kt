package me.rerere.rikkahub.data.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.core.IOException
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.withComfyDefaults
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.ai.transformers.MessageTemplateCache
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_LEARNING_MODE_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_OCR_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_SUGGESTION_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_TITLE_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_TRANSLATION_PROMPT
import me.rerere.rikkahub.data.ai.prompts.normalizeSuggestionPrompt
import me.rerere.rikkahub.data.datastore.migration.PreferenceStoreV1Migration
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.ChatStorageSettings
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.Mode
import me.rerere.rikkahub.data.model.Skill
import me.rerere.rikkahub.data.model.Tag
import me.rerere.rikkahub.data.model.AssistantOverlayConfig
import me.rerere.rikkahub.data.model.TextSelectionConfig
import me.rerere.rikkahub.ui.theme.PresetThemes
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.toMutableStateFlow
import me.rerere.search.SearchCommonOptions
import me.rerere.search.SearchServiceOptions
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.withDefaultVoices
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.uuid.Uuid

private const val TAG = "PreferencesStore"

private val Context.settingsStore by preferencesDataStore(
    name = "settings",
    produceMigrations = { context ->
        listOf(
            PreferenceStoreV1Migration()
        )
    }
)

class SettingsStore(
    context: Context,
    scope: AppScope,
    private val quickCache: QuickSettingsCache,
    private val secretKeyManager: SecretKeyManager,
    private val writeDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO,
) : KoinComponent {
    companion object {
        // 版本号
        val VERSION = intPreferencesKey("data_version")

        // UI设置
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SETUP_COMPLETED = booleanPreferencesKey("setup_completed")
        val STORE_REVISION = androidx.datastore.preferences.core.longPreferencesKey("settings_store_revision")
        val THEME_ID = stringPreferencesKey("theme_id")
        val DISPLAY_SETTING = stringPreferencesKey("display_setting")
        val DEVELOPER_MODE = booleanPreferencesKey("developer_mode")
        val ENABLE_RAG_LOGGING = booleanPreferencesKey("enable_rag_logging")

        // 模型选择
        val ENABLE_WEB_SEARCH = booleanPreferencesKey("enable_web_search")
        val FAVORITE_MODELS = stringPreferencesKey("favorite_models")
        val SELECT_MODEL = stringPreferencesKey("chat_model")
        val TITLE_MODEL = stringPreferencesKey("title_model")
        val TITLE_THINKING_BUDGET = intPreferencesKey("title_thinking_budget")
        val SUMMARIZER_MODEL = stringPreferencesKey("summarizer_model")
        val BACKGROUND_MODEL = stringPreferencesKey("background_model")
        val SUMMARIZER_THINKING_BUDGET = intPreferencesKey("summarizer_thinking_budget")
        val SUBAGENT_MODEL = stringPreferencesKey("subagent_model")
        val SUBAGENT_THINKING_BUDGET = intPreferencesKey("subagent_thinking_budget")
        val STUDIO_ENHANCE_MODEL = stringPreferencesKey("studio_enhance_model")
        val TRANSLATE_MODEL = stringPreferencesKey("translate_model")
        val SUGGESTION_MODEL = stringPreferencesKey("suggestion_model")
        val SUGGESTION_THINKING_BUDGET = intPreferencesKey("suggestion_thinking_budget")
        val IMAGE_GENERATION_MODEL = stringPreferencesKey("image_generation_model")
        val TITLE_PROMPT = stringPreferencesKey("title_prompt")
        val TRANSLATION_PROMPT = stringPreferencesKey("translation_prompt")
        val SUGGESTION_PROMPT = stringPreferencesKey("suggestion_prompt")
        val LEARNING_MODE_PROMPT = stringPreferencesKey("learning_mode_prompt")
        val OCR_MODEL = stringPreferencesKey("ocr_model")
        val OCR_THINKING_BUDGET = intPreferencesKey("ocr_thinking_budget")
        val OCR_PROMPT = stringPreferencesKey("ocr_prompt")
        val EMBEDDING_MODEL = stringPreferencesKey("embedding_model")

        // 提供商
        val PROVIDERS = stringPreferencesKey("providers")

        // 助手
        val SELECT_ASSISTANT = stringPreferencesKey("select_assistant")
        val ASSISTANTS = stringPreferencesKey("assistants")
        val ASSISTANT_TAGS = stringPreferencesKey("assistant_tags")
        val PROVIDER_TAGS = stringPreferencesKey("provider_tags")
        val RECENTLY_USED_ASSISTANTS = stringPreferencesKey("recently_used_assistants")

        // 搜索
        val SEARCH_SERVICES = stringPreferencesKey("search_services")
        val SEARCH_COMMON = stringPreferencesKey("search_common")
        val SEARCH_SELECTED = intPreferencesKey("search_selected")

        // MCP
        val MCP_SERVERS = stringPreferencesKey("mcp_servers")

        // WebDAV
        val WEBDAV_CONFIG = stringPreferencesKey("webdav_config")

        // TTS
        val TTS_PROVIDERS = stringPreferencesKey("tts_providers")
        val SELECTED_TTS_PROVIDER = stringPreferencesKey("selected_tts_provider")
        val SELECTED_TTS_VOICE = stringPreferencesKey("selected_tts_voice")
        val TTS_AUTOPLAY_MODE = stringPreferencesKey("tts_autoplay_mode")

        // STT
        val STT_MODEL = stringPreferencesKey("stt_model")
        val STT_THINKING_BUDGET = intPreferencesKey("stt_thinking_budget")
        val STT_PROMPT = stringPreferencesKey("stt_prompt")

        // Web Server
        val WEB_SERVER_ENABLED = booleanPreferencesKey("web_server_enabled")
        val WEB_SERVER_PORT = intPreferencesKey("web_server_port")
        val WEB_SERVER_JWT_ENABLED = booleanPreferencesKey("web_server_jwt_enabled")
        val WEB_SERVER_ACCESS_PASSWORD = stringPreferencesKey("web_server_access_password")
        val WEB_SERVER_BACKGROUND_SETUP_SHOWN = booleanPreferencesKey("web_server_background_setup_shown")

        // Prompt Injections
        val MODES = stringPreferencesKey("modes")
        val LOREBOOKS = stringPreferencesKey("lorebooks")
        val SKILLS = stringPreferencesKey("skills")
        val INSTRUCTIONS = stringPreferencesKey("instructions")
        val ADDITIONAL_CONTEXTS = stringPreferencesKey("additional_contexts")
        val CHAT_STORAGE = stringPreferencesKey("chat_storage")

        // Android Integration
        val TEXT_SELECTION_CONFIG = stringPreferencesKey("text_selection_config")
        val ASSISTANT_OVERLAY_CONFIG = stringPreferencesKey("assistant_overlay_config")

        // Voice Memos & Smart Mic
        val ENABLE_VOICE_MEMOS_MEMORY_BRIDGE = booleanPreferencesKey("enable_voice_memos_memory_bridge")
        val ENABLE_STUDIO_HUB_BRIDGE = booleanPreferencesKey("enable_studio_hub_bridge")
        val STUDIO_APPEARANCE = stringPreferencesKey("studio_appearance")
        val SMART_MIC_PROFILES = stringPreferencesKey("smart_mic_profiles")
        val SELECTED_SMART_MIC_PROFILE = stringPreferencesKey("selected_smart_mic_profile")

        // TMDB
        val TMDB_SETTING = stringPreferencesKey("tmdb_setting")

        // Browser
        val BROWSER_SETTING = stringPreferencesKey("browser_setting")

        // Security & AppLock
        val SECURITY_SETTINGS = stringPreferencesKey("security_settings")

        // Local Models
        val DEVICE_PERFORMANCE_PROFILE = stringPreferencesKey("device_performance_profile")
    }

    private val dataStore = context.settingsStore

    // One-time migration flags
    private var hasPersistedLegacyModeMigration = false
    private var hasPersistedLegacySummarizerMigration = false
    private var hasPersistedGenericalAvatarMigration = false

    val settingsFlowRaw = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }.map { preferences ->
            runCatching {
                val decodedAssistants = decodePreferenceList<Assistant>(preferences[ASSISTANTS]) ?: emptyList()
                val baseInst: List<me.rerere.rikkahub.data.model.InstructionItem> =
                    decodePreferenceList(preferences[INSTRUCTIONS]) ?: emptyList()
                val legacyAc: List<me.rerere.rikkahub.data.model.AdditionalContext> =
                    decodePreferenceList(preferences[ADDITIONAL_CONTEXTS]) ?: emptyList()
                val existingInstIds = baseInst.map { it.id }.toSet()
                val migratedAc = legacyAc.filter { it.id !in existingInstIds && it.prompt.isNotBlank() }
                val unifiedInstructions = if (migratedAc.isEmpty()) {
                    baseInst
                } else {
                    baseInst + migratedAc.map { ctx ->
                        me.rerere.rikkahub.data.model.InstructionItem(
                            id = ctx.id,
                            name = ctx.name,
                            content = ctx.prompt,
                            enabled = ctx.enabled,
                            injectionPosition = ctx.injectionPosition,
                            depth = ctx.depth,
                            attachments = ctx.attachments,
                        )
                    }
                }
                val scopedAssistants = if (migratedAc.isEmpty()) {
                    decodedAssistants
                } else {
                    decodedAssistants.map { assistant ->
                        val addedIds = mutableSetOf<Uuid>()
                        val excludedIds = mutableSetOf<Uuid>()
                        migratedAc.forEach { ctx ->
                            val matches = if (ctx.allAssistants) {
                                assistant.id !in ctx.excludedAssistantIds
                            } else {
                                assistant.id in ctx.assistantIds
                            }
                            if (matches) addedIds.add(ctx.id) else excludedIds.add(ctx.id)
                        }
                        if (addedIds.isEmpty() && excludedIds.isEmpty()) assistant
                        else assistant.copy(
                            enabledInstructionIds = assistant.enabledInstructionIds + addedIds - excludedIds,
                            excludedInstructionIds = assistant.excludedInstructionIds + excludedIds - addedIds,
                        )
                    }
                }
                Settings(
                    storeRevision = preferences[STORE_REVISION] ?: 0L,
                    setupCompleted = preferences[SETUP_COMPLETED] == true,
                    enableWebSearch = preferences[ENABLE_WEB_SEARCH] == true,
                    favoriteModels = decodePreferenceList(preferences[FAVORITE_MODELS]) ?: emptyList(),
                    chatModelId = decodeUuid(preferences[SELECT_MODEL], GEMINI_2_5_FLASH_ID),
                    titleModelId = decodeUuid(preferences[TITLE_MODEL], GEMINI_2_5_FLASH_ID),
                    titleThinkingBudget = preferences[TITLE_THINKING_BUDGET] ?: 0,
                    summarizerModelId = decodeUuidOrNull(preferences[SUMMARIZER_MODEL]),
                    backgroundModelId = decodeUuidOrNull(preferences[BACKGROUND_MODEL]),
                    summarizerThinkingBudget = preferences[SUMMARIZER_THINKING_BUDGET] ?: 0,
                    subagentModelId = decodeUuidOrNull(preferences[SUBAGENT_MODEL]),
                    subagentThinkingBudget = preferences[SUBAGENT_THINKING_BUDGET] ?: 0,
                    studioEnhanceModelId = decodeUuidOrNull(preferences[STUDIO_ENHANCE_MODEL]),
                    translateModeId = decodeUuid(preferences[TRANSLATE_MODEL], GEMINI_2_5_FLASH_ID),
                    suggestionModelId = decodeUuid(preferences[SUGGESTION_MODEL], GEMINI_2_5_FLASH_ID),
                    suggestionThinkingBudget = preferences[SUGGESTION_THINKING_BUDGET] ?: 0,
                    imageGenerationModelId = decodeUuidOrNull(preferences[IMAGE_GENERATION_MODEL])
                        ?: Uuid.random(),
                    titlePrompt = preferences[TITLE_PROMPT] ?: DEFAULT_TITLE_PROMPT,
                    translatePrompt = preferences[TRANSLATION_PROMPT] ?: DEFAULT_TRANSLATION_PROMPT,
                    suggestionPrompt = normalizeSuggestionPrompt(
                        preferences[SUGGESTION_PROMPT] ?: DEFAULT_SUGGESTION_PROMPT
                    ),
                    learningModePrompt = preferences[LEARNING_MODE_PROMPT] ?: DEFAULT_LEARNING_MODE_PROMPT,
                    ocrModelId = decodeUuidOrNull(preferences[OCR_MODEL]) ?: Uuid.random(),
                    ocrThinkingBudget = preferences[OCR_THINKING_BUDGET] ?: 0,
                    ocrPrompt = preferences[OCR_PROMPT] ?: DEFAULT_OCR_PROMPT,
                    embeddingModelId = decodeUuidOrNull(preferences[EMBEDDING_MODEL]) ?: Uuid.random(),
                    assistantId = decodeUuid(preferences[SELECT_ASSISTANT], DEFAULT_ASSISTANT_ID),
                    assistantTags = decodePreferenceList(preferences[ASSISTANT_TAGS]) ?: emptyList(),
                    providerTags = decodePreferenceList(preferences[PROVIDER_TAGS]) ?: emptyList(),
                    providers = decodePreferenceList<ProviderSetting>(preferences[PROVIDERS]) ?: emptyList(),
                    assistants = scopedAssistants,
                    recentlyUsedAssistants = decodePreferenceList(preferences[RECENTLY_USED_ASSISTANTS])
                        ?: emptyList(),
                    dynamicColor = preferences[DYNAMIC_COLOR] != false,
                    themeId = preferences[THEME_ID] ?: PresetThemes[0].id,
                    developerMode = preferences[DEVELOPER_MODE] == true,
                    enableRagLogging = preferences[ENABLE_RAG_LOGGING] == true,
                    displaySetting = decodePreferenceValue(
                        preferences[DISPLAY_SETTING],
                        DisplaySetting(),
                    ).normalizeFontSettings(),
                    searchServices = decodePreferenceList<SearchServiceOptions>(preferences[SEARCH_SERVICES])
                        ?: listOf(SearchServiceOptions.DEFAULT),
                    searchCommonOptions = decodePreferenceValue(
                        preferences[SEARCH_COMMON],
                        SearchCommonOptions(),
                    ),
                    searchServiceSelected = preferences[SEARCH_SELECTED] ?: 0,
                    mcpServers = decodePreferenceList(preferences[MCP_SERVERS]) ?: emptyList(),
                    webDavConfig = decodePreferenceValue(preferences[WEBDAV_CONFIG], WebDavConfig()),
                    ttsProviders = decodePreferenceList<TTSProviderSetting>(preferences[TTS_PROVIDERS])
                        ?: DEFAULT_TTS_PROVIDERS,
                    selectedTTSProviderId = decodeUuid(
                        preferences[SELECTED_TTS_PROVIDER],
                        DEFAULT_SYSTEM_TTS_ID,
                    ),
                    selectedTTSVoiceId = decodeUuid(
                        preferences[SELECTED_TTS_VOICE],
                        DEFAULT_SYSTEM_TTS_VOICE_ID,
                    ),
                    ttsAutoplayMode = decodePreferenceValue(
                        preferences[TTS_AUTOPLAY_MODE],
                        TtsAutoplayMode.OFF,
                    ),
                    sttModelId = decodeUuidOrNull(preferences[STT_MODEL]),
                    sttThinkingBudget = preferences[STT_THINKING_BUDGET] ?: 0,
                    sttPrompt = preferences[STT_PROMPT] ?: me.rerere.rikkahub.data.ai.prompts.DEFAULT_STT_PROMPT,
                    webServerEnabled = preferences[WEB_SERVER_ENABLED] == true,
                    webServerPort = preferences[WEB_SERVER_PORT] ?: 8080,
                    webServerJwtEnabled = preferences[WEB_SERVER_JWT_ENABLED] == true,
                    webServerAccessPassword = preferences[WEB_SERVER_ACCESS_PASSWORD] ?: "",
                    webServerBackgroundSetupShown = preferences[WEB_SERVER_BACKGROUND_SETUP_SHOWN] == true,
                    modes = decodePreferenceList(preferences[MODES]) ?: emptyList(),
                    lorebooks = decodePreferenceList(preferences[LOREBOOKS]) ?: emptyList(),
                    skills = decodePreferenceList(preferences[SKILLS]) ?: emptyList(),
                    instructions = unifiedInstructions,
                    additionalContexts = emptyList(),
                    chatStorage = decodePreferenceValue(
                        preferences[CHAT_STORAGE],
                        ChatStorageSettings(),
                    ),
                    textSelectionConfig = decodePreferenceValue(
                        preferences[TEXT_SELECTION_CONFIG],
                        TextSelectionConfig(),
                    ),
                    assistantOverlayConfig = decodePreferenceValue(
                        preferences[ASSISTANT_OVERLAY_CONFIG],
                        AssistantOverlayConfig(),
                    ),
                    enableVoiceMemosMemoryBridge = preferences[ENABLE_VOICE_MEMOS_MEMORY_BRIDGE] ?: true,
                    enableStudioHubBridge = preferences[ENABLE_STUDIO_HUB_BRIDGE] ?: true,
                    studioAppearance = decodePreferenceValue(
                        preferences[STUDIO_APPEARANCE],
                        StudioAppearanceSettings(),
                    ),
                    smartMicProfiles = decodePreferenceList(preferences[SMART_MIC_PROFILES]) ?: DEFAULT_SMART_MIC_PROFILES,
                    selectedSmartMicProfileId = preferences[SELECTED_SMART_MIC_PROFILE] ?: "raw_dictation",
                    tmdbSetting = decodePreferenceValue(preferences[TMDB_SETTING], TmdbSetting()),
                    browserSettings = decodePreferenceValue(
                        preferences[BROWSER_SETTING],
                        BrowserSettings(),
                    ).normalized(),
                    securitySettings = decodePreferenceValue(
                        preferences[SECURITY_SETTINGS],
                        me.rerere.rikkahub.ui.pages.security.SecuritySettings(),
                    ),
                ).normalizeThemeId()
            }.getOrElse {
                Log.e(TAG, "Failed to parse settings", it)
                // init=true so SettingsStore.update will refuse to persist dummy defaults
                Settings.dummy()
            }
        }
        .map {
            var providers = it.providers
                .ifEmpty { DEFAULT_PROVIDERS }
                .toMutableList()
            providers = providers.map { provider ->
                val defaultProvider = DEFAULT_PROVIDERS.find { it.id == provider.id }
                if (defaultProvider != null) {
                    provider.copyProvider(
                        builtIn = defaultProvider.builtIn,
                    )
                } else provider
            }.toMutableList()
            val assistants = it.assistants.ifEmpty { DEFAULT_ASSISTANTS }.toMutableList()
            val ttsProviders = it.ttsProviders.map { provider ->
                val defaultVoiceId = if (provider.id == DEFAULT_SYSTEM_TTS_ID) DEFAULT_SYSTEM_TTS_VOICE_ID else null
                provider.withDefaultVoices(defaultVoiceId)
            }.toMutableList()
            val selectedTtsVoiceId = ttsProviders
                .flatMap { provider -> provider.voices }
                .firstOrNull { voice -> voice.id == it.selectedTTSVoiceId }
                ?.id
                ?: ttsProviders.find { provider -> provider.id == it.selectedTTSProviderId }
                    ?.voices
                    ?.firstOrNull()
                    ?.id
                ?: DEFAULT_SYSTEM_TTS_VOICE_ID
            it.copy(
                providers = providers,
                assistants = assistants,
                ttsProviders = ttsProviders,
                selectedTTSVoiceId = selectedTtsVoiceId,
            ).normalizeWebServerSettings().normalizeFontSettings().normalizeTtsSettings()
                .normalizeLocalProvider().normalizeAccountProviderNames().normalizeSearchServices()
                .normalizeMemorySettings().normalizeContextManagement()
        }
        .map { settings ->
            // 去重并清理无效引用
            val validMcpServerIds = settings.mcpServers.map { it.id }.toSet()
            settings.copy(
                providers = settings.providers
                    .distinctBy { it.id }
                    .map { provider ->
                    when (provider) {
                        is ProviderSetting.OpenAI -> provider.copy(
                            models = provider.models.distinctBy { model -> model.id }
                        )

                        is ProviderSetting.Google -> provider.copy(
                            models = provider.models.distinctBy { model -> model.id }
                        )

                        is ProviderSetting.Claude -> provider.copy(
                            models = provider.models.distinctBy { model -> model.id }
                        )

                        is ProviderSetting.ComfyUI -> provider.copy(
                            models = provider.models.distinctBy { model -> model.id }
                                .map { model -> model.withComfyDefaults() }
                        )

                        is ProviderSetting.LiteRtLocal -> provider.copy(
                            models = provider.models.distinctBy { model -> model.id }
                        )
                    }
                },
                assistants = settings.assistants.distinctBy { it.id }.map { assistant ->
                    assistant.copy(
                        // 过滤掉不存在的 MCP 服务器 ID
                        mcpServers = assistant.mcpServers.filter { serverId ->
                            serverId in validMcpServerIds
                        }.toSet()
                    )
                },
                ttsProviders = settings.ttsProviders.distinctBy { it.id }.map { provider ->
                    val defaultVoiceId = if (provider.id == DEFAULT_SYSTEM_TTS_ID) DEFAULT_SYSTEM_TTS_VOICE_ID else null
                    provider.copyProvider(
                        voices = provider.withDefaultVoices(defaultVoiceId).voices.distinctBy { voice -> voice.id }
                    )
                },

                selectedTTSVoiceId = settings.ttsProviders
                    .flatMap { it.voices }
                    .firstOrNull { it.id == settings.selectedTTSVoiceId }
                    ?.id
                    ?: settings.ttsProviders.find { it.id == settings.selectedTTSProviderId }
                        ?.voices
                        ?.firstOrNull()
                        ?.id
                    ?: DEFAULT_SYSTEM_TTS_VOICE_ID,
                favoriteModels = settings.favoriteModels.filter { uuid ->
                    settings.providers.flatMap { it.models }.any { it.id == uuid }
                }
            )
        }
        .map { settings ->
            val migrated = settings.migrateAssistantSummarizerToGlobal()
            if (!hasPersistedLegacySummarizerMigration) {
                hasPersistedLegacySummarizerMigration = true
                if (migrated != settings) {
                    scope.launch(Dispatchers.IO) {
                        persistLegacySummarizerMigration(migrated)
                    }
                }
            }
            migrated.normalizeFontSettings()
        }
        .map { settings ->
            val migrated = settings.migrateGenericalDefaultAvatar()
            if (!hasPersistedGenericalAvatarMigration) {
                hasPersistedGenericalAvatarMigration = true
                if (migrated != settings) {
                    scope.launch(Dispatchers.IO) {
                        persistAssistantsMigration(migrated)
                    }
                }
            }
            migrated
        }
        .map { settings ->
            val migrated = settings.migrateLegacyModesToSkills().migrateAlwaysEnabledSkillsToContext()
            if (!hasPersistedLegacyModeMigration) {
                hasPersistedLegacyModeMigration = true
                if (migrated != settings) {
                    scope.launch(Dispatchers.IO) {
                        persistLegacyModeMigration(migrated)
                    }
                }
            }
            migrated.normalizeFontSettings()
        }
        .onEach {
            get<MessageTemplateCache>().invalidateAll()
        }
        .flowOn(Dispatchers.Default)

    // Track if we've done the one-time migration
    private var hasMigratedSecrets = false

    private val settingsPipeline = settingsFlowRaw
        .distinctUntilChanged()
        .map { settings ->
            // Perform one-time migration on first settings load
            if (!hasMigratedSecrets && !settings.init) {
                hasMigratedSecrets = true
                val migratedSettings = secretKeyManager.migrateSecretsFromSettings(settings)
                if (migratedSettings != settings) {
                    // Secrets were migrated - persist the cleared plaintext back to DataStore
                    // We do this synchronously to ensure consistency
                    scope.launch(Dispatchers.IO) {
                        persistMigratedSettings(migratedSettings)
                    }
                }
                migratedSettings.normalizeFontSettings()
            } else {
                settings.normalizeFontSettings()
            }
        }
        // Hydrate secrets (populate API keys from SecureStore) so they are available in memory/UI
        .map { settings ->
            secretKeyManager.populateSecretsForExport(settings).normalizeFontSettings()
        }
        .onEach { settings -> quickCache.updateCache(settings) }

    /** The latest user intent is published synchronously; disk work never owns the UI state. */
    private val mutableSettings = MutableStateFlow(quickCache.createCachedSettings())
    val settingsFlow: StateFlow<Settings> = mutableSettings.asStateFlow()

    // This lock only protects small in-memory edits and queue insertion. Never suspend or access
    // SecureStore while holding it. All disk work uses writeMutex on IO.
    private val editLock = Any()
    private val writeMutex = Mutex()
    private var lastWrittenRevision = 0L
    private var lastPersisted: Settings? = null
    private val pendingEdits = linkedSetOf<SettingsWrite>()

    private class SettingsWrite(val transform: (Settings) -> Settings) {
        val result = kotlinx.coroutines.CompletableDeferred<Pair<Settings, Settings>>()
        var before: Settings? = null
        var after: Settings? = null
    }

    private val writeQueue = kotlinx.coroutines.channels.Channel<SettingsWrite>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private val queuedWrites = MutableStateFlow(0)

    init {
        scope.launch(writeDispatcher) {
            runCatching {
                settingsPipeline.collect { value ->
                    synchronized(editLock) {
                        lastPersisted = value
                        adoptPersistedIfFresh()
                    }
                }
            }.onFailure { Log.e(TAG, "Error while collecting settings", it) }
        }
        scope.launch(writeDispatcher) {
            for (first in writeQueue) {
                // A burst of taps/sliding/typing needs one durable snapshot, not a full-file
                // rewrite for every intermediate value. Every caller still gets its own ack.
                val batch = mutableListOf(first)
                while (true) batch += writeQueue.tryReceive().getOrNull() ?: break
                try {
                    settingsFlow.first { !it.init }
                    val edits = synchronized(editLock) {
                        batch.filter { it.after != null }
                    }
                    if (edits.isNotEmpty()) {
                        val before = edits.first().before!!
                        val after = edits.last().after!!
                        val saved = writeMutex.withLock { persistSettings(before, after) }
                        edits.forEach { edit ->
                            edit.result.complete(edit.before!! to if (edit === edits.last()) saved else edit.after!!)
                        }
                    }
                } catch (t: Throwable) {
                    batch.forEach { it.result.completeExceptionally(t) }
                    Log.e(TAG, "Queued settings write failed", t)
                } finally {
                    synchronized(editLock) {
                        pendingEdits.removeAll(batch.toSet())
                        queuedWrites.update { it - batch.size }
                        adoptPersistedIfFresh()
                    }
                }
            }
        }
    }

    /** Called under editLock; old DataStore reads can never replace a newer tap. */
    private fun adoptPersistedIfFresh() {
        val value = lastPersisted ?: return
        if (value.storeRevision < lastWrittenRevision) return
        if (settingsFlow.value.init && !value.init) {
            var current = value
            pendingEdits.forEach { edit -> current = prepareEdit(edit, current) }
            mutableSettings.value = current
        } else if (value != settingsFlow.value) {
            mutableSettings.value = value
        }
    }

    /** Apply each transform exactly once, including edits submitted before initial loading. */
    private fun prepareEdit(edit: SettingsWrite, current: Settings): Settings {
        return try {
            val changed = edit.transform(current)
            val after = if (changed.init || changed == current) current else {
                val selected = if (changed.assistantId != current.assistantId &&
                    changed.assistants.any { it.id == changed.assistantId }) {
                    changed.copy(recentlyUsedAssistants = listOf(changed.assistantId) +
                        changed.recentlyUsedAssistants.filter { it != changed.assistantId }.take(2))
                } else changed
                lastWrittenRevision = maxOf(lastWrittenRevision, current.storeRevision,
                    lastPersisted?.storeRevision ?: 0L) + 1
                selected.copy(init = false, storeRevision = lastWrittenRevision)
            }
            edit.before = current
            edit.after = after
            after
        } catch (t: Throwable) {
            edit.result.completeExceptionally(t)
            current
        }
    }

    /**
     * Applies a cheap, pure edit to the latest in-memory value before returning. Persistence is
     * ordered, coalesces bursts, and survives the calling screen. The result acknowledges disk.
     */
    fun enqueueUpdate(fn: (Settings) -> Settings): kotlinx.coroutines.Deferred<Pair<Settings, Settings>> {
        val edit = SettingsWrite(fn)
        synchronized(editLock) {
            if (!settingsFlow.value.init) {
                val before = settingsFlow.value
                val after = prepareEdit(edit, before)
                mutableSettings.value = after
                // Message templates are cached by assistant ID. A send immediately after
                // editing must see the new template, even while its disk write is pending.
                if (before.assistants != after.assistants) get<MessageTemplateCache>().invalidateAll()
            }
            if (edit.result.isCompleted) return edit.result
            pendingEdits += edit
            queuedWrites.update { it + 1 }
            check(writeQueue.trySend(edit).isSuccess) { "settings write queue closed" }
        }
        return edit.result
    }

    /** Suspends until every queued write has reached DataStore. */
    suspend fun awaitQueuedWrites() {
        queuedWrites.first { it <= 0 }
        writeMutex.withLock { }
    }

    /** For process stop: block briefly so writes queued just before backgrounding hit disk. */
    fun flushBlocking(timeoutMs: Long = 3_000L) {
        kotlinx.coroutines.runBlocking(Dispatchers.IO) {
            kotlinx.coroutines.withTimeoutOrNull(timeoutMs) { awaitQueuedWrites() }
        }
    }

    /**
     * Persist settings after migration (to clear plaintext secrets from DataStore).
     */
    private suspend fun persistMigratedSettings(settings: Settings) = writeMutex.withLock {
        if (synchronized(editLock) { settings.storeRevision < lastWrittenRevision }) return@withLock
        dataStore.edit { preferences ->
            preferences[PROVIDERS] = JsonInstant.encodeToString(settings.providers)
            preferences[WEBDAV_CONFIG] = JsonInstant.encodeToString(settings.webDavConfig)
            preferences[TTS_PROVIDERS] = JsonInstant.encodeToString(settings.ttsProviders)
        }
    }

    /**
     * Persist one-time legacy mode -> skill migration.
     */
    private suspend fun persistLegacyModeMigration(settings: Settings) = writeMutex.withLock {
        if (synchronized(editLock) { settings.storeRevision < lastWrittenRevision }) return@withLock
        dataStore.edit { preferences ->
            preferences[ASSISTANTS] = JsonInstant.encodeToString(settings.assistants)
            preferences[MODES] = JsonInstant.encodeToString(settings.modes)
            preferences[SKILLS] = JsonInstant.encodeToString(settings.skills)
            preferences[ADDITIONAL_CONTEXTS] = JsonInstant.encodeToString(settings.additionalContexts)
        }
    }

    /**
     * Persist the one-time Generical default avatar migration.
     */
    private suspend fun persistAssistantsMigration(settings: Settings) = writeMutex.withLock {
        if (synchronized(editLock) { settings.storeRevision < lastWrittenRevision }) return@withLock
        dataStore.edit { preferences ->
            preferences[ASSISTANTS] = JsonInstant.encodeToString(settings.assistants)
        }
    }

    /**
     * Persist one-time assistant summarizer -> global summarizer migration.
     */
    private suspend fun persistLegacySummarizerMigration(settings: Settings) = writeMutex.withLock {
        if (synchronized(editLock) { settings.storeRevision < lastWrittenRevision }) return@withLock
        dataStore.edit { preferences ->
            settings.summarizerModelId?.let {
                preferences[SUMMARIZER_MODEL] = it.toString()
            } ?: preferences.remove(SUMMARIZER_MODEL)
            settings.backgroundModelId?.let {
                preferences[BACKGROUND_MODEL] = it.toString()
            } ?: preferences.remove(BACKGROUND_MODEL)
            preferences[ASSISTANTS] = JsonInstant.encodeToString(settings.assistants)
        }
    }


    suspend fun update(settings: Settings) { update { settings } }

    /** Runs only in the ordered IO lane; its result may acknowledge an older UI revision. */
    private suspend fun persistSettings(before: Settings, settings: Settings): Settings {
        val normalizedSettings = settings
            .normalizeWebServerSettings()
            .migrateLegacyModesToSkills().migrateAlwaysEnabledSkillsToContext()
            .normalizeFontSettings()
            .normalizeThemeId()
            .normalizeTtsSettings()
            .normalizeLocalProvider()
            .normalizeAccountProviderNames()
            .normalizeSearchServices()
            .normalizeMemorySettings().normalizeContextManagement()
            .clearMissingModelReferences()

        // Handle explicit secret deletions (user cleared a field that had a value)
        // This must be called BEFORE migration to remove deleted secrets from SecureStore
        secretKeyManager.handleExplicitSecretDeletions(before, normalizedSettings)
        
        // Migrate secrets from plaintext to SecureStore if needed
        val migratedSettings = secretKeyManager.migrateSecretsFromSettings(normalizedSettings)
            .normalizeFontSettings()

        val revision = settings.storeRevision
        val saved = secretKeyManager.populateSecretsForExport(migratedSettings)
            .normalizeFontSettings()
            .normalizeTtsSettings()
            .copy(storeRevision = revision)
        synchronized(editLock) {
            // A save finishing after another tap only acknowledges its own revision.
            if (settingsFlow.value.storeRevision == revision) mutableSettings.value = saved
        }
        dataStore.edit { preferences ->
            preferences[STORE_REVISION] = revision
            preferences[DYNAMIC_COLOR] = normalizedSettings.dynamicColor
            preferences[SETUP_COMPLETED] = normalizedSettings.setupCompleted
            preferences[THEME_ID] = normalizedSettings.themeId
            preferences[DEVELOPER_MODE] = normalizedSettings.developerMode
            preferences[ENABLE_RAG_LOGGING] = normalizedSettings.enableRagLogging
            preferences[DISPLAY_SETTING] = JsonInstant.encodeToString(normalizedSettings.displaySetting)

            preferences[ENABLE_WEB_SEARCH] = normalizedSettings.enableWebSearch
            preferences[FAVORITE_MODELS] = JsonInstant.encodeToString(normalizedSettings.favoriteModels)
            preferences[SELECT_MODEL] = normalizedSettings.chatModelId.toString()
            preferences[TITLE_MODEL] = normalizedSettings.titleModelId.toString()
            preferences[TITLE_THINKING_BUDGET] = normalizedSettings.titleThinkingBudget
            normalizedSettings.summarizerModelId?.let {
                preferences[SUMMARIZER_MODEL] = it.toString()
            } ?: preferences.remove(SUMMARIZER_MODEL)
            normalizedSettings.backgroundModelId?.let {
                preferences[BACKGROUND_MODEL] = it.toString()
            } ?: preferences.remove(BACKGROUND_MODEL)
            preferences[SUMMARIZER_THINKING_BUDGET] = normalizedSettings.summarizerThinkingBudget
            normalizedSettings.subagentModelId?.let {
                preferences[SUBAGENT_MODEL] = it.toString()
            } ?: preferences.remove(SUBAGENT_MODEL)
            preferences[SUBAGENT_THINKING_BUDGET] = normalizedSettings.subagentThinkingBudget
            normalizedSettings.studioEnhanceModelId?.let {
                preferences[STUDIO_ENHANCE_MODEL] = it.toString()
            } ?: preferences.remove(STUDIO_ENHANCE_MODEL)
            preferences[TRANSLATE_MODEL] = normalizedSettings.translateModeId.toString()
            preferences[SUGGESTION_MODEL] = normalizedSettings.suggestionModelId.toString()
            preferences[SUGGESTION_THINKING_BUDGET] = normalizedSettings.suggestionThinkingBudget
            preferences[IMAGE_GENERATION_MODEL] = normalizedSettings.imageGenerationModelId.toString()
            preferences[TITLE_PROMPT] = normalizedSettings.titlePrompt
            preferences[TRANSLATION_PROMPT] = normalizedSettings.translatePrompt
            preferences[SUGGESTION_PROMPT] = normalizedSettings.suggestionPrompt
            preferences[LEARNING_MODE_PROMPT] = normalizedSettings.learningModePrompt
            preferences[OCR_MODEL] = normalizedSettings.ocrModelId.toString()
            preferences[OCR_THINKING_BUDGET] = normalizedSettings.ocrThinkingBudget
            preferences[OCR_PROMPT] = normalizedSettings.ocrPrompt
            preferences[EMBEDDING_MODEL] = normalizedSettings.embeddingModelId.toString()

            preferences[PROVIDERS] = JsonInstant.encodeToString(migratedSettings.providers)

            preferences[ASSISTANTS] = JsonInstant.encodeToString(normalizedSettings.assistants)
            preferences[SELECT_ASSISTANT] = normalizedSettings.assistantId.toString()
            preferences[ASSISTANT_TAGS] = JsonInstant.encodeToString(normalizedSettings.assistantTags)
            preferences[PROVIDER_TAGS] = JsonInstant.encodeToString(normalizedSettings.providerTags)
            preferences[RECENTLY_USED_ASSISTANTS] = JsonInstant.encodeToString(normalizedSettings.recentlyUsedAssistants)

            preferences[SEARCH_SERVICES] = JsonInstant.encodeToString(normalizedSettings.searchServices)
            preferences[SEARCH_COMMON] = JsonInstant.encodeToString(normalizedSettings.searchCommonOptions)
            preferences[SEARCH_SELECTED] = if (normalizedSettings.searchServices.isEmpty()) {
                0
            } else {
                normalizedSettings.searchServiceSelected.coerceIn(0, normalizedSettings.searchServices.size - 1)
            }

            preferences[MCP_SERVERS] = JsonInstant.encodeToString(normalizedSettings.mcpServers)
            preferences[WEBDAV_CONFIG] = JsonInstant.encodeToString(migratedSettings.webDavConfig)
            preferences[TTS_PROVIDERS] = JsonInstant.encodeToString(migratedSettings.ttsProviders)
            normalizedSettings.selectedTTSProviderId?.let {
                preferences[SELECTED_TTS_PROVIDER] = it.toString()
            } ?: preferences.remove(SELECTED_TTS_PROVIDER)
            preferences[SELECTED_TTS_VOICE] = normalizedSettings.selectedTTSVoiceId.toString()
            preferences[TTS_AUTOPLAY_MODE] = JsonInstant.encodeToString(normalizedSettings.ttsAutoplayMode)
            normalizedSettings.sttModelId?.let {
                preferences[STT_MODEL] = it.toString()
            } ?: preferences.remove(STT_MODEL)
            preferences[STT_THINKING_BUDGET] = normalizedSettings.sttThinkingBudget
            preferences[STT_PROMPT] = normalizedSettings.sttPrompt
            preferences[WEB_SERVER_ENABLED] = normalizedSettings.webServerEnabled
            preferences[WEB_SERVER_PORT] = normalizedSettings.webServerPort
            preferences[WEB_SERVER_JWT_ENABLED] = normalizedSettings.webServerJwtEnabled
            preferences[WEB_SERVER_ACCESS_PASSWORD] = normalizedSettings.webServerAccessPassword
            preferences[WEB_SERVER_BACKGROUND_SETUP_SHOWN] = normalizedSettings.webServerBackgroundSetupShown

            preferences[MODES] = JsonInstant.encodeToString(normalizedSettings.modes)
            preferences[LOREBOOKS] = JsonInstant.encodeToString(normalizedSettings.lorebooks)
            preferences[SKILLS] = JsonInstant.encodeToString(normalizedSettings.skills)
            preferences[INSTRUCTIONS] = JsonInstant.encodeToString(normalizedSettings.instructions)
            preferences[ADDITIONAL_CONTEXTS] = JsonInstant.encodeToString(normalizedSettings.additionalContexts)
            preferences[CHAT_STORAGE] = JsonInstant.encodeToString(normalizedSettings.chatStorage)
            preferences[TEXT_SELECTION_CONFIG] = JsonInstant.encodeToString(normalizedSettings.textSelectionConfig)
            preferences[ASSISTANT_OVERLAY_CONFIG] = JsonInstant.encodeToString(normalizedSettings.assistantOverlayConfig)
            preferences[ENABLE_VOICE_MEMOS_MEMORY_BRIDGE] = normalizedSettings.enableVoiceMemosMemoryBridge
            preferences[ENABLE_STUDIO_HUB_BRIDGE] = normalizedSettings.enableStudioHubBridge
            preferences[STUDIO_APPEARANCE] = JsonInstant.encodeToString(normalizedSettings.studioAppearance)
            preferences[SMART_MIC_PROFILES] = JsonInstant.encodeToString(normalizedSettings.smartMicProfiles)
            preferences[SELECTED_SMART_MIC_PROFILE] = normalizedSettings.selectedSmartMicProfileId
            preferences[TMDB_SETTING] = JsonInstant.encodeToString(normalizedSettings.tmdbSetting)
            preferences[BROWSER_SETTING] = JsonInstant.encodeToString(normalizedSettings.browserSettings.normalized())
            preferences[SECURITY_SETTINGS] = JsonInstant.encodeToString(normalizedSettings.securitySettings)
        }
        return saved
    }

    /** Non-UI callers can await the same ordered, app-lifetime persistence lane. */
    suspend fun update(fn: (Settings) -> Settings) {
        kotlinx.coroutines.withContext(Dispatchers.Default) { enqueueUpdate(fn).await() }
    }

    suspend fun updateAssistant(assistantId: Uuid) {
        update { current ->
            if (current.assistants.any { it.id == assistantId }) current.copy(assistantId = assistantId) else current
        }
    }

    /**
     * Mark an assistant as recently used for app shortcuts.
     * Moves it to the front of the list and keeps only the 3 most recent.
     */
    suspend fun markAssistantUsed(assistantId: Uuid) {
        val current = settingsFlow.value
        // Only add if the assistant exists
        if (current.assistants.none { it.id == assistantId }) return
        
        val updatedList = buildList {
            add(assistantId)
            current.recentlyUsedAssistants
                .filter { it != assistantId }
                .take(2)
                .forEach { add(it) }
        }
        
        if (updatedList != current.recentlyUsedAssistants) {
            update { it.copy(recentlyUsedAssistants = updatedList) }
        }
    }
}

