package me.rerere.rikkahub.weather

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.CoroutineStart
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
    /** Read only after permission and explicit weather consent. No passive subscription. */
    fun cachedFix(): Pair<Double, Double>? = null
    suspend fun fix(provider: String): Pair<Double, Double>?
}

/** Grid the device coordinates before constructing any network URL or saved forecast location. */
internal fun approximateWeatherPlace(lat: Double, lon: Double, label: String): WeatherPlace? {
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0 || label.isBlank()) return null
    // 0.05 degree steps (~5.6 km north/south), including when another feature has precise access.
    fun roundArea(value: Double) = (value * 20).roundToInt() / 20.0
    return WeatherPlace(Long.MAX_VALUE, label, "", "", roundArea(lat), roundArea(lon))
}

private sealed interface ProviderReply {
    data class Coordinates(val value: Pair<Double, Double>?) : ProviderReply
    data object Restricted : ProviderReply
    data object Unavailable : ProviderReply
}

/** Both eligible active providers race under one deadline, rather than two short serial timeouts.
 * Only called after explicit consent in a foreground Home/Weather screen. */
internal suspend fun locateForWeather(
    source: WeatherLocationSource,
    label: String,
    overallTimeoutMs: Long = 25_000L,
): DeviceLocationResult {
    fun failure(issue: DeviceLocationIssue) = DeviceLocationResult.Failed(issue)
    fun accessIssue(): DeviceLocationIssue? = when {
        !source.hasPermission() -> DeviceLocationIssue.Permission
        !source.isEnabled() -> DeviceLocationIssue.Disabled
        else -> null
    }
    fun area(coordinates: Pair<Double, Double>?) = coordinates?.let { (lat, lon) ->
        approximateWeatherPlace(lat, lon, label)
    }
    return try {
        accessIssue()?.let { return failure(it) }
        val cached = try { source.cachedFix() } catch (_: SecurityException) { null }
            catch (_: IllegalArgumentException) { null }
        accessIssue()?.let { return failure(it) }
        area(cached)?.let { return DeviceLocationResult.Area(it) }
        val providers = source.providers().distinct().take(2)
        if (providers.isEmpty()) return failure(DeviceLocationIssue.Unavailable)
        val resolved = withTimeoutOrNull(overallTimeoutMs.coerceIn(1L, 25_000L)) {
            coroutineScope {
                val replies = Channel<ProviderReply>(providers.size)
                val jobs = mutableListOf<kotlinx.coroutines.Job>()
                var restricted = false
                try {
                    // UNDISPATCHED allows an already available result to return immediately;
                    // slow providers suspend while the second starts under the same timeout.
                    fun handle(reply: ProviderReply): DeviceLocationResult? {
                        accessIssue()?.let { return failure(it) }
                        when (reply) {
                            is ProviderReply.Coordinates -> area(reply.value)?.let { return DeviceLocationResult.Area(it) }
                            ProviderReply.Restricted -> restricted = true
                            ProviderReply.Unavailable -> Unit
                        }
                        return null
                    }
                    var received = 0
                    for (provider in providers) {
                        jobs += launch(start = CoroutineStart.UNDISPATCHED) {
                            val reply = try { ProviderReply.Coordinates(source.fix(provider)) }
                            catch (e: CancellationException) { throw e }
                            catch (_: SecurityException) { ProviderReply.Restricted }
                            catch (_: RuntimeException) { ProviderReply.Unavailable }
                            replies.trySend(reply)
                        }
                        while (true) {
                            val reply = replies.tryReceive().getOrNull() ?: break
                            received++
                            handle(reply)?.let { return@coroutineScope it }
                        }
                    }
                    repeat(providers.size - received) {
                        handle(replies.receive())?.let { return@coroutineScope it }
                    }
                    failure(accessIssue() ?: if (restricted) DeviceLocationIssue.Permission else DeviceLocationIssue.Unavailable)
                } finally {
                    jobs.forEach { it.cancel() }
                    replies.cancel()
                }
            }
        }
        resolved ?: failure(accessIssue() ?: DeviceLocationIssue.Timeout)
    } catch (e: CancellationException) { throw e }
    catch (_: SecurityException) { failure(DeviceLocationIssue.Permission) }
    catch (_: RuntimeException) { failure(DeviceLocationIssue.Unavailable) }
}

/** Cache/current callback must be trustworthy and monotonic, no future or older travel data. */
internal fun isFreshWeatherLocation(fixNanos: Long, nowNanos: Long): Boolean =
    fixNanos > 0L && nowNanos >= fixNanos && nowNanos - fixNanos <= 120_000_000_000L

internal fun isUsableWeatherFix(fixNanos: Long, nowNanos: Long, accuracyMetres: Float?, mock: Boolean): Boolean =
    !mock && isFreshWeatherLocation(fixNanos, nowNanos) &&
        accuracyMetres != null && accuracyMetres.isFinite() && accuracyMetres in 0f..10_000f
