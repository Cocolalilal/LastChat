package com.ramagro.ai.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.local.TokenEntity
import com.ramagro.ai.data.model.TokenPrefill
import com.ramagro.ai.data.seed.AgriData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper
import com.ramagro.ai.util.QrCodeUtil
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Composable
fun TokenScreen(
    vm: MainViewModel,
    lang: String,
    prefill: TokenPrefill?,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val tokens by vm.tokens.collectAsState()

    var step by remember { mutableIntStateOf(1) } // 1..4 wizard, 5 = QR result
    var crop by remember { mutableStateOf(prefill?.crop.orEmpty()) }
    var areaText by remember { mutableStateOf(prefill?.area?.toString().orEmpty()) }
    var unit by remember { mutableStateOf(prefill?.unit ?: "बीघा (राज.)") }
    var fertilizer by remember { mutableStateOf("") }
    var bagsText by remember { mutableStateOf(prefill?.bags?.toString().orEmpty()) }
    var dealerName by remember { mutableStateOf("") }
    var dealerAddress by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var activeToken by remember { mutableStateOf<TokenEntity?>(null) }

    val fertilizers = listOf("यूरिया (45 kg बोरी)", "DAP (50 kg बोरी)", "NPK 12:32:16", "नैनो यूरिया (500 ml)")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Local fertilizer slip" else "स्थानीय खाद QR पर्ची",
                onBack = onBack
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step <= 4) {
                item {
                    // Honest local notice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.skyCard)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = c.info, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (en) {
                                "Offline local queue slip — not an official government PACS booking."
                            } else {
                                "यह ऑफ़लाइन स्थानीय पर्ची है — सरकारी PACS बुकिंग नहीं।"
                            },
                            fontSize = 11.5.sp,
                            color = c.info
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..4).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (idx <= step) c.primary else c.border)
                            )
                        }
                    }
                }
            }

            when (step) {
                1 -> item {
                    RaCard {
                        Text(if (en) "Step 1: Crop & Field Area" else "चरण 1: फ़सल और क्षेत्रफल", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("गेहूँ", "सरसों", "धान", "चना").forEach { itemCrop ->
                                FilterChipPill(itemCrop, crop == itemCrop, { crop = itemCrop })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = areaText,
                            onValueChange = { areaText = it },
                            label = { Text(if (en) "Land Area ($unit)" else "भूमि क्षेत्रफल ($unit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(
                            text = if (en) "Next" else "आगे बढ़ें",
                            onClick = { step = 2 },
                            enabled = crop.isNotBlank() && areaText.toDoubleOrNull()?.let { it.isFinite() && it > 0 && it <= 100000.0 } == true,
                            modifier = Modifier.testTag("token_next_1")
                        )
                    }
                }
                2 -> item {
                    RaCard {
                        Text(if (en) "Step 2: Fertilizer & Bags" else "चरण 2: खाद व बोरी संख्या", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        fertilizers.forEach { f ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, if (fertilizer == f) c.primary else c.border, RoundedCornerShape(10.dp))
                                    .background(if (fertilizer == f) c.greenTint else c.surface2)
                                    .clickable { fertilizer = f }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(f, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = c.text)
                                if (fertilizer == f) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bagsText,
                            onValueChange = { bagsText = it },
                            label = { Text(if (en) "Bags Needed" else "बोरी संख्या") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(text = if (en) "Back" else "पीछे", variant = ButtonVariant.OUTLINE, onClick = { step = 1 }, modifier = Modifier.weight(1f))
                            PrimaryButton(text = if (en) "Next" else "आगे", onClick = { step = 3 }, enabled = fertilizer.isNotBlank() && bagsText.toIntOrNull()?.let { it in 1..100000 } == true, modifier = Modifier.weight(1f))
                        }
                    }
                }
                3 -> item {
                    RaCard {
                        Text(if (en) "Step 3: Supplier (optional)" else "चरण 3: केंद्र / दुकान (वैकल्पिक)", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(if (en) "Enter a real shop or cooperative you know. No appointment, availability or government booking is created." else "अपनी ज्ञात दुकान या सहकारी केंद्र लिखें। कोई अपॉइंटमेंट, स्टॉक पुष्टि या सरकारी बुकिंग नहीं होती।", fontSize = 12.sp, color = c.text2)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(value = dealerName, onValueChange = { dealerName = it.take(120) }, label = { Text(if (en) "Shop / centre name" else "दुकान / केंद्र का नाम") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = dealerAddress, onValueChange = { dealerAddress = it.take(160) }, label = { Text(if (en) "Public shop address (optional)" else "दुकान का सार्वजनिक पता (वैकल्पिक)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(text = if (en) "Back" else "पीछे", variant = ButtonVariant.OUTLINE, onClick = { step = 2 }, modifier = Modifier.weight(1f))
                            PrimaryButton(text = if (en) "Review" else "समीक्षा", onClick = { step = 4 }, modifier = Modifier.weight(1f))
                        }
                    }
                }
                4 -> item {
                    RaCard {
                        Text(if (en) "Step 4: Confirm & Generate QR" else "चरण 4: पुष्टि करें व QR बनाएँ", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        SummaryRow(if (en) "Crop" else "फ़सल", crop)
                        SummaryRow(if (en) "Area" else "क्षेत्रफल", "$areaText $unit")
                        SummaryRow(if (en) "Fertilizer" else "खाद", "$fertilizer × $bagsText")
                        SummaryRow(if (en) "Dealer" else "केंद्र", dealerName.ifBlank { if (en) "Not selected" else "नहीं चुना" })
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(text = if (en) "Back" else "पीछे", variant = ButtonVariant.OUTLINE, onClick = { step = 3 }, enabled = bagsText.toIntOrNull()?.let { it in 1..100000 } == true, modifier = Modifier.weight(1f))
                            PrimaryButton(
                                text = if (saving) (if (en) "Saving…" else "सेव हो रही…") else if (en) "Generate QR" else "QR बनाएँ",
                                icon = Icons.Default.QrCode,
                                enabled = !saving,
                                onClick = {
                                    if (!saving) {
                                        saving = true
                                        scope.launch {
                                            try {
                                                activeToken = vm.createLocalToken(crop, areaText.toDoubleOrNull() ?: 0.0, unit, fertilizer,
                                                    bagsText.toIntOrNull() ?: 0, dealerName, dealerAddress)
                                                if (activeToken != null) step = 5
                                            } finally { saving = false }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("create_qr_token_button")
                            )
                        }
                    }
                }
                5 -> item {
                    activeToken?.let { tok ->
                        val payload = buildJsonObject {
                            put("type", "LASTCHAT_LOCAL_SLIP_NO_BOOKING"); put("code", tok.tokenCode); put("crop", tok.crop); put("fertilizer", tok.fertilizerName); put("bags", tok.bags); put("supplier", tok.dealerName)
                        }.toString()
                        val qrBmp = remember(payload) { QrCodeUtil.generateQrBitmap(payload, 512) }
                        RaCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusBadge(if (en) "Local slip • no booking" else "स्थानीय पर्ची • बुकिंग नहीं", BadgeTone.NEUTRAL)
                                if (qrBmp != null) {
                                    Image(
                                        bitmap = qrBmp.asImageBitmap(),
                                        contentDescription = "Token QR Code",
                                        modifier = Modifier.size(200.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Text(tok.tokenCode, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = c.primary)
                                Text("${tok.crop} · ${tok.fertilizerName} × ${tok.bags}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = c.text)
                                Text("${tok.dealerName}\n${tok.dealerAddress}", fontSize = 12.sp, color = c.text2)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryButton(
                                        text = if (en) "Share" else "साझा करें",
                                        icon = Icons.Default.Share,
                                        compact = true,
                                        onClick = {
                                            IntentHelper.shareWhatsApp(
                                                context,
                                                "Ram Agro AI स्थानीय पर्ची (बुकिंग नहीं): ${tok.tokenCode}\nफ़सल: ${tok.crop}\nखाद: ${tok.fertilizerName} × ${tok.bags}\nकेंद्र: ${tok.dealerName}"
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PrimaryButton(
                                        text = if (en) "New Token" else "नया टोकन",
                                        variant = ButtonVariant.SOFT,
                                        compact = true,
                                        onClick = { crop = ""; areaText = ""; fertilizer = ""; bagsText = ""; dealerName = ""; dealerAddress = ""; activeToken = null; step = 1 },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (tokens.isNotEmpty()) {
                item { SectionHeader(title = if (en) "Saved Local Tokens" else "सेव किए गए टोकन") }
                items(tokens, key = { it.id }) { tok ->
                    RaCard(onClick = { activeToken = tok; step = 5 }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tok.tokenCode, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.primary)
                                Text("${tok.crop} · ${tok.fertilizerName} × ${tok.bags}", fontSize = 12.5.sp, color = c.text)
                                Text(tok.dealerName, fontSize = 11.5.sp, color = c.textMuted)
                            }
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = c.text2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = c.text2)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = c.text)
    }
}
