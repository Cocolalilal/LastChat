package me.rerere.rikkahub.ui.pages.assistant.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.ReplyStyle
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.tts.provider.TTSProviderSetting

/** All characters now use the single shared Automatic NVIDIA configuration. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun AssistantModelSubPage(
    assistant: Assistant,
    providers: List<ProviderSetting>,
    ttsProviders: List<TTSProviderSetting>,
    onReplyStyleChanged: (ReplyStyle) -> Unit
) {
    val nav = LocalNavController.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Automatic · NVIDIA")
        Text("All compatible tasks share one automatic model route and global AI Power.")
        TextButton(onClick = { nav.navigate(Screen.SettingModels) }) { Text("Open AI settings") }
        ReplyStylePicker(selected = assistant.replyStyle, onSelected = onReplyStyleChanged)
    }
}
