package me.rerere.ai.provider

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class NvidiaResponseStreamTest {
    private fun stream(models: List<Int>, failures: MutableList<Int>, ok: MutableList<Int>, request: suspend (Int) -> Flow<String>) =
        nvidiaResponseStream(models, { it.isNotBlank() }, { it.message == "HTTP 429" }, { m, _ -> failures.add(m) },
            { ok.add(it) }, firstResponseMs = 100, idleMs = 600, request = request)

    @Test fun firstTokenIsDeliveredBeforeGenerationEnds() = runBlocking {
        val release = CompletableDeferred<Unit>()
        val begun = CompletableDeferred<Unit>()
        val received = mutableListOf<String>()
        val output = stream(listOf(1), mutableListOf(), mutableListOf()) { flow {
            emit("one"); release.await(); emit("two")
        } }
        val job = launch { output.collect { received.add(it); begun.complete(Unit) } }
        withTimeout(500) { begun.await() }
        assertEquals(listOf("one"), received)
        release.complete(Unit); job.join()
        assertEquals(listOf("one","two"), received)
    }

    @Test fun boundedFallbackOnlyBeforeVisibleContent() = runBlocking {
        val failed = mutableListOf<Int>(); val ok = mutableListOf<Int>()
        val result = stream(listOf(1,2), failed, ok) { m ->
            if (m == 1) flow { emit(""); error("offline") } else flowOf("answer")
        }.toList()
        assertEquals(listOf("answer"), result); assertEquals(listOf(1), failed); assertEquals(listOf(2), ok)
        val tried = mutableListOf<Int>(); val seen = mutableListOf<String>()
        val err = runCatching { stream(listOf(1,2), mutableListOf(), mutableListOf()) { m ->
            tried.add(m); flow { emit("half"); error("connection") }
        }.toList(seen) }.exceptionOrNull()
        assertEquals("connection", err?.message); assertEquals(listOf("half"), seen); assertEquals(listOf(1), tried)
    }

    @Test fun rateLimitPropagatesWithoutRotatingAndTimeoutCanFallBack() = runBlocking {
        val tried = mutableListOf<Int>()
        val err = runCatching { stream(listOf(1,2), tried, mutableListOf()) { flow { error("HTTP 429") } }.toList() }.exceptionOrNull()
        assertEquals("HTTP 429", err?.message); assertEquals(listOf(1), tried)
        assertEquals(listOf("yes"), stream(listOf(1,2), mutableListOf(), mutableListOf()) { m ->
            if (m == 1) flow { awaitCancellation() } else flowOf("yes")
        }.toList())
    }

    @Test fun stopsAtFourAndCallerCancellationIsNotFailure() = runBlocking {
        val failed = mutableListOf<Int>()
        runCatching { stream((1..9).toList(), failed, mutableListOf()) { flow { error("offline") } }.toList() }
        assertEquals(listOf(1,2,3,4), failed)
        failed.clear()
        val job = launch { stream(listOf(1,2), failed, mutableListOf()) { flow { awaitCancellation() } }.toList() }
        job.cancel(CancellationException("stop")); job.join()
        assertTrue(failed.isEmpty())
    }
    @Test fun transportFailureUsesSafeMessageAndNeverReplaysCommittedOutput() = runBlocking {
        val attempted = mutableListOf<Int>()
        val partial = mutableListOf<String>()
        val interruption = me.rerere.ai.util.ProviderStreamInterrupted(true)
        val error = runCatching {
            stream(listOf(1, 2), mutableListOf(), mutableListOf()) { model ->
                attempted.add(model)
                flow { emit("partial tool argument or reply"); throw interruption }
            }.toList(partial)
        }.exceptionOrNull()
        assertSame(interruption, error)
        assertEquals(listOf(1), attempted)
        assertEquals(listOf("partial tool argument or reply"), partial)
        assertFalse(error!!.message!!.contains("HTTP 200"))
        assertTrue(error.message!!.contains("actions already ran"))
        assertNull(error.cause)
        val recovered = stream(listOf(1, 2), mutableListOf(), mutableListOf()) { model ->
            if (model == 1) flow { throw me.rerere.ai.util.ProviderStreamInterrupted(false) }
            else flowOf("alternate")
        }.toList()
        assertEquals(listOf("alternate"), recovered)
    }

    @Test fun serviceUnavailableFallsBackWithoutVisibleErrorOrDuplicateAttempts() = runBlocking {
        val failed = mutableListOf<Int>()
        val attempted = mutableListOf<Int>()
        val result = stream(listOf(1, 1, 2), failed, mutableListOf()) { model ->
            attempted.add(model)
            if (model == 1) flow { error("HTTP 503") } else flowOf("alternate")
        }.toList()
        assertEquals(listOf("alternate"), result)
        assertEquals(listOf(1, 2), attempted)
        assertEquals(listOf(1), failed)
    }

    @Test fun globalBudgetStopsEvenAContinuouslyStreamingReplyWithoutReplaying() = runBlocking {
        val tried = mutableListOf<Int>()
        val received = mutableListOf<String>()
        val error = runCatching {
            nvidiaResponseStream(
                listOf(1, 2), { value: String -> value.isNotBlank() }, { false },
                { _, _ -> }, {}, firstResponseMs = 500, idleMs = 500, totalMs = 180
            ) { model ->
                tried.add(model)
                flow {
                    emit("partial")
                    while (true) { delay(30); emit("token") }
                }
            }.toList(received)
        }.exceptionOrNull()
        assertTrue(error is NvidiaStreamTimeout)
        assertTrue(received.isNotEmpty())
        assertEquals(listOf(1), tried)
    }

    @Test fun photoReasoningOnlyDoesNotCommitOrBecomeFalseSuccess() = runBlocking {
        val failed = mutableListOf<Int>()
        val succeeded = mutableListOf<Int>()
        val tried = mutableListOf<Int>()
        val result = nvidiaResponseStream(
            listOf(1, 2), { value: String -> value.startsWith("answer:") }, { false },
            { m, _ -> failed.add(m) }, { succeeded.add(it) },
            firstResponseMs = 200, idleMs = 200, retainPreamble = false,
        ) { model ->
            tried.add(model)
            if (model == 1) flowOf("reasoning: stuck")
            else flowOf("reasoning: brief", "answer: leaf observed")
        }.toList()
        assertEquals(listOf("answer: leaf observed"), result)
        assertEquals(listOf(1, 2), tried)
        assertEquals(listOf(1), failed)
        assertEquals(listOf(2), succeeded)
    }

    @Test fun requestPreparationAndReasoningWithoutAnswerAreBounded() = runBlocking {
        val failed = mutableListOf<Int>()
        val result = withTimeout(1_000) {
            nvidiaResponseStream(
                listOf(1, 2, 3), { value: String -> value.startsWith("answer:") }, { false },
                { m, _ -> failed.add(m) }, {}, firstResponseMs = 120,
                idleMs = 200, totalMs = 600, retainPreamble = false,
            ) { model ->
                if (model == 1) awaitCancellation()
                if (model == 2) flow { while (true) { emit("reasoning"); delay(10) } }
                else flowOf("answer: observed")
            }.toList()
        }
        assertEquals(listOf(1, 2), failed)
        assertEquals(listOf("answer: observed"), result)
    }

    @Test fun photoAnswerThenFailureDoesNotRetryAnotherModel() = runBlocking {
        val tried = mutableListOf<Int>(); val seen = mutableListOf<String>()
        val error = runCatching {
            nvidiaResponseStream(listOf(1, 2), { value: String -> value.startsWith("answer:") },
                { false }, { _, _ -> }, {}, retainPreamble = false) { model ->
                tried.add(model)
                flow { emit("reasoning"); emit("answer: partial"); error("connection dropped") }
            }.toList(seen)
        }.exceptionOrNull()
        assertEquals("connection dropped", error?.message)
        assertEquals(listOf("answer: partial"), seen)
        assertEquals(listOf(1), tried)
    }

}
