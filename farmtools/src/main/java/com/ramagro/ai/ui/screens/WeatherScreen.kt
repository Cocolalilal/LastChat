package com.ramagro.ai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.FarmForecastCatalog
import com.ramagro.ai.FarmLocationPolicy
import com.ramagro.ai.R
import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeatherScreen(
    vm: MainViewModel,
    lang: String,
    locationName: String,
    weather: WeatherData,
    dailyAlert: Boolean,
    speakingId: String?,
    onBack: () -> Unit,
    onSearchLocation: (String) -> Boolean,
    onRequestGps: () -> Unit,
    gpsBusy: Boolean = false,
    gpsFailure: FarmLocationPolicy.Failure? = null,
    onCancelGps: () -> Unit = {},
    onReuseHomeArea: (() -> Unit)? = null,
    onToggleAlert: () -> Unit,
    onToggleSpeak: (String, String) -> Unit
) {
    val c = AgroTheme.colors
    val ctx = LocalContext.current
    fun t(hi: String, en: String) = if (lang == "en") en else hi

    val savedLocations by vm.savedLocations.collectAsState()
    val selectedTown by vm.selectedTownIndex.collectAsState()
    val internet by vm.isOnline.collectAsState()

    var placeQuery by remember { mutableStateOf("") }
    var showRegionSheet by remember { mutableStateOf(false) }
    var showAttribution by remember { mutableStateOf(false) }
    var sheetQuery by remember { mutableStateOf("") }
    val townResults = remember(sheetQuery) { if (sheetQuery.trim().length >= 2) FarmForecastCatalog.matches(sheetQuery, 80)
        else FarmForecastCatalog.places.sortedByDescending { it.population }.take(80) }
    var hourlyRangeIdx by remember { mutableIntStateOf(0) } // 0 = 24h, 1 = 48h

    val summary = remember(locationName, weather, lang) {
        GeoMath.buildHonestWeatherSummary(locationName, weather, lang)
    }
    val hourlySlice = if (hourlyRangeIdx == 0) weather.hourly.take(24) else weather.hourly.take(48)

    Column(Modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            AppHeader(
                title = t("कृषि मौसम विवरण", "Agricultural Weather"),
                onBack = onBack,
                right = {
                    IconButton(onClick = { vm.saveCurrentLocationAsFavorite() }) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save location", tint = c.primary)
                    }
                    IconButton(onClick = { vm.refreshWeather(showFeedback = true, force = true) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = c.primary)
                    }
                }
            )
        }

    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().background(c.bg).testTag("weather_page_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            RaCard {
                Text(t("मौसम और निजता", "Forecast & privacy"), fontWeight = FontWeight.Bold, color = c.text)
                Text(t("GPS से अनुमानित नगर फ़ोन पर चुनें या सूची में खोजें। आपकी अनुमति के बाद केवल सार्वजनिक नगर का मौसम Open-Meteo से लिया जाता है। निजी खेत या स्थान नहीं भेजे जाते।", "Use approximate GPS locally or choose a public town. Only after approval does Open-Meteo receive that town centre. Your exact location, field boundaries and records stay on this phone."), fontSize = 12.sp, color = c.text2)
                Spacer(Modifier.height(8.dp))
                StatusBadge(if (internet) t("इंटरनेट उपलब्ध", "Internet connected") else t("इंटरनेट की पुष्टि नहीं", "Internet not confirmed"), if (internet) BadgeTone.SUCCESS else BadgeTone.WARNING)
                Text(t("मुफ़्त निजी उपयोग · API key नहीं · Open-Meteo मॉडल", "Keyless personal-use API · Open-Meteo model data"), fontSize = 11.sp, color = c.textMuted)
                TextButton(onClick = { showAttribution = true }) { Text(t("डेटा स्रोत व लाइसेंस", "Data sources & license") + " · GeoNames CC BY 4.0", fontSize = 11.sp) }
                Spacer(Modifier.height(8.dp))
                PrimaryButton(text = if (gpsBusy) t("स्थान खोज रहे हैं…", "Finding nearby town…") else t("मेरा अनुमानित GPS स्थान", "Use my approximate GPS"),
                    icon = Icons.Default.MyLocation, enabled = !gpsBusy, onClick = onRequestGps, modifier = Modifier.testTag("weather_use_gps"))
                if (gpsBusy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    TextButton(onClick = onCancelGps) { Text(t("रद्द करें", "Cancel location search")) }
                }
                gpsFailure?.let { issue ->
                    Text(when (issue) {
                        FarmLocationPolicy.Failure.PERMISSION -> t("लोकेशन अनुमति नहीं मिली।", "Approximate location permission denied.")
                        FarmLocationPolicy.Failure.DISABLED -> t("Android लोकेशन बंद है।", "Android location is off.")
                        FarmLocationPolicy.Failure.NO_PROVIDER, FarmLocationPolicy.Failure.NO_FIX ->
                            t("स्थान नहीं मिला। लोकेशन सटीकता जाँचें या नगर चुनें।", "No recent location fix. Check Android location accuracy or choose a town.")
                    }, color = c.text2, fontSize = 12.sp)
                    TextButton(onClick = {
                        val intent = if (issue == FarmLocationPolicy.Failure.PERMISSION)
                            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.fromParts("package", ctx.packageName, null))
                        else android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        runCatching { ctx.startActivity(intent) }
                    }) { Text(t("लोकेशन सेटिंग", "Open location settings")) }
                }
                if (onReuseHomeArea != null) {
                    OutlinedButton(onClick = onReuseHomeArea, enabled = !gpsBusy, modifier = Modifier.fillMaxWidth()) {
                        Text(t("होम का सहेजा मौसम क्षेत्र इस्तेमाल करें", "Use saved Home weather area"))
                    }
                    Text(t("दोबारा GPS नहीं लिया जाएगा। केवल पास का सार्वजनिक नगर चुना जाएगा; पूर्वानुमान भेजने से पहले अलग अनुमति।",
                        "No new GPS fix. Only a nearby public town is selected; forecast still requires your approval."),
                        color = c.textMuted, fontSize = 11.sp)
                }

            }
        }

        // Local town selection and saved towns
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SearchBar(
                        value = placeQuery,
                        onValueChange = { placeQuery = it },
                        placeholder = t("ऑफ़लाइन नगर खोजें...", "Search offline towns..."),
                        onSubmit = { if (placeQuery.isNotBlank()) {
                            if (onSearchLocation(placeQuery)) vm.refreshWeather(true, false)
                            else { sheetQuery = placeQuery; showRegionSheet = true }
                        } },
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { sheetQuery = placeQuery; showRegionSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        color = c.greenTint,
                        modifier = Modifier.height(48.dp).testTag("weather_region_picker")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.LocationCity, contentDescription = "Select District", tint = c.primary)
                        }
                    }
                }
                if (savedLocations.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(savedLocations, key = { it.id }) { loc ->
                            FilterChipPill(
                                text = loc.name.substringBefore(","),
                                selected = loc.name.equals(locationName, true),
                                icon = Icons.Default.Star,
                                onClick = { vm.selectSavedLocation(loc) }
                            )
                        }
                    }
                }
            }
        }

        // Honest Loading / Error / Ready states
        when (weather.status) {
            WeatherLoadStatus.LOADING -> item {
                RaCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = c.primary, modifier = Modifier.size(30.dp))
                        Text(t("ताज़ा मौसम पूर्वानुमान लोड हो रहा है…", "Fetching live forecast…"), color = c.text2, fontSize = 13.5.sp)
                    }
                }
            }
            WeatherLoadStatus.ERROR, WeatherLoadStatus.EMPTY -> item {
                val needsDistrict = selectedTown == null
                EmptyState(
                    title = if (weather.status == WeatherLoadStatus.EMPTY) t("नगर का मौसम देखें", "Get town forecast") else t("मौसम डेटा उपलब्ध नहीं है", "Weather unavailable"),
                    desc = if (needsDistrict) t("सूची से ज़िला चुनें। पूर्वानुमान के लिए अलग अनुमति होगी।",
                        "Choose an offline district, then approve an optional forecast.") else weather.errorMessage.ifBlank {
                        t("चुने हुए नगर के ताज़ा पूर्वानुमान के लिए अनुमति दें।", "Approve the optional forecast for the selected town.")
                    },
                    icon = Icons.Default.CloudOff,
                    actionLabel = if (needsDistrict) t("नगर चुनें", "Choose town") else if (weather.status == WeatherLoadStatus.EMPTY) t("पूर्वानुमान लें", "Get forecast") else t("पुनः प्रयास करें", "Retry"),
                    onAction = { if (needsDistrict) showRegionSheet = true else vm.refreshWeather(showFeedback = true, force = true) }
                )
            }
            WeatherLoadStatus.READY -> {
                // Hero Weather Card
                item {
                    RaCard(containerColor = c.wxClearBg, cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = c.primary, modifier = Modifier.size(15.dp))
                                    Text(locationName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(weather.temp?.let { "$it°C" } ?: "—", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = c.text)
                                Text(
                                    "${weather.condition.ifBlank { "—" }} · ${weather.feelsLike?.let { t("महसूस $it°C", "Feels $it°C") } ?: t("महसूस: अनुपलब्ध", "Feels: N/A")}",
                                    fontSize = 13.sp, color = c.text2
                                )
                                if (weather.updatedAtIst.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "${t("अपडेट", "Updated")}: ${weather.updatedAtIst}",
                                        fontSize = 11.sp, color = c.textMuted
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                WeatherGlyph(weather.condition, size = 48.dp)
                                StatusBadge(
                                    when {
                                        weather.isStale -> t("पुराना कैश (Stale)", "Stale cache")
                                        !weather.live -> t("सहेजा पूर्वानुमान", "Cached forecast")
                                        else -> t("ताज़ा मॉडल", "Updated model")
                                    },
                                    when {
                                        weather.isStale || !weather.live -> BadgeTone.WARNING
                                        else -> BadgeTone.SUCCESS
                                    }
                                )
                            }
                        }
                        if (weather.modelTimeIso.isNotBlank()) Text(t("मॉडल समय", "Model time") + ": " + weather.modelTimeIso.replace('T', ' '), fontSize = 11.sp, color = c.textMuted)
                        if (weather.errorMessage.isNotBlank()) Text(weather.errorMessage, fontSize = 11.sp, color = c.warning)
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WxCell(t("नमी", "Humidity"), weather.humidity?.let { "$it%" } ?: "—")
                            WxCell(t("हवा", "Wind"), weather.wind?.let { "$it km/h" } ?: "—")
                            WxCell(t("झोंके", "Gusts"), weather.windGust?.let { "$it km/h" } ?: "—")
                            WxCell(t("बारिश संभ.", "Rain %"), weather.rainProb?.let { "$it%" } ?: t("अज्ञात", "Unknown"))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WxCell(t("वर्षा (mm)", "Rain mm"), weather.rainMm?.let { "$it mm" } ?: "—")
                            WxCell(t("दिशा", "Dir"), GeoMath.windDirLabel(weather.windDirDeg))
                            WxCell(t("बादल", "Cloud"), weather.cloudCover?.let { "$it%" } ?: "—")
                            WxCell("UV", weather.uvIndex?.toString() ?: "—")
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = c.border)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t("सूर्योदय", "Sunrise")}: ${weather.sunrise}", fontSize = 11.5.sp, color = c.text2)
                            Text("${t("दबाव", "Press.")}: ${weather.pressureHpa?.let { "$it hPa" } ?: "—"}", fontSize = 11.5.sp, color = c.text2)
                            Text("${t("सूर्यास्त", "Sunset")}: ${weather.sunset}", fontSize = 11.5.sp, color = c.text2)
                        }
                    }
                }

                // Model Warnings vs Official IMD Warnings
                if (weather.warnings.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(t("मॉडल-आधारित मौसम जोखिम", "Model-Based Weather Risks"))
                            weather.warnings.forEach { w ->
                                RaCard(
                                    containerColor = if (w.severity == "high") c.errorBg else c.warningBg,
                                    borderColor = (if (w.severity == "high") c.error else c.warning).copy(alpha = 0.25f)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = if (w.severity == "high") c.error else c.warning)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(w.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.text)
                                            Text(w.detail, fontSize = 12.sp, color = c.text2)
                                            Spacer(Modifier.height(3.dp))
                                            StatusBadge(t("अनुमानित (आधिकारिक IMD अलर्ट नहीं)", "Model estimate (NOT official IMD alert)"), BadgeTone.WARNING)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Deterministic Hindi/English Summary + Audio
                item {
                    RaCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(t("खेती मौसम सारांश (डेटा आधारित)", "Plain-Language Summary"), style = MaterialTheme.typography.titleMedium, color = c.text)
                            AudioControls(
                                speaking = speakingId == "wx_detail",
                                onToggle = { onToggleSpeak("wx_detail", summary) },
                                labelListen = t("सुनें", "Listen"),
                                labelStop = t("रोकें", "Stop")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(summary, fontSize = 13.5.sp, color = c.text2, lineHeight = 21.sp)
                    }
                }

                // Agricultural Soil & ET0 Model Estimates
                item {
                    RaCard(containerColor = c.sageCard) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(t("कृषि मिट्टी व वाष्पोत्सर्जन (ET0)*", "Soil & ET0 Model Estimates*"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                            StatusBadge(t("मॉडल अनुमान", "Model Est."), BadgeTone.INFO)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WxCell(t("नमी 0–1cm", "Moist 0–1cm"), weather.soilMoisture?.let { "$it%" } ?: "—")
                            WxCell(t("नमी 3–9cm", "Moist 3–9cm"), weather.soilMoistureDeep?.let { "$it%" } ?: "—")
                            WxCell(t("मिट्टी ताप", "Soil Temp"), weather.soilTempC?.let { "$it°C" } ?: "—")
                            WxCell("ET0 / दिन", weather.et0Mm?.let { "$it mm" } ?: "—")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            t(
                                "*यह उपग्रह/मॉडल अनुमान हैं, खेत में लगे सेंसर का माप नहीं। सिंचाई से पहले खेत की वास्तविक नमी जाँचें।",
                                "*Coarse model estimates, not on-farm sensor measurements. Check field soil before irrigating."
                            ),
                            fontSize = 11.sp, color = c.textMuted
                        )
                    }
                }

                // Hourly 24–48h Forecast & Evidence-Based Spray Suitability
                if (hourlySlice.isNotEmpty()) {
                    item {
                        RaCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t("घंटेवार मौसम व स्प्रे अनुकूलता", "Hourly & Spray Suitability"), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                SegmentedToggle(
                                    options = listOf("24h", "48h"),
                                    selectedIndex = hourlyRangeIdx,
                                    onSelect = { hourlyRangeIdx = it },
                                    modifier = Modifier.width(108.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            HourlyTempChart(hourlySlice.take(12))
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(hourlySlice) { hr ->
                                    val (bg, fg, lbl) = when (hr.sprayStatus) {
                                        "suitable" -> Triple(c.successBg, c.success, t("अनुकूल*", "OK*"))
                                        "caution" -> Triple(c.warningBg, c.warning, t("सावधान", "Caution"))
                                        "avoid" -> Triple(c.errorBg, c.error, t("टालें", "Avoid"))
                                        else -> Triple(c.surface2, c.textMuted, t("अज्ञात", "N/A"))
                                    }
                                    Column(
                                        modifier = Modifier
                                            .width(84.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.surface2)
                                            .border(1.dp, c.divider, RoundedCornerShape(10.dp))
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(hr.hourLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.text)
                                        Text("${hr.temp}°", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = c.primary)
                                        Text(hr.windKmh?.let { "${it}km/h" } ?: "—", fontSize = 10.sp, color = c.text2)
                                        Text(hr.rainProb?.let { "${it}%" } ?: "—", fontSize = 10.sp, color = c.info)
                                        Box(
                                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(lbl, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                t(
                                    "*केवल मौसम आधारित अनुमान (हवा <11 km/h, बारिश संभ. <30%)। अकेले मौसम से स्प्रे सुरक्षित न मानें — हमेशा दवा लेबल व KVK निर्देश पढ़ें।",
                                    "*Weather-only estimate (wind <11 km/h, rain chance <30%). Never rely on weather alone — follow product label instructions."
                                ),
                                fontSize = 11.sp, color = c.textMuted
                            )
                        }
                    }
                }

                // 7-Day Daily Forecast
                if (weather.forecast.isNotEmpty()) {
                    item {
                        RaCard {
                            Text(t("7-दिन का पूर्वानुमान", "7-Day Forecast"), style = MaterialTheme.typography.titleMedium, color = c.text)
                            Spacer(Modifier.height(8.dp))
                            weather.forecast.forEachIndexed { idx, d ->
                                if (idx > 0) HorizontalDivider(color = c.divider)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(d.day, fontWeight = FontWeight.SemiBold, color = c.text, modifier = Modifier.width(52.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Umbrella, contentDescription = null, tint = c.info, modifier = Modifier.size(14.dp))
                                        Text(
                                            d.rainProb?.let { "$it%" } ?: (d.rainMm?.let { "${it}mm" } ?: "—"),
                                            fontSize = 12.sp, color = c.text2
                                        )
                                    }
                                    Text(
                                        d.et0Mm?.let { "ET0 ${it}" } ?: (d.windMaxKmh?.let { "${it} km/h" } ?: ""),
                                        fontSize = 11.sp, color = c.textMuted
                                    )
                                    Text("${d.max}° / ${d.min}°", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            RaCard {
                Text(t("स्थानीय मौसम रिकॉर्ड", "Local weather records"), fontWeight = FontWeight.Bold, color = c.text)
                Text(t("ऐतिहासिक जलवायु फ़ीड या खेत सेंसर जुड़े नहीं हैं। स्थानीय वर्षा और सिंचाई का विवरण मेरे खेत की डायरी में रख सकते हैं।", "Historical climate services and field sensors are not connected. Record observed rain and irrigation in your Farm Diary."), fontSize = 12.sp, color = c.text2)
            }
        }

        // Attribution & Opt-in Alerts
        item {
            RaCard(containerColor = c.sand) {
                Text(t("डेटा स्रोत व लाइसेंस पारदर्शिता", "Data Sources & Attribution"), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = c.text)
                Spacer(Modifier.height(4.dp))
                Text("• ${weather.source.ifBlank { "Open-Meteo (town forecast; consent required)" }}", fontSize = 12.sp, color = c.text2, fontWeight = FontWeight.SemiBold)
                if (weather.attribution.isNotBlank()) {
                    Text("• ${weather.attribution}", fontSize = 11.5.sp, color = c.text2)
                }
                if (weather.validUntilIst.isNotBlank()) {
                    Text("• ${t("कैश वैधता", "Cache valid until")}: ${weather.validUntilIst}", fontSize = 11.5.sp, color = c.textMuted)
                }
            }
        }

        item {
            RaCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t("मौसम जोखिम सूचना (Opt-in)", "Severe Weather Alerts (Opt-in)"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text)
                        Text(t("तेज़ गर्मी, पाला, भारी बारिश व तूफ़ान पर स्थानीय नोटिफ़िकेशन (बैकग्राउंड सर्वर बिना पुश नहीं)।", "Local alert on high-risk model forecast (no background push server)."), fontSize = 11.5.sp, color = c.textMuted)
                    }
                    Switch(checked = dailyAlert, onCheckedChange = { onToggleAlert() })
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    text = t("आधिकारिक IMD जिला चेतावनी व Mausamgram", "Official IMD Alerts & Mausamgram"),
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    variant = ButtonVariant.SOFT,
                    onClick = { IntentHelper.openUrl(ctx, "https://mausamgram.imd.gov.in/") }
                )
                PrimaryButton(
                    text = t("IMD KALP कृषि मौसम WebGIS", "IMD KALP Agromet WebGIS"),
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    variant = ButtonVariant.OUTLINE,
                    compact = true,
                    onClick = { IntentHelper.openUrl(ctx, "https://webgis.imd.gov.in/agro/") }
                )
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    } // fixed header + scrolling weather content

    if (showAttribution) {
        val attribution = remember(ctx) { ctx.resources.openRawResource(R.raw.farm_public_data_attribution).bufferedReader().use { it.readText() } }
        AlertDialog(onDismissRequest = { showAttribution = false }, title = { Text(t("डेटा स्रोत व लाइसेंस", "Data sources & license")) }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(attribution, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { IntentHelper.openUrl(ctx, "https://www.geonames.org/export/") }) { Text("GeoNames") }
                TextButton(onClick = { IntentHelper.openUrl(ctx, "https://creativecommons.org/licenses/by/4.0/") }) { Text("CC BY 4.0") }
            }
        }, confirmButton = { TextButton(onClick = { showAttribution = false }) { Text(t("बंद करें", "Close")) } })
    }

    if (showRegionSheet) {
        ModalBottomSheet(onDismissRequest = { showRegionSheet = false }, containerColor = c.surface) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(t("सार्वजनिक नगर चुनें", "Choose a public town"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(t("GeoNames CC BY 4.0 · 6,486 नगर · ऑफ़लाइन सूची", "GeoNames CC BY 4.0 · 6,486 public towns · offline directory"), fontSize = 12.sp, color = c.textMuted)
                    OutlinedTextField(value = sheetQuery, onValueChange = { sheetQuery = it.take(160) }, label = { Text(t("राज्य / ज़िला / नगर खोजें", "Search state / district / town")) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("weather_town_query"))
                    Spacer(Modifier.height(8.dp))
                }
                items(townResults, key = { it.publicId }) { preset ->
                    RaCard(onClick = {
                        vm.selectRegionPreset(preset)
                        showRegionSheet = false
                        vm.refreshWeather(showFeedback = true, force = false)
                    }, padding = 12.dp, modifier = Modifier.testTag("farm_public_town_${preset.publicId}")) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(if (lang == "en") preset.nameEn else preset.village, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.text)
                                Text(if (lang == "en") "${preset.districtEn}, ${preset.stateEn}" else "${preset.district}, ${preset.state}", fontSize = 12.sp, color = c.text2)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = c.textMuted)
                        }
                    }
                }
                if (townResults.isEmpty()) item { Text(t("कोई मिलान नहीं। नाम बदलकर खोजें।", "No matching town. Try another name."), color = c.textMuted) }
            }
        }
    }
}

@Composable
private fun HourlyTempChart(hours: List<WeatherHour>) {
    val c = AgroTheme.colors
    if (hours.size < 2) return
    val minT = remember(hours) { hours.minOf { it.temp } }
    val maxT = remember(hours) { max(minT + 1, hours.maxOf { it.temp }) }
    val primaryColor = c.primary
    val rainColor = Color(0xFF0284C7)

    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
        val stepX = size.width / (hours.size - 1).coerceAtLeast(1)
        // Rain probability subtle bars
        hours.forEachIndexed { idx, h ->
            val p = (h.rainProb ?: 0) / 100f
            if (p > 0.02f) {
                val bh = size.height * 0.45f * p
                drawRoundRect(
                    color = rainColor.copy(alpha = 0.25f),
                    topLeft = Offset(idx * stepX - 6f, size.height - bh),
                    size = Size(12f, bh),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        // Temperature curve
        val path = Path()
        hours.forEachIndexed { idx, h ->
            val x = idx * stepX
            val norm = (h.temp - minT).toFloat() / (maxT - minT).toFloat()
            val y = size.height * 0.15f + (1f - norm) * size.height * 0.65f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(primaryColor, radius = 4f, center = Offset(x, y))
        }
        drawPath(path, color = primaryColor, style = Stroke(width = 3.5f))
    }
}

@Composable
private fun WxCell(label: String, value: String) {
    val c = AgroTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 10.5.sp, color = c.textMuted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.text)
    }
}
