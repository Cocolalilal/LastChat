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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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

    val grainLogs: StateFlow<List<GrainLogEntity>> = repo.grainLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repo.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadCount: StateFlow<Int> = repo.unreadCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _coords = MutableStateFlow(GeoPoint(0.0, 0.0)) // neutral sketch origin only; never a selected place
    private val _selectedTownIndex = MutableStateFlow<Int?>(null)
    val selectedTownIndex: StateFlow<Int?> = _selectedTownIndex.asStateFlow()
    val coords: StateFlow<GeoPoint> = _coords.asStateFlow()

    private val _gpsAccuracyM = MutableStateFlow<Float?>(null)
    val gpsAccuracyM: StateFlow<Float?> = _gpsAccuracyM.asStateFlow()

    private val _locationName = MutableStateFlow("")
    val locationName: StateFlow<String> = _locationName.asStateFlow()

    private val hasPlace: Boolean get() = _selectedTownIndex.value != null
    private var consentForce = false
    private var weatherBeforeRequest: WeatherData? = null
    private var pendingWeather: kotlinx.coroutines.Job? = null
    private var cachedWeatherJob: kotlinx.coroutines.Job? = null
    private val _weather = MutableStateFlow(WeatherData(status = WeatherLoadStatus.EMPTY))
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
    fun dismissForecast() { _forecastConsent.value = null; consentForce = false }
    fun markForecastAge() {
        val data = _weather.value
        if (data.status == WeatherLoadStatus.READY && data.cacheExpiresAtMillis > 0 && System.currentTimeMillis() >= data.cacheExpiresAtMillis) {
            _weather.value = com.ramagro.ai.data.remote.FarmWeatherResponseParser.stale(data, prefs.value.lang)
        }
    }
    fun stopForecastScreen() {
        dismissForecast()
        pendingWeather?.cancel()
        pendingWeather = null
        if (_weather.value.status == WeatherLoadStatus.LOADING) {
            _weather.value = weatherBeforeRequest ?: WeatherData(status = WeatherLoadStatus.EMPTY)
        }
        weatherBeforeRequest = null
        markForecastAge()
    }
    private fun invalidatePlace() {
        cachedWeatherJob?.cancel()
        cachedWeatherJob = null
        stopForecastScreen()
        _weather.value = WeatherData(status = WeatherLoadStatus.EMPTY)
    }

    val savedLocations: StateFlow<List<SavedLocation>> = prefs.map { p ->
        runCatching {
            if (p.savedLocationsJson.isBlank()) emptyList()
            else json.decodeFromString<List<SavedLocation>>(p.savedLocationsJson)
        }.getOrDefault(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val posts = repo.prefs.postsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeReport = MutableStateFlow<ScanReport?>(null)
    val activeReport = combine(_activeReport, reports, saved.getStateFlow<String?>("selectedReport", null)) { recent, items, id ->
        recent?.takeIf { it.id == id } ?: items.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _toast = MutableStateFlow("")
    val toast: StateFlow<String> = _toast.asStateFlow()




    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    val schemes: List<GovtScheme> = AgriData.OFFLINE_SCHEMES
    val articles: List<AgriArticle> = AgriData.OFFLINE_ARTICLES

    // Screen parameter holders
    var scanMode: String = "disease"
    var scanInitialImage: String = ""
    var mapStartMeasure: Boolean = false
    var calcInitialArea: Double = 1.0
    var tokenPrefill: TokenPrefill? = null
    var initialArticleId: String? = null
    var radarPrefillCrop: String = ""
    var radarPrefillSymptoms: String = ""
    var radarPrefillPhoto: String = ""
    var radarOpenSubmitForm: Boolean = false

    private val cm = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { _isOnline.value = checkOnline(application) }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            _isOnline.value = checkOnline(application)
        }
        override fun onLost(network: Network) { _isOnline.value = checkOnline(application) }
    }

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            val stored = repo.prefs.prefsFlow.first()
            if (_selectedTownIndex.value == null) FarmForecastCatalog.indexOfPublicId(stored.selectedForecastTownId)?.let {
                selectPublicTown(it, persist = false, language = stored.lang)
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(networkCallback) }
    }

    private fun checkOnline(ctx: Context): Boolean {
        val mgr = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = mgr.activeNetwork ?: return false
        val caps = mgr.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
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
            _selectedTownIndex.value?.let { FarmForecastCatalog.at(it) }?.let { _locationName.value = FarmForecastCatalog.label(it, lang) }
        }
    }

    fun toggleLang() = setLang(if (prefs.value.lang == "en") "hi" else "en")
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.prefs.setThemeMode(mode) }
    fun saveFarmerName(name: String) = viewModelScope.launch { repo.prefs.setFarmerName(name.trim()) }
    fun completeOnboarding() = viewModelScope.launch { repo.prefs.setOnboarded(true) }
    fun completeEmbeddedSetup(hostLanguage: String?) = viewModelScope.launch {
        repo.prefs.completeEmbeddedSetup(hostLanguage)
    }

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
        val index = FarmForecastCatalog.nearest(GeoPoint(loc.lat, loc.lng))
        if (index != null) selectPublicTown(index)
        else showToast(if (prefs.value.lang == "en") "Saved area is outside the public directory. Choose a town." else "सहेजा क्षेत्र सूची में नहीं है। नगर चुनें।")
    }

    fun removeSavedLocation(id: String) {
        viewModelScope.launch {
            val next = savedLocations.value.filterNot { it.id == id }
            repo.prefs.setSavedLocationsJson(json.encodeToString(next))
        }
    }

    fun selectRegionPreset(preset: RegionPreset) {
        FarmForecastCatalog.indexOf(preset)?.let { selectPublicTown(it) }
    }

    private fun selectPublicTown(index: Int, persist: Boolean = true, language: String = prefs.value.lang) {
        val preset = FarmForecastCatalog.at(index) ?: return
        if (_selectedTownIndex.value != index) invalidatePlace()
        _selectedTownIndex.value = index
        _locationName.value = FarmForecastCatalog.label(preset, language)
        _coords.value = GeoPoint(preset.lat, preset.lng) // public town centre only
        _gpsAccuracyM.value = null
        if (persist) viewModelScope.launch {
            try { repo.prefs.setSelectedForecastTown(preset.publicId) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) {
                showToast(if (language == "en") "Could not save this town. Check storage and retry." else "नगर सेव नहीं हुआ। स्टोरेज जाँचें और फिर कोशिश करें।")
            }
        }
        // Restore dated local forecast on restart/selection without network or new location consent.
        cachedWeatherJob?.cancel()
        cachedWeatherJob = viewModelScope.launch {
            try {
                val cached = repo.api.cachedCityForecast(index, language)
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                if (_selectedTownIndex.value == index && _weather.value.status == WeatherLoadStatus.EMPTY && cached != null)
                    _weather.value = cached
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
              catch (_: Exception) { /* Missing/corrupt local cache is an honest empty state. */ }
        }
    }

    /** Restore a saved Home area locally only if this independent native tool has no selected town.
     * Wait for real DataStore hydration before deciding, so default empty state cannot override a saved town.
     * Forecast network consent is separate and is not inferred here. */
    suspend fun hydrateSavedHostTown(publicId: String, replaceOnHostChange: Boolean = false): Boolean {
        val before = _selectedTownIndex.value
        val stored = repo.prefs.prefsFlow.first()
        val index = FarmForecastCatalog.indexOfPublicId(publicId) ?: return false
        // Do not race an explicit user selection while initial preferences are hydrating.
        if (_selectedTownIndex.value != before && _selectedTownIndex.value != null &&
            _selectedTownIndex.value != FarmForecastCatalog.indexOfPublicId(stored.selectedForecastTownId)) return false
        if (!replaceOnHostChange && (_selectedTownIndex.value != null || stored.selectedForecastTownId.isNotBlank())) return true
        if (_selectedTownIndex.value != index) selectPublicTown(index, language = stored.lang)
        return true
    }

    /** Explicit local reuse from the saved Home weather selection, never a new location acquisition. */
    fun selectSavedHostTown(publicId: String): Boolean {
        val index = FarmForecastCatalog.indexOfPublicId(publicId) ?: return false
        selectPublicTown(index)
        return true
    }

    fun toggleFavorite(key: String) = viewModelScope.launch { repo.prefs.toggleFavorite(key) }
    fun toggleSavedScheme(id: String) = viewModelScope.launch {
        val added = repo.prefs.toggleSavedScheme(id)
        val en = prefs.value.lang == "en"
        showToast(if (added) (if (en) "Scheme saved" else "योजना सेव हुई") else (if (en) "Removed" else "सेव से हटाई गई"))
    }
    fun togglePostLike(id: String) = viewModelScope.launch { repo.prefs.togglePostLike(id) }

    fun refreshWeather(showFeedback: Boolean, force: Boolean = true) {
        val city = _selectedTownIndex.value
        if (city == null) {
            if (showFeedback) showToast(if (prefs.value.lang == "en") "Choose a town or use approximate GPS first" else "पहले नगर चुनें या अनुमानित GPS लें")
            return
        }
        // Consent is single-use and tied to the exact selected public town.
        stopForecastScreen()
        consentForce = force
        _forecastConsent.value = city
    }

    /** Only the affirmative button in the visible consent dialog calls this. */
    fun confirmCityForecast(city: Int) {
        if (city != _forecastConsent.value || city != _selectedTownIndex.value) return
        val force = consentForce
        dismissForecast()
        loadCityForecast(city, force)
    }

    /** Host had already selected this weather area. Its locally resolved public town is not private GPS.
     * Never apply the host consent to another town the farmer selected separately.
     */
    fun refreshSharedHostForecast(hostPublicId: String) {
        val city = _selectedTownIndex.value ?: return
        val currentId = FarmForecastCatalog.at(city)?.publicId
        if (!com.ramagro.ai.FarmSharedWeatherPolicy.canReuse(hostPublicId, currentId)) return
        if (pendingWeather?.isActive == true) return
        dismissForecast()
        loadCityForecast(city, force = false)
    }

    private fun loadCityForecast(city: Int, force: Boolean) {
        pendingWeather?.cancel()
        val previous = _weather.value.takeIf { it.status == WeatherLoadStatus.READY }
        weatherBeforeRequest = previous
        _weather.value = WeatherData(status = WeatherLoadStatus.LOADING)
        pendingWeather = viewModelScope.launch {
            val lang = prefs.value.lang
            try {
                val result = repo.api.fetchCityForecast(city, lang, forceRefresh = force, networkValidated = checkOnline(getApplication()))
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                if (city != _selectedTownIndex.value) return@launch
                _weather.value = result
                weatherBeforeRequest = null
                showToast(when {
                    result.status == WeatherLoadStatus.ERROR -> result.errorMessage
                    result.isStale -> if (lang == "en") "Showing dated cached forecast" else "सहेजा पुराना पूर्वानुमान दिख रहा है"
                    !result.live -> if (lang == "en") "Showing recent cached forecast" else "हाल का सहेजा पूर्वानुमान"
                    else -> if (lang == "en") "Open-Meteo forecast updated" else "Open-Meteo पूर्वानुमान अपडेट हुआ"
                })
                if (prefs.value.weatherAlert && result.status == WeatherLoadStatus.READY && result.live && !result.isStale) {
                    val today = GeoMath.todayIstDate()
                    result.warnings.filter { it.severity == "high" }.forEach { w ->
                        val key = "wx_${city}_${w.id}_$today"
                        if (repo.insertDedupedNotification("weather", w.title, w.detail, key)) {
                            AlertNotifier.showLocalAlert(getApplication(), key.hashCode(), w.title, w.detail)
                        }
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
              catch (_: Exception) {
                if (city == _selectedTownIndex.value) _weather.value = previous?.let { com.ramagro.ai.data.remote.FarmWeatherResponseParser.stale(it, lang) }
                    ?: WeatherData(status = WeatherLoadStatus.ERROR, errorMessage = if (lang == "en") "Forecast unavailable. Retry or choose another town." else "पूर्वानुमान उपलब्ध नहीं। दोबारा कोशिश करें या नगर चुनें।")
                weatherBeforeRequest = null
            }
        }
    }

    /** Approximate GPS stays local; it only proposes a public town, never a request with device coordinates. */
    fun updateCoords(lat: Double, lng: Double, accuracyM: Float? = null, notify: Boolean = true): Boolean {
        if (!GeoMath.isValidCoordinate(lat, lng) || (lat == 0.0 && lng == 0.0)) {
            if (notify) showToast(if (prefs.value.lang == "en") "No valid location fix. Choose a town manually." else "सही GPS नहीं मिला। नगर चुनें।")
            return false
        }
        val (coarseLat, coarseLng) = GeoMath.fuzzCoordinateForPrivacy(lat, lng)
        val index = FarmForecastCatalog.nearest(GeoPoint(coarseLat, coarseLng))
        if (index == null) {
            if (notify) showToast(if (prefs.value.lang == "en") "No listed town within 75 km. Choose a town manually." else "75 किमी में सूचीबद्ध नगर नहीं मिला। नगर चुनें।")
            return false
        }
        selectPublicTown(index)
        if (notify) showToast(if (prefs.value.lang == "en") "Nearby public town selected. Approve an optional forecast." else "पास का सार्वजनिक नगर चुना। पूर्वानुमान के लिए अनुमति दें।")
        return true
    }

    fun searchLocation(query: String): Boolean {
        val index = FarmForecastCatalog.search(query)
        if (index != null) { selectPublicTown(index); return true }
        showToast(if (prefs.value.lang == "en") "Choose a matching town from the offline directory." else "ऑफ़लाइन सूची से सही नगर चुनें।")
        return false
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
            showToast(if (prefs.value.lang == "en") "Voice is unavailable in Ram Agro AI." else "Ram Agro AI में आवाज़ उपलब्ध नहीं है।")
        }) {
            _speakingId.value = null
        }
    }

    fun stopSpeaking() {
        tts.stop()
        _speakingId.value = null
    }

    fun openReport(report: ScanReport) { _activeReport.value = report; saved["selectedReport"] = report.id }

    suspend fun analyzeAndSaveScan(mode: String, crop: String, part: String, imagePath: String): ScanReport {
        val cleanCrop = if (crop == "अन्य / पक्का नहीं") "" else crop
        val report = repo.analyzePlantOffline(mode, cleanCrop, part, imagePath, _locationName.value)
        repo.saveReport(report)
        openReport(report)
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
    suspend fun addFarm(name: String, crop: String, bigha: Double, sowingDate: String, notes: String = "", source: String = "manual", plotCode: String = ""): Boolean {
        return try {
            val factor = GeoMath.sqmPerBigha(prefs.value.bighaType, prefs.value.customBighaSqm)
            val squareMetres = bigha * factor
            if (!squareMetres.isFinite() || squareMetres < 1.0 || squareMetres > Int.MAX_VALUE) {
                showToast(if (prefs.value.lang == "en") "Enter a valid positive field area." else "खेत का मान्य धनात्मक क्षेत्रफल दर्ज करें।")
                return false
            }
            check(repo.saveFarm(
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
            ) > 0)
            showToast(if (prefs.value.lang == "en") "Farm saved offline" else "खेत सेव हो गया")
            true
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            showToast(if (prefs.value.lang == "en") "Farm not saved. Your entries are still here; try again." else "खेत सेव नहीं हुआ। विवरण यहीं हैं, फिर कोशिश करें।")
            false
        }
    }

    fun deleteFarm(id: Long) = viewModelScope.launch {
        repo.deleteFarm(id)
        showToast(if (prefs.value.lang == "en") "Farm deleted" else "खेत हटाया गया")
    }

    suspend fun addDiaryEntry(farmId: Long?, activity: String, note: String): Boolean = try {
        check(repo.saveDiaryForFarm(farmId, activity, note.trim().ifBlank { activity },
            GeoMath.todayIstDate(), repo.nowIso()) > 0)
        showToast(if (prefs.value.lang == "en") "Diary entry saved" else "डायरी में दर्ज हो गया")
        true
    } catch (cancelled: CancellationException) { throw cancelled }
    catch (_: Exception) {
        showToast(if (prefs.value.lang == "en") "Diary not saved. Your note is still here; try again." else "डायरी सेव नहीं हुई। नोट यहीं है, फिर कोशिश करें।")
        false
    }

    fun deleteDiaryEntry(id: Long) = viewModelScope.launch { repo.deleteDiary(id) }

    // Map Plot Save (preserves polygon JSON & perimeter)
    suspend fun savePlotAndFarm(name: String, crop: String, sowingDate: String, notes: String, points: List<GeoPoint>, area: FieldAreaResult): String? {
        if (!GeoMath.validatePolygon(points, prefs.value.lang).isValid || area.sqm <= 0) {
            showToast(if (prefs.value.lang == "en") "A valid field outline is required." else "खेत की सही सीमा बनाएं।")
            return null
        }
        val code = "PLOT-${(10000..89999).random()}"
        val finalName = name.ifBlank { "खेत $code" }
        val polyJson = if (points.size >= 3) GeoMath.exportGeoJson(finalName, crop, points) else ""
        return try {
            repo.savePlotAndFarm(
                PlotEntity(
                    plotCode = code, name = finalName, crop = crop,
                    areaBigha = area.bigha, areaAcre = area.acre, createdAt = repo.nowIso()
                ),
                FarmEntity(
                    name = finalName, crop = crop,
                    areaBigha = area.sqm / GeoMath.sqmPerBigha(prefs.value.bighaType, prefs.value.customBighaSqm),
                    areaAcre = area.acre, areaHectare = area.hectare, areaSqm = area.sqm,
                    plotCode = code, sowingDate = sowingDate.trim(), notes = notes.trim(),
                    polygonJson = polyJson, perimeterM = area.perimeterM,
                    source = "gps", createdAt = repo.nowIso()
                )
            )
            showToast(if (prefs.value.lang == "en") "Farm & Plot saved offline" else "खेत व Plot ऑफ़लाइन सेव हुआ")
            code
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            showToast(if (prefs.value.lang == "en") "Plot not saved. Your details are still here; try again." else "खेत का नक्शा सेव नहीं हुआ। विवरण यहीं हैं, फिर कोशिश करें।")
            null
        }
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
        try {
            check(repo.saveGrainLog(
                GrainLogEntity(crop = crop, areaBigha = bigha, seedKg = seedKg, totalSeeds = totalSeeds, createdAt = repo.nowIso())
            ) > 0)
            showToast(if (prefs.value.lang == "en") "Seed calculation saved offline" else "दाना हिसाब ऑफ़लाइन सेव हुआ")
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            showToast(if (prefs.value.lang == "en") "Seed calculation not saved. Retry." else "बीज हिसाब सेव नहीं हुआ। फिर कोशिश करें।")
        }
    }

    // Token
    suspend fun createLocalToken(
        crop: String, landArea: Double, unit: String, fertilizerName: String, bags: Int, dealerName: String, dealerAddress: String
    ): TokenEntity? {
        if (crop.isBlank() || fertilizerName.isBlank() || !landArea.isFinite() || landArea <= 0 || landArea > 100_000 || bags !in 1..100_000) return null
        val entry = TokenEntity(
            tokenCode = "LOCAL-${java.util.UUID.randomUUID().toString().take(8).uppercase(java.util.Locale.ROOT)}",
            farmerName = prefs.value.farmerName.ifBlank { if (prefs.value.lang == "en") "Farmer" else "किसान" },
            crop = crop.trim().take(80), landArea = landArea, unit = unit, fertilizerName = fertilizerName.trim().take(100),
            bags = bags, dealerName = dealerName.trim().take(120), dealerAddress = dealerAddress.trim().take(160),
            status = "स्थानीय पर्ची (बुकिंग नहीं)", createdAt = repo.nowIso()
        )
        return try {
            val id = repo.saveToken(entry)
            showToast(if (prefs.value.lang == "en") "Local QR slip saved" else "स्थानीय QR पर्ची सहेजी गई")
            entry.copy(id = id)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
          catch (_: Exception) { showToast(if (prefs.value.lang == "en") "Could not save slip. Retry." else "पर्ची सेव नहीं हुई। दोबारा प्रयास करें।"); null }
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

    fun markAllNotificationsRead() = viewModelScope.launch { repo.markAllNotificationsRead() }

    override fun onCleared() {
        super.onCleared()
        runCatching { cm?.unregisterNetworkCallback(networkCallback) }
        tts.shutdown()
    }
}
