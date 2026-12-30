package me.rerere.asr

import org.junit.Assert.*
import org.junit.Test

class DisabledASRControllerTest {
    @Test fun startFailsClosedAndNeverCapturesOrCallsBack() {
        val controller = DisabledASRController()
        var called = false
        controller.start { called = true }
        assertFalse(called)
        assertFalse(controller.needsAudioFocus)
        assertFalse(controller.state.value.isAvailable)
        assertFalse(controller.state.value.isRecording)
        assertNull(controller.state.value.audioData)
        assertEquals(ASRStatus.Error, controller.state.value.status)
        assertEquals(VOICE_REMOVED, controller.state.value.errorMessage)
    }

    @Test fun stopAndDisposeDoNotRestartCapture() {
        val controller = DisabledASRController()
        controller.start { error("No transcript must be emitted") }
        controller.stop()
        controller.dispose()
        assertEquals(ASRState(), controller.state.value)
    }
}
