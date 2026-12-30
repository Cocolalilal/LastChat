package me.rerere.rikkahub.data.ai

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FarmVisionOriginTest {
    @Test fun rememberedOwnedAttachmentIsRecognizedWithoutPromptText() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val upload = File(context.filesDir, "upload").apply { mkdirs() }
        // Simulate deduplication to an existing owned image with an unrelated file name.
        val photo = File.createTempFile("origin-fixture-", ".jpg", upload)
        val ordinary = File.createTempFile("ordinary-fixture-", ".jpg", upload)
        val external = File.createTempFile("origin-fixture-", ".jpg", context.cacheDir)
        try {
            java.nio.file.Files.write(photo.toPath(), "fixture".toByteArray(java.nio.charset.StandardCharsets.UTF_8))
            val uri = Uri.fromFile(photo)
            assertFalse(FarmVisionOrigin.isReviewed(context, uri.toString()))
            FarmVisionOrigin.remember(context, uri)
            assertTrue(FarmVisionOrigin.isReviewed(context, uri.toString()))
            assertFalse(FarmVisionOrigin.isReviewed(context, Uri.fromFile(ordinary).toString()))
            assertFalse(FarmVisionOrigin.isReviewed(context, Uri.fromFile(external).toString()))
            assertFalse(FarmVisionOrigin.isReviewed(context, "https://example.invalid/photo.jpg"))
            assertTrue(runCatching { FarmVisionOrigin.remember(context, Uri.fromFile(external)) }.isFailure)
        } finally {
            photo.delete()
            ordinary.delete()
            external.delete()
        }
    }
}
