package me.rerere.ai.provider

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.ai.provider.providers.OpenAIProvider
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.util.KeyRequestException
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformHttpResponse
import me.rerere.common.platform.PlatformMediaEncoder
import me.rerere.common.platform.PlatformJwtSigner
import me.rerere.common.platform.PlatformServerEvent
import org.junit.Assert.*
import org.junit.Test

class NvidiaHostedEndpointTest {
    private val base = "https://integrate.api.nvidia.com/v1"
    private val messages = listOf(UIMessage.user("Hello"))
    private val media = object : PlatformMediaEncoder {
        override fun encodeImage(url: String, withPrefix: Boolean) = Result.success(url)
        override fun encodeVideo(url: String, withPrefix: Boolean) = Result.success(url)
        override fun encodeAudio(url: String, withPrefix: Boolean) = Result.success(url)
    }

    @Test fun liteProviderManagerRejectsLegacyAndSpoofedEndpointsWithoutNetwork() {
        val http = RecordingClient()
        val signer = object : PlatformJwtSigner {
            override fun signRs256(data: ByteArray, pkcs8PrivateKeyPem: String): ByteArray = error("Unexpected signature")
        }
        val manager = ProviderManager(http, media, signer, nvidiaOnly = true)
        assertTrue(manager.getProviderByType(ProviderSetting.OpenAI(baseUrl = base)) is OpenAIProvider)
        for (setting in listOf(
            ProviderSetting.OpenAI(), ProviderSetting.OpenAI(baseUrl = base, enabled = false),
            ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com.evil.invalid/v1"),
            ProviderSetting.OpenAI(baseUrl = base, subscriptionAccount = SubscriptionAccountType.CHATGPT),
            ProviderSetting.Google(), ProviderSetting.Claude(), ProviderSetting.LiteRtLocal()
        )) {
            assertTrue(runCatching { manager.getProviderByType(setting) }.isFailure)
        }
        assertTrue(http.requests.isEmpty())
    }

    @Test fun normalizesKnownHostedUrlOnly() {
        for (input in listOf(
            "integrate.api.nvidia.com", "https://integrate.api.nvidia.com/",
            "$base/", "$base/chat/completions", "$base/v1/models",
            "http://integrate.api.nvidia.com/v1/responses",
            " HTTPS://INTEGRATE.API.NVIDIA.COM:443/v1/ "
        )) {
            val p = ProviderSetting.OpenAI(baseUrl = input,
                chatCompletionsPath = "/v1/chat/completions", useResponseApi = true)
            assertEquals("$base/models", p.openAiModelsUrl())
            assertEquals("$base/chat/completions", p.openAiChatCompletionsUrl())
            assertFalse(p.openAiUsesResponsesForText())
        }
        for (foreign in listOf("https://integrate.api.nvidia.com.evil.com/v1",
            "https://integrate.api.nvidia.com:9999/v1",
            "https://proxy.example.com/compat", "https://user@integrate.api.nvidia.com/v1")) {
            val p = ProviderSetting.OpenAI(baseUrl = foreign,
                chatCompletionsPath = "/chat", useResponseApi = true)
            assertNull(p.nvidiaHostedBaseUrl())
            assertEquals("$foreign/chat", p.openAiChatCompletionsUrl())
            assertTrue(p.openAiUsesResponsesForText())
        }
    }

    @Test fun serverSpellingRetainsPreferredSavedNameButFreshModalitiesAndDropsStaleIds() {
        val saved = Model(modelId = "NVIDIA/Model", displayName = "My configured vision model",
            inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
        val p = ProviderSetting.OpenAI(baseUrl = base,
            models = listOf(nvidiaAutoModel(), saved, Model(modelId = "obsolete/model")),
            nvidiaAutoCandidates = listOf(Model(modelId = "nvidia/model", displayName = "Generic")))
        val current = p.withCurrentNvidiaModels(listOf(Model(modelId = "nvidia/model"), nvidiaAutoModel()))
        assertEquals(1, current.models.size)
        assertEquals("nvidia/model", current.models.single().modelId)
        assertEquals(saved.displayName, current.models.single().displayName)
        assertFalse(Modality.IMAGE in current.models.single().inputModalities)
        assertFalse(p.copy(baseUrl = "https://integrate.api.nvidia.com:9999/v1").isNvidiaNim())
    }

    private class RecordingClient(
        private val listingCode: Int = 200,
        private val inferenceCode: Int = 200,
    ) : PlatformHttpClient {
        val requests = mutableListOf<PlatformHttpRequest>()
        override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
            synchronized(requests) { requests.add(request) }
            val listing = request.method == "GET"
            return PlatformHttpResponse(
                statusCode = if (listing) listingCode else inferenceCode,
                headers = emptyMap(),
                body = if (listing) """{"data":[{"id":"real/fresh-model"}]}""".encodeToByteArray()
                    else """{"id":"test","model":"real/fresh-model","choices":[{"message":{"role":"assistant","content":"OK"},"finish_reason":"stop","index":0}],"usage":{}}""".encodeToByteArray()
            )
        }
        override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> {
            synchronized(requests) { requests.add(request) }
            return emptyFlow()
        }
    }

    private fun provider() = ProviderSetting.OpenAI(
        baseUrl = "$base/chat/completions",
        apiKey = "dummy-only",
        useResponseApi = true,
        chatCompletionsPath = "/v1/chat/completions",
        models = listOf(nvidiaAutoModel(), Model(modelId = "retired/old-model")),
    )

