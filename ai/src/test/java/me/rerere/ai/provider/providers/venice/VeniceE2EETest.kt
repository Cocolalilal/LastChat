package me.rerere.ai.provider.providers.venice

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class VeniceE2EETest {
    companion object {
        // Cross-language test vectors generated with Python cryptography (Venice official reference stack)
        private const val CLIENT_PRIV = "1111111111111111111111111111111111111111111111111111111111111111"
        private const val CLIENT_PUB =
            "044f355bdcb7cc0af728ef3cceb9615d90684bb5b2ca5f859ab0f0b704075871aa385b6b1b8ead809ca67454d9683fcf2ba03456d6fe2c4abe2b07f0fbdbb2f1c1"
        private const val SERVER_PRIV = "2222222222222222222222222222222222222222222222222222222222222222"
        private const val SERVER_PUB =
            "04466d7fcae563e5cb09a0d1870bb580344804617879a14949cf22285f1bae3f276728176c3c6431f8eeda4538dc37c865e2784f3a9e77d044f33e407797e1278a"
        private const val EXPECTED_SHARED = "77e0510d5042e2f5e9e59c977b81eeed590cf7d20c1c51da451a8eaa9fdc45ff"
        private const val EXPECTED_AES_KEY = "41d8f5155ed5844867b9244accfb74b0dd6baa897e300a70e94a823032f9131f"
        private const val PYTHON_CHUNK_HEX =
            "04466d7fcae563e5cb09a0d1870bb580344804617879a14949cf22285f1bae3f276728176c3c6431f8eeda4538dc37c865e2784f3a9e77d044f33e407797e1278a" +
                "0102030405060708090a0b0c" +
                "130742d953cf71d5177e5b9206e97f5055d6c0981f79bf8269e4b8e9359fc90f4d89d08ac0da0968ff252b76bd94"
    }

    @Test
    fun secp256k1PublicKeyAndEcdhMatchPythonCryptographyVectors() {
        val clientPub = Secp256k1.publicKeyFromPrivate(CLIENT_PRIV.hexToByteArray())
        val serverPub = Secp256k1.publicKeyFromPrivate(SERVER_PRIV.hexToByteArray())
        assertEquals(CLIENT_PUB, clientPub.toLowerHex())
        assertEquals(SERVER_PUB, serverPub.toLowerHex())

        val sharedClient = Secp256k1.ecdh(CLIENT_PRIV.hexToByteArray(), serverPub)
        val sharedServer = Secp256k1.ecdh(SERVER_PRIV.hexToByteArray(), clientPub)
        assertEquals(EXPECTED_SHARED, sharedClient.toLowerHex())
        assertEquals(EXPECTED_SHARED, sharedServer.toLowerHex())

        val aesKey = VeniceE2EE.hkdfSha256(sharedClient)
        assertEquals(EXPECTED_AES_KEY, aesKey.toLowerHex())
    }

    @Test
    fun decryptsCiphertextProducedByPythonVeniceReference() {
        assertTrue(VeniceE2EE.isHexEncrypted(PYTHON_CHUNK_HEX))
        val plaintext = VeniceE2EE.decryptChunk(PYTHON_CHUNK_HEX, CLIENT_PRIV.hexToByteArray())
        assertEquals("Hello from Venice TEE enclave!", plaintext)
    }

    @Test
    fun roundTripsEncryptAndDecryptIncludingUnicodeAndEmptyString() {
        val serverPair = Secp256k1.generateKeyPair()
        try {
            for (sample in listOf("", "What is 2+2?", "Encrypted UTF-8: こんにちは 🔐🚀")) {
                val cipherHex = VeniceE2EE.encryptMessage(sample, serverPair.publicKeyHex)
                assertTrue("Expected valid encrypted hex for '$sample'", VeniceE2EE.isHexEncrypted(cipherHex))
                val decrypted = VeniceE2EE.decryptChunk(cipherHex, serverPair.privateKey)
                assertEquals(sample, decrypted)
            }
        } finally {
            serverPair.zeroize()
        }
    }

    @Test
    fun verifyAttestationSupportsNearAndPhalaFormatsAndRejectsInvalidEvidence() {
        val nonce = "a".repeat(64)

        // NEAR AI uses signing_key
        val nearJson = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("model", "e2ee-glm-5-3-flash")
            put("tee_provider", "near-ai")
            put("signing_key", SERVER_PUB)
        }
        val nearVerified = VeniceE2EE.verifyAttestation(nearJson, "e2ee-glm-5-3-flash", nonce)
        assertEquals(SERVER_PUB, nearVerified.modelPublicKeyHex)
        assertEquals("near-ai", nearVerified.teeProvider)

        // Phala Network uses signing_public_key (even without 04 prefix)
        val phalaJson = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("model", "e2ee-glm-5-3-p")
            put("tee_provider", "phala")
            put("signing_public_key", SERVER_PUB.removePrefix("04"))
        }
        val phalaVerified = VeniceE2EE.verifyAttestation(phalaJson, "e2ee-glm-5-3-p", nonce)
        assertEquals(SERVER_PUB, phalaVerified.modelPublicKeyHex)

        // Nonce mismatch must fail
        try {
            VeniceE2EE.verifyAttestation(nearJson, "e2ee-glm-5-3-flash", "b".repeat(64))
            fail("Expected nonce mismatch failure")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("nonce", ignoreCase = true))
        }

        // Unverified attestation must fail
        val unverifiedJson = buildJsonObject {
            put("verified", false)
            put("nonce", nonce)
            put("signing_key", SERVER_PUB)
        }
        try {
            VeniceE2EE.verifyAttestation(unverifiedJson, "e2ee-glm-5-3-flash", nonce)
            fail("Expected unverified attestation failure")
        } catch (_: IllegalStateException) {
            // expected
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun verifyAttestationRejectsTdxDebugEnclaveQuote() {
        val nonce = "c".repeat(64)
        val quote = ByteArray(700)
        // Quote version 4 (LE) at offset 0..1
        quote[0] = 4
        quote[1] = 0
        // TEE type 0x81 (TDX, LE) at offset 4..7
        quote[4] = 0x81.toByte()
        // Set DEBUG bit (bit 0) in td_attributes at offset 48 + 120 = 168
        quote[168] = 0x01

        val attestation = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("model", "e2ee-glm-5-3-flash")
            put("signing_key", SERVER_PUB)
            put("intel_quote", Base64.Default.encode(quote))
        }
        try {
            VeniceE2EE.verifyAttestation(attestation, "e2ee-glm-5-3-flash", nonce)
            fail("Expected TDX debug mode rejection")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("DEBUG", ignoreCase = true))
        }
    }

    @Test
    fun encryptedToolCallingFoldsMessagesAndParsesSplitStreamChunks() {
        val weatherTool = Tool(
            name = "get_weather",
            description = "Fetch current weather for a city",
            parameters = {
                InputSchema.Obj(
                    properties = buildJsonObject {
                        put("city", buildJsonObject { put("type", "string") })
                    },
                    required = listOf("city"),
                )
            },
            execute = { JsonPrimitive("sunny") },
        )

        val folded = E2EEToolCalling.foldMessagesWithTools(
            messages = listOf(
                UIMessage.user("What is the weather in Tokyo?"),
                UIMessage(
                    role = MessageRole.ASSISTANT,
                    parts = listOf(UIMessagePart.ToolCall("call_1", "get_weather", "{\"city\":\"Tokyo\"}")),
                ),
                UIMessage(
                    role = MessageRole.TOOL,
                    parts = listOf(UIMessagePart.ToolResult("call_1", "get_weather", JsonPrimitive("{}"), JsonPrimitive("22C"))),
                ),
            ),
            tools = listOf(weatherTool),
        )
        assertEquals(MessageRole.SYSTEM, folded.first().role)
        assertTrue(folded.none { it.role == MessageRole.TOOL })
        assertTrue(folded.all { it.parts.none { p -> p is UIMessagePart.ToolCall } })

        val parser = E2EEToolCalling.StreamParser(listOf(weatherTool))
        val out1 = parser.push("Checking weather... <tool_")
        assertEquals("Checking weather... ", out1.text)
        assertTrue(out1.toolCalls.isEmpty())

        val out2 = parser.push("call>{\"name\":\"get_weather\",\"arguments\":{\"city\":\"Venice\"}}</tool_call> Done!")
        assertEquals(" Done!", out2.text)
        assertEquals(1, out2.toolCalls.size)
        assertEquals("get_weather", out2.toolCalls[0].toolName)
        assertEquals("{\"city\":\"Venice\"}", out2.toolCalls[0].arguments)
        assertTrue(parser.sawToolCall)
        assertFalse(parser.flush().text.isNotEmpty())
    }
}
