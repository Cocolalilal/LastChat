package me.rerere.tts.provider.android

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import me.rerere.tts.model.AudioChunk
import me.rerere.tts.model.TTSModelInfo
import me.rerere.tts.model.TTSRequest
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.TTSVoice
import me.rerere.tts.provider.TtsSpeechGenerator

/** Android text-only dispatcher. Provider settings still deserialize, but no speech or provider discovery is sent. */
class TTSManager(context: Context) : TtsSpeechGenerator {
    override fun generateSpeech(providerSetting: TTSProviderSetting, request: TTSRequest): Flow<AudioChunk> =
        disabledAndroidSpeech()
    suspend fun listVoices(providerSetting: TTSProviderSetting): List<TTSVoice> = emptyList()
    suspend fun listModels(providerSetting: TTSProviderSetting): List<TTSModelInfo> = emptyList()
}

internal fun disabledAndroidSpeech(): Flow<AudioChunk> = flow {
    error("Voice is unavailable in this text-only app.")
}
