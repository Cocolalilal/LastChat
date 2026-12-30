package me.rerere.rikkahub.data.ai.media

import me.rerere.ai.provider.ImageGenerationMethod
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.rikkahub.data.datastore.Settings
import org.junit.Assert.*
import org.junit.Test

class ConfiguredImageGenerationTest {
    private val analysis = Model(modelId = "vision", inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
    private val still = Model(modelId = "imagen", type = ModelType.IMAGE, outputModalities = listOf(Modality.IMAGE))
    private val editing = Model(modelId = "gemini-image", inputModalities = listOf(Modality.TEXT, Modality.IMAGE),
        outputModalities = listOf(Modality.IMAGE, Modality.TEXT), imageGenerationMethod = ImageGenerationMethod.MULTIMODAL)
    private val workflow = Model(modelId = "local-workflow", type = ModelType.IMAGE)
    private val fakeNvidia = still.copy(id = kotlin.uuid.Uuid.random(), modelId = "fake-video-model", displayName = "Fake hosted generator")
    private val nvidia = ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com/v1", apiKey = "test",
        models = listOf(analysis, fakeNvidia, nvidiaAutoModel()))
    private val disabled = ProviderSetting.OpenAI(enabled = false, apiKey = "test", models = listOf(still.copy(id = kotlin.uuid.Uuid.random())))
    private val google = ProviderSetting.Google(apiKey = "test", models = listOf(analysis, still, editing))
    private val local = ProviderSetting.ComfyUI(workflowJson = """
        {"1":{"class_type":"CLIPTextEncode","inputs":{"text":"test"}},
         "2":{"class_type":"CheckpointLoaderSimple","inputs":{"ckpt_name":"test.safetensors"}},
         "3":{"class_type":"SaveImage","inputs":{"filename_prefix":"test"}}}
    """.trimIndent(), models = listOf(workflow))

    @Test fun hostedNvidiaInputVisionAndUnconfiguredOrDisabledProvidersNotGenerators() {
        val settings = Settings(providers = listOf(nvidia, disabled, ProviderSetting.Google(models = listOf(still)), local.copy(workflowJson = "{}")))
        assertTrue(configuredImageRoutes(settings).isEmpty())
        assertNull(resolveConfiguredImageRoute(settings.copy(imageGenerationAutoRouting = true)))
    }

    @Test fun explicitGenerationModesAndConfiguredProvidersOnly() {
        val settings = Settings(providers = listOf(nvidia.copy(models = listOf(fakeNvidia)), google, local),
            imageGenerationModelId = still.id, imageGenerationAutoRouting = true)
        val routes = configuredImageRoutes(settings)
        assertEquals(setOf(MediaRouteKind.IMAGE_ENDPOINT, MediaRouteKind.IMAGE_CHAT, MediaRouteKind.COMFY_WORKFLOW),
            routes.map { it.kind }.toSet())
        assertEquals(still.id, resolveConfiguredImageRoute(settings)?.model?.id)
        assertEquals(editing.id, resolveConfiguredImageRoute(settings, true)?.model?.id)
        assertEquals(workflow.id, resolveConfiguredImageRoute(settings.copy(imageGenerationModelId = kotlin.uuid.Uuid.random()))?.model?.id)
        assertNull(resolveConfiguredImageRoute(settings.copy(imageGenerationAutoRouting = false), true))
    }
}
