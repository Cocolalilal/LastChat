package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ramagro.ai.data.local.FarmEntity
import com.ramagro.ai.FarmAskDraft
import com.ramagro.ai.FarmVisionDraft
import com.ramagro.ai.util.IntentHelper
import com.ramagro.ai.ui.components.AppHeader
import com.ramagro.ai.ui.theme.AgroTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Local sowing calendar only: no invented crop stages, reminders or harvest date. */
@Composable
fun FarmCalendarScreen(farms: List<FarmEntity>, lang: String, onBack: () -> Unit, onManage: () -> Unit,
                       onAdd: () -> Unit = onManage, onAskAi: ((String?) -> Unit)? = null,
                       publicTown: String? = null, onChooseTown: (() -> Unit)? = null) {
    val c = AgroTheme.colors
    val context = LocalContext.current
    val en = lang == "en"
    val today = LocalDate.now()
    val locale = Locale.forLanguageTag(if (en) "en-IN" else "hi-IN")
    val format = DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(locale)
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    val sowings = remember(farms) { farms.mapNotNull { farm -> savedSowingDate(farm.sowingDate)?.let { it to farm } }.groupBy({ it.first }, { it.second }) }
    val visible = selected?.let { sowings[it].orEmpty() } ?: farms
    Column(Modifier.fillMaxSize().background(c.bg).padding(horizontal = 16.dp)) {
        AppHeader(if (en) "Crop Calendar" else "फसल कैलेंडर", onBack)
        LazyColumn(Modifier.fillMaxSize().testTag("farm_calendar_list"), contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(today.format(format), color = c.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(if (en) "${farms.size} saved farms · ${sowings.values.sumOf { it.size }} sowing dates" else
                            "${farms.size} सहेजे खेत · ${sowings.values.sumOf { it.size }} बुवाई तिथियाँ", color = c.text2)
                        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().testTag("farm_calendar_add_crop")) {
                            Text(if (en) "Add crop & sowing date" else "फसल व बुवाई तारीख जोड़ें")
                        }
                        TextButton(onManage) { Text(if (en) "Manage farms and sowing dates" else "खेत और बुवाई की तिथियाँ सँभालें") }
                        if (onAskAi != null) OutlinedButton(onClick = { onAskAi(FarmAskDraft.calendarSummary(selected, if (selected != null) visible.map { it.crop } else emptyList())) }, modifier = Modifier.fillMaxWidth().testTag("farm_calendar_ask_ai")) {
                            Text(if (en) "Ask AI about crop planning" else "फसल योजना के लिए AI से पूछें")
                        }
                    }
                }
            }
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { month = month.minusMonths(1); selected = null }, modifier = Modifier.testTag("farm_calendar_previous")) { Text("‹") }
                            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)), fontWeight = FontWeight.Bold, color = c.text)
                            TextButton(onClick = { month = month.plusMonths(1); selected = null }, modifier = Modifier.testTag("farm_calendar_next")) { Text("›") }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            (if (en) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("सो", "मं", "बु", "गु", "शु", "श", "र")).forEach {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, style = MaterialTheme.typography.labelSmall, color = c.text2) }
                            }
                        }
                        monthGrid(month).chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth()) {
                                week.forEach { date ->
                                    if (date == null) Spacer(Modifier.weight(1f).height(44.dp))
                                    else {
                                        val count = sowings[date]?.size ?: 0
                                        val highlight = date == today || date == selected
                                        TextButton(onClick = { selected = date }, modifier = Modifier.weight(1f).height(44.dp).testTag("farm_calendar_day_$date"), contentPadding = PaddingValues(0.dp)) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(date.dayOfMonth.toString(), fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (highlight) c.primary else c.text)
                                                if (count > 0) Text("•$count", style = MaterialTheme.typography.labelSmall, color = c.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(onClick = { month = YearMonth.from(today); selected = today }) { Text(if (en) "Today" else "आज") }
                            TextButton(onClick = { selected = null }) { Text(if (en) "All saved crops" else "सभी सहेजी फसलें") }
                        }
                        Text(if (en) "Dots mark saved sowing dates. Tap a date to view records. No harvest dates are estimated." else
                            "बिंदु सहेजी बुवाई तिथियाँ दिखाते हैं। रिकॉर्ड के लिए तारीख दबाएँ। कटाई तिथि का अनुमान नहीं लगाया गया है।", color = c.text2, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (en) "Regional farming guidance" else "क्षेत्र के अनुसार खेती सलाह", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.text)
                        Text(publicTown ?: if (en) "No public town selected. Choose a town or enter your district in the AI question." else "सार्वजनिक नगर नहीं चुना। नगर चुनें या AI सवाल में अपना जिला लिखें।", color = c.text2)
                        if (onChooseTown != null) TextButton(onChooseTown) { Text(if (en) "Choose public town" else "सार्वजनिक नगर चुनें") }
                        Text(if (en) "For crop advice, select a saved date and opt in to share its crop summary or public town in the AI review. No automatic data sharing or live advisory has occurred." else "फसल सलाह के लिए सहेजी तारीख चुनें और AI समीक्षा में उसका फसल सारांश या सार्वजनिक नगर साझा करने का विकल्प चुनें। अपने आप डेटा या लाइव सलाह नहीं ली गई।", style = MaterialTheme.typography.bodySmall, color = c.text2)
                        OutlinedButton(onClick = { IntentHelper.openUrl(context, "https://mausam.imd.gov.in/responsive/agromet_adv_ser_block_current_en.php") }, modifier = Modifier.fillMaxWidth()) { Text(if (en) "Official IMD agromet bulletins" else "IMD की आधिकारिक कृषि-मौसम सलाह") }
                        TextButton(onClick = { IntentHelper.openUrl(context, FarmVisionDraft.ICAR) }) { Text(if (en) "ICAR Farmers Corner" else "ICAR किसान संदर्भ") }
                        TextButton(onClick = { IntentHelper.openUrl(context, FarmVisionDraft.KVK) }) { Text(if (en) "Ask KVK for local crop advice" else "स्थानीय फसल सलाह के लिए KVK") }
                    }
                }
            }
            item { Text(selected?.format(format) ?: if (en) "Saved crops" else "सहेजी फसलें", style = MaterialTheme.typography.titleMedium, color = c.text) }
            if (visible.isEmpty()) item {
                Text(if (farms.isEmpty()) { if (en) "Add a farm with its actual sowing date to populate your calendar." else "कैलेंडर के लिए असली बुवाई तिथि के साथ खेत जोड़ें।" }
                else { if (en) "No saved sowing records on this date." else "इस तारीख पर बुवाई का कोई सहेजा रिकॉर्ड नहीं है।" }, color = c.text2)
            }
            items(visible.sortedBy { savedSowingDate(it.sowingDate) ?: LocalDate.MAX }, key = { it.id }) { farm ->
                val date = savedSowingDate(farm.sowingDate)
                val age = date?.let { cropAge(it, today) }
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(farm.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Text(farm.crop, style = MaterialTheme.typography.bodyMedium)
                        Text(date?.let { (if (en) "Sowing: " else "बुवाई: ") + it.format(format) }
                            ?: if (en) "No valid sowing date recorded" else "बुवाई तिथि दर्ज नहीं है")
                        if (age != null) Text(if (en) "Crop age: $age days" else "फसल की उम्र: $age दिन")
                        else if (date != null) Text(if (en) "Sowing is planned for a future date" else "बुवाई की योजना भविष्य की है")
                    }
                }
            }
        }
    }
}
