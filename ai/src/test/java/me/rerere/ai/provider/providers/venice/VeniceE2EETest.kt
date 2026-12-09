package me.rerere.ai.provider.providers.venice

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.measureTime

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
        private val GENERATOR_PUB =
            "0479be667ef9dcbbac55a06295ce870b07029bfcdb2dce28d959f2815b16f81798483ada7726a3c4655da4fbfc0e1108a8fd17b448a68554199c47d08ffb10d4b8"
    }

    @Test
    fun keccak256MatchesStandardAndEthereumVectors() {
        assertEquals(
            "c5d2460186f7233c927e7db2dcc703c0e500b653ca82273b7bfad8045d85a470",
            Keccak256.digest(ByteArray(0)).toLowerHex(),
        )
        assertEquals(
            "4e03657aea45a94fc7d47ba826c8d667c0d1e6e33a64a036ec44f58fa12d6c45",
            Keccak256.digest("abc".encodeToByteArray()).toLowerHex(),
        )
        // Well-known Ethereum address for secp256k1 private key = 1
        val privOne = ByteArray(32).apply { this[31] = 1 }
        val pubOne = Secp256k1.publicKeyFromPrivate(privOne)
        val addrOne = Keccak256.ethereumAddressFromUncompressedPubKey(pubOne).toLowerHex()
        assertEquals("7e5f4552091a69125d5dfcb7b8c2659029395bdf", addrOne)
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
    fun secp256k1RandomizedEcdhCommutativityAndPerformanceBenchmark() {
        val generatorParsed = Secp256k1.parsePublicKey(GENERATOR_PUB.hexToByteArray())
        // Verify commutativity across 35 fresh random keypairs
        repeat(35) {
            val a = Secp256k1.generateKeyPair()
            val b = Secp256k1.generateKeyPair()
            try {
                // Fixed-base keygen matches variable-base multiplication against G
                val aFromVar = Secp256k1.ecdh(a.privateKey, generatorParsed)
                assertEquals(a.publicKeyHex.substring(2, 66), aFromVar.toLowerHex())

                // ECDH symmetry: a*B == b*A
                val s1 = Secp256k1.ecdh(a.privateKey, b.publicKeyUncompressed)
                val s2 = Secp256k1.ecdh(b.privateKey, a.publicKeyUncompressed)
                assertEquals(s1.toLowerHex(), s2.toLowerHex())

                // Redacted toString never leaks privateKey bytes
                assertFalse(a.toString().contains(a.privateKey.toLowerHex()))
                assertTrue(a.toString().contains("[REDACTED]"))
            } finally {
                a.zeroize()
                b.zeroize()
            }
        }

        // Warmup JIT & generator tables, then benchmark 100 variable-base ECDH ops (simulating 100 SSE tokens)
        val peerPair = Secp256k1.generateKeyPair()
        val clientPair = Secp256k1.generateKeyPair()
        try {
            val parsedPeer = Secp256k1.parsePublicKey(peerPair.publicKeyUncompressed)
            repeat(10) { Secp256k1.ecdh(clientPair.privateKey, parsedPeer) }
            val elapsed = measureTime {
                repeat(100) {
                    Secp256k1.ecdh(clientPair.privateKey, parsedPeer)
                }
            }
            val perOpMs = elapsed.inWholeMicroseconds / 100_000.0
            println("Secp256k1 benchmark: 100 variable-base ECDH ops took $elapsed (${perOpMs} ms/op)")
            assertTrue("Expected fast secp256k1 ECDH (< 500ms for 100 ops, got $elapsed)", elapsed.inWholeMilliseconds < 500)
        } finally {
            peerPair.zeroize()
            clientPair.zeroize()
        }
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
    fun verifyAttestationSupportsNearAndPhalaFormatsAndFailsClosed() {
        val nonce = "a".repeat(64)
        val expectedAddr = "0x" + Keccak256.ethereumAddressFromUncompressedPubKey(SERVER_PUB.hexToByteArray()).toLowerHex()

        // NEAR AI uses signing_key + signing_address
        val nearJson = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("signing_algo", "ecdsa")
            put("model", "e2ee-glm-5-3-flash")
            put("tee_provider", "near-ai")
            put("signing_key", SERVER_PUB)
            put("signing_address", expectedAddr)
        }
        val nearVerified = VeniceE2EE.verifyAttestation(nearJson, "e2ee-glm-5-3-flash", nonce)
        assertEquals(SERVER_PUB, nearVerified.modelPublicKeyHex)
        assertEquals(expectedAddr, nearVerified.signingAddress)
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

        // Missing nonce MUST fail closed
        val missingNonce = buildJsonObject {
            put("verified", true)
            put("model", "e2ee-glm-5-3-flash")
            put("signing_key", SERVER_PUB)
        }
        expectIllegalState("missing nonce") {
            VeniceE2EE.verifyAttestation(missingNonce, "e2ee-glm-5-3-flash", nonce)
        }

        // Nonce mismatch MUST fail closed
        expectIllegalState("nonce") {
            VeniceE2EE.verifyAttestation(nearJson, "e2ee-glm-5-3-flash", "b".repeat(64))
        }

        // signing_address mismatch MUST fail closed
        val wrongAddr = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("model", "e2ee-glm-5-3-flash")
            put("signing_key", SERVER_PUB)
            put("signing_address", "0x0000000000000000000000000000000000000001")
        }
        expectIllegalState("signing_address") {
            VeniceE2EE.verifyAttestation(wrongAddr, "e2ee-glm-5-3-flash", nonce)
        }

        // Unsupported signing_algo MUST fail closed
        val badAlgo = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("signing_algo", "ed25519")
            put("signing_key", SERVER_PUB)
        }
        expectIllegalState("signing algorithm") {
            VeniceE2EE.verifyAttestation(badAlgo, "e2ee-glm-5-3-flash", nonce)
        }

        // Unverified attestation MUST fail closed
        val unverifiedJson = buildJsonObject {
            put("verified", false)
            put("nonce", nonce)
            put("signing_key", SERVER_PUB)
        }
        expectIllegalState("verified") {
            VeniceE2EE.verifyAttestation(unverifiedJson, "e2ee-glm-5-3-flash", nonce)
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun verifyAttestationValidatesTdxQuoteBindingsAndFailsClosedOnTamperedOrDebugQuotes() {
        val nonce = "c".repeat(64)
        val addrBytes = Keccak256.ethereumAddressFromUncompressedPubKey(SERVER_PUB.hexToByteArray())

        // Valid NEAR TDX v4 quote: REPORTDATA[0..20) = signing_address, REPORTDATA[32..64) = nonce
        val validQuote = buildTdxV4Quote(
            debug = false,
            firstHalf = ByteArray(32).also { addrBytes.copyInto(it, 0) },
            secondHalf = nonce.hexToByteArray(),
        )
        val validAttest = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("model", "e2ee-glm-5-3-flash")
            put("signing_key", SERVER_PUB)
            put("intel_quote", Base64.Default.encode(validQuote))
        }
        val verified = VeniceE2EE.verifyAttestation(validAttest, "e2ee-glm-5-3-flash", nonce)
        assertEquals(SERVER_PUB, verified.modelPublicKeyHex)

        // Valid Phala ACI JCS quote
        val wid = "sha256:workload123"
        val wkd = "sha256:keyset456"
        val jcs = """{"nonce":"$nonce","purpose":"aci.report_data.v1","workload_id":"$wid","workload_keyset_digest":"$wkd"}"""
        val aciQuote = buildTdxV4Quote(
            debug = false,
            firstHalf = VeniceCryptoPlatform.sha256(jcs.encodeToByteArray()),
            secondHalf = ByteArray(32),
        )
        val aciAttest = buildJsonObject {
            put("verified", true)
            put("nonce", nonce)
            put("model", "e2ee-glm-5-3-p")
            put("signing_public_key", SERVER_PUB)
            put("workload_id", wid)
            put("workload_keyset_digest", wkd)
            put("intel_quote", Base64.Default.encode(aciQuote))
        }
        assertEquals(SERVER_PUB, VeniceE2EE.verifyAttestation(aciAttest, "e2ee-glm-5-3-p", nonce).modelPublicKeyHex)

        // DEBUG enclave MUST fail closed
        val debugQuote = buildTdxV4Quote(
            debug = true,
            firstHalf = ByteArray(32).also { addrBytes.copyInto(it, 0) },
            secondHalf = nonce.hexToByteArray(),
        )
        expectIllegalState("DEBUG") {
            VeniceE2EE.verifyAttestation(
                buildJsonObject {
                    put("verified", true)
                    put("nonce", nonce)
                    put("signing_key", SERVER_PUB)
                    put("intel_quote", Base64.Default.encode(debugQuote))
                },
                "e2ee-glm-5-3-flash",
                nonce,
            )
        }

        // Wrong nonce in REPORTDATA MUST fail closed
        val wrongNonceQuote = buildTdxV4Quote(
            debug = false,
            firstHalf = ByteArray(32).also { addrBytes.copyInto(it, 0) },
            secondHalf = "d".repeat(64).hexToByteArray(),
        )
        expectIllegalState("REPORTDATA") {
            VeniceE2EE.verifyAttestation(
                buildJsonObject {
                    put("verified", true)
                    put("nonce", nonce)
                    put("signing_key", SERVER_PUB)
                    put("intel_quote", Base64.Default.encode(wrongNonceQuote))
                },
                "e2ee-glm-5-3-flash",
                nonce,
            )
        }

        // Wrong signing address in REPORTDATA MUST fail closed
        val wrongSignerQuote = buildTdxV4Quote(
            debug = false,
            firstHalf = ByteArray(32) { 0x42 },
            secondHalf = nonce.hexToByteArray(),
        )
        expectIllegalState("signing address") {
            VeniceE2EE.verifyAttestation(
                buildJsonObject {
                    put("verified", true)
                    put("nonce", nonce)
                    put("signing_key", SERVER_PUB)
                    put("intel_quote", Base64.Default.encode(wrongSignerQuote))
                },
                "e2ee-glm-5-3-flash",
                nonce,
            )
        }

        // Truncated or corrupt intel_quote MUST fail closed (never fail open)
        expectIllegalState("short") {
            VeniceE2EE.verifyAttestation(
                buildJsonObject {
                    put("verified", true)
                    put("nonce", nonce)
                    put("signing_key", SERVER_PUB)
                    put("intel_quote", Base64.Default.encode(ByteArray(32)))
                },
                "e2ee-glm-5-3-flash",
                nonce,
            )
        }
        expectIllegalState("neither valid") {
            VeniceE2EE.verifyAttestation(
                buildJsonObject {
                    put("verified", true)
                    put("nonce", nonce)
                    put("signing_key", SERVER_PUB)
                    put("intel_quote", "not!valid!evidence!")
                },
                "e2ee-glm-5-3-flash",
                nonce,
            )
        }
    }

    @Test
    fun encryptMessagesArrayRejectsMultimodalPlaintextAndToolCallsWhileCollapsingTextParts() {
        val serverPair = Secp256k1.generateKeyPair()
        try {
            // Text-only array collapses to single ciphertext string
            val textOnly = buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        add(buildJsonObject { put("type", "text"); put("text", "Part A") })
                        add(buildJsonObject { put("type", "text"); put("text", "Part B") })
                    })
                })
            }
            val encrypted = VeniceE2EE.encryptMessagesArray(textOnly, serverPair.publicKeyHex)
            val contentHex = encrypted[0].jsonObjectOrNull!!["content"]!!.jsonPrimitiveOrNull!!.contentOrNull!!
            assertTrue(VeniceE2EE.isHexEncrypted(contentHex))
            assertEquals("Part A\nPart B", VeniceE2EE.decryptChunk(contentHex, serverPair.privateKey))

            // image_url part MUST be rejected (never leaked in plaintext)
            val withImage = buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        add(buildJsonObject { put("type", "text"); put("text", "Look:") })
                        add(buildJsonObject {
                            put("type", "image_url")
                            put("image_url", buildJsonObject { put("url", "data:image/png;base64,AAAA") })
                        })
                    })
                })
            }
            try {
                VeniceE2EE.encryptMessagesArray(withImage, serverPair.publicKeyHex)
                fail("Expected IllegalArgumentException for image_url in E2EE mode")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message.orEmpty().contains("text", ignoreCase = true))
            }

            // Plaintext tool_calls array MUST be rejected
            val withToolCalls = buildJsonArray {
                add(buildJsonObject {
                    put("role", "assistant")
                    put("content", "")
                    put("tool_calls", buildJsonArray {
                        add(buildJsonObject { put("id", "call_1") })
                    })
                })
            }
            expectIllegalState("tool_calls") {
                VeniceE2EE.encryptMessagesArray(withToolCalls, serverPair.publicKeyHex)
            }
        } finally {
            serverPair.zeroize()
        }
    }

    @Test
    fun encryptedToolCallingFoldsMessagesAndParsesSplitAndChainedChunks() {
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

        val historyMessages = listOf(
            UIMessage.user("What is the weather in Tokyo?"),
            UIMessage(
                role = MessageRole.ASSISTANT,
                parts = listOf(UIMessagePart.ToolCall("call_1", "get_weather", "{\"city\":\"Tokyo\"}")),
            ),
            UIMessage(
                role = MessageRole.TOOL,
                parts = listOf(UIMessagePart.ToolResult("call_1", "get_weather", JsonPrimitive("{}"), JsonPrimitive("22C"))),
            ),
        )

        val folded = E2EEToolCalling.foldMessagesWithTools(
            messages = historyMessages,
            tools = listOf(weatherTool),
        )
        assertEquals(MessageRole.SYSTEM, folded.first().role)
        assertTrue(folded.none { it.role == MessageRole.TOOL })
        assertTrue(folded.all { it.parts.none { p -> p is UIMessagePart.ToolCall } })

        // Even with empty active tools list, prior tool calls/results must still be folded so no plaintext tool_calls leak
        val foldedNoActiveTools = E2EEToolCalling.foldMessagesWithTools(
            messages = historyMessages,
            tools = emptyList(),
        )
        assertEquals(MessageRole.USER, foldedNoActiveTools.first().role) // no extra system prompt injected
        assertTrue(foldedNoActiveTools.none { it.role == MessageRole.TOOL })
        assertTrue(foldedNoActiveTools.all { it.parts.none { p -> p is UIMessagePart.ToolCall } })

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

        // Chained <tool_call> blocks without closing intermediate tag (GLM parallel calls)
        val chainedParser = E2EEToolCalling.StreamParser(listOf(weatherTool))
        val chainedOut = chainedParser.push(
            "<tool_call>{\"name\":\"get_weather\",\"arguments\":{\"city\":\"Rome\"}}<tool_call>{\"name\":\"get_weather\",\"arguments\":{\"city\":\"Milan\"}}</tool_call>"
        )
        val tail = chainedParser.flush()
        val allChained = chainedOut.toolCalls + tail.toolCalls
        assertEquals(2, allChained.size)
        assertEquals("{\"city\":\"Rome\"}", allChained[0].arguments)
        assertEquals("{\"city\":\"Milan\"}", allChained[1].arguments)
    }

    private fun buildTdxV4Quote(debug: Boolean, firstHalf: ByteArray, secondHalf: ByteArray): ByteArray {
        val quote = ByteArray(700)
        quote[0] = 4
        quote[1] = 0
        quote[4] = 0x81.toByte()
        if (debug) quote[168] = 0x01
        firstHalf.copyInto(quote, destinationOffset = 568)
        secondHalf.copyInto(quote, destinationOffset = 600)
        return quote
    }

    private inline fun expectIllegalState(expectedSubstring: String, block: () -> Unit) {
        try {
            block()
            fail("Expected IllegalStateException containing '$expectedSubstring'")
        } catch (e: IllegalStateException) {
            assertTrue(
                "Expected error mentioning '$expectedSubstring', got '${e.message}'",
                e.message.orEmpty().contains(expectedSubstring, ignoreCase = true),
            )
        }
    }
}
