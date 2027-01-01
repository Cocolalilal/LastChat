package me.rerere.rikkahub.data.repository

import android.content.Context
import android.os.StatFs
import android.util.Log
import androidx.paging.PagingSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.rerere.rikkahub.data.db.dao.GenMediaDAO
import me.rerere.rikkahub.data.db.dao.WorkspaceDAO
import me.rerere.rikkahub.data.db.entity.GenMediaEntity
import me.rerere.rikkahub.utils.JsonInstant
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "GenMediaRepository"
private const val MIN_FREE_BYTES_FOR_MIRROR = 2L * 1024L * 1024L * 1024L // 2 GiB

@Serializable
data class MirroredImageIndexEntry(
    val media_id: Int,
    val file: String,
    val prompt: String,
    val model_id: String,
    val created_at: Long,
    val assistant_id: String? = null,
    val bytes: Long,
    val sha256: String,
)

class GenMediaRepository(
    private val dao: GenMediaDAO,
    private val context: Context? = null,
    private val workspaceDao: WorkspaceDAO? = null,
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mirrorMutex = Mutex()
    private val isSyncInFlight = AtomicBoolean(false)

    init {
        if (context != null && workspaceDao != null) {
            scope.launch {
                syncAllToWorkspace()
            }
            scope.launch {
                workspaceDao.listFlow()
                    .map { list -> list.map { it.id to it.root } }
                    .distinctUntilChanged()
                    .collect { workspaces ->
                        if (workspaces.isNotEmpty()) {
                            syncAllToWorkspace()
                        }
                    }
            }
        }
    }

    fun getAllMedia(): PagingSource<Int, GenMediaEntity> = dao.getAll()

    suspend fun getAllMediaList(): List<GenMediaEntity> = dao.getAllMedia()

    suspend fun insertMedia(media: GenMediaEntity) {
        dao.insert(media)
        if (context != null && workspaceDao != null) {
            scope.launch {
                syncAllToWorkspace()
            }
        }
    }

    suspend fun deleteMedia(id: Int) {
        dao.delete(id)
        if (context != null && workspaceDao != null) {
            scope.launch {
                removeMirroredImage(id)
            }
        }
    }

    suspend fun moveMediaToAssistant(ids: List<Int>, assistantId: String) {
        if (ids.isEmpty()) return
        dao.updateAssistantId(ids, assistantId)
        if (context != null && workspaceDao != null) {
            scope.launch {
                syncAllToWorkspace()
            }
        }
    }

    suspend fun getMediaByAssistant(assistantId: String): List<GenMediaEntity> =
        dao.getMediaByAssistant(assistantId)

    /**
     * Checks whether the mirrored PNG for [mediaId] exists in the primary workspace `/workspace/images/`.
     */
    suspend fun isMirroredInWorkspace(mediaId: Int): Boolean = withContext(Dispatchers.IO) {
        val imagesDir = getWorkspaceImagesDir() ?: return@withContext false
        File(imagesDir, mirrorFileName(mediaId)).exists()
    }

    /**
     * Mirrors all GENERATED_IMAGE entries (never uploads or image notes) to
     * `workspaces/<root>/files/images/image_<media_id>.png` (mounted as `/workspace/images/` inside PRoot)
     * atomically and rebuilds `/workspace/images/index.json`.
     * - Guarded by [isSyncInFlight] + [mirrorMutex] so concurrent triggers or flow re-emissions never loop.
     * - Prunes stale `*.tmp` files and orphaned `image_*.png` files.
     * - Reuses cached SHA-256 from the existing `index.json` when file size is unchanged.
     * - Stops copying new image bytes if the workspace volume has less than 2 GiB free.
     */
    suspend fun syncAllToWorkspace() = withContext(Dispatchers.IO) {
        val ctx = context ?: return@withContext
        if (!isSyncInFlight.compareAndSet(false, true)) return@withContext
        try {
            mirrorMutex.withLock {
                runCatching {
                    val imagesDir = getWorkspaceImagesDir() ?: return@runCatching
                    if (!imagesDir.exists()) imagesDir.mkdirs()

                    // Prune stale .tmp files from interrupted writes
                    imagesDir.listFiles { f -> f.isFile && f.name.endsWith(".tmp") }
                        ?.forEach { it.delete() }

                    val allMedia = dao.getAllMedia()
                    val validIds = allMedia.map { it.id }.toSet()

                    // Remove any orphaned mirror files no longer in DB
                    imagesDir.listFiles { f ->
                        f.isFile && f.name.startsWith("image_") && f.name.endsWith(".png")
                    }?.forEach { file ->
                        val id = file.name.removePrefix("image_").removeSuffix(".png").toIntOrNull()
                        if (id != null && id !in validIds) {
                            file.delete()
                        }
                    }

                    val existingIndexByFile = loadExistingIndex(imagesDir).associateBy { it.file }

                    val hasDiskSpace = hasSufficientSpace(imagesDir.parentFile ?: imagesDir)
                    if (!hasDiskSpace) {
                        Log.w(TAG, "Skipping image mirror copy: workspace has less than 2 GB free.")
                    }

                    val indexEntries = mutableListOf<MirroredImageIndexEntry>()
                    for (media in allMedia) {
                        val fileName = mirrorFileName(media.id)
                        val destFile = File(imagesDir, fileName)
                        val sourceFile = resolveSourceFile(ctx, media.path)

                        var freshlyMirrored = false
                        if (!destFile.exists() && hasDiskSpace && sourceFile.exists()) {
                            copyFileAtomic(sourceFile, destFile)
                            freshlyMirrored = true
                        }

                        if (destFile.exists()) {
                            val sizeBytes = destFile.length()
                            val cached = existingIndexByFile[fileName]
                            val sha = if (!freshlyMirrored && cached != null && cached.bytes == sizeBytes && cached.sha256.isNotBlank()) {
                                cached.sha256
                            } else {
                                sha256Hex(destFile)
                            }
                            indexEntries += MirroredImageIndexEntry(
                                media_id = media.id,
                                file = fileName,
                                prompt = media.prompt,
                                model_id = media.modelId,
                                created_at = media.createAt,
                                assistant_id = media.assistantId,
                                bytes = sizeBytes,
                                sha256 = sha,
                            )
                        }
                    }

                    writeIndexAtomic(imagesDir, indexEntries)
                }.onFailure { error ->
                    Log.e(TAG, "Failed to sync generated images to workspace", error)
                }
            }
        } finally {
            isSyncInFlight.set(false)
        }
    }

    private suspend fun removeMirroredImage(mediaId: Int) = withContext(Dispatchers.IO) {
        mirrorMutex.withLock {
            runCatching {
                val imagesDir = getWorkspaceImagesDir() ?: return@runCatching
                val target = File(imagesDir, mirrorFileName(mediaId))
                if (target.exists()) target.delete()
                val tmp = File(imagesDir, "${mirrorFileName(mediaId)}.tmp")
                if (tmp.exists()) tmp.delete()
                // Prune any other stale .tmp files too
                imagesDir.listFiles { f -> f.isFile && f.name.endsWith(".tmp") }
                    ?.forEach { it.delete() }

                val existingIndexByFile = loadExistingIndex(imagesDir).associateBy { it.file }
                val allMedia = dao.getAllMedia()
                val indexEntries = allMedia.mapNotNull { media ->
                    val fileName = mirrorFileName(media.id)
                    val destFile = File(imagesDir, fileName)
                    if (!destFile.exists()) return@mapNotNull null
                    val sizeBytes = destFile.length()
                    val cached = existingIndexByFile[fileName]
                    val sha = if (cached != null && cached.bytes == sizeBytes && cached.sha256.isNotBlank()) {
                        cached.sha256
                    } else {
                        sha256Hex(destFile)
                    }
                    MirroredImageIndexEntry(
                        media_id = media.id,
                        file = fileName,
                        prompt = media.prompt,
                        model_id = media.modelId,
                        created_at = media.createAt,
                        assistant_id = media.assistantId,
                        bytes = sizeBytes,
                        sha256 = sha,
                    )
                }
                writeIndexAtomic(imagesDir, indexEntries)
            }.onFailure { error ->
                Log.e(TAG, "Failed to remove mirrored image $mediaId from workspace", error)
            }
        }
    }

    /**
     * Resolves to `File(context.filesDir, "workspaces/${workspace.root}/files/images")`,
     * the exact same `files/` root as `StudioHubRepository.getWorkspaceStudioDir()`
     * (`.../workspaces/${workspace.root}/files/studio`), bind-mounted at `/workspace/images/`.
     */
    private suspend fun getWorkspaceImagesDir(): File? {
        val ctx = context ?: return null
        val wsDao = workspaceDao ?: return null
        val workspace = wsDao.getAll().firstOrNull() ?: return null
        return File(ctx.filesDir, "workspaces/${workspace.root}/files/images")
    }

    private fun resolveSourceFile(ctx: Context, rawPath: String): File {
        val direct = File(rawPath)
        return if (direct.isAbsolute && direct.exists()) direct else File(ctx.filesDir, rawPath)
    }

    private fun hasSufficientSpace(dir: File): Boolean {
        return runCatching {
            val stat = StatFs(dir.absolutePath)
            stat.availableBytes >= MIN_FREE_BYTES_FOR_MIRROR
        }.getOrDefault(false)
    }

    private fun loadExistingIndex(imagesDir: File): List<MirroredImageIndexEntry> {
        val file = File(imagesDir, "index.json")
        if (!file.exists()) return emptyList()
        return runCatching {
            JsonInstant.decodeFromString<List<MirroredImageIndexEntry>>(file.readText())
        }.getOrDefault(emptyList())
    }

    private fun copyFileAtomic(source: File, dest: File) {
        val tmp = File(dest.parentFile, "${dest.name}.tmp")
        try {
            source.inputStream().use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
    }

    private fun writeIndexAtomic(imagesDir: File, entries: List<MirroredImageIndexEntry>) {
        val target = File(imagesDir, "index.json")
        val tmp = File(imagesDir, "index.json.tmp")
        val payload = JsonInstant.encodeToString(entries)
        tmp.writeText(payload)
        if (!tmp.renameTo(target)) {
            target.writeText(payload)
            tmp.delete()
        }
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun mirrorFileName(mediaId: Int): String = "image_${mediaId}.png"
    }
}
