package com.ramagro.ai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.R
import com.ramagro.ai.data.model.AgriArticle
import com.ramagro.ai.data.model.ThemeMode
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper

@Composable
fun DealersScreen(vm: MainViewModel, lang: String, onBack: () -> Unit) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(title = if (en) "Dealer directory · sample" else "खाद-बीज केंद्र · उदाहरण", onBack = onBack)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(vm.dealers, key = { it.id }) { d ->
                RaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(d.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                            Text("${d.type}", fontSize = 12.sp, color = c.primary, fontWeight = FontWeight.SemiBold)
                            Text(d.address, fontSize = 12.sp, color = c.text2)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(if (en) "Not verified · call an official local office" else "जानकारी की पुष्टि स्थानीय कार्यालय से करें", BadgeTone.NEUTRAL)
                            }
                        }
                        // Bundled directory examples are not verified local phone numbers.
                    }
                }
            }
        }
    }
}

@Composable
fun SchemesScreen(vm: MainViewModel, lang: String, onBack: () -> Unit) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(title = if (en) "Govt. Schemes" else "सरकारी कृषि योजनाएँ", onBack = onBack)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(vm.schemes, key = { it.id }) { s ->
                val saved = prefs.savedSchemes.contains(s.id)
                RaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge(if (en) "Reference · check official terms" else "संदर्भ · आधिकारिक शर्तें जाँचें", BadgeTone.NEUTRAL)
                            Spacer(Modifier.height(6.dp))
                            Text(s.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                            Text(s.benefit, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(s.desc, fontSize = 12.5.sp, color = c.text2)
                        }
                        IconButton(onClick = { vm.toggleSavedScheme(s.id) }) {
                            Icon(
                                if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save scheme",
                                tint = if (saved) c.primary else c.textMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(
                        text = if (en) "Open Official Portal" else "आधिकारिक पोर्टल खोलें",
                        icon = Icons.Default.OpenInNew,
                        variant = ButtonVariant.SOFT,
                        compact = true,
                        onClick = { IntentHelper.openUrl(context, s.url) }
                    )
                }
            }
        }
    }
}

