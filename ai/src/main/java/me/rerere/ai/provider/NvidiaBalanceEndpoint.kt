package me.rerere.ai.provider

import java.net.URI

/** getBalance takes a user-configurable path. Use the same verified HTTPS origin as
 * hosted NVIDIA chat/discovery before constructing an authenticated request.
 * [hostedBase] must come from nvidiaHostedBaseUrl(), not the user-supplied raw URL. */
internal fun nvidiaBalanceEndpoint(hostedBase: String, path: String): String {
    val safeError = "A hosted NVIDIA balance URL must use the same HTTPS origin."
    val base = URI("$hostedBase/")
    val raw = path.trim()
    val ref = runCatching { URI(raw) }.getOrNull()
    require(raw.isNotEmpty() && ref != null && !raw.startsWith("//") && ref.rawFragment == null) { safeError }
    val uri = runCatching {
        if (ref.isAbsolute) ref else base.resolve(raw.removePrefix("/"))
    }.getOrNull()
    require(uri != null && uri.scheme.equals("https", ignoreCase = true) && uri.rawUserInfo == null &&
        uri.host.equals(base.host, ignoreCase = true) && (uri.port == -1 || uri.port == 443)
    ) { safeError }
    return uri.toASCIIString()
}
