package com.ramagro.ai.ui.screens

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ramagro.ai.data.model.ThemeMode
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.AppHeader
import com.ramagro.ai.ui.theme.AgroTheme

internal fun farmToolIcon(route: String): ImageVector = when (route) {
    "weather" -> Icons.Rounded.WbSunny
    "calendar" -> Icons.Rounded.DateRange
    "diary" -> Icons.Rounded.EditNote
    "scanner" -> Icons.Rounded.DocumentScanner
    "radar" -> Icons.Rounded.Radar
    "map" -> Icons.Rounded.Map
    "farms" -> Icons.Rounded.Agriculture
    "reports" -> Icons.Rounded.Description
    "community" -> Icons.Rounded.Forum
    "calculator" -> Icons.Rounded.Calculate
    "graincalc" -> Icons.Rounded.Spa
    "token" -> Icons.Rounded.QrCode2
    "natural" -> Icons.Rounded.Eco
    "agrigpt" -> Icons.Rounded.SupportAgent
    "schemes" -> Icons.Rounded.AccountBalance
    "articles" -> Icons.Rounded.MenuBook
    "notifications" -> Icons.Rounded.Notifications
    "profile" -> Icons.Rounded.Person
    "search" -> Icons.Rounded.Search
    else -> Icons.Rounded.Apps
}

/** Honor Android's reduced-motion setting; no continuous or background animation. */
@Composable
private fun profileMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(false)
    }
}

@Composable
internal fun FarmSectionHeading(text: String, modifier: Modifier = Modifier) {
    val c = AgroTheme.colors
    Text(text, modifier.padding(start = 4.dp, top = 6.dp, bottom = 3.dp).semantics { heading() },
        color = c.text2, style = MaterialTheme.typography.titleSmall)
}

@Composable
internal fun FarmActionRow(
    title: String,
    detail: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    external: Boolean = false,
) {
    val c = AgroTheme.colors
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
        shape = RoundedCornerShape(22.dp), color = c.surface, contentColor = c.text) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Surface(shape = RoundedCornerShape(14.dp), color = c.surface2,
                modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = c.text, modifier = Modifier.size(23.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
                if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            Icon(if (external) Icons.Rounded.OpenInNew else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                null, tint = c.text2, modifier = Modifier.size(20.dp))
        }
    }
}

private fun themeName(theme: ThemeMode, en: Boolean): String = when (theme) {
    ThemeMode.LIGHT -> if (en) "Light" else "हल्का"
    ThemeMode.DARK -> if (en) "Dark" else "गहरा"
    ThemeMode.SYSTEM -> if (en) "System" else "सिस्टम"
}

