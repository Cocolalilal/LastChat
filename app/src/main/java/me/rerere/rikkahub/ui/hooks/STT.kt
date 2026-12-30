package me.rerere.rikkahub.ui.hooks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import me.rerere.asr.ASRState

@Composable
fun rememberCustomSttState(): CustomSttState = remember {
    object : CustomSttState {
        override val state = MutableStateFlow(ASRState(isAvailable = false))
        override fun start(onTranscriptChange: (String) -> Unit) = Unit
        override fun stop() = Unit
        override fun clearError() = Unit
        override fun cleanup() = Unit
    }
}

interface CustomSttState {
    val state: StateFlow<ASRState>
    fun start(onTranscriptChange: (String) -> Unit)
    fun stop()
    fun clearError()
    fun cleanup()
}
