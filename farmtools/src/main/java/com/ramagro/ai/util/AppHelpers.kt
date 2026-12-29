package com.ramagro.ai.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.seed.AgriData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

object GeoMath {
    private const val EARTH_RADIUS_M = 6378137.0

    fun isValidCoordinate(lat: Double, lng: Double): Boolean {
        return lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0
    }

    /** Haversine geodesic distance in meters. */
    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        if (!isValidCoordinate(a.lat, a.lng) || !isValidCoordinate(b.lat, b.lng)) return Double.NaN
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val sinDLat = sin(dLat / 2.0)
        val sinDLng = sin(dLng / 2.0)
        val h = sinDLat * sinDLat +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sinDLng * sinDLng
        val c = 2.0 * atan2(sqrt(h.coerceIn(0.0, 1.0)), sqrt((1.0 - h).coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_M * c
    }

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double? {
        val m = distanceMeters(GeoPoint(lat1, lng1), GeoPoint(lat2, lng2))
        if (!m.isFinite()) return null
        return (m / 100.0).roundToInt() / 10.0
    }

    /** Rounds coordinates to ~1.1 km grid (0.01 deg) for privacy on public radar maps. */
    fun fuzzCoordinateForPrivacy(lat: Double, lng: Double): Pair<Double, Double> {
        val fLat = (lat * 100.0).roundToInt() / 100.0
        val fLng = (lng * 100.0).roundToInt() / 100.0
        return fLat to fLng
    }

    fun computePerimeterMeters(points: List<GeoPoint>): Int {
        if (points.size < 2) return 0
        var total = 0.0
        for (i in 0 until points.size) {
            val next = if (i == points.lastIndex) {
                if (points.size >= 3) 0 else break
            } else i + 1
            val d = distanceMeters(points[i], points[next])
            if (d.isFinite()) total += d
        }
        return total.roundToInt()
    }

    private fun orientation(a: GeoPoint, b: GeoPoint, c: GeoPoint): Int {
        val v = (b.lat - a.lat) * (c.lng - b.lng) - (b.lng - a.lng) * (c.lat - b.lat)
        return when {
            abs(v) < 1e-12 -> 0
            v > 0 -> 1
            else -> 2
        }
    }

    private fun onSegment(a: GeoPoint, b: GeoPoint, c: GeoPoint): Boolean {
        return b.lng <= max(a.lng, c.lng) + 1e-12 && b.lng >= min(a.lng, c.lng) - 1e-12 &&
            b.lat <= max(a.lat, c.lat) + 1e-12 && b.lat >= min(a.lat, c.lat) - 1e-12
    }

    private fun segmentsIntersect(p1: GeoPoint, q1: GeoPoint, p2: GeoPoint, q2: GeoPoint): Boolean {
        val o1 = orientation(p1, q1, p2)
        val o2 = orientation(p1, q1, q2)
        val o3 = orientation(p2, q2, p1)
        val o4 = orientation(p2, q2, q1)
        if (o1 != o2 && o3 != o4) return true
        if (o1 == 0 && onSegment(p1, p2, q1)) return true
        if (o2 == 0 && onSegment(p1, q2, q1)) return true
        if (o3 == 0 && onSegment(p2, p1, q2)) return true
        if (o4 == 0 && onSegment(p2, q1, q2)) return true
        return false
    }

    fun validatePolygon(points: List<GeoPoint>, lang: String = "hi"): PolygonValidationResult {
        val en = lang == "en"
        val invalid = points.any { !isValidCoordinate(it.lat, it.lng) }
        if (invalid) {
            return PolygonValidationResult(
                isValid = false, hasDuplicates = false, isSelfIntersecting = false, hasInvalidCoords = true,
                message = if (en) "Invalid latitude/longitude detected." else "अमान्य अक्षांश/देशांतर निर्देशांक मिले।"
            )
        }
        var dup = false
        for (i in 0 until points.size - 1) {
            if (distanceMeters(points[i], points[i + 1]) < 0.8) {
                dup = true
                break
            }
        }
        var intersect = false
        val n = points.size
        if (n >= 4) {
            for (i in 0 until n) {
                val a1 = points[i]
                val a2 = points[(i + 1) % n]
                for (j in i + 1 until n) {
                    // skip same or adjacent edges
                    if (j == i || j == (i + 1) % n || (i == 0 && j == n - 1)) continue
                    val b1 = points[j]
                    val b2 = points[(j + 1) % n]
                    if (segmentsIntersect(a1, a2, b1, b2)) {
                        intersect = true
                        break
                    }
                }
                if (intersect) break
            }
        }
        val valid = points.size >= 3 && !invalid && !intersect
        val msg = when {
            intersect -> if (en) "Boundary edges cross each other — adjust corners." else "सीमा की रेखाएँ आपस में कट रही हैं — कोनों को सुधारें।"
            dup -> if (en) "Duplicate consecutive point detected (<1m apart)." else "दो बिंदु एक ही स्थान पर हैं (<1 मीटर दूरी)।"
            points.size < 3 -> if (en) "Add at least 3 corners to measure area." else "क्षेत्रफल मापने के लिए कम से कम 3 कोने चुनें।"
            else -> if (en) "Valid closed polygon." else "सीमा मान्य है।"
        }
        return PolygonValidationResult(valid, dup, intersect, false, msg)
    }

    /** A bigha is regional; metres are the canonical unit for saved measurements. */
    fun sqmPerBigha(type: String, custom: Double): Double =
        if (type == "custom") custom.takeIf { it.isFinite() }?.coerceIn(500.0, 10000.0) ?: 2529.285
        else AgriData.BIGHA_PRESETS.firstOrNull { it.id == type }?.sqm ?: 2529.285

    fun computeFieldArea(
        points: List<GeoPoint>,
        bighaType: String = "pucca",
        customBighaSqm: Double = 2529.285
    ): FieldAreaResult {
        if (points.size < 3) return FieldAreaResult(0, 0.0, 0.0, 0.0, computePerimeterMeters(points))
        // Spherical polygon area (same method as @turf/area)
        var areaRad = 0.0
        val n = points.size
        for (i in 0 until n) {
            val p1 = points[i]
            val p2 = points[(i + 1) % n]
            val p3 = points[(i + 2) % n]
            val lowerLng = Math.toRadians(p1.lng)
            val middleLat = Math.toRadians(p2.lat)
            val upperLng = Math.toRadians(p3.lng)
            areaRad += (upperLng - lowerLng) * sin(middleLat)
        }
        val sqm = abs(areaRad * EARTH_RADIUS_M * EARTH_RADIUS_M / 2.0)
        val preset = AgriData.BIGHA_PRESETS.firstOrNull { it.id == bighaType }
        val bighaSqm = sqmPerBigha(bighaType, customBighaSqm)
        return FieldAreaResult(
            sqm = sqm.roundToInt(),
            acre = round2(sqm / 4046.8564),
            hectare = round2(sqm / 10000.0),
            bigha = round2(sqm / bighaSqm),
            perimeterM = computePerimeterMeters(points),
            bighaLabel = preset?.label ?: "पक्का बीघा"
        )
    }

    fun exportGeoJson(name: String, crop: String, points: List<GeoPoint>): String {
        val ring = buildJsonArray {
            points.forEach { pt ->
                add(buildJsonArray { add(pt.lng); add(pt.lat) })
            }
            if (points.size >= 3 && points.first() != points.last()) {
                add(buildJsonArray { add(points.first().lng); add(points.first().lat) })
            }
        }
        val obj = buildJsonObject {
            put("type", "FeatureCollection")
            put("features", buildJsonArray {
                add(buildJsonObject {
                    put("type", "Feature")
                    put("properties", buildJsonObject {
                        put("name", name)
                        put("crop", crop)
                        put("source", "RamAgroAI")
                    })
                    put("geometry", buildJsonObject {
                        put("type", "Polygon")
                        put("coordinates", buildJsonArray { add(ring) })
                    })
                })
            })
        }
        return Json { prettyPrint = true }.encodeToString(obj)
    }

    /** Parses & validates GeoJSON Polygon / Feature / FeatureCollection. Returns null if malformed. */
    fun importGeoJsonPolygon(raw: String): Triple<String, String, List<GeoPoint>>? {
        if (raw.isBlank() || raw.length > 200_000) return null
        return runCatching {
            val root = Json.parseToJsonElement(raw).jsonObject
            val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
            val featureObj = when (type) {
                "FeatureCollection" -> root["features"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@runCatching null
                "Feature" -> root
                "Polygon" -> buildJsonObject { put("geometry", root) }
                else -> return@runCatching null
            }
            val props = featureObj["properties"]?.jsonObject
            val name = props?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty().take(80)
            val crop = props?.get("crop")?.jsonPrimitive?.contentOrNull.orEmpty().take(40)
            val geom = featureObj["geometry"]?.jsonObject ?: return@runCatching null
            if (geom["type"]?.jsonPrimitive?.contentOrNull != "Polygon") return@runCatching null
            val outerRing = geom["coordinates"]?.jsonArray?.firstOrNull()?.jsonArray ?: return@runCatching null
            if (outerRing.size < 3 || outerRing.size > 500) return@runCatching null
            val pts = mutableListOf<GeoPoint>()
            for (coordEl in outerRing) {
                val arr = coordEl.jsonArray
                if (arr.size < 2) return@runCatching null
                val lng = arr[0].jsonPrimitive.doubleOrNull ?: return@runCatching null
                val lat = arr[1].jsonPrimitive.doubleOrNull ?: return@runCatching null
                if (!isValidCoordinate(lat, lng)) return@runCatching null
                pts.add(GeoPoint(lat, lng))
            }
            if (pts.size >= 4 && pts.first() == pts.last()) pts.removeAt(pts.lastIndex)
            if (pts.size < 3) return@runCatching null
            Triple(name, crop, pts)
        }.getOrNull()
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    /** Evidence-based hourly spray suitability (never promises spraying is safe solely from weather). */
    fun evaluateSprayHour(
        tempC: Int,
        windKmh: Int?,
        gustKmh: Int?,
        rainProb: Int?,
        rainMm: Double?,
        lang: String
    ): Pair<String, String> {
        val en = lang == "en"
        if (windKmh == null && rainProb == null && rainMm == null) {
            return "unknown" to (if (en) "Insufficient data" else "डेटा अपूर्ण")
        }
        val rainNow = (rainMm ?: 0.0) >= 0.3 || (rainProb ?: 0) >= 50
        val highWind = (windKmh ?: 0) >= 15 || (gustKmh ?: 0) >= 24
        val heatRisk = tempC >= 35
        return when {
            rainNow -> "avoid" to (if (en) "Rain risk" else "बारिश जोखिम")
            highWind -> "avoid" to (if (en) "Strong wind/drift" else "तेज़ हवा / बहाव")
            heatRisk -> "caution" to (if (en) "High heat (${tempC}°C)" else "तेज़ गर्मी (${tempC}°C)")
            (windKmh ?: 0) in 11..14 || (rainProb ?: 0) in 30..49 ->
                "caution" to (if (en) "Moderate wind/rain" else "मध्यम हवा/बारिश")
            windKmh == null || gustKmh == null || rainProb == null || rainMm == null ->
                "unknown" to (if (en) "Insufficient wind or rain data" else "हवा या बारिश का डेटा अपूर्ण")
            else -> "suitable" to (if (en) "Weather favourable*" else "मौसम अनुकूल*")
        }
    }

    fun windDirLabel(deg: Int?): String {
        if (deg == null) return "—"
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg % 360) + 360) % 360 / 45.0).roundToInt() % 8
        return "${dirs[idx]} ($deg°)"
    }

