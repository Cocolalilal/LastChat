package me.rerere.asr.providers

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.rerere.asr.ASRController
import me.rerere.asr.ASRState
import me.rerere.asr.ASRStatus
import java.util.Locale

/** Short foreground turns only. Never uses the network-capable generic recognizer. Main thread. */
@RequiresApi(Build.VERSION_CODES.S)
class DeviceOfflineASRController(
    private val context: Context,
    private val locale: Locale,
) : ASRController {
    private val current = MutableStateFlow(ASRState(isAvailable = true))
    override val state = current.asStateFlow()
    private var recognizer: SpeechRecognizer? = null
    private var generation = 0

    override fun start(onTranscriptChange: (String) -> Unit) {
        if (current.value.isRecording) return
        val turn = ++generation
        current.value = ASRState(status = ASRStatus.Connecting, isAvailable = true)
        fun finish(text: String, error: String? = null) {
            if (turn != generation) return
            generation++
            val instance = recognizer
            recognizer = null
            runCatching { instance?.destroy() }
            current.value = ASRState(
                status = if (error == null) ASRStatus.Idle else ASRStatus.Error,
                isAvailable = true,
                transcript = text,
                errorMessage = error,
            )
        }
        runCatching {
            val instance = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = instance
            instance.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (turn == generation) current.update { it.copy(status = ASRStatus.Listening) }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    if (turn != generation) return
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    current.update { it.copy(transcript = text) }
                    onTranscriptChange(text)
                }
                override fun onResults(results: Bundle?) {
                    finish(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
                }
                override fun onError(error: Int) {
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        finish("")
                    } else {
                        finish("", "On-device speech unavailable (Android error $error). Check your local language pack or select a local speech model.")
                    }
                }
                override fun onEndOfSpeech() {
                    if (turn == generation) current.update { it.copy(status = ASRStatus.Stopping) }
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            instance.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        }.onFailure { finish("", "Could not start on-device recognition. Check the microphone permission and local language pack.") }
    }

    override fun stop() {
        if (!current.value.isRecording) return
        current.update { it.copy(status = ASRStatus.Stopping) }
        runCatching { recognizer?.stopListening() }
    }

    override fun dispose() {
        generation++ // invalidate even a final result posted before cancellation
        val instance = recognizer
        recognizer = null
        runCatching { instance?.cancel() }
        runCatching { instance?.destroy() }
        current.value = ASRState()
    }
}
