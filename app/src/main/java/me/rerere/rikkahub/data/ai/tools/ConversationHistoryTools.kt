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
import me.rerere.ai.ui.canonicalTurnNo
import me.rerere.ai.ui.currentVersionMessagesIncludingDeleted
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.repository.ConversationRepository
import kotlin.uuid.Uuid

internal const val FETCH_TURN_TOOL_NAME = "fetch_turn"
internal const val FETCH_RANGE_TOOL_NAME = "fetch_range"
internal const val LIST_CONVERSATIONS_TOOL_NAME = "list_conversations"
internal const val SEARCH_CONVERSATIONS_TOOL_NAME = "search_conversations"
internal const val DEFAULT_SNIPPET_TOKENS = 50
internal const val MAX_SNIPPET_TOKENS = 150
internal const val DEFAULT_PAGE_LIMIT = 10
internal const val MAX_PAGE_LIMIT = 25
internal const val MAX_FETCH_WINDOW = 5
internal const val MAX_FETCH_MESSAGES = 10
internal const val DEFAULT_FETCH_CONTENT_CHARS = 6_000
internal const val MAX_FETCH_CONTENT_CHARS = 20_000

internal fun conversationToolError(message: String): JsonObject = buildJsonObject {
    put("ok", false)
    put("error", message)
}

internal sealed interface ConversationLookupResult {
    data class Found(val position: Int, val conversation: Conversation) : ConversationLookupResult
    data object Deleted : ConversationLookupResult
    data object NotFound : ConversationLookupResult
}

