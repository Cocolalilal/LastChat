package com.ramagro.ai.data.repository

import com.ramagro.ai.data.local.*
import com.ramagro.ai.data.model.*
import com.ramagro.ai.data.remote.ZeroCostApiService
import com.ramagro.ai.data.seed.AgriData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AgriRepository(
    private val db: RamAgroDatabase,
    val prefs: UserPrefsStore,
    val api: ZeroCostApiService
) {
    private val json = Json { ignoreUnknownKeys = true }

    val farmsFlow: Flow<List<FarmEntity>> = db.farmDao().observeFarms()
    val diaryFlow: Flow<List<DiaryEntity>> = db.diaryDao().observeDiary()
    val plotsFlow: Flow<List<PlotEntity>> = db.plotDao().observePlots()
    val tokensFlow: Flow<List<TokenEntity>> = db.tokenDao().observeTokens()
    val calculationsFlow: Flow<List<CalculationEntity>> = db.calculationDao().observeCalculations()
    val grainLogsFlow: Flow<List<GrainLogEntity>> = db.grainLogDao().observeLogs()
    val notificationsFlow: Flow<List<NotificationEntity>> = db.notificationDao().observeNotifications()
    val unreadCountFlow: Flow<Int> = db.notificationDao().observeUnreadCount()
    val chatsFlow: Flow<List<ChatEntity>> = db.chatDao().observeChats()

    val reportsFlow: Flow<List<ScanReport>> = db.reportDao().observeReports().map { list ->
        list.filterNot { FarmReferenceTrust.isBundledExample(it.id) }.mapNotNull { it.toModel() }
    }

    val pestReportsFlow: Flow<List<PestRadarReport>> = db.pestReportDao().observeReports().map { list ->
        list.map { it.toRadarModel() }
    }

    suspend fun ensureSeeded() {
        if (db.faqDao().countFaq() == 0) {
            db.faqDao().insertAll(AgriData.CERTIFIED_FAQ_SEED)
        }
        // New installs start with an empty local inbox, never a sample weather alert.

        // No demo scan history on installation or after a user deletes every report.
    }

    suspend fun saveFarm(farm: FarmEntity): Long = db.farmDao().insertFarm(farm)
    suspend fun deleteFarm(id: Long) = db.farmDao().deleteFarm(id)

    suspend fun saveDiary(entry: DiaryEntity): Long = db.diaryDao().insertEntry(entry)
    suspend fun saveDiaryForFarm(farmId: Long?, activity: String, note: String, date: String, createdAt: String): Long =
        db.insertDiaryForFarm(farmId, activity, note, date, createdAt)
    suspend fun deleteDiary(id: Long) = db.diaryDao().deleteEntry(id)

    suspend fun savePlot(plot: PlotEntity): Long = db.plotDao().insertPlot(plot)
    suspend fun savePlotAndFarm(plot: PlotEntity, farm: FarmEntity) = db.insertPlotAndFarm(plot, farm)
    suspend fun saveGrainLog(log: GrainLogEntity): Long = db.grainLogDao().insertLog(log)
    suspend fun saveToken(token: TokenEntity): Long = db.tokenDao().insertToken(token)
    suspend fun saveCalculation(calc: CalculationEntity): Long = db.calculationDao().insertCalculation(calc)

    suspend fun saveReport(report: ScanReport) {
        val withId = report.copy(
            id = report.id.ifBlank { "rep_${System.currentTimeMillis()}" },
            createdAt = report.createdAt.ifBlank { nowIso() }
        )
        db.reportDao().insertReport(withId.toEntity())
    }

    suspend fun deleteReport(id: String) = db.reportDao().deleteReport(id)
    suspend fun markAllNotificationsRead() = db.notificationDao().markAllRead()

    suspend fun insertDedupedNotification(type: String, title: String, body: String, dedupeKey: String): Boolean {
        if (dedupeKey.isNotBlank() && db.notificationDao().countByDedupeKey(dedupeKey) > 0) return false
        db.notificationDao().insertAll(
            listOf(NotificationEntity(type = type, title = title, body = body, dedupeKey = dedupeKey, isRead = false, createdAt = nowIso()))
        )
        return true
    }

    suspend fun addPestReport(report: PestRadarReport): Boolean {
        val dup = db.pestReportDao().findDuplicate(report.crop, report.pestOrDisease, report.observationDate)
        if (dup != null) return false
        db.pestReportDao().insertReport(report.toEntity())
        return true
    }

    suspend fun updatePestReport(id: String, symptoms: String, severity: String, revisionNote: String) {
        db.pestReportDao().updateReport(id, symptoms, severity, revisionNote, todayDate())
    }

    suspend fun deletePestReport(id: String) = db.pestReportDao().deleteReport(id)

    suspend fun addChatMessage(role: String, text: String, source: String = "") {
        db.chatDao().insertChat(ChatEntity(role = role, text = text, source = source, createdAt = nowIso()))
    }

    suspend fun clearChats() = db.chatDao().clearChats()

    suspend fun searchOfflineFaq(query: String): List<FaqEntity> {
        ensureSeeded()
        // Use the currently bundled, non-prescriptive guide. An upgraded database may
        // contain older unverified dosing entries; never serve those stale answers.
        val all = AgriData.CERTIFIED_FAQ_SEED.distinctBy { "${it.crop}|${it.topic}" }
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return all.take(4)
        val tokens = q.split(Regex("[\\s,।?]+")).filter { it.length >= 2 }
        return all.map { item ->
            val hay = "${item.crop} ${item.topic} ${item.keywords} ${item.answer}".lowercase(Locale.ROOT)
            val kw = item.keywords.lowercase(Locale.ROOT)
            var score = 0
            for (tok in tokens) {
                if (hay.contains(tok)) score += if (kw.contains(tok)) 3 else 1
            }
            item to score
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)
            .map { it.first }
    }

    fun analyzePlantOffline(
        category: String,
        crop: String,
        affectedPart: String,
        imagePath: String,
        location: String
    ): ScanReport {
        return FarmReferenceTrust.observation(
            id = "rep_${java.util.UUID.randomUUID()}",
            category = category, crop = crop, affectedPart = affectedPart,
            imagePath = imagePath, location = location, createdAt = nowIso()
        )
    }

    fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun todayDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun ScanReport.toEntity() = ReportEntity(
        id = id,
        crop = crop,
        category = category,
        diseaseName = diseaseName,
        subtitle = subtitle,
        severity = severity,
        affectedPart = affectedPart,
        location = location,
        imagePath = imagePath,
        source = source,
        chemicalJson = json.encodeToString(chemical),
        organicJson = json.encodeToString(organic),
        tipsJson = json.encodeToString(tips),
        createdAt = createdAt
    )

    private fun ReportEntity.toModel(): ScanReport? = runCatching {
        ScanReport(
            id = id,
            crop = crop,
            category = category,
            diseaseName = diseaseName,
            subtitle = subtitle,
            severity = severity,
            affectedPart = affectedPart,
            location = location,
            imagePath = imagePath,
            source = source,
            chemical = json.decodeFromString(chemicalJson),
            organic = json.decodeFromString(organicJson),
            tips = json.decodeFromString(tipsJson),
            createdAt = createdAt
        )
    }.getOrNull()

    private fun PestRadarReport.toEntity() = PestReportEntity(
        id = id.ifBlank { "pr_${System.currentTimeMillis()}" },
        category = category.name,
        crop = crop,
        pestOrDisease = pestOrDisease,
        symptoms = symptoms,
        cropStage = cropStage,
        severity = severity,
        observationDate = observationDate,
        lastUpdatedDate = lastUpdatedDate,
        locationLabel = locationLabel,
        approxLat = approxLat,
        approxLng = approxLng,
        isDistrictLevelOnly = isDistrictLevelOnly,
        source = source,
        sourceUrl = sourceUrl,
        verificationNote = verificationNote,
        photoPath = photoPath,
        guidance = guidance,
        naturalAlternative = naturalAlternative,
        isUserOwned = isUserOwned,
        consentGiven = consentGiven,
        revisionNote = revisionNote,
        createdAt = nowIso()
    )

    private fun PestReportEntity.toRadarModel() = PestRadarReport(
        id = id,
        category = runCatching { PestReportCategory.valueOf(category) }.getOrDefault(PestReportCategory.UNVERIFIED_FARMER),
        crop = crop,
        pestOrDisease = pestOrDisease,
        symptoms = symptoms,
        cropStage = cropStage,
        severity = severity,
        observationDate = observationDate,
        lastUpdatedDate = lastUpdatedDate,
        locationLabel = locationLabel,
        approxLat = approxLat,
        approxLng = approxLng,
        isDistrictLevelOnly = isDistrictLevelOnly,
        source = source,
        sourceUrl = sourceUrl,
        verificationNote = verificationNote,
        photoPath = photoPath,
        guidance = guidance,
        naturalAlternative = naturalAlternative,
        isUserOwned = isUserOwned,
        consentGiven = consentGiven,
        revisionNote = revisionNote
    )
}
