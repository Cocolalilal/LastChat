package me.rerere.ai.provider.providers.venice

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.util.json
import me.rerere.common.http.jsonArrayOrNull
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import kotlin.uuid.Uuid

/**
 * Encrypted-channel tool calling helpers for Venice E2EE models.
 *
 * Venice's E2EE gateway drops top-level OpenAI `tools` definitions (and sending them in plaintext
 * would leak tool schemas outside the enclave). These helpers fold tool definitions and tool
 * results into encrypted message content and parse `<tool_call>` blocks from the decrypted stream.
 */
internal object E2EEToolCalling {
    fun buildToolSystemPrompt(tools: List<Tool>): String {
        val toolSchemas = tools.joinToString("\n") { tool ->
            val obj = buildJsonObject {
                put("name", tool.name)
                put("description", tool.description)
                tool.parameters()?.let { put("parameters", json.encodeToJsonElement(it)) }
            }
            json.encodeToString(obj)
        }
        return buildString {
            appendLine("You have access to the following tools:")
            appendLine(toolSchemas)
            appendLine()
            appendLine("To invoke a tool, output a <tool_call> XML tag containing a JSON object with \"name\" and \"arguments\":")
            appendLine("<tool_call>{\"name\": \"tool_name\", \"arguments\": {\"arg\": \"value\"}}</tool_call>")
            appendLine("You may emit multiple <tool_call> blocks if needed. Wait for the tool result before continuing.")
        }.trim()
    }

