package com.ramagro.ai.data.seed

import com.ramagro.ai.data.local.FaqEntity
import com.ramagro.ai.data.model.*

object AgriData {
    val CROPS_NPK = listOf(
        CropNpk("wheat", "गेहूँ", "Wheat", 120.0, 60.0, 40.0),
        CropNpk("paddy", "धान", "Paddy (Rice)", 75.0, 25.0, 34.5),
        CropNpk("mustard", "सरसों", "Mustard", 80.0, 40.0, 20.0),
        CropNpk("tomato", "टमाटर", "Tomato", 100.0, 60.0, 60.0),
        CropNpk("onion", "प्याज़", "Onion", 100.0, 50.0, 50.0),
        CropNpk("bajra", "बाजरा", "Bajra", 60.0, 30.0, 20.0),
        CropNpk("cotton", "कपास", "Cotton", 90.0, 45.0, 45.0),
        CropNpk("chana", "चना", "Gram (Chana)", 20.0, 40.0, 20.0)
    )

    val AREA_UNITS = listOf(
        AreaUnit("acre", "एकड़", 1.0),
        AreaUnit("hectare", "हेक्टेयर", 2.471),
        AreaUnit("bigha", "बीघा (राज.)", 0.625),
        AreaUnit("guntha", "गुंटा", 0.025)
    )

    val BIGHA_PRESETS = listOf(
        BighaPreset("pucca", "पक्का बीघा (राज./UP)", 2529.285),
        BighaPreset("kachha", "कच्चा बीघा (स्थानीय)", 1618.74),
        BighaPreset("up_kachha", "कच्चा बीघा (पूर्वी UP)", 843.0),
        BighaPreset("custom", "कस्टम बीघा (m²)", 2529.285)
    )

    val SEED_SPECS = mapOf(
        "गेहूँ" to SeedSpec(40.0, 25.0, 90, "पंक्ति 20–22 cm"),
        "सरसों" to SeedSpec(1.5, 220.0, 88, "पंक्ति 30 cm"),
        "बाजरा" to SeedSpec(2.0, 120.0, 85, "पंक्ति 45 cm"),
        "चना" to SeedSpec(30.0, 4.5, 88, "पंक्ति 30 cm"),
        "टमाटर" to SeedSpec(0.12, 320.0, 85, "60×45 cm"),
        "धान" to SeedSpec(10.0, 40.0, 90, "20×15 cm")
    )

    val SCAN_CROPS = listOf("गेहूँ", "सरसों", "टमाटर", "प्याज़", "धान", "बाजरा", "कपास", "चना", "अन्य / पक्का नहीं")

    // Manual State / District / Village presets when GPS is denied or unavailable
    val REGION_PRESETS = listOf(
        RegionPreset("राजस्थान", "जयपुर", "सांगानेर", 26.8226, 75.7924),
        RegionPreset("राजस्थान", "जयपुर", "चोमू", 27.1672, 75.7241),
        RegionPreset("राजस्थान", "सीकर", "सीकर मुख्यालय", 27.6094, 75.1399),
        RegionPreset("राजस्थान", "सीकर", "फ़तेहपुर", 27.9946, 74.9562),
        RegionPreset("राजस्थान", "अलवर", "अलवर मुख्यालय", 27.5530, 76.6346),
        RegionPreset("राजस्थान", "कोटा", "कोटा मुख्यालय", 25.2138, 75.8648),
        RegionPreset("राजस्थान", "जोधपुर", "जोधपुर मुख्यालय", 26.2389, 73.0243),
        RegionPreset("राजस्थान", "बीकानेर", "बीकानेर मुख्यालय", 28.0229, 73.3119),
        RegionPreset("राजस्थान", "श्रीगंगानगर", "सूरतगढ़", 29.3228, 73.8989),
        RegionPreset("राजस्थान", "नागौर", "मेड़ता सिटी", 26.6476, 74.0341),
        RegionPreset("हरियाणा", "हिसार", "हिसार मुख्यालय", 29.1492, 75.7217),
        RegionPreset("मध्य प्रदेश", "इंदौर", "इंदौर मुख्यालय", 22.7196, 75.8577),
        RegionPreset("उत्तर प्रदेश", "आगरा", "आगरा मुख्यालय", 27.1767, 78.0081)
    )

