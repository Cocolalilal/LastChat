package com.ramagro.ai.data.remote

import com.ramagro.ai.data.local.WeatherCacheDao
import com.ramagro.ai.data.local.WeatherCacheEntity
import com.ramagro.ai.data.model.*
import com.ramagro.ai.FarmForecastCatalog
import com.ramagro.ai.util.GeoMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.UnknownHostException
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.min
import kotlin.math.roundToInt

/** Only immutable public catalogue indexes fit this approved weather endpoint. */
internal object FarmWeatherRequest {
    fun url(cityIndex: Int): String? {
        val city = FarmForecastCatalog.at(cityIndex) ?: return null
        return "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f".format(Locale.US, city.lat, city.lng) +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
            "&hourly=temperature_2m,relative_humidity_2m,precipitation_probability,precipitation,weather_code,cloud_cover,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,soil_moisture_0_to_1cm,soil_moisture_3_to_9cm,soil_temperature_0cm" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,et0_fao_evapotranspiration,wind_speed_10m_max,uv_index_max,sunrise,sunset" +
            "&timezone=Asia%2FKolkata&forecast_days=7"
    }
    fun cacheKey(cityIndex: Int, lang: String): String? = FarmForecastCatalog.at(cityIndex)?.let {
        "farm-om-public-v2-${it.publicId}-${if (lang == "en") "en" else "hi"}"
    }
}

