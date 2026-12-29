package me.rerere.rikkahub.data.ai.media

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.Settings
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class AutomaticChatMediaTest {
    private val account = ProviderSetting.OpenAI(apiKey = "test", baseUrl = "https://integrate.api.nvidia.com/v1")
    private val configured = Settings(providers = listOf(account), imageGenerationAutoRouting = true, nvidiaMediaAccountId = account.id)
    @Test fun englishHindiAndHinglishUseTheOutputKindNotVisionInput() {
        for ((text, kind) in listOf(
            "Generate an image of a snowy village" to CreationType.IMAGE, "गाँव की तस्वीर बनाओ" to CreationType.IMAGE,
            "मोर का वीडियो बनाओ" to CreationType.VIDEO, "mor ka video bna do" to CreationType.VIDEO,
            "photo bnao: a peacock" to CreationType.IMAGE, "/video a moving kite" to CreationType.VIDEO
        )) assertEquals(text, kind, MediaCreationIntent.parse(text)?.type)
        for (text in listOf("Explain this video", "video bna raha nahi", "How to generate a photo?", "make a video prompt for a car",
            "do not make a photo", "देखो ये वीडियो", "my email says: /image a rose", "caption this photo")) {
            assertNull(text, MediaCreationIntent.parse(text))
        }
    }
    @Test fun onlyOriginalUserTextWithAnExplicitSubjectMayInvokeOutput() = runBlocking {
        var calls = 0
        suspend fun send(parts: List<UIMessagePart>, user: Boolean, s: Settings = configured) = directChatMedia(parts,user,s) { req, _ ->
            calls++; listOf(if (req.type == CreationType.VIDEO) UIMessagePart.Video("file:///tmp/test.mp4") else UIMessagePart.Image("file:///tmp/test.jpg"))
        }
        assertNull(send(listOf(UIMessagePart.Text("/video test")),false))
        assertNull(send(listOf(UIMessagePart.Text("/video test"), UIMessagePart.Image("attachment")),true))
        assertNull(send(listOf(UIMessagePart.Text("describe my video")),true))
        assertTrue(send(listOf(UIMessagePart.Text("/image")),true)?.single() is UIMessagePart.Text)
        assertTrue(send(listOf(UIMessagePart.Text("photo bna kar do")), true)?.single() is UIMessagePart.Text)
        assertTrue(send(listOf(UIMessagePart.Text("video bana kar do")), true)?.single() is UIMessagePart.Text)
        assertNull(send(listOf(UIMessagePart.Text("private notes\nphoto bna kar do")), true))
        assertTrue(send(listOf(UIMessagePart.Text("make a video of rain")),true,configured.copy(imageGenerationAutoRouting=false))?.single() is UIMessagePart.Text)
        assertEquals(0,calls)
        assertTrue(send(listOf(UIMessagePart.Text("मोर का वीडियो बनाओ")),true)?.single() is UIMessagePart.Video)
        assertTrue(send(listOf(UIMessagePart.Text("Create an image of a car")),true)?.single() is UIMessagePart.Image)
        assertTrue(send(listOf(UIMessagePart.Text("mor ka video bana kar do")),true)?.single() is UIMessagePart.Video)
        assertTrue(send(listOf(UIMessagePart.Text("peacock ka photo bna kar do")),true)?.single() is UIMessagePart.Image)
        assertTrue(send(listOf(UIMessagePart.Text("/video a kite\n5 seconds")),true)?.single() is UIMessagePart.Video)
        assertEquals(5,calls)
    }
    @Test fun optInIsBoundToThatExactTrustedNvidiaAccountAndCannotSelectInputOnlyModels() {
        val routes = configuredImageRoutes(configured)
        assertEquals(listOf(MediaRouteKind.NVIDIA_COSMOS), routes.map { it.kind })
        assertEquals(CosmosMediaClient.MODEL, resolveConfiguredImageRoute(configured)?.model?.modelId)
        assertNull(resolveConfiguredImageRoute(configured,true))
        assertNull(authorizedHostedMediaAccount(configured.copy(nvidiaMediaAccountId = null)))
        val wrong = listOf(account.copy(enabled=false),account.copy(id=kotlin.uuid.Uuid.random()),account.copy(apiKey=""),
            account.copy(baseUrl="https://integrate.api.nvidia.com.example/v1"),account.copy(baseUrl="http://integrate.api.nvidia.com/v1"),
            account.copy(baseUrl="https://integrate.api.nvidia.com:444/v1"))
        wrong.forEach { assertNull(authorizedHostedMediaAccount(configured.copy(providers=listOf(it)))) }
    }
    @Test fun noKeyOrEnabledGeneratorReturnsSettingsInsteadOfFakeVideo() = runBlocking {
        assertNull(authorizedHostedMediaAccount(configured.copy(nvidiaMediaAccountId = null)))
        val reply = directChatMedia(listOf(UIMessagePart.Text("/video a kite")), true, configured) { _, _ ->
            error("private provider response never echo")
        }.orEmpty()
        val text = (reply.single() as UIMessagePart.Text).text
        assertTrue(text.contains("lastchat://settings/models")); assertFalse(text.contains("private provider response"))
        val e = runCatching {
            directChatMedia(listOf(UIMessagePart.Text("/video a kite")), true, configured) { _, _ -> throw CancellationException() }
        }.exceptionOrNull()
        assertTrue(e is CancellationException)
    }
    @Test fun contractHasSeparateGenerationEndpointPayloadAndOutputFields() {
        val img = CosmosMediaClient.requestBody(CreationType.IMAGE, "a mountain", ImageAspectRatio.SQUARE).toString()
        val vid = CosmosMediaClient.requestBody(CreationType.VIDEO, "a train", ImageAspectRatio.PORTRAIT).toString()
        assertTrue(img.contains("text2image") && img.contains("720_1_1") && !img.contains("num_frames"))
        assertTrue(vid.contains("text2video") && vid.contains("480_9_16") && vid.contains("num_frames"))
        assertFalse(img.contains("messages") || vid.contains("chat/completions"))
    }
    @Test fun requestedDurationAndFormatAreHonoredOrRejectedBeforeGeneration() {
        assertEquals(49, CosmosMediaClient.videoFrames("a moving kite"))
        assertEquals(121, CosmosMediaClient.videoFrames("5-second video of a moving kite"))
        assertEquals(289, CosmosMediaClient.videoFrames("12 सेकंड का मोर"))
        for (prompt in listOf("16 sec train", "1-minute clip", "0.1 sec kite", "4K flying bird", "a 5s and a 10s scene")) {
            assertTrue(prompt, runCatching { CosmosMediaClient.videoFrames(prompt) }.isFailure)
        }
    }
    @Test fun completedVideoOnlyAndNoDuplicateOrCrossOriginSubmission() = runBlocking {
        val server = MockWebServer()
        val other = MockWebServer()
        server.start(); other.start()
        try {
            val http = CosmosMediaClient.singleSubmissionClient().build()
            suspend fun run(type: CreationType, response: MockResponse): Result<String> {
                server.enqueue(response)
                val req = Request.Builder().url(server.url("/fixture"))
                    .tag(AtomicBoolean::class.java, AtomicBoolean(false))
                    .header("Authorization", "Bearer mock-only").post("{}".toRequestBody()).build()
                return runCatching { CosmosMediaClient.execute(http.newCall(req),type) }
            }
            fun json(body: String) = MockResponse().setHeader("Content-Type","application/json").setBody(body)
            assertEquals("dmVyaWZ5",run(CreationType.VIDEO,json("""{"b64_video":"dmVyaWZ5"}""")).getOrNull())
            assertTrue(run(CreationType.VIDEO,json("""{"b64_image":"dmVyaWZ5"}""")).isFailure)
            assertTrue(run(CreationType.IMAGE,json("""{"url":"https://elsewhere.example/file"}""")).isFailure)
            assertTrue(run(CreationType.IMAGE,MockResponse().setResponseCode(307).setHeader("Location",other.url("/never"))).isFailure)
            assertEquals(0, other.requestCount)
            assertTrue(run(CreationType.VIDEO,MockResponse().setResponseCode(503).setHeader("Retry-After","0")).isFailure)
            assertTrue(run(CreationType.VIDEO,MockResponse().setResponseCode(202)).isFailure)
            listOf(401,403,404,422,429).forEach { code ->
                assertTrue(run(CreationType.VIDEO,MockResponse().setResponseCode(code)).isFailure)
            }
            assertEquals(11, server.requestCount)
        } finally { server.shutdown(); other.shutdown() }
    }
}