    fun estimateWaterBudget(
        crop: String,
        areaBigha: Double,
        temp: Int,
        rainMm: Double,
        soilMoisture: Int?,
        et0Override: Double? = null,
        bighaSqm: Double = 2529.285
    ): WaterBudgetResult {
        val kcMap = mapOf(
            "गेहूँ" to 0.95, "सरसों" to 0.8, "धान" to 1.15, "टमाटर" to 1.0,
            "प्याज़" to 0.85, "बाजरा" to 0.7, "चना" to 0.75, "कपास" to 1.05
        )
        val kc = kcMap[crop] ?: 0.9
        val et0 = (et0Override ?: (0.17 * temp + 0.5)).coerceIn(1.5, 10.0)
        val needMm = max(0.0, et0 * kc - rainMm * 0.8)
        val litersPerDay = (needMm * bighaSqm * areaBigha.coerceAtLeast(0.0)).roundToInt()
        val irrigateNow = if (soilMoisture != null) soilMoisture < 20 else needMm > 3.0
        val srcTag = if (et0Override != null) "मॉडल ET0" else "तापमान-आधारित अनुमान"
        val note = if (irrigateNow) {
            "अनुमानित दैनिक आवश्यकता ~${"%.1f".format(Locale.US, needMm)} mm (${formatInr(litersPerDay)} L/$areaBigha बीघा, $srcTag) — वास्तविक मिट्टी नमी देखकर सिंचाई करें।"
        } else {
            "मॉडल अनुसार नमी संतुलित प्रतीत होती है (~${"%.1f".format(Locale.US, needMm)} mm/दिन, $srcTag) — खेत में हाथ से जाँचें।"
        }
        return WaterBudgetResult(
            kc = kc,
            et0 = (et0 * 10).roundToInt() / 10.0,
            needMm = (needMm * 10).roundToInt() / 10.0,
            litersPerDay = litersPerDay,
            irrigateNow = irrigateNow,
            note = note
        )
    }

