package com.ramagro.ai

import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class FarmVisionPhotoInstrumentedTest {
    @Test fun selectedJpegIsReencodedWithoutGpsAndOriginalIsUntouched() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(ctx.cacheDir, "farm-scan-staging").apply { mkdirs() }
        val original = File.createTempFile("original-", ".jpg", dir)
        var output: File? = null
        try {
            val bitmap = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
            original.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }; bitmap.recycle()
            ExifInterface(original.path).apply {
                setAttribute(ExifInterface.TAG_GPS_LATITUDE, "27/1,30/1,0/1"); setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
                setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "75/1,0/1,0/1"); setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "E"); saveAttributes()
            }
            val old = original.readBytes()
            output = prepareFarmVisionPhoto(ctx, Uri.fromFile(original).toString())
            assertTrue(output.length() in 1..FarmVisionContract.MAX_PHOTO_BYTES)
            assertTrue(output.parentFile?.name == FarmVisionContract.STAGING_DIR)
            val exif = ExifInterface(output.path)
            assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE)); assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE))
            assertArrayEquals(old, original.readBytes())
        } finally { output?.delete(); original.delete() }
    }
    @Test fun remoteOrArbitraryFilesAreRejectedWithoutFetching() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(runCatching { prepareFarmVisionPhoto(ctx, "https://example.invalid/secret.jpg") }.isFailure)
        assertTrue(runCatching { prepareFarmVisionPhoto(ctx, "file:///data/local/tmp/untrusted.jpg") }.isFailure)
    }
}
