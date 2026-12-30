package me.rerere.rikkahub.ui.components.chat

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.ramagro.ai.FarmEntry
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.NewChatContentStyle
import me.rerere.rikkahub.data.datastore.NewChatHeaderStyle
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.ui.context.LocalChatAnimationsEnabled
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real host Home composable; isolated fake callbacks, no stored place, no weather network or GPS. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "en-rUS-w320dp-h640dp-xhdpi")
class FarmerHomeActionAuditTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val opened = mutableListOf<FarmEntry>()
    private var weatherOpened = 0
    private var draft: String? = null

    @Before fun mount() {
        // Robolectric application storage only; no real device/user state.
        ui.activity.getSharedPreferences("lastchat_weather_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
        ui.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalChatAnimationsEnabled provides false) {
                    NewChatContent(
                        assistant = Assistant(name = "Fixture"),
                        headerStyle = NewChatHeaderStyle.GREETING,
                        contentStyle = NewChatContentStyle.ACTIONS,
                        onTemplateClick = { draft = it },
                        onWeather = { weatherOpened++ },
                        onFarmEntry = { opened += it },
                    )
                }
            }
        }
    }

    @Test fun everyFarmCardOnSmallPhoneOpensItsExplicitRouteAndAdviceUsesOnlyMainDraft() {
        val routes = linkedMapOf(
            R.string.fh_crop to FarmEntry.CropObservation,
            R.string.fh_map to FarmEntry.FieldMap,
            R.string.fh_calendar to FarmEntry.CropCalendar,
            R.string.fh_irrigation to FarmEntry.RainIrrigation,
            R.string.fh_fertilizer to FarmEntry.Fertilizer,
            R.string.fh_seed to FarmEntry.SeedWater,
            R.string.fh_pest to FarmEntry.PestObservation,
            R.string.fh_diary to FarmEntry.FarmDiary,
            R.string.fh_schemes to FarmEntry.GovtSchemes,
            R.string.fh_records to FarmEntry.SavedRecords,
        )
        routes.forEach { (label, expected) ->
            ui.onNodeWithText(ui.activity.getString(label)).performScrollTo().assertHasClickAction().performClick()
            ui.runOnIdle { assertEquals(expected, opened.last()) }
        }
        ui.onNodeWithText(ui.activity.getString(R.string.fh_advice)).performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(routes.values.toList(), opened)
            assertEquals(ui.activity.getString(R.string.fh_crop_advice_prompt) + " ", draft)
            assertFalse(opened.contains(FarmEntry.CropAdvice))
            assertEquals(0, weatherOpened)
        }
    }

    @Test fun unsetWeatherOffersSeparateLocationConsentAndManualEntry() {
        ui.onNodeWithTag("home_weather_hero").assertExists()
        ui.onNodeWithTag("home_weather_use_location").performScrollTo().assertHasClickAction()
        ui.onNodeWithTag("home_weather_manual_location").performScrollTo().assertHasClickAction().performClick()
        ui.runOnIdle {
            assertEquals(1, weatherOpened)
            assertTrue(opened.isEmpty())
            assertNull(draft)
        }
    }
}
