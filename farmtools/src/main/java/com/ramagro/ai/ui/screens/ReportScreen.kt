package com.ramagro.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.R
import com.ramagro.ai.data.model.ScanReport
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper

@Composable
fun ReportScreen(
    lang: String,
    report: ScanReport?,
    speakingId: String?,
    onBack: () -> Unit,
    onSave: (ScanReport) -> Unit,
    onAskGpt: (String) -> Unit,
    onScanAgain: (String) -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onReportToRadar: (ScanReport) -> Unit = {}
) {
    if (report == null) return
    val c = AgroTheme.colors
    val ctx = LocalContext.current
    fun t(hi: String, en: String) = if (lang == "en") en else hi

    val sevLabel = t("निदान नहीं हुआ", "Unassessed")
    val sevTone = BadgeTone.NEUTRAL
    val speechText = t(
        "यह केवल सहेजा हुआ अवलोकन है। फ़ोटो का एआई निदान नहीं हुआ। विशेषज्ञ से पुष्टि करें।",
        "This is a saved observation, not an AI photo diagnosis. Confirm with an agricultural expert."
    )
    val isNewReference = report.source == com.ramagro.ai.data.repository.FarmReferenceTrust.SOURCE
    val displayTitle = if (isNewReference) report.diseaseName else t("पुराना असत्यापित अवलोकन", "Legacy unverified observation")

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_leaf_scanner) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AppHeader(
                title = t("फ़सल अवलोकन रिपोर्ट", "Crop Observation"),
                onBack = onBack,
                right = {
                    IconButton(
                        onClick = {
                            val txt = "Ram Agro AI Farm Tools\n${t("फ़सल", "Crop")}: ${report.crop}\n$displayTitle\n$speechText"
                            IntentHelper.shareWhatsApp(ctx, txt)
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = c.text, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onSave(report) }) {
                        Icon(Icons.Default.Bookmark, contentDescription = "Save", tint = c.primary, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.sageCard)
                    .border(1.dp, c.border, RoundedCornerShape(16.dp))
            ) {
                if (report.imagePath.isNotBlank()) AsyncImage(
                    model = com.ramagro.ai.localFarmPhoto(report.imagePath),
                    contentDescription = t("सहेजी गई फ़ोटो", "Saved photo"),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (report.imagePath.isBlank()) {
                    Text(t("फ़ोटो उपलब्ध नहीं", "No photo available"), Modifier.align(Alignment.Center), color = c.textMuted)
                }
                Box(modifier = Modifier.padding(10.dp)) { StatusBadge(sevLabel, sevTone) }
            }
        }

        item {
            RaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${report.crop}${if (report.affectedPart.isNotBlank()) " · ${report.affectedPart}" else ""}",
                            fontSize = 12.sp, color = c.textMuted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(displayTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
                        Text(speechText, fontSize = 12.5.sp, color = c.text2)
                    }
                    AudioControls(
                        speaking = speakingId == "report_${report.id}",
                        onToggle = { onToggleSpeak("report_${report.id}", speechText) },
                        labelListen = t("सुनें", "Listen"),
                        labelStop = t("रोकें", "Stop")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.yellowPale)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = c.warning, modifier = Modifier.size(16.dp))
                    Text(
                        t(
                            "यह फोटो वर्गीकरण या निदान नहीं है। किसी भी दवा का चयन करने से पहले KVK विशेषज्ञ से पुष्टि करें।",
                            "This guide does not classify the image or assess disease severity. Confirm the problem with KVK before choosing treatment."
                        ),
                        fontSize = 12.sp,
                        color = c.warning,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        item {
            RaCard {
                Text(t("अवलोकन सूची", "Observation checklist"), style = MaterialTheme.typography.titleMedium, color = c.text)
                Spacer(Modifier.height(6.dp))
                val checklist = if (isNewReference) report.tips else listOf(speechText)
                checklist.forEach { tip ->
                    Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, null, tint = c.primary, modifier = Modifier.size(16.dp))
                        Text(tip, fontSize = 13.5.sp, color = c.text2)
                    }
                }
            }
        }
        item {
            RaCard {
                Text(t("उपचार चयन बाकी", "Treatment not selected"), style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(t("निदान के बिना दवा या मात्रा सुझाई नहीं जाती। सही उत्पाद लेबल व विशेषज्ञ सलाह देखें।", "No pesticide or dosage is prescribed without an assessment. Consult a local expert and the registered product label."), fontSize = 13.sp, color = c.text2)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(t("FAQ में पूछें", "Ask FAQ"), { onAskGpt(report.crop + " " + displayTitle) }, Modifier.weight(1f), ButtonVariant.SOFT, Icons.Default.Chat)
                    PrimaryButton(t("सेव करें", "Save Report"), { onSave(report) }, Modifier.weight(1f), ButtonVariant.PRIMARY, Icons.Default.Bookmark)
                }
                PrimaryButton(
                    t("आसपास के कीट एवं रोग में रिपोर्ट करें (असत्यापित)", "Report to Pest Radar (Unverified)"),
                    { onReportToRadar(report) },
                    Modifier.fillMaxWidth(),
                    ButtonVariant.OUTLINE,
                    Icons.Default.Radar,
                    compact = true
                )
            }
        }

        item {
            PrimaryButton(t("दोबारा स्कैन करें", "Scan Again"), { onScanAgain(report.category) }, variant = ButtonVariant.OUTLINE, icon = Icons.Default.PhotoCamera)
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
