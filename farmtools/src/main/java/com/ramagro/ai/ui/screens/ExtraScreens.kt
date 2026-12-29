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
    onNavigate: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    onAskAi: (() -> Unit)? = null,
) = FarmProfileContent(vm, lang, onNavigate, onBack, onAskAi)
