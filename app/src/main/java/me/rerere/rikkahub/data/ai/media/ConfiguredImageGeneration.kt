package me.rerere.rikkahub.data.ai.media

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.*
import me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.ImageGenerationItem
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.common.http.urlHostOrNull
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findProvider

internal data class ConfiguredImageRoute(
    val model: Model,
    val provider: ProviderSetting,
    val kind: MediaRouteKind,
    val canUseReference: Boolean,
) {
    val label get() = "${provider.name} · ${model.displayName.ifBlank { model.modelId }} · " +
        when (kind) {
            MediaRouteKind.IMAGE_ENDPOINT -> "Image generation API"
            MediaRouteKind.IMAGE_CHAT -> "Image-output chat API"
            MediaRouteKind.COMFY_WORKFLOW -> "ComfyUI workflow"
            MediaRouteKind.NVIDIA_COSMOS -> "NVIDIA media API"
        }
}

private fun ProviderSetting.ComfyUI.hasImageWorkflow(): Boolean {
    val nodes = runCatching { Json.parseToJsonElement(workflowJson) as? JsonObject }.getOrNull() ?: return false
    fun hasInput(preferred: String, keys: Set<String>): Boolean = if (preferred.isNotBlank()) {
        (nodes[preferred] as? JsonObject)?.get("inputs") is JsonObject
    } else nodes.values.any { node ->
        ((node as? JsonObject)?.get("inputs") as? JsonObject)?.keys?.any { it in keys } == true
    }
    val imageOutput = nodes.values.any { node ->
        val type = ((node as? JsonObject)?.get("class_type") as? JsonPrimitive)?.contentOrNull.orEmpty().lowercase()
        type.contains("saveimage") || type.contains("previewimage")
    }
    return imageOutput && hasInput(promptNodeId, setOf("text", "prompt", "positive")) &&
        hasInput(modelNodeId, setOf("ckpt_name", "model_name"))
}

private fun ProviderSetting.hasGenerationCredentials(): Boolean = when (this) {
    is ProviderSetting.ComfyUI -> hasImageWorkflow() && baseUrl.urlHostOrNull() != null
    is ProviderSetting.Google -> if (vertexAI) privateKey.isNotBlank() && serviceAccountEmail.isNotBlank() && projectId.isNotBlank()
        else baseUrl.urlHostOrNull() != null && (legacyApiKey().isNotBlank() || buildEffectiveApiKeyPool().isNotEmpty())
    is ProviderSetting.OpenAI -> {
        val host = baseUrl.urlHostOrNull()?.lowercase()
        host != null && (host in setOf("localhost", "127.0.0.1", "::1", "[::1]") ||
            legacyApiKey().isNotBlank() || buildEffectiveApiKeyPool().isNotEmpty())
    }
    else -> false
}

/** Uses only stored provider/model configurations. Input vision never establishes image output capability. */
internal fun configuredImageRoutes(settings: Settings): List<ConfiguredImageRoute> =
    (listOfNotNull(authorizedHostedMediaAccount(settings)?.let { owner ->
        ConfiguredImageRoute(
            Model(modelId = CosmosMediaClient.MODEL, displayName = "Cosmos3 Nano", type = ModelType.IMAGE,
                id = cosmosImageModelId(owner.id),
                outputModalities = listOf(Modality.IMAGE)),
            owner, MediaRouteKind.NVIDIA_COSMOS, canUseReference = false,
        )
    }) + settings.providers.filter { it.enabled }.flatMap { owner ->
        owner.models.mapNotNull { model ->
            if (model.isNvidiaAuto() || model.modelId.isBlank()) return@mapNotNull null
            // Avoid automatic credential inheritance across model-level endpoint overrides.
            if (model.providerOverwrite != null && model.id != settings.imageGenerationModelId) return@mapNotNull null
            val provider = model.findProvider(listOf(owner)) ?: return@mapNotNull null
            if (!provider.enabled || !provider.hasGenerationCredentials()) return@mapNotNull null
            val outputsImage = Modality.IMAGE in model.outputModalities
            val declared = model.type == ModelType.IMAGE || outputsImage && model.type == ModelType.CHAT
            if (!declared) return@mapNotNull null
            val method = model.imageGenerationMethod ?: if (model.type == ModelType.CHAT && outputsImage)
                ImageGenerationMethod.MULTIMODAL else ImageGenerationMethod.DIFFUSION
            val kind = when (provider) {
                is ProviderSetting.ComfyUI ->
                    if (method == ImageGenerationMethod.DIFFUSION) MediaRouteKind.COMFY_WORKFLOW else null
                is ProviderSetting.Google ->
                    if (method == ImageGenerationMethod.MULTIMODAL) MediaRouteKind.IMAGE_CHAT else MediaRouteKind.IMAGE_ENDPOINT
                is ProviderSetting.OpenAI -> {
                    // A model from NVIDIA’s chat catalog does not implement an image-output endpoint.
                    // The separate consented media adapter is registered above.
                    if (provider.baseUrl.urlHostOrNull()?.lowercase() == "integrate.api.nvidia.com" ||
                        provider.isNvidiaNim() || provider.subscriptionAccount != null ||
                        OpenCodeEndpoint.from(provider.baseUrl) != null) null
                    else if (method == ImageGenerationMethod.DIFFUSION) MediaRouteKind.IMAGE_ENDPOINT
                    else if (!provider.useResponseApi) MediaRouteKind.IMAGE_CHAT else null
                }
                else -> null
            } ?: return@mapNotNull null
            if (kind == MediaRouteKind.IMAGE_CHAT && !outputsImage) return@mapNotNull null
            // Image chat is the only implemented image-to-image input path.
            ConfiguredImageRoute(model, provider, kind,
                canUseReference = kind == MediaRouteKind.IMAGE_CHAT && Modality.IMAGE in model.inputModalities)
        }
    }).distinctBy { it.model.id }

