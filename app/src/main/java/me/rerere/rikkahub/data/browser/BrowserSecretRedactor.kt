package me.rerere.rikkahub.data.browser

import java.net.URLEncoder
import java.util.Base64

/**
 * Hardened secret redactor for browser and workspace shell tool outputs.
 * Scrubs:
 * - Exact literal values (case-insensitive)
 * - Base64-encoded forms (standard and URL-safe, padded and unpadded, original/upper/lower)
 * - Hex-encoded forms (lowercase/uppercase bytes for original/upper/lower)
 * - URL-encoded forms
 * - Any contiguous window of [MIN_WINDOW_LEN] (6+) characters (kills prefix/chunked leaks)
 * - Spaced or delimiter-separated characters (kills `' '.join(secret)` / newline-split leaks)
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

    private fun isSeparator(c: Char): Boolean =
        c.isWhitespace() || c == '-' || c == '_' || c == '.' || c == ':' || c == ','

    private fun buildDerivedVariants(secret: String): List<String> {
        val out = LinkedHashSet<String>()
        val caseVariants = linkedSetOf(secret, secret.uppercase(), secret.lowercase())
        out += secret

        for (candidate in caseVariants) {
            val bytes = candidate.toByteArray(Charsets.UTF_8)

            // Base64 (standard & URL-safe, padded & unpadded)
            runCatching {
                val std = Base64.getEncoder().encodeToString(bytes)
                out += std
                out += std.trimEnd('=')
                val url = Base64.getUrlEncoder().encodeToString(bytes)
                out += url
                out += url.trimEnd('=')
            }

            // Hex (case-insensitive pass catches uppercase too)
            if (bytes.size >= 3) {
                out += toHex(bytes)
            }

            // URL-encoded variants
            runCatching {
                val urlEnc = URLEncoder.encode(candidate, "UTF-8")
                if (urlEnc != candidate) {
                    out += urlEnc
                    out += urlEnc.replace("+", "%20")
                }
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

        // Pass 1: exact & derived encodings (case-insensitive for literal, hex, base64, URL-encoded)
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
        val windows = HashSet<String>()
        for (secret in secrets) {
            val lower = secret.lowercase()
            if (lower.length >= MIN_WINDOW_LEN) {
                for (i in 0..lower.length - MIN_WINDOW_LEN) {
                    val w = lower.substring(i, i + MIN_WINDOW_LEN)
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

        // Pass 3: spaced / delimiter-separated window scrubbing (catches `' '.join(secret)`, newlines, dots, dashes)
        val compactWindows = HashSet<String>()
        for (secret in secrets) {
            val compact = buildString(secret.length) {
                for (ch in secret) {
                    if (!isSeparator(ch)) append(ch.lowercaseChar())
                }
            }
            if (compact.length >= MIN_WINDOW_LEN) {
                for (i in 0..compact.length - MIN_WINDOW_LEN) {
                    val w = compact.substring(i, i + MIN_WINDOW_LEN)
                    if (w.toSet().size >= 3) {
                        compactWindows += w
                    }
                }
            }
        }
        if (compactWindows.isNotEmpty() && current.length >= MIN_WINDOW_LEN) {
            val compactChars = StringBuilder(current.length)
            val originalIndices = IntArray(current.length)
            var compactLen = 0
            for (idx in current.indices) {
                val ch = current[idx]
                if (!isSeparator(ch)) {
                    compactChars.append(ch.lowercaseChar())
                    originalIndices[compactLen++] = idx
                }
            }
            if (compactLen >= MIN_WINDOW_LEN) {
                val compactStr = compactChars.toString()
                val matched = BooleanArray(current.length)
                var spacedHit = false
                for (i in 0..compactLen - MIN_WINDOW_LEN) {
                    if (compactStr.substring(i, i + MIN_WINDOW_LEN) in compactWindows) {
                        val origStart = originalIndices[i]
                        val origEnd = originalIndices[i + MIN_WINDOW_LEN - 1]
                        // Only treat spans containing at least one separator as spaced/delimited leaks
                        if (origEnd - origStart + 1 > MIN_WINDOW_LEN) {
                            spacedHit = true
                            for (j in origStart..origEnd) matched[j] = true
                        }
                    }
                }
                if (spacedHit) {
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
