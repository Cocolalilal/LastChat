package com.ramagro.ai

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** A user-triggered approximate fix only. Cancel when the screen closes; never start a tracking service. */
internal object FarmForegroundLocation {
    @SuppressLint("MissingPermission")
    suspend fun current(context: Context, precise: Boolean = false): Location? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        if (!manager.isLocationEnabled) return null
        val choices = buildList {
            if (precise) add(LocationManager.GPS_PROVIDER)
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        for (source in choices) {
            if (!runCatching { manager.isProviderEnabled(source) }.getOrDefault(false)) continue
            val fix = withTimeoutOrNull(7_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    try {
                        LocationManagerCompat.getCurrentLocation(manager, source, signal, ContextCompat.getMainExecutor(context)) {
                            if (cont.isActive) cont.resume(it)
                        }
                    } catch (_: SecurityException) { if (cont.isActive) cont.resume(null) }
                      catch (_: IllegalArgumentException) { if (cont.isActive) cont.resume(null) }
                }
            }
            if (fix != null) return fix
        }
        return null
    }
}
