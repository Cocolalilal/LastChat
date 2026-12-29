package com.ramagro.ai.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ramagro.ai.FarmServices
import com.ramagro.ai.FarmPhotoGrants
import com.ramagro.ai.data.local.*
import com.ramagro.ai.data.model.*
import com.ramagro.ai.FarmForecastCatalog
import com.ramagro.ai.data.repository.AgriRepository
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.util.AlertNotifier
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.TtsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.max
import kotlin.math.roundToInt

class MainViewModel(application: Application, private val saved: androidx.lifecycle.SavedStateHandle) : AndroidViewModel(application) {
    val repo: AgriRepository = FarmServices.get(application)
    val tts = TtsHelper(application)
    private val json = Json { ignoreUnknownKeys = true }

    val prefs: StateFlow<UserPrefs> = repo.prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    val farms: StateFlow<List<FarmEntity>> = repo.farmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diary: StateFlow<List<DiaryEntity>> = repo.diaryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ScanReport>> = repo.reportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPestReports: StateFlow<List<PestRadarReport>> = repo.pestReportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val plots: StateFlow<List<PlotEntity>> = repo.plotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tokens: StateFlow<List<TokenEntity>> = repo.tokensFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calculations: StateFlow<List<CalculationEntity>> = repo.calculationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = repo.unreadCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val chats: StateFlow<List<ChatEntity>> = repo.chatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _coords = MutableStateFlow(GeoPoint(26.9124, 75.7873))
    val coords: StateFlow<GeoPoint> = _coords.asStateFlow()

    private val _gpsAccuracyM = MutableStateFlow<Float?>(null)
    val gpsAccuracyM: StateFlow<Float?> = _gpsAccuracyM.asStateFlow()

    private val _locationName = MutableStateFlow("जयपुर · उदाहरण / Jaipur · example")
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    private var hasPlace = false
    private var pendingWeather: kotlinx.coroutines.Job? = null
    private var pendingSearch: kotlinx.coroutines.Job? = null
    private val _weather = MutableStateFlow(WeatherData(status = WeatherLoadStatus.ERROR, errorMessage = "ज़िला चुनें / Choose a district"))
    val weather: StateFlow<WeatherData> = _weather.asStateFlow()

