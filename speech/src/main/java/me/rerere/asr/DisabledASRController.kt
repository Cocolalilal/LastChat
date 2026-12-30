package me.rerere.asr

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Text-only Android build: no recorder, recognition, audio focus, or network request. */
class DisabledASRController : ASRController {
    private val current = MutableStateFlow(ASRState())
    override val state: StateFlow<ASRState> = current.asStateFlow()
    override val needsAudioFocus: Boolean = false
    override fun start(onTranscriptChange: (String) -> Unit) {
        current.value = ASRState(status = ASRStatus.Error, errorMessage = VOICE_REMOVED)
    }
    override fun stop() { current.value = ASRState() }
    override fun dispose() = stop()
}

const val VOICE_REMOVED = "Voice is unavailable in this text-only app."