    // Official government surveillance portals — disabled-by-default API adapters (no scraping or invented endpoints)
    val GOV_ADAPTERS = listOf(
        GovAdapterStatus(
            id = "npss",
            name = "ICAR NPSS (National Pest Surveillance System)",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक पोर्टल लिंक (API स्वीकृति आवश्यक)",
            statusLabelEn = "Portal link only (API approval required)",
            detailHi = "सार्वजनिक तृतीय-पक्ष लाइव API सत्यापित नहीं है। लॉगिन बायपास या स्क्रैपिंग नहीं की जाती।",
            detailEn = "No unrestricted public third-party live API verified. Official portal linked without scraping.",
            portalUrl = "https://npss.dac.gov.in/",
            licenseNote = "Govt of India / ICAR terms apply"
        ),
        GovAdapterStatus(
            id = "bhuvan_pest",
            name = "ISRO Bhuvan Pest / Disease Surveillance",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक पोर्टल लिंक (अधिकृत एक्सेस आवश्यक)",
            statusLabelEn = "Portal link only (authorized access required)",
            detailHi = "सत्यापित सार्वजनिक API नहीं। भौगोलिक अवलोकन आधिकारिक Bhuvan पोर्टल पर देखें।",
            detailEn = "No verified unrestricted public API. View official observations directly on Bhuvan.",
            portalUrl = "https://bhuvan-app1.nrsc.gov.in/pest/pest.php",
            licenseNote = "NRSC / ISRO usage terms apply"
        ),
        GovAdapterStatus(
            id = "imd_kalp",
            name = "IMD KALP Agromet WebGIS",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक लिंक",
            statusLabelEn = "Official link",
            detailHi = "फ़सल अवस्था आधारित कृषि मौसम व कीट-रोग जोखिम सलाह।",
            detailEn = "Crop-stage agricultural weather and pest/disease risk advisories.",
            portalUrl = "https://webgis.imd.gov.in/agro/",
            licenseNote = "IMD India public advisory terms"
        ),
        GovAdapterStatus(
            id = "imd_block",
            name = "IMD District / Block Agromet Bulletins",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक बुलेटिन लिंक",
            statusLabelEn = "Official bulletin link",
            detailHi = "ज़िला व ब्लॉक स्तर के नवीनतम कृषि मौसम बुलेटिन।",
            detailEn = "Current district and block level agromet advisories.",
            portalUrl = "https://mausam.imd.gov.in/responsive/agromet_adv_ser_block_current_en.php",
            licenseNote = "IMD India public advisory terms"
        ),
        GovAdapterStatus(
            id = "rajkisan",
            name = "Rajasthan Raj Kisan Sathi",
            enabledByDefault = false,
            statusLabelHi = "आधिकारिक राज्य पोर्टल",
            statusLabelEn = "Official state portal",
            detailHi = "राजस्थान कृषि सलाह, अनुदान एवं किसान सेवाएँ।",
            detailEn = "Rajasthan agricultural advisories, subsidies, and farmer services.",
            portalUrl = "https://rajkisan.rajasthan.gov.in/",
            licenseNote = "Govt of Rajasthan terms"
        )
    )

    val MAP_GOV_LINKS = listOf(
        Triple("राजस्थान भू-नक्शा (BhuNaksha)", "Kharsa / Village Cadastral Maps", "https://bhunaksha.rajasthan.gov.in/"),
        Triple("ISRO Bhuvan 2D", "Satellite, Drainage & Land-Use", "https://bhuvan-app1.nrsc.gov.in/bhuvan2d/bhuvan/bhuvan2d.php"),
        Triple("ISRO Bhuvan Panchayat", "Rural Water & Planning Layers", "https://bhuvanpanchayat.nrsc.gov.in/"),
        Triple("SoilGrids Web Map (ISRIC)", "Coarse Global Soil Model (WMS/Viewer)", "https://maps.isric.org/soilgrids.html"),
        Triple("Copernicus Data Space", "Sentinel-2 (10m) NDVI/NDWI Source", "https://dataspace.copernicus.eu/"),
        Triple("IMD Mausamgram", "Official Village Forecast", "https://mausamgram.imd.gov.in/")
    )


    val OFFLINE_MANDI = listOf(
        MandiItem("m1", "खीरा मध्यम", "सीकर", "23 दिसंबर", 1450, 0.0, "Q"),
        MandiItem("m2", "टमाटर देसी", "सीकर", "23 दिसंबर", 800, 0.0, "Q"),
        MandiItem("m3", "गेहूँ मध्यम", "सीकर", "22 दिसंबर", 2680, 0.76, "Q"),
        MandiItem("m4", "सरसों (पीली)", "जयपुर", "23 दिसंबर", 5620, 1.42, "Q"),
        MandiItem("m5", "प्याज़ लाल", "सीकर", "23 दिसंबर", 1850, -1.15, "Q"),
        MandiItem("m6", "बाजरा देसी", "जयपुर", "23 दिसंबर", 2420, 0.45, "Q"),
        MandiItem("m7", "चना देसी", "चोमू", "22 दिसंबर", 6150, 0.92, "Q"),
        MandiItem("m8", "लहसुन", "कोटा", "23 दिसंबर", 11200, 2.1, "Q")
    )

