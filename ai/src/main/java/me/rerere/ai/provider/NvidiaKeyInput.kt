package me.rerere.ai.provider

/** A sanitized diagnostic; never include the user's input in the exception or its cause. */
class NvidiaKeyInputException : IllegalArgumentException("Enter the NVIDIA API key value.")

/** Accept the key alone or one pasted authorization header, not a command. */
internal fun normalizeNvidiaKey(input: String): String {
    val token = input.trim().replaceFirst(authorizationPrefix, "")
    if (token.equals("Bearer", ignoreCase = true) || !bearerToken.matches(token)) {
        throw NvidiaKeyInputException()
    }
    return token
}

private val authorizationPrefix = Regex("^(?:Authorization:[ \\t]*)?Bearer[ \\t]+", RegexOption.IGNORE_CASE)
private val bearerToken = Regex("[A-Za-z0-9._~+/=-]+")

/** The legacy roulette splits on whitespace. Strip a single supplied auth scheme before it runs;
 * keep the historical comma/whitespace-separated format for lists of bare values. */
internal fun nvidiaLegacyKeys(input: String): List<String> {
    val raw = input.trim()
    if (raw.isEmpty()) return emptyList()
    if (raw.startsWith("Authorization:", ignoreCase = true) ||
        Regex("^Bearer(?:\\s|$)", RegexOption.IGNORE_CASE).containsMatchIn(raw)
    ) return listOf(normalizeNvidiaKey(raw))
    return raw.split(legacySeparators).filter { it.isNotEmpty() }.map(::normalizeNvidiaKey)
}
private val legacySeparators = Regex("[\\s,]+")
