package me.rerere.locallm.litert

import kotlinx.coroutines.CancellationException
import me.rerere.ai.core.TokenUsage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class LiteRtTokenUsageTest {
    @Test
    fun `benchmark failure leaves usage absent instead of failing the reply`() {
        val usage = readLiteRtTokenUsage {
            throw IllegalStateException("Failed to get benchmark info: INTERNAL: Benchmark is not enabled.")
        }

        assertNull(usage)
    }

    @Test
    fun `available benchmark preserves token counts`() {
        assertEquals(
            TokenUsage(promptTokens = 24, completionTokens = 12, totalTokens = 36),
            readLiteRtTokenUsage { benchmark(promptTokens = 24, completionTokens = 12) },
        )
    }

    @Test
    fun `unknown counts do not reduce the total`() {
        assertEquals(
            TokenUsage(promptTokens = 0, completionTokens = 12, totalTokens = 12),
            readLiteRtTokenUsage { benchmark(promptTokens = -1, completionTokens = 12) },
        )
    }

    @Test
    fun `cancellation is propagated`() {
        val cancellation = CancellationException("Cancelled")
        val thrown = assertThrows(CancellationException::class.java) {
            readLiteRtTokenUsage { throw cancellation }
        }

        assertSame(cancellation, thrown)
    }

    private fun benchmark(promptTokens: Int, completionTokens: Int) =
        LegacyBenchmarkCounts(promptTokens, completionTokens)
}
