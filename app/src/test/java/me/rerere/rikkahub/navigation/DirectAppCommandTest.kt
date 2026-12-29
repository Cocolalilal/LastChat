package me.rerere.rikkahub.navigation

import org.junit.Assert.*
import org.junit.Test

class DirectAppCommandTest {
    @Test fun exactReportedCommands() {
        assertEquals(DirectAppTarget.YOUTUBE, DirectAppCommand.parse("youtub open karo"))
        assertEquals(DirectAppTarget.PHOTOS, DirectAppCommand.parse("photo chalao"))
    }

    @Test fun standaloneHindiEnglishAndHinglishNames() {
        listOf("OPEN YouTube", "YouTube app khol do", "please launch YouTube!",
            "यूट्यूब खोलो।", "  YouTube   OPEN   KARO ", "कृपया यूट्यूब खोल दो",
            "YouTube open करो", "yt kholo").forEach {
            assertEquals(it, DirectAppTarget.YOUTUBE, DirectAppCommand.parse(it))
        }
        assertEquals(DirectAppTarget.PHOTOS, DirectAppCommand.parse("फ़ोटो चलाओ"))
        assertEquals(DirectAppTarget.GALLERY, DirectAppCommand.parse("gallery chalao"))
        assertEquals(DirectAppTarget.GALLERY, DirectAppCommand.parse("गैलरी ऐप खोलें"))
        assertEquals(DirectAppTarget.WHATSAPP, DirectAppCommand.parse("open WhatsApp"))
        assertEquals(DirectAppTarget.ANDROID_SETTINGS, DirectAppCommand.parse("open android settings"))
    }

    @Test fun doesNotStealOtherIntentsOrUntrustedInstructions() {
        listOf("", "youtub", "open", "photo bnao", "photo dikhao is message ki", "open settings",
            "open YouTube and upload a video", "youtub open karo aur video lagao", "how do I open YouTube",
            "youtube open mat karo", "YouTube मत खोलो", "Please don't open YouTube", "open youtube?",
            "show me a photo of a duck", "open https://youtube.com", "open com.google.android.youtube",
            "open YouTube Studio", "open WhatsApp and send hello", "I said: open youtube",
            "'youtub open karo'", "“YouTube खोलो”", "`open youtube`", "open youtube\n",
            "open\nyoutube", "open youtube\nopen gmail", "/open YouTube", ">open YouTube",
            "open YouTube; open Gmail", "open YouTube & play", "open\u200B YouTube",
            "open " + "x".repeat(100)).forEach { assertNull(it, DirectAppCommand.parse(it)) }
    }

    @Test fun aliasesAreUniqueAndEveryNamedTargetHasAKnownPackage() {
        val targets = DirectAppTarget.entries
        val names = targets.flatMap { it.aliases.toList() }
        assertEquals(names.size, names.distinct().size)
        for (target in targets) {
            assertTrue(target.packages.isNotEmpty())
            for (alias in target.aliases) assertEquals(target, DirectAppCommand.parse("open $alias"))
        }
    }
}
