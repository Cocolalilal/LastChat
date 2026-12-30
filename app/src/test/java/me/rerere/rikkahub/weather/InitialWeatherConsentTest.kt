package me.rerere.rikkahub.weather

import org.junit.Assert.*
import org.junit.Test

class InitialWeatherConsentTest {
    private val now = 3_000_000L
    @Test fun acceptedAndGranted() = assertTrue(isInitialWeatherLocationAllowed(now - 100L, now, true, false))
    @Test fun noConsent() = assertFalse(isInitialWeatherLocationAllowed(-1L, now, true, false))
    @Test fun deniedOrRevoked() = assertFalse(isInitialWeatherLocationAllowed(now, now, false, false))
    @Test fun preserveManualArea() = assertFalse(isInitialWeatherLocationAllowed(now, now, true, true))
    @Test fun expired() = assertFalse(isInitialWeatherLocationAllowed(now - 1_800_001L, now, true, false))
    @Test fun futureClock() = assertFalse(isInitialWeatherLocationAllowed(now + 1L, now, true, false))
}
