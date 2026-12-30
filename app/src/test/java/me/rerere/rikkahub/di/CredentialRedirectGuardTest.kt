package me.rerere.rikkahub.di

import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.*
import org.junit.Test

class CredentialRedirectGuardTest {
    private val source = "https://source.example/image"
    private val target = "https://cdn.example/image"
    private fun get(url: String) = Request.Builder().url(url).get().build()

    @Test fun ordinaryUnauthenticatedCdnReadsAreAllowed() {
        val original = get(source).newBuilder().header("Accept", "image/png").build()
        val next = get(target).newBuilder().header("User-Agent", "LastChat")
            .header("Accept-Encoding", "gzip").header("Host", "cdn.example")
            .header("If-None-Match", "dummy-etag").build()
        assertFalse(shouldBlockCrossOrigin(original, next))
        assertFalse(shouldBlockCrossOrigin(get(source), get("$target?v=3")))
    }

    @Test fun arbitraryCustomHeaderBlocksCrossOriginEvenIfRemovedByRedirect() {
        val original = get(source).newBuilder().header("X-My-Custom-Value", "dummy-only").build()
        assertTrue(shouldBlockCrossOrigin(original, get(target)))
        assertTrue(shouldBlockCrossOrigin(get(source),
            get(target).newBuilder().header("X-Unconventional", "dummy-only").build()))
    }

    @Test fun bodyPreservingAndBodyDroppingRedirectsAreBothBlocked() {
        val original = Request.Builder().url(source).post("dummy private body".toRequestBody()).build()
        val preserved = original.newBuilder().url(target).build()
        val dropped = get(target)
        assertTrue(shouldBlockCrossOrigin(original, preserved))
        assertTrue(shouldBlockCrossOrigin(original, dropped))
    }

    @Test fun sameOriginRequestsContinueAndCredentialQueryOrDowngradeIsBlocked() {
        val privateRequest = get(source).newBuilder().header("X-Arbitrary", "dummy").build()
        assertFalse(shouldBlockCrossOrigin(privateRequest, privateRequest.newBuilder().url("https://source.example/next").build()))
        assertTrue(shouldBlockCrossOrigin(privateRequest, privateRequest.newBuilder().url("http://source.example/next").build()))
        assertTrue(shouldBlockCrossOrigin(get("$source?api_key=dummy"), get(target)))
        assertTrue(shouldBlockCrossOrigin(get(source).newBuilder().header("Cookie", "dummy").build(), get(target)))
    }
}
