package me.rerere.rikkahub.data.ai.media

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Base64InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.rerere.ai.ui.ImageGenerationItem
import me.rerere.common.io.MediaMemoryBudget
import me.rerere.common.io.StagedAttachment
import java.io.ByteArrayInputStream
import java.io.File

/** Writes only decoded image data, stages before publishing, and never downloads model-returned URLs. */
internal suspend fun storeGeneratedImage(
    directory: File, index: Int, item: ImageGenerationItem,
): File = withContext(Dispatchers.IO) {
    val budget = MediaMemoryBudget.inlineBytes(Runtime.getRuntime().maxMemory())
    val image = inspectGeneratedImagePayload(item.data, budget)
    val destination = File(directory, generatedImageFilename(index, image.extension))
    var published = false
    try {
        StagedAttachment(destination, -1, budget).use { staged ->
            Base64InputStream(ByteArrayInputStream(image.base64.toByteArray(Charsets.US_ASCII)), Base64.DEFAULT).use { source ->
                val buffer = ByteArray(StagedAttachment.CHUNK)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = source.read(buffer)
                    if (count < 0) break
                    if (count > 0) staged.write(buffer, 0, count)
                }
            }
            currentCoroutineContext().ensureActive()
            staged.commit()
            published = true
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(destination.path, bounds)
        check(bounds.outWidth > 0 && bounds.outHeight > 0 && bounds.outMimeType?.startsWith("image/") == true) {
            "Provider returned malformed image bytes."
        }
        destination
    } catch (failure: Exception) {
        if (published) destination.delete()
        throw failure
    }
}