    @Test fun keyOnlyCatalogUsesSingleCanonicalGetWithOneBearerFromAnExistingPoolEntry() = runBlocking {
        val http = RecordingClient()
        val p = provider().copy(apiKey = "", models = emptyList(),
            apiKeyPool = listOf(ApiKeyEntry(name = "Test", key = "  Authorization: Bearer fixture-only  ")))
        val found = OpenAIProvider(http, media).listModels(p)
        assertEquals(listOf("real/fresh-model"), found.map { it.modelId })
        val request = http.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$base/models", request.url)
        assertEquals("Bearer fixture-only", request.headers["Authorization"])
        assertNull(request.body)
    }

    @Test fun manuallySelectedChatAddsOnlyOneBearerToLegacyNvidiaCredential() = runBlocking {
        val http = RecordingClient()
        OpenAIProvider(http, media).generateText(provider().copy(apiKey = "Bearer fixture-only"),
            messages, TextGenerationParams(model = Model(modelId = "real/fresh-model")))
        val request = http.requests.single()
        assertEquals("POST", request.method)
        assertEquals("$base/chat/completions", request.url)
        assertEquals("Bearer fixture-only", request.headers["Authorization"])
    }

    @Test fun malformedPoolEntryIsRejectedBeforeTransportAndWithoutEchoingInput() = runBlocking {
        val http = RecordingClient()
        val p = provider().copy(apiKey = "", apiKeyPool = listOf(
            ApiKeyEntry(name = "Test", key = "fixture-only\r\nX-Other: header"),
        ))
        val err = runCatching { OpenAIProvider(http, media).listModels(p) }.exceptionOrNull()
        assertTrue(err is NvidiaKeyInputException)
        assertFalse(err!!.message.orEmpty().contains("fixture-only"))
        assertTrue(http.requests.isEmpty())
    }

