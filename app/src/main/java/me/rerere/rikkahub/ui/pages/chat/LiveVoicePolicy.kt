package me.rerere.rikkahub.ui.pages.chat

import java.util.Locale
import me.rerere.tts.provider.android.LocalTtsVoice

/** Android has no standardized gender field: only the user may assign these presets. */
internal enum class LiveVoicePreset { Auto, Masculine, Feminine }

internal fun installedLiveVoices(voices: List<LocalTtsVoice>, locale: Locale): List<LocalTtsVoice> =
    voices.asSequence()
        .filter { !it.requiresNetwork && it.installed && Locale.forLanguageTag(it.localeTag).language == locale.language }
        .sortedWith(compareByDescending<LocalTtsVoice> { it.localeTag.equals(locale.toLanguageTag(), true) }
            .thenByDescending { it.quality }.thenBy { it.latency }.thenBy { it.name })
        .toList()

internal fun selectLiveVoice(voices: List<LocalTtsVoice>, saved: String?, preset: LiveVoicePreset): LocalTtsVoice? =
    if (preset == LiveVoicePreset.Auto) voices.firstOrNull()
    else voices.firstOrNull { it.name == saved } // Never mislabel the default voice as male/female.

internal fun liveInputSupports(languages: List<String>, locale: Locale): Boolean =
    languages.any { it == "multilingual" || Locale.forLanguageTag(it.replace('_', '-')).language == locale.language }

internal fun liveFinalTranscript(text: String, userEnded: Boolean, foreground: Boolean): String? =
    text.trim().takeIf { it.isNotEmpty() && !userEnded && foreground }

internal fun speakablePrefixLength(text: String, final: Boolean): Int {
    val trimmedEnd = text.indexOfLast { !it.isWhitespace() }
    if (trimmedEnd < 0) return 0

    val paragraphBreak = text.indexOf("\n\n")
    if (paragraphBreak >= 0) return paragraphBreak + 2

    for (i in text.indices) {
        val c = text[i]
        if (c == '।' || c == '॥' || c == '。' || c == '！' || c == '？' || c == '…') {
            return i + 1
        }
        if (c == '!' || c == '?') {
            return i + 1
        }
        if (c == '.') {
            val prevIsDigit = i > 0 && text[i - 1].isDigit()
            val nextIsDigit = i + 1 < text.length && text[i + 1].isDigit()
            if (!prevIsDigit || !nextIsDigit) {
                val nextIsBoundary = i + 1 == text.length || text[i + 1].isWhitespace() || text[i + 1] == '\n' || text[i + 1] == '"' || text[i + 1] == '\''
                if (nextIsBoundary) {
                    return i + 1
                }
            }
        }
    }

    val lineBreak = text.indexOf('\n')
    if (lineBreak >= 0) return lineBreak + 1

    return if (final) trimmedEnd + 1 else 0
}
