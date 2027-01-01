package me.rerere.memory.legacy

import kotlinx.serialization.Serializable

object LegacyMemoryRecordType {
    const val CORE = 0
    const val EPISODIC = 1
}

/**
 * Pure JVM projection of `AssistantMemory` / Room memory rows used by presets 1 & 2.
 */
@Serializable
data class LegacyMemoryRecord(
    val id: Int,
    val content: String,
    val type: Int = LegacyMemoryRecordType.CORE,
    val hasEmbedding: Boolean = false,
    val embeddingModelId: String? = null,
    val timestampMillis: Long = 0L,
    val significance: Int? = null,
    val conversationId: String? = null,
)

@Serializable
data class LegacyRecentConversation(
    val conversationId: String,
    val title: String,
    val updatedAtMillis: Long,
)

/**
 * Snapshot of today's Assistant memory flags (§4.8.1, §4.8.2).
 */
@Serializable
data class LegacyMemoryFlags(
    val enableMemory: Boolean = false,
    val useRagMemoryRetrieval: Boolean = true,
    val ragSimilarityThreshold: Float = 0.45f,
    val ragLimit: Int = 10,
    val ragIncludeCore: Boolean = true,
    val ragIncludeEpisodes: Boolean = true,
    val enableRecentChatsReference: Boolean = false,
    val enableMemorySearchTool: Boolean = false,
    val enableMemoryConsolidation: Boolean = false,
    val consolidationDelayMinutes: Int = 30,
)

/**
 * Mirrors `MemoryMode` in `AssistantMemorySubPage.kt` verbatim.
 */
enum class LegacyMemoryMode {
    OFF,
    BASIC,
    BASIC_RECENT,
    BASIC_RAG,
    ADVANCED,
}
