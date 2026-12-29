package me.rerere.ai.provider

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test

class NvidiaHealthRevisionTest {
    private fun provider() = ProviderSetting.OpenAI(
        baseUrl = "https://integrate.api.nvidia.com/v1", apiKey = "old-fixture-only",
    )

    @Test fun late404IsRejectedAfterKeyReplacementAndOtherProviderIsUntouched() = runBlocking {
        val old = provider()
        val unrelated = provider()
        val oldTicket = NvidiaModelHealth.capture(old)
        val otherTicket = NvidiaModelHealth.capture(unrelated)
        assertTrue(NvidiaModelHealth.update(otherTicket, "example/model", NvidiaHealth.WORKING))
        val release = CompletableDeferred<Unit>()
        val late = async {
            release.await()
            NvidiaModelHealth.update(oldTicket, "example/model", NvidiaHealth.UNAVAILABLE)
        }
        val replacement = old.copy(apiKey = "new-fixture-only")
        try {
            NvidiaModelHealth.connectionChanged(old, replacement)
            assertNull(NvidiaModelHealth.capture(old))
            assertNull(NvidiaModelHealth.status(replacement.id, "example/model"))
            assertTrue(NvidiaModelHealth.update(NvidiaModelHealth.capture(replacement), "example/model", NvidiaHealth.WORKING))
        } finally { release.complete(Unit) }
        assertFalse(late.await())
        assertEquals(NvidiaHealth.WORKING, NvidiaModelHealth.status(replacement.id, "example/model"))
        assertEquals(NvidiaHealth.WORKING, NvidiaModelHealth.status(unrelated.id, "example/model"))
    }

    @Test fun returningToSameCredentialCannotReviveOldTicketOrNestedProbe() = runBlocking {
        val a = provider()
        val b = a.copy(apiKey = "other-fixture-only")
        val old = checkNotNull(NvidiaModelHealth.capture(a))
        NvidiaModelHealth.connectionChanged(a, b)
        NvidiaModelHealth.connectionChanged(b, a)
        val fresh = NvidiaModelHealth.capture(a)
        assertNotSame(old, fresh)
        val nested = withContext(old) { NvidiaModelHealth.captureForRequest(a) }
        assertSame(old, nested)
        assertFalse(NvidiaModelHealth.update(nested, "m", NvidiaHealth.UNAVAILABLE))
        assertTrue(NvidiaModelHealth.update(fresh, "m", NvidiaHealth.WORKING))
        NvidiaModelHealth.connectionChanged(a, null)
        assertNull(NvidiaModelHealth.capture(a))
        assertFalse(NvidiaModelHealth.update(fresh, "m", NvidiaHealth.UNAVAILABLE))
        assertNull(NvidiaModelHealth.status(a.id, "m"))
    }

    @Test fun metadataAndUnrelatedProviderEditsDoNotInvalidateButPoolAndEndpointEditsDo() {
        val a = provider().copy(apiKey = "", apiKeyPool = listOf(ApiKeyEntry(key = "fixture-only")))
        val original = NvidiaModelHealth.capture(a)
        val renamed = a.copy(name = "Different name")
        NvidiaModelHealth.connectionChanged(a, renamed)
        assertSame(original, NvidiaModelHealth.capture(renamed))
        val foreign = ProviderSetting.OpenAI(baseUrl = "https://example.test/v1")
        NvidiaModelHealth.connectionChanged(foreign, foreign.copy(apiKey = "unrelated-fixture"))
        assertTrue(NvidiaModelHealth.isCurrent(original))
        val changed = renamed.copy(apiKeyPool = renamed.apiKeyPool.map { it.copy(key = "replacement-fixture") })
        NvidiaModelHealth.connectionChanged(renamed, changed)
        assertFalse(NvidiaModelHealth.isCurrent(original))
        val second = NvidiaModelHealth.capture(changed)
        NvidiaModelHealth.connectionChanged(changed, changed.copy(baseUrl = "https://example.test/v1"))
        assertFalse(NvidiaModelHealth.isCurrent(second))
        assertNull(NvidiaModelHealth.capture(changed))
    }
}
