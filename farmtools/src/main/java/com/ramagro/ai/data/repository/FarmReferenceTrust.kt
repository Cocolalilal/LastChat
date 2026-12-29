package com.ramagro.ai.data.repository

import com.ramagro.ai.data.model.ScanReport
import com.ramagro.ai.data.model.TreatmentOption

/** Independent of image bytes: a selected observation worksheet, never an image classifier. */
internal object FarmReferenceTrust {
    const val SOURCE = "offline_observation_reference"
    private val noPrescription = TreatmentOption(
        "Not assessed / पुष्टि शेष", "Reference only", "", "", "", ""
    )

    fun observation(
        id: String, category: String, crop: String, affectedPart: String,
        imagePath: String, location: String, createdAt: String
    ): ScanReport {
        val mode = category.takeIf { it in setOf("disease", "pest", "nutrient", "weed", "plant") } ?: "plant"
        val title = when (mode) {
            "disease" -> "Disease observation / रोग अवलोकन"
            "pest" -> "Pest observation / कीट अवलोकन"
            "nutrient" -> "Nutrient observation / पोषण अवलोकन"
            "weed" -> "Weed observation / खरपतवार अवलोकन"
            else -> "Plant observation / पौधा अवलोकन"
        }
        val cropName = crop.trim().ifEmpty { "Not identified / पहचान शेष" }
        val checklist = when (mode) {
            "disease" -> listOf("Record spots, color and affected leaves. / धब्बे, रंग और प्रभावित पत्तियाँ नोट करें।")
            "pest" -> listOf("Record visible insects, eggs or feeding damage. / दिखाई देने वाले कीट, अंडे या क्षति नोट करें।")
            "nutrient" -> listOf("Record leaf discoloration, irrigation and recent fertilizer history; arrange a soil test. / रंग, सिंचाई और खाद का विवरण रखें; मृदा जाँच कराएँ।")
            "weed" -> listOf("Photograph the whole plant, leaf and stem; confirm its identity first. / पूरे पौधे, पत्ती और तने की फोटो लें; पहचान की पुष्टि करें।")
            else -> listOf("Photograph the whole plant and leaf; confirm identity with a local expert. / पूरे पौधे और पत्ती की फोटो लें; विशेषज्ञ से पहचान की पुष्टि करें।")
        }
        return ScanReport(
            id = id, crop = cropName, category = mode, diseaseName = title,
            subtitle = if (imagePath.isBlank()) "Observation saved without photo; no diagnosis / बिना फ़ोटो अवलोकन, निदान नहीं"
                else "Photo saved; no image diagnosis / फ़ोटो सुरक्षित, निदान नहीं",
            severity = "unknown", affectedPart = affectedPart,
            location = location, imagePath = imagePath, source = SOURCE,
            chemical = noPrescription, organic = noPrescription,
            tips = checklist + "Consult KVK or Kisan Call Centre before selecting a treatment. / उपाय चुनने से पहले KVK या किसान कॉल सेंटर से पुष्टि करें।",
            createdAt = createdAt
        )
    }

    /** These IDs are exclusively the bundled fake examples, never timestamp/UUID user reports. */
    fun isBundledExample(id: String): Boolean = id in setOf("rep_1", "rep_2")
}
