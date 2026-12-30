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
        assertEquals("Choose town", displayFarmPlaceName("जयपुर · उदाहरण / Jaipur · example", "en"))
        assertEquals("नगर चुनें", displayFarmPlaceName("जयपुर · उदाहरण / Jaipur · example", "hi"))
        assertEquals("Choose town", displayFarmPlaceName("", "en"))
        assertEquals("Actual village, Actual district", displayFarmPlaceName("Actual village, Actual district", "hi"))
    }
    @Test fun segmentedControlsAdaptToNarrowWidthAndLargeText() {
        assertEquals(4, farmSegmentColumns(4, 360f, 1f))
        assertEquals(2, farmSegmentColumns(4, 280f, 1f))
        assertEquals(2, farmSegmentColumns(3, 450f, 1.3f))
        assertEquals(1, farmSegmentColumns(4, 160f, 1f))
        assertEquals(1, farmSegmentColumns(3, 360f, 1.8f))
        assertEquals(1, farmSegmentColumns(0, 320f, 1f))
    }
}
