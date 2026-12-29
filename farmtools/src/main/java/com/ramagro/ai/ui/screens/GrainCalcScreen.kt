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
    var seedBigha by remember { mutableStateOf("") }
    var seedRate by remember { mutableStateOf("") }
    var seedsPerGram by remember { mutableStateOf("") }
    var germination by remember { mutableStateOf("") }
    var waterBigha by remember { mutableStateOf("") }
    var depthMm by rememberSaveable { mutableStateOf("") }
    var soilPh by rememberSaveable { mutableStateOf("") }
    var soilTestNote by rememberSaveable { mutableStateOf("") }
    var bighaInput by remember { mutableStateOf("1") }

    val bighaNum = seedBigha.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 210000 } ?: 0.0
    val acres = bighaNum * bighaSqm / 4046.8564
    val rate = seedRate.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 1000 }
    val perGram = seedsPerGram.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 10000 }
    val germ = germination.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..100.0 }
    val seedKg = rate?.takeIf { acres > 0 }?.let { it * acres }
    val seedCount = seedKg?.let { kg -> perGram?.let { kg * 1000.0 * it } }?.takeIf { it.isFinite() && it in 0.0..Int.MAX_VALUE.toDouble() }
    val totalSeeds = seedCount?.roundToInt()
    val expectedPlants = seedCount?.let { count -> germ?.let { (count * it / 100.0).roundToInt() } }

    val waterArea = waterBigha.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 210000 } ?: 0.0
    val currentDay = weather.forecast.firstOrNull { it.dateIso == weather.modelTimeIso.take(10) }
    val waterWeatherReady = weather.status == com.ramagro.ai.data.model.WeatherLoadStatus.READY && !weather.isStale && currentDay != null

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
                            WrapChipRow(AgriData.SCAN_CROPS.dropLast(1), seedCrop) { seedCrop = it }
                            Text(if (en) "Enter your actual seed label or KVK-recommended rate and measured germination. No preset rates." else "बीज पैकेट/KVK से तय दर और अंकुरण भरें। कोई अनुमानित दर नहीं।", fontSize = 12.sp, color = c.textMuted)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = seedBigha,
                                onValueChange = { seedBigha = it },
                                label = { Text(areaLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("seed_bigha_input")
                            )
                            OutlinedTextField(seedRate, { seedRate = it }, label = { Text(if (en) "Seed rate (kg/acre)" else "बीज दर (kg/एकड़)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(seedsPerGram, { seedsPerGram = it }, label = { Text(if (en) "Measured seeds per gram" else "प्रति ग्राम दाने") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(germination, { germination = it }, label = { Text(if (en) "Test germination (%)" else "परीक्षित अंकुरण (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    item {
                        RaCard(containerColor = c.greenTint, borderColor = c.primary.copy(alpha = 0.2f)) {
                            MetricRow(if (en) "Calculated seed" else "गणना की बीज मात्रा", seedKg?.let { "${"%.2f".format(Locale.US, it)} kg" } ?: "—")
                            MetricRow(if (en) "Est. Total Seeds" else "कुल अनुमानित दाने", totalSeeds?.let(GeoMath::formatInr) ?: "—")
                            MetricRow(if (en) "Expected plants (entered germination)" else "भरे अंकुरण से अनुमानित पौधे", expectedPlants?.let(GeoMath::formatInr) ?: "—")
                            Spacer(Modifier.height(10.dp))
                            PrimaryButton(
                                text = if (en) "Save Seed Log Offline" else "बीज हिसाब सेव करें",
                                icon = Icons.Default.Save,
                                compact = true,
                                enabled = seedKg != null && totalSeeds != null && expectedPlants != null, onClick = { if (seedKg != null && totalSeeds != null && expectedPlants != null) vm.saveGrainLog(seedCrop, bighaNum, seedKg, totalSeeds) }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        RaCard {
                            Text(
                                text = if (en) "Public town weather reference" else "सार्वजनिक नगर का मौसम संदर्भ",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            Spacer(Modifier.height(8.dp))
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
                            if (waterWeatherReady && currentDay != null) {
                                Text(if (en) "Actual town model data, not a farm measurement or irrigation prescription." else "नगर का वास्तविक मॉडल पूर्वानुमान, खेत का माप या सिंचाई की सलाह नहीं।", fontSize = 12.sp, color = c.text2)
                                MetricRow(if (en) "Daily reference ET₀" else "दैनिक संदर्भ ET₀", currentDay.et0Mm?.let { "$it mm" } ?: "—")
                                MetricRow(if (en) "Daily model rain" else "दैनिक मॉडल बारिश", currentDay.rainMm?.let { "$it mm" } ?: "—")
                            } else Text(if (en) "No recent consented town forecast. The manual volume calculator below works offline." else "ताज़ा नगर पूर्वानुमान नहीं। नीचे का मैनुअल कैलकुलेटर ऑफ़लाइन काम करता है।", fontSize = 12.sp, color = c.text2)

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
