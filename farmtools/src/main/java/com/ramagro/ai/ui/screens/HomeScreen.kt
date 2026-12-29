package com.ramagro.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.R
import com.ramagro.ai.data.local.FarmEntity
import com.ramagro.ai.data.model.AgriArticle
import com.ramagro.ai.data.model.MandiItem
import com.ramagro.ai.data.model.PestRadarReport
import com.ramagro.ai.data.model.PestReportCategory
import com.ramagro.ai.data.model.WeatherData
import com.ramagro.ai.data.model.WeatherLoadStatus
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.ui.theme.DevanagariFontFamily
import com.ramagro.ai.util.GeoMath
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class ServiceTile(
    val id: String,
    val hi: String,
    val en: String,
    val icon: ImageVector,
    val bg: Color,
    val fg: Color,
    val action: () -> Unit
)

@Composable
fun HomeScreen(
    lang: String,
    farmerName: String,
    locationName: String,
    weather: WeatherData,
    savedFarms: List<FarmEntity>,
    radarReports: List<PestRadarReport>,
    mandiItems: List<MandiItem>,
    articles: List<AgriArticle>,
    unreadCount: Int,
    nimKeySet: Boolean,
    speakingId: String?,
    onToggleLang: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenScanner: (String) -> Unit,
    onUploadPhoto: () -> Unit,
    onOpenMapMeasure: () -> Unit,
    onOpenMandi: () -> Unit,
    onOpenGpt: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onExit: () -> Unit = {}
) {
    val c = AgroTheme.colors
    fun t(hi: String, en: String) = if (lang == "en") en else hi

    var wxTab by remember { mutableIntStateOf(0) }
    var wxExpanded by remember { mutableStateOf(false) }
    var aiQuery by remember { mutableStateOf("") }

    val totalAreaBigha = savedFarms.sumOf { it.areaBigha }
    val primaryFarm = savedFarms.firstOrNull()
    val daysSinceSowing = remember(primaryFarm?.sowingDate) {
        primaryFarm?.sowingDate?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching {
                val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw) ?: return@let null
                ((System.currentTimeMillis() - d.time) / 86_400_000L).toInt().coerceAtLeast(0)
            }.getOrNull()
        }
    }

    val displayLocation = displayFarmPlaceName(locationName, lang)
    val summary = GeoMath.buildHonestWeatherSummary(
        location = displayLocation,
        weather = weather,
        lang = lang
    )

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val wxBg = when {
        hour >= 20 || hour < 5 -> c.wxNightBg
        weather.condition.contains("बारिश") || weather.condition.contains("Rain", true) -> c.wxRainBg
        weather.condition.contains("बादल") || weather.condition.contains("Cloud", true) || weather.condition.contains("कोहरा") -> c.wxCloudyBg
        (weather.temp ?: 0) >= 28 -> c.wxSunnyBg
        else -> c.wxClearBg
    }
    val wxFg = if (hour >= 20 || hour < 5) c.wxNightFg else c.text

    val services = listOf(
        ServiceTile("farms", "मेरा खेत", "My Farms", Icons.Default.Agriculture, c.greenTint, c.primary) { onNavigate("farms") },
        ServiceTile("radar", "कीट/रोग रडार", "Pest Radar", Icons.Default.Radar, c.peach, c.warning) { onNavigate("radar") },
        ServiceTile("calc", "खाद गणना", "Fertilizer", Icons.Default.Calculate, c.yellowCard, c.warning) { onNavigate("calculator") },
        ServiceTile("grain", "दाना हिसाब", "Seed Calc", Icons.Default.Grass, c.greenTint, c.primary) { onNavigate("graincalc") },
        ServiceTile("weather", "मौसम", "Weather", Icons.Default.WbSunny, c.skyCard, c.info) { onNavigate("weather") },
        ServiceTile("mandi", "मंडी भाव", "Mandi", Icons.AutoMirrored.Filled.TrendingUp, c.greenTint, c.primary) { onOpenMandi() },
        ServiceTile("token", "खाद टोकन", "QR Token", Icons.Default.QrCode2, c.skyCard, c.info) { onNavigate("token") },
        ServiceTile("schemes", "योजनाएँ", "Schemes", Icons.Default.AccountBalance, c.yellowCard, c.warning) { onNavigate("schemes") }
    )

    val heroPainter = if (LocalInspectionMode.current) painterResource(R.drawable.farmer_mascot) else null
    val leafPainter = if (LocalInspectionMode.current) painterResource(R.drawable.scanner_leaf) else null

    LazyColumn(
        modifier = Modifier.testTag("farm_home_list")
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Top App Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FarmChromeButton(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                        t("चैट पर वापस", "Back to chat"), onExit, Modifier.testTag("farm_back_to_chat"))
                    Text(t("खेती के औज़ार", "Farm Tools"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNavigate("map") }, modifier = Modifier.testTag("home_map_button")) {
                        Icon(Icons.Default.Map, contentDescription = t("खेत नक्शा", "Offline field map"), tint = c.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onNavigate("search") }, modifier = Modifier.testTag("home_search_button")) {
                        Icon(Icons.Default.Search, contentDescription = t("खोजें", "Search"), tint = c.text, modifier = Modifier.size(20.dp))
                    }
                    Surface(
                        onClick = onToggleLang,
                        shape = RoundedCornerShape(999.dp),
                        color = c.greenTint,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("home_lang_button")
                    ) {
                        Text(
                            text = if (lang == "en") "हिं" else "EN",
                            color = c.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(onClick = { onNavigate("notifications") }, modifier = Modifier.testTag("home_notif_button")) {
                        Box {
                            Icon(Icons.Default.Notifications, contentDescription = t("सूचनाएँ", "Notifications"), tint = c.text, modifier = Modifier.size(20.dp))
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(c.error)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            RaCard(onClick = { onNavigate("services") }, modifier = Modifier.fillMaxWidth().testTag("farm_all_tools")) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = c.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t("सभी औज़ार", "All farm tools"), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(t("खेत, मौसम, स्कैनर और डायरी", "Fields, weather, scanner and records"), color = c.textMuted, fontSize = 12.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.text2)
                }
            }
        }

        // Matches the chat drawer greeting: quiet neutral chrome, real name and approved mascot.
        item {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = t("नमस्ते, ${farmerName.ifBlank { "किसान" }}", "Namaste, ${farmerName.ifBlank { "Farmer" }}"),
                            style = MaterialTheme.typography.titleLarge,
                            color = c.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = { onNavigate("weather") },
                                shape = RoundedCornerShape(999.dp),
                                color = c.surface2,
                                border = BorderStroke(1.dp, c.border)
                            ) {
                                Row(
                                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = c.text2, modifier = Modifier.size(13.dp))
                                    Text(displayLocation, fontSize = 11.5.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(
                                onClick = { onNavigate("natural") },
                                shape = RoundedCornerShape(999.dp),
                                color = c.surface2,
                                border = BorderStroke(1.dp, c.border)
                            ) {
                                Row(
                                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Spa, contentDescription = null, tint = c.success, modifier = Modifier.size(12.dp))
                                    Text(t("प्राकृतिक", "Natural"), color = c.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    AsyncImage(
                        model = R.drawable.farmer_mascot,
                        contentDescription = null,
                        placeholder = heroPainter,
                        error = heroPainter,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(104.dp)
                            .align(Alignment.Bottom)
                    )
                }
            }
        }

        // 3. Live Weather Dashboard Card
        item {
            RaCard(
                containerColor = wxBg,
                borderColor = c.border,
                cornerRadius = 16.dp,
                onClick = { onNavigate("weather") },
                modifier = Modifier.testTag("home_weather_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = c.primary, modifier = Modifier.size(15.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayLocation, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = wxFg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                when {
                                    weather.status == WeatherLoadStatus.LOADING -> t("मौसम लोड हो रहा है…", "Loading forecast…")
                                    weather.status == WeatherLoadStatus.ERROR -> t("ऑफ़लाइन / अनुपलब्ध", "Offline / unavailable")
                                    weather.isStale -> "${weather.source} · ${t("पुराना कैश", "Stale Cache")}"
                                    weather.fallbackUsed -> "${weather.source} · ${t("बैकअप लाइव", "Fallback")}"
                                    else -> "${weather.source} · ${t("ताज़ा", "Live")}"
                                },
                                fontSize = 10.5.sp,
                                color = wxFg.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onRefreshWeather) {
                            Icon(Icons.Default.Refresh, contentDescription = t("रिफ़्रेश", "Refresh"), tint = wxFg, modifier = Modifier.size(16.dp))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.surface.copy(alpha = 0.75f))
                            .padding(2.dp)
                    ) {
                        listOf(t("आज", "Today"), t("4 दिन", "4-Day")).forEachIndexed { i, lbl ->
                            val act = wxTab == i
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (act) c.primary else Color.Transparent)
                                    .clickable { wxTab = i }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (act) c.btnDarkFg else c.text)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WeatherGlyph(weather.condition, size = 38.dp)
                        Column {
                            Text(weather.temp?.let { "$it°C" } ?: "—", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = wxFg)
                            Text(
                                "${weather.condition.ifBlank { t("डेटा लंबित", "Pending") }} · ${weather.feelsLike?.let { t("महसूस $it°", "Feels $it°") } ?: "—"}",
                                fontSize = 12.sp,
                                color = wxFg.copy(alpha = 0.85f)
                            )
                        }
                    }
                    StatusBadge(
                        text = when (weather.sprayOk) {
                            true -> t("स्प्रे अनुकूल*", "Spray OK*")
                            false -> t("हवा/बारिश सावधानी", "Wind/Rain Caution")
                            null -> t("अज्ञात", "Unknown")
                        },
                        tone = when (weather.sprayOk) {
                            true -> BadgeTone.SUCCESS
                            false -> BadgeTone.WARNING
                            null -> BadgeTone.NEUTRAL
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))
                if (wxTab == 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WeatherMetric(Icons.Default.WaterDrop, t("नमी", "Humidity"), weather.humidity?.let { "$it%" } ?: "—", wxFg)
                        WeatherMetric(Icons.Default.Air, t("हवा", "Wind"), weather.wind?.let { "$it km/h" } ?: "—", wxFg)
                        WeatherMetric(Icons.Default.Grass, t("मिट्टी*", "Soil*"), weather.soilMoisture?.let { "$it%" } ?: "—", wxFg)
                        WeatherMetric(Icons.Default.Umbrella, t("बारिश", "Rain"), weather.rainProb?.let { "$it%" } ?: t("अज्ञात", "N/A"), wxFg)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        weather.forecast.take(4).forEach { d ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(d.day, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = wxFg)
                                Text("${d.max}°/${d.min}°", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = wxFg)
                                Text(d.rainProb?.let { "$it% ${t("बारिश", "rain")}" } ?: (d.rainMm?.let { "${it}mm" } ?: "—"), fontSize = 10.sp, color = wxFg.copy(alpha = 0.8f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surface,
                    border = BorderStroke(1.dp, c.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(t("खेती मौसम सारांश", "Farming Weather Summary"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.text)
                            AudioControls(
                                speaking = speakingId == "home_wx",
                                onToggle = { onToggleSpeak("home_wx", summary) },
                                labelListen = t("सुनें", "Listen"),
                                labelStop = t("रोकें", "Stop")
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = summary.replace("\n", " "),
                            fontSize = 12.5.sp,
                            color = c.text2,
                            maxLines = if (wxExpanded) 8 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (wxExpanded) t("कम देखें", "Less") else t("विस्तार से देखें", "Read more"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { wxExpanded = !wxExpanded }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            )
                            Text(
                                text = t("पूरा मौसम ›", "Full forecast ›"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.text2,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onNavigate("weather") }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. My Farms & My Crops cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RaCard(
                    modifier = Modifier.weight(1f),
                    containerColor = c.sageCard,
                    onClick = { onNavigate("farms") }
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Default.Agriculture, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.text2, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(t("मेरा खेत", "My Farms"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        text = if (savedFarms.isNotEmpty()) "${savedFarms.size} ${t("खेत", "farms")} · ${"%.2f".format(Locale.US, totalAreaBigha)} ${t("बीघा", "Bigha")}" else t("खेत जोड़ें व मापें", "Add & measure farm"),
                        fontSize = 12.sp,
                        color = c.text2
                    )
                }
                RaCard(
                    modifier = Modifier.weight(1f),
                    containerColor = c.yellowCard,
                    onClick = { onNavigate("farms") }
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Icon(Icons.Default.Grass, contentDescription = null, tint = c.warning, modifier = Modifier.size(22.dp))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.text2, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(t("मेरी फसलें", "My Crops"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        text = primaryFarm?.let { "${it.crop}${if (daysSinceSowing != null) " · $daysSinceSowing ${t("दिन", "days")}" else ""}" } ?: t("फ़सल जोड़ें", "Add your crop"),
                        fontSize = 12.sp,
                        color = c.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 5. Split Crop Scanner Card + 4 Mode Chips + Natural Farming Highlight
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RaCard(padding = 0.dp, cornerRadius = 16.dp) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        AsyncImage(
                            model = R.drawable.scanner_leaf,
                            contentDescription = "Leaf scanner preview",
                            placeholder = leafPainter,
                            error = leafPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(116.dp)
                                .fillMaxHeight()
                                .heightIn(min = 148.dp)
                                .background(c.mintCard)
                        )
                        Column(
                            modifier = Modifier.weight(1f).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column {
                                Text(t("फ़सल की जाँच", "Crop Scanner"), style = MaterialTheme.typography.titleMedium, color = c.text)
                                Text(t("पत्ती की फ़ोटो से लक्षण व सही मार्गदर्शन", "Identify symptoms with leaf photo"), fontSize = 12.sp, color = c.text2)
                            }
                            PrimaryButton(
                                text = t("कैमरा खोलें", "Open Camera"),
                                icon = Icons.Default.PhotoCamera,
                                variant = ButtonVariant.DARK,
                                compact = true,
                                onClick = { onOpenScanner("disease") },
                                modifier = Modifier.testTag("home_open_scanner_button")
                            )
                            PrimaryButton(
                                text = t("गैलरी से चुनें", "Upload Photo"),
                                icon = Icons.Default.Upload,
                                variant = ButtonVariant.OUTLINE,
                                compact = true,
                                onClick = onUploadPhoto,
                                modifier = Modifier.testTag("home_upload_photo_button")
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("disease", t("रोग", "Disease"), Icons.Default.Eco),
                        Triple("pest", t("कीट", "Pest"), Icons.Default.BugReport),
                        Triple("nutrient", t("पोषण", "Nutrient"), Icons.Default.WaterDrop),
                        Triple("weed", t("खरपतवार", "Weed"), Icons.Default.Spa)
                    ).forEach { (id, lbl, icon) ->
                        Surface(
                            onClick = { onOpenScanner(id) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = c.surface2,
                            border = BorderStroke(1.dp, c.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                RaCard(
                    containerColor = c.mintCard,
                    padding = 12.dp,
                    onClick = { onNavigate("natural") },
                    modifier = Modifier.testTag("home_natural_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(c.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Spa, contentDescription = null, tint = c.btnDarkFg, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t("प्राकृतिक खेती व देसी खाद (18)", "Natural Farming (18 Formulations)"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(t("जीवामृत, नीमास्त्र, पंचगव्य — विधि व मात्रा", "Jeevamrit, Neemastra, Panchagavya & dosage"), fontSize = 11.5.sp, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.primary)
                    }
                }
            }
        }

        // 5b. Prime Spot — Ram AI Bot Assistant Card (Olive-Sage Botanical)
        item {
            RaCard(containerColor = c.sageCard, borderColor = c.border, cornerRadius = 18.dp, padding = 13.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF43473D), Color(0xFF30332F))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = Color(0xFFC7F57A), modifier = Modifier.size(21.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t("खेती का ऑफ़लाइन गाइड", "Offline farm guide"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                t("फ़सल, खाद और योजना के ऑफ़लाइन संदर्भ", "Saved references on crops, inputs & schemes"),
                                fontSize = 11.2.sp,
                                color = c.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = { onOpenGpt("") },
                        shape = RoundedCornerShape(999.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.border)
                    ) {
                        Text(
                            t("चैट खोलें", "Chat"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.primary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        t("गेहूँ पीला रतुआ", "Wheat rust"),
                        t("सरसों माहू उपाय", "Aphids"),
                        t("खाद की मात्रा", "NPK dose")
                    ).forEach { chip ->
                        Surface(
                            onClick = { onOpenGpt(chip) },
                            shape = RoundedCornerShape(999.dp),
                            color = c.surface,
                            border = BorderStroke(1.dp, c.border),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(chip, fontSize = 11.sp, color = c.text, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface)
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (aiQuery.isEmpty()) {
                            Text(t("ऑफ़लाइन गाइड से पूछें…", "Search the offline farm guide…"), fontSize = 13.sp, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        BasicTextField(
                            value = aiQuery,
                            onValueChange = { aiQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = c.text, fontSize = 13.5.sp, fontFamily = DevanagariFontFamily),
                            cursorBrush = SolidColor(c.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(onClick = { onOpenGpt("") }) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice", tint = c.text2, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            val q = aiQuery.trim()
                            aiQuery = ""
                            onOpenGpt(q)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF43473D), Color(0xFF30332F))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 6. Main Services 4x2 Grid
        item {
            Column {
                SectionHeader(
                    title = t("मुख्य सेवाएँ", "Main Services"),
                    actionLabel = t("सभी देखें", "All"),
                    onAction = { onNavigate("services") }
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    services.chunked(4).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { svc ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = svc.action)
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(svc.bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(svc.icon, contentDescription = null, tint = svc.fg, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = t(svc.hi, svc.en),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = c.text,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Mandi Rates Preview
        item {
            RaCard {
                SectionHeader(
                    title = t("मंडी भाव · उदाहरण", "Mandi rates · reference"),
                    actionLabel = t("सभी भाव", "View all"),
                    onAction = onOpenMandi
                )
                Text(
                    text = t("सहेजे गए संदर्भ भाव — e-NAM पर सत्यापित करें", "Cached reference rates — verify on e-NAM"),
                    fontSize = 11.5.sp,
                    color = c.textMuted
                )
                Spacer(Modifier.height(6.dp))
                mandiItems.take(4).forEachIndexed { idx, m ->
                    if (idx > 0) HorizontalDivider(color = c.divider, thickness = 1.dp)
                    MandiPreviewRow(m, onOpenMandi)
                }
            }
        }

        // 8. Today's Advice & Tasks
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RaCard(modifier = Modifier.weight(1f), containerColor = c.mintCard, onClick = { onNavigate("weather") }) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = c.primary, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(t("आज की सलाह", "Today's Advice"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text(
                        when (weather.sprayOk) {
                            true -> t("मौसम अनुकूल दिख रहा है — दवा लेबल जाँचें।", "Forecast favourable — check label.")
                            false -> t("तेज़ हवा/बारिश/गर्मी — स्प्रे टालें।", "Wind/rain/heat risk — hold spray.")
                            null -> t("मौसम डेटा उपलब्ध होने पर जांचें।", "Check once forecast loads.")
                        },
                        fontSize = 12.sp, color = c.text2
                    )
                }
                RaCard(modifier = Modifier.weight(1f), containerColor = c.skyCard, onClick = { onNavigate("radar") }) {
                    Icon(Icons.Default.Radar, contentDescription = null, tint = c.info, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(t("आसपास के कीट एवं रोग", "Pest & Disease Radar"), style = MaterialTheme.typography.titleMedium, color = c.text)
                    val wxRiskCount = radarReports.count { it.category == PestReportCategory.WEATHER_RISK }
                    val userCount = radarReports.count { it.category == PestReportCategory.UNVERIFIED_FARMER }
                    Text(
                        when {
                            wxRiskCount > 0 || userCount > 0 -> t(
                                "$userCount स्थानीय अवलोकन · $wxRiskCount मौसम जोखिम (सरकारी API बंद)",
                                "$userCount local obs. · $wxRiskCount wx risks (no official API)"
                            )
                            else -> t(
                                "सरकारी लाइव API जुड़ा नहीं है — पोर्टल व स्थानीय रिपोर्ट देखें।",
                                "Official live API not connected — view portals & log locally."
                            )
                        },
                        fontSize = 11.5.sp, color = c.text2
                    )
                }
            }
        }

        // 9. Farm Map Preview Card
        item {
            RaCard {
                SectionHeader(
                    title = t("खेत का नक्शा", "Farm Map"),
                    actionLabel = t("नक्शा खोलें", "Open Map"),
                    onAction = { onNavigate("map") }
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.pistachioCard)
                        .border(1.dp, c.divider, RoundedCornerShape(12.dp))
                        .clickable { onNavigate("map") }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRoundRect(c.sageCard, Offset(w * 0.05f, h * 0.14f), Size(w * 0.22f, h * 0.36f), CornerRadius(12f))
                        drawRoundRect(c.greenTint, Offset(w * 0.31f, h * 0.10f), Size(w * 0.23f, h * 0.40f), CornerRadius(12f))
                        drawRoundRect(c.sageCard, Offset(w * 0.59f, h * 0.14f), Size(w * 0.24f, h * 0.36f), CornerRadius(12f))
                        val road = Path().apply {
                            moveTo(0f, h * 0.60f)
                            quadraticTo(w * 0.38f, h * 0.48f, w * 0.65f, h * 0.62f)
                            lineTo(w, h * 0.50f)
                        }
                        drawPath(road, color = c.surface, style = Stroke(width = 14f))
                        val river = Path().apply {
                            moveTo(w * 0.52f, 0f)
                            quadraticTo(w * 0.56f, h * 0.45f, w * 0.49f, h)
                        }
                        drawPath(river, color = c.skyCard, style = Stroke(width = 12f))
                        val poly = Path().apply {
                            moveTo(w * 0.22f, h * 0.38f)
                            lineTo(w * 0.39f, h * 0.30f)
                            lineTo(w * 0.43f, h * 0.72f)
                            lineTo(w * 0.26f, h * 0.80f)
                            close()
                        }
                        drawPath(poly, color = Color(0x3300875A))
                        drawPath(poly, color = Color(0xFF00875A), style = Stroke(width = 4f))
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = c.surface,
                        border = BorderStroke(1.dp, c.border),
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                    ) {
                        Text(
                            text = if (savedFarms.isNotEmpty()) "${"%.2f".format(Locale.US, totalAreaBigha)} ${t("बीघा सहेजा गया", "Bigha saved")}" else t("GPS से खेत सीमा मापें", "Measure boundary with GPS"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.text,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(t("नक्शा देखें", "Open Map"), { onNavigate("map") }, Modifier.weight(1f), ButtonVariant.OUTLINE, Icons.Default.LocationOn, compact = true)
                    PrimaryButton(t("खेत नापें", "Measure"), onOpenMapMeasure, Modifier.weight(1f), ButtonVariant.SOFT, Icons.Default.SquareFoot, compact = true)
                }
            }
        }

        // 11. Schemes & Learning Previews
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = t("योजनाएँ व खेती ज्ञान", "Schemes & Learning"),
                    actionLabel = t("सभी लेख", "Articles"),
                    onAction = { onNavigate("articles") }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RaCard(modifier = Modifier.weight(1f), onClick = { onNavigate("reports") }) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(t("मेरी रिपोर्ट", "My Reports"), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(t("स्कैन, टोकन व गणना", "Scans, tokens & calcs"), fontSize = 12.sp, color = c.textMuted)
                    }
                    RaCard(modifier = Modifier.weight(1f), onClick = { onNavigate("schemes") }) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(t("सरकारी योजनाएँ", "Govt Schemes"), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(t("PM-KISAN, PMFBY, KCC", "Official links"), fontSize = 12.sp, color = c.textMuted)
                    }
                }
                articles.take(2).forEach { a ->
                    RaCard(onClick = { onOpenArticle(a.id) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Default.MenuBook, contentDescription = null, tint = c.primary, modifier = Modifier.size(13.dp))
                                    Text("${a.tag} · ${a.readTime}", fontSize = 11.5.sp, color = c.textMuted)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(a.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.textMuted)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun WeatherMetric(icon: ImageVector, label: String, value: String, fg: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, contentDescription = null, tint = fg.copy(alpha = 0.72f), modifier = Modifier.size(12.dp))
            Text(label, fontSize = 11.sp, color = fg.copy(alpha = 0.72f))
        }
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
private fun MandiPreviewRow(m: MandiItem, onClick: () -> Unit) {
    val c = AgroTheme.colors
    val (bg, fg) = when {
        m.change > 0 -> c.successBg to c.priceUp
        m.change < 0 -> c.errorBg to c.priceDown
        else -> c.surface2 to c.priceFlat
    }
    val sign = if (m.change > 0) "+" else if (m.change < 0) "-" else ""
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(m.commodity, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.text)
            Text("${m.market} · ${m.date}", fontSize = 11.5.sp, color = c.textMuted)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("₹${GeoMath.formatInr(m.price)}/${m.unit}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.text)
            Box(
                modifier = Modifier
                    .widthIn(min = 58.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(bg)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("$sign${"%.2f".format(Locale.US, kotlin.math.abs(m.change))}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
            }
        }
    }
}
