package me.rerere.rikkahub.data.ai.media

import kotlin.io.encoding.Base64
import java.util.UUID

internal data class InlineImagePayload(val base64: String, val extension: String)

/** Never interpret a provider-returned URL or arbitrary text as local image bytes. */
@OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
internal fun inspectGeneratedImagePayload(data: String, maxDecodedBytes: Long): InlineImagePayload {
    require(maxDecodedBytes > 0)
    // Check encoded length first; avoids copying a huge string merely to strip the data URI prefix.
    require(data.length.toLong() <= ((maxDecodedBytes + 2) / 3) * 4 + 2048) {
        "Generated image exceeds this device's safe inline memory budget."
    }
    val payload = if (data.startsWith("data:", ignoreCase = true)) {
        val delimiter = data.indexOf(',')
        require(delimiter in 1..128 && data.substring(0, delimiter).lowercase().startsWith("data:image/") &&
            data.substring(0, delimiter).lowercase().endsWith(";base64")) {
            "Provider did not return a supported inline image."
        }
        data.substring(delimiter + 1)
    } else {
        require(!data.startsWith("http:", true) && !data.startsWith("https:", true)) {
            "Provider returned an image URL, not inline image bytes; this generator requires inline output."
        }
        data
    }
    require(payload.isNotBlank()) { "Provider returned an empty image." }
    val prefix = payload.take(128).filterNot(Char::isWhitespace).take(24)
    val header = runCatching { Base64.decode(prefix.take(prefix.length - prefix.length % 4)) }.getOrNull()
        ?: error("Provider returned invalid image data.")
    val extension = when {
        header.size >= 8 && header.copyOfRange(0, 8).contentEquals(
            byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) -> "png"
        header.size >= 3 && header[0] == 0xff.toByte() && header[1] == 0xd8.toByte() && header[2] == 0xff.toByte() -> "jpg"
        header.size >= 12 && header.copyOfRange(0, 4).decodeToString() == "RIFF" &&
            header.copyOfRange(8, 12).decodeToString() == "WEBP" -> "webp"
        header.size >= 6 && header.copyOfRange(0, 6).decodeToString() in setOf("GIF87a", "GIF89a") -> "gif"
        else -> error("Provider output is not a supported PNG, JPEG, WebP or GIF image.")
    }
    return InlineImagePayload(payload, extension)
}

/** Paths are independent of all provider, model, URL, MIME metadata and prompt strings. */
internal fun generatedImageFilename(index: Int, extension: String, id: UUID = UUID.randomUUID()): String {
    require(index >= 0 && extension in setOf("png", "jpg", "webp", "gif"))
    return "generated_${id}_$index.$extension"
}
