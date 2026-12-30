package me.rerere.rikkahub.data.ai

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Record the sanitized crop-photo's owned file identity before opening the draft.
 * The user's editable prompt is not the security boundary. Only a path hash is
 * persisted in private preferences; neither photo contents nor paths are exported.
 */
internal object FarmVisionOrigin {
    private const val PREFS = "farm_vision_origin_v1"
    private val farmFilename = Regex("""crop-photo-[0-9a-fA-F-]{36}\.[A-Za-z0-9]+""")

    private fun ownedFile(context: Context, rawUri: String): File? = runCatching {
        val uri = Uri.parse(rawUri)
        require(uri.scheme == "file" && uri.authority.isNullOrEmpty())
        val file = File(requireNotNull(uri.path)).canonicalFile
        require(file.parentFile == File(context.filesDir, "upload").canonicalFile)
        file
    }.getOrNull()

    private fun marker(file: File): String = MessageDigest.getInstance("SHA-256")
        .digest(file.path.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    suspend fun remember(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val file = ownedFile(context, uri.toString()) ?: error("Reviewed photo is not an owned attachment")
        check(file.isFile) { "Reviewed photo is unavailable" }
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(marker(file), true).commit()) { "Could not protect reviewed photo context" }
    }

    // A separate marker is issued only by the new disclosed direct-scan action, not an old prompt.
    suspend fun rememberPublicReference(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val file = ownedFile(context, uri.toString()) ?: error("Not an owned photo")
        check(file.isFile)
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("public_ref_" + marker(file), true).commit())
    }

    fun allowsPublicReference(context: Context, rawUri: String): Boolean {
        val file = ownedFile(context, rawUri) ?: return false
        return file.isFile && context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("public_ref_" + marker(file), false)
    }

    fun isReviewed(context: Context, rawUri: String): Boolean {
        val file = ownedFile(context, rawUri) ?: return false
        // Older imports already use this generated filename. Treat a collision
        // conservatively as reviewed: this limits context, never grants access.
        if (farmFilename.matches(file.name)) return true
        return runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(marker(file), false)
        }.getOrDefault(false)
    }
}
