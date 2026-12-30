package me.rerere.asr.providers

import android.content.Context
import me.rerere.asr.ASRController
import me.rerere.asr.DisabledASRController
import java.util.Locale

/** Compatibility facade; voice capture is permanently unavailable in the Android lite build. */
class DeviceOfflineASRController(
    private val context: Context,
    private val locale: Locale,
) : ASRController by DisabledASRController()
