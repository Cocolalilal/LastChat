package me.rerere.rikkahub.ui.pages.assistant.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.getEffectiveDisplaySetting
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantUISettings

import me.rerere.rikkahub.ui.components.ui.Select
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.setting.components.SettingsGroup
import me.rerere.rikkahub.ui.pages.setting.components.SettingGroupItem
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderManager
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.db.dao.ConversationDAO
import me.rerere.rikkahub.data.db.dao.MemorySummaryDao
import me.rerere.rikkahub.data.repository.DailyStarterPromptsManager
import me.rerere.rikkahub.data.repository.StarterPromptPreset
import me.rerere.rikkahub.ui.context.LocalToaster
import org.koin.compose.koinInject


/**
 * UI Customization subpage - Per-assistant display settings.
 * Each setting has 3 states: Global (null) / On / Off
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantUISubPage(
    assistant: Assistant,
    onUpdate: (Assistant) -> Unit
) {
    val settings = LocalSettings.current
    val uiSettings = assistant.uiSettings
    val effectiveDisplay = settings.getEffectiveDisplaySetting(assistant)

    fun updateUI(newSettings: AssistantUISettings) {
        onUpdate(assistant.copy(uiSettings = newSettings))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // New Chat Settings - moved to top as requested
        SettingsGroup(title = stringResource(R.string.setting_new_chat_title)) {
            // Header style dropdown with optional override (null = use global)
            val headerOptions: List<me.rerere.rikkahub.data.datastore.NewChatHeaderStyle?> = listOf(null) + me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.entries
            SettingGroupItem(
                title = stringResource(R.string.setting_new_chat_header),
                subtitle = stringResource(R.string.setting_new_chat_header_desc),
                trailing = {
                    me.rerere.rikkahub.ui.components.ui.Select(
                        options = headerOptions,
                        selectedOption = uiSettings.newChatHeaderStyle,
                        onOptionSelected = { updateUI(uiSettings.copy(newChatHeaderStyle = it)) },
                        optionToString = { style ->
                            when (style) {
                                null -> stringResource(R.string.use_global)
                                me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.NONE -> stringResource(R.string.setting_new_chat_header_none)
                                me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.GREETING -> stringResource(R.string.setting_new_chat_header_greeting)
                                me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.BIG_ICON -> stringResource(R.string.setting_new_chat_header_big_icon)
                            }
                        },
                        modifier = Modifier.width(130.dp)
                    )
                }
            )
            
            // Avatar toggle - only show if header style is not NONE (resolved through per-assistant or global)
            val effectiveHeaderStyle = uiSettings.newChatHeaderStyle ?: settings.displaySetting.newChatHeaderStyle
            if (effectiveHeaderStyle != me.rerere.rikkahub.data.datastore.NewChatHeaderStyle.NONE) {
                // Changed to use TriStateSettingItem for consistent look with other settings
                TriStateSettingItem(
                    title = stringResource(R.string.setting_ui_show_avatar_header_title),
                    subtitle = stringResource(R.string.setting_ui_show_avatar_header_desc),
                    value = uiSettings.newChatShowAvatar,
                    globalValue = settings.displaySetting.newChatShowAvatar,
                    onValueChange = { updateUI(uiSettings.copy(newChatShowAvatar = it)) }
                )
            }
            
            // Content style dropdown with optional override (null = use global)
            val contentOptions: List<me.rerere.rikkahub.data.datastore.NewChatContentStyle?> = listOf(null) + me.rerere.rikkahub.data.datastore.NewChatContentStyle.entries
            SettingGroupItem(
                title = stringResource(R.string.setting_new_chat_content),
                subtitle = stringResource(R.string.setting_new_chat_content_desc),
                trailing = {
                    me.rerere.rikkahub.ui.components.ui.Select(
                        options = contentOptions,
                        selectedOption = uiSettings.newChatContentStyle,
                        onOptionSelected = { updateUI(uiSettings.copy(newChatContentStyle = it)) },
                        optionToString = { style ->
                            when (style) {
                                null -> stringResource(R.string.use_global)
                                me.rerere.rikkahub.data.datastore.NewChatContentStyle.NONE -> stringResource(R.string.setting_new_chat_content_none)
                                me.rerere.rikkahub.data.datastore.NewChatContentStyle.TEMPLATES -> stringResource(R.string.setting_new_chat_content_templates)
                                me.rerere.rikkahub.data.datastore.NewChatContentStyle.ACTIONS -> stringResource(R.string.setting_new_chat_content_actions)
                            }
                        },
                        modifier = Modifier.width(130.dp)
                    )
                }
            )
        }

        // Starter Prompt Presets Management (daily background generation + custom manual entries)
        val presetsContext = LocalContext.current
        val presetsScope = rememberCoroutineScope()
        val presetsToaster = LocalToaster.current
        val presetsProviderManager = koinInject<ProviderManager>()
        val presetsSecretKeyManager = koinInject<SecretKeyManager>()
        val presetsConversationDao = koinInject<ConversationDAO>()
        val presetsMemorySummaryDao = koinInject<MemorySummaryDao>()
        val assistantIdStr = assistant.id.toString()

        var autoRefreshPresets by remember(assistantIdStr) { mutableStateOf(true) }
        var savedPresets by remember(assistantIdStr) { mutableStateOf<List<StarterPromptPreset>>(emptyList()) }
        var isRefreshingPresets by remember(assistantIdStr) { mutableStateOf(false) }
        var showPresetsList by remember(assistantIdStr) { mutableStateOf(false) }
        var showAddPresetDialog by remember { mutableStateOf(false) }
        var editingPresetIndex by remember { mutableStateOf<Int?>(null) }
        var newPresetTitle by remember { mutableStateOf("") }
        var newPresetPrompt by remember { mutableStateOf("") }
        var newPresetIcon by remember { mutableStateOf("sparkle") }

        LaunchedEffect(assistantIdStr) {
            autoRefreshPresets = DailyStarterPromptsManager.isAutoRefreshEnabled(presetsContext, assistantIdStr)
            savedPresets = DailyStarterPromptsManager.getCachedPrompts(presetsContext, assistantIdStr)
        }

        if (showAddPresetDialog) {
            AlertDialog(
                onDismissRequest = { showAddPresetDialog = false },
                title = { Text(if (editingPresetIndex != null) "Edit starter preset" else "Add starter preset") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newPresetTitle,
                            onValueChange = { newPresetTitle = it },
                            label = { Text("Label (2–3 words)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newPresetPrompt,
                            onValueChange = { newPresetPrompt = it },
                            label = { Text("Prompt text") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "Icon",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            DailyStarterPromptsManager.getAllowedIcons().take(10).forEach { iconKey ->
                                FilterChip(
                                    selected = newPresetIcon == iconKey,
                                    onClick = { newPresetIcon = iconKey },
                                    label = { Text(iconKey.replaceFirstChar { it.uppercase() }) },
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = newPresetTitle.isNotBlank() && newPresetPrompt.isNotBlank(),
                        onClick = {
                            val titleToSave = newPresetTitle
                            val promptToSave = newPresetPrompt
                            val iconToSave = newPresetIcon
                            val targetEditIndex = editingPresetIndex
                            showAddPresetDialog = false
                            editingPresetIndex = null
                            newPresetTitle = ""
                            newPresetPrompt = ""
                            presetsScope.launch {
                                val preset = StarterPromptPreset(
                                    title = titleToSave,
                                    prompt = promptToSave,
                                    iconKey = iconToSave,
                                )
                                savedPresets = if (targetEditIndex != null) {
                                    DailyStarterPromptsManager.updatePrompt(
                                        context = presetsContext,
                                        assistantId = assistantIdStr,
                                        index = targetEditIndex,
                                        preset = preset,
                                    )
                                } else {
                                    DailyStarterPromptsManager.addCustomPrompt(
                                        context = presetsContext,
                                        assistantId = assistantIdStr,
                                        preset = preset,
                                    )
                                }
                                presetsToaster.show(if (targetEditIndex != null) "Preset updated" else "Preset added")
                            }
                        },
                    ) {
                        Text(if (editingPresetIndex != null) "Save" else "Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPresetDialog = false }) {
                        Text("Cancel")
                    }
                },
            )
        }

        SettingsGroup(title = "Starter Prompt Presets") {
            SettingGroupItem(
                title = "Daily auto-refresh",
                subtitle = if (autoRefreshPresets) {
                    "Generates 25 personality-matched presets once per day using the background engine"
                } else {
                    "Paused — your ${savedPresets.size} saved presets will keep shuffling automatically"
                },
                icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailing = {
                    Switch(
                        checked = autoRefreshPresets,
                        onCheckedChange = { enabled ->
                            autoRefreshPresets = enabled
                            presetsScope.launch {
                                DailyStarterPromptsManager.setAutoRefreshEnabled(presetsContext, assistantIdStr, enabled)
                            }
                        },
                    )
                },
                onClick = {
                    val next = !autoRefreshPresets
                    autoRefreshPresets = next
                    presetsScope.launch {
                        DailyStarterPromptsManager.setAutoRefreshEnabled(presetsContext, assistantIdStr, next)
                    }
                },
            )

            SettingGroupItem(
                title = "Add custom preset",
                subtitle = "Type your own 2–3 word shortcut and prompt",
                icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp)) },
                onClick = {
                    editingPresetIndex = null
                    newPresetTitle = ""
                    newPresetPrompt = ""
                    newPresetIcon = "sparkle"
                    showAddPresetDialog = true
                },
            )

            SettingGroupItem(
                title = "Regenerate 25 presets now",
                subtitle = if (isRefreshingPresets) "Generating with background engine..." else "Refresh using persona, memory summary & recent chats",
                icon = {
                    if (isRefreshingPresets) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                },
                onClick = {
                    if (!isRefreshingPresets) {
                        isRefreshingPresets = true
                        presetsScope.launch {
                            val refreshed = DailyStarterPromptsManager.refreshIfNeeded(
                                context = presetsContext,
                                assistant = assistant,
                                settings = settings,
                                providerManager = presetsProviderManager,
                                secretKeyManager = presetsSecretKeyManager,
                                conversationDao = presetsConversationDao,
                                memorySummaryDao = presetsMemorySummaryDao,
                                force = true,
                            )
                            savedPresets = refreshed
                            isRefreshingPresets = false
                            presetsToaster.show(
                                if (refreshed.isNotEmpty()) "Generated ${refreshed.size} presets"
                                else "Could not generate presets right now"
                            )
                        }
                    }
                },
            )

            if (savedPresets.isNotEmpty()) {
                SettingGroupItem(
                    title = "Saved presets (${savedPresets.size})",
                    subtitle = if (showPresetsList) "Tap to collapse" else "Tap to browse, edit, or delete",
                    icon = {
                        Icon(
                            imageVector = if (showPresetsList) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    onClick = { showPresetsList = !showPresetsList },
                )
            }

            if (showPresetsList) {
                savedPresets.forEachIndexed { index, preset ->
                    SettingGroupItem(
                        title = preset.title,
                        subtitle = preset.prompt.take(90) + if (preset.prompt.length > 90) "…" else "",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingPresetIndex = index
                                        newPresetTitle = preset.title
                                        newPresetPrompt = preset.prompt
                                        newPresetIcon = preset.iconKey
                                        showAddPresetDialog = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit preset",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        presetsScope.launch {
                                            savedPresets = DailyStarterPromptsManager.deletePrompt(presetsContext, assistantIdStr, index)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete preset",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        // Chat Display Settings
        SettingsGroup(title = stringResource(R.string.setting_page_chat_settings)) {
            TriStateSettingItem(
                title = stringResource(R.string.setting_ui_show_character_avatar_title),
                subtitle = stringResource(R.string.setting_ui_show_character_avatar_desc),
                value = uiSettings.showAssistantAvatar,
                globalValue = settings.displaySetting.showModelIcon,
                onValueChange = { updateUI(uiSettings.copy(showAssistantAvatar = it)) }
            )

            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_show_assistant_bubbles_title),
                subtitle = stringResource(R.string.setting_display_page_show_assistant_bubbles_desc),
                value = uiSettings.showAssistantBubbles,
                globalValue = settings.displaySetting.showAssistantBubbles,
                onValueChange = { updateUI(uiSettings.copy(showAssistantBubbles = it)) }
            )

            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_show_token_usage_title),
                subtitle = stringResource(R.string.setting_display_page_show_token_usage_desc),
                value = uiSettings.showTokenUsage,
                globalValue = settings.displaySetting.showTokenUsage,
                onValueChange = { updateUI(uiSettings.copy(showTokenUsage = it)) }
            )

            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_auto_collapse_thinking_title),
                subtitle = stringResource(R.string.setting_display_page_auto_collapse_thinking_desc),
                value = uiSettings.autoCloseThinking,
                globalValue = settings.displaySetting.autoCloseThinking,
                onValueChange = { updateUI(uiSettings.copy(autoCloseThinking = it)) }
            )

            TriStateSettingItem(
                title = stringResource(R.string.setting_ui_show_search_site_icons_title),
                subtitle = stringResource(R.string.setting_ui_show_search_site_icons_desc),
                value = uiSettings.showSearchSiteIcons,
                globalValue = settings.displaySetting.showSearchSiteIcons,
                onValueChange = { updateUI(uiSettings.copy(showSearchSiteIcons = it)) }
            )
        }

        // Message Jumper Settings
        SettingsGroup(title = stringResource(R.string.setting_ui_message_jumper_group)) {
            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_show_message_jumper_title),
                subtitle = stringResource(R.string.setting_display_page_show_message_jumper_desc),
                value = uiSettings.showMessageJumper,
                globalValue = settings.displaySetting.showMessageJumper,
                onValueChange = { updateUI(uiSettings.copy(showMessageJumper = it)) }
            )

            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_message_jumper_position_title),
                subtitle = stringResource(R.string.setting_display_page_message_jumper_position_desc),
                value = uiSettings.messageJumperOnLeft,
                globalValue = settings.displaySetting.messageJumperOnLeft,
                onValueChange = { updateUI(uiSettings.copy(messageJumperOnLeft = it)) }
            )
        }

        // Code Blocks Settings
        SettingsGroup(title = stringResource(R.string.setting_ui_code_blocks_group)) {
            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_code_block_auto_wrap_title),
                subtitle = stringResource(R.string.setting_display_page_code_block_auto_wrap_desc),
                value = uiSettings.codeBlockAutoWrap,
                globalValue = settings.displaySetting.codeBlockAutoWrap,
                onValueChange = { updateUI(uiSettings.copy(codeBlockAutoWrap = it)) }
            )

            TriStateSettingItem(
                title = stringResource(R.string.setting_display_page_code_block_auto_collapse_title),
                subtitle = stringResource(R.string.setting_display_page_code_block_auto_collapse_desc),
                value = uiSettings.codeBlockAutoCollapse,
                globalValue = settings.displaySetting.codeBlockAutoCollapse,
                onValueChange = { updateUI(uiSettings.copy(codeBlockAutoCollapse = it)) }
            )
        }

        // Context Sources Settings
        SettingsGroup(title = stringResource(R.string.setting_ui_context_sources_group)) {
            TriStateSettingItem(
                title = stringResource(R.string.setting_ui_show_context_stacks_title),
                subtitle = stringResource(R.string.setting_ui_show_context_stacks_desc),
                value = uiSettings.showContextStacks,
                globalValue = settings.displaySetting.showContextStacks,
                onValueChange = { updateUI(uiSettings.copy(showContextStacks = it)) }
            )
        }

        // Font Size Settings
        SettingsGroup(title = stringResource(R.string.setting_display_page_font_size_title)) {
            FontSizeSettingItem(
                value = uiSettings.fontSizeRatio,
                onValueChange = { updateUI(uiSettings.copy(fontSizeRatio = it)) }
            )
        }
    }
}

/**
 * A tri-state setting item: Global (null) / On / Off
 */
