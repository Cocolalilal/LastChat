package me.rerere.rikkahub.navigation

import org.junit.Assert.*
import org.junit.Test

class SettingsShortcutTest {
    @Test fun linksHaveOneFixedUniquePageEach() {
        assertEquals(SettingsShortcut.entries.size, SettingsShortcut.entries.map { it.slug }.toSet().size)
        for (page in SettingsShortcut.entries) {
            var called = 0
            assertTrue(SettingsShortcuts.consume(page.url) { called++; assertEquals(page, it) })
            assertEquals(1, called)
        }
    }
    @Test fun malformedReservedUrlsAreConsumedButNeverRouted() {
        for (link in listOf("lastchat://settings/", "lastchat://settings/accessibility?enable=1",
            "lastchat://settings/../../private", "lastchat://settings/%61ccessibility",
            "lastchat://settings/accessibility#grant", "lastchat://other/wifi", "LASTCHAT://settings/wifi",
            "lastchat://settings:443/nvidia", "lastchat://user@settings/home", "lastchat:javascript:thing",
            "lastchat://settings/accessibility/extra", " lastchat://settings/home ")) {
            assertTrue(link, SettingsShortcuts.consume(link) { fail("Invalid target reached navigation") })
        }
    }
    @Test fun regularUrlsAndNoNavigationHostsAreHandledSeparately() {
        assertFalse(SettingsShortcuts.consume("https://example.org") { fail() })
        assertTrue(SettingsShortcuts.consume("lastchat://settings/providers", null))
    }
    @Test fun requestInEnglishHindiOrHinglish() {
        assertEquals(SettingsShortcut.ACCESSIBILITY, SettingsShortcuts.requested("Open accessibility permission settings"))
        assertEquals(SettingsShortcut.ACCESSIBILITY, SettingsShortcuts.requested("फ़ोन कंट्रोल की सेटिंग खोलो"))
        assertEquals(SettingsShortcut.NVIDIA, SettingsShortcuts.requested("NVIDIA API key ka setting link do"))
        assertEquals(SettingsShortcut.MODELS, SettingsShortcuts.requested("मॉडल की सेटिंग खोलो"))
        assertEquals(SettingsShortcut.PROVIDERS, SettingsShortcuts.requested("Where are provider settings?"))
        assertEquals(SettingsShortcut.HOME, SettingsShortcuts.requested("ऐप की सेटिंग कहाँ है?"))
        assertEquals(SettingsShortcut.WIFI, SettingsShortcuts.requested("open Wi-Fi"))
        assertEquals(SettingsShortcut.BLUETOOTH, SettingsShortcuts.requested("ब्लूटूथ सेटिंग खोलो"))
    }
    @Test fun localCommandsDoNotDependOnNetworkOrModel() {
        assertEquals(SettingsShortcut.VOICE, SettingsShortcuts.requested("/settings voice"))
        assertEquals(SettingsShortcut.HOME, SettingsShortcuts.requested("/settings"))
        assertEquals(SettingsShortcut.ACCESSIBILITY, SettingsShortcuts.requested("accessiblity kholo"))
        assertEquals(SettingsShortcut.SEARCH, SettingsShortcuts.requested("/settings search providers"))
        assertNull(SettingsShortcuts.requested("/settingsish"))
    }
    @Test fun legacyBackupLinkIsConsumedLocallyWithoutAdvertisingRemoteAccess() {
        assertEquals(SettingsShortcut.BACKUP, SettingsShortcuts.requested("open backup settings"))
        assertTrue(SettingsShortcuts.consume(SettingsShortcut.BACKUP.url, null))
        assertTrue(SettingsShortcuts.linkHint.contains("Legacy unavailable settings links remain on-device"))
        assertFalse(SettingsShortcuts.linkHint.substringBefore(". Legacy").contains("backup"))
    }
    @Test fun ordinaryOrQuotedContentDoesNotSuggestOpeningSettings() {
        listOf("hii","my API key fails", "open YouTube", "never open model settings", "settings mat khol",
            "सेटिंग मत खोलो", "https://example.org/settings", "`open settings`", "open "+"x".repeat(240)+" settings")
            .forEach { assertNull(it, SettingsShortcuts.requested(it)) }
    }
}
