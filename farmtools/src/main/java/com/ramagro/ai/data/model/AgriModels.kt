package com.ramagro.ai.data.model

import kotlinx.serialization.Serializable

@Serializable
data class TreatmentOption(
    val name: String,
    val type: String,
    val amount: String,
    val perUnit: String,
    val timing: String,
    val repeat: String
)

@Serializable
enum class WeatherLoadStatus { LOADING, READY, ERROR, EMPTY }

@Serializable
data class WeatherHour(
    val timeIso: String,
    val hourLabel: String,
    val temp: Int,
    val humidity: Int?,
    val windKmh: Int?,
    val windGustKmh: Int?,
    val windDirDeg: Int?,
    val rainMm: Double?,
    val rainProb: Int?,
    val cloudCover: Int?,
    val uvIndex: Double?,
    val icon: String,
    val sprayStatus: String, // "suitable", "caution", "avoid", "unknown"
    val sprayReason: String
)

@Serializable
data class WeatherDay(
    val dateIso: String = "",
    val day: String,
    val max: Int,
    val min: Int,
    val rainProb: Int? = null,
    val rainMm: Double? = null,
    val et0Mm: Double? = null,
    val windMaxKmh: Int? = null,
    val uvMax: Double? = null,
    val icon: String
)

@Serializable
data class WeatherWarning(
    val id: String,
    val title: String,
    val detail: String,
    val severity: String, // "low", "moderate", "high"
    val isOfficialImd: Boolean = false,
    val source: String
)

@Serializable
data class WeatherData(
    val status: WeatherLoadStatus = WeatherLoadStatus.LOADING,
    val temp: Int? = null,
    val feelsLike: Int? = null,
    val humidity: Int? = null,
    val wind: Int? = null,
    val windGust: Int? = null,
    val windDirDeg: Int? = null,
    val rainMm: Double? = null,
    val rainProb: Int? = null, // null when provider does not supply probability (never fabricated!)
    val cloudCover: Int? = null,
    val visibilityKm: Double? = null,
    val uvIndex: Double? = null,
    val pressureHpa: Int? = null,
    val et0Mm: Double? = null,
    val soilMoisture: Int? = null, // model estimate % at 0-1cm
    val soilMoistureDeep: Int? = null, // model estimate % at 3-9cm / 9-27cm
    val soilTempC: Double? = null, // model estimate °C
    val condition: String = "",
    val maxTemp: Int? = null,
    val minTemp: Int? = null,
    val sunrise: String = "—",
    val sunset: String = "—",
    val sprayOk: Boolean? = null,
    val hourly: List<WeatherHour> = emptyList(),
    val forecast: List<WeatherDay> = emptyList(),
    val warnings: List<WeatherWarning> = emptyList(),
    val source: String = "",
    val attribution: String = "",
    val fallbackUsed: Boolean = false,
    val updatedAt: String = "",
    val modelTimeIso: String = "",
    val updatedAtIst: String = "",
    val cacheExpiresAtMillis: Long = 0L,
    val validUntilIst: String = "",
    val isStale: Boolean = false,
    val live: Boolean = false,
    val errorMessage: String = ""
)

@Serializable
data class SavedLocation(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double
)

data class CropNpk(
    val id: String,
    val name: String,
    val nameEn: String
)

data class AreaUnit(
    val id: String,
    val label: String,
    val toAcreFactor: Double
)

data class BighaPreset(
    val id: String,
    val label: String,
    val sqm: Double
)

data class RegionPreset(
    val state: String,
    val district: String,
    val village: String,
    val lat: Double,
    val lng: Double,
    val publicId: String = "",
    val nameEn: String = village,
    val districtEn: String = district,
    val stateEn: String = state,
    val population: Long = 0L
)

enum class PestReportCategory {
    VERIFIED_OFFICIAL,   // A: Verified official/expert surveillance report
    UNVERIFIED_FARMER,   // B: Unverified farmer observation / suspected AI scan
    WEATHER_RISK         // C: Weather-based estimated pest/disease risk
}

data class PestRadarReport(
    val id: String,
    val category: PestReportCategory,
    val crop: String,
    val pestOrDisease: String,
    val symptoms: String,
    val cropStage: String,
    val severity: String, // "low", "moderate", "high"
    val observationDate: String,
    val lastUpdatedDate: String,
    val locationLabel: String, // District/Block/Village (never exact private farm address)
    val approxLat: Double? = null, // Fuzzed (~1 km grid) or null for district-level reports
    val approxLng: Double? = null,
    val isDistrictLevelOnly: Boolean = false,
    val source: String,
    val sourceUrl: String = "",
    val verificationNote: String = "",
    val photoPath: String = "",
    val guidance: String = "",
    val naturalAlternative: String = "",
    val isUserOwned: Boolean = false,
    val consentGiven: Boolean = false,
    val revisionNote: String = ""
)

