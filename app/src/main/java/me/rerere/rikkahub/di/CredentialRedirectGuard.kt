package me.rerere.rikkahub.di

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/** OkHttp drops Authorization on cross-host redirects but arbitrary authentication headers can
 * remain. Refuse a cross-origin follow-up for a credential-bearing call before network writes. */
internal class CredentialRedirectGuard : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val next = chain.request()
        if (shouldBlockCrossOrigin(chain.call().request(), next)) {
            throw IOException("Private cross-origin redirect blocked; use the verified endpoint directly.")
        }
        return chain.proceed(next)
    }
}

// Standard transport and cache headers are normally added by OkHttp or a CDN client.
// A user-defined header can contain a secret under any name, so unknown names fail closed.
private val ordinaryReadHeaders = setOf(
    "accept", "accept-charset", "accept-encoding", "accept-language", "cache-control",
    "connection", "content-length", "content-type", "host", "if-match", "if-modified-since",
    "if-none-match", "if-range", "if-unmodified-since", "pragma", "range",
    "transfer-encoding", "user-agent", "te", "upgrade-insecure-requests",
)

internal fun shouldBlockCrossOrigin(original: Request, next: Request): Boolean {
    val changed = original.url.host != next.url.host ||
        original.url.scheme != next.url.scheme || original.url.port != next.url.port
    if (!changed) return false
    // Redirects such as 307/308 can replay a private request body; even redirects that
    // convert POST to GET must not silently change the recipient of a private task.
    val privateMethod = listOf(original, next).any {
        it.body != null || it.method !in setOf("GET", "HEAD")
    }
    val privateHeader = (original.headers.names() + next.headers.names()).any {
        it.lowercase() !in ordinaryReadHeaders
    }
    val privateQuery = (original.url.queryParameterNames + next.url.queryParameterNames).any(::isCredentialName)
    return privateMethod || privateHeader || privateQuery
}

internal fun isCredentialName(name: String): Boolean {
    val n = name.lowercase()
    return n in setOf("authorization", "proxy-authorization", "cookie", "key",
        "x-api-key", "api-key", "apikey", "x-goog-api-key") ||
        n.contains("token") || n.contains("secret") ||
        n.contains("credential") || n.contains("authorization") ||
        n.contains("api_key") || n.contains("api-key")
}
