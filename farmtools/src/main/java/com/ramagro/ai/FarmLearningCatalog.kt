package com.ramagro.ai

import com.ramagro.ai.data.seed.AgriData

/** Static learning only: no chatbot, generated answer, personal record or automatic request. */
internal enum class FarmLearningKind { CROP_HEALTH, FIELD_NOTE }
internal data class FarmLearningCard(val id: String, val title: String, val body: String,
    val kind: FarmLearningKind, val url: String)
internal object FarmLearningCatalog {
    val cards: List<FarmLearningCard> = CropDiseaseReference.cards.mapIndexed { index, card ->
        FarmLearningCard("crop_$index", "${card.crop} · ${card.disease}",
            "${card.signs} ${card.differential}", FarmLearningKind.CROP_HEALTH, card.source)
    } + AgriData.CERTIFIED_FAQ_SEED.distinctBy { "${it.crop}|${it.topic}" }.mapIndexed { index, note ->
        // Bundled field notes are not asserted to be retrieved KVK content; the link is for verification.
        FarmLearningCard("note_$index", "${note.crop} · ${note.topic}", note.answer, FarmLearningKind.FIELD_NOTE,
            FarmVisionDraft.KVK)
    }
}
