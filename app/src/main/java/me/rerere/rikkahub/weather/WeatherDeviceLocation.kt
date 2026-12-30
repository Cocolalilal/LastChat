package me.rerere.rikkahub.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

internal enum class DeviceLocationIssue { Permission, Disabled, Unavailable, Timeout }

internal sealed interface DeviceLocationResult {
    data class Area(val place: WeatherPlace) : DeviceLocationResult
    data class Failed(val issue: DeviceLocationIssue) : DeviceLocationResult
}

/** No service, polling, geocoding or shared device history. Each call is one user gesture. */
internal interface WeatherLocationSource {
    fun hasPermission(): Boolean
    fun isEnabled(): Boolean
    fun providers(): List<String>
    suspend fun fix(provider: String): Pair<Double, Double>?
}

/** Grid the device coordinates before constructing any network URL or saved forecast location. */
internal fun approximateWeatherPlace(lat: Double, lon: Double, label: String): WeatherPlace? {
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0 || label.isBlank()) return null
    // 0.05 degree steps (~5.6 km north/south), including when another feature has precise access.
    fun roundArea(value: Double) = (value * 20).roundToInt() / 20.0
    return WeatherPlace(Long.MAX_VALUE, label, "", "", roundArea(lat), roundArea(lon))
}

private data class FixReply(val coordinates: Pair<Double, Double>?)

internal suspend fun locateForWeather(
    source: WeatherLocationSource,
    label: String,
    perProviderTimeoutMs: Long = 8_000L,
): DeviceLocationResult {
    fun failure(issue: DeviceLocationIssue) = DeviceLocationResult.Failed(issue)
    return try {
        if (!source.hasPermission()) return failure(DeviceLocationIssue.Permission)
        if (!source.isEnabled()) return failure(DeviceLocationIssue.Disabled)
        var timedOut = false
        var restricted = false
        for (provider in source.providers().distinct().take(2)) {
            // Distinguish a null fix (unavailable) from cancellation by our timeout.
            val reply = try {
                withTimeoutOrNull(perProviderTimeoutMs) { FixReply(source.fix(provider)) }
            } catch (_: IllegalArgumentException) { continue } // Provider was removed/disabled.
            catch (_: SecurityException) {
                if (!source.hasPermission()) return failure(DeviceLocationIssue.Permission)
                restricted = true
                continue // An OEM may restrict only the fused provider; try the network provider.
            }
            if (reply == null) { timedOut = true; continue }
            val (lat, lon) = reply.coordinates ?: continue
            // Recheck after the asynchronous fix: revoked permission or a disabled provider
            // must not let a stale callback become a saved/sent area.
            if (!source.hasPermission()) return failure(DeviceLocationIssue.Permission)
            if (!source.isEnabled()) return failure(DeviceLocationIssue.Disabled)
            val area = approximateWeatherPlace(lat, lon, label) ?: continue
            return DeviceLocationResult.Area(area)
        }
        when {
            !source.isEnabled() -> failure(DeviceLocationIssue.Disabled)
            timedOut -> failure(DeviceLocationIssue.Timeout)
            restricted -> failure(DeviceLocationIssue.Permission)
            else -> failure(DeviceLocationIssue.Unavailable)
        }
    } catch (e: CancellationException) { throw e }
    catch (_: SecurityException) { failure(DeviceLocationIssue.Permission) }
    catch (_: RuntimeException) { failure(DeviceLocationIssue.Unavailable) }
}

/** Only use a monotonic fix at most two minutes old; never accept a future/unknown timestamp. */
internal fun isFreshWeatherLocation(fixNanos: Long, nowNanos: Long): Boolean =
    fixNanos > 0L && nowNanos >= fixNanos && nowNanos - fixNanos <= 120_000_000_000L
