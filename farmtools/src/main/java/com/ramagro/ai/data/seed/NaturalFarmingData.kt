package com.ramagro.ai.data.seed

import com.ramagro.ai.data.model.NaturalProduct

object NaturalFarmingData {
    val PRODUCTS: List<NaturalProduct> = listOf(
        NaturalProduct(
            "nf1", "soil", "जीवामृत (Jeevamrit)", "Jeevamrit (Liquid Microbial Culture)",
            "मिट्टी में लाभकारी जीवाणु बढ़ाने व पोषण सक्रिय करने हेतु", "Boosts beneficial soil microbes & nutrient availability",
            200.0, "L", "1.5–2 L / 15L टंकी (पर्णीय स्प्रे)", "5–7 दिन",
            listOf("देसी गाय का गोबर — 10 kg", "देसी गोमूत्र — 10 L", "गुड़ (काला/पुराना) — 2 kg", "बेसन (दलहन आटा) — 2 kg", "खेत/मेड़ की जीवंत मिट्टी — 1 मुट्ठी", "पानी — 200 L ड्रम"),
            listOf("200 लीटर प्लास्टिक ड्रम में पानी, गोबर और गोमूत्र अच्छी तरह मिलाएँ।", "गुड़, बेसन और मेड़ की मिट्टी डालकर घड़ी की सुई की दिशा में 2 मिनट चलाएँ।", "ड्रम को जूट की बोरी से ढककर छाया में रखें; सुबह-शाम 2 मिनट हिलाएँ।", "5–7 दिन में तैयार; सिंचाई के पानी के साथ या छानकर स्प्रे में उपयोग करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NFSM Natural Farming Portal", 0xFF00875A, 0xFFE9F8F0
        ),
        NaturalProduct(
            "nf2", "seed", "बीजामृत (Beejamrit)", "Beejamrit (Seed Treatment)",
            "बुवाई से पहले बीज को फफूँद व मिट्टी जनित रोगों से बचाने हेतु", "Protects seeds from soil-borne fungal infections",
            20.0, "L", "100 kg बीज के लिए 20 L घोल", "24 घंटे",
            listOf("देसी गाय का गोबर — 5 kg (कपड़े में पोटली)", "गोमूत्र — 5 L", "चूना (बुझा हुआ) — 50 g", "मेड़ की मिट्टी — 1 मुट्ठी", "पानी — 20 L"),
            listOf("गोबर की पोटली को 20 L पानी में 12 घंटे लटकाकर निचोड़ लें।", "इसमें गोमूत्र, चूना और मेड़ की मिट्टी मिलाकर 12 घंटे रखें।", "बीज पर हल्का लेप करके छाया में सुखाएँ और तुरंत बुवाई करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NFSM Seed Treatment Guide", 0xFF0369A1, 0xFFEAF4FF
        ),
        NaturalProduct(
            "nf3", "soil", "घनजीवामृत (Ghanjeevamrit)", "Ghanjeevamrit (Solid Bio-manure)",
            "सूखी खाद के रूप में बुवाई व निराई-गुड़ाई के समय प्रयोग", "Dry microbial manure for basal & top dressing",
            100.0, "kg", "ठोस खाद (सिंचाई या बुवाई में बुरकाव)", "7–10 दिन",
            listOf("देसी गाय का गोबर — 100 kg", "गुड़ — 2 kg व बेसन — 2 kg", "गोमूत्र — 5 L", "जीवंत मिट्टी — 1 kg"),
            listOf("सभी सामग्री मिलाकर छाया में समतल फैलाएँ।", "हल्का सूखने पर छोटे टुकड़े करें और बोरी में भरकर 6 माह तक उपयोग करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NITI Aayog Natural Farming", 0xFF064E3B, 0xFFE9F8F0
        ),
        NaturalProduct(
            "nf4", "pest", "नीमास्त्र (Neemastra)", "Neemastra (Sucking Pest Control)",
            "माहू, तेला, सफेद मक्खी व छोटी इल्लियों के नियंत्रण हेतु", "Controls aphids, jassids, whiteflies & young larvae",
            200.0, "L", "बिना पानी मिलाए 15L टंकी में सीधे छानकर स्प्रे", "48 घंटे",
            listOf("नीम की हरी पत्तियाँ/निंबोली — 5 kg", "गोमूत्र — 5 L", "गाय का गोबर — 1 kg", "पानी — 100 L"),
            listOf("नीम की पत्तियाँ कूटकर पानी, गोमूत्र व गोबर में मिलाएँ।", "48 घंटे छाया में रखकर दिन में दो बार हिलाएँ, फिर कपड़े से छानकर स्प्रे करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "ICAR Natural Pest Care", 0xFF15803D, 0xFFECFDF5
        ),
        NaturalProduct(
            "nf5", "pest", "ब्रह्मास्त्र (Brahmastra)", "Brahmastra (Broad-Spectrum Pest)",
            "बड़ी सुंडी, फल छेदक व तना छेदक कीटों के लिए", "Effective against borers & larger caterpillars",
            6.0, "L", "450–500 ml / 15L पानी टंकी", "48 घंटे (उबालकर)",
            listOf("गोमूत्र — 10 L", "नीम पत्ती — 3 kg", "करंज/सीताफल/धतूरा/अमरूद पत्ती — 2-2 kg"),
            listOf("सभी कड़वी पत्तियों को चटनी बनाकर गोमूत्र में 4 उबाल आने तक पकाएँ।", "48 घंटे ठंडा होने दें, छानकर बोतल में भरें और 6 माह तक उपयोग करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NFSM Pest Manual", 0xFFB45309, 0xFFFEF3C7
        ),
        NaturalProduct(
            "nf6", "pest", "अग्निअस्त्र (Agniastra)", "Agniastra (Stem/Fruit Borer)",
            "पत्तियाँ मोड़ने वाली इल्ली, थ्रिप्स व तना छेदक के लिए", "Controls leaf rollers, thrips & stem borers",
            6.0, "L", "450 ml / 15L पानी टंकी", "48 घंटे",
            listOf("गोमूत्र — 20 L", "हरी मिर्च चटनी — 500 g", "लहसुन चटनी — 500 g", "नीम पत्ती — 5 kg"),
            listOf("सभी सामग्री को गोमूत्र में धीमी आँच पर 4 बार उबालें।", "48 घंटे ढककर रखने के बाद छानकर प्रयोग करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NFSM Pest Manual", 0xFFDC2626, 0xFFFEE2E2
        ),
        NaturalProduct(
            "nf7", "pest", "दशपर्णी अर्क (Dashaparni Ark)", "Dashaparni Ark (10-Leaf Extract)",
            "सभी प्रकार के रस चूसक व चबाने वाले कीटों के विरुद्ध", "Multi-pest botanical defense from 10 bitter leaves",
            5.0, "L", "350–400 ml / 15L पानी टंकी", "30–40 दिन",
            listOf("10 प्रकार की कड़वी पत्तियाँ (नीम, आक, करंज, धतूरा, सीताफल आदि) — 2-2 kg", "गोमूत्र — 10 L", "गोबर — 2 kg", "पानी — 200 L"),
            listOf("हल्दी, अदरक, लहसुन व मिर्च के साथ पत्तियों को ड्रम में डालें।", "30–40 दिन छाया में किण्वन होने दें, फिर छानकर 6 माह उपयोग करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "ICAR Botanical Extract", 0xFF00875A, 0xFFE9F8F0
        ),
        NaturalProduct(
            "nf8", "disease", "खट्टी छाछ / लस्सी (Buttermilk Spray)", "Fermented Buttermilk Fungicide",
            "फफूँद जनित रोग, पत्ती धब्बा व पीलेपन के नियंत्रण हेतु", "Natural antifungal against leaf spot & blight",
            5.0, "L", "500 ml / 15L पानी टंकी", "7–10 दिन",
            listOf("देसी गाय की छाछ — 5 L", "तांबे का बर्तन या तांबे का टुकड़ा (वैकल्पिक)"),
            listOf("छाछ को मिट्टी या प्लास्टिक बर्तन में 7–10 दिन खट्टा होने दें।", "छानकर सुबह-शाम छिड़काव करें।"),
            "",
            "https://icar.gov.in/", "ICAR Farmers Advisory", 0xFF0369A1, 0xFFEAF4FF
        ),
        NaturalProduct(
            "nf9", "growth", "सप्तधान्यांकुर (Saptadhanyankur)", "Saptadhanyankur (7-Grain Tonic)",
            "फूल आने व दाना भरने के समय पौधे की वृद्धि व चमक बढ़ाने हेतु", "Natural growth & grain-filling tonic from 7 sprouted grains",
            10.0, "L", "750 ml / 15L पानी टंकी", "3–4 दिन",
            listOf("7 अनाज/तिलहन (तिल, मूँग, उड़द, लोबिया, मोंठ, चना, गेहूँ) — 100-100 g", "गोमूत्र — 10 L", "पानी — 200 L"),
            listOf("तिल को 1 दिन पहले व अन्य 6 अनाज को 24 घंटे भिगोकर अंकुरित करें।", "अंकुरित दाने पीसकर पानी व गोमूत्र में मिलाएँ, 2 घंटे बाद छानकर स्प्रे करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NFSM Growth Tonic", 0xFFB45309, 0xFFFEF9E7
        ),
        NaturalProduct(
            "nf10", "growth", "पंचगव्य (Panchagavya)", "Panchagavya (5-Element Bio-enhancer)",
            "फल-फूल झड़ने से रोकने व रोग प्रतिरोधक क्षमता बढ़ाने हेतु", "Improves flowering, fruit set & plant immunity",
            6.0, "L", "450 ml (3% घोल) / 15L टंकी", "21 दिन",
            listOf("गोबर — 7 kg", "गाय का घी — 1 kg", "गोमूत्र — 10 L", "गाय का दूध — 3 L", "दही — 2 L", "नारियल पानी/गुड़"),
            listOf("गोबर व घी मिलाकर 3 दिन रखें; फिर गोमूत्र व पानी मिलाकर 15 दिन चलाएँ।", "अंत में दूध, दही, गुड़ व पका केला मिलाकर 7 दिन में तैयार करें।"),
            "",
            "https://icar.gov.in/", "TNAU / ICAR Panchagavya", 0xFF00875A, 0xFFE9F8F0
        ),
        NaturalProduct(
            "nf11", "soil", "वर्मीकम्पोस्ट (Vermicompost)", "Vermicompost (Earthworm Compost)",
            "मिट्टी की संरचना, नमी धारण व जीवांश कार्बन बढ़ाने हेतु", "Enriches soil organic carbon & water retention",
            1000.0, "kg", "ठोस खाद (बुवाई से पहले खेत में मिलाएँ)", "45–60 दिन",
            listOf("सड़ा गोबर — 70%", "फसल अवशेष/पत्ते — 30%", "केंचुए (Eisenia fetida) — 1 kg/बेड"),
            listOf("छायादार जगह पर 3×10 फीट बेड बनाकर ठंडे गोबर व कचरे की परत बिछाएँ।", "केंचुए छोड़कर नमी 40–50% बनाए रखें; 50 दिन में चायपत्ती जैसी खाद तैयार।"),
            "",
            "https://icar.gov.in/", "ICAR Composting Guide", 0xFF064E3B, 0xFFECFDF5
        ),
        NaturalProduct(
            "nf12", "soil", "वर्मीवाश (Vermiwash)", "Vermiwash (Liquid Earthworm Extract)",
            "पत्तियों के माध्यम से त्वरित सूक्ष्म पोषक तत्व आपूर्ति हेतु", "Foliar liquid micronutrients & growth enzymes",
            15.0, "L", "1.5 L / 15L पानी टंकी (10% घोल)", "15 दिन",
            listOf("वर्मीकम्पोस्ट मटका यूनिट", "ईंट/कंकड़, रेत, गोबर, केंचुए व पानी"),
            listOf("मटके/ड्रम में नीचे कंकड़-रेत और ऊपर गोबर-केंचुए रखकर बूंद-बूंद पानी टपकाएँ।", "नीचे लगे नल से प्राप्त हल्का भूरा द्रव छानकर स्प्रे करें।"),
            "",
            "https://icar.gov.in/", "ICAR Vermiwash", 0xFF0369A1, 0xFFEAF4FF
        ),
        NaturalProduct(
            "nf13", "disease", "ट्राइकोडर्मा विरिडी (Trichoderma)", "Trichoderma Viride (Bio-Fungicide)",
            "जड़ गलन, उकठा (Wilt) व कॉलर रॉट की रोकथाम हेतु", "Prevents root rot, wilt & damping-off",
            2.0, "kg", "75 g / 15L टंकी या 2 kg / 100 kg गोबर खाद में मिलाकर", "7 दिन (गोबर खाद में संवर्धन)",
            listOf("ट्राइकोडर्मा पाउडर — 2 kg", "सड़ी गोबर खाद — 100 kg", "गुड़ का पानी — 2 L"),
            listOf("छाया में गोबर की खाद में ट्राइकोडर्मा मिलाकर हल्का गुड़ का पानी छिड़कें।", "जूट की बोरी से ढककर 7 दिन रखें; फिर खेत की नमी में मिलाएँ।"),
            "",
            "https://icar.gov.in/", "ICAR Biocontrol", 0xFF00875A, 0xFFE9F8F0
        ),
        NaturalProduct(
            "nf14", "disease", "स्यूडोमोनास फ्लोरेसेंस (Pseudomonas)", "Pseudomonas Fluorescens",
            "जीवाणु झुलसा व फफूँद रोगों से जैविक सुरक्षा हेतु", "Controls bacterial blight & leaf spots organically",
            2.0, "kg", "75 g / 15L टंकी या 10 g / kg बीज उपचार", "तैयार जैव-उत्पाद",
            listOf("स्यूडोमोनास फ्लोरेसेंस — 2 kg", "कंपोस्ट/पानी"),
            listOf("बीज उपचार के लिए 10 g प्रति किलो बीज पर लेप करें।", "खड़ी फसल में सुबह-शाम 5 g प्रति लीटर पानी में स्प्रे करें।"),
            "",
            "https://icar.gov.in/", "ICAR Biocontrol", 0xFF0369A1, 0xFFEAF4FF
        ),
        NaturalProduct(
            "nf15", "soil", "मटका खाद (Matka Khad)", "Matka Khad (Pot Liquid Manure)",
            "सब्जी व बागवानी फसलों में त्वरित बढ़वार के लिए देसी टॉनिक", "Quick pot-fermented booster for vegetables",
            30.0, "L", "1.5 L / 15L पानी टंकी", "7–10 दिन",
            listOf("देसी गाय का गोबर — 5 kg", "गोमूत्र — 5 L", "गुड़ — 500 g", "बेसन — 500 g", "पानी — 15 L"),
            listOf("मिट्टी के मटके में सभी सामग्री घोलकर मुंह कपड़े से बाँध दें।", "7–10 दिन बाद छानकर सिंचाई या स्प्रे में उपयोग करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "Traditional Natural Manure", 0xFFB45309, 0xFFFEF9E7
        ),
        NaturalProduct(
            "nf16", "soil", "एज़ोटोबैक्टर व PSB (Bio-Fertilizer)", "Azotobacter + PSB Consortia",
            "वायु से नाइट्रोजन स्थिरीकरण व मिट्टी में फॉस्फोरस घुलनशील बनाने हेतु", "Fixes nitrogen & solubilizes soil phosphorus",
            1.0, "L", "200 ml / 10 kg बीज या 1 L / एकड़ ड्रिप/गोबर खाद में", "तैयार जैव-कल्चर",
            listOf("एज़ोटोबैक्टर तरल — 500 ml", "PSB तरल — 500 ml", "गुड़ घोल — 500 ml"),
            listOf("गुड़ के ठंडे घोल में कल्चर मिलाकर बीज पर हल्का लेप करें।", "छाया में 30 मिनट सुखाकर तुरंत बुवाई करें (रासायनिक दवा से न मिलाएँ)।"),
            "",
            "https://soilhealth.dac.gov.in/", "Soil Health Portal", 0xFF00875A, 0xFFE9F8F0
        ),
        NaturalProduct(
            "nf17", "disease", "सोंठ-अदरक दूध अर्क (Sonthastra)", "Sonthastra (Dry Ginger Antifungal)",
            "पाउडरी मिल्ड्यू व जड़-तना सड़न रोकने हेतु प्राकृतिक फफूँदनाशी", "Natural antifungal for powdery mildew & rot",
            20.0, "L", "1.5 L / 15L पानी टंकी (200 L में मिलाकर)", "1 दिन",
            listOf("सोंठ पाउडर — 200 g", "गाय का दूध — 5 L", "पानी — 200 L"),
            listOf("200 g सोंठ को 2 L पानी में उबालकर आधा होने तक पकाएँ।", "5 L दूध उबालकर मलाई हटा दें और दोनों को 200 L पानी में मिलाकर स्प्रे करें।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NFSM Disease Care", 0xFF0369A1, 0xFFEAF4FF
        ),
        NaturalProduct(
            "nf18", "soil", "आच्छादन / मल्चिंग (Mulching)", "Crop Residue Mulching (Waaphasa)",
            "मिट्टी की नमी बचाने, खरपतवार दबाने व केंचुए सक्रिय रखने हेतु", "Conserves soil moisture, suppresses weeds & cools soil",
            1500.0, "kg", "फसल कतारों के बीच 3–4 इंच पुआल/सूखी पत्तियों की परत", "तुरंत उपयोग",
            listOf("गेहूँ/धान का पुआल, गन्ने की पत्ती या सूखे खरपतवार (बीज रहित)"),
            listOf("बुवाई या सिंचाई के बाद पौधों की कतारों के बीच फसल अवशेष बिछाएँ।", "इससे सिंचाई जल की 35–40% बचत होती है और खरपतवार नहीं उगते।"),
            "",
            "https://naturalfarming.dac.gov.in/", "NITI Aayog Waaphasa Guide", 0xFF064E3B, 0xFFECFDF5
        )
    )
}
