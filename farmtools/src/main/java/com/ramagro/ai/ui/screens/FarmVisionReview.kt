package com.ramagro.ai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ramagro.ai.FarmVisionDraft
import com.ramagro.ai.localFarmPhoto

/** Review happens locally. The explicit checkbox and Analyze button authorize one upload to NVIDIA. */
@Composable internal fun FarmVisionReview(lang: String, photo: String, crop: String, part: String, mode: String,
    busy: Boolean, error: Boolean, onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val english = lang == "en"
    fun t(hi: String, en: String) = if (english) en else hi
    val selected = localFarmPhoto(photo)
    var ocrOnly by remember(photo, crop, part, mode) { mutableStateOf(false) }
    var confirmed by remember(photo, crop, part, mode, ocrOnly) { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    val prompt = remember(ocrOnly, english) { com.ramagro.ai.FarmVisionContract.visibleRequest(ocrOnly, english) }
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text(t("AI फ़ोटो समीक्षा", "AI photo review")) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AsyncImage(model = selected, contentDescription = t("चुनी हुई फ़ोटो", "Selected photo"), modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = !ocrOnly, enabled = !busy, onClick = { ocrOnly = false }, label = { Text(t("Automatic जाँच", "Automatic analysis")) })
                FilterChip(selected = ocrOnly, enabled = !busy, onClick = { ocrOnly = true }, label = { Text("OCR") })
            }
            Text(t("जाँच शुरू करने पर केवल चुनी फ़ोटो (EXIF/GPS हटाकर) और जाँच का अनुरोध Automatic NVIDIA को भेजा जाएगा। परिणाम रोग की पक्की पुष्टि नहीं है।", "Analyze sends only the selected photo (EXIF/GPS removed) and this request to Automatic NVIDIA. This is not a confirmed diagnosis."))
            Text(prompt, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("farm_vision_exact_prompt"))
            Row {
                Checkbox(checked = confirmed, enabled = !busy, onCheckedChange = { confirmed = it }, modifier = Modifier.testTag("farm_vision_consent"))
                Text(t("इस फ़ोटो को NVIDIA पर जाँच के लिए भेजने की अनुमति देता हूँ।", "I agree to send this selected photo to NVIDIA for analysis."), modifier = Modifier.weight(1f))
            }
            TextButton(enabled = !busy, onClick = { searchError = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FarmVisionDraft.googleSearchUrl("", "", "plant", ocrOnly)))) }.isFailure }) { Text(t("Google पर सार्वजनिक खेती जानकारी खोजें", "Search Google for public crop information")) }
            if (!ocrOnly) TextButton(enabled = !busy, onClick = { searchError = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FarmVisionDraft.googleImageSearchUrl("", "", "plant")))) }.isFailure }) { Text(t("Google Images पर फ़सल लक्षण खोजें", "Search crop symptoms on Google Images")) }
            Text(t("Google सिर्फ़ चुने फ़सल, हिस्सा और श्रेणी के शब्द पाता है; फोटो या लोकेशन नहीं। कोई खोज परिणाम यहाँ नहीं लिया गया।", "Only standard crop, part and category labels go to Google; no photo or location. Results are not imported."), style = MaterialTheme.typography.bodySmall)
            if (searchError) Text(t("कोई ब्राउज़र उपलब्ध नहीं", "No browser available"), color = MaterialTheme.colorScheme.error)
            if (error || selected == null) Text(t("फ़ोटो तैयार नहीं हुई। फिर कोशिश करें।", "Photo could not be prepared. Try again."), color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { TextButton(enabled = FarmVisionDraft.canReview(selected != null, prompt, confirmed, busy), onClick = { onOpen(prompt) }, modifier = Modifier.testTag("farm_vision_open_draft")) { Text(if (busy) t("तैयार हो रहा है…", "Preparing…") else t("AI से जाँच करें", "Analyze with AI")) } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(t("रद्द", "Cancel")) } })
}
