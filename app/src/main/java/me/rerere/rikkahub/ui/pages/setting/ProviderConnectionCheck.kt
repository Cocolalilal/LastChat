package me.rerere.rikkahub.ui.pages.setting

internal enum class ConnectionTestMode { NEED_KEY, NEED_MODEL, CATALOG, CHAT }

internal fun connectionTestMode(hostedNvidia: Boolean, hasKey: Boolean, hasChatModel: Boolean) = when {
    hostedNvidia && !hasKey -> ConnectionTestMode.NEED_KEY
    hasChatModel -> ConnectionTestMode.CHAT
    hostedNvidia -> ConnectionTestMode.CATALOG
    else -> ConnectionTestMode.NEED_MODEL
}

/**
 * Catalog discovery is read-only; never substitute an inference request, even if discovery fails.
 * Returns the catalog count for GET, null for an explicitly requested chat test.
 */
internal suspend fun runConnectionCheck(
    mode: ConnectionTestMode, listModels: suspend () -> Int, testChat: suspend () -> Unit,
): Int? = when (mode) {
    ConnectionTestMode.CATALOG -> listModels()
    ConnectionTestMode.CHAT -> { testChat(); null }
    ConnectionTestMode.NEED_KEY, ConnectionTestMode.NEED_MODEL ->
        error("Complete the provider configuration before testing.")
}
