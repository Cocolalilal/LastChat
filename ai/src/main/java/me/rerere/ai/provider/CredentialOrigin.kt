package me.rerere.ai.provider

import java.net.URI
import me.rerere.ai.provider.providers.opencode.OpenCodeEndpoint
import me.rerere.common.http.normalizeHttpUrl

private data class CredentialOrigin(val scheme: String, val host: String, val port: Int)

/** Use the same default scheme as the HTTP transport; reject malformed/user-info URLs. */
private fun originOf(url: String): CredentialOrigin? {
    val normalized = url.normalizeHttpUrl() ?: return null
    val uri = runCatching { URI(normalized) }.getOrNull() ?: return null
    if (uri.userInfo != null) return null
    val scheme = uri.scheme?.lowercase() ?: return null
    val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
    val defaultPort = when (scheme) {
        "https" -> 443
        "http" -> 80
        else -> return null
    }
    val port = if (uri.port == -1) defaultPort else uri.port
    if (port !in 1..65535) return null
    return CredentialOrigin(scheme, host, port)
}

/** Inheritance is allowed only if the effective credential destination can be verified.
 * Hosted NVIDIA has an established canonical HTTPS endpoint; Vertex and subscription
 * flows authenticate separately and may not actually use their displayed base URL. */
private fun ProviderSetting.credentialOrigin(): CredentialOrigin? {
    val url = when (this) {
        is ProviderSetting.OpenAI -> {
            if (subscriptionAccount != null) return null
            val hosted = nvidiaHostedBaseUrl()
            // Chat/list calls normalize hosted NVIDIA to HTTPS, but not every generic
            // provider operation does so. Never borrow a key into an explicitly HTTP base.
            if (hosted != null && originOf(baseUrl)?.scheme != "https") return null
            hosted ?: baseUrl
        }
        is ProviderSetting.Google -> if (!vertexAI) baseUrl else return null
        is ProviderSetting.Claude -> baseUrl
        is ProviderSetting.ComfyUI, is ProviderSetting.LiteRtLocal -> return null
    }
    // OpenCode has separate auth/mode routing and canonical inference endpoints.
    // Require an explicitly configured credential on model overrides for those routes.
    if (OpenCodeEndpoint.from(url.normalizeHttpUrl() ?: return null) != null) return null
    return originOf(url)
}

internal fun ProviderSetting.hasSameCredentialOrigin(other: ProviderSetting): Boolean {
    if (this::class != other::class) return false
    val destination = credentialOrigin() ?: return false
    return destination == other.credentialOrigin()
}