    @Test fun hostedBalanceNeverRequestsAnotherOriginAndPreservesSameOriginConfiguration() = runBlocking {
        val seen = mutableListOf<PlatformHttpRequest>()
        val http = object : PlatformHttpClient {
            override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
                seen += request
                return PlatformHttpResponse(200, emptyMap(), """{"balance":"7"}""".encodeToByteArray())
            }
            override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = emptyFlow()
        }
        val api = OpenAIProvider(http, media)
        val p = provider().copy(apiKey = "Authorization: Bearer fixture-only",
            balanceOption = BalanceOption(enabled = true, apiPath = "https://other.example/credits",
                resultPath = "balance"))
        val err = runCatching { api.getBalance(p) }.exceptionOrNull()
        assertTrue(err is IllegalArgumentException)
        assertTrue(seen.isEmpty())
        assertEquals("7.00", api.getBalance(p.copy(balanceOption = p.balanceOption.copy(apiPath = "/credits"))))
        val sent = seen.single()
        assertEquals("$base/credits", sent.url)
        assertEquals("Bearer fixture-only", sent.headers["Authorization"])
    }

    @Test fun autoDiscardsLegacyCustomMessagesAndHeadersWithoutMutatingSavedModel() = runBlocking {
        val http = RecordingClient()
        val saved = Model(
            modelId = "real/fresh-model",
            customHeaders = listOf(CustomHeader("X-Private", "legacy-header")),
            customBodies = listOf(
                CustomBody("messages", Json.parseToJsonElement("""[{"role":"user","content":"private-legacy-candidate"}]""")),
                CustomBody("private_field", JsonPrimitive("private-legacy-body")),
            ),
        )
        val p = provider().copy(models = provider().models + saved)
        val autoParams = TextGenerationParams(model = nvidiaAutoModel(),
            customHeaders = listOf(CustomHeader("authorization", "Bearer stale-dummy"),
                CustomHeader("X-Test", "private-parent-header")),
            customBody = listOf(CustomBody("model", JsonPrimitive(NVIDIA_AUTO_MODEL_ID)),
                CustomBody("messages", Json.parseToJsonElement("""[{"role":"user","content":"private-legacy-parent"}]"""))))
        OpenAIProvider(http, media).generateText(p, messages, autoParams)
        assertEquals(listOf("$base/models", "$base/chat/completions"), http.requests.map { it.url })
        val post = http.requests.last()
        val raw = post.body!!.decodeToString()
        val body = Json.parseToJsonElement(raw).jsonObject
        assertEquals("real/fresh-model", body.getValue("model").jsonPrimitive.content)
        assertTrue(body.getValue("messages").toString().contains("Hello"))
        assertFalse(raw.contains("private-legacy-"))
        assertFalse(body.containsKey("private_field"))
        assertEquals(listOf("Bearer dummy-only"), post.headers.filterKeys {
            it.equals("Authorization", ignoreCase = true)
        }.values.toList())
        assertFalse(post.headers.keys.any { it.equals("X-Test", true) || it.equals("X-Private", true) })
        assertTrue(p.models.any { it.modelId == "retired/old-model" })
        assertEquals(saved.customBodies, p.models.single { it.modelId == saved.modelId }.customBodies)
        assertEquals(saved.customHeaders, p.models.single { it.modelId == saved.modelId }.customHeaders)
    }

    @Test fun explicitModelsUseHostedChatEndpointEvenForResponsesConfiguration() = runBlocking {
        val http = RecordingClient()
        OpenAIProvider(http, media).generateText(provider(), messages,
            TextGenerationParams(model = Model(modelId = "real/fresh-model")))
        assertEquals(listOf("$base/chat/completions"), http.requests.map { it.url })
        assertEquals("real/fresh-model", Json.parseToJsonElement(http.requests.single().body!!.decodeToString())
            .jsonObject.getValue("model").jsonPrimitive.content)
    }

    @Test fun list404IsNotConcealedAsBadModelIdAndDoesNotSpendInference() = runBlocking {
        val http = RecordingClient(listingCode = 404)
        val failure = runCatching {
            OpenAIProvider(http, media).generateText(provider(), messages,
                TextGenerationParams(model = nvidiaAutoModel()))
        }.exceptionOrNull()
        assertTrue(failure is KeyRequestException)
        assertEquals(404, (failure as KeyRequestException).statusCode)
        assertTrue(failure.message!!.contains("/v1/models"))
        assertEquals(listOf("$base/models"), http.requests.map { it.url })
    }

    @Test fun explicitModelNotFoundNamesTheActualChatEndpointAndModel() = runBlocking {
        val http = RecordingClient(inferenceCode = 404)
        val failure = runCatching {
            OpenAIProvider(http, media).generateText(provider(), messages,
                TextGenerationParams(model = Model(modelId = "retired/model")))
        }.exceptionOrNull()
        assertTrue(failure is KeyRequestException)
        assertEquals(404, (failure as KeyRequestException).statusCode)
        assertTrue(failure.message!!.contains("retired/model"))
        assertTrue(failure.message!!.contains("/v1/chat/completions"))
        assertEquals(listOf("$base/chat/completions"), http.requests.map { it.url })
    }

    @Test fun delayedOldKey404CannotRepopulateNewConnectionHealth() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val old = provider().copy(apiKey = "old-fixture-only")
        val model = Model(modelId = "retired/model")
        val http = object : PlatformHttpClient {
            override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
                assertEquals("Bearer old-fixture-only", request.headers["Authorization"])
                started.complete(Unit)
                release.await()
                return PlatformHttpResponse(404, emptyMap(), "{}".encodeToByteArray())
            }
            override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = error("not used")
        }
        val request = async { runCatching {
            OpenAIProvider(http, media).generateText(old, messages, TextGenerationParams(model = model))
        }.exceptionOrNull() }
        val replacement = old.copy(apiKey = "new-fixture-only")
        try {
            withTimeout(2_000) { started.await() }
            NvidiaModelHealth.connectionChanged(old, replacement)
            assertNull(NvidiaModelHealth.capture(old))
            val fresh = NvidiaModelHealth.capture(replacement)
            assertTrue(NvidiaModelHealth.update(fresh, model.modelId, NvidiaHealth.WORKING))
        } finally { release.complete(Unit) }
        assertEquals(404, (withTimeout(2_000) { request.await() } as KeyRequestException).statusCode)
        assertEquals(NvidiaHealth.WORKING, NvidiaModelHealth.status(replacement.id, model.modelId))
    }

    @Test fun staleAutomaticStreamCreatedBeforeEditCannotPoisonReplacement() = runBlocking {
        val http = DeploymentFixture { 404 }
        val old = provider()
        val stream = OpenAIProvider(http, media).streamText(old, messages, TextGenerationParams(model = nvidiaAutoModel()))
        val replacement = old.copy(apiKey = "another-fixture-only")
        NvidiaModelHealth.connectionChanged(old, replacement)
        val fresh = NvidiaModelHealth.capture(replacement)
        assertTrue(NvidiaModelHealth.update(fresh, http.ultra, NvidiaHealth.WORKING))
        assertNotNull(runCatching { stream.toList() }.exceptionOrNull())
        assertEquals(NvidiaHealth.WORKING, NvidiaModelHealth.status(replacement.id, http.ultra))
        assertNull(NvidiaModelHealth.status(replacement.id, http.alternate))
    }

    @Test fun oldRevisionDirectCatalogCannotSendGetEvenAfterReturningToSameKey() = runBlocking {
        val p = provider()
        val old = checkNotNull(NvidiaModelHealth.capture(p))
        val changed = p.copy(apiKey = "another-fixture-only")
        NvidiaModelHealth.connectionChanged(p, changed)
        NvidiaModelHealth.connectionChanged(changed, p)
        val http = RecordingClient()
        val api = OpenAIProvider(http, media)
        val failure = runCatching { withContext(old) { api.listModels(p) } }.exceptionOrNull()
        assertTrue(failure is kotlinx.coroutines.CancellationException)
        assertTrue("Stale discovery must not send even a GET", http.requests.isEmpty())
        assertEquals(listOf("real/fresh-model"), api.listModels(p).map { it.modelId })
        assertEquals(1, http.requests.size)
    }

    @Test fun directCatalogResponseAlreadyInFlightIsDiscardedAfterKeyEdit() = runBlocking {
        val p = provider()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val http = object : PlatformHttpClient {
            override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
                assertEquals("GET", request.method)
                assertEquals("Bearer dummy-only", request.headers["Authorization"])
                entered.complete(Unit)
                release.await()
                return PlatformHttpResponse(200, emptyMap(), """{"data":[{"id":"old-account/model"}]}""".encodeToByteArray())
            }
            override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = error("unused")
        }
        val request = async { runCatching { OpenAIProvider(http, media).listModels(p) }.exceptionOrNull() }
        val changed = p.copy(apiKey = "new-fixture-only")
        try {
            withTimeout(2_000) { entered.await() }
            NvidiaModelHealth.connectionChanged(p, changed)
        } finally { release.complete(Unit) }
        assertTrue(withTimeout(2_000) { request.await() } is kotlinx.coroutines.CancellationException)
        val freshHttp = RecordingClient()
        assertEquals(listOf("real/fresh-model"), OpenAIProvider(freshHttp, media).listModels(changed).map { it.modelId })
        assertEquals("Bearer new-fixture-only", freshHttp.requests.single().headers["Authorization"])
    }

    @Test fun virtualIdCannotBeSentToAThirdPartyHost() = runBlocking {
        val http = RecordingClient()
        val failure = runCatching {
            OpenAIProvider(http, media).generateText(
                provider().copy(baseUrl = "https://proxy.example.test/v1"),
                messages, TextGenerationParams(model = nvidiaAutoModel()))
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertTrue(http.requests.isEmpty())
    }

    private class DeploymentFixture(private val chatStatus: (String) -> Int) : PlatformHttpClient {
        val ultra = "nvidia/nemotron-3-ultra-550b-a55b"
        val alternate = "google/gemma-3-12b-it"
        val posts: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())
        private fun id(request: PlatformHttpRequest): String {
            assertEquals("https://integrate.api.nvidia.com/v1/chat/completions", request.url)
            assertEquals("Bearer dummy-only", request.headers["Authorization"])
            return Json.parseToJsonElement(request.body!!.decodeToString()).jsonObject.getValue("model")
                .jsonPrimitive.content.also { posts.add(it) }
        }
        private val catalog = """{"data":[{"id":"fastino/gliner2-pii"},{"id":"$ultra"},
            {"id":"nvidia/nemotron-safety-guard-8b-v3"},
            {"id":"other/future-decision-model","supported_endpoints":["/v1/decisions","/v1/systemone"]},
            {"id":"$alternate","model_type":"vlm","supports_tools":false},
            {"id":"other/embed","supported_endpoints":["/v1/embeddings"]}]}"""
        override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
            if (request.method == "GET") {
                assertEquals("https://integrate.api.nvidia.com/v1/models", request.url)
                return PlatformHttpResponse(200, emptyMap(), catalog.encodeToByteArray())
            }
            val model = id(request)
            val code = chatStatus(model)
            val body = if (code == 200) """{"id":"fixture","model":"$model","choices":[{"message":{"role":"assistant","content":"OK"},"finish_reason":"stop","index":0}]}"""
                else """{"message":"remote payload not for display"}"""
            return PlatformHttpResponse(code, emptyMap(), body.encodeToByteArray())
        }
        override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> {
            val model = id(request)
            val code = chatStatus(model)
            return if (code != 200) flowOf(PlatformServerEvent.Failure(statusCode = code, body = "not for display"))
            else flowOf(PlatformServerEvent.Open(200),
                PlatformServerEvent.Event(data = """{"id":"fixture","model":"$model","choices":[{"index":0,"delta":{"role":"assistant","content":"OK"},"finish_reason":"stop"}]}"""),
                PlatformServerEvent.Event(data = "[DONE]"))
        }
    }

    @Test fun exactReported404InManualTestThenAutoStreamingUsesAnotherListedDeployment() = runBlocking {
        val http = DeploymentFixture { if (it == "google/gemma-3-12b-it") 200 else 404 }
        val api = OpenAIProvider(http, media)
        val p = provider()
        val explicit = TextGenerationParams(model = Model(modelId = http.ultra))
        val error = runCatching { api.generateText(p, messages, explicit) }.exceptionOrNull()
        assertTrue(error is NvidiaDeploymentNotFound)
        assertEquals(p.id, (error as NvidiaDeploymentNotFound).providerId)
        assertFalse(error.message!!.contains("remote payload"))
        assertEquals(listOf(http.ultra), http.posts)
        assertEquals(NvidiaHealth.UNAVAILABLE, NvidiaModelHealth.status(p.id, http.ultra))
        val list = api.listModels(p)
        assertEquals(setOf(http.ultra, http.alternate, "other/embed"), list.map { it.modelId }.toSet())
        assertEquals(ModelType.EMBEDDING, list.single { it.modelId == "other/embed" }.type)
        val detected = list.single { it.modelId == http.alternate }
        assertTrue(Modality.IMAGE in detected.inputModalities)
        assertFalse(ModelAbility.TOOL in detected.abilities)
        val streamed = api.streamText(p, messages, TextGenerationParams(model = nvidiaAutoModel())).toList()
        assertTrue(streamed.any { it.hasNvidiaContent() })
        assertEquals(listOf(http.ultra, http.alternate), http.posts)
    }

    @Test fun automaticStreamingSkipsUnavailableListedUltraBeforeShowingReply() = runBlocking {
        val http = DeploymentFixture { if (it == "google/gemma-3-12b-it") 200 else 404 }
        val api = OpenAIProvider(http, media); val p = provider()
        val output = api.streamText(p, messages, TextGenerationParams(model = nvidiaAutoModel())).toList()
        assertEquals(1, output.count { it.hasNvidiaContent() })
        assertEquals(listOf(http.ultra, http.alternate), http.posts)
        assertEquals(NvidiaHealth.WORKING, NvidiaModelHealth.status(p.id, http.alternate))
    }

    @Test fun nonStreamingAutoReturnsAnActual404WhenEveryCompatibleDeploymentFails() = runBlocking {
        val http = DeploymentFixture { 404 }
        val p = provider()
        val error = runCatching { OpenAIProvider(http, media).generateText(p, messages,
            TextGenerationParams(model = nvidiaAutoModel())) }.exceptionOrNull()
        assertTrue(error is NvidiaDeploymentNotFound)
        assertEquals(404, (error as NvidiaDeploymentNotFound).statusCode)
        assertEquals(setOf(http.ultra, http.alternate), http.posts.toSet())
        assertEquals(2, http.posts.size)
    }

    @Test fun accountDenialOrRateLimitStopsStreamingAutoWithoutTryingAnotherModel() = runBlocking {
        for (status in listOf(401, 403, 429)) {
            val http = DeploymentFixture { status }
            val err = runCatching { OpenAIProvider(http, media).streamText(provider(), messages,
                TextGenerationParams(model = nvidiaAutoModel())).toList() }.exceptionOrNull()
            assertEquals(status, (err as KeyRequestException).statusCode)
            assertFalse(err.message!!.contains("not for display"))
            assertEquals(listOf(http.ultra), http.posts)
        }
    }

    @Test fun cachedWorkingPinnedModelCannotHideANewViableDeployment() = runBlocking {
        val http = DeploymentFixture { if (it == "google/gemma-3-12b-it") 200 else 404 }
        val p = provider().copy(models = listOf(nvidiaAutoModel(), Model(modelId = http.ultra)))
        NvidiaModelHealth.update(NvidiaModelHealth.capture(p), http.ultra, NvidiaHealth.WORKING)
        val output = OpenAIProvider(http, media).streamText(p, messages,
            TextGenerationParams(model = nvidiaAutoModel())).toList()
        assertTrue(output.any { it.hasNvidiaContent() })
        assertEquals(listOf(http.ultra, http.alternate), http.posts)
    }

    @Test fun freshCapabilitiesRemoveStaleToolFlagButRetainCustomModelName() {
        val saved = Model(modelId = "google/gemma-3-12b-it", displayName = "My Gemma")
        val p = provider().copy(models = listOf(saved))
        val fresh = saved.copy(abilities = emptyList(), inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
        val merged = p.withCurrentNvidiaModels(listOf(fresh)).models.single()
        assertEquals("My Gemma", merged.displayName)
        assertFalse(ModelAbility.TOOL in merged.abilities)
        assertTrue(Modality.IMAGE in merged.inputModalities)
    }
    private enum class BreakAt { BEFORE_OUTPUT, AFTER_TEXT, AFTER_TOOL, EOF_ONLY, THROWN_IO }

    private class InterruptedFixture(private val breakAt: BreakAt) : PlatformHttpClient {
        val first = "nvidia/nemotron-3-ultra-550b-a55b"
        val second = "google/gemma-3-12b-it"
        val posts = mutableListOf<String>()

        override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
            check(request.method == "GET") { "Unexpected non-streaming inference" }
            val data = """{"data":[{"id":"$first"},{"id":"$second"}]}"""
            return PlatformHttpResponse(200, emptyMap(), data.encodeToByteArray())
        }

        override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = kotlinx.coroutines.flow.flow {
            val model = Json.parseToJsonElement(request.body!!.decodeToString()).jsonObject.getValue("model")
                .jsonPrimitive.content
            posts += model
            emit(PlatformServerEvent.Open(200))
            if (model == second) {
                emit(PlatformServerEvent.Event(data = """{"choices":[{"index":0,"delta":{"role":"assistant","content":"Complete"},"finish_reason":"stop"}]}"""))
                emit(PlatformServerEvent.Event(data = "[DONE]"))
                return@flow
            }
            if (breakAt == BreakAt.AFTER_TEXT || breakAt == BreakAt.EOF_ONLY || breakAt == BreakAt.THROWN_IO) {
                emit(PlatformServerEvent.Event(data = """{"choices":[{"index":0,"delta":{"role":"assistant","content":"Partial text"},"finish_reason":null}]}"""))
            }
            if (breakAt == BreakAt.AFTER_TOOL) {
                emit(PlatformServerEvent.Event(data = """{"choices":[{"index":0,"delta":{"role":"assistant","tool_calls":[{"index":0,"id":"call_1","type":"function","function":{"name":"fixture","arguments":"{"}}]},"finish_reason":null}]}"""))
            }
            if (breakAt == BreakAt.EOF_ONLY) {
                emit(PlatformServerEvent.Closed)
            } else if (breakAt == BreakAt.THROWN_IO) {
                throw java.io.IOException("transport-private-fixture")
            } else {
                emit(PlatformServerEvent.Failure(statusCode = 200, message = "Software caused connection abort",
                    body = "transport-private-fixture"))
            }
        }
    }

    @Test fun successfulHandshakeThenSocketAbortIsTransportNotHttpErrorAndAutoCanRecoverBeforeContent() = runBlocking {
        val direct = InterruptedFixture(BreakAt.BEFORE_OUTPUT)
        val directResult = runCatching {
            OpenAIProvider(direct, media).streamText(provider(), messages,
                TextGenerationParams(model = Model(modelId = direct.first))).toList()
        }.exceptionOrNull()
        assertTrue(directResult is me.rerere.ai.util.ProviderStreamInterrupted)
        assertFalse(directResult!!.message!!.contains("HTTP 200"))
        assertFalse(directResult.message!!.contains("transport-private-fixture"))
        assertEquals(listOf(direct.first), direct.posts)

        val auto = InterruptedFixture(BreakAt.BEFORE_OUTPUT)
        val p = provider()
        val recovered = OpenAIProvider(auto, media).streamText(p, messages,
            TextGenerationParams(model = nvidiaAutoModel())).toList()
        assertTrue(recovered.any { it.hasNvidiaContent() })
        assertEquals(listOf(auto.first, auto.second), auto.posts)
        assertEquals(NvidiaHealth.INCONCLUSIVE, NvidiaModelHealth.status(p.id, auto.first))
    }

    @Test fun interruptedTextToolAndPrematureEofKeepAlreadyReceivedChunksAndNeverReplay() = runBlocking {
        for (fault in listOf(BreakAt.AFTER_TEXT, BreakAt.AFTER_TOOL, BreakAt.EOF_ONLY, BreakAt.THROWN_IO)) {
            val fixture = InterruptedFixture(fault)
            val received = mutableListOf<me.rerere.ai.ui.MessageChunk>()
            val err = runCatching {
                OpenAIProvider(fixture, media).streamText(provider(), messages,
                    TextGenerationParams(model = nvidiaAutoModel())).toList(received)
            }.exceptionOrNull()
            assertTrue("Expected transport failure for $fault", err is me.rerere.ai.util.ProviderStreamInterrupted)
            assertTrue((err as me.rerere.ai.util.ProviderStreamInterrupted).hasUsableOutput)
            assertTrue(received.any { it.hasNvidiaContent() })
            assertEquals(listOf(fixture.first), fixture.posts)
            assertFalse(err.message!!.contains("transport-private-fixture"))
            assertTrue(err.message!!.contains("check whether any actions already ran"))
        }
    }


    private class CatalogFixture : PlatformHttpClient {
        val requests = java.util.Collections.synchronizedList(mutableListOf<PlatformHttpRequest>())
        var listingCode = 200
        var listing = """{"data":[{"id":"test/fast-lightning"}]}"""
        var inferenceCode = 200
        override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
            requests += request
            val get = request.method == "GET"
            val code = if (get) listingCode else inferenceCode
            val body = if (get) listing else """{"id":"fixture","model":"test/fast-lightning","choices":[{"message":{"role":"assistant","content":"OK"},"finish_reason":"stop","index":0}]}"""
            return PlatformHttpResponse(code, emptyMap(), body.encodeToByteArray())
        }
        override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> {
            requests += request
            return if (inferenceCode != 200) flowOf(PlatformServerEvent.Failure(statusCode = inferenceCode))
            else flowOf(PlatformServerEvent.Open(200),
                PlatformServerEvent.Event(data = """{"id":"fixture","model":"test/fast-lightning","choices":[{"index":0,"delta":{"role":"assistant","content":"OK"},"finish_reason":"stop"}]}"""),
                PlatformServerEvent.Event(data = "[DONE]"))
        }
        fun methods() = requests.map { it.method }
    }

    @Test fun twoAutoTurnsOneRealGetThenTtlAndKeyChangeForceDiscovery() = runBlocking {
        var clock = 10L
        val http = CatalogFixture()
        val api = OpenAIProvider(http, media, NvidiaCatalogCache(nowMs = { clock }, ttlMs = 60_000))
        val p = provider()
        val auto = TextGenerationParams(model = nvidiaAutoModel())
        api.generateText(p, messages, auto)
        api.generateText(p, messages, auto)
        assertEquals(listOf("GET", "POST", "POST"), http.methods())
        clock += 60_000
        api.generateText(p, messages, auto)
        assertEquals(listOf("GET", "POST", "POST", "GET", "POST"), http.methods())
        val updated = p.copy(apiKey = "new-fixture-only")
        NvidiaModelHealth.connectionChanged(p, updated)
        api.generateText(updated, messages, auto)
        assertEquals(listOf("GET", "POST", "POST", "GET", "POST", "GET", "POST"), http.methods())
        assertEquals(listOf("Bearer new-fixture-only", "Bearer new-fixture-only"),
            http.requests.takeLast(2).map { it.headers["Authorization"] })
    }

    @Test fun explicit404OrAccountFailureInvalidatesCacheAndNextTurnMustReallyList() = runBlocking {
        for (status in listOf(404, 410, 401, 403, 429)) {
            val http = CatalogFixture()
            val p = provider()
            val api = OpenAIProvider(http, media)
            val auto = TextGenerationParams(model = nvidiaAutoModel())
            api.generateText(p, messages, auto)
            http.inferenceCode = status
            assertNotNull(runCatching { api.generateText(p, messages,
                TextGenerationParams(model = Model(modelId = "test/fast-lightning"))) }.exceptionOrNull())
            http.listingCode = status
            val failure = runCatching { api.generateText(p, messages, auto) }.exceptionOrNull()
            assertEquals(status, (failure as KeyRequestException).statusCode)
            assertEquals(listOf("GET", "POST", "POST", "GET"), http.methods())
        }
    }

    @Test fun noCompatibleCacheRefreshesButNeverUsesStaleSavedAlternateOnFailure() = runBlocking {
        val http = CatalogFixture()
        val p = provider().copy(models = listOf(nvidiaAutoModel(),
            Model(modelId = "retired/vision", inputModalities = listOf(Modality.TEXT, Modality.IMAGE))))
        val api = OpenAIProvider(http, media)
        val auto = TextGenerationParams(model = nvidiaAutoModel())
        api.generateText(p, messages, auto)
        val photo = UIMessage(role = me.rerere.ai.core.MessageRole.USER,
            parts = listOf(me.rerere.ai.ui.UIMessagePart.Image("synthetic-fixture")))
        http.listingCode = 503
        assertNotNull(runCatching { api.generateText(p, listOf(photo), auto) }.exceptionOrNull())
        assertEquals(listOf("GET", "POST", "GET"), http.methods())
        http.listingCode = 200
        http.listing = """{"data":[{"id":"new/vision","model_type":"vlm"}]}"""
        api.generateText(p, listOf(photo), auto)
        assertEquals(listOf("GET", "POST", "GET", "GET", "POST"), http.methods())
        assertEquals("new/vision", Json.parseToJsonElement(http.requests.last().body!!.decodeToString())
            .jsonObject.getValue("model").jsonPrimitive.content)
    }

    @Test fun accountChangedWhileDiscoveryInFlightPreventsAnyOldInferenceOrCache() = runBlocking {
        val pending = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val seen = java.util.Collections.synchronizedList(mutableListOf<PlatformHttpRequest>())
        val http = object : PlatformHttpClient {
            override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
                seen += request
                check(request.method == "GET") { "No stale request may send a POST" }
                if (request.headers["Authorization"] == "Bearer dummy-only") {
                    pending.complete(Unit); release.await()
                }
                return PlatformHttpResponse(200, emptyMap(), """{"data":[{"id":"test/fast-lightning"}]}""".encodeToByteArray())
            }
            override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> =
                error("No stale stream may start")
        }
        val p = provider()
        val api = OpenAIProvider(http, media)
        val auto = TextGenerationParams(model = nvidiaAutoModel())
        val task = async { runCatching { api.generateText(p, messages, auto) }.exceptionOrNull() }
        try {
            withTimeout(2_000) { pending.await() }
            NvidiaModelHealth.connectionChanged(p, p.copy(apiKey = "replacement-fixture-only"))
        } finally { release.complete(Unit) }
        assertTrue(withTimeout(2_000) { task.await() } is kotlinx.coroutines.CancellationException)
        assertEquals(listOf("GET"), seen.map { it.method })
        val stale = runCatching { api.streamText(p, messages, auto).toList() }.exceptionOrNull()
        assertTrue(stale is kotlinx.coroutines.CancellationException)
        assertEquals(listOf("GET"), seen.map { it.method })
    }

    @Test fun multiAccountPoolsAlwaysDiscoverWithoutUsingAnotherKeyCatalog() = runBlocking {
        val http = CatalogFixture()
        val p = provider().copy(apiKey = "", apiKeyPool = listOf(
            ApiKeyEntry(key = "synthetic-a"), ApiKeyEntry(key = "synthetic-b")))
        val api = OpenAIProvider(http, media)
        val auto = TextGenerationParams(model = nvidiaAutoModel())
        api.generateText(p, messages, auto)
        api.generateText(p, messages, auto)
        assertEquals(listOf("GET", "POST", "GET", "POST"), http.methods())
    }

    @Test fun streamingAutoSharesSuccessfulCatalogAndForcesRealGetAfter404() = runBlocking {
        val http = CatalogFixture()
        val p = provider()
        val api = OpenAIProvider(http, media)
        val auto = TextGenerationParams(model = nvidiaAutoModel())
        assertTrue(api.streamText(p, messages, auto).toList().any { it.hasNvidiaContent() })
        assertTrue(api.streamText(p, messages, auto).toList().any { it.hasNvidiaContent() })
        assertEquals(listOf("GET", "POST", "POST"), http.methods())
        http.inferenceCode = 404
        assertEquals(404, (runCatching { api.streamText(p, messages, auto).toList() }.exceptionOrNull()
            as KeyRequestException).statusCode)
        http.listingCode = 404
        assertEquals(404, (runCatching { api.streamText(p, messages, auto).toList() }.exceptionOrNull()
            as KeyRequestException).statusCode)
        assertEquals(listOf("GET", "POST", "POST", "POST", "GET"), http.methods())
    }

    @Test fun connectionEditDuringMediaEncodingStopsDirectPostAndStreamWithoutHanging() = runBlocking {
        for (stream in listOf(false, true)) {
            val p = provider()
            val http = CatalogFixture()
            val changingEncoder = object : PlatformMediaEncoder {
                override fun encodeImage(url: String, withPrefix: Boolean): Result<String> {
                    NvidiaModelHealth.connectionChanged(p, p.copy(apiKey = "updated-fixture"))
                    return Result.success("data:image/png;base64,AA==")
                }
                override fun encodeVideo(url: String, withPrefix: Boolean) = error("Not needed")
                override fun encodeAudio(url: String, withPrefix: Boolean) = error("Not needed")
            }
            val api = OpenAIProvider(http, changingEncoder)
            val image = UIMessage(role = me.rerere.ai.core.MessageRole.USER,
                parts = listOf(me.rerere.ai.ui.UIMessagePart.Image("synthetic-fixture")))
            val params = TextGenerationParams(model = Model(modelId = "test/vision",
                inputModalities = listOf(Modality.TEXT, Modality.IMAGE)))
            val error = runCatching {
                withTimeout(2_000) {
                    if (stream) api.streamText(p, listOf(image), params).toList()
                    else api.generateText(p, listOf(image), params)
                }
            }.exceptionOrNull()
            assertTrue(error is kotlinx.coroutines.CancellationException)
            assertFalse(error is kotlinx.coroutines.TimeoutCancellationException)
            assertTrue("No stale image POST after key edit", http.requests.isEmpty())
        }
    }

    @Test fun explicitRefreshAlwaysMakesRealGetAndInvalidatesAutomaticSnapshot() = runBlocking {
        val p = provider()
        val http = CatalogFixture()
        val api = OpenAIProvider(http, media)
        val auto = TextGenerationParams(model = nvidiaAutoModel())
        api.generateText(p, messages, auto)
        assertEquals(listOf("GET", "POST"), http.methods())
        api.listModels(p)
        http.listingCode = 403
        assertEquals(403, (runCatching { api.generateText(p, messages, auto) }.exceptionOrNull()
            as KeyRequestException).statusCode)
        assertEquals(listOf("GET", "POST", "GET", "GET"), http.methods())
    }
    @Test fun autoPhotoRequiresRealAnswerAndOnlyRetriesBeforeAnswerText() = runBlocking {
        val nano = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning"
        val backup = "test/backup-vision"
        val textOnly = "test/text-only"
        for (partial in listOf(false, true)) {
            val posted = mutableListOf<String>()
            val http = object : PlatformHttpClient {
                override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
                    assertEquals("GET", request.method)
                    return PlatformHttpResponse(200, emptyMap(),
                        """{"data":[{"id":"$nano"},{"id":"$backup","model_type":"vlm"},{"id":"$textOnly"}]}""".encodeToByteArray())
                }
                override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = kotlinx.coroutines.flow.flow {
                    val body = Json.parseToJsonElement(request.body!!.decodeToString()).jsonObject
                    val model = body.getValue("model").jsonPrimitive.content
                    posted += model
                    assertTrue(body.getValue("messages").toString().contains("data:image/png;base64,AA=="))
                    if (!partial) assertTrue(body.getValue("messages").toString().contains("Analyze the attached image"))
                    assertNotEquals(textOnly, model)
                    if (model == nano) {
                        assertEquals(false, body.getValue("chat_template_kwargs").jsonObject.getValue("enable_thinking").jsonPrimitive.content.toBoolean())
                        assertFalse(body.getValue("messages").toString().contains("<think>"))
                    }
                    emit(PlatformServerEvent.Open(200))
                    if (model == nano) {
                        emit(PlatformServerEvent.Event(data = """{"choices":[{"index":0,"delta":{"role":"assistant","reasoning_content":"thinking only"},"finish_reason":null}]}"""))
                        if (partial) {
                            emit(PlatformServerEvent.Event(data = """{"choices":[{"index":0,"delta":{"content":"partial"},"finish_reason":null}]}"""))
                            emit(PlatformServerEvent.Failure(statusCode = 200, message = "fixture disconnect"))
                        } else emit(PlatformServerEvent.Event(data = "[DONE]"))
                    } else {
                        emit(PlatformServerEvent.Event(data = """{"choices":[{"index":0,"delta":{"role":"assistant","content":"actual photo answer"},"finish_reason":"stop"}]}"""))
                        emit(PlatformServerEvent.Event(data = "[DONE]"))
                    }
                }
            }
            val image = UIMessage(role = me.rerere.ai.core.MessageRole.USER, parts =
                listOf(me.rerere.ai.ui.UIMessagePart.Text(if (partial) "Analyze photo" else ""),
                    me.rerere.ai.ui.UIMessagePart.Image("data:image/png;base64,AA==")))
            val received = mutableListOf<me.rerere.ai.ui.MessageChunk>()
            val error = runCatching {
                withTimeout(3_000) {
                    OpenAIProvider(http, media).streamText(provider(), listOf(image),
                        TextGenerationParams(model = nvidiaAutoModel())).toList(received)
                }
            }.exceptionOrNull()
            assertTrue(received.any { it.hasNvidiaContent() })
            assertFalse(received.toString().contains("thinking only"))
            if (partial) {
                assertTrue(error is me.rerere.ai.util.ProviderStreamInterrupted)
                assertEquals(listOf(nano), posted)
            } else {
                assertNull(error)
                assertEquals(listOf(nano, backup), posted)
            }
        }
    }
    @Test fun failedHistoricalPhotoCannotBlockStandaloneGreeting() = runBlocking {
        val http = RecordingClient()
        val api = OpenAIProvider(http, media)
        val p = provider()
        val photo = UIMessage(role = me.rerere.ai.core.MessageRole.USER,
            parts = listOf(me.rerere.ai.ui.UIMessagePart.Text("Analyze photo"), me.rerere.ai.ui.UIMessagePart.Image("data:image/png;base64,AA==")))
        val err = runCatching { api.generateText(p, listOf(photo), TextGenerationParams(model = nvidiaAutoModel())) }.exceptionOrNull()
        assertNotNull(err)
        val history = listOf(photo, UIMessage.user("hii"))
        val answer = api.generateText(p, history, TextGenerationParams(model = nvidiaAutoModel()))
        assertTrue(answer.hasNvidiaContent())
        val post = http.requests.last()
        assertEquals("POST", post.method)
        val body = Json.parseToJsonElement(post.body!!.decodeToString()).jsonObject
        assertEquals("real/fresh-model", body.getValue("model").jsonPrimitive.content)
        assertTrue(body.getValue("messages").toString().contains("hii"))
        assertFalse(body.getValue("messages").toString().contains("image_url"))
        assertTrue(history.first().parts.any { it is me.rerere.ai.ui.UIMessagePart.Image })
        assertEquals(listOf(photo, UIMessage.user("What plant is this photo? ")).first(),
            nvidiaAutoRequestMessages(listOf(photo, UIMessage.user("What plant is this photo? "))).first())
    }

}
