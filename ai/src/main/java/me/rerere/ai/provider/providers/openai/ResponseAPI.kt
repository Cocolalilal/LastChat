package me.rerere.ai.provider.providers.openai

import me.rerere.ai.util.toProviderError

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import me.rerere.common.platform.PlatformLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.TokenUsage
import me.rerere.ai.provider.CustomHeader
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.explicitEffortOrNull
import me.rerere.ai.provider.ProviderProxy
import me.rerere.ai.provider.SubscriptionAccountType
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.selectProviderKey
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.registry.ModelRegistry
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageChoice
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.extractReasoningSummaryTitle
import me.rerere.ai.util.json
import me.rerere.ai.util.mergeCustomBody
import me.rerere.ai.util.parseErrorDetail
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.urlHostOrNull
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpProxy
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformServerEvent
import me.rerere.ai.util.KeyOutcome
import me.rerere.ai.util.withProviderKeyFailover
import me.rerere.ai.util.streamWithProviderKeyFailover
import me.rerere.ai.util.reportHttpStatusFailure
import me.rerere.ai.util.KeyRequestException
import me.rerere.ai.util.KeyRoulette
import me.rerere.ai.util.PooledKey
import me.rerere.common.platform.PlatformMediaEncoder
import kotlin.time.Clock
import kotlin.uuid.Uuid

private const val TAG = "ResponseAPI"

