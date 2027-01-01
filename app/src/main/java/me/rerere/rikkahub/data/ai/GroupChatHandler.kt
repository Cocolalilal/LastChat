package me.rerere.rikkahub.data.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessage
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import me.rerere.rikkahub.data.ai.transformers.formatGroupTranscript
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.MAX_GROUP_CHAIN_LIMIT
import kotlin.uuid.Uuid

const val SELECT_MEMBER_TOOL_NAME = "select_member"
const val SELECT_MEMBER_NONE = "none"

private val hostSelectionJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

sealed interface MemberSelectionResult {
    data class Selected(val member: Assistant) : MemberSelectionResult
    data object None : MemberSelectionResult
    data class Invalid(val rawValue: String?) : MemberSelectionResult
}

/**
 * Resolves valid non-group member [Assistant]s in [group.memberIds] order.
 * Any missing or invalid member IDs are skipped and reported to [onMissingMember].
 */
fun resolveValidGroupMembers(
    group: Assistant,
    allAssistants: List<Assistant>,
    onMissingMember: (Uuid) -> Unit = {},
): List<Assistant> {
    if (!group.isGroup) return emptyList()
    val byId = allAssistants.associateBy { it.id }
    val resolved = mutableListOf<Assistant>()
    for (memberId in group.memberIds) {
        val candidate = byId[memberId]
        if (candidate != null && !candidate.isGroup) {
            resolved.add(candidate)
        } else {
            onMissingMember(memberId)
        }
    }
    return resolved
}

/**
 * Tool definition presented to the Host Model when it supports [me.rerere.ai.provider.ModelAbility.TOOL].
 */
fun createSelectMemberTool(): Tool {
    return Tool(
        name = SELECT_MEMBER_TOOL_NAME,
        description = "Select which group member should reply next, or pass \"none\" to end the turn.",
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("memberId", buildJsonObject {
                        put("type", "string")
                        put(
                            "description",
                            "Exact UUID of the member who should speak next, or \"none\" if no more members should reply.",
                        )
                    })
                },
                required = listOf("memberId"),
            )
        },
        execute = { args ->
            val memberId = args.jsonObjectOrNull?.extractMemberIdField().orEmpty()
            buildJsonObject {
                put("selected", JsonPrimitive(memberId))
            }
        },
    )
}

/**
 * Builds the system + user messages sent to the Host Model to select the next speaker.
 */
fun buildHostSelectionMessages(
    group: Assistant,
    members: List<Assistant>,
    conversationMessages: List<UIMessage>,
    senderNameLookup: (Uuid) -> String?,
    supportsTools: Boolean,
    chainStep: Int,
    maxChain: Int,
): List<UIMessage> {
    val memberCatalog = members.joinToString(separator = "\n") { member ->
        val personaHint = member.systemPrompt
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(160)
        val suffix = if (personaHint.isNotBlank()) " — $personaHint" else ""
        "- id: ${member.id} | name: ${member.name.ifBlank { "Assistant" }}$suffix"
    }

    val hostRules = group.hostInstructions?.trim().orEmpty()
    val responseFormatInstruction = if (supportsTools) {
        "You MUST call the `$SELECT_MEMBER_TOOL_NAME` tool with `memberId` set to either one of the member UUIDs above or `\"$SELECT_MEMBER_NONE\"` if the turn is complete."
    } else {
        "Respond with ONLY a raw JSON object and no other text: `{\"memberId\": \"<member UUID or $SELECT_MEMBER_NONE>\"}`."
    }

    val turnProgressNote = if (chainStep == 0) {
        "No group member has replied yet to the latest user message. Pick the most relevant member to reply."
    } else {
        "Members have already posted $chainStep of up to $maxChain replies in this chain. " +
            "Pick another member only if they have something genuinely useful to add (for example, the user asked multiple members or a follow-up character should build on the previous reply); otherwise select `\"$SELECT_MEMBER_NONE\"` to end the turn."
    }

    val systemPrompt = buildString {
        appendLine("You are the host orchestrator for the group chat \"${group.name.ifBlank { "Group" }}\".")
        appendLine("Your sole job is to decide which member should speak next (or whether to stop).")
        if (hostRules.isNotBlank()) {
            appendLine()
            appendLine("Host instructions:")
            appendLine(hostRules)
        }
        appendLine()
        appendLine("Available members:")
        appendLine(memberCatalog)
        appendLine()
        appendLine(turnProgressNote)
        appendLine(responseFormatInstruction)
    }.trim()

    val transcript = formatGroupTranscript(
        messages = conversationMessages,
        senderNameLookup = senderNameLookup,
    ).ifBlank { "(empty conversation)" }

    val userPrompt = buildString {
        appendLine("Conversation transcript:")
        appendLine(transcript)
        appendLine()
        append("Who should speak next?")
    }

    return listOf(
        UIMessage.system(systemPrompt),
        UIMessage.user(userPrompt),
    )
}

