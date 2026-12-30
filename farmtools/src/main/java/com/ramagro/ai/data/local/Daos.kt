package com.ramagro.ai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FarmDao {
    @Query("SELECT * FROM farms ORDER BY id DESC")
    fun observeFarms(): Flow<List<FarmEntity>>

    @Query("SELECT * FROM farms WHERE id = :id LIMIT 1")
    suspend fun findFarm(id: Long): FarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFarm(farm: FarmEntity): Long

    @Query("DELETE FROM farms WHERE id = :id")
    suspend fun deleteFarm(id: Long)
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary ORDER BY id DESC")
    fun observeDiary(): Flow<List<DiaryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DiaryEntity): Long

    @Query("DELETE FROM diary WHERE id = :id")
    suspend fun deleteEntry(id: Long)
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Query("SELECT COUNT(*) FROM reports")
    suspend fun countReports(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReports(reports: List<ReportEntity>)

    @Query("DELETE FROM reports WHERE id = :id")
    suspend fun deleteReport(id: String)
}

@Dao
interface PlotDao {
    @Query("SELECT * FROM plots ORDER BY id DESC")
    fun observePlots(): Flow<List<PlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlot(plot: PlotEntity): Long
}

@Dao
interface GrainLogDao {
    @Query("SELECT * FROM grain_logs ORDER BY id DESC")
    fun observeLogs(): Flow<List<GrainLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: GrainLogEntity): Long
}

@Dao
interface TokenDao {
    @Query("SELECT * FROM tokens ORDER BY id DESC")
    fun observeTokens(): Flow<List<TokenEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertToken(token: TokenEntity): Long
}

@Dao
interface CalculationDao {
    @Query("SELECT * FROM calculations ORDER BY id DESC")
    fun observeCalculations(): Flow<List<CalculationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalculation(calc: CalculationEntity): Long
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY id DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun countNotifications(): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE dedupeKey = :key")
    suspend fun countByDedupeKey(key: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY id ASC")
    fun observeChats(): Flow<List<ChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatEntity): Long

    @Query("DELETE FROM chats")
    suspend fun clearChats()
}

@Dao
interface FaqDao {
    @Query("SELECT * FROM faq")
    suspend fun getAllFaq(): List<FaqEntity>

    @Query("SELECT COUNT(*) FROM faq")
    suspend fun countFaq(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FaqEntity>)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE `key` = :key LIMIT 1")
    suspend fun getCache(key: String): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCache(cache: WeatherCacheEntity)
}

@Dao
interface PestReportDao {
    @Query("SELECT * FROM pest_reports ORDER BY observationDate DESC, createdAt DESC")
    fun observeReports(): Flow<List<PestReportEntity>>

    @Query("SELECT * FROM pest_reports WHERE crop = :crop AND pestOrDisease = :issue AND observationDate = :date LIMIT 1")
    suspend fun findDuplicate(crop: String, issue: String, date: String): PestReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: PestReportEntity)

    @Query("UPDATE pest_reports SET symptoms = :symptoms, severity = :severity, revisionNote = :note, lastUpdatedDate = :updated WHERE id = :id")
    suspend fun updateReport(id: String, symptoms: String, severity: String, note: String, updated: String)

    @Query("DELETE FROM pest_reports WHERE id = :id")
    suspend fun deleteReport(id: String)
}