    private val _isOnline = MutableStateFlow(checkOnline(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // Only locally entered observations and the already-requested forecast can populate radar.
    val radarReports: StateFlow<List<PestRadarReport>> = combine(
        userPestReports, _weather, _locationName
    ) { local, wx, loc ->
        local + GeoMath.computeWeatherPestRisks(wx, loc, GeoMath.todayIstDate())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _forecastConsent = MutableStateFlow<Int?>(null)
    val forecastConsent: StateFlow<Int?> = _forecastConsent.asStateFlow()
    fun dismissForecast() { _forecastConsent.value = null }
    fun stopForecastScreen() {
        dismissForecast()
        pendingWeather?.cancel()
    }
    private fun invalidatePlace() {
        stopForecastScreen()
        _weather.value = WeatherData()
    }

    val savedLocations: StateFlow<List<SavedLocation>> = prefs.map { p ->
        runCatching {
            if (p.savedLocationsJson.isBlank()) emptyList()
            else json.decodeFromString<List<SavedLocation>>(p.savedLocationsJson)
        }.getOrDefault(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val posts = repo.prefs.postsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _cart = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cart: StateFlow<Map<String, Int>> = _cart.asStateFlow()

    private val _activeReport = MutableStateFlow<ScanReport?>(null)
    val activeReport = combine(_activeReport, reports, saved.getStateFlow<String?>("selectedReport", null)) { recent, items, id ->
        recent?.takeIf { it.id == id } ?: items.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _toast = MutableStateFlow("")
    val toast: StateFlow<String> = _toast.asStateFlow()




    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    val mandiItems: List<MandiItem> = AgriData.OFFLINE_MANDI
    val products: List<AgriProduct> = AgriData.OFFLINE_PRODUCTS
    val dealers: List<DealerInfo> = AgriData.OFFLINE_DEALERS
    val schemes: List<GovtScheme> = AgriData.OFFLINE_SCHEMES
    val articles: List<AgriArticle> = AgriData.OFFLINE_ARTICLES

    // Screen parameter holders
    var scanMode: String = "disease"
    var scanInitialImage: String = ""
    var mapStartMeasure: Boolean = false
    var calcInitialArea: Double = 1.0
    var tokenPrefill: TokenPrefill? = null
    var bazaarInitialTab: Int = 0
    var initialGptQuestion: String = ""
    var initialArticleId: String? = null
    var radarPrefillCrop: String = ""
    var radarPrefillSymptoms: String = ""
    var radarPrefillPhoto: String = ""
    var radarOpenSubmitForm: Boolean = false

    private val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { _isOnline.value = true }
        override fun onLost(network: Network) { _isOnline.value = checkOnline(application) }
    }

    init {
        viewModelScope.launch { repo.ensureSeeded() }
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(req, networkCallback)
        }
    }

    private fun checkOnline(ctx: Context): Boolean {
        val mgr = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = mgr.activeNetwork ?: return false
        val caps = mgr.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun showToast(msg: String) {
        viewModelScope.launch {
            _toast.value = msg
            delay(2600)
            if (_toast.value == msg) _toast.value = ""
        }
    }

    fun setLang(lang: String) {
        viewModelScope.launch {
            repo.prefs.setLang(lang)
        }
    }

    fun toggleLang() = setLang(if (prefs.value.lang == "en") "hi" else "en")
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.prefs.setThemeMode(mode) }
    fun saveFarmerName(name: String) = viewModelScope.launch { repo.prefs.setFarmerName(name.trim()) }
    fun completeOnboarding() = viewModelScope.launch { repo.prefs.setOnboarded(true) }

    fun setBighaConfig(type: String, customSqm: Double = prefs.value.customBighaSqm) {
        viewModelScope.launch { repo.prefs.setBighaConfig(type, customSqm) }
    }

    fun toggleWeatherAlert() = viewModelScope.launch {
        val next = !prefs.value.weatherAlert
        repo.prefs.setWeatherAlert(next)
        showToast(if (prefs.value.lang == "en") {
            if (next) "Weather alert preference enabled" else "Weather alert disabled"
        } else {
            if (next) "मौसम चेतावनी सूचना चालू की गई" else "मौसम चेतावनी सूचना बंद"
        })
    }

    fun toggleDiseaseAlert() = viewModelScope.launch {
        val next = !prefs.value.diseaseAlert
        repo.prefs.setDiseaseAlert(next)
        showToast(if (prefs.value.lang == "en") {
            if (next) "Disease radar alert preference enabled" else "Disease radar alert disabled"
        } else {
            if (next) "कीट/रोग सूचना चालू की गई (केवल सत्यापित रिपोर्ट हेतु)" else "कीट/रोग सूचना बंद"
        })
    }

    fun saveCurrentLocationAsFavorite() {
        if (!hasPlace) { showToast(if (prefs.value.lang == "en") "Choose a district first" else "पहले ज़िला चुनें"); return }
        viewModelScope.launch {
            val list = savedLocations.value.toMutableList()
            val cur = _coords.value
            val nm = _locationName.value
            if (list.any { it.name.equals(nm, true) }) {
                showToast(if (prefs.value.lang == "en") "Location already saved" else "यह स्थान पहले से सेव है")
                return@launch
            }
            list.add(SavedLocation("loc_${System.currentTimeMillis()}", nm, cur.lat, cur.lng))
            repo.prefs.setSavedLocationsJson(json.encodeToString(list.takeLast(8)))
            showToast(if (prefs.value.lang == "en") "Saved $nm" else "$nm पसंदीदा स्थानों में जुड़ा")
        }
    }

    fun selectSavedLocation(loc: SavedLocation) {
        hasPlace = true
        _locationName.value = loc.name
        _coords.value = GeoPoint(loc.lat, loc.lng)
        _gpsAccuracyM.value = null
        invalidatePlace()
    }

    fun removeSavedLocation(id: String) {
        viewModelScope.launch {
            val next = savedLocations.value.filterNot { it.id == id }
            repo.prefs.setSavedLocationsJson(json.encodeToString(next))
        }
    }

    fun selectRegionPreset(preset: RegionPreset) {
        hasPlace = true
        _locationName.value = "${preset.village}, ${preset.district}"
        _coords.value = GeoPoint(preset.lat, preset.lng)
        _gpsAccuracyM.value = null
        invalidatePlace()
    }

    fun toggleFavorite(key: String) = viewModelScope.launch { repo.prefs.toggleFavorite(key) }
    fun toggleSavedScheme(id: String) = viewModelScope.launch {
        val added = repo.prefs.toggleSavedScheme(id)
        val en = prefs.value.lang == "en"
        showToast(if (added) (if (en) "Scheme saved" else "योजना सेव हुई") else (if (en) "Removed" else "सेव से हटाई गई"))
    }
    fun togglePostLike(id: String) = viewModelScope.launch { repo.prefs.togglePostLike(id) }

    fun refreshWeather(showFeedback: Boolean, force: Boolean = true) {
        if (!hasPlace) {
            if (showFeedback) showToast(if (prefs.value.lang == "en") "Choose a district in Weather first" else "पहले मौसम में अपना ज़िला चुनें")
            return
        }
        val city = FarmForecastCatalog.nearest(_coords.value)
        if (city == null) {
            showToast(if (prefs.value.lang == "en") "Choose a listed district; this area is outside the offline directory." else "ऑफ़लाइन सूची से ज़िला चुनें।")
            return
        }
        _forecastConsent.value = city
    }

    /** Only the affirmative button in the visible consent dialog calls this. */
    fun confirmCityForecast(city: Int) {
        if (city != _forecastConsent.value || !hasPlace) return
        dismissForecast()
        pendingWeather?.cancel()
        pendingWeather = viewModelScope.launch {
            val pt = _coords.value
            val lang = prefs.value.lang
            if (_weather.value.status != WeatherLoadStatus.READY) {
                _weather.value = WeatherData(status = WeatherLoadStatus.LOADING)
            }
            val result = repo.api.fetchCityForecast(city, lang, forceRefresh = false)
            if (pt != _coords.value) return@launch
            _weather.value = result
            run {
                when {
                    result.status == WeatherLoadStatus.ERROR -> showToast(result.errorMessage)
                    result.isStale -> showToast(if (lang == "en") "Offline — showing stale cached forecast" else "ऑफ़लाइन — पुराना कैश मौसम दिख रहा है")
                    else -> showToast(if (lang == "en") "Weather updated (${result.source})" else "मौसम अपडेट हो गया (${result.source})")
                }
            }
            // Emit deduped local notification for severe model weather warnings if user opted in
            if (prefs.value.weatherAlert && result.status == WeatherLoadStatus.READY && !result.isStale) {
                val today = GeoMath.todayIstDate()
                result.warnings.filter { it.severity == "high" }.forEach { w ->
                    val key = "wx_${w.id}_$today"
                    if (repo.insertDedupedNotification("weather", w.title, w.detail, key)) {
                        AlertNotifier.showLocalAlert(getApplication(), key.hashCode(), w.title, w.detail)
                    }
                }
            }
        }
    }

    fun updateCoords(lat: Double, lng: Double, accuracyM: Float? = null, notify: Boolean = true) {
        if (!GeoMath.isValidCoordinate(lat, lng)) {
            showToast(if (prefs.value.lang == "en") "Invalid GPS coordinates ignored" else "अमान्य GPS निर्देशांक अनदेखा किए गए")
            return
        }
        // Keep raw GPS on the device; only a coarse public area is used for external requests.
        val (coarseLat, coarseLng) = GeoMath.fuzzCoordinateForPrivacy(lat, lng)
        hasPlace = true
        _coords.value = GeoPoint(coarseLat, coarseLng)
        _gpsAccuracyM.value = null // map point is an area, not a survey measurement
        _locationName.value = if (prefs.value.lang == "en") "Approximate device area" else "फ़ोन का अनुमानित क्षेत्र"
        invalidatePlace()
        if (notify) showToast(if (prefs.value.lang == "en") "Approximate area saved locally. Choose a forecast to go online." else "अनुमानित इलाका फ़ोन पर रखा है। ऑनलाइन मौसम के लिए पूर्वानुमान चुनें।")
    }

    fun searchLocation(query: String) {
        val known = FarmForecastCatalog.search(query)?.let { FarmForecastCatalog.at(it) }
        if (known != null) selectRegionPreset(known)
        else showToast(if (prefs.value.lang == "en") "No match in the offline directory. Choose a listed district." else "ऑफ़लाइन सूची में जगह नहीं मिली। उपलब्ध ज़िला चुनें।")
    }

    fun submitFarmerPestReport(
        crop: String,
        pestOrDisease: String,
        symptoms: String,
        cropStage: String,
        severity: String,
        observationDate: String,
        photoPath: String,
        includeGpsConsent: Boolean,
        locationLabel: String
    ) {
        viewModelScope.launch {
            val cur = _coords.value
            val (fLat, fLng) = if (hasPlace && includeGpsConsent && GeoMath.isValidCoordinate(cur.lat, cur.lng)) {
                GeoMath.fuzzCoordinateForPrivacy(cur.lat, cur.lng)
            } else null to null
            val rep = PestRadarReport(
                id = "usr_${System.currentTimeMillis()}",
                category = PestReportCategory.UNVERIFIED_FARMER,
                crop = crop.trim().ifBlank { "अन्य फ़सल" },
                pestOrDisease = pestOrDisease.trim().ifBlank { "असत्यापित लक्षण" },
                symptoms = symptoms.trim(),
                cropStage = cropStage.trim().ifBlank { "अज्ञात" },
                severity = severity,
                observationDate = observationDate.ifBlank { GeoMath.todayIstDate() },
                lastUpdatedDate = GeoMath.todayIstDate(),
                locationLabel = locationLabel.ifBlank { _locationName.value },
                approxLat = fLat,
                approxLng = fLng,
                isDistrictLevelOnly = (fLat == null || fLng == null),
                source = "किसान अवलोकन (इस डिवाइस पर स्थानीय)",
                verificationNote = "असत्यापित किसान रिपोर्ट — विशेषज्ञ पुष्टि लंबित",
                photoPath = photoPath,
                guidance = "कृपया नज़दीकी KVK या किसान कॉल सेंटर (1800-180-1551) से पुष्टि करवाएँ।",
                naturalAlternative = "निगरानी जारी रखें; बिना पुष्टि के रासायनिक छिड़काव से बचें।",
                isUserOwned = true,
                consentGiven = includeGpsConsent
            )
            val added = repo.addPestReport(rep)
            if (added) {
                showToast(if (prefs.value.lang == "en") "Observation saved locally (privacy applied)" else "रिपोर्ट स्थानीय रूप से सेव हुई (निजता सुरक्षित)")
            } else {
                showToast(if (prefs.value.lang == "en") "Duplicate report detected for same crop/date" else "इसी फ़सल व तारीख की डुप्लीकेट रिपोर्ट पहले से मौजूद है")
            }
        }
    }

    fun updateFarmerPestReport(id: String, symptoms: String, severity: String, note: String) {
        viewModelScope.launch {
            repo.updatePestReport(id, symptoms.trim(), severity, note.trim())
            showToast(if (prefs.value.lang == "en") "Report updated" else "रिपोर्ट अपडेट हो गई")
        }
    }

    fun deleteFarmerPestReport(id: String) {
        viewModelScope.launch {
            repo.deletePestReport(id)
            showToast(if (prefs.value.lang == "en") "Report deleted & consent withdrawn" else "रिपोर्ट हटाई गई व सहमति वापस ली गई")
        }
    }

    // Speaking helper
    fun toggleSpeak(id: String, text: String) {
        if (_speakingId.value == id) {
            tts.stop()
            _speakingId.value = null
            return
        }
        _speakingId.value = id
        tts.speak(text, prefs.value.lang, unavailable = {
            showToast(if (prefs.value.lang == "en") "An installed offline voice is required. No online voice was used." else "इंस्टॉल की गई ऑफ़लाइन आवाज़ चाहिए। ऑनलाइन आवाज़ उपयोग नहीं हुई।")
        }) {
            _speakingId.value = null
        }
    }

    fun stopSpeaking() {
        tts.stop()
        _speakingId.value = null
    }

    // Cart
    fun addToCart(product: AgriProduct) {
        val current = _cart.value.toMutableMap()
        current[product.id] = (current[product.id] ?: 0) + 1
        _cart.value = current
        showToast(if (prefs.value.lang == "en") "Added ${product.brand}" else "${product.brand} सूची में जुड़ा")
    }

    fun decCart(id: String) {
        val current = _cart.value.toMutableMap()
        val next = (current[id] ?: 0) - 1
        if (next <= 0) current.remove(id) else current[id] = next
        _cart.value = current
    }

    // Reports & Scanner
    fun openReport(report: ScanReport) { _activeReport.value = report; saved["selectedReport"] = report.id }

    fun analyzeAndSaveScan(mode: String, crop: String, part: String, imagePath: String): ScanReport {
        val cleanCrop = if (crop == "अन्य / पक्का नहीं") "" else crop
        val report = repo.analyzePlantOffline(mode, cleanCrop, part, imagePath, _locationName.value)
        openReport(report)
        viewModelScope.launch { repo.saveReport(report) }
        return report
    }

    fun saveReport(report: ScanReport) = viewModelScope.launch {
        repo.saveReport(report)
        showToast(if (prefs.value.lang == "en") "Report saved offline" else "रिपोर्ट सेव हो गई")
    }

    fun deleteReport(id: String) = viewModelScope.launch {
        repo.deleteReport(id)
        if (saved.get<String>("selectedReport") == id) { saved.set<String?>("selectedReport", null); _activeReport.value = null }
        showToast(if (prefs.value.lang == "en") "Report deleted" else "रिपोर्ट हटाई गई")
    }

    // Farms & Diary
    fun addFarm(name: String, crop: String, bigha: Double, sowingDate: String, notes: String = "", source: String = "manual", plotCode: String = "") {
        viewModelScope.launch {
            val factor = GeoMath.sqmPerBigha(prefs.value.bighaType, prefs.value.customBighaSqm)
            val squareMetres = bigha * factor
            if (!squareMetres.isFinite() || squareMetres < 1.0 || squareMetres > Int.MAX_VALUE) {
                showToast(if (prefs.value.lang == "en") "Enter a valid positive field area." else "खेत का मान्य धनात्मक क्षेत्रफल दर्ज करें।")
                return@launch
            }
            repo.saveFarm(
                FarmEntity(
                    name = name.ifBlank { "मेरा खेत ${farms.value.size + 1}" },
                    crop = crop,
                    areaBigha = bigha,
                    areaAcre = squareMetres / 4046.8564,
                    areaHectare = squareMetres / 10000.0,
                    areaSqm = squareMetres.roundToInt(),
                    plotCode = plotCode,
                    sowingDate = sowingDate,
                    notes = notes.trim(),
                    source = source,
                    createdAt = repo.nowIso()
                )
            )
            showToast(if (prefs.value.lang == "en") "Farm saved offline" else "खेत सेव हो गया")
        }
    }

    fun deleteFarm(id: Long) = viewModelScope.launch {
        repo.deleteFarm(id)
        showToast(if (prefs.value.lang == "en") "Farm deleted" else "खेत हटाया गया")
    }

    fun addDiaryEntry(activity: String, note: String) = viewModelScope.launch {
        val f = farms.value.firstOrNull()
        repo.saveDiary(
            DiaryEntity(
                farmId = f?.id ?: 0,
                crop = f?.crop ?: "गेहूँ",
                activity = activity,
                note = note.trim().ifBlank { activity },
                date = GeoMath.todayIstDate(),
                createdAt = repo.nowIso()
            )
        )
        showToast(if (prefs.value.lang == "en") "Diary entry saved" else "डायरी में दर्ज हो गया")
    }

    fun deleteDiaryEntry(id: Long) = viewModelScope.launch { repo.deleteDiary(id) }

    // Map Plot Save (preserves polygon JSON & perimeter)
    fun savePlotAndFarm(name: String, crop: String, sowingDate: String, notes: String, points: List<GeoPoint>, area: FieldAreaResult): String {
        val code = "PLOT-${(10000..89999).random()}"
        val finalName = name.ifBlank { "खेत $code" }
        val polyJson = if (points.size >= 3) GeoMath.exportGeoJson(finalName, crop, points) else ""
        viewModelScope.launch {
            repo.savePlot(
                PlotEntity(
                    plotCode = code, name = finalName, crop = crop,
                    areaBigha = area.bigha, areaAcre = area.acre, createdAt = repo.nowIso()
                )
            )
            repo.saveFarm(
                FarmEntity(
                    name = finalName, crop = crop,
                    areaBigha = area.sqm / GeoMath.sqmPerBigha(prefs.value.bighaType, prefs.value.customBighaSqm),
                    areaAcre = area.acre, areaHectare = area.hectare, areaSqm = area.sqm,
                    plotCode = code, sowingDate = sowingDate.trim(), notes = notes.trim(),
                    polygonJson = polyJson, perimeterM = area.perimeterM,
                    source = "gps", createdAt = repo.nowIso()
                )
            )
            showToast(if (prefs.value.lang == "en") "Farm & Plot QR saved offline" else "खेत व Plot QR ऑफ़लाइन सेव हुआ")
        }
        return code
    }

    // Calculators
    fun saveFertilizerCalc(res: FertilizerResult, cropHi: String) = viewModelScope.launch {
        repo.saveCalculation(
            CalculationEntity(
                type = "npk", crop = cropHi, area = res.area, unitLabel = res.unitLabel,
                ureaKg = res.ureaKg, dapKg = res.dapKg, mopKg = res.mopKg, createdAt = repo.nowIso()
            )
        )
        showToast(if (prefs.value.lang == "en") "Calculation saved offline" else "खाद गणना सेव हो गई")
    }

    fun saveGrainLog(crop: String, bigha: Double, seedKg: Double, totalSeeds: Int) = viewModelScope.launch {
        repo.saveGrainLog(
            GrainLogEntity(crop = crop, areaBigha = bigha, seedKg = seedKg, totalSeeds = totalSeeds, createdAt = repo.nowIso())
        )
        showToast(if (prefs.value.lang == "en") "Seed calculation saved offline" else "दाना हिसाब ऑफ़लाइन सेव हुआ")
    }

    // Token
    fun createLocalToken(
        crop: String, landArea: Double, unit: String, fertilizerName: String, bags: Int, dealer: DealerInfo
    ): TokenEntity {
        val entry = TokenEntity(
            tokenCode = "LOCAL-${(100000..999999).random()}",
            farmerName = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" },
            crop = crop, landArea = landArea, unit = unit, fertilizerName = fertilizerName,
            bags = max(1, bags), dealerName = dealer.name, dealerAddress = dealer.address,
            status = "स्थानीय टोकन", createdAt = repo.nowIso()
        )
        viewModelScope.launch {
            repo.saveToken(entry)
            showToast(if (prefs.value.lang == "en") "Local QR token generated" else "स्थानीय QR टोकन तैयार हुआ")
        }
        return entry
    }

    // Community
    fun addCommunityPost(crop: String, title: String, body: String, photoPath: String) {
        if (title.isBlank()) return
        val newPost = CommunityPost(
            id = "c_${System.currentTimeMillis()}",
            author = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" },
            village = _locationName.value, crop = crop,
            title = title.trim().take(160), body = body.trim().take(4_000), photoPath = photoPath,
            createdAt = repo.nowIso()
        )
        viewModelScope.launch {
            FarmPhotoGrants.retain(getApplication(), photoPath)
            repo.prefs.editPosts { listOf(newPost) + it }
            showToast(if (prefs.value.lang == "en") "Saved to this device" else "इस फ़ोन पर सेव हो गया")
        }
    }

    fun addCommunityReply(postId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val author = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" }
        viewModelScope.launch {
            repo.prefs.editPosts { posts -> posts.map { p ->
                if (p.id == postId) p.copy(replies = p.replies + CommunityReply("r_${System.currentTimeMillis()}", author, clean.take(2_000)))
                else p
            } }
        }
    }

    // AgriGPT Offline FAQ
    fun askAgriFaq(question: String) {
        val q = question.trim()
        if (q.isBlank()) return
        viewModelScope.launch {
            repo.addChatMessage("user", q)
            val matches = repo.searchOfflineFaq(q)
            val en = prefs.value.lang == "en"
            val replyText = if (matches.isNotEmpty()) {
                matches.joinToString("\n\n") { "${it.crop} — ${it.topic}\n${it.answer}" }
            } else {
                if (en) {
                    "No entry in the offline reference matched this question.\n• Call Kisan Call Centre (toll-free 1800-180-1551).\n• Or use Crop Scanner to inspect leaf symptoms."
                } else {
                    "इस प्रश्न का ऑफ़लाइन उत्तर ज्ञानकोश में नहीं मिला।\n• Kisan Call Centre टोल-फ़्री 1800-180-1551 पर कॉल करें।\n• या फ़सल स्कैनर से पत्ती की जाँच करें।"
                }
            }
            val src = if (matches.isNotEmpty()) "ऐप का ऑफ़लाइन संदर्भ" else "KCC मार्गदर्शन"
            repo.addChatMessage("assistant", replyText, src)
        }
    }

    fun clearChats() = viewModelScope.launch {
        repo.clearChats()
        showToast(if (prefs.value.lang == "en") "Started new chat" else "नई चैट शुरू हुई")
    }

    fun markAllNotificationsRead() = viewModelScope.launch { repo.markAllNotificationsRead() }

    override fun onCleared() {
        super.onCleared()
        runCatching { cm?.unregisterNetworkCallback(networkCallback) }
        tts.shutdown()
    }
}
