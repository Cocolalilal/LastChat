package com.ramagro.ai

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.ramagro.ai.ui.screens.ScannerScreen
import com.ramagro.ai.ui.theme.RamAgroTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Real scanner controls and EXIF-free staging; synthetic local photo, no key/provider/network. */
class FarmVisionConsentUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun directScanShowsDisclosureAndDispatchesOnlyAfterExplicitAiAction() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "farm-scan-staging").apply { mkdirs() }
        val image = File.createTempFile("consent-fixture-", ".jpg", directory)
        val calls = java.util.concurrent.CopyOnWriteArrayList<Pair<File, String>>()
        try {
            val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
            image.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            bitmap.recycle()
            ui.setContent {
                RamAgroTheme {
                    ScannerScreen(lang = "en", initialImagePath = Uri.fromFile(image).toString(),
                        nimKeySet = false, onClose = {}, onAnalyze = { _, _, _, _ -> fail("Offline guide dispatched") },
                        onShowToast = {}, onVisionDraft = { staged, request ->
                            calls += staged to request
                            true
                        })
                }
            }
            val action = ui.onNodeWithTag("scanner_direct_ai_send")
            ui.onNodeWithTag("scanner_ai_disclosure").performScrollTo().assertIsDisplayed()
                .assertTextEquals("AI scan sends the selected photo to NVIDIA (GPS/EXIF removed). Only a public plant name is checked with GBIF. Not a confirmed diagnosis.")
            ui.onNodeWithTag("farm_vision_consent").assertDoesNotExist()
            ui.onNodeWithText("AI photo review", substring = false).assertDoesNotExist()
            ui.runOnIdle { assertTrue(calls.isEmpty()) }
            ui.onNodeWithText("OCR", substring = false).performScrollTo().performClick()
            ui.runOnIdle { assertTrue(calls.isEmpty()) }
            action.performScrollTo().assertIsEnabled().performClick()
            ui.waitUntil(10_000) { calls.isNotEmpty() }
            ui.runOnIdle {
                assertEquals(1, calls.size)
                assertEquals("Read the text in this photo (OCR)", calls.single().second)
                assertTrue(calls.single().first.isFile)
                assertNotEquals(image.canonicalFile, calls.single().first.canonicalFile)
            }
            action.assertIsNotEnabled()
            ui.onNodeWithTag("farm_vision_consent").assertDoesNotExist()
        } finally {
            calls.forEach { it.first.delete() }
            image.delete()
        }
    }
}
