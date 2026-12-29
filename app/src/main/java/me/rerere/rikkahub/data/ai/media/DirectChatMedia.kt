package me.rerere.rikkahub.data.ai.media

import kotlinx.coroutines.CancellationException
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.Settings
import java.io.File

private const val MODELS_LINK = "[Open Models](lastchat://settings/models)"
private const val NVIDIA_LINK = "[NVIDIA settings](lastchat://settings/nvidia)"

/** Chat's explicit-creation entry point; never send history, files, assistant/tool text or credentials from another provider. */
internal suspend fun directChatMedia(
    parts: List<UIMessagePart>, userInitiated: Boolean, settings: Settings,
    produce: suspend (MediaCreationRequest, Settings) -> List<UIMessagePart>,
): List<UIMessagePart>? {
    if (!userInitiated || parts.size != 1) return null
    val text = (parts.single() as? UIMessagePart.Text)?.text ?: return null
    val req = MediaCreationIntent.parse(text) ?: return null
    fun note(message: String) = listOf(UIMessagePart.Text(message))
    val command = if (req.type == CreationType.VIDEO) "/video" else "/image"
    if (req.prompt.isBlank()) return note("What should I create? Send `$command` followed by the subject or scene.")
    if (!req.explicitCommand && !settings.imageGenerationAutoRouting) return note(
        "Turn on Automatic creation under $MODELS_LINK → Image generation, or send `$command <description>` to use your chosen generator.")
    return try {
        produce(req, settings)
    } catch (e: CancellationException) {
        throw e
    } catch (e: MediaSetupRequired) {
        note(e.message.orEmpty())
    } catch (e: Exception) {
        val guidance = e.message?.takeIf { it in mediaSafeErrors } ?: "Could not confirm a completed file. Check the generator’s access, quota and activity before retrying."
        note("$guidance $MODELS_LINK · $NVIDIA_LINK")
    }
}

private class MediaSetupRequired(message: String) : IllegalStateException(message)
internal val mediaSafeErrors = setOf(
    CosmosMediaClient.VIDEO_LIMIT,
    "NVIDIA accepted the job but did not return a completed file. No retry was sent; check provider activity before starting another job.",
    "Could not confirm the NVIDIA result. Check your connection and usage before retrying.",
    "NVIDIA media access is unavailable for this key or deployment (HTTP 401). Check Cosmos preview access in NVIDIA settings.",
    "NVIDIA media access is unavailable for this key or deployment (HTTP 403). Check Cosmos preview access in NVIDIA settings.",
    "NVIDIA media access is unavailable for this key or deployment (HTTP 404). Check Cosmos preview access in NVIDIA settings.",
    "NVIDIA media quota or rate limit reached (HTTP 402). No other provider was charged.",
    "NVIDIA media quota or rate limit reached (HTTP 429). No other provider was charged.",
    "NVIDIA rejected the request or declined the content (HTTP 422). No media was returned.",
)

internal suspend fun createDirectChatMedia(
    request: MediaCreationRequest, settings: Settings, manager: ProviderManager, uploadDir: File,
    submitVideo: suspend (ProviderSetting.OpenAI, CreationType, String, ImageAspectRatio) -> String = CosmosMediaClient::generate,
): List<UIMessagePart> {
    val ratio = when {
        listOf("9:16", "portrait", "vertical", "वर्टिकल").any { request.prompt.contains(it, true) } -> ImageAspectRatio.PORTRAIT
        "1:1" in request.prompt || request.prompt.contains("square", true) -> ImageAspectRatio.SQUARE
        request.type == CreationType.VIDEO || "16:9" in request.prompt -> ImageAspectRatio.LANDSCAPE
        else -> ImageAspectRatio.SQUARE
    }
    return when (request.type) {
        CreationType.IMAGE -> {
            val route = resolveChatImageRoute(settings, request.explicitCommand) ?: throw MediaSetupRequired(
                "No compatible chat image generator is approved. $MODELS_LINK → Image generation: enable a local workflow or explicitly allow an eligible NVIDIA media account. For another remote generator, select its image-output model and use /image <description>. Remote services may charge; vision-only chat models cannot create images.")
            val items = generateConfiguredImages(manager, route, request.prompt, 1, ratio)
            val file = storeGeneratedImage(uploadDir, 0, items.first())
            listOf(UIMessagePart.Image("file://${file.absolutePath}"), UIMessagePart.Text("Created with ${route.label}."))
        }
        CreationType.VIDEO -> {
            val account = authorizedHostedMediaAccount(settings) ?: throw MediaSetupRequired(
                "No video generator is enabled. $MODELS_LINK → Image generation → Allow NVIDIA media. Add an eligible hosted key in $NVIDIA_LINK first. A model that reads videos does not create them.")
            val result = submitVideo(account, CreationType.VIDEO, request.prompt, ratio)
            val file = storeGeneratedVideo(uploadDir, result)
            listOf(UIMessagePart.Video("file://${file.absolutePath}"), UIMessagePart.Text("Created a short silent preview with NVIDIA Cosmos3 Nano. Tap the MP4 to open it."))
        }
    }
}