internal suspend fun resolveAssistantConversationWithPosition(
    assistantId: String,
    convId: String,
    conversationRepo: ConversationRepository,
): ConversationLookupResult {
    val assistantUuid = runCatching { Uuid.parse(assistantId) }.getOrNull()
        ?: return ConversationLookupResult.NotFound
    val convUuid = runCatching { Uuid.parse(convId) }.getOrNull()
        ?: return ConversationLookupResult.NotFound
    val direct = withContext(Dispatchers.IO) {
        conversationRepo.getConversationById(convUuid)
    } ?: return ConversationLookupResult.NotFound
    if (direct.assistantId != assistantUuid) return ConversationLookupResult.NotFound
    if (direct.deletedAt != null) return ConversationLookupResult.Deleted

    val conversations = withContext(Dispatchers.IO) {
        conversationRepo.getConversationsOfAssistant(assistantUuid).first()
    }
    val idx = conversations.indexOfFirst { it.id == convUuid }
    if (idx < 0) return ConversationLookupResult.NotFound
    return ConversationLookupResult.Found(idx, conversations[idx])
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
    maxContentChars: Int = DEFAULT_FETCH_CONTENT_CHARS,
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
        val effectiveTurnNo = canonicalTurnNo(msg, turnNo)
        val rawContent = if (msg.deleted) {
            "this message was deleted at turn $effectiveTurnNo"
        } else {
            msg.toText()
        }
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
                        put("turn_no", effectiveTurnNo)
                        put("msg_id", msg.id.toString())
                        if (msg.deleted) put("deleted", true)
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
                put("turn_no", effectiveTurnNo)
                put("msg_id", msg.id.toString())
                if (msg.deleted) put("deleted", true)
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

internal data class TargetPrioritizedSlice(
    val items: List<JsonObject>,
    val capped: Boolean,
    val droppedCount: Int,
    val contentTruncated: Boolean,
    val targetExceedsBudget: Boolean,
    val targetChars: Int,
)

internal fun buildTargetPrioritizedMessageSlice(
    messages: List<UIMessage>,
    targetIndex: Int,
    window: Int,
    maxMessages: Int = MAX_FETCH_MESSAGES,
    maxContentChars: Int = DEFAULT_FETCH_CONTENT_CHARS,
): TargetPrioritizedSlice {
    val start = (targetIndex - window).coerceAtLeast(0)
    val end = (targetIndex + window).coerceAtMost(messages.lastIndex)
    val totalWindowCount = (end - start + 1).coerceAtLeast(1)

    fun renderMessage(idx: Int, contentOverride: String? = null): Pair<Int, JsonObject> {
        val msg = messages[idx]
        val effectiveTurnNo = canonicalTurnNo(msg, idx)
        val rawContent = if (msg.deleted) {
            "this message was deleted at turn $effectiveTurnNo"
        } else {
            msg.toText()
        }
        val finalContent = contentOverride ?: rawContent
        return idx to buildJsonObject {
            put("role", msg.role.name.lowercase())
            put("content", finalContent)
            put("timestamp", msg.createdAt.toString())
            put("turn_no", effectiveTurnNo)
            put("msg_id", msg.id.toString())
            if (msg.deleted) put("deleted", true)
        }
    }

    val targetMsg = messages[targetIndex]
    val targetTurnNo = canonicalTurnNo(targetMsg, targetIndex)
    val targetRawContent = if (targetMsg.deleted) {
        "this message was deleted at turn $targetTurnNo"
    } else {
        targetMsg.toText()
    }
    val targetChars = targetRawContent.length
    val targetExceedsBudget = targetChars > maxContentChars

    // 1. Target message is ALWAYS included, in full, regardless of budget.
    val selected = mutableListOf(renderMessage(targetIndex))
    var remainingChars = (maxContentChars - targetChars).coerceAtLeast(0)
    var capped = false
    var contentTruncated = false

    // 2. Window context added outward from target, nearest first: target-1, target+1, target-2, target+2, ...
    if (!targetExceedsBudget) {
        outer@ for (d in 1..window) {
            val candidates = listOf(targetIndex - d, targetIndex + d)
            for (candIdx in candidates) {
                if (candIdx !in start..end) continue
                if (selected.size >= maxMessages) {
                    capped = true
                    break@outer
                }
                val candMsg = messages[candIdx]
                val candTurnNo = canonicalTurnNo(candMsg, candIdx)
                val candContent = if (candMsg.deleted) {
                    "this message was deleted at turn $candTurnNo"
                } else {
                    candMsg.toText()
                }
                if (candContent.length <= remainingChars) {
                    selected.add(renderMessage(candIdx))
                    remainingChars -= candContent.length
                } else if (remainingChars > 0) {
                    selected.add(renderMessage(candIdx, contentOverride = candContent.take(remainingChars)))
                    contentTruncated = true
                    capped = true
                    remainingChars = 0
                    break@outer
                } else {
                    capped = true
                    break@outer
                }
            }
        }
    } else if (totalWindowCount > 1) {
        capped = true
    }

    // 3. Sort returned messages by list position before returning (turn_no kept as label).
    val sortedItems = selected.sortedBy { it.first }.map { it.second }
    val droppedCount = (totalWindowCount - sortedItems.size).coerceAtLeast(0)

    return TargetPrioritizedSlice(
        items = sortedItems,
        capped = capped || droppedCount > 0,
        droppedCount = droppedCount,
        contentTruncated = contentTruncated,
        targetExceedsBudget = targetExceedsBudget,
        targetChars = targetChars,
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
                putJsonObject("content_budget") {
                    put("type", "integer")
                    put("description", "Optional character budget for returned content (default $DEFAULT_FETCH_CONTENT_CHARS, max $MAX_FETCH_CONTENT_CHARS).")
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
        val contentBudget = (obj["content_budget"]?.jsonPrimitive?.intOrNull ?: DEFAULT_FETCH_CONTENT_CHARS)
            .coerceIn(1, MAX_FETCH_CONTENT_CHARS)

        try {
            val (convPosition, conversation) = when (
                val lookup = resolveAssistantConversationWithPosition(assistantId, convId, conversationRepo)
            ) {
                is ConversationLookupResult.Found -> lookup.position to lookup.conversation
                ConversationLookupResult.Deleted -> return@Tool conversationToolError("this conversation was deleted")
                ConversationLookupResult.NotFound -> return@Tool conversationToolError("conversation not found")
            }
            val messages = conversation.messageNodes.currentVersionMessagesIncludingDeleted()

            val targetIndex = if (msgId != null) {
                messages.indexOfFirst { it.id.toString() == msgId }
            } else {
                val requested = turnNo!!
                val byStoredTurn = messages.indexOfFirst { it.turnIndex == requested }
                if (byStoredTurn >= 0) {
                    byStoredTurn
                } else if (requested in messages.indices && messages[requested].turnIndex == null) {
                    requested
                } else {
                    -1
                }
            }

            if (targetIndex < 0) {
                return@Tool conversationToolError("message not found")
            }

            val targetMsg = messages[targetIndex]
            val targetTurnNo = canonicalTurnNo(targetMsg, targetIndex)
            if (targetMsg.deleted) {
                return@Tool conversationToolError("this message was deleted at turn $targetTurnNo")
            }

            val capped = buildTargetPrioritizedMessageSlice(
                messages = messages,
                targetIndex = targetIndex,
                window = window,
                maxContentChars = contentBudget,
            )

            buildJsonObject {
                put("ok", true)
                put("conv_id", conversation.id.toString())
                val title = conversation.title.trim().takeIf { it.isNotBlank() }
                if (title != null) put("conv_name", title) else put("conv_name", JsonNull)
                put("conv_position", convPosition)
                put("target_turn_no", targetTurnNo)
                put("window", window)
                putJsonArray("messages") {
                    capped.items.forEach { add(it) }
                }
                if (capped.targetExceedsBudget) {
                    put("target_exceeds_budget", true)
                    put("target_chars", capped.targetChars)
                }
                if (capped.capped) {
                    put("capped", true)
                    put("dropped_count", capped.droppedCount)
                }
                if (capped.contentTruncated) {
                    put("content_truncated", true)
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
                putJsonObject("content_budget") {
                    put("type", "integer")
                    put("description", "Optional character budget for returned content (default $DEFAULT_FETCH_CONTENT_CHARS, max $MAX_FETCH_CONTENT_CHARS).")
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
            val (convPosition, conversation) = when (
                val lookup = resolveAssistantConversationWithPosition(assistantId, convId, conversationRepo)
            ) {
                is ConversationLookupResult.Found -> lookup.position to lookup.conversation
                ConversationLookupResult.Deleted -> return@Tool conversationToolError("this conversation was deleted")
                ConversationLookupResult.NotFound -> return@Tool conversationToolError("conversation not found")
            }
            val messages = conversation.messageNodes.currentVersionMessagesIncludingDeleted()
            val indexedMessages = messages.mapIndexed { idx, msg -> canonicalTurnNo(msg, idx) to msg }
                .filter { (t, _) -> t in fromTurn..toTurn }

            if (indexedMessages.isEmpty()) {
                return@Tool conversationToolError("message not found")
            }

            if (indexedMessages.size == 1 && indexedMessages[0].second.deleted) {
                val deletedTurn = indexedMessages[0].first
                return@Tool conversationToolError("this message was deleted at turn $deletedTurn")
            }

            val contentBudget = (obj["content_budget"]?.jsonPrimitive?.intOrNull ?: DEFAULT_FETCH_CONTENT_CHARS)
                .coerceIn(1, MAX_FETCH_CONTENT_CHARS)
            val end = indexedMessages.last().first
            val slice = indexedMessages
            val capped = buildCappedMessageSlice(slice, maxContentChars = contentBudget)
            val returnedFromTurn = capped.items.firstOrNull()?.get("turn_no")?.jsonPrimitive?.intOrNull
            val returnedToTurn = capped.items.lastOrNull()?.get("turn_no")?.jsonPrimitive?.intOrNull

            buildJsonObject {
                put("ok", true)
                put("conv_id", conversation.id.toString())
                val title = conversation.title.trim().takeIf { it.isNotBlank() }
                if (title != null) put("conv_name", title) else put("conv_name", JsonNull)
                put("conv_position", convPosition)
                put("from_turn", fromTurn)
                put("to_turn", end)
                if (returnedFromTurn != null) put("returned_from_turn", returnedFromTurn) else put("returned_from_turn", JsonNull)
                if (returnedToTurn != null) put("returned_to_turn", returnedToTurn) else put("returned_to_turn", JsonNull)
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


private data class ConversationSearchHit(
    val convId: String,
    val convIndex: Int,
    val convName: String?,
    val msgId: String,
    val msgIndex: Int,
    val role: String,
    val snippet: String,
    val score: Int,
    val timestampMs: Long,
)

private val WORD_SPLIT_REGEX = Regex("\\S+")

internal fun buildMergedLexicalSnippet(
    text: String,
    query: String,
    queryTerms: List<String>,
    snippetTokens: Int,
): Pair<String, Int>? {
    if (text.isBlank() || queryTerms.isEmpty()) return null
    val words = WORD_SPLIT_REGEX.findAll(text).map { it.value }.toList()
    if (words.isEmpty()) return null

    val lowerText = text.lowercase()
    val lowerQuery = query.trim().lowercase()
    val exactPhraseMatches = if (lowerQuery.isNotEmpty()) {
        Regex.escape(lowerQuery).toRegex().findAll(lowerText).count()
    } else 0

    val matchedWordIndices = mutableListOf<Int>()
    val matchedDistinctTerms = mutableSetOf<String>()
    words.forEachIndexed { idx, word ->
        val lw = word.lowercase()
        var wordMatched = false
        for (term in queryTerms) {
            if (lw.contains(term)) {
                matchedDistinctTerms.add(term)
                wordMatched = true
            }
        }
        if (wordMatched) matchedWordIndices.add(idx)
    }

    if (exactPhraseMatches == 0 && matchedWordIndices.isEmpty()) return null
    // Require exact phrase match or all query terms present in the message
    if (exactPhraseMatches == 0 && matchedDistinctTerms.size < queryTerms.size) return null

    val score = (exactPhraseMatches * 10) + (matchedDistinctTerms.size * 4) + matchedWordIndices.size

    // Build half-window intervals around matched words and merge overlapping/adjacent intervals
    val halfWindow = (snippetTokens / 2).coerceAtLeast(1)
    val rawIntervals = matchedWordIndices.map { idx ->
        (idx - halfWindow).coerceAtLeast(0)..(idx + halfWindow).coerceAtMost(words.lastIndex)
    }
    val mergedIntervals = mutableListOf<IntRange>()
    for (interval in rawIntervals) {
        if (mergedIntervals.isEmpty()) {
            mergedIntervals.add(interval)
        } else {
            val last = mergedIntervals.last()
            if (interval.first <= last.last + 1) {
                mergedIntervals[mergedIntervals.lastIndex] = last.first..maxOf(last.last, interval.last)
            } else {
                mergedIntervals.add(interval)
            }
        }
    }

    // Emit merged non-overlapping spans up to snippetTokens total words
    val parts = mutableListOf<String>()
    var remainingWords = snippetTokens
    for (range in mergedIntervals) {
        if (remainingWords <= 0) break
        val takeEnd = minOf(range.last, range.first + remainingWords - 1)
        val prefix = if (range.first > 0) "..." else ""
        val suffix = if (takeEnd < words.lastIndex) "..." else ""
        parts.add(prefix + words.subList(range.first, takeEnd + 1).joinToString(" ") + suffix)
        remainingWords -= (takeEnd - range.first + 1)
    }

    return parts.joinToString(" ") to score
}

internal fun buildSearchConversationsTool(
    assistantId: String,
    conversationRepo: ConversationRepository,
): Tool = Tool(
    name = SEARCH_CONVERSATIONS_TOOL_NAME,
    description = "Exact lexical search across this assistant's past conversation messages. Returns ranked, paginated, merged raw snippets. Separate from semantic search_memory.",
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("query") {
                    put("type", "string")
                    put("description", "Exact word or phrase to search for in past conversation messages.")
                }
                putJsonObject("limit") {
                    put("type", "integer")
                    put("description", "Max hits to return (default $DEFAULT_PAGE_LIMIT, max $MAX_PAGE_LIMIT).")
                }
                putJsonObject("offset") {
                    put("type", "integer")
                    put("description", "0-based pagination offset (default 0).")
                }
                putJsonObject("conv_id") {
                    put("type", "string")
                    put("description", "Optional conversation UUID to restrict search to one conversation.")
                }
                putJsonObject("date_from") {
                    put("type", "string")
                    put("description", "Optional inclusive lower date bound (YYYY-MM-DD or ISO-8601) on message timestamp.")
                }
                putJsonObject("date_to") {
                    put("type", "string")
                    put("description", "Optional inclusive upper date bound (YYYY-MM-DD or ISO-8601) on message timestamp.")
                }
                putJsonObject("role") {
                    put("type", "string")
                    put("description", "Optional role filter: 'user' or 'assistant'.")
                }
                putJsonObject("snippet_tokens") {
                    put("type", "integer")
                    put("description", "Approximate words per merged snippet (default $DEFAULT_SNIPPET_TOKENS, max $MAX_SNIPPET_TOKENS).")
                }
            },
            required = listOf("query"),
        )
    },
    execute = { args ->
        val obj = args as? JsonObject ?: return@Tool conversationToolError("Expected JSON object arguments.")
        val query = obj["query"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: return@Tool conversationToolError("Missing required parameter 'query'.")
        val limit = (obj["limit"]?.jsonPrimitive?.intOrNull ?: DEFAULT_PAGE_LIMIT).coerceIn(1, MAX_PAGE_LIMIT)
        val offset = (obj["offset"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
        val convIdFilter = obj["conv_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val rawDateFrom = obj["date_from"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val rawDateTo = obj["date_to"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val roleFilter = obj["role"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        val snippetTokens = (obj["snippet_tokens"]?.jsonPrimitive?.intOrNull ?: DEFAULT_SNIPPET_TOKENS)
            .coerceIn(1, MAX_SNIPPET_TOKENS)

        if (roleFilter != null && roleFilter != "user" && roleFilter != "assistant") {
            return@Tool conversationToolError("Invalid 'role': must be 'user' or 'assistant'.")
        }
        val dateFromMs = if (rawDateFrom != null) {
            parseIsoDateBoundMs(rawDateFrom, endOfDay = false)
                ?: return@Tool conversationToolError("Invalid 'date_from': expected YYYY-MM-DD or ISO-8601 timestamp.")
        } else null
        val dateToMs = if (rawDateTo != null) {
            parseIsoDateBoundMs(rawDateTo, endOfDay = true)
                ?: return@Tool conversationToolError("Invalid 'date_to': expected YYYY-MM-DD or ISO-8601 timestamp.")
        } else null
        if (dateFromMs != null && dateToMs != null && dateFromMs > dateToMs) {
            return@Tool conversationToolError("Invalid date range: 'date_from' must be <= 'date_to'.")
        }

        val queryTerms = query.lowercase()
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        try {
            val assistantUuid = runCatching { Uuid.parse(assistantId) }.getOrNull()
                ?: return@Tool conversationToolError("Invalid assistant ID.")
            val allConversations = withContext(Dispatchers.IO) {
                conversationRepo.getConversationsOfAssistant(assistantUuid).first()
            }

            val indexedConversations = if (convIdFilter != null) {
                val idx = allConversations.indexOfFirst { it.id.toString() == convIdFilter }
                if (idx < 0) return@Tool conversationToolError("conversation not found")
                listOf(idx to allConversations[idx])
            } else {
                allConversations.mapIndexed { idx, conv -> idx to conv }
            }

            val tz = TimeZone.currentSystemDefault()
            val hits = mutableListOf<ConversationSearchHit>()

            for ((convIdx, conv) in indexedConversations) {
                val convName = conv.title.trim().takeIf { it.isNotBlank() }
                val messages = conv.messageNodes.currentVersionMessagesIncludingDeleted()
                messages.forEachIndexed { idx, msg ->
                    if (msg.deleted) return@forEachIndexed
                    val roleName = msg.role.name.lowercase()
                    if (roleFilter != null && roleName != roleFilter) return@forEachIndexed
                    val msgMs = msg.createdAt.toInstant(tz).toEpochMilliseconds()
                    if (dateFromMs != null && msgMs < dateFromMs) return@forEachIndexed
                    if (dateToMs != null && msgMs > dateToMs) return@forEachIndexed

                    val text = msg.toText()
                    val matched = buildMergedLexicalSnippet(text, query, queryTerms, snippetTokens)
                        ?: return@forEachIndexed
                    hits.add(
                        ConversationSearchHit(
                            convId = conv.id.toString(),
                            convIndex = convIdx,
                            convName = convName,
                            msgId = msg.id.toString(),
                            msgIndex = canonicalTurnNo(msg, idx),
                            role = roleName,
                            snippet = matched.first,
                            score = matched.second,
                            timestampMs = msgMs,
                        )
                    )
                }
            }

            hits.sortWith(
                compareByDescending<ConversationSearchHit> { it.score }
                    .thenByDescending { it.timestampMs }
            )

            // Deduplicate hits by msg_id across forked/duplicated conversations.
            // Preserve the highest-ranked hit as primary and attach other conversations containing the same msg_id.
            val dedupedPrimary = mutableListOf<ConversationSearchHit>()
            val alsoInByMsgId = linkedMapOf<String, MutableList<ConversationSearchHit>>()
            val seenMsgIds = hashSetOf<String>()
            for (hit in hits) {
                if (seenMsgIds.add(hit.msgId)) {
                    dedupedPrimary.add(hit)
                } else {
                    alsoInByMsgId.getOrPut(hit.msgId) { mutableListOf() }.add(hit)
                }
            }

            val total = dedupedPrimary.size
            val page = dedupedPrimary.drop(offset).take(limit)

            buildJsonObject {
                put("ok", true)
                put("query", query)
                put("total", total)
                put("offset", offset)
                put("limit", limit)
                put("showing", formatSliceLabel(total, offset, page.size))
                putJsonArray("hits") {
                    page.forEachIndexed { i, hit ->
                        val duplicates = alsoInByMsgId[hit.msgId].orEmpty()
                        add(
                            buildJsonObject {
                                put("conv_id", hit.convId)
                                put("conv_index", hit.convIndex)
                                if (hit.convName != null) put("conv_name", hit.convName) else put("conv_name", JsonNull)
                                put("msg_id", hit.msgId)
                                put("msg_index", hit.msgIndex)
                                put("role", hit.role)
                                put("snippet", hit.snippet)
                                put("rank", offset + i + 1)
                                putJsonArray("also_in_conversations") {
                                    duplicates.forEach { dup ->
                                        add(
                                            buildJsonObject {
                                                put("conv_id", dup.convId)
                                                if (dup.convName != null) put("conv_name", dup.convName) else put("conv_name", JsonNull)
                                                put("conv_index", dup.convIndex)
                                            }
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            conversationToolError("search_conversations failed: ${e.message ?: "unknown error"}")
        }
    }
)

internal fun conversationHistoryToolDefinitionPreviews(): List<LocalToolDefinitionPreview> = listOf(
    LocalToolDefinitionPreview(
        name = FETCH_TURN_TOOL_NAME,
        description = "Fetch a specific message (and optional surrounding window) from a past conversation by conv_id plus either msg_id or turn_no.",
        schema = InputSchema.Obj(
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
                putJsonObject("content_budget") {
                    put("type", "integer")
                    put("description", "Optional character budget for returned content (default $DEFAULT_FETCH_CONTENT_CHARS, max $MAX_FETCH_CONTENT_CHARS).")
                }
            },
            required = listOf("conv_id"),
        ),
    ),
    LocalToolDefinitionPreview(
        name = FETCH_RANGE_TOOL_NAME,
        description = "Fetch an inclusive range of turns [from_turn..to_turn] from a past conversation by conv_id.",
        schema = InputSchema.Obj(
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
                putJsonObject("content_budget") {
                    put("type", "integer")
                    put("description", "Optional character budget for returned content (default $DEFAULT_FETCH_CONTENT_CHARS, max $MAX_FETCH_CONTENT_CHARS).")
                }
            },
            required = listOf("conv_id", "from_turn", "to_turn"),
        ),
    ),
    LocalToolDefinitionPreview(
        name = LIST_CONVERSATIONS_TOOL_NAME,
        description = "Browse this assistant's past conversations with pagination and optional date filtering (by first message timestamp). Returns metadata only, never message content.",
        schema = InputSchema.Obj(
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
        ),
    ),
    LocalToolDefinitionPreview(
        name = SEARCH_CONVERSATIONS_TOOL_NAME,
        description = "Exact lexical search across this assistant's past conversation messages. Returns ranked, paginated, merged raw snippets. Separate from semantic search_memory.",
        schema = InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("query") {
                    put("type", "string")
                    put("description", "Exact word or phrase to search for in past conversation messages.")
                }
                putJsonObject("limit") {
                    put("type", "integer")
                    put("description", "Max hits to return (default $DEFAULT_PAGE_LIMIT, max $MAX_PAGE_LIMIT).")
                }
                putJsonObject("offset") {
                    put("type", "integer")
                    put("description", "0-based pagination offset (default 0).")
                }
                putJsonObject("conv_id") {
                    put("type", "string")
                    put("description", "Optional conversation UUID to restrict search to one conversation.")
                }
                putJsonObject("date_from") {
                    put("type", "string")
                    put("description", "Optional inclusive lower date bound (YYYY-MM-DD or ISO-8601) on message timestamp.")
                }
                putJsonObject("date_to") {
                    put("type", "string")
                    put("description", "Optional inclusive upper date bound (YYYY-MM-DD or ISO-8601) on message timestamp.")
                }
                putJsonObject("role") {
                    put("type", "string")
                    put("description", "Optional role filter: 'user' or 'assistant'.")
                }
                putJsonObject("snippet_tokens") {
                    put("type", "integer")
                    put("description", "Approximate words per merged snippet (default $DEFAULT_SNIPPET_TOKENS, max $MAX_SNIPPET_TOKENS).")
                }
            },
            required = listOf("query"),
        ),
    ),
)