class ZeroCostApiService(private val weatherCacheDao: WeatherCacheDao) {
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS).build()
    private val json = Json { ignoreUnknownKeys = true }
    @Volatile private var backoffUntil = 0L

    /** Read persisted forecast for the exact selected town without any network request or consent prompt. */
    internal suspend fun cachedCityForecast(cityIndex: Int, lang: String, now: Long = System.currentTimeMillis()): WeatherData? =
        withContext(Dispatchers.IO) {
            val language = if (lang == "en") "en" else "hi"
            val key = FarmWeatherRequest.cacheKey(cityIndex, language) ?: return@withContext null
            val cached = weatherCacheDao.getCache(key) ?: return@withContext null
            if (now - cached.updatedAt !in 0..(72 * 60 * 60 * 1000L)) return@withContext null
            val data = runCatching { json.decodeFromString<WeatherData>(cached.dataJson) }.getOrNull()
                ?.takeIf { it.status == WeatherLoadStatus.READY && it.temp != null } ?: return@withContext null
            val saved = data.copy(live = false, cacheExpiresAtMillis = cached.expiresAt)
            if (cached.expiresAt <= now) FarmWeatherResponseParser.stale(saved, language)
            else saved.copy(isStale = false)
        }

    internal suspend fun fetchCityForecast(cityIndex: Int, lang: String, forceRefresh: Boolean, networkValidated: Boolean = true): WeatherData =
        withContext(Dispatchers.IO) {
            val language = if (lang == "en") "en" else "hi"
            fun message(english: String, hindi: String) = if (language == "en") english else hindi
            val url = FarmWeatherRequest.url(cityIndex) ?: return@withContext WeatherData(status = WeatherLoadStatus.ERROR, errorMessage = message("Choose a listed public town.", "सूची से नगर चुनें।"))
            val cacheKey = FarmWeatherRequest.cacheKey(cityIndex, language)!!
            val now = System.currentTimeMillis()
            val cached = weatherCacheDao.getCache(cacheKey)
            val previous = cached?.let { runCatching { json.decodeFromString<WeatherData>(it.dataJson) }.getOrNull() }
                ?.takeIf { it.status == WeatherLoadStatus.READY && it.temp != null && now - (cached?.updatedAt ?: 0L) in 0..(72 * 60 * 60 * 1000L) }
            if (!forceRefresh && previous != null && (cached?.expiresAt ?: 0L) > now) {
                return@withContext previous.copy(live = false, isStale = false)
            }
            val failure = when {
                !networkValidated -> message("Internet not confirmed. Connect and retry.", "इंटरनेट कनेक्शन उपलब्ध नहीं। कनेक्ट करके दोबारा प्रयास करें।")
                now < backoffUntil -> message("Weather service rate limit. Retry later.", "मौसम सेवा की सीमा। कुछ समय बाद प्रयास करें।")
                else -> try {
                    val response = get(Request.Builder().url(url).header("User-Agent", "LastChat-FarmTools/1.4.14 (Open-Meteo non-commercial)").build())
                    if (response.code == 429) {
                        val wait = response.retryAfter?.toLongOrNull()?.coerceIn(60, 3600) ?: 600L
                        backoffUntil = System.currentTimeMillis() + wait * 1000L
                        message("Weather service rate limit (429). Retry later.", "मौसम सेवा की सीमा (429)। बाद में प्रयास करें।")
                    } else if (response.code !in 200..299) {
                        message("Open-Meteo HTTP ${response.code}. No API key is required for the free service.", "Open-Meteo HTTP ${response.code}। मुफ़्त सेवा के लिए API key नहीं चाहिए।")
                    } else {
                        val receivedAt = System.currentTimeMillis()
                        val result = FarmWeatherResponseParser.parse(response.body, language, receivedAt)
                        try { weatherCacheDao.putCache(WeatherCacheEntity(cacheKey, json.encodeToString(result), receivedAt, result.cacheExpiresAtMillis)) }
                        catch (e: CancellationException) { throw e }
                        catch (_: Exception) { /* Current valid response remains usable. */ }
                        return@withContext result
                    }
                } catch (e: CancellationException) { throw e }
                  catch (_: UnknownHostException) { message("Weather address could not be reached. Check internet or private DNS.", "मौसम सर्वर तक नहीं पहुँचा। इंटरनेट या निजी DNS जाँचें।") }
                  catch (_: SocketTimeoutException) { message("Weather request timed out. Retry.", "मौसम अनुरोध का समय समाप्त। पुनः प्रयास करें।") }
                  catch (_: IOException) { message("Weather service connection failed. Retry.", "मौसम सेवा कनेक्शन विफल। पुनः प्रयास करें।") }
                  catch (_: Exception) { message("Weather service returned incomplete or invalid data. Retry.", "मौसम सेवा से अधूरा या अमान्य डेटा आया। पुनः प्रयास करें।") }
            }
            previous?.let { if ((cached?.expiresAt ?: 0L) <= now) FarmWeatherResponseParser.stale(it, language).copy(errorMessage = failure) else it.copy(live = false, isStale = false, errorMessage = failure) }
                ?: WeatherData(status = WeatherLoadStatus.ERROR, errorMessage = failure)
        }

    private data class HttpResult(val code: Int, val body: String, val retryAfter: String?)
    /** Cancel the socket immediately on page/lifecycle cancellation; no hidden background fetch. */
    private suspend fun get(request: Request): HttpResult = suspendCancellableCoroutine { cont ->
        val call = httpClient.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { if (cont.isActive) cont.resumeWithException(e) }
            override fun onResponse(call: Call, response: Response) {
                try {
                    val result = response.use {
                        val bytes = if (it.isSuccessful) it.peekBody(1_000_001L).bytes() else ByteArray(0)
                        require(bytes.size <= 1_000_000) { "Weather response too large" }
                        HttpResult(it.code, bytes.toString(Charsets.UTF_8), it.header("Retry-After"))
                    }
                    if (cont.isActive) cont.resume(result)
                } catch (e: Exception) { if (cont.isActive) cont.resumeWithException(e) }
            }
        })
    }
}

internal object FarmWeatherResponseParser {
    private val json = Json { ignoreUnknownKeys = true }
    fun stale(data: WeatherData, lang: String): WeatherData = data.copy(
        live = false, isStale = true, sprayOk = null, warnings = emptyList(),
        hourly = data.hourly.map { it.copy(sprayStatus = "unknown", sprayReason = if (lang == "en") "Stale forecast" else "पुराना पूर्वानुमान") }
    )

    private val istZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val hiDays = listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
    private val enDays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    private fun mapWmoCode(code: Int?): Triple<String, String, String> = when (code) {
        0 -> Triple("साफ़ आसमान", "Clear Sky", "sun")
        1, 2 -> Triple("आंशिक बादल", "Partly Cloudy", "partly")
        3 -> Triple("घने बादल", "Overcast", "cloud")
        45, 48 -> Triple("कोहरा / धुंध", "Foggy", "fog")
        51, 53, 55, 56, 57 -> Triple("हल्की बूंदाबांदी", "Drizzle", "rain")
        61, 63, 65, 66, 67 -> Triple("बारिश", "Rain", "rain")
        71, 73, 75, 77, 85, 86 -> Triple("हिमपात", "Snow", "snow")
        80, 81, 82 -> Triple("बौछारें / तेज़ बारिश", "Rain Showers", "rain")
        95, 96, 99 -> Triple("आँधी-तूफ़ान", "Thunderstorm", "storm")
        else -> Triple("मौसम स्थिति उपलब्ध नहीं", "Condition unavailable", "unknown")
    }

