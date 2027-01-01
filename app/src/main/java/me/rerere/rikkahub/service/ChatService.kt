package me.rerere.rikkahub.service

import android.Manifest
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.annotation.StringRes
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.utils.LogUtil
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import me.rerere.ai.context.ContextUsageBreakdown
import me.rerere.ai.context.ContextTokenEstimator
import me.rerere.ai.context.smartInputBudget
import me.rerere.rikkahub.data.ai.contextUsageSourceKey
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.withContext
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.core.ToolApprovalMode
import me.rerere.ai.ui.ToolApprovalState
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.contextCapacityTokens
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.finishReasoning
import me.rerere.ai.ui.groupSenderId
import me.rerere.ai.ui.isEmptyInputMessage
import me.rerere.ai.ui.toTurnGroups
import me.rerere.ai.ui.truncate
import me.rerere.ai.ui.withGroupSender
import me.rerere.rikkahub.data.ai.buildGroupMemberAssistant
import me.rerere.rikkahub.data.ai.buildHostSelectionMessages
import me.rerere.rikkahub.data.ai.createSelectMemberTool
import me.rerere.rikkahub.data.ai.parseMemberSelection
import me.rerere.rikkahub.data.ai.resolveSpeakerOrFallback
import me.rerere.rikkahub.data.ai.resolveValidGroupMembers
import me.rerere.rikkahub.data.ai.runAutoModeChain
import me.rerere.rikkahub.data.ai.transformers.GroupChatInputTransformer
import me.rerere.rikkahub.data.model.MAX_GROUP_CHAIN_LIMIT
import me.rerere.common.android.Logging
import me.rerere.rikkahub.AppScope
import me.rerere.rikkahub.data.ai.TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY
import me.rerere.rikkahub.data.ai.transformers.OcrTransformer
import me.rerere.rikkahub.service.assist.AssistScreenHolder
import me.rerere.rikkahub.CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID
import me.rerere.rikkahub.R
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.rikkahub.data.ai.TOOL_RESULT_INJECT_USER_IMAGE_PROMPT_KEY
import me.rerere.rikkahub.data.ai.extractInjectedImagePayloads
import me.rerere.rikkahub.data.ai.tools.prepareImageForModelInspection
import me.rerere.search.KeylessSearchService
import me.rerere.search.SearchCommonOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.rikkahub.RouteActivity
import me.rerere.rikkahub.data.ai.GenerationChunk
import me.rerere.rikkahub.data.ai.GenerationHandler
import me.rerere.rikkahub.data.ai.buildSuggestionGenerationParams
import me.rerere.rikkahub.data.ai.buildSummarizerGenerationParams
import me.rerere.rikkahub.data.ai.buildTitleGenerationParams
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.data.ai.prompts.buildSuggestionPromptContent
import me.rerere.rikkahub.data.ai.prompts.parseSuggestionLines
import me.rerere.rikkahub.data.ai.shouldUseBuiltInSearch
import me.rerere.rikkahub.data.ai.tools.ASK_USER_TOOL_NAME
import me.rerere.rikkahub.data.ai.tools.AskUserAnswerPayload
import me.rerere.rikkahub.data.ai.tools.LocalTools
import me.rerere.rikkahub.data.ai.tools.createWorkspaceTools
import me.rerere.rikkahub.data.ai.tools.normalizeAskUserAnswerPayload
import me.rerere.rikkahub.data.ai.tools.parseAskUserQuestionnaire
import me.rerere.rikkahub.data.ai.tools.parseJsonElementWithRecovery
import me.rerere.rikkahub.data.ai.tools.toJsonElement
import me.rerere.rikkahub.data.ai.transformers.RegexOutputTransformer
import me.rerere.rikkahub.data.ai.transformers.TemplateTransformer
import me.rerere.rikkahub.data.ai.transformers.ThinkTagTransformer
import me.rerere.rikkahub.data.ai.transformers.WorkspaceReminderTransformer
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.datastore.resolveConversationContext
import me.rerere.rikkahub.data.model.canApplyContextCompression
import me.rerere.rikkahub.data.model.preserveNewerContextSummary
import me.rerere.rikkahub.data.model.ContextManagementMode
import me.rerere.rikkahub.data.model.effectiveContextManagementMode
import me.rerere.rikkahub.data.model.contextCompressionPolicy
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

import me.rerere.rikkahub.data.model.AssistantAffectScope
import me.rerere.rikkahub.data.model.AssistantSearchMode
import me.rerere.rikkahub.data.ai.transformers.AndroidPlaceholderRuntimeValues
import me.rerere.rikkahub.data.ai.transformers.promptPlaceholderResolver
import me.rerere.rikkahub.data.model.getInitialMessageNodes
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.ai.ui.MessageNode
import me.rerere.ai.ui.currentVersionMessages
import me.rerere.rikkahub.data.model.replaceRegexes
import me.rerere.rikkahub.data.model.shouldAutoSummarizeMessages
import me.rerere.ai.ui.toMessageNode
import me.rerere.rikkahub.data.deletion.ConversationDeletionLedger
import me.rerere.rikkahub.data.deletion.DESTRUCTIVE_UNDO_WINDOW_MS
import me.rerere.rikkahub.data.repository.ChatAttachmentRepository
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.utils.JsonInstantPretty
import me.rerere.rikkahub.utils.applyPlaceholders
import me.rerere.rikkahub.utils.appLocale
import me.rerere.rikkahub.utils.getFileMimeType
import me.rerere.search.SearchService
import me.rerere.workspace.WorkspaceShellStatus
import me.rerere.search.SearchServiceOptions
import java.time.Instant
import java.util.Locale
import kotlin.uuid.Uuid

private const val TAG = "ChatService"
private const val STREAMING_CHECKPOINT_INTERVAL_MS = 1_000L
private const val STREAMING_UI_UPDATE_INTERVAL_MS = 25L
private const val SMART_CONTEXT_OVERFLOW_RETRIES = 6

private fun Throwable.isContextWindowOverflow(): Boolean = generateSequence(this) { it.cause }
    .mapNotNull { it.message?.lowercase(Locale.ROOT) }
    .any { message ->
        listOf(
            "context length",
            "context window",
            "maximum context",
            "max context",
            "too many tokens",
            "token limit",
            "prompt is too long",
            "input is too long",
            "input too long",
            "context_length_exceeded",
            "request too large",
            "prompt too large",
            "exceeds the model's context",
            "exceeds model context",
            "reduce the length",
            "reduce your prompt",
            "input tokens exceed",
            "tokens exceed",
        ).any(message::contains)
    }

private data class AssistantRegenerationContext(
    val inputMessages: List<UIMessage>,
    val turnStartNodeIndex: Int,
    val versionTag: String,
)

internal fun shouldPreserveInMemoryConversation(
    conversation: Conversation?,
    persistenceMode: ChatPersistenceMode,
): Boolean {
    return conversation != null &&
        (
            conversation.messageNodes.isNotEmpty() ||
                persistenceMode != ChatPersistenceMode.NORMAL
            )
}

internal fun normalizeConversation(conversation: Conversation): Conversation {
    if (conversation.messageNodes.isEmpty()) return conversation

    // Quick pass to see if any node contains empty OCR placeholders or invalid selectIndex
    var needsSanitization = false
    for (node in conversation.messageNodes) {
        if (node.messages.any { it.isEmptyOcrPlaceholder() } || node.selectIndex !in node.messages.indices) {
            needsSanitization = true
            break
        }
    }

    val sanitizedNodes: List<MessageNode> = if (!needsSanitization) {
        conversation.messageNodes
    } else {
        var hasChanges = false
        val result = ArrayList<MessageNode>(conversation.messageNodes.size)
        for (node in conversation.messageNodes) {
            val hasPlaceholder = node.messages.any { it.isEmptyOcrPlaceholder() }
            if (!hasPlaceholder && node.selectIndex in node.messages.indices) {
                result.add(node)
                continue
            }
            hasChanges = true
            val messages = node.messages.filterNot { message -> message.isEmptyOcrPlaceholder() }
            if (messages.isNotEmpty()) {
                val selectedId = node.messages.getOrNull(node.selectIndex)?.id
                val selectedIndex = selectedId
                    ?.let { id -> messages.indexOfFirst { message -> message.id == id } }
                    ?.takeIf { it >= 0 }
                    ?: node.selectIndex.coerceIn(0, messages.lastIndex)
                result.add(
                    node.copy(
                        messages = messages,
                        selectIndex = selectedIndex,
                    )
                )
            }
        }
        if (!hasChanges) conversation.messageNodes else result
    }

    if (sanitizedNodes.isEmpty()) {
        return if (conversation.messageNodes.isEmpty()) conversation else conversation.copy(messageNodes = emptyList())
    }

    var normalizedNodes: MutableList<MessageNode>? = null
    var index = 0
    while (index < sanitizedNodes.size) {
        if (sanitizedNodes[index].role == MessageRole.USER) {
            index++
            continue
        }

        val turnStart = index
        while (index < sanitizedNodes.size && sanitizedNodes[index].role != MessageRole.USER) {
            index++
        }
        val turnNodes = (normalizedNodes ?: sanitizedNodes).subList(turnStart, index)
        val selectedTag = chooseAssistantTurnVersionTag(turnNodes)
        for (turnIndex in turnStart until index) {
            val currentList = normalizedNodes ?: sanitizedNodes
            val node = currentList[turnIndex]
            val bestIndex = findBestMessageIndex(node, selectedTag)
            if (node.selectIndex != bestIndex) {
                if (normalizedNodes == null) {
                    normalizedNodes = sanitizedNodes.toMutableList()
                }
                normalizedNodes[turnIndex] = node.copy(selectIndex = bestIndex)
            }
        }
    }

    return when {
        normalizedNodes != null -> conversation.copy(messageNodes = normalizedNodes)
        sanitizedNodes !== conversation.messageNodes -> conversation.copy(messageNodes = sanitizedNodes)
        else -> conversation
    }
}

private fun UIMessage.isEmptyOcrPlaceholder(): Boolean {
    return role == MessageRole.ASSISTANT &&
        parts.isEmpty() &&
        annotations.isNotEmpty() &&
        annotations.all { annotation -> annotation is UIMessageAnnotation.OcrActivity }
}

internal fun selectConversationTurnVersion(
    conversation: Conversation,
    nodeId: Uuid,
    selectIndex: Int,
): Conversation {
    val normalizedConversation = normalizeConversation(conversation)
    val nodeIndex = normalizedConversation.messageNodes.indexOfFirst { it.id == nodeId }
    if (nodeIndex == -1) {
        return normalizedConversation
    }

    val node = normalizedConversation.messageNodes[nodeIndex]
    val clampedSelectIndex = selectIndex.coerceIn(0, node.messages.lastIndex)
    if (node.role == MessageRole.USER) {
        return normalizedConversation.copy(
            messageNodes = normalizedConversation.messageNodes.mapIndexed { index, current ->
                if (index == nodeIndex) {
                    current.copy(selectIndex = clampedSelectIndex)
                } else {
                    current
                }
            }
        )
    }

    val targetTag = node.messages[clampedSelectIndex].versionTag
    val turnStartIndex = normalizedConversation.messageNodes
        .subList(0, nodeIndex + 1)
        .indexOfLast { it.role == MessageRole.USER } + 1
    val turnEndIndex = normalizedConversation.messageNodes
        .subList(nodeIndex, normalizedConversation.messageNodes.size)
        .indexOfFirst { it.role == MessageRole.USER }
        .let { if (it == -1) normalizedConversation.messageNodes.size else nodeIndex + it }
    val versionDelta = clampedSelectIndex - node.selectIndex

    val updatedNodes = normalizedConversation.messageNodes.mapIndexed { index, current ->
        when {
            index == nodeIndex -> current.copy(selectIndex = clampedSelectIndex)
            index in turnStartIndex until turnEndIndex && current.role != MessageRole.USER -> {
                val matchingIndex = current.messages.indexOfLast { it.versionTag == targetTag }
                val fallbackIndex = if (matchingIndex >= 0) {
                    matchingIndex
                } else {
                    (current.selectIndex + versionDelta).coerceIn(0, current.messages.lastIndex)
                }
                current.copy(selectIndex = fallbackIndex)
            }

            else -> current
        }
    }

    return normalizeConversation(
        normalizedConversation.copy(messageNodes = updatedNodes)
    )
}

internal fun mergeRegeneratedAssistantTurn(
    conversation: Conversation,
    turnStartIndex: Int,
    versionTag: String,
    generatedMessages: List<UIMessage>,
): Conversation {
    if (turnStartIndex !in 0..conversation.messageNodes.size) return conversation

    val nodes = conversation.messageNodes.toMutableList()
    generatedMessages.forEachIndexed { offset, generatedMessage ->
        val taggedMessage = if (generatedMessage.versionTag == versionTag) {
            generatedMessage
        } else {
            generatedMessage.copy(versionTag = versionTag)
        }
        val nodeIndex = turnStartIndex + offset
        val currentTurnEnd = nodes
            .subList(turnStartIndex, nodes.size)
            .indexOfFirst { it.role == MessageRole.USER }
            .let { if (it == -1) nodes.size else turnStartIndex + it }

        if (nodeIndex < currentTurnEnd) {
            val node = nodes[nodeIndex]
            val existingIndex = node.messages.indexOfFirst { it.id == taggedMessage.id }
            val updatedMessages = node.messages.toMutableList()
            val selectedIndex = if (existingIndex >= 0) {
                updatedMessages[existingIndex] = taggedMessage
                existingIndex
            } else {
                updatedMessages += taggedMessage
                updatedMessages.lastIndex
            }
            nodes[nodeIndex] = node.copy(messages = updatedMessages, selectIndex = selectedIndex)
        } else {
            nodes.add(nodeIndex, MessageNode.of(taggedMessage))
        }
    }

    return conversation.copy(messageNodes = nodes)
}

internal fun mergeGroupMemberReplyNodes(
    conversation: Conversation,
    baseNodeCount: Int,
    speakerId: Uuid,
    versionTag: String,
    generatedMessages: List<UIMessage>,
): Conversation {
    if (generatedMessages.isEmpty()) return conversation
    val safeBaseCount = baseNodeCount.coerceIn(0, conversation.messageNodes.size)
    val prefixNodes = conversation.messageNodes.subList(0, safeBaseCount)
    val existingReplyNodes = conversation.messageNodes.subList(safeBaseCount, conversation.messageNodes.size)

    val replyNodes = generatedMessages.mapIndexed { offset, rawMessage ->
        val tagged = rawMessage
            .let { msg -> if (msg.role == MessageRole.ASSISTANT) msg.withGroupSender(speakerId) else msg }
            .copy(versionTag = versionTag)
        val existingNode = existingReplyNodes.getOrNull(offset)
        if (existingNode != null) {
            existingNode.copy(
                messages = listOf(tagged),
                selectIndex = 0,
                forceTurnBreakBefore = offset == 0,
            )
        } else {
            MessageNode.of(tagged, forceTurnBreakBefore = offset == 0)
        }
    }

    return conversation.copy(messageNodes = prefixNodes + replyNodes)
}

internal fun mergeRegeneratedGroupMemberTurn(
    conversation: Conversation,
    turnStartIndex: Int,
    speakerId: Uuid,
    versionTag: String,
    generatedMessages: List<UIMessage>,
): Conversation {
    if (turnStartIndex !in 0..conversation.messageNodes.size) return conversation
    if (generatedMessages.isEmpty()) return conversation

    val nodes = conversation.messageNodes.toMutableList()

    fun findSingleMemberTurnEnd(): Int {
        var idx = turnStartIndex + 1
        while (idx < nodes.size) {
            val node = nodes[idx]
            if (node.role == MessageRole.USER || node.forceTurnBreakBefore) break
            val sender = node.currentMessage.groupSenderId()
            if (node.role == MessageRole.ASSISTANT && sender != null && sender != speakerId) break
            idx++
        }
        return idx
    }

    generatedMessages.forEachIndexed { offset, rawMessage ->
        val taggedMessage = rawMessage
            .let { msg -> if (msg.role == MessageRole.ASSISTANT) msg.withGroupSender(speakerId) else msg }
            .copy(versionTag = versionTag)
        val nodeIndex = turnStartIndex + offset
        val currentTurnEnd = findSingleMemberTurnEnd()

        if (nodeIndex < currentTurnEnd) {
            val node = nodes[nodeIndex]
            val existingIndex = node.messages.indexOfFirst { it.id == taggedMessage.id }
            val updatedMessages = node.messages.toMutableList()
            val selectedIndex = if (existingIndex >= 0) {
                updatedMessages[existingIndex] = taggedMessage
                existingIndex
            } else {
                updatedMessages += taggedMessage
                updatedMessages.lastIndex
            }
            nodes[nodeIndex] = node.copy(messages = updatedMessages, selectIndex = selectedIndex)
        } else {
            nodes.add(nodeIndex, MessageNode.of(taggedMessage, forceTurnBreakBefore = false))
        }
    }

    return conversation.copy(messageNodes = nodes)
}

internal suspend fun buildForkConversationSnapshot(
    conversation: Conversation,
    messageId: Uuid,
    copyAttachmentUrl: suspend (String) -> String,
    newConversationId: Uuid = Uuid.random(),
    now: Instant = Instant.now(),
): Conversation? {
    val targetNode = conversation.getMessageNodeByMessageId(messageId) ?: return null
    val targetIndex = conversation.messageNodes.indexOf(targetNode)
    if (targetIndex < 0) {
        return null
    }

    val copiedNodes = conversation.messageNodes
        .subList(0, targetIndex + 1)
        .map { node ->
            node.copy(
                messages = node.messages.map { message ->
                    message.copy(
                        parts = message.parts.map { part ->
                            when (part) {
                                is UIMessagePart.Image -> part.copy(url = copyAttachmentUrl(part.url))
                                is UIMessagePart.Document -> part.copy(url = copyAttachmentUrl(part.url))
                                is UIMessagePart.Video -> part.copy(url = copyAttachmentUrl(part.url))
                                is UIMessagePart.Audio -> part.copy(url = copyAttachmentUrl(part.url))
                                else -> part
                            }
                        }
                    )
                }
            )
        }

    return normalizeConversation(
        conversation.copy(
            id = newConversationId,
            messageNodes = copiedNodes,
            createAt = now,
            updateAt = now,
            isFork = true,
        )
    )
}

