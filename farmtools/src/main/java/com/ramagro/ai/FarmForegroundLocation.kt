package com.ramagro.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** One explicit foreground fix. No tracking service and no network transport of the location. */
internal object FarmForegroundLocation {
    sealed interface Result {
        data class Fix(val location: Location) : Result
        data class Unavailable(val reason: FarmLocationPolicy.Failure) : Result
    }

    suspend fun current(context: Context, precise: Boolean = false): Location? =
        (fix(context, precise) as? Result.Fix)?.location

    @SuppressLint("MissingPermission")
    suspend fun fix(context: Context, precise: Boolean = false): Result {
        fun granted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        val fine = granted(Manifest.permission.ACCESS_FINE_LOCATION)
        if ((precise && !fine) || (!fine && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)))
            return Result.Unavailable(FarmLocationPolicy.Failure.PERMISSION)
        val manager = context.getSystemService(LocationManager::class.java)
            ?: return Result.Unavailable(FarmLocationPolicy.Failure.NO_PROVIDER)
        if (!LocationManagerCompat.isLocationEnabled(manager)) return Result.Unavailable(FarmLocationPolicy.Failure.DISABLED)
        val choices = buildList {
            if (precise) add(LocationManager.GPS_PROVIDER)
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (!precise && fine) add(LocationManager.GPS_PROVIDER)
        }.distinct().filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (choices.isEmpty()) return Result.Unavailable(FarmLocationPolicy.Failure.NO_PROVIDER)

        fun acceptable(location: Location?): Boolean {
            if (location == null) return false
            val age = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
            return FarmLocationPolicy.acceptable(location.latitude, location.longitude, age,
                location.accuracy.takeIf { location.hasAccuracy() }, precise)
        }

        // Fresh cached location can help if network GPS is slow, but never reuse an old/invalid fix.
        for (provider in choices) {
            val recent = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            if (acceptable(recent)) return Result.Fix(recent!!)
        }
        for (source in choices) {
            val location = withTimeoutOrNull(if (precise) 10_000L else 7_000L) {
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
            if (acceptable(location)) return Result.Fix(location!!)
        }
        return Result.Unavailable(FarmLocationPolicy.Failure.NO_FIX)
    }
}
