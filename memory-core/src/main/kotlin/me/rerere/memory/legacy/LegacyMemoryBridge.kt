package me.rerere.memory.legacy

import kotlinx.serialization.json.JsonElement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Host bridge implementing the `legacy.*` op family over LastChat's existing Room tables,
 * `MemoryRepository`, `MemorySearchService`, and `MemoryConsolidationWorker` (§4.8.1, §4.8.2).
 */
interface LegacyMemoryBridge {
    suspend fun getCombinedMemories(assistantId: String): List<LegacyMemoryRecord>

    suspend fun retrieveRelevantMemories(
        assistantId: String,
        query: String,
        limit: Int,
        similarityThreshold: Float,
        includeCore: Boolean,
        includeEpisodes: Boolean,
    ): List<LegacyMemoryRecord>

    suspend fun getRecentTodayConversations(
        assistantId: String,
        excludeConversationId: String,
        limit: Int = 3,
    ): List<LegacyRecentConversation> = emptyList()

    suspend fun getCoreMemoryById(id: Int): LegacyMemoryRecord?

    suspend fun getEpisodeById(episodeId: Int): LegacyMemoryRecord? = null

    suspend fun createCoreMemory(assistantId: String, content: String): LegacyMemoryRecord

    suspend fun updateCoreMemory(id: Int, content: String): LegacyMemoryRecord

    suspend fun deleteCoreMemory(id: Int)

    suspend fun restoreCoreMemory(assistantId: String, snapshot: LegacyMemoryRecord): LegacyMemoryRecord =
        createCoreMemory(assistantId, snapshot.content)

    suspend fun updateEpisodeContent(episodeId: Int, content: String): LegacyMemoryRecord

    suspend fun deleteEpisode(episodeId: Int)

    suspend fun restoreEpisode(assistantId: String, snapshot: LegacyMemoryRecord): LegacyMemoryRecord

    suspend fun searchMemory(
        assistantId: String,
        query: String,
        limit: Int = 5,
        timeRange: String? = null,
    ): JsonElement? = null

    suspend fun scheduleConversationConsolidation(
        assistantId: String,
        conversationId: String,
        delayMinutes: Int,
    ): Boolean = false

    suspend fun runPeriodicConsolidationCatchUp(): Boolean = false
}

/**
 * Exact pure-JVM port of `renderMemoryContextPrompt()` in `MemoryContextPlanner.kt` (§4.8.1).
 */
object LegacyMemoryPromptRenderer {
    fun episodicMemoryGroupForDate(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        if (timestampMillis <= 0L) return "Older"
        val today: LocalDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val date: LocalDate = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
        val daysBetween = ChronoUnit.DAYS.between(date, today)
        return when {
            daysBetween <= 0L -> "Today"
            daysBetween == 1L -> "Yesterday"
            daysBetween <= 7L -> "This Week"
            else -> "Older"
        }
    }

    fun render(
        memories: List<LegacyMemoryRecord>,
        hasToolAbility: Boolean,
        episodeGroup: (Long) -> String = { episodicMemoryGroupForDate(it) },
    ): String {
        if (memories.isEmpty() && !hasToolAbility) return ""

        val coreMemories = memories.filter { it.type == LegacyMemoryRecordType.CORE }
        val episodicMemories = memories.filter { it.type == LegacyMemoryRecordType.EPISODIC }
        return buildString {
            if (memories.isNotEmpty()) {
                append("## Memories\n")
                append("These are memories that you can reference in future conversations.\n")
                if (coreMemories.isNotEmpty()) {
                    append("### Core Memories\n")
                    coreMemories.forEach { memory ->
                        append("- [ID: ${memory.id}] ${memory.content}\n")
                    }
                }
                if (episodicMemories.isNotEmpty()) {
                    append("### Episodic Memories\n")
                    val grouped = episodicMemories.groupBy { memory -> episodeGroup(memory.timestampMillis) }
                    listOf("Today", "Yesterday", "This Week", "Older").forEach { group ->
                        grouped[group].orEmpty()
                            .sortedByDescending { it.timestampMillis }
                            .takeIf { it.isNotEmpty() }
                            ?.let { groupMemories ->
                                append("#### $group\n")
                                groupMemories.forEach { memory -> append("- ${memory.content}\n") }
                            }
                    }
                }
            }
            if (hasToolAbility) {
                if (memories.isNotEmpty()) {
                    append("\n\n")
                }
                append(
                    """
                    ## Memory Tool
                    You are a stateless large language model; you **cannot store memories** internally. To remember information, you must use **memory tools**.
                    Memory tools allow you (the assistant) to store multiple pieces of information (records) to recall details across conversations.
                    You can use the `create_memory`, `edit_memory`, and `delete_memory` tools to create, update, or delete memories.
                    - If there is no relevant information in memory, call `create_memory` to create a new record.
                    - If a relevant record already exists, call `edit_memory` to update it.
                    - If a memory is outdated or no longer useful, call `delete_memory` to remove it.
                    **Note:** You can only edit or delete **Core Memories** (which have an ID). Episodic Memories are read-only context.

                    **Do not store sensitive information.** Sensitive information includes: ethnicity, religious beliefs, sexual orientation, political views, sexual life, criminal records, etc.
                    During chats, act like a personal secretary and **proactively** record user-related information, including but not limited to:
                    - Name/Nickname
                    - Age/Gender/Hobbies
                    - Plans/To-do items
                    """.trimIndent()
                )
            }
        }
    }
}
