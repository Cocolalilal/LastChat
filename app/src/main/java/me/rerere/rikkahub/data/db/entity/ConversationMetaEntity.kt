package me.rerere.rikkahub.data.db.entity

import androidx.room.ColumnInfo

data class ConversationMetaEntity(
    val id: String,
    @ColumnInfo("assistant_id")
    val assistantId: String,
    @ColumnInfo("title")
    val title: String,
    @ColumnInfo("create_at")
    val createAt: Long,
    @ColumnInfo("update_at")
    val updateAt: Long,
    @ColumnInfo("truncate_index")
    val truncateIndex: Int,
    @ColumnInfo("suggestions")
    val chatSuggestions: String,
    @ColumnInfo("is_pinned")
    val isPinned: Boolean,
    @ColumnInfo("is_consolidated")
    val isConsolidated: Boolean,
    @ColumnInfo("enabled_mode_ids")
    val enabledModeIds: String,
    @ColumnInfo("enabled_lorebook_ids")
    val enabledLorebookIds: String,
    @ColumnInfo("enabled_additional_context_ids")
    val enabledAdditionalContextIds: String,
    @ColumnInfo("context_summary")
    val contextSummary: String,
    @ColumnInfo("context_summary_up_to_index")
    val contextSummaryUpToIndex: Int,
    @ColumnInfo("last_prune_time")
    val lastPruneTime: Long,
    @ColumnInfo("last_prune_message_count")
    val lastPruneMessageCount: Int,
    @ColumnInfo("last_refresh_time")
    val lastRefreshTime: Long,
    @ColumnInfo("is_fork")
    val isFork: Boolean,
    @ColumnInfo("last_model_id")
    val lastModelId: String,
)

fun ConversationMetaEntity.toConversationEntity(nodes: String): ConversationEntity = ConversationEntity(
    id = id,
    assistantId = assistantId,
    title = title,
    nodes = nodes,
    createAt = createAt,
    updateAt = updateAt,
    truncateIndex = truncateIndex,
    chatSuggestions = chatSuggestions,
    isPinned = isPinned,
    isConsolidated = isConsolidated,
    enabledModeIds = enabledModeIds,
    enabledLorebookIds = enabledLorebookIds,
    enabledAdditionalContextIds = enabledAdditionalContextIds,
    contextSummary = contextSummary,
    contextSummaryUpToIndex = contextSummaryUpToIndex,
    lastPruneTime = lastPruneTime,
    lastPruneMessageCount = lastPruneMessageCount,
    lastRefreshTime = lastRefreshTime,
    isFork = isFork,
    lastModelId = lastModelId,
)
