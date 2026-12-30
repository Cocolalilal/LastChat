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
import me.rerere.rikkahub.data.datastore.migration.CanvaPresetMigration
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
        val secrets by lazy { SecretKeyManager(SecureStore(context.applicationContext)) }
        listOf(
            PreferenceStoreV1Migration(),
            CanvaPresetMigration { id -> secrets.hasMcpOAuthState(id) },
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
        val SUMMARIZER_THINKING_BUDGET = intPreferencesKey("summarizer_thinking_budget")
        val SUBAGENT_MODEL = stringPreferencesKey("subagent_model")
        val SUBAGENT_THINKING_BUDGET = intPreferencesKey("subagent_thinking_budget")
        val TRANSLATE_MODEL = stringPreferencesKey("translate_model")
        val SUGGESTION_MODEL = stringPreferencesKey("suggestion_model")
        val SUGGESTION_THINKING_BUDGET = intPreferencesKey("suggestion_thinking_budget")
        val IMAGE_GENERATION_MODEL = stringPreferencesKey("image_generation_model")
        val IMAGE_GENERATION_AUTOMATIC = booleanPreferencesKey("image_generation_automatic")
        val NVIDIA_MEDIA_ACCOUNT = stringPreferencesKey("nvidia_media_account")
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
        val ADDITIONAL_CONTEXTS = stringPreferencesKey("additional_contexts")
        val CHAT_STORAGE = stringPreferencesKey("chat_storage")

        // Android Integration
        val TEXT_SELECTION_CONFIG = stringPreferencesKey("text_selection_config")
        val ASSISTANT_OVERLAY_CONFIG = stringPreferencesKey("assistant_overlay_config")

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
                Settings(
                    storeRevision = preferences[STORE_REVISION] ?: 0L,
                    setupCompleted = preferences[SETUP_COMPLETED] == true,
                    enableWebSearch = preferences[ENABLE_WEB_SEARCH] == true,
                    favoriteModels = decodePreferenceList(preferences[FAVORITE_MODELS]) ?: emptyList(),
                    chatModelId = decodeUuid(preferences[SELECT_MODEL], GEMINI_2_5_FLASH_ID),
                    titleModelId = decodeUuid(preferences[TITLE_MODEL], GEMINI_2_5_FLASH_ID),
                    titleThinkingBudget = preferences[TITLE_THINKING_BUDGET] ?: 0,
                    summarizerModelId = decodeUuidOrNull(preferences[SUMMARIZER_MODEL]),
                    summarizerThinkingBudget = preferences[SUMMARIZER_THINKING_BUDGET] ?: 0,
                    subagentModelId = decodeUuidOrNull(preferences[SUBAGENT_MODEL]),
                    subagentThinkingBudget = preferences[SUBAGENT_THINKING_BUDGET] ?: 0,
                    translateModeId = decodeUuid(preferences[TRANSLATE_MODEL], GEMINI_2_5_FLASH_ID),
                    suggestionModelId = decodeUuid(preferences[SUGGESTION_MODEL], GEMINI_2_5_FLASH_ID),
                    suggestionThinkingBudget = preferences[SUGGESTION_THINKING_BUDGET] ?: 0,
                    imageGenerationModelId = decodeUuidOrNull(preferences[IMAGE_GENERATION_MODEL])
                        ?: Uuid.random(),
                    imageGenerationAutoRouting = preferences[IMAGE_GENERATION_AUTOMATIC] ?: false,
                    nvidiaMediaAccountId = decodeUuidOrNull(preferences[NVIDIA_MEDIA_ACCOUNT]),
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
                    assistants = decodePreferenceList<Assistant>(preferences[ASSISTANTS]) ?: emptyList(),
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
                    additionalContexts = decodePreferenceList(preferences[ADDITIONAL_CONTEXTS]) ?: emptyList(),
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
                .normalizeLiteNvidiaProviders().clearMissingModelReferences()
                .normalizeMemorySettings().normalizeContextManagement().normalizeLiteAgricultureCapabilities()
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
                try {
                    val migratedSettings = secretKeyManager.withDurableSecrets {
                        secretKeyManager.migrateSecretsFromSettings(settings)
                    }
                    hasMigratedSecrets = true
                    if (migratedSettings != settings) {
                        // Only clear legacy plaintext metadata after the secure batch was committed.
                        scope.launch(Dispatchers.IO) { persistMigratedSettings(migratedSettings) }
                    }
                    migratedSettings.normalizeFontSettings()
                } catch (_: SecureStorageException) {
                    // Keep the original settings and existing encrypted credentials intact.
                    Log.e(TAG, "Secure credential migration unavailable")
                    settings.normalizeFontSettings()
                }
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
                        if (lastPersisted == null || value.storeRevision >= lastPersisted!!.storeRevision) {
                            lastPersisted = value
                            adoptPersistedIfFresh()
                        }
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
                    // Fail all pending snapshots derived from the failed optimistic state. Otherwise an
                    // unrelated queued edit could persist the failed key or setupCompleted later.
                    val discarded = synchronized(editLock) {
                        val rollback = lastPersisted ?: batch.firstNotNullOfOrNull { it.before }
                        val affected = pendingEdits.toList()
                        affected.forEach { edit ->
                            edit.before = null
                            edit.after = null
                        }
                        if (rollback != null) {
                            lastWrittenRevision = rollback.storeRevision
                            publishSettings(rollback)
                        }
                        affected
                    }
                    // Complete outside the lock, after observers see the rolled-back snapshot.
                    // Don't serialize underlying settings exceptions, which may include credential values.
                    val failure = if (t is SecureStorageException || t is kotlinx.coroutines.CancellationException) t
                        else IllegalStateException("Settings could not be saved. Retry the operation.")
                    (discarded + batch).distinct().forEach { it.result.completeExceptionally(failure) }
                    Log.e(TAG, "Queued settings write failed")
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

    /** Also fences writes outside SettingVM. Compare hydrated connection fields,
     * never ordinary model ordering, names, tags, or unrelated provider edits.
     * Always called under editLock before the new settings become observable. */
    private fun publishSettings(next: Settings) {
        val previous = mutableSettings.value
        val oldProviders = previous.providers.associateBy { it.id }
        val newProviders = next.providers.associateBy { it.id }
        for (id in oldProviders.keys + newProviders.keys) {
            val before = oldProviders[id]
            val after = newProviders[id]
            if (before != after) {
                me.rerere.ai.provider.NvidiaModelHealth.connectionChanged(before, after)
            }
        }
        mutableSettings.value = next
    }

    /** Called under editLock; old DataStore reads can never replace a newer tap. */
    private fun adoptPersistedIfFresh() {
        val value = lastPersisted ?: return
        if (value.storeRevision < lastWrittenRevision) return
        if (settingsFlow.value.init && !value.init) {
            var current = value
            pendingEdits.forEach { edit -> current = prepareEdit(edit, current) }
            publishSettings(current)
        } else if (value != settingsFlow.value) {
            publishSettings(value)
        }
    }

    /** Apply each transform exactly once, including edits submitted before initial loading. */
    private fun prepareEdit(edit: SettingsWrite, current: Settings): Settings {
        return try {
            val changed = edit.transform(current).revokeChangedNvidiaMediaConsent(current)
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
                publishSettings(after)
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
            .normalizeLiteNvidiaProviders()
            .normalizeAccountProviderNames()
            .normalizeSearchServices()
            .normalizeMemorySettings().normalizeContextManagement()
            .clearMissingModelReferences()
            .normalizeLiteAgricultureCapabilities()

        // Stage every mutation in one encrypted transaction. Use the original normalized values
        // to distinguish explicit deletion from migration clearing plaintext.
        val migratedSettings = secretKeyManager.withDurableSecrets {
            val migrated = secretKeyManager.migrateSecretsFromSettings(normalizedSettings)
            secretKeyManager.handleExplicitSecretDeletions(before, normalizedSettings)
            migrated
        }.normalizeFontSettings()

        val revision = settings.storeRevision
        val saved = secretKeyManager.populateSecretsForExport(migratedSettings)
            .normalizeFontSettings()
            .normalizeTtsSettings()
            .copy(storeRevision = revision)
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
            preferences[SUMMARIZER_THINKING_BUDGET] = normalizedSettings.summarizerThinkingBudget
            normalizedSettings.subagentModelId?.let {
                preferences[SUBAGENT_MODEL] = it.toString()
            } ?: preferences.remove(SUBAGENT_MODEL)
            preferences[SUBAGENT_THINKING_BUDGET] = normalizedSettings.subagentThinkingBudget
            preferences[TRANSLATE_MODEL] = normalizedSettings.translateModeId.toString()
            preferences[SUGGESTION_MODEL] = normalizedSettings.suggestionModelId.toString()
            preferences[SUGGESTION_THINKING_BUDGET] = normalizedSettings.suggestionThinkingBudget
            preferences[IMAGE_GENERATION_MODEL] = normalizedSettings.imageGenerationModelId.toString()
            preferences[IMAGE_GENERATION_AUTOMATIC] = normalizedSettings.imageGenerationAutoRouting
            normalizedSettings.nvidiaMediaAccountId?.let { preferences[NVIDIA_MEDIA_ACCOUNT] = it.toString() }
                ?: preferences.remove(NVIDIA_MEDIA_ACCOUNT)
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
            preferences[ADDITIONAL_CONTEXTS] = JsonInstant.encodeToString(normalizedSettings.additionalContexts)
            preferences[CHAT_STORAGE] = JsonInstant.encodeToString(normalizedSettings.chatStorage)
            preferences[TEXT_SELECTION_CONFIG] = JsonInstant.encodeToString(normalizedSettings.textSelectionConfig)
            preferences[ASSISTANT_OVERLAY_CONFIG] = JsonInstant.encodeToString(normalizedSettings.assistantOverlayConfig)
        }
        synchronized(editLock) {
            // Only the successful DataStore commit acknowledges its own revision.
            lastPersisted = saved
            if (settingsFlow.value.storeRevision == revision) publishSettings(saved)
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

