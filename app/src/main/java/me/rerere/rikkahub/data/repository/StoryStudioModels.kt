package me.rerere.rikkahub.data.repository

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
enum class StoryStatus {
    Outlining,
    Writing,
    Paused,
    Completed
}

@Serializable
enum class BeatStatus {
    Queued,
    Writing,
    Done,
    Failed,
}

@Serializable
data class StoryCharacter(
    val name: String,
    val role: String = "",
    val description: String = "",
    val motive: String = "",
    val avatarPath: String? = null,
)

@Serializable
data class StoryBeat(
    val index: Int,
    val title: String,
    val objective: String,
    val targetWords: Int = 1000,
    val wordsWritten: Int = 0,
    val status: BeatStatus = BeatStatus.Queued,
    val steerNote: String? = null,
    val content: String = "",
    val reasoningContent: String? = null,
    val summary: String = "",
    val errorMessage: String? = null,
)

@Serializable
data class StoryBible(
    val title: String,
    val premise: String,
    val genre: String = "Sci-Fi",
    val tone: String = "Gritty",
    val styleGuidelines: String = "Immersive, visceral, high narrative momentum.",
    val characters: List<StoryCharacter> = emptyList(),
    val worldRules: List<String> = emptyList(),
    val beats: List<StoryBeat> = emptyList(),
)

@Serializable
data class StoryDirectorMessage(
    val id: String = kotlin.uuid.Uuid.random().toString(),
    val role: String, // "user" or "assistant"
    val content: String,
    val reasoning: String? = null,
    val attachmentPaths: List<String> = emptyList(),
    val modelName: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

@Serializable
data class StoryDirectorSettings(
    /** Selected chat model override for the Director tab (null = assistant/global default). */
    val modelId: Uuid? = null,
    /** Thinking/reasoning token budget for Architect (Story Bible) generation. */
    val architectThinkingBudget: Int? = null,
    /** Thinking/reasoning token budget for Writer (prose) generation. */
    val proseThinkingBudget: Int? = null,
    /** Thinking/reasoning token budget for Director chat. */
    val directorThinkingBudget: Int? = null,
    /** Allow Director chat to render Generative UI blocks (off by default). */
    val enableGenerativeUiTool: Boolean = false,
    /** Allow Director chat to generate images (off by default). */
    val enableImageGenTool: Boolean = false,
    /** Read assistant memory in Director chat (ON by default). */
    val enableMemory: Boolean = true,
    /** Allow Director chat to create/save new memories (collapsible under Memory, OFF by default). */
    val enableMemoryEdit: Boolean = false,
)

@Serializable
data class StoryProject(
    val id: String,
    val title: String,
    val premise: String,
    val genre: String = "Sci-Fi",
    val tone: String = "Gritty",
    val status: StoryStatus = StoryStatus.Outlining,
    val currentBeatIndex: Int = 0,
    val totalWords: Int = 0,
    val targetWords: Int = 5000,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val architectModelId: Uuid? = null,
    val proseModelId: Uuid? = null,
    val bible: StoryBible? = null,
    val lastError: String? = null,
    val directorChat: List<StoryDirectorMessage> = emptyList(),
    val directorSettings: StoryDirectorSettings = StoryDirectorSettings(),
    val assistantId: String? = null,
)
