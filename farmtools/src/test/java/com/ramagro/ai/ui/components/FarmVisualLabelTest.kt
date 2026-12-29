package com.ramagro.ai.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FarmVisualLabelTest {
    @Test fun missingUnknownAndPendingNeverMeanSunshine() {
        for (condition in listOf("", "Unknown", "Pending", "अज्ञात", "डेटा लंबित", "unsupported"))
            assertEquals(FarmWeatherIcon.UNKNOWN, classifyWeatherGlyph(condition))
    }

    @Test fun recognizedBilingualForecastsGetTheRightIcon() {
        assertEquals(FarmWeatherIcon.SUN, classifyWeatherGlyph("Clear Sky"))
        assertEquals(FarmWeatherIcon.CLOUD, classifyWeatherGlyph("Overcast"))
        assertEquals(FarmWeatherIcon.RAIN, classifyWeatherGlyph("हल्की बूंदाबांदी"))
        assertEquals(FarmWeatherIcon.RAIN, classifyWeatherGlyph("Drizzle"))
        assertEquals(FarmWeatherIcon.FOG, classifyWeatherGlyph("कोहरा / धुंध"))
        assertEquals(FarmWeatherIcon.STORM, classifyWeatherGlyph("Thunderstorm"))
    }

    @Test fun onlyExampleAndMissingPlaceLabelsAreLocalized() {
        assertEquals("Jaipur · example", displayFarmPlaceName("जयपुर · उदाहरण / Jaipur · example", "en"))
        assertEquals("जयपुर · उदाहरण", displayFarmPlaceName("जयपुर · उदाहरण / Jaipur · example", "hi"))
        assertEquals("Choose district", displayFarmPlaceName("", "en"))
        assertEquals("Actual village, Actual district", displayFarmPlaceName("Actual village, Actual district", "hi"))
    }
}
