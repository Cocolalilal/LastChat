package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.data.seed.NaturalFarmingData
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper
import java.util.Locale

@Composable
fun NaturalFarmingScreen(vm: MainViewModel, lang: String, onBack: () -> Unit) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    fun t(hi: String, english: String) = if (en) english else hi
    var search by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("L") }
    val acres = area.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it <= 100000 }
    val chosenRate = rate.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 && it <= 100000 }
    val total = if (acres != null && chosenRate != null) acres * chosenRate else null
    val topics = remember(search) { NaturalFarmingData.TOPICS.filter { search.isBlank() || it.en.contains(search, true) || it.hi.contains(search, true) } }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { AppHeader(title = t("प्राकृतिक खेती", "Natural farming"), onBack = onBack) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { RaCard {
                Text(t("प्रमाणित प्रशिक्षण संदर्भ", "Official training references"), style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(t("ICAR/KVK प्रशिक्षण में शामिल विषय। पुरानी अप्रमाणित खुराक हटा दी गई है। अपने खेत के लिए स्थानीय विशेषज्ञ से पुष्टि करें।", "Topics documented in ICAR/KVK training. Unverified prefilled recipes and doses have been removed. Confirm crop-specific use with a local expert."), fontSize = 12.sp, color = c.text2)
                Spacer(Modifier.height(8.dp))
                PrimaryButton(text = t("प्राकृतिक खेती सरकारी पोर्टल", "Natural farming government portal"), icon = Icons.AutoMirrored.Filled.OpenInNew, onClick = { IntentHelper.openUrl(context,"https://naturalfarming.dac.gov.in/") })
            } }
            item { RaCard {
                Text(t("आपकी तय मात्रा का हिसाब", "Your chosen quantity calculator"), style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(t("स्थानीय विशेषज्ञ से तय प्रति एकड़ दर लिखें। यह केवल गुणा है, खाद या दवा की खुराक निर्धारित नहीं करता।", "Enter the rate already selected with local advice. This only multiplies your rate by area; it is not a dosage recommendation."), fontSize = 12.sp, color = c.textMuted)
                OutlinedTextField(area, { area = it }, label = { Text(t("क्षेत्रफल (एकड़)", "Area (acres)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(rate, { rate = it }, label = { Text(t("आपकी दर प्रति एकड़", "Your rate per acre")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChipPill("L", unit == "L", { unit = "L" }); FilterChipPill("kg", unit == "kg", { unit = "kg" }) }
                Text(t("कुल मात्रा", "Calculated total") + ": " + (total?.let { "${"%.2f".format(Locale.US,it)} $unit" } ?: "—"), color = c.text, style = MaterialTheme.typography.titleMedium)
            } }
            item { SearchBar(value = search, onValueChange = { search = it }, placeholder = t("प्रशिक्षण विषय खोजें…", "Search training topics…"), onSubmit = {}) }
            items(topics, key = { it.en }) { topic ->
                RaCard(onClick = { IntentHelper.openUrl(context, topic.source) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.MenuBook, null, tint = c.primary)
                        Column(Modifier.weight(1f)) {
                            Text(t(topic.hi, topic.en), style = MaterialTheme.typography.titleMedium, color = c.text)
                            Text(t(topic.detailHi, topic.detailEn), fontSize = 12.sp, color = c.text2)
                            Text(t("स्रोत: ICAR / KVK · खोलें", "Source: ICAR / KVK · Open"), fontSize = 11.sp, color = c.textMuted)
                        }
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = t("आधिकारिक स्रोत खोलें", "Open official source"), tint = c.text2)
                    }
                }
            }
            if (topics.isEmpty()) item { Text(t("कोई मिलान नहीं", "No matching topic"), color = c.textMuted) }
        }
    }
}
