package com.ramagro.ai

/** Small offline index of independently paraphrased field observations, not a diagnosis model.
 *  No image dataset, model weights, network requests, or personal information are included. */
internal object CropDiseaseReference {
    private const val TNAU = "https://agritech.tnau.ac.in/crop_protection/"
    data class Card(val crop: String, val aliases: Set<String>, val disease: String,
        val signs: String, val differential: String, val source: String, val ontologyId: String? = null)
    private val rice = setOf("धान", "चावल", "rice", "paddy", "dhan")
    val cards = listOf(
        Card("गेहूँ", setOf("गेहूँ", "गेहूं", "गेहू", "wheat", "gehu", "gehun"),
            "Stripe (yellow) rust", "Yellow-orange pustules arranged in long stripes on leaves.",
            "General yellowing without pustules may be nutrient or water stress.",
            TNAU + "wheat/crop_prot_crop%20diseases_cereals_wheat_3.html"),
        Card("सरसों", setOf("सरसों", "सरसो", "mustard", "sarson", "sarso"),
            "White rust", "Pale raised blisters below leaves; floral structures can become distorted.",
            "Inspect the underside; leaf discoloration alone is nonspecific.",
            TNAU + "mustard_diseases/mustard_d3.html"),
        Card("टमाटर", setOf("टमाटर", "tomato", "tamatar"),
            "Early blight", "Brown lesions may have target-like rings and yellow surrounding tissue.",
            "Compare with other leaf spots; check whether older foliage was affected first.",
            TNAU + "tomato_diseases_2.html"),
        Card("प्याज़", setOf("प्याज़", "प्याज", "onion", "pyaz", "pyaaz"),
            "Purple blotch", "Pale specks can develop into dark ringed lesions and leaf dieback.",
            "Inspect leaf tips and progression; thrips injury or other diseases can resemble damaged foliage.",
            TNAU + "onion_diseases_7.html"),
        Card("धान", rice, "Rice blast", "Elongated, taper-ended lesions with a pale centre and darker border.",
            "Brown spot lesions are generally rounder; inspect affected collars as well.",
            "https://www.knowledgebank.irri.org/training/fact-sheets/pest-management/diseases/item/blast-leaf-collar", "PDO:0000031"),
        Card("धान", rice, "Rice brown spot", "Brown, relatively round leaf spots may have yellow margins.",
            "Compare lesion shape with blast; check crop nutrition and plant stage.",
            "https://www.knowledgebank.irri.org/training/fact-sheets/pest-management/diseases/item/brown-spot", "PDO:0000033"),
        Card("धान", rice, "Bacterial leaf blight", "Leaf-edge wet-looking lesions can extend into straw-coloured blighting.",
            "Look for progression from the margin; leaf burn and other blights can look similar.",
            TNAU + "rice_diseases/rice_3.html", "PDO:0000014"),
        Card("बाजरा", setOf("बाजरा", "pearl millet", "bajra", "cumbu"),
            "Downy mildew (green ear)", "Pale areas may have white growth underneath; ears can become leafy.",
            "Check the underside and the ear; yellowing alone cannot establish infection.",
            TNAU + "cumbu_disease/cumbu_1.html"),
        Card("कपास", setOf("कपास", "cotton", "kapas"),
            "Bacterial blight", "Angular dark, wet-looking leaf spots may extend to veins, stems or bolls.",
            "Inspect the underside and stems; other leaf spots or physical injury remain possible.",
            TNAU + "cotton_diseases/cotton_d9.html"),
        Card("चना", setOf("चना", "chickpea", "bengal gram", "chana"),
            "Fusarium wilt", "Drooping plants often occur in patches; internal stem tissue can darken.",
            "Compare with dry root rot and water stress; a wilted plant photo alone is inadequate.",
            TNAU + "chickpea_disease/chickpea_6.html"),
        Card("मक्का", setOf("मक्का", "maize", "corn", "makka"),
            "Turcicum leaf blight", "Long tan lesions taper toward their ends.",
            "Compare with other maize leaf blights and physical injury.",
            TNAU + "maize_disease_new/maize_2.html"),
    )
    private fun containsAlias(text: String, alias: String) = Regex(
        "(?<![\\p{L}\\p{M}\\p{N}])" + Regex.escape(alias) + "(?![\\p{L}\\p{M}\\p{N}])",
        RegexOption.IGNORE_CASE).containsMatchIn(text)
    private val diseaseWords = setOf("disease", "diseases", "rust", "blight", "wilt", "spot", "lesion", "fungus",
        "mildew", "rot", "symptoms", "रोग", "बीमारी", "बिमारी", "पीला", "झुलसा", "धब्बे", "मुरझा", "rog", "bimari")
    fun forSelectedCrop(crop: String) = cards.filter { it.crop == crop }
    fun forQuestion(question: String, observation: String?): List<Card> {
        if (!diseaseWords.any { containsAlias(question, it) } && observation?.contains("category disease;") != true) return emptyList()
        return cards.filter { card -> card.aliases.any { containsAlias(question, it) } ||
            observation?.contains("crop ${card.crop};") == true }.take(3)
    }

    fun prompt(cards: List<Card>, maxChars: Int = 1350): String? {
        if (cards.isEmpty() || maxChars < 250) return null
        val prefix = "Offline reference checks (examples, not diagnoses or live retrieval). Compare with actual visible evidence, include other possible causes, cite a matching source only, and ask KVK to verify. "
        val lines = cards.map { card -> "${card.disease}: ${card.signs} Cross-check: ${card.differential} Source: ${card.source}" +
            (card.ontologyId?.let { " (Planteome preliminary $it)" } ?: "") }
        val selected = mutableListOf<String>()
        for (line in lines) {
            if (prefix.length + selected.sumOf { it.length + 1 } + line.length + 1 <= maxChars) selected.add(line)
        }
        if (selected.isEmpty()) return null
        return prefix + selected.joinToString("\n")
    }
}
