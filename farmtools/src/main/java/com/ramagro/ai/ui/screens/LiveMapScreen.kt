package com.ramagro.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ramagro.ai.FarmForegroundLocation
import com.ramagro.ai.FarmForecastCatalog
import com.ramagro.ai.FarmPublicMapConsent
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import com.ramagro.ai.util.QrCodeUtil
import kotlin.math.*

private enum class MapStyleMode(val labelHi: String, val labelEn: String) {
    NORMAL("थीम", "Theme"), LIGHT("हल्का", "Light"), DARK("गहरा", "Dark")
}

private fun latLngToWorld(lat: Double, lng: Double, zoom: Int): Pair<Double, Double> {
    val n = (1 shl zoom).toDouble()
    val x = (lng + 180.0) / 360.0 * n * 256.0
    val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n * 256.0
    return x to y
}

private fun worldToLatLng(wx: Double, wy: Double, zoom: Int): GeoPoint {
    val n = (1 shl zoom).toDouble()
    val lng = wx / (n * 256.0) * 360.0 - 180.0
    val latRad = atan(sinh(PI * (1.0 - 2.0 * wy / (n * 256.0))))
    return GeoPoint(Math.toDegrees(latRad), lng)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMapScreen(
    vm: MainViewModel,
    lang: String,
    startMeasure: Boolean,
    onBack: () -> Unit,
    onRequestGps: () -> Unit,
    onUseAreaInCalc: (Double) -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val coords by vm.coords.collectAsState()
    val selectedTown by vm.selectedTownIndex.collectAsState()
    val accuracyM by vm.gpsAccuracyM.collectAsState()
    val locationName by vm.locationName.collectAsState()
    val prefs by vm.prefs.collectAsState()
    val radarReports by vm.radarReports.collectAsState()

    var center by remember { mutableStateOf(coords) }
    var zoom by remember { mutableIntStateOf(if (startMeasure) 16 else 11) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var mapSize by remember { mutableStateOf(IntSize(1, 1)) }

    var mapStyle by remember { mutableStateOf(MapStyleMode.NORMAL) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showRegionSheet by remember { mutableStateOf(false) }
    var showGeoJsonDialog by remember { mutableStateOf(false) }
    var geoJsonInput by remember { mutableStateOf("") }

    var measureMode by remember { mutableStateOf(startMeasure) }
    var walkRecordMode by remember { mutableStateOf(false) }
    var showPestMarkers by remember { mutableStateOf(true) }

    var polygonPoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }
    var localAnchor by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var onlineOptIn by remember(context) { mutableStateOf(FarmPublicMapConsent.enabled(context)) }
    var tileRetry by remember { mutableIntStateOf(0) }
    val tileImages = remember { mutableStateMapOf<PublicMapTile, ImageBitmap>() }
    var tileLoading by remember { mutableStateOf(false) }
    // Online maps never reuse a private GPS/imported-map center or a measured boundary.
    val publicTown = selectedTown?.let(FarmForecastCatalog::at)
    val onlineAvailable = PublicMapViewport.allowed(true, publicTown != null, measureMode, localAnchor, polygonPoints.isNotEmpty())
    val onlineActive = onlineOptIn && onlineAvailable && zoom <= PublicMapViewport.MAX_ZOOM
    val visibleCenter = if (onlineActive && publicTown != null) GeoPoint(publicTown.lat, publicTown.lng) else center
    val publicWorld = latLngToWorld(visibleCenter.lat, visibleCenter.lng, zoom)
    val tileLeft = publicWorld.first - mapSize.width / 2.0 - panOffset.x
    val tileTop = publicWorld.second - mapSize.height / 2.0 - panOffset.y
    val tileRequests = remember(onlineActive, zoom, tileLeft, tileTop, mapSize) {
        if (onlineActive) PublicMapViewport.visible(zoom, tileLeft, tileTop, mapSize.width, mapSize.height) else emptyList()
    }
    var customBighaText by remember(prefs.customBighaSqm) { mutableStateOf(prefs.customBighaSqm.toInt().toString()) }

    var savePlotName by rememberSaveable { mutableStateOf("") }
    var savePlotCrop by rememberSaveable { mutableStateOf("गेहूँ") }
    var savePlotSowing by rememberSaveable { mutableStateOf("") }
    var savePlotNotes by rememberSaveable { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }
    val saveScope = rememberCoroutineScope()
    var savingPlot by remember { mutableStateOf(false) }
    var plotSaveFailed by remember { mutableStateOf(false) }
    var qrPlotCode by remember { mutableStateOf<String?>(null) }
    var qrAreaSnapshot by remember { mutableStateOf<FieldAreaResult?>(null) }

    val validation = remember(polygonPoints, lang) { GeoMath.validatePolygon(polygonPoints, lang) }
    val areaResult = remember(polygonPoints, prefs.bighaType, prefs.customBighaSqm) {
        GeoMath.computeFieldArea(polygonPoints, prefs.bighaType, prefs.customBighaSqm)
    }

    // GPS corners are local measurements and never the reference town or a rounded forecast coordinate.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var pendingFix by remember { mutableStateOf<String?>(null) }
    var singleFix by remember { mutableStateOf(false) }
    val precisionPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grant ->
        if (grant[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            if (pendingFix == "walk") walkRecordMode = true else if (pendingFix == "corner") singleFix = true
        } else vm.showToast(if (en) "Precise GPS not granted. Import your own GeoJSON or use a manual area calculator." else "सटीक GPS अनुमति नहीं मिली। अपना GeoJSON आयात करें या मैनुअल गणना लें।")
        pendingFix = null
    }
    fun requestLocalMeasurement(action: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (action == "walk") walkRecordMode = true else singleFix = true
        } else {
            pendingFix = action
            precisionPermission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }
    LaunchedEffect(coords) {
        if (!measureMode || !localAnchor) center = coords
        if (onlineOptIn) panOffset = Offset.Zero
    }
    // The persisted opt-in is separate from a temporary private measurement mode.
    // Do not erase it during hydration, a measurement, or while a town has not been chosen.
    LaunchedEffect(onlineAvailable, onlineOptIn) {
        if (onlineOptIn && onlineAvailable && zoom > PublicMapViewport.MAX_ZOOM) {
            zoom = PublicMapViewport.MAX_ZOOM
            panOffset = Offset.Zero
        }
    }
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onlineOptIn = FarmPublicMapConsent.enabled(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(tileRequests, tileRetry, lifecycle) {
        // Cancel previous viewport requests on pan/zoom, screen exit or app background.
        tileImages.keys.toList().filterNot(tileRequests::contains).forEach { tileImages.remove(it) }
        if (tileRequests.isEmpty()) { tileLoading = false; return@LaunchedEffect }
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(200) // don't download intermediate gesture positions
            tileLoading = true
            try {
                coroutineScope {
                    repeat(2) { worker ->
                        launch {
                            for (i in worker until tileRequests.size step 2) {
                                val tile = tileRequests[i]
                                if (!tileImages.containsKey(tile)) {
                                    PublicMapLoader.load(context, tile)?.let { tileImages[tile] = it }
                                }
                            }
                        }
                    }
                }
            } finally { tileLoading = false }
        }
    }
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) { walkRecordMode = false; singleFix = false } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(measureMode, walkRecordMode, singleFix, lifecycle) {
        if (!measureMode || (!walkRecordMode && !singleFix)) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            do {
                val fix = FarmForegroundLocation.current(context, precise = true)
                if (fix != null && fix.hasAccuracy() && fix.accuracy <= 25f && GeoMath.isValidCoordinate(fix.latitude, fix.longitude)) {
                    val next = GeoPoint(fix.latitude, fix.longitude)
                    val last = polygonPoints.lastOrNull()
                    if (last == null) { center = next; panOffset = Offset.Zero; zoom = max(zoom, 16); localAnchor = true }
                    if (last == null || GeoMath.distanceMeters(last, next) >= 3.0) polygonPoints = polygonPoints + next
                } else if (singleFix) vm.showToast(if (en) "No accurate recent fix. Retry outdoors or import your boundary." else "सही GPS नहीं मिला। खुले में प्रयास या सीमा आयात करें।")
                singleFix = false
                if (walkRecordMode) delay(5_000L)
            } while (walkRecordMode && isActive)
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Advanced Farm Map" else "एडवांस खेत नक्शा",
                onBack = onBack,
                right = {
                    IconButton(onClick = { showRegionSheet = true }) {
                        Icon(Icons.Default.LocationCity, contentDescription = "District Picker", tint = c.primary)
                    }
                    IconButton(onClick = {
                        onRequestGps()
                        center = coords
                        panOffset = Offset.Zero
                    }) {
                        Icon(Icons.Default.MyLocation, contentDescription = if (en) "Select nearby public town" else "निकटतम सार्वजनिक नगर चुनें", tint = c.primary)
                    }
                }
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = if (en) "Search offline districts…" else "ऑफ़लाइन ज़िला खोजें…",
                onSubmit = { if (!vm.searchLocation(searchQuery)) showRegionSheet = true }
            )
            Text(
                if (en) "Online map: public area only (OpenStreetMap). Private field measurements stay offline."
                else "ऑनलाइन नक्शा: केवल सार्वजनिक इलाका (OpenStreetMap)। निजी खेत की माप ऑफ़लाइन।",
                color = c.textMuted, fontSize = 11.sp
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChipPill(
                        text = when {
                            onlineActive -> if (en) "Online map on" else "ऑनलाइन चालू"
                            onlineOptIn && publicTown == null -> if (en) "Choose town for map" else "नक्शे के लिए नगर"
                            else -> if (en) "Show online map" else "ऑनलाइन नक्शा"
                        },
                        selected = onlineActive,
                        icon = Icons.Default.Map,
                        onClick = {
                            when {
                                onlineActive -> {
                                    FarmPublicMapConsent.setEnabled(context, false)
                                    onlineOptIn = false
                                }
                                measureMode || localAnchor || polygonPoints.isNotEmpty() -> vm.showToast(if (en) "Private field measurement stays offline." else "निजी खेत माप ऑफ़लाइन रहती है।")
                                publicTown == null || onlineAvailable -> {
                                    // The disclosure immediately above this button describes the public viewport.
                                    FarmPublicMapConsent.setEnabled(context, true)
                                    onlineOptIn = true
                                    panOffset = Offset.Zero
                                    zoom = zoom.coerceAtMost(PublicMapViewport.MAX_ZOOM)
                                    if (publicTown == null) showRegionSheet = true
                                    else center = GeoPoint(publicTown.lat, publicTown.lng)
                                }
                                else -> vm.showToast(if (en) "Finish the private measurement first; reopen the map for online viewing." else "निजी माप पहले पूरी करें; ऑनलाइन नक्शे के लिए पेज फिर खोलें।")
                            }
                        },
                        modifier = Modifier.testTag("map_online_toggle")
                    )
                }
                item {
                    FilterChipPill(
                        text = if (en) "Layers (${if (en) mapStyle.labelEn else mapStyle.labelHi})" else "लेयर्स (${mapStyle.labelHi})",
                        selected = true,
                        icon = Icons.Default.Layers,
                        onClick = { showLayersSheet = true },
                        modifier = Modifier.testTag("map_layers_button")
                    )
                }
                item {
                    FilterChipPill(
                        text = if (en) "Measure Plot" else "खेत नापें",
                        selected = measureMode,
                        icon = Icons.Default.Straighten,
                        onClick = { measureMode = !measureMode }
                    )
                }
                item {
                    FilterChipPill(
                        text = "GeoJSON",
                        selected = false,
                        icon = Icons.Default.Code,
                        onClick = {
                            if (polygonPoints.size >= 3) {
                                geoJsonInput = GeoMath.exportGeoJson(savePlotName.ifBlank { "MyFarm" }, savePlotCrop, polygonPoints)
                            }
                            showGeoJsonDialog = true
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Map Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .background(if (mapStyle == MapStyleMode.DARK || (mapStyle == MapStyleMode.NORMAL && c.isDark)) Color(0xFF0E1B16) else Color(0xFFE5EFE9))
                .onSizeChanged { mapSize = it }
                .pointerInput(measureMode, onlineActive, zoom, center) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        panOffset += pan
                        if (gestureZoom > 1.35f && zoom < (if (onlineActive) PublicMapViewport.MAX_ZOOM else 18)) {
                            zoom += 1; panOffset = Offset.Zero
                        } else if (gestureZoom < 0.7f && zoom > 5) {
                            zoom -= 1; panOffset = Offset.Zero
                        }
                    }
                }
                .pointerInput(measureMode, localAnchor, zoom, center, panOffset, mapSize) {
                    detectTapGestures { tap ->
                        if (measureMode && localAnchor) {
                            val cw = latLngToWorld(center.lat, center.lng, zoom)
                            val wx = cw.first - mapSize.width / 2.0 - panOffset.x + tap.x
                            val wy = cw.second - mapSize.height / 2.0 - panOffset.y + tap.y
                            polygonPoints = polygonPoints + worldToLatLng(wx, wy, zoom)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridStep = 48.dp.toPx()
                val gridColor = if (mapStyle == MapStyleMode.DARK || (mapStyle == MapStyleMode.NORMAL && c.isDark)) Color(0xFF1D3A30) else Color(0xFFD2E1D8)
                var gx = (panOffset.x % gridStep)
                while (gx < size.width) { drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f); gx += gridStep }
                var gy = (panOffset.y % gridStep)
                while (gy < size.height) { drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f); gy += gridStep }

                val cw = latLngToWorld(visibleCenter.lat, visibleCenter.lng, zoom)
                val ox = cw.first - size.width / 2.0 - panOffset.x
                val oy = cw.second - size.height / 2.0 - panOffset.y

                // Paint only tiles matching the current public viewport. Old/failed tiles remain an honest grid.
                if (onlineActive) tileRequests.forEach { tile ->
                    tileImages[tile]?.let { bitmap ->
                        drawImage(
                            image = bitmap,
                            dstOffset = IntOffset((tile.x * 256.0 - ox).roundToInt(), (tile.y * 256.0 - oy).roundToInt()),
                            dstSize = IntSize(256, 256)
                        )
                    }
                }
                fun toScreen(pt: GeoPoint): Offset {
                    val w = latLngToWorld(pt.lat, pt.lng, zoom)
                    return Offset((w.first - ox).toFloat(), (w.second - oy).toFloat())
                }

                // 3-category pest radar markers (strictly fuzzed coordinates only — never private exact farms!)
                if (showPestMarkers) {
                    radarReports.filter { it.approxLat != null && it.approxLng != null }.forEach { rep ->
                        val p = toScreen(GeoPoint(rep.approxLat!!, rep.approxLng!!))
                        val col = when (rep.category) {
                            PestReportCategory.VERIFIED_OFFICIAL -> Color(0xFF00875A)
                            PestReportCategory.UNVERIFIED_FARMER -> Color(0xFFD97706)
                            PestReportCategory.WEATHER_RISK -> Color(0xFF0284C7)
                        }
                        drawCircle(col.copy(alpha = 0.25f), radius = 26f, center = p)
                        drawCircle(col, radius = 9f, center = p)
                        drawCircle(Color.White, radius = 3.5f, center = p)
                    }
                }

                // A selected public town is a regional centre, never the user's exact GPS position.
                if (selectedTown != null) {
                    val publicCentre = toScreen(coords)
                    drawCircle(Color(0xFF5F8FDA), radius = 12f, center = publicCentre, style = Stroke(width = 2f))
                }

                // Measurement polygon
                if (polygonPoints.isNotEmpty()) {
                    val screenPts = polygonPoints.map(::toScreen)
                    val polyColor = if (validation.isSelfIntersecting) Color(0xFFDC2626) else Color(0xFF00875A)
                    val path = Path().apply {
                        moveTo(screenPts.first().x, screenPts.first().y)
                        for (i in 1 until screenPts.size) lineTo(screenPts[i].x, screenPts[i].y)
                        if (screenPts.size >= 3) close()
                    }
                    if (screenPts.size >= 3) drawPath(path, color = polyColor.copy(alpha = 0.25f))
                    drawPath(path, color = polyColor, style = Stroke(width = 4f))
                    screenPts.forEach { pt ->
                        drawCircle(Color.White, radius = 10f, center = pt)
                        drawCircle(polyColor, radius = 6.5f, center = pt)
                    }
                }
            }

            // Top status badge
            Column(modifier = Modifier.align(Alignment.TopStart).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surface.copy(alpha = 0.93f))
                        .border(1.dp, c.border, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = buildString {
                            append(if (measureMode) "${polygonPoints.size} pts" else locationName.ifBlank { if (en) "No town selected" else "नगर नहीं चुना" })
                            append(" · z$zoom")
                            accuracyM?.let { append(" · ±${it.roundToInt()}m") }
                        },
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.text
                    )
                }
            }

            // Zoom, compass, GPS-corner controls
            Column(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MapCtrlBtn(Icons.Default.Explore, "North / Reset") { panOffset = Offset.Zero }
                MapCtrlBtn(Icons.Default.Add, "Zoom in") { if (zoom < (if (onlineActive) PublicMapViewport.MAX_ZOOM else 18)) { zoom++; panOffset = Offset.Zero } }
                MapCtrlBtn(Icons.Default.Remove, "Zoom out") { if (zoom > 5) { zoom--; panOffset = Offset.Zero } }
                if (measureMode) {
                    MapCtrlBtn(Icons.Default.AddLocationAlt, if (en) "Add local GPS corner" else "GPS से कोना जोड़ें") { requestLocalMeasurement("corner") }
                }
            }

            if (onlineActive) {
                val loaded = tileRequests.count { tileImages.containsKey(it) }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).background(c.surface, RoundedCornerShape(6.dp)).padding(5.dp)) {
                    Text(if (en) "© OpenStreetMap contributors" else "© OpenStreetMap contributors",
                        modifier = Modifier.clickable { IntentHelper.openUrl(context, "https://www.openstreetmap.org/copyright") },
                        color = c.text, fontSize = 11.sp)
                    if (loaded != tileRequests.size || loaded == 0) {
                        Text(
                            if (tileLoading) { if (en) "Loading map…" else "नक्शा लोड हो रहा है…" }
                            else { if (en) "Map partly/unavailable · Tap to retry" else "नक्शा उपलब्ध नहीं/अधूरा · फिर कोशिश करें" },
                            modifier = Modifier.clickable(enabled = !tileLoading) { tileRetry++ },
                            color = c.textMuted, fontSize = 10.sp
                        )
                    }
                }
            } else Text(text = if (en) "Offline field sketch · not a survey" else "ऑफ़लाइन खेत रेखाचित्र · सर्वेक्षण नहीं",
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).background(c.surface, RoundedCornerShape(6.dp)).padding(5.dp),
                color = c.text, fontSize = 10.sp)
        }

        // Bottom control card
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (measureMode) {
                RaCard(padding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${areaResult.bigha} ${if (en) "Bigha" else "बीघा"} · ${areaResult.acre} ${if (en) "Acre" else "एकड़"}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.primary)
                            Text("${areaResult.hectare} ha · ${areaResult.sqm} m² · ${if (en) "Perimeter" else "परिमाप"}: ${areaResult.perimeterM} m", fontSize = 11.sp, color = c.textMuted)
                            Text(if (walkRecordMode) (if (en) "GPS recording · visible screen only" else "GPS चालू · सिर्फ़ खुले पेज पर") else (if (en) "Record local GPS corners or import your boundary. Approximate, not a survey." else "स्थानीय GPS कोने रिकॉर्ड करें या सीमा आयात करें। माप अनुमानित है।"), color = c.textMuted, fontSize = 11.sp)
                            if (polygonPoints.isNotEmpty() && (!validation.isValid || validation.hasDuplicates)) {
                                Text(validation.message, fontSize = 11.sp, color = if (validation.isSelfIntersecting) c.error else c.warning, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row {
                            IconButton(onClick = { if (walkRecordMode) walkRecordMode = false else requestLocalMeasurement("walk") }) {
                                Icon(
                                    Icons.Default.DirectionsWalk,
                                    contentDescription = if (walkRecordMode) "Stop foreground GPS" else "Record local corners while this screen is open",
                                    tint = if (walkRecordMode) c.primary else c.textMuted
                                )
                            }
                            IconButton(onClick = { if (polygonPoints.isNotEmpty()) polygonPoints = polygonPoints.dropLast(1) }, enabled = polygonPoints.isNotEmpty()) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo", tint = c.text2)
                            }
                            IconButton(onClick = { polygonPoints = emptyList(); walkRecordMode = false }, enabled = polygonPoints.isNotEmpty()) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = c.error)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AgriData.BIGHA_PRESETS) { preset ->
                            FilterChipPill(preset.label, prefs.bighaType == preset.id, { vm.setBighaConfig(preset.id, prefs.customBighaSqm) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            text = if (en) "Save & Plot QR" else "सेव व Plot QR",
                            icon = Icons.Default.QrCode,
                            compact = true,
                            enabled = validation.isValid,
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.weight(1f).testTag("save_plot_qr_button")
                        )
                        PrimaryButton(
                            text = if (en) "NPK Calc" else "खाद गणना",
                            icon = Icons.Default.Calculate,
                            variant = ButtonVariant.SOFT,
                            compact = true,
                            enabled = areaResult.bigha > 0,
                            onClick = { onUseAreaInCalc(areaResult.sqm / 4046.8564) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                RaCard(padding = 10.dp) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MapLegendDot(Color(0xFF00875A), if (en) "Field" else "खेत")
                            MapLegendDot(Color(0xFFD97706), if (en) "Farmer" else "असत्यापित")
                            MapLegendDot(Color(0xFF0284C7), if (en) "Risk" else "जोखिम")
                        }
                        PrimaryButton(
                            text = if (en) "Measure" else "नापें",
                            icon = Icons.Default.Straighten,
                            compact = true,
                            onClick = { measureMode = true; zoom = max(zoom, 16) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // Visual Layers Sheet
    if (showLayersSheet) {
        ModalBottomSheet(onDismissRequest = { showLayersSheet = false }, containerColor = c.surface) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text(if (en) "Map Layers & Data Sources" else "मैप लेयर्स व स्रोत", style = MaterialTheme.typography.titleMedium, color = c.text) }
                item {
                    val rows = MapStyleMode.entries.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowModes ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowModes.forEach { m ->
                                    val selected = mapStyle == m
                                    Surface(
                                        onClick = { mapStyle = m },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) c.greenTint else c.surface2,
                                        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.primary else c.border),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                when (m) {
                                                    MapStyleMode.DARK -> Icons.Default.DarkMode
                                                    else -> Icons.Default.Map
                                                },
                                                contentDescription = null, tint = if (selected) c.primary else c.text2
                                            )
                                            Text(if (en) m.labelEn else m.labelHi, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChipPill(if (en) "Pest Overlay" else "कीट/रोग मार्कर", showPestMarkers, { showPestMarkers = !showPestMarkers })
                    }
                }
                item {
                    Text(if (en) "Custom Regional Bigha (m²)" else "कस्टम बीघा मान (m²)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customBighaText,
                            onValueChange = { customBighaText = it },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val sqm = customBighaText.toDoubleOrNull() ?: 2529.285
                            vm.setBighaConfig("custom", sqm)
                            vm.showToast(if (en) "Custom bigha saved" else "कस्टम बीघा सेव हुआ")
                        }) { Text(if (en) "Apply" else "लागू करें") }
                    }
                }
                item { Text(if (en) "Official Government & Satellite Portals" else "आधिकारिक सरकारी व उपग्रह पोर्टल", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text) }
                items(AgriData.MAP_GOV_LINKS) { (title, sub, url) ->
                    RaCard(onClick = { IntentHelper.openUrl(context, url) }, padding = 10.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.text)
                                Text(sub, fontSize = 11.sp, color = c.text2)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open", tint = c.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showRegionSheet) {
        ModalBottomSheet(onDismissRequest = { showRegionSheet = false }, containerColor = c.surface) {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item { Text(if (en) "Manual District / Village" else "मैनुअल ज़िला / गाँव चुनें", style = MaterialTheme.typography.titleMedium, color = c.text) }
                item { Text(if (en) "District search works offline. Online basemap is optional, and a town forecast requires separate Open-Meteo consent. Field corners and search text stay on your phone." else "ज़िला खोज ऑफ़लाइन है। ऑनलाइन नक्शा वैकल्पिक है और मौसम के लिए अलग अनुमति है। खेत की सीमा और खोज का पाठ फ़ोन पर रहता है।", color = c.textMuted) }

                items(if (searchQuery.trim().length >= 2) FarmForecastCatalog.matches(searchQuery, 80) else FarmForecastCatalog.places.sortedByDescending { it.population }.take(80), key = { it.publicId }) { preset ->
                    RaCard(onClick = {
                        vm.selectRegionPreset(preset)
                        if (!localAnchor) center = GeoPoint(preset.lat, preset.lng)
                        panOffset = Offset.Zero
                        showRegionSheet = false
                    }, padding = 12.dp) {
                        Text(FarmForecastCatalog.label(preset, lang), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = c.text)
                    }
                }
            }
        }
    }

    if (showGeoJsonDialog) {
        AlertDialog(
            onDismissRequest = { showGeoJsonDialog = false },
            containerColor = c.surface,
            title = { Text("GeoJSON Export / Import") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (en) "Paste valid Polygon GeoJSON to import, or copy your current boundary."
                        else "सीमा आयात करने के लिए मान्य Polygon GeoJSON पेस्ट करें या कॉपी करें।",
                        fontSize = 12.sp, color = c.text2
                    )
                    OutlinedTextField(
                        value = geoJsonInput,
                        onValueChange = { geoJsonInput = it },
                        minLines = 5, maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = GeoMath.importGeoJsonPolygon(geoJsonInput)
                    if (parsed != null) {
                        savePlotName = parsed.first
                        if (parsed.second.isNotBlank()) savePlotCrop = parsed.second
                        polygonPoints = parsed.third
                        center = parsed.third.first()
                        localAnchor = true
                        measureMode = true
                        panOffset = Offset.Zero
                        vm.showToast(if (en) "GeoJSON boundary imported" else "GeoJSON सीमा आयात हुई")
                        showGeoJsonDialog = false
                    } else {
                        vm.showToast(if (en) "Invalid Polygon GeoJSON" else "अमान्य Polygon GeoJSON")
                    }
                }) { Text(if (en) "Import" else "आयात करें") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (geoJsonInput.isNotBlank()) {
                        clipboard.setText(AnnotatedString(geoJsonInput))
                        vm.showToast(if (en) "GeoJSON copied" else "GeoJSON कॉपी हुआ")
                    }
                    showGeoJsonDialog = false
                }) { Text(if (en) "Copy & Close" else "कॉपी करें") }
            }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!savingPlot) showSaveDialog = false },
            containerColor = c.surface,
            title = { Text(if (en) "Save Farm Plot" else "खेत का नाम व विवरण") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = savePlotName, enabled = !savingPlot, onValueChange = { savePlotName = it }, label = { Text(if (en) "Plot Name" else "खेत का नाम") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = savePlotCrop, enabled = !savingPlot, onValueChange = { savePlotCrop = it }, label = { Text(if (en) "Crop" else "फ़सल") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = savePlotSowing, enabled = !savingPlot, onValueChange = { savePlotSowing = it }, label = { Text(if (en) "Sowing Date (YYYY-MM-DD)" else "बुवाई तिथि (वैकल्पिक)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = savePlotNotes, enabled = !savingPlot, onValueChange = { savePlotNotes = it }, label = { Text(if (en) "Notes" else "नोट्स (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth())
                    if (plotSaveFailed) Text(if (en) "Not saved. Retry." else "सेव नहीं हुआ। फिर कोशिश करें।", color = c.error)
                    Text("${areaResult.bigha} बीघा · ${areaResult.acre} एकड़ · ${areaResult.perimeterM} m", fontSize = 12.sp, color = c.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!savingPlot) {
                            val points = polygonPoints.toList(); val measured = areaResult
                            val name = savePlotName.trim(); val crop = savePlotCrop.trim().ifBlank { "गेहूँ" }
                            val sowing = savePlotSowing; val notes = savePlotNotes
                            savingPlot = true; plotSaveFailed = false
                            saveScope.launch {
                                try {
                                    val code = vm.savePlotAndFarm(name, crop, sowing, notes, points, measured)
                                    if (code != null) {
                                        qrPlotCode = code; qrAreaSnapshot = measured; showSaveDialog = false
                                    } else plotSaveFailed = true
                                } finally { savingPlot = false }
                            }
                        }
                    },
                    enabled = !savingPlot && validation.isValid,
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary)
                ) { Text(if (savingPlot) { if (en) "Saving…" else "सेव हो रहा है…" } else if (en) "Save & Show QR" else "सेव करें") }
            },
            dismissButton = { TextButton(enabled = !savingPlot, onClick = { showSaveDialog = false }) { Text(if (en) "Cancel" else "रद्द करें") } }
        )
    }

    qrPlotCode?.let { code ->
        val snap = qrAreaSnapshot ?: areaResult
        val qrBitmap = remember(code) { QrCodeUtil.generateQrBitmap("RAMAGRO|$code|$savePlotCrop|${snap.bigha}bigha|${snap.acre}acre", 420) }
        AlertDialog(
            onDismissRequest = { qrPlotCode = null },
            containerColor = c.surface,
            title = { Text(if (en) "Plot QR Saved" else "Plot QR तैयार है") },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (qrBitmap != null) {
                        Image(qrBitmap.asImageBitmap(), contentDescription = "Plot QR Code", modifier = Modifier.size(180.dp).clip(RoundedCornerShape(10.dp)))
                    }
                    Text(code, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = c.primary)
                    Text("${snap.bigha} बीघा · ${snap.acre} एकड़ · परिमाप ${snap.perimeterM} m", fontSize = 12.5.sp, color = c.text2)
                }
            },
            confirmButton = { Button(onClick = { qrPlotCode = null }) { Text(if (en) "Done" else "ठीक है") } }
        )
    }
}

@Composable
private fun MapCtrlBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    val c = AgroTheme.colors
    Surface(onClick = onClick, shape = CircleShape, color = c.surface.copy(alpha = 0.94f), shadowElevation = 2.dp, modifier = Modifier.size(48.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = desc, tint = c.text, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    val c = AgroTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = c.text2, fontWeight = FontWeight.Medium)
    }
}
