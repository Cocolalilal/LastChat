package com.ramagro.ai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "farms")
data class FarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val crop: String,
    val areaBigha: Double,
    val areaAcre: Double,
    val areaHectare: Double,
    val areaSqm: Int = 0,
    val plotCode: String = "",
    val sowingDate: String = "",
    val source: String = "manual",
    val notes: String = "",
    val polygonJson: String = "",
    val perimeterM: Int = 0,
    val createdAt: String
)

@Entity(tableName = "diary")
data class DiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmId: Long = 0,
    val crop: String,
    val activity: String,
    val note: String,
    val date: String,
    val createdAt: String
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val crop: String,
    val category: String,
    val diseaseName: String,
    val subtitle: String,
    val severity: String,
    val affectedPart: String = "",
    val location: String = "",
    val imagePath: String = "",
    val source: String = "offline_icar_guide",
    val chemicalJson: String,
    val organicJson: String,
    val tipsJson: String,
    val createdAt: String
)

@Entity(tableName = "plots")
data class PlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plotCode: String,
    val name: String,
    val crop: String,
    val areaBigha: Double,
    val areaAcre: Double,
    val createdAt: String
)

@Entity(tableName = "grain_logs")
data class GrainLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val crop: String,
    val areaBigha: Double,
    val seedKg: Double,
    val totalSeeds: Int,
    val createdAt: String
)

@Entity(tableName = "tokens")
data class TokenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tokenCode: String,
    val farmerName: String,
    val crop: String,
    val landArea: Double,
    val unit: String,
    val fertilizerName: String,
    val bags: Int,
    val dealerName: String,
    val dealerAddress: String,
    val status: String,
    val createdAt: String
)

@Entity(tableName = "calculations")
data class CalculationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val crop: String,
    val area: Double,
    val unitLabel: String,
    val ureaKg: Int,
    val dapKg: Int,
    val mopKg: Int,
    val createdAt: String
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val body: String,
    val dedupeKey: String = "",
    val isRead: Boolean = false,
    val createdAt: String
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String = "default",
    val role: String,
    val text: String,
    val source: String = "",
    val createdAt: String
)

@Entity(tableName = "faq")
data class FaqEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val crop: String,
    val topic: String,
    val keywords: String,
    val answer: String,
    val source: String
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val key: String,
    val dataJson: String,
    val updatedAt: Long,
    val expiresAt: Long = 0L,
    val lastModifiedHeader: String = "",
    val etagHeader: String = ""
)

@Entity(tableName = "pest_reports")
data class PestReportEntity(
    @PrimaryKey val id: String,
    val category: String, // VERIFIED_OFFICIAL, UNVERIFIED_FARMER, WEATHER_RISK
    val crop: String,
    val pestOrDisease: String,
    val symptoms: String,
    val cropStage: String,
    val severity: String,
    val observationDate: String,
    val lastUpdatedDate: String,
    val locationLabel: String,
    val approxLat: Double?,
    val approxLng: Double?,
    val isDistrictLevelOnly: Boolean,
    val source: String,
    val sourceUrl: String,
    val verificationNote: String,
    val photoPath: String,
    val guidance: String,
    val naturalAlternative: String,
    val isUserOwned: Boolean,
    val consentGiven: Boolean,
    val revisionNote: String,
    val createdAt: String
)