private fun repairAssistantTurnSelections(
    nodes: MutableList<MessageNode>,
    turnStart: Int,
    turnEndExclusive: Int,
) {
    if (turnStart !in nodes.indices || turnEndExclusive <= turnStart) return

    val turnNodes = nodes.subList(turnStart, turnEndExclusive)
    val selectedTag = chooseAssistantTurnVersionTag(turnNodes)
    for (index in turnStart until turnEndExclusive) {
        val node = nodes[index]
        val bestIndex = findBestMessageIndex(node, selectedTag)
        if (node.selectIndex != bestIndex) {
            nodes[index] = node.copy(selectIndex = bestIndex)
        }
    }
}

private fun chooseAssistantTurnVersionTag(turnNodes: List<MessageNode>): String? {
    if (turnNodes.isEmpty()) return null
    
    // The first node in the turn acts as the source of truth for the turn's active version.
    // If it has a tag, we enforce that tag across all sibling nodes in this turn.
    // If it has a null tag (e.g. from an older generation or a standard model that didn't output a tag),
    // we must STILL treat 'null' as the source of truth to avoid forcefully switching back to a newer version
    // during fallback scoring.
    val firstNode = turnNodes.first()
    if (firstNode.messages.isEmpty()) {
        return null
    }

    return firstNode.currentMessage.versionTag
}

private fun findBestMessageIndex(node: MessageNode, versionTag: String?): Int {
    val clampedIndex = node.selectIndex.coerceIn(0, node.messages.lastIndex)
    if (node.messages[clampedIndex].versionTag == versionTag) {
        return clampedIndex
    }

    val matchingIndex = node.messages.indexOfLast { it.versionTag == versionTag }
    if (matchingIndex >= 0) {
        return matchingIndex
    }

    if (versionTag == null) {
        val legacyIndex = node.messages.indexOfLast { it.versionTag == null }
        if (legacyIndex >= 0) {
            return legacyIndex
        }
    }

    return clampedIndex
}

internal fun Conversation.hasPendingToolApprovals(): Boolean {
    return currentMessages.any { message ->
        message.getToolCalls().any { it.approvalState is ToolApprovalState.Pending }
    }
}

internal fun UIMessage.hasDurableAssistantProgress(): Boolean {
    if (role != MessageRole.ASSISTANT) return false

    return parts.any { part ->
        when (part) {
            is UIMessagePart.Text -> part.text.isNotBlank()
            is UIMessagePart.Reasoning -> part.reasoning.isNotBlank()
            is UIMessagePart.Thinking -> part.thinking.isNotBlank()
            is UIMessagePart.Image -> part.url.isNotBlank()
            is UIMessagePart.Document -> part.url.isNotBlank()
            is UIMessagePart.Video -> part.url.isNotBlank()
            is UIMessagePart.Audio -> part.url.isNotBlank()
            is UIMessagePart.ToolCall -> part.toolName.isNotBlank() || part.arguments.isNotBlank()
            is UIMessagePart.ToolResult -> true
            else -> false
        }
    }
}

internal fun shouldPersistStreamingCheckpoint(
    conversation: Conversation,
    nowMs: Long,
    lastPersistMs: Long,
): Boolean {
    if (lastPersistMs > 0L && nowMs - lastPersistMs < STREAMING_CHECKPOINT_INTERVAL_MS) {
        return false
    }
    return conversation.currentMessages.lastOrNull()?.hasDurableAssistantProgress() == true
}

/** Rebase a finished summary onto the current history; never restore its input snapshot. */
internal fun applyContextSummaryIfCurrent(
    live: Conversation,
    source: Conversation,
    summary: String,
    lastMessageIndex: Int,
    nowMs: Long,
): Conversation? {
    if (live.id != source.id || live.assistantId != source.assistantId ||
        live.contextSummary != source.contextSummary ||
        live.contextSummaryUpToIndex != source.contextSummaryUpToIndex
    ) return null
    val sourceMessages = source.currentMessages
    val liveMessages = live.currentMessages
    if (lastMessageIndex !in sourceMessages.indices || lastMessageIndex !in liveMessages.indices) return null
    for (index in 0..lastMessageIndex) {
        if (sourceMessages[index] != liveMessages[index]) return null
    }
    return live.copy(
        contextSummary = summary,
        contextSummaryUpToIndex = lastMessageIndex,
        lastRefreshTime = nowMs,
    )
}

internal fun mergeLiveMessagesIfIncomingIsStale(
    liveConversation: Conversation?,
    incomingConversation: Conversation,
): Conversation {
    if (liveConversation == null) return incomingConversation
    if (liveConversation.id != incomingConversation.id) return incomingConversation
    if (!incomingConversation.updateAt.isBefore(liveConversation.updateAt)) return incomingConversation

    return liveConversation.copy(
        assistantId = incomingConversation.assistantId,
        title = incomingConversation.title,
        truncateIndex = incomingConversation.truncateIndex,
        chatSuggestions = incomingConversation.chatSuggestions,
        isPinned = incomingConversation.isPinned,
        enabledModeIds = incomingConversation.enabledModeIds,
        enabledLorebookIds = incomingConversation.enabledLorebookIds,
        enabledAdditionalContextIds = incomingConversation.enabledAdditionalContextIds,
        updateAt = liveConversation.updateAt,
        isConsolidated = incomingConversation.isConsolidated,
        contextSummary = incomingConversation.contextSummary,
        contextSummaryUpToIndex = incomingConversation.contextSummaryUpToIndex,
        lastPruneTime = incomingConversation.lastPruneTime,
        lastPruneMessageCount = incomingConversation.lastPruneMessageCount,
        lastRefreshTime = incomingConversation.lastRefreshTime,
        isFork = incomingConversation.isFork,
    )
}

internal fun shouldApplyGeneratedTitle(
    currentTitle: String,
    force: Boolean,
): Boolean {
    return force || currentTitle.isBlank()
}

internal fun dropDanglingAutoToolCallNodes(messageNodes: List<MessageNode>): List<MessageNode> {
    return messageNodes.mapIndexed { index, node ->
        val toolCalls = node.currentMessage.getToolCalls()
        val nextMessage = messageNodes.getOrNull(index + 1)?.currentMessage
        val hasFollowingToolResult = nextMessage?.hasPart<UIMessagePart.ToolResult>() == true
        val shouldDropCurrentMessage = toolCalls.isNotEmpty() &&
            toolCalls.all { toolCall -> toolCall.approvalState is ToolApprovalState.Auto } &&
            !hasFollowingToolResult

        if (!shouldDropCurrentMessage) {
            node
        } else {
            node.copy(
                messages = node.messages.filter { message -> message.id != node.currentMessage.id },
                selectIndex = node.selectIndex - 1,
            )
        }
    }
}

private fun Conversation.findCurrentToolCall(toolCallId: String): UIMessagePart.ToolCall? {
    return currentMessages
        .flatMap { it.getToolCalls() }
        .firstOrNull { it.toolCallId == toolCallId }
}

private fun Conversation.removeTrailingEmptyOcrPlaceholder(): Conversation {
    val lastNode = messageNodes.lastOrNull() ?: return this
    val lastMessage = lastNode.currentMessage
    val isOcrOnlyPlaceholder = lastMessage.role == MessageRole.ASSISTANT &&
        lastMessage.parts.isEmpty() &&
        lastMessage.annotations.isNotEmpty() &&
        lastMessage.annotations.all { annotation ->
            annotation is UIMessageAnnotation.OcrActivity
        }

    if (!isOcrOnlyPlaceholder) {
        return this
    }

    return copy(
        messageNodes = messageNodes.dropLast(1),
        updateAt = Instant.now(),
    )
}

private fun Conversation.updateToolApprovalState(
    toolCallId: String,
    approvalState: ToolApprovalState,
): Conversation {
    val updatedNodes = messageNodes.map { node ->
        val updatedMessages = node.messages.map { message ->
            val updatedParts = message.parts.map { part ->
                if (part is UIMessagePart.ToolCall && part.toolCallId == toolCallId) {
                    part.copy(approvalState = approvalState)
                } else {
                    part
                }
            }
            if (updatedParts == message.parts) {
                message
            } else {
                message.copy(parts = updatedParts)
            }
        }
        if (updatedMessages == node.messages) {
            node
        } else {
            node.copy(messages = updatedMessages)
        }
    }
    return copy(
        messageNodes = updatedNodes,
        updateAt = Instant.now(),
    )
}

