package me.rerere.locallm

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal const val LOCAL_MODEL_DISABLED = "Local AI is unavailable in LastChat Lite. Use Automatic NVIDIA."

/** Retained compatibility shape. No native engine is constructed or loaded. */
class LoadedEngine internal constructor(val model: InstalledLocalModel, val backends: ResolvedBackends)

class LiteRtRuntime(
    @Suppress("unused") private val context: Context,
    @Suppress("unused") private val store: LocalModelStore,
) {
    private val _state = MutableStateFlow<LocalRuntimeState>(LocalRuntimeState.Idle)
    val state: StateFlow<LocalRuntimeState> = _state.asStateFlow()
    fun currentModelId(): String? = null
    suspend fun acquire(model: InstalledLocalModel): LoadedEngine {
        _state.value = LocalRuntimeState.Error(model.id, LOCAL_MODEL_DISABLED)
        throw UnsupportedOperationException(LOCAL_MODEL_DISABLED)
    }
    suspend fun unload() { _state.value = LocalRuntimeState.Idle }

    class IncompatibleModelException(
        val reason: Reason,
        val detail: String,
        cause: Throwable,
    ) : Exception(detail, cause) {
        enum class Reason { INVALID_FILE, UNSUPPORTED }

        companion object {
            fun from(t: Throwable): IncompatibleModelException {
                val raw = t.message.orEmpty()
                val reason = if (raw.contains("magic number", ignoreCase = true) ||
                    raw.contains("failed to read", ignoreCase = true)
                ) Reason.INVALID_FILE else Reason.UNSUPPORTED
                return IncompatibleModelException(reason, cleanNativeMessage(raw), t)
            }

            /** Drops `[third_party/...cc:123]` locations and tree glyphs from LiteRT errors. */
            fun cleanNativeMessage(raw: String): String =
                raw.replace(Regex("""\[[^\]]*\.(cc|h|cpp):\d+\]"""), "")
                    .replace("└", "")
                    .replace(Regex("""(ERROR:\s*)+"""), "")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .trimEnd(':', ' ')
                    .ifBlank { "load_failed" }
                    .take(300)
        }
    }

    class InsufficientMemoryException(val info: MemoryCheck.Insufficient) : Exception("insufficient_memory")

}