data class MandiItem(
    val id: String,
    val commodity: String,
    val market: String,
    val date: String,
    val price: Int,
    val change: Double,
    val unit: String = "Q"
)

data class AgriProduct(
    val id: String,
    val category: String,
    val categoryHi: String,
    val name: String,
    val brand: String,
    val mrp: Int,
    val price: Int,
    val discount: Int,
    val sizes: Int,
    val dose: String
)

data class DealerInfo(
    val id: String,
    val name: String,
    val type: String,
    val distance: String,
    val phone: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val stock: List<String>
)

data class GovtScheme(
    val id: String,
    val name: String,
    val benefit: String,
    val desc: String,
    val status: String,
    val url: String
)

data class AgriArticle(
    val id: String,
    val tag: String,
    val title: String,
    val readTime: String,
    val summary: String
)

data class NaturalProduct(
    val id: String,
    val category: String,
    val name: String,
    val nameEn: String,
    val purpose: String,
    val purposeEn: String,
    val dosePerAcre: Double,
    val unit: String,
    val tankDose: String,
    val prepDays: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val videoUrl: String,
    val refUrl: String,
    val refLabel: String,
    val accentHex: Long,
    val bgHex: Long
)

@Serializable
data class CommunityReply(
    val id: String,
    val author: String,
    val text: String
)

@Serializable
data class CommunityPost(
    val id: String,
    val author: String,
    val village: String,
    val crop: String,
    val title: String,
    val body: String,
    val photoPath: String = "",
    val likes: Int = 0,
    val createdAt: String,
    val replies: List<CommunityReply> = emptyList()
)

data class ScanReport(
    val id: String,
    val crop: String,
    val category: String,
    val diseaseName: String,
    val subtitle: String,
    val severity: String,
    val affectedPart: String = "",
    val location: String = "",
    val imagePath: String = "",
    val source: String = "offline_icar_guide",
    val chemical: TreatmentOption,
    val organic: TreatmentOption,
    val tips: List<String>,
    val createdAt: String
)

@Serializable
data class GeoPoint(
    val lat: Double,
    val lng: Double
)

data class PolygonValidationResult(
    val isValid: Boolean,
    val hasDuplicates: Boolean,
    val isSelfIntersecting: Boolean,
    val hasInvalidCoords: Boolean,
    val message: String
)

data class FieldAreaResult(
    val sqm: Int,
    val acre: Double,
    val hectare: Double,
    val bigha: Double,
    val perimeterM: Int = 0,
    val bighaLabel: String = "पक्का बीघा"
)

data class WaterBudgetResult(
    val kc: Double,
    val et0: Double,
    val needMm: Double,
    val litersPerDay: Int,
    val irrigateNow: Boolean,
    val note: String
)

data class SeedSpec(
    val seedRatePerAcreKg: Double,
    val seedsPerGram: Double,
    val germPct: Int,
    val spacingNote: String
)

data class GrainCalcResult(
    val crop: String,
    val bigha: Double,
    val seedKg: Double,
    val measuredPerGram: String,
    val totalSeeds: Int,
    val expectedPlants: Int,
    val spacingNote: String,
    val germPct: Int
)

data class FertilizerResult(
    val crop: String,
    val area: Double,
    val unitLabel: String,
    val ureaKg: Int,
    val ureaBags: Double,
    val dapKg: Int,
    val dapBags: Double,
    val mopKg: Int,
    val mopBags: Double
)

data class TokenPrefill(
    val crop: String,
    val area: Double,
    val unit: String,
    val bags: Int
)

enum class ThemeMode { LIGHT, DARK, SYSTEM }

data class UserPrefs(
    val onboarded: Boolean = false,
    val lang: String = "hi",
    val farmerName: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val weatherAlert: Boolean = false,
    val diseaseAlert: Boolean = false,
    val bighaType: String = "pucca",
    val customBighaSqm: Double = 2529.285,
    val favorites: Set<String> = emptySet(),
    val savedSchemes: Set<String> = emptySet(),
    val postLikes: Set<String> = emptySet(),
    val savedLocationsJson: String = "",
    val selectedForecastTownId: String = "",
)

data class GovAdapterStatus(
    val id: String,
    val name: String,
    val enabledByDefault: Boolean,
    val statusLabelHi: String,
    val statusLabelEn: String,
    val detailHi: String,
    val detailEn: String,
    val portalUrl: String,
    val licenseNote: String
)
