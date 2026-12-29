package me.rerere.rikkahub.ui.pages.weather

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import me.rerere.rikkahub.ui.motion.LocalMotionPolicy
import me.rerere.rikkahub.ui.motion.MotionPolicy
import me.rerere.rikkahub.ui.theme.LocalDarkMode
import me.rerere.rikkahub.weather.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.*
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/** Robolectric cannot settle the initial AlertDialog Window in this test environment.
 * Keep the actual picker content, permission and location callbacks; only host the
 * window slots in a single Activity root. The release emulator exercises the real dialog. */
private object InlineWeatherPickerHost : WeatherPickerHost {
    @Composable override fun Render(onDismiss: () -> Unit, title: @Composable () -> Unit,
        text: @Composable () -> Unit, confirm: @Composable () -> Unit,
        dismiss: @Composable () -> Unit, icon: (@Composable () -> Unit)?) {
        Surface(Modifier.fillMaxSize()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                icon?.invoke()
                title()
                text()
                Row { dismiss(); confirm() }
            }
        }
    }
}

/** Synthetic report only in test sources; no real town search, GPS, hardware or external requests. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[35], application=Application::class, qualifiers="en-rUS-w360dp-h800dp-xhdpi")
class WeatherDashboardInteractionTest {
    @get:Rule val compose=createAndroidComposeRule<ComponentActivity>()
    private val start=LocalDateTime.parse("2026-04-12T08:00")
    private fun fixture(): ForecastUi {
        val place=WeatherPlace(1,"Fixture town","Test district","Test",10.0,10.0)
        val now=WeatherNow(start,18.0,null,62,12.0,0.0,900,true,WeatherKind.PartlyCloudy)
        val days=(0..3).map { i ->
            val date=start.toLocalDate().plusDays(i.toLong())
            WeatherDay(date,WeatherKind.Rain,10.0+i,20.0+i,date.atTime(6,0),date.atTime(18,0),60,5.0,3.0+i)
        }
        val hours=(0..23).map { i ->
            WeatherHour(start.plusHours(i.toLong()),18.0+i,WeatherKind.Clear,true,62,12.0,0.0,30,3.0)
        }
        val report=WeatherReport(ZoneId.of("Asia/Kolkata"),now,days,hours)
        return ForecastUi(place,WeatherSnapshot(place,report,0,WeatherOrigin.RecentCache))
    }
    private fun mount(state:ForecastUi=fixture()) {
        compose.setContent {
            var page by remember { mutableStateOf<WeatherDetail?>(null) }
            var index by remember { mutableIntStateOf(0) }
            var hrs by remember { mutableIntStateOf(12) }
            MaterialTheme { CompositionLocalProvider(LocalDarkMode provides true,LocalMotionPolicy provides MotionPolicy(true)) {
                val open:(WeatherDetail,Int)->Unit={d,i->index=i;page=d}
                val current=page
                if(current==null) ForecastDashboard(state,hrs,{hrs=it},Locale.US,true,{}, {},open)
                else WeatherDetails(current,index,state,hrs,{hrs=it},Locale.US,true,{},open)
            } }
        }
    }
    @Test fun pickerDoesNotReadUntilUseOnceAndReturnsOnlyTheRoundedForecastArea(){
        val reads = AtomicInteger()
        val chosen = AtomicReference<WeatherPlace?>(null)
        val fake = object : WeatherLocationSource {
            override fun hasPermission() = true
            override fun isEnabled() = true
            override fun providers() = listOf("network")
            override suspend fun fix(provider: String) = (26.887654 to 75.802345).also { reads.incrementAndGet() }
        }
        compose.setContent { MaterialTheme {
            WeatherPlacePicker(PlaceSearchUi(), "en", { _, _ -> }, {}, {}, { chosen.set(it) }, fake, InlineWeatherPickerHost)
        } }
        compose.onNodeWithText("Town or village").assertExists()
        compose.onNodeWithText("Use my location").performClick()
        compose.onNodeWithText("Open-Meteo", substring = true).assertExists()
        compose.runOnIdle { org.junit.Assert.assertEquals(0, reads.get()) }
        compose.onNodeWithText("Enter a town instead").performClick()
        compose.onNodeWithText("Town or village").assertExists()
        compose.onNodeWithText("Use my location").performClick()
        compose.onNodeWithText("Use once").performClick()
        compose.waitUntil(5_000) { chosen.get() != null }
        compose.runOnIdle {
            val place = requireNotNull(chosen.get())
            org.junit.Assert.assertEquals(1, reads.get())
            org.junit.Assert.assertEquals("Current location", place.label)
            org.junit.Assert.assertEquals(26.9, place.latitude, 0.0)
            org.junit.Assert.assertEquals(75.8, place.longitude, 0.0)
        }
    }

    @Test fun disabledDeviceLocationKeepsManualWeatherSearchAvailable(){
        var query = ""
        val source = object : WeatherLocationSource {
            override fun hasPermission() = true
            override fun isEnabled() = false
            override fun providers(): List<String> = error("No location provider should be consulted")
            override suspend fun fix(provider: String): Pair<Double, Double>? = error("No location fix should be read")
        }
        compose.setContent { MaterialTheme {
            WeatherPlacePicker(PlaceSearchUi(), "en", { text, _ -> query = text }, {}, {}, { error("No place was chosen") }, source, InlineWeatherPickerHost)
        } }
        compose.onNodeWithText("Use my location").performClick()
        compose.onNodeWithText("Use once").performClick()
        compose.onNodeWithText("Device location is off", substring=true).assertExists()
        compose.onNodeWithText("Enter a town instead").performClick()
        compose.onNodeWithText("Town or village").performTextInput("Jaipur")
        compose.onNodeWithText("Search places").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals("Jaipur", query) }
    }

    @Test fun hourlySelectorShows24ActualRowsAndNoStale12HourLabel(){
        mount()
        compose.onNodeWithText("Next 12 hours").performScrollTo().performClick()
        compose.onNodeWithText("Next 24 hours").performClick()
        compose.onNodeWithText("Next 24 hours").assertExists()
        compose.onNodeWithText("Hourly Forecast").performScrollTo().performClick()
        compose.onNodeWithText("41°C").performScrollTo().assertIsDisplayed()
    }
    @Test fun cropCalendarOpensAndSeasonChoiceChangesReference(){
        mount()
        compose.onNodeWithText("Crop Calendar").performScrollTo().performClick()
        compose.onNodeWithText("Rabi").performClick()
        compose.onNodeWithText("Indo-Gangetic plains",substring=true).assertIsDisplayed()
    }
    @Test fun soilTileOpensDisconnectedExplanationEvenBeforeLocationSelection(){
        mount(ForecastUi())
        compose.onNodeWithText("Soil Moisture Sensor").performScrollTo().performClick()
        compose.onNodeWithText("No soil sensor is paired",substring=true).assertIsDisplayed()
    }
    @Test fun plannerRoutesTheTappedDayWithTheActualProviderAmounts(){
        mount()
        compose.onNodeWithText("Weather Planner").performScrollTo().performClick()
        compose.onNodeWithText("Apr 14, 2026").performScrollTo().performClick()
        compose.onNodeWithText("5 mm").assertIsDisplayed()
    }
}