@Composable
internal fun FarmProfileContent(vm: MainViewModel, lang: String, onNavigate: (String) -> Unit, onBack: (() -> Unit)?, onAskAi: (() -> Unit)?) {
    val c = AgroTheme.colors
    val en = lang == "en"
    fun t(a: String, b: String) = if (en) a else b
    val prefs by vm.prefs.collectAsState()
    val farms by vm.farms.collectAsState()
    val reports by vm.reports.collectAsState()
    val plots by vm.plots.collectAsState()
    val tokens by vm.tokens.collectAsState()
    val calcs by vm.calculations.collectAsState()
    val grainLogs by vm.grainLogs.collectAsState()
    val diary by vm.diary.collectAsState()
    var dialog by rememberSaveable { mutableStateOf("") }
    var draftName by rememberSaveable { mutableStateOf("") }
    var privacyExpanded by rememberSaveable { mutableStateOf(false) }
    val animate = profileMotionEnabled()
    val displayName = prefs.farmerName.trim().ifEmpty { t("Farmer", "किसान") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.bg).testTag("farm_profile_page"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item("title") {
            AppHeader(t("Farm profile", "खेती प्रोफ़ाइल"), onBack = onBack)
        }
        item("identity") {
            Surface(color = c.surface, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = c.surface2, shape = CircleShape, modifier = Modifier.size(58.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(localInitial(prefs.farmerName, en), style = MaterialTheme.typography.headlineMedium, color = c.text)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge, color = c.text)
                        Text(t("On this device · no account required", "इस फ़ोन पर · खाते की जरूरत नहीं"),
                            color = c.text2, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { draftName = prefs.farmerName; dialog = "name" },
                        modifier = Modifier.testTag("edit_farmer_name")) {
                        Icon(Icons.Rounded.Edit, t("Edit farmer name", "किसान का नाम बदलें"), tint = c.text)
                    }
                }
            }
        }
        item("records-heading") { FarmSectionHeading(t("My saved records", "मेरे सहेजे गए रिकॉर्ड")) }
        item("records") {
            Surface(color = c.surface, shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val counts = listOf(
                        Triple(farms.size, t("Farm plots", "खेत"), Icons.Rounded.Agriculture),
                        Triple(reports.size, t("Observations", "अवलोकन"), Icons.Rounded.Description),
                        Triple(plots.size, t("Plot QR records", "प्लॉट QR"), Icons.Rounded.Map),
                        Triple(tokens.size, t("Local slips", "स्थानीय पर्चियाँ"), Icons.Rounded.QrCode2)
                    )
                    BoxWithConstraints {
                        val columns = if (maxWidth < 280.dp || LocalDensity.current.fontScale > 1.25f) 1 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            counts.chunked(columns).forEach { group ->
                                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    group.forEach { (count, label, icon) ->
                                        Surface(color = c.surface2, shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(icon, null, tint = c.text2, modifier = Modifier.size(21.dp))
                                                Text(count.toString(), style = MaterialTheme.typography.headlineSmall, color = c.text,
                                                    fontWeight = FontWeight.SemiBold)
                                                Text(label, style = MaterialTheme.typography.bodySmall, color = c.text2)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(t("${diary.size} diary entries · ${calcs.size + grainLogs.size} calculations", "${diary.size} डायरी प्रविष्टियाँ · ${calcs.size + grainLogs.size} गणना"),
                        color = c.text2, style = MaterialTheme.typography.bodySmall)
                    FilledTonalButton(onClick = { onNavigate("reports") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_records_open")) {
                        Icon(Icons.Rounded.Description, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp)); Text(t("Open saved records", "सहेजे गए रिकॉर्ड खोलें"))
                    }
                }
            }
        }
        item("farms") {
            FarmActionRow(t("My farms & diary", "मेरे खेत और डायरी"), t("Manage your local farm details", "खेत के स्थानीय रिकॉर्ड संभालें"),
                farmToolIcon("farms"), { onNavigate("farms") })
        }
        item("settings-heading") { FarmSectionHeading(t("Preferences", "प्राथमिकताएँ")) }
        item("appearance") {
            FarmActionRow(t("Appearance", "दिखावट"), themeName(prefs.themeMode, en), Icons.Rounded.DarkMode, { dialog = "theme" },
                Modifier.testTag("profile_theme"))
        }
        item("language") {
            FarmActionRow(t("Language", "भाषा"), if (en) "English" else "हिन्दी", Icons.Rounded.Language, { dialog = "language" },
                Modifier.testTag("profile_language"))
        }
        item("notices") {
            FarmActionRow(t("Local notices", "स्थानीय सूचनाएँ"), t("View on-device weather and farm notices", "फ़ोन की मौसम और खेत सूचनाएँ"),
                Icons.Rounded.Notifications, { onNavigate("notifications") })
        }
        item("privacy-heading") { FarmSectionHeading(t("Data & privacy", "डेटा और निजता")) }
        item("privacy") {
            val animation = if (animate) Modifier.animateContentSize(tween(180)) else Modifier
            Surface(color = c.surface, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().then(animation)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Lock, null, tint = c.text2, modifier = Modifier.size(22.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("Local by default", "डिफ़ॉल्ट ऑफ़लाइन"), color = c.text, style = MaterialTheme.typography.titleMedium)
                            Text(t("Records stay on your phone", "रिकॉर्ड इसी फ़ोन पर रहते हैं"), color = c.text2, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { privacyExpanded = !privacyExpanded }, modifier = Modifier.heightIn(min = 48.dp).testTag("profile_privacy_details")) {
                            Text(if (privacyExpanded) t("Less", "कम") else t("Details", "विवरण"))
                        }
                    }
                    AnimatedVisibility(visible = privacyExpanded,
                        enter = if (animate) fadeIn(tween(160)) else EnterTransition.None,
                        exit = if (animate) fadeOut(tween(100)) else ExitTransition.None) {
                        Text(t("Farm photos, notes, measurements and saved history remain on this device. The optional Open-Meteo forecast uses only the selected public town after you confirm. Official links open on your tap. No farm-specific API key or live surveillance feed is connected. Review or remove individual records using their original screens.",
                            "खेत की फ़ोटो, नोट, माप और इतिहास फ़ोन पर रहते हैं। Open-Meteo मौसम में आपकी पुष्टि के बाद केवल चुने हुए सार्वजनिक नगर का उपयोग होता है। सरकारी लिंक टैप पर खुलते हैं। खेती के लिए अलग API कुंजी या लाइव निगरानी नहीं जुड़ी है। अलग रिकॉर्ड उनकी स्क्रीन से देखें या हटाएँ।"),
                            color = c.text2, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (onAskAi != null) item("ask_ai") {
            FarmActionRow(t("Ask in Ram Agro AI", "Ram Agro AI में पूछें"), t("Review selected local context before preparing a chat draft", "चैट का मसौदा बनाने से पहले चुनी जानकारी जाँचें"),
                Icons.Rounded.Chat, onAskAi, Modifier.testTag("profile_ask_ai"))
        }
        item("tools") {
            FarmActionRow(t("All farm tools", "सभी खेती के औज़ार"), t("Browse the working tools and official references", "काम के औज़ार और सरकारी संदर्भ देखें"),
                Icons.Rounded.Apps, { onNavigate("services") }, Modifier.testTag("profile_tools_directory"))
        }
    }
    when (dialog) {
        "name" -> AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(t("Edit farmer name", "किसान का नाम बदलें")) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("Saved only on this device.", "केवल इस फ़ोन पर सहेजा जाएगा।"), color = c.text2)
                OutlinedTextField(draftName, { draftName = it.take(80) }, label = { Text(t("Name", "नाम")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("farmer_name_input"))
            } },
            confirmButton = { TextButton(onClick = {
                vm.saveFarmerName(draftName.trim())
                vm.showToast(t("Name saved", "नाम सहेजा गया"))
                dialog = ""
            }, modifier = Modifier.testTag("save_farmer_name")) { Text(t("Save", "सहेजें")) } },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text(t("Cancel", "रद्द")) } })
        "theme" -> ProfileChoiceDialog(t("Appearance", "दिखावट"),
            ThemeMode.entries.map { themeName(it, en) }, ThemeMode.entries.indexOf(prefs.themeMode),
            { vm.setThemeMode(ThemeMode.entries[it]); dialog = "" }, { dialog = "" }, t("Cancel", "रद्द"))
        "language" -> ProfileChoiceDialog(t("Language", "भाषा"), listOf("हिन्दी", "English"), if (en) 1 else 0,
            { vm.setLang(if (it == 1) "en" else "hi"); dialog = "" }, { dialog = "" }, t("Cancel", "रद्द"))
    }
}

@Composable
private fun ProfileChoiceDialog(title: String, choices: List<String>, selected: Int, onChoose: (Int) -> Unit,
    onDismiss: () -> Unit, cancel: String) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) },
        text = { Column(Modifier.selectableGroup()) { choices.forEachIndexed { i, label ->
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).selectable(i == selected, role = Role.RadioButton,
                onClick = { onChoose(i) }).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = i == selected, onClick = null)
                Spacer(Modifier.width(8.dp)); Text(label, style = MaterialTheme.typography.bodyLarge)
            }
        } } }, confirmButton = { TextButton(onClick = onDismiss) { Text(cancel) } })
}
