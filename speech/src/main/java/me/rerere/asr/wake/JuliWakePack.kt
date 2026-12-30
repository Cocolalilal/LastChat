package me.rerere.asr.wake

import android.content.Context
import java.io.File
import me.rerere.asr.VOICE_REMOVED

/** Legacy storage name preserved; no download or wake pack activation. */
object JuliWakePack {
    const val encoder = "encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
    const val decoder = "decoder-epoch-12-avg-2-chunk-16-left-64.onnx"
    const val joiner = "joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
    const val keywordFile = "juli-keywords.txt"
    const val expectedLabel = "HEY_JULI"
    const val archiveBytes = 17_626_723L
    fun directory(context: Context) = File(context.noBackupFilesDir, "juli-offline-wake-v1")
    fun ready(context: Context): Boolean = false
    suspend fun install(context: Context, onPercent: (Int) -> Unit = {}): Unit =
        error(VOICE_REMOVED)
}
