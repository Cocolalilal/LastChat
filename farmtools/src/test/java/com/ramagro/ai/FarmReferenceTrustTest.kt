package com.ramagro.ai

import com.ramagro.ai.data.repository.FarmReferenceTrust
import com.ramagro.ai.data.seed.AgriData
import org.junit.Assert.*
import org.junit.Test

class FarmReferenceTrustTest {
    @Test fun everyModeCreatesUnassessedWorksheetRatherThanDiagnosis() {
        listOf("disease", "pest", "nutrient", "weed", "plant").forEach { mode ->
            val report = FarmReferenceTrust.observation("rep_test", mode, "गेहूँ", "leaf", "photo", "Sikar", "time")
            assertEquals(mode, report.category)
            assertEquals("unknown", report.severity)
            assertEquals(FarmReferenceTrust.SOURCE, report.source)
            assertEquals("photo", report.imagePath)
            assertEquals("गेहूँ", report.crop)
            assertTrue(report.chemical.amount.isEmpty())
            assertTrue(report.organic.amount.isEmpty())
            assertFalse(report.diseaseName.contains("Yellow Rust"))
        }
    }

    @Test fun unknownModeAndBlankCropNeverInventACropOrDisease() {
        val report = FarmReferenceTrust.observation("rep_test", "unknown", "", "", "", "", "time")
        assertEquals("plant", report.category)
        assertTrue(report.crop.contains("Not identified"))
        assertTrue(report.imagePath.isEmpty())
    }

    @Test fun noBundledUserHistoryAndOnlyReservedExampleIdsExcluded() {
        assertTrue(AgriData.INITIAL_REPORTS.isEmpty())
        assertTrue(AgriData.INITIAL_POSTS.isEmpty())
        assertTrue(FarmReferenceTrust.isBundledExample("rep_1"))
        assertTrue(FarmReferenceTrust.isBundledExample("rep_2"))
        assertFalse(FarmReferenceTrust.isBundledExample("rep_125"))
    }

    @Test fun dealerReferenceNumbersAndStockAreNotFabricated() {
        assertTrue(AgriData.OFFLINE_DEALERS.isEmpty())
        assertTrue(AgriData.OFFLINE_MANDI.isEmpty())
        assertTrue(AgriData.OFFLINE_PRODUCTS.isEmpty())
    }

    @Test fun faqOnlyUsesBundledNonPrescriptiveSource() {
        val dose = Regex("\\d+\\s*(?:ml|mg|gram|ग्राम|kg|किलो)", RegexOption.IGNORE_CASE)
        assertTrue(AgriData.CERTIFIED_FAQ_SEED.all { it.source.contains("Bundled reference") })
        assertTrue(AgriData.CERTIFIED_FAQ_SEED.none { dose.containsMatchIn(it.answer) })
    }
}
