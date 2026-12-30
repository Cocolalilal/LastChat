package me.rerere.rikkahub.weather

internal fun WeatherPlace.isApproximateWeatherArea(): Boolean = id == Long.MAX_VALUE
internal fun WeatherPlace.isGenericWeatherArea(): Boolean = isApproximateWeatherArea() &&
    name in setOf("Current location", "मौजूदा लोकेशन", "Approximate area", "अनुमानित इलाका")

/** A nearby catalogue place is not a verified village. A local nickname never changes the forecast area. */
internal fun weatherAreaDisplayName(place: WeatherPlace, language: String, nearby: String?): String {
    if (!place.isApproximateWeatherArea()) return place.label
    val hi = language == "hi"
    val area = if (hi) "अनुमानित इलाका" else "Approximate area"
    if (!place.isGenericWeatherArea()) return "${place.name} · $area"
    return if (nearby.isNullOrBlank()) area
    else if (hi) "$nearby के पास · $area" else "Near $nearby · $area"
}
internal fun renamedWeatherArea(place: WeatherPlace, label: String): WeatherPlace? {
    val name = label.trim().take(80)
    if (!place.isApproximateWeatherArea() || name.isBlank() || label.any { it.isISOControl() }) return null
    return place.copy(name = name)
}
internal fun sameWeatherArea(a: WeatherPlace?, b: WeatherPlace): Boolean =
    a != null && a.id == b.id && a.latitude == b.latitude && a.longitude == b.longitude
