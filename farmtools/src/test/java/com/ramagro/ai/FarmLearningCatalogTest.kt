package com.ramagro.ai
import com.ramagro.ai.data.seed.AgriData
import org.junit.Assert.*
import org.junit.Test
class FarmLearningCatalogTest {
    @Test fun staticLibraryPreservesOriginalCautiousReferences() {
        val cards = FarmLearningCatalog.cards
        assertEquals(cards.size, cards.map { it.id }.toSet().size)
        val crops = cards.filter { it.kind == FarmLearningKind.CROP_HEALTH }
        val notes = cards.filter { it.kind == FarmLearningKind.FIELD_NOTE }
        assertEquals(CropDiseaseReference.cards.map { it.source }, crops.map { it.url })
        assertEquals(AgriData.CERTIFIED_FAQ_SEED.distinctBy { "${it.crop}|${it.topic}" }.map { it.answer }, notes.map { it.body })
        assertTrue(notes.all { it.url == FarmVisionDraft.KVK })
        assertTrue(cards.all { it.title.isNotBlank() && it.body.isNotBlank() && it.url.startsWith("https://") })
    }
}
