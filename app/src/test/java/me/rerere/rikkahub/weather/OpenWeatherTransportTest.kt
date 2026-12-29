package me.rerere.rikkahub.weather

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test

class OpenWeatherTransportTest {
    private val url = WeatherEndpoints.search("Testtown","en")!!
    private fun transport(code: Int, payload: String) = OpenWeatherTransport(
        OkHttpClient.Builder().addInterceptor { chain ->
            val req=chain.request()
            check(req.header("Authorization")==null && req.header("Cookie")==null && req.header("Accept")=="application/json")
            Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(code).message("test")
                .body(payload.toResponseBody("application/json".toMediaType())).build()
        }.build()
    )
    @Test fun readsExpectedBodyOnly() = runBlocking {
        assertEquals("""{"results":[]}""",transport(200,"""{"results":[]}""").read(url))
    }
    @Test fun rateLimitAndServiceErrorsAreDistinct() {
        for ((code,want) in listOf(429 to WeatherIssue.RateLimited,503 to WeatherIssue.Service,302 to WeatherIssue.Service)) {
            assertEquals(want, assertThrows(WeatherFailure::class.java) { runBlocking { transport(code,"").read(url) } }.issue)
        }
    }
    @Test fun refusesOversizeResponses() {
        assertEquals(WeatherIssue.InvalidData,assertThrows(WeatherFailure::class.java) { runBlocking { transport(200,"x".repeat(65537)).read(url) } }.issue)
    }
    @Test fun cannotQueryArbitraryHostsPathsPortsUserInfoOrApiKeys() {
        val wire=transport(200,"{}")
        for (bad in listOf("http://api.open-meteo.com/v1/forecast","https://example.org/v1/forecast",
            "https://api.open-meteo.com/v1/search","https://who@api.open-meteo.com/v1/forecast","https://api.open-meteo.com:8443/v1/forecast",
            "https://api.open-meteo.com/v1/forecast?apikey=secret","https://api.open-meteo.com/v1/forecast?api_key=secret")) {
            assertThrows(IllegalArgumentException::class.java) { runBlocking { wire.read(bad) } }
        }
    }
}
