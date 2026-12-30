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

    @Test fun explicitConsentIsConsumedExactlyOnce() {
        WeatherAndroid.allowInitialLocation(context)
        assertTrue(WeatherAndroid.claimInitialLocation(context, true))
        assertFalse(WeatherAndroid.claimInitialLocation(context, true))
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
