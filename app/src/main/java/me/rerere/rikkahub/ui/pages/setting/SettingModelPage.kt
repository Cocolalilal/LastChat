package me.rerere.rikkahub.ui.pages.setting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ai.provider.isNvidiaAuto
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.liteAutomaticProvider
import me.rerere.rikkahub.data.datastore.withGlobalNvidiaPower
import me.rerere.rikkahub.ui.components.ai.ReasoningPicker
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.context.LocalNavController
import org.koin.androidx.compose.koinViewModel

/** All compatible AI tasks share one Automatic NVIDIA route and one power choice. */
@Composable
fun SettingModelPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val owner = settings.liteAutomaticProvider()
    val auto = owner?.models?.firstOrNull { it.isNvidiaAuto() }
    val mediaAllowed = owner != null && settings.nvidiaMediaAccountId == owner.id
    val nav = LocalNavController.current
    var power by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.setting_model_page_title)) }, navigationIcon = { BackButton() }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Automatic · NVIDIA", style = MaterialTheme.typography.titleLarge)
                    Text("Chat, titles, summaries, suggestions, helper tasks and photo OCR use the same automatic selection. Only a compatible available model is selected. Embeddings are unavailable in Lite.")
                    TextButton(onClick = { nav.navigate(Screen.SettingProvider) }) { Text(if (auto == null) "Set up NVIDIA NIM" else "Manage NVIDIA key") }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ai_power_title), style = MaterialTheme.typography.titleLarge)
                    Text("One setting for all compatible AI tasks. The selected deployment can limit or ignore reasoning controls.")
                    Button(onClick = { power = true }) { Text(stringResource(R.string.ai_power_title)) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Automatic image and video creation", style = MaterialTheme.typography.titleLarge)
                    Text("Optional. Only your explicit image or video request uses the separate NVIDIA media service. Crop photo analysis does not create images.")
                    Text(if (mediaAllowed) "Allowed for this NVIDIA account" else "Not allowed")
                    TextButton(enabled = owner != null, onClick = {
                        if (mediaAllowed) vm.updateSettings { it.copy(nvidiaMediaAccountId = null, imageGenerationAutoRouting = false) }
                        else consent = true
                    }) { Text(if (mediaAllowed) "Disable NVIDIA media" else "Review media permission") }
                }
            }
            if (owner != null) NvidiaHistorySettings(owner.id)
            TechnicalToolHistorySettings()
        }
    }
    if (power) ReasoningPicker(model = auto, reasoningTokens = settings.titleThinkingBudget,
        onDismissRequest = { power = false }, onUpdateReasoningTokens = { tokens ->
            vm.updateSettings { it.withGlobalNvidiaPower(tokens) }; power = false
        })
    if (consent && owner != null) {
        val reviewedAccount = owner.id
        AlertDialog(onDismissRequest = { consent = false }, title = { Text("Allow NVIDIA media creation?") },
            text = { Text("If allowed, your selected NVIDIA key and explicit image/video prompts are sent to ai.api.nvidia.com. Account access, charges, limits and retention are determined by NVIDIA. No generation occurs now, and uncertain submissions are not automatically repeated. You can disable this anytime.") },
            confirmButton = { TextButton(onClick = {
                consent = false
                vm.updateSettings { current -> if (current.liteAutomaticProvider()?.id == reviewedAccount) current.copy(nvidiaMediaAccountId = reviewedAccount, imageGenerationAutoRouting = true) else current }
            }) { Text("Allow media for this account") } }, dismissButton = { TextButton(onClick = { consent = false }) { Text(stringResource(R.string.cancel)) } })
    }
}