    val OFFLINE_PRODUCTS = listOf(
        AgriProduct("p1", "insecticide", "कीटनाशक", "Clorentis (Chlorantraniliprole 18.5% SC)", "KRISHIGIRI", 460, 271, 41, 11, "6 ml / 15L"),
        AgriProduct("p2", "insecticide", "कीटनाशक", "Dinopym Insecticide (Dinotefuran 15%)", "KRISHIGIRI", 1420, 535, 62, 8, "8 g / 15L"),
        AgriProduct("p3", "organic", "जैविक", "NCS Alpha Botanical Extract", "Noble Crop Science", 680, 429, 37, 5, "30 ml / 15L"),
        AgriProduct("p4", "fertilizer", "उर्वरक/खाद", "IFFCO Nano Urea Liquid (500 ml)", "IFFCO", 240, 225, 6, 3, "50 ml / 15L"),
        AgriProduct("p5", "fertilizer", "उर्वरक/खाद", "NPK 19:19:19 पानी में घुलनशील (1 kg)", "Coromandel", 260, 195, 25, 4, "75 g / 15L"),
        AgriProduct("p6", "seeds", "बीज", "उन्नत गेहूँ बीज HD-2967 (40 kg)", "NSC प्रमाणित", 1650, 1420, 14, 2, "40 kg / एकड़"),
        AgriProduct("p7", "organic", "जैविक", "नीम तेल 10000 PPM + ट्राइकोडर्मा", "Ram Agro जैविक", 550, 360, 35, 6, "45 ml / 15L")
    )

    val OFFLINE_DEALERS = listOf(
        DealerInfo("d1", "किसान सेवा केंद्र (PACS) सीकर", "असत्यापित संदर्भ", "", "", "सीकर", 27.6094, 75.1399, emptyList()),
        DealerInfo("d2", "राम एग्रो बीज व खाद भंडार (संदर्भ)", "असत्यापित संदर्भ", "", "", "जयपुर", 26.8226, 75.7924, emptyList()),
        DealerInfo("d3", "IFFCO किसान बाज़ार केंद्र (संदर्भ)", "असत्यापित संदर्भ", "", "", "चोमू", 27.1672, 75.7241, emptyList())
    )

    val OFFLINE_SCHEMES = listOf(
        GovtScheme("s1", "PM-KISAN सम्मान निधि", "पात्रता व लाभ पोर्टल पर जाँचें", "किसान आय सहायता योजना; वर्तमान पात्रता आधिकारिक पोर्टल पर देखें।", "संदर्भ", "https://pmkisan.gov.in"),
        GovtScheme("s2", "प्रधानमंत्री फसल बीमा योजना (PMFBY)", "बीमा संदर्भ", "कवरेज, पंजीकरण व समय सीमा पोर्टल पर जाँचें।", "संदर्भ", "https://pmfby.gov.in"),
        GovtScheme("s3", "किसान क्रेडिट कार्ड (KCC)", "कृषि ऋण संदर्भ", "ब्याज दर व पात्रता बैंक या पोर्टल से पुष्टि करें।", "संदर्भ", "https://myscheme.gov.in"),
        GovtScheme("s4", "मृदा स्वास्थ्य कार्ड", "मृदा जाँच संदर्भ", "स्थानीय जाँच सुविधा व लागत आधिकारिक पोर्टल पर देखें।", "संदर्भ", "https://soilhealth.dac.gov.in"),
        GovtScheme("s5", "राज किसान साथी (राजस्थान)", "कृषि सहायता संदर्भ", "मौजूदा अनुदान, पात्रता व आवेदन पोर्टल पर देखें।", "संदर्भ", "https://rajkisan.rajasthan.gov.in")
    )
    val OFFLINE_ARTICLES = listOf(
        AgriArticle("a1", "ऑफ़लाइन मार्गदर्शिका", "गेहूँ में पीले धब्बों का अवलोकन", "3 मिनट", "पत्ती की सतह, रंग और धब्बों की बनावट दर्ज करें। फोटो और फसल विवरण लेकर कृषि विशेषज्ञ से कारण की पुष्टि करें।"),
        AgriArticle("a2", "ऑफ़लाइन मार्गदर्शिका", "मौसम और छिड़काव की सुरक्षा", "2 मिनट", "ताज़ा स्थानीय हवा, बारिश और तापमान जाँचें। उत्पाद लेबल व स्थानीय विशेषज्ञ की सलाह का पालन करें। केवल मौसम संकेत देखकर उपचार तय न करें।"),
        AgriArticle("a3", "ऑफ़लाइन मार्गदर्शिका", "प्राकृतिक खेती की जानकारी", "4 मिनट", "प्राकृतिक उत्पादों की सामग्री व विधि की जानकारी लें। स्थानीय कृषि विशेषज्ञ से उपयुक्तता और मात्रा की पुष्टि करें।")
    )

