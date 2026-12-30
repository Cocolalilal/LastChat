package com.ramagro.ai.ui.components

import java.util.Locale

/** Adaptive tab rows keep long translations and larger text usable instead of hiding labels. */
internal fun farmSegmentColumns(count: Int, availableDp: Float, fontScale: Float): Int {
    if (count <= 1) return 1
    return when {
        availableDp < 180f || fontScale > 1.7f -> 1
        availableDp / count < 78f || fontScale > 1.2f -> minOf(2, count)
        else -> count
    }
}

// Display only: a missing condition must never be drawn as guaranteed sunshine.
internal enum class FarmWeatherIcon { SUN, CLOUD, RAIN, STORM, FOG, UNKNOWN }

internal fun classifyWeatherGlyph(condition: String): FarmWeatherIcon {
    val value = condition.trim().lowercase(Locale.ROOT)
    return when {
        value.contains("आँधी") || value.contains("तूफ़ान") || value.contains("thunder") || value.contains("storm") -> FarmWeatherIcon.STORM
        value.contains("बारिश") || value.contains("बूंदाबांदी") || value.contains("बौछार") ||
            value.contains("rain") || value.contains("drizzle") || value.contains("shower") -> FarmWeatherIcon.RAIN
        value.contains("कोहरा") || value.contains("धुंध") || value.contains("fog") -> FarmWeatherIcon.FOG
        value.contains("बादल") || value.contains("cloud") || value.contains("partly") || value.contains("overcast") -> FarmWeatherIcon.CLOUD
        value.contains("साफ़") || value.contains("साफ") || value.contains("धूप") ||
            value.contains("clear") || value.contains("sunny") -> FarmWeatherIcon.SUN
        else -> FarmWeatherIcon.UNKNOWN
    }
}

// Legacy example values are never presented as a selected real place.
internal fun isExampleFarmPlace(name: String): Boolean =
    name == "जयपुर · उदाहरण / Jaipur · example"

internal fun displayFarmPlaceName(name: String, lang: String): String = when {
    isExampleFarmPlace(name) || name.isBlank() -> if (lang == "en") "Choose town" else "नगर चुनें"
    else -> name
}
