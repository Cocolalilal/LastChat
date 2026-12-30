package me.rerere.tts.provider.providers.android

import android.content.Context
import kotlinx.coroutines.flow.Flow
import me.rerere.tts.model.AudioChunk
import me.rerere.tts.model.TTSRequest
import me.rerere.tts.provider.TTSProvider
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.android.disabledAndroidSpeech

/** Legacy Android system TTS shape, does not initialize a speech engine. */
class SystemTTSProvider(context: Context) : TTSProvider<TTSProviderSetting.SystemTTS> {
    override fun generateSpeech(providerSetting: TTSProviderSetting.SystemTTS, request: TTSRequest): Flow<AudioChunk> =
        disabledAndroidSpeech()
}
