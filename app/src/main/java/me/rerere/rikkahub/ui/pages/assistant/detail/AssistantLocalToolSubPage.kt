package me.rerere.rikkahub.ui.pages.assistant.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.tools.LocalToolOption
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.ui.components.ui.FormItem
import me.rerere.rikkahub.ui.pages.onboarding.rememberNotificationSetupIncomplete
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

@Composable
fun AssistantLocalToolSubPage(
    assistant: Assistant,
    onUpdate: (Assistant) -> Unit
) {
    val workspaceRepository = koinInject<WorkspaceRepository>()
    val workspaces by workspaceRepository.listFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val selectedWorkspace = remember(workspaces, assistant.workspaceId) {
        workspaces.firstOrNull { it.id == assistant.workspaceId?.toString() }
    }
    val notificationSetupIncomplete = rememberNotificationSetupIncomplete()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // JavaScript 引擎工具卡片
            me.rerere.rikkahub.phoneuse.PhoneUseSetting(assistant, onUpdate)

        LocalToolCard(
            title = stringResource(R.string.assistant_page_local_tools_javascript_engine_title),
            description = stringResource(R.string.assistant_page_local_tools_javascript_engine_desc),
            isEnabled = assistant.localTools.contains(LocalToolOption.JavascriptEngine),
            onToggle = { enabled ->
                val newLocalTools = if (enabled) {
                    assistant.localTools + LocalToolOption.JavascriptEngine
                } else {
                    assistant.localTools - LocalToolOption.JavascriptEngine
                }
                onUpdate(assistant.copy(localTools = newLocalTools))
            }
        )

        LocalToolCard(
            title = stringResource(R.string.notification_tools_title),
            description = stringResource(R.string.notification_tools_desc) + if (notificationSetupIncomplete) "\n" + stringResource(R.string.device_permission_manage_settings) else "",
            isEnabled = assistant.localTools.contains(LocalToolOption.Notifications),
            onToggle = { enabled ->
                if (enabled) {
                    val newLocalTools = assistant.localTools + LocalToolOption.Notifications
                    onUpdate(assistant.copy(localTools = newLocalTools))
                } else {
                    val newLocalTools = assistant.localTools - LocalToolOption.Notifications
                    onUpdate(assistant.copy(localTools = newLocalTools))
                }
            }
        )

        LocalToolCard(
            title = stringResource(R.string.assistant_page_local_tools_linux_workspace_title),
            description = selectedWorkspace?.name
                ?: stringResource(R.string.assistant_page_local_tools_linux_workspace_desc),
            isEnabled = selectedWorkspace != null,
            onToggle = { enabled ->
                if (enabled) {
                    val workspace = workspaces.firstOrNull() ?: return@LocalToolCard
                    onUpdate(
                        assistant.copy(
                            workspaceId = Uuid.parse(workspace.id),
                            localTools = assistant.localTools.filterNot { it is LocalToolOption.PythonEngine },
                        )
                    )
                } else {
                    onUpdate(assistant.copy(workspaceId = null))
                }
            }
        )

        LocalToolCard(
            title = stringResource(R.string.assistant_page_local_tools_character_questions_title),
            description = stringResource(R.string.assistant_page_local_tools_character_questions_desc),
            isEnabled = assistant.localTools.contains(LocalToolOption.AskUser),
            onToggle = { enabled ->
                val newLocalTools = if (enabled) {
                    assistant.localTools + LocalToolOption.AskUser
                } else {
                    assistant.localTools - LocalToolOption.AskUser
                }
                onUpdate(assistant.copy(localTools = newLocalTools))
            }
        )

        LocalToolCard(
            title = stringResource(R.string.assistant_page_local_tools_image_generation_title),
            description = stringResource(R.string.assistant_page_local_tools_image_generation_desc),
            isEnabled = assistant.localTools.contains(LocalToolOption.ImageGeneration),
            onToggle = { enabled ->
                val newLocalTools = if (enabled) {
                    assistant.localTools + LocalToolOption.ImageGeneration
                } else {
                    assistant.localTools - LocalToolOption.ImageGeneration
                }
                onUpdate(assistant.copy(localTools = newLocalTools))
            }
        )
    }


}

@Composable
private fun LocalToolCard(
    title: String,
    description: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable (() -> Unit)? = null
) {
    Card(
        shape = me.rerere.rikkahub.ui.theme.AppShapes.CardMedium,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        FormItem(
            modifier = Modifier.padding(8.dp),
            label = {
                Text(title)
            },
            description = {
                Text(description)
            },
            tail = {
                Switch(
                    checked = isEnabled,
                    onCheckedChange = onToggle
                )
            },
            content = {
                if (isEnabled && content != null) {
                    content()
                } else {
                    null
                }
            }
        )
    }
}

