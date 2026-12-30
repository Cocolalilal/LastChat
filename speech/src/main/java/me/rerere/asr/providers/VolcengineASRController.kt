package me.rerere.asr.providers

import android.content.Context
import me.rerere.asr.ASRController
import me.rerere.asr.DisabledASRController
import okhttp3.OkHttpClient
import me.rerere.asr.ASRProviderSetting

/** Compatibility facade; voice capture is permanently unavailable in the Android lite build. */
class VolcengineASRController(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val provider: ASRProviderSetting.Volcengine
) : ASRController by DisabledASRController()
