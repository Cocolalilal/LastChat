package com.ramagro.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FarmEntity::class,
        DiaryEntity::class,
        ReportEntity::class,
        PlotEntity::class,
        GrainLogEntity::class,
        TokenEntity::class,
        CalculationEntity::class,
        NotificationEntity::class,
        ChatEntity::class,
        FaqEntity::class,
        WeatherCacheEntity::class,
        PestReportEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class RamAgroDatabase : RoomDatabase() {
    abstract fun farmDao(): FarmDao
    abstract fun diaryDao(): DiaryDao
    abstract fun reportDao(): ReportDao
    abstract fun plotDao(): PlotDao
    abstract fun grainLogDao(): GrainLogDao
    abstract fun tokenDao(): TokenDao
    abstract fun calculationDao(): CalculationDao
    abstract fun notificationDao(): NotificationDao
    abstract fun chatDao(): ChatDao
    abstract fun faqDao(): FaqDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun pestReportDao(): PestReportDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE farms ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE farms ADD COLUMN polygonJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE farms ADD COLUMN perimeterM INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notifications ADD COLUMN dedupeKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE weather_cache ADD COLUMN expiresAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE weather_cache ADD COLUMN lastModifiedHeader TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE weather_cache ADD COLUMN etagHeader TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pest_reports (
                        id TEXT NOT NULL PRIMARY KEY,
                        category TEXT NOT NULL,
                        crop TEXT NOT NULL,
                        pestOrDisease TEXT NOT NULL,
                        symptoms TEXT NOT NULL,
                        cropStage TEXT NOT NULL,
                        severity TEXT NOT NULL,
                        observationDate TEXT NOT NULL,
                        lastUpdatedDate TEXT NOT NULL,
                        locationLabel TEXT NOT NULL,
                        approxLat REAL,
                        approxLng REAL,
                        isDistrictLevelOnly INTEGER NOT NULL,
                        source TEXT NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        verificationNote TEXT NOT NULL,
                        photoPath TEXT NOT NULL,
                        guidance TEXT NOT NULL,
                        naturalAlternative TEXT NOT NULL,
                        isUserOwned INTEGER NOT NULL,
                        consentGiven INTEGER NOT NULL,
                        revisionNote TEXT NOT NULL,
                        createdAt TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: RamAgroDatabase? = null

        fun getInstance(context: Context): RamAgroDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RamAgroDatabase::class.java,
                    "ram_agro_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/** A plot and its farm record are one user-requested save: neither may commit alone. */
internal suspend fun RamAgroDatabase.insertPlotAndFarm(plot: PlotEntity, farm: FarmEntity) {
    withTransaction {
        check(plotDao().insertPlot(plot) > 0)
        check(farmDao().insertFarm(farm) > 0)
    }
}

/** Use the explicitly selected existing field, read its real crop atomically, or save
 * as a clearly unassigned general diary entry. Never guess the first farm or crop. */
internal suspend fun RamAgroDatabase.insertDiaryForFarm(
    farmId: Long?, activity: String, note: String, date: String, createdAt: String,
): Long = withTransaction {
    val farm = farmId?.let { id ->
        require(id > 0)
        requireNotNull(farmDao().findFarm(id)) { "Selected farm no longer exists" }
    }
    diaryDao().insertEntry(DiaryEntity(
        farmId = farm?.id ?: 0L,
        crop = farm?.crop.orEmpty(),
        activity = activity,
        note = note,
        date = date,
        createdAt = createdAt,
    )).also { check(it > 0) }
}