    val INITIAL_REPORTS = emptyList<ScanReport>()
    val INITIAL_POSTS = emptyList<CommunityPost>()

    val CERTIFIED_FAQ_SEED = listOf(
        FaqEntity(
            crop = "गेहूँ", topic = "पीला रतुआ (Yellow Rust)",
            keywords = "गेहूँ wheat पीला रतुआ yellow rust धारी फफूँद पत्ती पीली rust",
            answer = "पत्तियों पर पीली धारियाँ या पाउडर जैसे लक्षण दिखें तो जगह, फैलाव व फोटो दर्ज करें। अलग कारणों से भी ऐसे लक्षण हो सकते हैं। पुष्टि के लिए KVK या किसान कॉल सेंटर से सलाह लें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "गेहूँ", topic = "पहली सिंचाई व यूरिया (CRI अवस्था)",
            keywords = "गेहूँ wheat यूरिया urea सिंचाई खाद cri दाना irrigation",
            answer = "सिंचाई का निर्णय मिट्टी की नमी, फसल अवस्था और स्थानीय मौसम देखकर करें। उर्वरक की मात्रा मिट्टी जाँच व स्थानीय विशेषज्ञ की सिफारिश से तय करें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "गेहूँ", topic = "मंडूसी (गुल्ली डंडा) खरपतवार",
            keywords = "गेहूँ wheat खरपतवार weed मंडूसी गुल्ली डंडा घास",
            answer = "संकरी पत्तियों वाली जंगली घास के पूरे पौधे, तने और पत्ती की फोटो लें। खरपतवार की पहचान की पुष्टि किए बिना कोई उपचार न करें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "सरसों", topic = "माहू कीट (Aphids)",
            keywords = "सरसों mustard माहू aphid कीट चेपा काला चिपचिपा",
            answer = "कोमल तनों, फूलों और पत्तियों के नीचे दिखाई देने वाले कीटों की फोटो लें। फूलों और परागण करने वाले कीटों की सुरक्षा का ध्यान रखें। विशेषज्ञ से पुष्टि करें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "टमाटर", topic = "अगेती झुलसा (Early Blight)",
            keywords = "टमाटर tomato आलू झुलसा blight धब्बा काला भूरा",
            answer = "पत्तियों के भूरे धब्बों, उनकी बनावट और फैलाव की जानकारी दर्ज करें। एक जैसे लक्षण कई कारणों से हो सकते हैं। विशेषज्ञ से पहचान करवाएँ।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "प्याज़", topic = "बैंगनी धब्बा (Purple Blotch)",
            keywords = "प्याज़ onion लहसुन बैंगनी धब्बा purple blotch फफूँद",
            answer = "पत्तियों के लंबे भूरे या बैंगनी धब्बे, फसल अवस्था और सिंचाई इतिहास दर्ज करें। निदान की पुष्टि के बाद ही उपचार चुनें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "सभी फसलें", topic = "स्प्रे (छिड़काव) का सही मौसम व सुरक्षा",
            keywords = "स्प्रे spray मौसम हवा बारिश समय कब करें सुरक्षा weather",
            answer = "मौसम पूर्वानुमान केवल योजना का संकेत है। सही उत्पाद का लेबल, सुरक्षात्मक उपकरण और स्थानीय कृषि विशेषज्ञ की सलाह मानें। हवा व बारिश की मौजूदा स्थिति जाँचें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        ),
        FaqEntity(
            crop = "मिट्टी व पानी", topic = "मुफ़्त मिट्टी जाँच व सरकारी योजनाएं",
            keywords = "मिट्टी soil health card योजना pmkisan pmfby kcc सब्सिडी मुफ़्त scheme",
            answer = "मृदा स्वास्थ्य कार्ड पोर्टल या नज़दीकी KVK से जाँच की व्यवस्था पूछें। सरकारी योजनाओं के वर्तमान लाभ और पात्रता उनके आधिकारिक पोर्टल पर पुष्टि करें।",
            source = "Bundled reference / ऑफ़लाइन संदर्भ"
        )
    )
}
