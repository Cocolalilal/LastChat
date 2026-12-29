package me.rerere.rikkahub.ui.pages.chat

import me.rerere.tts.provider.android.LocalTtsVoice
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class LiveVoicePolicyTest {
    private val hindi = Locale.forLanguageTag("hi-IN")
    private fun v(id: String, tag: String = "hi-IN", quality: Int = 200, latency: Int = 10,
                  network: Boolean = false, installed: Boolean = true) =
        LocalTtsVoice(id, tag, quality, latency, network, installed)

    @Test fun noCloudFallback() = assertTrue(installedLiveVoices(listOf(v("network", network = true)), hindi).isEmpty())
    @Test fun noMissingVoice() = assertTrue(installedLiveVoices(listOf(v("missing", installed = false)), hindi).isEmpty())
    @Test fun noCrossLanguageVoice() = assertTrue(installedLiveVoices(listOf(v("wrong", "en-IN")), hindi).isEmpty())
    @Test fun prefersMatchingRegionalVoiceThenQualityThenSpeed() {
        val voices = listOf(v("regional", "hi", 500), v("slow", quality = 200, latency = 30),
            v("fast"), v("best", quality = 300))
        assertEquals(listOf("best", "fast", "slow", "regional"), installedLiveVoices(voices, hindi).map { it.name })
    }
    @Test fun offlineAutoUsesHighestRankedVoice() = assertEquals("first", selectLiveVoice(listOf(v("first"), v("second")), "second", LiveVoicePreset.Auto)?.name)
    @Test fun neverInventsGender() = assertNull(selectLiveVoice(listOf(v("generic")), null, LiveVoicePreset.Masculine))
    @Test fun chooseNamedFeminineSlot() = assertEquals("chosen", selectLiveVoice(listOf(v("x"), v("chosen")), "chosen", LiveVoicePreset.Feminine)?.name)
    @Test fun removedSavedVoiceRequiresReselection() = assertNull(selectLiveVoice(emptyList(), "removed", LiveVoicePreset.Feminine))
    @Test fun supportsMultilingualAndExplicitLocale() {
        assertTrue(liveInputSupports(listOf("multilingual"), hindi))
        assertTrue(liveInputSupports(listOf("hi_IN"), hindi))
        assertFalse(liveInputSupports(listOf("en"), hindi))
    }
    @Test fun hindiSentenceStreamsBeforeEndOfMessage() = assertEquals("नमस्ते।".length, speakablePrefixLength("नमस्ते। मैं", false))
    @Test fun hindiDoubleDandaStreams() = assertEquals(3, speakablePrefixLength("है॥ आगे", false))
    @Test fun noSendOnDismissOrBackgroundOrSilence() {
        assertNull(liveFinalTranscript("unfinished", userEnded = true, foreground = true))
        assertNull(liveFinalTranscript("late", userEnded = false, foreground = false))
        assertNull(liveFinalTranscript("  ", userEnded = false, foreground = true))
        assertEquals("नमस्ते", liveFinalTranscript(" नमस्ते ", userEnded = false, foreground = true))
    }
}
