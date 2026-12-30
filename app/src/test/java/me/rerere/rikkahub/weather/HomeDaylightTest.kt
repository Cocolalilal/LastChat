package me.rerere.rikkahub.weather
import org.junit.Test
import org.junit.Assert.*
import java.time.*

class HomeDaylightTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val date = LocalDate.of(2026, 12, 30)
    private val day = WeatherDay(date, WeatherKind.Clear, null, null, date.atTime(7, 0), date.atTime(19, 0), null, null)
    private fun report(days: List<WeatherDay>) = WeatherReport(zone,
        WeatherNow(date.atTime(8,0),12.0,null,null,null,null,null,true,WeatherKind.Clear), days)
    private fun now(hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    @Test fun usesRealPlaceZoneAndCurrentTimeNotObservationClock() {
        assertEquals(.5f, homeDaylight(report(listOf(day)), now(13)).position!!, .0001f)
        assertNull(homeDaylight(report(listOf(day)), now(23)).position)
        assertNull(homeDaylight(report(listOf(day)), now(5)).position)
    }
    @Test fun missingOrOtherDayCannotCreateFakeSun() {
        assertNull(homeDaylight(report(listOf(day.copy(sunrise = null))), now(13)).position)
        assertEquals(HomeDaylight(null, null, null), homeDaylight(report(listOf(day.copy(date=date.minusDays(1)))), now(13)))
        assertEquals(HomeDaylight(null, null, null), homeDaylight(null, now(13)))
    }
}
