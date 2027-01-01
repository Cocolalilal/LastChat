package me.rerere.rikkahub.data.ai.transformers

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.groupSenderId
import kotlin.uuid.Uuid

/**
 * Formats conversation history in group chats so each replying member can see who said what
 * as `Name: message` lines, while preserving all non-text parts (images, documents, audio, video)
 * so attachments remain visible to every member.
 */
class GroupChatInputTransformer(
    private val senderNameLookup: (Uuid) -> String?,
    private val userLabel: String = DEFAULT_GROUP_USER_LABEL,
) : InputMessageTransformer {
    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> {
        return formatGroupHistoryMessages(
            messages = messages,
            senderNameLookup = senderNameLookup,
            userLabel = userLabel,
        )
    }

    companion object {
        const val DEFAULT_GROUP_USER_LABEL = "User"
        const val DEFAULT_ASSISTANT_LABEL = "Assistant"
    }
}

fun formatGroupHistoryMessages(
    messages: List<UIMessage>,
    senderNameLookup: (Uuid) -> String?,
    userLabel: String = GroupChatInputTransformer.DEFAULT_GROUP_USER_LABEL,
): List<UIMessage> {
    return messages.map { message ->
        formatGroupHistoryMessage(
            message = message,
            senderNameLookup = senderNameLookup,
            userLabel = userLabel,
        )
    }
}

fun formatGroupHistoryMessage(
    message: UIMessage,
    senderNameLookup: (Uuid) -> String?,
    userLabel: String = GroupChatInputTransformer.DEFAULT_GROUP_USER_LABEL,
): UIMessage {
    val speakerLabel = when (message.role) {
        MessageRole.USER -> userLabel
        MessageRole.ASSISTANT -> {
            val senderId = message.groupSenderId() ?: return message
            senderNameLookup(senderId)?.trim()?.takeIf { it.isNotBlank() }
                ?: GroupChatInputTransformer.DEFAULT_ASSISTANT_LABEL
        }
        else -> return message
    }

    val prefix = "$speakerLabel: "
    val firstTextIndex = message.parts.indexOfFirst { it is UIMessagePart.Text && it.text.isNotBlank() }
        .takeIf { it >= 0 }
        ?: message.parts.indexOfFirst { it is UIMessagePart.Text }

    if (firstTextIndex < 0) {
        // Attachment-only message: prepend a text label so the speaker knows who sent the attachment
        // without stripping or altering any media parts.
        if (message.parts.isEmpty()) return message
        return message.copy(parts = listOf(UIMessagePart.Text(text = "$speakerLabel:")) + message.parts)
    }

    val targetPart = message.parts[firstTextIndex] as UIMessagePart.Text
    if (targetPart.text.startsWith(prefix)) {
        return message
    }

    val updatedParts = message.parts.toMutableList()
    updatedParts[firstTextIndex] = targetPart.copy(text = "$prefix${targetPart.text}")
    return message.copy(parts = updatedParts)
}

/**
 * Renders a group conversation into a flat `Name: message` transcript string for the Host Model.
 */
fun formatGroupTranscript(
    messages: List<UIMessage>,
    senderNameLookup: (Uuid) -> String?,
    userLabel: String = GroupChatInputTransformer.DEFAULT_GROUP_USER_LABEL,
    maxMessages: Int = 30,
): String {
    return messages
        .asSequence()
        .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
        .toList()
        .takeLast(maxMessages)
        .mapNotNull { message ->
            val label = when (message.role) {
                MessageRole.USER -> userLabel
                MessageRole.ASSISTANT -> {
                    val senderId = message.groupSenderId()
                    senderId?.let(senderNameLookup)?.trim()?.takeIf { it.isNotBlank() }
                        ?: GroupChatInputTransformer.DEFAULT_ASSISTANT_LABEL
                }
                else -> return@mapNotNull null
            }
            val digest = message.toSummarizableDigest(maxPartLength = 1200).trim()
            if (digest.isBlank()) null else "$label: $digest"
        }
        .joinToString(separator = "\n")
}
