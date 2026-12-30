package me.rerere.tts.provider.android

import android.content.Context

data class LocalTtsEngine(val packageName: String, val label: String)
suspend fun discoverLocalTtsEngines(context: Context): List<LocalTtsEngine> = emptyList()
suspend fun discoverLocalTtsVoices(context: Context, enginePackageName: String?): List<LocalTtsVoice> = emptyList()
