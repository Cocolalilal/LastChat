package me.rerere.rikkahub.data.ai.tools

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.repository.ConversationRepository
import kotlin.uuid.Uuid

internal const val FETCH_TURN_TOOL_NAME = "fetch_turn"
internal const val FETCH_RANGE_TOOL_NAME = "fetch_range"
internal const val LIST_CONVERSATIONS_TOOL_NAME = "list_conversations"
internal const val DEFAULT_PAGE_LIMIT = 10
internal const val MAX_PAGE_LIMIT = 25
internal const val MAX_FETCH_WINDOW = 5
internal const val MAX_FETCH_MESSAGES = 10
internal const val MAX_FETCH_CONTENT_CHARS = 2_000

internal fun conversationToolError(message: String): JsonObject = buildJsonObject {
    put("ok", false)
    put("error", message)
}

internal suspend fun resolveAssistantConversationWithPosition(
    assistantId: String,
    convId: String,
    conversationRepo: ConversationRepository,
): Pair<Int, Conversation>? {
    val assistantUuid = runCatching { Uuid.parse(assistantId) }.getOrNull() ?: return null
    val conversations = withContext(Dispatchers.IO) {
        conversationRepo.getConversationsOfAssistant(assistantUuid).first()
    }
    val idx = conversations.indexOfFirst { it.id.toString() == convId }
    if (idx < 0) return null
    return idx to conversations[idx]
}

internal data class CappedMessageSlice(
    val items: List<JsonObject>,
    val capped: Boolean,
    val droppedCount: Int,
    val contentTruncated: Boolean,
)

internal fun buildCappedMessageSlice(
    indexedMessages: List<Pair<Int, UIMessage>>,
    maxMessages: Int = MAX_FETCH_MESSAGES,
    maxContentChars: Int = MAX_FETCH_CONTENT_CHARS,
): CappedMessageSlice {
    val items = mutableListOf<JsonObject>()
    var contentCharsUsed = 0
    var capped = false
    var contentTruncated = false

    for ((turnNo, msg) in indexedMessages) {
        if (items.size >= maxMessages) {
            capped = true
            break
        }
        val rawContent = msg.toText()
        if (contentCharsUsed + rawContent.length > maxContentChars) {
            capped = true
            if (items.isEmpty()) {
                val truncatedContent = rawContent.take(maxContentChars)
                contentTruncated = true
                contentCharsUsed += truncatedContent.length
                items.add(
                    buildJsonObject {
                        put("role", msg.role.name.lowercase())
                        put("content", truncatedContent)
                        put("timestamp", msg.createdAt.toString())
                        put("turn_no", turnNo)
                        put("msg_id", msg.id.toString())
                    }
                )
            }
            break
        }
        contentCharsUsed += rawContent.length
        items.add(
            buildJsonObject {
                put("role", msg.role.name.lowercase())
                put("content", rawContent)
                put("timestamp", msg.createdAt.toString())
                put("turn_no", turnNo)
                put("msg_id", msg.id.toString())
            }
        )
    }

    val droppedCount = (indexedMessages.size - items.size).coerceAtLeast(0)
    return CappedMessageSlice(
        items = items,
        capped = capped || droppedCount > 0,
        droppedCount = droppedCount,
        contentTruncated = contentTruncated,
    )
}

