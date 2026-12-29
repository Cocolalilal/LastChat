package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.model.FertilizerResult
import com.ramagro.ai.data.model.TokenPrefill
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.GeoMath
import com.ramagro.ai.util.IntentHelper
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    vm: MainViewModel,
    lang: String,
    initialArea: Double,
    onBack: () -> Unit,
    onGenerateToken: (TokenPrefill) -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val history by vm.calculations.collectAsState()

    var selectedCrop by remember { mutableStateOf(AgriData.CROPS_NPK.first()) }
    var cropMenuOpen by remember { mutableStateOf(false) }
    var nVal by remember { mutableStateOf("") }
    var pVal by remember { mutableStateOf("") }
    var kVal by remember { mutableStateOf("") }

    val prefs by vm.prefs.collectAsState()
    val sqmPerBigha = GeoMath.sqmPerBigha(prefs.bighaType, prefs.customBighaSqm)
    val units = remember(sqmPerBigha) { AgriData.AREA_UNITS.map {
        if (it.id == "bigha") it.copy(label = "बीघा (${"%.1f".format(java.util.Locale.US, sqmPerBigha)} m²)", toAcreFactor = sqmPerBigha / 4046.8564) else it
    } }
    var unit by remember(units) { mutableStateOf(units.first()) }
    var area by remember { mutableStateOf(initialArea.takeIf { it.isFinite() && it > 0.0 } ?: 1.0) }
    var result by remember { mutableStateOf<FertilizerResult?>(null) }

    fun calculate(): FertilizerResult? {
        fun rate(input: String) = input.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..1000.0 }
        val n = rate(nVal) ?: return null
        val p = rate(pVal) ?: return null
        val k = rate(kVal) ?: return null
        val acres = (area * unit.toAcreFactor).takeIf { it.isFinite() && it > 0.0 && it <= 100_000.0 } ?: return null
        val reqN = n * acres / 2.471
        val reqP = p * acres / 2.471
        val reqK = k * acres / 2.471
        val dap = max(0.0, reqP / 0.46)
        if (reqN + 1e-6 < dap * 0.18) return null // this DAP mix would exceed the entered N target
        val urea = max(0.0, (reqN - dap * 0.18) / 0.46)
        val mop = max(0.0, reqK / 0.6)
        return FertilizerResult(
            crop = if (en) selectedCrop.nameEn else selectedCrop.name,
            area = area,
            unitLabel = unit.label,
            ureaKg = urea.roundToInt(),
            ureaBags = ((urea / 45.0) * 10.0).roundToInt() / 10.0,
            dapKg = dap.roundToInt(),
            dapBags = ((dap / 50.0) * 10.0).roundToInt() / 10.0,
            mopKg = mop.roundToInt(),
            mopBags = ((mop / 50.0) * 10.0).roundToInt() / 10.0
        )
    }

    LaunchedEffect(selectedCrop, area, unit, nVal, pVal, kVal) {
        result = calculate()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Fertilizer Calculator" else "खाद (NPK) कैलकुलेटर",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                RaCard {
                    Text(
                        text = if (en) "Enter soil-test/KVK N–P₂O₅–K₂O targets (kg/ha)" else "मृदा जाँच / KVK से तय N–P₂O₅–K₂O (kg/ha)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.text
                    )
                    Text(if (en) "Use soil-test targets. Conversion assumes Urea 46% N, DAP 18% N / 46% P₂O₅, MOP 60% K₂O. Verify the actual fertilizer label." else "मृदा जाँच से तय मात्राएँ भरें। गणना: यूरिया 46% N, DAP 18% N / 46% P₂O₅, MOP 60% K₂O। वास्तविक पैकेट लेबल जाँचें।", fontSize = 11.5.sp, color = c.textMuted)
                    Spacer(Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = if (en) "${selectedCrop.nameEn} (${selectedCrop.name})" else selectedCrop.name,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (en) "Crop" else "फ़सल") },
                            trailingIcon = {
                                IconButton(onClick = { cropMenuOpen = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Pick crop")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("calc_crop_dropdown")
                        )
                        DropdownMenu(expanded = cropMenuOpen, onDismissRequest = { cropMenuOpen = false }) {
                            AgriData.CROPS_NPK.forEach { crop ->
                                DropdownMenuItem(
                                    text = { Text("${crop.name} (${crop.nameEn})") },
                                    onClick = {
                                        selectedCrop = crop
                                        nVal = ""
                                        pVal = ""
                                        kVal = ""
                                        cropMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nVal,
                            onValueChange = { nVal = it },
                            label = { Text("N") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pVal,
                            onValueChange = { pVal = it },
                            label = { Text("P₂O₅") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = kVal,
                            onValueChange = { kVal = it },
                            label = { Text("K₂O") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (en) "Field Area & Unit" else "खेत का क्षेत्रफल व इकाई",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.text2
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(units) { u ->
                            FilterChipPill(
                                text = u.label,
                                selected = unit.id == u.id,
                                onClick = { unit = u }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface2)
                            .border(1.dp, c.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { area = max(0.001, ((area - 0.5) * 1000).roundToInt() / 1000.0) },
                            modifier = Modifier.testTag("area_minus_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease area", tint = c.text)
                        }
                        Text(
                            text = "$area ${unit.label}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.text
                        )
                        IconButton(
                            onClick = { area = ((area + 0.5) * 1000).roundToInt() / 1000.0 },
                            modifier = Modifier.testTag("area_plus_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase area", tint = c.text)
                        }
                    }
                }
            }

            if (result == null) item { RaCard { Text(if (en) "Enter all verified nutrient targets. This is a conversion, not a prescription; DAP may exceed your nitrogen target. Ask KVK before applying fertilizer." else "मृदा जाँच से तय तीनों मात्राएँ भरें। यह गणना है, खाद की सलाह नहीं। DAP से N लक्ष्य पार हो सकता है; लगाने से पहले KVK से पुष्टि करें।", color = c.text2, fontSize = 12.sp) } }
            result?.let { res ->
                item {
                    RaCard(containerColor = c.greenTint, borderColor = c.primary.copy(alpha = 0.25f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (en) "Calculated fertilizer quantities" else "भरी मात्रा से खाद का हिसाब",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text
                            )
                            StatusBadge("${res.area} ${res.unitLabel}", BadgeTone.SUCCESS)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FertResultTile(
                                title = if (en) "Urea" else "यूरिया",
                                kg = "${res.ureaKg} kg",
                                bags = "${res.ureaBags} ${if (en) "bags" else "बोरी"}",
                                note = "45 kg/bag",
                                modifier = Modifier.weight(1f)
                            )
                            FertResultTile(
                                title = "DAP",
                                kg = "${res.dapKg} kg",
                                bags = "${res.dapBags} ${if (en) "bags" else "बोरी"}",
                                note = "50 kg/bag",
                                modifier = Modifier.weight(1f)
                            )
                            FertResultTile(
                                title = "MOP",
                                kg = "${res.mopKg} kg",
                                bags = "${res.mopBags} ${if (en) "bags" else "बोरी"}",
                                note = "50 kg/bag",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = if (en) "Save" else "सेव करें",
                                icon = Icons.Default.Save,
                                compact = true,
                                onClick = { vm.saveFertilizerCalc(res, selectedCrop.name) },
                                modifier = Modifier.weight(1f).testTag("save_calc_button")
                            )
                            PrimaryButton(
                                text = "WhatsApp",
                                icon = Icons.Default.Share,
                                variant = ButtonVariant.OUTLINE,
                                compact = true,
                                onClick = {
                                    val msg = "Ram Agro AI — खाद गणना\nफ़सल: ${selectedCrop.name}\nक्षेत्रफल: ${res.area} ${res.unitLabel}\n• यूरिया: ${res.ureaKg} kg (${res.ureaBags} बोरी)\n• DAP: ${res.dapKg} kg (${res.dapBags} बोरी)\n• MOP: ${res.mopKg} kg (${res.mopBags} बोरी)"
                                    IntentHelper.shareWhatsApp(context, msg)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton(
                            text = if (en) "Generate Local QR Token" else "स्थानीय खाद QR टोकन बनाएँ",
                            icon = Icons.Default.QrCode2,
                            variant = ButtonVariant.DARK,
                            compact = true,
                            onClick = {
                                val totalBags = max(1, (res.ureaBags + res.dapBags).roundToInt())
                                onGenerateToken(
                                    TokenPrefill(
                                        crop = selectedCrop.name,
                                        area = res.area,
                                        unit = res.unitLabel,
                                        bags = totalBags
                                    )
                                )
                            },
                            modifier = Modifier.testTag("generate_token_from_calc")
                        )
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    SectionHeader(title = if (en) "Saved Calculations" else "पुरानी गणनाएँ")
                }
                items(history.take(5), key = { it.id }) { h ->
                    RaCard(padding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${h.crop} · ${h.area} ${h.unitLabel}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.text)
                                Text("यूरिया ${h.ureaKg} kg · DAP ${h.dapKg} kg · MOP ${h.mopKg} kg", fontSize = 12.sp, color = c.text2)
                            }
                            Icon(Icons.Default.History, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FertResultTile(
    title: String,
    kg: String,
    bags: String,
    note: String,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 12.sp, color = c.text2, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(kg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = c.primary)
        Text(bags, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.text)
        Text(note, fontSize = 10.sp, color = c.textMuted)
    }
}
