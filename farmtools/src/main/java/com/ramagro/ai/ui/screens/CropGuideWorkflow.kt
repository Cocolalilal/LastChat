package com.ramagro.ai.ui.screens

/** UI-only choices. Never infer a disease, severity or treatment from a photo or a stored chat API key. */
private val modes = setOf("disease", "pest", "nutrient", "weed", "plant")
private val parts = setOf("leaf", "stem", "fruit", "root")
internal fun guideMode(id: String) = id.takeIf { it in modes } ?: "disease"
internal fun canOpenCropGuide(mode: String, crop: String, part: String, confirmed: Boolean, saving: Boolean) =
    !saving && confirmed && mode in modes && crop.isNotBlank() && part in parts

// Store the original multilingual crop ID; translate only the visual label.
internal fun cropEnglish(id: String): String = when (id) {
    "गेहूँ" -> "Wheat"
    "सरसों" -> "Mustard"
    "टमाटर" -> "Tomato"
    "प्याज़" -> "Onion"
    "धान" -> "Rice"
    "बाजरा" -> "Pearl millet"
    "कपास" -> "Cotton"
    "चना" -> "Chickpea"
    "अन्य / पक्का नहीं" -> "Other / unsure"
    else -> id
}
