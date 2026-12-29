package me.rerere.asr.wake

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.KeywordSpotter
import com.k2fsa.sherpa.onnx.KeywordSpotterConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.rerere.asr.ASRController
import me.rerere.asr.ASRState
import me.rerere.asr.ASRStatus

/** Only the visible voice dialog may start this detector. It never stores audio or issues chat actions. */
class JuliWakeController(private val context: Context) : ASRController {
    private val current = MutableStateFlow(ASRState(isAvailable = true))
    override val state = current.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var recorder: AudioRecord? = null
    @Volatile private var stopped = false

    @SuppressLint("MissingPermission") // caller checks foreground, mic permission and audio focus first
    override fun start(onTranscriptChange: (String) -> Unit) {
        if (current.value.isRecording) return
        current.value = ASRState(status = ASRStatus.Connecting, isAvailable = true)
        scope.launch {
            try {
                check(JuliWakePack.ready(context)) { "Install the optional wake-word pack first" }
                val dir = JuliWakePack.directory(context)
                fun path(name: String) = File(dir, name).absolutePath
                val kws = KeywordSpotter(config = KeywordSpotterConfig(
                    featConfig = FeatureConfig(sampleRate = 16_000, featureDim = 80),
                    modelConfig = OnlineModelConfig(
                        transducer = OnlineTransducerModelConfig(
                            encoder = path(JuliWakePack.encoder), decoder = path(JuliWakePack.decoder), joiner = path(JuliWakePack.joiner)),
                        tokens = path("tokens.txt"), numThreads = 1, modelType = "zipformer2",
                    ),
                    keywordsFile = path(JuliWakePack.keywordFile), keywordsScore = 2.8f,
                    keywordsThreshold = 0.12f, numTrailingBlanks = 2,
                ))
                val hit = try {
                    val stream = kws.createStream()
                    try {
                        val channel = AudioFormat.CHANNEL_IN_MONO
                        val encoding = AudioFormat.ENCODING_PCM_16BIT
                        val size = AudioRecord.getMinBufferSize(16_000, channel, encoding)
                        require(size > 0) { "The microphone cannot record at 16 kHz" }
                        val microphone = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16_000, channel,
                            encoding, maxOf(size, 6400))
                        recorder = microphone
                        try {
                            check(microphone.state == AudioRecord.STATE_INITIALIZED) { "Microphone unavailable" }
                            currentCoroutineContext().ensureActive()
                            if (!stopped) microphone.startRecording()
                            val buffer = ShortArray(1600)
                            val floats = FloatArray(buffer.size)
                            var matched = false
                            if (!stopped) current.value = ASRState(status = ASRStatus.Listening, isAvailable = true)
                            while (!stopped && !matched) {
                                currentCoroutineContext().ensureActive()
                                val n = microphone.read(buffer, 0, buffer.size)
                                if (stopped) break
                                check(n > 0) { "Wake microphone interrupted" }
                                for (i in 0 until n) floats[i] = buffer[i] / 32768f
                                stream.acceptWaveform(if (n == floats.size) floats else floats.copyOf(n), 16_000)
                                while (kws.isReady(stream)) {
                                    kws.decode(stream)
                                    if (kws.getResult(stream).keyword == JuliWakePack.expectedLabel) { matched = true; break }
                                }
                            }
                            matched && !stopped
                        } finally {
                            runCatching { microphone.stop() }
                            recorder = null
                            microphone.release()
                        }
                    } finally { stream.release() }
                } finally { kws.release() }
                // Only report a wake after releasing the recorder, so the actual turn cannot race it.
                current.value = ASRState(isAvailable = true, transcript = if (hit) JuliWakePack.expectedLabel else "")
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                current.value = ASRState(status = ASRStatus.Error, isAvailable = true,
                    errorMessage = error.message ?: "Wake-word detection unavailable")
            } catch (_: LinkageError) {
                current.value = ASRState(status = ASRStatus.Error, isAvailable = true, errorMessage = "Wake model is unavailable on this device")
            }
        }
    }

    override fun stop() { stopped = true; runCatching { recorder?.stop() } }
    override fun dispose() { stop(); scope.cancel() }
}
