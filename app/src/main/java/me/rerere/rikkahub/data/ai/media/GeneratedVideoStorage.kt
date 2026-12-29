package me.rerere.rikkahub.data.ai.media

import android.media.MediaMetadataRetriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import me.rerere.common.io.MediaMemoryBudget
import me.rerere.common.io.StagedAttachment
import java.io.File
import java.util.Base64
import java.util.UUID

/** The service returns unprefixed base64, not URLs. Never treat provider data as a path. */
internal suspend fun storeGeneratedVideo(directory: File, data: String): File = withContext(Dispatchers.IO) {
    val budget = MediaMemoryBudget.inlineBytes(Runtime.getRuntime().maxMemory())
    val file = File(directory, "generated_${UUID.randomUUID()}.mp4")
    require(data.isNotBlank() && data.length.toLong() <= (budget + 2) / 3 * 4) { "Video exceeds this phone's safe size or is empty." }
    val head = runCatching { Base64.getDecoder().decode(data.take(16)) }.getOrNull()
    require(head != null && head.size >= 12 && head.copyOfRange(4, 8).decodeToString() == "ftyp") {
        "Provider output is not an MP4. No video was saved."
    }
    var published = false
    try {
        StagedAttachment(file, -1L, budget).use { staged ->
            Base64.getDecoder().wrap(data.byteInputStream(Charsets.US_ASCII)).use { src ->
                val buffer = ByteArray(StagedAttachment.CHUNK)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = src.read(buffer)
                    if (n == -1) break
                    staged.write(buffer, 0, n)
                }
            }
            currentCoroutineContext().ensureActive()
            staged.commit()
            published = true
        }
        val info = MediaMetadataRetriever()
        try {
            info.setDataSource(file.absolutePath)
            check(info.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes" &&
                (info.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) > 0) {
                "Provider did not return a readable video track."
            }
        } finally { info.release() }
        currentCoroutineContext().ensureActive()
        file
    } catch (e: Exception) {
        if (published) file.delete()
        throw e
    }
}
