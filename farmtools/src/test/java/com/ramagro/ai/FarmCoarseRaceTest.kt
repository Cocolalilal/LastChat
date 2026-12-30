package com.ramagro.ai

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class FarmCoarseRaceTest {
    @Test fun fasterProviderWinsAndCancelsOther() = runBlocking {
        val cancelled = CompletableDeferred<Unit>()
        val fix = raceFarmCoarseProviders(listOf("fused", "network")) {
            if (it == "fused") try { awaitCancellation() } finally { cancelled.complete(Unit) }
            else { delay(5); "real fix" }
        }
        assertEquals("real fix", fix)
        assertTrue(cancelled.isCompleted)
    }
    @Test fun oneDeadlineCancelsBoth() = runBlocking {
        val cancelled = AtomicInteger()
        val fix = withTimeout(1000) { raceFarmCoarseProviders<String>(listOf("fused", "network"), 25) {
            try { awaitCancellation() } finally { cancelled.incrementAndGet() }
        } }
        assertNull(fix)
        assertEquals(2, cancelled.get())
    }
    @Test fun noProvidersOrAllNullDoNotInventLocation() = runBlocking {
        assertNull(raceFarmCoarseProviders<String>(emptyList()) { error("must not read") })
        assertNull(raceFarmCoarseProviders<String>(listOf("fused","network")) { null })
    }
}