class ChatService(
    private val context: Application,
    private val appScope: AppScope,
    private val settingsStore: SettingsStore,
    private val conversationRepo: ConversationRepository,
    private val chatAttachmentRepository: ChatAttachmentRepository,
    private val memoryRepository: MemoryRepository,
    private val generationHandler: GenerationHandler,
    private val templateTransformer: TemplateTransformer,
    private val providerManager: ProviderManager,
    private val localTools: LocalTools,
    private val workspaceRepository: WorkspaceRepository,
    val mcpManager: McpManager,
    private val platformHttpClient: PlatformHttpClient,
) {
    // 存储每个对话的状态
    private val conversationsLock = Any()
    private val conversations = mutableMapOf<Uuid, MutableStateFlow<Conversation>>()

    // 记录哪些conversation有VM引用
    private val conversationReferencesLock = Any()
    private val conversationReferences = mutableMapOf<Uuid, Int>()

    // 记录哪些对话是临时对话（不持久化、不使用记忆）
    private val _conversationPersistenceModes = MutableStateFlow<Map<Uuid, ChatPersistenceMode>>(emptyMap())
    private val conversationPersistenceModes: StateFlow<Map<Uuid, ChatPersistenceMode>> =
        _conversationPersistenceModes.asStateFlow()

    // 存储每个对话的生成任务状态
    private val persistenceLocks = ConversationWriteLocks()
    private val generationTasks = ConversationGenerationJobs(appScope)
    private val generationJobs = generationTasks.jobs

    private val conversationDeletionLedger = ConversationDeletionLedger()

    private val _contextUsage = MutableStateFlow<Map<Uuid, ContextUsageBreakdown>>(emptyMap())
    val contextUsage: StateFlow<Map<Uuid, ContextUsageBreakdown>> = _contextUsage.asStateFlow()

    private val compressionExecutionGate = Semaphore(1)
    private val compressionJobs = ContextCompressionJobs<Uuid, ContextRefreshResult>(appScope)
    private val _contextCompressionStatus = MutableStateFlow<Map<Uuid, ContextCompressionStatus>>(emptyMap())
    val contextCompressionStatus: StateFlow<Map<Uuid, ContextCompressionStatus>> = _contextCompressionStatus.asStateFlow()
    private val compressionCooldowns = MutableStateFlow<Map<Uuid, Long>>(emptyMap())

    fun observeContextCompression(conversationId: Uuid): Flow<ContextCompressionStatus?> {
        val work = context.workManagerOrNull()?.getWorkInfosForUniqueWorkFlow(ContextCompressionWorker.name(conversationId))
        return if (work == null) _contextCompressionStatus.map { it[conversationId] }
        else kotlinx.coroutines.flow.combine(_contextCompressionStatus, work) { states, jobs ->
            states[conversationId] ?: jobs.firstOrNull { !it.state.isFinished }?.let {
                ContextCompressionStatus(ContextManagementActivity.QUEUED)
            }
        }
    }

    fun requestContextCompression(conversationId: Uuid, automatic: Boolean = false) {
        val previousStatus = _contextCompressionStatus.value[conversationId]
        if (previousStatus?.isRunning == true) return
        setCompressionStatus(conversationId, ContextCompressionStatus(ContextManagementActivity.QUEUED))
        appScope.launch {
            val manager = context.workManagerOrNull()
            val alreadyQueued = runCatching {
                manager?.getWorkInfosForUniqueWorkFlow(ContextCompressionWorker.name(conversationId))
                    ?.first()?.any { !it.state.isFinished } == true
            }.getOrDefault(false)
            if (alreadyQueued && previousStatus == null) return@launch
            if (getConversationPersistenceMode(conversationId) != ChatPersistenceMode.NORMAL ||
                !ContextCompressionWorker.enqueue(context, conversationId, automatic)
            ) summarizeAndRefresh(conversationId, automatic)
        }
    }

    fun cancelContextCompression(conversationId: Uuid) {
        ContextCompressionWorker.cancel(context, conversationId)
        appScope.launch {
            compressionJobs.cancel(conversationId)
            setCompressionStatus(conversationId, ContextCompressionStatus(ContextManagementActivity.CANCELLED))
        }
    }

    private fun setCompressionStatus(id: Uuid, status: ContextCompressionStatus) {
        _contextCompressionStatus.update { current -> current + (id to status) }
    }

    // 错误流
    private val _errorFlow = MutableSharedFlow<Throwable>()
    val errorFlow: SharedFlow<Throwable> = _errorFlow.asSharedFlow()

    // 生成完成流
    private val _generationDoneFlow = MutableSharedFlow<Uuid>()
    val generationDoneFlow: SharedFlow<Uuid> = _generationDoneFlow.asSharedFlow()

    // 前台状态管理
    private val _isForeground = MutableStateFlow(false)
    val isForeground: StateFlow<Boolean> = _isForeground.asStateFlow()

    private val lifecycleObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_START -> _isForeground.value = true
            Lifecycle.Event.ON_STOP -> _isForeground.value = false
            else -> {}
        }
    }

    init {
        // 添加生命周期观察者
        ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver)
    }

    fun cleanup() = runCatching {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(lifecycleObserver)
        generationTasks.cancelAll()
    }

    // 添加引用
    private fun getConversationState(conversationId: Uuid): MutableStateFlow<Conversation>? =
        synchronized(conversationsLock) {
            conversations[conversationId]
        }

    private fun getOrCreateConversationState(
        conversationId: Uuid,
        initialConversation: () -> Conversation,
    ): MutableStateFlow<Conversation> = synchronized(conversationsLock) {
        conversations.getOrPut(conversationId) {
            MutableStateFlow(initialConversation())
        }
    }

    private fun conversationIdsSnapshot(): List<Uuid> = synchronized(conversationsLock) {
        conversations.keys.toList()
    }

    private fun removeConversationState(conversationId: Uuid) = synchronized(conversationsLock) {
        conversations.remove(conversationId)
    }

    private fun conversationReferenceCount(): Int = synchronized(conversationReferencesLock) {
        conversationReferences.size
    }

    private fun hasConversationReference(conversationId: Uuid): Boolean =
        synchronized(conversationReferencesLock) {
            conversationReferences.containsKey(conversationId)
        }

    fun addConversationReference(conversationId: Uuid) {
        val referenceCount = synchronized(conversationReferencesLock) {
            val nextCount = conversationReferences.getOrDefault(conversationId, 0) + 1
            conversationReferences[conversationId] = nextCount
            nextCount
        }
        LogUtil.d(
            TAG,
            "Added reference for $conversationId (current references: $referenceCount)"
        )
        // Opening or starting another chat is a cheap opportunity to catch up eligible prior
        // conversations. WorkManager keeps this non-blocking and deduplicates concurrent scans.
        MemoryConsolidationWorker.enqueueCatchUp(context)
    }

    // 移除引用
    fun removeConversationReference(conversationId: Uuid) {
        val referenceCount = synchronized(conversationReferencesLock) {
            conversationReferences[conversationId]?.let { count ->
                if (count > 1) {
                    val nextCount = count - 1
                    conversationReferences[conversationId] = nextCount
                    nextCount
                } else {
                    conversationReferences.remove(conversationId)
                    0
                }
            } ?: 0
        }
        LogUtil.d(
            TAG,
            "Removed reference for $conversationId (current references: $referenceCount)"
        )
        appScope.launch {
            delay(500)
            if (referenceCount == 0) {
                enqueueAutomaticMemoryConsolidation(conversationId)
            }
            checkAllConversationsReferences()
        }
    }

    // 检查是否有引用
    private fun hasReference(conversationId: Uuid): Boolean {
        return hasConversationReference(conversationId) || generationJobs.value.containsKey(
            conversationId
        )
    }

    // 检查所有conversation的引用情况（生成结束后调用）
    fun checkAllConversationsReferences() {
        conversationIdsSnapshot().forEach { conversationId ->
            if (!hasReference(conversationId)) {
                cleanupConversation(conversationId)
            }
        }
    }

    // 获取对话的StateFlow
    fun getConversationFlow(conversationId: Uuid): StateFlow<Conversation> {
        val settings = settingsStore.settingsFlow.value
        return getOrCreateConversationState(conversationId) {
            Conversation.ofId(
                id = conversationId,
                assistantId = settings.getCurrentAssistant().id
            )
        }
    }

    // 获取生成任务状态流
    fun getGenerationJobStateFlow(conversationId: Uuid): Flow<Job?> {
        return generationJobs.map { jobs -> jobs[conversationId] }
    }

    fun getConversationJobs(): Flow<Map<Uuid, Job?>> {
        return generationJobs
    }

    fun getConversationPersistenceModeFlow(conversationId: Uuid): Flow<ChatPersistenceMode> {
        return conversationPersistenceModes.map { modes ->
            modes[conversationId] ?: ChatPersistenceMode.NORMAL
        }
    }

    fun getConversationPersistenceMode(conversationId: Uuid): ChatPersistenceMode {
        return conversationPersistenceModes.value[conversationId] ?: ChatPersistenceMode.NORMAL
    }

    fun ensureConversationPersistenceMode(conversationId: Uuid, mode: ChatPersistenceMode) {
        val currentMode = getConversationPersistenceMode(conversationId)
        if (currentMode == ChatPersistenceMode.NORMAL && mode != ChatPersistenceMode.NORMAL) {
            val inMemory = getConversationState(conversationId)?.value
            if (inMemory != null && inMemory.messageNodes.isNotEmpty()) {
                val isDraft = inMemory.messageNodes.size == 1 &&
                    inMemory.messageNodes.first().messages.all { it.role == MessageRole.ASSISTANT }
                if (!isDraft && mode == ChatPersistenceMode.PERSIST_ON_REPLY) {
                    return
                }
            }
            setConversationPersistenceMode(conversationId, mode)
        } else if (mode == ChatPersistenceMode.NORMAL && currentMode != ChatPersistenceMode.NORMAL) {
            setConversationPersistenceMode(conversationId, ChatPersistenceMode.NORMAL)
        }
    }

    private fun setConversationPersistenceMode(conversationId: Uuid, mode: ChatPersistenceMode) {
        _conversationPersistenceModes.value = _conversationPersistenceModes.value.toMutableMap().apply {
            if (mode == ChatPersistenceMode.NORMAL) {
                remove(conversationId)
            } else {
                this[conversationId] = mode
            }
        }.toMap()
    }

    private fun getGenerationJob(conversationId: Uuid): Job? = generationTasks.get(conversationId)

    private fun launchGeneration(conversationId: Uuid, block: suspend () -> Unit) {
        generationTasks.launch(conversationId, onCompletion = {
            appScope.launch {
                if (getGenerationJob(conversationId) == null) {
                    getConversationState(conversationId)?.value?.let { conversation ->
                        val reply = conversation.currentMessages.lastOrNull()?.takeIf { it.role == MessageRole.ASSISTANT }
                            ?.toContentText().orEmpty()
                        localTools.phoneUseManager.generationSettled(
                            conversationId, conversation.hasPendingToolApprovals(), reply,
                        )
                    }
                }
                delay(500)
                checkAllConversationsReferences()
            }
        }, block = block)
    }

    // 初始化对话
    suspend fun initializeConversation(conversationId: Uuid) {
        val inMemoryConversation = getConversationState(conversationId)?.value
        if (shouldPreserveInMemoryConversation(
                conversation = inMemoryConversation,
                persistenceMode = getConversationPersistenceMode(conversationId),
            )
        ) {
            val preservedConversation = inMemoryConversation ?: return
            updateConversation(conversationId, preservedConversation)
            return
        }

        val conversation = withContext(Dispatchers.IO) {
            conversationRepo.getConversationById(conversationId)
        }?.let { loadedConversation ->
            withContext(Dispatchers.IO) {
                chatAttachmentRepository.syncConversationAttachments(loadedConversation)
            }
        }
        if (conversation != null) {
            updateConversation(conversationId, conversation)
        } else {
            // 新建对话, 并添加预设消息
            val currentSettings = settingsStore.settingsFlow.first { !it.init }
            val assistant = currentSettings.getCurrentAssistant()
            
            var initialNodes = assistant.getInitialMessageNodes(promptPlaceholderResolver(context, currentSettings, assistant))
            if (assistant.cycleIntrosOnNewChat) {
                val introCount = initialNodes.firstOrNull()?.messages?.size ?: 0
                if (introCount > 1) {
                    val pastConversationCount = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        conversationRepo.getRecentConversationCount(assistant.id, limit = 100)
                    }
                    val index = pastConversationCount % introCount
                    initialNodes = initialNodes.map { node ->
                        if (node.role == me.rerere.ai.core.MessageRole.ASSISTANT && node.messages.size > 1) {
                            node.copy(selectIndex = index)
                        } else {
                            node
                        }
                    }
                }
            }

            val newConversation = Conversation.ofId(
                id = conversationId,
                assistantId = assistant.id,
                messages = initialNodes
            )
            setConversationPersistenceMode(conversationId, ChatPersistenceMode.PERSIST_ON_REPLY)
            updateConversation(conversationId, newConversation)
        }
    }

    suspend fun createConversation(assistantId: Uuid): Conversation {
        val settings = settingsStore.settingsFlow.value
        val assistant = settings.getAssistantById(assistantId) ?: settings.getCurrentAssistant()
        var initialNodes = assistant.getInitialMessageNodes(promptPlaceholderResolver(context, settings, assistant))
        if (assistant.cycleIntrosOnNewChat) {
            val introCount = initialNodes.firstOrNull()?.messages?.size ?: 0
            if (introCount > 1) {
                val pastConversationCount = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    conversationRepo.getRecentConversationCount(assistantId, limit = 100)
                }
                val index = pastConversationCount % introCount
                initialNodes = initialNodes.map { node ->
                    if (node.role == me.rerere.ai.core.MessageRole.ASSISTANT && node.messages.size > 1) {
                        node.copy(selectIndex = index)
                    } else {
                        node
                    }
                }
            }
        }
        val conversation = Conversation.ofId(
            id = Uuid.random(),
            assistantId = assistant.id,
            messages = initialNodes
        )
        setConversationPersistenceMode(conversation.id, ChatPersistenceMode.PERSIST_ON_REPLY)
        saveConversation(conversation.id, conversation)
        return conversation
    }

    suspend fun seedSpontaneousDraftConversation(
        assistantId: Uuid,
        content: String,
        conversationId: Uuid = Uuid.random(),
    ): Conversation {
        val trimmedContent = content.trim()
        require(trimmedContent.isNotBlank()) { "Spontaneous message content cannot be blank" }

        val existingInDb = withContext(Dispatchers.IO) {
            conversationRepo.getConversationById(conversationId)
        }
        if (existingInDb != null) {
            setConversationPersistenceMode(conversationId, ChatPersistenceMode.NORMAL)
            updateConversation(conversationId, existingInDb)
            return existingInDb
        }

        val inMemory = getConversationState(conversationId)?.value
        if (inMemory != null && inMemory.messageNodes.isNotEmpty()) {
            return inMemory
        }

        val conversation = Conversation.ofId(
            id = conversationId,
            assistantId = assistantId,
            messages = listOf(MessageNode.of(UIMessage.assistant(trimmedContent))),
        )
        setConversationPersistenceMode(conversationId, ChatPersistenceMode.PERSIST_ON_REPLY)
        updateConversation(conversationId, conversation)
        return conversation
    }

    suspend fun persistSpontaneousAssistantMessage(
        assistantId: Uuid,
        content: String,
        conversationId: Uuid? = null,
    ): Conversation {
        val trimmedContent = content.trim()
        require(trimmedContent.isNotBlank()) { "Spontaneous message content cannot be blank" }

        val existingConversation = conversationId?.let { ensureConversationLoaded(it) }
        val assistantMessage = MessageNode.of(
            message = UIMessage.assistant(trimmedContent),
            forceTurnBreakBefore = existingConversation != null,
        )

        val conversation = if (existingConversation != null) {
            existingConversation.copy(
                messageNodes = existingConversation.messageNodes + assistantMessage,
                updateAt = Instant.now(),
            )
        } else {
            Conversation.ofId(
                id = conversationId ?: Uuid.random(),
                assistantId = assistantId,
                messages = listOf(assistantMessage),
            )
        }

        saveConversation(conversation.id, conversation)
        return conversation
    }

    private suspend fun persistConversationToRepository(
        conversation: Conversation,
        preserveConsolidation: Boolean = false,
        syncAttachments: Boolean = true,
    ): Boolean = persistenceLocks.withLock(conversation.id) persist@{
        if (conversationDeletionLedger.isTombstoned(conversation.id)) {
            LogUtil.i(TAG, "persistConversationToRepository: refusing tombstoned ${conversation.id}")
            return@persist false
        }
        // Re-read after acquiring the write lock: a late title/checkpoint must not undo a
        // deletion, edit or version switch that was persisted while this write was queued.
        val normalizedConversation = mergeLiveMessagesIfIncomingIsStale(
            liveConversation = getConversationState(conversation.id)?.value,
            incomingConversation = normalizeConversation(
                preserveNewerContextSummary(getConversationState(conversation.id)?.value, conversation)
            ),
        ).stripEphemeralToolImagePayloads()
        // Empty new drafts stay in memory; clearing an existing chat must reach the DB.
        if (normalizedConversation.title.isBlank() && normalizedConversation.messageNodes.isEmpty() &&
            withContext(Dispatchers.IO) { conversationRepo.getConversationById(conversation.id) } == null
        ) return@persist false

        val retryDelaysMs = longArrayOf(40L, 120L, 240L)
        repeat(retryDelaysMs.size + 1) { attempt ->
            try {
                if (conversationDeletionLedger.isTombstoned(normalizedConversation.id)) {
                    return@persist false
                }
                withContext(Dispatchers.IO) {
                    if (conversationDeletionLedger.isTombstoned(normalizedConversation.id)) {
                        return@withContext
                    }
                    if (conversationRepo.getConversationById(normalizedConversation.id) == null) {
                        if (conversationDeletionLedger.isTombstoned(normalizedConversation.id)) {
                            return@withContext
                        }
                        conversationRepo.insertConversation(normalizedConversation)
                    } else {
                        conversationRepo.updateConversation(
                            conversation = normalizedConversation,
                            preserveConsolidation = preserveConsolidation,
                            syncAttachments = syncAttachments,
                        )
                    }
                }
                if (conversationDeletionLedger.isTombstoned(normalizedConversation.id)) {
                    withContext(Dispatchers.IO) {
                        conversationRepo.getConversationById(normalizedConversation.id)?.let { existing ->
                            conversationRepo.deleteConversation(existing, deleteFiles = false)
                        }
                    }
                    return@persist false
                }
                return@persist true
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (attempt == retryDelaysMs.size) {
                    e.printStackTrace()
                    return@persist false
                }
                delay(retryDelaysMs[attempt])
            }
        }
        return@persist false
    }

    suspend fun getConversationSnapshot(conversationId: Uuid): Conversation? {
        val currentState = getConversationState(conversationId)?.value
        if (currentState != null) {
            if (currentState.title.isBlank()) {
                val persistedTitle = withContext(Dispatchers.IO) {
                    conversationRepo.getConversationById(conversationId)?.title
                }
                if (!persistedTitle.isNullOrBlank()) {
                    val updated = currentState.copy(title = persistedTitle)
                    updateConversation(conversationId, updated)
                    return updated
                }
            }
            return currentState
        }
        return withContext(Dispatchers.IO) {
            conversationRepo.getConversationById(conversationId)
        }?.let(::normalizeConversation)
    }

    suspend fun ensureConversationLoaded(conversationId: Uuid): Conversation? {
        val currentState = getConversationState(conversationId)?.value
        if (currentState != null) return currentState

        val persistedConversation = withContext(Dispatchers.IO) {
            conversationRepo.getConversationById(conversationId)
        } ?: return null
        val normalizedConversation = normalizeConversation(persistedConversation)
        updateConversation(conversationId, normalizedConversation)
        return normalizedConversation
    }

    fun stopGeneration(conversationId: Uuid) {
        generationTasks.cancel(conversationId)
    }

    fun isGenerating(conversationId: Uuid): Boolean {
        return getGenerationJob(conversationId)?.isActive == true
    }

    // 发送消息
    suspend fun editMessage(
        conversationId: Uuid,
        messageId: Uuid,
        parts: List<UIMessagePart>,
    ) {
        if (parts.isEmptyInputMessage()) return
        generationTasks.mutate(conversationId) {

            val currentConversation = ensureConversationLoaded(conversationId) ?: return@mutate
            val assistant = settingsStore.settingsFlow.value.getAssistantById(currentConversation.assistantId)
            val processedParts = if (assistant != null) {
                parts.map { part ->
                    when (part) {
                        is UIMessagePart.Text -> {
                            part.copy(
                                text = part.text.replaceRegexes(
                                    assistant = assistant,
                                    scope = AssistantAffectScope.USER,
                                    visual = false
                                )
                            )
                        }

                        else -> part
                    }
                }
            } else {
                parts
            }

            val updatedConversation = currentConversation.copy(
                messageNodes = currentConversation.messageNodes.map { node ->
                    val originalMessage = node.messages.find { it.id == messageId } ?: return@map node
                    node.copy(
                        messages = node.messages + UIMessage(
                            role = originalMessage.role,
                            parts = processedParts,
                            versionTag = originalMessage.versionTag,
                        ),
                        selectIndex = node.messages.size,
                    )
                },
                updateAt = Instant.now(),
            )

            saveConversation(conversationId, updatedConversation)
        }
    }

    suspend fun forkConversationAtMessage(
        conversationId: Uuid,
        messageId: Uuid,
    ): Conversation? {
        val currentConversation = ensureConversationLoaded(conversationId) ?: return null
        val forkConversation = withContext(Dispatchers.IO) {
            buildForkConversationSnapshot(
                conversation = currentConversation,
                messageId = messageId,
                copyAttachmentUrl = ::copyAttachmentUrl,
            )
        } ?: return null
        saveConversation(forkConversation.id, forkConversation)
        return forkConversation
    }

    suspend fun deleteMessage(
        conversationId: Uuid,
        messageId: Uuid,
    ) {
        generationTasks.mutate(conversationId) {
            val currentConversation = ensureConversationLoaded(conversationId) ?: return@mutate
            val message = currentConversation.messageNodes
                .flatMap { it.messages }
                .firstOrNull { it.id == messageId }
                ?: return@mutate

            val updatedConversation = if (message.role == MessageRole.USER) {
                // User message: delete this message and ALL messages after it
                val node = currentConversation.getMessageNodeByMessageId(messageId) ?: return@mutate
                val nodeIndex = currentConversation.messageNodes.indexOf(node)
                if (nodeIndex == -1) return@mutate

                if (node.messages.size > 1) {
                    // Multi-version node: remove just this version and truncate everything after
                    val remainingMessages = node.messages.filter { it.id != messageId }
                    val updatedNode = node.copy(
                        messages = remainingMessages,
                        selectIndex = if (node.selectIndex >= remainingMessages.size) {
                            remainingMessages.lastIndex
                        } else {
                            node.selectIndex
                        }
                    )
                    currentConversation.copy(
                        messageNodes = currentConversation.messageNodes.subList(0, nodeIndex) +
                            listOf(updatedNode)
                    )
                } else {
                    // Single-version node: truncate everything from this node onward
                    currentConversation.copy(
                        messageNodes = currentConversation.messageNodes.subList(0, nodeIndex)
                    )
                }
            } else {
                // Assistant/Tool message: existing behavior
                val relatedMessages = collectRelatedMessages(currentConversation, message)
                var result = deleteMessageInternal(currentConversation, message)
                relatedMessages.forEach { related ->
                    result = deleteMessageInternal(result, related)
                }
                result
            }

            saveConversation(
                conversationId = conversationId,
                conversation = updatedConversation.copy(updateAt = Instant.now()),
            )
        }
    }

    suspend fun selectMessageNode(
        conversationId: Uuid,
        nodeId: Uuid,
        selectIndex: Int,
    ) {
        generationTasks.mutate(conversationId) {
            val currentConversation = ensureConversationLoaded(conversationId) ?: return@mutate
            val updatedConversation = selectConversationTurnVersion(
                conversation = currentConversation,
                nodeId = nodeId,
                selectIndex = selectIndex,
            ).copy(
                updateAt = Instant.now(),
            )
            saveConversation(conversationId, updatedConversation)
        }
    }

    suspend fun handleToolApproval(
        conversationId: Uuid,
        toolCallId: String,
        approved: Boolean,
        reason: String,
        answer: String?,
    ) {
        launchGeneration(conversationId) {
            try {
                val currentConversation = ensureConversationLoaded(conversationId)
                    ?: error("Conversation not found")
                val pendingToolCall = currentConversation.findCurrentToolCall(toolCallId)
                    ?: error("Tool call $toolCallId not found")
                if (pendingToolCall.approvalState !is ToolApprovalState.Pending) {
                    Log.w(TAG, "Ignoring tool approval for non-pending call: $toolCallId")
                    return@launchGeneration
                }

                val settings = settingsStore.settingsFlow.first()
                val assistant = settings.assistants.find { it.id == currentConversation.assistantId }
                    ?: settings.getCurrentAssistant()
                val modelId = assistant.chatModelId ?: settings.chatModelId
                val model = settings.findModelById(modelId)
                    ?: error("Conversation model not found")
                val tools = buildConversationTools(
                    settings = settings,
                    assistant = assistant,
                    conversation = currentConversation,
                    model = model,
                )

                val resolution = createToolApprovalResolution(
                    toolCall = pendingToolCall,
                    approved = approved,
                    reason = reason,
                    answer = answer,
                    tools = tools,
                )

                val sanitizedResults = extractInjectedImagePayloads(
                    listOf(resolution.toolResult),
                    supportsVision = model.inputModalities.contains(Modality.IMAGE),
                )
                val baseToolMessage = UIMessage(
                    role = MessageRole.TOOL,
                    parts = sanitizedResults,
                )

                val updatedConversation = currentConversation
                    .updateToolApprovalState(
                        toolCallId = toolCallId,
                        approvalState = resolution.approvalState,
                    )
                    .let { conversationWithApproval ->
                        val existing = conversationWithApproval.currentMessages
                        val lastMsg = existing.lastOrNull()
                        val newMessages = if (lastMsg?.role == MessageRole.TOOL) {
                            existing.dropLast(1) + lastMsg.copy(parts = lastMsg.parts + sanitizedResults)
                        } else {
                            existing + baseToolMessage
                        }
                        conversationWithApproval.updateCurrentMessages(newMessages)
                    }

                saveConversation(conversationId, updatedConversation)
                handleMessageComplete(
                    conversationId = conversationId,
                    suppressCompletionNotification = true,
                )

                emitGenerationDone(conversationId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _errorFlow.emit(e)
            }
        }
    }

    fun sendMessage(
        conversationId: Uuid,
        content: List<UIMessagePart>,
        answer: Boolean = true,
        persistenceMode: ChatPersistenceMode = ChatPersistenceMode.NORMAL,
        suppressCompletionNotification: Boolean = false,
        groupTargetMemberId: Uuid? = null,
        groupAutoMode: Boolean = false,
    ) {
        // 标记为临时对话
        val currentMode = getConversationPersistenceMode(conversationId)
        val effectiveMode = if (persistenceMode == ChatPersistenceMode.NORMAL) {
            currentMode
        } else {
            persistenceMode
        }
        setConversationPersistenceMode(conversationId, effectiveMode)

        // 取消现有的生成任务

        launchGeneration(conversationId) {
            try {
                var effectiveContent = content
                val currentConversation = getConversationFlow(conversationId).value
                val settings = settingsStore.settingsFlow.first()
                val conversationContext = settings.resolveConversationContext(currentConversation)
                val workspaceId = conversationContext.assistant?.workspaceId?.toString()

                if (workspaceId != null) {
                    withContext(Dispatchers.IO) {
                        effectiveContent.forEach { part ->
                            val url = when(part) {
                                is UIMessagePart.Image -> part.url
                                is UIMessagePart.Video -> part.url
                                is UIMessagePart.Audio -> part.url
                                is UIMessagePart.Document -> part.url
                                else -> null
                            }
                            val fileName = when(part) {
                                is UIMessagePart.Document -> part.fileName ?: url?.substringAfterLast("/")?.substringBefore("?")
                                else -> url?.substringAfterLast("/")?.substringBefore("?")
                            }
                            if (url != null && url.startsWith("file://")) {
                                try {
                                    val uri = java.net.URI(url)
                                    val file = java.io.File(uri)
                                    if (file.exists()) {
                                        file.inputStream().use { stream ->
                                            workspaceRepository.importFile(
                                                id = workspaceId,
                                                area = me.rerere.workspace.WorkspaceStorageArea.FILES,
                                                destinationPath = getWorkspaceCwd(
                                                    assistantName = conversationContext.assistant.name,
                                                    chatTitle = currentConversation.title,
                                                    chatId = currentConversation.id.toString()
                                                ).removePrefix("/workspace/").removePrefix("/workspace") + "/uploads",
                                                fileName = fileName ?: file.name,
                                                inputStream = stream
                                            )
                                        }
                                    }
                                } catch (e: Exception) {
                if (e is CancellationException) throw e
                                    e.printStackTrace()
                                }
                            }
                        }
                    }
                }

                // 添加消息到列表
                val newConversation = currentConversation.copy(
                    messageNodes = currentConversation.messageNodes + UIMessage(
                        role = MessageRole.USER,
                        parts = effectiveContent,
                    ).toMessageNode(),
                )
                if (effectiveMode == ChatPersistenceMode.PERSIST_ON_REPLY) {
                    updateConversation(conversationId, newConversation)
                    persistConversationToRepository(newConversation)
                    setConversationPersistenceMode(conversationId, ChatPersistenceMode.NORMAL)
                } else {
                    saveConversation(conversationId, newConversation)
                }

                // Record daily activity for the heatmap (persists even if chat is deleted)
                withContext(Dispatchers.IO) {
                    conversationRepo.recordDailyActivity()
                }

                // 开始补全
                if(answer){
                    handleMessageComplete(
                        conversationId = conversationId,
                        suppressCompletionNotification = suppressCompletionNotification,
                        groupTargetMemberId = groupTargetMemberId,
                        groupAutoMode = groupAutoMode,
                    )
                }

                emitGenerationDone(conversationId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _errorFlow.emit(e)
            }
        }
    }

    /**
     * Triggers a group member reply (or Auto mode chain) against the existing conversation
     * without appending a new user message (e.g. when tapping a member pill with an empty draft).
     */
    fun triggerGroupMemberReply(
        conversationId: Uuid,
        targetMemberId: Uuid? = null,
        autoMode: Boolean = false,
        suppressCompletionNotification: Boolean = false,
    ) {
        launchGeneration(conversationId) {
            try {
                handleMessageComplete(
                    conversationId = conversationId,
                    suppressCompletionNotification = suppressCompletionNotification,
                    groupTargetMemberId = targetMemberId,
                    groupAutoMode = autoMode,
                )
                emitGenerationDone(conversationId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                e.printStackTrace()
                _errorFlow.emit(e)
            }
        }
    }

    // Regenerate message - TURN-BASED for assistant messages
    // When regenerating an assistant message, we regenerate the entire turn
    // by finding the last user message and regenerating from there
    //
    fun regenerateAtMessage(
        conversationId: Uuid,
        message: UIMessage,
        regenerateAssistantMsg: Boolean = true,
        suppressCompletionNotification: Boolean = false,
        groupAutoMode: Boolean = false,
    ) {
        launchGeneration(conversationId) {
            try {
                val conversation = getConversationFlow(conversationId).value
                val settings = settingsStore.settingsFlow.first()
                val conversationAssistant = settings.resolveConversationContext(conversation).assistant

                if (message.role == MessageRole.USER) {
                    // If user message, truncate to that message and regenerate
                    val node = conversation.getMessageNodeByMessage(message) ?: return@launchGeneration
                    val indexAt = conversation.messageNodes.indexOf(node)
                    val previousNextSenderId = conversation.messageNodes
                        .getOrNull(indexAt + 1)
                        ?.currentMessage
                        ?.groupSenderId()
                    val newConversation = conversation.copy(
                        messageNodes = conversation.messageNodes.subList(0, indexAt + 1)
                    )
                    saveConversation(
                        conversationId = conversationId,
                        conversation = newConversation,
                        preserveConsolidation = true,
                    )
                    handleMessageComplete(
                        conversationId = conversationId,
                        preserveConsolidation = true,
                        suppressCompletionNotification = suppressCompletionNotification,
                        groupTargetMemberId = if (conversationAssistant.isGroup && !groupAutoMode) {
                            previousNextSenderId
                        } else {
                            null
                        },
                        groupAutoMode = conversationAssistant.isGroup && (groupAutoMode || previousNextSenderId == null),
                    )
                } else if (conversationAssistant.isGroup && regenerateAssistantMsg) {
                    // PER-MEMBER REGENERATION in group chats: only regenerate this single member's
                    // reply, preserving all other members' replies before and after it.
                    val clickedNode = conversation.getMessageNodeByMessage(message) ?: return@launchGeneration
                    val clickedIndex = conversation.messageNodes.indexOf(clickedNode)
                    val clickedSenderId = clickedNode.currentMessage.groupSenderId()
                    var turnStartIndex = clickedIndex
                    while (turnStartIndex > 0) {
                        val currentNode = conversation.messageNodes[turnStartIndex]
                        if (currentNode.forceTurnBreakBefore) break
                        val prevNode = conversation.messageNodes[turnStartIndex - 1]
                        if (prevNode.role == MessageRole.USER) break
                        val prevSenderId = prevNode.currentMessage.groupSenderId()
                        if (prevNode.role == MessageRole.ASSISTANT && prevSenderId != clickedSenderId) break
                        turnStartIndex--
                    }

                    val validMembers = resolveValidGroupMembers(conversationAssistant, settings.assistants) { missingId ->
                        Log.w(TAG, "Skipping orphaned group member $missingId in group ${conversationAssistant.id}")
                    }
                    val targetMember = clickedSenderId?.let { id -> validMembers.firstOrNull { it.id == id } }
                        ?: validMembers.firstOrNull()
                    if (targetMember == null) {
                        _errorFlow.emit(IllegalStateException(context.getString(R.string.group_error_no_members)))
                        return@launchGeneration
                    }

                    val versionTag = kotlin.uuid.Uuid.random().toString()
                    val anchorNode = conversation.messageNodes[turnStartIndex]
                    val blankMessage = UIMessage(
                        role = MessageRole.ASSISTANT,
                        parts = emptyList(),
                        versionTag = versionTag,
                    ).withGroupSender(targetMember.id)
                    val newMessages = anchorNode.messages + blankMessage
                    val seededNodes = conversation.messageNodes.toMutableList().apply {
                        this[turnStartIndex] = anchorNode.copy(
                            messages = newMessages,
                            selectIndex = newMessages.lastIndex,
                        )
                    }
                    val inputMessages = conversation.messageNodes
                        .subList(0, turnStartIndex)
                        .currentVersionMessages()
                    saveConversation(
                        conversationId = conversationId,
                        conversation = conversation.copy(messageNodes = seededNodes),
                        preserveConsolidation = true,
                    )
                    handleMessageComplete(
                        conversationId = conversationId,
                        preserveConsolidation = true,
                        suppressCompletionNotification = suppressCompletionNotification,
                        assistantRegeneration = AssistantRegenerationContext(
                            inputMessages = inputMessages,
                            turnStartNodeIndex = turnStartIndex,
                            versionTag = versionTag,
                        ),
                        groupTargetMemberId = targetMember.id,
                        groupAutoMode = false,
                    )
                } else {
                    // TURN-BASED REGENERATION for assistant messages
                    if (regenerateAssistantMsg) {
                        val clickedNode = conversation.getMessageNodeByMessage(message) ?: return@launchGeneration
                        val clickedIndex = conversation.messageNodes.indexOf(clickedNode)

                        // Find the last user message before this point
                        val lastUserIndex = conversation.messageNodes
                            .subList(0, clickedIndex + 1)
                            .indexOfLast { it.role == MessageRole.USER }

                        if (lastUserIndex >= 0) {
                            // Find the assistant turn start.
                            val firstAssistantIndex = lastUserIndex + 1

                            // Preserve every previous turn snapshot, including tool calls/results.
                            // Generated nodes are merged positionally into this turn under one tag;
                            // nodes absent from a shorter version remain stored but are not selected.
                            val versionTag = kotlin.uuid.Uuid.random().toString()
                            val oldFirstAssistant = conversation.messageNodes.getOrNull(firstAssistantIndex)
                            if (oldFirstAssistant != null) {
                                val blankMessage = UIMessage(
                                    role = MessageRole.ASSISTANT,
                                    parts = emptyList(),
                                    versionTag = versionTag,
                                )
                                val newMessages = oldFirstAssistant.messages + blankMessage
                                val seededNodes = conversation.messageNodes.toMutableList().apply {
                                    this[firstAssistantIndex] = oldFirstAssistant.copy(
                                        messages = newMessages,
                                        selectIndex = newMessages.lastIndex,
                                    )
                                }
                                val inputMessages = conversation.messageNodes
                                    .subList(0, lastUserIndex + 1)
                                    .currentVersionMessages()
                                saveConversation(
                                    conversationId = conversationId,
                                    conversation = conversation.copy(messageNodes = seededNodes),
                                    preserveConsolidation = true,
                                )
                                handleMessageComplete(
                                    conversationId = conversationId,
                                    preserveConsolidation = true,
                                    suppressCompletionNotification = suppressCompletionNotification,
                                    assistantRegeneration = AssistantRegenerationContext(
                                        inputMessages = inputMessages,
                                        turnStartNodeIndex = firstAssistantIndex,
                                        versionTag = versionTag,
                                    ),
                                )
                            }
                        } else {
                            // No user message found, regenerate from the clicked node
                            handleMessageComplete(
                                conversationId = conversationId,
                                messageRange = 0..clickedIndex, // Ensure we encompass up to clickedIndex 
                                preserveConsolidation = true,
                                suppressCompletionNotification = suppressCompletionNotification,
                            )
                        }
                    } else {
                        saveConversation(
                            conversationId = conversationId,
                            conversation = conversation,
                            preserveConsolidation = true,
                        )
                    }
                }

                emitGenerationDone(conversationId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _errorFlow.emit(e)
            }
        }
    }

    // 处理消息补全
    private suspend fun handleMessageComplete(
        conversationId: Uuid,
        messageRange: ClosedRange<Int>? = null,
        preserveConsolidation: Boolean = false,
        suppressCompletionNotification: Boolean = false,
        assistantRegeneration: AssistantRegenerationContext? = null,
        groupTargetMemberId: Uuid? = null,
        groupAutoMode: Boolean = false,
    ) {
        val settings = settingsStore.settingsFlow.first()

        // Track generation start time for tokens/sec calculation
        // Set on first token arrival to exclude TTFT (time to first token) from the calculation
        var firstTokenTime: Long? = null
        var lastStreamingPersistMs = 0L
        var lastStreamingUiUpdateMs = 0L
        var latestStreamingConversation: Conversation? = null
        var contextOverflowAttempts = 0
        var contextBudgetScale = 1.0

        runCatching {
            var conversation = normalizeConversation(getConversationFlow(conversationId).value)
            val conversationContext = settings.resolveConversationContext(conversation)
            val assistant = conversationContext.assistant
            if (assistant.isGroup) {
                handleGroupMessageComplete(
                    conversationId = conversationId,
                    groupAssistant = assistant,
                    settings = settings,
                    targetMemberId = groupTargetMemberId,
                    autoMode = groupAutoMode,
                    preserveConsolidation = preserveConsolidation,
                    suppressCompletionNotification = suppressCompletionNotification,
                    assistantRegeneration = assistantRegeneration,
                )
                return
            }
            val model = conversationContext.chatModel ?: return

            // reset suggestions
            updateConversation(conversationId, conversation.copy(chatSuggestions = emptyList()))
            conversation = getConversationFlow(conversationId).value

            // Check if model supports tools when external tools are configured
            val tools = buildConversationTools(
                settings = settings,
                assistant = assistant,
                conversation = conversation,
                model = model,
            )
            val hasExternalTools = tools.isNotEmpty()
            if (!model.abilities.contains(ModelAbility.TOOL)) {
                if (hasExternalTools) {
                    _errorFlow.emit(IllegalStateException(context.getString(R.string.tools_warning)))
                }
            }

            // check invalid messages
            checkInvalidMessages(conversationId)
            conversation = getConversationFlow(conversationId).value

            while (true) {
                conversation = getConversationFlow(conversationId).value
                try {
                    val memoryContextEnabled = assistant.enableMemory &&
                        getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL
                    val memorySnapshot = if (memoryContextEnabled) {
                        memoryRepository.getCombinedMemoriesFlow(conversation.assistantId.toString()).first()
                    } else {
                        emptyList()
                    }
                    val requestMemories = if (!memoryContextEnabled) {
                        emptyList()
                    } else if (assistant.useRagMemoryRetrieval) {
                        val lastUserMessage = conversation.currentMessages
                            .lastOrNull { it.role == MessageRole.USER }
                            ?.toText()
                            .orEmpty()
                        if (settings.enableRagLogging) Log.d("RAG", "Query: $lastUserMessage")
                        if (lastUserMessage.isNotBlank()) {
                            memoryRepository.retrieveRelevantMemories(
                                assistantId = conversation.assistantId.toString(),
                                query = lastUserMessage,
                                limit = if (assistant.ragLimit > 50) 9999 else assistant.ragLimit,
                                similarityThreshold = assistant.ragSimilarityThreshold,
                                includeCore = assistant.ragIncludeCore,
                                includeEpisodes = assistant.ragIncludeEpisodes,
                            ).also { results ->
                                if (settings.enableRagLogging) {
                                    Log.d("RAG", "Retrieved ${results.size} memories")
                                    results.forEach { memory ->
                                        Log.d("RAG", " - [${memory.type}] ${memory.content.take(50)}...")
                                    }
                                }
                            }
                        } else {
                            memorySnapshot.filter { it.type == 0 }.take(50)
                        }
                    } else {
                        memorySnapshot.filter { it.type == 0 }.take(50)
                    }
                    val memoryRevisionCandidates = if (assistant.useRagMemoryRetrieval) {
                        memorySnapshot.filter { memory ->
                            (memory.type == 0 && assistant.ragIncludeCore) ||
                                (memory.type == 1 && assistant.ragIncludeEpisodes)
                        }.take(1_000)
                    } else {
                        memorySnapshot.filter { it.type == 0 }.take(50)
                    }
                    val memoryRevision = memoryRevisionCandidates.map { memory ->
                        listOf(memory.id, memory.content, memory.type, memory.timestamp)
                    }.hashCode()
                    // start generating
                    generationHandler.generateText(
                settings = settings,
                model = model,
                messages = assistantRegeneration?.inputMessages ?: conversation.currentMessages.let {
                    if (messageRange != null) {
                        it.subList(messageRange.start, messageRange.endInclusive + 1)
                    } else {
                        it
                    }
                },
                assistant = assistant,
                memories = requestMemories,
                inputTransformers = buildList {
                    addAll(defaultChatInputTransformers)
                    val cwd = getWorkspaceCwd(
                        assistantName = assistant?.name ?: "",
                        chatTitle = conversation.title,
                        chatId = conversation.id.toString()
                    )
                    add(WorkspaceReminderTransformer(workspaceRepository, cwd))
                    add(templateTransformer)
                },
                outputTransformers = defaultChatOutputTransformers,
                tools = tools,
                truncateIndex = conversation.truncateIndex,
                enabledModeIds = conversation.enabledModeIds,
                enabledLorebookIds = conversation.enabledLorebookIds,
                enabledAdditionalContextIds = conversation.enabledAdditionalContextIds,
                activeConversationId = conversation.id,
                contextSummary = conversation.contextSummary,
                contextSummaryUpToIndex = conversation.contextSummaryUpToIndex,
                contextBudgetScale = contextBudgetScale,
                contextUsageSourceKey = if (assistantRegeneration == null && messageRange == null) {
                    contextUsageSourceKey(conversation, assistant, model, settings, memoryRevision)
                } else {
                    null
                },
                onContextUsage = { usage ->
                    val current = _contextUsage.value
                    _contextUsage.value = current + (conversationId to usage)
                },
            ).onCompletion { cause ->
                if (cause != null && cause !is CancellationException) {
                    localTools.phoneUseManager.setError(conversationId, cause.message ?: "Phone use interrupted")
                }
                withContext(NonCancellable) {
                    if (conversationDeletionLedger.isTombstoned(conversationId)) {
                        LogUtil.i(TAG, "generation onCompletion: skipping persist for tombstoned $conversationId")
                        return@withContext
                    }
                    // Calculate generation duration from first token (excludes TTFT)
                    val generationDurationMs = firstTokenTime?.let { System.currentTimeMillis() - it }

                    // 可能被取消了，或者意外结束，兜底更新
                    val liveConversation = getConversationFlow(conversationId).value
                    val currentConversation = latestStreamingConversation?.let {
                        liveConversation.copy(messageNodes = it.messageNodes)
                    } ?: liveConversation
                    val regenerationLastNodeIndex = assistantRegeneration?.let { regeneration ->
                        val turnEndIndex = currentConversation.messageNodes
                            .subList(regeneration.turnStartNodeIndex, currentConversation.messageNodes.size)
                            .indexOfFirst { it.role == MessageRole.USER }
                            .let { offset ->
                                if (offset == -1) currentConversation.messageNodes.size
                                else regeneration.turnStartNodeIndex + offset
                            }
                        (regeneration.turnStartNodeIndex until turnEndIndex).lastOrNull { index ->
                            currentConversation.messageNodes[index].messages.any {
                                it.versionTag == regeneration.versionTag
                            }
                        }
                    }
                    val updatedConversation = currentConversation.copy(
                        messageNodes = currentConversation.messageNodes.mapIndexed { index, node ->
                            node.copy(messages = node.messages.map { msg ->
                                val finishedMsg = msg.finishReasoning()
                                // Add generation duration to the last assistant message
                                val isCompletionTarget = if (assistantRegeneration == null) {
                                    index == currentConversation.messageNodes.lastIndex
                                } else {
                                    index == regenerationLastNodeIndex &&
                                        finishedMsg.versionTag == assistantRegeneration.versionTag
                                }
                                if (isCompletionTarget && finishedMsg.role == MessageRole.ASSISTANT && finishedMsg.generationDurationMs == null) {
                                    // Debug usage
                                    if (finishedMsg.usage == null) {
                                        Log.w(TAG, "Assistant message usage is null in onCompletion")
                                    }
                                    finishedMsg.copy(generationDurationMs = generationDurationMs)
                                } else {
                                    finishedMsg
                                }
                            })
                        },
                        updateAt = Instant.now()
                    )
                    val cleanedConversation = updatedConversation.removeTrailingEmptyOcrPlaceholder()
                    updateConversation(conversationId, cleanedConversation)
                    val completionPersisted = if (getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL) {
                        persistConversationToRepository(
                            conversation = cleanedConversation,
                            preserveConsolidation = preserveConsolidation,
                        )
                    } else {
                        true
                    }

                    // Show notification if app is not in foreground
                    if (
                        cause == null &&
                        completionPersisted &&
                        !cleanedConversation.hasPendingToolApprovals() &&
                        cleanedConversation.currentMessages.lastOrNull()?.hasDurableAssistantProgress() == true &&
                        !suppressCompletionNotification &&
                        !localTools.phoneUseManager.ownsCompletion(conversationId) &&
                        !isForeground.value &&
                        settings.displaySetting.enableNotificationOnMessageGeneration
                    ) {
                        sendGenerationDoneNotification(conversationId)
                    }
                }
            }.collect { chunk ->
                currentCoroutineContext().ensureActive()
                // Set first token time on first chunk arrival (excludes TTFT from tok/s)
                val isFirstTokenArrival = firstTokenTime == null
                if (isFirstTokenArrival) {
                    firstTokenTime = System.currentTimeMillis()
                }
                
                when (chunk) {
                    is GenerationChunk.Messages -> {
                        val liveConversation = getConversationFlow(conversationId).value
                        val currentConversation = latestStreamingConversation?.let {
                            liveConversation.copy(messageNodes = it.messageNodes)
                        } ?: liveConversation
                        val updatedConversation = if (assistantRegeneration != null) {
                            mergeRegeneratedAssistantTurn(
                                conversation = currentConversation,
                                turnStartIndex = assistantRegeneration.turnStartNodeIndex,
                                versionTag = assistantRegeneration.versionTag,
                                generatedMessages = chunk.messages.drop(assistantRegeneration.inputMessages.size),
                            )
                        } else {
                            currentConversation.updateCurrentMessages(chunk.messages)
                        }.copy(updateAt = Instant.now())
                        latestStreamingConversation = updatedConversation

                        val nowMs = System.currentTimeMillis()
                        val hasPendingApproval = updatedConversation.hasPendingToolApprovals()
                        val hasNewToolCall = chunk.messages.lastOrNull()?.getToolCalls()?.isNotEmpty() == true
                        val shouldUpdateUi = isFirstTokenArrival || hasPendingApproval || hasNewToolCall ||
                            (nowMs - lastStreamingUiUpdateMs >= STREAMING_UI_UPDATE_INTERVAL_MS)

                        if (shouldUpdateUi) {
                            updateConversation(conversationId, updatedConversation)
                            lastStreamingUiUpdateMs = nowMs
                        }

                        if (
                            getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL &&
                            shouldPersistStreamingCheckpoint(
                                conversation = updatedConversation,
                                nowMs = nowMs,
                                lastPersistMs = lastStreamingPersistMs,
                            )
                        ) {
                            if (persistConversationToRepository(
                                    conversation = updatedConversation,
                                    preserveConsolidation = preserveConsolidation,
                                    syncAttachments = false,
                                )
                            ) {
                                lastStreamingPersistMs = nowMs
                            }
                        }
                    }
                }
            }
                } catch (error: Throwable) {
                    if (error is CancellationException) throw error
                    if (
                        model.contextCapacityTokens != null &&
                        contextOverflowAttempts < SMART_CONTEXT_OVERFLOW_RETRIES &&
                        error.isContextWindowOverflow()
                    ) {
                        contextOverflowAttempts++
                        contextBudgetScale = (contextBudgetScale * 0.65).coerceAtLeast(0.08)
                        Log.w(
                            TAG,
                            "Provider rejected context; silently retrying with budget scale " +
                                "$contextBudgetScale ($contextOverflowAttempts/$SMART_CONTEXT_OVERFLOW_RETRIES)",
                        )
                        firstTokenTime = null
                        continue
                    }
                    throw error
                }

                break
            }
        }.onFailure {
            if (it is CancellationException) throw it
            it.printStackTrace()
            _errorFlow.emit(it)
            Logging.log(TAG, "handleMessageComplete: $it")
            Logging.log(TAG, it.stackTraceToString())
        }.onSuccess {
            val finalConversation = getConversationFlow(conversationId).value
            saveConversation(
                conversationId = conversationId,
                conversation = finalConversation,
                preserveConsolidation = preserveConsolidation,
            )
            if (finalConversation.hasPendingToolApprovals()) {
                return@onSuccess
            }

            addConversationReference(conversationId) // 添加引用
            appScope.launch {
                coroutineScope {
                    launch {
                        // Fetch fresh conversation from DB to ensure we have the latest state
                        // This matches the manual regeneration pattern which works correctly
                        val freshConversation = withContext(Dispatchers.IO) {
                            conversationRepo.getConversationById(conversationId)
                        }
                        if (freshConversation != null) {
                            generateTitle(conversationId, freshConversation)
                        } else {
                            Log.w(TAG, "generateTitle: conversation not found in DB for $conversationId")
                        }
                    }
                    launch {
                        generateSuggestion(
                            conversationId = conversationId,
                            conversation = finalConversation,
                            preserveConsolidation = preserveConsolidation,
                        )
                    }
                    
                    // Auto-summarization check
                    launch {
                        checkAndAutoSummarize(conversationId, finalConversation, settings)
                    }
                }
            }.invokeOnCompletion {
                removeConversationReference(conversationId) // 移除引用
            }
        }
    }

    private suspend fun handleGroupMessageComplete(
        conversationId: Uuid,
        groupAssistant: me.rerere.rikkahub.data.model.Assistant,
        settings: Settings,
        targetMemberId: Uuid?,
        autoMode: Boolean,
        preserveConsolidation: Boolean,
        suppressCompletionNotification: Boolean,
        assistantRegeneration: AssistantRegenerationContext?,
    ) {
        runCatching {
            val validMembers = resolveValidGroupMembers(groupAssistant, settings.assistants) { missingId ->
                Log.w(TAG, "Skipping missing group member id=$missingId in group=${groupAssistant.id}")
            }
            if (validMembers.isEmpty()) {
                _errorFlow.emit(IllegalStateException(context.getString(R.string.group_error_no_members)))
                return
            }

            // Always suppress quick-message suggestions in group chats
            val initialConversation = normalizeConversation(getConversationFlow(conversationId).value)
            updateConversation(conversationId, initialConversation.copy(chatSuggestions = emptyList()))
            checkInvalidMessages(conversationId)

            when {
                assistantRegeneration != null -> {
                    val speaker = targetMemberId?.let { id -> validMembers.firstOrNull { it.id == id } }
                        ?: validMembers.first()
                    generateGroupMemberReply(
                        conversationId = conversationId,
                        groupAssistant = groupAssistant,
                        speaker = speaker,
                        validMembers = validMembers,
                        settings = settings,
                        preserveConsolidation = preserveConsolidation,
                        suppressCompletionNotification = suppressCompletionNotification,
                        assistantRegeneration = assistantRegeneration,
                    )
                }

                targetMemberId != null -> {
                    val speaker = validMembers.firstOrNull { it.id == targetMemberId } ?: validMembers.first()
                    generateGroupMemberReply(
                        conversationId = conversationId,
                        groupAssistant = groupAssistant,
                        speaker = speaker,
                        validMembers = validMembers,
                        settings = settings,
                        preserveConsolidation = preserveConsolidation,
                        suppressCompletionNotification = suppressCompletionNotification,
                        assistantRegeneration = null,
                    )
                }

                autoMode -> {
                    val hostModelId = groupAssistant.hostModelId ?: groupAssistant.chatModelId ?: settings.chatModelId
                    val hostModel = settings.findModelById(hostModelId)
                    val hostProvider = hostModel?.findProvider(settings.providers)
                    if (hostModel == null || hostProvider == null) {
                        _errorFlow.emit(IllegalStateException(context.getString(R.string.group_error_no_host_model)))
                        return
                    }
                    val maxChain = groupAssistant.groupMaxChain.coerceIn(1, MAX_GROUP_CHAIN_LIMIT)
                    runAutoModeChain(
                        maxChain = maxChain,
                        selectNextSpeaker = { step, cap ->
                            currentCoroutineContext().ensureActive()
                            val currentConv = getConversationFlow(conversationId).value
                            selectNextGroupSpeaker(
                                groupAssistant = groupAssistant,
                                validMembers = validMembers,
                                conversationMessages = currentConv.currentMessages,
                                settings = settings,
                                hostModel = hostModel,
                                hostProvider = hostProvider,
                                chainStep = step,
                                maxChain = cap,
                            )
                        },
                        onSpeakerTurn = { step, speaker ->
                            currentCoroutineContext().ensureActive()
                            generateGroupMemberReply(
                                conversationId = conversationId,
                                groupAssistant = groupAssistant,
                                speaker = speaker,
                                validMembers = validMembers,
                                settings = settings,
                                preserveConsolidation = preserveConsolidation,
                                suppressCompletionNotification = suppressCompletionNotification || step < maxChain - 1,
                                assistantRegeneration = null,
                            )
                            val updatedConv = getConversationFlow(conversationId).value
                            !updatedConv.hasPendingToolApprovals()
                        },
                    )
                }

                else -> {
                    // Manual mode without a selected member: nothing to generate.
                    return
                }
            }
        }.onFailure {
            if (it is CancellationException) throw it
            it.printStackTrace()
            _errorFlow.emit(it)
            Logging.log(TAG, "handleGroupMessageComplete: $it")
            Logging.log(TAG, it.stackTraceToString())
        }.onSuccess {
            val finalConversation = getConversationFlow(conversationId).value
            saveConversation(
                conversationId = conversationId,
                conversation = finalConversation.copy(chatSuggestions = emptyList()),
                preserveConsolidation = preserveConsolidation,
            )
            if (finalConversation.hasPendingToolApprovals()) {
                return@onSuccess
            }

            addConversationReference(conversationId)
            appScope.launch {
                coroutineScope {
                    launch {
                        val freshConversation = withContext(Dispatchers.IO) {
                            conversationRepo.getConversationById(conversationId)
                        }
                        if (freshConversation != null) {
                            generateTitle(conversationId, freshConversation)
                        }
                    }
                    // Suggestions are suppressed in group chats.
                }
            }.invokeOnCompletion {
                removeConversationReference(conversationId)
            }
        }
    }

    private suspend fun selectNextGroupSpeaker(
        groupAssistant: me.rerere.rikkahub.data.model.Assistant,
        validMembers: List<me.rerere.rikkahub.data.model.Assistant>,
        conversationMessages: List<UIMessage>,
        settings: Settings,
        hostModel: Model,
        hostProvider: me.rerere.ai.provider.ProviderSetting,
        chainStep: Int,
        maxChain: Int,
    ): me.rerere.rikkahub.data.model.Assistant? {
        val supportsTools = ModelAbility.TOOL in hostModel.abilities
        val hostMessages = buildHostSelectionMessages(
            group = groupAssistant,
            members = validMembers,
            conversationMessages = conversationMessages,
            senderNameLookup = { id -> settings.getAssistantById(id)?.name },
            supportsTools = supportsTools,
            chainStep = chainStep,
            maxChain = maxChain,
        )
        val hostTools = if (supportsTools) listOf(createSelectMemberTool()) else emptyList()
        val providerHandler = providerManager.getProviderByType(hostProvider)
        val response = providerHandler.generateText(
            providerSetting = hostProvider,
            messages = hostMessages,
            params = TextGenerationParams(
                model = hostModel,
                temperature = 0.2f,
                tools = hostTools,
                maxTokens = 256,
            ),
        )
        val responseMessage = response.choices.firstOrNull()?.message
        val parsed = parseMemberSelection(responseMessage, validMembers)
        val selected = resolveSpeakerOrFallback(parsed, validMembers)
        Log.d(TAG, "Group host selection step=$chainStep parsed=$parsed -> speaker=${selected?.name}")
        return selected
    }

    private suspend fun generateGroupMemberReply(
        conversationId: Uuid,
        groupAssistant: me.rerere.rikkahub.data.model.Assistant,
        speaker: me.rerere.rikkahub.data.model.Assistant,
        validMembers: List<me.rerere.rikkahub.data.model.Assistant>,
        settings: Settings,
        preserveConsolidation: Boolean,
        suppressCompletionNotification: Boolean,
        assistantRegeneration: AssistantRegenerationContext?,
    ) {
        val speakerModelId = speaker.chatModelId ?: groupAssistant.chatModelId ?: settings.chatModelId
        val model = settings.findModelById(speakerModelId)
        if (model == null) {
            _errorFlow.emit(IllegalStateException(context.getString(R.string.group_error_no_model)))
            return
        }

        val speakerForPrompt = buildGroupMemberAssistant(
            member = speaker,
            group = groupAssistant,
            allMembers = validMembers,
        )

        var firstTokenTime: Long? = null
        var lastStreamingPersistMs = 0L
        var lastStreamingUiUpdateMs = 0L
        var latestStreamingConversation: Conversation? = null
        var contextOverflowAttempts = 0
        var contextBudgetScale = 1.0

        val baseConversation = getConversationFlow(conversationId).value
        val baseNodeCount = baseConversation.messageNodes.size
        val baseMessages = assistantRegeneration?.inputMessages ?: baseConversation.currentMessages
        val replyVersionTag = assistantRegeneration?.versionTag ?: Uuid.random().toString()

        val tools = buildConversationTools(
            settings = settings,
            assistant = speaker,
            conversation = baseConversation,
            model = model,
        )

        while (true) {
            val conversation = getConversationFlow(conversationId).value
            try {
                // Load speaker's own memories read-only (group chats never mutate member memories)
                val memoryContextEnabled = speaker.enableMemory &&
                    getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL
                val memorySnapshot = if (memoryContextEnabled) {
                    memoryRepository.getCombinedMemoriesFlow(speaker.id.toString()).first()
                } else {
                    emptyList()
                }
                val requestMemories = if (!memoryContextEnabled) {
                    emptyList()
                } else if (speaker.useRagMemoryRetrieval) {
                    val lastUserMessage = baseMessages
                        .lastOrNull { it.role == MessageRole.USER }
                        ?.toText()
                        .orEmpty()
                    if (lastUserMessage.isNotBlank()) {
                        memoryRepository.retrieveRelevantMemories(
                            assistantId = speaker.id.toString(),
                            query = lastUserMessage,
                            limit = if (speaker.ragLimit > 50) 9999 else speaker.ragLimit,
                            similarityThreshold = speaker.ragSimilarityThreshold,
                            includeCore = speaker.ragIncludeCore,
                            includeEpisodes = speaker.ragIncludeEpisodes,
                        )
                    } else {
                        memorySnapshot.filter { it.type == 0 }.take(50)
                    }
                } else {
                    memorySnapshot.filter { it.type == 0 }.take(50)
                }

                val groupInputTransformer = GroupChatInputTransformer(
                    senderNameLookup = { id -> settings.getAssistantById(id)?.name },
                )

                generationHandler.generateText(
                    settings = settings,
                    model = model,
                    messages = baseMessages,
                    assistant = speakerForPrompt,
                    memories = requestMemories,
                    inputTransformers = buildList {
                        add(groupInputTransformer)
                        addAll(defaultChatInputTransformers)
                        val cwd = getWorkspaceCwd(
                            assistantName = speaker.name,
                            chatTitle = conversation.title,
                            chatId = conversation.id.toString(),
                        )
                        add(WorkspaceReminderTransformer(workspaceRepository, cwd))
                        add(templateTransformer)
                    },
                    outputTransformers = defaultChatOutputTransformers,
                    tools = tools,
                    truncateIndex = conversation.truncateIndex,
                    enabledModeIds = conversation.enabledModeIds,
                    enabledLorebookIds = conversation.enabledLorebookIds,
                    enabledAdditionalContextIds = conversation.enabledAdditionalContextIds,
                    activeConversationId = conversation.id,
                    contextSummary = conversation.contextSummary,
                    contextSummaryUpToIndex = conversation.contextSummaryUpToIndex,
                    contextBudgetScale = contextBudgetScale,
                    allowMemoryMutationTools = false,
                    onContextUsage = { usage ->
                        val current = _contextUsage.value
                        _contextUsage.value = current + (conversationId to usage)
                    },
                ).onCompletion { cause ->
                    withContext(NonCancellable) {
                        if (conversationDeletionLedger.isTombstoned(conversationId)) {
                            return@withContext
                        }
                        val generationDurationMs = firstTokenTime?.let { System.currentTimeMillis() - it }
                        val liveConversation = getConversationFlow(conversationId).value
                        val currentConversation = latestStreamingConversation?.let {
                            liveConversation.copy(messageNodes = it.messageNodes)
                        } ?: liveConversation

                        val updatedConversation = currentConversation.copy(
                            messageNodes = currentConversation.messageNodes.mapIndexed { index, node ->
                                node.copy(messages = node.messages.map { msg ->
                                    val finishedMsg = msg.finishReasoning()
                                    val isTarget = finishedMsg.versionTag == replyVersionTag &&
                                        finishedMsg.role == MessageRole.ASSISTANT &&
                                        finishedMsg.generationDurationMs == null &&
                                        (assistantRegeneration != null || index >= baseNodeCount)
                                    if (isTarget) {
                                        finishedMsg
                                            .withGroupSender(speaker.id)
                                            .copy(generationDurationMs = generationDurationMs)
                                    } else {
                                        finishedMsg
                                    }
                                })
                            },
                            updateAt = Instant.now(),
                        )
                        val cleanedConversation = updatedConversation.removeTrailingEmptyOcrPlaceholder()
                        updateConversation(conversationId, cleanedConversation)
                        val completionPersisted = if (getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL) {
                            persistConversationToRepository(
                                conversation = cleanedConversation,
                                preserveConsolidation = preserveConsolidation,
                            )
                        } else {
                            true
                        }
                        if (
                            cause == null &&
                            completionPersisted &&
                            !cleanedConversation.hasPendingToolApprovals() &&
                            cleanedConversation.currentMessages.lastOrNull()?.hasDurableAssistantProgress() == true &&
                            !suppressCompletionNotification &&
                            !isForeground.value &&
                            settings.displaySetting.enableNotificationOnMessageGeneration
                        ) {
                            sendGenerationDoneNotification(conversationId)
                        }
                    }
                }.collect { chunk ->
                    currentCoroutineContext().ensureActive()
                    val isFirstTokenArrival = firstTokenTime == null
                    if (isFirstTokenArrival) {
                        firstTokenTime = System.currentTimeMillis()
                    }
                    when (chunk) {
                        is GenerationChunk.Messages -> {
                            val generatedMessages = chunk.messages.drop(baseMessages.size)
                            val liveConversation = getConversationFlow(conversationId).value
                            val currentConversation = latestStreamingConversation?.let {
                                liveConversation.copy(messageNodes = it.messageNodes)
                            } ?: liveConversation

                            val updatedConversation = if (assistantRegeneration != null) {
                                mergeRegeneratedGroupMemberTurn(
                                    conversation = currentConversation,
                                    turnStartIndex = assistantRegeneration.turnStartNodeIndex,
                                    speakerId = speaker.id,
                                    versionTag = replyVersionTag,
                                    generatedMessages = generatedMessages,
                                )
                            } else {
                                mergeGroupMemberReplyNodes(
                                    conversation = currentConversation,
                                    baseNodeCount = baseNodeCount,
                                    speakerId = speaker.id,
                                    versionTag = replyVersionTag,
                                    generatedMessages = generatedMessages,
                                )
                            }.copy(updateAt = Instant.now())
                            latestStreamingConversation = updatedConversation

                            val nowMs = System.currentTimeMillis()
                            val hasPendingApproval = updatedConversation.hasPendingToolApprovals()
                            val hasNewToolCall = generatedMessages.lastOrNull()?.getToolCalls()?.isNotEmpty() == true
                            val shouldUpdateUi = isFirstTokenArrival || hasPendingApproval || hasNewToolCall ||
                                (nowMs - lastStreamingUiUpdateMs >= STREAMING_UI_UPDATE_INTERVAL_MS)

                            if (shouldUpdateUi) {
                                updateConversation(conversationId, updatedConversation)
                                lastStreamingUiUpdateMs = nowMs
                            }

                            if (
                                getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL &&
                                shouldPersistStreamingCheckpoint(
                                    conversation = updatedConversation,
                                    nowMs = nowMs,
                                    lastPersistMs = lastStreamingPersistMs,
                                )
                            ) {
                                if (persistConversationToRepository(
                                        conversation = updatedConversation,
                                        preserveConsolidation = preserveConsolidation,
                                        syncAttachments = false,
                                    )
                                ) {
                                    lastStreamingPersistMs = nowMs
                                }
                            }
                        }
                    }
                }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                if (
                    model.contextCapacityTokens != null &&
                    contextOverflowAttempts < SMART_CONTEXT_OVERFLOW_RETRIES &&
                    error.isContextWindowOverflow()
                ) {
                    contextOverflowAttempts++
                    contextBudgetScale = (contextBudgetScale * 0.65).coerceAtLeast(0.08)
                    firstTokenTime = null
                    continue
                }
                throw error
            }
            break
        }
    }

    // 创建搜索工具
    private data class ToolApprovalResolution(
        val approvalState: ToolApprovalState,
        val toolResult: UIMessagePart.ToolResult,
    )

    private suspend fun buildConversationTools(
        settings: Settings,
        assistant: me.rerere.rikkahub.data.model.Assistant,
        conversation: Conversation,
        model: Model,
    ): List<Tool> {
        if (!model.abilities.contains(ModelAbility.TOOL)) return emptyList()
        return buildList {
            val useBuiltInSearch = shouldUseBuiltInSearch(model, assistant)

            when (val searchMode = assistant.searchMode) {
                is AssistantSearchMode.Provider -> {
                    if (!useBuiltInSearch) {
                        addAll(createSearchTool(settings, searchMode.index, model = model))
                    }
                }

                is AssistantSearchMode.BuiltIn -> Unit
                is AssistantSearchMode.Off -> Unit
            }

            addAll(
                localTools.getTools(
                    supportsVision = me.rerere.ai.provider.Modality.IMAGE in model.inputModalities,
                    stopGeneration = { stopGeneration(conversation.id) },
                    options = assistant.localTools,
                    assistantId = assistant.id,
                    conversationId = conversation.id,
                )
            )

            val workspaceId = assistant.workspaceId?.toString()
            val workspace = workspaceId?.let { workspaceRepository.getById(it) }
            if (
                model.abilities.contains(ModelAbility.TOOL) &&
                workspace != null &&
                workspace.shellStatus == WorkspaceShellStatus.READY.name
            ) {
                addAll(
                    createWorkspaceTools(
                        workspaceId = workspaceId,
                        workspaceRepository = workspaceRepository,
                        model = model,
                    )
                )
            }

            if (assistant.enableGenerativeUi) {
                add(me.rerere.rikkahub.data.ai.a2ui.createGenerativeUiTool())
            }

            mcpManager.getAvailableTools(assistant).forEach { (serverId, tool) ->
                add(
                    Tool(
                        name = tool.name,
                        description = tool.description ?: "",
                        parameters = { tool.inputSchema },
                        execute = {
                            val contextAwareCharacterLimit = (
                                (model.contextCapacityTokens?.toLong() ?: 16_000L) * 2L
                                ).coerceIn(2_000L, 32_000L).toInt()
                            val argsObj = (it as? JsonObject) ?: JsonObject(emptyMap())
                            if (assistant.enableGenerativeUi) {
                                mcpManager.callToolWithUiSupport(
                                    serverId = serverId,
                                    toolName = tool.name,
                                    args = argsObj,
                                    uiResourceUriHint = tool.uiResourceUri,
                                    truncateContent = { content -> content.truncateLargeJsonText(contextAwareCharacterLimit) },
                                )
                            } else {
                                mcpManager.callTool(serverId, tool.name, argsObj)
                                    .truncateLargeJsonText(contextAwareCharacterLimit)
                            }
                        },
                    )
                )
            }

            // look_at_screen: available whenever a fresh assist screenshot was captured (i.e.
            // the assistant overlay was just summoned) and screenshot-attach is enabled. Vision
            // models get the image (injected as a follow-up USER message via
            // TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY so it isn't stuffed into a tool result);
            // non-vision models get OCR text.
            if (settings.assistantOverlayConfig.attachScreenshot && AssistScreenHolder.hasFreshScreenshot()) {
                add(createLookAtScreenTool(model))
            }
        }.withUniqueToolNames()
    }


    private suspend fun createToolApprovalResolution(
        toolCall: UIMessagePart.ToolCall,
        approved: Boolean,
        reason: String,
        answer: String?,
        tools: List<Tool>,
    ): ToolApprovalResolution {
        val parsedArguments = parseToolArguments(toolCall.arguments)
        if (!approved) {
            return ToolApprovalResolution(
                approvalState = ToolApprovalState.Denied(reason = reason),
                toolResult = UIMessagePart.ToolResult(
                    toolCallId = toolCall.toolCallId,
                    toolName = toolCall.toolName,
                    content = buildJsonObject {
                        put("denied", true)
                        if (reason.isNotBlank()) {
                            put("reason", reason)
                        }
                    },
                    arguments = parsedArguments,
                    metadata = toolCall.metadata,
                )
            )
        }

        if (toolCall.toolName == ASK_USER_TOOL_NAME) {
            val questionnaire = parseAskUserQuestionnaire(parsedArguments)
                ?: error("Invalid ask_user questionnaire")
            val payload = normalizeAskUserAnswerPayload(
                questionnaire = questionnaire,
                rawAnswer = answer,
            )
            val payloadJson = payload.toJsonElement()
            val payloadText = JsonInstantPretty.encodeToString(JsonElement.serializer(), payloadJson)
            return ToolApprovalResolution(
                approvalState = ToolApprovalState.Answered(answer = payloadText),
                toolResult = UIMessagePart.ToolResult(
                    toolCallId = toolCall.toolCallId,
                    toolName = toolCall.toolName,
                    content = payloadJson,
                    arguments = parsedArguments,
                    metadata = toolCall.metadata,
                )
            )
        }

        val tool = tools.find { it.name == toolCall.toolName }
        val result = runCatching {
            checkNotNull(tool) { "Tool ${toolCall.toolName} not found" }
            tool.execute(parsedArguments)
        }.getOrElse { throwable ->
            buildJsonObject {
                put(
                    "error",
                    "[${throwable::class.simpleName ?: "Throwable"}] ${throwable.message.orEmpty()}".trim()
                )
            }
        }

        return ToolApprovalResolution(
            approvalState = ToolApprovalState.Approved,
            toolResult = UIMessagePart.ToolResult(
                toolCallId = toolCall.toolCallId,
                toolName = toolCall.toolName,
                content = result,
                arguments = parsedArguments,
                metadata = toolCall.metadata,
            )
        )
    }

    private fun parseToolArguments(arguments: String): JsonElement {
        return parseJsonElementWithRecovery(arguments, JsonInstantPretty) ?: JsonPrimitive(arguments)
    }

    private fun createSearchTool(settings: Settings, providerIndex: Int? = null, model: Model? = null): Set<Tool> {
        // Use the provided providerIndex (from assistant's searchMode) or fall back to global selection
        val effectiveIndex = providerIndex ?: settings.searchServiceSelected
        return buildSet {
            add(
                Tool(
                    name = "search_web",
                    description = "Search the web for current information (news, weather, sports, facts, and images). Returns titles, URLs, snippets, dates, and optional inline images.",
                    parameters = {
                        val options = settings.searchServices.getOrElse(
                            index = effectiveIndex,
                            defaultValue = { SearchServiceOptions.DEFAULT })
                        val service = SearchService.getService(options)
                        val baseSchema = service.parameters
                        if (baseSchema is InputSchema.Obj) {
                            val currentProps = (baseSchema.properties as? JsonObject)?.toMutableMap() ?: mutableMapOf()
                            if (model?.inputModalities?.contains(Modality.IMAGE) == true) {
                                if (!currentProps.containsKey("include_images")) {
                                    currentProps["include_images"] = buildJsonObject {
                                        put("type", "boolean")
                                        put("description", "Whether to include relevant image results (URLs and titles) for the search query.")
                                    }
                                }
                                if (!currentProps.containsKey("topic")) {
                                    currentProps["topic"] = buildJsonObject {
                                        put("type", "string")
                                        put("description", "Optional intent hint: weather, news, sports, images, or general.")
                                    }
                                }
                            }
                            InputSchema.Obj(
                                properties = JsonObject(currentProps),
                                required = baseSchema.required,
                            )
                        } else {
                            baseSchema
                        }
                    },
                    execute = {
                        val options = settings.searchServices.getOrElse(
                            index = effectiveIndex,
                            defaultValue = { SearchServiceOptions.DEFAULT })
                        val service = SearchService.getService(options)
                        val params = it.jsonObject
                        val query = params["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val topic = params["topic"]?.jsonPrimitive?.contentOrNull
                        val includeImages = params["include_images"]?.jsonPrimitive?.booleanOrNull ?: false

                        var searchResult = service.search(
                            params = params,
                            commonOptions = settings.searchCommonOptions,
                            serviceOptions = options,
                        ).getOrThrow()

                        if (searchResult.images.isEmpty() && (topic == "images" || includeImages)) {
                            try {
                                val keylessFallback = KeylessSearchService.search(
                                    params = buildJsonObject {
                                        put("query", query)
                                        put("topic", "images")
                                    },
                                    commonOptions = settings.searchCommonOptions.copy(resultSize = 4),
                                    serviceOptions = SearchServiceOptions.KeylessOptions(),
                                ).getOrNull()
                                if (keylessFallback != null && keylessFallback.images.isNotEmpty()) {
                                    searchResult = searchResult.copy(images = keylessFallback.images)
                                }
                            } catch (e: Exception) {
                                Log.w(TAG, "Keyless image search fallback failed", e)
                            }
                        }

                        val results =
                            JsonInstantPretty.encodeToJsonElement(searchResult).jsonObject.let { json ->
                                val map = json.toMutableMap()
                                val items = map["items"]
                                if (items is JsonArray) {
                                    map["items"] = JsonArray(items.mapIndexed { index, item ->
                                        if (item is JsonObject) {
                                            JsonObject(item.toMutableMap().apply {
                                                put("id", JsonPrimitive(Uuid.random().toString().take(6)))
                                                put("index", JsonPrimitive(index + 1))
                                            })
                                        } else {
                                            item
                                        }
                                    })
                                }
                                JsonObject(map)
                            }
                        results
                    }, systemPrompt = { promptModel, messages ->
                        val hasToolCall =
                            messages.any { it.getToolCalls().any { toolCall -> toolCall.toolName == "search_web" } }
                        val prompt = StringBuilder()
                        prompt.append(
                            """
                    ## tool: search_web

                    ### usage
                    - You can use the search_web tool to search the internet for the latest news, weather, sports, or to confirm some facts.
                    - You can perform multiple search if needed
                    - Generate keywords based on the user's question. For live data, prefer a `topic` of `weather`, `news`, `sports`, or `images` when it is obvious.
                    - Today is ${AndroidPlaceholderRuntimeValues.from(context).currentDate}
                    - Trust structured weather `answer` fields over encyclopedia snippets.
                    - For news, prefer items with recent `publishedAt` dates. Do not treat Wikipedia as live news.
                    - Search results are private behind-the-scenes data for your eyes only. The user CANNOT see them and did NOT provide or upload them.
                    - When the result includes an `images` array, if the user asks for images or if an image is useful, put 1–4 relevant `markdown_image` values (e.g. `![title](url)`) each on their own line in your reply so they render inline for the user. If you do not explicitly embed `![title](url)`, the user will see nothing.
                    """.trimIndent()
                        )
                        if (hasToolCall) {
                            prompt.append(
                                """
                        ### result example
                        ```json
                        {
                            "items": [
                                {
                                    "id": "random id in 6 characters",
                                    "title": "Title",
                                    "url": "https://example.com",
                                    "text": "Some relevant snippets",
                                    "source": "Example",
                                    "publishedAt": "Sun, 20 Sep 2026 10:00:00 GMT"
                                }
                            ],
                            "images": [
                                {
                                    "title": "Photo",
                                    "url": "https://example.com/photo.jpg",
                                    "markdown_image": "![Photo](https://example.com/photo.jpg)"
                                }
                            ]
                        }
                        ```

                        ### citation
                        After using the search tool, when replying to users, you need to add a reference format to the referenced search terms in the content.
                        When citing facts or data from search results, you need to add a citation marker after the sentence: `[citation,domain](id of the search result)`.

                        For example:
                        ```
                        The capital of France is Paris. [citation,example.com](id of the search result)

                        The population of Paris is about 2.1 million. [citation,example.com](id of the search result) [citation,example2.com](id of the search result)
                        ```

                        If no search results are cited, you do not need to add a citation marker.
                        """.trimIndent()
                            )
                        }
                        prompt.toString()
                    }
                )
            )

            val options = settings.searchServices.getOrElse(
                index = effectiveIndex,
                defaultValue = { SearchServiceOptions.DEFAULT })
            val service = SearchService.getService(options)
            if (service.scrapingParameters != null) {
                add(
                    Tool(
                        name = "scrape_web",
                        description = "scrape web for content",
                        parameters = {
                            val options = settings.searchServices.getOrElse(
                                index = effectiveIndex,
                                defaultValue = { SearchServiceOptions.DEFAULT })
                            val service = SearchService.getService(options)
                            service.scrapingParameters
                        },
                        execute = {
                            val options = settings.searchServices.getOrElse(
                                index = effectiveIndex,
                                defaultValue = { SearchServiceOptions.DEFAULT })
                            val service = SearchService.getService(options)
                            val result = service.scrape(
                                params = it.jsonObject,
                                commonOptions = settings.searchCommonOptions,
                                serviceOptions = options,
                            )
                            JsonInstantPretty.encodeToJsonElement(result.getOrThrow()).jsonObject
                        },
                        systemPrompt = { model, messages ->
                            return@Tool """
                            ## tool: scrape_web

                            ### usage
                            - You can use the scrape_web tool to scrape url for detailed content.
                            - You can perform multiple scrape if needed.
                            - For common problems, try not to use this tool unless the user requests it.
                        """.trimIndent()
                        }
                    ))
            }
        }
    }

    // 检查无效消息
    private suspend fun checkInvalidMessages(conversationId: Uuid) {
        val conversation = normalizeConversation(getConversationFlow(conversationId).value)
        val messagesNodes = dropDanglingAutoToolCallNodes(conversation.messageNodes)

        updateConversation(
            conversationId,
            normalizeConversation(conversation.copy(messageNodes = messagesNodes))
        )
    }

    // 生成标题
    suspend fun generateTitle(
        conversationId: Uuid,
        conversation: Conversation,
        force: Boolean = false
    ) {
        val shouldGenerate = when {
            force -> true
            conversation.title.isBlank() -> true
            else -> false
        }
        if (!shouldGenerate) {
            LogUtil.d(TAG, "generateTitle: skipped (title='${conversation.title.take(20)}', force=$force)")
            return
        }
        LogUtil.d(TAG, "generateTitle: starting for conversation ${conversation.id}, messages=${conversation.messageNodes.size}")

        runCatching {
            val settings = settingsStore.settingsFlow.first()
            val conversationContext = settings.resolveConversationContext(conversation)
            val model =
                settings.findModelById(settings.titleModelId) ?: conversationContext.chatModel
            if (model == null) {
                Log.w(TAG, "generateTitle: No model found for titleModelId=${settings.titleModelId} and no current chat model")
                return
            }
            val provider = model.findProvider(settings.providers)
            if (provider == null) {
                Log.w(TAG, "generateTitle: No provider found for model ${model.displayName}")
                return
            }

            val providerHandler = providerManager.getProviderByType(provider)
            
            // Check if we have content to generate a title from
            val contentForTitle = conversation.currentMessages.truncate(conversation.truncateIndex)
                .joinToString("\n\n") { it.summaryAsText() }
            
            if (contentForTitle.isBlank()) {
                Log.w(TAG, "generateTitle: No content available for title generation (messages=${conversation.messageNodes.size}, truncateIndex=${conversation.truncateIndex})")
                return
            }
            
            val result = providerHandler.generateText(
                providerSetting = provider,
                messages = listOf(
                    UIMessage.user(
                        prompt = settings.titlePrompt.applyPlaceholders(
                            "locale" to context.appLocale().displayName,
                            "content" to contentForTitle)
                    ),
                ),
                params = settings.buildTitleGenerationParams(model),
            )

            val generatedTitle = result.choices.firstOrNull()?.message?.toContentText()?.trim().orEmpty()
            if (generatedTitle.isBlank()) {
                LogUtil.d(TAG, "generateTitle: dropped blank generated title for conversation $conversationId")
                return
            }

            // 生成完，conversation可能不是最新了，因此需要重新获取
            val snapshot = getConversationSnapshot(conversationId)
            if (snapshot == null) {
                Log.w(TAG, "generateTitle: conversation not found for $conversationId")
                return
            }

            if (!shouldApplyGeneratedTitle(currentTitle = snapshot.title, force = force)) {
                LogUtil.d(
                    TAG,
                    "generateTitle: dropped generated title '$generatedTitle' because title changed to '${snapshot.title}' (force=$force)"
                )
                return
            }

            saveConversation(
                conversationId = conversationId,
                conversation = snapshot.copy(title = generatedTitle),
                preserveConsolidation = true,
            )
        }.onFailure {
            Log.e(TAG, "generateTitle failed: ${it.message}", it)
        }
    }

    /**
     * Executes a fast, in-place AI turn directly for a live interactive Generative UI surface
     * (e.g., playing an opponent move in Chess/Tic-Tac-Toe, updating a live game/simulator,
     * or answering a widget action without spamming duplicate chat bubbles).
     */
    suspend fun executeGenerativeUiTurn(
        conversationId: Uuid,
        surfaceId: String,
        prompt: String,
        currentState: JsonElement? = null,
    ): Result<JsonElement> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsStore.settingsFlow.first()
            val conversation = getConversationSnapshot(conversationId)
                ?: getConversationFlow(conversationId).value
            val conversationContext = settings.resolveConversationContext(conversation)
            val assistant = conversationContext.assistant
            val model = conversationContext.chatModel
                ?: error("No chat model configured for this assistant")
            val provider = model.findProvider(settings.providers)
                ?: error("No provider configured for model ${model.displayName}")
            val providerHandler = providerManager.getProviderByType(provider)

            val personaSnippet = assistant.systemPrompt.trim().take(1200)
            val systemText = buildString {
                if (personaSnippet.isNotBlank()) {
                    appendLine(personaSnippet)
                    appendLine()
                }
                appendLine("You are responding directly inside a live interactive UI widget (surfaceId=\"$surfaceId\").")
                appendLine("Respond concisely and stay in character where appropriate.")
                append("If the prompt asks for JSON, output ONLY valid JSON with no markdown code fences or extra text.")
            }

            val recentContext = conversation.currentMessages
                .takeLast(4)
                .mapNotNull { msg ->
                    val txt = msg.toContentText().trim()
                    if (txt.isBlank()) null else "${msg.role.name.lowercase()}: ${txt.take(400)}"
                }
                .joinToString("\n")

            val userPrompt = buildString {
                if (recentContext.isNotBlank()) {
                    appendLine("Recent conversation context:")
                    appendLine(recentContext)
                    appendLine()
                }
                if (currentState != null && currentState != kotlinx.serialization.json.JsonNull) {
                    appendLine("Current UI state:")
                    appendLine(currentState.toString().take(8000))
                    appendLine()
                }
                append(prompt)
            }

            val result = providerHandler.generateText(
                providerSetting = provider,
                messages = listOf(
                    UIMessage.system(systemText),
                    UIMessage.user(userPrompt),
                ),
                params = TextGenerationParams(
                    model = model,
                    temperature = assistant.temperature ?: 0.5f,
                    maxTokens = 1024,
                    thinkingBudget = 0,
                ),
            )
            val raw = result.choices.firstOrNull()?.message?.toContentText()?.trim().orEmpty()
            val unwrapped = Regex("^```(?:json)?\\s*([\\s\\S]*?)\\s*```$", RegexOption.IGNORE_CASE)
                .find(raw)
                ?.groupValues
                ?.getOrNull(1)
                ?.trim()
                ?: raw
            runCatching { me.rerere.rikkahub.utils.JsonInstant.parseToJsonElement(unwrapped) }
                .getOrElse {
                    kotlinx.serialization.json.buildJsonObject {
                        put("text", JsonPrimitive(raw))
                        put("comment", JsonPrimitive(raw))
                    }
                }
        }
    }

    // 生成建议
    suspend fun generateSuggestion(
        conversationId: Uuid,
        conversation: Conversation,
        preserveConsolidation: Boolean = false,
    ) {
        runCatching {
            val settings = settingsStore.settingsFlow.first()
            val assistant = settings.getAssistantById(conversation.assistantId)
            if (assistant?.isGroup == true) return
            val model = settings.findModelById(settings.suggestionModelId) ?: return
            val provider = model.findProvider(settings.providers) ?: return

            updateConversation(
                conversationId,
                getConversationFlow(conversationId).value.copy(chatSuggestions = emptyList())
            )

            val providerHandler = providerManager.getProviderByType(provider)
            val promptContent = buildSuggestionPromptContent(
                messages = conversation.currentMessages,
                truncateIndex = conversation.truncateIndex,
            )
            val result = providerHandler.generateText(
                providerSetting = provider,
                messages = listOf(
                    UIMessage.user(
                        settings.suggestionPrompt.applyPlaceholders(
                            "locale" to context.appLocale().displayName,
                            "content" to promptContent,
                        ),
                    )
                ),
                params = settings.buildSuggestionGenerationParams(model),
            )
            val suggestions = parseSuggestionLines(
                result.choices.firstOrNull()?.message?.toContentText().orEmpty()
            )

            // Apply suggestions to the current live snapshot so a stale DB checkpoint cannot overwrite messages.
            getConversationSnapshot(conversationId)?.let { freshConversation ->
                saveConversation(
                    conversationId = conversationId,
                    conversation = freshConversation.copy(chatSuggestions = suggestions),
                    preserveConsolidation = preserveConsolidation,
                )
            }
        }.onFailure {
            it.printStackTrace()
        }
    }

    // Track recently restored conversations for fade-in animation
    private val _recentlyRestoredIds = kotlinx.coroutines.flow.MutableStateFlow<Set<Uuid>>(emptySet())
    val recentlyRestoredIds: kotlinx.coroutines.flow.StateFlow<Set<Uuid>> = _recentlyRestoredIds

    /**
     * Stops generation and blocks persist/re-insert for [conversationId]. Used by delayed
     * assistant wipe so a streaming checkpoint cannot resurrect chats that were just deleted.
     */
    fun tombstoneConversation(conversationId: Uuid) {
        cancelContextCompression(conversationId)
        conversationDeletionLedger.cancelJob(conversationId)?.cancel()
        conversationDeletionLedger.tombstone(conversationId)
        conversationDeletionLedger.expireUndoWindow(conversationId)
        stopGeneration(conversationId)
        cleanupConversation(conversationId)
    }

    fun deleteConversation(conversation: Conversation) {
        // Tombstone + cancel first so onCompletion persist cannot re-insert the row.
        cancelContextCompression(conversation.id)
        conversationDeletionLedger.cancelJob(conversation.id)?.cancel()
        conversationDeletionLedger.tombstone(conversation.id)
        stopGeneration(conversation.id)

        val liveSnapshot = getConversationState(conversation.id)?.value
        val expireJob = appScope.launch {
            kotlinx.coroutines.delay(DESTRUCTIVE_UNDO_WINDOW_MS)
            val expired = conversationDeletionLedger.expireUndoWindow(conversation.id)
            if (expired != null) {
                withContext(Dispatchers.IO) {
                    if (conversationRepo.getConversationById(expired.id) == null) {
                        conversationRepo.finalizeConversationDeletion(expired.id)
                    }
                }
            }
        }
        if (liveSnapshot != null && (liveSnapshot.messageNodes.isNotEmpty() || liveSnapshot.title.isNotBlank())) {
            conversationDeletionLedger.remember(conversation.id, liveSnapshot, expireJob)
        }

        appScope.launch {
            val persisted = withContext(Dispatchers.IO) {
                conversationRepo.getConversationById(conversation.id)
            }
            if (!conversationDeletionLedger.isTombstoned(conversation.id)) {
                return@launch
            }
            val snapshot = persisted ?: liveSnapshot
            if (snapshot != null && (snapshot.messageNodes.isNotEmpty() || snapshot.title.isNotBlank())) {
                conversationDeletionLedger.rememberIfTombstoned(conversation.id, snapshot, expireJob)
            }
            if (persisted != null && conversationDeletionLedger.isTombstoned(conversation.id)) {
                withContext(Dispatchers.IO) {
                    conversationRepo.deleteConversation(persisted, deleteFiles = false)
                }
            }
            cleanupConversation(conversation.id)
        }
    }

    fun undoDeleteConversation(conversationId: Uuid): Boolean {
        cancelContextCompression(conversationId)
        conversationDeletionLedger.cancelJob(conversationId)?.cancel()
        val conversation = conversationDeletionLedger.takeForUndo(conversationId) ?: return false
        appScope.launch {
            withContext(Dispatchers.IO) {
                val existing = conversationRepo.getConversationById(conversation.id)
                if (existing == null) {
                    conversationRepo.insertConversation(conversation)
                } else {
                    conversationRepo.updateConversation(conversation)
                }
            }

            // Track for fade-in animation
            _recentlyRestoredIds.value = _recentlyRestoredIds.value + conversationId

            // Remove from tracking after animation completes
            kotlinx.coroutines.delay(1000)
            _recentlyRestoredIds.value = _recentlyRestoredIds.value - conversationId
        }
        return true
    }


    // 发送生成完成通知
    private fun sendGenerationDoneNotification(conversationId: Uuid) {
        val conversation = getConversationFlow(conversationId).value
        val contentPreview = conversation.currentMessages.lastOrNull()?.toContentText()?.take(50).orEmpty()
        val notification =
            NotificationCompat.Builder(context, CHAT_COMPLETED_NOTIFICATION_CHANNEL_ID)
                .setContentTitle(context.getString(R.string.notification_chat_done_title))
                .setContentText(contentPreview)
                .setSmallIcon(R.drawable.ic_notification)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setContentIntent(getPendingIntent(context, conversationId))

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(context).notify(1, notification.build())
    }

    private fun getPendingIntent(context: Context, conversationId: Uuid): PendingIntent {
        val intent = Intent(context, RouteActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("conversationId", conversationId.toString())
        }
        return PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    // 更新对话
    private suspend fun copyAttachmentUrl(url: String): String {
        if (!url.startsWith("file:") && !url.startsWith("content:")) {
            return url
        }

        return chatAttachmentRepository.copyOrReuseUrl(url)
    }

    private fun collectRelatedMessages(
        conversation: Conversation,
        message: UIMessage,
    ): List<UIMessage> {
        val currentMessages = conversation.currentMessages
        val index = currentMessages.indexOfFirst { it.id == message.id }
        if (index == -1) return emptyList()

        val relatedMessages = linkedSetOf<UIMessage>()
        for (i in index - 1 downTo 0) {
            if (currentMessages[i].hasPart<UIMessagePart.ToolCall>() || currentMessages[i].hasPart<UIMessagePart.ToolResult>()) {
                relatedMessages += currentMessages[i]
            } else {
                break
            }
        }
        for (i in index + 1 until currentMessages.size) {
            if (currentMessages[i].hasPart<UIMessagePart.ToolCall>() || currentMessages[i].hasPart<UIMessagePart.ToolResult>()) {
                relatedMessages += currentMessages[i]
            } else {
                break
            }
        }
        return relatedMessages.toList()
    }

    private fun deleteMessageInternal(
        conversation: Conversation,
        message: UIMessage,
    ): Conversation {
        val node = conversation.getMessageNodeByMessageId(message.id) ?: return conversation
        val nodeIndex = conversation.messageNodes.indexOf(node)
        if (nodeIndex == -1) return conversation

        val deleteVersionTag = message.versionTag
        val turnStartIndex = conversation.messageNodes
            .subList(0, nodeIndex + 1)
            .indexOfLast { it.role == MessageRole.USER } + 1
        val turnEndIndex = conversation.messageNodes
            .subList(nodeIndex, conversation.messageNodes.size)
            .indexOfFirst { it.role == MessageRole.USER }
            .let { if (it == -1) conversation.messageNodes.size else nodeIndex + it }

        return if (node.messages.size == 1 && deleteVersionTag == null) {
            conversation.copy(
                messageNodes = conversation.messageNodes.filterIndexed { index, _ -> index != nodeIndex }
            )
        } else {
            val updatedNodes = conversation.messageNodes.mapIndexedNotNull { index, messageNode ->
                val canDeleteByVersionTag = deleteVersionTag != null &&
                    index in turnStartIndex until turnEndIndex &&
                    messageNode.role != MessageRole.USER

                val remainingMessages = messageNode.messages.filter { currentMessage ->
                    if (canDeleteByVersionTag && currentMessage.versionTag == deleteVersionTag) {
                        false
                    } else {
                        currentMessage.id != message.id
                    }
                }

                if (remainingMessages.isEmpty()) {
                    null
                } else {
                    messageNode.copy(
                        messages = remainingMessages,
                        selectIndex = if (messageNode.selectIndex >= remainingMessages.size) {
                            remainingMessages.lastIndex
                        } else {
                            messageNode.selectIndex
                        }
                    )
                }
            }
            conversation.copy(messageNodes = updatedNodes)
        }
    }

    private suspend fun updateConversation(conversationId: Uuid, conversation: Conversation) {
        if (conversation.id != conversationId) return
        if (conversationDeletionLedger.isTombstoned(conversationId)) return
        val normalizedConversation = normalizeConversation(
            preserveNewerContextSummary(getConversationState(conversationId)?.value, conversation)
        )
        getOrCreateConversationState(conversationId) { normalizedConversation }.value =
            normalizedConversation
    }

    private suspend fun emitGenerationDone(conversationId: Uuid) {
        enqueueAutomaticMemoryConsolidation(conversationId)
        _generationDoneFlow.emit(conversationId)
    }

    private suspend fun enqueueAutomaticMemoryConsolidation(conversationId: Uuid) {
        if (getConversationPersistenceMode(conversationId) != ChatPersistenceMode.NORMAL) return
        val conversation = getConversationState(conversationId)?.value
            ?: conversationRepo.getConversationById(conversationId)
            ?: return
        val assistant = settingsStore.settingsFlow.value.getAssistantById(conversation.assistantId)
            ?: return
        if (assistant.isGroup) return
        if (!assistant.enableMemory || !assistant.enableMemoryConsolidation) return
        MemoryConsolidationWorker.enqueueForConversation(
            context = context,
            conversation = conversation,
            consolidationDelayMinutes = assistant.consolidationDelayMinutes,
        )
    }

    // 检查文件删除
    private suspend fun checkFilesDelete(newConversation: Conversation, oldConversation: Conversation) {
        // Attachment lifecycle is synchronized through ChatAttachmentRepository.
    }

    // Context Refresh result
    data class ContextRefreshResult(
        val success: Boolean,
        val summary: String = "",
        val messagesSummarized: Int = 0,
        val tokensSaved: Int = 0,
        @param:StringRes val errorResId: Int? = null,
        val errorArgs: List<Any> = emptyList()
    )

    private fun contextRefreshError(
        @StringRes errorResId: Int,
        vararg errorArgs: Any
    ): ContextRefreshResult = ContextRefreshResult(
        success = false,
        errorResId = errorResId,
        errorArgs = errorArgs.toList(),
    )

    // Check if auto-summarization threshold is reached and trigger if needed
    private suspend fun checkAndAutoSummarize(
        conversationId: Uuid,
        conversation: Conversation,
        settings: Settings
    ) {
        try {
            val assistant = settings.resolveConversationContext(conversation).assistant
            val messages = conversation.currentMessages
            if (assistant.effectiveContextManagementMode != ContextManagementMode.AUTOMATIC) return
            if ((compressionCooldowns.value[conversationId] ?: 0L) > System.currentTimeMillis()) return
            val conversationContext = settings.resolveConversationContext(conversation)
            val model = conversationContext.chatModel
            val smartThresholdReached = if (
                model?.contextCapacityTokens != null
            ) {
                val unsummarized = activeContextMessages(conversation)
                val usable = smartInputBudget(model, assistant.maxTokens)
                    ?: model.contextCapacityTokens
                    ?: Int.MAX_VALUE
                val plan = me.rerere.ai.context.ContextPlanner.plan(
                    // Covered history is represented by the stored summary, not counted again.
                    messages = unsummarized,
                    model = model,
                    policy = assistant.contextCompressionPolicy,
                    customBudgetTokens = usable,
                    systemPromptTokens = ContextTokenEstimator.textTokens(
                        assistant.systemPrompt + "\n" + conversation.contextSummary.orEmpty(), model,
                    ),
                )
                val unsummarizedGroups = unsummarized.toTurnGroups()
                val unsummarizedTokens = ContextTokenEstimator.messagesTokens(unsummarized, model)

                me.rerere.ai.context.ContextPlanner.shouldTriggerSummarization(
                    messages = messages,
                    model = model,
                    unsummarizedTokens = unsummarizedTokens,
                    unsummarizedTurnCount = unsummarizedGroups.size,
                    plan = plan,
                )
            } else {
                false
            }
            if (smartThresholdReached) requestContextCompression(conversationId, automatic = true)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "checkAndAutoSummarize failed", e)
        }
    }

    suspend fun summarizeAndRefresh(
        conversationId: Uuid,
        automatic: Boolean = false,
    ): ContextRefreshResult = compressionJobs.run(conversationId) {
        addConversationReference(conversationId)
        setCompressionStatus(conversationId, ContextCompressionStatus(ContextManagementActivity.QUEUED))
        try {
            val result = compressionExecutionGate.withPermit {
                setCompressionStatus(conversationId, ContextCompressionStatus(ContextManagementActivity.SUMMARIZING))
                executeContextCompression(conversationId, automatic)
            }
            setCompressionStatus(conversationId, ContextCompressionStatus(
                activity = if (result.success) ContextManagementActivity.COMPLETE else ContextManagementActivity.FAILED,
                tokensSaved = result.tokensSaved,
                messagesCompressed = result.messagesSummarized,
                errorResId = result.errorResId,
                errorArgs = result.errorArgs,
                completedAt = System.currentTimeMillis(),
            ))
            if (!result.success) compressionCooldowns.update { it + (conversationId to System.currentTimeMillis() + 300_000) }
            result
        } catch (cancelled: CancellationException) {
            setCompressionStatus(conversationId, ContextCompressionStatus(ContextManagementActivity.CANCELLED))
            throw cancelled
        } finally {
            removeConversationReference(conversationId)
        }
    }

    private suspend fun executeContextCompression(
        conversationId: Uuid,
        automatic: Boolean,
    ): ContextRefreshResult = withContext(Dispatchers.IO) {
        try {
            if (conversationDeletionLedger.isTombstoned(conversationId)) {
                return@withContext contextRefreshError(R.string.context_refresh_error_conversation_not_found)
            }
            val settings = settingsStore.settingsFlow.first { !it.init }
            val conversation = normalizeConversation(
                getConversationState(conversationId)?.value ?: conversationRepo.getConversationById(conversationId)
                    ?: return@withContext contextRefreshError(R.string.context_refresh_error_conversation_not_found)
            )
            val conversationContext = settings.resolveConversationContext(conversation)
            val assistant = conversationContext.assistant
            if (automatic && assistant.effectiveContextManagementMode != ContextManagementMode.AUTOMATIC) {
                return@withContext ContextRefreshResult(success = true)
            }
            // Check for empty messages FIRST before model lookup
            val messages = conversation.currentMessages
            if (messages.isEmpty()) {
                return@withContext contextRefreshError(R.string.context_refresh_error_no_messages)
            }

            // Get the summarizer model (fall back to chat model)
            val model = settings.summarizerModelId?.let(settings::findModelById)
                ?: conversationContext.chatModel
                ?: return@withContext contextRefreshError(R.string.context_refresh_error_no_model)
            val provider = model.findProvider(settings.providers)
                ?: return@withContext contextRefreshError(R.string.context_refresh_error_no_provider)

            // Determine which messages to summarize using atomic TurnGroups
            val previousSummary = conversation.contextSummary

            val chatModel = conversationContext.chatModel ?: model
            val preview = previewContextCompression(conversation, assistant, chatModel, automatic)
                ?: return@withContext ContextRefreshResult(success = true)
            val startIndex = preview.slice.startIndex
            val lastIndexToSummarize = preview.slice.lastIndexToSummarize
            val messagesToSummarize = messages.subList(startIndex, lastIndexToSummarize + 1)
            if (messagesToSummarize.isEmpty()) {
                return@withContext contextRefreshError(R.string.context_refresh_error_no_new_messages)
            }

            val summaryRequests = me.rerere.ai.context.ConversationSummarizer.requests(
                messagesToSummarize, model, settings.summarizerThinkingBudget,
                assistant.contextCompressionStyle.summaryFraction, assistant.contextSummaryInstructions,
            )
            if (summaryRequests.isEmpty()) {
                return@withContext contextRefreshError(R.string.context_refresh_error_no_new_messages)
            }

            // Determine milestone index from previous summary to append frozen blocks
            val milestoneRegex = Regex("""###\s*\[Milestone\s*(\d+)""", RegexOption.IGNORE_CASE)
            val existingMilestones = milestoneRegex.findAll(previousSummary.orEmpty()).toList()
            val nextMilestoneNumber = (existingMilestones.lastOrNull()?.groupValues?.getOrNull(1)?.toIntOrNull() ?: existingMilestones.size) + 1

            val originalTokens = ContextTokenEstimator.messagesTokens(messagesToSummarize, chatModel)
            val providerHandler = providerManager.getProviderByType(provider)
            var completedBatches = 0
            val rawSummary = me.rerere.ai.context.ConversationSummarizer.summarize(summaryRequests) { request ->
                setCompressionStatus(conversationId, ContextCompressionStatus(
                    ContextManagementActivity.SUMMARIZING, completedBatches, summaryRequests.size,
                ))
                providerHandler.generateText(
                    providerSetting = provider,
                    messages = request.messages,
                    params = settings.buildSummarizerGenerationParams(
                        model = model, temperature = 0.2f, maxTokens = request.maxOutputTokens,
                    ),
                ).choices.firstOrNull().also { completedBatches++ }
            }

            // Local inference and network generations keep ownership of the active turn. Apply
            // the completed draft at a turn boundary, without blocking the user's input or reply.
            while (getGenerationJob(conversationId)?.isActive == true) {
                setCompressionStatus(conversationId, ContextCompressionStatus(
                    ContextManagementActivity.WAITING, summaryRequests.size, summaryRequests.size,
                ))
                getGenerationJob(conversationId)?.join()
            }
            if (conversationDeletionLedger.isTombstoned(conversationId)) {
                return@withContext contextRefreshError(R.string.context_refresh_error_conversation_not_found)
            }

            // Append-only frozen Milestone Block to preserve KV prompt cache across turns
            val milestoneHeader = "### [Milestone $nextMilestoneNumber]"
            val milestoneBlock = "$milestoneHeader <!-- lastchat:coverage=$startIndex..$lastIndexToSummarize -->\n$rawSummary"
            val finalSummary = if (previousSummary.isNullOrBlank()) {
                milestoneBlock
            } else {
                "$previousSummary\n\n$milestoneBlock"
            }

            val summaryTokens = ContextTokenEstimator.textTokens(milestoneBlock, chatModel)
            check(summaryTokens < originalTokens) {
                "Checkpoint did not reduce context size; history was retained"
            }

            // Join the per-conversation writer without cancelling its reply. Validate both
            // the source prefix and the current preferences before committing the checkpoint.
            val applied = generationTasks.mutate(conversationId, cancelGeneration = false) {
                persistenceLocks.withLock(conversationId) {
                    if (conversationDeletionLedger.isTombstoned(conversationId)) return@withLock false
                    val latestConversation = getConversationSnapshot(conversationId) ?: return@withLock false
                    check(canApplyContextCompression(conversation, latestConversation, lastIndexToSummarize)) {
                        "Conversation changed during summarization; history was retained"
                    }
                    val latestAssistant = settingsStore.settingsFlow.value
                        .resolveConversationContext(latestConversation).assistant
                    if (automatic && latestAssistant.effectiveContextManagementMode != ContextManagementMode.AUTOMATIC) {
                        return@withLock false
                    }
                    check(latestAssistant.contextCompressionPolicy == assistant.contextCompressionPolicy &&
                        latestAssistant.contextSummaryInstructions == assistant.contextSummaryInstructions) {
                        "Context preferences changed during optimization; original context was retained"
                    }
                    val now = maxOf(System.currentTimeMillis(), conversation.lastRefreshTime + 1)
                    currentCoroutineContext().ensureActive()
                    if (getConversationPersistenceMode(conversationId) == ChatPersistenceMode.NORMAL) {
                        check(conversationRepo.updateContextSummaryIfUnchanged(
                            source = conversation, summary = finalSummary,
                            upToIndex = lastIndexToSummarize, refreshedAt = now,
                        )) { "Conversation changed during optimization; original context was retained" }
                    }
                    getConversationState(conversationId)?.update { current ->
                        if (canApplyContextCompression(conversation, current, lastIndexToSummarize)) {
                            current.copy(
                                contextSummary = finalSummary,
                                contextSummaryUpToIndex = lastIndexToSummarize,
                                lastRefreshTime = now,
                            )
                        } else current
                    }
                    true
                }
            }
            if (!applied) return@withContext ContextRefreshResult(success = true)

            Log.i(TAG, "summarizeAndRefresh: Summarized ${messagesToSummarize.size} new messages into Milestone $nextMilestoneNumber, saved ~${originalTokens - summaryTokens} tokens")

            ContextRefreshResult(
                success = true,
                summary = finalSummary,
                messagesSummarized = messagesToSummarize.size,
                tokensSaved = (originalTokens - summaryTokens).coerceAtLeast(0)
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "summarizeAndRefresh failed", e)
            val errorMessage = e.message?.takeIf { it.isNotBlank() }
            if (errorMessage != null) {
                contextRefreshError(R.string.context_refresh_error_unexpected, errorMessage)
            } else {
                contextRefreshError(R.string.context_refresh_error_unknown)
            }
        }
    }


    suspend fun replaceConversationHistory(conversationId: Uuid, conversation: Conversation) {
        generationTasks.mutate(conversationId) {
            saveConversation(conversationId, conversation.copy(updateAt = Instant.now()))
        }
    }

    // 保存对话
    suspend fun saveConversation(
        conversationId: Uuid,
        conversation: Conversation,
        preserveConsolidation: Boolean = false,
    ) {
        if (conversationDeletionLedger.isTombstoned(conversationId)) return
        val normalizedConversation = mergeLiveMessagesIfIncomingIsStale(
            liveConversation = getConversationState(conversationId)?.value,
            incomingConversation = normalizeConversation(conversation),
        )
        val synchronizedConversation = withContext(Dispatchers.IO) {
            chatAttachmentRepository.syncConversationAttachments(normalizedConversation)
        }

        val updatedConversation = mergeLiveMessagesIfIncomingIsStale(
            liveConversation = getConversationState(conversationId)?.value,
            incomingConversation = synchronizedConversation,
        )

        // Temporary chats need the same post-I/O snapshot guard as persisted chats.
        if (getConversationPersistenceMode(conversationId) != ChatPersistenceMode.NORMAL) {
            updateConversation(conversationId, updatedConversation)
            return
        }

        // Always update in-memory state (even for empty conversations)
        // This ensures mode toggles work on new chats before first message
        updateConversation(conversationId, updatedConversation)

        persistConversationToRepository(
            conversation = updatedConversation,
            preserveConsolidation = preserveConsolidation,
        )
    }

    // 翻译消息
    fun translateMessage(
        conversationId: Uuid,
        message: UIMessage,
        targetLanguage: Locale
    ) {
        appScope.launch(Dispatchers.IO) {
            try {
                val settings = settingsStore.settingsFlow.first()
                val conversation = getConversationFlow(conversationId).value
                val assistant = settings.getAssistantById(conversation.assistantId)
                val chatModelId = assistant?.chatModelId ?: settings.chatModelId

                val messageText = message.parts.filterIsInstance<UIMessagePart.Text>()
                    .joinToString("\n\n") { it.text }
                    .trim()

                if (messageText.isBlank()) return@launch

                // Set loading state for translation
                val loadingText = context.getString(R.string.translating)
                updateTranslationField(conversationId, message.id, loadingText)

                generationHandler.translateText(
                    settings = settings,
                    sourceText = messageText,
                    targetLanguage = targetLanguage,
                    modelIdOverride = chatModelId,
                ) { translatedText ->
                    // Update translation field in real-time
                    appScope.launch {
                        updateTranslationField(conversationId, message.id, translatedText)
                    }
                }.collect { /* Final translation already handled in onStreamUpdate */ }

                // Save the conversation after translation is complete
                saveConversation(conversationId, getConversationFlow(conversationId).value)
            } catch (e: Exception) {
                // Clear translation field on error
                clearTranslationField(conversationId, message.id)
                _errorFlow.emit(e)
            }
        }
    }

    private suspend fun updateTranslationField(
        conversationId: Uuid,
        messageId: Uuid,
        translationText: String
    ) {
        val currentConversation = getConversationFlow(conversationId).value
        val updatedNodes = currentConversation.messageNodes.map { node ->
            if (node.messages.any { it.id == messageId }) {
                val updatedMessages = node.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(translation = translationText)
                    } else {
                        msg
                    }
                }
                node.copy(messages = updatedMessages)
            } else {
                node
            }
        }

        updateConversation(conversationId, currentConversation.copy(messageNodes = updatedNodes))
    }

    suspend fun clearTranslationField(conversationId: Uuid, messageId: Uuid) {
        val currentConversation = getConversationFlow(conversationId).value
        val updatedNodes = currentConversation.messageNodes.map { node ->
            if (node.messages.any { it.id == messageId }) {
                val updatedMessages = node.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(translation = null)
                    } else {
                        msg
                    }
                }
                node.copy(messages = updatedMessages)
            } else {
                node
            }
        }

        updateConversation(conversationId, currentConversation.copy(messageNodes = updatedNodes))
    }

    // 清理对话相关资源
    private fun removeContextUsage(conversationId: Uuid) {
        val current = _contextUsage.value
        if (current.containsKey(conversationId)) {
            _contextUsage.value = current - conversationId
        }
    }

    fun cleanupConversation(conversationId: Uuid) {
        generationTasks.cancel(conversationId)
        removeConversationState(conversationId)
        removeContextUsage(conversationId)
        setConversationPersistenceMode(conversationId, ChatPersistenceMode.NORMAL)

        Log.i(
            TAG,
            "cleanupConversation: removed $conversationId (current references: ${conversationReferenceCount()}, generation jobs: ${generationJobs.value.size})"
        )
    }
}