@Composable
private fun TriStateSettingItem(
    title: String,
    subtitle: String,
    value: Boolean?,
    globalValue: Boolean,
    onValueChange: (Boolean?) -> Unit
) {
    SettingGroupItem(
        title = title,
        subtitle = subtitle,
        trailing = {
            val options = listOf<Boolean?>(null, true, false)
            Select(
                options = options,
                selectedOption = value,
                onOptionSelected = onValueChange,
                optionToString = { option ->
                    when (option) {
                        null -> stringResource(
                            R.string.setting_ui_state_global_value,
                            stringResource(
                                if (globalValue) {
                                    R.string.setting_ui_state_on
                                } else {
                                    R.string.setting_ui_state_off
                                }
                            )
                        )
                        true -> stringResource(R.string.setting_ui_state_on)
                        false -> stringResource(R.string.setting_ui_state_off)
                    }
                }
            )
        }
    )
}

/**
 * Font size setting with Global option and slider
 */
@Composable
private fun FontSizeSettingItem(
    value: Float?,
    onValueChange: (Float?) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = value == null,
                onClick = { onValueChange(null) },
                label = { Text(stringResource(R.string.setting_ui_state_global)) }
            )
            FilterChip(
                selected = value != null,
                onClick = { if (value == null) onValueChange(1.0f) },
                label = { Text(stringResource(R.string.setting_ui_state_custom)) }
            )
        }

        if (value != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Slider(
                    value = value,
                    onValueChange = { onValueChange(it) },
                    valueRange = 0.5f..2f,
                    steps = 11,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(value * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