    /** Deterministic plain-language agricultural summary built strictly from actual WeatherData fields. */
    fun buildHonestWeatherSummary(
        location: String,
        weather: WeatherData,
        lang: String
    ): String {
        val en = lang == "en"
        if (weather.status != WeatherLoadStatus.READY || weather.temp == null) {
            return if (en) "Live weather data is not available yet for $location."
            else "$location के लिए अभी ताज़ा मौसम डेटा उपलब्ध नहीं है।"
        }
        val tempStr = "${weather.temp}°C"
        val windStr = weather.wind?.let { "$it km/h" } ?: (if (en) "unknown" else "अज्ञात")
        val rainStr = weather.rainProb?.let { "$it%" } ?: (if (en) "unknown" else "अज्ञात")
        val rainMmStr = weather.rainMm?.let { "$it mm" } ?: "—"
        val humStr = weather.humidity?.let { "$it%" } ?: (if (en) "unknown" else "अज्ञात")
        val soilStr = weather.soilMoisture?.let { "$it%" }
        val sprayText = when (weather.sprayOk) {
            true -> if (en) "Current forecast conditions appear suitable for spraying — always follow product label instructions."
                    else "वर्तमान पूर्वानुमान छिड़काव के अनुकूल है — हमेशा दवा लेबल व सुरक्षा निर्देश मानें।"
            false -> if (en) "Postpone spraying due to wind, rain, or heat risk in forecast."
                     else "हवा, बारिश या गर्मी जोखिम के कारण अभी छिड़काव टालने पर विचार करें।"
            null -> if (en) "Insufficient wind/rain probability data to assess spray suitability."
                    else "पर्याप्त हवा/बारिश संभावना डेटा न होने से स्प्रे अनुकूलता निश्चित नहीं की जा सकी।"
        }
        return if (en) {
            "$location (${weather.source}): $tempStr, humidity $humStr, wind $windStr, rain chance $rainStr ($rainMmStr). " +
                sprayText +
                (if (soilStr != null) " Model soil moisture estimate (0–1 cm): $soilStr (verify in field)." else "")
        } else {
            "$location (${weather.source}): तापमान $tempStr, नमी $humStr, हवा $windStr, बारिश संभावना $rainStr ($rainMmStr)। " +
                sprayText +
                (if (soilStr != null) " मॉडल मिट्टी नमी अनुमान (0–1 cm): $soilStr (खेत में पुष्टि करें)।" else " मिट्टी नमी डेटा अनुपलब्ध है — खेत में हाथ से जाँचें।")
        }
    }

