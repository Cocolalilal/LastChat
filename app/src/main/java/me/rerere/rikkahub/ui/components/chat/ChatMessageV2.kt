package me.rerere.rikkahub.ui.components.chat

import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import me.rerere.rikkahub.ui.components.avatar.animated.avatarTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.core.net.toUri
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.TokenUsage
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.ToolApprovalState
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.groupSenderId
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.datastore.resolveGroupMembers
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantAffectScope
import me.rerere.rikkahub.data.model.ChatAttachmentState
import me.rerere.ai.ui.MessageNode
import me.rerere.rikkahub.data.model.chatAttachmentDisplayName
import me.rerere.rikkahub.data.model.chatAttachmentMimeHint
import me.rerere.rikkahub.data.model.chatAttachmentState
import me.rerere.rikkahub.data.model.replaceRegexes
import me.rerere.ai.ui.versionSelectionIndices
import me.rerere.rikkahub.data.ai.tools.parseJsonElementWithRecovery
import me.rerere.rikkahub.ui.components.message.ChatMessageActionButtons
import me.rerere.rikkahub.ui.components.message.ChatMessageActionsSheet
import me.rerere.rikkahub.ui.components.message.ChatMessageCopySheet
import me.rerere.rikkahub.ui.components.richtext.buildMarkdownPreviewHtml
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.richtext.markdownBubbleRunCount
import me.rerere.rikkahub.ui.components.richtext.ZoomableAsyncImage
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.components.ui.distinctFaviconUrls
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.utils.base64Encode
import me.rerere.rikkahub.utils.copyMessageToClipboard
import me.rerere.rikkahub.utils.formatNumber
import me.rerere.rikkahub.utils.getFileMimeType
import me.rerere.rikkahub.utils.getFileNameFromUri
import me.rerere.rikkahub.utils.jsonPrimitiveOrNull
import me.rerere.rikkahub.ui.components.ui.FileActionBottomSheet
import me.rerere.rikkahub.utils.ResolvedLocalFile
import me.rerere.rikkahub.utils.openAttachmentUri
import me.rerere.rikkahub.utils.resolveLocalFileTarget
import me.rerere.rikkahub.data.datastore.getEffectiveDisplaySetting
import me.rerere.rikkahub.data.datastore.getEffectiveTTSProvider
import me.rerere.ai.core.MessageRole as AIMessageRole

/**
 * Represents a group of consecutive messages from the same role.
 * For assistant messages, this groups all consecutive assistant nodes together.
 */
@Immutable
data class MessageTurnGroup(
    val nodes: List<MessageNode>,
    val role: MessageRole
) {
    val firstNode get() = nodes.first()
    val lastNode get() = nodes.last()
    
    /** Node with the most distinct message versions - used for version switching controls */
    val nodeWithMostVersions by lazy { nodes.maxByOrNull { it.versionSelectionIndices().size } ?: lastNode }
    
    /** The active versionTag from the first node's current message */
    val activeVersionTag: String? by lazy { firstNode.currentMessage.versionTag }
    
    /** 
     * Nodes filtered to only include those with a message matching the active versionTag.
     * For backwards compatibility, if no versionTag exists on the active version, 
     * we show nodes that have at least one null-tagged message (pre-versioning nodes).
     * 
     * IMPORTANT: This returns nodes with their selectIndex adjusted to point to the 
     * message matching the active versionTag, not the original currentMessage.
     */
    val filteredNodes: List<MessageNode> by lazy {
        val tag = activeVersionTag
        val selectedNodes = nodes.mapNotNull { node ->
            val currentIndexMatchesTag = node.messages
                .getOrNull(node.selectIndex)
                ?.versionTag == tag
            val matchingIndex = if (currentIndexMatchesTag) {
                // Keep the node's active selection when it already matches this turn's tag.
                node.selectIndex
            } else {
                // Fall back to the newest matching message (important for same-tag edits).
                node.messages.indexOfLast { it.versionTag == tag }
            }

            if (matchingIndex != -1) {
                node.copy(selectIndex = matchingIndex)
            } else {
                null
            }
        }
        val activeToolCallIds = selectedNodes
            .flatMap { node -> node.currentMessage.getToolCalls() }
            .map { it.toolCallId }
            .toSet()
        if (activeToolCallIds.isEmpty()) {
            selectedNodes
        } else {
            val selectedNodeIds = selectedNodes.map { it.id }.toSet()
            val matchingToolResultNodes = nodes.mapNotNull { node ->
                if (node.id in selectedNodeIds || node.role != MessageRole.TOOL) {
                    null
                } else {
                    val matchingIndex = node.messages.indexOfLast { message ->
                        message.getToolResults().any { result -> result.toolCallId in activeToolCallIds }
                    }
                    if (matchingIndex >= 0) {
                        node.copy(selectIndex = matchingIndex)
                    } else {
                        null
                    }
                }
            }

            (selectedNodes + matchingToolResultNodes).sortedBy { node ->
                nodes.indexOfFirst { it.id == node.id }.takeIf { it >= 0 } ?: Int.MAX_VALUE
            }
        }
    }
    
    /** All message parts from filtered nodes in the group */
    val allParts: List<UIMessagePart> by lazy { filteredNodes.flatMap { it.currentMessage.parts } }

    /** All annotations from filtered nodes in the group */
    val allAnnotations: List<UIMessageAnnotation> by lazy { filteredNodes.flatMap { it.currentMessage.annotations } }
    
    /** Combined token usage for filtered messages in the group */
    val combinedUsage: TokenUsage? by lazy {
        val usages = filteredNodes.mapNotNull { it.currentMessage.usage }
        if (usages.isEmpty()) {
            null
        } else {
            TokenUsage(
                promptTokens = usages.sumOf { it.promptTokens },
                completionTokens = usages.sumOf { it.completionTokens },
                totalTokens = usages.sumOf { it.totalTokens },
                cachedTokens = usages.sumOf { it.cachedTokens }
            )
        }
    }
    
    /** Combined generation duration for filtered assistant messages in the group */
    val combinedGenerationDurationMs: Long? by lazy {
        val durations = filteredNodes.mapNotNull { it.currentMessage.generationDurationMs }
        if (durations.isNotEmpty()) durations.sum() else null
    }

    /**
     * The visible node in this turn that message actions (TTS, copy, edit, delete, fork, metadata)
     * should target. Always resolves from [filteredNodes] so an unselected regeneration's trailing
     * node is never used.
     */
    val actionTargetNode: MessageNode by lazy {
        filteredNodes
            .asReversed()
            .firstOrNull { node ->
                node.currentMessage.role == role && node.currentMessage.toContentText().isNotBlank()
            }
            ?: filteredNodes
                .asReversed()
                .firstOrNull { node ->
                    node.currentMessage.parts.any { part ->
                        part is UIMessagePart.Text || part is UIMessagePart.Reasoning || part is UIMessagePart.Thinking
                    }
                }
            ?: filteredNodes.lastOrNull()
            ?: lastNode
    }

    /** Full visible assistant text of the currently selected turn version for TTS playback. */
    internal fun visibleAssistantSpeechText(): String {
        return filteredNodes.asSequence()
            .map { it.currentMessage }
            .filter { it.role == MessageRole.ASSISTANT }
            .map { it.toContentText() }
            .filter { it.isNotBlank() }
            .joinToString(separator = "\n\n")
    }
}

/**
 * Group consecutive messages by role into MessageTurnGroups.
 * TOOL messages are treated as part of the ASSISTANT turn (they're tool results).
 */
fun List<MessageNode>.groupIntoTurns(
    previousGroups: List<MessageTurnGroup>? = null
): List<MessageTurnGroup> {
    if (isEmpty()) return emptyList()
    
    val groups = mutableListOf<MessageTurnGroup>()
    var currentGroup = mutableListOf<MessageNode>()
    var currentGroupRole: MessageRole? = null  // The "logical" role for grouping
    var currentGroupSenderId: kotlin.uuid.Uuid? = null
    
    // Helper to determine the logical role for grouping:
    // TOOL messages belong to ASSISTANT turn, others are their own role
    fun getGroupingRole(role: MessageRole): MessageRole = when (role) {
        MessageRole.TOOL -> MessageRole.ASSISTANT
        else -> role
    }

    fun finishCurrentGroup() {
        if (currentGroup.isNotEmpty() && currentGroupRole != null) {
            val role = currentGroupRole!!
            val groupIdx = groups.size
            val prev = previousGroups?.getOrNull(groupIdx)
            if (prev != null &&
                prev.role == role &&
                prev.nodes.size == currentGroup.size &&
                prev.nodes.indices.all { i -> prev.nodes[i] === currentGroup[i] }
            ) {
                groups.add(prev)
            } else {
                groups.add(MessageTurnGroup(currentGroup.toList(), role))
            }
            currentGroup = mutableListOf()
            currentGroupSenderId = null
        }
    }
    
    forEach { node ->
        val nodeRole = node.currentMessage.role
        val logicalRole = getGroupingRole(nodeRole)
        val nodeSenderId = if (nodeRole == MessageRole.ASSISTANT) {
            node.currentMessage.groupSenderId()
        } else {
            null
        }
        val senderChanged = nodeRole == MessageRole.ASSISTANT &&
            currentGroupRole == MessageRole.ASSISTANT &&
            nodeSenderId != null &&
            currentGroupSenderId != null &&
            nodeSenderId != currentGroupSenderId
        
        // Start a new group if logical role changes, forced break, or group sender changes
        if (currentGroup.isNotEmpty() && (logicalRole != currentGroupRole || node.forceTurnBreakBefore || senderChanged)) {
            finishCurrentGroup()
        }
        currentGroup.add(node)
        currentGroupRole = logicalRole
        if (nodeRole == MessageRole.ASSISTANT && nodeSenderId != null) {
            currentGroupSenderId = nodeSenderId
        }
    }
    
    finishCurrentGroup()
    
    return groups
}

private const val SIGNATURE_OFFSET = -3750763034362895579L
private const val SIGNATURE_PRIME = 1099511628211L

private fun Long.mix(value: Int): Long {
    return (this xor value.toLong()) * SIGNATURE_PRIME
}

private fun Long.mix(value: Long): Long {
    return (this xor value) * SIGNATURE_PRIME
}

private fun sampledStringHash(value: String?): Int {
    if (value.isNullOrEmpty()) return 0
    if (value.length <= 256) return value.hashCode()

    var hash = value.length
    hash = 31 * hash + value.substring(0, 64).hashCode()
    val middleStart = (value.length / 2 - 32).coerceIn(0, value.length - 64)
    hash = 31 * hash + value.substring(middleStart, middleStart + 64).hashCode()
    hash = 31 * hash + value.substring(value.length - 64, value.length).hashCode()
    return hash
}

