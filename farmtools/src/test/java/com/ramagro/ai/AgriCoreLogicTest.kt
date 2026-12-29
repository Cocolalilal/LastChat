package com.ramagro.ai

import com.ramagro.ai.data.model.GeoPoint
import com.ramagro.ai.data.model.PestReportCategory
import com.ramagro.ai.data.model.WeatherData
import com.ramagro.ai.data.model.WeatherLoadStatus
import com.ramagro.ai.util.GeoMath
import org.junit.Assert.*
import org.junit.Test

class AgriCoreLogicTest {
    @Test fun regionalBighaUsesChosenSquareMetresForWaterAndArea() {
        assertEquals(1618.74, GeoMath.sqmPerBigha("kachha", 0.0), 0.001)
        assertEquals(1200.0, GeoMath.sqmPerBigha("custom", 1200.0), 0.001)
        assertEquals(2529.285, GeoMath.sqmPerBigha("custom", Double.NaN), 0.001)
        val small = GeoMath.estimateWaterBudget("गेहूँ", 1.0, 25, 0.0, null, et0Override = 4.0, bighaSqm = 1000.0)
        val large = GeoMath.estimateWaterBudget("गेहूँ", 1.0, 25, 0.0, null, et0Override = 4.0, bighaSqm = 2000.0)
        assertEquals(small.litersPerDay * 2, large.litersPerDay)
    }


