package me.rerere.rikkahub.data.ai.transformers

import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.nvidiaAutoModel
import me.rerere.rikkahub.data.datastore.Settings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class NoVisionImageRoutingTest {
    @Test
    fun `consumesImageInput treats success and cache hit as handled`() {
        assertTrue(
            OcrExecutionResult(
                promptText = "<image_file_ocr>desc</image_file_ocr>",
                status = OcrStatus.SUCCESS,
            ).consumesImageInput()
        )
        assertTrue(
            OcrExecutionResult(
                promptText = "<image_file_ocr>desc</image_file_ocr>",
                status = OcrStatus.CACHE_HIT,
            ).consumesImageInput()
        )
        assertFalse(
            OcrExecutionResult(
                promptText = null,
                status = OcrStatus.UNAVAILABLE,
            ).consumesImageInput()
        )
        assertFalse(
            OcrExecutionResult(
                promptText = null,
                status = OcrStatus.FAILED,
            ).consumesImageInput()
        )
    }

    @Test
    fun `shouldSilentlyPreloadImageForOcrFallback only when model lacks vision and OCR is configured`() {
        val ocrModel = Model(
            id = Uuid.random(),
            modelId = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
            inputModalities = listOf(Modality.TEXT, Modality.IMAGE),
        )
        val configuredSettings = Settings.dummy().copy(
            providers = listOf(ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com/v1", models = listOf(ocrModel))),
            ocrModelId = ocrModel.id,
        )
        val noVisionModel = Model(inputModalities = listOf(Modality.TEXT))
        val visionModel = Model(inputModalities = listOf(Modality.TEXT, Modality.IMAGE))

        assertTrue(shouldSilentlyPreloadImageForOcrFallback(noVisionModel, configuredSettings))
        assertFalse(shouldSilentlyPreloadImageForOcrFallback(visionModel, configuredSettings))
        assertFalse(
            shouldSilentlyPreloadImageForOcrFallback(
                noVisionModel,
                configuredSettings.copy(ocrModelId = Uuid.random())
            )
        )
    }

    @Test
    fun `OCR rejects unrelated or text-only endpoints and uses eligible automatic fallback`() {
        val textOnly = Model(modelId = "nvidia/nemotron-3.5-lightning-30b-a3b", inputModalities = listOf(Modality.TEXT))
        val vision = Model(modelId = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
            inputModalities = listOf(Modality.TEXT, Modality.IMAGE))
        val nvidia = ProviderSetting.OpenAI(baseUrl = "https://integrate.api.nvidia.com/v1", models = listOf(textOnly))
        val settings = Settings.dummy().copy(providers = listOf(nvidia), ocrModelId = textOnly.id)
        assertNull(resolveOcrModel(settings))
        assertNull(resolveOcrModel(settings.copy(providers = listOf(ProviderSetting.OpenAI(models = listOf(vision))), ocrModelId = vision.id)))
        val automatic = nvidiaAutoModel()
        assertEquals(automatic.id, resolveOcrModel(settings.copy(providers = listOf(nvidia.copy(models = listOf(textOnly, automatic)))))?.id)
    }

    @Test
    fun `buildResidualImageFallbackText only mentions workspace tools when enabled`() {
        val workspaceEnabled = UnsupportedFileTransformer.buildResidualImageFallbackText(
            fileName = "photo.png",
            sourceUrl = "file:///tmp/photo.png",
            workspaceEnabled = true,
        )
        val workspaceDisabled = UnsupportedFileTransformer.buildResidualImageFallbackText(
            fileName = "photo.png",
            sourceUrl = "file:///tmp/photo.png",
            workspaceEnabled = false,
        )

        assertTrue(workspaceEnabled.contains("bound Linux workspace tools"))
        assertTrue(workspaceEnabled.contains("URL: file:///tmp/photo.png"))
        assertFalse(workspaceDisabled.contains("bound Linux workspace tools"))
        assertTrue(workspaceDisabled.contains("Do not infer image contents"))
    }

}
