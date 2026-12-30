package me.rerere.rikkahub.weather

import android.app.Application
import android.content.Context
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class InitialWeatherConsentStoreTest {
    private lateinit var context: Context

    @Before fun reset() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("lastchat_weather_v1", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun grantedPermissionAloneDoesNotArmWeather() {
        assertFalse(WeatherAndroid.claimInitialLocation(context, true))
    }

    @Test fun oneAreaConsentAllowsAtMostThreeDurableSpacedAttempts() {
        val now = 1_000_000L
        WeatherAndroid.allowInitialLocation(context, now)
        assertTrue(WeatherAndroid.claimInitialLocation(context, true, now))
        assertFalse(WeatherAndroid.claimInitialLocation(context, true, now + 59_999L))
        assertTrue(WeatherAndroid.claimInitialLocation(context, true, now + 60_000L))
        assertTrue(WeatherAndroid.claimInitialLocation(context, true, now + 120_000L))
        assertFalse(WeatherAndroid.claimInitialLocation(context, true, now + 180_000L))
    }

    @Test fun legacyConsentRemainsOneShotAndExpiryDoesNotReplay() {
        val now = 1_000_000L
        context.getSharedPreferences("lastchat_weather_v1", Context.MODE_PRIVATE)
            .edit().putLong("initial_weather_consent_at", now).commit()
        assertTrue(WeatherAndroid.claimInitialLocation(context, true, now))
        assertFalse(WeatherAndroid.claimInitialLocation(context, true, now + 60_000L))
        WeatherAndroid.allowInitialLocation(context, now)
        assertFalse(WeatherAndroid.claimInitialLocation(context, true, now + 1_800_001L))
    }

    @Test fun successClearsPendingRetryAndPersistsArea() {
        val now = 1_000_000L
        WeatherAndroid.allowInitialLocation(context, now)
        assertTrue(WeatherAndroid.claimInitialLocation(context, true, now))
        val area = approximateWeatherPlace(27.123, 76.678, "Current area")!!
        assertTrue(WeatherAndroid.chooseInitialLocation(context, area))
        assertEquals(area, WeatherAndroid.repository(context).selectedPlace())
        assertFalse(WeatherAndroid.claimInitialLocation(context, true, now + 60_000L))
    }

    @Test fun denialConsumesConsentAndLaterGrantCannotReplay() {
        WeatherAndroid.allowInitialLocation(context)
        assertFalse(WeatherAndroid.claimInitialLocation(context, false))
        assertFalse(WeatherAndroid.claimInitialLocation(context, true))
    }

    @Test fun manualPlaceClearsPendingConsentAndCannotBeOverwritten() {
        WeatherAndroid.allowInitialLocation(context)
        val manual = WeatherPlace(1L, "Jaipur", "Rajasthan", "India", 26.9, 75.8)
        val automatic = approximateWeatherPlace(27.123, 76.678, "Current area")!!
        val repo = WeatherAndroid.repository(context)
        repo.choose(manual)
        assertFalse(WeatherAndroid.claimInitialLocation(context, true))
        assertFalse(WeatherAndroid.chooseInitialLocation(context, automatic))
        assertEquals(manual, repo.selectedPlace())
    }

    @Test fun forgettingClearsPendingConsent() {
        WeatherAndroid.allowInitialLocation(context)
        WeatherAndroid.repository(context).forget()
        assertFalse(WeatherAndroid.claimInitialLocation(context, true))
    }
}
