package me.rerere.ai.provider.providers.venice

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.TokenUsage
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.ContextLimitSource
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.CustomHeader
import me.rerere.ai.provider.ImageGenerationMethod
import me.rerere.ai.provider.ImageGenerationParams
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ModelPrivacyTier
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.Provider
import me.rerere.ai.provider.ProviderProxy
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.ReasoningConfig
import me.rerere.ai.provider.ReasoningModeType
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.provider.buildEffectiveApiKeyPool
import me.rerere.ai.provider.providers.OpenAIProvider
import me.rerere.ai.provider.providers.openai.ChatCompletionsAPI
import me.rerere.ai.provider.selectProviderKey
import me.rerere.ai.registry.ModelIdNormalizer
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.ImageGenerationItem
import me.rerere.ai.ui.ImageGenerationResult
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageChoice
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.handleMessageChunk
import me.rerere.ai.util.KeyOutcome
import me.rerere.ai.util.KeyRequestException
import me.rerere.ai.util.KeyRoulette
import me.rerere.ai.util.PooledKey
import me.rerere.ai.util.formatFixed2
import me.rerere.ai.util.json
import me.rerere.ai.util.mergeCustomBody
import me.rerere.ai.util.parseErrorDetail
import me.rerere.ai.util.providerHttpError
import me.rerere.ai.util.reportHttpStatusFailure
import me.rerere.ai.util.streamWithProviderKeyFailover
import me.rerere.ai.util.toProviderError
import me.rerere.common.http.getByKey
import me.rerere.common.http.jsonArrayOrNull
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import me.rerere.common.http.urlEncode
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpProxy
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformLog
import me.rerere.common.platform.PlatformMediaEncoder
import me.rerere.common.platform.PlatformServerEvent
import kotlin.math.round
import kotlin.time.Clock

private const val TAG = "VeniceProvider"

/**
 * Full-featured Venice AI provider supporting:
 * - Complete model discovery (`GET /models?type=all`) with privacy/security tier tagging
 *   (E2EE, TEE, Private, Anonymized), capabilities, context limits, and reasoning effort options
 * - Credit/balance reporting (`GET /api_keys/rate_limits` for DIEM, USD, and bundled credits)
 * - Client-side End-to-End Encryption (E2EE) with TEE attestation verification, ephemeral
 *   secp256k1 ECDH + HKDF-SHA256 + AES-256-GCM encryption, per-chunk streaming decryption,
 *   and encrypted-channel tool calling
 * - Built-in web search, web scraping, web citations, reasoning controls, and prompt caching
 * - Native Venice image generation (`POST /image/generate`) and OpenAI-compatible embeddings
 */
