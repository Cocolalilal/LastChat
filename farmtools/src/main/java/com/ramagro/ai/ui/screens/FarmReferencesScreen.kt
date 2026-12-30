package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ramagro.ai.FarmLearningCatalog
import com.ramagro.ai.FarmLearningKind
import com.ramagro.ai.ui.components.AppHeader
import com.ramagro.ai.ui.components.PrimaryButton
import com.ramagro.ai.ui.components.RaCard
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper

/** Read-only source-backed reference library. All AI actions enter the single host chat. */
@Composable
fun FarmReferencesScreen(lang: String, onBack: () -> Unit, onAskAi: ((String) -> Unit)? = null) {
    val en = lang == "en"
    val c = AgroTheme.colors
    val context = LocalContext.current
    var kind by remember { mutableStateOf<FarmLearningKind?>(null) }
    val cards = FarmLearningCatalog.cards.filter { kind == null || it.kind == kind }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(if (en) "Farming references" else "खेती के संदर्भ", onBack)
        }
        LazyColumn(Modifier.fillMaxSize().testTag("farm_reference_list"), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                RaCard {
                    Text(if (en) "Learn & verify" else "सीखें और पुष्टि करें", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.text)
                    Text(if (en) "Read bundled crop observations and field notes. These are not live AI diagnoses, current advisories or treatment instructions. Open the official references to verify." else
                        "सहेजे फसल अवलोकन और खेत के नोट पढ़ें। ये लाइव AI निदान, वर्तमान चेतावनी या उपचार निर्देश नहीं हैं। पुष्टि के लिए आधिकारिक संदर्भ खोलें।", color = c.text2, style = MaterialTheme.typography.bodyMedium)
                    if (onAskAi != null) {
                        Spacer(Modifier.height(8.dp))
                        PrimaryButton(text = if (en) "Ask in Ram Agro AI" else "Ram Agro AI से पूछें", icon = Icons.Default.Chat,
                            onClick = { onAskAi(if (en) "Help me find reliable farming guidance." else "विश्वसनीय खेती मार्गदर्शन समझाइए।") },
                            modifier = Modifier.fillMaxWidth().testTag("agri_ask_ai"))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    FilterChip(selected = kind == null, onClick = { kind = null }, label = { Text(if (en) "All" else "सभी") })
                    FilterChip(selected = kind == FarmLearningKind.CROP_HEALTH, onClick = { kind = FarmLearningKind.CROP_HEALTH }, label = { Text(if (en) "Crop health" else "फसल स्वास्थ्य") })
                    FilterChip(selected = kind == FarmLearningKind.FIELD_NOTE, onClick = { kind = FarmLearningKind.FIELD_NOTE }, label = { Text(if (en) "Field notes" else "खेत नोट") })
                }
            }
            items(cards, key = { it.id }) { card ->
                RaCard {
                    Column(Modifier.fillMaxWidth().testTag("farm_reference_card_${card.id}"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (card.kind == FarmLearningKind.CROP_HEALTH) { if (en) "Source-linked crop guide" else "स्रोत सहित फसल मार्गदर्शिका" }
                            else { if (en) "Bundled field note · Hindi" else "ऑफ़लाइन खेत नोट" }, color = c.primary, style = MaterialTheme.typography.labelMedium)
                        Text(card.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = c.text)
                        Text(card.body, style = MaterialTheme.typography.bodyMedium, color = c.text2)
                        OutlinedButton(onClick = { IntentHelper.openUrl(context, card.url) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                            Text(if (card.kind == FarmLearningKind.CROP_HEALTH) { if (en) "Read source" else "मूल संदर्भ पढ़ें" } else { if (en) "Verify with KVK" else "KVK से पुष्टि करें" })
                        }
                        if (onAskAi != null) TextButton(onClick = { onAskAi(if (en) "Explain this farming topic: ${card.title}." else "यह खेती विषय समझाइए: ${card.title}।") }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (en) "Ask main AI about this" else "मुख्य AI से इस विषय पर पूछें")
                        }
                    }
                }
            }
        }
    }
}
