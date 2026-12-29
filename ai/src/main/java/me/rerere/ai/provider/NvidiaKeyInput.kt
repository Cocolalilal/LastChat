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
