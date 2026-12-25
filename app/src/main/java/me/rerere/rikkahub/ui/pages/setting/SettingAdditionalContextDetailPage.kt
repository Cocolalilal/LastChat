package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.data.model.AdditionalContext
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.AutoSaveIndicator
import me.rerere.rikkahub.ui.components.ui.DebouncedTextField
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.pages.setting.components.AddonPromptField
import me.rerere.rikkahub.ui.pages.setting.components.CharacterAccessSection
import me.rerere.rikkahub.ui.pages.setting.components.SettingGroupItem
import me.rerere.rikkahub.ui.pages.setting.components.SettingsGroup
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingAdditionalContextDetailPage(id: String? = null, vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val existingInst = settings.instructions.find { it.id.toString() == id }
    val existing = existingInst?.let {
        AdditionalContext(id = it.id, name = it.name, prompt = it.content, enabled = it.enabled)
    }
    if (settings.init || (id != null && existing == null)) return
    var draft by remember(id) { mutableStateOf(AdditionalContext()) }
    val snippet = existing ?: draft
    val nav = LocalNavController.current
    val toaster = LocalToaster.current
    var creating by remember(id) { mutableStateOf(false) }
    var active by remember(id) { mutableStateOf(true) }
    DisposableEffect(id) { onDispose { active = false } }
    AdditionalContextEditorPage(
        snippet = snippet, assistants = settings.assistants, saving = creating,
        onCreate = if (id != null) null else ({
            if (!creating) {
                creating = true
                val created = snippet.copy(name = snippet.name.trim())
                vm.updateSettings(afterPersist = { if (active) nav.popBackStack() }, onError = { error ->
                    if (active) { creating = false; toaster.show(error.message ?: "Could not create context") }
                }) { latest ->
                    val newInst = me.rerere.rikkahub.data.model.InstructionItem(
                        id = created.id, name = created.name, content = created.prompt, enabled = created.enabled
                    )
                    latest.copy(instructions = latest.instructions.filterNot { it.id == created.id } + newInst)
                }
            }
        }),
        onUpdate = { transform ->
            if (existing == null) draft = transform(draft) else vm.updateSettings { latest ->
                latest.copy(instructions = latest.instructions.map { inst ->
                    if (inst.id == snippet.id) {
                        val updated = transform(AdditionalContext(id = inst.id, name = inst.name, prompt = inst.content, enabled = inst.enabled))
                        me.rerere.rikkahub.data.model.InstructionItem(
                            id = updated.id, name = updated.name, content = updated.prompt, enabled = updated.enabled
                        )
                    } else inst
                })
            }
        },
    )
}

@Composable
internal fun AdditionalContextEditorPage(
    snippet: AdditionalContext,
    assistants: List<Assistant>,
    onUpdate: ((AdditionalContext) -> AdditionalContext) -> Unit,
    onCreate: (() -> Unit)? = null,
    saving: Boolean = false,
) {
    var namePending by remember(snippet.id) { mutableStateOf(false) }
    var promptPending by remember(snippet.id) { mutableStateOf(false) }
    val haptics = me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics()
    androidx.activity.compose.BackHandler(enabled = saving) { }
    Scaffold(modifier = Modifier.imePadding(), topBar = {
        TopAppBar(
            title = { Text(if (onCreate != null) "New context" else snippet.name.ifBlank { "Additional context" },
                maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { if (!saving) BackButton() else Box(Modifier.size(48.dp)) },
            actions = {
                AutoSaveIndicator((onCreate == null && (namePending || promptPending)) || saving)
                if (onCreate != null) TextButton(enabled = snippet.name.isNotBlank() && snippet.prompt.isNotBlank() &&
                    !namePending && !promptPending && !saving,
                    onClick = { haptics.perform(me.rerere.rikkahub.ui.hooks.HapticPattern.Pop); onCreate() }) { Text("Create") }
            },
        )
    }) { padding ->
        AdditionalContextEditor(snippet = snippet, assistants = assistants, contentPadding = padding,
            enabled = !saving, onNamePending = { namePending = it }, onPromptPending = { promptPending = it }, onUpdate = onUpdate)
    }
}

@Composable
internal fun AdditionalContextEditor(
    snippet: AdditionalContext,
    assistants: List<Assistant>,
    onUpdate: ((AdditionalContext) -> AdditionalContext) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    onNamePending: (Boolean) -> Unit = {},
    onPromptPending: (Boolean) -> Unit = {},
    enabled: Boolean = true,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding)
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        SettingsGroup(title = "") {
            SettingGroupItem(title = "Name", trailing = {
                DebouncedTextField(value = snippet.name,
                    onValueChange = { name -> onUpdate { it.copy(name = name) } },
                    stateKey = "context_name_${snippet.id}", singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.5f), enabled = enabled,
                    onPendingChange = onNamePending)
            })
        }
        AddonPromptField(title = "Prompt", value = snippet.prompt,
            onValueChange = { prompt -> onUpdate { it.copy(prompt = prompt) } },
            stateKey = "context_prompt_${snippet.id}", enabled = enabled, onPendingChange = onPromptPending)
        CharacterAccessSection(assistants = assistants, selectedIds = snippet.assistantIds, enabled = enabled,
            entryName = snippet.name,
            allSelected = snippet.allAssistants, excludedIds = snippet.excludedAssistantIds,
            onAllSelectedChange = { all -> onUpdate {
                it.copy(allAssistants = all, assistantIds = emptySet(), excludedAssistantIds = emptySet())
            } },
            onSelectionChange = { id, checked -> onUpdate {
                if (it.allAssistants) it.copy(excludedAssistantIds =
                    if (checked) it.excludedAssistantIds - id else it.excludedAssistantIds + id)
                else it.copy(assistantIds = if (checked) it.assistantIds + id else it.assistantIds - id)
            } })
    }
}
