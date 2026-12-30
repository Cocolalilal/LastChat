package com.ramagro.ai.ui.screens

import java.util.Locale

internal enum class FarmToolGroup(val english: String, val hindi: String) {
    FIELD("Field & weather", "खेत और मौसम"),
    PERSONAL("My records", "मेरे रिकॉर्ड"),
    CALCULATORS("Calculators & planning", "गणना और योजना"),
    GUIDES("Guides & official resources", "मार्गदर्शन और सरकारी सेवाएँ"),
    SETTINGS("Preferences", "प्राथमिकताएँ");

    fun label(en: Boolean) = if (en) english else hindi
}

internal data class FarmToolItem(
    val route: String,
    val group: FarmToolGroup,
    val english: String,
    val hindi: String,
    val englishDetail: String,
    val hindiDetail: String,
    val keywords: String
) {
    fun title(en: Boolean) = if (en) english else hindi
    fun detail(en: Boolean) = if (en) englishDetail else hindiDetail
    fun matches(query: String): Boolean {
        val candidate = listOf(english, hindi, englishDetail, hindiDetail, keywords).joinToString(" ").lowercase(Locale.ROOT)
        return query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotBlank() }.all(candidate::contains)
    }
}

/** Every visible destination is either a local working tool or an explicitly named reference.
 * Market and dealer examples were retired; real portal links are separate user-initiated actions.
 */
internal object FarmToolCatalog {
    val items = listOf(
        FarmToolItem("weather", FarmToolGroup.FIELD, "Weather", "मौसम", "Optional town forecast", "नगर का वैकल्पिक पूर्वानुमान", "forecast rain temperature humidity बारिश तापमान हवा"),
        FarmToolItem("calendar", FarmToolGroup.FIELD, "Crop Calendar", "फसल कैलेंडर", "Saved crops and sowing dates", "सहेजी फसल और बुवाई तिथियाँ", "calendar sowing crop planning dates कैलेंडर बुवाई"),
        FarmToolItem("scanner", FarmToolGroup.FIELD, "Crop observation", "फ़सल अवलोकन", "Save a photo and field notes", "फ़ोटो और खेत का विवरण सहेजें", "crop scan camera leaf pest nutrient plant id स्कैन पत्ती फोटो रोग"),
        FarmToolItem("radar", FarmToolGroup.FIELD, "Pest observations", "कीट अवलोकन", "Local sightings and optional weather risk", "स्थानीय अवलोकन और मौसम जोखिम", "pest radar disease कीट रोग रडार"),
        FarmToolItem("map", FarmToolGroup.FIELD, "Field map", "खेत का नक्शा", "Offline boundary measurement and GPS", "ऑफ़लाइन सीमाएँ और GPS माप", "plot geolocation area boundary map जमीन खसरा नाप"),
        FarmToolItem("farms", FarmToolGroup.PERSONAL, "My farms & diary", "मेरे खेत और डायरी", "Plots, crops, and activity history", "खेत, फसल और गतिविधि रिकॉर्ड", "farm diary irrigation record plot खेत फसल सिंचाई"),
        FarmToolItem("diary", FarmToolGroup.PERSONAL, "Farm Diary", "खेती डायरी", "Record and review farm activities", "खेती के काम दर्ज करें", "diary activity irrigation history डायरी सिंचाई"),
        FarmToolItem("reports", FarmToolGroup.PERSONAL, "Saved records", "सहेजे गए रिकॉर्ड", "Observations, plot QR, calculations and slips", "अवलोकन, प्लॉट QR, गणना और पर्चियाँ", "history scans reports records reports QR रिपोर्ट इतिहास"),
        FarmToolItem("community", FarmToolGroup.PERSONAL, "Private discussion notes", "निजी चर्चा नोट्स", "On-device questions and replies", "फ़ोन में प्रश्न और जवाब", "community notes discussion questions farmer किसान चर्चा समुदाय"),
        FarmToolItem("calculator", FarmToolGroup.CALCULATORS, "Fertilizer calculator", "खाद कैलकुलेटर", "NPK arithmetic using chosen inputs", "आपके चुने इनपुट से NPK गणना", "urea dap mop npk fertilizer खाद उर्वरक"),
        FarmToolItem("graincalc", FarmToolGroup.CALCULATORS, "Seed, water & area", "बीज, पानी और क्षेत्रफल", "Seed estimates, water volume, unit conversion", "बीज अनुमान, जल आयतन और इकाई बदलें", "seed soil water irrigation bigha acre area converter बीघा एकड़ बीज पानी"),
        FarmToolItem("token", FarmToolGroup.CALCULATORS, "Local fertilizer slip", "स्थानीय खाद पर्ची", "Personal QR slip, not an official booking", "निजी QR पर्ची, सरकारी बुकिंग नहीं", "token qr slip dealer supplier खाद पर्ची टोकन"),
        FarmToolItem("natural", FarmToolGroup.GUIDES, "Natural farming", "प्राकृतिक खेती", "ICAR training topics and your quantity calculator", "ICAR प्रशिक्षण संदर्भ और आपकी मात्रा गणना", "natural organic jeevamrit neem organic जैविक जीवामृत नीम"),
        FarmToolItem("agrigpt", FarmToolGroup.GUIDES, "Farming references", "खेती के संदर्भ", "Read source-linked guides and field notes", "स्रोत सहित मार्गदर्शिका और खेत नोट पढ़ें", "reference guides crop health notes संदर्भ खेती फसल स्वास्थ्य"),
        FarmToolItem("schemes", FarmToolGroup.GUIDES, "Government schemes", "सरकारी योजनाएँ", "Check eligibility on official portals", "आधिकारिक पोर्टल पर पात्रता जाँचें", "pmkisan pmfby kcc government subsidies योजना बीमा अनुदान"),
        FarmToolItem("articles", FarmToolGroup.GUIDES, "Learning guides", "खेती के लेख", "Read bundled reference articles", "ऑफ़लाइन संदर्भ लेख पढ़ें", "articles learning news पढ़ाई लेख कृषि ज्ञान"),
        FarmToolItem("notifications", FarmToolGroup.SETTINGS, "Local notices", "स्थानीय सूचनाएँ", "On-device notices and forecast reminders", "फ़ोन की सूचनाएँ और मौसम संकेत", "alerts notifications reminder नोटिफिकेशन"),
        FarmToolItem("profile", FarmToolGroup.SETTINGS, "Farm profile", "खेती प्रोफ़ाइल", "Identity, settings, and saved records", "नाम, सेटिंग्स और रिकॉर्ड", "profile account identity settings नाम प्रोफ़ाइल")
    )
    fun search(query: String): List<FarmToolItem> =
        if (query.isBlank()) emptyList() else items.filter { it.matches(query) }
}

internal fun localInitial(name: String, en: Boolean): String {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return if (en) "F" else "क"
    val first = java.text.BreakIterator.getCharacterInstance().apply { setText(trimmed) }
    first.first()
    val end = first.next()
    return if (end == java.text.BreakIterator.DONE) trimmed else trimmed.substring(0, end).uppercase(java.util.Locale.ROOT)
}
