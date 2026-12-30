package me.rerere.ai.provider.providers

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.catch
import me.rerere.ai.provider.nvidiaResponseStream
import me.rerere.ai.provider.nvidiaHealthFor
import me.rerere.ai.provider.nvidiaHostedBaseUrl
import me.rerere.ai.provider.nvidiaBalanceEndpoint
import me.rerere.ai.provider.nvidiaLegacyKeys
import me.rerere.ai.provider.normalizeNvidiaKey
import me.rerere.ai.provider.openAiModelsUrl
import me.rerere.ai.provider.openAiUsesResponsesForText
import me.rerere.ai.provider.withCurrentNvidiaModels
import me.rerere.ai.provider.isNvidiaSpecialist
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.ai.provider.isNvidiaNim
import me.rerere.ai.provider.nvidiaCandidates
import me.rerere.ai.provider.nvidiaAutoRequestMessages
import me.rerere.ai.provider.nvidiaReadOnlyPhoto
import me.rerere.ai.provider.supportsNvidiaFastPhotoMode
import me.rerere.ai.provider.NvidiaModelHealth
import me.rerere.ai.provider.NvidiaCatalogCache
import me.rerere.ai.provider.canReuseNvidiaCatalog
import me.rerere.ai.provider.invalidatesNvidiaCatalog
import me.rerere.ai.provider.requireCurrentNvidiaConnection
import me.rerere.ai.provider.NvidiaHealth
import me.rerere.ai.provider.raceNvidiaModels
import me.rerere.ai.provider.hasNvidiaContent
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.provider.ImageGenerationParams
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ContextLimitSource
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.Provider
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.buildEffectiveApiKeyPool
import me.rerere.ai.provider.selectProviderKey
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.provider.providers.openai.ChatCompletionsAPI
import me.rerere.ai.provider.providers.openai.ResponseAPI
import me.rerere.ai.registry.ModelIdNormalizer
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.ImageGenerationItem
import me.rerere.ai.ui.ImageGenerationResult
import me.rerere.ai.ui.MessageChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.provider.CustomHeader
import me.rerere.ai.provider.ProviderProxy
import me.rerere.ai.util.KeyRequestException
import me.rerere.ai.util.KeyOutcome
import me.rerere.ai.util.KeyRoulette
import me.rerere.ai.util.PooledKey
import me.rerere.ai.util.json
import me.rerere.ai.util.mergeCustomBody
import me.rerere.common.http.getByKey
import me.rerere.common.http.jsonArrayOrNull
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import me.rerere.common.http.urlHostOrNull
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpProxy
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformMediaEncoder
import kotlin.uuid.Uuid

