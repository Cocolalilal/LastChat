package com.ramagro.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import kotlin.math.roundToInt

/** A new bounded JPEG contains only decoded pixels; no original EXIF, GPS or file is forwarded. */
internal fun prepareFarmVisionPhoto(context: Context, raw: String): File {
    val local = resolveLocalFarmPhoto(context, raw) ?: error("Local selected photo unavailable")
    val source = when (local) {
        is Uri -> ImageDecoder.createSource(context.contentResolver, local)
        is File -> ImageDecoder.createSource(local)
        else -> error("Unsupported local image")
    }
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val w = info.size.width; val h = info.size.height
        require(w in 1..32768 && h in 1..32768) { "Image dimensions unsupported" }
        val scale = minOf(1.0, 1600.0 / maxOf(w, h))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSize((w * scale).roundToInt().coerceAtLeast(1), (h * scale).roundToInt().coerceAtLeast(1))
    }
    val dir = File(context.cacheDir, FarmVisionContract.STAGING_DIR).apply { mkdirs() }.canonicalFile
    val output = File.createTempFile("review-", ".jpg", dir)
    try {
        output.outputStream().use { stream -> require(bitmap.compress(Bitmap.CompressFormat.JPEG, 87, stream)) }
        require(output.length() in 1..FarmVisionContract.MAX_PHOTO_BYTES)
        return output
    } catch (failure: Throwable) {
        output.delete(); throw failure
    } finally { bitmap.recycle() }
}
