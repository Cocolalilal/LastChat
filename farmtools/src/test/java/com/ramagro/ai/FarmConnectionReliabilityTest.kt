package com.ramagro.ai

import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.local.WeatherCacheDao
import com.ramagro.ai.data.local.WeatherCacheEntity
import com.ramagro.ai.data.local.FarmEntity
import com.ramagro.ai.data.remote.FarmWeatherRequest
import com.ramagro.ai.data.remote.FarmWeatherResponseParser
import com.ramagro.ai.data.remote.ZeroCostApiService
import com.ramagro.ai.data.repository.FarmReferenceTrust
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class FarmConnectionReliabilityTest {
    @Test fun publicCatalogueCoverageAndAmbiguousSearch() {
        assertEquals(6486, FarmForecastCatalog.places.size)
        assertEquals(6486, FarmForecastCatalog.places.map { it.publicId }.toSet().size)
        val sikar = FarmForecastCatalog.search("Sikar")!!
        assertEquals("1256320", FarmForecastCatalog.at(sikar)?.publicId)
        assertEquals(sikar, FarmForecastCatalog.indexOfPublicId("1256320"))
        assertNull(FarmForecastCatalog.search("Rampura")) // several real towns; never guess
        assertTrue(FarmForecastCatalog.matches("Rampura").size >= 2)
        assertNotNull(FarmForecastCatalog.nearest(GeoPoint(28.61,77.21)))
        assertNull(FarmForecastCatalog.nearest(GeoPoint(0.0,0.0)))
    }
    @Test fun exactPublicTownOnlyInRequest() {
        val index = FarmForecastCatalog.nearest(GeoPoint(27.61974,75.14232))!!
        val url = FarmWeatherRequest.url(index)!!
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?latitude=27.61&longitude=75.14&"))
        assertFalse(url.contains("27.61974")); assertFalse(url.contains("75.14232")); assertFalse(url.contains("apikey", true))
        assertNull(FarmWeatherRequest.url(-1)); assertNull(FarmWeatherRequest.url(Int.MAX_VALUE))
        assertEquals("farm-om-public-v2-1256320-en", FarmWeatherRequest.cacheKey(index,"en"))
    }
    @Test fun locationRejectsStaleInaccurateSentinelAndInvalidFixes() {
        assertTrue(FarmLocationPolicy.acceptable(27.62,75.14, 10_000L, 200f,false))
        assertFalse(FarmLocationPolicy.acceptable(27.62,75.14, 130_000L, 100f,false))
        assertFalse(FarmLocationPolicy.acceptable(27.62,75.14, 100L, 50_000f,false))
        assertFalse(FarmLocationPolicy.acceptable(27.62,75.14, 100L, null,false))
        assertFalse(FarmLocationPolicy.acceptable(0.0,0.0, 100L, 10f,false))
        assertFalse(FarmLocationPolicy.acceptable(Double.NaN,75.14, 100L, 10f,false))
        assertTrue(FarmLocationPolicy.acceptable(27.62,75.14, 1_000L, 8f,true))
        assertFalse(FarmLocationPolicy.acceptable(27.62,75.14, 31_000L, 8f,true))
        assertFalse(FarmLocationPolicy.acceptable(27.62,75.14, 1_000L, 100f,true))
    }
    @Test fun actualPublicSikarPayloadParsesWithCorrectProviderTime() {
        val body = javaClass.classLoader!!.getResourceAsStream("fixtures/open-meteo-public-sikar.json")!!.bufferedReader().use { it.readText() }
        val wx = FarmWeatherResponseParser.parse(body, "en", 1_800_000_000_000L)
        assertEquals(WeatherLoadStatus.READY, wx.status)
        assertEquals("Open-Meteo", wx.source)
        assertTrue(wx.hourly.size in 1..48)
        assertEquals(7,wx.forecast.size)
        assertEquals(wx.modelTimeIso.take(13), wx.hourly.first().timeIso.take(13))
        assertTrue(wx.forecast.all { it.max >= it.min })
    }
    @Test fun missingConditionsAndDailyTemperatureAreNeverInvented() {
        val body = """{"current":{"time":"2026-12-29T14:15","temperature_2m":18},"hourly":{"time":["2026-12-29T00:00","2026-12-29T15:00"],"temperature_2m":[99,19],"precipitation_probability":[95,4]},"daily":{"time":["2026-12-29"],"temperature_2m_max":[null],"temperature_2m_min":[10]}}"""
        val wx = FarmWeatherResponseParser.parse(body,"en",1_800_000_000_000L)
        assertEquals("Condition unavailable",wx.condition); assertNull(wx.rainProb)
        assertNull(wx.maxTemp); assertTrue(wx.forecast.isEmpty()); assertNull(wx.sprayOk)
        assertEquals("2026-12-29T15:00",wx.hourly.first().timeIso)
        assertEquals("unknown",wx.hourly.first().icon); assertEquals("unknown",wx.hourly.first().sprayStatus)
        assertTrue(runCatching { FarmWeatherResponseParser.parse("""{"current":{"time":"2026-12-29T14:15"}}""","en",0) }.isFailure)
    }
    private class Cache(var item: WeatherCacheEntity? = null) : WeatherCacheDao {
        override suspend fun getCache(key: String) = item?.takeIf { it.key == key }
        override suspend fun putCache(cache: WeatherCacheEntity) { item = cache }
    }
    @Test fun offlineNoNetworkAndStaleCacheIsNotLive() = runBlocking {
        val index = FarmForecastCatalog.search("Sikar")!!
        val cache = Cache()
        val service = ZeroCostApiService(cache)
        val unavailable = service.fetchCityForecast(index,"en",true,networkValidated=false)
        assertEquals(WeatherLoadStatus.ERROR, unavailable.status); assertNull(unavailable.temp)
        val now = System.currentTimeMillis()
        val key = FarmWeatherRequest.cacheKey(index,"en")!!
        cache.item = WeatherCacheEntity(key,Json.encodeToString(WeatherData(status=WeatherLoadStatus.READY,temp=18,live=true,source="Open-Meteo")),now-3_600_000,now-1)
        val stale = service.fetchCityForecast(index,"en",true,networkValidated=false)
        assertEquals(WeatherLoadStatus.READY,stale.status); assertTrue(stale.isStale); assertFalse(stale.live); assertNull(stale.sprayOk); assertTrue(stale.warnings.isEmpty())
        assertEquals(18,stale.temp!!)
        cache.item = cache.item!!.copy(updatedAt=now-80L*60*60*1000)
        assertEquals(WeatherLoadStatus.ERROR,service.fetchCityForecast(index,"en",true,networkValidated=false).status)
    }
    @Test fun aiDraftContainsOnlyExplicitReviewedSafeSummariesAndNoAccountData() {
        val report = FarmReferenceTrust.observation("private-id", "pest", "गेहूँ", "leaf", "content://private-photo", "private-farm-location", "private-date")
        val farm = FarmEntity(name="private-farmer-name",crop="गेहूँ",areaBigha=2.0,areaAcre=1.2,areaHectare=0.48,polygonJson="private-gps-corners",notes="private-notes",createdAt="private-date")
        val wx = FarmAskDraft.weatherSummary(WeatherData(status=WeatherLoadStatus.READY,temp=18,source="Open-Meteo"),"Sikar, Rajasthan")
        val draft=FarmAskDraft.build("What should I observe?",wx,FarmAskDraft.observationSummary(report),FarmAskDraft.farmsSummary(listOf(farm)))!!
        assertTrue(draft.contains("Sikar")); assertTrue(draft.contains("गेहूँ")); assertTrue(draft.contains("1.20 acres")); assertFalse(draft.contains("private-")); assertFalse(draft.contains("content://"))
        assertFalse(FarmAskDraft.build("Question",null,null,null)!!.contains("Saved observation"))
        assertNull(FarmAskDraft.build("",wx,null,null)); assertNull(FarmAskDraft.build("x".repeat(1201),null,null,null))
        assertNull(FarmAskDraft.weatherSummary(WeatherData(),"town")); assertNull(FarmAskDraft.farmsSummary(emptyList()))
        assertFalse(FarmAskDraftContract.validDraft("x".repeat(3601)))
    }
    @Test fun persistedForecastHydratesWithoutAnyNetworkAndNeverLabelsCacheLive() = runBlocking {
        val now = 1_800_000_000_000L
        val city = FarmForecastCatalog.search("Sikar")!!
        val key = FarmWeatherRequest.cacheKey(city, "en")!!
        val data = WeatherData(status=WeatherLoadStatus.READY,temp=18,live=true,source="Open-Meteo")
        val cache = Cache(WeatherCacheEntity(key, Json.encodeToString(data), now - 60_000, now + 60_000))
        val service = ZeroCostApiService(cache)
        assertEquals(18, service.cachedCityForecast(city, "en", now)!!.temp)
        assertFalse(service.cachedCityForecast(city, "en", now)!!.live)
        assertFalse(service.cachedCityForecast(city, "en", now)!!.isStale)
        cache.item = cache.item!!.copy(expiresAt = now - 1)
        assertTrue(service.cachedCityForecast(city, "en", now)!!.isStale)
        cache.item = cache.item!!.copy(updatedAt = now - 73L*60*60*1000)
        assertNull(service.cachedCityForecast(city, "en", now))
        cache.item = cache.item!!.copy(updatedAt = now + 1)
        assertNull(service.cachedCityForecast(city, "en", now))
    }

}
