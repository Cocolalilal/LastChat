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
    @Test fun chatAutomaticDoesNotSilentlySelectPotentiallyBillableRemoteModels() {
        val local = ImageRouteCandidate("local", "L", true, false, localWorkflow = true)
        val remote = ImageRouteCandidate("remote", "R", true, false)
        val nvidia = ImageRouteCandidate("consented-nvidia", "N", true, false, authorizedHosted = true)
        val disabled = ImageRouteCandidate("disabled", "D", false, false, authorizedHosted = true)
        assertNull(selectChatImageRoute(listOf(remote), "remote", automatic = true, explicitCommand = false))
        assertNull(selectChatImageRoute(listOf(remote), null, automatic = true, explicitCommand = true))
        assertEquals("R", selectChatImageRoute(listOf(remote), "remote", automatic = false, explicitCommand = true))
        assertEquals("L", selectChatImageRoute(listOf(remote, nvidia, local), "remote", automatic = true, explicitCommand = false))
        assertEquals("N", selectChatImageRoute(listOf(remote, nvidia), "remote", automatic = true, explicitCommand = false))
        assertEquals("N", selectChatImageRoute(listOf(nvidia, local), "consented-nvidia", automatic = false, explicitCommand = true))
        assertNull(selectChatImageRoute(listOf(local, nvidia), null, automatic = false, explicitCommand = false))
        assertNull(selectChatImageRoute(listOf(disabled), null, automatic = true, explicitCommand = false))
    }
}