    /** Category C: Weather-based estimated pest/disease risk (strictly NOT a confirmed outbreak report!). */
    fun computeWeatherPestRisks(weather: WeatherData, locationLabel: String, todayIst: String): List<PestRadarReport> {
        if (weather.status != WeatherLoadStatus.READY || weather.isStale || weather.temp == null || weather.humidity == null) return emptyList()
        val temp = weather.temp
        val hum = weather.humidity
        val list = mutableListOf<PestRadarReport>()
        if (temp in 10..20 && hum >= 65) {
            list.add(
                PestRadarReport(
                    id = "wx_risk_rust_$todayIst",
                    category = PestReportCategory.WEATHER_RISK,
                    crop = "गेहूँ",
                    pestOrDisease = "पीला रतुआ — मौसम आधारित जोखिम",
                    symptoms = "यह केवल मौसम अनुमान है (पुष्ट रिपोर्ट नहीं): तापमान ${temp}°C व नमी ${hum}% फफूँद के अनुकूल है।",
                    cropStage = "वानस्पतिक / बाली अवस्था",
                    severity = if (hum >= 80) "high" else "moderate",
                    observationDate = todayIst,
                    lastUpdatedDate = weather.updatedAtIst.ifBlank { todayIst },
                    locationLabel = locationLabel,
                    isDistrictLevelOnly = true,
                    source = "मौसम जोखिम मॉडल (${weather.source})",
                    verificationNote = "अनुमानित जोखिम — कोई पुष्ट प्रकोप रिपोर्ट नहीं",
                    guidance = "खेत में पत्तियों पर पीले पाउडर/धारियों की नियमित जाँच करें। पुष्टि हेतु KVK या ICAR NPSS से संपर्क करें।",
                    naturalAlternative = "निगरानी बढ़ाएँ; आवश्यकतानुसार संतुलित खाद व खेत में हवा का आवागमन बनाए रखें।"
                )
            )
        }
        if (temp in 16..28 && hum >= 75) {
            list.add(
                PestRadarReport(
                    id = "wx_risk_blight_$todayIst",
                    category = PestReportCategory.WEATHER_RISK,
                    crop = "टमाटर / आलू",
                    pestOrDisease = "झुलसा (Blight) — मौसम आधारित जोखिम",
                    symptoms = "यह केवल मौसम अनुमान है: नमी ${hum}% और तापमान ${temp}°C पर पत्तियों की फफूँद सक्रिय हो सकती है।",
                    cropStage = "सभी अवस्थाएँ",
                    severity = if (hum >= 85) "high" else "moderate",
                    observationDate = todayIst,
                    lastUpdatedDate = weather.updatedAtIst.ifBlank { todayIst },
                    locationLabel = locationLabel,
                    isDistrictLevelOnly = true,
                    source = "मौसम जोखिम मॉडल (${weather.source})",
                    verificationNote = "अनुमानित जोखिम — कोई पुष्ट प्रकोप रिपोर्ट नहीं",
                    guidance = "निचली पत्तियों पर भूरे धब्बे देखें और शाम को ऊपर से सिंचाई से बचें।",
                    naturalAlternative = "जल निकासी सही रखें व नीम अर्क / ट्राइकोडर्मा निवारक रूप में KVK सलाह से उपयोग करें।"
                )
            )
        }
        if (temp in 15..27 && hum in 55..80 && (weather.rainMm ?: 0.0) < 1.0) {
            list.add(
                PestRadarReport(
                    id = "wx_risk_aphid_$todayIst",
                    category = PestReportCategory.WEATHER_RISK,
                    crop = "सरसों",
                    pestOrDisease = "माहू (Aphids) — मौसम आधारित जोखिम",
                    symptoms = "हल्की ठंड व नमी (${temp}°C, ${hum}%) में रस चूसक कीट बढ़ने की संभावना रहती है।",
                    cropStage = "फूल / फली अवस्था",
                    severity = "low",
                    observationDate = todayIst,
                    lastUpdatedDate = weather.updatedAtIst.ifBlank { todayIst },
                    locationLabel = locationLabel,
                    isDistrictLevelOnly = true,
                    source = "मौसम जोखिम मॉडल (${weather.source})",
                    verificationNote = "अनुमानित जोखिम — कोई पुष्ट प्रकोप रिपोर्ट नहीं",
                    guidance = "पीले चिपचिपे ट्रैप लगाकर कीट संख्या देखें। मधुमक्खी सुरक्षा हेतु दोपहर में स्प्रे न करें।",
                    naturalAlternative = "शाम को नीम तेल/नीमास्त्र जैसे जैविक विकल्प अपनाएँ।"
                )
            )
        }
        return list
    }

