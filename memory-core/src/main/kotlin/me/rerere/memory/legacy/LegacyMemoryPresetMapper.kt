package me.rerere.memory.legacy

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import me.rerere.memory.provider.MemoryProviderSetting
import me.rerere.memory.provider.PresetIds
import me.rerere.memory.provider.PresetRegistry

/**
 * Bidirectional mapping between today's Assistant memory flags and built-in presets (§4.8).
 *
 * Guarantees that existing users see identical memory behavior on upgrade without any migration.
 */
object LegacyMemoryPresetMapper {
    const val KEY_RETRIEVAL = "retrieval"
    const val KEY_RAG_THRESHOLD = "rag_threshold"
    const val KEY_RAG_LIMIT = "rag_limit"
    const val KEY_RAG_INCLUDE_CORE = "rag_include_core"
    const val KEY_RAG_INCLUDE_EPISODES = "rag_include_episodes"
    const val KEY_RECENT_CHATS = "recent_chats"
    const val KEY_SEARCH_TOOL = "search_tool"
    const val KEY_CONSOLIDATION_DELAY_MINUTES = "consolidation_delay_minutes"
    const val KEY_ALL_LIMIT = "all_limit"

    const val RETRIEVAL_ALL = "all"
    const val RETRIEVAL_RAG = "rag"
    const val DEFAULT_LEGACY_ALL_LIMIT = 50

    fun deriveMode(flags: LegacyMemoryFlags): LegacyMemoryMode = when {
        !flags.enableMemory -> LegacyMemoryMode.OFF
        flags.enableMemoryConsolidation -> LegacyMemoryMode.ADVANCED
        flags.useRagMemoryRetrieval -> LegacyMemoryMode.BASIC_RAG
        flags.enableRecentChatsReference -> LegacyMemoryMode.BASIC_RECENT
        else -> LegacyMemoryMode.BASIC
    }

    /**
     * Resolves the active preset id from today's flags (and an optional explicit system id).
     *
     * Rules (§4.8):
     * - If an explicit non-legacy preset id is configured (e.g. `lastchat.hermes`), preserve it.
     * - Otherwise `enableMemoryConsolidation` maps to `lastchat.advanced`.
     * - Everything else maps to `lastchat.basic` (with `enabled = flags.enableMemory`).
     */
    fun resolvePresetId(
        flags: LegacyMemoryFlags,
        explicitSystemId: String? = null,
    ): String {
        if (!explicitSystemId.isNullOrBlank() &&
            explicitSystemId != PresetIds.LASTCHAT_BASIC &&
            explicitSystemId != PresetIds.LASTCHAT_ADVANCED
        ) {
            return explicitSystemId
        }
        return if (flags.enableMemory && flags.enableMemoryConsolidation) {
            PresetIds.LASTCHAT_ADVANCED
        } else {
            PresetIds.LASTCHAT_BASIC
        }
    }

    fun toProviderSetting(
        flags: LegacyMemoryFlags,
        explicitSystemId: String? = null,
    ): MemoryProviderSetting.Packaged {
        val presetId = resolvePresetId(flags, explicitSystemId)
        val base = PresetRegistry.findPreset(presetId)?.defaultSetting()
            ?: MemoryProviderSetting.Packaged(packageId = presetId)
        val config = buildJsonObject {
            put(KEY_RETRIEVAL, JsonPrimitive(if (flags.useRagMemoryRetrieval) RETRIEVAL_RAG else RETRIEVAL_ALL))
            put(KEY_RAG_THRESHOLD, JsonPrimitive(flags.ragSimilarityThreshold.coerceIn(0f, 1f)))
            put(KEY_RAG_LIMIT, JsonPrimitive(flags.ragLimit.coerceAtLeast(1)))
            put(KEY_RAG_INCLUDE_CORE, JsonPrimitive(flags.ragIncludeCore))
            put(KEY_RAG_INCLUDE_EPISODES, JsonPrimitive(flags.ragIncludeEpisodes))
            put(KEY_RECENT_CHATS, JsonPrimitive(flags.enableRecentChatsReference))
            put(KEY_SEARCH_TOOL, JsonPrimitive(flags.enableMemorySearchTool))
            put(KEY_CONSOLIDATION_DELAY_MINUTES, JsonPrimitive(flags.consolidationDelayMinutes.coerceIn(0, 1440)))
            put(KEY_ALL_LIMIT, JsonPrimitive(DEFAULT_LEGACY_ALL_LIMIT))
        }
        return base.copy(
            enabled = flags.enableMemory,
            userConfig = config,
        )
    }

