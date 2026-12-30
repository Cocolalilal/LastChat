package me.rerere.rikkahub.service.nvidia

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class NvidiaProbeRunnerTest {
    private fun runner(scope: CoroutineScope) = NvidiaProbeRunner<String>(
        scope = scope, key = { it }, timeoutMs = { _, a -> if (a == 1) 40 else 90 },
        classify = {
            when (it.message) {
                "auth" -> ProbeStatus.AUTH_ERROR
                "rate" -> ProbeStatus.RATE_LIMITED
                "404" -> ProbeStatus.UNAVAILABLE
                "io" -> ProbeStatus.TEMPORARY_ERROR
                else -> ProbeStatus.UNKNOWN_ERROR
            }
        },
        retryDelayMs = 1, discoveryTimeoutMs = 100,
    )
    private suspend fun done(r: NvidiaProbeRunner<String>, id: String = "p") =
        withTimeout(2000) { r.scans.first { it[id]?.running == false }.getValue(id) }

    @Test fun concurrentQueueKeepsPerModelProgressAndNoSecondScan() = runBlocking {
        val r = runner(this)
        val active = AtomicInteger()
        val peak = AtomicInteger()
        val pair = CompletableDeferred<Unit>()
        assertTrue(r.start("p", listOf("b", "c"), discover = { listOf("a", "b") }, test = { model, _ ->
            val current = active.incrementAndGet()
            peak.updateAndGet { maxOf(it, current) }
            if (current == 2) pair.complete(Unit)
            try {
                pair.await()
                if (model == "a") delay(15)
                ProbeStatus.WORKING
            } finally { active.decrementAndGet() }
        }))
        assertFalse(r.start("other", listOf("x"), discover = { emptyList() }, test = { _, _ -> ProbeStatus.WORKING }))
        val scan = done(r)
        assertEquals(3, scan.completed)
        assertEquals(listOf("a", "b", "c"), scan.rows.map { it.model })
        assertTrue(scan.rows.all { it.status == ProbeStatus.WORKING })
        assertEquals(2, peak.get())
    }

    @Test fun retriesOnlyTransientAndDoesNotMarkReasoningOrEmptyOffline() = runBlocking {
        val r = runner(this)
        val calls = mutableMapOf<String, Int>()
        r.start("p", listOf("io", "time", "reason", "empty", "404", "unknown"),
            discover = { emptyList() }, test = { model, _ ->
                calls[model] = (calls[model] ?: 0) + 1
                when (model) {
                    "io" -> if (calls.getValue(model) == 1) error("io") else ProbeStatus.WORKING
                    "time" -> if (calls.getValue(model) == 1) awaitCancellation() else ProbeStatus.WORKING
                    "reason" -> ProbeStatus.REASONING_ONLY
                    "empty" -> ProbeStatus.EMPTY_RESPONSE
                    "404" -> error("404")
                    else -> ProbeStatus.UNKNOWN_ERROR
                }
            })
        val scan = done(r); val results = scan.rows.associate { it.model to it.status }
        assertEquals(ProbeStatus.WORKING, results["time"]); assertEquals(ProbeStatus.WORKING, results["io"])
        assertEquals(ProbeStatus.REASONING_ONLY, results["reason"])
        assertEquals(ProbeStatus.EMPTY_RESPONSE, results["empty"])
        assertEquals(ProbeStatus.UNAVAILABLE, results["404"]); assertEquals(ProbeStatus.UNKNOWN_ERROR, results["unknown"])
        assertEquals(2, calls["time"]); assertEquals(2, calls["io"])
        assertEquals(1, calls["reason"]); assertEquals(1, calls["empty"]); assertEquals(1, calls["404"])
    }

    @Test fun rateLimitStopsQueueAndCancelsOtherInflight() = runBlocking {
        for (reason in listOf("auth", "rate")) {
            val r = runner(this)
            val calls = mutableListOf<String>()
            val secondStarted = CompletableDeferred<Unit>()
            r.start("p", listOf("a", "b", "c", "d"), discover = { emptyList() }, test = { model, _ ->
                calls.add(model)
                if (model == "a") { secondStarted.await(); error(reason) }
                if (model == "b") { secondStarted.complete(Unit); awaitCancellation() }
                ProbeStatus.WORKING
            })
            val scan = done(r)
            assertEquals(if (reason == "auth") ProbeStatus.AUTH_ERROR else ProbeStatus.RATE_LIMITED, scan.stopReason)
            assertEquals(setOf("a", "b"), calls.toSet())
            assertEquals(1, scan.completed)
            assertTrue(scan.rows.drop(1).all { it.status == ProbeStatus.STOPPED })
        }
    }

    @Test fun discoveryAuthStopsWithoutRequestsAnd404FallsBackToSaved() = runBlocking {
        val r = runner(this); val count = AtomicInteger()
        r.start("p", listOf("a"), discover = { error("auth") }, test = { _, _ ->
            count.incrementAndGet(); ProbeStatus.WORKING
        })
        assertEquals(ProbeStatus.AUTH_ERROR, done(r).stopReason); assertEquals(0, count.get())
        r.start("p", listOf("a"), discover = { error("404") }, test = { _, _ -> ProbeStatus.WORKING })
        val scan = done(r)
        assertTrue(scan.discoveryFailed); assertEquals(ProbeStatus.UNAVAILABLE, scan.discoveryStatus)
        assertEquals(1, scan.completed)
    }

    @Test fun staleNotificationCannotCancelNextRunAndCancelKeepsCompletedRows() = runBlocking {
        val r = runner(this)
        r.start("p", listOf("a"), discover = { emptyList() }, test = { _, _ -> ProbeStatus.WORKING })
        val old = done(r).runId
        r.start("p", listOf("a", "b"), discover = { emptyList() }, test = { model, _ ->
            if (model == "b") awaitCancellation() else ProbeStatus.WORKING
        })
        withTimeout(500) { r.scans.first { it["p"]?.rows?.firstOrNull()?.status == ProbeStatus.WORKING } }
        val fresh = r.scans.value.getValue("p").runId
        assertNotEquals(old, fresh)
        r.cancel("p", old)
        assertTrue(r.scans.value.getValue("p").running)
        r.cancel("p", fresh)
        val result = done(r)
        assertTrue(result.cancelled)
        assertEquals(ProbeStatus.WORKING, result.rows[0].status)
        assertEquals(ProbeStatus.STOPPED, result.rows[1].status)
    }

    @Test fun changedConnectionDiscardsRowsCancelsOldWorkerAndKeepsOtherProvider() = runBlocking {
        val r = runner(this)
        r.start("other", listOf("x"), discover = { emptyList() }, test = { _, _ -> ProbeStatus.WORKING })
        val unrelated = done(r, "other")
        val began = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val results = AtomicInteger()
        assertTrue(r.start("p", listOf("old"), discover = { emptyList() }, test = { _, _ ->
            began.complete(Unit)
            try { awaitCancellation() } catch (_: CancellationException) {
                cancelled.complete(Unit)
                // Adversarial delayed network adapter returns a stale 404 even after cancel.
                withContext(NonCancellable) { release.await() }
                ProbeStatus.UNAVAILABLE
            }
        }, onResult = { _, _ -> results.incrementAndGet() }))
        try {
            withTimeout(500) { began.await() }
            r.discard("p")
            withTimeout(500) { cancelled.await() }
            assertFalse(r.scans.value.containsKey("p"))
            assertEquals(unrelated, r.scans.value["other"])
        } finally { release.complete(Unit) }
        withTimeout(2_000) {
            while (!r.start("p", listOf("new"), discover = { emptyList() }, test = { _, _ -> ProbeStatus.WORKING })) delay(1)
        }
        assertEquals(0, results.get())
        val fresh = done(r)
        assertEquals(listOf("new"), fresh.rows.map { it.model })
        assertEquals(ProbeStatus.WORKING, fresh.rows.single().status)
        assertEquals(unrelated, r.scans.value["other"])
    }

    @Test fun authoritativeCatalogNeverProbesAStaleSavedSpecialist() = runBlocking {
        val calls = mutableListOf<String>()
        val r = NvidiaProbeRunner<String>(scope = this, key = { it }, timeoutMs = { _, _ -> 1000L },
            classify = { ProbeStatus.UNKNOWN_ERROR }, authoritativeDiscovery = true)
        r.start("p", listOf("stale/specialist"), discover = { listOf("live/chat") }, test = { m, _ ->
            calls.add(m); ProbeStatus.WORKING
        })
        assertEquals(listOf("live/chat"), done(r).rows.map { it.model })
        r.start("p", listOf("stale/specialist"), discover = { emptyList() }, test = { m, _ ->
            calls.add(m); ProbeStatus.WORKING
        })
        assertTrue(done(r).rows.isEmpty())
        assertEquals(listOf("live/chat"), calls)
    }
}
