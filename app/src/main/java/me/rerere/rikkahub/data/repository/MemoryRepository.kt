package me.rerere.rikkahub.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException
import me.rerere.rikkahub.data.ai.rag.EmbeddingService
import me.rerere.rikkahub.data.ai.rag.EmbeddingUnavailableException
import me.rerere.rikkahub.data.ai.rag.VectorEngine
import me.rerere.rikkahub.data.db.dao.ChatEpisodeDAO
import me.rerere.rikkahub.data.db.dao.EmbeddingCacheDAO
import me.rerere.rikkahub.data.db.dao.MemoryDAO
import me.rerere.rikkahub.data.db.entity.ChatEpisodeEntity
import me.rerere.rikkahub.data.db.entity.EmbeddingCacheEntity
import me.rerere.rikkahub.data.db.entity.MemoryClaimEntity
import me.rerere.rikkahub.data.db.entity.MemoryClaimKind
import me.rerere.rikkahub.data.db.entity.MemoryClaimStatus
import me.rerere.rikkahub.data.db.entity.MemoryEntity
import me.rerere.rikkahub.data.db.entity.MemorySensitivity
import me.rerere.rikkahub.data.db.entity.MemorySourceKind
import me.rerere.rikkahub.data.db.entity.MemorySummaryEntity
import me.rerere.rikkahub.data.db.entity.MemoryType
import me.rerere.rikkahub.data.memory.MemoryChangeType
import me.rerere.rikkahub.data.model.AssistantMemory
import me.rerere.rikkahub.utils.JsonInstant

import me.rerere.rikkahub.data.ai.rag.MemoryChunker
import me.rerere.rikkahub.data.ai.rag.toByteArray
import me.rerere.rikkahub.data.ai.rag.toFloatArray
import me.rerere.rikkahub.data.ai.rag.decodeStoredEmbedding
import kotlinx.coroutines.coroutineScope
import androidx.room.withTransaction
import me.rerere.ai.memory.MemoryVectorMath
import me.rerere.common.platform.PlatformLog
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import me.rerere.ai.ui.MessageNode
import me.rerere.ai.ui.canonicalTurnNo
import me.rerere.ai.ui.currentVersionMessagesIncludingDeleted
import me.rerere.rikkahub.data.model.Conversation
import kotlin.uuid.Uuid
import me.rerere.rikkahub.data.db.AppDatabase

const val PROVENANCE_NO_SOURCE_RECORDED = "no source recorded"
const val PROVENANCE_SOURCE_DELETED = "source deleted"
const val PROVENANCE_SOURCE_UNRESOLVED = "source unresolved"

data class ResolvedMemoryProvenance(
    val conversation: Conversation? = null,
    val messageIndex: Int? = null,
    val status: String? = null,
)

/**
 * Canonical 4-state provenance resolver shared by `get_memories` and `inspectMemoryReceipt`:
 * - `null`: live conversation & live message on the current version branch
 * - [PROVENANCE_NO_SOURCE_RECORDED]: conversation_id or message_id missing
 * - [PROVENANCE_SOURCE_DELETED]: conversation soft-deleted or matched message tombstoned
 * - [PROVENANCE_SOURCE_UNRESOLVED]: conversation/message missing or owned by another assistant
 */
suspend fun resolveMemoryProvenance(
    assistantId: String,
    rawConvId: String?,
    rawMsgId: String?,
    loadConversationById: suspend (Uuid) -> Conversation?,
): ResolvedMemoryProvenance {
    if (rawConvId.isNullOrBlank() || rawMsgId.isNullOrBlank()) {
        return ResolvedMemoryProvenance(status = PROVENANCE_NO_SOURCE_RECORDED)
    }
    val convUuid = runCatching { Uuid.parse(rawConvId) }.getOrNull()
        ?: return ResolvedMemoryProvenance(status = PROVENANCE_SOURCE_UNRESOLVED)
    val conv = loadConversationById(convUuid)
        ?: return ResolvedMemoryProvenance(status = PROVENANCE_SOURCE_UNRESOLVED)
    if (conv.assistantId.toString() != assistantId) {
        return ResolvedMemoryProvenance(status = PROVENANCE_SOURCE_UNRESOLVED)
    }
    if (conv.deletedAt != null) {
        return ResolvedMemoryProvenance(conversation = conv, status = PROVENANCE_SOURCE_DELETED)
    }
    val allBranchMsgs = conv.messageNodes.currentVersionMessagesIncludingDeleted()
    val branchIdx = allBranchMsgs.indexOfFirst { it.id.toString() == rawMsgId }
    if (branchIdx >= 0) {
        val msg = allBranchMsgs[branchIdx]
        val turnNo = canonicalTurnNo(msg, branchIdx)
        return ResolvedMemoryProvenance(
            conversation = conv,
            messageIndex = turnNo,
            status = if (msg.deleted) PROVENANCE_SOURCE_DELETED else null,
        )
    }
    val altBranchMatch = conv.messageNodes.withIndex().firstNotNullOfOrNull { (nodeIdx, node) ->
        node.messages.firstOrNull { it.id.toString() == rawMsgId }
            ?.let { msg -> msg to canonicalTurnNo(msg, nodeIdx) }
    }
    return if (altBranchMatch != null && altBranchMatch.first.deleted) {
        ResolvedMemoryProvenance(
            conversation = conv,
            messageIndex = altBranchMatch.second,
            status = PROVENANCE_SOURCE_DELETED,
        )
    } else {
        ResolvedMemoryProvenance(conversation = conv, status = PROVENANCE_SOURCE_UNRESOLVED)
    }
}

data class ProvenanceBackfillMatch(
    val memoryId: Int,
    val memoryPreview: String,
    val memoryCreatedAtMs: Long,
    val conversationId: String,
    val conversationTitle: String,
    val messageId: String,
    val messageTimestampMs: Long,
    val isSharedCreateAtConversation: Boolean,
) {
    val gapMs: Long get() = (memoryCreatedAtMs - messageTimestampMs).coerceAtLeast(0L)
}

data class ProvenanceCounts(
    val totalCoreCount: Int = 0,
    val withSourceCount: Int = 0,
    val missingSourceCount: Int = 0,
)

data class ProvenanceGapHistogram(
    val within1Minute: Int = 0,
    val within1Hour: Int = 0,
    val within6Hours: Int = 0,
    val within24Hours: Int = 0,
    val over24Hours: Int = 0,
)

data class ProvenanceBackfillPlan(
    val nullProvenanceCount: Int,
    val oldestMessageMs: Long?,
    val newestMessageMs: Long?,
    val olderThanOldestMessageCount: Int,
    val sharedCreateAtMatchCount: Int,
    val matchedCount: Int,
    val orphanedCount: Int,
    val gapHistogram: ProvenanceGapHistogram,
    val staleMatches: List<ProvenanceBackfillMatch>,
    val matches: List<ProvenanceBackfillMatch>,
)

data class ProvenanceBackfillApplyResult(
    val updatedCount: Int,
    val orphanedCount: Int,
    val staleMatchCount: Int,
    val sharedCreateAtMatchCount: Int,
)

data class ProvenanceAuditResult(
    val totalWithSource: Int,
    val resolvedCount: Int,
    val deletedSourceCount: Int,
    val unresolvedCount: Int,
    val gapHistogram: ProvenanceGapHistogram,
    val staleMatches: List<ProvenanceBackfillMatch>,
)

