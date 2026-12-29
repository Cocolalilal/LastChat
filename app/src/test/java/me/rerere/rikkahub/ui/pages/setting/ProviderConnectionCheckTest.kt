package me.rerere.rikkahub.ui.pages.setting

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ProviderConnectionCheckTest {
    @Test fun freshNvidiaKeyReadsCatalogOnceAndNeverSendsAnInferencePrompt() = runBlocking {
        val calls = mutableListOf<String>()
        val mode = connectionTestMode(hostedNvidia = true, hasKey = true, hasChatModel = false)
        assertEquals(ConnectionTestMode.CATALOG, mode)
        assertEquals(3, runConnectionCheck(mode, { calls.add("list"); 3 }, { calls.add("chat"); Unit }))
        assertEquals(listOf("list"), calls)
    }

    @Test fun chosenChatModelPreservesManualChatTestOnNvidiaAndOtherProviders() = runBlocking {
        for (hosted in listOf(false, true)) {
            var chat = 0
            val mode = connectionTestMode(hosted, hasKey = true, hasChatModel = true)
            assertEquals(ConnectionTestMode.CHAT, mode)
            assertNull(runConnectionCheck(mode, { error("unexpected list") }, { chat++ }))
            assertEquals(1, chat)
        }
    }

    @Test fun missingConfigurationCannotSilentlyAttemptNetwork() = runBlocking {
        val states = listOf(
            connectionTestMode(true, false, false),
            connectionTestMode(true, false, true),
            connectionTestMode(false, true, false),
        )
        assertEquals(listOf(ConnectionTestMode.NEED_KEY, ConnectionTestMode.NEED_KEY,
            ConnectionTestMode.NEED_MODEL), states)
        for (mode in states) {
            var calls = 0
            val error = runCatching { runConnectionCheck(mode, { ++calls }, { calls++ }) }.exceptionOrNull()
            assertTrue(error is IllegalStateException)
            assertEquals(0, calls)
        }
        assertEquals(ConnectionTestMode.CHAT, connectionTestMode(false, false, true))
    }

    @Test fun emptyCatalogAndFailureNeverFallBackToInference() = runBlocking {
        assertEquals(0, runConnectionCheck(ConnectionTestMode.CATALOG, { 0 }, { error("unexpected chat") }))
        val expected = IllegalStateException("fixture-only")
        val actual = runCatching { runConnectionCheck(ConnectionTestMode.CATALOG, { throw expected },
            { error("unexpected chat") }) }.exceptionOrNull()
        assertSame(expected, actual)
    }

    @Test fun cancellationPropagatesWithoutTryingAnotherOperation() = runBlocking {
        val expected = CancellationException()
        val result = runCatching { runConnectionCheck(ConnectionTestMode.CATALOG, { throw expected },
            { error("unexpected chat") }) }.exceptionOrNull()
        assertSame(expected, result)
    }
}
