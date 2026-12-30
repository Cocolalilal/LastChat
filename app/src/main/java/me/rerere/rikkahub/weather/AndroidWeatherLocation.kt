package me.rerere.rikkahub.weather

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
import kotlin.coroutines.resume

/** Only used after foreground weather consent; no GPS-only, precise or background collection. */
internal class AndroidWeatherLocation(private val app: Context) : WeatherLocationSource {
    private val manager get() = app.getSystemService(LocationManager::class.java)
    override fun hasPermission() = ContextCompat.checkSelfPermission(
        app, Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    override fun isEnabled() = manager?.isLocationEnabled == true

    private fun enabledProvider(lm: LocationManager, provider: String): Boolean =
        runCatching { LocationManagerCompat.hasProvider(lm, provider) && lm.isProviderEnabled(provider) }
            .getOrDefault(false)

    override fun providers(): List<String> {
        val lm = manager ?: return emptyList()
        // Fused is a public platform provider from API 31. Some earlier OEMs expose it
        // too; do not dispatch unless the available provider list explicitly includes it.
        val fused = "fused"
        val known = runCatching { lm.allProviders }.getOrDefault(emptyList())
        return listOf(fused, LocationManager.NETWORK_PROVIDER).filter {
            it in known && enabledProvider(lm, it)
        }
    }

    private fun Location.usable(): Boolean {
        @Suppress("DEPRECATION")
        val mocked = if (Build.VERSION.SDK_INT >= 31) isMock else isFromMockProvider
        return isUsableWeatherFix(elapsedRealtimeNanos, SystemClock.elapsedRealtimeNanos(),
            accuracy.takeIf { hasAccuracy() }, mocked) &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
    }

    @SuppressLint("MissingPermission")
    override fun cachedFix(): Pair<Double, Double>? {
        val lm = manager ?: return null
        if (!hasPermission() || !isEnabled()) return null
        // Passive is cache-only: never subscribe or trigger an active passive request.
        // A fresh coarse-compatible location already computed by Android avoids waiting
        // for an OEM that has slow/no active network location. Pick newest trusted fix.
        return (providers() + LocationManager.PASSIVE_PROVIDER).distinct()
            .filter { enabledProvider(lm, it) }
            .mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()?.takeIf { it.usable() }
            }.maxByOrNull { it.elapsedRealtimeNanos }?.let { it.latitude to it.longitude }
    }

    @SuppressLint("MissingPermission") // Checked before dispatch and callback; the OS enforces revocation.
    override suspend fun fix(provider: String): Pair<Double, Double>? {
        val lm = manager ?: return null
        if (!hasPermission() || !isEnabled() || provider !in providers()) return null
        return suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(lm, provider, signal, ContextCompat.getMainExecutor(app)) { fix ->
                if (cont.isActive) cont.resume(fix?.takeIf { hasPermission() && isEnabled() && it.usable() }
                    ?.let { it.latitude to it.longitude })
            }
        }
    }
}