internal fun resolveConfiguredImageRoute(settings: Settings, withReference: Boolean = false): ConfiguredImageRoute? =
    selectConfiguredImageRoute(
        configuredImageRoutes(settings).map { route ->
            val local = route.provider is ProviderSetting.ComfyUI &&
                route.provider.baseUrl.urlHostOrNull()?.lowercase() in setOf("localhost", "127.0.0.1", "::1", "[::1]")
            ImageRouteCandidate(route.model.id, route, true, route.canUseReference, local)
        }, settings.imageGenerationModelId, settings.imageGenerationAutoRouting, withReference,
    )

/** Unlike the dedicated generator page, chat does not auto-select an
 * arbitrary remote configured model. The NVIDIA route exists only after
 * explicit account-bound media opt-in; vision input is not an output route. */
internal fun resolveChatImageRoute(settings: Settings, explicitCommand: Boolean): ConfiguredImageRoute? =
    selectChatImageRoute(
        configuredImageRoutes(settings).map { route ->
            val local = route.provider is ProviderSetting.ComfyUI &&
                route.provider.baseUrl.urlHostOrNull()?.lowercase() in setOf("localhost", "127.0.0.1", "::1", "[::1]")
            ImageRouteCandidate(route.model.id, route, true, route.canUseReference,
                localWorkflow = local, authorizedHosted = route.kind == MediaRouteKind.NVIDIA_COSMOS)
        }, settings.imageGenerationModelId, settings.imageGenerationAutoRouting, explicitCommand,
    )

internal const val IMAGE_ROUTE_UNAVAILABLE =
    "No compatible image generator is enabled for this request. [Open Models](lastchat://settings/models) → Image generation: choose an image-output model or enable the NVIDIA media account. Vision-only chat models cannot create images."

/** A single resolved provider/model is invoked once. No silent paid fallback or model swap. */
internal suspend fun generateConfiguredImages(
    manager: ProviderManager,
    route: ConfiguredImageRoute,
    prompt: String,
    count: Int,
    aspectRatio: ImageAspectRatio,
    referenceUrl: String? = null,
): List<ImageGenerationItem> {
    require(referenceUrl == null || route.canUseReference) { "This route cannot edit a reference image." }
    val model = route.model
    val provider = route.provider
    if (route.kind == MediaRouteKind.NVIDIA_COSMOS) {
        require(count == 1) { "Cosmos returns one image per request. Set the count to 1; no generation was submitted." }
        val data = CosmosMediaClient.generate(provider as ProviderSetting.OpenAI, CreationType.IMAGE, prompt, aspectRatio)
        return listOf(ImageGenerationItem(data, "image/jpeg"))
    }
    val instance = manager.getProviderByType(provider)
    val wanted = count.coerceIn(1, 4)
    val images = dispatchConfiguredImageRoute(route.kind,
        direct = {
            instance.generateImage(
                provider, ImageGenerationParams(model, prompt, numOfImages = wanted, aspectRatio = aspectRatio,
                    customHeaders = model.customHeaders, customBody = model.customBodies),
            ).items
        },
        chat = {
            val parts = buildList<UIMessagePart> {
                referenceUrl?.let { add(UIMessagePart.Image(it)) }
                val shape = when (aspectRatio) {
                    ImageAspectRatio.SQUARE -> "1:1"
                    ImageAspectRatio.LANDSCAPE -> "16:9"
                    ImageAspectRatio.PORTRAIT -> "9:16"
                }
                add(UIMessagePart.Text("$prompt\nRequested still image count: $wanted; aspect ratio: $shape. Return actual images, not a description."))
            }
            val reply = instance.generateText(provider, listOf(UIMessage(role = MessageRole.USER, parts = parts)),
                TextGenerationParams(model = model, tools = emptyList(),
                    customHeaders = model.customHeaders, customBody = model.customBodies))
            reply.choices.flatMap { choice ->
                choice.message?.parts.orEmpty().filterIsInstance<UIMessagePart.Image>()
            }.map { part -> ImageGenerationItem(part.url, "image/png") }
        },
    )
    return images.filter { it.data.isNotBlank() }.take(wanted).also {
        check(it.isNotEmpty()) { "The selected provider returned no images. No alternative provider was contacted." }
    }
}
