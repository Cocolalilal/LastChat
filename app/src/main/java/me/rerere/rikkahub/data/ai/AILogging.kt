package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage

sealed class AILogging {
    data class Generation(
        val modelLabel: String,
        val providerLabel: String,
        val messageCount: Int,
        val stream: Boolean,
    ) : AILogging() {
        // Never retain hydrated keys, custom headers, tool definitions or message/media payloads.
        constructor(params: TextGenerationParams, messages: List<UIMessage>,
                    providerSetting: ProviderSetting, stream: Boolean) : this(
            params.model.displayName.ifBlank { params.model.modelId },
            providerSetting.name, messages.size, stream,
        )
    }
}

private const val MAX_LOGS = 10

class AILoggingManager {
    private val logs = MutableStateFlow<List<AILogging>>(emptyList())

    fun getLogs(): StateFlow<List<AILogging>> = logs

    fun addLog(log: AILogging) {
        logs.value = logs.value + log
        if (logs.value.size > MAX_LOGS) {
            logs.value = logs.value.drop(1)
        }
    }

    fun clearLogs() {
        logs.value = emptyList()
    }
}
