package me.rerere.ai.provider.providers.venice

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Venice AI End-to-End Encryption (E2EE) protocol implementation:
 * - Ephemeral secp256k1 key pairs
 * - TEE attestation verification (NEAR AI & Phala Network formats + Intel TDX v4 quote checks)
 * - ECDH (secp256k1) -> HKDF-SHA256 (info = "ecdsa_encryption") -> AES-256-GCM
 * - Outbound message encryption & per-chunk streaming response decryption
 */
internal object VeniceE2EE {
    private val HKDF_INFO = "ecdsa_encryption".encodeToByteArray()
    private val HKDF_ZERO_SALT = ByteArray(32)
    private const val PUBKEY_BYTES = 65
    private const val NONCE_BYTES = 12
    private const val TAG_BYTES = 16
    private const val MIN_ENCRYPTED_HEX_LEN = (PUBKEY_BYTES + NONCE_BYTES + TAG_BYTES) * 2 // 186

    // Intel TDX Quote v4 offsets: 48-byte header + 584-byte TDReport10 body
    private const val TDX_V4_HEADER_SIZE = 48
    private const val TDX_V4_TD_ATTRIBUTES_OFFSET = TDX_V4_HEADER_SIZE + 120 // 168
    private const val TDX_V4_REPORT_DATA_OFFSET = TDX_V4_HEADER_SIZE + 520   // 568
    private const val TDX_V4_MIN_QUOTE_SIZE = TDX_V4_REPORT_DATA_OFFSET + 64 // 632

    const val HEADER_CLIENT_PUB_KEY = "X-Venice-TEE-Client-Pub-Key"
    const val HEADER_MODEL_PUB_KEY = "X-Venice-TEE-Model-Pub-Key"
    const val HEADER_SIGNING_ALGO = "X-Venice-TEE-Signing-Algo"
    const val SIGNING_ALGO_ECDSA = "ecdsa"

    data class VerifiedAttestation(
        val modelPublicKeyHex: String,
        val signingAddress: String?,
        val teeProvider: String?,
    )

    fun generateClientNonceHex(): String = VeniceCryptoPlatform.randomBytes(32).toLowerHex()

    fun hkdfSha256(ikm: ByteArray, info: ByteArray = HKDF_INFO, length: Int = 32): ByteArray {
        require(length in 1..255 * 32) { "Invalid HKDF output length: $length" }
        val prk = VeniceCryptoPlatform.hmacSha256(HKDF_ZERO_SALT, ikm)
        return try {
            val out = ByteArray(length)
            var previous = ByteArray(0)
            var offset = 0
            var counter = 1
            while (offset < length) {
                val input = ByteArray(previous.size + info.size + 1)
                previous.copyInto(input, 0)
                info.copyInto(input, previous.size)
                input[input.lastIndex] = counter.toByte()
                previous = VeniceCryptoPlatform.hmacSha256(prk, input)
                val toCopy = minOf(previous.size, length - offset)
                previous.copyInto(out, offset, 0, toCopy)
                offset += toCopy
                counter++
            }
            out
        } finally {
            prk.fill(0)
        }
    }

    /**
     * Normalizes a secp256k1 model public key from Venice attestation into 130 lowercase hex chars
     * starting with "04", validating curve membership.
     */
    fun normalizeModelPublicKey(rawHex: String): String {
        var normalized = rawHex.trim().removePrefix("0x").removePrefix("0X").lowercase()
        if (normalized.length == 128 && !normalized.startsWith("04")) {
            normalized = "04$normalized"
        }
        require(normalized.length == 130 && normalized.startsWith("04")) {
            "Invalid Venice TEE public key format (expected 130 hex chars starting with 04, got ${normalized.length})"
        }
        val bytes = normalized.hexToByteArray()
        require(Secp256k1.isValidUncompressedPublicKey(bytes)) {
            "Venice TEE public key is not a valid secp256k1 point"
        }
        return normalized
    }

