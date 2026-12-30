package me.rerere.rikkahub.data.model

/** Presentation only. No extra generation, provider change or alteration of stored chat messages. */
enum class ReplyStyle {
    ADAPTIVE, CONCISE, DETAILED, MODEL_DEFAULT;

    internal fun applyTo(resolvedPersona: String): String {
        val guidance = when (this) {
            ADAPTIVE -> "Answer naturally in the user's language. Give the answer first. For simple questions, use a sentence; for complex ones, choose short paragraphs, headings, bullets, numbered steps or a small comparison table only when helpful."
            CONCISE -> "Answer in the user's language. Lead with the result. Use a few short sentences or bullets, without an introduction or repeated summary."
            DETAILED -> "Answer in the user's language. Start with a short answer, then explain relevant steps, reasoning or tradeoffs. Use descriptive headings, examples or a compact comparison table only where useful."
            MODEL_DEFAULT -> return resolvedPersona
        }
        // Keep existing character instructions and placeholders intact; this is a formatting preference, not a persona.
        val style = "Reply presentation preference (only where compatible with the character and requested format): " +
            guidance + " Use Markdown when helpful, including fenced code for examples. " +
            "On narrow phone screens, use short descriptive headings, brief bullets and occasional **bold** key facts. " +
            "Prefer bullets over long prose inside table cells; keep default tables to two compact columns unless more are needed for the requested comparison. " +
            "When verified source links are available, label them clearly; never invent a source or a link. " +
            "Honor explicit formats such as raw JSON, plain text or code only; do not wrap those in additional prose or styling."
        return if (resolvedPersona.isBlank()) style else resolvedPersona + "\n\n" + style
    }
}