    fun formatIstTimestamp(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("dd MMM, hh:mm a 'IST'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return sdf.format(Date(millis))
    }

    fun todayIstDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return sdf.format(Date())
    }

    fun formatInr(amount: Int): String {
        val s = abs(amount).toString()
        val formatted = if (s.length <= 3) s else {
            val last3 = s.takeLast(3)
            val rest = s.dropLast(3)
            val sb = StringBuilder()
            var count = 0
            for (i in rest.length - 1 downTo 0) {
                sb.append(rest[i])
                count++
                if (count == 2 && i != 0) {
                    sb.append(',')
                    count = 0
                }
            }
            sb.reverse().toString() + "," + last3
        }
        return if (amount < 0) "-$formatted" else formatted
    }
}

object AlertNotifier {
    private const val CHANNEL_ID = "ram_agro_alerts"

    fun showLocalAlert(context: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Ram Agro Alerts", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(id, notif) }
    }
}

object QrCodeUtil {
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }
}

/** Never selects an online or missing voice; engine is created only after a user taps Speak. */
class TtsHelper(context: Context) : TextToSpeech.OnInitListener {
    private val app = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null
    private var finished: (() -> Unit)? = null
    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { finished?.invoke() }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { finished?.invoke() }
        })
        val task = pending; pending = null; task?.invoke()
    }
    fun speak(text: String, lang: String, unavailable: () -> Unit, onDone: () -> Unit) {
        finished = onDone
        val play = {
            val engine = tts
            val language = if (lang == "en") "en" else "hi"
            val localVoice = if (ready) runCatching { engine?.voices?.filter {
                !it.isNetworkConnectionRequired && it.locale.language == language &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
            }?.sortedByDescending { it.locale.country == "IN" }?.firstOrNull() }.getOrNull() else null
            if (engine == null || localVoice == null || engine.setVoice(localVoice) != TextToSpeech.SUCCESS ||
                engine.voice?.isNetworkConnectionRequired != false) { unavailable(); onDone() }
            else {
                engine.setSpeechRate(0.95f)
                if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "farm-local-read") == TextToSpeech.ERROR) {
                    unavailable(); onDone()
                }
            }
        }
        if (tts == null) { pending = play; tts = TextToSpeech(app, this) }
        else if (ready) play() else { unavailable(); onDone() }
    }
    fun stop() { pending = null; finished = null; runCatching { tts?.stop() } }
    fun shutdown() { stop(); runCatching { tts?.shutdown() }; tts = null; ready = false }
}