private fun JsonElement.lightSignature(depth: Int = 0): Int {
    return when (this) {
        is JsonObject -> {
            var hash = size
            entries.forEach { (key, value) ->
                hash = 31 * hash + sampledStringHash(key)
                hash = 31 * hash + if (depth < 1) value.lightSignature(depth + 1) else value::class.hashCode()
            }
            hash
        }

        is JsonArray -> {
            var hash = size
            firstOrNull()?.let { hash = 31 * hash + it.lightSignature(depth + 1) }
            lastOrNull()?.let { hash = 31 * hash + it.lightSignature(depth + 1) }
            hash
        }

        else -> sampledStringHash(jsonPrimitiveOrNull?.contentOrNull)
    }
}

internal fun MessageTurnGroup.activityStateSignature(
    loading: Boolean,
    includeReasoningText: Boolean = false,
    showSearchSiteIcons: Boolean = true,
): Long {
    var hash = SIGNATURE_OFFSET
        .mix(role.hashCode())
        .mix(activeVersionTag.hashCode())
        .mix(if (loading) 1 else 0)
        .mix(if (showSearchSiteIcons) 1 else 0)

    filteredNodes.forEach { node ->
        val message = node.currentMessage
        hash = hash
            .mix(node.id.hashCode())
            .mix(node.selectIndex)
            .mix(message.id.hashCode())
            .mix(message.parts.size)
            .mix(message.annotations.size)

        message.annotations.forEach { annotation ->
            hash = when (annotation) {
                is UIMessageAnnotation.OcrActivity -> hash
                    .mix(annotation.source.hashCode())
                    .mix(sampledStringHash(annotation.fileName))
                    .mix(annotation.pageNumbers.size)

                is UIMessageAnnotation.UrlCitation -> hash
                    .mix(annotation::class.hashCode())
                    .let { if (showSearchSiteIcons) it.mix(sampledStringHash(annotation.url)) else it }

                else -> hash.mix(annotation::class.hashCode())
            }
        }

        message.parts.forEach { part ->
            hash = when (part) {
                is UIMessagePart.Text -> hash
                    .mix(1)
                    .mix(if (part.text.isBlank()) 1 else 0)

                is UIMessagePart.Reasoning -> {
                    hash = hash
                        .mix(2)
                        .mix(part.createdAt.toEpochMilliseconds())
                        .mix(part.finishedAt?.toEpochMilliseconds() ?: -1L)
                        .mix(sampledStringHash(part.title))
                    if (includeReasoningText) {
                        hash = hash
                            .mix(part.reasoning.length)
                            .mix(sampledStringHash(part.reasoning))
                    } else {
                        hash = hash.mix(if (part.reasoning.isBlank()) 1 else 0)
                    }
                    hash
                }

                is UIMessagePart.ToolCall -> hash
                    .mix(3)
                    .mix(sampledStringHash(part.toolCallId))
                    .mix(sampledStringHash(part.toolName))
                    .mix(part.arguments.length)
                    .mix(sampledStringHash(part.arguments))
                    .mix(part.approvalState.hashCode())

                is UIMessagePart.ToolResult -> {
                    var resultHash = hash
                        .mix(4)
                        .mix(sampledStringHash(part.toolCallId))
                        .mix(sampledStringHash(part.toolName))
                    if (showSearchSiteIcons && isWebSearchToolName(part.toolName)) {
                        val urls = extractSearchUrlsFromJson(
                            toolName = part.toolName,
                            argumentsJson = part.arguments,
                            resultJson = part.content,
                        )
                        resultHash = resultHash.mix(urls.size)
                        urls.forEach { url ->
                            resultHash = resultHash.mix(sampledStringHash(url))
                        }
                    }
                    resultHash
                }

                else -> hash.mix(part::class.hashCode())
            }
        }
    }

    return hash
}

internal fun MessageTurnGroup.timelineEntriesSignature(loading: Boolean): Long {
    var hash = activityStateSignature(loading, includeReasoningText = true)

    filteredNodes.forEach { node ->
        node.currentMessage.parts.forEach { part ->
            if (part is UIMessagePart.ToolResult) {
                hash = hash
                    .mix(part.arguments.lightSignature())
                    .mix(part.content.lightSignature())
            }
        }
    }

    return hash
}

private fun MessageTurnGroup.attachmentsSignature(): Long {
    var hash = SIGNATURE_OFFSET
        .mix(activeVersionTag.hashCode())
        .mix(filteredNodes.size)

    filteredNodes.forEach { node ->
        hash = hash
            .mix(node.id.hashCode())
            .mix(node.selectIndex)
            .mix(node.currentMessage.id.hashCode())

        node.currentMessage.parts.forEach { part ->
            hash = when (part) {
                is UIMessagePart.Image -> hash
                    .mix(1)
                    .mix(sampledStringHash(part.url))
                    .mix(part.chatAttachmentState().hashCode())
                    .mix(sampledStringHash(part.chatAttachmentDisplayName()))
                    .mix(sampledStringHash(part.chatAttachmentMimeHint()))

                is UIMessagePart.Document -> hash
                    .mix(2)
                    .mix(sampledStringHash(part.url))
                    .mix(sampledStringHash(part.fileName))
                    .mix(sampledStringHash(part.mime))
                    .mix(part.chatAttachmentState().hashCode())
                    .mix(sampledStringHash(part.chatAttachmentDisplayName()))
                    .mix(sampledStringHash(part.chatAttachmentMimeHint()))

                is UIMessagePart.Video -> hash
                    .mix(3)
                    .mix(sampledStringHash(part.url))
                    .mix(part.chatAttachmentState().hashCode())
                    .mix(sampledStringHash(part.chatAttachmentDisplayName()))
                    .mix(sampledStringHash(part.chatAttachmentMimeHint()))

                is UIMessagePart.Audio -> hash
                    .mix(4)
                    .mix(sampledStringHash(part.url))
                    .mix(part.chatAttachmentState().hashCode())
                    .mix(sampledStringHash(part.chatAttachmentDisplayName()))
                    .mix(sampledStringHash(part.chatAttachmentMimeHint()))

                else -> hash
            }
        }
    }

    return hash
}

private sealed interface RenderableAttachment {
    data class Image(
        val url: String,
        val archived: Boolean,
        val label: String,
    ) : RenderableAttachment

    data class File(
        val url: String,
        val fileName: String,
        val mimeType: String?,
        val archived: Boolean,
    ) : RenderableAttachment

    data class Placeholder(
        val fileName: String,
        val mimeType: String?,
    ) : RenderableAttachment
}

