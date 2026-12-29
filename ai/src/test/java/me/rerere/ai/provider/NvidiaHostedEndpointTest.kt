package me.rerere.ai.provider

import kotlinx.coroutines.flow.Flow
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
}
