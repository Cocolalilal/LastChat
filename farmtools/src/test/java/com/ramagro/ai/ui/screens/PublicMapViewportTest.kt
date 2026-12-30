package com.ramagro.ai.ui.screens

import org.junit.Assert.*
import org.junit.Test

class PublicMapViewportTest {
    @Test fun noNetworkUntilOptInAndPublicContext() {
        assertFalse(PublicMapViewport.allowed(false, true, false, false, false))
        assertFalse(PublicMapViewport.allowed(true, false, false, false, false))
        assertFalse(PublicMapViewport.allowed(true, true, true, false, false))
        assertFalse(PublicMapViewport.allowed(true, true, false, true, false))
        assertFalse(PublicMapViewport.allowed(true, true, false, false, true))
        assertTrue(PublicMapViewport.allowed(true, true, false, false, false))
    }

    @Test fun exactVisibleViewportNoPrefetch() {
        val visible = PublicMapViewport.visible(11, 100 * 256.0, 90 * 256.0, 512, 256)
        assertEquals(setOf(PublicMapTile(11, 100, 90), PublicMapTile(11, 101, 90)), visible.toSet())
        assertEquals("https://tile.openstreetmap.org/11/100/90.png", PublicMapTile(11, 100, 90).url)
    }

    @Test fun partialTileBoundsAndCap() {
        val visible = PublicMapViewport.visible(11, 100 * 256.0 + 12, 90 * 256.0 + 12, 256, 256)
        assertEquals(4, visible.size)
        assertEquals(36, PublicMapViewport.visible(15, 100 * 256.0, 90 * 256.0, 8192, 8192).size)
    }

    @Test fun invalidOrPrivateZoomNeverFetches() {
        assertTrue(PublicMapViewport.visible(16, 0.0, 0.0, 256, 256).isEmpty())
        assertTrue(PublicMapViewport.visible(11, Double.NaN, 0.0, 256, 256).isEmpty())
        assertTrue(PublicMapViewport.visible(11, 0.0, 0.0, 1, 256).isEmpty())
        assertTrue(PublicMapViewport.visible(11, -5000.0, 0.0, 256, 256).isEmpty())
        assertTrue(PublicMapViewport.visible(11, 2048 * 256.0, 0.0, 256, 256).isEmpty())
    }
}
