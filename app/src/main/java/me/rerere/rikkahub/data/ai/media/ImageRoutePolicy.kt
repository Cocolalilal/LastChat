package me.rerere.rikkahub.data.ai.media

internal enum class MediaRouteKind { IMAGE_ENDPOINT, IMAGE_CHAT, COMFY_WORKFLOW, NVIDIA_COSMOS }

/** Select one route before sending the request. Never switch providers after network submission. */
internal data class ImageRouteCandidate<ID, T>(
    val id: ID,
    val route: T,
    val configured: Boolean,
    val acceptsReference: Boolean,
    val localWorkflow: Boolean = false,
)

internal fun <ID, T> selectConfiguredImageRoute(
    candidates: List<ImageRouteCandidate<ID, T>>,
    preferred: ID?,
    automatic: Boolean,
    withReference: Boolean = false,
): T? {
    val eligible = candidates.filter { it.configured && (!withReference || it.acceptsReference) }
    eligible.firstOrNull { it.id == preferred }?.let { return it.route }
    if (!automatic) return null
    return eligible.firstOrNull { it.localWorkflow }?.route ?: eligible.firstOrNull()?.route
}

/** No failover: failures after submission may have consumed quota. */
internal suspend fun <T> dispatchConfiguredImageRoute(
    kind: MediaRouteKind, direct: suspend () -> T, chat: suspend () -> T,
): T = when (kind) {
    MediaRouteKind.IMAGE_ENDPOINT, MediaRouteKind.COMFY_WORKFLOW, MediaRouteKind.NVIDIA_COSMOS -> direct()
    MediaRouteKind.IMAGE_CHAT -> chat()
}
