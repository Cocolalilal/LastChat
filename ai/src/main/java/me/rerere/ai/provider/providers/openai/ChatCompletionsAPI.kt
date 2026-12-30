package me.rerere.ai.provider.providers.openai

import me.rerere.ai.util.toProviderError

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import java.io.IOException
import kotlinx.coroutines.channels.awaitClose
import me.rerere.common.platform.PlatformLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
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
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.explicitEffortOrNull
import me.rerere.ai.provider.OpenAICompatibilityMode
import me.rerere.ai.provider.ProviderProxy
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.nvidiaReadOnlyPhoto
import me.rerere.ai.provider.supportsNvidiaFastPhotoMode
import me.rerere.ai.provider.safeNvidiaHistoryId
import me.rerere.ai.provider.hasNvidiaContent
import me.rerere.ai.util.ProviderStreamInterrupted
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.nvidiaHostedBaseUrl
import me.rerere.ai.provider.openAiChatCompletionsUrl
import me.rerere.ai.provider.supportsNvidiaVideo
import me.rerere.ai.provider.supportsNvidiaOmniAudio
import me.rerere.ai.provider.selectProviderKey
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.registry.ModelRegistry
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessageChoice
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.util.KeyOutcome
import me.rerere.ai.util.withProviderKeyFailover
import me.rerere.ai.util.streamWithProviderKeyFailover
import me.rerere.ai.util.reportHttpStatusFailure
import me.rerere.ai.util.KeyRequestException
import me.rerere.ai.util.KeyRoulette
import me.rerere.ai.util.PooledKey
import me.rerere.ai.util.json
import me.rerere.ai.util.mergeCustomBody
import me.rerere.ai.util.parseErrorDetail
import me.rerere.common.http.jsonArrayOrNull
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.urlHostOrNull
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpProxy
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformServerEvent
import me.rerere.common.platform.PlatformMediaEncoder
import kotlin.time.Clock
import kotlin.uuid.Uuid

private const val TAG = "ChatCompletionsAPI"
private const val LEADING_ASSISTANT_COMPATIBILITY_USER_PROMPT =
    "Provider compatibility marker: the conversation begins with the assistant's next message. " +
        "This is not a real user message. Do not answer, quote, or infer user intent from this marker; " +
        "use the later USER messages as the user's words."

private data class PromptCachePolicy(
    val explicitBreakpoints: Boolean,
    val topLevelCacheControl: Boolean,
    val useSingleStableBreakpoint: Boolean = false,
)

