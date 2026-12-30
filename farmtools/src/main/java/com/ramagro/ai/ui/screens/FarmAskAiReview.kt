package com.ramagro.ai.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.ramagro.ai.FarmAskDraft
import com.ramagro.ai.FarmAskDraftContract

private const val HOST_BRIDGE = "me.rerere.rikkahub.ui.activity.FarmAskHostActivity"
internal fun farmAskHostIntent(context: Context) = Intent(FarmAskDraftContract.ACTION).setClassName(context.packageName, HOST_BRIDGE)
internal fun hasFarmAskHost(context: Context): Boolean = farmAskHostIntent(context).resolveActivity(context.packageManager) != null

/** Review the exact immutable draft before a local, never-auto-sent handoff to the host. */
@Composable
internal fun FarmAskAiReview(lang: String, weather: String?, observation: String?, farms: String?, diary: String? = null, initialQuestion: String = "", pageSummary: String? = null, regionSummary: String? = null, onDismiss: () -> Unit, onOpenDraft: (String) -> Unit) {
    val en = lang == "en"
    fun t(hi: String, english: String) = if (en) english else hi
    var question by remember(initialQuestion) { mutableStateOf(initialQuestion.take(FarmAskDraftContract.MAX_QUESTION_LENGTH)) }
    var useWeather by remember { mutableStateOf(false) }
    var useReport by remember { mutableStateOf(false) }
    var useFarms by remember { mutableStateOf(false) }
    var useDiary by remember { mutableStateOf(false) }
    var usePage by remember { mutableStateOf(false) }
    var useRegion by remember { mutableStateOf(false) }
    var reviewed by remember { mutableStateOf<String?>(null) }
    val draft = FarmAskDraft.build(question, weather.takeIf { useWeather }, observation.takeIf { useReport }, farms.takeIf { useFarms }, diary.takeIf { useDiary }, pageSummary.takeIf { usePage }, regionSummary.takeIf { useRegion })
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(t("Ram Agro AI से पूछें", "Ask in Ram Agro AI")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (reviewed == null) {
                    Text(t("सिर्फ़ चुना गया सारांश चैट ड्राफ्ट में जाएगा। Ram Agro AI में Automatic NVIDIA मॉडल चुनेगा। ड्राफ्ट पढ़कर Send दबाएँ। अभी कोई नेटवर्क अनुरोध नहीं है।", "Only selected summaries enter a local chat draft. Automatic NVIDIA selects a compatible model. Review and press Send in Ram Agro AI. No network request is made here."))
                    OutlinedTextField(question, { question = it.take(FarmAskDraftContract.MAX_QUESTION_LENGTH) }, label = { Text(t("खेती का सवाल", "Farm question")) }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("farm_ai_question"))
                    FarmAskOption(t("सार्वजनिक नगर का मौसम", "Public-town forecast"), weather != null, useWeather, { useWeather = it })
                    FarmAskOption(t("हाल का सहेजा अवलोकन", "Recent saved observation"), observation != null, useReport, { useReport = it })
                    FarmAskOption(t("खेतों का कुल क्षेत्रफलों वाला सारांश", "Aggregate saved farm areas"), farms != null, useFarms, { useFarms = it })
                    FarmAskOption(t("डायरी का केवल कुल रिकॉर्ड और फ़सल सारांश", "Aggregate diary count and crops only"), diary != null, useDiary, { useDiary = it })
                    if (pageSummary != null) FarmAskOption(t("इस पेज का चुना सहेजा सारांश", "This page's selected saved summary"), true, usePage, { usePage = it })
                    if (regionSummary != null) FarmAskOption(t("फसल सलाह के लिए चुना सार्वजनिक नगर", "Selected public town for crop advice"), true, useRegion, { useRegion = it })
                    Text(t("फ़ोटो, निजी GPS, खेत का नाम, सीमा, API key व पूरी डायरी नहीं जोड़ी जाती।", "Photos, exact GPS, farm names, boundaries, API keys and full diaries are never attached."), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(t("गंतव्य: इसी फ़ोन की Ram Agro AI चैट ड्राफ्ट स्क्रीन। Automatic NVIDIA मॉडल चुनेगा; Send से पहले आप पाठ बदल सकते हैं।", "Destination: Ram Agro AI's chat draft on this phone. Automatic NVIDIA selects the model; edit the text before sending."), style = MaterialTheme.typography.titleSmall)
                    Text(reviewed.orEmpty(), modifier = Modifier.testTag("farm_ai_exact_preview"), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            if (reviewed == null) TextButton(onClick = { reviewed = draft }, enabled = draft != null, modifier = Modifier.testTag("farm_ai_review")) { Text(t("पूरा पाठ देखें", "Review exact text")) }
            else TextButton(onClick = { reviewed?.let(onOpenDraft) }, modifier = Modifier.testTag("farm_ai_open_draft")) { Text(t("चैट ड्राफ्ट खोलें", "Open chat draft")) }
        },
        dismissButton = { TextButton(onClick = { if (reviewed != null) reviewed = null else onDismiss() }) { Text(if (reviewed != null) t("बदलें", "Edit") else t("रद्द", "Cancel")) } })
}

@Composable
private fun FarmAskOption(label: String, enabled: Boolean, checked: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = change, enabled = enabled)
        Text(label, modifier = Modifier.weight(1f))
    }
}