/**
 * Parses the Host Model's speaker selection from either a `select_member` tool call
 * or a JSON text fallback (`{"memberId": "..."}`).
 */
fun parseMemberSelection(
    responseMessage: UIMessage?,
    validMembers: List<Assistant>,
): MemberSelectionResult {
    if (responseMessage == null) return MemberSelectionResult.Invalid(null)

    // 1. Prefer explicit `select_member` tool call
    val selectCall = responseMessage.getToolCalls()
        .firstOrNull { it.toolName == SELECT_MEMBER_TOOL_NAME }
    if (selectCall != null) {
        val parsedArgs = parseJsonObjectLoose(selectCall.arguments)
        val rawId = parsedArgs?.extractMemberIdField()
        return classifyMemberSelectionValue(rawId, validMembers)
    }

    // 2. Fallback: parse JSON object from content text (supports fenced code blocks or embedded JSON)
    val content = responseMessage.toContentText().trim()
    if (content.isBlank()) return MemberSelectionResult.Invalid(null)

    val parsedJson = parseJsonObjectLoose(content)
    val rawId = parsedJson?.extractMemberIdField()
    if (rawId != null) {
        return classifyMemberSelectionValue(rawId, validMembers)
    }

    // 3. Last-resort check if model literally replied "none"
    if (content.equals(SELECT_MEMBER_NONE, ignoreCase = true)) {
        return MemberSelectionResult.None
    }

    return MemberSelectionResult.Invalid(content)
}

/**
 * Maps a [MemberSelectionResult] to the next speaking [Assistant], or `null` when the chain
 * should terminate. Invalid selections fall back to the first valid member per plan.
 */
fun resolveSpeakerOrFallback(
    selection: MemberSelectionResult,
    validMembers: List<Assistant>,
): Assistant? {
    return when (selection) {
        is MemberSelectionResult.Selected -> selection.member
        is MemberSelectionResult.None -> null
        is MemberSelectionResult.Invalid -> validMembers.firstOrNull()
    }
}

/**
 * Builds the effective [Assistant] config for a member replying inside [group]:
 * preserves all of the member's own settings (model, lorebooks, skills, tools, regexes, memory)
 * and prepends group context + [group.hostInstructions] to the member's system prompt.
 */
