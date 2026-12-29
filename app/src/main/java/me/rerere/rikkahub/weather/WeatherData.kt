package me.rerere.rikkahub.weather

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** A searched town, or a coarse area explicitly requested in the Weather location picker. */
data class WeatherPlace(val id: Long, val name: String, val region: String, val country: String, val latitude: Double, val longitude: Double) {
    val label: String get() = listOf(name, region, country).filter(String::isNotBlank).distinct().joinToString(", ")
    init {
        require(id > 0 && name.isNotBlank() && latitude in -90.0..90.0 && longitude in -180.0..180.0)
    }
}

enum class WeatherKind {
    Clear, MainlyClear, PartlyCloudy, Overcast, Fog, Drizzle, FreezingRain, Rain, Snow, Showers, SnowShowers, Thunderstorm, Unknown;
    companion object {
        fun fromWmo(code: Int?) = when (code) {
            0 -> Clear; 1 -> MainlyClear; 2 -> PartlyCloudy; 3 -> Overcast
            45, 48 -> Fog
            51, 53, 55 -> Drizzle
            56, 57, 66, 67 -> FreezingRain
            61, 63, 65 -> Rain
            71, 73, 75, 77 -> Snow
            80, 81, 82 -> Showers
            85, 86 -> SnowShowers
            95, 96, 99 -> Thunderstorm
            else -> Unknown
        }
    }
}

data class WeatherNow(
    val time: LocalDateTime, val temperatureC: Double, val feelsLikeC: Double?, val humidityPercent: Int?,
    val windKmh: Double?, val precipitationMm: Double?, val intervalSeconds: Int?, val isDay: Boolean?, val condition: WeatherKind,
)
data class WeatherDay(
    val date: LocalDate, val condition: WeatherKind, val minC: Double?, val maxC: Double?,
    val sunrise: LocalDateTime?, val sunset: LocalDateTime?, val precipitationChancePercent: Int?, val maxUv: Double?,
    val precipitationSumMm: Double? = null,
)
/** Time in the report's local zone; precipitation is rain + showers + snow in preceding hour. UV is modeled instantaneous irradiance index. */
data class WeatherHour(
    val time: LocalDateTime, val temperatureC: Double?, val condition: WeatherKind, val isDay: Boolean?,
    val humidityPercent: Int?, val windKmh: Double?, val precipitationMm: Double?, val precipitationChancePercent: Int?,
    val uvIndex: Double?,
)
data class WeatherReport(val zone: ZoneId, val now: WeatherNow, val days: List<WeatherDay>, val hours: List<WeatherHour> = emptyList()) {
    /** Includes the hour containing this report's observation. Use its timestamp, not device-local time, for a cached report. */
    fun upcomingHours(count: Int = 12): List<WeatherHour> = hours.asSequence()
        .filter { !it.time.isBefore(now.time.truncatedTo(ChronoUnit.HOURS)) }
        .take(count.coerceIn(0, 24)).toList()
}

enum class WeatherIssue { Network, RateLimited, Service, InvalidData }
class WeatherFailure(val issue: WeatherIssue) : IOException(issue.name)

