package me.rerere.search

import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.common.http.jsonPrimitiveOrNull
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.search.SearchResult.SearchResultItem
import me.rerere.search.SearchService.Companion.json
import me.rerere.search.SearchService.Companion.platformHttpClient

/**
 * Venice AI standalone Web Search (`POST /api/v1/augment/search`) and
 * Web Scrape (`POST /api/v1/augment/scrape`) service.
 */
object VeniceSearchService : SearchService<SearchServiceOptions.VeniceOptions> {
    override val name: String = "Venice"

    override val parameters: InputSchema?
        get() = InputSchema.Obj(
            properties = buildJsonObject {
                put("query", buildJsonObject {
                    put("type", "string")
                    put("description", "search keyword")
                })
            },
            required = listOf("query")
        )

    override val scrapingParameters: InputSchema?
        get() = InputSchema.Obj(
            properties = buildJsonObject {
                put("url", buildJsonObject {
                    put("type", "string")
                    put("description", "public url to scrape into markdown")
                })
            },
            required = listOf("url")
        )

    override suspend fun search(
        params: JsonObject,
        commonOptions: SearchCommonOptions,
        serviceOptions: SearchServiceOptions.VeniceOptions,
    ): Result<SearchResult> = withContext(searchIoDispatcher) {
        runCatching {
            val apiKey = serviceOptions.apiKey.trim().takeIf { it.isNotBlank() }
                ?: error("Venice API key is required")
            val query = params["query"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: error("query is required")
            val provider = serviceOptions.searchProvider.trim().lowercase()
                .takeIf { it in setOf("brave", "google", "exa") } ?: "brave"
            val limit = commonOptions.resultSize.coerceIn(1, 20)

            val requestBody = buildJsonObject {
                put("query", query)
                put("search_provider", provider)
                put("limit", limit)
            }

            val response = platformHttpClient.execute(
                PlatformHttpRequest(
                    method = "POST",
                    url = "https://api.venice.ai/api/v1/augment/search",
                    headers = mapOf(
                        "Authorization" to "Bearer $apiKey",
                        "Accept" to "application/json",
                        "Content-Type" to "application/json",
                    ),
                    body = requestBody.toString().encodeToByteArray(),
                    mediaType = "application/json",
                )
            )
            if (response.statusCode !in 200..299) {
                error("Venice search failed (#${response.statusCode}): ${response.body.decodeToString()}")
            }
            val parsed = json.decodeFromString<VeniceSearchResponse>(response.body.decodeToString())
            val items = parsed.results.orEmpty().map { item ->
                SearchResultItem(
                    title = item.title.orEmpty(),
                    url = item.url.orEmpty(),
                    text = item.content.orEmpty(),
                    publishedAt = item.date?.takeIf { it.isNotBlank() },
                )
            }
            SearchResult(answer = null, items = items)
        }
    }

    override suspend fun scrape(
        params: JsonObject,
        commonOptions: SearchCommonOptions,
        serviceOptions: SearchServiceOptions.VeniceOptions,
    ): Result<ScrapedResult> = withContext(searchIoDispatcher) {
        runCatching {
            val apiKey = serviceOptions.apiKey.trim().takeIf { it.isNotBlank() }
                ?: error("Venice API key is required")
            val url = params["url"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                ?: error("url is required")
            require(url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                "url must use http:// or https://"
            }

            val requestBody = buildJsonObject {
                put("url", url)
            }

            val response = platformHttpClient.execute(
                PlatformHttpRequest(
                    method = "POST",
                    url = "https://api.venice.ai/api/v1/augment/scrape",
                    headers = mapOf(
                        "Authorization" to "Bearer $apiKey",
                        "Accept" to "application/json",
                        "Content-Type" to "application/json",
                    ),
                    body = requestBody.toString().encodeToByteArray(),
                    mediaType = "application/json",
                )
            )
            if (response.statusCode !in 200..299) {
                error("Venice scrape failed (#${response.statusCode}): ${response.body.decodeToString()}")
            }
            val parsed = json.decodeFromString<VeniceScrapeResponse>(response.body.decodeToString())
            ScrapedResult(
                urls = listOf(
                    ScrapedResultUrl(
                        url = parsed.url?.takeIf { it.isNotBlank() } ?: url,
                        content = parsed.content.orEmpty(),
                    )
                )
            )
        }
    }

    @Serializable
    private data class VeniceSearchResponse(
        val query: String? = null,
        val results: List<VeniceSearchItem>? = null,
    )

    @Serializable
    private data class VeniceSearchItem(
        val title: String? = null,
        val url: String? = null,
        val content: String? = null,
        val date: String? = null,
    )

    @Serializable
    private data class VeniceScrapeResponse(
        val url: String? = null,
        val content: String? = null,
        val format: String? = null,
    )
}
