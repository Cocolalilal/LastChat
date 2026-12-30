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
            // Fused is public from API 31; an earlier OEM may expose it too. Only request
            // providers actually present/enabled. Coarse weather never requests GPS-only.
            if (precise && Build.VERSION.SDK_INT >= 31 || !precise && "fused" in manager.allProviders) add("fused")
            add(LocationManager.NETWORK_PROVIDER)
        }.distinct().filter { runCatching {
            LocationManagerCompat.hasProvider(manager, it) && manager.isProviderEnabled(it)
        }.getOrDefault(false) }

        fun accessFailure(): FarmLocationPolicy.Failure? = when {
            (precise && !granted(Manifest.permission.ACCESS_FINE_LOCATION)) ||
                (!granted(Manifest.permission.ACCESS_FINE_LOCATION) && !granted(Manifest.permission.ACCESS_COARSE_LOCATION)) -> FarmLocationPolicy.Failure.PERMISSION
            !LocationManagerCompat.isLocationEnabled(manager) -> FarmLocationPolicy.Failure.DISABLED
            else -> null
        }

        fun acceptable(location: Location?): Boolean {
            if (location == null || accessFailure() != null) return false
            val now = SystemClock.elapsedRealtimeNanos()
            val stamp = location.elapsedRealtimeNanos
            if (stamp <= 0L || stamp > now) return false
            @Suppress("DEPRECATION")
            val mocked = if (Build.VERSION.SDK_INT >= 31) location.isMock else location.isFromMockProvider
            if (!precise && mocked) return false
            val age = (now - stamp) / 1_000_000L
            return FarmLocationPolicy.acceptable(location.latitude, location.longitude, age,
                location.accuracy.takeIf { location.hasAccuracy() }, precise)
        }

        // The passive provider is cache-only for coarse weather. Never subscribe to passive fixes.
        val cachedChoices = if (precise) choices else (choices + LocationManager.PASSIVE_PROVIDER).distinct()
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        val cached = cachedChoices.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()?.takeIf(::acceptable)
        }.maxByOrNull { it.elapsedRealtimeNanos }
        accessFailure()?.let { return Result.Unavailable(it) }
        if (cached != null) return Result.Fix(cached)
        if (choices.isEmpty()) return Result.Unavailable(FarmLocationPolicy.Failure.NO_PROVIDER)

        suspend fun read(source: String): Location? = suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(manager, source, signal, ContextCompat.getMainExecutor(context)) {
                    if (cont.isActive) cont.resume(it?.takeIf(::acceptable))
                }
            } catch (_: SecurityException) { if (cont.isActive) cont.resume(null) }
              catch (_: IllegalArgumentException) { if (cont.isActive) cont.resume(null) }
        }
        if (!precise) {
            val location = raceFarmCoarseProviders(choices, read = ::read)
            accessFailure()?.let { return Result.Unavailable(it) }
            if (location != null && acceptable(location)) return Result.Fix(location)
        } else {
            // Existing explicit precise-map behaviour preserved.
            for (source in choices) {
                val location = withTimeoutOrNull(10_000L) { read(source) }
                accessFailure()?.let { return Result.Unavailable(it) }
                if (acceptable(location)) return Result.Fix(location!!)
            }
        }
        return Result.Unavailable(FarmLocationPolicy.Failure.NO_FIX)
    }
}
