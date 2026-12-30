package me.rerere.locallm.litert

import android.content.Context
import kotlinx.coroutines.flow.Flow
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.Provider
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.coalesceConsecutiveToolMessages
import me.rerere.common.inference.LocalInferenceManager
import me.rerere.locallm.LiteRtRuntime
import me.rerere.locallm.LocalModelStore
import me.rerere.locallm.LiteRtEmbedder
import me.rerere.locallm.LOCAL_MODEL_DISABLED

/** Legacy serialized provider compatibility; all inference fails closed. */
class LiteRtProvider(
    @Suppress("unused") private val context: Context,
    @Suppress("unused") private val runtime: LiteRtRuntime,
    @Suppress("unused") private val store: LocalModelStore,
    @Suppress("unused") private val embedder: LiteRtEmbedder,
    @Suppress("unused") private val inferenceManager: LocalInferenceManager,
) : Provider<ProviderSetting.LiteRtLocal> {
    override val supportsEmbeddings: Boolean = false
    override suspend fun listModels(providerSetting: ProviderSetting.LiteRtLocal): List<Model> = emptyList()

    override suspend fun generateText(providerSetting: ProviderSetting.LiteRtLocal, messages: List<UIMessage>, params: TextGenerationParams): MessageChunk =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)
    override suspend fun streamText(providerSetting: ProviderSetting.LiteRtLocal, messages: List<UIMessage>, params: TextGenerationParams): Flow<MessageChunk> =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)
    override suspend fun generateImage(providerSetting: ProviderSetting, params: me.rerere.ai.provider.ImageGenerationParams): me.rerere.ai.ui.ImageGenerationResult =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)
    override suspend fun createEmbedding(providerSetting: ProviderSetting.LiteRtLocal, input: List<String>, model: Model): List<List<Float>> =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)
    companion object { const val NAME = "litert_local" }
}

internal data class PreparedLiteRtMessages(
    val messages: List<UIMessage>,
    val sendable: UIMessage,
)

/**
 * LiteRT-LM 0.11 renders media placeholders from ConversationConfig.initialMessages, but its first
 * send only supplies media bytes from the newly sent message. Keeping an image or audio part in
 * history therefore fails natively with "Provided less ... than expected in the prompt".
 *
 * Preserve the historical roles/text, replace historical media with an explanatory marker, and
 * attach that media to the live user/model message where LiteRT can actually consume its bytes.
 */
internal fun prepareLiteRtConversationMessages(
    messages: List<UIMessage>,
    supportsImage: Boolean,
    supportsAudio: Boolean,
): PreparedLiteRtMessages {
    val coalescedMessages = messages.coalesceConsecutiveToolMessages()
    val sendableIndex = coalescedMessages.indexOfLast { it.role != MessageRole.SYSTEM }
    require(sendableIndex >= 0) { "no_message_to_send" }
    val canCarryHistoricalMedia = coalescedMessages[sendableIndex].role == MessageRole.USER ||
        coalescedMessages[sendableIndex].role == MessageRole.ASSISTANT

    val historicalMedia = mutableListOf<Pair<MessageRole, UIMessagePart>>()
    val sanitized = coalescedMessages.mapIndexed { index, message ->
        if (index == sendableIndex) return@mapIndexed message

        val parts = buildList {
            message.parts.forEach { part ->
                val move = when (part) {
                    is UIMessagePart.Image -> supportsImage
                    is UIMessagePart.Audio -> supportsAudio
                    else -> false
                }
                if (move) {
                    historicalMedia += message.role to part
                    add(
                        UIMessagePart.Text(
                            historicalMediaMarker(message.role, part, canCarryHistoricalMedia)
                        )
                    )
                } else {
                    add(part)
                }
            }
        }
        message.copy(parts = parts)
    }.toMutableList()

    val originalSendable = sanitized[sendableIndex]
    val sendable = if (historicalMedia.isNotEmpty() && canCarryHistoricalMedia) {
        originalSendable.copy(
            parts = buildList {
                add(UIMessagePart.Text("[Earlier conversation media reattached for local inference]"))
                historicalMedia.forEach { (role, part) ->
                    add(UIMessagePart.Text(historicalMediaLabel(role, part)))
                    add(part)
                }
                add(UIMessagePart.Text("[Current message]"))
                addAll(originalSendable.parts)
            }
        )
    } else {
        originalSendable
    }
    sanitized[sendableIndex] = sendable

    return PreparedLiteRtMessages(messages = sanitized, sendable = sendable)
}

private fun historicalMediaMarker(
    role: MessageRole,
    part: UIMessagePart,
    reattached: Boolean,
): String = if (reattached) {
    "[Earlier ${role.name.lowercase()} ${mediaKind(part)} is reattached with the current message.]"
} else {
    "[Earlier ${role.name.lowercase()} ${mediaKind(part)} is unavailable during this tool turn.]"
}

private fun historicalMediaLabel(role: MessageRole, part: UIMessagePart): String =
    "[Earlier ${role.name.lowercase()} ${mediaKind(part)}]"

private fun mediaKind(part: UIMessagePart): String = when (part) {
    is UIMessagePart.Image -> "image"
    is UIMessagePart.Audio -> "audio"
    else -> "media"
}

internal fun splitThink(raw: String): Pair<String, String> {
    if (!raw.contains("<think>")) return "" to raw
    val reasoning = StringBuilder()
    val text = StringBuilder()
    var i = 0
    var inThink = false
    while (i < raw.length) {
        if (!inThink && raw.startsWith("<think>", i)) {
            inThink = true
            i += "<think>".length
            continue
        }
        if (inThink && raw.startsWith("</think>", i)) {
            inThink = false
            i += "</think>".length
            continue
        }
        if (inThink) reasoning.append(raw[i]) else text.append(raw[i])
        i++
    }
    return reasoning.toString().trim() to text.toString().trimStart()
}
