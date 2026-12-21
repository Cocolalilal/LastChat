package me.rerere.ai.provider.providers.venice

/**
 * Platform cryptographic primitives required for Venice AI's E2EE inference protocol:
 * CSPRNG, SHA-256, HMAC-SHA256, and AES-256-GCM.
 */
internal expect object VeniceCryptoPlatform {
    fun randomBytes(size: Int): ByteArray
    fun sha256(data: ByteArray): ByteArray
    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray
    fun aesGcmEncrypt(key: ByteArray, nonce: ByteArray, plaintext: ByteArray): ByteArray
    fun aesGcmDecrypt(key: ByteArray, nonce: ByteArray, ciphertextWithTag: ByteArray): ByteArray
}
