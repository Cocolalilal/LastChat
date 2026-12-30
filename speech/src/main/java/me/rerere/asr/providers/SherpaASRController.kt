package me.rerere.asr.providers

import android.content.Context
import me.rerere.asr.ASRController
import me.rerere.asr.DisabledASRController
import me.rerere.asr.local.SherpaModelStore
import me.rerere.asr.local.SherpaSttRuntime
import me.rerere.common.inference.LocalInferenceManager

/** Compatibility facade; voice capture is permanently unavailable in the Android lite build. */
class SherpaASRController(
    private val context: Context,
    private val modelId: String,
    private val store: SherpaModelStore,
    private val runtime: SherpaSttRuntime,
    private val inferenceManager: LocalInferenceManager,
    private val conversationMode: Boolean = false,
    private val languageHint: String = "",
) : ASRController by DisabledASRController()