object IntentHelper {
    fun shareWhatsApp(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
    }

    // Fixed public pages only, opened by the user's browser tap. Do not append record data or query text.
    private val referenceUrls = setOf(
        "https://bhunaksha.rajasthan.gov.in",
        "https://bhuvan-app1.nrsc.gov.in/bhuvan2d/bhuvan/bhuvan2d.php",
        "https://bhuvan-app1.nrsc.gov.in/pest/pest.php",
        "https://bhuvanpanchayat.nrsc.gov.in",
        "https://dataspace.copernicus.eu",
        "https://enam.gov.in",
        "https://enam.gov.in/dashboard/agmarknet",
        "https://icar.gov.in",
        "https://icar.gov.in/en/icar-kvk-ccari-organises-two-day-natural-farming-training-cum-demonstration",
        "https://www.icar.gov.in/en/skill-development-programme-natural-farming-kvk-crida-farm",
        "https://icar.gov.in/en/icar-dfr-organizes-khet-bachao-abhiyan-nimdari-village-pune",
        "https://www.geonames.org/export",
        "https://creativecommons.org/licenses/by/4.0",
        "https://maps.isric.org/soilgrids.html",
        "https://mausam.imd.gov.in/responsive/agromet_adv_ser_block_current_en.php",
        "https://mausamgram.imd.gov.in",
        "https://myscheme.gov.in",
        "https://naturalfarming.dac.gov.in",
        "https://npss.dac.gov.in",
        "https://pmfby.gov.in",
        "https://pmkisan.gov.in",
        "https://rajkisan.rajasthan.gov.in",
        "https://soilhealth.dac.gov.in",
        "https://webgis.imd.gov.in/agro"
    )
    fun openUrl(context: Context, url: String) {
        val fixed = url.trimEnd('/')
        if (fixed !in referenceUrls) return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fixed))) }
    }
}
