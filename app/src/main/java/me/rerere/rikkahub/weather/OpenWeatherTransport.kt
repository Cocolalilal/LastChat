package me.rerere.rikkahub.weather

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal class OpenWeatherTransport(private val http: OkHttpClient) : WeatherTransport {
    override suspend fun read(url: String): String = suspendCancellableCoroutine { cont ->
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        val target = request.url
        require(target.scheme == "https" && target.port == 443 && target.username.isEmpty() && target.password.isEmpty() && (
            target.host == "api.open-meteo.com" && target.encodedPath == "/v1/forecast" ||
            target.host == "geocoding-api.open-meteo.com" && target.encodedPath == "/v1/search"
        ))
        require(target.queryParameter("apikey") == null && !target.queryParameterNames.any { it.equals("api_key", ignoreCase = true) })
        val call = http.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(WeatherFailure(WeatherIssue.Network))
            }
            override fun onResponse(call: Call, response: Response) {
                try {
                    val result = response.use {
                        if (it.code == 429) throw WeatherFailure(WeatherIssue.RateLimited)
                        if (!it.isSuccessful) throw WeatherFailure(WeatherIssue.Service)
                        val source = it.body.source()
                        if (it.body.contentLength() > 65536 || source.request(65537)) throw WeatherFailure(WeatherIssue.InvalidData)
                        source.readUtf8()
                    }
                    if (cont.isActive) cont.resume(result)
                } catch (e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e as? WeatherFailure ?: WeatherFailure(WeatherIssue.Network))
                }
            }
        })
    }
}
