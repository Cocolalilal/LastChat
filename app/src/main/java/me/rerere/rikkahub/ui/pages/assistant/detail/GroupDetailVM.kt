package me.rerere.rikkahub.ui.pages.assistant.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.DEFAULT_GROUP_MAX_CHAIN
import me.rerere.rikkahub.data.model.MAX_GROUP_CHAIN_LIMIT
import me.rerere.rikkahub.data.model.MIN_GROUP_MEMBERS
import kotlin.uuid.Uuid

class GroupDetailVM(
    private val settingsStore: SettingsStore,
) : ViewModel() {
    val settings: StateFlow<Settings> = settingsStore.settingsFlow

    fun findGroup(id: String?): Assistant? {
        if (id.isNullOrBlank()) return null
        val parsed = runCatching { Uuid.parse(id) }.getOrNull() ?: return null
        return settings.value.assistants.firstOrNull { it.id == parsed && it.isGroup }
    }

    fun saveGroup(group: Assistant, isNew: Boolean, onSaved: (Assistant) -> Unit = {}) {
        val sanitized = group.copy(
            isGroup = true,
            name = group.name.trim(),
            memberIds = group.memberIds.distinct(),
            hostInstructions = group.hostInstructions?.trim()?.ifBlank { null },
            groupMaxChain = group.groupMaxChain.coerceIn(1, MAX_GROUP_CHAIN_LIMIT),
            // Group chats never use individual memory or spontaneous messaging
            enableMemory = false,
            enableMemoryConsolidation = false,
            enableSpontaneous = false,
        )
        if (sanitized.memberIds.size < MIN_GROUP_MEMBERS || sanitized.name.isBlank()) {
            return
        }
        viewModelScope.launch {
            settingsStore.update { current ->
                val exists = current.assistants.any { it.id == sanitized.id }
                val updatedList = if (isNew && !exists) {
                    current.assistants + sanitized
                } else if (exists) {
                    current.assistants.map { if (it.id == sanitized.id) sanitized else it }
                } else {
                    current.assistants + sanitized
                }
                current.copy(assistants = updatedList)
            }
            onSaved(sanitized)
        }
    }

    fun deleteGroup(groupId: Uuid, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            settingsStore.update { current ->
                val remaining = current.assistants.filterNot { it.id == groupId }
                val nextSelected = if (current.assistantId == groupId) {
                    remaining.firstOrNull { !it.isGroup }?.id ?: remaining.firstOrNull()?.id ?: current.assistantId
                } else {
                    current.assistantId
                }
                current.copy(
                    assistants = remaining,
                    assistantId = nextSelected,
                )
            }
            onDeleted()
        }
    }

    companion object {
        fun newGroupDraft(): Assistant = Assistant(
            id = Uuid.random(),
            name = "",
            isGroup = true,
            memberIds = emptyList(),
            hostModelId = null,
            hostInstructions = null,
            groupMaxChain = DEFAULT_GROUP_MAX_CHAIN,
        )
    }
}
