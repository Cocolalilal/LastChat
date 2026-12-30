package me.rerere.locallm

import android.content.Context
import java.io.File
import java.io.IOException

/** Streaming download progress. [totalBytes] may be -1 while unknown. */
data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
) {
    val percent: Int
        get() = if (totalBytes > 0) ((bytesDownloaded * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
}

/** Parsed identity for a model to be installed from a pasted HuggingFace URL. */
data class ImportSpec(
    val id: String,
    val name: String,
    val hfRepo: String,
    val modelFile: String,
    val commitHash: String,
    val downloadUrl: String,
)

/**
 * Downloads `.litertlm` model files to app-private storage with resume support, and resolves pasted
 * HuggingFace URLs into installable specs.
 */
class ModelInstall(
    private val context: Context,
    private val huggingFaceTokenProvider: () -> String? = { null },
) {

    fun modelDir(): File = File(context.filesDir, "local_models")
    fun modelFile(fileName: String): File = File(modelDir(), fileName)

    suspend fun download(meta: LocalModelMetadata, onProgress: (DownloadProgress) -> Unit): InstalledLocalModel =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)

    suspend fun downloadFromUrl(url: String, onProgress: (DownloadProgress) -> Unit): InstalledLocalModel =
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)

    // Legacy model files are preserved until the user explicitly deletes the relevant record.
    // Canonical path check prevents a migrated/edited record from deleting other user data.
    fun delete(installed: InstalledLocalModel) {
        val root = modelDir().canonicalFile
        fun deleteOwned(path: String) {
            runCatching {
                val target = File(path).canonicalFile
                if (target.parentFile == root) target.delete()
            }
        }
        deleteOwned(installed.filePath)
        deleteOwned(installed.filePath + PART_SUFFIX)
        installed.tokenizerPath?.let(::deleteOwned)
    }

    companion object {
        private const val PART_SUFFIX = ".part"
        private const val PROGRESS_STEP_BYTES = 2L * 1024 * 1024
        private const val HEADER_BYTES = 64
        const val BAD_DOWNLOAD_PREFIX = "bad_model_file:"
        private val LITERTLM_MAGIC = "LITERTLM".toByteArray(Charsets.US_ASCII)
        private const val MIN_MODEL_BYTES = 1L * 1024 * 1024

        /**
         * Returns null when [header] starts with the LiteRT-LM `LITERTLM` magic, otherwise a short
         * reason code: html_page, lfs_pointer, tflite, zip_task, too_small, or not_litertlm.
         */
        fun litertlmHeaderProblem(header: ByteArray): String? {
            if (header.size >= LITERTLM_MAGIC.size &&
                header.copyOfRange(0, LITERTLM_MAGIC.size).contentEquals(LITERTLM_MAGIC)
            ) return null
            val text = String(header, Charsets.ISO_8859_1).trimStart()
            return when {
                header.isEmpty() -> "too_small"
                text.startsWith("version https://git-lfs", ignoreCase = true) -> "lfs_pointer"
                text.startsWith("<") || text.startsWith("{") -> "html_page"
                header.size >= 8 && String(header, 4, 4, Charsets.ISO_8859_1) == "TFL3" -> "tflite"
                header.size >= 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte() -> "zip_task"
                else -> "not_litertlm"
            }
        }

        /** Header check for a file already on disk (used before loading an installed model). */
        fun installedFileProblem(file: File): String? {
            if (!file.exists() || file.length() < MIN_MODEL_BYTES) return "too_small"
            val header = file.inputStream().use { it.readNBytesCompat(HEADER_BYTES) }
            return litertlmHeaderProblem(header)
        }

        private fun java.io.InputStream.readNBytesCompat(n: Int): ByteArray {
            val buf = ByteArray(n)
            var read = 0
            while (read < n) {
                val r = read(buf, read, n - read)
                if (r < 0) break
                read += r
            }
            return buf.copyOf(read)
        }

        /**
         * Parses a HuggingFace `/blob/`, `/resolve/`, or `/raw/` URL (or shorthand repo/file path)
         * of a `.litertlm` file into an [ImportSpec].
         *
         * Supports:
         * - Standard HTTPS resolve / blob / raw URLs: https://huggingface.co/owner/repo/resolve/main/model.litertlm
         * - Short domains: https://hf.co/owner/repo/resolve/main/model.litertlm
         * - Optional `www.` prefix (www.huggingface.co or www.hf.co)
         * - Missing scheme (huggingface.co/... or hf.co/...)
         * - HTTP scheme (upgraded to HTTPS)
         * - Shorthand repo format: owner/repo/resolve/main/model.litertlm or owner/repo/model.litertlm
         * - Nested directory paths within repositories: owner/repo/resolve/main/sub/dir/model.litertlm
         * - Query parameters (?download=true) and fragments (#...)
         * - Surrounding quotes or angle brackets
         * - Case-insensitive `.litertlm` extension check
         */
        fun parseImportUrl(raw: String): ImportSpec? {
            val trimmed = raw.trim().trim('\"', '\'', '<', '>')
            if (trimmed.isBlank()) return null

            // Strip query string and fragment
            val withoutQueryOrFragment = trimmed.substringBefore('?').substringBefore('#')

            // Normalize scheme
            val withoutScheme = when {
                withoutQueryOrFragment.startsWith("https://", ignoreCase = true) ->
                    withoutQueryOrFragment.substring(8)
                withoutQueryOrFragment.startsWith("http://", ignoreCase = true) ->
                    withoutQueryOrFragment.substring(7)
                else -> withoutQueryOrFragment
            }

            // Check if domain is a known HuggingFace domain
            val withoutWww = if (withoutScheme.startsWith("www.", ignoreCase = true)) {
                withoutScheme.substring(4)
            } else {
                withoutScheme
            }

            val path = when {
                withoutWww.startsWith("huggingface.co/", ignoreCase = true) ->
                    withoutWww.substring("huggingface.co/".length)
                withoutWww.startsWith("hf.co/", ignoreCase = true) ->
                    withoutWww.substring("hf.co/".length)
                // If it had http(s):// but wasn't a HuggingFace domain, reject it
                withoutQueryOrFragment.startsWith("https://", ignoreCase = true) ||
                withoutQueryOrFragment.startsWith("http://", ignoreCase = true) ->
                    return null
                // If the first segment looks like an external domain with a dot (e.g. example.com/...), reject it
                withoutWww.substringBefore('/').contains('.') ->
                    return null
                // Otherwise treat as a shorthand repo path (e.g. owner/repo/...)
                else -> withoutWww
            }.trim('/')

            if (path.isBlank()) return null

            val marker = when {
                "/resolve/" in path -> "/resolve/"
                "/blob/" in path -> "/blob/"
                "/raw/" in path -> "/raw/"
                else -> null
            }

            val repo: String
            val commit: String
            val filePath: String

            if (marker != null) {
                repo = path.substringBefore(marker).trim('/')
                val rest = path.substringAfter(marker).trim('/')
                if (repo.isBlank() || rest.isBlank()) return null
                if (!rest.contains('/')) return null
                commit = rest.substringBefore('/')
                filePath = rest.substringAfter('/')
            } else {
                // Shorthand format: owner/repo/path/to/file.litertlm or repo/file.litertlm
                val segments = path.split('/').filter { it.isNotBlank() }
                if (segments.size < 2) return null
                if (segments.size == 2) {
                    repo = segments[0]
                    commit = "main"
                    filePath = segments[1]
                } else {
                    repo = "${segments[0]}/${segments[1]}"
                    commit = "main"
                    filePath = segments.drop(2).joinToString("/")
                }
            }

            if (repo.isBlank() || commit.isBlank() || filePath.isBlank()) return null

            val fileName = filePath.substringAfterLast('/')
            val ext = fileName.substringAfterLast('.', "")
            if (!ext.equals("litertlm", ignoreCase = true)) return null

            val cleanFileName = fileName.replace("%20", " ")
            val name = cleanFileName.substringBeforeLast('.')
            val downloadUrl = "https://huggingface.co/$repo/resolve/$commit/$filePath"

            return ImportSpec(
                id = "$repo/$filePath",
                name = name,
                hfRepo = repo,
                modelFile = cleanFileName,
                commitHash = commit,
                downloadUrl = downloadUrl,
            )
        }
    }
}
