package me.rerere.rikkahub.weather

import java.io.IOException
import java.net.URI
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

private fun assertEquals(expected: Any?, actual: Any?) = org.junit.Assert.assertEquals(expected, actual)
private inline fun <reified T : Throwable> assertFailsWith(noinline action: () -> Unit): T = assertThrows(T::class.java, action)
private suspend inline fun <reified T : Throwable> failsSuspending(crossinline action: suspend () -> Unit): T {
    try { action() } catch (t: Throwable) { if (t is T) return t; throw t }
    throw AssertionError("No expected exception")
}

class WeatherRepositoryTest {
    private val city = WeatherPlace(1,"Example City","Region","Country",34.0,72.0)
    private val other = city.copy(id=2, name="Elsewhere", latitude=5.0)
    private val sample = """{"timezone":"Asia/Kolkata","current":{"time":"2026-12-29T14:30","temperature_2m":13.2,"apparent_temperature":12.8,"is_day":1,"weather_code":2,"relative_humidity_2m":76,"wind_speed_10m":4.2,"precipitation":0.4,"interval":900},"daily":{"time":["2026-12-29","2026-12-30","2026-12-31","2027-01-01"],"temperature_2m_max":[16,null,18,19],"temperature_2m_min":[8,7,9,10],"sunrise":[null,"2026-12-30T07:12"],"sunset":["2026-12-29T18:03"],"weather_code":[2,3,48,999],"precipitation_probability_max":[22,101,null,35],"precipitation_sum":[0,6.0,null,2.3],"uv_index_max":[4,null,5.0,0]}}"""
    private class Memory : WeatherStore {
        var pick: WeatherPlace? = null
        var cache: StoredWeather? = null
        override fun selected() = pick
        override fun select(place: WeatherPlace) { if (pick != place) cache=null; pick=place }
        override fun read() = cache
        override fun write(value: StoredWeather) { if (pick == value.place) cache=value }
        override fun clear() { pick=null; cache=null }
    }
    @Test fun homeCacheNeverCallsNetworkAndOnlyShowsRecentSelectedWeather() {
        val now = 1_800_000_000_000L
        val store = Memory()
        val repo = WeatherRepository(WeatherTransport { error("Home must not use network") }, store) { now }
        assertNull(repo.recentHomeSnapshot())
        repo.choose(city)
        assertNull(repo.recentHomeSnapshot())
        store.write(StoredWeather(city, now - 60_000, sample))
        assertEquals(WeatherOrigin.RecentCache, repo.recentHomeSnapshot()?.origin)
        assertEquals(13.2, repo.recentHomeSnapshot()?.report?.now?.temperatureC)
        for (ts in listOf(now + 1, now - 16 * 60_000)) {
            store.write(StoredWeather(city, ts, sample))
            assertNull(repo.recentHomeSnapshot())
        }
        store.write(StoredWeather(city, now, "{}"))
        assertNull(repo.recentHomeSnapshot())
        store.cache = StoredWeather(other, now, sample)
        assertNull(repo.recentHomeSnapshot())
        repo.forget()
        assertNull(repo.recentHomeSnapshot())
    }
    @Test fun searchIsExplicitEncodedNoCredentials() {
        assertNull(WeatherEndpoints.search(" ","hi"))
        assertNull(WeatherEndpoints.search("a","hi"))
        assertNull(WeatherEndpoints.search("A\nB","hi"))
        val address = URI(WeatherEndpoints.search("  New Delhi & count=99  ","HI")!!)
        assertEquals("geocoding-api.open-meteo.com",address.host)
        assertTrue(address.rawQuery.contains("Delhi+%26+count%3D99&count=6&language=hi"))
        assertFalse(address.rawQuery.contains("key")); assertFalse(address.rawQuery.contains("latitude"))
        assertTrue(WeatherEndpoints.search("Berlin","x&y")!!.contains("language=en"))
    }
    @Test fun searchSkipsInvalidPlacesAndKeepsCityRegionCountry() {
        val places=WeatherJson.places("""{"results":[{"id":1,"name":"Example City","admin1":"Region","country":"Country","latitude":34,"longitude":72},{"id":1,"name":"Duplicate","latitude":34,"longitude":72},{"id":2,"name":"Invalid","latitude":94,"longitude":1}]}""")
        assertEquals(listOf(city),places); assertEquals("Example City, Region, Country",places.first().label)
        assertEquals(city,WeatherJson.decodePlace(WeatherJson.encodePlace(city)))
        assertTrue(WeatherJson.places("""{"generationtime_ms":0.1}""").isEmpty())
        assertFailsWith<WeatherFailure> { WeatherJson.places("""{"error":true}""") }
    }
    @Test fun localizedTimesAndDailyNullsNeverShiftOrBecomeZero() {
        val result=WeatherJson.forecast(sample)
        assertEquals("Asia/Kolkata",result.zone.id); assertEquals(WeatherKind.PartlyCloudy,result.now.condition)
        assertEquals(13.2,result.now.temperatureC); assertEquals(0.4,result.now.precipitationMm)
        assertEquals(900,result.now.intervalSeconds); assertEquals(76,result.now.humidityPercent); assertEquals(true,result.now.isDay)
        assertEquals(4,result.days.size); assertEquals(LocalDate.parse("2027-01-01"),result.days.last().date)
        assertNull(result.days[0].sunrise); assertEquals(12,result.days[1].sunrise?.minute)
        assertNull(result.days[1].maxC); assertNull(result.days[1].precipitationChancePercent)
        assertEquals(18.0,result.days[2].maxC); assertEquals(WeatherKind.Unknown,result.days.last().condition)
        assertEquals(4.0,result.days[0].maxUv); assertNull(result.days[1].maxUv)
        assertEquals(0.0,result.days[0].precipitationSumMm)
        assertEquals(6.0,result.days[1].precipitationSumMm); assertNull(result.days[2].precipitationSumMm)
        assertEquals(2.3,result.days[3].precipitationSumMm)
    }
    @Test fun forecastRefusesBrokenData() {
        listOf("{}",sample.replace("13.2","null"),sample.replace("Asia/Kolkata","Not/AZone"),"x".repeat(65537)).forEach {
            assertEquals(WeatherIssue.InvalidData,assertFailsWith<WeatherFailure> { WeatherJson.forecast(it) }.issue)
        }
        assertFailsWith<IllegalArgumentException> { city.copy(latitude=Double.NaN) }
    }
    @Test fun noImplicitDefaultCityAndNoRequestForShortQuery() = runBlocking {
        var calls=0; val repo=WeatherRepository(WeatherTransport { calls++; sample },Memory())
        assertNull(repo.selectedPlace()); assertTrue(repo.search("x","hi").isEmpty()); assertEquals(0,calls)
    }
    @Test fun cacheDedupRefreshAndClear() = runBlocking {
        var calls=0; var now=100000L; val store=Memory()
        val repo=WeatherRepository(WeatherTransport { calls++; sample },store) { now }
        repo.choose(city); assertEquals(WeatherOrigin.Network,repo.load(city).origin)
        assertEquals(WeatherOrigin.RecentCache,repo.load(city).origin)
        assertEquals(WeatherOrigin.RecentCache,repo.load(city,true).origin)
        now+=31_000; assertEquals(WeatherOrigin.Network,repo.load(city,true).origin); assertEquals(2,calls)
        repo.forget(); assertNull(repo.selectedPlace()); assertNull(store.read())
    }
    @Test fun cachedFallbackPreservesTimestampAndFailureReasonNotWrongCity() = runBlocking {
        val then=1_800_000_000_000L; val store=Memory()
        store.select(city); store.write(StoredWeather(city,then,sample))
        val repo=WeatherRepository(WeatherTransport { throw WeatherFailure(WeatherIssue.RateLimited) },store) { then+3_600_000 }
        val got=repo.load(city); assertEquals(WeatherOrigin.OfflineCache,got.origin)
        assertEquals(then,got.fetchedAtMs); assertEquals(WeatherIssue.RateLimited,got.refreshIssue)
        assertEquals(WeatherIssue.RateLimited, failsSuspending<WeatherFailure> { repo.load(other) }.issue)
    }
    @Test fun expiredOrFutureCacheNotShownAndNoFakeReportOnNetworkFailure() = runBlocking {
        val now=1_800_000_000_000L
        for (ts in listOf(now+1,now-49*3_600_000L)) {
            val store=Memory().apply { select(city); write(StoredWeather(city,ts,sample)) }
            val repo=WeatherRepository(WeatherTransport { throw IOException() },store) { now }
            assertEquals(WeatherIssue.Network,failsSuspending<WeatherFailure> { repo.load(city) }.issue)
        }
    }
    @Test fun cancellingNeverShowsFailureOrRepopulatesForgottenPlace() = runBlocking {
        val store=Memory().apply { select(city) }
        val cancelled=WeatherRepository(WeatherTransport { throw CancellationException("screen closed") },store)
        failsSuspending<CancellationException> { cancelled.load(city) }
        val changed=WeatherRepository(WeatherTransport { store.clear(); sample },store)
        changed.load(city); assertNull(store.selected()); assertNull(store.read())
    }
    @Test fun requestUsesOnlyPlaceCoordinatesExplicitUnitsAndFourDays() {
        val uri=URI(WeatherEndpoints.forecast(city)); assertEquals("api.open-meteo.com",uri.host)
        assertEquals("/v1/forecast",uri.path); assertFalse(uri.rawQuery.contains("Country")); assertFalse(uri.rawQuery.contains("key"))
        listOf("forecast_days=4","timezone=auto","wind_speed_unit=kmh","precipitation_unit=mm","temperature_unit=celsius","sunrise,sunset","latitude=34.0","hourly=temperature_2m","precipitation_probability","precipitation_sum,uv_index_max").forEach { assertTrue(it in uri.rawQuery) }
    }
    @Test fun hourlyDataPreservesIndicesMissingValuesAndNightCodes() {
        val withHours=sample.dropLast(1)+""","hourly":{"time":["2026-12-29T13:00","2026-12-29T14:00","invalid","2026-12-29T16:00"],"temperature_2m":[12.0,null,2.0,10.0],"relative_humidity_2m":[76,77,200,80],"precipitation":[0,null,2,0.4],"precipitation_probability":[0,55,21,72],"wind_speed_10m":[5,-1,16,7],"is_day":[1,1,1,0],"weather_code":[0,2,3,45],"uv_index":[2,null,3,0]}}"""
        val report=WeatherJson.forecast(withHours)
        assertEquals(3,report.hours.size)
        val future=report.upcomingHours()
        assertEquals(2,future.size); assertEquals(LocalDateTime.parse("2026-12-29T14:00"),future[0].time)
        assertNull(future[0].temperatureC); assertNull(future[0].precipitationMm); assertNull(future[0].windKmh)
        assertEquals(55,future[0].precipitationChancePercent); assertEquals(77,future[0].humidityPercent)
        assertEquals(0.4,future[1].precipitationMm); assertEquals(WeatherKind.Fog,future[1].condition)
        assertEquals(false,future[1].isDay); assertEquals(0.0,future[1].uvIndex)
    }
    @Test fun twelveAndTwentyFourHourWindowsCrossMidnightAndNeverInventRows() {
        val times=(0..48).map { LocalDateTime.parse("2026-12-29T00:00").plusHours(it.toLong()) }
        val quoted=times.joinToString(","){ "\"$it\"" }
        val temperatures=times.joinToString(","){"12"}
        val report=WeatherJson.forecast(sample.dropLast(1)+""","hourly":{"time":[$quoted],"temperature_2m":[$temperatures]}}""")
        val a=report.upcomingHours(12); val b=report.upcomingHours(24)
        assertEquals(12,a.size); assertEquals(24,b.size)
        assertEquals(14,a.first().time.hour); assertEquals(LocalDate.parse("2026-12-30"),a.last().time.toLocalDate())
        assertEquals(13,b.last().time.hour); assertEquals(24,report.upcomingHours(999).size)
        assertTrue(report.upcomingHours(0).isEmpty())
        assertTrue(WeatherJson.forecast(sample).upcomingHours().isEmpty())
    }
    @Test fun homeRefreshOnlyUsesSelectedPlaceAndFreshCache() = runBlocking {
        var calls = 0; var now = 100_000L; val store = Memory()
        val repo = WeatherRepository(WeatherTransport { calls++; sample }, store) { now }
        assertNull(repo.refreshSelectedHome()); assertEquals(0, calls)
        repo.choose(city)
        assertEquals(WeatherOrigin.Network, repo.refreshSelectedHome()?.origin)
        assertEquals(WeatherOrigin.RecentCache, repo.refreshSelectedHome()?.origin)
        assertEquals(1, calls)
        now += 16 * 60_000
        assertEquals(WeatherOrigin.Network, repo.refreshSelectedHome()?.origin)
        assertEquals(2, calls)
        repo.forget(); assertNull(repo.refreshSelectedHome()); assertEquals(2, calls)
    }
    @Test fun homeRefreshNeverShowsExpiredOrSupersededForecast() = runBlocking {
        val now = 1_800_000_000_000L
        val store = Memory().apply { select(city); write(StoredWeather(city, now - 16 * 60_000, sample)) }
        val failing = WeatherRepository(WeatherTransport { throw IOException() }, store) { now }
        assertNull(failing.refreshSelectedHome())
        val changed = WeatherRepository(WeatherTransport { store.select(other); sample }, store) { now }
        assertNull(changed.refreshSelectedHome())
        assertEquals(other, store.selected()); assertNull(store.read())
    }

}
