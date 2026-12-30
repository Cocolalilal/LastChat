package com.ramagro.ai.ui.screens

/** Independently checked official references; intentionally no current amounts, deadlines or eligibility predictions. */
internal enum class SchemeApplicationStatus {
    OPEN_VERIFIED, CLOSED_VERIFIED, CHECK_PORTAL;
    fun label(en: Boolean) = when (this) {
        OPEN_VERIFIED -> if (en) "Open · verified" else "खुला · सत्यापित"
        CLOSED_VERIFIED -> if (en) "Closed · verified" else "बंद · सत्यापित"
        CHECK_PORTAL -> if (en) "Application status: check portal" else "आवेदन स्थिति: पोर्टल पर जाँचें"
    }
}
internal enum class SchemeApplicationFilter {
    ALL, OPEN_VERIFIED, CLOSED_VERIFIED, CHECK_PORTAL;
    fun label(en: Boolean) = when (this) {
        ALL -> if (en) "All" else "सभी"
        OPEN_VERIFIED -> if (en) "Open verified" else "सत्यापित खुले"
        CLOSED_VERIFIED -> if (en) "Closed verified" else "सत्यापित बंद"
        CHECK_PORTAL -> if (en) "Check portal" else "पोर्टल पर जाँचें"
    }
    fun accepts(status: SchemeApplicationStatus): Boolean = when (this) {
        ALL -> true
        OPEN_VERIFIED -> status == SchemeApplicationStatus.OPEN_VERIFIED
        CLOSED_VERIFIED -> status == SchemeApplicationStatus.CLOSED_VERIFIED
        CHECK_PORTAL -> status == SchemeApplicationStatus.CHECK_PORTAL
    }
}
internal data class SchemeGuide(val title: String, val purpose: String, val check: String, val action: String, val url: String, val source: String,
    // A published programme reference does NOT prove an application is open in someone's district.
    val applicationStatus: SchemeApplicationStatus = SchemeApplicationStatus.CHECK_PORTAL,
    val applicationStart: String? = null, val applicationEnd: String? = null,
    val referenceCheckedOn: String = "2026-12-30")
internal fun farmSchemeGuide(id: String, en: Boolean): SchemeGuide? = when (id) {
    "s1" -> SchemeGuide(if (en) "PM-KISAN" else "पीएम-किसान सम्मान निधि",
        if (en) "Income-support programme for eligible landholding farmer families." else "पात्र भूमिधारक किसान परिवारों की आय सहायता।",
        if (en) "Check registration, beneficiary status, eligibility and exclusions before applying." else "आवेदन से पहले पात्रता, अपवर्जन और लाभार्थी स्थिति जाँचें।",
        if (en) "Check beneficiary status" else "लाभार्थी स्थिति जाँचें", "https://pmkisan.gov.in/beneficiarystatus_new.aspx", "pmkisan.gov.in")
    "s2" -> SchemeGuide(if (en) "PM Fasal Bima Yojana" else "प्रधानमंत्री फसल बीमा योजना",
        if (en) "Insurance for notified crops against losses from covered risks." else "अधिसूचित फसलों को कवर किए गए जोखिमों से हुए नुकसान का बीमा।",
        if (en) "Check crop and area, enrollment window, policy status and claim process." else "फसल, क्षेत्र, आवेदन अवधि, पॉलिसी और दावा प्रक्रिया की पुष्टि करें।",
        if (en) "Open crop insurance portal" else "फसल बीमा पोर्टल खोलें", "https://pmfby.gov.in/", "pmfby.gov.in")
    "s3" -> SchemeGuide(if (en) "Kisan Credit Card" else "किसान क्रेडिट कार्ड",
        if (en) "Bank credit for cultivation and related farm needs, not a cash grant." else "खेती व संबंधित जरूरतों के लिए बैंक ऋण; नकद अनुदान नहीं।",
        if (en) "Ask the bank about documents, credit limits, applicable interest and repayment terms." else "बैंक से दस्तावेज, ऋण सीमा, लागू ब्याज और भुगतान शर्तें पूछें।",
        if (en) "Check KCC eligibility" else "केसीसी पात्रता जाँचें", "https://rules.myscheme.gov.in/en/check-eligibility/kcc", "myscheme.gov.in")
    "s4" -> SchemeGuide(if (en) "Soil Health Card" else "मृदा स्वास्थ्य कार्ड",
        if (en) "Soil sample test report with nutrient status and fertilizer and soil amendment recommendations." else "मिट्टी के नमूने की जाँच रिपोर्ट, पोषक तत्त्व और खाद या मृदा सुधार की सलाह।",
        if (en) "Consult an official soil testing facility; use your test report rather than guessed doses." else "आधिकारिक मृदा जाँच सुविधा से रिपोर्ट लें; अनुमान से खाद की मात्रा न बदलें।",
        if (en) "Open soil health portal" else "मृदा स्वास्थ्य पोर्टल खोलें", "https://soilhealth.dac.gov.in/", "soilhealth.dac.gov.in")
    "s5" -> SchemeGuide(if (en) "Raj Kisan Sathi (Rajasthan)" else "राज किसान साथी (राजस्थान)",
        if (en) "Rajasthan government portal for agricultural, horticultural and related support services." else "राजस्थान सरकार का कृषि, उद्यानिकी और संबंधित सेवाओं का पोर्टल।",
        if (en) "Choose the relevant scheme and confirm application availability, eligibility and documents." else "संबंधित योजना चुनें, आवेदन अवधि, पात्रता व दस्तावेज जाँचें।",
        if (en) "Open Rajasthan portal" else "राजस्थान पोर्टल खोलें", "https://rajkisan.rajasthan.gov.in/", "rajkisan.rajasthan.gov.in")
    else -> null
}