    private fun dayLabelIst(isoDate: String, lang: String): String = runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = istZone }
        val d = sdf.parse(isoDate) ?: return ""
        val cal = Calendar.getInstance(istZone).apply { time = d }
        val idx = cal.get(Calendar.DAY_OF_WEEK) - 1
        if (lang == "en") enDays[idx] else hiDays[idx]
    }.getOrDefault("")

    private fun hourLabelIst(isoLocal: String): String = runCatching {
        // isoLocal format: "yyyy-MM-dd'T'HH:mm" in Asia/Kolkata
        val hh = isoLocal.substringAfter("T").take(2).toInt()
        val suffix = if (hh >= 12) "PM" else "AM"
        val h12 = when {
            hh == 0 -> 12
            hh > 12 -> hh - 12
            else -> hh
        }
        "$h12 $suffix"
    }.getOrDefault(isoLocal.substringAfter("T").take(5))

    private fun isoUtc(nowMs: Long): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(nowMs))

    private fun buildModelWarnings(
        today: WeatherDay?,
        temp: Int?,
        windGust: Int?,
        lang: String
    ): List<WeatherWarning> {
        val en = lang == "en"
        val list = mutableListOf<WeatherWarning>()
        val maxT = today?.max ?: temp
        val minT = today?.min ?: temp
        if (maxT != null && maxT >= 40) {
            list.add(
                WeatherWarning(
                    "heatwave", if (en) "Heatwave Risk (Model)" else "लू / अत्यधिक गर्मी जोखिम (मॉडल)",
                    if (en) "Forecast max ${maxT}°C. Avoid midday field work and check crop moisture."
                    else "अनुमानित अधिकतम तापमान ${maxT}°C। दोपहर में खेत कार्य टालें व नमी जाँचें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        if (minT != null && minT <= 3) {
            list.add(
                WeatherWarning(
                    "frost", if (en) "Frost / Cold Stress Risk (Model)" else "पाला / ठंड जोखिम (मॉडल)",
                    if (en) "Forecast min ${minT}°C. Protect tender crops and vegetables."
                    else "अनुमानित न्यूनतम तापमान ${minT}°C। संवेदनशील फ़सलों का पाले से बचाव करें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        if (windGust != null && windGust >= 35) {
            list.add(
                WeatherWarning(
                    "wind", if (en) "Strong Wind Gusts (Model)" else "तेज़ हवा के झोंके (मॉडल)",
                    if (en) "Gusts up to ${windGust} km/h. Avoid spraying and secure light structures."
                    else "झोंके ${windGust} km/h तक। छिड़काव न करें।",
                    "moderate", false, "Forecast Model"
                )
            )
        }
        if (today?.rainMm != null && today.rainMm >= 25.0) {
            list.add(
                WeatherWarning(
                    "rain", if (en) "Heavy Rain Risk (Model)" else "भारी बारिश जोखिम (मॉडल)",
                    if (en) "Estimated ${today.rainMm} mm rainfall today. Ensure field drainage."
                    else "आज अनुमानित ${today.rainMm} mm बारिश। खेत में जल निकासी रखें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        if (today?.icon == "storm") {
            list.add(
                WeatherWarning(
                    "storm", if (en) "Thunderstorm Risk (Model)" else "आँधी-तूफ़ान जोखिम (मॉडल)",
                    if (en) "Model signals thunderstorm activity. Verify official IMD alerts."
                    else "मॉडल में तूफ़ान संकेत। कृपया आधिकारिक IMD चेतावनी अवश्य जाँचें।",
                    "high", false, "Forecast Model"
                )
            )
        }
        return list
    }

    fun parse(body: String, lang: String, nowMs: Long): WeatherData {
        val root = json.parseToJsonElement(body).jsonObject
        val cur = root["current"]?.jsonObject ?: error("Missing current weather")
        val curTimeIso = cur["time"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val currentTime = java.time.LocalDateTime.parse(curTimeIso)
        val currentDate = currentTime.toLocalDate().toString()
        val wCode = cur["weather_code"]?.jsonPrimitive?.intOrNull
        val (condHi, condEn, _) = mapWmoCode(wCode)

        val hourlyObj = root["hourly"]?.jsonObject
        val hTimes = hourlyObj?.get("time")?.jsonArray.orEmpty().map { it.jsonPrimitive.contentOrNull.orEmpty() }
        val hTemp = hourlyObj?.get("temperature_2m")?.jsonArray.orEmpty()
        val hHum = hourlyObj?.get("relative_humidity_2m")?.jsonArray.orEmpty()
        val hProb = hourlyObj?.get("precipitation_probability")?.jsonArray.orEmpty()
        val hRain = hourlyObj?.get("precipitation")?.jsonArray.orEmpty()
        val hCode = hourlyObj?.get("weather_code")?.jsonArray.orEmpty()
        val hCloud = hourlyObj?.get("cloud_cover")?.jsonArray.orEmpty()
        val hVis = hourlyObj?.get("visibility")?.jsonArray.orEmpty()
        val hWind = hourlyObj?.get("wind_speed_10m")?.jsonArray.orEmpty()
        val hDir = hourlyObj?.get("wind_direction_10m")?.jsonArray.orEmpty()
        val hGust = hourlyObj?.get("wind_gusts_10m")?.jsonArray.orEmpty()
        val hUv = hourlyObj?.get("uv_index")?.jsonArray.orEmpty()
        val hSoil0 = hourlyObj?.get("soil_moisture_0_to_1cm")?.jsonArray.orEmpty()
        val hSoilDeep = hourlyObj?.get("soil_moisture_3_to_9cm")?.jsonArray.orEmpty()
        val hSoilTemp = hourlyObj?.get("soil_temperature_0cm")?.jsonArray.orEmpty()

        // Match the provider's current model timestamp rather than the phone clock or midnight.
        val hourPrefix = curTimeIso.take(13)
        val curHourIdx = hTimes.indexOfFirst { it.take(13) == hourPrefix && it.isNotBlank() }.takeIf { it >= 0 }
        val firstFutureHour = curHourIdx ?: hTimes.indexOfFirst { value ->
            runCatching { !java.time.LocalDateTime.parse(value).isBefore(currentTime) }.getOrDefault(false)
        }.takeIf { it >= 0 } ?: hTimes.size

        val hourlyList = mutableListOf<WeatherHour>()
        val endIdx = min(hTimes.size, firstFutureHour + 48)
        for (i in firstFutureHour until endIdx) {
            if (runCatching { java.time.LocalDateTime.parse(hTimes[i]) }.isFailure) continue
            val tC = (hTemp.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() && it in -100.0..70.0 } ?: continue).roundToInt()
            val hum = hHum.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
            val prob = hProb.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
            val rMm = hRain.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) }
            val wSp = hWind.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
            val wGs = hGust.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
            val wDr = hDir.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
            val cld = hCloud.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
            val uv = hUv.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) }
            val (_, _, hIcon) = mapWmoCode(hCode.getOrNull(i)?.jsonPrimitive?.intOrNull)
            val (spStatus, spReason) = GeoMath.evaluateSprayHour(tC, wSp, wGs, prob, rMm, lang)
            hourlyList.add(
                WeatherHour(
                    timeIso = hTimes[i],
                    hourLabel = hourLabelIst(hTimes[i]),
                    temp = tC,
                    humidity = hum,
                    windKmh = wSp,
                    windGustKmh = wGs,
                    windDirDeg = wDr,
                    rainMm = rMm,
                    rainProb = prob,
                    cloudCover = cld,
                    uvIndex = uv,
                    icon = hIcon,
                    sprayStatus = spStatus,
                    sprayReason = spReason
                )
            )
        }

        val curProb = curHourIdx?.let { hProb.getOrNull(it) }?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
        val curVisKm = curHourIdx?.let { hVis.getOrNull(it) }?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it / 100.0).roundToInt() / 10.0) }
        val curUv = curHourIdx?.let { hUv.getOrNull(it) }?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) }
        val curSoil0 = curHourIdx?.let { hSoil0.getOrNull(it) }?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { (it * 100).roundToInt().coerceIn(0, 100) }
        val curSoilDeep = curHourIdx?.let { hSoilDeep.getOrNull(it) }?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { (it * 100).roundToInt().coerceIn(0, 100) }
        val curSoilTemp = curHourIdx?.let { hSoilTemp.getOrNull(it) }?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) }

        val daily = root["daily"]?.jsonObject
        val dTimes = daily?.get("time")?.jsonArray.orEmpty()
        val dCodes = daily?.get("weather_code")?.jsonArray.orEmpty()
        val dMax = daily?.get("temperature_2m_max")?.jsonArray.orEmpty()
        val dMin = daily?.get("temperature_2m_min")?.jsonArray.orEmpty()
        val dProb = daily?.get("precipitation_probability_max")?.jsonArray.orEmpty()
        val dRain = daily?.get("precipitation_sum")?.jsonArray.orEmpty()
        val dEt0 = daily?.get("et0_fao_evapotranspiration")?.jsonArray.orEmpty()
        val dWindMax = daily?.get("wind_speed_10m_max")?.jsonArray.orEmpty()
        val dUvMax = daily?.get("uv_index_max")?.jsonArray.orEmpty()
        val sunriseRaw = daily?.get("sunrise")?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
        val sunsetRaw = daily?.get("sunset")?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()

        val forecast = dTimes.take(7).mapIndexedNotNull { i, el ->
            val iso = el.jsonPrimitive.contentOrNull.orEmpty()
            if (runCatching { java.time.LocalDate.parse(iso) }.isFailure) return@mapIndexedNotNull null
            val maximum = dMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() && it in -100.0..70.0 } ?: return@mapIndexedNotNull null
            val minimum = dMin.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() && it in -100.0..70.0 } ?: return@mapIndexedNotNull null
            if (minimum > maximum) return@mapIndexedNotNull null
            val (_, _, dIcon) = mapWmoCode(dCodes.getOrNull(i)?.jsonPrimitive?.intOrNull)
            WeatherDay(
                dateIso = iso,
                day = dayLabelIst(iso, lang),
                max = maximum.roundToInt(),
                min = minimum.roundToInt(),
                rainProb = dProb.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
                rainMm = dRain.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) },
                et0Mm = dEt0.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) },
                windMaxKmh = dWindMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
                uvMax = dUvMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) },
                icon = dIcon
            )
        }

        val curTemp = cur["temperature_2m"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() && it in -100.0..70.0 }?.roundToInt() ?: error("Missing current model temperature")
        val curWind = cur["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
        val curGust = cur["wind_gusts_10m"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt()
        val curRainMm = cur["precipitation"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.let { ((it * 10).roundToInt() / 10.0) }
        val sprayEval = GeoMath.evaluateSprayHour(curTemp, curWind, curGust, curProb, curRainMm, lang).first
        val today = forecast.firstOrNull { it.dateIso == currentDate }
        val expiresMs = nowMs + 30 * 60 * 1000L

        return WeatherData(
            status = WeatherLoadStatus.READY,
            temp = curTemp,
            feelsLike = cur["apparent_temperature"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
            humidity = cur["relative_humidity_2m"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
            wind = curWind,
            windGust = curGust,
            windDirDeg = cur["wind_direction_10m"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
            rainMm = curRainMm,
            rainProb = curProb,
            cloudCover = cur["cloud_cover"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
            visibilityKm = curVisKm,
            uvIndex = curUv,
            pressureHpa = cur["pressure_msl"]?.jsonPrimitive?.doubleOrNull?.takeIf { it.isFinite() }?.roundToInt(),
            et0Mm = today?.et0Mm,
            soilMoisture = curSoil0,
            soilMoistureDeep = curSoilDeep,
            soilTempC = curSoilTemp,
            condition = if (lang == "en") condEn else condHi,
            maxTemp = today?.max,
            minTemp = today?.min,
            sunrise = if ("T" in sunriseRaw) sunriseRaw.substringAfter("T").take(5) else "—",
            sunset = if ("T" in sunsetRaw) sunsetRaw.substringAfter("T").take(5) else "—",
            sprayOk = when (sprayEval) {
                "suitable" -> true
                "unknown" -> null
                else -> false
            },
            hourly = hourlyList,
            forecast = forecast,
            warnings = buildModelWarnings(today, curTemp, curGust, lang),
            source = "Open-Meteo",
            modelTimeIso = curTimeIso,
            attribution = "Weather data by Open-Meteo.com (CC BY 4.0; free hosted use subject to provider terms)",
            fallbackUsed = false,
            updatedAt = isoUtc(nowMs),
            updatedAtIst = GeoMath.formatIstTimestamp(nowMs),
            cacheExpiresAtMillis = expiresMs,
            validUntilIst = GeoMath.formatIstTimestamp(expiresMs),
            isStale = false,
            live = true
        )
    }
}
