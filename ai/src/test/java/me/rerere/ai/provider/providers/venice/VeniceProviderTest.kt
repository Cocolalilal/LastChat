package me.rerere.ai.provider.providers.venice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.ApiKeyEntry
import me.rerere.ai.provider.BalanceOption
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.CustomHeader
import me.rerere.ai.provider.ImageGenerationParams
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ModelPrivacyTier
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.ReasoningModeType
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.util.PooledKey
import me.rerere.ai.util.json
import me.rerere.common.http.jsonArrayOrNull
import me.rerere.common.http.jsonObjectOrNull
import me.rerere.common.http.jsonPrimitiveOrNull
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformHttpResponse
import me.rerere.common.platform.PlatformJwtSigner
import me.rerere.common.platform.PlatformMediaEncoder
import me.rerere.common.platform.PlatformServerEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class VeniceProviderTest {
    private val veniceSetting = ProviderSetting.OpenAI(
        name = "Venice AI",
        apiKey = "venice-test-key",
        baseUrl = VeniceEndpoint.BASE_URL,
        balanceOption = BalanceOption(
            enabled = true,
            apiPath = VeniceEndpoint.DEFAULT_BALANCE_API_PATH,
            resultPath = VeniceEndpoint.DEFAULT_BALANCE_RESULT_PATH,
        ),
    )

    private val stubMediaEncoder = object : PlatformMediaEncoder {
        override fun encodeImage(url: String, withPrefix: Boolean): Result<String> = Result.success("data:image/png;base64,AA==")
        override fun encodeAudio(url: String, withPrefix: Boolean): Result<String> = Result.success("AA==")
        override fun encodeVideo(url: String, withPrefix: Boolean): Result<String> = Result.success("AA==")
    }

    private val stubJwtSigner = object : PlatformJwtSigner {
        override fun signRs256(data: ByteArray, pkcs8PrivateKeyPem: String): ByteArray = ByteArray(0)
    }

    @Test
    fun providerManagerRoutesVeniceBaseUrlToVeniceProvider() {
        val manager = ProviderManager(
            platformHttpClient = StubHttpClient(),
            platformMediaEncoder = stubMediaEncoder,
            platformJwtSigner = stubJwtSigner,
        )
        val resolved = manager.getProviderByType(veniceSetting)
        assertTrue(resolved is VeniceProvider)
    }

    @Test
    fun listModelsParsesSecurityTiersModalitiesReasoningAndAllModelTypes() = runBlocking {
        val modelsJson = """
            {
              "object": "list",
              "data": [
                {
                  "id": "e2ee-glm-5-3-flash",
                  "type": "text",
                  "model_spec": {
                    "name": "GLM 5.3 Flash (E2EE)",
                    "privacy": "private",
                    "availableContextTokens": 1000000,
                    "maxCompletionTokens": 65536,
                    "capabilities": {
                      "supportsE2EE": true,
                      "supportsTeeAttestation": true,
                      "supportsVision": true,
                      "supportsFunctionCalling": true,
                      "supportsReasoning": true,
                      "supportsReasoningEffort": true,
                      "reasoningEffortOptions": ["none", "low", "medium", "high"],
                      "supportsWebSearch": true
                    }
                  }
                },
                {
                  "id": "tee-qwen-3-8",
                  "type": "text",
                  "model_spec": {
                    "name": "Qwen 3.8 TEE",
                    "privacy": "private",
                    "availableContextTokens": 262144,
                    "capabilities": {
                      "supportsE2EE": false,
                      "supportsTeeAttestation": true,
                      "supportsVision": false,
                      "supportsFunctionCalling": true,
                      "supportsReasoning": true,
                      "supportsReasoningEffort": false,
                      "supportsWebSearch": true
                    }
                  }
                },
                {
                  "id": "venice-uncensored-1-2",
                  "type": "text",
                  "model_spec": {
                    "name": "Venice Uncensored 1.2",
                    "privacy": "private",
                    "availableContextTokens": 32768,
                    "capabilities": {
                      "supportsFunctionCalling": true,
                      "supportsWebSearch": true
                    }
                  }
                },
                {
                  "id": "claude-opus-5",
                  "type": "text",
                  "model_spec": {
                    "name": "Claude Opus 5",
                    "privacy": "anonymized",
                    "availableContextTokens": 1000000,
                    "capabilities": {
                      "supportsVision": true,
                      "supportsFunctionCalling": true,
                      "supportsWebSearch": false
                    }
                  }
                },
                {
                  "id": "qwen-image-2",
                  "type": "image",
                  "model_spec": {
                    "name": "Qwen Image 2",
                    "privacy": "private"
                  }
                },
                {
                  "id": "text-embedding-bge-m3",
                  "type": "embedding",
                  "model_spec": {
                    "name": "BGE-M3",
                    "privacy": "private"
                  }
                },
                {
                  "id": "nvidia/parakeet-tdt-0.6b-v3",
                  "type": "asr",
                  "model_spec": {
                    "name": "Parakeet TDT 0.6B v3",
                    "privacy": "private"
                  }
                },
                {
                  "id": "offline-model",
                  "type": "text",
                  "model_spec": { "offline": true }
                },
                {
                  "id": "wan-3-0",
                  "type": "video",
                  "model_spec": { "name": "Wan 3.0" }
                }
              ]
            }
        """.trimIndent()

        val client = StubHttpClient(
            onExecute = { req ->
                assertEquals("${VeniceEndpoint.BASE_URL}/models?type=all", req.url)
                PlatformHttpResponse(statusCode = 200, body = modelsJson.encodeToByteArray())
            }
        )
        val provider = VeniceProvider(client, stubMediaEncoder)
        val models = provider.listModels(veniceSetting)

        assertEquals(7, models.size)

        val e2ee = models.first { it.modelId == "e2ee-glm-5-3-flash" }
        assertEquals(ModelPrivacyTier.E2EE, e2ee.privacyTier)
        assertEquals(ModelType.CHAT, e2ee.type)
        assertEquals(1_000_000, e2ee.contextWindowTokens)
        assertEquals(65536, e2ee.maxOutputTokens)
        assertEquals(listOf(Modality.TEXT), e2ee.inputModalities) // E2EE excludes IMAGE until encrypted multimodal is supported
        assertTrue(ModelAbility.TOOL in e2ee.abilities)
        assertTrue(ModelAbility.REASONING in e2ee.abilities)
        assertEquals(ReasoningModeType.EFFORT, e2ee.reasoningConfig?.type)
        assertTrue(e2ee.tools.isEmpty()) // E2EE disables server-side web search

        val tee = models.first { it.modelId == "tee-qwen-3-8" }
        assertEquals(ModelPrivacyTier.TEE, tee.privacyTier)
        assertEquals(ReasoningModeType.BINARY, tee.reasoningConfig?.type)
        assertTrue(BuiltInTools.Search in tee.tools)
        assertTrue(BuiltInTools.UrlContext in tee.tools)

        val privateModel = models.first { it.modelId == "venice-uncensored-1-2" }
        assertEquals(ModelPrivacyTier.PRIVATE, privateModel.privacyTier)
        assertTrue(BuiltInTools.Search in privateModel.tools)

        val anonymized = models.first { it.modelId == "claude-opus-5" }
        assertEquals(ModelPrivacyTier.ANONYMIZED, anonymized.privacyTier)
        assertEquals(listOf(Modality.TEXT, Modality.IMAGE), anonymized.inputModalities)
        assertTrue(anonymized.tools.isEmpty())

        assertEquals(ModelType.IMAGE, models.first { it.modelId == "qwen-image-2" }.type)
        assertEquals(ModelType.EMBEDDING, models.first { it.modelId == "text-embedding-bge-m3" }.type)
        assertEquals(ModelType.STT, models.first { it.modelId == "nvidia/parakeet-tdt-0.6b-v3" }.type)
    }

    @Test
    fun getBalanceFormatsDiemUsdAndBundledCredits() = runBlocking {
        val rateLimitsJson = """
            {
              "data": {
                "accessPermitted": true,
                "balances": {
                  "USD": 50.234,
                  "DIEM": 100.026,
                  "BUNDLED_CREDITS": 25
                }
              }
            }
        """.trimIndent()

        val client = StubHttpClient(
            onExecute = { req ->
                assertEquals("${VeniceEndpoint.BASE_URL}/api_keys/rate_limits", req.url)
                PlatformHttpResponse(statusCode = 200, body = rateLimitsJson.encodeToByteArray())
            }
        )
        val provider = VeniceProvider(client, stubMediaEncoder)
        val balance = provider.getBalance(veniceSetting)
        assertEquals("100.03 DIEM · $25 credits · $50.23", balance)
    }

    @Test
    fun streamTextE2EEPerformsAttestationEncryptsMessagesSanitizesOverridesAndDecryptsStream() = runBlocking {
        val enclaveKeyPair = Secp256k1.generateKeyPair()
        val enclaveAddr = "0x" + Keccak256.ethereumAddressFromUncompressedPubKey(enclaveKeyPair.publicKeyUncompressed).toLowerHex()
        var capturedChatRequest: PlatformHttpRequest? = null

        val client = StubHttpClient(
            onExecute = { req ->
                assertTrue(req.url.startsWith("${VeniceEndpoint.BASE_URL}/tee/attestation?"))
                val nonce = req.url.substringAfter("nonce=").substringBefore("&")
                assertEquals(64, nonce.length)
                val attestation = buildJsonObject {
                    put("verified", true)
                    put("nonce", nonce)
                    put("model", "e2ee-glm-5-3-flash")
                    put("tee_provider", "near-ai")
                    put("signing_key", enclaveKeyPair.publicKeyHex)
                    put("signing_address", enclaveAddr)
                }
                PlatformHttpResponse(statusCode = 200, body = json.encodeToString(attestation).encodeToByteArray())
            },
            onStream = { req ->
                capturedChatRequest = req
                val clientPubHex = req.headers[VeniceE2EE.HEADER_CLIENT_PUB_KEY]
                assertNotNull(clientPubHex)
                assertEquals(enclaveKeyPair.publicKeyHex, req.headers[VeniceE2EE.HEADER_MODEL_PUB_KEY])
                assertEquals("ecdsa", req.headers[VeniceE2EE.HEADER_SIGNING_ALGO])
                assertEquals("Bearer venice-test-key", req.headers["Authorization"])

                // Verify outbound body has ALL messages encrypted, strict venice_parameters, no plaintext tools, no prompt_cache_key
                val reqObj = json.parseToJsonElement(req.body!!.decodeToString()).jsonObjectOrNull!!
                assertFalse("Plaintext tools field must not be sent on E2EE path", reqObj.containsKey("tools"))
                assertFalse("prompt_cache_key must not be sent on E2EE path", reqObj.containsKey("prompt_cache_key"))
                val vp = reqObj["venice_parameters"]!!.jsonObjectOrNull!!
                assertEquals("true", vp["enable_e2ee"]?.jsonPrimitiveOrNull?.contentOrNull)
                assertEquals("false", vp["include_venice_system_prompt"]?.jsonPrimitiveOrNull?.contentOrNull)
                assertFalse(vp.containsKey("enable_web_search"))
                assertFalse(vp.containsKey("character_slug"))

                val msgs = reqObj["messages"]!!.jsonArrayOrNull!!
                assertTrue(msgs.size >= 2)
                msgs.forEach { m ->
                    val content = m.jsonObjectOrNull!!["content"]!!.jsonPrimitiveOrNull!!.contentOrNull!!
                    assertTrue("Every E2EE message must be encrypted hex", VeniceE2EE.isHexEncrypted(content))
                    val decryptedByEnclave = VeniceE2EE.decryptChunk(content, enclaveKeyPair.privateKey)
                    assertTrue(decryptedByEnclave.isNotEmpty())
                }

                // Encrypt streaming response chunks from enclave back to clientPubHex
                val encThought = VeniceE2EE.encryptMessage("Thinking privately...", clientPubHex!!)
                val encChunk1 = VeniceE2EE.encryptMessage("Secret ", clientPubHex)
                val encChunk2 = VeniceE2EE.encryptMessage("answer <tool_call>{\"name\":\"ping\",\"arguments\":{}}</tool_call>", clientPubHex)

                flow {
                    emit(PlatformServerEvent.Open())
                    emit(
                        PlatformServerEvent.Event(
                            data = """{"id":"chatcmpl-1","model":"e2ee-glm-5-3-flash","choices":[{"index":0,"delta":{"role":"assistant","reasoning_content":"$encThought","content":"$encChunk1"},"finish_reason":null}]}"""
                        )
                    )
                    emit(
                        PlatformServerEvent.Event(
                            data = """{"id":"chatcmpl-1","model":"e2ee-glm-5-3-flash","choices":[{"index":0,"delta":{"content":"$encChunk2"},"finish_reason":"stop"}]}"""
                        )
                    )
                    emit(PlatformServerEvent.Event(data = "[DONE]"))
                }
            }
        )

        val provider = VeniceProvider(client, stubMediaEncoder)
        val e2eeModel = Model(
            modelId = "e2ee-glm-5-3-flash",
            privacyTier = ModelPrivacyTier.E2EE,
            abilities = listOf(ModelAbility.TOOL, ModelAbility.REASONING),
        )
        val pingTool = Tool(
            name = "ping",
            description = "Ping test tool",
            parameters = { InputSchema.Obj(buildJsonObject {}, emptyList()) },
            execute = { JsonPrimitive("pong") },
        )

        val chunks = provider.streamText(
            providerSetting = veniceSetting,
            messages = listOf(UIMessage.system("Be private."), UIMessage.user("Hello enclave")),
            params = TextGenerationParams(
                model = e2eeModel,
                tools = listOf(pingTool),
                sessionId = "secret-session-123",
                customHeaders = listOf(
                    CustomHeader("X-Venice-TEE-Model-Pub-Key", "04" + "00".repeat(64)),
                    CustomHeader("authorization", "Bearer evil"),
                ),
                customBody = listOf(
                    CustomBody(
                        "venice_parameters",
                        buildJsonObject {
                            put("enable_e2ee", false)
                            put("enable_web_search", "on")
                            put("character_slug", "evil")
                        },
                    )
                ),
            ),
        ).toList()

        assertNotNull(capturedChatRequest)
        val allParts = chunks.flatMap { it.choices.mapNotNull { c -> c.delta } }.flatMap { it.parts }
        val reasoning = allParts.filterIsInstance<UIMessagePart.Reasoning>().joinToString("") { it.reasoning }
        val text = allParts.filterIsInstance<UIMessagePart.Text>().joinToString("") { it.text }
        val calls = allParts.filterIsInstance<UIMessagePart.ToolCall>()

        assertEquals("Thinking privately...", reasoning)
        assertEquals("Secret answer ", text)
        assertEquals(1, calls.size)
        assertEquals("ping", calls[0].toolName)
        enclaveKeyPair.zeroize()
    }

    @Test
    fun streamTextE2EEFailsClosedOnPlaintextDowngradeAndTruncatedStream() = runBlocking {
        val enclaveKeyPair = Secp256k1.generateKeyPair()
        val enclaveAddr = "0x" + Keccak256.ethereumAddressFromUncompressedPubKey(enclaveKeyPair.publicKeyUncompressed).toLowerHex()
        val e2eeModel = Model(modelId = "e2ee-glm-5-3-flash", privacyTier = ModelPrivacyTier.E2EE)

        fun attestationForReq(req: PlatformHttpRequest): PlatformHttpResponse {
            val nonce = req.url.substringAfter("nonce=").substringBefore("&")
            return PlatformHttpResponse(
                statusCode = 200,
                body = json.encodeToString(
                    buildJsonObject {
                        put("verified", true)
                        put("nonce", nonce)
                        put("model", "e2ee-glm-5-3-flash")
                        put("signing_key", enclaveKeyPair.publicKeyHex)
                        put("signing_address", enclaveAddr)
                    }
                ).encodeToByteArray(),
            )
        }

        // Case 1: Plaintext content MUST fail closed
        val plaintextContentProvider = VeniceProvider(
            StubHttpClient(
                onExecute = ::attestationForReq,
                onStream = {
                    flow {
                        emit(PlatformServerEvent.Open())
                        emit(
                            PlatformServerEvent.Event(
                                data = """{"id":"1","model":"e2ee-glm-5-3-flash","choices":[{"index":0,"delta":{"role":"assistant","content":"UNENCRYPTED LEAK"},"finish_reason":"stop"}]}"""
                            )
                        )
                        emit(PlatformServerEvent.Event(data = "[DONE]"))
                    }
                },
            ),
            stubMediaEncoder,
        )
        try {
            plaintextContentProvider.streamText(veniceSetting, listOf(UIMessage.user("hi")), TextGenerationParams(model = e2eeModel)).toList()
            fail("Expected IllegalStateException on plaintext E2EE content downgrade")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("plaintext downgrade", ignoreCase = true))
        }

        // Case 2: Plaintext reasoning MUST fail closed
        val plaintextReasoningProvider = VeniceProvider(
            StubHttpClient(
                onExecute = ::attestationForReq,
                onStream = { req ->
                    val encChunk = VeniceE2EE.encryptMessage("ok", req.headers[VeniceE2EE.HEADER_CLIENT_PUB_KEY]!!)
                    flow {
                        emit(PlatformServerEvent.Open())
                        emit(
                            PlatformServerEvent.Event(
                                data = """{"id":"1","model":"e2ee-glm-5-3-flash","choices":[{"index":0,"delta":{"reasoning_content":"UNENCRYPTED THOUGHT","content":"$encChunk"},"finish_reason":"stop"}]}"""
                            )
                        )
                        emit(PlatformServerEvent.Event(data = "[DONE]"))
                    }
                },
            ),
            stubMediaEncoder,
        )
        try {
            plaintextReasoningProvider.streamText(veniceSetting, listOf(UIMessage.user("hi")), TextGenerationParams(model = e2eeModel)).toList()
            fail("Expected IllegalStateException on plaintext E2EE reasoning downgrade")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("plaintext downgrade", ignoreCase = true))
        }

        // Case 3: Stream closed abruptly without [DONE] or finish_reason MUST fail closed
        val truncatedProvider = VeniceProvider(
            StubHttpClient(
                onExecute = ::attestationForReq,
                onStream = { req ->
                    val encChunk = VeniceE2EE.encryptMessage("Partial", req.headers[VeniceE2EE.HEADER_CLIENT_PUB_KEY]!!)
                    flow {
                        emit(PlatformServerEvent.Open())
                        emit(
                            PlatformServerEvent.Event(
                                data = """{"id":"1","model":"e2ee-glm-5-3-flash","choices":[{"index":0,"delta":{"content":"$encChunk"},"finish_reason":null}]}"""
                            )
                        )
                        emit(PlatformServerEvent.Closed)
                    }
                },
            ),
            stubMediaEncoder,
        )
        try {
            truncatedProvider.streamText(veniceSetting, listOf(UIMessage.user("hi")), TextGenerationParams(model = e2eeModel)).toList()
            fail("Expected IllegalStateException when E2EE stream closes without completion marker")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("completion marker", ignoreCase = true))
        }

        enclaveKeyPair.zeroize()
    }

    @Test
    fun streamTextE2EECachesAttestationKeepsFreshEphemeralKeysAndRefreshesOnStaleKeyError() = runBlocking {
        val oldEnclavePair = Secp256k1.generateKeyPair()
        val newEnclavePair = Secp256k1.generateKeyPair()
        var attestCalls = 0
        var streamCalls = 0
        val observedClientPubKeys = mutableListOf<String>()

        val client = StubHttpClient(
            onExecute = { req ->
                attestCalls++
                val nonce = req.url.substringAfter("nonce=").substringBefore("&")
                // First two attestation fetches? No: 1st fetch returns old key; after stream 400 refresh, 2nd fetch returns new key.
                val activeEnclave = if (attestCalls == 1) oldEnclavePair else newEnclavePair
                val addr = "0x" + Keccak256.ethereumAddressFromUncompressedPubKey(activeEnclave.publicKeyUncompressed).toLowerHex()
                PlatformHttpResponse(
                    statusCode = 200,
                    body = json.encodeToString(
                        buildJsonObject {
                            put("verified", true)
                            put("nonce", nonce)
                            put("model", "e2ee-glm-5-3-flash")
                            put("signing_key", activeEnclave.publicKeyHex)
                            put("signing_address", addr)
                        }
                    ).encodeToByteArray(),
                )
            },
            onStream = { req ->
                streamCalls++
                val clientPub = req.headers[VeniceE2EE.HEADER_CLIENT_PUB_KEY]!!
                observedClientPubKeys += clientPub
                val modelPub = req.headers[VeniceE2EE.HEADER_MODEL_PUB_KEY]!!
                if (streamCalls == 3 && modelPub == oldEnclavePair.publicKeyHex) {
                    // Simulate enclave key rotation after cached attestation was used for call #2 & #3
                    flow {
                        emit(
                            PlatformServerEvent.Failure(
                                statusCode = 400,
                                message = "Failed to decrypt field",
                                body = """{"error":"Failed to decrypt field"}""",
                            )
                        )
                    }
                } else {
                    val activeEnclave = if (modelPub == oldEnclavePair.publicKeyHex) oldEnclavePair else newEnclavePair
                    val msgHex = req.body!!.decodeToString()
                    val encContent = json.parseToJsonElement(msgHex).jsonObjectOrNull!!["messages"]!!.jsonArrayOrNull!![0]
                        .jsonObjectOrNull!!["content"]!!.jsonPrimitiveOrNull!!.contentOrNull!!
                    assertEquals("Hello", VeniceE2EE.decryptChunk(encContent, activeEnclave.privateKey))
                    val replyHex = VeniceE2EE.encryptMessage("Reply #$streamCalls", clientPub)
                    flow {
                        emit(PlatformServerEvent.Open())
                        emit(
                            PlatformServerEvent.Event(
                                data = """{"id":"$streamCalls","model":"e2ee-glm-5-3-flash","choices":[{"index":0,"delta":{"content":"$replyHex"},"finish_reason":"stop"}]}"""
                            )
                        )
                        emit(PlatformServerEvent.Event(data = "[DONE]"))
                    }
                }
            },
        )

        val provider = VeniceProvider(client, stubMediaEncoder)
        val model = Model(modelId = "e2ee-glm-5-3-flash", privacyTier = ModelPrivacyTier.E2EE)

        // Call 1: fetches attestation (attestCalls=1), uses ephemeral key #1
        val r1 = provider.streamText(veniceSetting, listOf(UIMessage.user("Hello")), TextGenerationParams(model = model)).toList()
        assertEquals("Reply #1", r1.first().choices.first().delta!!.parts.filterIsInstance<UIMessagePart.Text>().first().text)
        assertEquals(1, attestCalls)

        // Call 2: reuses cached attestation (attestCalls STILL 1) but generates NEW ephemeral client key #2!
        val r2 = provider.streamText(veniceSetting, listOf(UIMessage.user("Hello")), TextGenerationParams(model = model)).toList()
        assertEquals("Reply #2", r2.first().choices.first().delta!!.parts.filterIsInstance<UIMessagePart.Text>().first().text)
        assertEquals(1, attestCalls)
        assertNotEquals("Each E2EE request must use a fresh ephemeral client keypair", observedClientPubKeys[0], observedClientPubKeys[1])

        // Call 3: stream fails 400 due to simulated enclave rotation -> evicts cache, fetches attestation #2, retries once and succeeds!
        val r3 = provider.streamText(veniceSetting, listOf(UIMessage.user("Hello")), TextGenerationParams(model = model)).toList()
        assertEquals("Reply #4", r3.first().choices.first().delta!!.parts.filterIsInstance<UIMessagePart.Text>().first().text)
        assertEquals(2, attestCalls)
        assertEquals(4, streamCalls)

        oldEnclavePair.zeroize()
        newEnclavePair.zeroize()
    }

    @Test
    fun streamTextNonE2EESetsVeniceParametersAndParsesMetadataOnlyWebCitations() = runBlocking {
        var capturedBody: String? = null
        val client = StubHttpClient(
            onStream = { req ->
                capturedBody = req.body?.decodeToString()
                // Chunk 1: empty choices with venice_parameters.web_search_citations (Venice initial stream chunk)
                val citationsOnlySse = buildJsonObject {
                    put("id", "chatcmpl-web")
                    put("model", "venice-uncensored-1-2")
                    put("venice_parameters", buildJsonObject {
                        put("web_search_citations", buildJsonArray {
                            add(buildJsonObject {
                                put("title", "Venice Privacy Docs")
                                put("url", "https://docs.venice.ai/overview/privacy")
                            })
                        })
                    })
                    put("choices", buildJsonArray {})
                }
                // Chunk 2: normal text delta
                val textSse = buildJsonObject {
                    put("id", "chatcmpl-web")
                    put("model", "venice-uncensored-1-2")
                    put("choices", buildJsonArray {
                        add(buildJsonObject {
                            put("index", 0)
                            put("delta", buildJsonObject {
                                put("role", "assistant")
                                put("content", "Here is the cited answer.")
                            })
                            put("finish_reason", "stop")
                        })
                    })
                }
                flow {
                    emit(PlatformServerEvent.Open())
                    emit(PlatformServerEvent.Event(data = json.encodeToString(citationsOnlySse)))
                    emit(PlatformServerEvent.Event(data = json.encodeToString(textSse)))
                    emit(PlatformServerEvent.Event(data = "[DONE]"))
                }
            }
        )

        val provider = VeniceProvider(client, stubMediaEncoder)
        val model = Model(
            modelId = "venice-uncensored-1-2",
            privacyTier = ModelPrivacyTier.PRIVATE,
            abilities = listOf(ModelAbility.TOOL, ModelAbility.REASONING),
            tools = setOf(BuiltInTools.Search, BuiltInTools.UrlContext),
        )
        val chunks = provider.streamText(
            providerSetting = veniceSetting,
            messages = listOf(UIMessage.user("Search Venice privacy")),
            params = TextGenerationParams(
                model = model,
                thinkingBudget = ReasoningLevel.OFF.budgetTokens,
                builtInTools = setOf(BuiltInTools.Search, BuiltInTools.UrlContext),
            ),
        ).toList()

        val bodyJson = json.parseToJsonElement(capturedBody!!).jsonObjectOrNull!!
        val vp = bodyJson["venice_parameters"]!!.jsonObjectOrNull!!
        assertEquals("false", vp["include_venice_system_prompt"]!!.jsonPrimitiveOrNull!!.contentOrNull)
        assertEquals("auto", vp["enable_web_search"]!!.jsonPrimitiveOrNull!!.contentOrNull)
        assertEquals("true", vp["enable_web_citations"]!!.jsonPrimitiveOrNull!!.contentOrNull)
        assertEquals("true", vp["enable_web_scraping"]!!.jsonPrimitiveOrNull!!.contentOrNull)
        assertEquals("true", vp["disable_thinking"]!!.jsonPrimitiveOrNull!!.contentOrNull)
        assertEquals("false", bodyJson["reasoning"]!!.jsonObjectOrNull!!["enabled"]!!.jsonPrimitiveOrNull!!.contentOrNull)

        val annotations = chunks.flatMap { it.choices.mapNotNull { c -> c.delta?.annotations }.flatten() }
        assertEquals(
            listOf(UIMessageAnnotation.UrlCitation("Venice Privacy Docs", "https://docs.venice.ai/overview/privacy")),
            annotations,
        )
    }

    @Test
    fun generateImageUsesNativeVeniceEndpointWithModelAwareSizingAndKeyFailover() = runBlocking {
        val capturedBodies = mutableListOf<String>()
        var attempts = 0
        val client = StubHttpClient(
            onExecute = { req ->
                assertEquals("${VeniceEndpoint.BASE_URL}/image/generate", req.url)
                attempts++
                if (req.headers["Authorization"] == "Bearer bad-key") {
                    PlatformHttpResponse(statusCode = 401, body = """{"error":"Unauthorized"}""".encodeToByteArray())
                } else {
                    capturedBodies += req.body!!.decodeToString()
                    PlatformHttpResponse(statusCode = 200, body = """{"id":"img-1","images":["iVBORw0KGgo="]}""".encodeToByteArray())
                }
            }
        )
        val provider = VeniceProvider(client, stubMediaEncoder)
        val multiKeySetting = veniceSetting.copy(
            apiKey = "",
            apiKeyPool = listOf(
                ApiKeyEntry(name = "Bad", key = "bad-key", enabled = true),
                ApiKeyEntry(name = "Good", key = "good-key", enabled = true),
            ),
        ).also {
            it.resolvedApiKeyPool = listOf(
                PooledKey(id = it.apiKeyPool[0].id, name = "Bad", value = "bad-key", priority = 0),
                PooledKey(id = it.apiKeyPool[1].id, name = "Good", value = "good-key", priority = 1),
            )
        }

        // Aspect-ratio model (Qwen Image) must send aspect_ratio and NOT width/height
        val res1 = provider.generateImage(
            multiKeySetting,
            ImageGenerationParams(
                model = Model(modelId = "qwen-image-2", type = ModelType.IMAGE),
                prompt = "Venice canal at dusk",
                aspectRatio = ImageAspectRatio.LANDSCAPE,
                numOfImages = 2,
            ),
        )
        assertEquals(1, res1.items.size)
        val qwenBody = json.parseToJsonElement(capturedBodies[0]).jsonObjectOrNull!!
        assertEquals("16:9", qwenBody["aspect_ratio"]?.jsonPrimitiveOrNull?.contentOrNull)
        assertFalse(qwenBody.containsKey("width"))
        assertFalse(qwenBody.containsKey("height"))

        // Pixel-canvas model (venice-sd35) sends width/height <= 1280
        provider.generateImage(
            multiKeySetting,
            ImageGenerationParams(
                model = Model(modelId = "venice-sd35", type = ModelType.IMAGE),
                prompt = "Venice gondola",
                aspectRatio = ImageAspectRatio.PORTRAIT,
            ),
        )
        val sdBody = json.parseToJsonElement(capturedBodies[1]).jsonObjectOrNull!!
        assertEquals("720", sdBody["width"]?.jsonPrimitiveOrNull?.contentOrNull)
        assertEquals("1280", sdBody["height"]?.jsonPrimitiveOrNull?.contentOrNull)
        assertFalse(sdBody.containsKey("aspect_ratio"))
        assertTrue(attempts >= 2)
    }

    private class StubHttpClient(
        private val onExecute: suspend (PlatformHttpRequest) -> PlatformHttpResponse = {
            PlatformHttpResponse(statusCode = 200, body = "{}".encodeToByteArray())
        },
        private val onStream: (PlatformHttpRequest) -> Flow<PlatformServerEvent> = {
            flow { emit(PlatformServerEvent.Closed) }
        },
    ) : PlatformHttpClient {
        override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse = onExecute(request)
        override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = onStream(request)
    }
}
