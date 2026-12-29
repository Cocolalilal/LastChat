package me.rerere.common.platform.android

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Base64OutputStream
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import me.rerere.common.io.MediaMemoryBudget
import me.rerere.common.platform.PlatformMediaEncoder

class AndroidPlatformMediaEncoder : PlatformMediaEncoder {
    private val inlineLimit get() = MediaMemoryBudget.inlineBytes(Runtime.getRuntime().maxMemory())

    override fun maxInlineRequestChars(): Long = 2L * inlineLimit

    override fun encodeImage(url: String, withPrefix: Boolean) = encode(url, withPrefix, "image")
    override fun encodeVideo(url: String, withPrefix: Boolean) = encode(url, withPrefix, "video")
    override fun encodeAudio(url: String, withPrefix: Boolean) = encode(url, withPrefix, "audio")

    private fun encode(url: String, withPrefix: Boolean, kind: String): Result<String> = runCatching {
        when {
            url.startsWith("https:") || url.startsWith("http:") -> url
            url.startsWith("data:") -> {
                val comma = url.indexOf(',')
                require(comma >= 0 && url.length.toLong() - comma - 1 <= ((inlineLimit + 2) / 3) * 4) {
                    MediaMemoryBudget.sizeMessage()
                }
                if (withPrefix) url else url.substring(comma + 1)
            }
            url.startsWith("file://") -> {
                val file = File(requireNotNull(url.toUri().path) { "Invalid file URI" })
                require(file.isFile) { "Attachment is no longer available" }
                val detected = if (kind == "image") file.guessMimeType().getOrNull() else
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())?.takeIf { it.startsWith("$kind/") }
                val convert = kind == "image" && (detected !in supportedTypes || file.length() > inlineLimit)
                require(convert || file.length() <= inlineLimit) { MediaMemoryBudget.sizeMessage() }
                val sink = ByteArrayOutputStream()
                var bytes = 0L
                Base64OutputStream(sink, Base64.NO_WRAP).use { base64 ->
                    val bounded = object : OutputStream() {
                        override fun write(value: Int) {
                            require(bytes < inlineLimit) { MediaMemoryBudget.sizeMessage() }
                            base64.write(value); bytes++
                        }
                        override fun write(buffer: ByteArray, offset: Int, length: Int) {
                            require(length.toLong() <= inlineLimit - bytes) { MediaMemoryBudget.sizeMessage() }
                            base64.write(buffer, offset, length); bytes += length
                        }
                    }
                    if (convert) writeJpegCopy(file, bounded) else file.inputStream().use { it.copyTo(bounded, 64 * 1024) }
                }
                val mime = if (convert) "image/jpeg" else detected ?: if (kind == "audio") "audio/mpeg" else "video/mp4"
                val encoded = sink.toString("US-ASCII")
                if (withPrefix) "data:$mime;base64,$encoded" else encoded
            }
            else -> error("Unsupported attachment URL")
        }
    }

    // Convert only the transmitted bytes. Never re-encode or overwrite the user's local original.
    private fun writeJpegCopy(file: File, output: OutputStream) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = MediaMemoryBudget.sampleSize(bounds.outWidth, bounds.outHeight, 2048)
        }
        val bitmap = BitmapFactory.decodeFile(file.path, options) ?: error("Unsupported image")
        try { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)) { "Could not encode image" } }
        finally { bitmap.recycle() }
    }

    private fun File.guessMimeType(): Result<String> = runCatching {
        inputStream().use { input ->
            val bytes = ByteArray(16)
            val read = input.read(bytes)
            if (read < 12) error("File too short to determine MIME type")


            if (bytes.copyOfRange(4, 12).toString(Charsets.US_ASCII) == "ftypheic") {
                return@runCatching "image/heic"
            }

            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
                return@runCatching "image/jpeg"
            }

            if (bytes.copyOfRange(0, 8).contentEquals(
                    byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
                )
            ) {
                return@runCatching "image/png"
            }

            if (bytes.copyOfRange(0, 4).toString(Charsets.US_ASCII) == "RIFF" && bytes.copyOfRange(8, 12)
                    .toString(Charsets.US_ASCII) == "WEBP"
            ) {
                return@runCatching "image/webp"
            }

            val header = bytes.copyOfRange(0, 6).toString(Charsets.US_ASCII)
            if (header == "GIF89a" || header == "GIF87a") {
                return@runCatching "image/gif"
            }

            error("Unrecognized image encoding")
        }
    }

    private companion object {
        val supportedTypes = setOf("image/jpeg", "image/png", "image/gif", "image/webp")
    }
}
