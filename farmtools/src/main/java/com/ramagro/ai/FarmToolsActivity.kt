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
import androidx.lifecycle.repeatOnLifecycle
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
                RamAgroAppRoot(vm = viewModel, onExit = ::finish, initialRoute = FarmChatDestination.fromRoute(intent.getStringExtra(FarmChatDestination.EXTRA_ROUTE))?.route ?: FarmEntry.parse(intent.getStringExtra(FarmEntry.EXTRA)).route)
            }
        }
    }
}

@Composable
private fun RamAgroAppRoot(vm: MainViewModel, onExit: () -> Unit, initialRoute: String) {
    val context = LocalContext.current
    val c = AgroTheme.colors
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val lang = prefs.lang
    val en = lang == "en"

    val farms by vm.farms.collectAsStateWithLifecycle()
    val diary by vm.diary.collectAsStateWithLifecycle()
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
    val toast by vm.toast.collectAsStateWithLifecycle()
    val hostAskAvailable = remember(context) { hasFarmAskHost(context) }
    var showFarmAsk by remember { mutableStateOf(false) }
    val askCallback: (() -> Unit)? = if (hostAskAvailable) ({ showFarmAsk = true }) else null

    val backStack = rememberSaveable(saver = listSaver<SnapshotStateList<String>, String>(
        save = { it.toList().takeLast(64) },
        restore = { mutableStateListOf<String>().apply { addAll(FarmDestinations.restore(it)) } }
    )) { mutableStateListOf<String>().apply { addAll(FarmDestinations.restore(listOf(initialRoute))) } }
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
    // A forecast can expire while a farmer keeps this screen open. Re-label it
    // without requesting network/location or running an observer in the background.
    LaunchedEffect(lifecycle, weather.status, weather.cacheExpiresAtMillis, weather.isStale) {
        if (weather.status == com.ramagro.ai.data.model.WeatherLoadStatus.READY &&
            weather.cacheExpiresAtMillis > 0L && !weather.isStale) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                kotlinx.coroutines.delay((weather.cacheExpiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0L))
                vm.markForecastAge()
            }
        }
    }
    val locationPage = if (prefs.onboarded) currentRoute else "onboarding"
    val latestLocationPage by rememberUpdatedState(locationPage)
    var locationJob by remember { mutableStateOf<Job?>(null) }
    var permissionPage by remember { mutableStateOf<String?>(null) }
    var gpsBusy by remember { mutableStateOf(false) }
    DisposableEffect(lifecycle, locationPage) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) vm.markForecastAge()
            if (event == Lifecycle.Event.ON_STOP) { locationJob?.cancel(); gpsBusy = false; vm.stopForecastScreen() }
        }
        lifecycle.addObserver(observer)
        vm.markForecastAge()
        onDispose {
            locationJob?.cancel()
            gpsBusy = false
            vm.stopForecastScreen()
            permissionPage = null
            lifecycle.removeObserver(observer)
        }
    }
    fun fetchGpsLocation(page: String) {
        if (page != latestLocationPage || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) || gpsBusy) return
        locationJob?.cancel()
        gpsBusy = true
        locationJob = scope.launch {
            try {
                val result = FarmForegroundLocation.fix(context)
                if (page != latestLocationPage || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@launch
                when (result) {
                    is FarmForegroundLocation.Result.Fix -> {
                        val fix = result.location
                        if (vm.updateCoords(fix.latitude, fix.longitude, fix.accuracy) && page == "weather")
                            vm.refreshWeather(showFeedback = false, force = false)
                    }
                    is FarmForegroundLocation.Result.Unavailable -> vm.showToast(when (result.reason) {
                        FarmLocationPolicy.Failure.PERMISSION -> if (en) "Location permission denied. Choose a town manually." else "लोकेशन अनुमति नहीं मिली। नगर चुनें।"
                        FarmLocationPolicy.Failure.DISABLED -> if (en) "Android location is off. Enable it in Settings or choose a town." else "Android लोकेशन बंद है। सेटिंग में चालू करें या नगर चुनें।"
                        FarmLocationPolicy.Failure.NO_PROVIDER -> if (en) "No location provider. Choose a town manually." else "लोकेशन प्रदाता नहीं मिला। नगर चुनें।"
                        FarmLocationPolicy.Failure.NO_FIX -> if (en) "No recent location fix. Retry outdoors or choose a town." else "हाल का GPS नहीं मिला। खुले में प्रयास करें या नगर चुनें।"
                    })
                }
            } finally { gpsBusy = false }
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
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) || gpsBusy || permissionPage != null) return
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
                title = { Text(if (en) "Get a forecast for ${FarmForecastCatalog.label(place, lang)}?" else "${FarmForecastCatalog.label(place, lang)} का पूर्वानुमान लें?") },
                text = { Text(if (en) "Open-Meteo receives only the listed public town centre and forecast variables. Your device location, farm boundaries, photos, keys and records stay on your phone. The keyless free service is for personal non-commercial use; results are regional model estimates." else "Open-Meteo को सिर्फ़ इस सार्वजनिक नगर के निर्देशांक और मौसम के प्रकार मिलेंगे। फ़ोन की लोकेशन, खेत की सीमा, फ़ोटो, key और रिकॉर्ड फ़ोन पर रहेंगे। मुफ़्त निजी उपयोग; क्षेत्रीय मॉडल अनुमान।") },
                confirmButton = { TextButton(onClick = {
                    if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) vm.confirmCityForecast(index) else vm.dismissForecast()
                }, modifier = Modifier.testTag("farm_forecast_confirm")) { Text(if (en) "Get town forecast" else "कस्बे का मौसम लें") } },
                dismissButton = { TextButton(onClick = vm::dismissForecast, modifier = Modifier.testTag("farm_forecast_dismiss")) { Text(if (en) "Keep offline" else "ऑफ़लाइन रखें") } })
        }
    }

    if (showFarmAsk && hostAskAvailable) {
        FarmAskAiReview(lang,
            weather = FarmAskDraft.weatherSummary(weather, locationName),
            observation = FarmAskDraft.observationSummary(activeReport ?: reports.firstOrNull()),
            farms = FarmAskDraft.farmsSummary(farms),
            diary = FarmAskDraft.diarySummary(diary),
            onDismiss = { showFarmAsk = false },
            onOpenDraft = { exact ->
                if (FarmAskDraftContract.validDraft(exact) && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    runCatching { context.startActivity(farmAskHostIntent(context).putExtra(FarmAskDraftContract.EXTRA_TEXT, exact)) }
                        .onSuccess { showFarmAsk = false; onExit() }
                        .onFailure { vm.showToast(if (en) "LastChat draft could not open. Retry." else "LastChat ड्राफ्ट नहीं खुला। दोबारा प्रयास करें।") }
                }
            })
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
                            onOpenMandi = { IntentHelper.openUrl(context, "https://enam.gov.in/dashboard/agmarknet") },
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
                            onRequestGps = { requestGps() },
                            gpsBusy = gpsBusy,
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
                            onShowToast = { vm.showToast(it) },
                            onVisionDraft = if (hostAskAvailable) ({ staged, prompt ->
                                if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) false else runCatching {
                                    context.startActivity(farmAskHostIntent(context).apply {
                                        action = FarmVisionContract.ACTION
                                        putExtra(FarmAskDraftContract.EXTRA_TEXT, prompt)
                                        putExtra(FarmVisionContract.EXTRA_PHOTO, android.net.Uri.fromFile(staged).toString())
                                    })
                                    onExit()
                                    true
                                }.getOrDefault(false)
                            }) else null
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

                        "calendar" -> FarmCalendarScreen(
                            farms = farms, lang = lang, onBack = { goBack() }, onManage = { navigate("farms") }
                        )

                        "farms", "diary" -> MyFarmsScreen(
                            vm = vm,
                            lang = lang,
                            onBack = { goBack() },
                            startOnDiary = currentRoute == "diary",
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
                            onBack = { goBack() },
                            onAskAi = askCallback
                        )

                        "schemes" -> SchemesScreen(vm = vm, lang = lang, onBack = { goBack() })
                        "articles" -> ArticlesScreen(
                            vm = vm,
                            lang = lang,
                            initialArticleId = vm.initialArticleId,
                            onBack = { goBack() }
                        )
                        "profile" -> ProfileScreen(vm = vm, lang = lang, onNavigate = { navigate(it) }, onBack = { goBack() }, onAskAi = askCallback)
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
                            onNavigate = { navigate(it) },
                            onAskAi = askCallback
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
                    .padding(bottom = 18.dp, start = 20.dp, end = 20.dp)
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