class MemoryRepository(
    private val memoryDAO: MemoryDAO,
    private val chatEpisodeDAO: ChatEpisodeDAO,
    private val embeddingService: EmbeddingService,
    private val embeddingCacheDAO: EmbeddingCacheDAO,
    private val database: AppDatabase,
) {
    private val embeddingCache = java.util.concurrent.ConcurrentHashMap<String, List<FloatArray>>()

    var onMemoryChange: ((assistantId: String, changeType: MemoryChangeType, content: String) -> Unit)? = null

    fun getMemorySummaryFlow(assistantId: String): Flow<MemorySummaryEntity?> =
        database.memorySummaryDao().getSummaryFlow(assistantId)

    suspend fun getMemorySummary(assistantId: String): MemorySummaryEntity? =
        database.memorySummaryDao().getSummary(assistantId)

    fun getProvenanceCountsFlow(assistantId: String): Flow<ProvenanceCounts> =
        memoryDAO.getProvenanceCountsFlow(assistantId)

    suspend fun clearProvenanceOfAssistant(assistantId: String): Int =
        memoryDAO.clearProvenanceOfAssistant(assistantId)

    fun getMemoriesOfAssistantFlow(assistantId: String): Flow<List<AssistantMemory>> =
        memoryDAO.getMemoriesOfAssistantFlow(assistantId)
            .map { entities ->
                entities.map { AssistantMemory(it.id, it.content, it.type, !it.embedding.isNullOrBlank() || it.embeddingBlob != null, it.embeddingModelId, it.createdAt) }
            }

    /**
     * Get combined memories (core) and episodes (episodic) as AssistantMemory objects.
     * This includes significance scores for episodic memories.
     */
    fun getCombinedMemoriesFlow(assistantId: String): Flow<List<AssistantMemory>> =
        kotlinx.coroutines.flow.combine(
            memoryDAO.getMemoriesOfAssistantFlow(assistantId),
            chatEpisodeDAO.getEpisodesOfAssistantFlow(assistantId)
        ) { memories, episodes ->
            val coreMemories = memories.map {
                AssistantMemory(it.id, it.content, it.type, !it.embedding.isNullOrBlank() || it.embeddingBlob != null, it.embeddingModelId, it.createdAt)
            }
            val episodicMemories = episodes.map {
                AssistantMemory(
                    id = -it.id,
                    content = it.content,
                    type = MemoryType.EPISODIC,
                    hasEmbedding = !it.embedding.isNullOrBlank() || it.embeddingBlob != null,
                    embeddingModelId = it.embeddingModelId,
                    timestamp = it.startTime,
                    significance = it.significance,
                )
            }
            coreMemories + episodicMemories
        }

    fun getAverageMemoryLength(assistantId: String): Flow<Int> =
        memoryDAO.getMemoriesOfAssistantFlow(assistantId)
            .map { entities ->
                if (entities.isEmpty()) return@map 150 // Default estimate
                val totalLength = entities.sumOf { it.content.length.toLong() }
                (totalLength / entities.size).toInt()
            }

    suspend fun getMemoriesOfAssistant(assistantId: String): List<AssistantMemory> {
        return memoryDAO.getMemoriesOfAssistant(assistantId)
            .map { AssistantMemory(it.id, it.content, it.type, !it.embedding.isNullOrBlank() || it.embeddingBlob != null, it.embeddingModelId, it.createdAt) }
    }

    suspend fun getMemoryCountOfAssistant(assistantId: String): Int {
        return memoryDAO.getMemoryCountOfAssistant(assistantId)
    }

    suspend fun getMemoryById(id: Int): AssistantMemory? {
        val memory = memoryDAO.getMemoryById(id) ?: return null
        return AssistantMemory(
            id = memory.id,
            content = memory.content,
            type = memory.type,
            hasEmbedding = !memory.embedding.isNullOrBlank() || memory.embeddingBlob != null,
            embeddingModelId = memory.embeddingModelId,
            timestamp = memory.createdAt
        )
    }

    suspend fun getMemoryEntitiesOfAssistantLimited(assistantId: String, limit: Int): List<MemoryEntity> {
        return memoryDAO.getMemoriesOfAssistantLimited(assistantId, limit)
    }

    suspend fun getEpisodeEntitiesOfAssistant(assistantId: String): List<ChatEpisodeEntity> {
        return chatEpisodeDAO.getEpisodesOfAssistant(assistantId)
    }

    suspend fun getEpisodeCount(): Int = chatEpisodeDAO.getCount()

    fun getEpisodeCountFlow(): Flow<Int> = chatEpisodeDAO.getCountFlow()

    /**
     * Read a valid current-model embedding from the entity or persistent cache.
     * Retrieval never starts background repair work or fans out provider calls.
     */
    private fun decodeEmbeddings(embedding: String?, blob: ByteArray?): List<FloatArray>? {
        return try {
            decodeStoredEmbedding(embedding, blob) { legacyJson ->
                JsonInstant.decodeFromString<List<Float>>(legacyJson).toFloatArray()
            }
        } catch (throwable: Throwable) {
            if (throwable is CancellationException) throw throwable
            PlatformLog.w(TAG, "Ignoring malformed stored embedding: ${throwable.message}")
            null
        }
    }

    suspend fun getCombinedMemoriesOfAssistant(assistantId: String): List<AssistantMemory> {
        val core = getMemoriesOfAssistant(assistantId)
        val episodic = chatEpisodeDAO.getEpisodesOfAssistant(assistantId).map { episode ->
            AssistantMemory(
                id = -episode.id,
                content = episode.content,
                type = MemoryType.EPISODIC,
                hasEmbedding = !episode.embedding.isNullOrBlank() || episode.embeddingBlob != null,
                embeddingModelId = episode.embeddingModelId,
                timestamp = episode.startTime,
                significance = episode.significance,
            )
        }
        return core + episodic
    }

    private suspend fun getStoredEmbeddings(
        memoryId: Int,
        memoryType: Int,
        assistantId: String,
        existingEmbedding: String? = null,
        existingBlob: ByteArray? = null,
        existingModelId: String? = null
    ): List<FloatArray>? {
        val modelId = embeddingService.getEmbeddingModelId(assistantId)
        val cacheKey = "$memoryType:$memoryId:$modelId"

        embeddingCache[cacheKey]?.let { return it }

        if (existingModelId == modelId) {
            decodeEmbeddings(existingEmbedding, existingBlob)?.let { list ->
                embeddingCache[cacheKey] = list
                embeddingCacheDAO.insertEmbedding(
                    EmbeddingCacheEntity(
                        memoryId = memoryId,
                        memoryType = memoryType,
                        modelId = modelId,
                        embedding = "",
                        embeddingBlob = list.toByteArray()
                    )
                )
                return list
            }
        }

        val cached = embeddingCacheDAO.getEmbedding(memoryId, memoryType, modelId)
        val cachedVectors = cached?.let { decodeEmbeddings(it.embedding, it.embeddingBlob) }
        if (cachedVectors != null) {
            embeddingCache[cacheKey] = cachedVectors
            if (cached.embeddingBlob == null || !cached.embedding.isNullOrBlank()) {
                val normalizedBlob = cachedVectors.toByteArray()
                embeddingCacheDAO.insertEmbedding(
                    EmbeddingCacheEntity(
                        memoryId = memoryId,
                        memoryType = memoryType,
                        modelId = modelId,
                        embedding = "",
                        embeddingBlob = normalizedBlob,
                    )
                )
            }
            return cachedVectors
        }
        return null
    }

    /**
     * Check if an embedding exists in cache for the current model.
     */

    private fun calculateKeywordScore(query: String, content: String): Float {
        return MemoryVectorMath.keywordScore(query, content)
    }

    suspend fun deleteMemoriesOfAssistant(assistantId: String) {
        val (memoryIds, episodeIds) = database.withTransaction {
            val memoryIds = memoryDAO.getMemoriesOfAssistant(assistantId).map { it.id }
            val episodeIds = chatEpisodeDAO.getEpisodesOfAssistant(assistantId).map { it.id }
            memoryDAO.deleteMemoriesOfAssistant(assistantId)
            chatEpisodeDAO.deleteEpisodesOfAssistant(assistantId)
            memoryIds.forEach { id ->
                embeddingCacheDAO.deleteByMemoryId(id, MemoryType.CORE)
            }
            episodeIds.forEach { id ->
                embeddingCacheDAO.deleteByMemoryId(id, MemoryType.EPISODIC)
            }
            memoryIds to episodeIds
        }
        removeCachedEmbeddings(memoryIds, MemoryType.CORE)
        removeCachedEmbeddings(episodeIds, MemoryType.EPISODIC)
    }

    suspend fun deleteEpisode(id: Int) {
        database.withTransaction {
            chatEpisodeDAO.deleteEpisode(id)
            embeddingCacheDAO.deleteByMemoryId(id, MemoryType.EPISODIC)
        }
        removeCachedEmbeddings(listOf(id), MemoryType.EPISODIC)
    }

    suspend fun deleteEpisodesByConversationId(conversationId: String): Int {
        val episodeIds = database.withTransaction {
            val ids = chatEpisodeDAO.getEpisodeIdsByConversationId(conversationId)
            if (ids.isNotEmpty()) {
                chatEpisodeDAO.deleteEpisodeByConversationId(conversationId)
                ids.forEach { id ->
                    embeddingCacheDAO.deleteByMemoryId(id, MemoryType.EPISODIC)
                }
            }
            ids
        }
        removeCachedEmbeddings(episodeIds, MemoryType.EPISODIC)
        return episodeIds.size
    }

    suspend fun deleteLegacyEpisodesForConversation(
        assistantId: String,
        conversationStartTime: Long,
    ): Int {
        val episodeIds = database.withTransaction {
            val ids = chatEpisodeDAO.getLegacyEpisodeIdsForConversation(
                assistantId = assistantId,
                conversationStartTime = conversationStartTime,
            )
            ids.forEach { id ->
                chatEpisodeDAO.deleteEpisode(id)
                embeddingCacheDAO.deleteByMemoryId(id, MemoryType.EPISODIC)
            }
            ids
        }
        removeCachedEmbeddings(episodeIds, MemoryType.EPISODIC)
        return episodeIds.size
    }

    fun invalidateEmbeddingCache(memoryId: Int, memoryType: Int) {
        removeCachedEmbeddings(listOf(memoryId), memoryType)
    }

    private fun removeCachedEmbeddings(ids: Collection<Int>, memoryType: Int) {
        if (ids.isEmpty()) return
        val idSet = ids.toHashSet()
        embeddingCache.keys.removeAll { key ->
            val parts = key.split(':', limit = 3)
            parts.size == 3 &&
                parts[0].toIntOrNull() == memoryType &&
                parts[1].toIntOrNull() in idSet
        }
    }

    suspend fun updateContent(id: Int, content: String): AssistantMemory {
        val memory = memoryDAO.getMemoryById(id) ?: error("Memory not found")
        val chunks = MemoryChunker.chunkText(content)
        val embeddingResult = try {
            embeddingService.embedBatch(chunks, memory.assistantId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Core memory updated without an embedding: ${e.message}")
            null
        }
        val floatArrays = embeddingResult?.embeddings?.map { it.toFloatArray() }
        val blob = floatArrays?.toByteArray()

        val newMemory = memory.copy(
            content = content,
            embedding = null,
            embeddingBlob = blob,
            embeddingModelId = embeddingResult?.modelId,
        )
        memoryDAO.updateMemory(newMemory)
        runCatching {
            val now = System.currentTimeMillis()
            val temporalDao = database.temporalMemoryDao()
            val updated = temporalDao.updateMirroredClaimByLegacyId(
                legacyMemoryId = id,
                statement = content,
                embeddingBlob = blob,
                embeddingModelId = embeddingResult?.modelId,
                recordedAt = now,
                status = MemoryClaimStatus.ACTIVE,
            )
            if (updated == 0) {
                temporalDao.insertClaimIgnore(newMemory.toMirroredClaim(now))
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Failed to mirror edit_memory #$id into memory_claim: ${e.message}")
        }

        // Invalidate old cache
        embeddingCacheDAO.deleteByMemoryId(id, MemoryType.CORE)
        embeddingCache.keys.removeAll { it.startsWith("${MemoryType.CORE}:$id:") }

        if (embeddingResult != null) {
            val modelId = embeddingResult.modelId
            embeddingCacheDAO.insertEmbedding(
                EmbeddingCacheEntity(
                    memoryId = id,
                    memoryType = MemoryType.CORE,
                    modelId = modelId,
                    embedding = "",
                    embeddingBlob = blob,
                )
            )
            embeddingCache["${MemoryType.CORE}:$id:$modelId"] =
                embeddingResult.embeddings.map { it.toFloatArray() }
        }

        val result = AssistantMemory(
            id = newMemory.id,
            content = newMemory.content,
            type = newMemory.type,
            hasEmbedding = embeddingResult != null,
            embeddingModelId = embeddingResult?.modelId,
            timestamp = newMemory.createdAt,
        )
        onMemoryChange?.invoke(memory.assistantId, MemoryChangeType.UPDATED, content)
        return result
    }

    suspend fun updateEpisodeContent(id: Int, content: String): AssistantMemory {
        val episode = chatEpisodeDAO.getEpisodeById(id) ?: error("Episode not found")
        val chunks = MemoryChunker.chunkText(content)
        val embeddingResult = try {
            embeddingService.embedBatch(chunks, episode.assistantId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Episodic memory updated without an embedding: ${e.message}")
            null
        }
        val floatArrays = embeddingResult?.embeddings?.map { it.toFloatArray() }
        val blob = floatArrays?.toByteArray()

        val newEpisode = episode.copy(
            content = content,
            embedding = null,
            embeddingBlob = blob,
            embeddingModelId = embeddingResult?.modelId,
        )
        chatEpisodeDAO.insertEpisode(newEpisode)

        // Invalidate old cache
        embeddingCacheDAO.deleteByMemoryId(id, MemoryType.EPISODIC)
        embeddingCache.keys.removeAll { it.startsWith("${MemoryType.EPISODIC}:$id:") }

        if (embeddingResult != null) {
            val modelId = embeddingResult.modelId
            embeddingCacheDAO.insertEmbedding(
                EmbeddingCacheEntity(
                    memoryId = id,
                    memoryType = MemoryType.EPISODIC,
                    modelId = modelId,
                    embedding = "",
                    embeddingBlob = blob,
                )
            )
            embeddingCache["${MemoryType.EPISODIC}:$id:$modelId"] =
                embeddingResult.embeddings.map { it.toFloatArray() }
        }

        return AssistantMemory(
            id = -newEpisode.id,
            content = newEpisode.content,
            type = MemoryType.EPISODIC,
            hasEmbedding = embeddingResult != null,
            embeddingModelId = embeddingResult?.modelId,
            timestamp = newEpisode.startTime,
            significance = newEpisode.significance,
        )
    }

    suspend fun addMemory(
        assistantId: String,
        content: String,
        conversationId: String? = null,
        messageId: String? = null,
    ): AssistantMemory {
        val chunks = MemoryChunker.chunkText(content)
        val embeddingResult = try {
            embeddingService.embedBatch(chunks, assistantId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Core memory saved without an embedding: ${e.message}")
            null
        }
        val floatArrays = embeddingResult?.embeddings?.map { it.toFloatArray() }
        val blob = floatArrays?.toByteArray()

        val entity = MemoryEntity(
            assistantId = assistantId,
            content = content,
            embedding = null,
            embeddingBlob = blob,
            embeddingModelId = embeddingResult?.modelId,
            type = MemoryType.CORE,
            createdAt = System.currentTimeMillis(),
            lastAccessedAt = System.currentTimeMillis(),
            conversationId = conversationId,
            messageId = messageId,
        )

        val id = memoryDAO.insertMemory(entity)
        runCatching {
            database.temporalMemoryDao().insertClaimIgnore(
                entity.copy(id = id.toInt()).toMirroredClaim(System.currentTimeMillis())
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Failed to mirror create_memory #${id.toInt()} into memory_claim: ${e.message}")
        }

        if (embeddingResult != null) {
             val modelId = embeddingResult.modelId
             embeddingCacheDAO.insertEmbedding(
                EmbeddingCacheEntity(
                    memoryId = id.toInt(),
                    memoryType = MemoryType.CORE,
                    modelId = modelId,
                    embedding = "",
                    embeddingBlob = blob
                )
             )
             embeddingCache["${MemoryType.CORE}:${id.toInt()}:$modelId"] =
                 embeddingResult.embeddings.map { it.toFloatArray() }
        }

        val result = AssistantMemory(
            id = id.toInt(),
            content = content,
            type = MemoryType.CORE,
            hasEmbedding = embeddingResult != null,
            embeddingModelId = embeddingResult?.modelId,
            timestamp = entity.createdAt,
        )
        onMemoryChange?.invoke(assistantId, MemoryChangeType.CREATED, content)
        return result
    }

    suspend fun deleteMemory(id: Int) {
        if (id < 0) error("Cannot delete episodic memories via tool — they are auto-managed")
        val memory = memoryDAO.getMemoryById(id)
        database.withTransaction {
            memoryDAO.deleteMemory(id)
            embeddingCacheDAO.deleteByMemoryId(id, MemoryType.CORE)
            database.temporalMemoryDao().setClaimStatusByLegacyId(
                legacyMemoryId = id,
                status = MemoryClaimStatus.CLOSED,
                recordedAt = System.currentTimeMillis(),
            )
        }
        removeCachedEmbeddings(listOf(id), MemoryType.CORE)
        if (memory != null) {
            onMemoryChange?.invoke(memory.assistantId, MemoryChangeType.DELETED, memory.content)
        }
    }

    /**
     * Retrieve relevant memories with scores for debugging
     */
    suspend fun retrieveRelevantMemoriesWithScores(assistantId: String, query: String, limit: Int = 5, similarityThreshold: Float = 0.5f): List<Pair<AssistantMemory, Float>> {
        return retrieveRelevantMemoriesWithScores(
            assistantId = assistantId,
            query = query,
            limit = limit,
            similarityThreshold = similarityThreshold,
            includeCore = true,
            includeEpisodes = true
        )
    }

    suspend fun retrieveRelevantMemories(
        assistantId: String,
        query: String,
        limit: Int = 5,
        similarityThreshold: Float = 0.5f,
        includeCore: Boolean = true,
        includeEpisodes: Boolean = true
    ): List<AssistantMemory> {
        val safeLimit = limit.coerceIn(1, MAX_RETRIEVAL_LIMIT)
        val outcome = retrieveRelevantMemoriesOutcome(
            assistantId, query, safeLimit, similarityThreshold, includeCore, includeEpisodes
        )
        val matches = outcome.matches.map { it.first }
        if (matches.isNotEmpty()) return matches
        if (outcome.vectorPathAvailable) return emptyList()

        // A provider outage, stale/incompatible vectors, or unavailable local runtime must not turn
        // a healthy durable memory store into an empty context forever. Do not use this fallback
        // merely because healthy vector search found no relevant match.
        val fallback = durableRecallFallback(
            assistantId = assistantId,
            limit = minOf(safeLimit, DURABLE_FALLBACK_LIMIT),
            includeCore = includeCore,
            includeEpisodes = includeEpisodes,
        )
        if (fallback.isNotEmpty()) {
            PlatformLog.w(
                TAG,
                "Vector recall unavailable; using ${fallback.size} durable fallback memories",
            )
        }
        return fallback
    }

    suspend fun retrieveRelevantMemoriesWithScores(
        assistantId: String,
        query: String,
        limit: Int = 5,
        similarityThreshold: Float = 0.5f,
        includeCore: Boolean = true,
        includeEpisodes: Boolean = true
    ): List<Pair<AssistantMemory, Float>> = retrieveRelevantMemoriesOutcome(
        assistantId = assistantId,
        query = query,
        limit = limit,
        similarityThreshold = similarityThreshold,
        includeCore = includeCore,
        includeEpisodes = includeEpisodes,
    ).matches

    private suspend fun retrieveRelevantMemoriesOutcome(
        assistantId: String,
        query: String,
        limit: Int,
        similarityThreshold: Float,
        includeCore: Boolean,
        includeEpisodes: Boolean,
    ): RecallOutcome = coroutineScope {
        val safeLimit = limit.coerceIn(1, MAX_RETRIEVAL_LIMIT)
        val queryEmbedding = try {
            embeddingService.embed(query, assistantId).toFloatArray()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Vector query unavailable; using lexical memory retrieval: ${e.message}")
            null
        }

        // Fetch a reasonable number of candidates to avoid OOM while ensuring strong recall
        val fetchLimit = (safeLimit * 50).coerceIn(500, 1000)

        // Get both core memories and episodes with limit
        val memories = if (includeCore) memoryDAO.getMemoriesOfAssistantLimited(assistantId, fetchLimit) else emptyList()
        val episodes = if (includeEpisodes) chatEpisodeDAO.getEpisodesOfAssistantLimited(assistantId, fetchLimit) else emptyList()
        var hasCompatibleStoredEmbedding = false

        val memoryScores = memories.mapNotNull { memory ->
                val embeddings = if (queryEmbedding != null) getStoredEmbeddings(
                    memoryId = memory.id,
                    memoryType = MemoryType.CORE,
                    assistantId = assistantId,
                    existingEmbedding = memory.embedding,
                    existingBlob = memory.embeddingBlob,
                    existingModelId = memory.embeddingModelId
                ) else null

                val compatibleEmbeddings = if (queryEmbedding != null) {
                    embeddings.orEmpty().filter { it.isNotEmpty() && it.size == queryEmbedding.size }
                } else {
                    emptyList()
                }
                if (compatibleEmbeddings.isNotEmpty()) hasCompatibleStoredEmbedding = true
                val similarity = if (queryEmbedding != null) {
                    compatibleEmbeddings.maxOfOrNull { VectorEngine.cosineSimilarity(queryEmbedding, it) }
                } else null
                val keywordScore = calculateKeywordScore(query, memory.content)
                if (similarity == null && keywordScore <= 0f) return@mapNotNull null
                val score = if (similarity != null) {
                    (((similarity * 0.8f) + (keywordScore * 0.2f)) * 1.05f) + 0.05f
                } else {
                    0.1f + (keywordScore * 0.9f)
                }

                if (MemoryVectorMath.passesRecallThreshold(score, keywordScore, similarityThreshold)) {
                    Triple(memory, score, true)
                } else null
        }

        val episodeScores = episodes.mapNotNull { episode ->
                val embeddings = if (queryEmbedding != null) getStoredEmbeddings(
                    memoryId = episode.id,
                    memoryType = MemoryType.EPISODIC,
                    assistantId = assistantId,
                    existingEmbedding = episode.embedding,
                    existingBlob = episode.embeddingBlob,
                    existingModelId = episode.embeddingModelId
                ) else null

                val compatibleEmbeddings = if (queryEmbedding != null) {
                    embeddings.orEmpty().filter { it.isNotEmpty() && it.size == queryEmbedding.size }
                } else {
                    emptyList()
                }
                if (compatibleEmbeddings.isNotEmpty()) hasCompatibleStoredEmbedding = true
                val similarity = if (queryEmbedding != null) {
                    compatibleEmbeddings.maxOfOrNull { VectorEngine.cosineSimilarity(queryEmbedding, it) }
                } else null
                val keywordScore = calculateKeywordScore(query, episode.content)
                if (similarity == null && keywordScore <= 0f) return@mapNotNull null
                val combinedScore = if (similarity != null) {
                    (similarity * 0.8f) + (keywordScore * 0.2f)
                } else {
                    keywordScore
                }

                val ageInMillis = System.currentTimeMillis() - episode.startTime
                val ageInDays = ageInMillis / (1000.0 * 60 * 60 * 24)
                val recency = (1.0 / (1.0 + (ageInDays / 7.0))).toFloat()

                val score = (combinedScore * 0.7f) + (recency * 0.3f)

                if (MemoryVectorMath.passesRecallThreshold(score, keywordScore, similarityThreshold)) {
                    Triple(episode as Any, score, false)
                } else null
        }

        // Combine and sort by score
        val allScored = (memoryScores + episodeScores).sortedByDescending { it.second }

        // Update lastAccessedAt for retrieved memories in a single transaction
        val retrieved = allScored.take(safeLimit)
        if (retrieved.isNotEmpty()) {
            val now = System.currentTimeMillis()
            database.withTransaction {
                retrieved.forEach { (item, _, isMemory) ->
                    if (isMemory) {
                        val memory = item as MemoryEntity
                        memoryDAO.updateMemory(memory.copy(lastAccessedAt = now))
                    } else {
                        val episode = item as ChatEpisodeEntity
                        chatEpisodeDAO.insertEpisode(episode.copy(lastAccessedAt = now))
                    }
                }
            }
        }

        val matches = allScored.take(safeLimit).mapNotNull { triple ->
            val item = triple.first
            val score = triple.second
            val isMemory = triple.third

            if (isMemory) {
                val memory = item as MemoryEntity
                Pair<AssistantMemory, Float>(AssistantMemory(memory.id, memory.content, memory.type, !memory.embedding.isNullOrBlank() || memory.embeddingBlob != null, memory.embeddingModelId, memory.createdAt), score)
            } else {
                val episode = item as ChatEpisodeEntity
                // Convert episode to AssistantMemory with a negative ID to distinguish
                Pair<AssistantMemory, Float>(
                    AssistantMemory(
                        id = -episode.id,
                        content = episode.content,
                        type = MemoryType.EPISODIC,
                        hasEmbedding = !episode.embedding.isNullOrBlank() || episode.embeddingBlob != null,
                        embeddingModelId = episode.embeddingModelId,
                        timestamp = episode.startTime,
                        significance = episode.significance,
                    ),
                    score,
                )
            }
        }
        RecallOutcome(
            matches = matches,
            vectorPathAvailable = queryEmbedding != null && hasCompatibleStoredEmbedding,
        )
    }

    private suspend fun durableRecallFallback(
        assistantId: String,
        limit: Int,
        includeCore: Boolean,
        includeEpisodes: Boolean,
    ): List<AssistantMemory> {
        if (limit <= 0 || (!includeCore && !includeEpisodes)) return emptyList()
        val core = if (includeCore) {
            memoryDAO.getMemoriesOfAssistantLimited(assistantId, limit)
                .map { memory ->
                    AssistantMemory(
                        id = memory.id,
                        content = memory.content,
                        type = memory.type,
                        hasEmbedding = !memory.embedding.isNullOrBlank() || memory.embeddingBlob != null,
                        embeddingModelId = memory.embeddingModelId,
                        timestamp = memory.createdAt,
                    )
                }
        } else {
            emptyList()
        }
        val episodes = if (includeEpisodes) {
            chatEpisodeDAO.getEpisodesOfAssistantLimited(assistantId, limit)
                .map { episode ->
                    AssistantMemory(
                        id = -episode.id,
                        content = episode.content,
                        type = MemoryType.EPISODIC,
                        hasEmbedding = !episode.embedding.isNullOrBlank() || episode.embeddingBlob != null,
                        embeddingModelId = episode.embeddingModelId,
                        timestamp = episode.startTime,
                        significance = episode.significance,
                    )
                }
        } else {
            emptyList()
        }

        // Keep both stores represented when possible, then fill the remaining small safety budget
        // by recency. This is intentionally bounded so fallback cannot swamp normal chat context.
        val selected = mutableListOf<AssistantMemory>()
        core.firstOrNull()?.let(selected::add)
        episodes.firstOrNull()?.let(selected::add)
        (core.drop(1) + episodes.drop(1))
            .sortedByDescending { it.timestamp }
            .forEach { memory ->
                if (selected.size < limit) selected += memory
            }
        return selected.take(limit)
    }

    private data class StoredEmbedding(val modelId: String, val vectors: List<FloatArray>)
    private data class RecallOutcome(
        val matches: List<Pair<AssistantMemory, Float>>,
        val vectorPathAvailable: Boolean,
    )

    private suspend fun buildEmbedding(content: String, assistantId: String): StoredEmbedding {
        val result = embeddingService.embedBatch(MemoryChunker.chunkText(content), assistantId)
        return StoredEmbedding(result.modelId, result.embeddings.map { it.toFloatArray() })
    }

    private suspend fun persistCoreEmbedding(memory: MemoryEntity, stored: StoredEmbedding) {
        val blob = stored.vectors.toByteArray()
        database.withTransaction {
            val latest = memoryDAO.getMemoryById(memory.id)
                ?: throw IllegalStateException("Core memory ${memory.id} was deleted during embedding")
            if (latest.content != memory.content) {
                throw IllegalStateException("Core memory ${memory.id} changed during embedding")
            }
            memoryDAO.updateMemory(
                latest.copy(embedding = null, embeddingBlob = blob, embeddingModelId = stored.modelId)
            )
            embeddingCacheDAO.insertEmbedding(
                EmbeddingCacheEntity(
                    memoryId = memory.id,
                    memoryType = MemoryType.CORE,
                    modelId = stored.modelId,
                    embedding = "",
                    embeddingBlob = blob,
                )
            )
        }
        embeddingCache["${MemoryType.CORE}:${memory.id}:${stored.modelId}"] = stored.vectors
    }

    private suspend fun persistEpisodeEmbedding(episode: ChatEpisodeEntity, stored: StoredEmbedding) {
        val blob = stored.vectors.toByteArray()
        database.withTransaction {
            val latest = chatEpisodeDAO.getEpisodeById(episode.id)
                ?: throw IllegalStateException("Episodic memory ${episode.id} was deleted during embedding")
            if (latest.content != episode.content) {
                throw IllegalStateException("Episodic memory ${episode.id} changed during embedding")
            }
            chatEpisodeDAO.insertEpisode(
                latest.copy(embedding = null, embeddingBlob = blob, embeddingModelId = stored.modelId)
            )
            embeddingCacheDAO.insertEmbedding(
                EmbeddingCacheEntity(
                    memoryId = episode.id,
                    memoryType = MemoryType.EPISODIC,
                    modelId = stored.modelId,
                    embedding = "",
                    embeddingBlob = blob,
                )
            )
        }
        embeddingCache["${MemoryType.EPISODIC}:${episode.id}:${stored.modelId}"] = stored.vectors
    }

    private suspend fun cachedEmbedding(
        id: Int,
        type: Int,
        contentEmbedding: String?,
        contentBlob: ByteArray?,
        contentModelId: String?,
        assistantId: String,
    ): StoredEmbedding? {
        val modelId = embeddingService.getEmbeddingModelId(assistantId)
        val vectors = getStoredEmbeddings(
            memoryId = id,
            memoryType = type,
            assistantId = assistantId,
            existingEmbedding = contentEmbedding,
            existingBlob = contentBlob,
            existingModelId = contentModelId,
        ) ?: return null
        return StoredEmbedding(modelId, vectors)
    }

    /** Force-rebuilds every Core and Episodic embedding with the currently selected model. */
    suspend fun regenerateEmbeddings(
        assistantId: String,
        onProgress: (Int, Int) -> Unit
    ): Pair<Int, Int> {
        val allMemories = memoryDAO.getMemoriesOfAssistant(assistantId)
        val allEpisodes = chatEpisodeDAO.getEpisodesOfAssistant(assistantId)
        val total = allMemories.size + allEpisodes.size
        var current = 0
        var successCount = 0
        var failureCount = 0
        var providerFailure: Exception? = null

        onProgress(0, total)
        if (total == 0) return 0 to 0

        allMemories.forEach { memory ->
            current++
            try {
                providerFailure?.let { throw it }
                persistCoreEmbedding(memory, buildEmbedding(memory.content, assistantId))
                successCount++
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e is EmbeddingUnavailableException) providerFailure = providerFailure ?: e
                PlatformLog.w(TAG, "Unable to rebuild Core memory ${memory.id}: ${e.message}")
                failureCount++
            }
            onProgress(current, total)
        }

        allEpisodes.forEach { episode ->
            current++
            try {
                providerFailure?.let { throw it }
                persistEpisodeEmbedding(episode, buildEmbedding(episode.content, assistantId))
                successCount++
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e is EmbeddingUnavailableException) providerFailure = providerFailure ?: e
                PlatformLog.w(TAG, "Unable to rebuild Episodic memory ${episode.id}: ${e.message}")
                failureCount++
            }
            onProgress(current, total)
        }

        return successCount to failureCount
    }

    /**
     * Embed only memories that are missing embeddings or have wrong model.
     * Called during consolidation to fix any gaps without regenerating everything.
     *
     * @param assistantId The assistant ID to fix embeddings for
     * @return Pair of (successCount, failureCount)
     */
    suspend fun embedMissingMemories(assistantId: String): Pair<Int, Int> {
        val memories = memoryDAO.getMemoriesOfAssistant(assistantId)
        val episodes = chatEpisodeDAO.getEpisodesOfAssistant(assistantId)
        val currentModelId = embeddingService.getEmbeddingModelId(assistantId)

        var successCount = 0
        var failureCount = 0
        var providerFailure: Exception? = null

        // Filter to only memories that need embedding
        val memoriesNeedingEmbedding = memories.filter {
            decodeEmbeddings(it.embedding, it.embeddingBlob) == null || it.embeddingModelId != currentModelId
        }
        val episodesNeedingEmbedding = episodes.filter {
            decodeEmbeddings(it.embedding, it.embeddingBlob) == null || it.embeddingModelId != currentModelId
        }

        memoriesNeedingEmbedding.forEach { memory ->
            try {
                val cached = cachedEmbedding(
                    memory.id, MemoryType.CORE, memory.embedding, memory.embeddingBlob,
                    memory.embeddingModelId, assistantId,
                )
                val stored = cached ?: if (providerFailure == null) {
                    buildEmbedding(memory.content, assistantId)
                } else {
                    throw providerFailure
                }
                persistCoreEmbedding(memory, stored)
                successCount++
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e is EmbeddingUnavailableException) providerFailure = providerFailure ?: e
                PlatformLog.w(TAG, "Unable to repair Core memory ${memory.id}: ${e.message}")
                failureCount++
            }
        }

        episodesNeedingEmbedding.forEach { episode ->
            try {
                val cached = cachedEmbedding(
                    episode.id, MemoryType.EPISODIC, episode.embedding, episode.embeddingBlob,
                    episode.embeddingModelId, assistantId,
                )
                val stored = cached ?: if (providerFailure == null) {
                    buildEmbedding(episode.content, assistantId)
                } else {
                    throw providerFailure
                }
                persistEpisodeEmbedding(episode, stored)
                successCount++
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e is EmbeddingUnavailableException) providerFailure = providerFailure ?: e
                PlatformLog.w(TAG, "Unable to repair Episodic memory ${episode.id}: ${e.message}")
                failureCount++
            }
        }

        return successCount to failureCount
    }

    private data class MessageCandidate(
        val timestampMs: Long,
        val isFork: Boolean,
        val conversationCreateAtMs: Long,
        val conversationId: String,
        val conversationTitle: String,
        val messageId: String,
        val messageIndex: Int,
    )

    /**
     * Read-only dry run for provenance backfill scoped strictly to [assistantId].
     * Uses Kotlin local-timezone conversion on [me.rerere.ai.ui.UIMessage.createdAt]
     * (never SQLite strftime) and skips soft-deleted conversations.
     */
    suspend fun previewProvenanceBackfill(assistantId: String): ProvenanceBackfillPlan {
        val nullMemories = memoryDAO.getMemoriesMissingProvenance(assistantId)
        val conversationDAO = database.conversationDao()
        val tz = TimeZone.currentSystemDefault()
        val bestByTimestamp = HashMap<Long, MessageCandidate>()
        val createAtCounts = HashMap<Long, Int>()
        var oldestMessageMs: Long? = null
        var newestMessageMs: Long? = null
        var offset = 0

        while (true) {
            val batch = conversationDAO.getActiveConversationsOfAssistantBatch(
                assistantId = assistantId,
                limit = PROVENANCE_CONVERSATION_BATCH_SIZE,
                offset = offset,
            )
            if (batch.isEmpty()) break
            for (entity in batch) {
                createAtCounts[entity.createAt] = (createAtCounts[entity.createAt] ?: 0) + 1
                val nodes = runCatching {
                    JsonInstant.decodeFromString<List<MessageNode>>(entity.nodes)
                }.getOrNull().orEmpty()
                val messages = nodes.currentVersionMessagesIncludingDeleted()
                for ((msgIdx, msg) in messages.withIndex()) {
                    val msgMs = msg.createdAt.toInstant(tz).toEpochMilliseconds()
                    if (oldestMessageMs == null || msgMs < oldestMessageMs) {
                        oldestMessageMs = msgMs
                    }
                    if (newestMessageMs == null || msgMs > newestMessageMs) {
                        newestMessageMs = msgMs
                    }
                    val candidate = MessageCandidate(
                        timestampMs = msgMs,
                        isFork = entity.isFork,
                        conversationCreateAtMs = entity.createAt,
                        conversationId = entity.id,
                        conversationTitle = entity.title,
                        messageId = msg.id.toString(),
                        messageIndex = msgIdx,
                    )
                    val existing = bestByTimestamp[msgMs]
                    if (existing == null || MESSAGE_CANDIDATE_TIE_BREAKER.compare(candidate, existing) < 0) {
                        bestByTimestamp[msgMs] = candidate
                    }
                }
            }
            offset += batch.size
            if (batch.size < PROVENANCE_CONVERSATION_BATCH_SIZE) break
        }

        val sharedCreateAtSet = createAtCounts.filterValues { it > 1 }.keys
        val sortedTimeline = bestByTimestamp.values.sortedBy { it.timestampMs }

        val matches = ArrayList<ProvenanceBackfillMatch>(nullMemories.size)
        val staleMatches = ArrayList<ProvenanceBackfillMatch>()
        var olderThanOldestCount = 0
        var orphanedCount = 0
        var sharedCreateAtMatchCount = 0
        var within1Minute = 0
        var within1Hour = 0
        var within6Hours = 0
        var within24Hours = 0
        var over24Hours = 0

        for (memory in nullMemories) {
            if (oldestMessageMs != null && memory.createdAt < oldestMessageMs) {
                olderThanOldestCount++
            }
            val candidate = findNearestPrecedingCandidate(sortedTimeline, memory.createdAt)
            if (candidate == null) {
                orphanedCount++
                continue
            }
            val isSharedCreateAt = candidate.conversationCreateAtMs in sharedCreateAtSet
            if (isSharedCreateAt) {
                sharedCreateAtMatchCount++
            }
            val previewText = memory.content
                .replace('\n', ' ')
                .trim()
                .let { if (it.length > 90) it.take(90) + "…" else it }
            val match = ProvenanceBackfillMatch(
                memoryId = memory.id,
                memoryPreview = previewText,
                memoryCreatedAtMs = memory.createdAt,
                conversationId = candidate.conversationId,
                conversationTitle = candidate.conversationTitle.ifBlank { candidate.conversationId.take(8) },
                messageId = candidate.messageId,
                messageTimestampMs = candidate.timestampMs,
                isSharedCreateAtConversation = isSharedCreateAt,
            )
            matches.add(match)
            when {
                match.gapMs <= GAP_1_MINUTE_MS -> within1Minute++
                match.gapMs <= GAP_1_HOUR_MS -> within1Hour++
                match.gapMs <= GAP_6_HOURS_MS -> within6Hours++
                match.gapMs <= STALE_PROVENANCE_GAP_MS -> within24Hours++
                else -> {
                    over24Hours++
                    staleMatches.add(match)
                }
            }
        }

        return ProvenanceBackfillPlan(
            nullProvenanceCount = nullMemories.size,
            oldestMessageMs = oldestMessageMs,
            newestMessageMs = newestMessageMs,
            olderThanOldestMessageCount = olderThanOldestCount,
            sharedCreateAtMatchCount = sharedCreateAtMatchCount,
            matchedCount = matches.size,
            orphanedCount = orphanedCount,
            gapHistogram = ProvenanceGapHistogram(
                within1Minute = within1Minute,
                within1Hour = within1Hour,
                within6Hours = within6Hours,
                within24Hours = within24Hours,
                over24Hours = over24Hours,
            ),
            staleMatches = staleMatches,
            matches = matches,
        )
    }

    private data class DecodedConvForAudit(
        val assistantId: String,
        val title: String,
        val deletedAt: Long?,
        val messageById: Map<String, me.rerere.ai.ui.UIMessage>,
    )

    /**
     * Read-only audit of existing stored provenance (conversation_id IS NOT NULL)
     * scoped to [assistantId]. Uses the exact same Kotlin local-timezone conversion
     * and 5-bucket gap histogram as [previewProvenanceBackfill].
     */
    suspend fun auditStoredProvenance(assistantId: String): ProvenanceAuditResult {
        val memories = memoryDAO.getMemoriesWithProvenance(assistantId)
        val conversationDAO = database.conversationDao()
        val tz = TimeZone.currentSystemDefault()
        val convCache = HashMap<String, DecodedConvForAudit?>()

        var resolvedCount = 0
        var deletedSourceCount = 0
        var unresolvedCount = 0
        var within1Minute = 0
        var within1Hour = 0
        var within6Hours = 0
        var within24Hours = 0
        var over24Hours = 0
        val staleMatches = ArrayList<ProvenanceBackfillMatch>()

        for (memory in memories) {
            val rawConvId = memory.conversationId?.takeIf { it.isNotBlank() }
            val rawMsgId = memory.messageId?.takeIf { it.isNotBlank() }
            if (rawConvId == null || rawMsgId == null) {
                unresolvedCount++
                continue
            }
            val decodedConv = convCache.getOrPut(rawConvId) {
                val entity = conversationDAO.getConversationById(rawConvId) ?: return@getOrPut null
                val nodes = runCatching {
                    JsonInstant.decodeFromString<List<MessageNode>>(entity.nodes)
                }.getOrNull().orEmpty()
                val msgMap = nodes.currentVersionMessagesIncludingDeleted()
                    .associateBy { it.id.toString() }
                DecodedConvForAudit(
                    assistantId = entity.assistantId,
                    title = entity.title,
                    deletedAt = entity.deletedAt,
                    messageById = msgMap,
                )
            }
            if (decodedConv == null || decodedConv.assistantId != assistantId) {
                unresolvedCount++
                continue
            }
            val matchedMsg = decodedConv.messageById[rawMsgId]
            val isDeleted = decodedConv.deletedAt != null || matchedMsg?.deleted == true
            if (matchedMsg == null) {
                if (decodedConv.deletedAt != null) {
                    deletedSourceCount++
                } else {
                    unresolvedCount++
                }
                continue
            }
            if (isDeleted) {
                deletedSourceCount++
            } else {
                resolvedCount++
            }
            val msgMs = matchedMsg.createdAt.toInstant(tz).toEpochMilliseconds()
            val previewText = memory.content
                .replace('\n', ' ')
                .trim()
                .let { if (it.length > 90) it.take(90) + "…" else it }
            val match = ProvenanceBackfillMatch(
                memoryId = memory.id,
                memoryPreview = previewText,
                memoryCreatedAtMs = memory.createdAt,
                conversationId = rawConvId,
                conversationTitle = decodedConv.title.ifBlank { rawConvId.take(8) },
                messageId = rawMsgId,
                messageTimestampMs = msgMs,
                isSharedCreateAtConversation = false,
            )
            when {
                match.gapMs <= GAP_1_MINUTE_MS -> within1Minute++
                match.gapMs <= GAP_1_HOUR_MS -> within1Hour++
                match.gapMs <= GAP_6_HOURS_MS -> within6Hours++
                match.gapMs <= STALE_PROVENANCE_GAP_MS -> within24Hours++
                else -> {
                    over24Hours++
                    staleMatches.add(match)
                }
            }
        }

        return ProvenanceAuditResult(
            totalWithSource = memories.size,
            resolvedCount = resolvedCount,
            deletedSourceCount = deletedSourceCount,
            unresolvedCount = unresolvedCount,
            gapHistogram = ProvenanceGapHistogram(
                within1Minute = within1Minute,
                within1Hour = within1Hour,
                within6Hours = within6Hours,
                within24Hours = within24Hours,
                over24Hours = over24Hours,
            ),
            staleMatches = staleMatches,
        )
    }

    /**
     * Applies a previewed provenance backfill plan inside a single Room transaction.
     * Safe to re-run: only updates rows where conversation_id IS NULL.
     */
    suspend fun applyProvenanceBackfill(
        assistantId: String,
        plan: ProvenanceBackfillPlan,
    ): ProvenanceBackfillApplyResult {
        var updatedCount = 0
        database.withTransaction {
            for (match in plan.matches) {
                updatedCount += memoryDAO.backfillProvenanceIfNull(
                    assistantId = assistantId,
                    id = match.memoryId,
                    conversationId = match.conversationId,
                    messageId = match.messageId,
                )
            }
        }
        return ProvenanceBackfillApplyResult(
            updatedCount = updatedCount,
            orphanedCount = plan.orphanedCount,
            staleMatchCount = plan.staleMatches.size,
            sharedCreateAtMatchCount = plan.sharedCreateAtMatchCount,
        )
    }

    private fun findNearestPrecedingCandidate(
        timeline: List<MessageCandidate>,
        targetMs: Long,
    ): MessageCandidate? {
        if (timeline.isEmpty() || targetMs < timeline.first().timestampMs) return null
        var low = 0
        var high = timeline.lastIndex
        var best = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (timeline[mid].timestampMs <= targetMs) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return if (best >= 0) timeline[best] else null
    }

    private fun MemoryEntity.toMirroredClaim(nowMs: Long = System.currentTimeMillis()): MemoryClaimEntity =
        MemoryClaimEntity(
            assistantId = assistantId,
            subject = "",
            predicate = "",
            objectValue = null,
            statement = content,
            kind = MemoryClaimKind.DURATIVE,
            status = MemoryClaimStatus.ACTIVE,
            confidence = 1f,
            importance = 3,
            sensitivity = MemorySensitivity.NORMAL,
            observedAt = createdAt,
            recordedAt = nowMs,
            source = MemorySourceKind.EXTRACTED,
            sourceConversationId = conversationId,
            sourceMessageId = messageId,
            embeddingBlob = embeddingBlob,
            embeddingModelId = embeddingModelId,
            legacyMemoryId = id,
        )

    /**
     * Stage B write-only mirror helper for receipt-sheet direct edits.
     */
    suspend fun mirrorClaimStatementUpdate(memoryId: Int, newStatement: String) {
        runCatching {
            val now = System.currentTimeMillis()
            val temporalDao = database.temporalMemoryDao()
            val existing = memoryDAO.getMemoryById(memoryId)
            val updated = temporalDao.updateMirroredClaimByLegacyId(
                legacyMemoryId = memoryId,
                statement = newStatement,
                embeddingBlob = existing?.embeddingBlob,
                embeddingModelId = existing?.embeddingModelId,
                recordedAt = now,
                status = MemoryClaimStatus.ACTIVE,
            )
            if (updated == 0 && existing != null) {
                temporalDao.insertClaimIgnore(existing.copy(content = newStatement).toMirroredClaim(now))
            }
        }.onFailure { e ->
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Failed to mirror receipt edit #$memoryId into memory_claim: ${e.message}")
        }
    }

    /**
     * Stage B write-only mirror helper for receipt-sheet direct deletes (never hard-deletes claim).
     */
    suspend fun mirrorClaimSoftClose(memoryId: Int) {
        runCatching {
            database.temporalMemoryDao().setClaimStatusByLegacyId(
                legacyMemoryId = memoryId,
                status = MemoryClaimStatus.CLOSED,
                recordedAt = System.currentTimeMillis(),
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            PlatformLog.w(TAG, "Failed to mirror receipt delete #$memoryId into memory_claim: ${e.message}")
        }
    }

    /**
     * Stage B idempotent one-time backfill: mirrors existing MemoryEntity rows into `memory_claim`
     * keyed by unique `legacy_memory_id`. Does NOT populate FTS tables and never overwrites existing claims.
     *
     * @return Pair of (mirroredCount, skippedCount)
     */
    suspend fun backfillLegacyMemoriesToClaimsIfNeeded(): Pair<Int, Int> {
        val allMemories = memoryDAO.getAllMemories()
        if (allMemories.isEmpty()) return 0 to 0
        val temporalDao = database.temporalMemoryDao()
        val existingLegacyIds = temporalDao.getMirroredLegacyMemoryIds().toHashSet()
        val missing = allMemories.filter { it.id !in existingLegacyIds }
        val skipped = allMemories.size - missing.size
        if (missing.isEmpty()) {
            return 0 to skipped
        }
        val now = System.currentTimeMillis()
        var mirrored = 0
        database.withTransaction {
            for (memory in missing) {
                val insertedId = temporalDao.insertClaimIgnore(memory.toMirroredClaim(now))
                if (insertedId != -1L) {
                    mirrored++
                }
            }
        }
        PlatformLog.i(TAG, "Stage B memory_claim backfill complete: mirrored=$mirrored, skipped=$skipped, total=${allMemories.size}")
        return mirrored to skipped
    }

    private companion object {
        const val TAG = "MemoryRepository"
        const val MAX_RETRIEVAL_LIMIT = 1_000
        const val DURABLE_FALLBACK_LIMIT = 3
        const val PROVENANCE_CONVERSATION_BATCH_SIZE = 20
        const val GAP_1_MINUTE_MS = 60L * 1000L
        const val GAP_1_HOUR_MS = 60L * 60L * 1000L
        const val GAP_6_HOURS_MS = 6L * 60L * 60L * 1000L
        const val STALE_PROVENANCE_GAP_MS = 24L * 60L * 60L * 1000L
        val MESSAGE_CANDIDATE_TIE_BREAKER = compareBy<MessageCandidate>(
            { it.isFork },
            { it.conversationCreateAtMs },
            { it.conversationId },
            { it.messageIndex },
        )
    }
}
