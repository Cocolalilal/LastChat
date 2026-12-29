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

    @Test fun recordingStopsOnPauseAndIdlePermissionPromptRemainsUsable() {
        assertTrue(shouldCloseLiveVoiceForVisibility(stopped = false, paused = true, captureActive = true))
        assertFalse(shouldCloseLiveVoiceForVisibility(stopped = false, paused = true, captureActive = false))
        assertTrue(shouldCloseLiveVoiceForVisibility(stopped = true, paused = false, captureActive = true))
        assertTrue(shouldCloseLiveVoiceForVisibility(stopped = true, paused = false, captureActive = false))
        assertFalse(shouldCloseLiveVoiceForVisibility(stopped = false, paused = false, captureActive = true))
    }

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
    @Test fun nativeRecognitionNeverAutoRestarts() {
        assertFalse(shouldResumeLiveCapture(true,true,false,false,false,true,false,true,1,1,1))
    }
    @Test fun resumesOnlyAfterCompleteReply() {
        assertTrue(shouldResumeLiveCapture(true,true,true,false,false,true,false,true,2,2,1))
        assertFalse(shouldResumeLiveCapture(true,true,true,false,false,true,true,true,2,2,1))
        assertFalse(shouldResumeLiveCapture(true,true,true,false,false,true,false,true,1,2,1))
        assertFalse(shouldResumeLiveCapture(true,true,true,false,false,true,false,true,0,0,1))
        assertFalse(shouldResumeLiveCapture(true,true,true,true,false,true,false,true,1,1,1))
        assertFalse(shouldResumeLiveCapture(true,true,true,false,true,true,false,true,1,1,1))
        assertFalse(shouldResumeLiveCapture(true,true,true,false,false,true,false,true,1,1,12))
    }
    @Test fun picksVerifiedRecommendedLanguagePacks() {
        assertEquals("sherpa-streaming-indic-lekhan-hi-320ms", recommendedLivePack("hi"))
        assertEquals("sherpa-streaming-zipformer-en-2023-06-26", recommendedLivePack("en"))
        assertNull(recommendedLivePack("fr"))
    }
}
