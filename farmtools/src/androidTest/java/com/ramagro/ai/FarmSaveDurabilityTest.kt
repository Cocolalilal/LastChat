package com.ramagro.ai

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.ramagro.ai.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

/** Actual on-disk Room transaction and restart persistence; never touches the user's DB. */
class FarmSaveDurabilityTest {
    @Test fun completeFarmDiaryAndPlotRecordsSurviveReopenAndFailedPlotPairRollsBack() = runBlocking(Dispatchers.IO) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "farm-save-test-${UUID.randomUUID()}.db"
        suspend fun withDb(block: suspend (RamAgroDatabase) -> Unit) {
            val db = Room.databaseBuilder(context, RamAgroDatabase::class.java, name).build()
            try { block(db) } finally { db.close() }
        }
        fun farm(code: String) = FarmEntity(name = "QA farm", crop = "गेहूँ", areaBigha = 1.0,
            areaAcre = 0.5, areaHectare = 0.2, areaSqm = 2000, plotCode = code, createdAt = "2026-12-30")
        fun plot(code: String) = PlotEntity(plotCode = code, name = "QA plot", crop = "गेहूँ",
            areaBigha = 1.0, areaAcre = 0.5, createdAt = "2026-12-30")
        try {
            withDb { db ->
                val farmId = db.farmDao().insertFarm(farm("manual"))
                assertTrue(farmId > 0)
                db.insertPlotAndFarm(plot("pair-ok"), farm("pair-ok").copy(crop = "सरसों"))
                // The first farm in DESC order is now the mustard field. Choose the
                // original wheat field explicitly, not whatever happens to be first.
                assertTrue(db.insertDiaryForFarm(farmId, "Irrigation", "QA saved note", "2026-12-30", "2026-12-30") > 0)
                assertTrue(db.insertDiaryForFarm(null, "General note", "QA unassigned note", "2026-12-30", "2026-12-30") > 0)
                assertTrue(db.grainLogDao().insertLog(GrainLogEntity(crop = "गेहूँ", areaBigha = 1.0,
                    seedKg = 12.5, totalSeeds = 1234, createdAt = "2026-12-30")) > 0)
            }
            withDb { db ->
                assertEquals(setOf("manual", "pair-ok"), db.farmDao().observeFarms().first().map { it.plotCode }.toSet())
                val entries = db.diaryDao().observeDiary().first()
                val chosen = entries.single { it.note == "QA saved note" }
                val manualFarm = db.farmDao().observeFarms().first().single { it.plotCode == "manual" }
                assertEquals(manualFarm.id, chosen.farmId)
                assertEquals("गेहूँ", chosen.crop)
                val general = entries.single { it.note == "QA unassigned note" }
                assertEquals(0L, general.farmId)
                assertTrue(general.crop.isEmpty())
                assertNotNull(runCatching {
                    db.insertDiaryForFarm(Long.MAX_VALUE, "Missing", "must not save", "2026-12-30", "2026-12-30")
                }.exceptionOrNull())
                assertEquals(2, db.diaryDao().observeDiary().first().size)
                val seed = db.grainLogDao().observeLogs().first().single()
                assertEquals(1234, seed.totalSeeds)
                assertEquals(12.5, seed.seedKg, 0.0)
                assertEquals("pair-ok", db.plotDao().observePlots().first().single().plotCode)
                db.openHelper.writableDatabase.execSQL(
                    "CREATE TRIGGER reject_test_pair BEFORE INSERT ON farms WHEN NEW.plotCode = 'pair-fail' BEGIN SELECT RAISE(ABORT, 'test failure'); END"
                )
                val failure = runCatching { db.insertPlotAndFarm(plot("pair-fail"), farm("pair-fail")) }.exceptionOrNull()
                assertNotNull(failure)
                assertEquals(setOf("manual", "pair-ok"), db.farmDao().observeFarms().first().map { it.plotCode }.toSet())
                assertEquals("pair-ok", db.plotDao().observePlots().first().single().plotCode)
            }
            withDb { db ->
                assertEquals(2, db.farmDao().observeFarms().first().size)
                assertEquals(1, db.plotDao().observePlots().first().size)
                assertEquals(2, db.diaryDao().observeDiary().first().size)
                assertEquals(1, db.grainLogDao().observeLogs().first().size)
            }
        } finally {
            context.deleteDatabase(name)
        }
        Unit
    }
}
