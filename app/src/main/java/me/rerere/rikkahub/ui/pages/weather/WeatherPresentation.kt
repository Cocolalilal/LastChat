package me.rerere.rikkahub.ui.pages.weather

import me.rerere.rikkahub.weather.*
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

internal fun number(value: Double?, locale: Locale, digits: Int = 1): String {
    val n = value?.takeIf { it.isFinite() } ?: return "—"
    return java.text.NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false; maximumFractionDigits = digits; minimumFractionDigits = 0
    }.format(n)
}
internal fun measure(value: Double?, unit: String, locale: Locale, digits: Int = 1) =
    if (value == null || !value.isFinite()) "—" else number(value, locale, digits) + unit
internal fun timeLabel(time: LocalDateTime?, locale: Locale, use24: Boolean) =
    time?.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", locale)) ?: "—"
internal fun forecastAtHour(report: WeatherReport) =
    report.hours.firstOrNull { it.time == report.now.time.truncatedTo(ChronoUnit.HOURS) }
internal fun daylightPosition(now: LocalDateTime?, rise: LocalDateTime?, set: LocalDateTime?): Float? {
    if (now == null || rise == null || set == null || !set.isAfter(rise) || now < rise || now > set) return null
    return (Duration.between(rise, now).toMillis().toDouble() / Duration.between(rise, set).toMillis()).toFloat()
}
/** Roughly equally spaced actual hours; no interpolation through missing temperature observations. */
internal fun <T> summaryPoints(values: List<T>, maximum: Int): List<T> = when {
    values.isEmpty() || maximum < 1 -> emptyList()
    maximum == 1 -> listOf(values.first())
    values.size <= maximum -> values
    else -> (0 until maximum).map { i -> values[(i.toDouble() * values.lastIndex / (maximum - 1)).roundToInt()] }
}
internal enum class WeatherDetail { Hourly, FourDays, Day, Humidity, Wind, Precipitation, UV, Sun, Planner, Irrigation, Fieldwork, Crop, Soil, Sources }
