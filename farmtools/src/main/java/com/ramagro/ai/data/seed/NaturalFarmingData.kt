package com.ramagro.ai.data.seed

/** Named educational topics backed by the cited ICAR training reports, not fixed doses or prescriptions. */
internal data class NaturalTopic(val hi: String, val en: String, val detailHi: String, val detailEn: String, val source: String)
internal object NaturalFarmingData {
    private const val TRAINING = "https://icar.gov.in/en/icar-kvk-ccari-organises-two-day-natural-farming-training-cum-demonstration"
    private const val BOTANICAL = "https://www.icar.gov.in/en/skill-development-programme-natural-farming-kvk-crida-farm"
    private const val SOIL = "https://icar.gov.in/en/icar-dfr-organizes-khet-bachao-abhiyan-nimdari-village-pune"
    val TOPICS = listOf(
        NaturalTopic("जीवामृत", "Jeevamrit", "प्राकृतिक खेती के प्रशिक्षण में शामिल तरल जैव-आदान।", "Liquid biological input covered in ICAR/KVK natural farming training.", TRAINING),
        NaturalTopic("बीजामृत", "Beejamrit", "बीज उपचार से संबंधित प्रशिक्षण विषय।", "Seed-treatment topic demonstrated in ICAR/KVK training.", TRAINING),
        NaturalTopic("घनजीवामृत", "Ghanjeevamrit", "ठोस जैव-आदान से संबंधित प्रशिक्षण विषय।", "Solid biological-input topic from ICAR/KVK training.", TRAINING),
        NaturalTopic("आच्छादन · मल्चिंग", "Mulching", "खेत की सतह ढकने से संबंधित प्रशिक्षण विषय।", "Soil-cover practice covered by ICAR/KVK training.", TRAINING),
        NaturalTopic("वर्मीकम्पोस्ट", "Vermicompost", "मिट्टी के पोषण के वैकल्पिक स्रोत पर किसान मार्गदर्शन।", "Alternative soil-nutrient source discussed by ICAR scientists.", SOIL),
        NaturalTopic("नीम आधारित जैव-आदान", "Neem-based formulations", "कीट प्रबंधन से संबंधित प्रशिक्षण विषय; उपयोग से पहले विशेषज्ञ से पुष्टि करें।", "Pest management topic, not a treatment prescription. Verify local advice.", SOIL),
        NaturalTopic("दशपर्णी अर्क", "Dashaparni extract", "ICAR के प्राकृतिक खेती प्रशिक्षण में प्रदर्शित विषय।", "Botanical topic demonstrated in ICAR natural farming training.", BOTANICAL),
        NaturalTopic("ब्रह्मास्त्र / अग्निअस्त्र", "Brahmastra / Agniastra", "प्रशिक्षण में शामिल वनस्पति विषय। कोई मिश्रण या खुराक यहाँ निर्धारित नहीं है।", "Botanical training topics; no mixture, dose or efficacy claim is prescribed here.", BOTANICAL)
    )
}
