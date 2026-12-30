package me.rerere.rikkahub.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Only invoked by the foreground weather picker. Never ask for precise or background access. */
internal class AndroidWeatherLocation(private val app: Context) : WeatherLocationSource {
    private val manager get() = app.getSystemService(LocationManager::class.java)
    override fun hasPermission() = ContextCompat.checkSelfPermission(
        app, Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    override fun isEnabled() = manager?.isLocationEnabled == true

    override fun providers(): List<String> {
        val lm = manager ?: return emptyList()
        val known = lm.allProviders
        return buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { it in known && lm.isProviderEnabled(it) }
    }

    @SuppressLint("MissingPermission") // Checked at dispatch and again by the OS; revocation is handled.
    override suspend fun fix(provider: String): Pair<Double, Double>? {
        val lm = manager ?: return null
        if (!hasPermission()) return null
        // On a newly granted/previously opted-in foreground request, a very recent coarse provider
        // fix is usable without waiting for a fresh network fix. Never use old travel history.
        val latest = lm.getLastKnownLocation(provider)
        if (latest != null && isFreshWeatherLocation(latest.elapsedRealtimeNanos, SystemClock.elapsedRealtimeNanos())) {
            return latest.latitude to latest.longitude
        }
        return suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(lm, provider, signal, ContextCompat.getMainExecutor(app)) { fix ->
                if (cont.isActive) cont.resume(fix?.let { it.latitude to it.longitude })
            }
        }
    }
}
