package com.ramagro.ai

import com.ramagro.ai.data.local.CalculationEntity
import com.ramagro.ai.data.local.GrainLogEntity
import org.junit.Assert.*
import org.junit.Test

class FarmPageAskTest {
    @Test fun everyTypedFarmEntryHasBilingualPrefill() {
        FarmEntry.entries.forEach { entry ->
            val en = requireNotNull(FarmPageAsk.question(entry.route, true))
            val hi = requireNotNull(FarmPageAsk.question(entry.route, false))
            assertTrue(en.isNotBlank() && hi.isNotBlank())
            assertNotEquals(en, hi)
        }
        assertNull(FarmPageAsk.question("private://gps/secret", true))
        assertFalse("scanner" in FarmPageAsk.footerRoutes)
        assertTrue(FarmPageAsk.footerRoutes.all { it in FarmDestinations.pages })
    }

    @Test fun selectedCalculationSummaryIsNumericNotPrivate() {
        val npk = CalculationEntity(id=9191, type="npk", crop="गेहूँ", area=2.0, unitLabel="एकड़", ureaKg=40, dapKg=20, mopKg=10, createdAt="PRIVATE-NAME")
        val summary = requireNotNull(FarmAskDraft.calculationSummary(npk))
        assertTrue(summary.contains("urea 40 kg")); assertTrue(summary.contains("NOT a recommendation"))
        assertFalse(summary.contains("9191")); assertFalse(summary.contains("PRIVATE-NAME"))
        assertNull(FarmAskDraft.calculationSummary(npk.copy(unitLabel="PRIVATE-GPS")))
        assertNull(FarmAskDraft.calculationSummary(npk.copy(area=Double.NaN)))
        val seed = GrainLogEntity(crop="PRIVATE-NAME", areaBigha=2.0, seedKg=15.0, totalSeeds=100, createdAt="PRIVATE-DATE")
        val seedText = requireNotNull(FarmAskDraft.seedSummary(seed))
        assertTrue(seedText.contains("15.00 kg")); assertFalse(seedText.contains("PRIVATE"))
        assertNull(FarmAskDraft.seedSummary(seed.copy(seedKg=Double.NaN)))
        assertNull(FarmAskDraft.recordsSummary(0,0,0,0,0))
        assertTrue(FarmAskDraft.recordsSummary(1,2,3,4,5)!!.contains("No record content"))
        assertFalse(FarmAskDraft.build("Question",null,null,null)!!.contains("Saved fertilizer calculation"))
        assertTrue(FarmAskDraft.build("Question",null,null,null,page=summary)!!.contains("Saved fertilizer calculation"))
    }

    @Test fun onlyRecognizedReviewedLocalSummariesRequireNoExternalTools() {
        val plain = requireNotNull(FarmAskDraft.build("Explain wheat rust", null, null, null))
        assertFalse(FarmAskDraftContract.containsReviewedLocalSummary(plain))
        val withSummary = requireNotNull(FarmAskDraft.build("Review area", null, null, "Local farm summary: 2 saved plots"))
        assertTrue(FarmAskDraftContract.containsReviewedLocalSummary(withSummary))
        assertTrue(FarmAskDraftContract.containsReviewedLocalSummary("Farm question: Review my records\n\nLocal saved record counts only: 2 crop observations"))
        assertFalse(FarmAskDraftContract.containsReviewedLocalSummary("Explain the text Local farm summary:"))
        assertFalse(FarmAskDraftContract.containsReviewedLocalSummary("Farm question: " + "x".repeat(4000)))
    }
    @Test fun calendarAndRegionSummariesOnlyAppearWhenExplicitlySelected() {
        val date = java.time.LocalDate.of(2026, 12, 3)
        assertNull(FarmAskDraft.calendarSummary(null, listOf("गेहूँ")))
        assertNull(FarmAskDraft.calendarSummary(date, emptyList()))
        val summary = requireNotNull(FarmAskDraft.calendarSummary(date, listOf("गेहूँ", "PRIVATE-FARM-NAME")))
        assertTrue(summary.contains("2026-12-03")); assertTrue(summary.contains("गेहूँ")); assertFalse(summary.contains("PRIVATE"))
        val region = "Selected public town for crop advice (not device GPS): Sikar, Rajasthan."
        assertFalse(FarmAskDraft.build("Question",null,null,null)!!.contains("Sikar"))
        assertTrue(FarmAskDraft.build("Question",null,null,null,page=summary,region=region)!!.contains("Sikar"))
        // Either selected summary alone is still reviewed context and must not be
        // forwarded to external tools. Plain text/public search without a summary is unchanged.
        assertTrue(FarmAskDraftContract.containsReviewedLocalSummary(FarmAskDraft.build("Question",null,null,null,page=summary)!!))
        assertTrue(FarmAskDraftContract.containsReviewedLocalSummary(FarmAskDraft.build("Question",null,null,null,region=region)!!))
        assertFalse(FarmAskDraftContract.containsReviewedLocalSummary("Explain Selected public town for crop advice"))
    }
}
