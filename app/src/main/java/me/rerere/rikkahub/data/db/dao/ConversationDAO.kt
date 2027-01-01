package me.rerere.rikkahub.data.db.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import me.rerere.rikkahub.data.db.entity.ConversationEntity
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
    @Query("SELECT * FROM conversationentity WHERE deleted_at IS NULL ORDER BY is_pinned DESC, update_at DESC")
    fun getAll(): Flow<List<ConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE deleted_at IS NULL ORDER BY update_at DESC")
    fun getAllLight(): Flow<List<LightConversationEntity>>

    @Query("SELECT * FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL ORDER BY is_pinned DESC, update_at DESC")
    fun getConversationsOfAssistant(assistantId: String): Flow<List<ConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL ORDER BY is_pinned DESC, update_at DESC")
    fun getConversationsOfAssistantPaging(assistantId: String): PagingSource<Int, LightConversationEntity>

    @Query("SELECT * FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL ORDER BY is_pinned DESC, update_at DESC LIMIT :limit")
    suspend fun getRecentConversationsOfAssistant(assistantId: String, limit: Int): List<ConversationEntity>

    @Query("SELECT * FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL AND is_consolidated = 0 ORDER BY update_at ASC LIMIT :limit")
    suspend fun getPendingMemoryConversations(assistantId: String, limit: Int): List<ConversationEntity>

    @Query(
        """
        SELECT conversationentity.* FROM conversationentity
        WHERE assistant_id = :assistantId
          AND deleted_at IS NULL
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
    ): List<ConversationEntity>

    @Query("SELECT * FROM conversationentity WHERE deleted_at IS NULL AND (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversations(searchText: String): Flow<List<ConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE deleted_at IS NULL AND (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversationsPaging(searchText: String): PagingSource<Int, LightConversationEntity>

    @Query("SELECT * FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL AND (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversationsOfAssistant(assistantId: String, searchText: String): Flow<List<ConversationEntity>>

    @Query("SELECT id, assistant_id as assistantId, title, is_pinned as isPinned, create_at as createAt, update_at as updateAt, is_consolidated as isConsolidated, is_fork as isFork FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL AND (title LIKE '%' || :searchText || '%' OR nodes LIKE '%' || :searchText || '%') ORDER BY is_pinned DESC, update_at DESC")
    fun searchConversationsOfAssistantPaging(assistantId: String, searchText: String): PagingSource<Int, LightConversationEntity>

    @Query("SELECT * FROM conversationentity WHERE id = :id")
    suspend fun getConversationById(id: String): ConversationEntity?

    @Insert
    suspend fun insert(conversation: ConversationEntity)

    @Update
    suspend fun update(conversation: ConversationEntity)

    // Hard deletes are forbidden. No cleanup job may remove a tombstone row.
    @Query("UPDATE conversationentity SET deleted_at = :deletedAt WHERE id = :id")
    suspend fun softDeleteById(id: String, deletedAt: Long)

    @Query("UPDATE conversationentity SET nodes = :newNodes WHERE id = :id AND nodes = :expectedNodes")
    suspend fun updateNodesIfUnchanged(id: String, expectedNodes: String, newNodes: String): Int


    @Query("UPDATE conversationentity SET is_pinned = :isPinned WHERE id = :id")
    suspend fun updatePinStatus(id: String, isPinned: Boolean)

    @Query("UPDATE conversationentity SET is_consolidated = :isConsolidated WHERE id = :id")
    suspend fun updateConsolidatedStatus(id: String, isConsolidated: Boolean)

    @Query("UPDATE conversationentity SET title = :title, update_at = :updateAt WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, updateAt: Long)

    // Stats queries for MenuVM optimization
    @Query("SELECT COUNT(*) FROM conversationentity WHERE deleted_at IS NULL")
    fun getConversationCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM conversationentity WHERE assistant_id = :assistantId AND deleted_at IS NULL")
    suspend fun getConversationCountOfAssistant(assistantId: String): Int

    @Query("SELECT DISTINCT assistant_id FROM conversationentity WHERE deleted_at IS NULL")
    suspend fun getDistinctAssistantIds(): List<String>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM conversationentity
            WHERE deleted_at IS NULL
              AND (nodes LIKE '%"role":"USER"%' OR nodes LIKE '%"role":"user"%')
              AND (nodes LIKE '%"role":"ASSISTANT"%' OR nodes LIKE '%"role":"assistant"%')
            LIMIT 1
        )
        """
    )
    suspend fun hasUserAssistantConversation(): Boolean

    // Batch query for backfill tasks to prevent OOM
    @Query("SELECT * FROM conversationentity WHERE deleted_at IS NULL ORDER BY update_at DESC LIMIT :limit OFFSET :offset")
    suspend fun getBackfillDataBatch(limit: Int, offset: Int): List<ConversationEntity>

    @Query(
        """
        SELECT * FROM conversationentity
        WHERE assistant_id = :assistantId AND deleted_at IS NULL
        ORDER BY is_fork ASC, create_at ASC, id ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun getActiveConversationsOfAssistantBatch(
        assistantId: String,
        limit: Int,
        offset: Int,
    ): List<ConversationEntity>
}
