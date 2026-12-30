package com.ramagro.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ramagro.ai.ui.MainViewModel
import com.ramagro.ai.ui.components.*
import com.ramagro.ai.ui.theme.AgroTheme

@Composable
fun CommunityScreen(
    vm: MainViewModel,
    lang: String,
    onBack: () -> Unit
) {
    val c = AgroTheme.colors
    val en = lang == "en"
    val clipboard = LocalClipboardManager.current
    val posts by vm.posts.collectAsState()
    val prefs by vm.prefs.collectAsState()

    var search by remember { mutableStateOf("") }
    var cropFilter by remember { mutableStateOf("सभी") }
    var showForm by remember { mutableStateOf(false) }
    var newCrop by remember { mutableStateOf("गेहूँ") }
    var newTitle by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }
    var newPhoto by remember { mutableStateOf("") }

    var replyTargetId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) newPhoto = uri.toString()
    }

    val crops = listOf("सभी", "गेहूँ", "सरसों", "टमाटर", "धान", "प्याज़", "बाजरा")
    val filtered = remember(posts, search, cropFilter) {
        posts.filter { p ->
            (cropFilter == "सभी" || p.crop == cropFilter) &&
                (search.isBlank() || p.title.contains(search, true) || p.body.contains(search, true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AppHeader(
                title = if (en) "Farmer Community" else "किसान चर्चा",
                onBack = onBack,
                right = {
                    IconButton(
                        onClick = { showForm = !showForm },
                        modifier = Modifier.testTag("toggle_ask_post")
                    ) {
                        Icon(if (showForm) Icons.Default.Close else Icons.Default.AddComment, contentDescription = "Ask", tint = c.primary)
                    }
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.skyCard)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = c.info, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (en) "Private on-device discussion notes. Posts and replies are not published or delivered to other farmers." else "फ़ोन पर निजी चर्चा नोट्स। प्रश्न और जवाब दूसरे किसानों को भेजे या प्रकाशित नहीं होते।",
                        fontSize = 11.5.sp,
                        color = c.info
                    )
                }
            }

            if (showForm) {
                item {
                    RaCard {
                        Text(if (en) "Add Question to Notes" else "नया प्रश्न नोट करें", style = MaterialTheme.typography.titleMedium, color = c.text)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(crops.drop(1)) { cr ->
                                FilterChipPill(cr, newCrop == cr, { newCrop = cr })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text(if (en) "Question Title" else "प्रश्न का शीर्षक") },
                            modifier = Modifier.fillMaxWidth().testTag("community_title_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newBody,
                            onValueChange = { newBody = it },
                            label = { Text(if (en) "Details (symptoms, crop stage)" else "विवरण (लक्षण, फ़सल अवस्था)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (newPhoto.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            AsyncImage(
                                model = com.ramagro.ai.localFarmPhoto(newPhoto),
                                contentDescription = "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = if (en) "Attach Photo" else "फ़ोटो जोड़ें",
                                icon = Icons.Default.Photo,
                                variant = ButtonVariant.OUTLINE,
                                compact = true,
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryButton(
                                text = if (en) "Post" else "पोस्ट करें",
                                icon = Icons.AutoMirrored.Filled.Send,
                                compact = true,
                                onClick = {
                                    if (newTitle.isNotBlank()) {
                                        vm.addCommunityPost(newCrop, newTitle, newBody, newPhoto)
                                        newTitle = ""
                                        newBody = ""
                                        newPhoto = ""
                                        showForm = false
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("submit_community_post")
                            )
                        }
                    }
                }
            }

            item {
                SearchBar(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = if (en) "Search discussions..." else "प्रश्न या फ़सल खोजें..."
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(crops) { cr ->
                        FilterChipPill(cr, cropFilter == cr, { cropFilter = cr })
                    }
                }
            }

            if (filtered.isEmpty()) item {
                EmptyState(if (en) "No local discussions" else "कोई स्थानीय चर्चा नहीं", icon = Icons.Default.ChatBubbleOutline)
            }
            items(filtered, key = { it.id }) { post ->
                val liked = prefs.postLikes.contains(post.id)
                RaCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.author, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = c.text)
                            Text("${post.village} · ${post.crop}", fontSize = 11.5.sp, color = c.textMuted)
                        }
                        StatusBadge(post.crop, BadgeTone.SUCCESS)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(post.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.text)
                    if (post.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(post.body, fontSize = 13.sp, color = c.text2)
                    }
                    if (post.photoPath.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        AsyncImage(
                            model = com.ramagro.ai.localFarmPhoto(post.photoPath),
                            contentDescription = "Post attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = c.divider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { vm.togglePostLike(post.id) }) {
                            Icon(
                                if (liked) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                                contentDescription = "Helpful",
                                tint = if (liked) c.primary else c.text2,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("${post.likes + if (liked) 1 else 0}", color = if (liked) c.primary else c.text2, fontSize = 12.5.sp)
                        }
                        TextButton(onClick = { replyTargetId = if (replyTargetId == post.id) null else post.id }) {
                            Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Reply", tint = c.text2, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("${post.replies.size} ${if (en) "Replies" else "उत्तर"}", color = c.text2, fontSize = 12.5.sp)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString("${post.title}\n${post.body}"))
                            vm.showToast(if (en) "Copied" else "कॉपी हो गया")
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = c.textMuted, modifier = Modifier.size(17.dp))
                        }
                    }

                    if (post.replies.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.surface2)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            post.replies.forEach { rep ->
                                Column {
                                    Text(rep.author, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = c.primary)
                                    Text(rep.text, fontSize = 12.5.sp, color = c.text)
                                }
                            }
                        }
                    }

                    if (replyTargetId == post.id) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text(if (en) "Write a reply..." else "अपना सुझाव लिखें...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    vm.addCommunityReply(post.id, replyText)
                                    replyText = ""
                                    replyTargetId = null
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = c.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