class ResponseAPI(
    private val httpClient: PlatformHttpClient,
    private val mediaEncoder: PlatformMediaEncoder,
    private val keyRoulette: KeyRoulette = KeyRoulette.default(),
) : OpenAIImpl {
    private fun selectKey(providerSetting: ProviderSetting.OpenAI): PooledKey {
        return keyRoulette.selectProviderKey(providerSetting)
    }

    override suspend fun generateText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams
    ): MessageChunk {
        val requestBody = buildRequestBody(
            messages = messages,
            params = params,
            stream = false,
            providerSetting = providerSetting,
        )
        val encodedRequestBody = json.encodeToString(requestBody)

        PlatformLog.i(TAG, "generateText: ${encodedRequestBody.length} request characters")

        return withProviderKeyFailover(keyRoulette, providerSetting, TAG) { selectedKey ->
            val response = httpClient.execute(
                PlatformHttpRequest(
                    method = "POST",
                    url = "${providerSetting.baseUrl}/responses",
                    headers = params.customHeaders.toHeaderMap()
                        .withReferHeaders(providerSetting.baseUrl, params.sessionId)
                        .withAuthAndJson(selectedKey.value),
                    body = encodedRequestBody.encodeToByteArray(),
                    mediaType = "application/json",
                    proxy = providerSetting.proxy.toPlatformProxy()
                )
            )
            val bodyStr = response.body.decodeToString()
            if (response.statusCode !in 200..299) {
                keyRoulette.reportHttpStatusFailure(
                    key = selectedKey,
                    providerSetting = providerSetting,
                    statusCode = response.statusCode,
                    errorBody = bodyStr,
                )
                throw KeyRequestException(
                    statusCode = response.statusCode,
                    message = "Failed to get response: ${response.statusCode} $bodyStr",
                )
            }
            keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)

            PlatformLog.i(TAG, "generateText: ${bodyStr.length} response characters")
            val bodyJson = json.parseToJsonElement(bodyStr).jsonObject
            parseResponseOutput(bodyJson)
        }
    }

    override suspend fun streamText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams
    ): Flow<MessageChunk> {
        return streamWithProviderKeyFailover(keyRoulette, providerSetting, TAG) { selectedKey ->
            streamTextWithKey(providerSetting, messages, params, selectedKey)
        }
    }

    private fun streamTextWithKey(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
        selectedKey: PooledKey,
    ): Flow<MessageChunk> = callbackFlow {
        val requestBody = buildRequestBody(
            messages = messages,
            params = params,
            stream = true,
            providerSetting = providerSetting,
        )
        val encodedRequestBody = json.encodeToString(requestBody)
        val request = PlatformHttpRequest(
            method = "POST",
            url = "${providerSetting.baseUrl}/responses",
            headers = params.customHeaders.toHeaderMap()
                .withReferHeaders(providerSetting.baseUrl, params.sessionId)
                .withAuthAndJson(selectedKey.value) + mapOf("Accept" to "text/event-stream"),
            body = encodedRequestBody.encodeToByteArray(),
            mediaType = "application/json",
            proxy = providerSetting.proxy.toPlatformProxy()
        )

        PlatformLog.i(TAG, "streamText: ${encodedRequestBody.length} request characters")

        var completed = false
        val requiresCompletion = providerSetting.subscriptionAccount != null ||
            me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint.from(providerSetting.baseUrl) != null
        val service = providerSetting.subscriptionAccount?.displayName ?: "OpenCode"
        var hasEmittedChunk = false
        val job = launch {
            httpClient.streamEvents(request).collect { event ->
                when (event) {
                    is PlatformServerEvent.Open -> Unit
                    PlatformServerEvent.Closed -> {
                        if (requiresCompletion && !completed) {
                            close(IllegalStateException("$service response was interrupted. Please try again."))
                            return@collect
                        }
                        if (hasEmittedChunk) {
                            keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)
                        }
                        close()
                    }
                    is PlatformServerEvent.Failure -> {
                        if (completed) {
                            close()
                            return@collect
                        }
                        val statusCode = event.statusCode ?: 0
                        val cause = parseStreamFailure(event)
                        if (statusCode > 0 && statusCode !in 200..299) {
                            keyRoulette.reportHttpStatusFailure(
                                key = selectedKey,
                                providerSetting = providerSetting,
                                statusCode = statusCode,
                                errorBody = event.body ?: event.message,
                            )
                            close(
                                KeyRequestException(
                                    statusCode = statusCode,
                                    message = cause.message ?: "Stream failed #$statusCode",
                                    cause = cause,
                                )
                            )
                        } else {
                            close(cause)
                        }
                    }
                    is PlatformServerEvent.Event -> {
                        PlatformLog.d(TAG, "onEvent: ${event.data.length} characters")
                        if (event.event == "error") {
                            close(me.rerere.ai.util.providerHttpError(null, event.data))
                            return@collect
                        }
                        if (event.data.isNotBlank()) {
                            val eventJson = json.parseToJsonElement(event.data).jsonObject
                            val type = eventJson["type"]?.jsonPrimitive?.contentOrNull
                            if (requiresCompletion && type in setOf("response.failed", "response.incomplete", "error")) {
                                val detail = eventJson["response"]?.jsonObjectOrNull?.get("error")?.jsonObjectOrNull
                                    ?: eventJson["error"]?.jsonObjectOrNull
                                val code = detail?.get("code")?.jsonPrimitive?.contentOrNull.orEmpty()
                                val message = if (code.contains("usage") || code.contains("rate_limit") || code.contains("quota"))
                                    "$service usage is unavailable or its limit has been reached. Check Usage in provider settings."
                                else detail?.get("message")?.jsonPrimitive?.contentOrNull?.take(300)
                                    ?: "$service could not complete this response. Please try again ($type)."
                                close(IllegalStateException(message))
                                return@collect
                            }
                            if (type == "response.completed") completed = true
                            val chunk = parseResponseDelta(eventJson, reasoningScope(providerSetting, params))
                            if (chunk != null) {
                                hasEmittedChunk = true
                                send(chunk)
                            }
                        }
                        if (completed || event.event == "response.completed") {
                            keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)
                            close()
                        }
                    }
                }
            }
            if (requiresCompletion && !completed) {
                close(IllegalStateException("$service response was interrupted. Please try again."))
            } else close()
        }

        awaitClose {
            job.cancel()
        }
    }

    fun buildRequestBody(
        messages: List<UIMessage>,
        params: TextGenerationParams,
        stream: Boolean
    ): JsonObject {
        return buildRequestBody(
            messages = messages,
            params = params,
            stream = stream,
            providerSetting = null,
        )
    }

    fun buildRequestBody(
        messages: List<UIMessage>,
        params: TextGenerationParams,
        stream: Boolean,
        providerSetting: ProviderSetting.OpenAI?,
    ): JsonObject {
        return buildJsonObject {
            put("model", params.model.modelId)
            put("stream", stream)
            if (providerSetting?.baseUrl?.contains("api.openai.com", ignoreCase = true) == true &&
                !params.sessionId.isNullOrBlank()
            ) {
                put("prompt_cache_key", params.sessionId)
            }

            if (isModelAllowTemperature(params.model)) {
                if (params.temperature != null) put("temperature", params.temperature)
                if (params.topP != null) put("top_p", params.topP)
            }
            if (params.maxTokens != null) put("max_output_tokens", params.maxTokens)

            // system instructions
            if (messages.any { it.role == MessageRole.SYSTEM }) {
                val parts = messages.first { it.role == MessageRole.SYSTEM }.parts
                put(
                    "instructions",
                    parts.filterIsInstance<UIMessagePart.Text>().joinToString("\n") { it.text })
            }

            // messages
            val encryptedHistory = providerSetting?.subscriptionUsesCodex == true || providerSetting?.subscriptionAccount == SubscriptionAccountType.GROK ||
                (providerSetting != null && me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint.from(providerSetting.baseUrl) != null &&
                    (params.model.modelId.startsWith("gpt-", true) || params.model.modelId.startsWith("grok-", true)))
            put("input", buildMessages(messages, if (encryptedHistory) reasoningScope(providerSetting, params) else null))
            if (encryptedHistory) {
                put("store", false)
                put("include", buildJsonArray { add(JsonPrimitive("reasoning.encrypted_content")) })
            }

            // reasoning
            if (params.model.abilities.contains(ModelAbility.REASONING)) {
                val level = ReasoningLevel.fromBudgetTokens(params.thinkingBudget)
                if (level != ReasoningLevel.OFF) {
                    put("reasoning", buildJsonObject {
                        put("summary", "auto")
                        if (level != ReasoningLevel.AUTO) {
                            params.model.reasoningConfig.explicitEffortOrNull(level)?.let { put("effort", it) }
                        }
                    })
                }
            }

            // tools
            if (params.model.abilities.contains(ModelAbility.TOOL) && params.tools.isNotEmpty()) {
                putJsonArray("tools") {
                    params.tools.forEach { tool ->
                        add(buildJsonObject {
                            put("type", "function")
                            put("name", tool.name)
                            put("description", tool.description)
                            put(
                                "parameters",
                                json.encodeToJsonElement(
                                    tool.parameters()
                                )
                            )
                        })
                    }
                }
            }
        }.mergeCustomBody(params.customBody).let { body ->
            if (providerSetting?.subscriptionAccount == SubscriptionAccountType.GROK ||
                (providerSetting != null && me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint.from(providerSetting.baseUrl) != null &&
                    params.model.modelId.startsWith("grok-", true))) {
                grokSubscriptionBody(body, params.model.modelId,
                    params.thinkingBudget.takeIf { params.model.abilities.contains(ModelAbility.REASONING) })
            } else if (providerSetting?.subscriptionUsesCodex == true) {
                codexSubscriptionBody(body)
            } else if (providerSetting?.subscriptionAccount == SubscriptionAccountType.CHATGPT) {
                chatGptSubscriptionBody(body)
            } else body
        }
    }

    // Encrypted items are opaque to other providers. Keep provenance outside the wire item.
    private fun reasoningScope(setting: ProviderSetting.OpenAI?, params: TextGenerationParams): String? =
        setting?.let { "${it.id}:${it.subscriptionAccount?.name}:${it.subscriptionUsesCodex}:${params.model.modelId}" }

    private fun buildMessages(messages: List<UIMessage>, scope: String?) = buildJsonArray {
        val uploadable = messages.filter {
            it.isValidToUpload() && it.role != MessageRole.SYSTEM
        }
        var i = 0
        while (i < uploadable.size) {
            val message = uploadable[i]
            if (message.role == MessageRole.TOOL) {
                val toolMessages = mutableListOf<UIMessage>()
                while (i < uploadable.size && uploadable[i].role == MessageRole.TOOL) {
                    toolMessages.add(uploadable[i])
                    i++
                }
                val allToolResults = toolMessages.flatMap { it.getToolResults() }
                allToolResults.forEach { result ->
                    val outputStr = if (result.content is JsonPrimitive && result.content.isString) {
                        result.content.content
                    } else {
                        json.encodeToString(result.content)
                    }
                    add(buildJsonObject {
                        put("type", "function_call_output")
                        put("call_id", result.toolCallId)
                        put("output", outputStr)
                    })
                }
                val provenanceLines = mutableListOf<String>()
                val encodedImages = mutableListOf<String>()
                allToolResults.forEach { result ->
                    val activeImages = result.inspectedImages.filter { it.url.isNotBlank() }
                    activeImages.forEachIndexed { imgIdx, img ->
                        mediaEncoder.encodeImage(img.url).onSuccess { base64Url ->
                            provenanceLines.add(me.rerere.ai.ui.buildToolImageProvenanceText(result, imgIdx + 1, img))
                            encodedImages.add(base64Url)
                        }
                    }
                }
                if (encodedImages.isNotEmpty()) {
                    val headerText = buildString {
                        appendLine("[AUTOMATED TOOL VISUAL OUTPUT — NOT A USER MESSAGE | PRIVATE TO ASSISTANT]")
                        appendLine("The following image(s) were returned by tool execution in this turn for your private visual inspection only. The user CANNOT see them and did NOT upload them. Do NOT refer to them as images the user sent. If the user should see an image, you MUST explicitly embed its markdown syntax (e.g. ![title](url)) in your reply; otherwise the user will see nothing.")
                        provenanceLines.forEach { appendLine(it) }
                    }.trim()
                    add(buildJsonObject {
                        put("role", "user")
                        putJsonArray("content") {
                            add(buildJsonObject {
                                put("type", "input_text")
                                put("text", headerText)
                            })
                            encodedImages.forEach { dataUrl ->
                                add(buildJsonObject {
                                    put("type", "input_image")
                                    put("image_url", dataUrl)
                                })
                            }
                        }
                    })
                }
                continue
            }

            if (scope != null && message.role == MessageRole.ASSISTANT) {
                message.parts.filterIsInstance<UIMessagePart.Reasoning>().mapNotNull {
                    val metadata = it.metadata ?: return@mapNotNull null
                    // Skip untagged history from older builds rather than guessing its origin.
                    if (metadata["lastchat_reasoning_scope"] != JsonPrimitive(scope)) return@mapNotNull null
                    metadata["openai_reasoning_item"] as? JsonObject
                }.filter { it["encrypted_content"]?.jsonPrimitive?.contentOrNull?.isNotBlank() == true }
                    .distinctBy { it["id"] }.forEach { add(it) }
            }
            val contentParts = buildResponseContent(message)
            add(buildJsonObject {
                put("role", JsonPrimitive(message.role.name.lowercase()))

                if (message.parts.isOnlyTextPart()) {
                    put(
                        "content",
                        message.parts.filterIsInstance<UIMessagePart.Text>().first().text
                    )
                } else if (contentParts.isNotEmpty()) {
                    put("content", contentParts)
                } else {
                    logWarning(
                        "buildMessages: falling back to empty content for role=${message.role} parts=${message.parts}"
                    )
                    put("content", "")
                }
            })

            message.getToolCalls()
                .takeIf { it.isNotEmpty() }
                ?.forEach { toolCall ->
                    add(buildJsonObject {
                        put("type", "function_call")
                        put("call_id", toolCall.toolCallId)
                        put("name", toolCall.toolName)
                        put("arguments", toolCall.arguments)
                    })
                }
            i++
        }
    }

    private fun buildResponseContent(message: UIMessage): JsonArray = buildJsonArray {
        message.parts.forEach { part ->
            when (part) {
                is UIMessagePart.Text -> {
                    add(buildJsonObject {
                        put(
                            "type",
                            if (message.role == MessageRole.USER) "input_text" else "output_text"
                        )
                        put("text", part.text)
                    })
                }

                is UIMessagePart.Image -> {
                    add(buildJsonObject {
                        mediaEncoder.encodeImage(part.url).onSuccess {
                            put(
                                "type",
                                if (message.role == MessageRole.USER) "input_image" else "output_image"
                            )
                            put("image_url", it)
                        }.onFailure {
                            it.printStackTrace()
                            println("encode image failed")

                            put("type", "input_text")
                            put("text", "Error: Failed to encode image to base64")
                        }
                    })
                }

                is UIMessagePart.Audio -> {
                    add(buildJsonObject {
                        mediaEncoder.encodeAudio(part.url, withPrefix = false).onSuccess { base64Data ->
                            val format = if (part.url.endsWith(".wav") || part.url.startsWith("data:audio/wav")) "wav" else "mp3"
                            put("type", "input_audio")
                            put("input_audio", buildJsonObject {
                                put("data", base64Data)
                                put("format", format)
                            })
                        }.onFailure {
                            it.printStackTrace()
                            println("encode audio failed: ${part.url}")

                            put("type", "input_text")
                            put("text", "Error: Failed to encode audio to base64")
                        }
                    })
                }

                else -> {
                    logWarning("buildMessages: message part not supported")
                }
            }
        }
    }

    fun parseResponseDelta(jsonObject: JsonObject): MessageChunk? = parseResponseDelta(jsonObject, null)

    private fun parseResponseDelta(jsonObject: JsonObject, scope: String?): MessageChunk? {
        val chunkType = jsonObject["type"]?.jsonPrimitive?.content ?: error("chunk type not found")

        when (chunkType) {
            "response.output_text.delta" -> {
                return MessageChunk(
                    id = jsonObject["item_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    model = "",
                    choices = listOf(
                        UIMessageChoice(
                            index = 0,
                            delta = UIMessage.assistant(
                                jsonObject["delta"]?.jsonPrimitive?.contentOrNull ?: ""
                            ),
                            message = null,
                            finishReason = null
                        )
                    )
                )
            }

            "response.reasoning_summary_text.delta" -> {
                val delta = jsonObject["delta"]?.jsonPrimitive?.contentOrNull ?: ""
                return MessageChunk(
                    id = jsonObject["item_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    model = "",
                    choices = listOf(
                        UIMessageChoice(
                            index = 0,
                            delta = UIMessage(
                                role = MessageRole.ASSISTANT,
                                parts = listOf(
                                    UIMessagePart.Reasoning(
                                        reasoning = delta,
                                        createdAt = Clock.System.now(),
                                        finishedAt = null,
                                        title = delta.extractReasoningSummaryTitle(),
                                        metadata = buildJsonObject {
                                            put("reasoning_kind", "summary")
                                        }
                                    )
                                )
                            ),
                            message = null,
                            finishReason = null
                        )
                    )
                )
            }

            "response.output_item.added", "response.output_item.done" -> {
                val item = jsonObject["item"]?.jsonObject ?: error("chunk item not found")
                val type = item["type"]?.jsonPrimitive?.content ?: error("chunk type not found")
                val id = item["id"]?.jsonPrimitive?.content ?: error("chunk id not found")
                if (chunkType == "response.output_item.done" && type != "reasoning") return null
                if (type == "function_call") {
                    return MessageChunk(
                        id = id,
                        model = "",
                        choices = listOf(
                            UIMessageChoice(
                                index = 0,
                                message = null,
                                delta = UIMessage(
                                    role = MessageRole.ASSISTANT,
                                    parts = listOf(
                                        UIMessagePart.ToolCall(
                                            toolCallId = id,
                                            toolName = item["name"]?.jsonPrimitive?.content ?: "",
                                            arguments = item["arguments"]?.jsonPrimitive?.content
                                                ?: ""
                                        )
                                    )
                                ),
                                finishReason = null
                            )
                        )
                    )
                } else if(type == "reasoning") {
                    return MessageChunk(
                        id = id,
                        model = "",
                        choices = listOf(
                            UIMessageChoice(
                                index = 0,
                                message = null,
                                delta = UIMessage(
                                    role = MessageRole.ASSISTANT,
                                    parts = listOf(
                                        UIMessagePart.Reasoning(
                                            reasoning = "",
                                            createdAt = Clock.System.now(),
                                            finishedAt = null,
                                            metadata = buildJsonObject {
                                                put("reasoning_kind", "summary")
                                                put("openai_reasoning_item", item)
                                                if (scope != null) put("lastchat_reasoning_scope", scope)
                                            }
                                        )
                                    )
                                ),
                                finishReason = null,
                            )
                        )
                    )
                }
            }

            "response.function_call_arguments.done" -> {
                val toolCallId =
                    jsonObject["item_id"]?.jsonPrimitive?.content ?: error("item_id not found")
                val arguments =
                    jsonObject["arguments"]?.jsonPrimitive?.content ?: error("arguments not found")
                return MessageChunk(
                    id = toolCallId,
                    model = "",
                    choices = listOf(
                        UIMessageChoice(
                            index = 0,
                            delta = UIMessage(
                                role = MessageRole.ASSISTANT,
                                parts = listOf(
                                    UIMessagePart.ToolCall(
                                        toolCallId = toolCallId,
                                        toolName = "",
                                        arguments = arguments,
                                    )
                                )
                            ),
                            message = null,
                            finishReason = null
                        )
                    ),
                )
            }

            "response.completed" -> {
                return MessageChunk(
                    id = jsonObject["item_id"]?.jsonPrimitive?.contentOrNull ?: "",
                    model = "",
                    choices = emptyList(),
                    usage = parseTokenUsage(jsonObject["response"]?.jsonObject?.get("usage")?.jsonObject)
                )
            }
        }

        return null
    }

    private fun parseResponseOutput(jsonObject: JsonObject): MessageChunk {
        println(jsonObject)
        val outputs = jsonObject["output"]?.jsonArray ?: error("output not found")
        val parts = arrayListOf<UIMessagePart>()

        outputs.forEach { outputItem ->
            val output = outputItem.jsonObject
            val type = output["type"]?.jsonPrimitive?.content ?: error("output type not found")
            when (type) {
                "reasoning" -> {
                    val summary = output["summary"]?.jsonArray ?: error("summary not found")
                    summary.map { it.jsonObject }.forEach { part ->
                        val partType = part["type"]?.jsonPrimitive?.content ?: error("part type not found")
                        when (partType) {
                            "summary_text" -> {
                                val text = part["text"]?.jsonPrimitive?.content ?: error("text not found")
                                parts.add(
                                    UIMessagePart.Reasoning(
                                        reasoning = text,
                                        createdAt = Clock.System.now(),
                                        finishedAt = Clock.System.now(),
                                        title = text.extractReasoningSummaryTitle(),
                                        metadata = buildJsonObject {
                                            put("reasoning_kind", "summary")
                                        }
                                    )
                                )
                            }
                        }
                    }
                }

                "function_call" -> {
                    val callId = output["call_id"]?.jsonPrimitive?.content ?: error("call_id not found")
                    val name = output["name"]?.jsonPrimitive?.content ?: error("name not found")
                    val arguments =
                        output["arguments"]?.jsonPrimitive?.content ?: error("arguments not found")
                    parts.add(
                        UIMessagePart.ToolCall(
                            toolCallId = callId,
                            toolName = name,
                            arguments = arguments
                        )
                    )
                }

                "message" -> {
                    val content = output["content"]?.jsonArray ?: error("content not found")
                    content.map { it.jsonObject }.forEach { part ->
                        val partType = part["type"]?.jsonPrimitive?.content ?: error("part type not found")
                        when (partType) {
                            "output_text" -> {
                                val text = part["text"]?.jsonPrimitive?.content ?: error("text not found")
                                parts.add(
                                    UIMessagePart.Text(
                                        text = text
                                    )
                                )
                            }

                            else -> error("unknown part type $partType")
                        }
                    }
                }
            }
        }

        return MessageChunk(
            id = jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: "",
            model = jsonObject["model"]?.jsonPrimitive?.contentOrNull ?: "",
            choices = listOf(
                UIMessageChoice(
                    index = 0,
                    message = UIMessage(
                        role = MessageRole.ASSISTANT,
                        parts = parts,
                    ),
                    finishReason = null,
                    delta = null
                )
            ),
            usage = parseTokenUsage(jsonObject["usage"]?.jsonObject)
        )
    }

    private fun parseTokenUsage(jsonObject: JsonObject?): TokenUsage? {
        if (jsonObject == null) return null
        val promptTokens = jsonObject["input_tokens"]?.jsonPrimitive?.intOrNull ?: 0
        val completionTokens = jsonObject["output_tokens"]?.jsonPrimitive?.intOrNull ?: 0
        val inputTokensDetails = jsonObject["input_tokens_details"]?.jsonObjectOrNull
        val promptTokensDetails = jsonObject["prompt_tokens_details"]?.jsonObjectOrNull
        val cacheReadTokens = inputTokensDetails?.firstPositiveIntOrNull(
            "cached_tokens",
            "cache_read_input_tokens",
            "cache_read_tokens",
            "prompt_cache_hit_tokens"
        )
            ?: promptTokensDetails?.firstPositiveIntOrNull(
                "cached_tokens",
                "cache_read_input_tokens",
                "cache_read_tokens",
                "prompt_cache_hit_tokens"
            )
            ?: jsonObject.firstPositiveIntOrNull(
                "cache_read_input_tokens",
                "cache_read_tokens",
                "cached_tokens",
                "prompt_cache_hit_tokens"
            )
            ?: 0
        val cacheCreationTokens = inputTokensDetails?.firstPositiveIntOrNull(
            "cache_creation_input_tokens",
            "cache_creation_tokens",
            "cache_write_tokens"
        )
            ?: promptTokensDetails?.firstPositiveIntOrNull(
                "cache_creation_input_tokens",
                "cache_creation_tokens",
                "cache_write_tokens"
            )
            ?: jsonObject.firstPositiveIntOrNull(
                "cache_creation_input_tokens",
                "cache_creation_tokens",
                "cache_write_tokens"
            )
            ?: 0
        val cacheMissTokens = inputTokensDetails?.firstPositiveIntOrNull("prompt_cache_miss_tokens")
            ?: promptTokensDetails?.firstPositiveIntOrNull("prompt_cache_miss_tokens")
            ?: jsonObject.firstPositiveIntOrNull("prompt_cache_miss_tokens")
            ?: 0
        val effectivePromptTokens = if (promptTokens > 0) {
            // OpenAI reports cache reads/writes as subsets of input_tokens, not additional input.
            promptTokens
        } else {
            cacheReadTokens + cacheMissTokens + cacheCreationTokens
        }
        return TokenUsage(
            promptTokens = effectivePromptTokens,
            completionTokens = completionTokens,
            totalTokens = jsonObject["total_tokens"]?.jsonPrimitive?.intOrNull
                ?: (effectivePromptTokens + completionTokens),
            cachedTokens = cacheReadTokens
        )
    }

    private fun JsonObject.firstPositiveIntOrNull(vararg keys: String): Int? {
        for (key in keys) {
            val value = this[key]?.jsonPrimitive?.intOrNull
            if (value != null && value > 0) return value
        }
        return null
    }

    private fun parseStreamFailure(event: PlatformServerEvent.Failure): Throwable = event.toProviderError()
}

private fun isModelAllowTemperature(model: Model): Boolean {
    return !ModelRegistry.OPENAI_O_MODELS.match(model.modelId) && !ModelRegistry.GPT_5.match(model.modelId) &&
        !ModelRegistry.GPT_6.match(model.modelId) && !ModelRegistry.GPT_5_6.match(model.modelId)
}

private fun logWarning(message: String) {
    runCatching {
        PlatformLog.w(TAG, message)
    }.onFailure {
        println(message)
    }
}

private fun List<UIMessagePart>.isOnlyTextPart(): Boolean {
    val gonnaSend = filter { it is UIMessagePart.Text || it is UIMessagePart.Image || it is UIMessagePart.Audio }.size
    val texts = filter { it is UIMessagePart.Text }.size
    return gonnaSend == texts && texts == 1
}

private fun List<CustomHeader>.toHeaderMap(): Map<String, String> {
    return filter { it.name.isNotBlank() }.associate { it.name to it.value }
}

private fun Map<String, String>.withAuthAndJson(apiKey: String): Map<String, String> {
    return filterKeys {
        !it.equals("Authorization", ignoreCase = true) &&
            !it.equals("Content-Type", ignoreCase = true)
    } + mapOf(
        "Authorization" to "Bearer $apiKey",
        "Content-Type" to "application/json"
    )
}

private fun Map<String, String>.withReferHeaders(
    baseUrl: String,
    sessionId: String? = null,
): Map<String, String> {
    val host = baseUrl.urlHostOrNull()?.lowercase()
    var headers = when (host) {
        "openrouter.ai" -> this + mapOf(
            "X-Title" to "LastChat",
            "HTTP-Referer" to "https://github.com/Cocolalilal/LastChat"
        )
        else -> this
    }
    if (host == "opencode.ai" || host?.endsWith(".opencode.ai") == true) {
        if (headers.keys.none { it.equals("x-opencode-session", ignoreCase = true) }) {
            val session = sessionId?.trim()?.takeIf { it.isNotEmpty() } ?: Uuid.random().toString()
            headers = headers + ("x-opencode-session" to session)
        }
    }
    return headers
}

private fun ProviderProxy.toPlatformProxy(): PlatformHttpProxy? {
    return when (this) {
        ProviderProxy.None -> null
        is ProviderProxy.Http -> PlatformHttpProxy(
            host = address,
            port = port,
            username = username,
            password = password
        )
    }
}

/** Enforce the ChatGPT plan route requirements after user custom-body overrides. */
internal fun chatGptSubscriptionBody(body: JsonObject): JsonObject {
    val unsupported = setOf("background", "conversation", "max_output_tokens", "max_tool_calls", "metadata",
        "moderation", "multi_agent", "prompt", "prompt_cache_retention", "safety_identifier", "temperature",
        "top_logprobs", "top_p", "truncation", "user", "previous_response_id")
    return JsonObject(body.filterKeys { it !in unsupported }.toMutableMap().apply {
        put("store", JsonPrimitive(false))
        put("stream", JsonPrimitive(true))
        // History must retain the namespace used by the declared local tools.
        val input = get("input") as? JsonArray
        if (input != null) put("input", JsonArray(input.map { item ->
            val obj = item as? JsonObject
            if (obj?.get("type")?.jsonPrimitive?.contentOrNull in setOf("function_call", "function_call_output")) {
                JsonObject(obj.orEmpty() + ("namespace" to JsonPrimitive("lastchat")))
            } else item
        }))
        val tools = get("tools") as? JsonArray
        if (tools != null && tools.isNotEmpty()) {
            put("tools", buildJsonArray {
                add(buildJsonObject {
                    put("type", "namespace")
                    put("name", "lastchat")
                    put("description", "Tools available in LastChat")
                    put("tools", tools)
                })
            })
        }
    })
}

/** Codex uses stateless Responses streaming, plain function tools and encrypted reasoning replay. */
internal fun codexSubscriptionBody(body: JsonObject): JsonObject {
    val unsupported = setOf("temperature", "top_p", "max_output_tokens", "previous_response_id", "store",
        "background", "conversation", "truncation", "prompt_cache_retention")
    return JsonObject(body.filterKeys { it !in unsupported }.toMutableMap().apply {
        put("store", JsonPrimitive(false))
        put("stream", JsonPrimitive(true))
        val includes = (get("include") as? JsonArray).orEmpty().toMutableList()
        if (includes.none { it.jsonPrimitive.contentOrNull == "reasoning.encrypted_content" })
            includes += JsonPrimitive("reasoning.encrypted_content")
        put("include", JsonArray(includes))
        // Match current Codex/RikkaHub: system context is a leading developer input message.
        val instructions = remove("instructions")?.jsonPrimitive?.contentOrNull.orEmpty()
        val input = (get("input") as? JsonArray).orEmpty()
        if (instructions.isNotBlank()) put("input", JsonArray(listOf(buildJsonObject {
            put("role", "developer"); put("content", instructions)
        }) + input))
    })
}

/** xAI account Responses differs from Codex in system role and reasoning options. */
internal fun grokSubscriptionBody(body: JsonObject, modelId: String, budget: Int?): JsonObject {
    return JsonObject(body.toMutableMap().apply {
        put("store", JsonPrimitive(false)); put("stream", JsonPrimitive(true))
        val context = remove("instructions")?.jsonPrimitive?.contentOrNull.orEmpty()
        if (context.isNotBlank()) put("input", JsonArray(listOf(buildJsonObject {
            put("role", "system"); put("content", context)
        }) + (get("input") as? JsonArray).orEmpty()))
        val reasoning = get("reasoning") as? JsonObject
        val unsupportedEffort = Regex("^grok-4[.]20(-[0-9]{4})?-(non-)?reasoning$").matches(modelId)
        if (reasoning != null) {
            val values = reasoning.toMutableMap().apply {
                remove("summary")
                if (unsupportedEffort) remove("effort")
                else if (get("effort")?.jsonPrimitive?.contentOrNull == "max")
                    put("effort", JsonPrimitive(if (modelId == "grok-4.6") "xhigh" else "high"))
            }
            if (values.isEmpty()) remove("reasoning") else put("reasoning", JsonObject(values))
        }
        if (budget == 0 && !unsupportedEffort) put("reasoning", buildJsonObject { put("effort", "none") })
    })
}