internal fun createLookAtScreenTool(model: Model): Tool = Tool(
    name = "look_at_screen",
    description = "Inspect the screenshot of the user's active screen captured when the assistant was summoned. " +
        "Call this tool proactively whenever the user's query lacks sufficient context, contains ambiguous references " +
        "(such as 'this', 'that', 'here', 'it', 'what happened', 'why is this failing'), asks about an error, message, " +
        "image, app, UI, or webpage, or whenever seeing what is currently on screen would help answer accurately. " +
        "Do NOT ask the user to explain what they are looking at or wait for them to explicitly ask to look at the screen—call this tool first.",
    parameters = { InputSchema.Obj(properties = buildJsonObject { }) },
    approvalMode = ToolApprovalMode.Auto,
    systemPrompt = { _, messages ->
        val hasScreenInContext = messages.any { msg ->
            msg.getToolCalls().any { it.toolName == "look_at_screen" }
        }
        buildString {
            appendLine("## Tool: look_at_screen")
            appendLine("A screenshot of the user's screen was captured when the assistant was summoned and is available via `look_at_screen`.")
            appendLine()
            appendLine("### Proactive Screen Inspection Guidelines:")
            appendLine("- You are a digital assistant invoked directly over the user's active screen. Users frequently speak with assumed visual context, expecting you to see what is on their screen without having to explicitly say 'look at my screen' or 'check this screenshot'.")
            appendLine("- **Ambiguous or Missing Context**: If the user's message is vague, underspecified, or lacks full context (e.g., 'What does this mean?', 'How do I fix this?', 'Can you explain this?', 'Is this safe?', 'What should I do?'), DO NOT ask the user for clarification or guess blindly. Proactively call `look_at_screen` first to inspect their screen and discover the context.")
            appendLine("- **Deictic and Contextual References**: Immediately call `look_at_screen` when the user refers to pronouns or on-screen elements like 'this', 'that', 'here', 'the error', 'this message', 'this post', 'the article', 'this code', 'the price', or the current app/page.")
            appendLine("- **Character Persona Integration**: Regardless of your persona or character role, always perform this tool call first in the background to gather necessary context. Once you have the visual context, seamlessly incorporate it and respond in your established character tone and personality. Do NOT break character to say you cannot see the screen or ask the user to describe what is visible when this tool is available.")
            if (hasScreenInContext) {
                appendLine("- **Current Status**: A screenshot has already been inspected in earlier turns of this conversation. Only call `look_at_screen` again if you need to re-verify the summon-time screen.")
            } else {
                appendLine("- **Current Status**: The summon-time screenshot has not been inspected yet in this conversation. When in doubt, call `look_at_screen`.")
            }
        }
    },
    execute = {
        AssistScreenHolder.notifyScreenRead()
        val dataUrl = AssistScreenHolder.dataUrlOrNull()
        if (dataUrl.isNullOrBlank()) {
            buildJsonObject {
                put("note", JsonPrimitive("No screenshot is available."))
            }
        } else if (model.inputModalities.contains(Modality.IMAGE)) {
            // Vision model: hand the image over as a follow-up USER message (providers can't
            // carry images inside a tool result — doing so 400s).
            buildJsonObject {
                put("note", JsonPrimitive("Screenshot of the user's screen is attached below."))
                put(
                    TOOL_RESULT_INJECT_USER_IMAGE_PARTS_KEY,
                    JsonArray(listOf(JsonPrimitive(dataUrl))),
                )
            }
        } else {
            // Non-vision model: OCR fallback.
            val ocrText = runCatching {
                OcrTransformer.performOcr(UIMessagePart.Image(url = dataUrl))
            }.getOrNull()
            buildJsonObject {
                put("type", JsonPrimitive("ocr_text"))
                if (ocrText.isNullOrBlank()) {
                    put("text", JsonPrimitive(""))
                    put("note", JsonPrimitive("OCR could not extract text from the screenshot."))
                } else {
                    put("text", JsonPrimitive(ocrText))
                }
            }
        }
    },
)

