package me.rerere.rikkahub.data.ai.media

internal enum class CreationType { IMAGE, VIDEO }
internal data class MediaCreationRequest(val type: CreationType, val prompt: String, val explicitCommand: Boolean)

/** Only direct user instructions, never quoted/document text, discussions of media, or model output. */
internal object MediaCreationIntent {
    private const val image = "(?:photo|image|picture|illustration|artwork|poster|sketch|फोटो|फ़ोटो|तस्वीर|चित्र|इमेज|पोस्टर|स्केच)"
    private const val video = "(?:video|clip|वीडियो|विडियो|क्लिप)"
    private const val medium = "($image|$video)"
    // Imperatives only: "video banana hai" describes an intention, not permission to submit a job.
    private const val make = "(?:(?:generate|create|make|render|जनरेट|क्रिएट)\\s+(?:karo|kar\\s+(?:(?:ke|ke de)\\s+)?do|करो|कर\\s*(?:के\\s*)?दो|कीजिए)|bnao|banao|bnado|banado|(?:bna|bana)\\s+(?:(?:kar|kr|ke|karke)\\s+)?(?:de\\s+do|do|dijiye|dena)|(?:bnake|banake|bnakar|banakar)\\s+(?:de\\s+do|do|dijiye|dena)|बनाओ|बनाइए|बनाएं|बनाएँ|बना\\s*(?:(?:कर|के)\\s*)?(?:दे\\s*दो|दो|दीजिए|देना))"
    private const val recipient = "(?:mujhe|muje|मुझे)"
    private const val lead = "(?:(?:please|$recipient)\\s+)*"
    private const val article = "(?:(?:a|an|one|ek|ak|एक)\\s+)?"
    private val cmd = Regex("^/(image|photo|video)(?:\\s+(.*))?$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val english = Regex("^$lead(?:make|generate|create|draw|render)\\s+(?:me\\s+)?(?:(?:a|an|the)\\s+)?$medium(?:\\s+(?:of\\s+)?|\\s*[:：]\\s*|$)(.*)$", RegexOption.IGNORE_CASE)
    private val prefix = Regex("^$lead$article$medium\\s+$make(?:\\s*[:：,]\\s*|\\s+|$)(.*)$", RegexOption.IGNORE_CASE)
    private val suffix = Regex("^$lead(.+?)\\s+(?:(?:ki|ka|ke|की|का|के)\\s+)?$medium\\s+$make[.!। ]*$", RegexOption.IGNORE_CASE)
    private val discussionOrNegation = Regex("""(?<![\p{L}\p{M}\p{N}_])(?:not|don['’]?t|never|mat|nahi|nhi|नहीं|मत|कैसे|kaise|kese|whether|without|upload|download|send|publish|share|analy[sz]e|analysis|explain|describe|summari[sz]e|caption|transcribe|ocr|search|sarch|google|lookup|scan|read|identify|diagnose|reverse image|खोज|ढूंढ|ढूँढ|गूगल|स्कैन|पहचानो|पढ़ो|अनुवाद|अपलोड|डाउनलोड|भेजो|शेयर|विश्लेषण|समझाओ|बताओ|prompt|script|generator|how to|tool|title for|video editor|image editor|photo editor|video player|video app|image app|photo app)(?![\p{L}\p{M}\p{N}_])""", RegexOption.IGNORE_CASE)
    // A leading subject is deliberately less permissive than a direct imperative prefix:
    // don't mistake copied messages or statements about instructions for a creation request.
    private val reportedSpeech = Regex("""(?<![\p{L}\p{M}\p{N}_])(?:said|says|asked|told|wrote|written|quote|quoted|transcript|message|email|instruction|document|bola|boli|kaha|likha|कहा|बोला|लिखा|बताया|पूछा|मैसेज)(?![\p{L}\p{M}\p{N}_])""", RegexOption.IGNORE_CASE)
    private val linkOrMention = Regex("@[a-zA-Z0-9_]+|https?://", RegexOption.IGNORE_CASE)
    private val videoWord = Regex("^$video$", RegexOption.IGNORE_CASE)
    private val visualStyleOnly = Regex("^(?:(?:3d|2d|4k|hd|1080p|720p|premium|realistic|high quality|9:16|16:9|1:1|vertical|portrait|landscape)\\s*)+$", RegexOption.IGNORE_CASE)
    private val bareRecipient = Regex("^(?:please|$recipient)(?:\\s+(?:please|$recipient))*$", RegexOption.IGNORE_CASE)
    private val bareSubject = Regex("^(?:(?:a|an|one|ek|ak|एक|koi|कोई|achha|achhi|अच्छा|अच्छी)\\s*)+$", RegexOption.IGNORE_CASE)

    fun parse(text: String): MediaCreationRequest? {
        val line = text.trim()
        // Explicit slash commands are the intentional opt-in for long or multi-line descriptions.
        cmd.matchEntire(line)?.let { m -> return MediaCreationRequest(
            if (m.groupValues[1].equals("video", true)) CreationType.VIDEO else CreationType.IMAGE,
            m.groupValues[2].trim(), true)
        }
        if (line.length !in 3..2000 || line.endsWith('?') || line.endsWith('？') ||
            line.any { it in "\r\n\u000b\u000c\u0085\u2028\u2029`\"'‘’“”«»" || it.isISOControl() } ||
            discussionOrNegation.containsMatchIn(line) || linkOrMention.containsMatchIn(line)) return null

        // A final sentence terminator isn't a subject (e.g. "photo bna kar do!").
        val clean = line.trimEnd('.', '!', '।').trimEnd()
        val direct = english.matchEntire(clean) ?: prefix.matchEntire(clean)
        val (kind, prompt) = if (direct != null) {
            direct.groupValues[1] to direct.groupValues[2]
        } else {
            if (line.contains(':') || line.contains('：') || reportedSpeech.containsMatchIn(line)) return null
            val trailing = suffix.matchEntire(clean) ?: return null
            trailing.groupValues[2] to trailing.groupValues[1]
        }
        val subject = prompt.trim().trimEnd('.', '!', '।').trim()
        return MediaCreationRequest(if (videoWord.matches(kind)) CreationType.VIDEO else CreationType.IMAGE,
            subject.takeUnless { bareRecipient.matches(it) || bareSubject.matches(it) || visualStyleOnly.matches(it) }.orEmpty(), false)
    }
}
