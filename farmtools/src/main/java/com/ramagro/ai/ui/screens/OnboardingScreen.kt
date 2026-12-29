package com.ramagro.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.ui.components.BadgeTone
import com.ramagro.ai.ui.components.PrimaryButton
import com.ramagro.ai.ui.components.StatusBadge
import com.ramagro.ai.ui.theme.AgroTheme

private data class OnboardStep(
    val key: String,
    val icon: ImageVector,
    val titleHi: String,
    val titleEn: String,
    val descHi: String,
    val descEn: String
)

private val ONBOARD_STEPS = listOf(
    OnboardStep("lang", Icons.Default.Language, "अपनी भाषा चुनें", "Choose Your Language", "आप बाद में सेटिंग्स से कभी भी भाषा बदल सकते हैं।", "You can change language anytime in Settings."),
    OnboardStep("detect", Icons.Default.Eco, "फ़सल समस्या की जाँच", "Check Crop Problems", "फ़सल और उसका हिस्सा चुनकर लक्षणों की गाइड पढ़ें। फ़ोटो वैकल्पिक है; इससे रोग की पहचान नहीं होती।", "Choose a crop and part to open the offline symptom guide. An optional photo records what you saw; it does not diagnose disease."),
    OnboardStep("natural", Icons.Default.Spa, "प्राकृतिक खेती व रिपोर्ट्स", "Natural Farming & Reports", "खेती की संदर्भ सामग्री पढ़ें और खेत के अपने नोट इस फ़ोन पर रखें।", "Browse the bundled reference and keep your own field observations on this device."),
    OnboardStep("notif", Icons.Default.Notifications, "मौसम व खेती सूचनाएँ", "Weather & Reminders", "अपनी सहेजी सूचनाएँ ऐप में देखें। सरकारी मौसम चेतावनियाँ नहीं भेजी जाती हैं।", "Review local notices inside Farm Tools. This is not an official alert service."),
    OnboardStep("loc", Icons.Default.LocationOn, "स्थानीय मौसम व मंडी", "Local Weather & Mandi", "अनुमानित स्थान फ़ोन पर रहता है। मौसम मँगाने से पहले सूची का कस्बा और अनुमति अलग से दिखाई जाएगी। जगह आप स्वयं भी चुन सकते हैं।", "Optionally find a nearby listed town on this device. A separate confirmation is required for a town forecast. You can skip and choose a district yourself."),
    OnboardStep("profile", Icons.Default.VerifiedUser, "आपका संक्षिप्त परिचय", "Quick Profile Setup", "यह जानकारी केवल आपके फ़ोन में ऑफ़लाइन सुरक्षित रहती है।", "Stored safely offline on your device.")
)

@Composable
fun OnboardingScreen(
    lang: String,
    initialName: String,
    onSetLang: (String) -> Unit,
    onSaveName: (String) -> Unit,
    onRequestLocation: () -> Unit,
    onComplete: () -> Unit
) {
    val c = AgroTheme.colors
    var step by remember { mutableIntStateOf(0) }
    var nameDraft by remember { mutableStateOf(initialName) }
    val s = ONBOARD_STEPS[step]


    val bgTint = when (s.key) {
        "lang" -> c.sageCard
        "detect" -> c.mintCard
        "natural", "loc" -> c.skyCard
        "notif" -> c.peach
        else -> c.pistachioCard
    }

    val advance: () -> Unit = {
        when (s.key) {
            "notif" -> {
                step++
            }
            "loc" -> {
                onRequestLocation()
                step++
            }
            "profile" -> {
                if (nameDraft.isNotBlank()) onSaveName(nameDraft.trim())
                onComplete()
            }
            else -> step = (step + 1).coerceAtMost(ONBOARD_STEPS.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step > 0) {
                    IconButton(onClick = { step-- }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = c.text, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Eco, contentDescription = null, tint = c.btnDarkFg, modifier = Modifier.size(20.dp))
                    }
                }
                Text("LastChat", style = MaterialTheme.typography.titleLarge, color = c.text)
            }
            StatusBadge(if (lang == "en") "₹0 Offline-First" else "₹0 ऑफ़लाइन-प्रथम", BadgeTone.SUCCESS)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(bgTint)
                    .border(1.dp, c.border, RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(s.icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(64.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = if (lang == "en") s.titleEn else s.titleHi,
                style = MaterialTheme.typography.headlineMedium,
                color = c.text,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (lang == "en") s.descEn else s.descHi,
                style = MaterialTheme.typography.bodyLarge,
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 310.dp)
            )
            Spacer(Modifier.height(20.dp))

            if (s.key == "lang") {
                Row(
                    modifier = Modifier.widthIn(max = 310.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("hi" to ("हिंदी" to "प्राथमिक भाषा"), "en" to ("English" to "Standard")).forEach { (code, labels) ->
                        val active = lang == code
                        Surface(
                            onClick = { onSetLang(code) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            color = if (active) c.surface2 else c.surface,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) c.primary else c.border)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(labels.first, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                                Text(labels.second, fontSize = 12.sp, color = c.textMuted)
                            }
                        }
                    }
                }
            }

            if (s.key == "profile") {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text(if (lang == "en") "Your Name (Optional)" else "आपका नाम (वैकल्पिक)") },
                    placeholder = { Text(if (lang == "en") "e.g. Rohit" else "जैसे रोहित") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp).testTag("onboarding_name_input")
                )
            }

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ONBOARD_STEPS.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (idx == step) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (idx == step) c.primary else c.border)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = onComplete,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(if (lang == "en") "Skip" else "छोड़ें", color = c.text2, fontWeight = FontWeight.SemiBold)
            }
            PrimaryButton(
                text = when {
                    s.key == "profile" -> if (lang == "en") "Open App" else "ऐप शुरू करें"
                    s.key == "loc" -> if (lang == "en") "Allow & Continue" else "अनुमति दें"
                    else -> if (lang == "en") "Continue" else "आगे बढ़ें"
                },
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = advance,
                modifier = Modifier.width(176.dp).testTag("onboarding_next_button")
            )
        }
    }
}
