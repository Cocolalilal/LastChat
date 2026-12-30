package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal enum class TechnicalKind { SEARCH, TOOL }
internal enum class TechnicalOutcome { SUCCEEDED, FAILED, CANCELLED }
internal data class TechnicalToolEvent(val kind: TechnicalKind, val outcome: TechnicalOutcome, val finishedAt: Long, val elapsedMs: Long)

/** Settings-only session diagnostics. Never stores a name, argument, query, response, image, credential or error text. */
internal object TechnicalToolHistory {
    private const val LIMIT = 100
    private val events = MutableStateFlow<List<TechnicalToolEvent>>(emptyList())
    val entries = events.asStateFlow()
    fun clear() { events.value = emptyList() }
    private fun record(kind: TechnicalKind, outcome: TechnicalOutcome, start: Long) {
        val event = TechnicalToolEvent(kind, outcome, System.currentTimeMillis(), ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(0L))
        events.update { (listOf(event) + it).take(LIMIT) }
    }
    suspend fun track(toolName: String, execute: suspend () -> JsonElement): JsonElement {
        val kind = if (toolName in setOf("search_web", "scrape_web")) TechnicalKind.SEARCH else TechnicalKind.TOOL
        val start = System.nanoTime()
        try {
            val result = execute()
            val failed = result is JsonObject && (result["error"]?.let { it != JsonNull } == true ||
                (result["isError"] as? JsonPrimitive)?.contentOrNull == "true" ||
                (result["success"] as? JsonPrimitive)?.contentOrNull == "false")
            record(kind, if (failed) TechnicalOutcome.FAILED else TechnicalOutcome.SUCCEEDED, start)
            return result
        } catch (cancel: CancellationException) {
            record(kind, TechnicalOutcome.CANCELLED, start); throw cancel
        } catch (failure: Exception) {
            record(kind, TechnicalOutcome.FAILED, start); throw failure
        }
    }
}
