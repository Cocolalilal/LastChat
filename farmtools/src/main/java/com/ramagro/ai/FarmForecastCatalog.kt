package com.ramagro.ai

import com.ramagro.ai.data.model.GeoPoint
import com.ramagro.ai.data.model.RegionPreset
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.util.GeoMath
import java.util.Locale

/** An offline district directory: only its public reference centres can be looked up. */
internal object FarmForecastCatalog {
    fun at(index: Int): RegionPreset? = AgriData.REGION_PRESETS.getOrNull(index)
    private val english = listOf("sanganer jaipur", "chomu jaipur", "sikar", "fatehpur sikar",
        "alwar", "kota", "jodhpur", "bikaner", "suratgarh ganganagar", "merta nagaur", "hisar",
        "indore", "agra")
    fun search(query: String): Int? {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.length < 2) return null
        return AgriData.REGION_PRESETS.indices.firstOrNull { i ->
            val p = at(i)!!
            listOf(p.village, p.district, english.getOrNull(i).orEmpty()).any { it.contains(q, ignoreCase = true) }
        }
    }
    fun nearest(local: GeoPoint): Int? {
        if (!GeoMath.isValidCoordinate(local.lat, local.lng)) return null
        val nearest = AgriData.REGION_PRESETS.mapIndexed { i, place ->
            i to GeoMath.distanceMeters(local, GeoPoint(place.lat, place.lng))
        }.minByOrNull { it.second }
        return nearest?.takeIf { it.second <= 75_000.0 }?.first
    }
}
