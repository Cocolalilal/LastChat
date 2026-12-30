package com.ramagro.ai

import org.junit.Assert.*
import org.junit.Test
import com.ramagro.ai.data.seed.AgriData

class CropDiseaseReferenceTest {
    @Test fun everyKnownScannerCropHasARealSourceReference() {
        for (crop in AgriData.SCAN_CROPS.dropLast(1)) {
            val cards = CropDiseaseReference.forSelectedCrop(crop)
            assertTrue(crop, cards.isNotEmpty())
            assertTrue(cards.all { it.source.startsWith("https://") && it.signs.isNotBlank() })
        }
        assertEquals(11, CropDiseaseReference.cards.size)
        assertEquals(9, CropDiseaseReference.cards.map { it.crop }.distinct().size)
    }
    @Test fun reviewedDiseasePhotosHaveReferenceButOcrAndPestDoNot() {
        val disease = FarmVisionDraft.prompt("धान", "leaf", "disease", false, true)
        assertTrue(disease.contains("Offline reference checks"))
        assertTrue(disease.contains("Rice blast")); assertTrue(disease.contains("not diagnoses"))
        assertTrue(FarmAskDraftContract.validDraft(disease))
        assertFalse(FarmVisionDraft.prompt("धान", "leaf", "disease", true, true).contains("Offline reference checks"))
        assertFalse(FarmVisionDraft.prompt("धान", "leaf", "pest", false, true).contains("Offline reference checks"))
        assertFalse(FarmVisionDraft.prompt("SECRET", "leaf", "disease", false, true).contains("Offline reference checks"))
    }
    @Test fun relevantStaticCardsDoNotEchoPrivateText() {
        val cards = CropDiseaseReference.forQuestion("wheat rust symptoms secret GPS 26.12345", null)
        assertEquals(listOf("Stripe (yellow) rust"), cards.map { it.disease })
        val prompt = CropDiseaseReference.prompt(cards)!!
        assertFalse(prompt.contains("GPS")); assertFalse(prompt.contains("26.12345"))
        assertTrue(prompt.contains("https://agritech.tnau.ac.in/"))
        assertTrue(CropDiseaseReference.forQuestion("weather for wheat", null).isEmpty())
        assertTrue(CropDiseaseReference.forQuestion("sweatwheat rust", null).isEmpty())
        assertTrue(CropDiseaseReference.forQuestion("रोग", "Saved observation (not image diagnosis): crop चना; category disease; plant part root.").any { it.crop == "चना" })
        assertNull(CropDiseaseReference.prompt(cards, maxChars = 100))
    }
    @Test fun actualFarmQuestionDraftContainsCitationsOnlyWhenRelevant() {
        val draft = FarmAskDraft.build("सरसों का रोग", null, null, null)!!
        assertTrue(draft.contains("White rust"))
        assertTrue(draft.contains("Offline reference checks"))
        assertTrue(FarmAskDraftContract.validDraft(draft))
        assertFalse(FarmAskDraft.build("weather for wheat", null, null, null)!!.contains("Offline reference checks"))
    }
}
