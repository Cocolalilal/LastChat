package com.ramagro.ai

import com.ramagro.ai.util.GeoMath

/** Side-effect-free rules shared by foreground location and JVM tests. */
internal object FarmLocationPolicy {
    enum class Failure { PERMISSION, DISABLED, NO_FIX, NO_PROVIDER }
    fun acceptable(lat: Double, lng: Double, ageMs: Long, accuracyM: Float?, precise: Boolean): Boolean =
        GeoMath.isValidCoordinate(lat, lng) && !(lat == 0.0 && lng == 0.0) &&
            ageMs in 0..(if (precise) 30_000L else 120_000L) &&
            accuracyM != null && accuracyM.isFinite() && accuracyM > 0 &&
            accuracyM <= if (precise) 35f else 25_000f
}
