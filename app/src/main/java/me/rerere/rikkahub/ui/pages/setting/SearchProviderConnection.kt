package me.rerere.rikkahub.ui.pages.setting

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.search.SearchCommonOptions
import me.rerere.search.SearchService
import me.rerere.search.SearchServiceOptions

internal const val SEARCH_CONNECTION_TEST_QUERY = "LastChat"

internal suspend fun <T : SearchServiceOptions> testSearchProviderConnection(
    options: T,
    service: SearchService<T> = SearchService.getService(options),
): Boolean = withTimeoutOrNull(20_000L) {
    try {
        // Only a fixed sample query leaves the device; never forward chat text.
        service.search(
            params = buildJsonObject { put("query", SEARCH_CONNECTION_TEST_QUERY) },
            commonOptions = SearchCommonOptions(resultSize = 1),
            serviceOptions = options,
        ).getOrThrow()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // The provider may include credentials or raw response text in exceptions.
        false
    }
} ?: false