internal object WeatherJson {
    private fun obj(body: String): JsonObject {
        if (body.length !in 2..65536) throw WeatherFailure(WeatherIssue.InvalidData)
        return try {
            Json.parseToJsonElement(body) as? JsonObject ?: throw WeatherFailure(WeatherIssue.InvalidData)
        } catch (_: IllegalArgumentException) { throw WeatherFailure(WeatherIssue.InvalidData) }
    }
    private fun JsonObject.str(key: String) = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
    private fun JsonPrimitive?.number() = this?.doubleOrNull?.takeIf(Double::isFinite)
    private fun JsonObject.num(key: String) = (this[key] as? JsonPrimitive).number()
    private fun JsonObject.int(key: String) = (this[key] as? JsonPrimitive)?.intOrNull
    private fun time(value: String?): LocalDateTime? = value?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
    private fun daylight(value: Int?) = when (value) { 0 -> false; 1 -> true; else -> null }
    private fun place(o: JsonObject): WeatherPlace? {
        return try {
            WeatherPlace(
                (o["id"] as? JsonPrimitive)?.longOrNull ?: return null,
                o.str("name")?.trim()?.take(180) ?: return null, o.str("admin1").orEmpty().take(180),
                (o.str("country") ?: o.str("country_code")).orEmpty().take(180), o.num("latitude") ?: return null,
                o.num("longitude") ?: return null,
            )
        } catch (_: IllegalArgumentException) { null }
    }
    fun places(body: String): List<WeatherPlace> {
        val o = obj(body)
        if ((o["error"] as? JsonPrimitive)?.contentOrNull == "true") throw WeatherFailure(WeatherIssue.Service)
        if ("results" !in o) return emptyList() // Provider returns only generationtime_ms for no matches.
        val results = o["results"] as? JsonArray ?: throw WeatherFailure(WeatherIssue.InvalidData)
        return results.mapNotNull { (it as? JsonObject)?.let(::place) }.distinctBy { it.id }.take(6)
    }
    fun encodePlace(p: WeatherPlace) = buildJsonObject {
        put("id", p.id); put("name", p.name); put("admin1", p.region); put("country", p.country)
        put("latitude", p.latitude); put("longitude", p.longitude)
    }.toString()
    fun decodePlace(body: String) = place(obj(body))
    private fun JsonObject.item(key: String, i: Int) = (this[key] as? JsonArray)?.getOrNull(i) as? JsonPrimitive
    private fun hours(hourly: JsonObject?, date: LocalDate): List<WeatherHour> {
        if (hourly == null) return emptyList()
        val times = hourly["time"] as? JsonArray ?: return emptyList()
        // Four forecast days normally provide 96 timestamps, but local DST boundaries need not have 24 hours.
        return times.take(100).mapIndexedNotNull { index, raw ->
            val t = time((raw as? JsonPrimitive)?.contentOrNull) ?: return@mapIndexedNotNull null
            if (t.toLocalDate().isBefore(date) || t.toLocalDate().isAfter(date.plusDays(4))) return@mapIndexedNotNull null
            WeatherHour(t, hourly.item("temperature_2m",index).number(),
                WeatherKind.fromWmo(hourly.item("weather_code",index)?.intOrNull), daylight(hourly.item("is_day",index)?.intOrNull),
                hourly.item("relative_humidity_2m",index)?.intOrNull?.takeIf { it in 0..100 },
                hourly.item("wind_speed_10m",index).number()?.takeIf { it >= 0 },
                hourly.item("precipitation",index).number()?.takeIf { it >= 0 },
                hourly.item("precipitation_probability",index)?.intOrNull?.takeIf { it in 0..100 },
                hourly.item("uv_index",index).number()?.takeIf { it >= 0 })
        }.sortedBy { it.time }
    }
    fun forecast(body: String): WeatherReport {
        val root = obj(body)
        val cur = root["current"] as? JsonObject ?: throw WeatherFailure(WeatherIssue.InvalidData)
        val zone = root.str("timezone")?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: throw WeatherFailure(WeatherIssue.InvalidData)
        val now = WeatherNow(
            time(cur.str("time")) ?: throw WeatherFailure(WeatherIssue.InvalidData),
            cur.num("temperature_2m") ?: throw WeatherFailure(WeatherIssue.InvalidData),
            cur.num("apparent_temperature"), cur.int("relative_humidity_2m")?.takeIf { it in 0..100 },
            cur.num("wind_speed_10m")?.takeIf { it >= 0 }, cur.num("precipitation")?.takeIf { it >= 0 },
            cur.int("interval")?.takeIf { it > 0 }, daylight(cur.int("is_day")),
            WeatherKind.fromWmo(cur.int("weather_code")),
        )
        val daily = root["daily"] as? JsonObject ?: throw WeatherFailure(WeatherIssue.InvalidData)
        val dates = daily["time"] as? JsonArray ?: throw WeatherFailure(WeatherIssue.InvalidData)
        val days = dates.take(4).mapIndexedNotNull { index, raw ->
            val date = (raw as? JsonPrimitive)?.contentOrNull?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: return@mapIndexedNotNull null
            // Always retain the original parallel-array index; a polar-night null sunrise must not shift another day's data.
            WeatherDay(date, WeatherKind.fromWmo(daily.item("weather_code",index)?.intOrNull),
                daily.item("temperature_2m_min",index).number(),
                daily.item("temperature_2m_max",index).number(), time(daily.item("sunrise",index)?.contentOrNull),
                time(daily.item("sunset",index)?.contentOrNull), daily.item("precipitation_probability_max",index)?.intOrNull?.takeIf { it in 0..100 },
                daily.item("uv_index_max",index).number()?.takeIf { it >= 0 },
                daily.item("precipitation_sum",index).number()?.takeIf { it >= 0 })
        }
        if (days.isEmpty()) throw WeatherFailure(WeatherIssue.InvalidData)
        return WeatherReport(zone, now, days, hours(root["hourly"] as? JsonObject, now.time.toLocalDate()))
    }
}
