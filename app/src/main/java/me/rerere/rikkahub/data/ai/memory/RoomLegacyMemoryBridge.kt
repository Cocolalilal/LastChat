package me.rerere.rikkahub.data.ai.memory

import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonElement
import me.rerere.memory.legacy.LegacyMemoryBridge
import me.rerere.memory.legacy.LegacyMemoryRecord
import me.rerere.memory.legacy.LegacyMemoryRecordType
import me.rerere.memory.legacy.LegacyRecentConversation
import me.rerere.rikkahub.data.ai.MemorySearchService
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.db.entity.ChatEpisodeEntity
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.service.MemoryConsolidationWorker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.uuid.Uuid

/**
 * Concrete Android/Room adapter for the `legacy.*` op family backing presets 1 & 2
 * (`lastchat.basic`, `lastchat.advanced`). Delegates directly to today's Room tables,
 * [MemoryRepository], [MemorySearchService], and [MemoryConsolidationWorker].
 */
class RoomLegacyMemoryBridge(
    private val context: Context,
    private val memoryRepository: MemoryRepository,
    private val conversationRepository: ConversationRepository,
    private val memorySearchService: MemorySearchService,
    private val settingsStore: SettingsStore,
) : LegacyMemoryBridge {

    override suspend fun getCombinedMemories(assistantId: String): List<LegacyMemoryRecord> =
        memoryRepository.getCombinedMemoriesOfAssistant(assistantId).map { it.toLegacyRecord() }

    override suspend fun retrieveRelevantMemories(
        assistantId: String,
        query: String,
        limit: Int,
        similarityThreshold: Float,
        includeCore: Boolean,
        includeEpisodes: Boolean,
    ): List<LegacyMemoryRecord> = memoryRepository.retrieveRelevantMemories(
        assistantId = assistantId,
        query = query,
        limit = limit,
        similarityThreshold = similarityThreshold,
        includeCore = includeCore,
        includeEpisodes = includeEpisodes,
    ).map { it.toLegacyRecord() }

    override suspend fun getRecentTodayConversations(
        assistantId: String,
        excludeConversationId: String,
        limit: Int,
    ): List<LegacyRecentConversation> {
        val parsedAssistantId = runCatching { Uuid.parse(assistantId) }.getOrNull() ?: return emptyList()
        val excludedId = runCatching { Uuid.parse(excludeConversationId) }.getOrNull()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        return conversationRepository.getConversationSummariesOfAssistant(parsedAssistantId)
            .first()
            .asSequence()
            .filter { conv ->
                conv.id != excludedId &&
                    conv.title.isNotBlank() &&
                    conv.updateAt.atZone(zone).toLocalDate() == today
            }
            .take(limit)
            .map { conv ->
                LegacyRecentConversation(
                    conversationId = conv.id.toString(),
                    title = conv.title,
                    updatedAtMillis = conv.updateAt.toEpochMilli(),
                )
            }
            .toList()
    }

    override suspend fun getCoreMemoryById(id: Int): LegacyMemoryRecord? =
        memoryRepository.getMemoryById(id)?.toLegacyRecord()

    override suspend fun getEpisodeById(episodeId: Int): LegacyMemoryRecord? =
        memoryRepository.getEpisodeById(episodeId)?.toLegacyRecord()

    override suspend fun createCoreMemory(assistantId: String, content: String): LegacyMemoryRecord =
        memoryRepository.addMemory(assistantId, content).toLegacyRecord()

    override suspend fun updateCoreMemory(id: Int, content: String): LegacyMemoryRecord =
        memoryRepository.updateContent(id, content).toLegacyRecord()

    override suspend fun deleteCoreMemory(id: Int) {
        memoryRepository.deleteMemory(id)
    }

    override suspend fun restoreCoreMemory(
        assistantId: String,
        snapshot: LegacyMemoryRecord,
    ): LegacyMemoryRecord = memoryRepository.restoreCoreMemory(
        assistantId = assistantId,
        content = snapshot.content,
        createdAt = snapshot.timestampMillis,
    ).toLegacyRecord()

    override suspend fun updateEpisodeContent(episodeId: Int, content: String): LegacyMemoryRecord =
        memoryRepository.updateEpisodeContent(episodeId, content).toLegacyRecord()

    override suspend fun deleteEpisode(episodeId: Int) {
        memoryRepository.deleteEpisode(episodeId)
    }

    override suspend fun restoreEpisode(
        assistantId: String,
        snapshot: LegacyMemoryRecord,
    ): LegacyMemoryRecord = memoryRepository.restoreEpisode(
        assistantId = assistantId,
        content = snapshot.content,
        startTime = snapshot.timestampMillis,
        endTime = snapshot.timestampMillis,
        significance = snapshot.significance ?: 5,
        conversationId = snapshot.conversationId,
    ).toLegacyRecord()

    override suspend fun searchMemory(
        assistantId: String,
        query: String,
        limit: Int,
        timeRange: String?,
    ): JsonElement? {
        val parsedAssistantId = runCatching { Uuid.parse(assistantId) }.getOrNull() ?: return null
        val assistant = settingsStore.settingsFlow.value.getAssistantById(parsedAssistantId) ?: return null
        return memorySearchService.searchMemory(
            assistant = assistant,
            activeConversationId = null,
            query = query,
            limit = limit,
            timeRange = timeRange,
        )
    }

    override suspend fun scheduleConversationConsolidation(
        assistantId: String,
        conversationId: String,
        delayMinutes: Int,
    ): Boolean {
        val parsedConvId = runCatching { Uuid.parse(conversationId) }.getOrNull() ?: return false
        val conversation = conversationRepository.getConversationById(parsedConvId) ?: return false
        MemoryConsolidationWorker.enqueueForConversation(
            context = context,
            conversation = conversation,
            consolidationDelayMinutes = delayMinutes,
        )
        return true
    }

    override suspend fun runPeriodicConsolidationCatchUp(): Boolean {
        MemoryConsolidationWorker.enqueueCatchUp(context)
        return true
    }
}

private fun AssistantMemory.toLegacyRecord(): LegacyMemoryRecord = LegacyMemoryRecord(
    id = id,
    content = content,
    type = type,
    hasEmbedding = hasEmbedding,
    embeddingModelId = embeddingModelId,
    timestampMillis = timestamp,
    significance = significance,
)

private fun ChatEpisodeEntity.toLegacyRecord(): LegacyMemoryRecord = LegacyMemoryRecord(
    id = -id,
    content = content,
    type = LegacyMemoryRecordType.EPISODIC,
    hasEmbedding = !embedding.isNullOrBlank() || embeddingBlob != null,
    embeddingModelId = embeddingModelId,
    timestampMillis = startTime,
    significance = significance,
    conversationId = conversationId,
)
