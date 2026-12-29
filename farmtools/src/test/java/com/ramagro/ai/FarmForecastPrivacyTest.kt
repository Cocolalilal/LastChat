package com.ramagro.ai

import com.ramagro.ai.data.model.GeoPoint
import org.junit.Assert.*
import org.junit.Test

class FarmForecastPrivacyTest {
    @Test fun directoryOnlyReturnsPredefinedTowns() {
        assertNull(FarmForecastCatalog.at(-1))
        assertNull(FarmForecastCatalog.at(FarmForecastCatalog.places.size))
        val id = FarmForecastCatalog.search("sikar")!!
        assertEquals("सीकर", FarmForecastCatalog.at(id)?.district)
        assertNull(FarmForecastCatalog.search("My private address not in the catalogue"))
    }
    @Test fun nearbySearchUsesLocalCoordinatesButOnlyYieldsPublicCityIndex() {
        val point = GeoPoint(27.61974, 75.14232)
        val index = FarmForecastCatalog.nearest(point)!!
        val town = FarmForecastCatalog.at(index)!!
        assertEquals("सीकर", town.district)
        assertNotEquals(point.lat, town.lat, 0.00001)
        assertNotEquals(point.lng, town.lng, 0.00001)
    }
    @Test fun anUncoveredOrInvalidAreaDoesNotGoOnlineOrSilentlyUseJaipur() {
        assertNull(FarmForecastCatalog.nearest(GeoPoint(51.50, -0.12)))
        assertNull(FarmForecastCatalog.nearest(GeoPoint(Double.NaN, 75.0)))
    }
}
