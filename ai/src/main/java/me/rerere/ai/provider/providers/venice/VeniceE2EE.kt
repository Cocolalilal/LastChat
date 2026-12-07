package me.rerere.ai.provider.providers.venice

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import me.rerere.common.http.jsonArrayOrNull
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Venice AI End-to-End Encryption (E2EE) protocol implementation:
 * - Ephemeral secp256k1 key pairs
 * - Fail-closed TEE attestation verification (NEAR AI & Phala Network formats + Intel TDX v4 quote checks)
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
        val parsedModelPublicKey: Secp256k1.ParsedPublicKey,
        val signingAddress: String,
        val teeProvider: String?,
    )

    fun generateClientNonceHex(): String = VeniceCryptoPlatform.randomBytes(32).toLowerHex()

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }

    fun hkdfSha256(ikm: ByteArray, info: ByteArray = HKDF_INFO, length: Int = 32): ByteArray {
        require(length in 1..255 * 32) { "Invalid HKDF output length: $length" }
        val prk = VeniceCryptoPlatform.hmacSha256(HKDF_ZERO_SALT, ikm)
        var previous = ByteArray(0)
        val out = ByteArray(length)
        return try {
            var offset = 0
            var counter = 1
            while (offset < length) {
                val input = ByteArray(previous.size + info.size + 1)
                val next = try {
                    previous.copyInto(input, 0)
                    info.copyInto(input, previous.size)
                    input[input.lastIndex] = counter.toByte()
                    VeniceCryptoPlatform.hmacSha256(prk, input)
                } finally {
                    input.fill(0)
                }
                previous.fill(0)
                previous = next
                val toCopy = minOf(previous.size, length - offset)
                previous.copyInto(out, offset, 0, toCopy)
                offset += toCopy
                counter++
            }
            out
        } finally {
            previous.fill(0)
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
     * Verifies a Venice `/api/v1/tee/attestation` response in fail-closed mode.
     * Supports both NEAR AI (`signing_key`) and Phala Network (`signing_public_key`) formats,
     * validates required nonce freshness, signing algorithm & Ethereum signing address derivation,
     * rejects debug enclaves, and verifies Intel TDX v4 quote structure and REPORTDATA bindings
     * whenever `intel_quote` is provided.
     */
    fun verifyAttestation(
        attestation: JsonObject,
        expectedModelId: String,
        expectedNonceHex: String,
    ): VerifiedAttestation {
        val cleanExpectedNonce = expectedNonceHex.trim()
        require(cleanExpectedNonce.length == 64 && cleanExpectedNonce.all(::isHexChar)) {
            "Venice TEE client nonce must be 64 hex chars (32 bytes)"
        }
        val expectedNonceBytes = cleanExpectedNonce.hexToByteArray()

        val verified = attestation["verified"]?.jsonPrimitiveOrNull?.booleanOrNull
        if (verified != true) {
            error("Venice TEE attestation verification failed on server (verified=$verified)")
        }

        val debugMode = attestation["debug_mode"]?.jsonPrimitiveOrNull?.booleanOrNull
        if (debugMode == true) {
            error("Venice TEE enclave is running in debug mode and cannot be trusted")
        }

        val responseNonce = attestation["nonce"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: error("Venice TEE attestation missing nonce (possible replay attack)")
        val responseNonceBytes = runCatching { responseNonce.hexToByteArray() }.getOrNull()
        if (responseNonceBytes == null || !constantTimeEquals(responseNonceBytes, expectedNonceBytes)) {
            error("Venice TEE attestation nonce mismatch (possible replay attack)")
        }

        val requestNonce = attestation["request_nonce"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
        if (requestNonce != null) {
            val reqNonceBytes = runCatching { requestNonce.hexToByteArray() }.getOrNull()
            if (reqNonceBytes == null || !constantTimeEquals(reqNonceBytes, expectedNonceBytes)) {
                error("Venice TEE attestation request_nonce mismatch (possible replay attack)")
            }
        }

        val signingAlgo = attestation["signing_algo"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
        if (signingAlgo != null && !signingAlgo.equals(SIGNING_ALGO_ECDSA, ignoreCase = true)) {
            error("Unsupported Venice TEE signing algorithm: $signingAlgo (expected $SIGNING_ALGO_ECDSA)")
        }

        val responseModel = attestation["model"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
        if (!responseModel.isNullOrBlank() && !responseModel.equals(expectedModelId, ignoreCase = true)) {
            error("Venice TEE attestation model mismatch: expected $expectedModelId, got $responseModel")
        }

        // NEAR AI returns `signing_key`; Phala Network returns `signing_public_key`
        val rawModelPubKey = attestation["signing_key"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: attestation["signing_public_key"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: error("Venice TEE attestation did not include a signing public key")
        val normalizedPubKey = normalizeModelPublicKey(rawModelPubKey)
        val normalizedPubBytes = normalizedPubKey.hexToByteArray()
        val parsedModelPubKey = Secp256k1.parsePublicKey(normalizedPubBytes)

        val derivedAddrBytes = Keccak256.ethereumAddressFromUncompressedPubKey(normalizedPubBytes)
        val derivedAddrHex = "0x${derivedAddrBytes.toLowerHex()}"

        val reportedAddrRaw = attestation["signing_address"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
        if (reportedAddrRaw != null) {
            val cleanAddr = reportedAddrRaw.removePrefix("0x").removePrefix("0X")
            if (cleanAddr.length != 40 || !cleanAddr.all(::isHexChar)) {
                error("Venice TEE attestation contains invalid signing_address format")
            }
            val reportedAddrBytes = cleanAddr.hexToByteArray()
            if (!constantTimeEquals(reportedAddrBytes, derivedAddrBytes)) {
                error("Venice TEE attestation signing_address does not match signing public key")
            }
        }

        val nvidiaObj = attestation["nvidia_payload"]?.jsonObjectOrNull
        val nvidiaNonce = nvidiaObj?.get("nonce")?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
        if (nvidiaNonce != null) {
            val nvNonceBytes = runCatching { nvidiaNonce.hexToByteArray() }.getOrNull()
            if (nvNonceBytes == null || !constantTimeEquals(nvNonceBytes, expectedNonceBytes)) {
                error("Venice TEE nvidia_payload nonce mismatch")
            }
        }

        val intelQuoteRaw = attestation["intel_quote"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
        if (intelQuoteRaw != null) {
            verifyTdxQuoteBody(
                intelQuoteRaw = intelQuoteRaw,
                expectedNonceBytes = expectedNonceBytes,
                expectedNonceHex = cleanExpectedNonce,
                derivedAddrBytes = derivedAddrBytes,
                attestation = attestation,
            )
        }

        return VerifiedAttestation(
            modelPublicKeyHex = normalizedPubKey,
            parsedModelPublicKey = parsedModelPubKey,
            signingAddress = derivedAddrHex,
            teeProvider = attestation["tee_provider"]?.jsonPrimitiveOrNull?.contentOrNull,
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    internal fun verifyTdxQuoteBody(
        intelQuoteRaw: String,
        expectedNonceBytes: ByteArray,
        expectedNonceHex: String,
        derivedAddrBytes: ByteArray,
        attestation: JsonObject,
    ) {
        val quoteBytes = decodeQuoteBytes(intelQuoteRaw)
        if (quoteBytes.size < TDX_V4_MIN_QUOTE_SIZE) {
            error("Venice TEE Intel TDX quote too short (${quoteBytes.size} bytes, expected >= $TDX_V4_MIN_QUOTE_SIZE)")
        }

        // Quote version (uint16 LE at offset 0) == 4 and TEE type (uint32 LE at offset 4) == 0x81 (TDX)
        val version = (quoteBytes[0].toInt() and 0xFF) or ((quoteBytes[1].toInt() and 0xFF) shl 8)
        val teeType = (quoteBytes[4].toInt() and 0xFF) or
            ((quoteBytes[5].toInt() and 0xFF) shl 8) or
            ((quoteBytes[6].toInt() and 0xFF) shl 16) or
            ((quoteBytes[7].toInt() and 0xFF) shl 24)
        if (version != 4 || teeType != 0x81) {
            error("Unsupported Venice TEE Intel quote header (version=$version, teeType=0x${teeType.toString(16)})")
        }

        // TD attributes bit 0 is TDX DEBUG mode — strictly reject debug enclaves
        val tdAttributesByte0 = quoteBytes[TDX_V4_TD_ATTRIBUTES_OFFSET].toInt() and 0xFF
        if ((tdAttributesByte0 and 0x01) != 0) {
            error("Venice TEE Intel TDX quote reports DEBUG mode enabled; refusing E2EE session")
        }

        val reportData = quoteBytes.copyOfRange(TDX_V4_REPORT_DATA_OFFSET, TDX_V4_REPORT_DATA_OFFSET + 64)
        val firstHalf = reportData.copyOfRange(0, 32)
        val secondHalf = reportData.copyOfRange(32, 64)

        val reportedReportDataHex = attestation["report_data"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
        if (reportedReportDataHex != null) {
            val cleanRd = reportedReportDataHex.removePrefix("0x").removePrefix("0X")
            if (cleanRd.length != 128 || !cleanRd.all(::isHexChar)) {
                error("Venice TEE attestation contains invalid report_data format")
            }
            if (!constantTimeEquals(cleanRd.hexToByteArray(), reportData)) {
                error("Venice TEE attestation report_data does not match Intel TDX quote REPORTDATA")
            }
        }

        // Phala ACI quotes bind report_data[0..31] = sha256(JCS({nonce, purpose, workload_id, workload_keyset_digest}))
        val workloadId = attestation["workload_id"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
        val keysetDigest = attestation["workload_keyset_digest"]?.jsonPrimitiveOrNull?.contentOrNull?.takeIf { it.isNotBlank() }
        val aciBound = if (workloadId != null && keysetDigest != null) {
            val jcsLower = buildAciReportDataJcs(expectedNonceHex.lowercase(), workloadId, keysetDigest)
            val jcsUpper = buildAciReportDataJcs(expectedNonceHex.uppercase(), workloadId, keysetDigest)
            val aciHashLower = VeniceCryptoPlatform.sha256(jcsLower.encodeToByteArray())
            val aciHashUpper = VeniceCryptoPlatform.sha256(jcsUpper.encodeToByteArray())
            constantTimeEquals(firstHalf, aciHashLower) || constantTimeEquals(firstHalf, aciHashUpper)
        } else {
            false
        }
        if (aciBound) return

        val nonceSha256 = VeniceCryptoPlatform.sha256(expectedNonceBytes)
        val nonceHexUtf8Sha256 = VeniceCryptoPlatform.sha256(expectedNonceHex.lowercase().encodeToByteArray())
        val nonceInFirst = constantTimeEquals(firstHalf, expectedNonceBytes) ||
            constantTimeEquals(firstHalf, nonceSha256) ||
            constantTimeEquals(firstHalf, nonceHexUtf8Sha256)
        val nonceInSecond = constantTimeEquals(secondHalf, expectedNonceBytes) ||
            constantTimeEquals(secondHalf, nonceSha256) ||
            constantTimeEquals(secondHalf, nonceHexUtf8Sha256)

        if (!nonceInFirst && !nonceInSecond) {
            error("Venice TEE Intel TDX quote REPORTDATA does not bind client nonce")
        }

        // The remaining 32-byte half must bind the attested signing address (ECDSA Ethereum address or TLS SPKI-bound hash)
        val rightPaddedAddr = ByteArray(32).also { derivedAddrBytes.copyInto(it, destinationOffset = 0) }
        val leftPaddedAddr = ByteArray(32).also { derivedAddrBytes.copyInto(it, destinationOffset = 12) }
        val tlsFingerprintHex = attestation["tls_cert_fingerprint"]?.jsonPrimitiveOrNull?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }
        val tlsBoundAddr = tlsFingerprintHex?.let { fpHex ->
            val cleanFp = fpHex.removePrefix("0x").removePrefix("0X")
            if (cleanFp.length == 64 && cleanFp.all(::isHexChar)) {
                VeniceCryptoPlatform.sha256(derivedAddrBytes + cleanFp.hexToByteArray())
            } else {
                null
            }
        }

        val addrHalf = if (nonceInSecond && !nonceInFirst) firstHalf else secondHalf
        val signerBound = constantTimeEquals(addrHalf, rightPaddedAddr) ||
            constantTimeEquals(addrHalf, leftPaddedAddr) ||
            (tlsBoundAddr != null && constantTimeEquals(addrHalf, tlsBoundAddr))

        if (!signerBound) {
            error("Venice TEE Intel TDX quote REPORTDATA does not bind attested signing address")
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decodeQuoteBytes(raw: String): ByteArray {
        val compact = buildString(raw.length) {
            for (ch in raw) {
                if (!ch.isWhitespace()) append(ch)
            }
        }
        val cleanHex = compact.removePrefix("0x").removePrefix("0X")
        if (cleanHex.length >= TDX_V4_MIN_QUOTE_SIZE * 2 &&
            cleanHex.length % 2 == 0 &&
            cleanHex.startsWith("0400") &&
            cleanHex.all(::isHexChar)
        ) {
            return cleanHex.hexToByteArray()
        }
        val standardB64 = compact.replace('-', '+').replace('_', '/').let { b64 ->
            val rem = b64.length % 4
            if (rem == 0) b64 else b64 + "=".repeat(4 - rem)
        }
        return runCatching { Base64.Default.decode(standardB64) }
            .getOrElse { error("Venice TEE intel_quote is neither valid Base64 nor valid hex TDX v4 quote") }
    }

    private fun buildAciReportDataJcs(nonceHex: String, workloadId: String, workloadKeysetDigest: String): String {
        val obj = buildJsonObject {
            put("nonce", nonceHex)
            put("purpose", "aci.report_data.v1")
            put("workload_id", workloadId)
            put("workload_keyset_digest", workloadKeysetDigest)
        }
        return obj.toString()
    }

    /**
     * Encrypts [plaintext] for the attested enclave using a fresh per-message ephemeral secp256k1 key pair:
     *   output = hex(ephemeralPubKey(65) || nonce(12) || aes256GcmCiphertextWithTag)
     */
    fun encryptMessage(plaintext: String, modelPublicKeyHex: String): String {
        val parsedModelKey = Secp256k1.parsePublicKey(normalizeModelPublicKey(modelPublicKeyHex).hexToByteArray())
        return encryptMessage(plaintext, parsedModelKey)
    }

    /**
     * Encrypts [plaintext] using a pre-validated [Secp256k1.ParsedPublicKey] to avoid re-parsing
     * and re-validating curve membership for every message in a conversation.
     */
    fun encryptMessage(plaintext: String, modelPublicKey: Secp256k1.ParsedPublicKey): String {
        val ephemeral = Secp256k1.generateKeyPair()
        val sharedSecret = Secp256k1.ecdh(ephemeral.privateKey, modelPublicKey)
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
        return value.all(::isHexChar)
    }

    /**
     * Encrypts every message's content in an OpenAI chat-completions `messages` array.
     * Fails closed if any multimodal non-text part or plaintext `tool_calls` array is present.
     */
    fun encryptMessagesArray(messages: JsonArray, modelPublicKeyHex: String): JsonArray {
        val parsedModelKey = Secp256k1.parsePublicKey(normalizeModelPublicKey(modelPublicKeyHex).hexToByteArray())
        return encryptMessagesArray(messages, parsedModelKey)
    }

    fun encryptMessagesArray(messages: JsonArray, modelPublicKey: Secp256k1.ParsedPublicKey): JsonArray {
        return buildJsonArray {
            messages.forEach { element ->
                val obj = element.jsonObjectOrNull
                    ?: error("Invalid non-object message element in Venice E2EE payload")
                add(encryptMessageObject(obj, modelPublicKey))
            }
        }
    }

    private fun encryptMessageObject(
        messageObj: JsonObject,
        modelPublicKey: Secp256k1.ParsedPublicKey,
    ): JsonObject {
        val toolCalls = messageObj["tool_calls"]
        if (toolCalls != null && toolCalls !is JsonNull) {
            val nonEmpty = toolCalls.jsonArrayOrNull?.isNotEmpty() ?: true
            if (nonEmpty) {
                error("Plaintext tool_calls cannot be sent over Venice E2EE; fold tool history into encrypted messages first")
            }
        }

        val content = messageObj["content"]
        return buildJsonObject {
            messageObj.forEach { (key, value) ->
                when (key) {
                    "content" -> put("content", encryptContentElement(value, modelPublicKey))
                    "reasoning_content" -> {
                        val reasoning = value.jsonPrimitiveOrNull?.contentOrNull
                        if (!reasoning.isNullOrEmpty()) {
                            put("reasoning_content", encryptMessage(reasoning, modelPublicKey))
                        }
                    }
                    "tool_calls", "cache_control" -> Unit // Never emit plaintext tool structures or cache metadata
                    else -> put(key, value)
                }
            }
            if (content == null) {
                put("content", encryptMessage("", modelPublicKey))
            }
        }
    }

    private fun encryptContentElement(
        content: JsonElement,
        modelPublicKey: Secp256k1.ParsedPublicKey,
    ): JsonElement {
        return when (content) {
            is JsonPrimitive -> JsonPrimitive(encryptMessage(content.contentOrNull.orEmpty(), modelPublicKey))
            is JsonNull -> JsonPrimitive(encryptMessage("", modelPublicKey))
            is JsonArray -> {
                val combinedText = if (content.isEmpty()) {
                    ""
                } else {
                    content.joinToString("\n") { part ->
                        val partObj = part.jsonObjectOrNull
                            ?: throw IllegalArgumentException("Unsupported non-object content part in Venice E2EE message")
                        val partType = partObj["type"]?.jsonPrimitiveOrNull?.contentOrNull
                        if (partType != "text") {
                            throw IllegalArgumentException(
                                "Venice E2EE models only support encrypted text messages; remove image, audio, or file attachments to keep this conversation end-to-end encrypted."
                            )
                        }
                        partObj["text"]?.jsonPrimitiveOrNull?.contentOrNull.orEmpty()
                    }
                }
                JsonPrimitive(encryptMessage(combinedText, modelPublicKey))
            }
            else -> throw IllegalArgumentException("Unsupported message content type in Venice E2EE mode")
        }
    }

    fun buildE2EEHeaders(clientPublicKeyHex: String, modelPublicKeyHex: String): Map<String, String> = mapOf(
        HEADER_CLIENT_PUB_KEY to clientPublicKeyHex,
        HEADER_MODEL_PUB_KEY to modelPublicKeyHex,
        HEADER_SIGNING_ALGO to SIGNING_ALGO_ECDSA,
    )

    private fun isHexChar(c: Char): Boolean =
        (c in '0'..'9') || (c in 'a'..'f') || (c in 'A'..'F')
}
