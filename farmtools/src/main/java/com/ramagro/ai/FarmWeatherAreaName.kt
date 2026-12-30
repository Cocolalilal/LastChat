package com.ramagro.ai

import com.ramagro.ai.data.model.GeoPoint
import com.ramagro.ai.util.GeoMath

/** Local label for an already-rounded weather tile; no GPS read, network request or persistence. */
object FarmWeatherAreaName {
    fun nearby(latitude: Double, longitude: Double, language: String): String? {
        val point = GeoPoint(latitude, longitude)
        val town = FarmForecastCatalog.nearest(point)?.let(FarmForecastCatalog::at) ?: return null
        // A distant district is not the user's village; offer a local label only within 25 km.
        if (GeoMath.distanceMeters(point, GeoPoint(town.lat, town.lng)) > 25_000.0) return null
        return FarmForecastCatalog.label(town, language)
    }
}
