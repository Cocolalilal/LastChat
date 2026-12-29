package com.ramagro.ai.data.remote

import com.ramagro.ai.data.local.WeatherCacheDao
import com.ramagro.ai.data.local.WeatherCacheEntity
import com.ramagro.ai.data.model.*
import com.ramagro.ai.FarmForecastCatalog
import com.ramagro.ai.util.GeoMath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ZeroCostApiService(private val weatherCacheDao: WeatherCacheDao) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val istZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val hiDays = listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
    private val enDays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    // Simple per-provider backoff timestamps (epoch ms)
    @Volatile private var openMeteoBackoffUntil: Long = 0L
    private fun mapWmoCode(code: Int): Triple<String, String, String> = when {
        code >= 95 -> Triple("आँधी-तूफ़ान", "Thunderstorm", "storm")
        code in 80..94 -> Triple("बौछारें / तेज़ बारिश", "Rain Showers", "rain")
        code in 61..79 -> Triple("बारिश", "Rain", "rain")
        code in 51..60 -> Triple("हल्की बूंदाबांदी", "Drizzle", "rain")
        code in 45..48 -> Triple("कोहरा / धुंध", "Foggy", "fog")
        code == 3 -> Triple("घने बादल", "Overcast", "cloud")
        code in 1..2 -> Triple("आंशिक बादल", "Partly Cloudy", "partly")
        else -> Triple("साफ़ आसमान", "Clear Sky", "sun")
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

    private fun parseHttpDateMillis(header: String?): Long {
        if (header.isNullOrBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
            fmt.parse(header)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun nowIsoUtc(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    private fun currentIstHourPrefix(): String = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US)
        .apply { timeZone = istZone }.format(Date())

    private fun buildModelWarnings(
        daily: List<WeatherDay>,
        temp: Int?,
        windGust: Int?,
        lang: String
    ): List<WeatherWarning> {
        val en = lang == "en"
        val list = mutableListOf<WeatherWarning>()
        val today = daily.firstOrNull()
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

    /**
     * Only a bundled city number enters the transport. No GPS/location object, user
     * name, field corners, addresses, photos, search strings or credentials fit this API.
     * Caller must first present the foreground, single-use forecast confirmation.
     */
    internal suspend fun fetchCityForecast(cityIndex: Int, lang: String, forceRefresh: Boolean): WeatherData =
        withContext(Dispatchers.IO) {
            val city = FarmForecastCatalog.at(cityIndex)
                ?: return@withContext WeatherData(status = WeatherLoadStatus.ERROR, errorMessage = "Choose a listed district.")
            val now = System.currentTimeMillis()
            val language = if (lang == "en") "en" else "hi"
            val cacheKey = "farm-om-city-${cityIndex}-$language"
            val cached = weatherCacheDao.getCache(cacheKey)
            val previous = cached?.let { runCatching { json.decodeFromString<WeatherData>(it.dataJson) }.getOrNull() }
            if (!forceRefresh && cached != null && previous != null && cached.expiresAt > now) {
                return@withContext previous.copy(isStale = false)
            }
            if (now >= openMeteoBackoffUntil) {
                try {
                    return@withContext fetchOpenMeteo(city, language, cacheKey)
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                  catch (_: Exception) { /* Try a local cache; never send to another service. */ }
            }
            previous?.copy(isStale = true, live = false, status = WeatherLoadStatus.READY)
                ?: WeatherData(status = WeatherLoadStatus.ERROR, errorMessage = if (language == "en")
                    "Open-Meteo is unavailable. No cached district forecast." else "Open-Meteo उपलब्ध नहीं है। ज़िले का सहेजा पूर्वानुमान नहीं है।")
        }

    private fun fetchOpenMeteo(city: RegionPreset, lang: String, cacheKey: String): WeatherData {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f".format(Locale.US, city.lat, city.lng) +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
            "&hourly=temperature_2m,relative_humidity_2m,precipitation_probability,precipitation,weather_code,cloud_cover,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,soil_moisture_0_to_1cm,soil_moisture_3_to_9cm,soil_temperature_0cm" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,et0_fao_evapotranspiration,wind_speed_10m_max,uv_index_max,sunrise,sunset" +
            "&timezone=Asia%2FKolkata&forecast_days=7"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "RamAgroAI/3.1 (Android; open-meteo non-commercial dev)")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.code == 429) {
                openMeteoBackoffUntil = System.currentTimeMillis() + 10 * 60 * 1000L
                error("Open-Meteo rate limited (429)")
            }
            if (!resp.isSuccessful) error("Open-Meteo HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val cur = root["current"]?.jsonObject ?: error("Missing current weather")
            val curTimeIso = cur["time"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val wCode = cur["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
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

            // Find index matching CURRENT Asia/Kolkata hour (never midnight index 0!)
            val prefix = currentIstHourPrefix()
            val curHourIdx = hTimes.indexOfFirst { it.startsWith(prefix) }
                .takeIf { it >= 0 }
                ?: hTimes.indexOfFirst { it.startsWith(curTimeIso.take(13)) }.takeIf { it >= 0 }
                ?: 0

            val hourlyList = mutableListOf<WeatherHour>()
            val endIdx = min(hTimes.size, curHourIdx + 48)
            for (i in curHourIdx until endIdx) {
                val tC = (hTemp.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: continue).roundToInt()
                val hum = hHum.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val prob = hProb.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val rMm = hRain.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
                val wSp = hWind.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val wGs = hGust.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val wDr = hDir.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val cld = hCloud.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
                val uv = hUv.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
                val (_, _, hIcon) = mapWmoCode(hCode.getOrNull(i)?.jsonPrimitive?.intOrNull ?: 0)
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

            val curProb = hProb.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curVisKm = hVis.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { ((it / 100.0).roundToInt() / 10.0) }
            val curUv = hUv.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
            val curSoil0 = hSoil0.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { (it * 100).roundToInt().coerceIn(0, 100) }
            val curSoilDeep = hSoilDeep.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { (it * 100).roundToInt().coerceIn(0, 100) }
            val curSoilTemp = hSoilTemp.getOrNull(curHourIdx)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }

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

            val forecast = dTimes.take(7).mapIndexed { i, el ->
                val iso = el.jsonPrimitive.contentOrNull.orEmpty()
                val (_, _, dIcon) = mapWmoCode(dCodes.getOrNull(i)?.jsonPrimitive?.intOrNull ?: 0)
                WeatherDay(
                    dateIso = iso,
                    day = dayLabelIst(iso, lang),
                    max = (dMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: 0.0).roundToInt(),
                    min = (dMin.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: 0.0).roundToInt(),
                    rainProb = dProb.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                    rainMm = dRain.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) },
                    et0Mm = dEt0.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) },
                    windMaxKmh = dWindMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                    uvMax = dUvMax.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) },
                    icon = dIcon
                )
            }

            val curTemp = cur["temperature_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curWind = cur["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curGust = cur["wind_gusts_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt()
            val curRainMm = cur["precipitation"]?.jsonPrimitive?.doubleOrNull?.let { ((it * 10).roundToInt() / 10.0) }
            val sprayEval = if (curTemp != null) {
                GeoMath.evaluateSprayHour(curTemp, curWind, curGust, curProb, curRainMm, lang).first
            } else "unknown"
            val nowMs = System.currentTimeMillis()
            val expiresMs = nowMs + 30 * 60 * 1000L

            val result = WeatherData(
                status = WeatherLoadStatus.READY,
                temp = curTemp,
                feelsLike = cur["apparent_temperature"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                humidity = cur["relative_humidity_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                wind = curWind,
                windGust = curGust,
                windDirDeg = cur["wind_direction_10m"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                rainMm = curRainMm,
                rainProb = curProb,
                cloudCover = cur["cloud_cover"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                visibilityKm = curVisKm,
                uvIndex = curUv,
                pressureHpa = cur["pressure_msl"]?.jsonPrimitive?.doubleOrNull?.roundToInt(),
                et0Mm = forecast.firstOrNull()?.et0Mm,
                soilMoisture = curSoil0,
                soilMoistureDeep = curSoilDeep,
                soilTempC = curSoilTemp,
                condition = if (lang == "en") condEn else condHi,
                maxTemp = forecast.firstOrNull()?.max,
                minTemp = forecast.firstOrNull()?.min,
                sunrise = if ("T" in sunriseRaw) sunriseRaw.substringAfter("T").take(5) else "—",
                sunset = if ("T" in sunsetRaw) sunsetRaw.substringAfter("T").take(5) else "—",
                sprayOk = when (sprayEval) {
                    "suitable" -> true
                    "unknown" -> null
                    else -> false
                },
                hourly = hourlyList,
                forecast = forecast,
                warnings = buildModelWarnings(forecast, curTemp, curGust, lang),
                source = "Open-Meteo",
                attribution = "Weather data by Open-Meteo.com (CC BY 4.0; free hosted use subject to provider terms)",
                fallbackUsed = false,
                updatedAt = nowIsoUtc(),
                updatedAtIst = GeoMath.formatIstTimestamp(nowMs),
                cacheExpiresAtMillis = expiresMs,
                validUntilIst = GeoMath.formatIstTimestamp(expiresMs),
                isStale = false,
                live = true
            )
            // Persist cache asynchronously on IO thread
            runCatching {
                kotlinx.coroutines.runBlocking {
                    weatherCacheDao.putCache(
                        WeatherCacheEntity(cacheKey, json.encodeToString(result), nowMs, expiresMs)
                    )
                }
            }
            return result
        }
    }

}