@Composable
fun ArticlesScreen(
    vm: MainViewModel,
    lang: String,
    initialArticleId: String?,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val speakingId by vm.speakingId.collectAsState()
    var active by remember(initialArticleId) {
        mutableStateOf<AgriArticle?>(vm.articles.firstOrNull { it.id == initialArticleId })
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (active != null) (if (en) "Article" else "कृषि लेख") else (if (en) "News & Guides" else "ताज़ा सलाह व लेख"),
                onBack = {
                    if (active != null) active = null else onBack()
                }
            )
        }
        val current = active
        if (current != null) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    RaCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(current.tag, BadgeTone.SUCCESS)
                            StatusBadge(current.readTime, BadgeTone.NEUTRAL)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(current.title, style = MaterialTheme.typography.titleLarge, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        Text(current.summary, fontSize = 14.5.sp, lineHeight = 22.sp, color = c.text2)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val spId = "art_${current.id}"
                            AudioControls(
                                speaking = speakingId == spId,
                                onToggle = { vm.toggleSpeak(spId, "${current.title}. ${current.summary}") },
                                labelListen = if (en) "Listen" else "सुनें",
                                labelStop = if (en) "Stop" else "रोकें"
                            )
                            PrimaryButton(
                                text = "WhatsApp",
                                icon = Icons.Default.Share,
                                variant = ButtonVariant.OUTLINE,
                                compact = true,
                                onClick = { IntentHelper.shareWhatsApp(context, "${current.title}\n\n${current.summary}") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(vm.articles, key = { it.id }) { a ->
                    RaCard(onClick = { active = a }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(a.tag, BadgeTone.SUCCESS)
                            StatusBadge(a.readTime, BadgeTone.NEUTRAL)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(a.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                        Spacer(Modifier.height(4.dp))
                        Text(a.summary, fontSize = 12.5.sp, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    vm: MainViewModel,
    lang: String,
    onNavigate: (String) -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val prefs by vm.prefs.collectAsState()
    val farms by vm.farms.collectAsState()
    val reports by vm.reports.collectAsState()
    val tokens by vm.tokens.collectAsState()

    var farmerName by remember(prefs.farmerName) { mutableStateOf(prefs.farmerName) }
    val directory = listOf(
        Triple("farms", if (en) "My Farms" else "मेरे खेत", Icons.Default.Agriculture),
        Triple("scanner", if (en) "Crop Scanner" else "फ़सल स्कैनर", Icons.Default.QrCodeScanner),
        Triple("reports", if (en) "Reports" else "रिपोर्ट्स", Icons.Default.Description),
        Triple("weather", if (en) "Weather" else "मौसम", Icons.Default.WbSunny),
        Triple("map", if (en) "Offline Field Map" else "ऑफ़लाइन खेत नक्शा", Icons.Default.Map),
        Triple("radar", if (en) "Pest Radar" else "कीट/रोग रडार", Icons.Default.Radar),
        Triple("calculator", if (en) "Fertilizer Calc" else "खाद गणना", Icons.Default.Calculate),
        Triple("graincalc", if (en) "Seeds & Soil" else "बीज/मिट्टी", Icons.Default.Spa),
        Triple("token", if (en) "QR Token" else "QR टोकन", Icons.Default.QrCode2),
        Triple("natural", if (en) "Natural Hub" else "प्राकृतिक खेती", Icons.Default.Eco),
        Triple("bazaar", if (en) "Mandi/Bazaar" else "मंडी/बाज़ार", Icons.Default.Storefront),
        Triple("dealers", if (en) "Dealers" else "खाद केंद्र", Icons.Default.LocationOn),
        Triple("community", if (en) "Community" else "किसान चर्चा", Icons.Default.Forum),
        Triple("agrigpt", "AgriGPT", Icons.Default.SupportAgent),
        Triple("schemes", if (en) "Schemes" else "सरकारी योजना", Icons.Default.AccountBalance),
        Triple("articles", if (en) "Guides" else "कृषि लेख", Icons.Default.MenuBook),
        Triple("notifications", if (en) "Alerts" else "सूचनाएँ", Icons.Default.Notifications)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AsyncImage(
                        model = R.drawable.farmer_mascot,
                        contentDescription = prefs.farmerName.ifBlank { if (en) "Farmer" else "किसान मित्र" },
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(c.surface2)
                            .border(1.dp, c.border, CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = prefs.farmerName.ifBlank { if (en) "Farmer" else "किसान मित्र" },
                        color = c.text,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (en) "Farm Tools · saved on this device" else "खेती के औज़ार · इस फ़ोन पर सेव",
                        color = c.text2,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.surface2)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        HeroStat("${farms.size}", if (en) "Farms" else "खेत")
                        HeroStat("${reports.size}", if (en) "Reports" else "रिपोर्ट")
                        HeroStat("${tokens.size}", if (en) "Tokens" else "टोकन")
                    }
                }
            }
        }

        item {
            RaCard {
                Text(if (en) "Appearance & Language" else "थीम और भाषा", style = MaterialTheme.typography.titleMedium, color = c.text)
                Spacer(Modifier.height(10.dp))
                val themeIdx = when (prefs.themeMode) {
                    ThemeMode.LIGHT -> 0
                    ThemeMode.DARK -> 1
                    ThemeMode.SYSTEM -> 2
                }
                SegmentedToggle(
                    options = listOf(if (en) "Light" else "हल्का", if (en) "Dark" else "गहरा", if (en) "Auto" else "ऑटो"),
                    selectedIndex = themeIdx,
                    onSelect = {
                        vm.setThemeMode(when (it) { 0 -> ThemeMode.LIGHT; 1 -> ThemeMode.DARK; else -> ThemeMode.SYSTEM })
                    }
                )
                Spacer(Modifier.height(10.dp))
                SegmentedToggle(
                    options = listOf("हिन्दी", "English"),
                    selectedIndex = if (lang == "en") 1 else 0,
                    onSelect = { vm.setLang(if (it == 1) "en" else "hi") }
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = farmerName,
                    onValueChange = { farmerName = it },
                    label = { Text(if (en) "Farmer Name" else "किसान का नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton(
                    text = if (en) "Save Name" else "नाम सेव करें",
                    compact = true,
                    onClick = {
                        vm.saveFarmerName(farmerName)
                        vm.showToast(if (en) "Name saved" else "नाम सेव हुआ")
                    },
                    modifier = Modifier.testTag("save_farmer_name")
                )
            }
        }

        item {
            SectionHeader(title = if (en) "All App Features" else "सभी सुविधाएँ")
            val rows = directory.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (route, label, icon) ->
                            Surface(
                                onClick = { onNavigate(route) },
                                shape = RoundedCornerShape(12.dp),
                                color = c.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, c.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(icon, contentDescription = label, tint = c.primary, modifier = Modifier.size(21.dp))
                                    Text(label, fontSize = 10.5.sp, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            RaCard {
                Text(if (en) "Data & privacy" else "डेटा और निजता", color = c.text, style = MaterialTheme.typography.titleMedium)
                Text(if (en) "Farm notes, photos, map boundaries and discussions stay on this phone. Only an explicit town-forecast request may send the selected town coordinates to Open-Meteo; other online feeds are disabled. External official links open only when tapped. Farm Tools does not read LastChat API keys." else "डायरी, फ़ोटो, खेत सीमाएँ और चर्चा इसी फ़ोन पर रहती हैं। केवल आपकी स्पष्ट अनुमति से चुने हुए नगर का पूर्वानुमान Open-Meteo से लिया जाता है। अन्य ऑनलाइन फ़ीड बंद हैं। सरकारी लिंक टैप करने पर ही खुलते हैं। खेती के औज़ार LastChat API कुंजी नहीं पढ़ते।", color = c.text2)
            }
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String) {
    val c = AgroTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = c.text, style = MaterialTheme.typography.titleLarge)
        Text(label, color = c.text2, style = MaterialTheme.typography.labelMedium)
    }
}
