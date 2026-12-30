package com.ramagro.ai

/** Public fixed topics only. Do not interpolate names, GPS, photos, notes, or report text into a prefill. */
internal object FarmPageAsk {
    private val topics = mapOf(
        "home" to ("Help me with farming." to "खेती में मेरी मदद करें।"),
        "weather" to ("Help interpret the forecast for irrigation and field work." to "सिंचाई और खेत के काम के लिए मौसम समझाइए।"),
        "map" to ("Help me understand field area and measurement units." to "खेत का क्षेत्रफल और माप की इकाइयाँ समझाइए।"),
        "calendar" to ("Help plan crop activities from my actual sowing date." to "असली बुवाई तिथि से फसल के कामों की योजना बनाइए।"),
        "calculator" to ("Help review a fertilizer calculation using crop, area and soil-test inputs." to "फसल, क्षेत्रफल और मिट्टी जाँच के आधार पर खाद की गणना समझाइए।"),
        "graincalc" to ("Help calculate seed and water needs using my crop, area and chosen rates." to "फसल, क्षेत्रफल और चुनी दर से बीज व पानी की गणना समझाइए।"),
        "radar" to ("Help identify possible pest problems and what I should observe next." to "कीट की संभावित समस्या और आगे क्या देखना चाहिए, समझाइए।"),
        "scanner" to ("Help me inspect crop symptoms." to "फसल के लक्षण समझने में मदद करें।"),
        "farms" to ("Help organize and plan farming activities." to "खेती के काम व्यवस्थित करने और योजना बनाने में मदद करें।"),
        "diary" to ("Help organize my farm diary and plan next activities." to "खेती की डायरी और आगे के कामों की योजना में मदद करें।"),
        "schemes" to ("Help me understand government farming schemes and official application steps." to "सरकारी कृषि योजनाएँ और आधिकारिक आवेदन प्रक्रिया समझाइए।"),
        "reports" to ("Help me understand my saved farming records." to "मेरे सहेजे कृषि रिकॉर्ड समझने में मदद करें।"),
        "report" to ("Help me interpret a saved crop observation." to "सहेजे फसल अवलोकन को समझने में मदद करें।"),
        "token" to ("Explain how to use a personal fertilizer slip, not an official booking." to "निजी खाद पर्ची का उपयोग समझाइए, यह सरकारी बुकिंग नहीं है।"),
        "natural" to ("Explain safe natural farming practices and relevant official references." to "सुरक्षित प्राकृतिक खेती और आधिकारिक संदर्भ समझाइए।"),
        "community" to ("Help me formulate a farming question." to "खेती से जुड़ा सवाल बनाने में मदद करें।"),
        "articles" to ("Help me find reliable farming learning resources." to "भरोसेमंद खेती सीखने के संदर्भ बताइए।"),
        "agrigpt" to ("Help me with crop advice." to "फसल की सलाह में मदद करें।"),
        "notifications" to ("Explain how to interpret weather and local farm notices." to "मौसम और स्थानीय खेती सूचनाएँ समझाइए।"),
        "profile" to ("Help me use the farm tools." to "खेती के उपकरण इस्तेमाल करने में मदद करें।"),
        "services" to ("Help me choose a farming tool." to "खेती का सही उपकरण चुनने में मदद करें।")
    )
    // Calendar/scheme have contextual buttons; scanner has separately reviewed vision; home,
    // report, profile, offline guide and directory already have explicit Ask AI controls.
    val footerRoutes = setOf("weather", "map", "farms", "diary", "calculator", "graincalc", "radar", "reports", "token", "natural", "community", "articles", "notifications")
    fun question(route: String, english: Boolean): String? = topics[route]?.let { if (english) it.first else it.second }
}
