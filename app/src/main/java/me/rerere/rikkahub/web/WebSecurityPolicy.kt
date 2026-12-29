package me.rerere.rikkahub.web

import java.io.File

/** Only app-owned, completed media directories, never preferences, workspaces or arbitrary caches. */
internal object WebSecurityPolicy {
    private val mediaRoots = setOf("upload", "images", "chat_files", "auto_icons",
        "custom_icons", "icon_cache", "custom_fonts")

    fun canStartWebServer(authEnabled: Boolean, password: String): Boolean =
        authEnabled && password.isNotBlank()

    fun isAllowedMediaFile(filesRoot: File, candidate: File): Boolean = runCatching {
        val relative = candidate.canonicalFile.toPath().let {
            val parent = filesRoot.canonicalFile.toPath()
            if (!it.startsWith(parent)) return@runCatching false
            parent.relativize(it)
        }
        relative.nameCount >= 2 && relative.getName(0).toString() in mediaRoots &&
            relative.none { it.toString().startsWith(".") || it.toString().endsWith(".part", ignoreCase = true) }
    }.getOrDefault(false)

    fun permitsQueryToken(method: String, path: String): Boolean =
        method.equals("GET", ignoreCase = true) &&
            (path == "/api/files/content" || path.startsWith("/api/files/path/"))

    /** Untrusted attached HTML/JS/SVG must be downloads, not same-origin executable pages. */
    fun inlineMediaType(mime: String?): String? {
        val normalized = mime?.substringBefore(';')?.trim()?.lowercase() ?: return null
        return normalized.takeIf {
            it in setOf("image/jpeg", "image/png", "image/webp", "image/gif", "image/bmp", "image/avif",
                "audio/mpeg", "audio/mp4", "audio/wav", "audio/ogg", "audio/webm", "audio/flac",
                "video/mp4", "video/webm", "video/quicktime", "font/woff", "font/woff2",
                "text/plain", "application/pdf")
        }
    }
}


/** Bound failed credential guessing per running server, without keeping passwords or IP addresses. */
internal class WebAuthAttemptLimiter(
    private val maxAttempts: Int = 10,
    private val windowMs: Long = 60_000,
    private val clockMs: () -> Long = { System.nanoTime() / 1_000_000 },
) {
    private val attempts = ArrayDeque<Long>()
    @Synchronized fun allow(): Boolean {
        val now = clockMs()
        while (attempts.firstOrNull()?.let { now - it >= windowMs } == true) attempts.removeFirst()
        if (attempts.size >= maxAttempts) return false
        attempts.addLast(now)
        return true
    }
    @Synchronized fun successfulLogin() { attempts.clear() }
}
