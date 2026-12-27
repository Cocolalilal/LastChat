package me.rerere.rikkahub.data.browser

import java.net.URLEncoder
import java.util.Base64

/**
 * Hardened secret redactor for browser and workspace shell tool outputs.
 * Scrubs:
 * - Exact literal values (case-insensitive)
 * - Base64-encoded forms (standard and URL-safe, padded and unpadded)
 * - Hex-encoded forms (lowercase and uppercase)
 * - URL-encoded forms
 * - Any contiguous window of [MIN_WINDOW_LEN] (6+) characters (kills prefix/chunked leaks)
 */
object BrowserSecretRedactor {
    const val MIN_MATCH_LEN = 5
    const val MIN_WINDOW_LEN = 6

    const val SYSTEM_REMINDER =
        "<system-reminder>Secret redaction is ON: one or more stored secret values were masked in this output. " +
            "Use \$KEY or {{SECRET:KEY}} rather than echoing or writing raw secrets.</system-reminder>"

    fun mask(value: String): String {
        val n = value.length
        if (n < 8) return "*".repeat(n)
        return value.substring(0, 2) + "*".repeat(n - 4) + value.substring(n - 2, n)
    }

    private fun toHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun buildDerivedVariants(secret: String): List<String> {
        val bytes = secret.toByteArray(Charsets.UTF_8)
        val out = LinkedHashSet<String>()
        out += secret

        // Base64 (standard & URL-safe, padded & unpadded)
        runCatching {
            val std = Base64.getEncoder().encodeToString(bytes)
            out += std
            out += std.trimEnd('=')
            val url = Base64.getUrlEncoder().encodeToString(bytes)
            out += url
            out += url.trimEnd('=')
        }

        // Hex (lowercase; case-insensitive pass catches uppercase too)
        if (bytes.size >= 3) {
            out += toHex(bytes)
        }

        // URL-encoded variants
        runCatching {
            val urlEnc = URLEncoder.encode(secret, "UTF-8")
            if (urlEnc != secret) {
                out += urlEnc
                out += urlEnc.replace("+", "%20")
            }
        }

        return out.filter { it.length >= MIN_MATCH_LEN }
            .sortedByDescending { it.length }
    }

    fun redact(output: String, values: Collection<String>): Pair<String, Int> {
        val secrets = values
            .filter { it.length >= MIN_MATCH_LEN }
            .toSet()
            .sortedByDescending { it.length }
        if (secrets.isEmpty() || output.isEmpty()) return output to 0

        var current = output
        var hits = 0

        // Pass 1: exact & derived encodings (case-insensitive for literal, hex, base64-safe coverage)
        for (secret in secrets) {
            val variants = buildDerivedVariants(secret)
            for (variant in variants) {
                val regex = Regex(Regex.escape(variant), RegexOption.IGNORE_CASE)
                if (regex.containsMatchIn(current)) {
                    val replacement = if (variant == secret) mask(secret) else "[REDACTED]"
                    current = regex.replace(current, replacement)
                    hits++
                }
            }
        }

        // Pass 2: contiguous window scrubbing for any 6+ char slice of a secret (case-insensitive)
        // Collect unique 6-char windows from secrets and collapse adjacent matched spans.
        val windows = HashSet<String>()
        for (secret in secrets) {
            val lower = secret.lowercase()
            if (lower.length >= MIN_WINDOW_LEN) {
                for (i in 0..lower.length - MIN_WINDOW_LEN) {
                    val w = lower.substring(i, i + MIN_WINDOW_LEN)
                    // Skip trivially repetitive/whitespace-only windows to limit false positives
                    if (w.any { !it.isWhitespace() } && w.toSet().size >= 3) {
                        windows += w
                    }
                }
            }
        }
        if (windows.isNotEmpty() && current.length >= MIN_WINDOW_LEN) {
            val lowerOut = current.lowercase()
            val matched = BooleanArray(current.length)
            var windowHit = false
            for (i in 0..lowerOut.length - MIN_WINDOW_LEN) {
                if (lowerOut.substring(i, i + MIN_WINDOW_LEN) in windows) {
                    windowHit = true
                    for (j in i until i + MIN_WINDOW_LEN) matched[j] = true
                }
            }
            if (windowHit) {
                val sb = StringBuilder(current.length)
                var i = 0
                while (i < current.length) {
                    if (matched[i]) {
                        while (i < current.length && matched[i]) i++
                        sb.append("[REDACTED]")
                        hits++
                    } else {
                        sb.append(current[i])
                        i++
                    }
                }
                current = sb.toString()
            }
        }

        return current to hits
    }

    fun redactIfEnabled(
        output: String,
        enabled: Boolean,
        secretsStore: BrowserSecretsStore?,
    ): Pair<String, Int> {
        if (!enabled || secretsStore == null || output.isEmpty()) return output to 0
        val values = secretsStore.allSecretValues()
        if (values.isEmpty()) return output to 0
        val (masked, hits) = redact(output, values)
        if (hits == 0) return masked to 0
        return "$masked\n\n$SYSTEM_REMINDER" to hits
    }
}
