package me.rerere.rikkahub.data.ai

import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import me.rerere.common.platform.android.AndroidPlatformMediaEncoder
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.repository.ChatAttachmentRepository
import org.koin.mp.KoinPlatform.getKoin
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    // Use a real sanitized JPEG fixture and the same Room-backed import and encoder as the host.
    @Test fun importedPhotoSurvivesCacheDeletionAndEncodesActualOwnedBytes() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val koin = getKoin()
        koin.get<SettingsStore>().settingsFlow.first { !it.init }
        val repository = koin.get<ChatAttachmentRepository>()
        val stage = File.createTempFile("review-", ".jpg", context.cacheDir)
        var importedUri: Uri? = null
        try {
            val bitmap = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(System.nanoTime().toInt() or 0xff000000.toInt())
                stage.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 87, it)) }
            } finally { bitmap.recycle() }
            val imported = checkNotNull(repository.importChatFile(Uri.fromFile(stage), "crop-photo.jpg", "image/jpeg"))
            importedUri = imported.uri
            val owned = File(checkNotNull(imported.uri.path))
            assertEquals(File(context.filesDir, "upload").canonicalFile, owned.canonicalFile.parentFile)
            assertTrue(owned.isFile)
            FarmVisionOrigin.remember(context, imported.uri)
            // Host deletes its staging input. Recreate the URI and the Android encoder afterwards.
            assertTrue(stage.delete())
            val restoredUri = Uri.parse(imported.uri.toString()).toString()
            assertTrue(FarmVisionOrigin.isReviewed(context, restoredUri))
            val encoded = AndroidPlatformMediaEncoder().encodeImage(restoredUri, true).getOrThrow()
            assertTrue(encoded.startsWith("data:image/jpeg;base64,"))
            assertArrayEquals(java.nio.file.Files.readAllBytes(owned.toPath()), Base64.decode(encoded.substring("data:image/jpeg;base64,".length), Base64.DEFAULT))
            val exif = ExifInterface(owned.path)
            assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
            assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE))
        } finally {
            stage.delete()
            importedUri?.let { uri ->
                repository.getUsageSnapshot().firstOrNull { it.uri == uri.toString() }?.let {
                    repository.deleteAttachment(it.id)
                }
            }
        }
    }
}