class ChatCompletionsAPI(
    private val httpClient: PlatformHttpClient,
    private val keyRoulette: KeyRoulette,
    private val mediaEncoder: PlatformMediaEncoder,
) : OpenAIImpl {
    private fun selectKey(providerSetting: ProviderSetting.OpenAI): PooledKey {
        return keyRoulette.selectProviderKey(providerSetting)
    }

    override suspend fun generateText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): MessageChunk = generateText(providerSetting, messages, params, null)

    internal suspend fun generateText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
        requestGuard: (() -> Unit)?,
    ): MessageChunk = withContext(me.rerere.ai.util.providerIoDispatcher) {
        requestGuard?.invoke()
        val requestBody =
            buildChatCompletionRequest(
                messages = messages,
                params = params,
                providerSetting = providerSetting
            )

        val encodedRequestBody = json.encodeToString(requestBody).encodeToByteArray()

        PlatformLog.i(TAG, "generateText: ${encodedRequestBody.size} encoded bytes")

        withProviderKeyFailover(keyRoulette, providerSetting, TAG) { selectedKey ->
            requestGuard?.invoke()
            val response = httpClient.execute(
                PlatformHttpRequest(
                    method = "POST",
                    url = providerSetting.openAiChatCompletionsUrl(),
                    headers = params.customHeaders.toHeaderMap()
                        .withReferHeaders(providerSetting.baseUrl, params.sessionId)
                        .withAuthAndJson(selectedKey.value),
                    body = encodedRequestBody,
                    mediaType = "application/json",
                    proxy = providerSetting.proxy.toPlatformProxy()
                )
            )
            if (response.statusCode !in 200..299) {
                val errorBody = response.body.decodeToString()
                keyRoulette.reportHttpStatusFailure(
                    key = selectedKey,
                    providerSetting = providerSetting,
                    statusCode = response.statusCode,
                    errorBody = if (providerSetting.nvidiaHostedBaseUrl() != null) null else errorBody,
                )
                if (response.statusCode in setOf(404, 410) && providerSetting.nvidiaHostedBaseUrl() != null) {
                    throw me.rerere.ai.provider.NvidiaDeploymentNotFound(providerSetting.id, response.statusCode, params.model.modelId)
                }
                throw KeyRequestException(
                    statusCode = response.statusCode,
                    message = if (providerSetting.nvidiaHostedBaseUrl() != null)
                        nvidiaInferenceFailure(response.statusCode, params.model.modelId)
                    else "Failed to get response: ${response.statusCode} $errorBody",
                )
            }
            keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)

            val bodyStr = response.body.decodeToString()
            val bodyJson = json.parseToJsonElement(bodyStr).jsonObject

            // 从 JsonObject 中提取必要的信息
            val id = bodyJson["id"]?.jsonPrimitive?.contentOrNull ?: ""
            val model = bodyJson["model"]?.jsonPrimitive?.contentOrNull ?: ""
            val choice = bodyJson["choices"]?.jsonArray?.get(0)?.jsonObject ?: error("choices is null")

            val message = choice["message"]?.jsonObject ?: throw Exception("message is null")
            val finishReason = choice["finish_reason"]
                ?.jsonPrimitive
                ?.content
                ?: "unknown"
            val usage = parseTokenUsage(bodyJson["usage"] as? JsonObject)
            val veniceCitations = parseVeniceCitations(bodyJson)
            val parsedMessage = parseMessage(message).let { msg ->
                if (veniceCitations.isEmpty()) msg else msg.copy(annotations = (msg.annotations + veniceCitations).distinct())
            }

            MessageChunk(
                id = id,
                model = model,
                choices = listOf(
                    UIMessageChoice(
                        index = 0,
                        delta = null,
                        message = parsedMessage,
                        finishReason = finishReason
                    )
                ),
                usage = usage,
                nvidiaReportedUsage = me.rerere.ai.provider.nvidiaReportedUsage(bodyJson["usage"] as? JsonObject),
            )
        }
    }

    override suspend fun streamText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): Flow<MessageChunk> = streamText(providerSetting, messages, params, null)

    internal fun streamText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
        requestGuard: (() -> Unit)?,
    ): Flow<MessageChunk> =
        streamWithProviderKeyFailover(keyRoulette, providerSetting, TAG) { selectedKey ->
            requestGuard?.invoke()
            streamTextWithKey(providerSetting, messages, params, selectedKey, requestGuard)
        }

    private fun streamTextWithKey(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
        selectedKey: PooledKey,
        requestGuard: (() -> Unit)?,
    ): Flow<MessageChunk> = callbackFlow {
        requestGuard?.invoke()
        val requestBody = buildChatCompletionRequest(
            messages = messages,
            params = params,
            providerSetting = providerSetting,
            stream = true,
        )
        val encodedRequestBody = json.encodeToString(requestBody).encodeToByteArray()
        val request = PlatformHttpRequest(
            method = "POST",
            url = providerSetting.openAiChatCompletionsUrl(),
            headers = params.customHeaders.toHeaderMap()
                .withReferHeaders(providerSetting.baseUrl, params.sessionId)
                .withAuthAndJson(selectedKey.value),
            body = encodedRequestBody,
            mediaType = "application/json",
            proxy = providerSetting.proxy.toPlatformProxy()
        )

        PlatformLog.i(TAG, "streamText: ${encodedRequestBody.size} encoded bytes")

        val hosted = providerSetting.nvidiaHostedBaseUrl() != null
        var hasEmittedChunk = false
        var hasUsableOutput = false
        var completed = false
        val job = launch {
            try {
                requestGuard?.invoke()
                httpClient.streamEvents(request).collect { event ->
                    when (event) {
                        is PlatformServerEvent.Open -> Unit
                        PlatformServerEvent.Closed -> {
                            // Hosted streams need a finish marker: a clean socket EOF can still
                            // truncate a reply. Do not execute partial tool calls on such a close.
                            if (hosted && (!completed || !hasUsableOutput)) {
                                close(ProviderStreamInterrupted(hasUsableOutput))
                                return@collect
                            }
                            if (hasEmittedChunk) {
                                keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)
                            }
                            close()
                        }
                        is PlatformServerEvent.Failure -> {
                            val statusCode = event.statusCode ?: 0
                            if (statusCode in 200..299 || (hosted && statusCode == 0)) {
                                // The HTTP handshake succeeded (or no response arrived); failure
                                // is in the transport stream, not an HTTP rejection. Do not report
                                // a false key failure, leak the remote body or replay emitted output.
                                close(ProviderStreamInterrupted(hasUsableOutput))
                                return@collect
                            }
                            val cause = parseStreamFailure(event)
                            if (statusCode != 0) {
                                keyRoulette.reportHttpStatusFailure(
                                    key = selectedKey,
                                    providerSetting = providerSetting,
                                    statusCode = statusCode,
                                    errorBody = if (providerSetting.nvidiaHostedBaseUrl() != null) null else event.body ?: event.message,
                                )
                                close(
                                    if (statusCode in setOf(404, 410) && providerSetting.nvidiaHostedBaseUrl() != null)
                                        me.rerere.ai.provider.NvidiaDeploymentNotFound(providerSetting.id, statusCode, params.model.modelId)
                                    else KeyRequestException(
                                        statusCode = statusCode,
                                        message = if (providerSetting.nvidiaHostedBaseUrl() != null)
                                            nvidiaInferenceFailure(statusCode, params.model.modelId)
                                        else cause.message ?: "Stream failed #$statusCode",
                                        cause = if (providerSetting.nvidiaHostedBaseUrl() != null) null else cause,
                                    )
                                )
                            } else {
                                close(cause)
                            }
                        }
                        is PlatformServerEvent.Event -> {
                            if (event.event == "error") {
                                close(me.rerere.ai.util.providerHttpError(null, event.data))
                                return@collect
                            }
                            if (event.data == "[DONE]") {
                                completed = true
                                if (hosted && !hasUsableOutput) {
                                    close(ProviderStreamInterrupted(false))
                                    return@collect
                                }
                                keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)
                                close()
                                return@collect
                            }
                            try {
                                parseStreamData(event.data).forEach { chunk ->
                                    hasEmittedChunk = true
                                    hasUsableOutput = hasUsableOutput || chunk.hasNvidiaContent() ||
                                        chunk.choices.any { choice ->
                                            (choice.delta?.parts.orEmpty() + choice.message?.parts.orEmpty()).any {
                                                it is UIMessagePart.Reasoning || it is UIMessagePart.Thinking
                                            }
                                        }
                                    completed = completed || chunk.choices.any { choice ->
                                        choice.finishReason in setOf("stop", "length", "tool_calls", "function_call", "content_filter")
                                    }
                                    send(chunk)
                                }
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (e: Throwable) {
                                close(e)
                            }
                        }
                    }
                }
                // Some platform adapters end the flow without delivering a Closed event.
                // Explicitly close the callbackFlow instead of leaving a hung request.
                if (hosted && (!completed || !hasUsableOutput)) close(ProviderStreamInterrupted(hasUsableOutput)) else close()
            } catch (cancel: CancellationException) {
                // A revision guard may cancel this child while the callbackFlow is
                // otherwise alive. Close it so no stale request waits indefinitely.
                close(cancel)
                throw cancel
            } catch (_: IOException) {
                // close(cause) preserves already buffered chunks, unlike cancel(cause).
                close(ProviderStreamInterrupted(hasUsableOutput))
            }
        }

        awaitClose {
            job.cancel()
        }
    }

    private fun parseStreamData(data: String): List<MessageChunk> {
        return data
            .trim()
            .split("\n")
            .filter { it.isNotBlank() }
            .map { json.parseToJsonElement(it).jsonObject }
            .map { jsonObject ->
                val error = jsonObject["error"]
                if (error != null) {
                    throw error.parseErrorDetail()
                }
                val id = jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: ""
                val model = jsonObject["model"]?.jsonPrimitive?.contentOrNull ?: ""

                val choices = jsonObject["choices"]?.jsonArray ?: JsonArray(emptyList())
                val veniceCitations = parseVeniceCitations(jsonObject)
                val choiceList = buildList {
                    if (choices.isNotEmpty()) {
                        val choice = choices[0].jsonObject
                        val message = choice["delta"]?.jsonObject ?: choice["message"]?.jsonObject
                            ?: throw Exception("delta/message is null")
                        val finishReason = choice["finish_reason"]?.jsonPrimitive?.contentOrNull
                            ?: "unknown"
                        val parsedDelta = parseMessage(message).let { msg ->
                            if (veniceCitations.isEmpty()) msg
                            else msg.copy(annotations = (msg.annotations + veniceCitations).distinct())
                        }
                        add(
                            UIMessageChoice(
                                index = 0,
                                delta = parsedDelta,
                                message = null,
                                finishReason = finishReason,
                            )
                        )
                    } else if (veniceCitations.isNotEmpty()) {
                        add(
                            UIMessageChoice(
                                index = 0,
                                delta = UIMessage(
                                    role = MessageRole.ASSISTANT,
                                    parts = listOf(UIMessagePart.Text("")),
                                    annotations = veniceCitations,
                                ),
                                message = null,
                                finishReason = "unknown",
                            )
                        )
                    }
                }
                val usage = parseTokenUsage(jsonObject["usage"] as? JsonObject)

                MessageChunk(
                    id = id,
                    model = model,
                    choices = choiceList,
                    usage = usage,
                    nvidiaReportedUsage = me.rerere.ai.provider.nvidiaReportedUsage(jsonObject["usage"] as? JsonObject),
                )
            }
    }

    private fun nvidiaInferenceFailure(code: Int, model: String): String {
        val detail = when (code) {
            401, 403 -> "Check your saved key and account access."
            402, 429 -> "Check the account's credit or rate limit."
            else -> "See the NVIDIA connection test for this model."
        }
        return "NVIDIA model '${safeNvidiaHistoryId(model)}' returned HTTP $code at /v1/chat/completions. $detail"
    }

    private fun parseStreamFailure(event: PlatformServerEvent.Failure): Throwable = event.toProviderError()



    internal fun buildRequestPayload(
        messages: List<UIMessage>,
        params: TextGenerationParams,
        providerSetting: ProviderSetting.OpenAI,
        stream: Boolean = false,
    ): JsonObject = buildChatCompletionRequest(messages, params, providerSetting, stream)

    private fun buildChatCompletionRequest(
        messages: List<UIMessage>,
        params: TextGenerationParams,
        providerSetting: ProviderSetting.OpenAI,
        stream: Boolean = false,
    ): JsonObject {
        require(!params.model.isNvidiaAuto()) { "NVIDIA Auto is a local routing choice, not an inference model ID." }
        val host = providerSetting.baseUrl.urlHostOrNull().orEmpty()
        val isVenice = me.rerere.ai.provider.providers.venice.VeniceEndpoint.matches(providerSetting.baseUrl)
        val fastNvidiaPhoto = providerSetting.isNvidiaNim() && params.thinkingBudget == 0 &&
            params.model.modelId.supportsNvidiaFastPhotoMode() && nvidiaReadOnlyPhoto(messages, params)
        return buildJsonObject {
            put("model", params.model.modelId)
            if (host == "openrouter.ai" && !params.sessionId.isNullOrBlank()) {
                put("session_id", params.sessionId)
            }
            if (providerSetting.shouldIncludePromptCacheKey(host) && !params.sessionId.isNullOrBlank()) {
                put("prompt_cache_key", params.sessionId)
            }
            val processedMessages = if (!isVenice && !fastNvidiaPhoto &&
                params.model.abilities.contains(ModelAbility.REASONING) &&
                ReasoningLevel.fromBudgetTokens(params.thinkingBudget) == ReasoningLevel.OFF) {
                // If reasoning is OFF but it's a reasoning model, inject an empty think tag as an assistant prefill
                // This tricks models like Qwen 3.5 into believing they have already completed their reasoning phase
                val mutableMessages = messages.toMutableList()
                mutableMessages.add(
                    UIMessage(
                        role = MessageRole.ASSISTANT,
                        parts = listOf(UIMessagePart.Text("<think></think>\n"))
                    )
                )
                mutableMessages
            } else {
                messages
            }

            val safeMessages = mutableListOf<UIMessage>()
            var lastNonSystemRole: MessageRole? = null
            for (msg in processedMessages) {
                if (msg.role == MessageRole.ASSISTANT && lastNonSystemRole == null) {
                    safeMessages.add(
                        UIMessage(
                            role = MessageRole.USER,
                            parts = listOf(UIMessagePart.Text(LEADING_ASSISTANT_COMPATIBILITY_USER_PROMPT))
                        )
                    )
                    lastNonSystemRole = MessageRole.USER
                }
                safeMessages.add(msg)
                if (msg.role != MessageRole.SYSTEM) {
                    lastNonSystemRole = msg.role
                }
            }

            val promptCachePolicy = providerSetting.promptCachePolicy(host, params.model.modelId)
            if (promptCachePolicy.topLevelCacheControl) {
                put("cache_control", buildPromptCacheControl())
            }

            put(
                "messages",
                buildMessages(
                    messages = safeMessages,
                    providerSetting = providerSetting,
                    host = host,
                    modelId = params.model.modelId,
                    promptCachePolicy = promptCachePolicy
                )
            )

            if (isModelAllowTemperature(params.model)) {
                if (params.temperature != null) put("temperature", params.temperature)
                if (params.topP != null) put("top_p", params.topP)
            }
            if (params.maxTokens != null) put("max_tokens", params.maxTokens)

            put("stream", stream)
            if (stream) {
                // Some providers don't support stream_options
                if (providerSetting.shouldIncludeStreamOptions(host)) {
                    put("stream_options", buildJsonObject {
                        put("include_usage", true)
                    })
                }
            }

            // open router适配
            if(providerSetting.shouldIncludeImageModalities(host)) {
                if(params.model.outputModalities.contains(Modality.IMAGE)) {
                    put("modalities", buildJsonArray {
                        add("image")
                        add("text")
                    })
                }
            }

            if (fastNvidiaPhoto) {
                // NVIDIA's Nano Omni model card supports this exact template control; Super VL's
                // API reference documents reasoning_effort=none. No synthetic assistant prefill.
                if (params.model.modelId.equals("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning", true)) {
                    put("chat_template_kwargs", buildJsonObject { put("enable_thinking", false) })
                } else {
                    put("reasoning_effort", "none")
                }
            } else if (params.model.abilities.contains(ModelAbility.REASONING)) {
                val level = ReasoningLevel.fromBudgetTokens(params.thinkingBudget)
                val catalogBodies = params.model.reasoningBehavior?.bodiesFor(level)
                    ?.takeIf { it.isNotEmpty() }
                    ?: providerSetting.reasoningBehavior?.bodiesFor(level)?.takeIf { it.isNotEmpty() }

                if (catalogBodies != null) {
                    catalogBodies.forEach { body ->
                        if (body.key.isNotBlank()) {
                            put(body.key, body.value)
                        }
                    }
                } else when (host) {
                    "openrouter.ai" -> {
                        // https://openrouter.ai/docs/use-cases/reasoning-tokens
                        put("reasoning", buildJsonObject {
                            if (level != ReasoningLevel.AUTO) put("max_tokens", params.thinkingBudget ?: 0)
                            if (!level.isEnabled) {
                                put("enabled", false)
                            }
                        })
                    }

                    "dashscope.aliyuncs.com" -> {
                        // 阿里云百炼
                        // https://bailian.console.aliyun.com/console?tab=doc#/doc/?type=model&url=https%3A%2F%2Fhelp.aliyun.com%2Fdocument_detail%2F2870973.html&renderType=iframe
                        put("enable_thinking", level.isEnabled)
                        if (level != ReasoningLevel.AUTO) put("thinking_budget", params.thinkingBudget ?: 0)
                    }

                    "ark.cn-beijing.volces.com" -> {
                        // 豆包 (火山)
                        put("thinking", buildJsonObject {
                            put("type", if (!level.isEnabled) "disabled" else "enabled")
                        })
                    }

                    "api.mistral.ai" -> {
                        // Mistral 不支持
                    }

                    "chat.intern-ai.org.cn" -> {
                        // 书生
                        // https://internlm.intern-ai.org.cn/api/document?lang=zh
                        put("thinking_mode", level.isEnabled)
                    }

                    "api.siliconflow.cn" -> {
                        // https://docs.siliconflow.cn/cn/userguide/capabilities/reasoning#3-1-api-%E5%8F%82%E6%95%B0
                        val modelId = params.model.modelId
                        if(modelId.contains("DeepSeek-V3.1") || modelId.contains("GLM-4.5") || modelId.contains("Qwen3-8B")) {
                            put("enable_thinking", level.isEnabled)
                        }
                    }

                    "open.bigmodel.cn" -> {
                        put("thinking", buildJsonObject {
                            put("type", if (!level.isEnabled) "disabled" else "enabled")
                        })
                    }

                    "api.venice.ai" -> {
                        // https://docs.venice.ai/guides/features/reasoning-models
                        if (level == ReasoningLevel.OFF) {
                            put("reasoning", buildJsonObject {
                                put("enabled", false)
                            })
                        } else if (level != ReasoningLevel.AUTO) {
                            val effort = level.effort
                            put("reasoning_effort", effort)
                            put("reasoning", buildJsonObject {
                                put("effort", effort)
                            })
                        }
                    }

                    else -> {
                        // OpenAI 官方
                        // 支持 "none", "low", "medium", "high", "max"
                        if (level != ReasoningLevel.AUTO && level != ReasoningLevel.OFF) {
                            params.model.reasoningConfig.explicitEffortOrNull(level)?.let { put("reasoning_effort", it) }
                        } else if (level == ReasoningLevel.OFF) {
                            // Suppress reasoning mode on local fast-tier LLMs (e.g. LM Studio, vLLM, Ollama)
                            // This acts as a Jinja template override for models like Qwen 3.5
                            put("chat_template_kwargs", buildJsonObject {
                                put("enable_thinking", false)
                            })
                            if (params.model.modelId.contains(Regex("gpt-5|gpt-4o|o[134]"))) {
                                put("reasoning_effort", "none")
                            }
                        }
                    }
                }
            }

            if (params.model.abilities.contains(ModelAbility.TOOL) && params.tools.isNotEmpty()) {
                putJsonArray("tools") {
                    params.tools.forEach { tool ->
                        add(buildJsonObject {
                            put("type", "function")
                            put("function", buildJsonObject {
                                put("name", tool.name)
                                put("description", tool.description)
                                put(
                                    "parameters",
                                    json.encodeToJsonElement(
                                        tool.parameters()
                                    )
                                )
                            })
                        })
                    }
                }
            }
        }.mergeCustomBody(params.customBody).let { body ->
            // Custom JSON from a previous Auto configuration must not replace the
            // concrete hosted model selected by the router with an obsolete alias.
            if (providerSetting.nvidiaHostedBaseUrl() == null) body else buildJsonObject {
                body.forEach { (name, value) -> put(name, value) }
                put("model", params.model.modelId)
            }
        }
    }

    private fun isModelAllowTemperature(model: Model): Boolean {
        return !ModelRegistry.OPENAI_O_MODELS.match(model.modelId) && !ModelRegistry.GPT_5.match(model.modelId) &&
        !ModelRegistry.GPT_6.match(model.modelId) && !ModelRegistry.GPT_5_6.match(model.modelId)
    }

    private fun buildMessages(
        messages: List<UIMessage>,
        providerSetting: ProviderSetting.OpenAI,
        host: String,
        modelId: String,
        promptCachePolicy: PromptCachePolicy
    ) = buildJsonArray {
        val payloadBudget = mediaEncoder.maxInlineRequestChars()
        var retainedMediaChars = 0L
        fun admitMedia(value: String): String {
            if (!(value.startsWith("https:") || value.startsWith("http:"))) {
                require(value.length.toLong() <= payloadBudget - retainedMediaChars) { "Combined media exceeds the safe inline payload for this device. Send fewer or smaller excerpts; the originals remain attached." }
                retainedMediaChars += value.length
            }
            return value
        }
        val shouldReplayDeepSeekReasoning = providerSetting.shouldReplayReasoningContent(host, modelId)
        val uploadableMessages = messages.filter { it.isValidToUpload() }
        val cacheBreakpointIndices = uploadableMessages.cacheBreakpointIndices(promptCachePolicy)
        var index = 0
        while (index < uploadableMessages.size) {
            val message = uploadableMessages[index]
            if (message.role == MessageRole.TOOL) {
                val toolMessages = mutableListOf<UIMessage>()
                val messageIndices = mutableListOf<Int>()
                while (index < uploadableMessages.size && uploadableMessages[index].role == MessageRole.TOOL) {
                    toolMessages.add(uploadableMessages[index])
                    messageIndices.add(index)
                    index++
                }
                val allToolResults = toolMessages.flatMap { it.getToolResults() }
                val hasAnyActiveImages = allToolResults.any { r -> r.inspectedImages.any { it.url.isNotBlank() } }
                val shouldCacheMessage = messageIndices.any { it in cacheBreakpointIndices }
                allToolResults.forEachIndexed { resultIndex, result ->
                    add(buildJsonObject {
                        put("role", "tool")
                        put("name", result.toolName)
                        put("tool_call_id", result.toolCallId)
                        val contentText = if (result.content is JsonPrimitive && result.content.isString) {
                            result.content.content
                        } else {
                            json.encodeToString(result.content)
                        }
                        if (host == "open.bigmodel.cn") {
                            put("content", result.content)
                        } else {
                            put("content", contentText)
                        }

                        if (shouldCacheMessage && !hasAnyActiveImages && resultIndex == allToolResults.lastIndex) {
                            put("cache_control", buildPromptCacheControl())
                        }
                    })
                }
                if (hasAnyActiveImages) {
                    val provenanceLines = mutableListOf<String>()
                    val encodedImages = mutableListOf<String>()
                    allToolResults.forEach { result ->
                        val activeImages = result.inspectedImages.filter { it.url.isNotBlank() }
                        activeImages.forEachIndexed { imgIdx, img ->
                            mediaEncoder.encodeImage(img.url).onSuccess { base64Url ->
                                provenanceLines.add(me.rerere.ai.ui.buildToolImageProvenanceText(result, imgIdx + 1, img))
                                encodedImages.add(admitMedia(base64Url))
                            }.onFailure {
                                PlatformLog.w(TAG, "Tool image unavailable")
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
                                    put("type", "text")
                                    put("text", headerText)
                                    if (shouldCacheMessage) {
                                        put("cache_control", buildPromptCacheControl())
                                    }
                                })
                                encodedImages.forEach { dataUrl ->
                                    add(buildJsonObject {
                                        put("type", "image_url")
                                        put("image_url", buildJsonObject {
                                            put("url", dataUrl)
                                        })
                                    })
                                }
                            }
                        })
                    }
                }
                continue
            }
                add(buildJsonObject {
                    // role
                    put("role", JsonPrimitive(message.role.name.lowercase()))

                    // content
                    val shouldCacheMessage = index in cacheBreakpointIndices
                    val supportsNvidiaVideo = providerSetting.isNvidiaNim() && modelId.supportsNvidiaVideo()
                    val hasVideo = message.parts.any { it is UIMessagePart.Video ||
                        it is UIMessagePart.Document && it.mime.startsWith("video/") }
                    if (message.parts.isOnlyTextPart() && !shouldCacheMessage && !(supportsNvidiaVideo && hasVideo)) {
                        // 如果只是纯文本，直接赋值给content
                        put(
                            "content",
                            message.parts.filterIsInstance<UIMessagePart.Text>().first().text
                        )
                    } else {
                        // 否则，使用parts构建
                        val uploadableParts = message.parts
                            .filter { it is UIMessagePart.Text || it is UIMessagePart.Image || it is UIMessagePart.Audio ||
                                supportsNvidiaVideo && (it is UIMessagePart.Video ||
                                    it is UIMessagePart.Document && it.mime.startsWith("video/")) }
                        val cacheableTextPartIndex = if (shouldCacheMessage) {
                            uploadableParts.indexOfLast { part ->
                                part is UIMessagePart.Text && part.text.isNotBlank()
                            }
                        } else {
                            -1
                        }
                        putJsonArray("content") {
                            uploadableParts.forEachIndexed { partIndex, part ->
                                when (part) {
                                    is UIMessagePart.Text -> {
                                        add(buildJsonObject {
                                            put("type", "text")
                                            put("text", part.text)
                                            if (partIndex == cacheableTextPartIndex) {
                                                put("cache_control", buildPromptCacheControl())
                                            }
                                        })
                                    }

                                    is UIMessagePart.Image -> {
                                        add(buildJsonObject {
                                            val encoded = admitMedia(mediaEncoder.encodeImage(part.url).getOrThrow())
                                            put("type", "image_url")
                                            put("image_url", buildJsonObject { put("url", encoded) })
                                        })
                                    }

                                    is UIMessagePart.Video, is UIMessagePart.Document -> {
                                        val url = when (part) {
                                            is UIMessagePart.Video -> part.url
                                            is UIMessagePart.Document -> part.url
                                            else -> error("Expected video")
                                        }
                                        val encoded = admitMedia(mediaEncoder.encodeVideo(url).getOrThrow())
                                        add(buildJsonObject {
                                            put("type", "video_url")
                                            put("video_url", buildJsonObject { put("url", encoded) })
                                        })
                                    }

                                    is UIMessagePart.Audio -> {
                                        add(buildJsonObject {
                                            if (providerSetting.isNvidiaNim() && modelId.supportsNvidiaOmniAudio()) {
                                                put("type", "audio_url")
                                                put("audio_url", buildJsonObject {
                                                    put("url", admitMedia(mediaEncoder.encodeAudio(part.url).getOrThrow()))
                                                })
                                                return@buildJsonObject
                                            }
                                            mediaEncoder.encodeAudio(part.url, withPrefix = false).onSuccess { base64Data ->
                                                val format = if (part.url.endsWith(".wav") || part.url.startsWith("data:audio/wav")) "wav" else "mp3"
                                                put("type", "input_audio")
                                                put("input_audio", buildJsonObject {
                                                    put("data", admitMedia(base64Data))
                                                    put("format", format)
                                                })
                                            }.onFailure {
                                                throw it
                                            }
                                        })
                                    }

                                    is UIMessagePart.Reasoning,
                                    is UIMessagePart.ToolCall -> {
                                        // Reasoning and tool calls are serialized as top-level fields.
                                    }

                                    else -> {
                                        PlatformLog.w(
                                            TAG,
                                            "Unsupported message part omitted"
                                        )
                                        // DO NOTHING
                                    }
                                }
                            }
                        }
                        if (shouldReplayDeepSeekReasoning && message.role == MessageRole.ASSISTANT &&
                            message.parts.none { it is UIMessagePart.Text || it is UIMessagePart.Image || it is UIMessagePart.Audio }
                        ) {
                            put("content", "")
                        }
                    }

                    if (shouldReplayDeepSeekReasoning && message.role == MessageRole.ASSISTANT) {
                        message.parts
                            .filterIsInstance<UIMessagePart.Reasoning>()
                            .joinToString(separator = "\n") { it.reasoning }
                            .takeIf { it.isNotBlank() }
                            ?.let { reasoning ->
                                put("reasoning_content", reasoning)
                            }
                    }

                    // tool_calls
                    message.getToolCalls()
                        .takeIf { it.isNotEmpty() }
                        ?.let { toolCalls ->
                            put("tool_calls", buildJsonArray {
                                toolCalls.forEach { toolCall ->
                                    add(buildJsonObject {
                                        put("id", toolCall.toolCallId)
                                        put("type", "function")
                                        put("function", buildJsonObject {
                                            put("name", toolCall.toolName)
                                            put("arguments", toolCall.arguments)
                                        })
                                    })
                                }
                            })
                        }
                })
                index++
            }
    }

    private fun isDeepSeekCompatible(host: String, modelId: String): Boolean {
        val normalizedHost = host.lowercase()
        val normalizedModelId = modelId.lowercase()
        return normalizedHost == "api.deepseek.com" ||
            normalizedHost.endsWith(".deepseek.com") ||
            normalizedModelId.contains("deepseek")
    }

    private fun ProviderSetting.OpenAI.shouldIncludeStreamOptions(host: String): Boolean {
        return when (streamOptionsMode) {
            OpenAICompatibilityMode.ENABLED -> true
            OpenAICompatibilityMode.DISABLED -> false
            OpenAICompatibilityMode.AUTO -> host != "api.mistral.ai" && host != "open.bigmodel.cn"
        }
    }

    private fun ProviderSetting.OpenAI.shouldIncludeImageModalities(host: String): Boolean {
        return when (imageResponseModalitiesMode) {
            OpenAICompatibilityMode.ENABLED -> true
            OpenAICompatibilityMode.DISABLED -> false
            OpenAICompatibilityMode.AUTO -> host == "openrouter.ai"
        }
    }

    private fun ProviderSetting.OpenAI.shouldReplayReasoningContent(host: String, modelId: String): Boolean {
        return when (reasoningContentReplayMode) {
            OpenAICompatibilityMode.ENABLED -> true
            OpenAICompatibilityMode.DISABLED -> false
            OpenAICompatibilityMode.AUTO -> isDeepSeekCompatible(host, modelId)
        }
    }

    private fun ProviderSetting.OpenAI.shouldIncludePromptCacheKey(host: String): Boolean {
        if (promptCacheMode == OpenAICompatibilityMode.DISABLED) return false
        val normalizedHost = host.lowercase()
        return normalizedHost == "api.openai.com" ||
            normalizedHost == "api.mistral.ai" ||
            normalizedHost == "api.deepseek.com" ||
            normalizedHost == "open.bigmodel.cn" ||
            normalizedHost == "api.venice.ai" ||
            normalizedHost == "opencode.ai" ||
            normalizedHost.endsWith(".opencode.ai")
    }

    private fun ProviderSetting.OpenAI.promptCachePolicy(host: String, modelId: String): PromptCachePolicy {
        if (promptCacheMode == OpenAICompatibilityMode.ENABLED) {
            return PromptCachePolicy(
                explicitBreakpoints = true,
                topLevelCacheControl = false
            )
        }
        if (promptCacheMode == OpenAICompatibilityMode.DISABLED) {
            return PromptCachePolicy(
                explicitBreakpoints = false,
                topLevelCacheControl = false
            )
        }
        val normalizedHost = host.lowercase()
        val normalizedModelId = modelId.lowercase()
        return when {
            normalizedHost == "openrouter.ai" -> PromptCachePolicy(
                explicitBreakpoints = true,
                topLevelCacheControl = false,
                useSingleStableBreakpoint = normalizedModelId.contains("gemini")
            )

            normalizedHost == "dashscope.aliyuncs.com" &&
                (normalizedModelId.contains("qwen") || normalizedModelId.contains("deepseek")) -> PromptCachePolicy(
                explicitBreakpoints = true,
                topLevelCacheControl = false
            )

            else -> PromptCachePolicy(
                explicitBreakpoints = false,
                topLevelCacheControl = false
            )
        }
    }

    private fun buildPromptCacheControl() = buildJsonObject {
        put("type", "ephemeral")
    }

    private fun List<UIMessage>.cacheBreakpointIndices(policy: PromptCachePolicy): Set<Int> {
        if (!policy.explicitBreakpoints) return emptySet()

        val eligibleIndices = mapIndexedNotNull { index, message ->
            val hasCacheableText = message.parts.any { part ->
                (part is UIMessagePart.Text &&
                    part.text.isNotBlank() &&
                    part.text != LEADING_ASSISTANT_COMPATIBILITY_USER_PROMPT) ||
                part is UIMessagePart.ToolCall
            } || message.role == MessageRole.TOOL
            if (hasCacheableText) index else null
        }
        if (eligibleIndices.isEmpty()) return emptySet()

        if (policy.useSingleStableBreakpoint) {
            val lastUserIndex = indexOfLast { it.role == MessageRole.USER }
            return eligibleIndices
                .filter { it < lastUserIndex }
                .lastOrNull()
                ?.let { setOf(it) }
                ?: setOf(eligibleIndices.last())
        }

        return eligibleIndices.takeLast(4).toSet()
    }

    private fun parseMessage(jsonObject: JsonObject): UIMessage {
        val role = MessageRole.valueOf(
            jsonObject["role"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "ASSISTANT"
        )

        // 也许支持其他模态的输出content? 暂时只支持文本吧
        val content = jsonObject["content"]?.jsonPrimitive?.contentOrNull ?: ""
        val reasoning = jsonObject["reasoning_content"]?.jsonPrimitive?.contentOrNull
            ?: jsonObject["reasoning"]?.jsonPrimitive?.contentOrNull
            ?: jsonObject["thinking"]?.jsonPrimitive?.contentOrNull
        val toolCalls = jsonObject["tool_calls"] as? JsonArray ?: JsonArray(emptyList())
        val images = jsonObject["images"] as? JsonArray ?: JsonArray(emptyList())

        return UIMessage(
            role = role,
            parts = buildList {
                if (!reasoning.isNullOrEmpty()) {
                    add(
                        UIMessagePart.Reasoning(
                            reasoning = reasoning,
                            createdAt = Clock.System.now(),
                            finishedAt = null
                        )
                    )
                }
                toolCalls.forEach { toolCalls ->
                    val type = toolCalls.jsonObject["type"]?.jsonPrimitive?.contentOrNull
                    if (!type.isNullOrEmpty() && type != "function") error("tool call type not supported: $type")
                    val toolCallId = toolCalls.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                    val toolName =
                        toolCalls.jsonObject["function"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull
                    val arguments =
                        toolCalls.jsonObject["function"]?.jsonObject?.get("arguments")?.jsonPrimitive?.contentOrNull
                    add(
                        UIMessagePart.ToolCall(
                            toolCallId = toolCallId ?: "",
                            toolName = toolName ?: "",
                            arguments = arguments ?: ""
                        )
                    )
                }
                add(UIMessagePart.Text(content))
                images.forEach { image ->
                    val imageObject = image.jsonObjectOrNull ?: return@forEach
                    val type = imageObject["type"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                    if (type != "image_url") return@forEach
                    val url = imageObject["image_url"]?.jsonObjectOrNull?.get("url")?.jsonPrimitive?.contentOrNull ?: return@forEach
                    require(url.startsWith("data:image")) { "Only data uri is supported" }
                    add(UIMessagePart.Image(url.substringAfter("data:image/png;base64,")))
                }
            },
            annotations = parseAnnotations(
                jsonArray = jsonObject["annotations"]?.jsonArrayOrNull ?: JsonArray(
                    emptyList()
                )
            ),
        )
    }

    private fun parseAnnotations(jsonArray: JsonArray): List<UIMessageAnnotation> {
        return jsonArray.map { element ->
            val type =
                element.jsonObject["type"]?.jsonPrimitive?.contentOrNull ?: error("type is null")
            when (type) {
                "url_citation" -> {
                    UIMessageAnnotation.UrlCitation(
                        title = element.jsonObject["url_citation"]?.jsonObject?.get("title")?.jsonPrimitive?.contentOrNull
                            ?: "",
                        url = element.jsonObject["url_citation"]?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                            ?: "",
                    )
                }

                else -> error("unknown annotation type: $type")
            }
        }
    }

    private fun parseVeniceCitations(root: JsonObject): List<UIMessageAnnotation> {
        val veniceParams = root["venice_parameters"]?.jsonObjectOrNull ?: return emptyList()
        val citations = veniceParams["web_search_citations"]?.jsonArrayOrNull ?: return emptyList()
        return citations.mapNotNull { element ->
            val obj = element.jsonObjectOrNull ?: return@mapNotNull null
            val url = (obj["url"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val title = (obj["title"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            UIMessageAnnotation.UrlCitation(title = title, url = url)
        }
    }

    private fun parseTokenUsage(jsonObject: JsonObject?): TokenUsage? {
        if (jsonObject == null) return null
        val promptTokens = jsonObject["prompt_tokens"]?.jsonPrimitive?.intOrNull
        val completionTokens = jsonObject["completion_tokens"]?.jsonPrimitive?.intOrNull ?: 0
        val promptTokensDetails = jsonObject["prompt_tokens_details"]?.jsonObjectOrNull
        val inputTokensDetails = jsonObject["input_tokens_details"]?.jsonObjectOrNull
        val cacheCreationTokens = promptTokensDetails?.firstPositiveIntOrNull(
            "cache_creation_input_tokens",
            "cache_creation_tokens",
            "cache_write_tokens"
        )
            ?: inputTokensDetails?.firstPositiveIntOrNull(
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
        val cacheReadTokens = promptTokensDetails?.firstPositiveIntOrNull(
            "cached_tokens",
            "cache_read_input_tokens",
            "cache_read_tokens",
            "prompt_cache_hit_tokens"
        )
            ?: inputTokensDetails?.firstPositiveIntOrNull(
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
        val cacheMissTokens = promptTokensDetails?.firstPositiveIntOrNull("prompt_cache_miss_tokens")
            ?: inputTokensDetails?.firstPositiveIntOrNull("prompt_cache_miss_tokens")
            ?: jsonObject.firstPositiveIntOrNull("prompt_cache_miss_tokens")
            ?: 0
        val inputTokens = jsonObject["input_tokens"]?.jsonPrimitive?.intOrNull
        val effectivePromptTokens = promptTokens
            ?: inputTokens?.let { it + cacheCreationTokens + cacheReadTokens }
            ?: (cacheReadTokens + cacheMissTokens).takeIf { it > 0 }
            ?: 0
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
}
