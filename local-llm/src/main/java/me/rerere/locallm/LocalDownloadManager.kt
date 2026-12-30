package me.rerere.locallm

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** UI state of an in-flight (or recently failed) download, keyed by model id. */
sealed interface LocalDownload {
    val modelId: String
    val displayName: String
    /** True when this download was started from a pasted Hugging Face URL. */
    val isImported: Boolean

    data class Running(
        override val modelId: String,
        override val displayName: String,
        val progress: DownloadProgress,
        val isUpdate: Boolean,
        override val isImported: Boolean,
    ) : LocalDownload

    data class Failed(
        override val modelId: String,
        override val displayName: String,
        val message: String,
        override val isImported: Boolean,
    ) : LocalDownload
}

/** A compatibility façade; never starts a service, job, or network request. */
class LocalDownloadManager(
    @Suppress("unused") private val context: Context,
    @Suppress("unused") private val install: ModelInstall,
    @Suppress("unused") private val store: LocalModelStore,
    @Suppress("unused") private val catalog: LiteRtCatalog,
) {
    private val _downloads = MutableStateFlow<Map<String, LocalDownload>>(emptyMap())
    val downloads: StateFlow<Map<String, LocalDownload>> = _downloads.asStateFlow()
    fun isDownloading(id: String): Boolean = false
    fun download(meta: LocalModelMetadata, isUpdate: Boolean = false) {
        fail(meta.id, meta.name, false)
    }
    fun downloadFromUrl(url: String, spec: ImportSpec) {
        fail(spec.id, spec.name, true)
    }
    fun cancel(id: String) { _downloads.update { it - id } }
    fun dismissError(id: String) = cancel(id)
    private fun fail(id: String, name: String, imported: Boolean) {
        _downloads.update { it + (id to LocalDownload.Failed(id, name, LOCAL_MODEL_DISABLED, imported)) }
    }
}
