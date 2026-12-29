package me.rerere.rikkahub.data.ai.media

internal enum class CreationType { IMAGE, VIDEO }
internal data class MediaCreationRequest(val type: CreationType, val prompt: String, val explicitCommand: Boolean)

/** Only direct user instructions, never quoted/document text, discussions of media, or model output. */
internal object MediaCreationIntent {
    private const val image = "(?:photo|image|picture|फोटो|फ़ोटो|तस्वीर|चित्र|इमेज)"
    private const val video = "(?:video|clip|वीडियो|विडियो|क्लिप)"
    private const val medium = "($image|$video)"
    private const val make = "(?:bna(?:o|na|do)|bana(?:o|na|do)|bna\\s+do|bana\\s+do|बनाओ|बनाइए|बनाएं|बनाएँ|बना\\s*(?:दो|दीजिए))"
    private val cmd = Regex("^/(image|photo|video)(?:\\s+(.*))?$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val english = Regex("^(?:please\\s+)?(?:make|generate|create|draw|render)\\s+(?:me\\s+)?(?:(?:a|an|the)\\s+)?$medium(?:\\s+(?:of\\s+)?|\\s*[:：]\\s*|$)(.*)$", RegexOption.IGNORE_CASE)
    private val prefix = Regex("^$medium\\s+$make(?:\\s*[:：,]\\s*|\\s+|$)(.*)$", RegexOption.IGNORE_CASE)
    private val suffix = Regex("^(?:mujhe\\s+|muje\\s+|मुझे\\s+)?(.+?)\\s+(?:(?:ki|ka|ke|की|का|के)\\s+)?$medium\\s+$make[.!। ]*$", RegexOption.IGNORE_CASE)
    private val discussionOrNegation = Regex("""(?:^|\s)(?:not|don't|never|mat|nahi|nhi|नहीं|मत|कैसे|kaise|kese|whether|without)(?:\s|$)|\b(?:how to|prompt for|video prompt|image prompt|photo prompt|script for|tool for|title for|tool to|video editor|image generator|video generator)\b""", RegexOption.IGNORE_CASE)
    private val videoWord = Regex("^$video$", RegexOption.IGNORE_CASE)

    fun parse(text: String): MediaCreationRequest? {
        val line = text.trim()
        cmd.matchEntire(line)?.let { m -> return MediaCreationRequest(
            if (m.groupValues[1].equals("video", true)) CreationType.VIDEO else CreationType.IMAGE,
            m.groupValues[2].trim(), true)
        }
        if (line.length !in 3..2000 || '\n' in line || line.endsWith('?') || discussionOrNegation.containsMatchIn(line)) return null
        val (kind, prompt) = (english.matchEntire(line) ?: prefix.matchEntire(line))?.let {
            it.groupValues[1] to it.groupValues[2]
        } ?: suffix.matchEntire(line)?.let { it.groupValues[2] to it.groupValues[1] } ?: return null
        return MediaCreationRequest(if (videoWord.matches(kind)) CreationType.VIDEO else CreationType.IMAGE,
            prompt.trim().trimEnd('.', '।'), false)
    }
}
