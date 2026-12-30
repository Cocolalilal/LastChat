package me.rerere.rikkahub.weather
import org.junit.Assert.*
import org.junit.Test

class WeatherAreaLabelTest {
    private val coarse = WeatherPlace(Long.MAX_VALUE, "Current location", "", "", 27.65, 75.15)
    @Test fun legacyGenericAreaShowsNearbyNameWithoutClaimingVillage() {
        assertEquals("Near Sikar · Approximate area", weatherAreaDisplayName(coarse,"en","Sikar"))
        assertEquals("सीकर के पास · अनुमानित इलाका", weatherAreaDisplayName(coarse,"hi","सीकर"))
        assertEquals("Approximate area", weatherAreaDisplayName(coarse,"en",null))
    }
    @Test fun localNameKeepsSameForecastCoordinates() {
        val renamed = requireNotNull(renamedWeatherArea(coarse," Singhasan "))
        assertTrue(sameWeatherArea(coarse, renamed))
        assertEquals("Singhasan · Approximate area",weatherAreaDisplayName(renamed,"en","Sikar"))
        assertNull(renamedWeatherArea(coarse," "))
        assertNull(renamedWeatherArea(coarse,"x\n"))
        assertFalse(sameWeatherArea(coarse, renamed.copy(latitude = 27.7)))
    }
    @Test fun explicitPublicTownRemainsItsVerifiedCatalogueName() {
        val city = WeatherPlace(1,"Sikar","Rajasthan","India",27.6,75.15)
        assertEquals(city.label,weatherAreaDisplayName(city,"hi","other"))
        assertNull(renamedWeatherArea(city,"Wrong"))
    }
}
