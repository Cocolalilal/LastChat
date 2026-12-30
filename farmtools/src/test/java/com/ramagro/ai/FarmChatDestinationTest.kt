package com.ramagro.ai
import org.junit.Assert.*
import org.junit.Test
class FarmChatDestinationTest {
    @Test fun exactNativeNavigationOnly() {
        FarmChatDestination.entries.forEach { assertEquals(it, FarmChatDestination.fromUrl(it.url)); assertEquals(it, FarmChatDestination.fromRoute(it.route)) }
        listOf("lastchat://farm/scanner?upload=true", "lastchat://farm/../settings", "lastchat://farm/report", "https://farm/map", "lastchat://farm/map#x", "lastchat://farm/map/").forEach { assertNull(FarmChatDestination.fromUrl(it)) }
        assertNull(FarmChatDestination.fromRoute("report"))
    }
}
