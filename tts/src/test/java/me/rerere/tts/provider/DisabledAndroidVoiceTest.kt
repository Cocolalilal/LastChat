package me.rerere.tts.provider

import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import me.rerere.tts.provider.android.disabledAndroidSpeech
import org.junit.Assert.*
import org.junit.Test

class DisabledAndroidVoiceTest {
    @Test fun androidSpeechNeverEmitsAudio() = runBlocking {
        var emitted = false
        val failure = runCatching { disabledAndroidSpeech().collect { emitted = true } }.exceptionOrNull()
        assertFalse(emitted)
        assertTrue(failure is IllegalStateException)
        assertTrue(failure?.message?.contains("text-only") == true)
    }
}
