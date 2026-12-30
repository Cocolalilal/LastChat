package me.rerere.rikkahub.data.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
class TechnicalToolHistoryTest {
    @Test fun recordsOnlySafeMetadataAndCapsSession() = runBlocking {
        TechnicalToolHistory.clear()
        TechnicalToolHistory.track("search_web") { JsonPrimitive("private detail") }
        TechnicalToolHistory.track("private-tool-name") { buildJsonObject { put("error", "secret") } }
        val entries = TechnicalToolHistory.entries.value
        assertEquals(TechnicalKind.TOOL, entries.first().kind)
        assertEquals(TechnicalOutcome.FAILED, entries.first().outcome)
        assertEquals(TechnicalKind.SEARCH, entries.last().kind)
        assertFalse(entries.toString().contains("secret")); assertFalse(entries.toString().contains("private"))
        repeat(105) { TechnicalToolHistory.track("other") { JsonNull } }
        assertEquals(100, TechnicalToolHistory.entries.value.size)
        TechnicalToolHistory.clear(); assertTrue(TechnicalToolHistory.entries.value.isEmpty())
    }
    @Test fun cancellationIsRecordedAndPropagated() = runBlocking {
        TechnicalToolHistory.clear()
        val failure = runCatching { TechnicalToolHistory.track("search_web") { throw CancellationException("private") } }.exceptionOrNull()
        assertTrue(failure is CancellationException)
        assertEquals(TechnicalOutcome.CANCELLED, TechnicalToolHistory.entries.value.single().outcome)
        TechnicalToolHistory.clear()
    }
}
