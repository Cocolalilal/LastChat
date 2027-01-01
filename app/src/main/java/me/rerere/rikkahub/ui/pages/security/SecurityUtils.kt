package me.rerere.rikkahub.ui.pages.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {

    private const val HASH_ALGORITHM = "SHA-256"
    private const val SALT_LENGTH = 16
    const val MAX_PASSWORD_LENGTH = 64

    /**
     * Sanitizes the input string by filtering out control characters and null bytes.
     * Also limits the length to [MAX_PASSWORD_LENGTH].
     */
    fun sanitizePassword(input: String): String {
        return input
            .filter { it.code >= 32 && it.code != 127 }
            .take(MAX_PASSWORD_LENGTH)
    }

    /**
     * Normalizes a security recovery answer for consistent case-insensitive matching.
     */
    fun normalizeAnswer(input: String, caseSensitive: Boolean = false): String {
        val trimmed = sanitizePassword(input).trim()
        return if (caseSensitive) trimmed else trimmed.lowercase()
    }

    /**
     * Generates a random cryptographic salt.
     */
    fun generateSalt(): ByteArray {
        return ByteArray(SALT_LENGTH).also { salt ->
            SecureRandom().nextBytes(salt)
        }
    }

    fun hashSecret(secret: String): String {
        return hashSecret(secret, generateSalt())
    }

    /**
     * Hashes the secret using SHA-256 with the provided salt.
     * Returns a Base64 encoded string containing the salt and the hash.
     * Format: salt:hash
     */
    fun hashSecret(secret: String, salt: ByteArray): String {
        val sanitized = sanitizePassword(secret)
        val md = MessageDigest.getInstance(HASH_ALGORITHM)
        md.update(salt)
        val hash = md.digest(sanitized.toByteArray(Charsets.UTF_8))

        val saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)

        return "$saltBase64:$hashBase64"
    }

    fun hashAnswer(answer: String, caseSensitive: Boolean = false): String {
        return hashSecret(normalizeAnswer(answer, caseSensitive))
    }

    fun isSaltedHash(value: String): Boolean {
        val parts = value.split(":")
        if (parts.size != 2) return false
        return try {
            Base64.decode(parts[0], Base64.NO_WRAP)
            Base64.decode(parts[1], Base64.NO_WRAP)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Verifies an input secret against a stored salted hash string.
     */
    fun verifySecret(input: String, storedSaltedHash: String): Boolean {
        if (storedSaltedHash.isBlank()) return false
        return try {
            val parts = storedSaltedHash.split(":")
            if (parts.size != 2) return false

            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[1], Base64.NO_WRAP)

            val sanitizedInput = sanitizePassword(input)
            val md = MessageDigest.getInstance(HASH_ALGORITHM)
            md.update(salt)
            val actualHash = md.digest(sanitizedInput.toByteArray(Charsets.UTF_8))

            MessageDigest.isEqual(actualHash, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    fun verifyAnswer(input: String, storedSaltedHash: String, caseSensitive: Boolean = false): Boolean {
        return verifySecret(normalizeAnswer(input, caseSensitive), storedSaltedHash)
    }
}