    fun readFlagsFromSetting(setting: MemoryProviderSetting.Packaged): LegacyMemoryFlags {
        val cfg: JsonObject = setting.userConfig
        val isAdvanced = setting.packageId == PresetIds.LASTCHAT_ADVANCED
        val retrieval = (cfg[KEY_RETRIEVAL] as? JsonPrimitive)?.content
        val useRag = when {
            isAdvanced -> true
            retrieval == RETRIEVAL_ALL -> false
            retrieval == RETRIEVAL_RAG -> true
            else -> true
        }
        val threshold = (cfg[KEY_RAG_THRESHOLD] as? JsonPrimitive)?.floatOrNull
            ?.takeIf(Float::isFinite)
            ?.coerceIn(0f, 1f)
            ?: 0.45f
        val ragLimit = (cfg[KEY_RAG_LIMIT] as? JsonPrimitive)?.intOrNull?.coerceAtLeast(1) ?: 10
        val includeCore = if (isAdvanced) true else (cfg[KEY_RAG_INCLUDE_CORE] as? JsonPrimitive)?.booleanOrNull ?: true
        val includeEpisodes = if (isAdvanced) true else (cfg[KEY_RAG_INCLUDE_EPISODES] as? JsonPrimitive)?.booleanOrNull ?: true
        val recentChats = if (isAdvanced) true else (cfg[KEY_RECENT_CHATS] as? JsonPrimitive)?.booleanOrNull ?: false
        val searchTool = (cfg[KEY_SEARCH_TOOL] as? JsonPrimitive)?.booleanOrNull ?: false
        val delay = (cfg[KEY_CONSOLIDATION_DELAY_MINUTES] as? JsonPrimitive)?.intOrNull?.coerceIn(0, 1440) ?: 30
        return LegacyMemoryFlags(
            enableMemory = setting.enabled,
            useRagMemoryRetrieval = useRag,
            ragSimilarityThreshold = threshold,
            ragLimit = ragLimit,
            ragIncludeCore = includeCore,
            ragIncludeEpisodes = includeEpisodes,
            enableRecentChatsReference = recentChats,
            enableMemorySearchTool = searchTool,
            enableMemoryConsolidation = setting.enabled && isAdvanced,
            consolidationDelayMinutes = delay,
        )
    }

    /**
     * Applies a user selection from the "Memory system" picker while keeping all existing flags
     * completely consistent with `Settings.normalizeMemorySettings()` and `AssistantMemorySubPage`.
     */
    fun applyPresetSelection(
        current: LegacyMemoryFlags,
        presetId: String,
    ): LegacyMemoryFlags = when (presetId) {
        PresetIds.LASTCHAT_ADVANCED -> current.copy(
            enableMemory = true,
            enableMemoryConsolidation = true,
            enableRecentChatsReference = true,
            useRagMemoryRetrieval = true,
            ragIncludeCore = true,
            ragIncludeEpisodes = true,
            ragLimit = current.ragLimit.coerceAtLeast(1),
            ragSimilarityThreshold = current.ragSimilarityThreshold.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0.45f,
        )

        PresetIds.LASTCHAT_BASIC -> current.copy(
            enableMemory = true,
            enableMemoryConsolidation = false,
            ragLimit = current.ragLimit.coerceAtLeast(1),
            ragSimilarityThreshold = current.ragSimilarityThreshold.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0.45f,
        )

        else -> current.copy(
            enableMemory = true,
            enableMemoryConsolidation = false,
        )
    }
}
