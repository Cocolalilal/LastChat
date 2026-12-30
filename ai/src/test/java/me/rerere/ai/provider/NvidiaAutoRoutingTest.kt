package me.rerere.ai.provider

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import me.rerere.ai.util.stopsAtNvidiaAccountLimit
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import kotlinx.serialization.json.JsonNull
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NvidiaAutoRoutingTest {
    private val automatic = nvidiaAutoModel()
    private val text = Model(modelId = "meta/llama-test")
    private val omni = Model(modelId = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning", inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
    private val kimi = Model(modelId = "moonshotai/kimi-k2.6")
    private val vision = Model(modelId = "vision-test", inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
    private val embedding = Model(modelId = "embedding-test", type = ModelType.EMBEDDING)
    private val provider = ProviderSetting.OpenAI(
        baseUrl = "https://integrate.api.nvidia.com/v1",
        models = listOf(automatic, text, omni, kimi, vision, embedding),
    )
    private val params = TextGenerationParams(model = automatic)

    @Test
    fun automaticVisionDoesNotAdvertiseAnImageGenerationEndpoint() {
        val mislabeled = omni.copy(outputModalities = listOf(Modality.TEXT, Modality.IMAGE))
        val configured = provider.copy(models = listOf(mislabeled))
        assertTrue(nvidiaCandidates(configured, listOf(UIMessage.user("Generate an image")),
            params.copy(model = automatic.copy(outputModalities = listOf(Modality.TEXT, Modality.IMAGE)))).isEmpty())
    }

    @Test
    fun cosmosHostedMediaGeneratorNeverBecomesAnAutoChatOrHealthProbeCandidate() {
        val cosmos = Model(modelId = "nvidia/cosmos3-nano")
        assertFalse(cosmos.isNvidiaTextCandidate())
        assertFalse(cosmos.copy(modelId = " NVIDIA/COSMOS3-NANO ").isNvidiaTextCandidate())
        assertTrue(omni.isNvidiaTextCandidate())
        val configured = provider.copy(models = provider.models + cosmos)
        val candidates = nvidiaCandidates(configured, listOf(UIMessage.user("Hello")), params,
            discovered = listOf(cosmos))
        assertFalse(candidates.contains(cosmos))
        assertTrue(candidates.contains(omni))
    }

    @Test
    fun dedicatedOcrAndDocumentParsingAreNotOrdinaryChatEndpoints() {
        val specialistIds = listOf("nvidia/nemotron-ocr-v1", "nvidia/nemotron-ocr-v2", "nvidia/nemotron-3.5-parse", "nvidia/nemoretriever-ocr-v1")
        val specialists = specialistIds.map { Model(modelId = it, inputModalities = listOf(Modality.IMAGE)) }
        assertTrue(specialists.all { !it.isNvidiaTextCandidate() })
        assertTrue(omni.isNvidiaTextCandidate())
        val configured = provider.copy(models = provider.models + specialists)
        val candidates = nvidiaCandidates(configured, listOf(UIMessage.user("Read visible crop label")), params, discovered = specialists)
        assertTrue(candidates.none { it.modelId in specialistIds })
    }

    @Test
    fun nvidiaAccountLimitsDoNotRotateKeysOrModels() = runBlocking {
        listOf(401, 402, 403, 429).forEach { assertTrue(provider.stopsAtNvidiaAccountLimit(it)) }
        assertFalse(provider.stopsAtNvidiaAccountLimit(503))
        assertFalse(provider.copy(baseUrl = "https://example.com/v1").stopsAtNvidiaAccountLimit(429))
        val attempted = mutableListOf<String>()
        val result = runCatching {
            raceNvidiaModels<String>(listOf(omni, kimi), parallelism = 1) { m ->
                attempted.add(m.modelId)
                throw me.rerere.ai.util.KeyRequestException(429, "HTTP 429")
            }
        }
        assertEquals(listOf(omni.modelId), attempted)
        assertEquals(429, (result.exceptionOrNull() as me.rerere.ai.util.KeyRequestException).statusCode)
    }

    @Test
    fun prefersNemotronAndNeverSendsVirtualOrEmbeddingModel() {
        val candidates = nvidiaCandidates(provider, listOf(UIMessage.user("Hello")), params)
        assertEquals(omni, candidates.first())
        assertFalse(candidates.contains(automatic))
        assertFalse(candidates.contains(embedding))
        assertTrue(provider.isNvidiaNim())
        assertFalse(provider.copy(baseUrl = "https://integrate.api.nvidia.com.example.org/v1").isNvidiaNim())
    }

    @Test
    fun photoAndVideoOnlyUseCompatibleModels() {
        val photo = UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Image("test")))
        val video = UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Video("test")))
        assertEquals(setOf(omni, vision), nvidiaCandidates(provider, listOf(photo), params).toSet())
        assertEquals(listOf(omni, kimi), nvidiaCandidates(provider, listOf(video), params))
    }

    @Test
    fun failedModelFallsBackAndCancellationIsNotFailure() = runBlocking {
        val failed = mutableListOf<String>()
        val answer = raceNvidiaModels(listOf(omni, text, kimi), parallelism = 2,
            onFailure = { model, _ -> failed.add(model.modelId) },
        ) { model ->
            if (model != kimi) error("Unavailable")
            "OK"
        }
        assertEquals("OK", answer)
        assertEquals(setOf(omni.modelId, text.modelId), failed.toSet())
        val winner = raceNvidiaModels(listOf(omni, text), onFailure = { _, _ -> error("Cancelled model marked failed") }) {
            if (it == omni) delay(1000)
            it.modelId
        }
        assertEquals(text.modelId, winner)
    }

    @Test
    fun phoneAgentPrefersVisionAndRequiresTools() {
        val textTools = text.copy(abilities = listOf(ModelAbility.TOOL))
        val visionTools = vision.copy(abilities = listOf(ModelAbility.TOOL))
        val phoneProvider = provider.copy(models = listOf(textTools, visionTools, omni.copy(abilities = emptyList())))
        val tool = Tool(name = "phone_use", description = "Phone control", execute = { JsonNull })
        val candidates = nvidiaCandidates(phoneProvider, listOf(UIMessage.user("Open settings")), params.copy(tools = listOf(tool)))
        assertEquals(listOf(visionTools, textTools), candidates)
    }

    @Test
    fun healthCheckFailureMovesModelDown() {
        NvidiaModelHealth.update(NvidiaModelHealth.capture(provider), omni.modelId, NvidiaHealth.UNAVAILABLE)
        NvidiaModelHealth.update(NvidiaModelHealth.capture(provider), text.modelId, NvidiaHealth.WORKING)
        assertEquals(text, nvidiaCandidates(provider, listOf(UIMessage.user("Hi")), params).first())
    }

    @Test fun quickPlainTextPrefersLightweightOnlyAmongEqualHealth() {
        val large = Model(modelId = "nvidia/nemotron-3-ultra-550b-a55b")
        val light = Model(modelId = "example/model-lightning")
        val p = provider.copy(id = kotlin.uuid.Uuid.random(), models = listOf(large, light))
        val rev = NvidiaModelHealth.capture(p)
        assertEquals(light, nvidiaCandidates(p, listOf(UIMessage.user("Hi")), params).first())
        NvidiaModelHealth.update(rev, large.modelId, NvidiaHealth.WORKING)
        assertEquals(large, nvidiaCandidates(p, listOf(UIMessage.user("Hi")), params).first())
        NvidiaModelHealth.update(rev, light.modelId, NvidiaHealth.WORKING)
        assertEquals(light, nvidiaCandidates(p, listOf(UIMessage.user("Hi")), params).first())
        assertEquals(large, nvidiaCandidates(p, listOf(UIMessage.user("Debug this Kotlin code")), params).first())
        assertEquals(large, nvidiaCandidates(p, listOf(UIMessage.user("x".repeat(300))), params).first())
        NvidiaModelHealth.update(rev, light.modelId, NvidiaHealth.UNAVAILABLE)
        assertEquals(listOf(large), nvidiaCandidates(p, listOf(UIMessage.user("Hi")), params))
    }
    @Test fun advertisedBoltIsFastTextFallbackButNeverInventedOrSentPhotos() {
        val bolt = Model(modelId = "nvidia/nemotron-3.5-bolt-e4b")
        val ultra = Model(modelId = "nvidia/nemotron-3-ultra-550b-a55b")
        val p = provider.copy(id = kotlin.uuid.Uuid.random(), models = listOf(ultra, bolt))
        assertEquals(bolt, nvidiaCandidates(p, listOf(UIMessage.user("Hi")), params).first())
        val photo = UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Image("test")))
        assertTrue(nvidiaCandidates(p, listOf(photo), params).isEmpty())
        assertEquals(listOf(ultra), nvidiaCandidates(p.copy(models = listOf(ultra)),
            listOf(UIMessage.user("Hi")), params, discovered = emptyList()))
    }

    @Test
    fun photoPrefersNanoOmniBeforeUnprovenLargerVision() {
        val big = omni.copy(modelId = "nvidia/nemotron-3.5-super-vl-120b-a12b")
        val photo = UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Image("test")))
        val ranked = nvidiaCandidates(provider.copy(models = listOf(text, big, omni)), listOf(photo), params)
        assertEquals(listOf(omni, big), ranked)
    }

    @Test
    fun nonStreamingBudgetAndUniqueAttempts() = runBlocking {
        val attempted = mutableListOf<String>()
        val error = runCatching {
            raceNvidiaModels<String>(listOf(omni, omni, kimi, text), parallelism = 1,
                attemptMs = 100, totalMs = 150) {
                attempted.add(it.modelId)
                delay(500)
                "late"
            }
        }.exceptionOrNull()
        assertTrue(error is NvidiaStreamTimeout)
        assertEquals(listOf(omni.modelId, kimi.modelId), attempted)
    }

    @Test fun inconclusiveAndUnavailablePublicCatalogModelsMoveBelowUntriedAlternative() {
        val qwen = Model(modelId = "qwen/qwen4-35b-a3b")
        val rapid = Model(modelId = "minimaxai/minimax-m3.1-flash")
        val p = provider.copy(id = kotlin.uuid.Uuid.random(), models = listOf(omni, qwen, rapid))
        val rev = NvidiaModelHealth.capture(p)
        NvidiaModelHealth.update(rev, omni.modelId, NvidiaHealth.INCONCLUSIVE)
        assertEquals(rapid, nvidiaCandidates(p, listOf(UIMessage.user("Hi")), params).first())
        assertTrue("nvidia/nemotron-3.5-super-vl-120b-a12b".supportsNvidiaVideo())
        assertTrue("minimaxai/minimax-m3.1-flash".supportsNvidiaVideo())
    }

    @Test fun implicitPhotoHasVisibleLocalizedPromptAndTypedQuestionIsUntouched() {
        val photo = UIMessagePart.Image("file:///fixture/photo.jpg")
        val blank = listOf(UIMessagePart.Text(" "), photo)
        assertEquals(listOf(UIMessagePart.Text("Analyze this image"), photo), nvidiaImplicitImageComposerParts(blank, false))
        assertEquals(listOf(UIMessagePart.Text("इस तस्वीर की जाँच करो"), photo), nvidiaImplicitImageComposerParts(blank, true))
        val typed = listOf(UIMessagePart.Text("What disease is this?"), photo)
        assertFalse(isNvidiaImplicitImageTurn(typed))
        assertEquals(typed, nvidiaImplicitImageComposerParts(typed, false))
        val request = UIMessage(role = MessageRole.USER, parts = blank)
        val previous = UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Image("file:///private/old.jpg")))
        val normalized = nvidiaAutoRequestMessages(listOf(previous, request))
        assertEquals(1, normalized.size)
        assertEquals(listOf(photo), normalized.single().parts.filterIsInstance<UIMessagePart.Image>())
        assertTrue(normalized.single().parts.filterIsInstance<UIMessagePart.Text>().single().text.contains("Analyze the attached image"))
        assertEquals(blank, request.parts)
    }

}
