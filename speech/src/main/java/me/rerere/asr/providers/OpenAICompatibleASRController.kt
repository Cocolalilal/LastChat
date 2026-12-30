package me.rerere.asr.providers

import android.content.Context
import me.rerere.asr.ASRController
import me.rerere.asr.DisabledASRController
import okhttp3.OkHttpClient
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.Model

/** Compatibility facade; voice capture is permanently unavailable in the Android lite build. */
class OpenAICompatibleASRController(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val provider: ProviderSetting.OpenAI,
    private val model: Model
) : ASRController by DisabledASRController()
