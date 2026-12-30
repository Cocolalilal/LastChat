package com.ramagro.ai

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.ramagro.ai.ui.screens.FarmVisionReview
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Actual Compose controls with one local synthetic photo. No provider, host or network. */
class FarmVisionConsentUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun shortRequestRequiresConsentAndOcrSwitchResetsConsent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "farm-scan-staging").apply { mkdirs() }
        val image = File.createTempFile("consent-fixture-", ".jpg", directory)
        try {
            val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
            image.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            bitmap.recycle()
            val calls = mutableListOf<String>()
            val busy = mutableStateOf(false)
            ui.setContent {
                MaterialTheme {
                    FarmVisionReview("en", Uri.fromFile(image).toString(), "", "", "plant",
                        busy.value, false, onDismiss = {}, onOpen = { request ->
                            calls += request
                            busy.value = true
                        })
                }
            }
            val action = ui.onNodeWithTag("farm_vision_open_draft")
            val consent = ui.onNodeWithTag("farm_vision_consent")
            val prompt = ui.onNodeWithTag("farm_vision_exact_prompt")
            action.assertIsNotEnabled()
            prompt.performScrollTo().assertTextEquals("Analyze this photo")
            consent.performScrollTo().assertIsOff().performClick()
            action.assertIsEnabled()
            ui.runOnIdle { assertTrue(calls.isEmpty()) }
            ui.onNodeWithText("OCR", substring = false).performScrollTo().performClick()
            action.assertIsNotEnabled()
            prompt.performScrollTo().assertTextEquals("Read the text in this photo (OCR)")
            consent.performScrollTo().assertIsOff().performClick()
            action.assertIsEnabled().performClick()
            ui.runOnIdle { assertEquals(listOf("Read the text in this photo (OCR)"), calls) }
            action.assertIsNotEnabled()
        } finally { image.delete() }
    }
}
