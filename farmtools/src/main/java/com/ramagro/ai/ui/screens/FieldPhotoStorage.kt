package com.ramagro.ai.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
import java.io.IOException
import java.io.InputStream

/** Called on IO only after the farmer elects to save/open the field report. */
internal fun retainFieldPhoto(context: Context, path: String): String {
    if (path.isBlank()) return ""
    val uri = Uri.parse(path)
    if (uri.scheme == "content") {
        // Photo Picker / SAF grants access to just this user-selected image; no storage/EXIF permission.
        // If a vendor picker only provides a transient grant, keep a bounded private copy instead.
        val keep = runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
        }.getOrDefault(false)
        if (keep) return path
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Missing selected image")
        return input.use { privateCopy(context, it) }
    }
    require(uri.scheme == "file") { "Unsupported field-photo uri" }
    val file = File(requireNotNull(uri.path)).canonicalFile
    val staged = File(context.cacheDir, "farm-scan-staging").canonicalFile
    val retained = File(context.filesDir, "farm-scans").canonicalFile
    if (file.parentFile == retained && file.isFile) return Uri.fromFile(file).toString()
    // Compatibility with a pre-upgrade photograph in the original scanner's private cache.
    val oldStaged = File(context.cacheDir, "scans").canonicalFile
    require(file.isFile && (file.parentFile == staged || file.parentFile == oldStaged)) {
        "Not a field camera image"
    }
    return file.inputStream().use { privateCopy(context, it) }
}

private fun privateCopy(context: Context, input: InputStream): String {
    val dir = File(context.filesDir, "farm-scans").apply {
        if (!isDirectory && !mkdirs()) throw IOException("Cannot create field photo directory")
    }
    val file = File.createTempFile("field-", ".img", dir)
    var kept = false
    try {
        file.outputStream().use { out ->
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                if (n == 0) continue
                total += n
                if (total > 40L * 1024 * 1024) throw IOException("Field image too large")
                out.write(buffer, 0, n)
            }
            if (total == 0L) throw IOException("Empty field photo")
        }
        kept = true
        return Uri.fromFile(file).toString()
    } finally {
        if (!kept) file.delete()
    }
}
