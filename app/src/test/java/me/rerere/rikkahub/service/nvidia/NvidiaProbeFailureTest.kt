package me.rerere.rikkahub.service.nvidia

import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.util.PooledKey
import kotlin.uuid.Uuid

class NvidiaProbeFailureTest {
    @Test fun probeSnapshotRetainsResolvedInMemoryKeysWithoutChangingOriginal() {
        val original = ProviderSetting.OpenAI(apiKey = "", baseUrl = "https://integrate.api.nvidia.com/v1")
        val dummy = PooledKey(Uuid.random(), "test", "dummy-unit-test-value", 0)
        original.resolvedApiKeyPool = listOf(dummy)
        val snapshot = snapshotNvidiaHealthProvider(original)
        assertNotSame(original, snapshot)
        assertEquals(original.id, snapshot.id)
        assertEquals(listOf(dummy), snapshot.resolvedApiKeyPool)
        assertTrue(snapshot.apiKey.isBlank())
        assertEquals(listOf(dummy), original.resolvedApiKeyPool)
    }

    @Test fun classificationKeepsProvider404DistinctFromTimeoutAndAccountLimits() {
        val error = IllegalStateException("request failed")
        val expected = mapOf(
            401 to ProbeStatus.AUTH_ERROR, 403 to ProbeStatus.AUTH_ERROR,
            402 to ProbeStatus.RATE_LIMITED, 429 to ProbeStatus.RATE_LIMITED,
            404 to ProbeStatus.UNAVAILABLE, 410 to ProbeStatus.UNAVAILABLE,
            408 to ProbeStatus.TIMEOUT, 422 to ProbeStatus.REQUEST_REJECTED,
            503 to ProbeStatus.TEMPORARY_ERROR,
        )
        expected.forEach { (code, status) -> assertEquals(status, classifyProbeFailure(error, code)) }
        assertEquals(ProbeStatus.UNAVAILABLE, classifyProbeFailure(IllegalStateException("Failed to get models: 404 Not Found")))
        assertEquals(ProbeStatus.UNKNOWN_ERROR, classifyProbeFailure(IllegalStateException("Unexpected content 404 not a status")))
        assertEquals(ProbeStatus.TEMPORARY_ERROR, classifyProbeFailure(IOException()))
        assertEquals(ProbeStatus.TIMEOUT, classifyProbeFailure(SocketTimeoutException()))
    }
    @Test fun userCancelIsNeverAnUnhealthyModel() {
        try { classifyProbeFailure(CancellationException("stop")); fail("cancel swallowed") }
        catch (_: CancellationException) {}
    }
}
