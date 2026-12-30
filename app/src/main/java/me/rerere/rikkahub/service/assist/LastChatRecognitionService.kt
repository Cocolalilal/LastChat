package me.rerere.rikkahub.service.assist

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/**
 * Minimal [RecognitionService] stub.
 *
 * A `VoiceInteractionService` manifest entry requires an associated recognition
 * service via `android:recognitionService`. LastChat Lite has no voice capture or
 * transcription. This system-bound stub preserves text assistant integration and
 * reports unavailable if invoked.
 */
class LastChatRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        runCatching { listener?.error(SpeechRecognizer.ERROR_RECOGNIZER_BUSY) }
    }

    override fun onCancel(listener: Callback?) {}

    override fun onStopListening(listener: Callback?) {}
}
