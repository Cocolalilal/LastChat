package me.rerere.asr.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import me.rerere.asr.VOICE_REMOVED

data class SherpaDownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val phase: SherpaDownloadPhase = SherpaDownloadPhase.DOWNLOADING,
) {
    val percent: Int
        get() = if (totalBytes > 0) ((bytesDownloaded * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
}

enum class SherpaDownloadPhase { DOWNLOADING, INSTALLING }

internal enum class ArchiveDownloadPlan { REUSE_COMPLETE, RESUME, RESTART }

internal fun archiveDownloadPlan(existingBytes: Long, expectedBytes: Long): ArchiveDownloadPlan = when {
    existingBytes <= 0L -> ArchiveDownloadPlan.RESTART
    expectedBytes > 0L && existingBytes == expectedBytes -> ArchiveDownloadPlan.REUSE_COMPLETE
    expectedBytes > 0L && existingBytes > expectedBytes -> ArchiveDownloadPlan.RESTART
    else -> ArchiveDownloadPlan.RESUME
}

/** Existing local model metadata can still be deleted via the explicit legacy storage operation. */
class SherpaModelInstall(
    private val context: Context,
    http: OkHttpClient? = null,
) {
    fun rootDir(): File = File(context.filesDir, "local_stt")
    fun modelDir(id: String): File {
        require(id.isNotBlank() && id != "." && id != ".." && '/' !in id && '\\' !in id) { "Invalid model ID" }
        return File(rootDir(), "models/$id")
    }
    suspend fun download(metadata: SherpaModelMetadata, onProgress: (SherpaDownloadProgress) -> Unit): InstalledSherpaModel =
        error(VOICE_REMOVED)

    suspend fun delete(model: InstalledSherpaModel) = withContext(Dispatchers.IO) {
        val target = File(model.directoryPath).canonicalFile
        val expected = modelDir(model.id).canonicalFile
        val root = File(rootDir(), "models").canonicalFile
        if (target != expected || target.parentFile != root) throw IOException("Refusing to delete outside local STT storage")
        if (target.exists() && !target.deleteRecursively()) throw IOException("Unable to delete model files")
        Unit
    }
    companion object { const val INSTALL_MANIFEST = "installed.json" }
}