private fun collectRenderableAttachments(
    context: Context,
    parts: List<UIMessagePart>,
    fallbackVideoLabel: String,
    fallbackAudioLabel: String,
): List<RenderableAttachment> {
    return buildList {
        parts.forEach { part ->
            val attachmentState = part.chatAttachmentState()
            when (part) {
                is UIMessagePart.Image -> {
                    if (part.url.isNotBlank()) {
                        add(
                            RenderableAttachment.Image(
                                url = part.url,
                                archived = attachmentState != ChatAttachmentState.ACTIVE,
                                label = part.chatAttachmentDisplayName().orEmpty().ifBlank {
                                    resolveAttachmentDisplayName(
                                        context = context,
                                        url = part.url,
                                        fallbackLabel = context.getString(R.string.attachment_image_fallback),
                                    )
                                },
                            )
                        )
                    } else if (attachmentState != ChatAttachmentState.ACTIVE) {
                        add(
                            RenderableAttachment.Placeholder(
                                fileName = buildString {
                                    append(part.chatAttachmentDisplayName().orEmpty().ifBlank { "Image" })
                                    append(if (attachmentState == ChatAttachmentState.ARCHIVED) " (archived)" else " (deleted)")
                                },
                                mimeType = part.chatAttachmentMimeHint() ?: "image/*",
                            )
                        )
                    }
                }

                is UIMessagePart.Document -> {
                    if (part.url.isNotBlank() || attachmentState != ChatAttachmentState.ACTIVE) {
                        add(
                            RenderableAttachment.File(
                                url = part.url,
                                fileName = part.chatAttachmentDisplayName().orEmpty().ifBlank {
                                    part.fileName.ifBlank {
                                        resolveAttachmentDisplayName(
                                            context = context,
                                            url = part.url,
                                            fallbackLabel = context.getString(R.string.attachment_file_fallback),
                                        )
                                    }
                                },
                                mimeType = part.chatAttachmentMimeHint() ?: part.mime,
                                archived = attachmentState != ChatAttachmentState.ACTIVE,
                            )
                        )
                    }
                }

                is UIMessagePart.Video -> {
                    if (part.url.isNotBlank() || attachmentState != ChatAttachmentState.ACTIVE) {
                        add(
                            RenderableAttachment.File(
                                url = part.url,
                                fileName = part.chatAttachmentDisplayName().orEmpty().ifBlank {
                                    resolveAttachmentDisplayName(
                                        context = context,
                                        url = part.url,
                                        fallbackLabel = fallbackVideoLabel,
                                    )
                                },
                                mimeType = part.chatAttachmentMimeHint()
                                    ?: context.getFileMimeType(part.url.toUri())
                                    ?: "video/*",
                                archived = attachmentState != ChatAttachmentState.ACTIVE,
                            )
                        )
                    }
                }

                is UIMessagePart.Audio -> {
                    if (part.url.isNotBlank() || attachmentState != ChatAttachmentState.ACTIVE) {
                        add(
                            RenderableAttachment.File(
                                url = part.url,
                                fileName = part.chatAttachmentDisplayName().orEmpty().ifBlank {
                                    resolveAttachmentDisplayName(
                                        context = context,
                                        url = part.url,
                                        fallbackLabel = fallbackAudioLabel,
                                    )
                                },
                                mimeType = part.chatAttachmentMimeHint()
                                    ?: context.getFileMimeType(part.url.toUri())
                                    ?: "audio/*",
                                archived = attachmentState != ChatAttachmentState.ACTIVE,
                            )
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

private fun resolveAttachmentDisplayName(
    context: Context,
    url: String,
    fallbackLabel: String,
): String {
    val uri = runCatching { url.toUri() }.getOrNull() ?: return fallbackLabel
    val candidate = context.getFileNameFromUri(uri)
        ?.takeIf { it.isNotBlank() }
        ?.takeUnless(::looksLikeGeneratedUploadName)
    return candidate ?: fallbackLabel
}

private fun looksLikeGeneratedUploadName(fileName: String): Boolean {
    val baseName = fileName.substringBeforeLast('.', fileName)
    return Regex(
        pattern = "^[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}$"
    ).matches(baseName)
}

@Composable
private fun AttachmentRow(
    attachments: List<RenderableAttachment>,
    alignEnd: Boolean,
    modifier: Modifier = Modifier,
) {
    if (attachments.isEmpty()) return

    val context = LocalContext.current
    val haptics = rememberPremiumHaptics()
    var pendingFile by remember { mutableStateOf<ResolvedLocalFile?>(null) }
    val saturationMatrix = remember {
        android.graphics.ColorMatrix().apply { setSaturation(0f) }
    }
    val colorFilter = remember(saturationMatrix) {
        android.graphics.ColorMatrixColorFilter(saturationMatrix)
    }
    val grayscalePaint = remember(colorFilter) {
        android.graphics.Paint().apply {
            this.colorFilter = colorFilter
        }
    }

    LastChatMessageAttachmentRow(
        alignEnd = alignEnd,
        modifier = modifier,
    ) {
        items(
            items = attachments,
            key = { attachment -> attachment.hashCode() }
        ) { attachment ->
            when (attachment) {
                is RenderableAttachment.Image -> {
                    val archivedModifier = if (attachment.archived) {
                        Modifier
                            .graphicsLayer { alpha = 0.99f }
                            .drawWithContent {
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.saveLayer(null, grayscalePaint)
                                    drawContent()
                                    canvas.nativeCanvas.restore()
                                }
                            }
                            .graphicsLayer(alpha = 0.72f)
                    } else {
                        Modifier
                    }
                    ZoomableAsyncImage(
                        model = attachment.url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .size(72.dp)
                            .then(archivedModifier)
                    )
                }

                is RenderableAttachment.File -> {
                    LastChatDocumentAttachmentTile(
                        fileName = if (attachment.archived && attachment.url.isBlank()) {
                            "${attachment.fileName} (archived)"
                        } else {
                            attachment.fileName
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer(alpha = if (attachment.archived) 0.72f else 1f),
                        onClick = {
                            if (attachment.url.isNotBlank()) {
                                haptics.perform(HapticPattern.Pop)
                                val resolved = context.resolveLocalFileTarget(
                                    target = attachment.url,
                                    displayNameHint = attachment.fileName,
                                    mimeHint = attachment.mimeType,
                                )
                                if (resolved != null) {
                                    pendingFile = resolved
                                } else {
                                    context.openAttachmentUri(
                                        uri = attachment.url.toUri(),
                                        mimeType = attachment.mimeType,
                                    )
                                }
                            }
                        }
                    )
                }

                is RenderableAttachment.Placeholder -> {
                    LastChatDocumentAttachmentTile(
                        fileName = attachment.fileName,
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer(alpha = 0.72f),
                    )
                }
            }
        }
    }

    pendingFile?.let { file ->
        FileActionBottomSheet(
            file = file,
            onDismissRequest = { pendingFile = null },
        )
    }
}

/**
 * Build timeline entries from message parts.
 */
internal fun buildTimelineEntries(
    parts: List<UIMessagePart>,
    annotations: List<UIMessageAnnotation> = emptyList(),
    loading: Boolean = false,
): List<TimelineEntry> {
    val entries = mutableListOf<TimelineEntry>()
    val memoryTools = setOf("create_memory", "edit_memory", "delete_memory")
    val ocrAnnotations = annotations.filterIsInstance<UIMessageAnnotation.OcrActivity>()
    val usedEntryIds = mutableSetOf<String>()

    fun reserveEntryId(base: String): String {
        if (usedEntryIds.add(base)) return base
        var suffix = 2
        while (!usedEntryIds.add("${base}_$suffix")) {
            suffix++
        }
        return "${base}_$suffix"
    }

    ocrAnnotations.forEachIndexed { index, annotation ->
        entries.add(
            TimelineEntry.Ocr(
                id = reserveEntryId("ocr_$index"),
                source = annotation.source,
                fileName = annotation.fileName,
                pageNumbers = annotation.pageNumbers,
                isInProgress = loading,
            )
        )
    }

    val toolCallMatches = matchToolCallsToResults(parts).iterator()

    parts.forEachIndexed { partIndex, part ->
        when (part) {
            is UIMessagePart.Reasoning -> {
                val durationMs = if (part.finishedAt != null) {
                    (part.finishedAt!! - part.createdAt).inWholeMilliseconds
                } else if (!loading) {
                    (kotlin.time.Clock.System.now() - part.createdAt).inWholeMilliseconds.coerceAtLeast(0L)
                } else 0L
                
                entries.add(TimelineEntry.Reasoning(
                    id = reserveEntryId("reasoning_${entries.size}"),
                    content = part.reasoning,
                    durationMs = durationMs,
                    title = part.title,
                    isInProgress = loading && part.finishedAt == null
                ))
            }
            is UIMessagePart.ToolCall -> {
                val result = toolCallMatches.next().result
                val resolvedToolName = resolveActivityToolName(part.toolName, part.arguments)
                if (resolvedToolName in memoryTools) {
                    val entry = buildMemoryTimelineEntry(part, result)
                    entries.add(entry.copy(id = reserveEntryId(entry.id)))
                } else {
                    val argumentsJson = result?.arguments ?: parseJsonObjectOrNull(part.arguments)
                    val resultJson = result?.content
                    val rawId = part.toolCallId.takeIf { it.isNotBlank() } ?: partIndex.toString()
                    entries.add(TimelineEntry.ToolCall(
                        id = reserveEntryId("tool_$rawId"),
                        toolName = resolvedToolName,
                        displayName = getToolDisplayName(resolvedToolName, part.arguments),
                        argumentsText = part.arguments,
                        resultText = result?.content?.toString(),
                        argumentsJson = argumentsJson,
                        resultJson = resultJson,
                        isLoading = result == null && part.approvalState !is ToolApprovalState.Pending
                    ))
                }
            }
            else -> {}
        }
    }

    return entries
}

private fun buildMemoryTimelineEntry(
    call: UIMessagePart.ToolCall,
    result: UIMessagePart.ToolResult?
): TimelineEntry.MemoryAction {
    val toolName = resolveActivityToolName(call.toolName, call.arguments)
    val operation = when (toolName) {
        "create_memory" -> MemoryOperation.CREATE
        "edit_memory" -> MemoryOperation.EDIT
        "delete_memory" -> MemoryOperation.DELETE
        else -> MemoryOperation.CREATE
    }
    val resultObj = result?.content as? JsonObject
    val argsObj = (result?.arguments as? JsonObject) ?: parseJsonObjectOrNull(call.arguments)

    val memoryId = resultObj?.get("id")?.jsonPrimitiveOrNull?.intOrNull
        ?: argsObj?.get("id")?.jsonPrimitiveOrNull?.intOrNull
    val content = resultObj?.get("content")?.jsonPrimitiveOrNull?.contentOrNull
        ?: argsObj?.get("content")?.jsonPrimitiveOrNull?.contentOrNull
    val previousContent = resultObj?.get("before_content")?.jsonPrimitiveOrNull?.contentOrNull
    val memoryType = resultObj?.get("type")?.jsonPrimitiveOrNull?.intOrNull
    val timestamp = resultObj?.get("timestamp")?.jsonPrimitiveOrNull?.longOrNull

    return TimelineEntry.MemoryAction(
        id = "memory_${call.toolCallId.takeIf { it.isNotBlank() } ?: toolName}",
        toolName = toolName,
        operation = operation,
        memoryId = memoryId,
        content = content,
        previousContent = previousContent,
        memoryType = memoryType,
        timestamp = timestamp,
        isLoading = result == null
    )
}

private fun parseJsonObjectOrNull(raw: String): JsonObject? {
    return parseJsonElementWithRecovery(raw) as? JsonObject
}

private data class ToolCallMatch(
    val call: UIMessagePart.ToolCall,
    val result: UIMessagePart.ToolResult?
)

private fun matchToolCallsToResults(parts: List<UIMessagePart>): List<ToolCallMatch> {
    val resultQueues = parts
        .filterIsInstance<UIMessagePart.ToolResult>()
        .groupBy { toolResultMatchKey(it.toolCallId, it.toolName) }
        .mapValues { (_, results) -> ArrayDeque(results) }

    return parts.filterIsInstance<UIMessagePart.ToolCall>().map { call ->
        val key = toolResultMatchKey(
            toolCallId = call.toolCallId,
            toolName = resolveActivityToolName(call.toolName, call.arguments)
        )
        ToolCallMatch(
            call = call,
            result = resultQueues[key]?.removeFirstOrNull()
        )
    }
}

private fun toolResultMatchKey(toolCallId: String, toolName: String): String {
    return toolCallId.takeIf { it.isNotBlank() } ?: "blank:${toolName.ifBlank { "unknown" }}"
}

/**
 * Get display name for a tool.
 */
private fun getToolDisplayName(toolName: String, arguments: String = ""): String {
    return when (toolName) {
        "phone_use" -> me.rerere.rikkahub.phoneuse.phoneActionLabel(
            me.rerere.rikkahub.data.ai.tools.phoneUseActionOf(arguments).orEmpty()
        )
        "search_web" -> "Searching web"
        "search_memory" -> "Recalling memories"
        "scrape_web" -> "Reading page"
        "eval_python" -> "Running Python"
        "pip_install" -> "Installing packages"
        "write_sandbox_file" -> "Writing file"
        "read_sandbox_file" -> "Reading file"
        "list_sandbox_files" -> "Listing files"
        "delete_sandbox_file" -> "Deleting file"
        "workspace_read_file" -> "Reading workspace file"
        "workspace_write_file" -> "Writing workspace file"
        "workspace_edit_file" -> "Editing workspace file"
        "workspace_shell" -> "Running workspace command"
        "workspace_view_image" -> "Viewing workspace image"
        "create_memory" -> "Creating memory"
        "edit_memory" -> "Editing memory"
        "delete_memory" -> "Deleting memory"
        "ask_user" -> "Asking a question"
        "manage_skills" -> "Managing skills"
        else -> toolName.replace("_", " ").replaceFirstChar { it.uppercase() }
    }
}

private fun extractSearchUrlsFromMatch(match: ToolCallMatch): List<String> {
    val resolvedToolName = resolveActivityToolName(match.call.toolName, match.call.arguments)
    return extractSearchUrlsFromJson(
        toolName = resolvedToolName,
        argumentsJson = match.result?.arguments,
        resultJson = match.result?.content,
        argumentsText = match.call.arguments,
    )
}

private fun extractTurnSearchUrls(
    toolCallMatches: List<ToolCallMatch>,
    annotations: List<UIMessageAnnotation>,
): List<String> {
    val candidates = mutableListOf<String>()
    for (i in toolCallMatches.indices.reversed()) {
        val match = toolCallMatches[i]
        val resolvedName = resolveActivityToolName(match.call.toolName, match.call.arguments)
        if (isWebSearchToolName(resolvedName)) {
            candidates.addAll(extractSearchUrlsFromMatch(match))
        }
    }
    annotations.filterIsInstance<UIMessageAnnotation.UrlCitation>().forEach { citation ->
        citation.url.takeIf { it.isNotBlank() }?.let(candidates::add)
    }
    return distinctFaviconUrls(candidates)
}

private fun extractLiveSearchUrls(
    parts: List<UIMessagePart>,
    toolCallMatches: List<ToolCallMatch>,
): List<String> {
    // 1. Prefer URLs from currently in-progress search/scrape calls (e.g. scrape_web arguments).
    val activeCandidates = mutableListOf<String>()
    toolCallMatches.forEach { match ->
        if (match.result == null) {
            val resolvedName = resolveActivityToolName(match.call.toolName, match.call.arguments)
            if (isWebSearchToolName(resolvedName)) {
                activeCandidates.addAll(extractSearchUrlsFromMatch(match))
            }
        }
    }
    val activeUrls = distinctFaviconUrls(activeCandidates)
    if (activeUrls.isNotEmpty()) return activeUrls

    // 2. If this search step immediately follows another search/scrape without an intervening
    //    reasoning or non-search tool step, hold the latest visited sites until new results arrive.
    val lastNonSearchBoundary = parts.indexOfLast { part ->
        when (part) {
            is UIMessagePart.Reasoning -> true
            is UIMessagePart.ToolCall -> !isWebSearchToolName(resolveActivityToolName(part.toolName, part.arguments))
            is UIMessagePart.ToolResult -> !isWebSearchToolName(part.toolName)
            else -> false
        }
    }
    val trailingParts = if (lastNonSearchBoundary >= 0) parts.drop(lastNonSearchBoundary + 1) else parts
    val trailingMatches = matchToolCallsToResults(trailingParts)
    for (i in trailingMatches.indices.reversed()) {
        val match = trailingMatches[i]
        if (match.result != null) {
            val urls = extractSearchUrlsFromMatch(match)
            if (urls.isNotEmpty()) return urls
        }
    }
    return emptyList()
}

/**
 * Determine the current activity state from message parts.
 */
internal fun deriveActivityState(
    parts: List<UIMessagePart>,
    annotations: List<UIMessageAnnotation> = emptyList(),
    loading: Boolean,
    showSearchSiteIcons: Boolean = true,
): ActivityState {
    val reasoningParts = parts.filterIsInstance<UIMessagePart.Reasoning>()
    val toolCalls = parts.filterIsInstance<UIMessagePart.ToolCall>()
    val toolCallMatches = matchToolCallsToResults(parts)
    val ocrAnnotations = annotations.filterIsInstance<UIMessageAnnotation.OcrActivity>()
    
    // Only count text AFTER the last tool-related part as "currently replying"
    // This prevents text from before tool calls (e.g. "Let me run that for you") 
    // from causing a "Replying" state during/between tool calls
    val lastToolIndex = parts.indexOfLast { it is UIMessagePart.ToolCall || it is UIMessagePart.ToolResult }
    val hasRecentText = parts.drop(lastToolIndex + 1)
        .filterIsInstance<UIMessagePart.Text>()
        .any { it.text.isNotBlank() }
        
    if (!loading) {
        // Generation complete - determine what to show based on activities
        val totalReasoningMs = reasoningParts.sumOf { r ->
            if (r.finishedAt != null) {
                (r.finishedAt!! - r.createdAt).inWholeMilliseconds
            } else 0L
        }
        
        // Group tools by CATEGORY (Python, Search, etc.) not individual tool names
        val toolCategories = toolCalls
            .map { categorizeToolName(resolveActivityToolName(it.toolName, it.arguments)) }
            .distinct()
        
        val hasReasoning = totalReasoningMs > 0 || reasoningParts.isNotEmpty()
        val hasTools = toolCategories.isNotEmpty()
        val hasOcr = ocrAnnotations.isNotEmpty()
        val completedSearchUrls = if (showSearchSiteIcons && ActivityType.SEARCH in toolCategories) {
            extractTurnSearchUrls(toolCallMatches, annotations)
        } else {
            emptyList()
        }
        
        // Count distinct activity categories (not individual tools)
        val activityCount = (if (hasReasoning) 1 else 0) + (if (hasOcr) 1 else 0) + toolCategories.size

        return when {
            activityCount == 0 -> ActivityState.Hidden  // No activities, hide pill
            activityCount == 1 && hasReasoning -> ActivityState.CompletedSingle(
                type = ActivityType.REASONING,
                durationMs = totalReasoningMs
            )
            activityCount == 1 && hasOcr -> ActivityState.CompletedSingle(
                type = ActivityType.OCR,
                count = ocrAnnotations.size,
            )
            activityCount == 1 && hasTools -> ActivityState.CompletedSingle(
                type = toolCategories.first(),
                toolName = resolveActivityToolName(toolCalls.first().toolName, toolCalls.first().arguments),
                displayName = getToolDisplayName(
                    resolveActivityToolName(toolCalls.first().toolName, toolCalls.first().arguments),
                    toolCalls.first().arguments
                ),
                count = toolCalls.size,  // Pass total count of tool calls
                searchUrls = completedSearchUrls,
            )
            else -> ActivityState.CompletedMultiple(
                reasoningDurationMs = if (hasReasoning) totalReasoningMs else null,
                activityTypes = buildList {
                    if (hasOcr) {
                        add(ActivityType.OCR)
                    }
                    addAll(toolCategories)
                },
                searchUrls = completedSearchUrls,
            )
        }
    }
    
    // Check for active reasoning
    val activeReasoning = reasoningParts.lastOrNull { it.finishedAt == null }
    if (activeReasoning != null) {
        return ActivityState.Reasoning(
            startTimeMs = activeReasoning.createdAt.toEpochMilliseconds(),
            title = activeReasoning.title,
            reasoningText = activeReasoning.reasoning
        )
    }
    
    // Check for active tool calls (tool call without matching result)
    val activeTool = toolCallMatches.lastOrNull { it.result == null }?.call
    if (activeTool != null) {
        val resolvedToolName = resolveActivityToolName(activeTool.toolName, activeTool.arguments)
        val liveSearchUrls = if (showSearchSiteIcons && isWebSearchToolName(resolvedToolName)) {
            extractLiveSearchUrls(parts, toolCallMatches)
        } else {
            emptyList()
        }
        return ActivityState.ToolUse(
            toolName = resolvedToolName,
            displayName = getToolDisplayName(resolvedToolName, activeTool.arguments),
            startTimeMs = System.currentTimeMillis(),
            searchUrls = liveSearchUrls,
        )
    }
    
    // Check if we have any text AFTER the last tool activity
    if (hasRecentText) {
        // Text is being generated after all tools completed - show "Replying" state
        return ActivityState.Replying
    }

    // Keep the search pill visible with the newly returned website favicons while the model
    // digests the search results before emitting reasoning, another search, or its reply.
    if (showSearchSiteIcons) {
        val lastSignificantPart = parts.lastOrNull { part ->
            part !is UIMessagePart.Text || part.text.isNotBlank()
        }
        if (lastSignificantPart is UIMessagePart.ToolResult && isWebSearchToolName(lastSignificantPart.toolName)) {
            val lastSearchMatch = toolCallMatches.lastOrNull { match ->
                match.result != null && isWebSearchToolName(resolveActivityToolName(match.call.toolName, match.call.arguments))
            }
            if (lastSearchMatch != null) {
                val urls = extractSearchUrlsFromMatch(lastSearchMatch)
                if (urls.isNotEmpty()) {
                    val resolvedToolName = resolveActivityToolName(lastSearchMatch.call.toolName, lastSearchMatch.call.arguments)
                    return ActivityState.ToolUse(
                        toolName = resolvedToolName,
                        displayName = getToolDisplayName(resolvedToolName, lastSearchMatch.call.arguments),
                        startTimeMs = System.currentTimeMillis(),
                        searchUrls = urls,
                    )
                }
            }
        }
    }

    if (ocrAnnotations.isNotEmpty()) {
        return ActivityState.Ocr
    }
    
    return ActivityState.Waiting
}

/**
 * Redesigned ChatMessage component for a GROUP of consecutive messages.
 * 
 * For user message turns: Right-aligned bubbles, long-press for menu
 * For assistant message turns: 
 *   - Name + Avatar row at the top
 *   - Activity Pill below name
 *   - Stacked message bubbles with grouped corners
 *   - Token stats and action buttons at bottom
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMessageTurn(
    group: MessageTurnGroup,
    isLastTurn: Boolean,
    onCitationClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    model: Model? = null,
    assistant: Assistant? = null,
    onFork: (MessageNode) -> Unit = {},
    onRegenerate: (MessageNode) -> Unit = {},
    onEdit: (MessageNode) -> Unit = {},
    onDelete: (MessageNode) -> Unit = {},
    onUpdate: (MessageNode) -> Unit = {},
    showRegenerate: Boolean,
    onEditLorebookEntry: ((me.rerere.ai.ui.UsedLorebookEntry) -> Unit)? = null,
    onModeClick: ((me.rerere.ai.ui.UsedMode) -> Unit)? = null,
    onMemoryClick: ((me.rerere.ai.ui.UsedMemory) -> Unit)? = null,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)? = null,
    onGenerativeUiAction: (String) -> Unit = {},
    onRequestGenerativeUiTurn: (suspend (surfaceId: String, prompt: String, stateJson: kotlinx.serialization.json.JsonElement?) -> Result<kotlinx.serialization.json.JsonElement>)? = null,
) {
    val settings = LocalSettings.current
    val context = LocalContext.current
    val navController = LocalNavController.current
    val colorScheme = MaterialTheme.colorScheme
    val effectiveDisplay = settings.getEffectiveDisplaySetting(assistant)
    val senderAssistantId = remember(group.allAnnotations) {
        group.allAnnotations
            .filterIsInstance<UIMessageAnnotation.GroupSender>()
            .firstOrNull()
            ?.assistantId
            ?.let { runCatching { kotlin.uuid.Uuid.parse(it) }.getOrNull() }
    }
    val senderAssistant = remember(senderAssistantId, settings.assistants) {
        senderAssistantId?.let { settings.getAssistantById(it) }
    }
    val ttsProviderOverride = remember(
        settings.ttsProviders,
        settings.selectedTTSVoiceId,
        settings.selectedTTSProviderId,
        senderAssistant?.ttsVoiceId,
        assistant?.ttsVoiceId,
    ) {
        settings.getEffectiveTTSProvider(sender = senderAssistant, fallbackAssistant = assistant)
    }
    val textStyle = LocalTextStyle.current.copy(
        fontSize = LocalTextStyle.current.fontSize * effectiveDisplay.fontSizeRatio,
        lineHeight = LocalTextStyle.current.lineHeight * effectiveDisplay.fontSizeRatio
    )
    val configuration = LocalConfiguration.current
    val maxBubbleWidth = (configuration.screenWidthDp * 0.85f).dp
    // Where this turn sits on screen, so avatars can look at what happens to it.
    val avatarStage = me.rerere.rikkahub.ui.components.avatar.animated.LocalAvatarStage.current
    val turnBounds = remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(1) }
    fun stageEmit(kind: me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind) =
        avatarStage.emit(kind, at = turnBounds[0]?.center)
    val trackedModifier = modifier.then(
        Modifier.onGloballyPositioned { turnBounds[0] = it.boundsInWindow() }
    )
    
    // State for sheets
    var showActionsSheet by remember { mutableStateOf(false) }
    var showSelectCopySheet by remember { mutableStateOf(false) }
    var timelineOpen by remember { mutableStateOf(false) }
    var timelineOpenRequest by remember { mutableStateOf<TimelineOpenRequest?>(null) }
    var showUserDropdown by remember { mutableStateOf(false) }
    var actionsExpanded by remember { mutableStateOf(false) }
    var showUserToolbar by remember { mutableStateOf(false) }  // User message toolbar visibility
    
    // Activity state from all nodes in the group. Use cheap primitive signatures as
    // remember keys; using MessageTurnGroup or MessageNode keys can structurally
    // compare large JsonElement tool payloads on the UI thread.
    val isTimelineLive = loading && isLastTurn
    val includeReasoningText = timelineOpen || effectiveDisplay.reasoningPreviewEnabled
    val showSearchSiteIcons = effectiveDisplay.showSearchSiteIcons
    val activitySignature = group.activityStateSignature(
        loading = isTimelineLive,
        includeReasoningText = includeReasoningText,
        showSearchSiteIcons = showSearchSiteIcons,
    )
    val activityState = remember(activitySignature) {
        deriveActivityState(
            parts = group.allParts,
            annotations = group.allAnnotations,
            loading = isTimelineLive,
            showSearchSiteIcons = showSearchSiteIcons,
        )
    }

    // Timeline entries are deferred until the timeline is actually opened.
    // The compact activity pill uses `activityState` (always computed above), not
    // `timelineEntries`, so returning emptyList() while closed is invisible.
    val timelineSignature = if (timelineOpen) group.timelineEntriesSignature(isTimelineLive) else 0L
    val timelineEntries = remember(timelineOpen, timelineSignature) {
        if (timelineOpen) {
            buildTimelineEntries(
                parts = group.allParts,
                annotations = group.allAnnotations,
                loading = isTimelineLive,
            )
        } else {
            emptyList()
        }
    }

    val actionTargetNode = group.actionTargetNode
    
    ProvideTextStyle(textStyle) {
        when (group.role) {
            MessageRole.USER -> {
                val context = androidx.compose.ui.platform.LocalContext.current
                UserMessageTurn(
                    group = group,
                    assistant = assistant,
                    maxWidth = maxBubbleWidth,
                    showToolbar = showUserToolbar,
                    onToggleToolbar = { showUserToolbar = !showUserToolbar },
                    onCopy = { context.copyMessageToClipboard(actionTargetNode.currentMessage) },
                    onRegenerate = {
                        stageEmit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.Regenerated)
                        onRegenerate(actionTargetNode)
                    },
                    onOpenMenu = {
                        showActionsSheet = true
                        stageEmit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.MenuOpened)
                    },
                    showRegenerate = showRegenerate,
                    modifier = trackedModifier
                )
            }
            
            MessageRole.ASSISTANT -> {
                AssistantMessageTurn(
                    group = group,
                    assistant = assistant,
                    model = model,
                    activityState = activityState,
                    loading = loading && isLastTurn,
                    isLastTurn = isLastTurn,
                    actionsExpanded = actionsExpanded,
                    maxWidth = maxBubbleWidth,
                    showTokenUsage = effectiveDisplay.showTokenUsage,
                    showAssistantBubbles = effectiveDisplay.showAssistantBubbles,
                    timelineEntries = timelineEntries,
                    timelineOpen = timelineOpen,
                    initialTimelineOpenRequest = timelineOpenRequest,
                    onCitationClick = onCitationClick,
                    onActivityPillClick = { type ->
                        if (activityState is ActivityState.Hidden) return@AssistantMessageTurn
                        if (timelineOpen && timelineOpenRequest?.focusType == type) {
                            timelineOpen = false
                            avatarStage.emit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.PillCollapsed, at = avatarStage.target(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.Target.ActivityPill)?.center)
                        } else {
                            timelineOpenRequest = TimelineOpenRequest(
                                focusType = type,
                                openMode = if (isTimelineLive) {
                                    TimelineOpenMode.FocusCurrent
                                } else {
                                    TimelineOpenMode.Collapsed
                                }
                            )
                            timelineOpen = true
                            avatarStage.emit(
                                me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.PillExpanded,
                                at = avatarStage.target(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.Target.ActivityPill)?.center
                                    ?: turnBounds[0]?.center,
                            )
                        }
                    },
                    onTimelineDismiss = {
                        if (timelineOpen) avatarStage.emit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.PillCollapsed, at = avatarStage.target(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.Target.ActivityPill)?.center)
                        timelineOpen = false
                    },
                    onBubbleClick = {
                        if (timelineOpen) {
                            timelineOpen = false
                        } else if (isLastTurn) {
                            showActionsSheet = true
                            stageEmit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.MenuOpened)
                        } else {
                            actionsExpanded = !actionsExpanded
                        }
                    },
                    onRegenerate = {
                        stageEmit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.Regenerated)
                        onRegenerate(actionTargetNode)
                    },
                    onUpdate = onUpdate,
                    onOpenActionSheet = {
                        showActionsSheet = true
                        stageEmit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.MenuOpened)
                    },
                    showRegenerate = showRegenerate,
                    onEditLorebookEntry = onEditLorebookEntry,
                    onModeClick = onModeClick,
                    onMemoryClick = onMemoryClick,
                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                    ttsProviderOverride = ttsProviderOverride,
                    onGenerativeUiAction = onGenerativeUiAction,
                    onRequestGenerativeUiTurn = onRequestGenerativeUiTurn,
                    modifier = trackedModifier
                )
            }
            
            else -> { /* System messages not rendered */ }
        }
    }
    
    if (showActionsSheet) {
        ChatMessageActionsSheet(
            message = actionTargetNode.currentMessage,
            onEdit = { onEdit(actionTargetNode) },
            onDelete = {
                stageEmit(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.EventKind.Deleted)
                onDelete(actionTargetNode)
            },
            onFork = { onFork(actionTargetNode) },
            model = model,
            onSelectAndCopy = { showSelectCopySheet = true },
            onWebViewPreview = {
                val markdown = actionTargetNode.currentMessage.parts
                    .filterIsInstance<UIMessagePart.Text>()
                    .joinToString(separator = "\n\n") { it.text }
                    .trim()
                if (markdown.isNotEmpty()) {
                    val html = buildMarkdownPreviewHtml(context, markdown, colorScheme)
                    navController.navigate(Screen.WebView(content = html.base64Encode()))
                }
            },
            onDismissRequest = { showActionsSheet = false }
        )
    }
    
    if (showSelectCopySheet) {
        ChatMessageCopySheet(
            message = actionTargetNode.currentMessage,
            onDismissRequest = { showSelectCopySheet = false }
        )
    }
}

/**
 * User message turn - right-aligned stacked bubbles.
 * Tap to show/hide action toolbar.
 */
@Composable
private fun UserMessageTurn(
    group: MessageTurnGroup,
    assistant: Assistant?,
    maxWidth: androidx.compose.ui.unit.Dp,
    showToolbar: Boolean,
    onToggleToolbar: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onOpenMenu: () -> Unit,
    showRegenerate: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = LocalSettings.current
    val defaultVideoLabel = stringResource(R.string.chat_message_attachment_video)
    val defaultAudioLabel = stringResource(R.string.chat_message_attachment_audio)
    val haptics = rememberPremiumHaptics()
    val attachmentSignature = group.attachmentsSignature()
    val attachments = remember(attachmentSignature, defaultVideoLabel, defaultAudioLabel, context) {
        collectRenderableAttachments(
            context = context,
            parts = group.filteredNodes.flatMap { it.currentMessage.parts },
            fallbackVideoLabel = defaultVideoLabel,
            fallbackAudioLabel = defaultAudioLabel,
        )
    }
    
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AttachmentRow(
            attachments = attachments,
            alignEnd = true,
        )
        
        // Message bubbles
        group.filteredNodes.forEachIndexed { nodeIndex, node ->
            val textParts = node.currentMessage.parts.filterIsInstance<UIMessagePart.Text>()
            textParts.forEachIndexed { partIndex, part ->
                // Calculate bubble position based on overall position in group
                val isFirst = nodeIndex == 0 && partIndex == 0
                val isLast = nodeIndex == group.filteredNodes.lastIndex && partIndex == textParts.lastIndex
                val totalBubbles = group.filteredNodes.sumOf { n ->
                    n.currentMessage.parts.filterIsInstance<UIMessagePart.Text>().size 
                }
                val position = when {
                    totalBubbles == 1 -> BubblePosition.SINGLE
                    isFirst -> BubblePosition.FIRST
                    isLast -> BubblePosition.LAST
                    else -> BubblePosition.MIDDLE
                }
                
                GroupedMessageBubble(
                    position = position,
                    role = BubbleRole.USER,
                    modifier = Modifier.widthIn(max = maxWidth),
                    onClick = {
                        haptics.perform(HapticPattern.Pop)
                        onToggleToolbar()
                    }
                ) {
                    val displayContent = remember(part.text, assistant) {
                        part.text
                            .replaceRegexes(
                                assistant = assistant,
                                scope = AssistantAffectScope.USER,
                                visual = true,
                            )
                    }
                    ExpandableMessageContent(
                        content = displayContent,
                        fadeColor = MaterialTheme.colorScheme.primaryContainer,
                    ) { visibleContent ->
                        MarkdownBlock(
                            workspaceId = assistant?.workspaceId?.toString(),
                            content = visibleContent,
                            paragraphSpacing = 12.dp,
                            onClickCitation = {}
                        )
                    }
                }
            }
        }
        
        // Toolbar - appears on tap
        me.rerere.rikkahub.ui.motion.ExpandableContent(visible = showToolbar) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                // Copy button
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .clickable {
                            haptics.perform(HapticPattern.Pop)
                            onCopy()
                        }
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.copy),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Regenerate button
                if (showRegenerate) {
                    Box(
                        modifier = Modifier
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable {
                                haptics.perform(HapticPattern.Pop)
                                onRegenerate()
                            }
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.regenerate),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // More options button
                Box(
                    modifier = Modifier
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .clickable {
                            haptics.perform(HapticPattern.Pop)
                            onOpenMenu()
                        }
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.more_options),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Assistant message turn - name + avatar at top, activity pill, stacked bubbles.
 */
@Composable
private fun AssistantMessageTurn(
    group: MessageTurnGroup,
    assistant: Assistant?,
    model: Model?,
    activityState: ActivityState,
    loading: Boolean,
    isLastTurn: Boolean,
    actionsExpanded: Boolean,
    maxWidth: androidx.compose.ui.unit.Dp,
    showTokenUsage: Boolean,
    showAssistantBubbles: Boolean,
    timelineEntries: List<TimelineEntry>,
    timelineOpen: Boolean,
    initialTimelineOpenRequest: TimelineOpenRequest?,
    onCitationClick: (String) -> Unit,
    onActivityPillClick: (ActivityType?) -> Unit,
    onTimelineDismiss: () -> Unit,
    onBubbleClick: () -> Unit,
    onRegenerate: () -> Unit,
    onUpdate: (MessageNode) -> Unit,
    onOpenActionSheet: () -> Unit,
    showRegenerate: Boolean,
    onEditLorebookEntry: ((me.rerere.ai.ui.UsedLorebookEntry) -> Unit)?,
    onModeClick: ((me.rerere.ai.ui.UsedMode) -> Unit)?,
    onMemoryClick: ((me.rerere.ai.ui.UsedMemory) -> Unit)?,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)?,
    ttsProviderOverride: me.rerere.tts.provider.TTSProviderSetting?,
    onGenerativeUiAction: (String) -> Unit = {},
    onRequestGenerativeUiTurn: (suspend (surfaceId: String, prompt: String, stateJson: kotlinx.serialization.json.JsonElement?) -> Result<kotlinx.serialization.json.JsonElement>)? = null,
    modifier: Modifier = Modifier
) {
    val isTimelineLive = loading && isLastTurn
    val settings = LocalSettings.current
    val context = LocalContext.current
    val defaultAssistantName = stringResource(R.string.assistant_page_default_assistant)
    val defaultVideoLabel = stringResource(R.string.chat_message_attachment_video)
    val defaultAudioLabel = stringResource(R.string.chat_message_attachment_audio)
    val effectiveDisplay = settings.getEffectiveDisplaySetting(assistant)
    val showIcon = effectiveDisplay.showModelIcon
    val showModelName = effectiveDisplay.showModelName
    val haptics = rememberPremiumHaptics()
    val attachmentSignature = group.attachmentsSignature()
    val attachments = remember(attachmentSignature, defaultVideoLabel, defaultAudioLabel, context) {
        collectRenderableAttachments(
            context = context,
            parts = group.filteredNodes.flatMap { it.currentMessage.parts },
            fallbackVideoLabel = defaultVideoLabel,
            fallbackAudioLabel = defaultAudioLabel,
        )
    }
    val showName = showModelName && (!isLastTurn || !loading)
    val nameAlpha by animateFloatAsState(
        targetValue = if (showName) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f),
        label = "assistant_name_alpha"
    )
    val handleBubbleClick = {
        haptics.perform(HapticPattern.Pop)
        onBubbleClick()
    }
    
    // Resolve group sender from GroupSender annotation (falls back to group assistant for legacy rows)
    val isGroupChat = assistant?.isGroup == true
    val senderAssistantId = remember(group.allAnnotations) {
        group.allAnnotations
            .filterIsInstance<UIMessageAnnotation.GroupSender>()
            .firstOrNull()
            ?.assistantId
            ?.let { runCatching { kotlin.uuid.Uuid.parse(it) }.getOrNull() }
    }
    val senderAssistant = remember(senderAssistantId, settings.assistants) {
        senderAssistantId?.let { settings.getAssistantById(it) }
    }
    val effectiveAssistant = senderAssistant ?: assistant
    val groupFallbackMembers = remember(isGroupChat, senderAssistant, assistant?.memberIds, settings.assistants) {
        if (isGroupChat && senderAssistant == null && assistant != null) {
            settings.resolveGroupMembers(assistant)
        } else {
            emptyList()
        }
    }

    // Get avatar info
    val avatarName = effectiveAssistant?.name?.ifEmpty { null } ?: model?.displayName ?: defaultAssistantName
    val avatarValue = effectiveAssistant?.avatar ?: Avatar.Dummy
    
    // Check if there's interesting activity (reasoning or tools)
    val hasInterestingActivity = activityState !is ActivityState.Hidden
    // Keep the pill composed during a turn that has or had activity (or is actively loading)
    // so Hidden <-> Waiting/Replying transitions animate smoothly instead of hard-cutting.
    // Completed history turns that start Hidden still skip composing ActivityPillRow.
    val hadActivityInTurn = remember {
        mutableStateOf(hasInterestingActivity || loading)
    }
    if (hasInterestingActivity || loading) {
        hadActivityInTurn.value = true
    }
    // Only the newest assistant turn shows its avatar (chat list sets this); older
    // turns ease it away and give the space back.
    val avatarVisible = me.rerere.rikkahub.ui.components.avatar.animated.LocalAvatarAnimate.current
    val assistantPill: (@Composable () -> Unit)? = if (!hasInterestingActivity && !hadActivityInTurn.value) null else {
        {
            ActivityPillRow(
                state = activityState,
                onClick = { type ->
                    haptics.perform(HapticPattern.Pop)
                    onActivityPillClick(type)
                },
                connectsToBubbleBelow = false,
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .then(
                        if (isLastTurn && hasInterestingActivity) {
                            Modifier.avatarTarget(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.Target.ActivityPill)
                        } else {
                            Modifier
                        }
                    ),
                reasoningPreviewEnabled = effectiveDisplay.reasoningPreviewEnabled,
                showSearchSiteIcons = effectiveDisplay.showSearchSiteIcons,
                maxBubbleWidth = maxWidth,
                timelineOpen = timelineOpen,
                timelineEntries = timelineEntries,
                initialTimelineOpenRequest = initialTimelineOpenRequest,
                assistantId = assistant?.id?.toString(),
                timelineLive = isTimelineLive,
                onTimelineDismiss = {
                    haptics.perform(HapticPattern.Pop)
                    onTimelineDismiss()
                },
                key = group.firstNode.id
            )
        }
    }
    
    // Collect all text parts from filtered nodes (only nodes matching active versionTag)
    val allTextBubbles = mutableListOf<Pair<MessageNode, UIMessagePart.Text>>()
    group.filteredNodes.forEach { node ->
        node.currentMessage.parts.filterIsInstance<UIMessagePart.Text>().forEach { part ->
            if (part.text.isNotBlank()) {
                allTextBubbles.add(node to part)
            }
        }
    }
    


    // Consistent spacing between all elements
    val elementSpacing = 4.dp
    
    val chatAnimationsEnabled = LocalChatAnimationsEnabled.current
    me.rerere.rikkahub.ui.components.settings.CollapseSpacingColumn(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (chatAnimationsEnabled && loading) {
                    Modifier.animateContentSize(
                        animationSpec = tween(
                            durationMillis = 220,
                            easing = LinearOutSlowInEasing
                        )
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (timelineOpen) {
                    Modifier.combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTimelineDismiss
                    )
                } else {
                    Modifier
                }
            ),
        spacing = if (showAssistantBubbles) elementSpacing else 3.dp,
    ) {
        AssistantTurnHeader(
            showIcon = showIcon || isGroupChat,
            avatarVisible = if (isGroupChat) true else avatarVisible,
            avatarName = avatarName,
            avatarValue = avatarValue,
            loading = loading,
            showModelName = showModelName,
            nameAlpha = nameAlpha,
            pill = assistantPill,
            showGroupSenderLabel = isGroupChat,
            groupFallbackAssistant = if (isGroupChat && senderAssistant == null) assistant else null,
            groupFallbackMembers = groupFallbackMembers,
        )
        val a2uiEnvironment = remember(
            assistant?.background,
            showAssistantBubbles,
            assistant?.workspaceId,
            onGenerativeUiAction,
            onRequestGenerativeUiTurn,
        ) {
            me.rerere.rikkahub.ui.components.a2ui.A2uiEnvironment(
                hasCustomBackground = !assistant?.background.isNullOrBlank(),
                insideBubble = showAssistantBubbles,
                workspaceId = assistant?.workspaceId?.toString(),
                onSendMessage = onGenerativeUiAction,
                onRequestAiTurn = onRequestGenerativeUiTurn,
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(
            me.rerere.rikkahub.ui.components.a2ui.LocalA2uiEnvironment provides a2uiEnvironment,
        ) {
            if (showAssistantBubbles) {
                AssistantBubbleStack(
                    group = group,
                    assistant = assistant,
                    loading = loading,
                    maxWidth = maxWidth,
                    onBubbleClick = handleBubbleClick,
                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                    onCitationClick = onCitationClick,
                    onGenerativeUiAction = onGenerativeUiAction,
                )
            } else {
                AttachmentRow(
                    attachments = attachments,
                    alignEnd = false,
                )

                val renderedUiCallIds = remember(group.generativeUiSignature()) {
                    group.filteredNodes
                        .flatMap { it.currentMessage.parts }
                        .filterIsInstance<UIMessagePart.ToolResult>()
                        .filter { it.metadata?.containsKey(me.rerere.rikkahub.data.ai.a2ui.A2UI_SURFACE_METADATA_KEY) == true }
                        .map { it.toolCallId }
                        .toSet()
                }
                val lastTextPart = allTextBubbles.lastOrNull()?.second

                group.filteredNodes.forEach { node ->
                    node.currentMessage.parts.forEach { part ->
                        when (part) {
                            is UIMessagePart.Text -> {
                                if (part.text.isBlank()) return@forEach
                                val isLastText = part === lastTextPart
                                val displayContent = remember(part.text, assistant) {
                                    part.text.trimStart()
                                        .replaceRegexes(
                                            assistant = assistant,
                                            scope = AssistantAffectScope.ASSISTANT,
                                            visual = true,
                                        )
                                }
                                MarkdownBlock(
                                    workspaceId = assistant?.workspaceId?.toString(),
                                    content = displayContent,
                                    paragraphSpacing = 12.dp,
                                    streamingTextReveal = loading && isLastText,
                                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                                    onClickCitation = { id -> onCitationClick(id) },
                                    modifier = Modifier
                                        .clickable { handleBubbleClick() }
                                        .then(
                                            if (loading && isLastText) {
                                                Modifier.avatarTarget(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.Target.StreamingText)
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                            is UIMessagePart.ToolResult -> {
                                val surface = remember(part.toolCallId, part.metadata) {
                                    me.rerere.rikkahub.data.ai.a2ui.extractA2uiSurface(part)
                                }
                                if (surface != null) {
                                    me.rerere.rikkahub.ui.components.a2ui.A2uiSurfaceCard(
                                        initialSurface = surface,
                                        workspaceId = assistant?.workspaceId?.toString(),
                                        onSendMessage = onGenerativeUiAction,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                    )
                                }
                            }
                            is UIMessagePart.ToolCall -> {
                                if (part.toolName == me.rerere.rikkahub.data.ai.a2ui.RENDER_UI_TOOL_NAME &&
                                    part.toolCallId !in renderedUiCallIds
                                ) {
                                    var lastStreamingSurface by remember(part.toolCallId) {
                                        mutableStateOf<me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceState?>(null)
                                    }
                                    val parsed = remember(part.toolCallId, part.arguments, loading) {
                                        me.rerere.rikkahub.data.ai.a2ui.extractA2uiSurfaceFromToolCall(
                                            part,
                                            allowStreaming = loading,
                                        )
                                    }
                                    val activeSurface = parsed ?: if (loading) lastStreamingSurface else null
                                    if (loading && parsed != null && parsed.isRenderable) {
                                        androidx.compose.runtime.SideEffect {
                                            lastStreamingSurface = parsed
                                        }
                                    }
                                    if (activeSurface != null) {
                                        me.rerere.rikkahub.ui.components.a2ui.A2uiSurfaceCard(
                                            initialSurface = activeSurface,
                                            workspaceId = assistant?.workspaceId?.toString(),
                                            onSendMessage = onGenerativeUiAction,
                                            isStreaming = loading,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                        )
                                    } else if (loading) {
                                        val (title, subtitle) = remember(part.arguments) {
                                            me.rerere.rikkahub.data.ai.a2ui.A2uiPayloadParser.extractStreamingHeader(part.arguments)
                                        }
                                        me.rerere.rikkahub.ui.components.a2ui.A2uiStreamingPlaceholderCard(
                                            title = title,
                                            subtitle = subtitle,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
        
        // Token statistics - combined for all messages in group
        if (showTokenUsage && group.combinedUsage != null && !loading) {
            TokenStatisticsInline(
                usage = group.combinedUsage!!,
                generationDurationMs = group.combinedGenerationDurationMs,
                modifier = Modifier
            )
        }
        
        // Action buttons
        val showActions = !loading && (isLastTurn || actionsExpanded)
        
        // Same motion as the fixed settings sections: one tween for height + alpha that
        // reaches exactly zero, and the column takes its gap down with it (no end snap).
        me.rerere.rikkahub.ui.motion.ExpandableContent(visible = showActions) {
            ChatMessageActionButtons(
                message = group.actionTargetNode.currentMessage,
                onRegenerate = onRegenerate,
                node = group.nodeWithMostVersions,
                onUpdate = onUpdate,
                showRegenerate = showRegenerate,
                onOpenActionSheet = onOpenActionSheet,
                onEditLorebookEntry = onEditLorebookEntry,
                onModeClick = onModeClick,
                onMemoryClick = onMemoryClick,
                ttsProviderOverride = ttsProviderOverride,
                speechText = group.visibleAssistantSpeechText(),
            )
        }
    }
}

private sealed interface AssistantStackSlot {
    data class Text(val markdown: String, val streaming: Boolean) : AssistantStackSlot
    data class Picture(val attachment: RenderableAttachment.Image) : AssistantStackSlot
    data class File(val attachment: RenderableAttachment.File) : AssistantStackSlot
    data class Missing(val attachment: RenderableAttachment.Placeholder) : AssistantStackSlot
    data class GenerativeUi(
        val key: String,
        val surface: me.rerere.rikkahub.data.ai.a2ui.A2uiSurfaceState,
        val streaming: Boolean = false,
    ) : AssistantStackSlot
    data class GenerativeUiLoading(
        val key: String,
        val title: String?,
        val subtitle: String?,
    ) : AssistantStackSlot
}

/**
 * One assistant turn, drawn as a stack of grouped bubbles: prose, then each
 * attachment, code block, image, table, or A2UI generative surface as its own bubble.
 * The parts stay one message.
 */
@Composable
private fun AssistantBubbleStack(
    group: MessageTurnGroup,
    assistant: me.rerere.rikkahub.data.model.Assistant?,
    loading: Boolean,
    maxWidth: androidx.compose.ui.unit.Dp,
    onBubbleClick: () -> Unit,
    onExpandedStreamingCodeBlockChanged: (() -> Unit)?,
    onCitationClick: (String) -> Unit,
    onGenerativeUiAction: (String) -> Unit = {},
) {
    val settings = LocalSettings.current
    val context = LocalContext.current
    val defaultVideoLabel = stringResource(R.string.chat_message_attachment_video)
    val defaultAudioLabel = stringResource(R.string.chat_message_attachment_audio)
    val haptics = rememberPremiumHaptics()
    var pendingStackFile by remember { mutableStateOf<ResolvedLocalFile?>(null) }
    val slots = remember(
        group.attachmentsSignature(),
        group.generativeUiSignature(),
        group.filteredNodes.map { it.currentMessage.parts.filterIsInstance<UIMessagePart.Text>().joinToString { part -> part.text } },
        assistant,
        loading,
        defaultVideoLabel,
        defaultAudioLabel,
    ) {
        buildAssistantStackSlots(
            context = context,
            group = group,
            assistant = assistant,
            loading = loading,
            fallbackVideoLabel = defaultVideoLabel,
            fallbackAudioLabel = defaultAudioLabel,
        )
    }
    val runCounts = slots.map { slot ->
        when (slot) {
            is AssistantStackSlot.Text -> markdownBubbleRunCount(slot.markdown)
            else -> 1
        }
    }
    val total = runCounts.sum()
    if (total == 0) return
    var cursor = 0
    slots.forEachIndexed { index, slot ->
        val count = runCounts[index]
        val leadingCount = cursor
        when (slot) {
            is AssistantStackSlot.Text -> {
                MarkdownBlock(
                    workspaceId = assistant?.workspaceId?.toString(),
                    content = slot.markdown,
                    paragraphSpacing = 12.dp,
                    streamingTextReveal = slot.streaming,
                    onExpandedStreamingCodeBlockChanged = onExpandedStreamingCodeBlockChanged,
                    onClickCitation = onCitationClick,
                    splitIntoMessageBubbles = true,
                    bubbleLeadingCount = leadingCount,
                    bubbleTotalCount = total,
                    onBubbleClick = onBubbleClick,
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .then(if (slot.streaming) Modifier.avatarTarget(me.rerere.rikkahub.ui.components.avatar.animated.AvatarStage.Target.StreamingText) else Modifier),
                )
            }
            is AssistantStackSlot.GenerativeUi -> {
                GroupedMessageBubble(
                    position = getBubblePosition(cursor, total),
                    role = BubbleRole.ASSISTANT,
                    contentPaddingHorizontal = 0.dp,
                    contentPaddingVertical = 0.dp,
                    modifier = Modifier.widthIn(max = maxWidth),
                ) {
                    me.rerere.rikkahub.ui.components.a2ui.A2uiSurfaceCard(
                        initialSurface = slot.surface,
                        workspaceId = assistant?.workspaceId?.toString(),
                        onSendMessage = onGenerativeUiAction,
                        isStreaming = slot.streaming,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            is AssistantStackSlot.GenerativeUiLoading -> {
                GroupedMessageBubble(
                    position = getBubblePosition(cursor, total),
                    role = BubbleRole.ASSISTANT,
                    contentPaddingHorizontal = 0.dp,
                    contentPaddingVertical = 0.dp,
                    modifier = Modifier.widthIn(max = maxWidth),
                ) {
                    me.rerere.rikkahub.ui.components.a2ui.A2uiStreamingPlaceholderCard(
                        title = slot.title,
                        subtitle = slot.subtitle,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            is AssistantStackSlot.Picture -> {
                val archivedModifier = if (slot.attachment.archived) {
                    Modifier.graphicsLayer(alpha = 0.72f)
                } else {
                    Modifier
                }
                GroupedMessageBubble(
                    position = getBubblePosition(cursor, total),
                    role = BubbleRole.ASSISTANT,
                    contentPaddingHorizontal = 0.dp,
                    contentPaddingVertical = 0.dp,
                    modifier = Modifier.widthIn(max = maxWidth),
                ) {
                    ZoomableAsyncImage(
                        model = slot.attachment.url,
                        contentDescription = slot.attachment.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .then(
                                run {
                                    val shape = LocalMessageBubbleShape.current
                                    val bubbleColor = LocalMessageBubbleColor.current
                                    if (shape != null && bubbleColor != null) {
                                        Modifier.chatImageOutline(shape, bubbleColor)
                                    } else if (shape != null) {
                                        Modifier.clip(shape)
                                    } else {
                                        Modifier
                                    }
                                }
                            )
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .then(archivedModifier),
                    )
                }
            }
            is AssistantStackSlot.File -> {
                GroupedMessageBubble(
                    position = getBubblePosition(cursor, total),
                    role = BubbleRole.ASSISTANT,
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .graphicsLayer(alpha = if (slot.attachment.archived) 0.72f else 1f),
                    onClick = {
                        if (slot.attachment.url.isNotBlank()) {
                            haptics.perform(HapticPattern.Pop)
                            val resolved = context.resolveLocalFileTarget(
                                target = slot.attachment.url,
                                displayNameHint = slot.attachment.fileName,
                                mimeHint = slot.attachment.mimeType,
                            )
                            if (resolved != null) {
                                pendingStackFile = resolved
                            } else {
                                context.openAttachmentUri(
                                    uri = slot.attachment.url.toUri(),
                                    mimeType = slot.attachment.mimeType,
                                )
                            }
                        } else {
                            onBubbleClick()
                        }
                    },
                ) {
                    Text(
                        text = if (slot.attachment.archived && slot.attachment.url.isBlank()) {
                            "${slot.attachment.fileName} (archived)"
                        } else {
                            slot.attachment.fileName
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            is AssistantStackSlot.Missing -> {
                GroupedMessageBubble(
                    position = getBubblePosition(cursor, total),
                    role = BubbleRole.ASSISTANT,
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .graphicsLayer(alpha = 0.72f),
                    onClick = onBubbleClick,
                ) {
                    Text(
                        text = slot.attachment.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        cursor += count
    }


    pendingStackFile?.let { file ->
        FileActionBottomSheet(
            file = file,
            onDismissRequest = { pendingStackFile = null },
        )
    }

}

private fun MessageTurnGroup.generativeUiSignature(): Long {
    var hash = 17L
    filteredNodes.forEach { node ->
        node.currentMessage.parts.forEach { part ->
            when (part) {
                is UIMessagePart.ToolCall -> if (part.toolName == me.rerere.rikkahub.data.ai.a2ui.RENDER_UI_TOOL_NAME) {
                    hash = hash * 31L + part.toolCallId.hashCode() + part.arguments.length
                }
                is UIMessagePart.ToolResult -> if (part.metadata?.containsKey(me.rerere.rikkahub.data.ai.a2ui.A2UI_SURFACE_METADATA_KEY) == true) {
                    hash = hash * 31L + part.toolCallId.hashCode() + 97L
                }
                else -> Unit
            }
        }
    }
    return hash
}

private fun buildAssistantStackSlots(
    context: Context,
    group: MessageTurnGroup,
    assistant: me.rerere.rikkahub.data.model.Assistant?,
    loading: Boolean,
    fallbackVideoLabel: String,
    fallbackAudioLabel: String,
): List<AssistantStackSlot> {
    val textParts = group.filteredNodes.flatMap { node ->
        node.currentMessage.parts.filterIsInstance<UIMessagePart.Text>().filter { it.text.isNotBlank() }
    }
    val lastText = textParts.lastOrNull()
    val renderedUiCallIds = group.filteredNodes
        .flatMap { it.currentMessage.parts }
        .filterIsInstance<UIMessagePart.ToolResult>()
        .filter { it.metadata?.containsKey(me.rerere.rikkahub.data.ai.a2ui.A2UI_SURFACE_METADATA_KEY) == true }
        .map { it.toolCallId }
        .toSet()

    return buildList {
        group.filteredNodes.forEach { node ->
            node.currentMessage.parts.forEach { part ->
                when (part) {
                    is UIMessagePart.Text -> {
                        if (part.text.isBlank()) return@forEach
                        val markdown = part.text.trimStart()
                            .replaceRegexes(
                                assistant = assistant,
                                scope = AssistantAffectScope.ASSISTANT,
                                visual = true,
                            )
                        if (markdown.isNotBlank()) {
                            add(
                                AssistantStackSlot.Text(
                                    markdown = markdown,
                                    streaming = loading && part === lastText,
                                )
                            )
                        }
                    }
                    is UIMessagePart.ToolResult -> {
                        val surface = me.rerere.rikkahub.data.ai.a2ui.extractA2uiSurface(part)
                        if (surface != null) {
                            add(AssistantStackSlot.GenerativeUi(key = part.toolCallId, surface = surface))
                        }
                    }
                    is UIMessagePart.ToolCall -> {
                        if (part.toolName == me.rerere.rikkahub.data.ai.a2ui.RENDER_UI_TOOL_NAME &&
                            part.toolCallId !in renderedUiCallIds
                        ) {
                            val parsed = me.rerere.rikkahub.data.ai.a2ui.extractA2uiSurfaceFromToolCall(
                                part,
                                allowStreaming = loading,
                            )
                            if (parsed != null) {
                                add(
                                    AssistantStackSlot.GenerativeUi(
                                        key = part.toolCallId,
                                        surface = parsed,
                                        streaming = loading,
                                    )
                                )
                            } else if (loading) {
                                val (title, subtitle) = me.rerere.rikkahub.data.ai.a2ui.A2uiPayloadParser.extractStreamingHeader(part.arguments)
                                add(
                                    AssistantStackSlot.GenerativeUiLoading(
                                        key = part.toolCallId,
                                        title = title,
                                        subtitle = subtitle,
                                    )
                                )
                            }
                        }
                    }
                    else -> {
                        collectRenderableAttachments(
                            context = context,
                            parts = listOf(part),
                            fallbackVideoLabel = fallbackVideoLabel,
                            fallbackAudioLabel = fallbackAudioLabel,
                        ).forEach { attachment ->
                            when (attachment) {
                                is RenderableAttachment.Image -> add(AssistantStackSlot.Picture(attachment))
                                is RenderableAttachment.File -> add(AssistantStackSlot.File(attachment))
                                is RenderableAttachment.Placeholder -> add(AssistantStackSlot.Missing(attachment))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Inline token statistics display.
 */
@Composable
private fun TokenStatisticsInline(
    usage: TokenUsage,
    generationDurationMs: Long?,
    modifier: Modifier = Modifier
) {
    val grayColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val promptTokensText = stringResource(R.string.chat_message_tokens, usage.promptTokens.formatNumber())
    val cachedTokensText = if (usage.cachedTokens > 0) {
        stringResource(R.string.chat_message_cached, usage.cachedTokens.formatNumber())
    } else {
        null
    }
    val completionTokensText = stringResource(
        R.string.chat_message_tokens,
        usage.completionTokens.formatNumber()
    )
    
    // Calculate tokens per second
    val tokensPerSecond: Float? = generationDurationMs?.let { durationMs ->
        if (durationMs > 0) {
            (usage.completionTokens / (durationMs / 1000.0)).toFloat()
        } else null
    }
    
    Row(
        modifier = modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sent tokens
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = stringResource(R.string.chat_message_sent),
                modifier = Modifier.size(14.dp),
                tint = grayColor
            )
            Text(
                text = buildString {
                    append(promptTokensText)
                    if (cachedTokensText != null) {
                        append(" ")
                        append(cachedTokensText)
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = grayColor
            )
        }
        
        // Received tokens
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = stringResource(R.string.chat_message_received),
                modifier = Modifier.size(14.dp),
                tint = grayColor
            )
            Text(
                text = completionTokensText,
                style = MaterialTheme.typography.labelSmall,
                color = grayColor
            )
        }
        
        // Tokens per second
        if (tokensPerSecond != null && tokensPerSecond > 0) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = stringResource(R.string.chat_message_speed),
                    modifier = Modifier.size(14.dp),
                    tint = grayColor
                )
                Text(
                    text = stringResource(R.string.chat_message_tokens_per_second, tokensPerSecond),
                    style = MaterialTheme.typography.labelSmall,
                    color = grayColor
                )
            }
        }
    }
}


/**
 * Shared assistant turn header for every layout (bubbles on or off):
 * [avatar] [name above the activity pill]. The avatar always sits left of the pill.
 */
@Composable
internal fun AssistantTurnHeader(
    showIcon: Boolean,
    avatarVisible: Boolean,
    avatarName: String,
    avatarValue: Avatar,
    loading: Boolean,
    showModelName: Boolean,
    nameAlpha: Float,
    pill: (@Composable () -> Unit)?,
    /** Harness only: freeze the avatar slot at this progress. */
    avatarProgressOverride: Float? = null,
    showGroupSenderLabel: Boolean = false,
    groupFallbackAssistant: Assistant? = null,
    groupFallbackMembers: List<Assistant> = emptyList(),
) {
    // Group chats always render [member avatar] [member name] (+ optional pill) above every bubble.
    if (showGroupSenderLabel) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 2.dp),
        ) {
            if (groupFallbackAssistant != null) {
                me.rerere.rikkahub.ui.components.ui.GroupAvatar(
                    group = groupFallbackAssistant,
                    members = groupFallbackMembers,
                    size = 28.dp,
                )
            } else {
                UIAvatar(
                    name = avatarName,
                    modifier = Modifier.size(28.dp),
                    value = avatarValue,
                    loading = loading,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = avatarName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                pill?.invoke()
            }
        }
        return
    }

    // No name label above assistant replies: just [avatar] [pill]. ([showModelName] /
    // [nameAlpha] are kept for callers but no longer draw a label.)
    if (!showIcon && pill == null) return
    // The name always starts at the message's left edge (same as turns without an
    // avatar), so nothing above the text shifts sideways between turns. The avatar
    // sits directly left of the pill, centred on it; without a pill, centred on the
    // name. Its slot eases open/closed, so only the pill/name glides, never jumps.
    val avatar: @Composable () -> Unit = {
        if (showIcon) {
            AssistantAvatarSlot(visible = avatarVisible, progressOverride = avatarProgressOverride) {
                UIAvatar(
                    name = avatarName,
                    modifier = Modifier.size(AssistantAvatarSize),
                    value = avatarValue,
                    loading = loading,
                )
            }
        }
    }
    // Keep avatar() in a single composition slot whether or not the activity pill is present,
    // so reasoning/tool pills appearing or disappearing never destroy and reset AnimatedMarkAvatar.
    Row(verticalAlignment = if (pill != null) Alignment.Top else Alignment.CenterVertically) {
        avatar()
        pill?.invoke()
    }
}

private val AssistantAvatarSize = 36.dp
private val AssistantAvatarGap = 4.dp

/**
 * Avatar that fades and scales away while its layout space (width + height) eases
 * closed, and comes back the same way. First composition shows the current state
 * without animating, so older turns simply appear without an avatar.
 */
@Composable
internal fun AssistantAvatarSlot(
    visible: Boolean,
    progressOverride: Float? = null,
    content: @Composable () -> Unit,
) {
    val animated by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "assistantAvatarSlot",
    )
    val progress = progressOverride ?: animated
    if (progress <= 0.001f && (progressOverride != null || !visible)) return
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.layout { measurable, _ ->
            val side = AssistantAvatarSize.roundToPx()
            val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(side, side))
            val w = ((AssistantAvatarSize + AssistantAvatarGap).toPx() * progress).toInt()
            val h = (side * progress).toInt()
            layout(w, h) {
                placeable.placeWithLayer(0, (h - side) / 2) {
                    val s = 0.35f + 0.65f * progress
                    scaleX = s
                    scaleY = s
                    alpha = progress
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                }
            }
        }
    ) { content() }
}