class VeniceProvider(
    private val httpClient: PlatformHttpClient,
    mediaEncoder: PlatformMediaEncoder,
) : Provider<ProviderSetting.OpenAI> {
    override val supportsEmbeddings: Boolean = true

    private val keyRoulette = KeyRoulette.default()
    private val openAIProvider = OpenAIProvider(httpClient, mediaEncoder)
    private val chatCompletionsAPI = ChatCompletionsAPI(
        httpClient = httpClient,
        keyRoulette = keyRoulette,
        mediaEncoder = mediaEncoder,
    )

    override suspend fun listModels(providerSetting: ProviderSetting.OpenAI): List<Model> =
        withContext(me.rerere.ai.util.providerIoDispatcher) {
            val key = keyRoulette.selectProviderKey(providerSetting).value
            val baseUrl = providerSetting.baseUrl.trimEnd('/')
            val response = httpClient.execute(
                PlatformHttpRequest(
                    method = "GET",
                    url = "$baseUrl/models?type=all",
                    headers = buildMap {
                        if (key.isNotBlank()) put("Authorization", "Bearer $key")
                    },
                    proxy = providerSetting.proxy.toPlatformProxy(),
                )
            )
            if (response.statusCode !in 200..299) {
                error("Failed to get Venice models: ${response.statusCode} ${response.body.decodeToString()}")
            }
            parseVeniceModels(response.body.decodeToString())
        }

    override suspend fun getBalance(providerSetting: ProviderSetting.OpenAI): String =
        withContext(me.rerere.ai.util.providerIoDispatcher) {
            val keysToQuery = providerSetting.buildEffectiveApiKeyPool()
                .map { it.value }
                .filter { it.isNotBlank() }
                .distinct()
                .ifEmpty {
                    providerSetting.apiKey.split(Regex("[\\s,]+")).filter { it.isNotBlank() }.distinct()
                }
                .ifEmpty {
                    listOf(keyRoulette.selectProviderKey(providerSetting).value)
                }

            val apiPath = providerSetting.balanceOption.apiPath.ifBlank { VeniceEndpoint.DEFAULT_BALANCE_API_PATH }
            val url = if (apiPath.startsWith("http")) {
                apiPath
            } else {
                "${providerSetting.baseUrl.trimEnd('/')}$apiPath"
            }
            val resultPath = providerSetting.balanceOption.resultPath.trim()
            val useRichVeniceFormat = isDefaultVeniceBalanceConfig(apiPath, resultPath)

            val responses = coroutineScope {
                keysToQuery.map { key ->
                    async {
                        runCatching {
                            val response = httpClient.execute(
                                PlatformHttpRequest(
                                    method = "GET",
                                    url = url,
                                    headers = mapOf("Authorization" to "Bearer $key"),
                                    proxy = providerSetting.proxy.toPlatformProxy(),
                                )
                            )
                            if (response.statusCode !in 200..299) {
                                error("Failed to get balance: ${response.statusCode} ${response.body.decodeToString()}")
                            }
                            json.parseToJsonElement(response.body.decodeToString()).jsonObjectOrNull
                                ?: error("Invalid JSON balance response")
                        }
                    }
                }.awaitAll()
            }

            val successfulBodies = responses.mapNotNull { it.getOrNull() }
            if (successfulBodies.isEmpty()) {
                val firstError = responses.firstNotNullOfOrNull { it.exceptionOrNull() }
                throw firstError ?: error("Failed to get Venice balance")
            }

            if (useRichVeniceFormat) {
                formatAggregatedVeniceBalances(successfulBodies)
            } else {
                val values = successfulBodies.map { it.getByKey(resultPath) }
                val numeric = values.mapNotNull { it.trim().toDoubleOrNull() }
                if (numeric.size == values.size && numeric.isNotEmpty()) {
                    formatMoney(numeric.sum())
                } else {
                    values.joinToString(" | ")
                }
            }
        }

    override suspend fun streamText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): Flow<MessageChunk> {
        if (VeniceEndpoint.isE2EEModel(params.model)) {
            return streamWithProviderKeyFailover(keyRoulette, providerSetting, TAG) { selectedKey ->
                streamE2EETextWithKey(providerSetting, messages, params, selectedKey)
            }
        }
        val veniceParams = withVeniceDefaults(params)
        return openAIProvider.streamText(providerSetting, messages, veniceParams)
    }

    override suspend fun generateText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
    ): MessageChunk {
        if (VeniceEndpoint.isE2EEModel(params.model)) {
            var result = listOf(UIMessage.assistant(""))
            var usage: TokenUsage? = null
            var id = ""
            var finishReason = "stop"
            streamText(providerSetting, messages, params).collect { chunk ->
                result = result.handleMessageChunk(chunk, params.model)
                if (chunk.usage != null) usage = chunk.usage
                if (chunk.id.isNotBlank()) id = chunk.id
                chunk.choices.firstOrNull()?.finishReason?.takeIf { it.isNotBlank() && it != "unknown" }?.let {
                    finishReason = it
                }
            }
            return MessageChunk(
                id = id,
                model = params.model.modelId,
                choices = listOf(UIMessageChoice(0, null, result.last(), finishReason)),
                usage = usage,
            )
        }
        val veniceParams = withVeniceDefaults(params)
        return openAIProvider.generateText(providerSetting, messages, veniceParams)
    }

    override suspend fun generateImage(
        providerSetting: ProviderSetting,
        params: ImageGenerationParams,
    ): ImageGenerationResult = withContext(me.rerere.ai.util.providerIoDispatcher) {
        require(providerSetting is ProviderSetting.OpenAI) { "Expected OpenAI provider setting for Venice" }
        val key = keyRoulette.selectProviderKey(providerSetting).value
        val modelId = params.model.modelId
        val usePixelCanvas = isPixelCanvasImageModel(modelId)

        val requestJson = buildJsonObject {
            put("model", modelId)
            put("prompt", params.prompt)
            put("variants", params.numOfImages.coerceIn(1, 4))
            put("format", "png")
            put("return_binary", false)
            if (usePixelCanvas) {
                val (width, height) = when (params.aspectRatio) {
                    ImageAspectRatio.SQUARE -> 1024 to 1024
                    ImageAspectRatio.LANDSCAPE -> 1280 to 720
                    ImageAspectRatio.PORTRAIT -> 720 to 1280
                }
                put("width", width)
                put("height", height)
            } else {
                put(
                    "aspect_ratio",
                    when (params.aspectRatio) {
                        ImageAspectRatio.SQUARE -> "1:1"
                        ImageAspectRatio.LANDSCAPE -> "16:9"
                        ImageAspectRatio.PORTRAIT -> "9:16"
                    }
                )
            }
        }.mergeCustomBody(params.customBody)

        val encoded = json.encodeToString(requestJson)
        val response = httpClient.execute(
            PlatformHttpRequest(
                method = "POST",
                url = "${providerSetting.baseUrl.trimEnd('/')}/image/generate",
                headers = params.customHeaders.toHeaderMap() + mapOf(
                    "Authorization" to "Bearer $key",
                    "Content-Type" to "application/json",
                ),
                body = encoded.encodeToByteArray(),
                mediaType = "application/json",
                proxy = providerSetting.proxy.toPlatformProxy(),
            )
        )
        if (response.statusCode !in 200..299) {
            error("Failed to generate Venice image: ${response.statusCode} ${response.body.decodeToString()}")
        }

        val bodyJson = json.parseToJsonElement(response.body.decodeToString()).jsonObjectOrNull
            ?: error("Invalid Venice image response")
        val images = bodyJson["images"]?.jsonArrayOrNull
            ?: error("No images in Venice response")
        if (images.isEmpty()) {
            error("Venice returned no images (possibly rejected by content policy)")
        }
        val items = images.mapNotNull { elem ->
            val raw = elem.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val mimeType = when {
                raw.startsWith("data:image/webp;base64,") -> "image/webp"
                raw.startsWith("data:image/jpeg;base64,") -> "image/jpeg"
                raw.startsWith("data:image/png;base64,") -> "image/png"
                else -> "image/png"
            }
            val b64 = if (raw.startsWith("data:")) raw.substringAfter("base64,") else raw
            ImageGenerationItem(data = b64, mimeType = mimeType)
        }
        if (items.isEmpty()) {
            error("Venice image response contained no valid image data")
        }
        ImageGenerationResult(items = items)
    }

    override suspend fun createEmbedding(
        providerSetting: ProviderSetting.OpenAI,
        input: List<String>,
        model: Model,
    ): List<List<Float>> = openAIProvider.createEmbedding(providerSetting, input, model)

    private fun streamE2EETextWithKey(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
        selectedKey: PooledKey,
    ): Flow<MessageChunk> = callbackFlow {
        val clientKeyPair = Secp256k1.generateKeyPair()
        val job = launch {
            try {
                val baseUrl = providerSetting.baseUrl.trimEnd('/')
                val clientNonce = VeniceE2EE.generateClientNonceHex()

                // 1. Fetch & verify TEE attestation before encrypting anything
                val attestationResponse = httpClient.execute(
                    PlatformHttpRequest(
                        method = "GET",
                        url = "$baseUrl/tee/attestation?model=${params.model.modelId.urlEncode()}&nonce=$clientNonce",
                        headers = mapOf("Authorization" to "Bearer ${selectedKey.value}"),
                        proxy = providerSetting.proxy.toPlatformProxy(),
                    )
                )
                if (attestationResponse.statusCode !in 200..299) {
                    val errBody = attestationResponse.body.decodeToString()
                    keyRoulette.reportHttpStatusFailure(
                        key = selectedKey,
                        providerSetting = providerSetting,
                        statusCode = attestationResponse.statusCode,
                        errorBody = errBody,
                    )
                    throw KeyRequestException(
                        statusCode = attestationResponse.statusCode,
                        message = "Venice TEE attestation failed (${attestationResponse.statusCode}): $errBody",
                    )
                }
                val attestationJson = json.parseToJsonElement(attestationResponse.body.decodeToString()).jsonObjectOrNull
                    ?: error("Invalid Venice TEE attestation JSON")
                val verified = VeniceE2EE.verifyAttestation(
                    attestation = attestationJson,
                    expectedModelId = params.model.modelId,
                    expectedNonceHex = clientNonce,
                )
                PlatformLog.i(
                    TAG,
                    "Venice E2EE attestation verified for ${params.model.modelId} (tee=${verified.teeProvider ?: "unknown"})"
                )

                // 2. Fold tools into encrypted prompt channel when tools are enabled
                val useEncryptedTools = params.model.abilities.contains(ModelAbility.TOOL) && params.tools.isNotEmpty()
                val preparedMessages = if (useEncryptedTools) {
                    E2EEToolCalling.foldMessagesWithTools(messages, params.tools)
                } else {
                    messages
                }
                val e2eeVeniceParams = buildJsonObject {
                    put("enable_e2ee", true)
                    put("include_venice_system_prompt", false)
                    if (params.model.abilities.contains(ModelAbility.REASONING) &&
                        ReasoningLevel.fromBudgetTokens(params.thinkingBudget) == ReasoningLevel.OFF
                    ) {
                        put("disable_thinking", true)
                    }
                }
                val e2eeParams = params.copy(
                    tools = emptyList(), // Never leak tool schemas in plaintext outside the enclave
                    builtInTools = emptySet(), // E2EE disables server-side web search/scraping
                    customBody = listOf(CustomBody("venice_parameters", e2eeVeniceParams)) + params.customBody,
                )

                val rawRequestBody = chatCompletionsAPI.buildRequestPayload(
                    messages = preparedMessages,
                    params = e2eeParams,
                    providerSetting = providerSetting,
                    stream = true,
                )

                // 3. Encrypt every message in the messages array
                val rawMessages = rawRequestBody["messages"]?.jsonArrayOrNull ?: JsonArray(emptyList())
                val encryptedMessages = VeniceE2EE.encryptMessagesArray(rawMessages, verified.modelPublicKeyHex)
                val encryptedBody = JsonObject(
                    rawRequestBody.toMutableMap().apply {
                        put("messages", encryptedMessages)
                        remove("tools")
                    }
                )

                val e2eeHeaders = VeniceE2EE.buildE2EEHeaders(
                    clientPublicKeyHex = clientKeyPair.publicKeyHex,
                    modelPublicKeyHex = verified.modelPublicKeyHex,
                )
                val request = PlatformHttpRequest(
                    method = "POST",
                    url = "$baseUrl${providerSetting.chatCompletionsPath}",
                    headers = params.customHeaders.toHeaderMap() +
                        e2eeHeaders +
                        mapOf(
                            "Authorization" to "Bearer ${selectedKey.value}",
                            "Content-Type" to "application/json",
                        ),
                    body = json.encodeToString(encryptedBody).encodeToByteArray(),
                    mediaType = "application/json",
                    proxy = providerSetting.proxy.toPlatformProxy(),
                )

                // 4. Stream and decrypt every chunk client-side
                val toolParser = if (useEncryptedTools) E2EEToolCalling.StreamParser(params.tools) else null
                var lastId = ""
                var lastModel = params.model.modelId
                var hasEmittedChunk = false

                suspend fun flushToolParser() {
                    val parser = toolParser ?: return
                    val tail = parser.flush()
                    if (tail.text.isNotEmpty() || tail.toolCalls.isNotEmpty()) {
                        val parts = buildList {
                            tail.toolCalls.forEach { add(it) }
                            if (tail.text.isNotEmpty()) add(UIMessagePart.Text(tail.text))
                        }
                        send(
                            MessageChunk(
                                id = lastId,
                                model = lastModel,
                                choices = listOf(
                                    UIMessageChoice(
                                        index = 0,
                                        delta = UIMessage(role = MessageRole.ASSISTANT, parts = parts),
                                        message = null,
                                        finishReason = if (parser.sawToolCall) "tool_calls" else "stop",
                                    )
                                ),
                                usage = null,
                            )
                        )
                    }
                }

                httpClient.streamEvents(request).collect { event ->
                    when (event) {
                        is PlatformServerEvent.Open -> Unit
                        PlatformServerEvent.Closed -> {
                            flushToolParser()
                            if (hasEmittedChunk) {
                                keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)
                            }
                            close()
                        }

                        is PlatformServerEvent.Failure -> {
                            val statusCode = event.statusCode ?: 0
                            val cause = event.toProviderError()
                            if (statusCode != 0) {
                                keyRoulette.reportHttpStatusFailure(
                                    key = selectedKey,
                                    providerSetting = providerSetting,
                                    statusCode = statusCode,
                                    errorBody = event.body ?: event.message,
                                )
                                close(
                                    KeyRequestException(
                                        statusCode = statusCode,
                                        message = cause.message ?: "Venice E2EE stream failed #$statusCode",
                                        cause = cause,
                                    )
                                )
                            } else {
                                close(cause)
                            }
                        }

                        is PlatformServerEvent.Event -> {
                            if (event.event == "error") {
                                close(providerHttpError(null, event.data))
                                return@collect
                            }
                            if (event.data == "[DONE]") {
                                flushToolParser()
                                keyRoulette.reportOutcome(selectedKey.id, KeyOutcome.Success)
                                close()
                                return@collect
                            }
                            val chunks = parseAndDecryptE2EEStreamData(
                                data = event.data,
                                clientPrivateKey = clientKeyPair.privateKey,
                                toolParser = toolParser,
                            )
                            for (chunk in chunks) {
                                if (chunk.id.isNotBlank()) lastId = chunk.id
                                if (chunk.model.isNotBlank()) lastModel = chunk.model
                                hasEmittedChunk = true
                                send(chunk)
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                close(t)
            } finally {
                clientKeyPair.zeroize()
            }
        }
        awaitClose {
            job.cancel()
            clientKeyPair.zeroize()
        }
    }

    private fun parseAndDecryptE2EEStreamData(
        data: String,
        clientPrivateKey: ByteArray,
        toolParser: E2EEToolCalling.StreamParser?,
    ): List<MessageChunk> {
        return data
            .trim()
            .split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val obj = json.parseToJsonElement(line).jsonObjectOrNull ?: return@mapNotNull null
                val error = obj["error"]
                if (error != null) {
                    throw error.parseErrorDetail()
                }
                val id = obj["id"]?.jsonPrimitiveOrNull?.contentOrNull.orEmpty()
                val model = obj["model"]?.jsonPrimitiveOrNull?.contentOrNull.orEmpty()
                val usage = parseUsage(obj["usage"]?.jsonObjectOrNull)

                val choices = obj["choices"]?.jsonArrayOrNull ?: JsonArray(emptyList())
                val choiceList = buildList {
                    if (choices.isNotEmpty()) {
                        val choiceObj = choices[0].jsonObjectOrNull ?: return@buildList
                        val deltaObj = choiceObj["delta"]?.jsonObjectOrNull
                            ?: choiceObj["message"]?.jsonObjectOrNull
                            ?: return@buildList
                        val roleStr = deltaObj["role"]?.jsonPrimitiveOrNull?.contentOrNull?.uppercase() ?: "ASSISTANT"
                        val role = runCatching { MessageRole.valueOf(roleStr) }.getOrDefault(MessageRole.ASSISTANT)
                        var finishReason = choiceObj["finish_reason"]?.jsonPrimitiveOrNull?.contentOrNull

                        val rawContent = deltaObj["content"]?.jsonPrimitiveOrNull?.contentOrNull.orEmpty()
                        val decryptedContent = if (rawContent.isNotEmpty() && VeniceE2EE.isHexEncrypted(rawContent)) {
                            VeniceE2EE.decryptChunk(rawContent, clientPrivateKey)
                        } else {
                            rawContent
                        }

                        val rawReasoning = deltaObj["reasoning_content"]?.jsonPrimitiveOrNull?.contentOrNull
                            ?: deltaObj["reasoning"]?.jsonPrimitiveOrNull?.contentOrNull
                            ?: deltaObj["thinking"]?.jsonPrimitiveOrNull?.contentOrNull
                        val decryptedReasoning = when {
                            rawReasoning.isNullOrEmpty() -> null
                            VeniceE2EE.isHexEncrypted(rawReasoning) -> VeniceE2EE.decryptChunk(rawReasoning, clientPrivateKey)
                            else -> rawReasoning
                        }

                        val parts = buildList {
                            if (!decryptedReasoning.isNullOrEmpty()) {
                                add(
                                    UIMessagePart.Reasoning(
                                        reasoning = decryptedReasoning,
                                        createdAt = Clock.System.now(),
                                        finishedAt = null,
                                    )
                                )
                            }
                            if (toolParser != null) {
                                val parsed = toolParser.push(decryptedContent)
                                parsed.toolCalls.forEach { add(it) }
                                if (parsed.text.isNotEmpty()) {
                                    add(UIMessagePart.Text(parsed.text))
                                } else if (parsed.toolCalls.isEmpty() && decryptedReasoning.isNullOrEmpty()) {
                                    add(UIMessagePart.Text(""))
                                }
                                if (finishReason == "stop" && toolParser.sawToolCall) {
                                    finishReason = "tool_calls"
                                }
                            } else {
                                add(UIMessagePart.Text(decryptedContent))
                            }
                        }

                        add(
                            UIMessageChoice(
                                index = 0,
                                delta = UIMessage(role = role, parts = parts),
                                message = null,
                                finishReason = finishReason ?: "unknown",
                            )
                        )
                    }
                }

                MessageChunk(
                    id = id,
                    model = model,
                    choices = choiceList,
                    usage = usage,
                )
            }
    }

    private fun withVeniceDefaults(params: TextGenerationParams): TextGenerationParams {
        val veniceDefaults = buildJsonObject {
            put("include_venice_system_prompt", false)
            if (params.model.abilities.contains(ModelAbility.REASONING) &&
                ReasoningLevel.fromBudgetTokens(params.thinkingBudget) == ReasoningLevel.OFF
            ) {
                put("disable_thinking", true)
            }
            if (BuiltInTools.Search in params.builtInTools) {
                put("enable_web_search", "auto")
                put("enable_web_citations", true)
                put("include_search_results_in_stream", true)
            }
            if (BuiltInTools.UrlContext in params.builtInTools) {
                put("enable_web_scraping", true)
            }
        }
        return params.copy(
            customBody = listOf(CustomBody("venice_parameters", veniceDefaults)) + params.customBody
        )
    }

    companion object {
        internal fun parseVeniceModels(body: String): List<Model> {
            val root = json.parseToJsonElement(body).jsonObjectOrNull ?: return emptyList()
            val data = root["data"]?.jsonArrayOrNull ?: return emptyList()

            return data.mapNotNull { element ->
                val obj = element.jsonObjectOrNull ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val spec = obj["model_spec"]?.jsonObjectOrNull
                if (spec?.get("offline")?.jsonPrimitiveOrNull?.booleanOrNull == true) {
                    return@mapNotNull null
                }

                val rawType = obj["type"]?.jsonPrimitiveOrNull?.contentOrNull?.lowercase() ?: "text"
                val modelType = when (rawType) {
                    "text" -> ModelType.CHAT
                    "image" -> ModelType.IMAGE
                    "embedding" -> ModelType.EMBEDDING
                    "asr" -> ModelType.STT
                    else -> return@mapNotNull null // video, tts, upscale, inpaint, music, decision
                }

                val capabilities = spec?.get("capabilities")?.jsonObjectOrNull
                val privacy = spec?.get("privacy")?.jsonPrimitiveOrNull?.contentOrNull?.lowercase()
                val supportsE2EE = capabilities?.get("supportsE2EE")?.jsonPrimitiveOrNull?.booleanOrNull == true ||
                    id.startsWith("e2ee-", ignoreCase = true)
                val supportsTee = capabilities?.get("supportsTeeAttestation")?.jsonPrimitiveOrNull?.booleanOrNull == true
                val privacyTier = when {
                    supportsE2EE -> ModelPrivacyTier.E2EE
                    supportsTee -> ModelPrivacyTier.TEE
                    privacy == "private" -> ModelPrivacyTier.PRIVATE
                    privacy == "anonymized" -> ModelPrivacyTier.ANONYMIZED
                    else -> null
                }

                val supportsVision = capabilities?.get("supportsVision")?.jsonPrimitiveOrNull?.booleanOrNull == true
                val supportsTools = capabilities?.get("supportsFunctionCalling")?.jsonPrimitiveOrNull?.booleanOrNull == true
                val supportsReasoning = capabilities?.get("supportsReasoning")?.jsonPrimitiveOrNull?.booleanOrNull == true
                val supportsReasoningEffort = capabilities?.get("supportsReasoningEffort")?.jsonPrimitiveOrNull?.booleanOrNull == true
                val supportsWebSearch = capabilities?.get("supportsWebSearch")?.jsonPrimitiveOrNull?.booleanOrNull == true

                val reasoningConfig = parseVeniceReasoningConfig(
                    supportsReasoning = supportsReasoning,
                    supportsReasoningEffort = supportsReasoningEffort,
                    effortOptions = capabilities?.get("reasoningEffortOptions")?.jsonArrayOrNull,
                )

                val inputModalities = when (modelType) {
                    ModelType.CHAT -> buildList {
                        add(Modality.TEXT)
                        if (supportsVision) add(Modality.IMAGE)
                    }
                    ModelType.IMAGE -> listOf(Modality.TEXT)
                    ModelType.EMBEDDING -> listOf(Modality.TEXT)
                    ModelType.STT -> listOf(Modality.AUDIO)
                }
                val outputModalities = when (modelType) {
                    ModelType.IMAGE -> listOf(Modality.IMAGE)
                    else -> listOf(Modality.TEXT)
                }
                val abilities = when (modelType) {
                    ModelType.CHAT -> buildList {
                        if (supportsTools) add(ModelAbility.TOOL)
                        if (supportsReasoning) add(ModelAbility.REASONING)
                    }
                    else -> emptyList()
                }
                val builtInTools = if (modelType == ModelType.CHAT && supportsWebSearch && privacyTier != ModelPrivacyTier.E2EE) {
                    setOf(BuiltInTools.Search, BuiltInTools.UrlContext)
                } else {
                    emptySet()
                }

                val contextWindow = spec?.get("availableContextTokens")?.jsonPrimitiveOrNull?.intOrNull?.takeIf { it > 0 }
                val maxOutput = spec?.get("maxCompletionTokens")?.jsonPrimitiveOrNull?.intOrNull?.takeIf { it > 0 }
                val displayName = spec?.get("name")?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() } ?: id

                Model(
                    modelId = id,
                    displayName = displayName,
                    canonicalModelId = ModelIdNormalizer.canonicalize(id),
                    type = modelType,
                    inputModalities = inputModalities,
                    outputModalities = outputModalities,
                    abilities = abilities,
                    tools = builtInTools,
                    imageGenerationMethod = if (modelType == ModelType.IMAGE) ImageGenerationMethod.DIFFUSION else null,
                    reasoningConfig = reasoningConfig,
                    contextWindowTokens = contextWindow,
                    maxOutputTokens = maxOutput,
                    contextLimitSource = if (contextWindow != null || maxOutput != null) ContextLimitSource.PROVIDER else null,
                    privacyTier = privacyTier,
                )
            }
        }

        private fun parseVeniceReasoningConfig(
            supportsReasoning: Boolean,
            supportsReasoningEffort: Boolean,
            effortOptions: JsonArray?,
        ): ReasoningConfig? {
            if (!supportsReasoning) return null
            if (supportsReasoningEffort) {
                val rawOptions = effortOptions
                    ?.mapNotNull { it.jsonPrimitiveOrNull?.contentOrNull?.lowercase() }
                    .orEmpty()
                val mapped = linkedSetOf<String>()
                for (opt in rawOptions) {
                    when (opt) {
                        "none" -> mapped += "off"
                        "minimal" -> mapped += "minimal"
                        "low" -> mapped += "low"
                        "medium" -> mapped += "medium"
                        "high" -> mapped += "high"
                        "xhigh", "max" -> mapped += "max"
                    }
                }
                if (mapped.isNotEmpty()) {
                    mapped += "auto"
                    return ReasoningConfig(
                        type = ReasoningModeType.EFFORT,
                        supportedLevels = mapped.toList(),
                    )
                }
                return ReasoningConfig(
                    type = ReasoningModeType.EFFORT,
                    supportedLevels = listOf("off", "auto", "low", "medium", "high"),
                )
            }
            return ReasoningConfig(
                type = ReasoningModeType.BINARY,
                supportedLevels = listOf("off", "auto"),
            )
        }

        internal fun isDefaultVeniceBalanceConfig(apiPath: String, resultPath: String): Boolean {
            val normalizedPath = apiPath.trim()
            val isVeniceBalanceEndpoint = normalizedPath == VeniceEndpoint.DEFAULT_BALANCE_API_PATH ||
                normalizedPath == "/billing/balance" ||
                normalizedPath.endsWith("/api_keys/rate_limits") ||
                normalizedPath.endsWith("/billing/balance")
            val isDefaultResultExpr = resultPath.isBlank() ||
                resultPath == VeniceEndpoint.DEFAULT_BALANCE_RESULT_PATH ||
                resultPath == "balances.usd"
            return isVeniceBalanceEndpoint && isDefaultResultExpr
        }

        internal fun formatAggregatedVeniceBalances(bodies: List<JsonObject>): String {
            var totalDiem = 0.0
            var totalUsd = 0.0
            var totalBundled = 0.0
            var hasDiem = false
            var hasUsd = false
            var hasBundled = false

            for (root in bodies) {
                val balances = root["data"]?.jsonObjectOrNull?.get("balances")?.jsonObjectOrNull
                    ?: root["balances"]?.jsonObjectOrNull
                    ?: continue
                val diem = (balances["DIEM"] ?: balances["diem"])?.jsonPrimitiveOrNull?.doubleOrNull
                val usd = (balances["USD"] ?: balances["usd"])?.jsonPrimitiveOrNull?.doubleOrNull
                val bundled = (balances["BUNDLED_CREDITS"] ?: balances["bundled_credits"] ?: balances["bundledCredits"])
                    ?.jsonPrimitiveOrNull?.doubleOrNull
                if (diem != null && diem.isFinite()) {
                    totalDiem += diem
                    hasDiem = true
                }
                if (usd != null && usd.isFinite()) {
                    totalUsd += usd
                    hasUsd = true
                }
                if (bundled != null && bundled.isFinite()) {
                    totalBundled += bundled
                    hasBundled = true
                }
            }

            val parts = buildList {
                if (hasDiem && totalDiem > 0.0) {
                    add("${formatMoney(totalDiem)} DIEM")
                }
                if (hasBundled && totalBundled > 0.0) {
                    add("$${formatMoney(totalBundled)} credits")
                }
                if (hasUsd && (totalUsd > 0.0 || isEmpty())) {
                    add("$${formatMoney(totalUsd)}")
                }
            }
            return parts.ifEmpty { listOf("$0") }.joinToString(" · ")
        }

        private fun formatMoney(value: Double): String {
            val fixed = formatFixed2(value)
            return if (fixed.endsWith(".00")) fixed.removeSuffix(".00") else fixed
        }

        internal fun isPixelCanvasImageModel(modelId: String): Boolean {
            val lower = modelId.lowercase()
            return lower.contains("sd35") ||
                lower.contains("sdxl") ||
                lower.contains("lustify") ||
                lower.contains("chroma") ||
                lower.contains("hidream") ||
                lower.contains("pony") ||
                lower.contains("wai-") ||
                lower.contains("fluently")
        }

        private fun parseUsage(obj: JsonObject?): TokenUsage? {
            if (obj == null) return null
            val prompt = obj["prompt_tokens"]?.jsonPrimitiveOrNull?.intOrNull ?: 0
            val completion = obj["completion_tokens"]?.jsonPrimitiveOrNull?.intOrNull ?: 0
            val total = obj["total_tokens"]?.jsonPrimitiveOrNull?.intOrNull ?: (prompt + completion)
            val cached = obj["prompt_tokens_details"]?.jsonObjectOrNull
                ?.get("cached_tokens")?.jsonPrimitiveOrNull?.intOrNull ?: 0
            return TokenUsage(
                promptTokens = prompt,
                completionTokens = completion,
                totalTokens = total,
                cachedTokens = cached,
            )
        }
    }
}

private fun List<CustomHeader>.toHeaderMap(): Map<String, String> =
    filter { it.name.isNotBlank() }.associate { it.name to it.value }

private fun ProviderProxy.toPlatformProxy(): PlatformHttpProxy? = when (this) {
    ProviderProxy.None -> null
    is ProviderProxy.Http -> PlatformHttpProxy(
        host = address,
        port = port,
        username = username,
        password = password,
    )
}
