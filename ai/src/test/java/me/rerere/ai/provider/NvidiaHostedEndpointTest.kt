package me.rerere.ai.provider

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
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

    @Test fun serverSpellingRetainsPreferredSavedCapabilitiesAndDropsStaleIds() {
        val saved = Model(modelId = "NVIDIA/Model", displayName = "My configured vision model",
            inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
        val p = ProviderSetting.OpenAI(baseUrl = base,
            models = listOf(nvidiaAutoModel(), saved, Model(modelId = "obsolete/model")),
            nvidiaAutoCandidates = listOf(Model(modelId = "nvidia/model", displayName = "Generic")))
        val current = p.withCurrentNvidiaModels(listOf(Model(modelId = "nvidia/model"), nvidiaAutoModel()))
        assertEquals(1, current.models.size)
        assertEquals("nvidia/model", current.models.single().modelId)
        assertEquals(saved.displayName, current.models.single().displayName)
        assertTrue(Modality.IMAGE in current.models.single().inputModalities)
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

    @Test fun autoDiscoversFreshModelAndNeverPostsVirtualIdOrStaleAuthorization() = runBlocking {
        val http = RecordingClient()
        val p = provider()
        OpenAIProvider(http, media).generateText(p, messages,
            TextGenerationParams(model = nvidiaAutoModel(),
                customHeaders = listOf(CustomHeader("authorization", "Bearer stale-dummy"),
                    CustomHeader("X-Test", "preserve")),
                customBody = listOf(CustomBody("model", JsonPrimitive(NVIDIA_AUTO_MODEL_ID)))))
        assertEquals(listOf("$base/models", "$base/chat/completions"), http.requests.map { it.url })
        val post = http.requests.last()
        val body = Json.parseToJsonElement(post.body!!.decodeToString()).jsonObject
        assertEquals("real/fresh-model", body.getValue("model").jsonPrimitive.content)
        assertEquals(listOf("Bearer dummy-only"), post.headers.filterKeys {
            it.equals("Authorization", ignoreCase = true)
        }.values.toList())
        assertEquals("preserve", post.headers["X-Test"])
        assertTrue(p.models.any { it.modelId == "retired/old-model" }) // no settings mutation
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
        NvidiaModelHealth.update(p.id, http.ultra, NvidiaHealth.WORKING)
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

}