fun buildGroupMemberAssistant(
    member: Assistant,
    group: Assistant,
    allMembers: List<Assistant>,
): Assistant {
    val otherMemberNames = allMembers
        .filter { it.id != member.id }
        .map { it.name.ifBlank { "Assistant" } }
    val memberName = member.name.ifBlank { "Assistant" }
    val hostInstructions = group.hostInstructions?.trim().orEmpty()

    val groupPreamble = buildString {
        appendLine("[Group Chat Context]")
        appendLine("You are participating in a group chat named \"${group.name.ifBlank { "Group" }}\" as $memberName.")
        if (otherMemberNames.isNotEmpty()) {
            appendLine("Other members in this group: ${otherMemberNames.joinToString(", ")}.")
        }
        appendLine("Prior messages in the conversation are formatted as `Name: message` so you can tell who said what. Reply directly in character as $memberName without prefixing your own reply with \"$memberName:\".")
        if (hostInstructions.isNotBlank()) {
            appendLine()
            appendLine("Group instructions:")
            appendLine(hostInstructions)
        }
    }.trim()

    val combinedSystemPrompt = if (member.systemPrompt.isBlank()) {
        groupPreamble
    } else {
        "$groupPreamble\n\n${member.systemPrompt}"
    }

    return member.copy(systemPrompt = combinedSystemPrompt)
}

/**
 * Executes an Auto-mode speaker chain up to [maxChain] replies.
 * Stops early when [selectNextSpeaker] returns `null` (i.e. host returned `"none"`)
 * or when [onSpeakerTurn] returns `false` (e.g. pending tool approval or interruption).
 * Returns the ordered list of members who spoke.
 */
suspend fun runAutoModeChain(
    maxChain: Int,
    selectNextSpeaker: suspend (step: Int, effectiveMaxChain: Int) -> Assistant?,
    onSpeakerTurn: suspend (step: Int, speaker: Assistant) -> Boolean,
): List<Assistant> {
    val cap = maxChain.coerceIn(1, MAX_GROUP_CHAIN_LIMIT)
    val spoken = mutableListOf<Assistant>()
    for (step in 0 until cap) {
        val speaker = selectNextSpeaker(step, cap) ?: break
        spoken.add(speaker)
        val shouldContinue = onSpeakerTurn(step, speaker)
        if (!shouldContinue) break
    }
    return spoken
}

private fun classifyMemberSelectionValue(
    rawValue: String?,
    validMembers: List<Assistant>,
): MemberSelectionResult {
    val trimmed = rawValue?.trim()?.trim('"', '\'')
    if (trimmed.isNullOrBlank()) return MemberSelectionResult.Invalid(rawValue)

    if (
        trimmed.equals(SELECT_MEMBER_NONE, ignoreCase = true) ||
        trimmed.equals("stop", ignoreCase = true) ||
        trimmed.equals("null", ignoreCase = true)
    ) {
        return MemberSelectionResult.None
    }

    val byUuid = validMembers.firstOrNull { it.id.toString().equals(trimmed, ignoreCase = true) }
    if (byUuid != null) return MemberSelectionResult.Selected(byUuid)

    val byNameMatches = validMembers.filter { it.name.trim().equals(trimmed, ignoreCase = true) }
    if (byNameMatches.size == 1) return MemberSelectionResult.Selected(byNameMatches.first())

    return MemberSelectionResult.Invalid(trimmed)
}

private fun JsonObject.extractMemberIdField(): String? {
    val element = this["memberId"] ?: this["member_id"] ?: this["member"] ?: return null
    return element.jsonPrimitiveOrNull?.contentOrNull
}

private fun parseJsonObjectLoose(raw: String): JsonObject? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    // Direct parse
    runCatching { hostSelectionJson.parseToJsonElement(trimmed).jsonObjectOrNull }
        .getOrNull()
        ?.let { return it }

    // Strip markdown code fence if present
    val unfenced = trimmed
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
    if (unfenced != trimmed) {
        runCatching { hostSelectionJson.parseToJsonElement(unfenced).jsonObjectOrNull }
            .getOrNull()
            ?.let { return it }
    }

    // Extract first balanced {...} JSON object from surrounding prose
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    if (start >= 0 && end > start) {
        val slice = trimmed.substring(start, end + 1)
        runCatching { hostSelectionJson.parseToJsonElement(slice).jsonObjectOrNull }
            .getOrNull()
            ?.let { return it }
    }

    return null
}
