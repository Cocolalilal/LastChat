package com.ramagro.ai

import android.graphics.Bitmap
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test

/** Uses visible controls only; zero network, camera or location permissions required. */
class FarmToolsNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<FarmToolsActivity>()

    // Only the instrumented test APK contains this CI output hook. Filenames are
    // fixed known routes and never contain a user's data. No device storage grant.
    private fun screenshot(route: String) {
        if (Build.VERSION.SDK_INT < 31 || InstrumentationRegistry.getArguments().getString("farmEvidence") != "true") return
        require(route == "onboarding" || route in FarmDestinations.pages)
        ui.waitForIdle()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val bitmap = requireNotNull(automation.takeScreenshot()) { "Missing real emulator frame: $route" }
        val io = automation.executeShellCommandRw("cat > /data/local/tmp/lastchat-farm-previews/$route.png")
        try {
            ParcelFileDescriptor.AutoCloseOutputStream(io[1]).use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            ParcelFileDescriptor.AutoCloseInputStream(io[0]).use { it.readBytes() }
        } finally { bitmap.recycle() }
    }

    @Test fun onboardingAndAllTwentyTwoPagesOpenAndNavigateBack() {
        val skip = hasTestTag("onboarding_skip_button")
        val home = hasTestTag("farm_route_home")
        ui.waitUntil(20_000) {
            ui.onAllNodes(skip or home).fetchSemanticsNodes().isNotEmpty()
        }
        if (ui.onAllNodes(skip).fetchSemanticsNodes().isNotEmpty()) {
            screenshot("onboarding")
            ui.onNode(skip).performClick()
        }
        ui.waitUntil(15_000) { ui.onAllNodes(home).fetchSemanticsNodes().isNotEmpty() }
        screenshot("home")
        ui.onNodeWithTag("farm_home_list").performScrollToNode(hasTestTag("farm_all_tools"))
        ui.onNodeWithTag("farm_all_tools").performClick()
        ui.onNodeWithTag("farm_route_services").assertExists()
        screenshot("services")
        val destinations = listOf("farms", "weather", "radar", "calculator", "graincalc", "token", "bazaar",
            "natural", "community", "agrigpt", "dealers", "schemes", "articles", "notifications",
            "reports", "profile", "search", "map", "scanner")
        for (target in destinations) {
            val entry = hasTestTag("farm_open_$target")
            ui.onNodeWithTag("farm_tools_directory").performScrollToNode(entry)
            ui.onNode(entry).performClick()
            ui.onNodeWithTag("farm_route_$target").assertExists()
            screenshot(target)
            if (target == "scanner") {
                ui.onNodeWithTag("scanner_no_photo").performScrollTo().performClick()
                ui.onNodeWithTag("scanner_confirm_symptoms").performScrollTo().performClick()
                ui.onNodeWithTag("scanner_analyze_button").performScrollTo().assertIsEnabled().performClick()
                ui.waitUntil(15_000) { ui.onAllNodesWithTag("farm_route_report").fetchSemanticsNodes().isNotEmpty() }
                screenshot("report")
            }
            ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
            ui.onNodeWithTag("farm_route_services").assertExists()
        }
    }
}
