package me.rerere.tts.controller

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.rerere.tts.model.PlaybackState
import me.rerere.tts.model.PlaybackStatus
import me.rerere.tts.model.TTSResponse

/** Legacy Android voice playback boundary; no ExoPlayer, media queue or audio focus. */
class AudioPlayer(context: Context) : TtsAudioPlayer {
    private val current = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = current.asStateFlow()
    override fun pause() = Unit
    override fun resume() = Unit
    override fun stop() { current.value = PlaybackState() }
    override fun clear() = stop()
    override fun release() = stop()
    override fun seekBy(ms: Long) = Unit
    override fun setSpeed(speed: Float) = Unit
    override fun skipNext() = Unit
    override fun setTotalChunks(total: Int) = Unit
    override fun enqueue(chunkIndex: Int, totalChunks: Int, response: TTSResponse) {
        current.value = PlaybackState(status = PlaybackStatus.Error, errorMessage = "Voice is unavailable in this text-only app.")
    }
}
