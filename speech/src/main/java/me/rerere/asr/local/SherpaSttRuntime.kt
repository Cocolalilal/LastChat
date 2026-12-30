package me.rerere.asr.local

import me.rerere.asr.VOICE_REMOVED

/** Compatibility API only. No ONNX recognizer, native library or session is loaded. */
class SherpaSttRuntime {
    suspend fun transcribe(model: InstalledSherpaModel, samples: FloatArray): String = error(VOICE_REMOVED)
    suspend fun openOnlineSession(model: InstalledSherpaModel): OnlineSession = error(VOICE_REMOVED)
    suspend fun unload() = Unit
    class OnlineSession private constructor() {
        fun accept(samples: FloatArray): String = error(VOICE_REMOVED)
        fun isEndpoint(): Boolean = false
        fun reset(): Unit = error(VOICE_REMOVED)
        fun finish(): String = error(VOICE_REMOVED)
        fun close() = Unit
    }
    companion object { const val SAMPLE_RATE = 16_000 }
}
