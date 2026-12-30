package com.ramagro.ai.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** OSM public tile usage: https://operations.osmfoundation.org/policies/tiles/ */
internal object PublicMapLoader {
    private const val MAX_BYTES = 1024 * 1024
    @Volatile private var cachedClient: OkHttpClient? = null

    private fun client(context: Context): OkHttpClient = cachedClient ?: synchronized(this) {
        cachedClient ?: OkHttpClient.Builder()
            .cache(Cache(File(context.applicationContext.cacheDir, "public-osm-tiles"), 32L * 1024 * 1024))
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(18, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addNetworkInterceptor { chain ->
                val result = chain.proceed(chain.request())
                // Prefer OSM's actual cache directives. Only use the seven-day fallback when both are absent.
                if (result.isSuccessful && result.header("Cache-Control") == null &&
                    result.header("Expires") == null && result.header("Pragma") == null
                ) result.newBuilder().header("Cache-Control", "public, max-age=604800").build()
                else result
            }.build().also { cachedClient = it }
    }

    /** One cancellable call; the caller supplies two workers and requests only visible XYZ tiles. */
    suspend fun load(context: Context, tile: PublicMapTile): ImageBitmap? = suspendCancellableCoroutine { continuation ->
        if (tile.zoom !in PublicMapViewport.MIN_ZOOM..PublicMapViewport.MAX_ZOOM ||
            tile.x !in 0 until (1 shl tile.zoom) || tile.y !in 0 until (1 shl tile.zoom)
        ) { continuation.resume(null); return@suspendCancellableCoroutine }
        val request = Request.Builder().url(tile.url)
            .header("User-Agent", "RamAgroAI-Android/1.4 (https://github.com/rohitjangir9887-spec/LastChat-new-rohit-)")
            .build()
        val call = try { client(context).newCall(request) } catch (_: RuntimeException) {
            continuation.resume(null); return@suspendCancellableCoroutine
        }
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { continuation.resume(null) }

            override fun onResponse(call: Call, response: Response) {
                val bitmap = try {
                    response.use { reply ->
                        val body = reply.body
                        if (!reply.isSuccessful || body == null ||
                            body.contentType()?.type != "image" || body.contentLength() > MAX_BYTES
                        ) null
                        else body.byteStream().use stream@{ input ->
                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var oversized = false
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (out.size() + read > MAX_BYTES) { oversized = true; break }
                                out.write(buffer, 0, read)
                            }
                            if (oversized) return@stream null
                            val bytes = out.toByteArray()
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                            if (bounds.outWidth != PublicMapViewport.TILE_SIZE ||
                                bounds.outHeight != PublicMapViewport.TILE_SIZE
                            ) null else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }
                    }
                } catch (_: IOException) { null } catch (_: RuntimeException) { null }
                continuation.resume(bitmap)
            }
        })
    }
}
