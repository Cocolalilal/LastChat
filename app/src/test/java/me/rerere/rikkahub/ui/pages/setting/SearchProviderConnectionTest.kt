package me.rerere.rikkahub.ui.pages.setting

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import me.rerere.ai.core.InputSchema
import me.rerere.search.ScrapedResult
import me.rerere.search.SearchCommonOptions
import me.rerere.search.SearchResult
import me.rerere.search.SearchService
import me.rerere.search.SearchServiceOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchProviderConnectionTest {
    private val draft = SearchServiceOptions.ZhipuOptions(apiKey = "unsaved-test-fixture")

    @Test
    fun sendsOneSampleQueryUsingTheUnsavedDraft() = runBlocking {
        var requests = 0
        val success = testSearchProviderConnection(draft, fake { params, common, options ->
            requests++
            assertSame(draft, options)
            assertEquals(JsonObject(mapOf("query" to JsonPrimitive("LastChat"))), params)
            assertEquals(1, common.resultSize)
            Result.success(SearchResult(items = emptyList()))
        })
        assertTrue(success)
        assertEquals(1, requests)
    }

    @Test
    fun convertsProviderFailuresToASafeBoolean() = runBlocking {
        val success = testSearchProviderConnection(draft, fake { _, _, _ ->
            Result.failure(IllegalStateException("raw provider response fixture"))
        })
        assertFalse(success)
    }

    @Test
    fun doesNotConsumeCancellationWhenEditingOrClosingTheSheet() = runBlocking {
        val cancellation = CancellationException("Test cancelled")
        val caught = runCatching {
            testSearchProviderConnection(draft, fake { _, _, _ -> Result.failure(cancellation) })
        }.exceptionOrNull()
        assertSame(cancellation, caught)
    }

    private fun fake(
        executeSearch: (JsonObject, SearchCommonOptions, SearchServiceOptions.ZhipuOptions) -> Result<SearchResult>,
    ) = object : SearchService<SearchServiceOptions.ZhipuOptions> {
        override val name = "test search provider"
        override val parameters: InputSchema? = null
        override val scrapingParameters: InputSchema? = null

        override suspend fun search(
            params: JsonObject,
            commonOptions: SearchCommonOptions,
            serviceOptions: SearchServiceOptions.ZhipuOptions,
        ) = executeSearch(params, commonOptions, serviceOptions)

        override suspend fun scrape(
            params: JsonObject,
            commonOptions: SearchCommonOptions,
            serviceOptions: SearchServiceOptions.ZhipuOptions,
        ): Result<ScrapedResult> = error("Connection test must not scrape")
    }
}
