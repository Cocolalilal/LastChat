package me.rerere.rikkahub.data.ai

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.ui.UIMessage
import me.rerere.common.platform.PlatformMediaEncoder
import me.rerere.common.platform.PlatformJwtSigner
import me.rerere.common.platform.PlatformHttpClient
import me.rerere.common.platform.PlatformHttpRequest
import me.rerere.common.platform.PlatformHttpResponse
import me.rerere.common.platform.PlatformServerEvent
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.transformers.promptPlaceholderResolver
import me.rerere.rikkahub.data.datastore.DisplaySetting
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SecureStore
import me.rerere.rikkahub.data.model.AdditionalContext
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.ReplyStyle
import me.rerere.rikkahub.data.model.InjectionPosition
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.LorebookActivationType
import me.rerere.rikkahub.data.model.LorebookEntry
import me.rerere.rikkahub.data.model.Skill
import me.rerere.rikkahub.data.model.getInitialMessageNodes
import me.rerere.rikkahub.data.model.resolveTemplatePlaceholders
import me.rerere.rikkahub.service.defaultChatInputTransformers
import me.rerere.rikkahub.service.defaultChatOutputTransformers
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.mp.KoinPlatform.getKoin

/** Runs inside the installed app on ART, including the minified stable release in CI. */
@RunWith(AndroidJUnit4::class)
class PlaceholderRuntimeInstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val display = DisplaySetting(userNickname = "Alex")

    @Test fun secureSyntheticCredentialCommitsAndIsReadableByNewStoreOnArt() {
        // Unique synthetic fixture only. Production Android Keystore and encrypted prefs;
        // this never uses a user's credential, network or an inference endpoint.
        val key = "ci_secure_store_" + java.util.UUID.randomUUID()
        val synthetic = "ci-test-only-" + java.util.UUID.randomUUID()
        try {
            SecureStore(context).putSecret(key, synthetic)
            assertEquals("A newly opened encrypted store must read the committed fixture", synthetic, SecureStore(context).getSecret(key))
        } finally {
            SecureStore(context).removeSecret(key)
        }
        assertNull("Synthetic fixture cleanup must persist", SecureStore(context).getSecret(key))
    }

    @Test fun helperInitializesOnAndroidAndPreservesLiteralReplacementValues() {
        assertEquals("Mira / Alex / {{unknown}}", "{{CHAR}} / {user} / {{unknown}}".resolveTemplatePlaceholders {
            when (it) { "char" -> "Mira"; "user" -> "Alex"; else -> null }
        })
        assertEquals("{{user}} / {char}", "{char} / {{user}}".resolveTemplatePlaceholders {
            when (it) { "char" -> "{{user}}"; "user" -> "{char}"; else -> null }
        })
        repeat(3) { assertEquals("plain chat text", "plain chat text".resolveTemplatePlaceholders { error("Unused") }) }
    }

    @Test fun greetingCreationAcrossCharactersNeverRequestsLocationForDateOrTimeTags() {
        var locationPermissions = 0
        var locationLookups = 0
        val guardedContext = object : ContextWrapper(context) {
            override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
                if (permission == Manifest.permission.ACCESS_COARSE_LOCATION) {
                    locationPermissions++
                    PackageManager.PERMISSION_GRANTED
                } else super.checkPermission(permission, pid, uid)
            override fun getSystemService(name: String): Any? {
                if (name == Context.LOCATION_SERVICE) {
                    locationLookups++
                    throw IllegalArgumentException("No location provider")
                }
                return super.getSystemService(name)
            }
        }
        listOf("Mira", "Nova", "Generical").forEach { name ->
            val assistant = Assistant(name = name,
                alternateGreetings = listOf("Hello {{user}}, I am {{char}}. {{cur_date}} {{cur_time}}"))
            val resolve = promptPlaceholderResolver(guardedContext, Settings(displaySetting = display), assistant)
            val greeting = assistant.getInitialMessageNodes(resolve).single().currentMessage.toContentText()
            assertTrue(greeting.startsWith("Hello Alex, I am $name."))
            assertFalse(greeting.contains("{{cur_"))
        }
        assertEquals("Date/time tags must not even consult location permission", 0, locationPermissions)
        assertEquals("Date/time tags must not access location providers", 0, locationLookups)
    }

    @Test fun unavailableLocationServiceCannotCrashCharacterCreation() {
        val guardedContext = object : ContextWrapper(context) {
            override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
                if (permission == Manifest.permission.ACCESS_COARSE_LOCATION) PackageManager.PERMISSION_GRANTED
                else super.checkPermission(permission, pid, uid)
            override fun getSystemService(name: String): Any? {
                if (name == Context.LOCATION_SERVICE) throw SecurityException("Location changed while resolving")
                return super.getSystemService(name)
            }
        }
        val assistant = Assistant(name = "Mira", alternateGreetings = listOf("{{char}}: {{location}}"))
        val greeting = assistant.getInitialMessageNodes(
            promptPlaceholderResolver(guardedContext, Settings(displaySetting = display), assistant),
        ).single().currentMessage.toContentText()
        assertEquals("Mira: ${context.getString(R.string.placeholder_location_unavailable)}", greeting)
    }

    @Test fun promptAssemblyResolvesAllConfiguredPositionsWithoutRewritingHistory() = runBlocking {
        val handler = getKoin().get<GenerationHandler>()
        InjectionPosition.entries.forEach { position ->
            val book = Lorebook(name = "Facts", entries = listOf(LorebookEntry(name = "Fact",
                prompt = "Lore for {{user}}", activationType = LorebookActivationType.ALWAYS,
                injectionPosition = position)))
            val assistant = Assistant(name = "Mira", systemPrompt = "System for {{user}} by {{char}}",
                enableMemory = false, enableTimeAwareness = false, enabledLorebookIds = setOf(book.id))
            val skill = Skill(name = "write", instructions = "Skill for {{char}}", injectionPosition = position)
            val snippet = AdditionalContext(name = "Style", prompt = "Context for {{user}}", allAssistants = true,
                injectionPosition = position)
            val settings = Settings(init = false, displaySetting = display, assistants = listOf(assistant),
                skills = listOf(skill), lorebooks = listOf(book), additionalContexts = listOf(snippet))
            val user = UIMessage.user("User literal {{user}} / {char} / {{cur_date}}")
            val reply = UIMessage.assistant("Assistant literal {{user}} / {char}")
            val result = handler.buildMessages(assistant, settings, listOf(user, reply, UIMessage.user("Continue")),
                Model(abilities = emptyList()), emptyList(), emptyList(), -1,
                turnScopedEnabledModeIds = setOf(skill.id), contextSummary = "Summary literal {{user}}")
            val text = result.messages.joinToString("\n") { it.toContentText() }
            assertTrue("System: $position", text.contains("System for Alex by Mira"))
            assertTrue("Skill: $position", text.contains("Skill for Mira"))
            assertTrue("Context: $position", text.contains("Context for Alex"))
            assertTrue("Lore: $position", text.contains("Lore for Alex"))
            assertTrue(text.contains("User literal {{user}} / {char} / {{cur_date}}"))
            assertTrue(text.contains("Assistant literal {{user}} / {char}"))
            assertTrue(text.contains("Summary literal {{user}}"))
        }
    }

    @Test fun chatContextOverrideControlsTheActualPromptAndRetainsListOrder() = runBlocking {
        val handler = getKoin().get<GenerationHandler>()
        val assistant = Assistant(name = "Mira", systemPrompt = "", enableMemory = false, enableTimeAwareness = false)
        val inherited = AdditionalContext(name = "Default", prompt = "DEFAULT_CONTEXT", allAssistants = true)
        val first = AdditionalContext(name = "First", prompt = "FIRST_CONTEXT")
        val second = AdditionalContext(name = "Second", prompt = "SECOND_CONTEXT")
        val settings = Settings(init = false, additionalContexts = listOf(inherited, first, second))
        suspend fun prompt(ids: Set<kotlin.uuid.Uuid>?): String = handler.buildMessages(
            assistant, settings, listOf(UIMessage.user("Hello")), Model(abilities = emptyList()),
            emptyList(), emptyList(), -1, conversationEnabledAdditionalContextIds = ids,
        ).messages.joinToString("\n") { it.toContentText() }
        assertTrue(prompt(null).contains("DEFAULT_CONTEXT"))
        val overridden = prompt(linkedSetOf(second.id, first.id))
        assertFalse(overridden.contains("DEFAULT_CONTEXT"))
        assertTrue(java.util.regex.Pattern.compile("FIRST_CONTEXT.*SECOND_CONTEXT", java.util.regex.Pattern.DOTALL)
            .matcher(overridden).find())
        assertFalse(prompt(java.util.Collections.emptySet()).contains("_CONTEXT"))
    }

    @Test fun liteLocalInferenceAndVoiceEntryPointsFailClosedOnArt() = runBlocking {
        val file = java.io.File.createTempFile("lite-preserved-", ".litertlm", context.cacheDir)
        try {
            java.nio.file.Files.write(file.toPath(), "preserved legacy model".toByteArray(java.nio.charset.StandardCharsets.UTF_8))
            val model = me.rerere.locallm.InstalledLocalModel(
                id = "smoke-legacy", displayName = "Legacy model", filePath = file.absolutePath,
                commitHash = "legacy", sizeInBytes = file.length()
            )
            val runtime = me.rerere.locallm.LiteRtRuntime(context, me.rerere.locallm.LocalModelStore(context))
            assertTrue(runCatching { runtime.acquire(model) }.exceptionOrNull() is UnsupportedOperationException)
            assertTrue(runCatching { me.rerere.locallm.LiteRtEmbedder(context).embed(model, listOf("query")) }.exceptionOrNull() is UnsupportedOperationException)
            assertTrue(me.rerere.locallm.LiteRtCatalog(context).refresh().models.isEmpty())
            assertTrue(runCatching { me.rerere.locallm.ModelInstall(context) { error("No key read") }
                .downloadFromUrl("https://invalid.example/model.litertlm") {} }.exceptionOrNull() is UnsupportedOperationException)
            val voice = me.rerere.asr.local.InstalledSherpaModel(
                id = "runtime-disabled", displayName = "Legacy STT",
                family = me.rerere.asr.local.SherpaModelFamily.MOONSHINE,
                languages = listOf("en"), directoryPath = context.cacheDir.absolutePath,
                sizeInBytes = 0, revision = "ci", files = emptyMap()
            )
            val speech = me.rerere.asr.local.SherpaSttRuntime()
            val result = runCatching { speech.transcribe(voice, floatArrayOf(0f)) }
            assertTrue("Local speech must fail explicitly rather than transcribe or load JNI", result.exceptionOrNull() is IllegalStateException)
            assertEquals("preserved legacy model", String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8))
            val permissions = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions.orEmpty()
            assertFalse("Lite must not request microphone access", java.util.Arrays.asList(*permissions).contains(Manifest.permission.RECORD_AUDIO))
            val transport = RecordingHttpClient("", "")
            val manager = ProviderManager(transport, TextOnlyMediaEncoder, TextOnlyJwtSigner, nvidiaOnly = true)
            val obsolete = listOf(ProviderSetting.OpenAI(baseUrl = "https://example.invalid/v1"),
                ProviderSetting.Google(), ProviderSetting.Claude())
            obsolete.forEach { assertTrue(runCatching { manager.getProviderByType(it) }.isFailure) }
            assertTrue(transport.requests.isEmpty())
            runtime.unload()
            speech.unload()
        } finally { file.delete() }
    }

    @Test fun realProviderProtocolsCompleteAGenerationWithLiteralChatTags() = runBlocking {
        withTimeout(45_000) {
            // Keep test-owned fixture types inside the instrumentation APK, not R8-pruned Kotlin tuple helpers.
            data class ResponseFixture(val provider: ProviderSetting, val body: String)
            val responses = listOf(
                ResponseFixture(ProviderSetting.OpenAI(apiKey = "device-smoke-key", baseUrl = "https://runtime-smoke.invalid/v1"),
                    """{"id":"test","object":"chat.completion","model":"runtime-smoke","choices":[{"index":0,"message":{"role":"assistant","content":"device smoke ok"},"finish_reason":"stop"}],"usage":{"prompt_tokens":1,"completion_tokens":3,"total_tokens":4}}"""),
                ResponseFixture(ProviderSetting.Claude(apiKey = "device-smoke-key", baseUrl = "https://runtime-smoke.invalid/v1"),
                    """{"id":"test","type":"message","role":"assistant","model":"runtime-smoke","content":[{"type":"text","text":"device smoke ok"}],"stop_reason":"end_turn","usage":{"input_tokens":1,"output_tokens":3}}"""),
                ResponseFixture(ProviderSetting.Google(apiKey = "device-smoke-key", baseUrl = "https://runtime-smoke.invalid/v1beta"),
                    """{"candidates":[{"content":{"role":"model","parts":[{"text":"device smoke ok"}]},"finishReason":"STOP"}],"usageMetadata":{"promptTokenCount":1,"candidatesTokenCount":3,"totalTokenCount":4}}"""),
            )
            responses.forEach { (provider, response) ->
                val streamResponse = when (provider) {
                    is ProviderSetting.OpenAI -> """{"id":"test","model":"runtime-smoke","choices":[{"index":0,"delta":{"role":"assistant","content":"device smoke ok"},"finish_reason":"stop"}]}"""
                    is ProviderSetting.Claude -> """{"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"device smoke ok"}}"""
                    else -> response
                }
                listOf(false, true).forEach { streaming ->
                    val http = RecordingHttpClient(response, streamResponse)
                    val koin = getKoin()
                    val handler = GenerationHandler(context, ProviderManager(http, TextOnlyMediaEncoder, TextOnlyJwtSigner), JsonInstant,
                        koin.get(), koin.get(), koin.get(), koin.get(), koin.get(), koin.get(), koin.get())
                    val model = Model(modelId = "runtime-smoke", abilities = emptyList())
                    val configuredProvider = when (provider) {
                        is ProviderSetting.OpenAI -> provider.copy(models = listOf(model))
                        is ProviderSetting.Claude -> provider.copy(models = listOf(model))
                        is ProviderSetting.Google -> provider.copy(models = listOf(model))
                        else -> error("Unexpected smoke-test provider")
                    }
                    val assistant = Assistant(name = "Mira", systemPrompt = "{{char}} speaks to {{user}}",
                        replyStyle = if (streaming) ReplyStyle.ADAPTIVE else ReplyStyle.MODEL_DEFAULT,
                        streamOutput = streaming, enableMemory = false, enableTimeAwareness = false)
                    val settings = Settings(init = false, providers = listOf(configuredProvider), chatModelId = model.id,
                        assistants = listOf(assistant), assistantId = assistant.id, displaySetting = display)
                    val chunks = handler.generateText(settings = settings, model = model,
                        messages = listOf(UIMessage.user("User literal {{user}} / {char}")), assistant = assistant,
                        inputTransformers = defaultChatInputTransformers, outputTransformers = defaultChatOutputTransformers,
                        maxSteps = 1).toList()
                    assertEquals(provider.name, 1, http.requests.size)
                    val body = http.requests.single().body!!.decodeToString()
                    // Across three real protocol serializers, the presentation preference must reach the
                    // outgoing request when enabled, and opting out must not add it. Exactly one call per send.
                    assertEquals(provider.name, streaming, body.contains("Reply presentation preference"))
                    assertTrue(provider.name, body.contains("Mira speaks to Alex"))
                    assertTrue(provider.name, body.contains("User literal {{user}} / {char}"))
                    assertTrue(provider.name, chunks.filterIsInstance<GenerationChunk.Messages>().last().messages.any {
                        it.role == MessageRole.ASSISTANT && it.toContentText().contains("device smoke ok")
                    })
                }
            }
        }
    }

    @Test fun geminiSpeechDecodesEveryPartWithoutPlayingContainerMetadata() = runBlocking {
        val response = """{"candidates":[{"finishReason":"STOP","content":{"parts":[{"text":"not audio"},{"inlineData":{"mimeType":"audio/L16;codec=pcm;rate=24000","data":"AQACAA=="}},{"inlineData":{"mimeType":"audio/wav","data":"UklGRjQAAABXQVZFZm10IBAAAAABAAEAwF0AAIC7AAACABAAZGF0YQQAAAABAAIATElTVAQAAABJTkZP"}}]}}]}"""
        val http = RecordingHttpClient(response, "")
        val chunks = me.rerere.tts.provider.providers.GeminiTTSProvider(http).generateSpeech(
            me.rerere.tts.provider.TTSProviderSetting.Gemini(),
            me.rerere.tts.model.TTSRequest("Read both parts."),
        ).toList()
        assertEquals(2, chunks.size)
        for (chunk in chunks) {
            assertEquals(me.rerere.tts.model.AudioFormat.PCM, chunk.format)
            assertEquals(24000, chunk.sampleRate)
            assertArrayEquals(byteArrayOf(1, 0, 2, 0), chunk.data)
        }
        assertFalse(chunks[0].isLast)
        assertTrue(chunks[1].isLast)
        val voicesHttp = RecordingHttpClient(
            """{"voices":[{"id":"FutureApiVoice","display_name":"Live catalog voice","type":"prebuilt"}]}""", "",
        )
        val provider = me.rerere.tts.provider.TTSProviderSetting.Gemini(
            apiKey = "test", model = "gemini-3.8-flash-tts",
        )
        val liveVoices = me.rerere.tts.provider.providers.GeminiTTSProvider(voicesHttp).listVoices(provider)
        assertEquals("FutureApiVoice", liveVoices[0].providerVoiceId)
        assertEquals("Live catalog voice", liveVoices[0].name)
        me.rerere.tts.provider.providers.GeminiTTSProvider(http).generateSpeech(
            provider.copy(voiceName = liveVoices[0].providerVoiceId),
            me.rerere.tts.model.TTSRequest("Use the API voice."),
        ).toList()
        assertTrue(http.requests[1].body!!.decodeToString().contains("\"voice\":\"FutureApiVoice\""))
    }

    // Text-only protocol fixtures must never access media files or service-account keys.
    private object TextOnlyMediaEncoder : PlatformMediaEncoder {
        override fun encodeImage(url: String, withPrefix: Boolean): Result<String> = error("Unexpected image encoding")
        override fun encodeVideo(url: String, withPrefix: Boolean): Result<String> = error("Unexpected video encoding")
        override fun encodeAudio(url: String, withPrefix: Boolean): Result<String> = error("Unexpected audio encoding")
    }

    private object TextOnlyJwtSigner : PlatformJwtSigner {
        override fun signRs256(data: ByteArray, pkcs8PrivateKeyPem: String): ByteArray = error("Unexpected JWT signing")
    }

    private class RecordingHttpClient(
        private val response: String,
        private val streamResponse: String,
    ) : PlatformHttpClient {
        val requests = mutableListOf<PlatformHttpRequest>()
        override suspend fun execute(request: PlatformHttpRequest): PlatformHttpResponse {
            requests += request
            return PlatformHttpResponse(200, body = response.encodeToByteArray())
        }
        override fun streamEvents(request: PlatformHttpRequest): Flow<PlatformServerEvent> = flow {
            requests += request
            emit(PlatformServerEvent.Open(statusCode = 200))
            emit(PlatformServerEvent.Event(event = "content_block_delta", data = streamResponse))
            emit(PlatformServerEvent.Closed)
        }
    }
}
