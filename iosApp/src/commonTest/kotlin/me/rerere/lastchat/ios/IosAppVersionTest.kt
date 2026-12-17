package me.rerere.lastchat.ios

import kotlin.test.Test
import kotlin.test.assertEquals

class IosAppVersionTest {
    @Test
    fun aboutVersionReadsTheBundleAndFallsBack() {
        assertEquals("1.4.9", resolveIosAppVersion(null))
        assertEquals("1.4.9", resolveIosAppVersion("  "))
        assertEquals("1.4.9", resolveIosAppVersion("\$(MARKETING_VERSION)"))
        assertEquals("1.4.9", resolveIosAppVersion("1.4.9"))
        assertEquals("2.0.0", resolveIosAppVersion(" 2.0.0 "))
    }
}
