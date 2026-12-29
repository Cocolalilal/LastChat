package me.rerere.rikkahub.data.ai.media

internal enum class MediaRouteKind { IMAGE_ENDPOINT, IMAGE_CHAT, COMFY_WORKFLOW, NVIDIA_COSMOS }

/** Select one route before sending the request. Never switch providers after network submission. */
internal data class ImageRouteCandidate<ID, T>(
    val id: ID,
    val route: T,
    val configured: Boolean,
    val acceptsReference: Boolean,
    val localWorkflow: Boolean = false,
    val authorizedHosted: Boolean = false,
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

/** Chat natural-language auto-routing must not choose an arbitrary remote
 * generator or surprise the user with a potentially billable fallback.
 * Explicit slash commands may use a deliberately selected configured model.
 * Local workflows and account-consented NVIDIA media are the only auto routes.
 */
internal fun <ID, T> selectChatImageRoute(
    candidates: List<ImageRouteCandidate<ID, T>>,
    preferred: ID?,
    automatic: Boolean,
    explicitCommand: Boolean,
): T? {
    if (!automatic && !explicitCommand) return null
    val eligible = candidates.filter { it.configured }
    if (explicitCommand) eligible.firstOrNull { it.id == preferred }?.let { return it.route }
    val approved = eligible.filter { it.localWorkflow || it.authorizedHosted }
    return selectConfiguredImageRoute(approved, preferred, automatic = true)
}

/** No failover: failures after submission may have consumed quota. */
internal suspend fun <T> dispatchConfiguredImageRoute(
    kind: MediaRouteKind, direct: suspend () -> T, chat: suspend () -> T,
): T = when (kind) {
    MediaRouteKind.IMAGE_ENDPOINT, MediaRouteKind.COMFY_WORKFLOW, MediaRouteKind.NVIDIA_COSMOS -> direct()
    MediaRouteKind.IMAGE_CHAT -> chat()
}
