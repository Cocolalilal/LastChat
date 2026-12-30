package com.ramagro.ai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
fun SchemesScreen(vm: MainViewModel, lang: String, onBack: () -> Unit, onAskAi: ((String) -> Unit)? = null) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    var filter by remember { mutableStateOf(SchemeApplicationFilter.ALL) }
    val visible = vm.schemes.filter { filter.accepts(farmSchemeGuide(it.id, en)?.applicationStatus ?: SchemeApplicationStatus.CHECK_PORTAL) }
    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(title = if (en) "Govt. Schemes" else "सरकारी कृषि योजनाएँ", onBack = onBack)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(if (en) "Official references reviewed 30 Dec 2026. Current terms and application availability must be checked on the official portal; this is not live eligibility data." else
                    "आधिकारिक संदर्भ 30 दिसंबर 2026 को जाँचे गए। वर्तमान शर्तें व आवेदन की उपलब्धता आधिकारिक पोर्टल पर देखें; यह लाइव पात्रता डेटा नहीं है।", style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SchemeApplicationFilter.entries) { option ->
                        FilterChip(selected = filter == option, onClick = { filter = option }, label = { Text(option.label(en)) })
                    }
                }
            }
            if (visible.isEmpty()) item {
                RaCard {
                    Text(if (en) "No application windows of this type have been verified in the reference list. Check the official portal for current availability." else
                        "इस प्रकार की आवेदन अवधि संदर्भ सूची में सत्यापित नहीं है। वर्तमान उपलब्धता आधिकारिक पोर्टल पर जाँचें।", color = c.text2, style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(visible, key = { it.id }) { s ->
                val saved = prefs.savedSchemes.contains(s.id)
                val guide = farmSchemeGuide(s.id, en)
                RaCard {
                    // A consistent local illustration, not a fetched or official photograph.
                    Box(Modifier.fillMaxWidth().aspectRatio(3.2f).clip(RoundedCornerShape(14.dp)).background(c.greenTint)) {
                        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(when (s.id) { "s1", "s3" -> Icons.Default.AccountBalance; "s2" -> Icons.Default.Agriculture; "s4" -> Icons.Default.Eco; else -> Icons.Default.Grass }, contentDescription = null, tint = c.primary, modifier = Modifier.size(38.dp))
                            Text(if (en) "Illustrative icon · not official photo" else "स्थानीय चित्र-चिह्न · आधिकारिक फोटो नहीं", color = c.text2, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val status = guide?.applicationStatus ?: SchemeApplicationStatus.CHECK_PORTAL
                            StatusBadge(status.label(en), when (status) {
                                SchemeApplicationStatus.OPEN_VERIFIED -> BadgeTone.SUCCESS
                                SchemeApplicationStatus.CLOSED_VERIFIED -> BadgeTone.WARNING
                                SchemeApplicationStatus.CHECK_PORTAL -> BadgeTone.NEUTRAL
                            })
                            Spacer(Modifier.height(6.dp))
                            Text(guide?.title ?: s.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = c.text)
                            Spacer(Modifier.height(8.dp))
                            Text(if (en) "What it is" else "योजना क्या है", fontWeight = FontWeight.SemiBold, color = c.primary)
                            Text(guide?.purpose ?: s.benefit, fontSize = 14.sp, color = c.text)
                            Spacer(Modifier.height(6.dp))
                            Text(if (en) "What to check" else "क्या जाँचें", fontWeight = FontWeight.SemiBold, color = c.primary)
                            Text(guide?.check ?: s.desc, fontSize = 13.sp, color = c.text2)
                            guide?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(if (en) "Application dates" else "आवेदन तिथियाँ", fontWeight = FontWeight.SemiBold, color = c.primary)
                                Text((if (en) "Start: " else "शुरू: ") + (it.applicationStart ?: if (en) "Not verified" else "सत्यापित नहीं") +
                                    (if (en) "  ·  End: " else "  ·  अंत: ") + (it.applicationEnd ?: if (en) "Not verified" else "सत्यापित नहीं"), color = c.text2, style = MaterialTheme.typography.bodySmall)
                                Text((if (en) "Official source: " else "आधिकारिक स्रोत: ") + it.source +
                                    (if (en) " · Reference checked: " else " · संदर्भ जाँच: ") + it.referenceCheckedOn, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
                            }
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
                        text = guide?.action ?: if (en) "Open Official Portal" else "आधिकारिक पोर्टल खोलें",
                        icon = Icons.Default.OpenInNew,
                        variant = ButtonVariant.SOFT,
                        compact = true,
                        onClick = { IntentHelper.openUrl(context, guide?.url ?: s.url) }
                    )
                    if (guide != null && onAskAi != null) {
                        TextButton(onClick = { onAskAi(if (en) "Explain ${guide.title} and official application steps." else "${guide.title} और आधिकारिक आवेदन प्रक्रिया समझाइए।") }, modifier = Modifier.fillMaxWidth().testTag("farm_scheme_ai_${s.id}")) {
                            Text(if (en) "Ask AI about this scheme" else "इस योजना के बारे में AI से पूछें")
                        }
                    }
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
    onNavigate: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    onAskAi: (() -> Unit)? = null,
) = FarmProfileContent(vm, lang, onNavigate, onBack, onAskAi)