internal fun List<Tool>.withUniqueToolNames(): List<Tool> {
    val occurrences = mutableMapOf<String, Int>()
    return map { tool ->
        val occurrence = (occurrences[tool.name] ?: 0) + 1
        occurrences[tool.name] = occurrence
        if (occurrence == 1) {
            tool
        } else {
            val suffix = "__${occurrence}"
            tool.copy(name = tool.name.take((64 - suffix.length).coerceAtLeast(1)) + suffix)
        }
    }

}

private fun kotlinx.serialization.json.JsonElement.truncateLargeJsonText(
    maxLength: Int = 32_000,
): kotlinx.serialization.json.JsonElement {
    var remaining = maxLength.coerceAtLeast(256)
    var omittedCharacters = 0
    fun recordOmitted(amount: Long) {
        omittedCharacters = (omittedCharacters.toLong() + amount.coerceAtLeast(0L))
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
    }

    fun compact(element: kotlinx.serialization.json.JsonElement): kotlinx.serialization.json.JsonElement = when (element) {
        is kotlinx.serialization.json.JsonPrimitive -> {
            val content = element.content
            if (remaining <= 0) {
                recordOmitted(content.length.toLong())
                kotlinx.serialization.json.JsonPrimitive("[Additional MCP result content omitted]")
            } else if (!element.isString || content.length <= remaining) {
                remaining = (remaining - content.length).coerceAtLeast(0)
                element
            } else {
                val kept = remaining
                remaining = 0
                recordOmitted((content.length - kept).toLong())
                kotlinx.serialization.json.JsonPrimitive(
                    content.take(kept) + "... [MCP result compacted]"
                )
            }
        }
        is kotlinx.serialization.json.JsonObject -> {
            val values = linkedMapOf<String, kotlinx.serialization.json.JsonElement>()
            for ((key, value) in element) {
                if (remaining <= 0) {
                    recordOmitted(value.toString().length.toLong())
                    values["__lastchat_context_note"] = kotlinx.serialization.json.JsonPrimitive(
                        "Additional MCP result fields omitted"
                    )
                    break
                }
                remaining = (remaining - key.length).coerceAtLeast(0)
                values[key] = compact(value)
            }
            kotlinx.serialization.json.JsonObject(values)
        }
        is kotlinx.serialization.json.JsonArray -> {
            val values = mutableListOf<kotlinx.serialization.json.JsonElement>()
            for ((index, value) in element.withIndex()) {
                if (remaining <= 0) {
                    recordOmitted(element.drop(index).sumOf { it.toString().length.toLong() })
                    values += kotlinx.serialization.json.JsonPrimitive(
                        "[${element.size - index} additional MCP result items omitted]"
                    )
                    break
                }
                values += compact(value)
            }
            kotlinx.serialization.json.JsonArray(values)
        }
    }

    val compacted = compact(this)
    return if (omittedCharacters > 0 && compacted is kotlinx.serialization.json.JsonObject) {
        kotlinx.serialization.json.JsonObject(
            compacted + ("__lastchat_context_note" to kotlinx.serialization.json.JsonPrimitive(
                "$omittedCharacters characters omitted from this MCP result to protect context"
            ))
        )
    } else {
        compacted
    }
}

private fun getWorkspaceCwd(assistantName: String, chatTitle: String, chatId: String): String {
    val sanitizedTitle = chatTitle.replace(Regex("[^a-zA-Z0-9_\\\\-\\u4e00-\\u9fa5]"), "_").take(30)
    return "/workspace/chats/${sanitizedTitle}_${chatId.take(8)}"
}
