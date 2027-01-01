package me.rerere.rikkahub.ui.pages.assistant.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ai.provider.ModelType
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.resolveGroupMembers
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.MAX_GROUP_CHAIN_LIMIT
import me.rerere.rikkahub.data.model.MIN_GROUP_MEMBERS
import me.rerere.rikkahub.ui.components.ai.ModelSelector
import me.rerere.rikkahub.ui.components.ai.VoiceSelector
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.GroupAvatar
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.pages.setting.components.SettingsGroup
import me.rerere.rikkahub.ui.theme.AppShapes
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

@Composable
fun GroupDetailPage(
    id: String? = null,
    vm: GroupDetailVM = koinViewModel(),
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val haptics = rememberPremiumHaptics(enabled = settings.displaySetting.enableUIHaptics)
    val defaultAssistantName = stringResource(R.string.assistant_page_default_assistant)

    val isCreateMode = id.isNullOrBlank()
    val existingGroup = remember(id, settings.assistants) { vm.findGroup(id) }

    var draft by remember(id) {
        mutableStateOf(existingGroup ?: GroupDetailVM.newGroupDraft())
    }
    var initializedFromExisting by remember(id) { mutableStateOf(existingGroup != null) }

    // Hydrate if settings loaded asynchronously after first frame
    LaunchedEffect(existingGroup) {
        if (!isCreateMode && existingGroup != null && !initializedFromExisting) {
            draft = existingGroup
            initializedFromExisting = true
        }
    }

    val availableCharacters = remember(settings.assistants) {
        settings.assistants.filter { !it.isGroup }
    }
    val resolvedMembers = remember(draft.memberIds, settings.assistants) {
        settings.resolveGroupMembers(draft)
    }

    var showMemberPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val hasEnoughMembers = resolvedMembers.size >= MIN_GROUP_MEMBERS
    val canSave = draft.name.isNotBlank() && hasEnoughMembers

    fun commitDraft(updated: Assistant) {
        draft = updated
        if (!isCreateMode && updated.name.isNotBlank() && settings.resolveGroupMembers(updated).size >= MIN_GROUP_MEMBERS) {
            vm.saveGroup(updated, isNew = false)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isCreateMode) R.string.group_create_title else R.string.group_edit_title
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { BackButton() },
                actions = {
                    if (isCreateMode) {
                        TextButton(
                            enabled = canSave,
                            onClick = {
                                haptics.perform(HapticPattern.Success)
                                vm.saveGroup(draft, isNew = true) {
                                    navController.popBackStack()
                                }
                            },
                        ) {
                            Text(stringResource(R.string.group_create_action))
                        }
                    } else {
                        IconButton(
                            onClick = {
                                haptics.perform(HapticPattern.Pop)
                                showDeleteConfirm = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // Avatar preview & optional override
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (draft.avatar !is Avatar.Dummy) {
                        UIAvatar(
                            name = draft.name.ifBlank { "G" },
                            value = draft.avatar,
                            onUpdate = { newAvatar -> commitDraft(draft.copy(avatar = newAvatar)) },
                            modifier = Modifier.size(88.dp),
                        )
                    } else {
                        GroupAvatar(
                            group = draft,
                            members = resolvedMembers,
                            size = 88.dp,
                            borderColor = MaterialTheme.colorScheme.background,
                        )
                    }
                }

                if (draft.avatar !is Avatar.Dummy) {
                    TextButton(
                        onClick = {
                            haptics.perform(HapticPattern.Pop)
                            commitDraft(draft.copy(avatar = Avatar.Dummy))
                        },
                    ) {
                        Text(stringResource(R.string.group_avatar_reset))
                    }
                } else {
                    // Explicit small picker chip/avatar to set a custom icon override without obscuring the stack
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UIAvatar(
                            name = draft.name.ifBlank { "G" },
                            value = draft.avatar,
                            onUpdate = { newAvatar -> commitDraft(draft.copy(avatar = newAvatar)) },
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.group_avatar_tap_override),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Profile Section
            SettingsGroup(title = stringResource(R.string.group_section_profile)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.group_name_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = { commitDraft(draft.copy(name = it)) },
                            placeholder = { Text(stringResource(R.string.group_name_placeholder)) },
                            singleLine = true,
                            shape = AppShapes.InputField,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Members Section
            SettingsGroup(title = stringResource(R.string.group_section_members)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.group_members_count, resolvedMembers.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.group_members_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = {
                                    haptics.perform(HapticPattern.Pop)
                                    showMemberPicker = true
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.group_members_add))
                            }
                        }

                        if (!hasEnoughMembers) {
                            Text(
                                text = stringResource(R.string.group_members_min_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        resolvedMembers.forEachIndexed { index, member ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = AppShapes.CardSmall,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    UIAvatar(
                                        name = member.name.ifBlank { defaultAssistantName },
                                        value = member.avatar,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.name.ifBlank { defaultAssistantName },
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (member.systemPrompt.isNotBlank()) {
                                            Text(
                                                text = member.systemPrompt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(
                                        enabled = index > 0,
                                        onClick = {
                                            haptics.perform(HapticPattern.Pop)
                                            val ids = resolvedMembers.map { it.id }.toMutableList()
                                            val item = ids.removeAt(index)
                                            ids.add(index - 1, item)
                                            commitDraft(draft.copy(memberIds = ids))
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move up",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        enabled = index < resolvedMembers.lastIndex,
                                        onClick = {
                                            haptics.perform(HapticPattern.Pop)
                                            val ids = resolvedMembers.map { it.id }.toMutableList()
                                            val item = ids.removeAt(index)
                                            ids.add(index + 1, item)
                                            commitDraft(draft.copy(memberIds = ids))
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Move down",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.perform(HapticPattern.Pop)
                                            val ids = resolvedMembers.map { it.id }.filterNot { it == member.id }
                                            commitDraft(draft.copy(memberIds = ids))
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Auto Mode & Host Model Section
            SettingsGroup(title = stringResource(R.string.group_section_host)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.group_host_model_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.group_host_model_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        ModelSelector(
                            modelId = draft.hostModelId,
                            providers = settings.providers,
                            type = ModelType.CHAT,
                            allowClear = true,
                            onClear = { commitDraft(draft.copy(hostModelId = null)) },
                            onSelect = { commitDraft(draft.copy(hostModelId = it.id)) },
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.group_host_instructions_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.group_host_instructions_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = draft.hostInstructions.orEmpty(),
                            onValueChange = { commitDraft(draft.copy(hostInstructions = it)) },
                            placeholder = { Text(stringResource(R.string.group_host_instructions_placeholder)) },
                            minLines = 3,
                            maxLines = 8,
                            shape = AppShapes.InputField,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.group_max_chain_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.group_max_chain_desc, draft.groupMaxChain),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = draft.groupMaxChain.coerceIn(1, MAX_GROUP_CHAIN_LIMIT).toFloat(),
                            onValueChange = { raw ->
                                commitDraft(draft.copy(groupMaxChain = raw.roundToInt().coerceIn(1, MAX_GROUP_CHAIN_LIMIT)))
                            },
                            valueRange = 1f..MAX_GROUP_CHAIN_LIMIT.toFloat(),
                            steps = MAX_GROUP_CHAIN_LIMIT - 2,
                        )
                    }
                }
            }

            // Fallback TTS Voice Section
            SettingsGroup(title = stringResource(R.string.group_section_voice)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.group_voice_fallback_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.group_voice_fallback_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        VoiceSelector(
                            voiceId = draft.ttsVoiceId,
                            providers = settings.ttsProviders,
                            allowClear = true,
                            onClear = { commitDraft(draft.copy(ttsVoiceId = null)) },
                            onSelect = { commitDraft(draft.copy(ttsVoiceId = it.id)) },
                        )
                    }
                }
            }

            if (isCreateMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                ) {
                    Button(
                        enabled = canSave,
                        onClick = {
                            haptics.perform(HapticPattern.Success)
                            vm.saveGroup(draft, isNew = true) {
                                navController.popBackStack()
                            }
                        },
                        shape = AppShapes.ButtonPill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.group_create_action))
                    }
                }
            } else {
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showMemberPicker) {
        GroupMemberPickerSheet(
            allCharacters = availableCharacters,
            selectedIds = resolvedMembers.map { it.id },
            defaultAssistantName = defaultAssistantName,
            onToggleMember = { memberId ->
                haptics.perform(HapticPattern.Pop)
                val currentIds = resolvedMembers.map { it.id }
                val updatedIds = if (memberId in currentIds) {
                    currentIds.filterNot { it == memberId }
                } else {
                    currentIds + memberId
                }
                commitDraft(draft.copy(memberIds = updatedIds))
            },
            onDismiss = { showMemberPicker = false },
        )
    }

    if (showDeleteConfirm && !isCreateMode) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.assistant_delete_confirm_title)) },
            text = { Text("Delete group \"${draft.name}\"? Individual member characters will not be affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        haptics.perform(HapticPattern.Thud)
                        vm.deleteGroup(draft.id) {
                            navController.popBackStack()
                        }
                    },
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun GroupMemberPickerSheet(
    allCharacters: List<Assistant>,
    selectedIds: List<Uuid>,
    defaultAssistantName: String,
    onToggleMember: (Uuid) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedSet = remember(selectedIds) { selectedIds.toSet() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = AppShapes.BottomSheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.group_members_picker_title),
                style = MaterialTheme.typography.titleLarge,
            )

            if (allCharacters.isEmpty()) {
                Text(
                    text = stringResource(R.string.group_members_picker_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(allCharacters, key = { it.id }) { character ->
                        val isSelected = character.id in selectedSet
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppShapes.CardSmall)
                                .clickable { onToggleMember(character.id) },
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            shape = AppShapes.CardSmall,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                UIAvatar(
                                    name = character.name.ifBlank { defaultAssistantName },
                                    value = character.avatar,
                                    modifier = Modifier.size(36.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = character.name.ifBlank { defaultAssistantName },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (character.systemPrompt.isNotBlank()) {
                                        Text(
                                            text = character.systemPrompt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleMember(character.id) },
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}
