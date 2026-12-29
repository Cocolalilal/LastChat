package com.ramagro.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.BottomNavigationBar
import com.ramagro.ai.ui.components.OfflineBanner
import com.ramagro.ai.ui.screens.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.ui.theme.RamAgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper

class FarmToolsActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            RamAgroTheme(themeMode = prefs.themeMode) {
                RamAgroAppRoot(vm = viewModel, onExit = ::finish)
            }
        }
    }
}

@Composable
private fun RamAgroAppRoot(vm: MainViewModel, onExit: () -> Unit) {
    val context = LocalContext.current
    val c = AgroTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val lang = prefs.lang
    val en = lang == "en"

    val farms by vm.farms.collectAsStateWithLifecycle()
    val reports by vm.reports.collectAsStateWithLifecycle()
    val plots by vm.plots.collectAsStateWithLifecycle()
    val tokens by vm.tokens.collectAsStateWithLifecycle()
    val calcs by vm.calculations.collectAsStateWithLifecycle()
    val locationName by vm.locationName.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val radarReports by vm.radarReports.collectAsStateWithLifecycle()
    val unreadCount by vm.unreadCount.collectAsStateWithLifecycle()
    val speakingId by vm.speakingId.collectAsStateWithLifecycle()
    val activeReport by vm.activeReport.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()

    val backStack = rememberSaveable(saver = listSaver<SnapshotStateList<String>, String>(
        save = { it.toList().takeLast(64) },
        restore = { mutableStateListOf<String>().apply { addAll(FarmDestinations.restore(it)) } }
    )) { mutableStateListOf("home") }
    val currentRoute = backStack.lastOrNull() ?: "home"

    fun navigate(route: String) {
        if (route !in FarmDestinations.pages) return
        if (route == "home") {
            backStack.clear()
            backStack.add("home")
        } else if (currentRoute != route) {
            backStack.add(route)
        }
    }

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            backStack[0] = "home"
        }
    }

    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val locationPage = if (prefs.onboarded) currentRoute else "onboarding"
    val latestLocationPage by rememberUpdatedState(locationPage)
    var locationJob by remember { mutableStateOf<Job?>(null) }
    var permissionPage by remember { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycle, locationPage) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { locationJob?.cancel(); vm.stopForecastScreen() }
        }
        lifecycle.addObserver(observer)
        onDispose {
            locationJob?.cancel()
            vm.stopForecastScreen()
            permissionPage = null
            lifecycle.removeObserver(observer)
        }
    }
    fun fetchGpsLocation(page: String) {
        if (page != latestLocationPage || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        locationJob?.cancel()
        locationJob = scope.launch {
            val fix = FarmForegroundLocation.current(context)
            if (page != latestLocationPage || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@launch
            if (fix == null) vm.showToast(if (en) "Location unavailable. Choose a district instead." else "स्थान उपलब्ध नहीं है। ज़िला चुनें।")
            else vm.updateCoords(fix.latitude, fix.longitude, if (fix.hasAccuracy()) fix.accuracy else null)
        }
    }
    val gpsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        val page = permissionPage
        permissionPage = null
        if (page != null && page == latestLocationPage && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            if (allowed) fetchGpsLocation(page) else vm.showToast(if (en) "Location not shared. Choose a district instead." else "स्थान साझा नहीं किया गया। ज़िला चुनें।")
        }
    }
    fun requestGps() {
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchGpsLocation(locationPage)
        } else if (permissionPage == null) {
            permissionPage = locationPage
            gpsPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val homePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            FarmPhotoGrants.retain(context, uri.toString())
            vm.scanMode = "disease"
            vm.scanInitialImage = uri.toString()
            navigate("scanner")
        }
    }

    if (!prefs.onboarded) {
        Surface(modifier = Modifier.fillMaxSize(), color = c.bg) {
            Box(modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars)) {
                OnboardingScreen(
                    lang = lang,
                    initialName = prefs.farmerName,
                    onSetLang = { vm.setLang(it) },
                    onSaveName = { vm.saveFarmerName(it) },
                    onRequestLocation = { requestGps() },
                    onComplete = { vm.completeOnboarding() }
                )
            }
        }
        return
    }

    // Handle Android back button for sub-screens
    BackHandler(enabled = currentRoute != "home") {
        goBack()
    }

    val consent by vm.forecastConsent.collectAsStateWithLifecycle()
    consent?.let { index ->
        FarmForecastCatalog.at(index)?.let { place ->
            AlertDialog(onDismissRequest = vm::dismissForecast,
                title = { Text(if (en) "Get a forecast for ${place.village}?" else "${place.village} का पूर्वानुमान लें?") },
                text = { Text(if (en) "Open-Meteo will receive this listed town’s public reference coordinates only. Your device location, farm boundaries and photos stay on this phone. No other weather service is contacted." else "Open-Meteo को केवल इस सूचीबद्ध जगह के सार्वजनिक निर्देशांक मिलेंगे। आपके फ़ोन की लोकेशन, खेत की सीमा और फ़ोटो फ़ोन पर ही रहेंगे। दूसरी मौसम सेवा को नहीं भेजा जाएगा।") },
                confirmButton = { TextButton(onClick = {
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) vm.confirmCityForecast(index) else vm.dismissForecast()
                }) { Text(if (en) "Get town forecast" else "कस्बे का मौसम लें") } },
                dismissButton = { TextButton(onClick = vm::dismissForecast) { Text(if (en) "Keep offline" else "ऑफ़लाइन रखें") } })
        }
    }

    val showBottomBar = currentRoute != "scanner"
    // Only animate the new content; the previous route (including its camera) leaves immediately.
    val enter = remember(currentRoute) { Animatable(0f) }
    LaunchedEffect(enter) { enter.animateTo(1f, tween(170)) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = c.bg,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            if (showBottomBar) {
                BottomNavigationBar(
                    currentRoute = currentRoute,
                    lang = lang,
                    onNavigate = { navigate(it) },
                    onScan = {
                        vm.scanMode = "disease"
                        vm.scanInitialImage = ""
                        navigate("scanner")
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isOnline && currentRoute != "scanner") {
                    OfflineBanner(lang = lang)
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth().testTag("farm_route_$currentRoute").graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 5.dp.toPx()
                }) {
                    when (currentRoute) {
                        "home" -> HomeScreen(
                            lang = lang,
                            farmerName = prefs.farmerName,
                            locationName = locationName,
                            weather = weather,
                            savedFarms = farms,
                            radarReports = radarReports,
                            mandiItems = vm.mandiItems,
                            articles = vm.articles,
                            unreadCount = unreadCount,
                            nimKeySet = false,
                            speakingId = speakingId,
                            onToggleLang = { vm.toggleLang() },
                            onExit = onExit,
                            onRefreshWeather = { vm.refreshWeather(true, force = true) },
                            onToggleSpeak = { id, text -> vm.toggleSpeak(id, text) },
                            onNavigate = { navigate(it) },
                            onOpenScanner = { mode ->
                                vm.scanMode = mode
                                vm.scanInitialImage = ""
                                navigate("scanner")
                            },
                            onUploadPhoto = {
                                homePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onOpenMapMeasure = {
                                vm.mapStartMeasure = true
                                navigate("map")
                            },
                            onOpenMandi = {
                                vm.bazaarInitialTab = 0
                                navigate("bazaar")
                            },
                            onOpenGpt = { q ->
                                vm.initialGptQuestion = q
                                navigate("agrigpt")
                            },
                            onOpenArticle = { id ->
                                vm.initialArticleId = id
                                navigate("articles")
                            }
                        )

                        "weather" -> WeatherScreen(
                            vm = vm,
                            lang = lang,
                            locationName = locationName,
                            weather = weather,
                            dailyAlert = prefs.weatherAlert,
                            speakingId = speakingId,
                            onBack = { goBack() },
                            onSearchLocation = { vm.searchLocation(it) },
                            onToggleAlert = { vm.toggleWeatherAlert() },
                            onToggleSpeak = { id, text -> vm.toggleSpeak(id, text) }
                        )

                        "scanner" -> ScannerScreen(
                            lang = lang,
                            initialMode = vm.scanMode,
                            initialImagePath = vm.scanInitialImage,
                            nimKeySet = false,
                            onClose = { goBack() },
                            onOpenReports = { navigate("reports") },
                            onAnalyze = { mode, crop, part, imgPath ->
                                vm.analyzeAndSaveScan(mode, crop, part, imgPath)
                                backStack.removeLastOrNull()
                                navigate("report")
                            },
                            onShowToast = { vm.showToast(it) }
                        )

                        "report" -> ReportScreen(
                            lang = lang,
                            report = activeReport,
                            speakingId = speakingId,
                            onBack = { goBack() },
                            onSave = { vm.saveReport(it) },
                            onAskGpt = { q ->
                                vm.initialGptQuestion = q
                                navigate("agrigpt")
                            },
                            onScanAgain = { mode ->
                                vm.scanMode = mode
                                vm.scanInitialImage = ""
                                navigate("scanner")
                            },
                            onToggleSpeak = { id, text -> vm.toggleSpeak(id, text) },
                            onReportToRadar = { rep ->
                                vm.radarPrefillCrop = rep.crop
                                vm.radarPrefillSymptoms = rep.diseaseName
                                vm.radarPrefillPhoto = rep.imagePath
                                vm.radarOpenSubmitForm = true
                                navigate("radar")
                            }
                        )

                        "reports" -> ReportsScreen(
                            lang = lang,
                            reports = reports,
                            plots = plots,
                            calcs = calcs,
                            tokens = tokens,
                            onOpenReport = { rep ->
                                vm.openReport(rep)
                                navigate("report")
                            },
                            onDeleteReport = { vm.deleteReport(it) }
                        )

                        "farms" -> MyFarmsScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() },
                            onOpenMapMeasure = {
                                vm.mapStartMeasure = true
                                navigate("map")
                            },
                            onOpenCalculatorWithArea = { area ->
                                vm.calcInitialArea = area
                                navigate("calculator")
                            }
                        )

                        "map" -> LiveMapScreen(
                            vm = vm,
                            lang = lang,
                            startMeasure = vm.mapStartMeasure,
                            onBack = {
                                vm.mapStartMeasure = false
                                goBack()
                            },
                            onRequestGps = { requestGps() },
                            onUseAreaInCalc = { area ->
                                vm.calcInitialArea = area
                                vm.mapStartMeasure = false
                                navigate("calculator")
                            }
                        )

                        "radar" -> PestRadarScreen(
                            vm = vm,
                            lang = lang,
                            prefillCrop = vm.radarPrefillCrop,
                            prefillSymptoms = vm.radarPrefillSymptoms,
                            prefillPhoto = vm.radarPrefillPhoto,
                            openSubmitInitially = vm.radarOpenSubmitForm,
                            onBack = {
                                vm.radarOpenSubmitForm = false
                                goBack()
                            },
                            onOpenMap = { navigate("map") }
                        )

                        "calculator" -> CalculatorScreen(
                            vm = vm,
                            lang = lang,
                            initialArea = vm.calcInitialArea,
                            onBack = { goBack() },
                            onGenerateToken = { prefill ->
                                vm.tokenPrefill = prefill
                                navigate("token")
                            }
                        )

                        "graincalc" -> GrainCalcScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() }
                        )

                        "token" -> TokenScreen(
                            vm = vm,
                            lang = lang,
                            prefill = vm.tokenPrefill,
                            onBack = { goBack() }
                        )

                        "bazaar" -> MarketStoreScreen(
                            vm = vm,
                            lang = lang,
                            initialTab = vm.bazaarInitialTab,
                            onBack = { goBack() }
                        )

                        "natural" -> NaturalFarmingScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() }
                        )

                        "community" -> CommunityScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() }
                        )

                        "agrigpt" -> AgriGptScreen(
                            vm = vm,
                            lang = lang,
                            initialQuestion = vm.initialGptQuestion,
                            onBack = { goBack() }
                        )

                        "dealers" -> DealersScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "schemes" -> SchemesScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "articles" -> ArticlesScreen(
                            vm = vm,
                            lang = lang,
                            initialArticleId = vm.initialArticleId,
                            onBack = { goBack() }
                        )
                        "profile" -> ProfileScreen(vm = vm, lang = lang, onNavigate = { navigate(it) })
                        "notifications" -> NotificationsScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "search" -> GlobalSearchScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() },
                            onNavigate = { navigate(it) }
                        )
                        "services" -> AllServicesScreen(
                            lang = lang,
                            onBack = { goBack() },
                            onNavigate = { navigate(it) }
                        )
                    }
                }
            }

            // Floating Bazaar cart inquiry bar
            val totalItems = cart.values.sum()
            val totalPrice = cart.entries.sumOf { (id, qty) ->
                (vm.products.firstOrNull { it.id == id }?.price ?: 0) * qty
            }
            if (currentRoute == "bazaar" && totalItems > 0) {
                Surface(
                    onClick = {
                        val lines = cart.entries.mapNotNull { (id, qty) ->
                            vm.products.firstOrNull { it.id == id }?.let { "• ${it.name} × $qty (₹${it.price * qty})" }
                        }
                        IntentHelper.shareWhatsApp(
                            context,
                            "Ram Agro AI — उत्पाद पूछताछ सूची\n${lines.joinToString("\n")}\nकुल अनुमानित राशि: ₹${GeoMath.formatInr(totalPrice)}"
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = c.primary,
                    contentColor = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(19.dp))
                            Text(
                                text = "$totalItems ${if (en) "items" else "उत्पाद"} · ₹${GeoMath.formatInr(totalPrice)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = if (en) "Share inquiry →" else "पूछताछ साझा करें →",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Toast overlay
            AnimatedVisibility(
                visible = toast.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (currentRoute == "bazaar" && totalItems > 0) 76.dp else 18.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xE6111827))
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(toast, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
