package me.rerere.lastchat.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.rerere.common.platform.PlatformHaptics
import me.rerere.common.platform.PlatformHapticPattern
import me.rerere.rikkahub.ui.components.ui.LastChatItemPosition
import me.rerere.rikkahub.ui.components.ui.LastChatSwipeToDelete
import me.rerere.rikkahub.ui.components.settings.LastChatSettingGroupItem
import me.rerere.rikkahub.ui.components.settings.LastChatSettingsGroup
import me.rerere.rikkahub.ui.theme.AppShapes

@Composable
internal fun IosCharacterList(
    assistants: List<IosAssistantPreferences>,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpen: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDelete: (IosAssistantPreferences) -> Unit,
    deletedName: String?,
    onUndoDelete: () -> Unit,
    platformHaptics: PlatformHaptics,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Characters",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = AppShapes.SearchField,
            placeholder = { Text("Search characters...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        )
        val visible = if (query.isBlank()) {
            assistants
        } else {
            assistants.filter { it.name.contains(query, ignoreCase = true) }
        }
        if (deletedName != null) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "Character $deletedName deleted",
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onUndoDelete) {
                        Text("Undo", color = MaterialTheme.colorScheme.inversePrimary)
                    }
                }
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            visible.forEachIndexed { index, assistant ->
                val position = when {
                    visible.size == 1 -> LastChatItemPosition.ONLY
                    index == 0 -> LastChatItemPosition.FIRST
                    index == visible.lastIndex -> LastChatItemPosition.LAST
                    else -> LastChatItemPosition.MIDDLE
                }
                LastChatSwipeToDelete(
                    position = position,
                    deleteEnabled = assistants.size > 1,
                    onHaptic = { platformHaptics.perform(PlatformHapticPattern.Pop) },
                    onDelete = { onDelete(assistant) },
                ) {
                    IosCharacterRow(
                        assistant = assistant,
                        onOpen = {
                            platformHaptics.perform(PlatformHapticPattern.Pop)
                            onOpen(assistant.id)
                        },
                        onCopy = {
                            platformHaptics.perform(PlatformHapticPattern.Pop)
                            onCopy(assistant.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IosCharacterRow(
    assistant: IosAssistantPreferences,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(0.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onOpen)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IosAvatarView(
            avatar = assistant.avatar,
            letter = iosAvatarLetter(assistant.name, "G"),
            size = 40.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(
                assistant.name.ifBlank { "Character" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.Rounded.ContentCopy,
            contentDescription = "Clone",
            modifier = Modifier.size(20.dp).clickable(onClick = onCopy),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
        )
        Icon(
            Icons.Rounded.DragIndicator,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
internal fun IosCharacterDetailHome(
    assistant: IosAssistantPreferences,
    darkTheme: Boolean,
    onProfile: () -> Unit,
    onPrompt: () -> Unit,
    onContext: () -> Unit,
    onModels: () -> Unit,
    onMemory: () -> Unit,
    onTools: () -> Unit,
    onUi: () -> Unit,
    onAdvanced: () -> Unit,
    platformHaptics: PlatformHaptics,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IosAvatarView(
                avatar = assistant.avatar,
                letter = iosAvatarLetter(assistant.name, "G"),
                size = 96.dp,
            )
            Text(
                assistant.name.ifBlank { "Character" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (assistant.systemPrompt.isNotBlank()) {
                Text(
                    assistant.systemPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }
        LastChatSettingsGroup(title = "Configuration") {
            characterCard(Icons.Rounded.Person, "Profile", "Name, avatar, tags, appearance", darkTheme, platformHaptics, onProfile)
            characterCard(Icons.AutoMirrored.Rounded.Chat, "Prompt", "System prompts, quick messages, presets", darkTheme, platformHaptics, onPrompt)
            characterCard(Icons.Rounded.DataObject, "Context Management", "Lorebooks, time awareness, message history, search results", darkTheme, platformHaptics, onContext)
            characterCard(Icons.Rounded.Psychology, "Models", "Chat model, background model, generation settings", darkTheme, platformHaptics, onModels)
        }
        LastChatSettingsGroup(title = "Capabilities") {
            characterCard(Icons.Rounded.Memory, "Memory", "Memory settings, recent chats, RAG", darkTheme, platformHaptics, onMemory)
            characterCard(Icons.Rounded.Build, "Tools & Search", "Search providers, local tools, plugins", darkTheme, platformHaptics, onTools)
        }
        LastChatSettingsGroup(title = "Other") {
            characterCard(Icons.Rounded.Palette, "UI Customization", "Per-character display settings", darkTheme, platformHaptics, onUi)
            characterCard(Icons.Rounded.Tune, "Advanced", "Templates, regex, custom headers", darkTheme, platformHaptics, onAdvanced)
        }
    }
}

@Composable
private fun characterCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    darkTheme: Boolean,
    platformHaptics: PlatformHaptics,
    onClick: () -> Unit,
) {
    LastChatSettingGroupItem(
        title = title,
        subtitle = subtitle,
        darkTheme = darkTheme,
        icon = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        onHaptic = { platformHaptics.perform(PlatformHapticPattern.Pop) },
        onClick = onClick,
    )
}
