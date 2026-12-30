package me.rerere.asr.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.rerere.asr.VOICE_REMOVED

sealed interface SherpaDownload {
    val modelId: String
    data class Running(override val modelId: String, val displayName: String,
        val progress: SherpaDownloadProgress, val isUpdate: Boolean) : SherpaDownload
    data class Failed(override val modelId: String, val displayName: String, val message: String) : SherpaDownload
}

class SherpaDownloadManager(
    context: Context,
    install: SherpaModelInstall,
    store: SherpaModelStore,
) {
    private val current = MutableStateFlow<Map<String, SherpaDownload>>(emptyMap())
    val downloads: StateFlow<Map<String, SherpaDownload>> = current.asStateFlow()
    fun download(metadata: SherpaModelMetadata, isUpdate: Boolean = false) {
        current.update { it + (metadata.id to SherpaDownload.Failed(metadata.id, metadata.name, VOICE_REMOVED)) }
    }
    fun cancel(id: String) { current.update { it - id } }
    fun dismissError(id: String) = cancel(id)
}
