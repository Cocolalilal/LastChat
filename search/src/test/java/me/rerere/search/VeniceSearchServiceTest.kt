package me.rerere.search

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformHttpResponse
import me.rerere.common.platform.PlatformServerEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VeniceSearchServiceTest {
    @Test
    fun searchAndScrapeCallVeniceAugmentEndpoints() = runBlocking {
        val requests = mutableListOf<PlatformHttpRequest>()
        SearchService.installPlatformHttpClient(object : PlatformHttpClient {
            override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
                requests += request
                return when (request.url) {
                    "https://api.venice.ai/api/v1/augment/search" -> PlatformHttpResponse(
                        statusCode = 200,
                        body = """{"query":"venice e2ee","results":[{"title":"Venice E2EE","url":"https://docs.venice.ai/guides/features/tee-e2ee-models","content":"Private TEE inference","date":"2026-11-20T00:00:00.000Z"}]}""".encodeToByteArray()
                    )
                    "https://api.venice.ai/api/v1/augment/scrape" -> PlatformHttpResponse(
                        statusCode = 200,
                        body = """{"url":"https://docs.venice.ai/overview/privacy","content":"# Privacy\nZero data retention.","format":"markdown"}""".encodeToByteArray()
                    )
                    else -> PlatformHttpResponse(statusCode = 404, body = "not found".encodeToByteArray())
                }
            }

            override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = emptyFlow()
        })

        val options = SearchServiceOptions.VeniceOptions(apiKey = "vk-test", searchProvider = "exa")
        assertTrue(SearchService.getService(options) === VeniceSearchService)

        val searchResult = VeniceSearchService.search(
            params = buildJsonObject { put("query", "venice e2ee") },
            commonOptions = SearchCommonOptions(resultSize = 5),
            serviceOptions = options,
        ).getOrThrow()
        assertEquals(1, searchResult.items.size)
        assertEquals("Venice E2EE", searchResult.items[0].title)
        assertEquals("https://docs.venice.ai/guides/features/tee-e2ee-models", searchResult.items[0].url)
        assertTrue(requests[0].body!!.decodeToString().contains("\"search_provider\":\"exa\""))

        val scrapeResult = VeniceSearchService.scrape(
            params = buildJsonObject { put("url", "https://docs.venice.ai/overview/privacy") },
            commonOptions = SearchCommonOptions(),
            serviceOptions = options,
        ).getOrThrow()
        assertEquals(1, scrapeResult.urls.size)
        assertEquals("# Privacy\nZero data retention.", scrapeResult.urls[0].content)
    }

    @Test
    fun searchAndScrapeRejectBlankApiKeyAndUnsafeUrls() = runBlocking {
        val blankKeyRes = VeniceSearchService.search(
            params = buildJsonObject { put("query", "test") },
            commonOptions = SearchCommonOptions(),
            serviceOptions = SearchServiceOptions.VeniceOptions(apiKey = "   "),
        )
        assertTrue(blankKeyRes.isFailure)

        val unsafeScrapeRes = VeniceSearchService.scrape(
            params = buildJsonObject { put("url", "file:///etc/passwd") },
            commonOptions = SearchCommonOptions(),
            serviceOptions = SearchServiceOptions.VeniceOptions(apiKey = "vk-test"),
        )
        assertTrue(unsafeScrapeRes.isFailure)
    }
}
