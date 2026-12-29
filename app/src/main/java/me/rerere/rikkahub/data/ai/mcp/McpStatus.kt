package me.rerere.rikkahub.data.ai.mcp

sealed class McpStatus {
    object Idle : McpStatus()
    object Connecting : McpStatus()
    object Connected : McpStatus()
    class Error(val message: String, val networkUnreachable: Boolean = false) : McpStatus()
}

internal const val MCP_NETWORK_RETRY = "Could not reach the plugin server. Check your connection or Private DNS, then retry."

internal fun Throwable.isMcpNetworkUnreachable(): Boolean =
    generateSequence(this) { it.cause }.take(12).any {
        it is java.net.UnknownHostException || it is java.net.ConnectException ||
            it is java.net.NoRouteToHostException || it is java.net.SocketTimeoutException
    }

internal fun Throwable.asMcpConnectionError(fallback: String): McpStatus.Error =
    if (isMcpNetworkUnreachable()) McpStatus.Error(MCP_NETWORK_RETRY, true)
    else McpStatus.Error(message ?: fallback)