class OpenAIProvider(
    private val platformHttpClient: PlatformHttpClient,
    private val platformMediaEncoder: PlatformMediaEncoder,
) : Provider<ProviderSetting.OpenAI> {
    override val supportsEmbeddings: Boolean = true
    private val keyRoulette = KeyRoulette.default()
    private var nvidiaCatalogCache = NvidiaCatalogCache()
    internal constructor(
        platformHttpClient: PlatformHttpClient,
        platformMediaEncoder: PlatformMediaEncoder,
        catalogCache: NvidiaCatalogCache,
    ) : this(platformHttpClient, platformMediaEncoder) {
        nvidiaCatalogCache = catalogCache
    }


    private val chatCompletionsAPI = ChatCompletionsAPI(
        httpClient = platformHttpClient,
        keyRoulette = keyRoulette,
        mediaEncoder = platformMediaEncoder,
    )
    private val responseAPI = ResponseAPI(
        httpClient = platformHttpClient,
        mediaEncoder = platformMediaEncoder,
        keyRoulette = keyRoulette,
    )

    private fun selectKey(providerSetting: ProviderSetting.OpenAI): PooledKey {
        return keyRoulette.selectProviderKey(providerSetting)
    }

    override suspend fun listModels(providerSetting: ProviderSetting.OpenAI): List<Model> {
        // Explicit model-list/health refresh always goes to the network. Never let
        // an older Auto snapshot override that request or its failure.
        val hostedNvidia = providerSetting.isNvidiaNim()
        val revision = if (hostedNvidia) NvidiaModelHealth.captureForRequest(providerSetting) else null
        val guard: (() -> Unit)? = if (hostedNvidia) {
            { requireCurrentNvidiaConnection(revision, providerSetting) }
        } else null
        guard?.invoke()
        nvidiaCatalogCache.invalidate(revision)
        return try {
            fetchModelList(providerSetting, requestGuard = guard).also { guard?.invoke() }
        } finally {
            // A concurrent Auto GET must not outlive a user-requested refresh.
            nvidiaCatalogCache.invalidate(revision)
        }
    }

    private suspend fun fetchModelList(
        providerSetting: ProviderSetting.OpenAI,
        requestGuard: (() -> Unit)? = null,
    ): List<Model> = withContext(me.rerere.ai.util.providerIoDispatcher) {
            requestGuard?.invoke()
            val key = selectKey(providerSetting).value
            
            // Fetch regular models
            val fetchedRegularModels = fetchModelsFromUrl(
                url = providerSetting.openAiModelsUrl(),
                key = key,
                providerSetting = providerSetting,
                requestGuard = requestGuard,
            )
            val regularModels = if (providerSetting.isLikelyOllama()) {
                enrichWithOllamaRuntimeLimits(fetchedRegularModels, providerSetting)
            } else {
                fetchedRegularModels
            }
            
            // For OpenRouter, also fetch embedding models using output_modalities filter
            // OpenRouter's /models endpoint doesn't return embedding models by default
            val isOpenRouter = providerSetting.baseUrl.contains("openrouter.ai", ignoreCase = true)
            val embeddingModels = if (isOpenRouter) {
                fetchModelsFromUrl(
                    url = "${providerSetting.baseUrl}/models?output_modalities=embeddings",
                    key = key,
                    providerSetting = providerSetting,
                    forceEmbeddingType = true
                )
            } else {
                emptyList()
            }
            
            // Combine and deduplicate by model ID
            val allModels = (regularModels + embeddingModels)
                .distinctBy { it.modelId }
            
            requestGuard?.invoke()
            allModels
        }

    private suspend fun enrichWithOllamaRuntimeLimits(
        models: List<Model>,
        providerSetting: ProviderSetting.OpenAI,
    ): List<Model> {
        val apiBase = providerSetting.baseUrl
            .trimEnd('/')
            .removeSuffix("/v1")
            .removeSuffix("/api") + "/api"
        val runningLimits = runCatching {
            val response = platformHttpClient.execute(
                PlatformHttpRequest(
                    method = "GET",
                    url = "$apiBase/ps",
                    headers = providerSetting.apiKey.takeIf { it.isNotBlank() }
                        ?.let { mapOf("Authorization" to "Bearer $it") }
                        .orEmpty(),
                    proxy = providerSetting.proxy.toPlatformProxy(),
                )
            )
            if (response.statusCode !in 200..299) return@runCatching emptyMap()
            val root = json.parseToJsonElement(response.body.decodeToString()).jsonObject
            root["models"]?.jsonArrayOrNull.orEmpty().mapNotNull { item ->
                val obj = item.jsonObjectOrNull ?: return@mapNotNull null
                val id = obj["model"]?.jsonPrimitiveOrNull?.contentOrNull
                    ?: obj["name"]?.jsonPrimitiveOrNull?.contentOrNull
                    ?: return@mapNotNull null
                val limit = obj["context_length"]?.jsonPrimitiveOrNull?.contentOrNull
                    ?.toIntOrNull()
                    ?.takeIf { it > 0 }
                    ?: return@mapNotNull null
                id.lowercase() to limit
            }.toMap()
        }.getOrDefault(emptyMap())

        return models.map { model ->
            val runtimeLimit = runningLimits[model.modelId.lowercase()]
                ?: fetchOllamaConfiguredContext(apiBase, model.modelId, providerSetting)
            if (runtimeLimit != null) {
                model.copy(
                    contextWindowTokens = runtimeLimit,
                    contextLimitSource = ContextLimitSource.RUNTIME,
                )
            } else {
                model
            }
        }
    }

    private suspend fun fetchOllamaConfiguredContext(
        apiBase: String,
        modelId: String,
        providerSetting: ProviderSetting.OpenAI,
    ): Int? = runCatching {
        val response = platformHttpClient.execute(
            PlatformHttpRequest(
                method = "POST",
                url = "$apiBase/show",
                headers = buildMap {
                    put("Content-Type", "application/json")
                    providerSetting.apiKey.takeIf { it.isNotBlank() }
                        ?.let { put("Authorization", "Bearer $it") }
                },
                body = buildJsonObject { put("model", modelId) }.toString().encodeToByteArray(),
                mediaType = "application/json",
                proxy = providerSetting.proxy.toPlatformProxy(),
            )
        )
        if (response.statusCode !in 200..299) return@runCatching null
        val root = json.parseToJsonElement(response.body.decodeToString()).jsonObject
        val parameters = root["parameters"]?.jsonPrimitiveOrNull?.contentOrNull.orEmpty()
        Regex("(?m)^\\s*num_ctx\\s+(\\d+)\\s*$")
            .find(parameters)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
    }.getOrNull()
    
    private suspend fun fetchModelsFromUrl(
        url: String,
        key: String,
        providerSetting: ProviderSetting.OpenAI,
        forceEmbeddingType: Boolean = false,
        requestGuard: (() -> Unit)? = null,
    ): List<Model> {
        requestGuard?.invoke()
        val response = platformHttpClient.execute(
            PlatformHttpRequest(
                method = "GET",
                url = url,
                headers = mapOf("Authorization" to "Bearer $key")
                    .withReferHeaders(providerSetting.baseUrl),
                proxy = providerSetting.proxy.toPlatformProxy()
            )
        )
        // A response for the old key is not authoritative for the new connection.
        requestGuard?.invoke()
        if (response.statusCode !in 200..299) {
            // Don't fail completely if embedding endpoint fails, just return empty
            if (forceEmbeddingType) {
                return emptyList()
            }
            if (providerSetting.nvidiaHostedBaseUrl() != null) {
                throw KeyRequestException(
                    statusCode = response.statusCode,
                    message = "NVIDIA model listing failed (HTTP ${response.statusCode}) for /v1/models.",
                )
            }
            error("Failed to get models: ${response.statusCode} ${response.body.decodeToString()}")
        }

        val bodyStr = response.body.decodeToString()
        val bodyJson = json.parseToJsonElement(bodyStr).jsonObject
        val data = bodyJson["data"]?.jsonArray ?: return emptyList()

        val hostedNvidia = providerSetting.isNvidiaNim()
        return data.mapNotNull { modelJson ->
            val modelObj = modelJson.jsonObject
            val id = modelObj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null

            // Check if model is embedding type via:
            // 1. Model ID contains "embed"
            // 2. architecture.modality contains "embedding" (OpenRouter format)
            // 3. architecture.output_modalities contains "embedding" (OpenRouter array format)
            // 4. Forced by forceEmbeddingType parameter (for OpenRouter embedding endpoint)
            val architecture = modelObj["architecture"]?.jsonObject
            val modality = architecture?.get("modality")?.jsonPrimitive?.contentOrNull
            val inputModalitiesRaw = (modelObj["input_modalities"] ?: architecture?.get("input_modalities"))?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?: emptyList()
            val outputModalitiesRaw = (modelObj["output_modalities"] ?: architecture?.get("output_modalities"))?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?: emptyList()
            // The hosted catalogue also lists services that do not speak chat completions.
            // Honour the provider's explicit endpoint/capability fields rather than inferring
            // "chat + tools" for e.g. the decisions and systemone deployments.
            val endpoints = if (hostedNvidia) (modelObj["supported_endpoints"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.trimEnd('/') } else null
            val embeddingEndpoint = endpoints?.any { it == "/v1/embeddings" || it == "/embeddings" } == true
            if (!endpoints.isNullOrEmpty() && !embeddingEndpoint &&
                endpoints.none { it == "/v1/chat/completions" || it == "/chat/completions" }) return@mapNotNull null
            if (hostedNvidia && !embeddingEndpoint && !id.contains("embed", true) &&
                id.isNvidiaSpecialist()) return@mapNotNull null
            // Official hosted model cards document photo input for these current exact IDs.
            // Only supplement compact listings lacking explicit modality information; do not
            // fabricate availability, override an explicitly text-only entry, or guess aliases.
            val supportsVision = hostedNvidia && (modelObj["model_type"]?.jsonPrimitive?.contentOrNull == "vlm" ||
                id.lowercase() in setOf("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning", "nvidia/nemotron-3.5-super-vl-120b-a12b",
                    "minimaxai/minimax-m3.1-flash", "z-ai/glm-5.3-flash", "moonshotai/kimi-k3.1-pro",
                    "thinkingmachines/inkling-2-mini", "thinkingmachines/inkling-2-small", "stepfun-ai/step-5-preview"))
            val inputModalities = inputModalitiesRaw.toModalities().ifEmpty {
                if (supportsVision) listOf(Modality.TEXT, Modality.IMAGE) else listOf(Modality.TEXT)
            }
            val outputModalities = outputModalitiesRaw.toModalities().ifEmpty { listOf(Modality.TEXT) }
            val supportedParameters = modelObj["supported_parameters"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.lowercase() }
                ?: emptyList()
            
            val isEmbedding = forceEmbeddingType || embeddingEndpoint ||
                id.contains("embed", ignoreCase = true) ||
                modality?.contains("embedding", ignoreCase = true) == true ||
                outputModalitiesRaw.any { it.contains("embedding", ignoreCase = true) }

            val isImageModel = !isEmbedding &&
                outputModalities.contains(Modality.IMAGE) &&
                !outputModalities.contains(Modality.TEXT)
            
            val canonicalSlug = modelObj["canonical_slug"]?.jsonPrimitive?.contentOrNull
            val displayName = modelObj["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: id
            val contextLimits = parseOpenAIProviderContextLimits(modelObj)
            val abilities = buildList {
                val toolFlag = if (hostedNvidia) modelObj["supports_tools"]?.jsonPrimitive?.booleanOrNull else null
                if (!isEmbedding && !isImageModel && toolFlag != false &&
                    (supportedParameters.isEmpty() || supportedParameters.any { it == "tools" || it == "tool_choice" })) {
                    add(ModelAbility.TOOL)
                }
                if ((hostedNvidia && modelObj["supports_thinking"]?.jsonPrimitive?.booleanOrNull == true) ||
                    (modelObj["effort"] as? JsonObject)?.get("supported_levels")?.jsonArray?.isNotEmpty() == true ||
                    supportedParameters.any { it in setOf("reasoning", "include_reasoning", "reasoning_effort", "thinking") }) {
                    add(ModelAbility.REASONING)
                }
            }
            
            Model(
                modelId = id,
                displayName = displayName,
                canonicalModelId = ModelIdNormalizer.canonicalize(id, canonicalSlug),
                type = when {
                    isEmbedding -> ModelType.EMBEDDING
                    isImageModel -> ModelType.IMAGE
                    else -> ModelType.CHAT
                },
                inputModalities = inputModalities,
                outputModalities = if (isEmbedding) listOf(Modality.TEXT) else outputModalities,
                abilities = abilities,
                contextWindowTokens = contextLimits.contextWindowTokens,
                maxInputTokens = contextLimits.maxInputTokens,
                maxOutputTokens = contextLimits.maxOutputTokens,
                contextLimitSource = contextLimits.source,
            )
        }
    }

    override suspend fun getBalance(providerSetting: ProviderSetting.OpenAI): String = withContext(me.rerere.ai.util.providerIoDispatcher) {
        val hostedBase = providerSetting.nvidiaHostedBaseUrl()
        val url = if (hostedBase != null) {
            nvidiaBalanceEndpoint(hostedBase, providerSetting.balanceOption.apiPath)
        } else if (providerSetting.balanceOption.apiPath.startsWith("http")) {
            providerSetting.balanceOption.apiPath
        } else {
            "${providerSetting.baseUrl}${providerSetting.balanceOption.apiPath}"
        }
        val keysToQuery = providerSetting.buildEffectiveApiKeyPool()
            .map { it.value }
            .filter { it.isNotBlank() }
            .ifEmpty {
                if (hostedBase != null) nvidiaLegacyKeys(providerSetting.apiKey)
                else providerSetting.apiKey.split(Regex("[\\s,]+")).filter { it.isNotBlank() }
            }
            .ifEmpty { listOf(selectKey(providerSetting).value) }
            .map { if (hostedBase != null) normalizeNvidiaKey(it) else it }
            .distinct()

        if (keysToQuery.size <= 1) {
            val key = keysToQuery.first()
            val raw = querySingleBalance(providerSetting, key, url)
            return@withContext aggregateBalances(listOf(raw))
        }

        val results = coroutineScope {
            keysToQuery.map { key ->
                async {
                    runCatching {
                        querySingleBalance(providerSetting, key, url)
                    }
                }
            }.awaitAll()
        }

        val successful = results.mapNotNull { it.getOrNull() }
        if (successful.isEmpty()) {
            val firstError = results.firstNotNullOfOrNull { it.exceptionOrNull() }
            throw firstError ?: error("Failed to get balance: all keys failed")
        }

        aggregateBalances(successful)
    }

    private suspend fun querySingleBalance(
        providerSetting: ProviderSetting.OpenAI,
        key: String,
        url: String,
    ): String {
        val response = platformHttpClient.execute(
            PlatformHttpRequest(
                method = "GET",
                url = url,
                headers = mapOf("Authorization" to "Bearer $key")
                    .withReferHeaders(providerSetting.baseUrl),
                proxy = providerSetting.proxy.toPlatformProxy()
            )
        )
        if (response.statusCode !in 200..299) {
            if (providerSetting.nvidiaHostedBaseUrl() != null) {
                throw KeyRequestException(response.statusCode, "NVIDIA balance request failed (HTTP ${response.statusCode}).")
            }
            error("Failed to get balance: ${response.statusCode} ${response.body.decodeToString()}")
        }
        val bodyStr = response.body.decodeToString()
        val bodyJson = json.parseToJsonElement(bodyStr).jsonObject
        return bodyJson.getByKey(providerSetting.balanceOption.resultPath)
    }

    override suspend fun streamText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams
    ): Flow<MessageChunk> = if (params.model.isNvidiaAuto()) {
        require(providerSetting.nvidiaHostedBaseUrl() != null) {
            "NVIDIA Auto requires the hosted NVIDIA NIM provider (https://integrate.api.nvidia.com/v1)."
        }
        require(Modality.IMAGE !in params.model.outputModalities) {
            "NVIDIA Auto analyzes photos and supported videos. Select a configured image generation provider to create pictures."
        }
        val healthRevision = NvidiaModelHealth.captureForRequest(providerSetting)
        flow {
            val requestMessages = nvidiaAutoRequestMessages(messages)
            val candidates = resolveNvidiaCandidates(providerSetting, requestMessages, params, healthRevision)
            // An answer-producing photo pass must not spend the deadline on hidden reasoning.
            val photoAnswerRequired = nvidiaReadOnlyPhoto(requestMessages, params)
            emitAll(nvidiaResponseStream(
                candidates = candidates,
                usable = { chunk: MessageChunk ->
                    if (photoAnswerRequired) chunk.choices.any { choice ->
                        (choice.delta?.parts.orEmpty() + choice.message?.parts.orEmpty()).any {
                            it is me.rerere.ai.ui.UIMessagePart.Text && it.text.isNotBlank()
                        }
                    } else chunk.hasNvidiaContent() || chunk.choices.any { choice ->
                        (choice.delta?.parts.orEmpty() + choice.message?.parts.orEmpty()).any {
                            it is me.rerere.ai.ui.UIMessagePart.Reasoning || it is me.rerere.ai.ui.UIMessagePart.Thinking
                        }
                    }
                },
                retainPreamble = !photoAnswerRequired,
                firstResponseMs = if (photoAnswerRequired) 22_000L else 15_000L,
                isTerminal = { nvidiaHealthFor(it) in setOf(NvidiaHealth.RATE_LIMITED, NvidiaHealth.AUTH_ERROR) },
                onFailure = { model, e ->
                    val status = nvidiaHealthFor(e)
                    NvidiaModelHealth.update(healthRevision, model.modelId, status)
                    if (status.invalidatesNvidiaCatalog()) nvidiaCatalogCache.invalidate(healthRevision)
                },
                onSuccess = { model -> NvidiaModelHealth.update(healthRevision, model.modelId, NvidiaHealth.WORKING) },
                trace = { model -> me.rerere.ai.provider.NvidiaAttemptHistory.ledger.begin(providerSetting.id, model.modelId) },
            ) { model ->
                requireCurrentNvidiaConnection(healthRevision, providerSetting)
                chatCompletionsAPI.streamText(providerSetting, requestMessages, params.forNvidiaModel(model, photoAnswerRequired)) {
                    requireCurrentNvidiaConnection(healthRevision, providerSetting)
                }
            })

        }
    } else if (providerSetting.isNvidiaNim()) {
        require(Modality.IMAGE !in params.model.outputModalities) {
            "Hosted NVIDIA NIM image/video inputs are for analysis; use a configured image-generation provider."
        }
        val revision = NvidiaModelHealth.captureForRequest(providerSetting)
        me.rerere.ai.provider.recordNvidiaDirectStream(providerSetting.id, params.model.modelId, revision) {
            requireCurrentNvidiaConnection(revision, providerSetting)
            chatCompletionsAPI.streamText(providerSetting, messages, params) {
                requireCurrentNvidiaConnection(revision, providerSetting)
            }
        }.catch { e ->
            if (nvidiaHealthFor(e).invalidatesNvidiaCatalog()) nvidiaCatalogCache.invalidate(revision)
            throw e
        }
    } else if (providerSetting.openAiUsesResponsesForText()) {
        responseAPI.streamText(
            providerSetting = providerSetting,
            messages = messages,
            params = params
        )
    } else {
        chatCompletionsAPI.streamText(
            providerSetting = providerSetting,
            messages = messages,
            params = params
        )
    }

    override suspend fun generateText(
        providerSetting: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams
    ): MessageChunk = if (params.model.isNvidiaAuto()) {
        require(providerSetting.nvidiaHostedBaseUrl() != null) {
            "NVIDIA Auto requires the hosted NVIDIA NIM provider (https://integrate.api.nvidia.com/v1)."
        }
        require(Modality.IMAGE !in params.model.outputModalities) {
            "NVIDIA Auto analyzes photos and supported videos. Select a configured image generation provider to create pictures."
        }
        val healthRevision = NvidiaModelHealth.captureForRequest(providerSetting)
        val requestMessages = nvidiaAutoRequestMessages(messages)
        val photoAnswerRequired = nvidiaReadOnlyPhoto(requestMessages, params)
        raceNvidiaModels(
            resolveNvidiaCandidates(providerSetting, requestMessages, params, healthRevision),
            nvidiaParallelism(requestMessages, params),
            onFailure = { model, status ->
                NvidiaModelHealth.update(healthRevision, model.modelId, status)
                if (status.invalidatesNvidiaCatalog()) nvidiaCatalogCache.invalidate(healthRevision)
            },
            onSuccess = { model -> NvidiaModelHealth.update(healthRevision, model.modelId, NvidiaHealth.WORKING) },
            trace = { model -> me.rerere.ai.provider.NvidiaAttemptHistory.ledger.begin(providerSetting.id, model.modelId) },
        ) { model ->
            requireCurrentNvidiaConnection(healthRevision, providerSetting)
            chatCompletionsAPI.generateText(providerSetting, requestMessages, params.forNvidiaModel(model, photoAnswerRequired)) {
                requireCurrentNvidiaConnection(healthRevision, providerSetting)
            }.also {
                check(it.hasNvidiaContent()) { "Model returned no usable response" }
            }
        }
    } else if (providerSetting.isNvidiaNim()) {
        require(Modality.IMAGE !in params.model.outputModalities) {
            "Hosted NVIDIA NIM image/video inputs are for analysis; use a configured image-generation provider."
        }
        val revision = NvidiaModelHealth.captureForRequest(providerSetting)
        try {
            me.rerere.ai.provider.recordNvidiaDirectResponse(providerSetting.id, params.model.modelId, revision) {
                requireCurrentNvidiaConnection(revision, providerSetting)
                chatCompletionsAPI.generateText(providerSetting, messages, params) {
                    requireCurrentNvidiaConnection(revision, providerSetting)
                }
            }
        } catch (e: Exception) {
            if (nvidiaHealthFor(e).invalidatesNvidiaCatalog()) nvidiaCatalogCache.invalidate(revision)
            throw e
        }
    } else if (providerSetting.openAiUsesResponsesForText()) {
        responseAPI.generateText(
            providerSetting = providerSetting,
            messages = messages,
            params = params
        )
    } else {
        chatCompletionsAPI.generateText(
            providerSetting = providerSetting,
            messages = messages,
            params = params
        )
    }

    private suspend fun resolveNvidiaCandidates(
        provider: ProviderSetting.OpenAI,
        messages: List<UIMessage>,
        params: TextGenerationParams,
        revision: NvidiaModelHealth.Revision?,
    ): List<Model> {
        requireCurrentNvidiaConnection(revision, provider)
        val reusable = provider.canReuseNvidiaCatalog()
        val snapshot = if (reusable) nvidiaCatalogCache.get(revision) else null
        fun rank(fresh: List<Model>): List<Model> {
            requireCurrentNvidiaConnection(revision, provider)
            val current = provider.withCurrentNvidiaModels(fresh)
            return nvidiaCandidates(current, messages, params, healthRevision = revision)
        }
        val compatible = snapshot?.let(::rank)
        if (!compatible.isNullOrEmpty()) return compatible
        // No snapshot (first turn, expired, config edit, explicit refresh, known
        // 404/account error, multi-key pool) or no compatible healthy model:
        // perform one real GET before any inference. Never cache a failed listing.
        val refresh = if (reusable) nvidiaCatalogCache.beginRefresh(revision) else null
        val fresh = try {
            withTimeoutOrNull(8_000L) {
                fetchModelList(provider) { requireCurrentNvidiaConnection(revision, provider) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: KeyRequestException) {
            if (e.statusCode in setOf(401, 402, 403, 404, 410, 429)) {
                nvidiaCatalogCache.invalidate(revision)
                throw e
            }
            null
        } catch (_: Exception) {
            null
        }
        requireCurrentNvidiaConnection(revision, provider)
        if (fresh != null) {
            if (reusable) nvidiaCatalogCache.remember(revision, refresh, fresh)
            return rank(fresh)
        }
        // No fresh authoritative listing means no Auto inference: a stale saved
        // or expired catalogue could belong to another account or deployment.
        // Explicit model requests retain their existing direct inference path.
        throw IllegalStateException("NVIDIA model listing could not be confirmed. Retry the connection test.")
    }

    private fun nvidiaParallelism(messages: List<UIMessage>, params: TextGenerationParams): Int =
        if (params.tools.any { it.name == "phone_use" } || messages.any { msg ->
                msg.parts.any { it is me.rerere.ai.ui.UIMessagePart.Image ||
                    it is me.rerere.ai.ui.UIMessagePart.Video ||
                    it is me.rerere.ai.ui.UIMessagePart.Audio ||
                    it is me.rerere.ai.ui.UIMessagePart.Document ||
                    it is me.rerere.ai.ui.UIMessagePart.ToolCall ||
                    it is me.rerere.ai.ui.UIMessagePart.ToolResult }
            }) 1 else 2

    private fun TextGenerationParams.forNvidiaModel(candidate: Model, fastPhoto: Boolean = false): TextGenerationParams = copy(
        thinkingBudget = if (fastPhoto && candidate.modelId.supportsNvidiaFastPhotoMode()) 0 else thinkingBudget,
        // Automatic hosted routing is not a custom endpoint/body editor. Do not let
        // legacy model/assistant overrides replace messages or add private fields.
        model = candidate.copy(customHeaders = emptyList(), customBodies = emptyList()),
        maxTokens = maxTokens?.let { candidate.maxOutputTokens?.let { limit -> minOf(limit, it) } ?: it },
        customHeaders = emptyList(),
        customBody = emptyList(),
    )

    override suspend fun generateImage(
        providerSetting: ProviderSetting,
        params: ImageGenerationParams
    ): ImageGenerationResult = withContext(me.rerere.ai.util.providerIoDispatcher) {
        require(providerSetting is ProviderSetting.OpenAI) {
            "Expected OpenAI provider setting"
        }

        require(!providerSetting.isNvidiaNim() && providerSetting.baseUrl.urlHostOrNull()?.lowercase() != "integrate.api.nvidia.com") {
            "Hosted NVIDIA NIM does not have a verified image-generation route in LastChat. Use image settings."
        }
        val key = selectKey(providerSetting).value

        val requestBody = json.encodeToString(
            buildJsonObject {
                put("model", params.model.modelId)
                put("prompt", params.prompt)
                // DALL-E 3 only supports n=1, DALL-E 2 supports up to 10
                val isDalle3 = params.model.modelId.contains("dall-e-3", ignoreCase = true)
                put("n", if (isDalle3) 1 else params.numOfImages.coerceIn(1, 10))
                put("response_format", "b64_json")
                // DALL-E 3: 1024x1024, 1792x1024, 1024x1792
                // DALL-E 2: 256x256, 512x512, 1024x1024
                put(
                    "size", when {
                        isDalle3 -> when (params.aspectRatio) {
                            ImageAspectRatio.SQUARE -> "1024x1024"
                            ImageAspectRatio.LANDSCAPE -> "1792x1024"
                            ImageAspectRatio.PORTRAIT -> "1024x1792"
                        }
                        else -> "1024x1024" // DALL-E 2 only supports square
                    }
                )
            }.mergeCustomBody(params.customBody)
        )

        val response = platformHttpClient.execute(
            PlatformHttpRequest(
                method = "POST",
                url = "${providerSetting.baseUrl}/images/generations",
                headers = params.customHeaders.toHeaderMap()
                    .withReferHeaders(providerSetting.baseUrl)
                    .withAuthAndJson(key),
                body = requestBody.encodeToByteArray(),
                mediaType = "application/json",
                proxy = providerSetting.proxy.toPlatformProxy()
            )
        )
        if (response.statusCode !in 200..299) {
            error("Failed to generate image: ${response.statusCode} ${response.body.decodeToString()}")
        }

        val bodyStr = response.body.decodeToString()
        val bodyJson = json.parseToJsonElement(bodyStr).jsonObject
        val data = bodyJson["data"]?.jsonArray ?: error("No data in response")

        val items = data.map { imageJson ->
            val imageObj = imageJson.jsonObject
            val b64Json = imageObj["b64_json"]?.jsonPrimitive?.contentOrNull
                ?: error("No b64_json in response")

            ImageGenerationItem(
                data = b64Json,
                mimeType = "image/png"
            )
        }

        ImageGenerationResult(items = items)
    }
    override suspend fun createEmbedding(
        providerSetting: ProviderSetting.OpenAI,
        input: List<String>,
        model: Model
    ): List<List<Float>> = withContext(me.rerere.ai.util.providerIoDispatcher) {
        val key = selectKey(providerSetting).value
        val requestBody = json.encodeToString(
            buildJsonObject {
                put("model", model.modelId)
                put(
                    "input",
                    kotlinx.serialization.json.JsonArray(input.map { kotlinx.serialization.json.JsonPrimitive(it) })
                )
            }
        )

        val response = platformHttpClient.execute(
            PlatformHttpRequest(
                method = "POST",
                url = "${providerSetting.baseUrl}/embeddings",
                headers = mapOf<String, String>()
                    .withReferHeaders(providerSetting.baseUrl)
                    .withAuthAndJson(key),
                body = requestBody.encodeToByteArray(),
                mediaType = "application/json",
                proxy = providerSetting.proxy.toPlatformProxy()
            )
        )
        if (response.statusCode !in 200..299) {
            error("Failed to create embedding: ${response.statusCode} ${response.body.decodeToString()}")
        }

        val bodyStr = response.body.decodeToString()
        val bodyJson = json.parseToJsonElement(bodyStr).jsonObject
        val data = bodyJson["data"]?.jsonArray ?: error("No data in response")

        data.map { item ->
            item.jsonObject["embedding"]?.jsonArray?.map { it.jsonPrimitive.content.toFloat() }
                ?: error("No embedding in response")
        }
    }
}

internal data class OpenAIProviderContextLimits(
    val contextWindowTokens: Int? = null,
    val maxInputTokens: Int? = null,
    val maxOutputTokens: Int? = null,
    val source: ContextLimitSource? = null,
)

fun ProviderSetting.OpenAI.isLikelyOllama(): Boolean =
    name.contains("ollama", ignoreCase = true) ||
        baseUrl.contains(":11434", ignoreCase = true) ||
        baseUrl.contains("ollama.com", ignoreCase = true)

internal fun parseOpenAIProviderContextLimits(model: JsonObject): OpenAIProviderContextLimits {
    fun JsonObject.positiveInt(vararg keys: String): Int? = keys.firstNotNullOfOrNull { key ->
        get(key)?.jsonPrimitiveOrNull?.contentOrNull
            ?.toLongOrNull()
            ?.takeIf { it in 1..Int.MAX_VALUE.toLong() }
            ?.toInt()
    }

    val topProvider = model["top_provider"] as? JsonObject
    val combinedCandidates = listOfNotNull(
        model.positiveInt("context_window", "context_length", "max_context_length", "max_model_len"),
        topProvider?.positiveInt("context_window", "context_length", "max_context_length", "max_model_len"),
    )
    // Gateways can expose both a model-family limit and a smaller deployment/routing limit.
    // The smaller reported value is the only one that can guarantee overflow protection.
    val combined = combinedCandidates.minOrNull()
    val maxInput = model.positiveInt("max_input_tokens", "input_token_limit", "inputTokenLimit")
        ?: topProvider?.positiveInt("max_input_tokens", "input_token_limit", "inputTokenLimit")
    val maxOutput = model.positiveInt(
        "max_output_tokens",
        "output_token_limit",
        "outputTokenLimit",
        "max_completion_tokens",
    ) ?: topProvider?.positiveInt(
        "max_output_tokens",
        "output_token_limit",
        "outputTokenLimit",
        "max_completion_tokens",
    )
    return OpenAIProviderContextLimits(
        contextWindowTokens = combined,
        maxInputTokens = maxInput,
        maxOutputTokens = maxOutput,
        source = ContextLimitSource.PROVIDER.takeIf {
            combined != null || maxInput != null || maxOutput != null
        },
    )
}

private fun List<String>.toModalities(): List<Modality> {
    val modalities = linkedSetOf<Modality>()
    forEach { raw ->
        when (raw.lowercase()) {
            "text" -> modalities += Modality.TEXT
            "image" -> modalities += Modality.IMAGE
        }
    }
    return modalities.toList()
}

private fun List<CustomHeader>.toHeaderMap(): Map<String, String> {
    return filter { it.name.isNotBlank() }.associate { it.name to it.value }
}

private fun Map<String, String>.withAuthAndJson(key: String): Map<String, String> {
    return this + mapOf(
        "Authorization" to "Bearer $key",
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

internal data class ParsedBalance(
    val prefix: String,
    val amount: Double,
    val suffix: String,
)

private val BALANCE_REGEX = Regex("""^([^\d.+-]*)([-+]?[\d,]+(?:\.\d+)?)(.*)$""")

internal fun parseBalanceAmount(raw: String): ParsedBalance? {
    val trimmed = raw.trim()
    val match = BALANCE_REGEX.matchEntire(trimmed) ?: return null
    val prefix = match.groupValues[1]
    val numStr = match.groupValues[2].replace(",", "")
    val suffix = match.groupValues[3]
    val amount = numStr.toDoubleOrNull() ?: return null
    return ParsedBalance(prefix, amount, suffix)
}

internal fun aggregateBalances(balances: List<String>): String {
    if (balances.isEmpty()) return ""
    if (balances.size == 1) {
        val single = balances.first()
        val digitalValue = single.toDoubleOrNull()
        return if (digitalValue != null) me.rerere.ai.util.formatFixed2(digitalValue) else single
    }
    val parsed = balances.mapNotNull { parseBalanceAmount(it) }
    return if (parsed.isNotEmpty()) {
        val total = parsed.sumOf { it.amount }
        val prefix = parsed.firstOrNull { it.prefix.isNotBlank() }?.prefix ?: ""
        val suffix = parsed.firstOrNull { it.suffix.isNotBlank() }?.suffix ?: ""
        val formattedTotal = me.rerere.ai.util.formatFixed2(total)
        "$prefix$formattedTotal$suffix"
    } else {
        balances.first()
    }
}

