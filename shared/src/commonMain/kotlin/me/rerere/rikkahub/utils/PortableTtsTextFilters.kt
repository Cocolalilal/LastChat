package me.rerere.rikkahub.utils

import kotlinx.serialization.Serializable

@Serializable
enum class TtsFilterMode {
    SKIP,
    ONLY_READ,
}

@Serializable
data class TtsTextFilterRule(
    val id: String = kotlin.uuid.Uuid.random().toString(),
    val pattern: String = "*",
    val mode: TtsFilterMode = TtsFilterMode.SKIP,
    val enabled: Boolean = true,
)

/**
 * Android's paragraph-bounded TTS filter. Delimiters are literal pairs and never
 * swallow text across a blank line.
 */
internal fun applyTtsTextFilters(text: String, rules: List<TtsTextFilterRule>): String {
    val enabled = rules.filter { it.enabled && it.pattern.isNotBlank() }
    if (enabled.isEmpty()) return text
    val onlyRead = enabled.filter { it.mode == TtsFilterMode.ONLY_READ }
    val skip = enabled.filter { it.mode == TtsFilterMode.SKIP }
    fun skipPairs(source: String): String = skip.fold(source) { result, rule ->
        val spans = delimitedTtsSpans(result, rule.pattern)
        buildString {
            var cursor = 0
            spans.forEach { span ->
                append(result, cursor, span.start)
                append(' ')
                cursor = span.end
            }
            append(result, cursor, result.length)
        }
    }
    if (onlyRead.isEmpty()) return skipPairs(text).trim()

    val selected = onlyRead.flatMap { rule -> delimitedTtsSpans(text, rule.pattern) }
        .map { it.contentStart until it.contentEnd }
        .sortedBy { it.first }
    val ranges = mutableListOf<IntRange>()
    selected.forEach { range ->
        val prior = ranges.lastOrNull()
        if (prior != null && range.first <= prior.last) {
            ranges[ranges.lastIndex] = prior.first..maxOf(prior.last, range.last)
        } else {
            ranges += range
        }
    }
    return ranges.joinToString(" ") { skipPairs(text.substring(it)).trim() }.trim()
}

fun prepareTtsPlaybackText(
    text: String,
    rules: List<TtsTextFilterRule>,
): String = applyTtsTextFilters(text, rules).stripMarkdown().trim()

private data class TtsDelimitedSpan(val start: Int, val end: Int, val contentStart: Int, val contentEnd: Int)

private val ttsParagraphBreak = Regex("\\r?\\n[ \\t]*\\r?\\n")

private fun delimitedTtsSpans(text: String, delimiter: String): List<TtsDelimitedSpan> {
    val spans = mutableListOf<TtsDelimitedSpan>()
    var paragraphStart = 0
    val ends = ttsParagraphBreak.findAll(text).map { it.range.first to (it.range.last + 1) } +
        sequenceOf(text.length to text.length)
    ends.forEach { (paragraphEnd, nextParagraph) ->
        var cursor = paragraphStart
        var opening = -1
        while (cursor < paragraphEnd) {
            val index = text.indexOf(delimiter, cursor)
            if (index < 0 || index + delimiter.length > paragraphEnd) break
            val end = index + delimiter.length
            cursor = end
            var slash = index - 1
            while (slash >= paragraphStart && text[slash] == '\\') slash--
            if ((index - 1 - slash) % 2 != 0) continue
            val markdown = delimiter.all { it == delimiter.first() } && delimiter.first() in "*_"
            if (markdown) {
                if (text.getOrNull(index - 1) == delimiter.first() || text.getOrNull(end) == delimiter.first()) continue
                val lineStart = text.lastIndexOf('\n', index - 1) + 1
                if (delimiter == "*" && text.substring(lineStart, index).isBlank() &&
                    text.getOrNull(end)?.isWhitespace() == true
                ) {
                    continue
                }
                if (delimiter.first() == '_' && text.getOrNull(index - 1)?.isLetterOrDigit() == true &&
                    text.getOrNull(end)?.isLetterOrDigit() == true
                ) {
                    continue
                }
            }
            if (opening < 0) {
                if (!markdown || text.getOrNull(end)?.isWhitespace() == false) opening = index
            } else if (index > opening + delimiter.length &&
                (!markdown || text.getOrNull(index - 1)?.isWhitespace() == false)
            ) {
                spans += TtsDelimitedSpan(opening, end, opening + delimiter.length, index)
                opening = -1
            }
        }
        paragraphStart = nextParagraph
    }
    return spans
}

private val REGEX_CODE_BLOCK = Regex("```[\\s\\S]*?```|`[^`]*?`")
private val REGEX_IMAGE_LINK = Regex("!?\\[([^\\]]+)\\]\\([^\\)]*\\)")
private val REGEX_BOLD = Regex("\\*\\*([^*]+?)\\*\\*")
private val REGEX_ITALIC = Regex("\\*([^*]+?)\\*")
private val REGEX_UNDERLINE_DOUBLE = Regex("__([^_]+?)__")
private val REGEX_UNDERLINE_SINGLE = Regex("_([^_]+?)_")
private val REGEX_STRIKETHROUGH = Regex("~~([^~]+?)~~")
private val REGEX_HIGHLIGHT = Regex("==([^=]+?)==|<mark>(.*?)</mark>")
private val REGEX_UNDERLINE_PLUS = Regex("\\+\\+([^+]+?)\\+\\+")
private val REGEX_HTML_FORMATTING_TAG =
    Regex("(?i)</?(?:u|ins|mark|b|strong|i|em|s|del|strike|sub|sup|small|code|span|font)(?:\\s+[^>]*)?>")
private val REGEX_HEADING = Regex("(?m)^#+\\s*")
private val REGEX_LIST_BULLET = Regex("(?m)^\\s*[-*+]\\s+")
private val REGEX_LIST_NUMBERED = Regex("(?m)^\\s*\\d+\\.\\s+")
private val REGEX_BLOCKQUOTE = Regex("(?m)^>\\s*")
private val REGEX_HORIZONTAL_RULE = Regex("(?m)^(\\s*[-*_]){3,}\\s*$")
private val REGEX_MULTIPLE_NEWLINES = Regex("\n{3,}")

internal fun String.stripMarkdown(): String {
    return this
        .replace(REGEX_CODE_BLOCK, "")
        .replace(REGEX_IMAGE_LINK, "$1")
        .replace(REGEX_BOLD, "$1")
        .replace(REGEX_ITALIC, "$1")
        .replace(REGEX_UNDERLINE_DOUBLE, "$1")
        .replace(REGEX_UNDERLINE_SINGLE, "$1")
        .replace(REGEX_STRIKETHROUGH, "$1")
        .replace(REGEX_HIGHLIGHT) { it.groupValues[1].ifEmpty { it.groupValues[2] } }
        .replace(REGEX_UNDERLINE_PLUS, "$1")
        .replace(REGEX_HTML_FORMATTING_TAG, "")
        .replace(REGEX_HEADING, "")
        .replace(REGEX_LIST_BULLET, "")
        .replace(REGEX_LIST_NUMBERED, "")
        .replace(REGEX_BLOCKQUOTE, "")
        .replace(REGEX_HORIZONTAL_RULE, "")
        .replace(REGEX_MULTIPLE_NEWLINES, "\n\n")
        .trim()
}
