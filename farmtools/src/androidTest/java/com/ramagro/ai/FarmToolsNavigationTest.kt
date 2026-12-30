package com.ramagro.ai

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.ContextCompat
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.core.app.ActivityScenario
import org.junit.FixMethodOrder
import org.junit.runners.MethodSorters
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Uses visible controls only; zero network, camera or location permissions required. */
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class FarmToolsNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<FarmToolsActivity>()

    private val evidenceEnabled: Boolean
        get() = Build.VERSION.SDK_INT >= 31 &&
            InstrumentationRegistry.getArguments().getString("farmEvidence") == "true"
    private val routeFrames = mutableSetOf<String>()

    // Compose semantics and its virtual animation clock can be idle before the
    // Android renderer publishes the corresponding frame to the display. In
    // evidence mode, wait on a real hardware-renderer frame commit as well.
    private fun awaitRenderedFrame() {
        ui.waitForIdle()
        val committed = CountDownLatch(1)
        ui.runOnUiThread {
            val decor = ui.activity.window.decorView
            check(decor.isHardwareAccelerated) { "Farm screenshot evidence requires the hardware renderer" }
            decor.viewTreeObserver.registerFrameCommitCallback { committed.countDown() }
            decor.postInvalidateOnAnimation()
        }
        check(committed.await(5, TimeUnit.SECONDS)) { "Farm renderer did not commit a fresh frame" }
        // The commit is queued to the swap chain; allow real display refreshes
        // before sampling through UiAutomation (rather than the virtual clock).
        SystemClock.sleep(150)
    }

    private fun bodyHash(bitmap: Bitmap): String {
        // Exclude status/navigation bars: a clock tick must not make a stale
        // route appear to be a different screen.
        val top = bitmap.height / 16
        val height = bitmap.height - top - bitmap.height / 20
        val pixels = IntArray(bitmap.width * height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, top, bitmap.width, height)
        val bytes = ByteBuffer.allocate(pixels.size * Int.SIZE_BYTES)
        bytes.asIntBuffer().put(pixels)
        return MessageDigest.getInstance("SHA-256").digest(bytes.array())
            .joinToString("") { "%02x".format(it) }
    }

    private fun stableRaster(label: String, excluded: Set<String> = emptySet()): Pair<Bitmap, String> {
        awaitRenderedFrame()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = SystemClock.elapsedRealtime() + 10_000
        var previous: String? = null
        do {
            val raw = requireNotNull(instrumentation.uiAutomation.takeScreenshot()) {
                "Missing real emulator frame: $label"
            }
            val bitmap = if (raw.config == Bitmap.Config.HARDWARE) {
                try { requireNotNull(raw.copy(Bitmap.Config.ARGB_8888, false)) }
                finally { raw.recycle() }
            } else raw
            var keep = false
            try {
                val hash = bodyHash(bitmap)
                // Two consecutive identical content rasters after the real
                // commit, neither from the source UI nor a previously saved route.
                if (hash !in excluded && hash == previous) {
                    keep = true
                    return bitmap to hash
                }
                previous = if (hash in excluded) null else hash
            } finally {
                if (!keep) bitmap.recycle()
            }
            SystemClock.sleep(150)
        } while (SystemClock.elapsedRealtime() < deadline)
        error("No fresh, stable emulator raster for $label")
    }

    private fun beforeNavigation(label: String): String? {
        if (!evidenceEnabled) return null
        val (bitmap, hash) = stableRaster("before $label")
        bitmap.recycle()
        return hash
    }

    // Only the instrumented test APK contains this CI output hook. Filenames are
    // fixed known routes and never contain a user's data. No device storage grant.
    private fun screenshot(route: String, prior: String? = null): String? {
        require(route == "onboarding" || route in FarmDestinations.pages)
        ui.onNodeWithTag(if (route == "onboarding") "onboarding_skip_button" else "farm_route_$route")
            .assertIsDisplayed()
        if (!evidenceEnabled) return null
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val (bitmap, hash) = stableRaster(route, routeFrames + listOfNotNull(prior))
        try {
            val folder = File(instrumentation.targetContext.cacheDir, "lastchat-farm-previews")
            check(folder.isDirectory || folder.mkdirs()) { "Cannot create test evidence directory" }
            val pending = File(folder, "$route.png.pending")
            FileOutputStream(pending).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Cannot encode frame: $route" }
                output.flush()
                output.fd.sync()
            }
            check(pending.length() > 32L && pending.renameTo(File(folder, "$route.png"))) {
                "Cannot persist frame: $route"
            }
            check(routeFrames.add(hash)) { "Duplicate route raster: $route" }
            return hash
        } finally { bitmap.recycle() }
    }

    @Test fun onboardingAndAllTwentyPagesOpenAndNavigateBack() {
        val skip = hasTestTag("onboarding_skip_button")
        val home = hasTestTag("farm_route_home")
        ui.waitUntil(20_000) {
            ui.onAllNodes(skip or home).fetchSemanticsNodes().isNotEmpty()
        }
        var openingRaster: String? = null
        if (ui.onAllNodes(skip).fetchSemanticsNodes().isNotEmpty()) {
            openingRaster = screenshot("onboarding")
            val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
            val permissionNames = listOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION)
            val before = permissionNames.map { ContextCompat.checkSelfPermission(targetContext, it) }
            // Advance from the actual first-launch entry point without granting any optional permission.
            repeat(3) { ui.onNodeWithTag("onboarding_next_button").performClick() }
            ui.onNodeWithTag("farm_onboarding_permission_review").assertExists()
            repeat(3) { ui.onNodeWithTag("onboarding_next_button").performClick() }
            org.junit.Assert.assertEquals(before, permissionNames.map { ContextCompat.checkSelfPermission(targetContext, it) })
        }
        ui.waitUntil(15_000) { ui.onAllNodes(home).fetchSemanticsNodes().isNotEmpty() }
        screenshot("home", openingRaster)
        ui.onNodeWithTag("farm_home_list").performScrollToNode(hasTestTag("farm_all_tools"))
        val homeBeforeServices = beforeNavigation("services")
        ui.onNodeWithTag("farm_all_tools").performClick()
        ui.onNodeWithTag("farm_route_services").assertExists()
        screenshot("services", homeBeforeServices)
        val destinations = listOf("farms", "weather", "radar", "calculator", "graincalc", "token",
            "natural", "community", "agrigpt", "schemes", "articles", "notifications",
            "reports", "profile", "search", "map", "scanner")
        for (target in destinations) {
            val entry = hasTestTag("farm_open_$target")
            ui.onNodeWithTag("farm_tools_directory").performScrollToNode(entry)
            val directoryBeforeRoute = beforeNavigation(target)
            ui.onNode(entry).performClick()
            ui.onNodeWithTag("farm_route_$target").assertExists()
            screenshot(target, directoryBeforeRoute)
            if (target == "agrigpt") {
                // The compatibility route now opens a static reference library, never the old chat.
                ui.onNodeWithTag("farm_reference_list").assertIsDisplayed()
                ui.onNodeWithTag("farm_reference_list").performScrollToNode(hasTestTag("farm_reference_card_crop_0"))
                ui.onNodeWithTag("farm_reference_card_crop_0").assertExists()
                ui.onNodeWithTag("gpt_input_field").assertDoesNotExist()
                ui.onNodeWithTag("gpt_send_button").assertDoesNotExist()
            }
            if (target == "weather") {
                // Exercise real public-town selection and its separate consent. Never send a live request in CI.
                ui.onNodeWithTag("weather_page_list").performScrollToNode(hasTestTag("weather_use_gps"))
                ui.onNodeWithTag("weather_use_gps").assertIsEnabled()
                ui.onNodeWithTag("weather_page_list").performScrollToNode(hasTestTag("weather_region_picker"))
                ui.onNodeWithTag("weather_region_picker").performClick()
                ui.onNodeWithTag("weather_town_query").performTextInput("Sikar")
                ui.waitUntil(10_000) { ui.onAllNodesWithTag("farm_public_town_1256320").fetchSemanticsNodes().isNotEmpty() }
                ui.onNodeWithTag("farm_public_town_1256320").performScrollTo().performClick()
                ui.waitUntil(10_000) { ui.onAllNodesWithTag("farm_forecast_dismiss").fetchSemanticsNodes().isNotEmpty() }
                ui.onNodeWithTag("farm_forecast_confirm").assertIsEnabled()
                ui.onNodeWithTag("farm_forecast_dismiss").performClick()
                ui.onNodeWithTag("farm_forecast_confirm").assertDoesNotExist()
            }
            if (target == "scanner") {
                ui.onNodeWithTag("scanner_no_photo").performScrollTo().performClick()
                ui.onNodeWithTag("scanner_confirm_symptoms").performScrollTo().performClick()
                val analyze = ui.onNodeWithTag("scanner_analyze_button").performScrollTo().assertIsEnabled()
                val scannerBeforeReport = beforeNavigation("report")
                analyze.performClick()
                ui.waitUntil(15_000) { ui.onAllNodesWithTag("farm_route_report").fetchSemanticsNodes().isNotEmpty() }
                screenshot("report", scannerBeforeReport)
            }
            ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
            ui.onNodeWithTag("farm_route_services").assertExists()
        }
    }

    private fun assertTypedEntry(entry: FarmEntry, scannerHeaderBack: Boolean = false, verifyContent: () -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val permissions = listOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        val before = permissions.map { ContextCompat.checkSelfPermission(context, it) }
        val intent = Intent(context, FarmToolsActivity::class.java).putExtra(FarmEntry.EXTRA, entry.name)
        ActivityScenario.launch<FarmToolsActivity>(intent).use { scenario ->
            val route = hasTestTag("farm_route_${entry.route}")
            val skip = hasTestTag("onboarding_skip_button")
            ui.waitUntil(20_000) { ui.onAllNodes(route or skip).fetchSemanticsNodes().isNotEmpty() }
            if (ui.onAllNodes(skip).fetchSemanticsNodes().isNotEmpty()) ui.onNode(skip).performClick()
            ui.waitUntil(15_000) { ui.onAllNodes(route).fetchSemanticsNodes().isNotEmpty() }
            ui.onNode(route).assertIsDisplayed()
            verifyContent()
            if (scannerHeaderBack) ui.onNodeWithTag("scanner_back_button").assertIsDisplayed().performClick()
            else scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            // The directly launched Farm Activity exits to its caller, instead of substituting
            // its internal Home for the actual LastChat Home. The prior test Activity then resumes.
            ui.waitUntil(15_000) { scenario.state == androidx.lifecycle.Lifecycle.State.DESTROYED }
            org.junit.Assert.assertEquals(androidx.lifecycle.Lifecycle.State.DESTROYED, scenario.state)
            ui.onAllNodes(route).assertCountEquals(0)
        }
        org.junit.Assert.assertEquals(before, permissions.map { ContextCompat.checkSelfPermission(context, it) })
    }

    @Test fun typedCalendarDirectEntryShowsCalendar() = assertTypedEntry(FarmEntry.CropCalendar) {
        ui.onNode(hasText("Crop Calendar", substring = false) or hasText("फसल कैलेंडर", substring = false)).assertIsDisplayed()
        ui.onNode(hasText("Manage farms and sowing dates", substring = false) or hasText("खेत और बुवाई की तिथियाँ सँभालें", substring = false)).assertIsEnabled()
    }

    @Test fun typedDiaryDirectEntryShowsDiaryForm() = assertTypedEntry(FarmEntry.FarmDiary) {
        ui.onNodeWithTag("farm_diary_list").performScrollToNode(hasTestTag("diary_field_target"))
        ui.onNodeWithTag("diary_field_target").assertIsDisplayed()
        ui.onNodeWithTag("farm_diary_list").performScrollToNode(hasTestTag("diary_note_input"))
        ui.onNodeWithTag("diary_note_input").assertIsDisplayed()
        ui.onNodeWithTag("farm_diary_list").performScrollToNode(hasTestTag("save_diary_button"))
        ui.onNodeWithTag("save_diary_button").assertIsEnabled()
    }

    @Test fun typedScannerDirectEntryHeaderBackReturnsToHost() =
        assertTypedEntry(FarmEntry.CropObservation, scannerHeaderBack = true) {
            ui.onNodeWithTag("scanner_back_button").assertIsDisplayed()
        }
}
