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
    if (req.prompt.isBlank()) return note(
        if (req.type == CreationType.IMAGE) "What should I draw? For example: \"किसान की 3D फोटो बनाओ\" or \"Create an image of a wheat field.\"" else
        "What scene should I create? For example: \"मोर का वीडियो बनाओ\" or \"Make a video of rain.\"")
    if (!req.explicitCommand && !settings.imageGenerationAutoRouting) return note(
        "Enable Automatic creation and approve NVIDIA media access under $MODELS_LINK → Image generation. Then ask naturally, e.g. \"किसान की फोटो बनाओ\", without a command. Media access may have quota or charges.")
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
                "Image creation is not enabled. $MODELS_LINK → Automatic image and video creation → Review media permission for your NVIDIA account. Account eligibility and usage limits apply. A model that reads photos cannot create them.")
            val items = generateConfiguredImages(manager, route, request.prompt, 1, ratio)
            val file = storeGeneratedImage(uploadDir, 0, items.first())
            listOf(UIMessagePart.Image("file://${file.absolutePath}"), UIMessagePart.Text("Image created."))
        }
        CreationType.VIDEO -> {
            val account = authorizedHostedMediaAccount(settings) ?: throw MediaSetupRequired(
                "Video creation is not enabled. $MODELS_LINK → Automatic image and video creation → Review media permission. An eligible NVIDIA account is required. A model that reads videos cannot create them.")
            val result = submitVideo(account, CreationType.VIDEO, request.prompt, ratio)
            val file = storeGeneratedVideo(uploadDir, result)
            listOf(UIMessagePart.Video("file://${file.absolutePath}"), UIMessagePart.Text("Created a short silent video preview. Tap the MP4 to open it."))
        }
    }
}