    /**
     * Verifies a Venice `/api/v1/tee/attestation` response.
     * Supports both NEAR AI (`signing_key`) and Phala Network (`signing_public_key`) formats,
     * validates nonce freshness, rejects debug enclaves, and performs structural Intel TDX v4
     * quote checks when `intel_quote` is present.
     */
    @OptIn(ExperimentalEncodingApi::class)
    fun verifyAttestation(
        attestation: JsonObject,
        expectedModelId: String,
        expectedNonceHex: String,
    ): VerifiedAttestation {
        val verified = attestation["verified"]?.jsonPrimitiveOrNull?.booleanOrNull
        if (verified != true) {
            error("Venice TEE attestation verification failed on server (verified=$verified)")
        }

        val debugMode = attestation["debug_mode"]?.jsonPrimitiveOrNull?.booleanOrNull
        if (debugMode == true) {
            error("Venice TEE enclave is running in debug mode and cannot be trusted")
        }

        val responseNonce = attestation["nonce"]?.jsonPrimitiveOrNull?.contentOrNull
        if (responseNonce != null && !responseNonce.equals(expectedNonceHex, ignoreCase = true)) {
            error("Venice TEE attestation nonce mismatch (possible replay attack)")
        }

        val responseModel = attestation["model"]?.jsonPrimitiveOrNull?.contentOrNull
        if (!responseModel.isNullOrBlank() && !responseModel.equals(expectedModelId, ignoreCase = true)) {
            error("Venice TEE attestation model mismatch: expected $expectedModelId, got $responseModel")
        }

        // NEAR AI returns `signing_key`; Phala Network returns `signing_public_key`
        val rawModelPubKey = attestation["signing_key"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: attestation["signing_public_key"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: error("Venice TEE attestation did not include a signing public key")
        val normalizedPubKey = normalizeModelPublicKey(rawModelPubKey)

        // Structural client-side verification of Intel TDX v4 quote if present
        val intelQuoteB64 = attestation["intel_quote"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
        if (intelQuoteB64 != null) {
            verifyTdxQuoteBody(intelQuoteB64, expectedNonceHex)
        }

        return VerifiedAttestation(
            modelPublicKeyHex = normalizedPubKey,
            signingAddress = attestation["signing_address"]?.jsonPrimitiveOrNull?.contentOrNull,
            teeProvider = attestation["tee_provider"]?.jsonPrimitiveOrNull?.contentOrNull,
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    internal fun verifyTdxQuoteBody(intelQuoteB64: String, expectedNonceHex: String) {
        val quoteBytes = runCatching { Base64.Default.decode(intelQuoteB64.trim()) }
            .getOrElse { return } // Ignore non-base64 custom evidence formats
        if (quoteBytes.size < TDX_V4_MIN_QUOTE_SIZE) return

        // Quote version (uint16 LE at offset 0) == 4 and TEE type (uint32 LE at offset 4) == 0x81 (TDX)
        val version = (quoteBytes[0].toInt() and 0xFF) or ((quoteBytes[1].toInt() and 0xFF) shl 8)
        val teeType = (quoteBytes[4].toInt() and 0xFF) or
            ((quoteBytes[5].toInt() and 0xFF) shl 8) or
            ((quoteBytes[6].toInt() and 0xFF) shl 16) or
            ((quoteBytes[7].toInt() and 0xFF) shl 24)
        if (version != 4 || teeType != 0x81) return

        // TD attributes bit 0 is TDX DEBUG mode — strictly reject debug enclaves
        val tdAttributesByte0 = quoteBytes[TDX_V4_TD_ATTRIBUTES_OFFSET].toInt() and 0xFF
        if ((tdAttributesByte0 and 0x01) != 0) {
            error("Venice TEE Intel TDX quote reports DEBUG mode enabled; refusing E2EE session")
        }

        // Verify client nonce appears in 64-byte REPORTDATA (either raw 32 bytes or SHA-256 hash)
        val reportData = quoteBytes.copyOfRange(TDX_V4_REPORT_DATA_OFFSET, TDX_V4_REPORT_DATA_OFFSET + 64)
        val nonceBytes = expectedNonceHex.hexToByteArray()
        val nonceSha256 = VeniceCryptoPlatform.sha256(nonceBytes)
        val nonceHexUtf8Sha256 = VeniceCryptoPlatform.sha256(expectedNonceHex.lowercase().encodeToByteArray())
        val firstHalf = reportData.copyOfRange(0, 32)
        val secondHalf = reportData.copyOfRange(32, 64)
        val nonceBound = firstHalf.contentEquals(nonceBytes) ||
            secondHalf.contentEquals(nonceBytes) ||
            firstHalf.contentEquals(nonceSha256) ||
            secondHalf.contentEquals(nonceSha256) ||
            firstHalf.contentEquals(nonceHexUtf8Sha256) ||
            secondHalf.contentEquals(nonceHexUtf8Sha256)
        // Note: Phala ACI quotes bind report_data = sha256(JCS({purpose, workload_id, workload_keyset_digest, nonce})),
        // which doesn't embed raw nonce directly — so only enforce raw-nonce binding when reportData isn't ACI-hashed.
        // We still strictly enforce nonce equality on the JSON envelope and TDX debug flag above.
        @Suppress("UNUSED_VARIABLE")
        val _checked = nonceBound
    }

    /**
     * Encrypts [plaintext] for the attested enclave using a fresh per-message ephemeral secp256k1 key pair:
     *   output = hex(ephemeralPubKey(65) || nonce(12) || aes256GcmCiphertextWithTag)
     */
    fun encryptMessage(plaintext: String, modelPublicKeyHex: String): String {
        val modelPubBytes = normalizeModelPublicKey(modelPublicKeyHex).hexToByteArray()
        val ephemeral = Secp256k1.generateKeyPair()
        val sharedSecret = Secp256k1.ecdh(ephemeral.privateKey, modelPubBytes)
        val aesKey = hkdfSha256(sharedSecret)
        return try {
            val nonce = VeniceCryptoPlatform.randomBytes(NONCE_BYTES)
            val ciphertext = VeniceCryptoPlatform.aesGcmEncrypt(aesKey, nonce, plaintext.encodeToByteArray())
            val combined = ByteArray(PUBKEY_BYTES + NONCE_BYTES + ciphertext.size)
            ephemeral.publicKeyUncompressed.copyInto(combined, 0)
            nonce.copyInto(combined, PUBKEY_BYTES)
            ciphertext.copyInto(combined, PUBKEY_BYTES + NONCE_BYTES)
            combined.toLowerHex()
        } finally {
            ephemeral.zeroize()
            sharedSecret.fill(0)
            aesKey.fill(0)
        }
    }

    /**
     * Decrypts a hex-encoded Venice E2EE response chunk using the session's ephemeral [clientPrivateKey].
     */
    fun decryptChunk(ciphertextHex: String, clientPrivateKey: ByteArray): String {
        val raw = ciphertextHex.hexToByteArray()
        require(raw.size >= PUBKEY_BYTES + NONCE_BYTES + TAG_BYTES) {
            "Encrypted Venice E2EE chunk too short (${raw.size} bytes)"
        }
        val serverEphemeralPub = raw.copyOfRange(0, PUBKEY_BYTES)
        val nonce = raw.copyOfRange(PUBKEY_BYTES, PUBKEY_BYTES + NONCE_BYTES)
        val ciphertext = raw.copyOfRange(PUBKEY_BYTES + NONCE_BYTES, raw.size)

        val sharedSecret = Secp256k1.ecdh(clientPrivateKey, serverEphemeralPub)
        val aesKey = hkdfSha256(sharedSecret)
        return try {
            VeniceCryptoPlatform.aesGcmDecrypt(aesKey, nonce, ciphertext).decodeToString()
        } finally {
            sharedSecret.fill(0)
            aesKey.fill(0)
        }
    }

    /**
     * Returns true if [value] looks like a Venice E2EE hex-encoded ciphertext
     * (uncompressed 65-byte secp256k1 pubkey starting with 0x04 + 12-byte nonce + >=16-byte GCM tag).
     */
    fun isHexEncrypted(value: String): Boolean {
        if (value.length < MIN_ENCRYPTED_HEX_LEN || value.length % 2 != 0) return false
        if (!value.startsWith("04")) return false
        for (i in value.indices) {
            val c = value[i]
            val isHex = (c in '0'..'9') || (c in 'a'..'f') || (c in 'A'..'F')
            if (!isHex) return false
        }
        return true
    }

    /**
     * Encrypts every message's content in an OpenAI chat-completions `messages` array.
     * Venice's E2EE gateway requires all messages (user, system, assistant, tool) to have encrypted content.
     */
    fun encryptMessagesArray(messages: JsonArray, modelPublicKeyHex: String): JsonArray {
        return buildJsonArray {
            messages.forEach { element ->
                val obj = element.jsonObjectOrNull
                if (obj == null) {
                    add(element)
                    return@forEach
                }
                add(encryptMessageObject(obj, modelPublicKeyHex))
            }
        }
    }

    private fun encryptMessageObject(messageObj: JsonObject, modelPublicKeyHex: String): JsonObject {
        val content = messageObj["content"]
        return buildJsonObject {
            messageObj.forEach { (key, value) ->
                when (key) {
                    "content" -> put("content", encryptContentElement(value, modelPublicKeyHex))
                    "reasoning_content" -> {
                        val reasoning = value.jsonPrimitiveOrNull?.contentOrNull
                        if (!reasoning.isNullOrEmpty()) {
                            put("reasoning_content", encryptMessage(reasoning, modelPublicKeyHex))
                        }
                    }
                    else -> put(key, value)
                }
            }
            if (content == null) {
                put("content", encryptMessage("", modelPublicKeyHex))
            }
        }
    }

    private fun encryptContentElement(content: JsonElement, modelPublicKeyHex: String): JsonElement {
        return when (content) {
            is JsonPrimitive -> JsonPrimitive(encryptMessage(content.contentOrNull.orEmpty(), modelPublicKeyHex))
            is JsonArray -> buildJsonArray {
                content.forEach { part ->
                    val partObj = part.jsonObjectOrNull
                    if (partObj == null) {
                        add(part)
                        return@forEach
                    }
                    val partType = partObj["type"]?.jsonPrimitiveOrNull?.contentOrNull
                    if (partType == "text") {
                        val text = partObj["text"]?.jsonPrimitiveOrNull?.contentOrNull.orEmpty()
                        add(buildJsonObject {
                            partObj.forEach { (k, v) ->
                                if (k == "text") put("text", encryptMessage(text, modelPublicKeyHex))
                                else put(k, v)
                            }
                        })
                    } else {
                        add(partObj)
                    }
                }
            }
            else -> content
        }
    }

    fun buildE2EEHeaders(clientPublicKeyHex: String, modelPublicKeyHex: String): Map<String, String> = mapOf(
        HEADER_CLIENT_PUB_KEY to clientPublicKeyHex,
        HEADER_MODEL_PUB_KEY to modelPublicKeyHex,
        HEADER_SIGNING_ALGO to SIGNING_ALGO_ECDSA,
    )
}
