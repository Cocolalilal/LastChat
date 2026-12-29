package me.rerere.rikkahub.data.ai.media

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ImageRoutePolicyTest {
    private val routes = listOf(
        ImageRouteCandidate("disabled", "D", false, true),
        ImageRouteCandidate("still", "S", true, false),
        ImageRouteCandidate("reference", "R", true, true),
        ImageRouteCandidate("local", "L", true, false, true),
    )

    @Test fun dispatchCallsOnlyTheSelectedRouteAndNeverFallsBackAfterFailure() = runBlocking {
        var direct = 0
        var chat = 0
        assertEquals("image", dispatchConfiguredImageRoute(MediaRouteKind.IMAGE_CHAT,
            direct = { direct++; "other" }, chat = { chat++; "image" }))
        assertEquals(0, direct); assertEquals(1, chat)
        val result = runCatching {
            dispatchConfiguredImageRoute(MediaRouteKind.IMAGE_ENDPOINT,
                direct = { direct++; error("provider request failed") }, chat = { chat++; "image" })
        }
        assertTrue(result.isFailure); assertEquals(1, direct); assertEquals(1, chat)
    }

    @Test fun manualAndAutoRespectPreferredConfiguredModel() {
        assertEquals("S", selectConfiguredImageRoute(routes, "still", false))
        assertEquals("S", selectConfiguredImageRoute(routes, "still", true))
        assertNull(selectConfiguredImageRoute(routes, "disabled", false))
        assertNull(selectConfiguredImageRoute(routes, "missing", false))
    }
    @Test fun automaticPrefersConfiguredLocalWithoutInventingRoutes() {
        assertEquals("L", selectConfiguredImageRoute(routes, "missing", true))
        assertEquals("L", selectConfiguredImageRoute(routes, "disabled", true))
        assertNull(selectConfiguredImageRoute(routes.filter { !it.configured }, "missing", true))
    }
    @Test fun referencesNeedActualImageInputPlusOutputRoute() {
        assertNull(selectConfiguredImageRoute(routes, "still", false, true))
        assertEquals("R", selectConfiguredImageRoute(routes, "still", true, true))
        assertEquals("R", selectConfiguredImageRoute(routes, "local", true, true))
    }
}
