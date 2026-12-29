package com.ramagro.ai.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.util.IntentHelper

@Composable
fun AgriGptScreen(
    vm: MainViewModel,
    lang: String,
    initialQuestion: String,
    onBack: () -> Unit,
    onAskAi: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val chats by vm.chats.collectAsState()
    val speakingId by vm.speakingId.collectAsState()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(initialQuestion) {
        if (initialQuestion.isNotBlank()) {
            vm.askAgriFaq(initialQuestion)
            vm.initialGptQuestion = ""
        }
    }

    LaunchedEffect(chats.size) {
        if (chats.isNotEmpty()) {
            listState.animateScrollToItem(chats.size - 1)
        }
    }

    val quickChips = if (en) {
        listOf("Yellow rust in wheat", "Aphids in mustard", "Early blight tomato", "When to spray", "Soil Health Card")
    } else {
        listOf("गेहूँ में पीला रतुआ", "सरसों में माहू कीट", "टमाटर में झुलसा", "स्प्रे कब करें", "मुफ़्त मिट्टी जाँच")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        // Same neutral chrome as LastChat's main chat. This guide is not a live model.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FarmChromeButton(Icons.AutoMirrored.Filled.ArrowBack, if (en) "Back" else "वापस", onBack)
            Column(Modifier.weight(1f)) {
                Text(if (en) "Farm reference chat" else "खेती संदर्भ चैट",
                    color = c.text, style = MaterialTheme.typography.titleLarge)
                Text(if (en) "Offline reference guide" else "ऑफ़लाइन संदर्भ मार्गदर्शक",
                    color = c.text2, style = MaterialTheme.typography.bodySmall)
            }
            FarmChromeButton(Icons.Default.DeleteSweep, if (en) "New chat" else "नई चैट", { vm.clearChats() })
        }

        if (onAskAi != null) PrimaryButton(text = if (en) "Ask in LastChat AI" else "LastChat AI से पूछें", icon = Icons.Default.Chat,
            onClick = onAskAi, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("agri_ask_ai"))

        // Fixed public information pages only. No words from this field notebook enter a URL.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    IntentHelper.openUrl(context, "https://naturalfarming.dac.gov.in/")
                },
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(14.dp), tint = c.primary)
                Spacer(Modifier.width(4.dp))
                Text(if (en) "Farm reference" else "खेती संदर्भ", fontSize = 11.5.sp, color = c.primary, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    IntentHelper.openUrl(context, "https://icar.gov.in/")
                },
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp), tint = c.primary)
                Spacer(Modifier.width(4.dp))
                Text(if (en) "ICAR Search" else "ICAR वेब संदर्भ", fontSize = 11.5.sp, color = c.primary, maxLines = 1)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.greenTint)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = c.primary, modifier = Modifier.size(16.dp))
            Text(
                text = if (en) "Keyword-matched bundled references, not live AI or verified treatment advice. KCC: 1800-180-1551" else "शब्द-आधारित ऑफ़लाइन संदर्भ, लाइव AI या प्रमाणित उपचार सलाह नहीं। KCC: 1800-180-1551",
                fontSize = 11.sp,
                color = c.primary,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (chats.isEmpty()) {
                item {
                    EmptyState(
                        title = if (en) "Find farming reference topics" else "खेती के संदर्भ विषय खोजें",
                        desc = if (en) "Tap a topic or type a question. Replies match a limited bundled guide." else "विषय चुनें या प्रश्न लिखें। उत्तर सीमित ऑफ़लाइन संदर्भ से मिलते हैं।",
                        icon = Icons.Default.SupportAgent
                    )
                }
            }
            items(chats, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                val bubbleShape = if (isUser) RoundedCornerShape(24.dp, 24.dp, 6.dp, 24.dp)
                    else RoundedCornerShape(24.dp, 24.dp, 24.dp, 6.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(bubbleShape)
                            .background(if (isUser) c.primary else c.surface)
                            .border(
                                width = if (isUser) 0.dp else 1.dp,
                                color = if (isUser) Color.Transparent else c.border,
                                shape = bubbleShape
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isUser) c.btnDarkFg else c.text
                        )
                        if (!isUser) {
                            if (msg.source.isNotBlank()) {
                                StatusBadge(if (en) "Offline reference" else "ऑफ़लाइन संदर्भ", BadgeTone.INFO)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val idKey = "chat_${msg.id}"
                                AudioControls(
                                    speaking = speakingId == idKey,
                                    onToggle = { vm.toggleSpeak(idKey, msg.text) },
                                    labelListen = if (en) "Listen" else "सुनें",
                                    labelStop = if (en) "Stop" else "रोकें"
                                )
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(msg.text))
                                    vm.showToast(if (en) "Copied" else "कॉपी हुआ")
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = c.textMuted, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { IntentHelper.shareWhatsApp(context, msg.text) }) {
                                    Icon(Icons.Default.Share, contentDescription = "Share", tint = c.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(quickChips) { q ->
                FilterChipPill(text = q, selected = false, onClick = { vm.askAgriFaq(q) })
            }
        }

        // Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (en) "Ask about crop, pest, spray..." else "फ़सल, रोग या स्प्रे पूछें...") },
                singleLine = true,
                shape = RoundedCornerShape(50),
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f).testTag("gpt_input_field")
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        vm.askAgriFaq(input)
                        input = ""
                    }
                },
                modifier = Modifier.testTag("gpt_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = c.primary)
            }
        }
    }
}
