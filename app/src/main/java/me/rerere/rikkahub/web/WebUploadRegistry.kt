package me.rerere.rikkahub.web

import android.content.Context
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import java.io.EOFException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import me.rerere.common.io.StagedAttachment
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.uuid.Uuid

data class WebUploadedFileRecord(
    val id: Long,
    val relativePath: String,
    val uri: String,
    val fileName: String,
    val mime: String,
    val size: Long,
)

@OptIn(ExperimentalAtomicApi::class)
object WebUploadRegistry {
    private const val UPLOAD_DIR = "upload"

    private val slots = Semaphore(2)
    private val nextId = AtomicLong(1L)
    private val lock = Any()
    private val recordsById = mutableMapOf<Long, WebUploadedFileRecord>()
    private val recordsByPath = mutableMapOf<String, WebUploadedFileRecord>()

    suspend fun saveUpload(
        context: Context,
        originalFileName: String,
        mimeType: String,
        channel: ByteReadChannel,
        expectedSize: Long? = null,
        maxBytes: Long = Long.MAX_VALUE,
    ): WebUploadedFileRecord = withContext(Dispatchers.IO) {
        val displayName = sanitizeDisplayName(originalFileName)
        val extension = guessExtension(displayName, mimeType)
        val storedName = buildString {
            append(Uuid.random())
            if (extension.isNotBlank()) {
                append('.')
                append(extension)
            }
        }

        val uploadDir = context.filesDir.resolve(UPLOAD_DIR).apply {
            if (!exists()) {
                mkdirs()
            }
        }
        val file = uploadDir.resolve(storedName)
        if (!slots.tryAcquire()) throw UploadBusyException()
        val size = try {
            StagedAttachment(file, expectedSize ?: -1L, maxBytes).use { staged ->
                val buffer = ByteArray(StagedAttachment.CHUNK)
                var received = false
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = withTimeoutOrNull(120_000L) {
                        channel.readAvailable(buffer, 0, buffer.size)
                    } ?: throw UploadIdleException()
                    if (read < 0) break
                    if (read == 0) { yield(); continue }
                    staged.write(buffer, 0, read)
                    received = true
                }
                if (!received) throw BadRequestException("Uploaded file is empty")
                currentCoroutineContext().ensureActive()
                staged.commit()
            }
        } catch (e: StagedAttachment.NoSpace) {
            throw UploadStorageException()
        } catch (e: StagedAttachment.TooLarge) {
            throw UploadSizeException()
        } catch (e: EOFException) {
            throw BadRequestException("Uploaded file size does not match Content-Length")
        } finally { slots.release() }

        val relativePath = "$UPLOAD_DIR/$storedName"
        val record = WebUploadedFileRecord(
            id = nextId.fetchAndAdd(1L),
            relativePath = relativePath,
            uri = file.toUri().toString(),
            fileName = displayName,
            mime = mimeType.ifBlank { "application/octet-stream" },
            size = size,
        )

        locked {
            recordsById[record.id] = record
            recordsByPath[record.relativePath] = record
        }
        record
    }

    fun get(id: Long): WebUploadedFileRecord? = locked {
        recordsById[id]
    }

    fun getByRelativePath(relativePath: String): WebUploadedFileRecord? = locked {
        recordsByPath[relativePath]
    }

    fun listRelativePaths(): Set<String> = locked {
        recordsByPath.keys.toSet()
    }

    suspend fun delete(context: Context, id: Long): Boolean = withContext(Dispatchers.IO) {
        locked {
            val record = recordsById[id] ?: return@locked false
            val file = context.filesDir.resolve(record.relativePath)
            if (!WebSecurityPolicy.isAllowedMediaFile(context.filesDir, file)) return@locked false
            if (file.exists() && !file.delete()) return@locked false
            recordsById.remove(id)
            recordsByPath.remove(record.relativePath)
            true
        }
    }

    private fun sanitizeDisplayName(fileName: String): String {
        return fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
            .ifBlank { "file" }
    }

    private fun guessExtension(fileName: String, mimeType: String): String {
        val rawExtension = fileName.substringAfterLast('.', missingDelimiterValue = "")
            .trim()
            .lowercase()
        if (rawExtension.matches(Regex("[a-z0-9]{1,10}"))) {
            return rawExtension
        }

        return MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mimeType.substringBefore(';').trim())
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.matches(Regex("[a-z0-9]{1,10}")) }
            .orEmpty()
    }

    private inline fun <T> locked(block: () -> T): T = synchronized(lock, block)
}
