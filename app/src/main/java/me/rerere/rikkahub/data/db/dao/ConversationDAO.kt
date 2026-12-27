package me.rerere.rikkahub.data.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import me.rerere.rikkahub.data.db.NodesChunker
import me.rerere.rikkahub.data.db.entity.ConversationEntity
import me.rerere.rikkahub.data.db.entity.ConversationMetaEntity
import me.rerere.rikkahub.data.db.entity.toConversationEntity
import me.rerere.rikkahub.data.repository.LightConversationEntity

@Dao
interface ConversationDAO {
    @Query("""
        UPDATE ConversationEntity SET context_summary = :summary,
            context_summary_up_to_index = :upToIndex, last_refresh_time = :refreshedAt
        WHERE id = :id AND nodes = :expectedNodes AND context_summary = :expectedSummary
            AND context_summary_up_to_index = :expectedIndex AND last_refresh_time = :expectedRefresh
    """)
    suspend fun updateContextSummaryIfUnchanged(
        id: String, summary: String, upToIndex: Int, refreshedAt: Long,
        expectedNodes: String, expectedSummary: String, expectedIndex: Int, expectedRefresh: Long,
    ): Int

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity ORDER BY update_at DESC")
    fun getAllLight(): Flow<List<LightConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId ORDER BY is_pinned DESC, update_at DESC")
    fun getConversationsOfAssistant(assistantId: String): Flow<List<LightConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId ORDER BY is_pinned DESC, update_at DESC")
    fun getConversationsOfAssistantPaging(assistantId: String): PagingSource<Int, LightConversationEntity>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId ORDER BY is_pinned DESC, update_at DESC LIMIT :limit")
    suspend fun getRecentConversationsOfAssistant(assistantId: String, limit: Int): List<LightConversationEntity>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId AND is_consolidated = 0 ORDER BY update_at ASC LIMIT :limit")
    suspend fun getPendingMemoryConversations(assistantId: String, limit: Int): List<LightConversationEntity>

    @Query(
        """
        SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt,
               update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork
        FROM conversationentity
        WHERE assistant_id = :assistantId
          AND is_consolidated = 1
          AND NOT EXISTS (
              SELECT 1 FROM ChatEpisodeEntity
              WHERE ChatEpisodeEntity.conversation_id = conversationentity.id
          )
        ORDER BY update_at DESC
        LIMIT :limit
        """
    )
    suspend fun getConsolidatedConversationsMissingEpisode(
        assistantId: String,
        limit: Int,
    ): List<LightConversationEntity>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversations(searchText: String): Flow<List<LightConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversationsPaging(searchText: String): PagingSource<Int, LightConversationEntity>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId AND (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversationsOfAssistant(assistantId: String, searchText: String): Flow<List<LightConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId AND (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversationsOfAssistantPaging(assistantId: String, searchText: String): PagingSource<Int, LightConversationEntity>

    @Query(
        """
        SELECT id, assistant_id, title, create_at, update_at, truncate_index, suggestions, is_pinned,
               is_consolidated, enabled_mode_ids, enabled_lorebook_ids, enabled_additional_context_ids,
               context_summary, context_summary_up_to_index, last_prune_time, last_prune_message_count,
               last_refresh_time, is_fork, last_model_id
        FROM conversationentity WHERE id = :id
        """
    )
    suspend fun getConversationMetaById(id: String): ConversationMetaEntity?

    @Query("SELECT length(nodes) FROM conversationentity WHERE id = :id")
    suspend fun getConversationNodesLength(id: String): Int?

    @Query("SELECT substr(nodes, :start + 1, :length) FROM conversationentity WHERE id = :id")
    suspend fun getConversationNodesChunk(id: String, start: Int, length: Int): String?

    suspend fun getConversationById(id: String): ConversationEntity? {
        val meta = getConversationMetaById(id) ?: return null
        val totalLength = getConversationNodesLength(id) ?: return null
        val nodes = NodesChunker.assemble(totalLength) { start, length ->
            getConversationNodesChunk(id, start, length)
        } ?: return null
        return meta.toConversationEntity(nodes)
    }

    @Insert
    suspend fun insert(conversation: ConversationEntity)

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Delete
    suspend fun delete(conversation: ConversationEntity)

    @Query("UPDATE conversationentity SET is_pinned = :isPinned WHERE id = :id")
    suspend fun updatePinStatus(id: String, isPinned: Boolean)

    @Query("UPDATE conversationentity SET is_consolidated = :isConsolidated WHERE id = :id")
    suspend fun updateConsolidatedStatus(id: String, isConsolidated: Boolean)

    @Query("UPDATE conversationentity SET title = :title, update_at = :updateAt WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, updateAt: Long)

    // Stats queries for MenuVM optimization
    @Query("SELECT COUNT(*) FROM conversationentity")
    fun getConversationCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM conversationentity WHERE assistant_id = :assistantId")
    suspend fun getConversationCountOfAssistant(assistantId: String): Int

    @Query("SELECT DISTINCT assistant_id FROM conversationentity")
    suspend fun getDistinctAssistantIds(): List<String>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM conversationentity
            WHERE (nodes LIKE '%"role":"USER"%' OR nodes LIKE '%"role":"user"%')
              AND (nodes LIKE '%"role":"ASSISTANT"%' OR nodes LIKE '%"role":"assistant"%')
            LIMIT 1
        )
        """
    )
    suspend fun hasUserAssistantConversation(): Boolean

    // Batch query for backfill tasks to prevent OOM
    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity ORDER BY update_at DESC LIMIT :limit OFFSET :offset")
    suspend fun getBackfillDataBatch(limit: Int, offset: Int): List<LightConversationEntity>
}
