package me.rerere.rikkahub.data.ai.mcp

import java.net.URI

/** Official public endpoints only; never identify a connection by its display name. */
internal object CanvaMcp {
    const val ENDPOINT = "https://api.canva.com/connect/v1/mcp"
    const val LEGACY = "https://mcp.canva.com/mcp"
    const val GUIDE = "https://www.canva.dev/docs/apps/mcp/access/"
    const val SETUP_NOTE = "LastChat needs a Canva-registered OAuth client before you can sign in. " +
        "This is app setup, not a problem with your Canva password or NVIDIA key."
    const val CALLBACK = "lastchat://mcp-oauth-callback"

    fun matches(url: String, endpoint: String): Boolean = runCatching {
        val actual = URI(url.trim()); val expected = URI(endpoint)
        actual.scheme.equals("https", true) && actual.host.equals(expected.host, true) &&
            actual.rawUserInfo == null && actual.port == -1 && actual.rawQuery == null &&
            actual.rawFragment == null && actual.rawPath.removeSuffix("/") == expected.rawPath
    }.getOrDefault(false)

    // A public client ID metadata document, never a bearer token or client secret.
    fun publicClientId(value: String): String? = value.trim().takeIf {
        runCatching {
            val uri = URI(it)
            uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
                uri.rawFragment == null && uri.rawQuery == null && uri.rawPath.length > 1
        }.getOrDefault(false)
    }

    fun needsSetup(server: McpServerConfig, configuredClient: String): Boolean =
        server.commonOptions.authMode == McpAuthMode.OAUTH && matches(server.endpointUrl, ENDPOINT) &&
            publicClientId(configuredClient) == null

    fun isLegacyPreset(server: McpServerConfig): Boolean =
        server is McpServerConfig.StreamableHTTPServer && matches(server.url, LEGACY) &&
            server.commonOptions.authMode == McpAuthMode.OAUTH &&
            server.commonOptions.headers.isEmpty() && server.commonOptions.presetId in setOf(null, "canva")

    fun repaired(server: McpServerConfig): McpServerConfig {
        if (server !is McpServerConfig.StreamableHTTPServer || !isLegacyPreset(server)) return server
        return server.copy(url = ENDPOINT, commonOptions = server.commonOptions.copy(
            enable = false, tools = emptyList(), presetId = "canva",
        ))
    }

    fun urlForImport(url: String, type: String, auth: String?, hasHeaders: Boolean): String =
        if (type != "sse" && !hasHeaders && (auth == null || auth == "oauth") && matches(url, LEGACY)) ENDPOINT
        else url
}
