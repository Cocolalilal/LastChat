package me.rerere.asr.wake

import android.content.Context
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

/** User-initiated only. Pin both the upstream archive and each model; unpack no arbitrary path. */
object JuliWakePack {
    const val encoder = "encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
    const val decoder = "decoder-epoch-12-avg-2-chunk-16-left-64.onnx"
    const val joiner = "joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
    const val keywordFile = "juli-keywords.txt"
    const val expectedLabel = "HEY_JULI"
    const val archiveBytes = 17_626_723L
    private const val source = "https://github.com/k2-fsa/sherpa-onnx/releases/download/kws-models/" +
        "sherpa-onnx-kws-zipformer-gigaspeech-3.3M-2024-01-01.tar.bz2"
    private const val prefix = "sherpa-onnx-kws-zipformer-gigaspeech-3.3M-2024-01-01/"
    private const val archiveHash = "f170013b4716e41b62b9bfd809687c207cef798ef9bc6534d524e17af9b6561a"
    private const val keywords = "▁HE Y ▁JU LI E @HEY_JULI\n"
    private val required = mapOf(
        encoder to (4_807_159L to "1e721676515bcd42a186979733981213c66c80db680e1cc582dfedf3be76e678"),
        decoder to (1_063_189L to "f61ebd3eed3773a44d088d53dfae92dbb6aec4839f4dcaee2d402414741663a3"),
        joiner to (163_380L to "eae9da0c7e1e6c6a3f4cc42d167899c388f6c6701b94cb96320e4f55df79624c"),
        "tokens.txt" to (5_006L to "fd2ded4050a55d2b1578870ba8697d02371980217806b7558bd0a5cc60f3ba53"),
    )
    private val mutex = Mutex()
    fun directory(context: Context) = File(context.noBackupFilesDir, "juli-offline-wake-v1")
    fun ready(context: Context): Boolean {
        val dir = directory(context)
        return required.all { (name, spec) -> File(dir, name).length() == spec.first } &&
            File(dir, keywordFile).isFile
    }

    suspend fun install(context: Context, onPercent: (Int) -> Unit = {}) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (ready(context)) return@withLock
            val dir = directory(context)
            val staging = File(dir.parentFile, "${dir.name}-staging")
            val temp = File(context.cacheDir, "juli-wake-verified.tar.bz2.part")
            // This client has no app auth headers/interceptors/cookies; no credentials are transferred.
            val http = OkHttpClient.Builder().callTimeout(120, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
            try {
                staging.deleteRecursively()
                check(staging.mkdirs()) { "Could not create optional wake pack storage" }
                http.newCall(Request.Builder().url(source).build()).execute().use { response ->
                    check(response.isSuccessful) { "Wake pack download failed: HTTP ${response.code}" }
                    val body = requireNotNull(response.body)
                    val size = body.contentLength()
                    check(size == -1L || size == archiveBytes) { "Unexpected wake pack size" }
                    var lastPercent = -1
                    temp.outputStream().use { out ->
                        val digest = copyAndDigest(body.byteStream(), out, archiveBytes) { sizeSoFar ->
                            val percent = (sizeSoFar * 95 / archiveBytes).toInt()
                            if (percent != lastPercent) { lastPercent = percent; onPercent(percent) }
                        }
                        check(digest == archiveHash) { "Wake pack checksum mismatch" }
                    }
                }
                val found = mutableSetOf<String>()
                temp.inputStream().buffered().use { file ->
                    BZip2CompressorInputStream(file).use { bz ->
                        TarArchiveInputStream(bz).use { tar ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val entry = tar.nextEntry ?: break
                                if (!entry.name.startsWith(prefix)) continue
                                val name = entry.name.removePrefix(prefix)
                                val spec = required[name] ?: continue
                                check(entry.isFile && !entry.isSymbolicLink && !entry.isLink &&
                                    entry.size == spec.first && found.add(name)) { "Unexpected wake model entry" }
                                File(staging, name).outputStream().use { out ->
                                    check(copyAndDigest(tar, out, spec.first) == spec.second) { "Wake model checksum mismatch" }
                                }
                            }
                        }
                    }
                }
                check(found == required.keys) { "Wake pack is incomplete" }
                File(staging, keywordFile).writeText(keywords)
                currentCoroutineContext().ensureActive()
                if (dir.exists()) check(dir.deleteRecursively())
                check(staging.renameTo(dir)) { "Could not finalize wake pack" }
                onPercent(100)
            } finally {
                temp.delete()
                staging.deleteRecursively()
                http.connectionPool.evictAll()
                http.dispatcher.executorService.shutdown()
            }
        }
    }

    private suspend fun copyAndDigest(input: InputStream, out: OutputStream, expectedBytes: Long,
                                      progress: (Long) -> Unit = {}): String {
        val hash = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32 * 1024)
        var count = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val n = input.read(buffer)
            if (n < 0) break
            count += n
            check(count <= expectedBytes) { "Wake pack too large" }
            hash.update(buffer, 0, n); out.write(buffer, 0, n); progress(count)
        }
        check(count == expectedBytes) { "Wake pack download or model file was incomplete" }
        return hash.digest().joinToString("") { "%02x".format(it) }
    }
}
