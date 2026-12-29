package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GrainCalcScreen(
    vm: MainViewModel,
    lang: String,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val bighaSqm = GeoMath.sqmPerBigha(prefs.bighaType, prefs.customBighaSqm)
    val areaLabel = (if (en) "Bigha" else "बीघा") + " (" + "%.1f".format(Locale.US, bighaSqm) + " m²)"
    val weather by vm.weather.collectAsState()

    var tab by remember { mutableIntStateOf(0) } // 0 = Seeds, 1 = Soil & Water, 2 = Area Converter
    var seedCrop by remember { mutableStateOf("गेहूँ") }
    var seedBigha by remember { mutableStateOf("2") }
    var waterCrop by remember { mutableStateOf("गेहूँ") }
    var waterBigha by remember { mutableStateOf("2") }
    var depthMm by rememberSaveable { mutableStateOf("") }
    var soilPh by rememberSaveable { mutableStateOf("") }
    var soilTestNote by rememberSaveable { mutableStateOf("") }
    var bighaInput by remember { mutableStateOf("1") }

    val seedSpec = AgriData.SEED_SPECS[seedCrop] ?: AgriData.SEED_SPECS["गेहूँ"]!!
    val bighaNum = seedBigha.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 210000 } ?: 0.0
    val acres = bighaNum * bighaSqm / 4046.8564
    val seedKg = ((seedSpec.seedRatePerAcreKg * acres) * 10.0).roundToInt() / 10.0
    val totalSeeds = (seedKg * 1000.0 * seedSpec.seedsPerGram).roundToInt()
    val expectedPlants = (totalSeeds * (seedSpec.germPct / 100.0)).roundToInt()

    val waterArea = waterBigha.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 210000 } ?: 0.0
    val waterWeatherReady = weather.status == com.ramagro.ai.data.model.WeatherLoadStatus.READY && !weather.isStale && weather.temp != null && weather.rainMm != null
    val waterBudget = remember(waterCrop, waterArea, weather, bighaSqm) {
        weather.temp?.let { t ->
            GeoMath.estimateWaterBudget(
                crop = waterCrop,
                areaBigha = waterArea,
                temp = t,
                rainMm = weather.rainMm ?: 0.0,
                soilMoisture = null,
                et0Override = weather.et0Mm, bighaSqm = bighaSqm
            )
        }
    }

    val convBigha = bighaInput.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 && it <= 210000 } ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Seeds, Soil & Area" else "बीज, मिट्टी व बीघा माप",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegmentedToggle(
                    options = listOf(
                        if (en) "Seeds" else "बीज हिसाब",
                        if (en) "Soil/Water" else "मिट्टी/पानी",
                        if (en) "Area Conv" else "बीघा बदलें"
                    ),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
            }

            when (tab) {
                0 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Seed & Plant Count Calculator" else "बीज मात्रा व दाना संख्या",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(10.dp))
                            WrapChipRow(AgriData.SEED_SPECS.keys.toList(), seedCrop) { seedCrop = it }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = seedBigha,
                                onValueChange = { seedBigha = it },
                                label = { Text(areaLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("seed_bigha_input")
                            )
                        }
                    }
                    item {
                        RaCard(containerColor = c.greenTint, borderColor = c.primary.copy(alpha = 0.2f)) {
                            MetricRow(if (en) "Required Seed" else "आवश्यक बीज मात्रा", "$seedKg kg")
                            MetricRow(if (en) "Est. Total Seeds" else "कुल अनुमानित दाने", GeoMath.formatInr(totalSeeds))
                            MetricRow(if (en) "Expected Plants (${seedSpec.germPct}% germ)" else "अनुमानित पौधे (${seedSpec.germPct}% अंकुरण)", GeoMath.formatInr(expectedPlants))
                            MetricRow(if (en) "Row Spacing" else "दूरी अनुशंसा", seedSpec.spacingNote)
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton(
                                text = if (en) "Save Seed Log Offline" else "बीज हिसाब सेव करें",
                                icon = Icons.Default.Save,
                                compact = true,
                                enabled = bighaNum > 0, onClick = { vm.saveGrainLog(seedCrop, bighaNum, seedKg, totalSeeds) }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Weather-based Water Estimate" else "मौसम आधारित जल अनुमान",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(8.dp))
                            WrapChipRow(listOf("गेहूँ", "सरसों", "धान", "टमाटर", "प्याज़", "बाजरा", "चना", "कपास"), waterCrop) { waterCrop = it }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = waterBigha,
                                onValueChange = { waterBigha = it },
                                label = { Text(areaLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            if (waterBudget != null && waterWeatherReady && waterArea > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (waterBudget.irrigateNow) c.warningBg else c.successBg)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = if (en) "Model estimate only. Check field soil moisture and local guidance before irrigating." else "केवल सामान्य मॉडल अनुमान। सिंचाई से पहले खेत की नमी और स्थानीय सलाह जाँचें।",
                                        fontSize = 13.sp,
                                        color = if (waterBudget.irrigateNow) c.warning else c.success,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                MetricRow("Kc / ET0", "${waterBudget.kc} / ${waterBudget.et0} mm")
                                MetricRow(if (en) "Daily Water Need" else "दैनिक पानी आवश्यकता", "${GeoMath.formatInr(waterBudget.litersPerDay)} L")
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(c.surface2)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = if (en) "A recent, consented town forecast is needed for this estimate. The offline calculator below works without internet."
                                        else "इसके लिए अनुमति प्राप्त ताज़ा नगर पूर्वानुमान चाहिए। नीचे का ऑफ़लाइन कैलकुलेटर बिना इंटरनेट चलता है।",
                                        fontSize = 12.5.sp,
                                        color = c.text2
                                    )
                                }
                            }
                        }
                    }
                    item {
                        RaCard {
                            Text(if (en) "Offline water volume calculator" else "ऑफ़लाइन सिंचाई जल कैलकुलेटर", style = MaterialTheme.typography.titleMedium, color = c.text)
                            Text(if (en) "Enter a water depth you have chosen with local advice. This converts depth × field area into litres; it does not recommend a depth." else "स्थानीय सलाह से तय पानी की गहराई दर्ज करें। यह गहराई × क्षेत्रफल का लीटर में हिसाब है, सिंचाई की सलाह नहीं।", fontSize = 12.sp, color = c.textMuted)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = depthMm, onValueChange = { depthMm = it }, label = { Text(if (en) "Chosen water depth (mm)" else "तय पानी की गहराई (mm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            val depth = depthMm.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..1000.0 }
                            if (depth != null && waterArea > 0) {
                                val litres = depth * bighaSqm * waterArea
                                MetricRow(if (en) "Water volume" else "पानी का आयतन", "${"%.1f".format(Locale.US, litres)} L")
                            } else {
                                Text(if (en) "Enter a valid field area and depth." else "सही क्षेत्रफल और गहराई भरें।", fontSize = 12.sp, color = c.textMuted)
                            }
                        }
                    }
                    item {
                        RaCard {
                            Text(if (en) "Local soil test notes" else "स्थानीय मिट्टी जाँच नोट्स", style = MaterialTheme.typography.titleMedium, color = c.text)
                            Text(if (en) "No remote soil or satellite service is connected. Enter results from your own laboratory test. These draft notes remain on this screen; use Farm Diary to save them." else "कोई दूरस्थ मिट्टी या सैटेलाइट सेवा जुड़ी नहीं है। अपनी लैब रिपोर्ट भरें। यह ड्राफ़्ट इसी स्क्रीन पर है; सुरक्षित रखने के लिए खेत डायरी का उपयोग करें।", fontSize = 12.sp, color = c.textMuted)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = soilPh, onValueChange = { soilPh = it.take(20) }, label = { Text("pH") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = soilTestNote, onValueChange = { soilTestNote = it.take(500) }, label = { Text(if (en) "Soil test observations" else "मिट्टी जाँच विवरण") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton(text = if (en) "Open Soil Health Card Portal" else "मृदा स्वास्थ्य कार्ड पोर्टल खोलें", icon = Icons.Default.OpenInNew, variant = ButtonVariant.SOFT, compact = true, onClick = { IntentHelper.openUrl(context, "https://soilhealth.dac.gov.in") })
                        }
                    }
                }
                2 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Rajasthan Bigha Converter" else "बीघा · एकड़ · हेक्टेयर कन्वर्टर",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = bighaInput,
                                onValueChange = { bighaInput = it },
                                label = { Text(areaLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("converter_bigha_input")
                            )
                            Spacer(Modifier.height(12.dp))
                            val sqm = convBigha * bighaSqm
                            MetricRow(if (en) "Acre" else "एकड़", "%.3f".format(Locale.US, sqm / 4046.8564))
                            MetricRow(if (en) "Hectare" else "हेक्टेयर", "%.3f".format(Locale.US, sqm / 10000.0))
                            MetricRow(if (en) "Kachha Bigha" else "कच्चा बीघा", "%.3f".format(Locale.US, sqm / 1618.74))
                            MetricRow(if (en) "Guntha" else "गुंटा", "%.2f".format(Locale.US, sqm / 101.17))
                            MetricRow(if (en) "Square Meters (m²)" else "वर्ग मीटर (m²)", GeoMath.formatInr(sqm.roundToInt()))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = c.text2)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = c.text)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WrapChipRow(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { item ->
            FilterChipPill(
                text = item,
                selected = item == selected,
                onClick = { onSelect(item) }
            )
        }
    }
}