    /**
     * Folds assistant `ToolCall` parts and `TOOL` result messages into plain text messages so the
     * entire multi-turn tool conversation stays encrypted end-to-end inside Venice's TEE.
     */
    fun foldMessagesWithTools(messages: List<UIMessage>, tools: List<Tool>): List<UIMessage> {
        val toolPrompt = if (tools.isNotEmpty()) buildToolSystemPrompt(tools) else ""
        val result = mutableListOf<UIMessage>()
        var injectedSystemPrompt = false

        messages.forEach { msg ->
            when (msg.role) {
                MessageRole.SYSTEM -> {
                    val existing = msg.parts.filterIsInstance<UIMessagePart.Text>().joinToString("\n") { it.text }
                    val merged = if (toolPrompt.isNotEmpty() && !injectedSystemPrompt) {
                        injectedSystemPrompt = true
                        if (existing.isBlank()) toolPrompt else "$existing\n\n$toolPrompt"
                    } else {
                        existing
                    }
                    result += UIMessage(role = MessageRole.SYSTEM, parts = listOf(UIMessagePart.Text(merged)))
                }

                MessageRole.ASSISTANT -> {
                    val toolCalls = msg.parts.filterIsInstance<UIMessagePart.ToolCall>()
                    if (toolCalls.isEmpty()) {
                        result += msg
                    } else {
                        val textParts = msg.parts.filterIsInstance<UIMessagePart.Text>().joinToString("") { it.text }
                        val combined = buildString {
                            if (textParts.isNotEmpty()) append(textParts)
                            toolCalls.forEach { call ->
                                if (isNotEmpty()) append('\n')
                                val parsedArgs = runCatching { json.parseToJsonElement(call.arguments) }
                                    .getOrElse { JsonPrimitive(call.arguments) }
                                val payload = buildJsonObject {
                                    put("name", call.toolName)
                                    put("arguments", parsedArgs)
                                }
                                append("<tool_call>")
                                append(json.encodeToString(payload))
                                append("</tool_call>")
                            }
                        }
                        val keptParts = buildList {
                            msg.parts.filterIsInstance<UIMessagePart.Reasoning>().forEach { add(it) }
                            add(UIMessagePart.Text(combined))
                        }
                        result += msg.copy(parts = keptParts)
                    }
                }

                MessageRole.TOOL -> {
                    val toolResults = msg.parts.filterIsInstance<UIMessagePart.ToolResult>()
                    val rendered = toolResults.joinToString("\n") { res ->
                        val body = if (res.content is JsonPrimitive && res.content.isString) {
                            res.content.content
                        } else {
                            json.encodeToString(res.content)
                        }
                        "<tool_response name=\"${res.toolName}\" id=\"${res.toolCallId}\">\n$body\n</tool_response>"
                    }
                    if (rendered.isNotBlank()) {
                        result += UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Text(rendered)))
                    }
                }

                else -> result += msg
            }
        }

        if (toolPrompt.isNotEmpty() && !injectedSystemPrompt) {
            result.add(0, UIMessage(role = MessageRole.SYSTEM, parts = listOf(UIMessagePart.Text(toolPrompt))))
        }
        return result
    }

    data class ParseOutput(
        val text: String,
        val toolCalls: List<UIMessagePart.ToolCall>,
    )

    /**
     * Incremental parser that separates `<tool_call>...</tool_call>` (and `<function_call>` / `<|tool_call|>`)
     * blocks from visible prose across arbitrary SSE chunk boundaries.
     */
    class StreamParser(tools: List<Tool>) {
        private fun StringBuilder.dropFirst(count: Int) {
            if (count <= 0) return
            val kept = toString().substring(count.coerceAtMost(length))
            clear()
            append(kept)
        }

        private val allowedNames = tools.map { it.name }.toSet()
        private val buffer = StringBuilder()
        private val openTags = listOf("<tool_call>", "<function_call>", "<|tool_call|>")
        private val closeTags = listOf("</tool_call>", "</function_call>", "<|/tool_call|>")
        var sawToolCall: Boolean = false
            private set

        fun push(chunk: String): ParseOutput {
            if (chunk.isEmpty()) return ParseOutput("", emptyList())
            buffer.append(chunk)
            return drain(flushAll = false)
        }

        fun flush(): ParseOutput = drain(flushAll = true)

        private fun drain(flushAll: Boolean): ParseOutput {
            val outText = StringBuilder()
            val outCalls = mutableListOf<UIMessagePart.ToolCall>()

            while (buffer.isNotEmpty()) {
                val content = buffer.toString()
                val openMatch = findFirstTag(content, openTags)
                if (openMatch == null) {
                    if (flushAll) {
                        outText.append(content)
                        buffer.clear()
                    } else {
                        val safeLen = safeEmitLength(content, openTags)
                        if (safeLen > 0) {
                            outText.append(content, 0, safeLen)
                            buffer.dropFirst(safeLen)
                        }
                    }
                    break
                }

                val (openIdx, openTag) = openMatch
                if (openIdx > 0) {
                    outText.append(content, 0, openIdx)
                    buffer.dropFirst(openIdx)
                    continue
                }

                val afterOpen = content.substring(openTag.length)
                val closeMatch = findFirstTag(afterOpen, closeTags)
                val nextOpenMatch = findFirstTag(afterOpen, openTags)
                if (nextOpenMatch != null && (closeMatch == null || nextOpenMatch.first < closeMatch.first)) {
                    val blockBody = afterOpen.substring(0, nextOpenMatch.first)
                    val consumedLen = openTag.length + nextOpenMatch.first
                    val parsed = parseToolBlock(blockBody, allowedNames)
                    if (parsed.isNotEmpty()) {
                        sawToolCall = true
                        outCalls += parsed
                    } else {
                        outText.append(content, 0, consumedLen)
                    }
                    buffer.dropFirst(consumedLen)
                    continue
                }
                if (closeMatch == null) {
                    if (!flushAll) break
                    // Unclosed tag at end of stream — try parsing remaining payload, else emit raw
                    val parsed = parseToolBlock(afterOpen, allowedNames)
                    if (parsed.isNotEmpty()) {
                        sawToolCall = true
                        outCalls += parsed
                    } else {
                        outText.append(content)
                    }
                    buffer.clear()
                    break
                }

                val (closeIdx, closeTag) = closeMatch
                val blockBody = afterOpen.substring(0, closeIdx)
                val consumedLen = openTag.length + closeIdx + closeTag.length
                val parsed = parseToolBlock(blockBody, allowedNames)
                if (parsed.isNotEmpty()) {
                    sawToolCall = true
                    outCalls += parsed
                } else {
                    // Never silently discard unparseable blocks
                    outText.append(content, 0, consumedLen)
                }
                buffer.dropFirst(consumedLen)
            }

            return ParseOutput(outText.toString(), outCalls)
        }
    }

    private fun findFirstTag(text: String, tags: List<String>): Pair<Int, String>? {
        var bestIdx = Int.MAX_VALUE
        var bestTag: String? = null
        for (tag in tags) {
            val idx = text.indexOf(tag)
            if (idx in 0 until bestIdx) {
                bestIdx = idx
                bestTag = tag
            }
        }
        return bestTag?.let { bestIdx to it }
    }

    private fun safeEmitLength(text: String, openTags: List<String>): Int {
        val maxTagLen = openTags.maxOf { it.length }
        val startCheck = (text.length - maxTagLen + 1).coerceAtLeast(0)
        for (i in startCheck until text.length) {
            val suffix = text.substring(i)
            if (openTags.any { it.startsWith(suffix) }) {
                return i
            }
        }
        return text.length
    }

    internal fun parseToolBlock(rawBody: String, allowedNames: Set<String>): List<UIMessagePart.ToolCall> {
        val trimmed = rawBody.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        if (trimmed.isEmpty()) return emptyList()

        val element = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?: return parseGlmArgTags(trimmed, allowedNames)

        return when (element) {
            is JsonObject -> {
                val array = element["tool_calls"]?.jsonArrayOrNull
                if (array != null) {
                    array.mapNotNull { it.jsonObjectOrNull?.let { obj -> toToolCall(obj, allowedNames) } }
                } else {
                    listOfNotNull(toToolCall(element, allowedNames))
                }
            }
            is JsonArray -> element.mapNotNull { it.jsonObjectOrNull?.let { obj -> toToolCall(obj, allowedNames) } }
            else -> emptyList()
        }
    }

    private fun toToolCall(obj: JsonObject, allowedNames: Set<String>): UIMessagePart.ToolCall? {
        val fnObj = obj["function"]?.jsonObjectOrNull ?: obj
        val name = fnObj["name"]?.jsonPrimitiveOrNull?.contentOrNull
            ?: fnObj["tool_name"]?.jsonPrimitiveOrNull?.contentOrNull
            ?: fnObj["tool"]?.jsonPrimitiveOrNull?.contentOrNull
            ?: return null
        if (allowedNames.isNotEmpty() && name !in allowedNames) return null

        val argsElement = fnObj["arguments"] ?: fnObj["parameters"] ?: fnObj["args"] ?: fnObj["input"]
        val argsString = when (argsElement) {
            null -> "{}"
            is JsonPrimitive -> if (argsElement.isString) argsElement.content else argsElement.toString()
            else -> json.encodeToString(argsElement)
        }
        val callId = obj["id"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: "call_${Uuid.random().toString().replace("-", "").take(24)}"
        return UIMessagePart.ToolCall(
            toolCallId = callId,
            toolName = name,
            arguments = argsString,
        )
    }

    // Fallback for GLM's `<arg_key>k</arg_key><arg_value>v</arg_value>` native tool call format
    private fun parseGlmArgTags(body: String, allowedNames: Set<String>): List<UIMessagePart.ToolCall> {
        val firstTagIdx = body.indexOf("<arg_key>")
        if (firstTagIdx <= 0) return emptyList()
        val name = body.substring(0, firstTagIdx).trim()
        if (name.isEmpty() || (allowedNames.isNotEmpty() && name !in allowedNames)) return emptyList()
        val pairRegex = Regex("<arg_key>(.*?)</arg_key>\\s*<arg_value>(.*?)</arg_value>", RegexOption.DOT_MATCHES_ALL)
        val args = buildJsonObject {
            pairRegex.findAll(body).forEach { match ->
                val key = match.groupValues[1].trim()
                val rawVal = match.groupValues[2].trim()
                if (key.isNotEmpty()) {
                    val parsedVal = runCatching { json.parseToJsonElement(rawVal) }.getOrNull()
                    if (parsedVal != null) put(key, parsedVal) else put(key, rawVal)
                }
            }
        }
        return listOf(
            UIMessagePart.ToolCall(
                toolCallId = "call_${Uuid.random().toString().replace("-", "").take(24)}",
                toolName = name,
                arguments = json.encodeToString(args),
            )
        )
    }
}