internal fun buildFetchTurnTool(
    assistantId: String,
    conversationRepo: ConversationRepository,
): Tool = Tool(
    name = FETCH_TURN_TOOL_NAME,
    description = "Fetch a specific message (and optional surrounding window) from a past conversation by conv_id plus either msg_id or turn_no.",
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("conv_id") {
                    put("type", "string")
                    put("description", "Conversation UUID.")
                }
                putJsonObject("msg_id") {
                    put("type", "string")
                    put("description", "Message UUID. Supply exactly one of msg_id or turn_no.")
                }
                putJsonObject("turn_no") {
                    put("type", "integer")
                    put("description", "0-based turn number in the conversation. Supply exactly one of msg_id or turn_no.")
                }
                putJsonObject("window") {
                    put("type", "integer")
                    put("description", "Optional number of messages before and after the target to include (default 0, max $MAX_FETCH_WINDOW).")
                }
            },
            required = listOf("conv_id"),
        )
    },
    execute = { args ->
        val obj = args as? JsonObject ?: return@Tool conversationToolError("Expected JSON object arguments.")
        val convId = obj["conv_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: return@Tool conversationToolError("Missing required parameter 'conv_id'.")
        val msgId = obj["msg_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val turnNoEl = obj["turn_no"]
        val hasTurnNo = turnNoEl != null && turnNoEl !is JsonNull
        val turnNo = if (hasTurnNo) turnNoEl?.jsonPrimitive?.intOrNull else null

        if (hasTurnNo && turnNo == null) {
            return@Tool conversationToolError("Invalid 'turn_no': must be an integer.")
        }
        val hasMsgId = msgId != null
        if (hasMsgId == hasTurnNo) {
            return@Tool conversationToolError("Provide exactly one of 'msg_id' or 'turn_no' (not both and not neither).")
        }

        val window = (obj["window"]?.jsonPrimitive?.intOrNull ?: 0).coerceIn(0, MAX_FETCH_WINDOW)

        try {
            val resolved = resolveAssistantConversationWithPosition(assistantId, convId, conversationRepo)
                ?: return@Tool conversationToolError("conversation not found")
            val (convPosition, conversation) = resolved
            val messages = conversation.currentMessages

            val targetIndex = if (msgId != null) {
                messages.indexOfFirst { it.id.toString() == msgId }
            } else {
                val idx = turnNo!!
                if (idx in messages.indices) idx else -1
            }

            if (targetIndex < 0) {
                return@Tool conversationToolError("message not found")
            }

            val start = (targetIndex - window).coerceAtLeast(0)
            val end = (targetIndex + window).coerceAtMost(messages.lastIndex)
            val slice = (start..end).map { idx -> idx to messages[idx] }
            val capped = buildCappedMessageSlice(slice)

            buildJsonObject {
                put("ok", true)
                put("conv_id", conversation.id.toString())
                val title = conversation.title.trim().takeIf { it.isNotBlank() }
                if (title != null) put("conv_name", title) else put("conv_name", JsonNull)
                put("conv_position", convPosition)
                put("target_turn_no", targetIndex)
                put("window", window)
                putJsonArray("messages") {
                    capped.items.forEach { add(it) }
                }
                if (capped.capped) {
                    put("capped", true)
                    put("dropped_count", capped.droppedCount)
                    if (capped.contentTruncated) {
                        put("content_truncated", true)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            conversationToolError("fetch_turn failed: ${e.message ?: "unknown error"}")
        }
    }
)


internal fun buildFetchRangeTool(
    assistantId: String,
    conversationRepo: ConversationRepository,
): Tool = Tool(
    name = FETCH_RANGE_TOOL_NAME,
    description = "Fetch an inclusive range of turns [from_turn..to_turn] from a past conversation by conv_id.",
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("conv_id") {
                    put("type", "string")
                    put("description", "Conversation UUID.")
                }
                putJsonObject("from_turn") {
                    put("type", "integer")
                    put("description", "Inclusive starting 0-based turn number.")
                }
                putJsonObject("to_turn") {
                    put("type", "integer")
                    put("description", "Inclusive ending 0-based turn number.")
                }
            },
            required = listOf("conv_id", "from_turn", "to_turn"),
        )
    },
    execute = { args ->
        val obj = args as? JsonObject ?: return@Tool conversationToolError("Expected JSON object arguments.")
        val convId = obj["conv_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: return@Tool conversationToolError("Missing required parameter 'conv_id'.")
        val fromTurn = obj["from_turn"]?.jsonPrimitive?.intOrNull
            ?: return@Tool conversationToolError("Missing or invalid integer parameter 'from_turn'.")
        val toTurn = obj["to_turn"]?.jsonPrimitive?.intOrNull
            ?: return@Tool conversationToolError("Missing or invalid integer parameter 'to_turn'.")

        if (fromTurn > toTurn) {
            return@Tool conversationToolError("Invalid range: 'from_turn' ($fromTurn) must be <= 'to_turn' ($toTurn).")
        }
        if (fromTurn < 0) {
            return@Tool conversationToolError("Invalid range: 'from_turn' ($fromTurn) must be >= 0.")
        }

        try {
            val resolved = resolveAssistantConversationWithPosition(assistantId, convId, conversationRepo)
                ?: return@Tool conversationToolError("conversation not found")
            val (convPosition, conversation) = resolved
            val messages = conversation.currentMessages

            if (messages.isEmpty() || fromTurn > messages.lastIndex) {
                return@Tool conversationToolError("message not found")
            }

            val end = toTurn.coerceAtMost(messages.lastIndex)
            val slice = (fromTurn..end).map { idx -> idx to messages[idx] }
            val capped = buildCappedMessageSlice(slice)

            buildJsonObject {
                put("ok", true)
                put("conv_id", conversation.id.toString())
                val title = conversation.title.trim().takeIf { it.isNotBlank() }
                if (title != null) put("conv_name", title) else put("conv_name", JsonNull)
                put("conv_position", convPosition)
                put("from_turn", fromTurn)
                put("to_turn", end)
                putJsonArray("messages") {
                    capped.items.forEach { add(it) }
                }
                if (capped.capped) {
                    put("capped", true)
                    put("dropped_count", capped.droppedCount)
                    if (capped.contentTruncated) {
                        put("content_truncated", true)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            conversationToolError("fetch_range failed: ${e.message ?: "unknown error"}")
        }
    }
)


internal fun parseIsoDateBoundMs(raw: String, endOfDay: Boolean): Long? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    runCatching { return Instant.parse(trimmed).toEpochMilli() }
    val date = runCatching { LocalDate.parse(trimmed) }.getOrNull() ?: return null
    val zone = ZoneId.systemDefault()
    return if (endOfDay) {
        date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    } else {
        date.atStartOfDay(zone).toInstant().toEpochMilli()
    }
}

internal fun conversationFirstMessageEpochMs(conversation: Conversation): Long {
    val firstMsg = conversation.currentMessages.firstOrNull()
    return if (firstMsg != null) {
        firstMsg.createdAt.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
    } else {
        conversation.createAt.toEpochMilli()
    }
}

internal fun formatSliceLabel(total: Int, offset: Int, count: Int): String {
    if (total == 0 || count == 0) return "showing 0-0 of $total"
    val start = offset + 1
    val end = offset + count
    return "showing $start-$end of $total"
}

internal fun buildListConversationsTool(
    assistantId: String,
    conversationRepo: ConversationRepository,
): Tool = Tool(
    name = LIST_CONVERSATIONS_TOOL_NAME,
    description = "Browse this assistant's past conversations with pagination and optional date filtering (by first message timestamp). Returns metadata only, never message content.",
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("limit") {
                    put("type", "integer")
                    put("description", "Max conversations to return (default $DEFAULT_PAGE_LIMIT, max $MAX_PAGE_LIMIT).")
                }
                putJsonObject("offset") {
                    put("type", "integer")
                    put("description", "0-based pagination offset (default 0).")
                }
                putJsonObject("from_date") {
                    put("type", "string")
                    put("description", "Optional inclusive lower bound (YYYY-MM-DD or ISO-8601 instant) filtered on first message timestamp.")
                }
                putJsonObject("to_date") {
                    put("type", "string")
                    put("description", "Optional inclusive upper bound (YYYY-MM-DD or ISO-8601 instant) filtered on first message timestamp.")
                }
            },
            required = emptyList(),
        )
    },
    execute = { args ->
        val obj = args as? JsonObject ?: buildJsonObject {}
        val limit = (obj["limit"]?.jsonPrimitive?.intOrNull ?: DEFAULT_PAGE_LIMIT).coerceIn(1, MAX_PAGE_LIMIT)
        val offset = (obj["offset"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
        val rawFrom = obj["from_date"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val rawTo = obj["to_date"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }

        val fromMs = if (rawFrom != null) {
            parseIsoDateBoundMs(rawFrom, endOfDay = false)
                ?: return@Tool conversationToolError("Invalid 'from_date': expected YYYY-MM-DD or ISO-8601 timestamp.")
        } else null
        val toMs = if (rawTo != null) {
            parseIsoDateBoundMs(rawTo, endOfDay = true)
                ?: return@Tool conversationToolError("Invalid 'to_date': expected YYYY-MM-DD or ISO-8601 timestamp.")
        } else null

        if (fromMs != null && toMs != null && fromMs > toMs) {
            return@Tool conversationToolError("Invalid date range: 'from_date' must be <= 'to_date'.")
        }

        try {
            val assistantUuid = runCatching { Uuid.parse(assistantId) }.getOrNull()
                ?: return@Tool conversationToolError("Invalid assistant ID.")
            val allConversations = withContext(Dispatchers.IO) {
                conversationRepo.getConversationsOfAssistant(assistantUuid).first()
            }

            val indexedFiltered = allConversations.mapIndexedNotNull { pos, conv ->
                val firstMs = conversationFirstMessageEpochMs(conv)
                if (fromMs != null && firstMs < fromMs) return@mapIndexedNotNull null
                if (toMs != null && firstMs > toMs) return@mapIndexedNotNull null
                Triple(pos, conv, firstMs)
            }

            val total = indexedFiltered.size
            val page = indexedFiltered.drop(offset).take(limit)

            buildJsonObject {
                put("ok", true)
                put("total", total)
                put("offset", offset)
                put("limit", limit)
                put("showing", formatSliceLabel(total, offset, page.size))
                putJsonArray("conversations") {
                    for ((pos, conv, firstMs) in page) {
                        add(
                            buildJsonObject {
                                val title = conv.title.trim().takeIf { it.isNotBlank() }
                                if (title != null) put("name", title) else put("name", JsonNull)
                                put("conv_id", conv.id.toString())
                                put("position", pos)
                                put("created_at", Instant.ofEpochMilli(firstMs).toString())
                                put("message_count", conv.currentMessages.size)
                            }
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            conversationToolError("list_conversations failed: ${e.message ?: "unknown error"}")
        }
    }
)
