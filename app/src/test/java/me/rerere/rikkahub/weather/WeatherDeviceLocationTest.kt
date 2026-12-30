package me.rerere.rikkahub.weather

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class WeatherDeviceLocationTest {
    private class Source(
        val granted: Boolean = true,
        val enabled: Boolean = true,
        val order: List<String> = listOf("fused", "network"),
        val next: suspend (String) -> Pair<Double, Double>? = { 26.887654 to 75.802345 },
    ) : WeatherLocationSource {
        val reads = mutableListOf<String>()
        override fun hasPermission() = granted
        override fun isEnabled() = enabled
        override fun providers() = order
        override suspend fun fix(provider: String): Pair<Double, Double>? {
            reads += provider
            return next(provider)
        }
    }
    private fun failure(cause: DeviceLocationIssue) = DeviceLocationResult.Failed(cause)

    @Test fun deniedDisabledOrNoProviderNeverReadAnyLocation() = runBlocking {
        listOf(
            Source(granted = false) to DeviceLocationIssue.Permission,
            Source(enabled = false) to DeviceLocationIssue.Disabled,
            Source(order = emptyList()) to DeviceLocationIssue.Unavailable,
        ).forEach { (src, issue) ->
            assertEquals(failure(issue), locateForWeather(src, "Current location"))
            assertTrue(src.reads.isEmpty())
        }
    }

    @Test fun roundedCoordinatesGoToActualForecastAndPersistenceWithoutRawFixOrGeocoding() = runBlocking {
        val src = Source()
        val area = (locateForWeather(src, "Current location") as DeviceLocationResult.Area).place
        val url = WeatherEndpoints.forecast(area)
        val saved = WeatherJson.encodePlace(area)
        assertEquals(listOf("fused"), src.reads)
        assertEquals("Current location", area.label)
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?latitude=26.9&longitude=75.8&"))
        for (raw in listOf("26.887654", "75.802345")) {
            assertFalse(raw in url)
            assertFalse(raw in saved)
        }
        assertEquals(area, WeatherJson.decodePlace(saved))
        assertEquals(-26.9, approximateWeatherPlace(-26.887654, -75.802345, "Location")!!.latitude, 0.0)
        assertEquals(-75.8, approximateWeatherPlace(-26.887654, -75.802345, "Location")!!.longitude, 0.0)
    }

    @Test fun rejectsUnusableCoordinatesAndNeverGuessesAPlace() = runBlocking {
        for (lat in listOf(91.0, -91.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertNull(approximateWeatherPlace(lat, 73.0, "Current"))
        }
        assertNull(approximateWeatherPlace(15.0, -181.0, "Current"))
        assertNull(approximateWeatherPlace(15.0, 181.0, "Current"))
        assertNull(approximateWeatherPlace(15.0, Double.NaN, "Current"))
        assertNull(approximateWeatherPlace(15.0, 70.0, ""))
        val src = Source { if (it == "fused") null else 200.0 to 73.0 }
        assertEquals(failure(DeviceLocationIssue.Unavailable), locateForWeather(src, "Current"))
        assertEquals(listOf("fused", "network"), src.reads)
    }

    @Test fun restrictedNullAndRemovedPrimaryCanUseRealBackup() = runBlocking {
        for (cause in listOf("restricted", "null", "removed")) {
            val src = Source { provider ->
                if (provider == "network") 48.8567 to 2.3522
                else when (cause) {
                    "restricted" -> throw SecurityException()
                    "removed" -> throw IllegalArgumentException()
                    else -> null
                }
            }
            val got = (locateForWeather(src, "Current") as DeviceLocationResult.Area).place
            assertEquals(48.85, got.latitude, 0.0)
            assertEquals(2.35, got.longitude, 0.0)
            assertEquals(listOf("fused", "network"), src.reads)
        }
    }

    @Test fun timeoutOrRevokedAccessNeverYieldAnOldLocation() = runBlocking {
        val busy = Source(order = listOf("network")) { awaitCancellation() }
        assertEquals(failure(DeviceLocationIssue.Timeout), locateForWeather(busy, "Area", 5))
        val denied = Source { throw SecurityException() }
        assertEquals(failure(DeviceLocationIssue.Permission), locateForWeather(denied, "Area"))
    }

    @Test fun closingChooserCancelsActiveFixWithoutPollingFallbackOrDelivering() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        val src = Source {
            started.complete(Unit)
            try { awaitCancellation() } finally { stopped.complete(Unit) }
        }
        var delivered = false
        val job = launch { locateForWeather(src, "Area"); delivered = true }
        started.await()
        job.cancelAndJoin()
        assertTrue(stopped.isCompleted)
        assertEquals(listOf("fused"), src.reads)
        assertFalse(delivered)
    }
    @Test fun cachedFixOnlyWhenRecentAndMonotonic() {
        val now = 500_000_000_000L
        assertTrue(isFreshWeatherLocation(now, now))
        assertTrue(isFreshWeatherLocation(now - 120_000_000_000L, now))
        assertFalse(isFreshWeatherLocation(now - 120_000_000_001L, now))
        assertFalse(isFreshWeatherLocation(0L, now))
        assertFalse(isFreshWeatherLocation(now + 1, now))
    }

    @Test fun revocationDuringFixDiscardsTheLocation() = runBlocking {
        val source = object : WeatherLocationSource {
            private var granted = true
            override fun hasPermission() = granted
            override fun isEnabled() = true
            override fun providers() = listOf("network")
            override suspend fun fix(provider: String): Pair<Double, Double> {
                granted = false
                return 26.887654 to 75.802345
            }
        }
        assertEquals(failure(DeviceLocationIssue.Permission), locateForWeather(source, "Location"))
    }

}