    @Test
    fun coordinateValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(GeoMath.isValidCoordinate(26.9124, 75.7873))
        assertTrue(GeoMath.isValidCoordinate(-90.0, 180.0))
        assertFalse(GeoMath.isValidCoordinate(91.0, 75.0))
        assertFalse(GeoMath.isValidCoordinate(26.9, -181.0))
        assertFalse(GeoMath.isValidCoordinate(Double.NaN, 75.0))
        assertFalse(GeoMath.isValidCoordinate(26.9, Double.POSITIVE_INFINITY))
    }

    @Test
    fun polygonValidation_detectsDuplicatesAndSelfIntersection() {
        val validSquare = listOf(
            GeoPoint(26.9000, 75.7000),
            GeoPoint(26.9010, 75.7000),
            GeoPoint(26.9010, 75.7010),
            GeoPoint(26.9000, 75.7010)
        )
        val ok = GeoMath.validatePolygon(validSquare, "en")
        assertTrue(ok.isValid)
        assertFalse(ok.hasDuplicates)
        assertFalse(ok.isSelfIntersecting)

        val bowTie = listOf(
            GeoPoint(26.9000, 75.7000),
            GeoPoint(26.9010, 75.7010),
            GeoPoint(26.9010, 75.7000),
            GeoPoint(26.9000, 75.7010)
        )
        val crossing = GeoMath.validatePolygon(bowTie, "en")
        assertFalse(crossing.isValid)
        assertTrue(crossing.isSelfIntersecting)

        val dupPts = listOf(
            GeoPoint(26.9000, 75.7000),
            GeoPoint(26.9000001, 75.7000001),
            GeoPoint(26.9010, 75.7010)
        )
        val dupRes = GeoMath.validatePolygon(dupPts, "en")
        assertTrue(dupRes.hasDuplicates)
    }

    @Test
    fun fieldAreaAndPerimeter_andRegionalBighaConversions() {
        // ~100m x ~100m square near Jaipur (~1 hectare)
        val square = listOf(
            GeoPoint(26.9000, 75.7000),
            GeoPoint(26.9009, 75.7000),
            GeoPoint(26.9009, 75.7010),
            GeoPoint(26.9000, 75.7010)
        )
        val pucca = GeoMath.computeFieldArea(square, bighaType = "pucca")
        val custom = GeoMath.computeFieldArea(square, bighaType = "custom", customBighaSqm = 2000.0)

        assertTrue("Expected area around 9000–11000 sqm, got ${pucca.sqm}", pucca.sqm in 9000..11000)
        assertTrue("Expected perimeter around 380–420 m, got ${pucca.perimeterM}", pucca.perimeterM in 380..420)
        assertTrue(pucca.hectare > 0.85 && pucca.hectare < 1.15)
        assertTrue("Custom 2000 sqm bigha should yield higher count than 2529.285 sqm pucca bigha", custom.bigha > pucca.bigha)
    }

    @Test
    fun geoJsonExportImport_roundTripsValidAndRejectsMalformed() {
        val pts = listOf(
            GeoPoint(26.91, 75.78),
            GeoPoint(26.92, 75.78),
            GeoPoint(26.92, 75.79),
            GeoPoint(26.91, 75.79)
        )
        val json = GeoMath.exportGeoJson("North Plot", "Wheat", pts)
        val parsed = GeoMath.importGeoJsonPolygon(json)
        assertNotNull(parsed)
        val (name, crop, importedPts) = parsed!!
        assertEquals("North Plot", name)
        assertEquals("Wheat", crop)
        assertEquals(4, importedPts.size)
        assertEquals(pts.first().lat, importedPts.first().lat, 1e-6)
        assertEquals(pts.first().lng, importedPts.first().lng, 1e-6)

        assertNull(GeoMath.importGeoJsonPolygon("not-json"))
        assertNull(GeoMath.importGeoJsonPolygon("""{"type":"Point","coordinates":[75.7,26.9]}"""))
        assertNull(GeoMath.importGeoJsonPolygon("""{"type":"Polygon","coordinates":[[[200,26],[75,26],[75,27],[200,26]]]}"""))
    }

    @Test
    fun honestWeatherSummary_neverFabricatesNullRainProb() {
        val missingWeather = WeatherData(status = WeatherLoadStatus.ERROR)
        val unavailable = GeoMath.buildHonestWeatherSummary("Jaipur", missingWeather, "en")
        assertTrue(unavailable.contains("not available", ignoreCase = true))

        val metFallback = WeatherData(
            status = WeatherLoadStatus.READY,
            temp = 26,
            humidity = 52,
            wind = 8,
            rainProb = null,
            rainMm = 0.0,
            sprayOk = null,
            source = "MET Norway"
        )
        val summaryEn = GeoMath.buildHonestWeatherSummary("Jaipur", metFallback, "en")
        assertTrue(summaryEn.contains("rain chance unknown", ignoreCase = true))
        assertFalse(summaryEn.contains("rain chance 0%"))
        assertTrue(summaryEn.contains("Insufficient wind/rain probability"))

        val summaryHi = GeoMath.buildHonestWeatherSummary("जयपुर", metFallback, "hi")
        assertTrue(summaryHi.contains("बारिश संभावना अज्ञात"))
    }

    @Test
    fun evaluateSprayHour_flagsWindRainAndUnknown() {
        assertEquals("unknown", GeoMath.evaluateSprayHour(24, null, null, null, null, "en").first)
        assertEquals("avoid", GeoMath.evaluateSprayHour(24, 6, 10, 65, 0.0, "en").first)
        assertEquals("avoid", GeoMath.evaluateSprayHour(24, 18, 22, 10, 0.0, "en").first)
        assertEquals("caution", GeoMath.evaluateSprayHour(37, 5, 8, 5, 0.0, "en").first)
        assertEquals("suitable", GeoMath.evaluateSprayHour(25, 6, 9, 10, 0.0, "en").first)
    }

    @Test
    fun fuzzCoordinateForPrivacy_roundsToPointZeroOneDegree() {
        val (fLat, fLng) = GeoMath.fuzzCoordinateForPrivacy(26.91243, 75.78739)
        assertEquals(26.91, fLat, 1e-6)
        assertEquals(75.79, fLng, 1e-6)
        val dist = GeoMath.distanceKm(26.91243, 75.78739, fLat, fLng)
        assertNotNull(dist)
        assertTrue("Expected fuzz offset <= 1.2 km, got $dist", dist!! <= 1.2)
    }

    @Test
    fun computeWeatherPestRisks_tagsAsWeatherRiskOnly() {
        val coolHumid = WeatherData(
            status = WeatherLoadStatus.READY,
            temp = 17,
            humidity = 78,
            rainMm = 0.0,
            source = "Open-Meteo",
            updatedAtIst = "25 Dec, 10:00 AM IST"
        )
        val risks = GeoMath.computeWeatherPestRisks(coolHumid, "Jaipur", "2026-12-25")
        assertTrue(risks.isNotEmpty())
        assertTrue(risks.all { it.category == PestReportCategory.WEATHER_RISK })
        assertTrue(risks.all { it.isDistrictLevelOnly })

        val dryHot = WeatherData(status = WeatherLoadStatus.READY, temp = 38, humidity = 22)
        assertTrue(GeoMath.computeWeatherPestRisks(dryHot, "Jodhpur", "2026-12-25").isEmpty())
    }
}
