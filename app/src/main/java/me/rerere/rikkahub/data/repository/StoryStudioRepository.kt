package me.rerere.rikkahub.data.repository

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.net.Uri
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.ImageGenerationMethod
import me.rerere.ai.provider.ImageGenerationParams
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.ImageGenerationItem
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.utils.createImageFileFromBase64
import me.rerere.rikkahub.utils.getImagesDir
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getAssistantById
import me.rerere.rikkahub.data.db.dao.WorkspaceDAO
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.extractJsonPayload
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Job
import kotlin.uuid.Uuid

private const val TAG = "StoryStudioRepository"

private fun UIMessage.toStreamDeltaText(): String {
    return parts.filterIsInstance<UIMessagePart.Text>()
        .joinToString("") { it.text }
}

private fun UIMessage.toStreamReasoningDeltaText(): String {
    return parts.filterIsInstance<UIMessagePart.Reasoning>()
        .joinToString("") { it.reasoning }
}

class StoryStudioRepository(
    private val context: Context,
    private val workspaceDao: WorkspaceDAO,
    private val settingsStore: SettingsStore,
    private val providerManager: ProviderManager,
    private val secretKeyManager: SecretKeyManager,
    private val memoryRepository: MemoryRepository,
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val prefs by lazy {
        context.getSharedPreferences("story_studio_prefs", Context.MODE_PRIVATE)
    }

    private val _projectsFlow = MutableStateFlow<List<StoryProject>>(emptyList())
    val projectsFlow: StateFlow<List<StoryProject>> = _projectsFlow.asStateFlow()

    init {
        refresh()
    }

    fun getLastArchitectModelId(): Uuid? {
        val raw = prefs.getString("last_architect_model_id", null) ?: return null
        return runCatching { Uuid.parse(raw) }.getOrNull()
    }

    fun getLastProseModelId(): Uuid? {
        val raw = prefs.getString("last_prose_model_id", null) ?: return null
        return runCatching { Uuid.parse(raw) }.getOrNull()
    }

    fun saveLastStoryModels(architectModelId: Uuid?, proseModelId: Uuid?) {
        prefs.edit().apply {
            if (architectModelId != null) putString("last_architect_model_id", architectModelId.toString())
            if (proseModelId != null) putString("last_prose_model_id", proseModelId.toString())
        }.apply()
    }

    suspend fun updateDirectorSettings(projectId: String, settings: StoryDirectorSettings) {
        val project = _projectsFlow.value.firstOrNull { it.id == projectId } ?: return
        saveProject(
            project.copy(
                directorSettings = settings,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    fun isProjectGenerating(projectId: String): Boolean {
        return activeJobs.containsKey(projectId)
    }

    fun cancelGeneration(projectId: String) {
        val job = activeJobs.remove(projectId)
        job?.cancel()
        scope.launch {
            val project = _projectsFlow.value.firstOrNull { it.id == projectId } ?: return@launch
            val updatedBeats = project.bible?.beats?.map { beat ->
                if (beat.status == BeatStatus.Writing) {
                    beat.copy(status = BeatStatus.Queued)
                } else beat
            }
            val updatedProject = project.copy(
                status = if (project.bible == null) StoryStatus.Outlining else StoryStatus.Paused,
                bible = project.bible?.copy(beats = updatedBeats ?: emptyList()),
                lastError = "Generation cancelled by user",
                updatedAt = System.currentTimeMillis()
            )
            saveProject(updatedProject)
        }
    }

    fun getStoriesDir(): File {
        val dir = File(context.filesDir, "stories")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun refresh() {
        scope.launch {
            _projectsFlow.value = loadProjects()
        }
    }

    private suspend fun loadProjects(): List<StoryProject> = withContext(Dispatchers.IO) {
        val dir = getStoriesDir()
        val files = dir.listFiles { f -> f.isDirectory } ?: return@withContext emptyList()

        files.mapNotNull { projectDir ->
            val jsonFile = File(projectDir, "project.json")
            if (jsonFile.exists()) {
                runCatching {
                    JsonInstant.decodeFromString<StoryProject>(jsonFile.readText())
                }.getOrNull()
            } else null
        }.sortedByDescending { it.updatedAt }
    }

    suspend fun createProject(
        title: String,
        premise: String,
        genre: String,
        tone: String,
        architectModelId: Uuid?,
        proseModelId: Uuid?,
        assistantId: String? = null,
    ): StoryProject = withContext(Dispatchers.IO) {
        val id = Uuid.random().toString()
        val project = StoryProject(
            id = id,
            title = title.ifBlank { "Untitled Story" },
            premise = premise,
            genre = genre,
            tone = tone,
            status = StoryStatus.Outlining,
            currentBeatIndex = 0,
            architectModelId = architectModelId,
            proseModelId = proseModelId,
            assistantId = assistantId?.trim()?.takeIf { it.isNotBlank() },
        )
        saveLastStoryModels(architectModelId, proseModelId)
        saveProject(project)
        refresh()
        project
    }

    suspend fun saveProject(project: StoryProject) = withContext(Dispatchers.IO) {
        val dir = File(getStoriesDir(), project.id)
        if (!dir.exists()) dir.mkdirs()

        val jsonFile = File(dir, "project.json")
        jsonFile.writeText(JsonInstant.encodeToString(project))

        // Write manuscript markdown
        val mdFile = File(dir, "manuscript.md")
        val md = buildString {
            appendLine("# ${project.title}")
            appendLine("Genre: ${project.genre} • Tone: ${project.tone}")
            appendLine()
            project.bible?.beats?.forEach { beat ->
                appendLine("## Beat ${beat.index + 1}: ${beat.title}")
                if (beat.content.isNotBlank()) {
                    appendLine(beat.content)
                    appendLine()
                }
            }
        }
        mdFile.writeText(md)

        syncToWorkspace(project)
        refresh()
    }

    suspend fun moveProjectsToAssistant(projectIds: Set<String>, targetAssistantId: String): Int = withContext(Dispatchers.IO) {
        if (projectIds.isEmpty() || targetAssistantId.isBlank()) return@withContext 0
        var moved = 0
        val all = _projectsFlow.value.ifEmpty { loadProjects() }
        projectIds.forEach { id ->
            val project = all.firstOrNull { it.id == id } ?: return@forEach
            val updated = project.copy(
                assistantId = targetAssistantId,
                updatedAt = System.currentTimeMillis(),
            )
            saveProject(updated)
            moved++
        }
        if (moved > 0) refresh()
        moved
    }

    suspend fun deleteProject(id: String): Boolean = withContext(Dispatchers.IO) {
        val dir = File(getStoriesDir(), id)
        val success = dir.deleteRecursively()

        runCatching {
            val wsStoriesDir = getWorkspaceStoriesDir()
            if (wsStoriesDir != null) {
                File(wsStoriesDir, id).deleteRecursively()
                updateWorkspaceIndex(wsStoriesDir)
            }
        }

        refresh()
        success
    }

    suspend fun generateStoryBible(projectId: String): Result<StoryProject> = withContext(Dispatchers.IO) {
        val project = _projectsFlow.value.firstOrNull { it.id == projectId }
            ?: return@withContext Result.failure(IllegalStateException("Story $projectId not found"))

        // Set status to Outlining and clear old error
        saveProject(project.copy(status = StoryStatus.Outlining, lastError = null))

        val currentJob = coroutineContext[Job]
        if (currentJob != null) {
            activeJobs[projectId] = currentJob
        }

        try {
            val result = runCatching {
                val settings = settingsStore.settingsFlow.value
                val modelId = project.architectModelId ?: settings.chatModelId
                val model = settings.findModelById(modelId)
                    ?: throw IllegalStateException("No valid architect model found. Please select a model.")
                val rawProv = model.findProvider(settings.providers)
                    ?: throw IllegalStateException("Provider not found for architect model ${model.displayName}")
                val provider = secretKeyManager.populateProviderSecrets(rawProv)
                val handler = providerManager.getProviderByType(provider)

                val prompt = """
                    You are a master story architect and worldbuilder.
                    Create a rich Story Bible and Milestone Beat Outline for the following story idea.
                    
                    Title: ${project.title}
                    Genre: ${project.genre.ifBlank { "Original Fiction" }}
                    Tone: ${project.tone.ifBlank { "Engaging" }}
                    Premise: ${project.premise}
                    
                    Guidelines:
                    - Keep characters concise (up to 4 characters, 1-2 sentences description & motive each).
                    - Keep world rules to 2-3 concise points.
                    - Output exactly 4 milestone beats.
                    - Be direct so the full JSON is completed without truncation.
                    
                    Respond ONLY with a valid JSON object matching this exact schema:
                    {
                      "style_guidelines": "Core narrative voice and style rules",
                      "characters": [
                        { "name": "Character Name", "role": "Protagonist/Antagonist/Ally", "description": "Visual and personality details", "motive": "What they desire or fear" }
                      ],
                      "world_rules": [
                        "Rule or key lore detail 1",
                        "Rule or key lore detail 2"
                      ],
                      "beats": [
                        { "index": 0, "title": "Milestone Title", "objective": "What happens in this milestone scene", "target_words": 1000 },
                        { "index": 1, "title": "Milestone Title", "objective": "What happens in this milestone scene", "target_words": 1200 },
                        { "index": 2, "title": "Milestone Title", "objective": "What happens in this milestone scene", "target_words": 1000 },
                        { "index": 3, "title": "Milestone Title", "objective": "What happens in this milestone scene", "target_words": 1200 }
                      ]
                    }
                """.trimIndent()

                val resp = handler.generateText(
                    providerSetting = provider,
                    messages = listOf(UIMessage.user(prompt)),
                    params = TextGenerationParams(
                        model = model,
                        temperature = 0.5f,
                        maxTokens = 4000,
                        thinkingBudget = project.directorSettings.architectThinkingBudget,
                    )
                )

                val text = resp.choices.firstOrNull()?.message?.toContentText().orEmpty()
                if (text.isBlank()) {
                    throw IllegalStateException("Architect model returned empty response")
                }

                val cleanJson = extractJsonPayload(text)
                val json = JSONObject(cleanJson)

                val style = json.optString("style_guidelines", "Visceral narrative with high momentum.")
                val charsArray = json.optJSONArray("characters") ?: JSONArray()
                val characters = (0 until charsArray.length()).map { i ->
                    val c = charsArray.getJSONObject(i)
                    StoryCharacter(
                        name = c.optString("name", "Character ${i + 1}"),
                        role = c.optString("role", "Protagonist"),
                        description = c.optString("description", ""),
                        motive = c.optString("motive", "")
                    )
                }

                val rulesArray = json.optJSONArray("world_rules") ?: JSONArray()
                val rules = (0 until rulesArray.length()).map { rulesArray.getString(it) }

                val beatsArray = json.optJSONArray("beats") ?: JSONArray()
                val beats = if (beatsArray.length() > 0) {
                    (0 until beatsArray.length()).map { i ->
                        val b = beatsArray.getJSONObject(i)
                        StoryBeat(
                            index = i,
                            title = b.optString("title", "Beat ${i + 1}"),
                            objective = b.optString("objective", "Advance the plot"),
                            targetWords = b.optInt("target_words", 1000),
                            status = if (i == 0) BeatStatus.Writing else BeatStatus.Queued
                        )
                    }
                } else {
                    listOf(
                        StoryBeat(0, "The Inciting Incident", "Introduction to the characters and setup for: ${project.premise.take(120)}", 1000, status = BeatStatus.Writing),
                        StoryBeat(1, "Rising Stakes", "Complications arise and loyalties are tested.", 1200, status = BeatStatus.Queued),
                        StoryBeat(2, "The Turning Point", "A major turning point or crisis shifts the balance.", 1200, status = BeatStatus.Queued),
                        StoryBeat(3, "The Climax & Resolution", "The climax of the story premise and final aftermath.", 1000, status = BeatStatus.Queued),
                    )
                }

                val bible = StoryBible(
                    title = project.title,
                    premise = project.premise,
                    genre = project.genre.ifBlank { "Fiction" },
                    tone = project.tone.ifBlank { "Engaging" },
                    styleGuidelines = style,
                    characters = characters,
                    worldRules = rules,
                    beats = beats,
                )

                val updatedProject = project.copy(
                    status = StoryStatus.Writing,
                    bible = bible,
                    lastError = null,
                    updatedAt = System.currentTimeMillis()
                )
                saveProject(updatedProject)
                updatedProject
            }

            result.onFailure { err ->
                val failedProject = project.copy(
                    lastError = err.message ?: "Failed to generate Story Bible",
                    updatedAt = System.currentTimeMillis()
                )
                saveProject(failedProject)
            }

            result
        } finally {
            activeJobs.remove(projectId)
        }
    }

    suspend fun generateBeatProse(
        projectId: String,
        beatIndex: Int,
        steerNote: String? = null,
        onChunk: (String) -> Unit = {},
        onReasoningChunk: (String) -> Unit = {},
    ): Result<StoryBeat> = withContext(Dispatchers.IO) {
        val project = _projectsFlow.value.firstOrNull { it.id == projectId }
            ?: return@withContext Result.failure(IllegalStateException("Story not found"))
        val bible = project.bible
            ?: return@withContext Result.failure(IllegalStateException("Story Bible not generated yet"))
        val beat = bible.beats.getOrNull(beatIndex)
            ?: return@withContext Result.failure(IllegalStateException("Beat $beatIndex not found"))

        // Set beat to Writing and clear error
        val writingBeat = beat.copy(status = BeatStatus.Writing, errorMessage = null)
        val writingBeats = bible.beats.map { if (it.index == beatIndex) writingBeat else it }
        saveProject(project.copy(bible = bible.copy(beats = writingBeats), lastError = null))

        val currentJob = coroutineContext[Job]
        if (currentJob != null) {
            activeJobs[projectId] = currentJob
        }

        try {
            val result = runCatching {
                val settings = settingsStore.settingsFlow.value
                val modelId = project.proseModelId ?: settings.chatModelId
                val model = settings.findModelById(modelId)
                    ?: throw IllegalStateException("No valid prose model found")
                val rawProv = model.findProvider(settings.providers)
                    ?: throw IllegalStateException("Provider not found for prose model ${model.displayName}")
                val provider = secretKeyManager.populateProviderSecrets(rawProv)
                val handler = providerManager.getProviderByType(provider)

                // Context: Previous beats summary
                val previousBeatsSummary = bible.beats.take(beatIndex).mapIndexed { i, b ->
                    "Beat ${i + 1} (${b.title}): ${b.summary.ifBlank { b.objective }}"
                }.joinToString("\n")

                // Context: Last 500 words of preceding beat
                val lastWords = if (beatIndex > 0) {
                    val prevContent = bible.beats[beatIndex - 1].content
                    prevContent.split("\\s+".toRegex()).takeLast(400).joinToString(" ")
                } else ""

                val charactersContext = bible.characters.joinToString("\n") {
                    "- ${it.name} (${it.role}): ${it.description}. Motive: ${it.motive}"
                }

                val prompt = buildString {
                    appendLine("You are the novelist writing Beat ${beatIndex + 1}: \"${beat.title}\".")
                    appendLine("Genre: ${project.genre} • Tone: ${project.tone}")
                    appendLine("Style Guidelines: ${bible.styleGuidelines}")
                    appendLine()
                    appendLine("### Characters")
                    appendLine(charactersContext)
                    appendLine()
                    if (bible.worldRules.isNotEmpty()) {
                        appendLine("### Setting Rules")
                        bible.worldRules.forEach { appendLine("- $it") }
                        appendLine()
                    }
                    if (previousBeatsSummary.isNotBlank()) {
                        appendLine("### Narrative So Far")
                        appendLine(previousBeatsSummary)
                        appendLine()
                    }
                    if (lastWords.isNotBlank()) {
                        appendLine("### Previous Text Excerpt (Resume directly from here)")
                        appendLine("...$lastWords")
                        appendLine()
                    }
                    appendLine("### Current Beat Objective")
                    appendLine(beat.objective)
                    appendLine("Target word count: approx ${beat.targetWords} words.")
                    if (!steerNote.isNullOrBlank()) {
                        appendLine("Director Note: $steerNote")
                    }
                    appendLine()
                    appendLine("Write rich, visceral, fully realized prose. Do NOT skip or rush ahead. Write the scene in full detail.")
                }

                val proseBuilder = StringBuilder()
                val reasoningBuilder = StringBuilder()
                handler.streamText(
                    providerSetting = provider,
                    messages = listOf(UIMessage.user(prompt)),
                    params = TextGenerationParams(
                        model = model,
                        temperature = 0.7f,
                        maxTokens = 3500,
                        thinkingBudget = project.directorSettings.proseThinkingBudget,
                    )
                ).collect { chunk ->
                    val deltaMsg = chunk.choices.firstOrNull()?.delta
                    val reasoningDelta = deltaMsg?.toStreamReasoningDeltaText().orEmpty()
                    if (reasoningDelta.isNotEmpty()) {
                        reasoningBuilder.append(reasoningDelta)
                        onReasoningChunk(reasoningDelta)
                    }
                    val delta = deltaMsg?.toStreamDeltaText().orEmpty()
                    if (delta.isNotEmpty()) {
                        proseBuilder.append(delta)
                        onChunk(delta)
                    }
                }

                val fullText = proseBuilder.toString()
                if (fullText.isBlank()) {
                    throw IllegalStateException("Model returned empty prose for beat ${beatIndex + 1}")
                }
                val wordCount = fullText.split("\\s+".toRegex()).filter { it.isNotBlank() }.size

                val updatedBeat = beat.copy(
                    content = fullText,
                    reasoningContent = reasoningBuilder.toString().takeIf { it.isNotBlank() },
                    wordsWritten = wordCount,
                    status = BeatStatus.Done,
                    errorMessage = null,
                    summary = "Completed scene: ${beat.title}. (${wordCount} words)"
                )

                val updatedBeats = bible.beats.map { if (it.index == beatIndex) updatedBeat else it }
                val nextIndex = (beatIndex + 1).coerceAtMost(bible.beats.size)
                val isAllDone = nextIndex >= bible.beats.size

                val updatedBible = bible.copy(beats = updatedBeats)
                val updatedProject = project.copy(
                    bible = updatedBible,
                    currentBeatIndex = nextIndex,
                    totalWords = updatedBeats.sumOf { it.wordsWritten },
                    status = if (isAllDone) StoryStatus.Completed else StoryStatus.Writing,
                    lastError = null,
                    updatedAt = System.currentTimeMillis()
                )

                saveProject(updatedProject)
                updatedBeat
            }

            result.onFailure { err ->
                val failedBeat = beat.copy(
                    status = BeatStatus.Failed,
                    errorMessage = err.message ?: "Beat generation failed"
                )
                val updatedBeats = bible.beats.map { if (it.index == beatIndex) failedBeat else it }
                val failedProject = project.copy(
                    bible = bible.copy(beats = updatedBeats),
                    lastError = "Beat ${beatIndex + 1} failed: ${err.message}"
                )
                saveProject(failedProject)
            }

            result
        } finally {
            activeJobs.remove(projectId)
        }
    }

    suspend fun generateCharacterAvatars(
        projectId: String,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<StoryProject> = withContext(Dispatchers.IO) {
        val project = _projectsFlow.value.firstOrNull { it.id == projectId }
            ?: return@withContext Result.failure(IllegalStateException("Story $projectId not found"))
        val bible = project.bible
            ?: return@withContext Result.failure(IllegalStateException("Story Bible not generated yet"))
        if (bible.characters.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No characters in Story Bible"))
        }

        val settings = settingsStore.settingsFlow.value
        val model = settings.findModelById(settings.imageGenerationModelId)
            ?: return@withContext Result.failure(IllegalStateException("No image generation model selected in Settings"))
        val rawProv = model.findProvider(settings.providers)
            ?: return@withContext Result.failure(IllegalStateException("Provider not found for image model ${model.displayName}"))
        val provider = secretKeyManager.populateProviderSecrets(rawProv)
        val targetProvider = providerManager.getProviderByType(provider)
        val method = model.imageGenerationMethod ?: ImageGenerationMethod.DIFFUSION

        val avatarsDir = File(File(getStoriesDir(), projectId), "avatars").apply { mkdirs() }
        val total = bible.characters.size
        var completed = 0

        runCatching {
            val updatedCharacters = coroutineScope {
                bible.characters.mapIndexed { idx, character ->
                    async {
                        val prompt = buildString {
                            append("Character portrait avatar of ${character.name}")
                            if (character.role.isNotBlank()) append(", ${character.role}")
                            if (character.description.isNotBlank()) append(". ${character.description}")
                            append(". Genre: ${project.genre}. Tone: ${project.tone}. ")
                            append("Clean head-and-shoulders digital illustration, expressive lighting, centered composition, no text.")
                        }
                        val item: ImageGenerationItem? = runCatching {
                            when (method) {
                                ImageGenerationMethod.DIFFUSION -> {
                                    targetProvider.generateImage(
                                        providerSetting = provider,
                                        params = ImageGenerationParams(
                                            model = model,
                                            prompt = prompt,
                                            numOfImages = 1,
                                            aspectRatio = ImageAspectRatio.SQUARE,
                                            customHeaders = model.customHeaders,
                                            customBody = model.customBodies,
                                        ),
                                    ).items.firstOrNull()
                                }
                                ImageGenerationMethod.MULTIMODAL -> {
                                    val modelWithImage = model.copy(outputModalities = model.outputModalities + Modality.IMAGE)
                                    val res = targetProvider.generateText(
                                        providerSetting = provider,
                                        messages = listOf(UIMessage.user(prompt)),
                                        params = TextGenerationParams(
                                            model = modelWithImage,
                                            tools = emptyList(),
                                            customHeaders = model.customHeaders,
                                            customBody = model.customBodies,
                                        ),
                                    )
                                    res.choices.flatMap { choice ->
                                        choice.message?.parts.orEmpty()
                                            .filterIsInstance<UIMessagePart.Image>()
                                            .map { part -> ImageGenerationItem(data = part.url, mimeType = "image/png") }
                                    }.firstOrNull()
                                }
                            }
                        }.getOrNull()

                        val savedPath = if (item != null) {
                            val safeName = character.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "char_$idx" }
                            val file = File(avatarsDir, "${safeName}_${System.currentTimeMillis()}.png")
                            runCatching {
                                context.createImageFileFromBase64(item.data, file.absolutePath).absolutePath
                            }.getOrNull()
                        } else null

                        completed++
                        onProgress(completed, total)
                        if (savedPath != null) character.copy(avatarPath = savedPath) else character
                    }
                }.awaitAll()
            }

            if (updatedCharacters.all { it.avatarPath == null }) {
                throw IllegalStateException("Could not generate any character portraits")
            }

            val updatedProject = project.copy(
                bible = bible.copy(characters = updatedCharacters),
                updatedAt = System.currentTimeMillis(),
            )
            saveProject(updatedProject)
            updatedProject
        }
    }

    suspend fun sendDirectorMessage(
        projectId: String,
        userMessage: String,
        attachmentUris: List<String> = emptyList(),
        onChunk: (String) -> Unit = {},
        onReasoningChunk: (String) -> Unit = {},
    ): Result<StoryDirectorMessage> = withContext(Dispatchers.IO) {
        val project = _projectsFlow.value.firstOrNull { it.id == projectId }
            ?: return@withContext Result.failure(IllegalStateException("Story $projectId not found"))

        val ds = project.directorSettings
        val settings = settingsStore.settingsFlow.value
        val assistant = project.assistantId?.let { settings.getAssistantById(it) }
            ?: settings.getAssistantById(settings.assistantId)
            ?: settings.assistants.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("No active assistant found"))

        val modelId = ds.modelId ?: assistant.chatModelId ?: settings.chatModelId
        val model = settings.findModelById(modelId)
            ?: return@withContext Result.failure(IllegalStateException("No valid chat model found"))
        val rawProv = model.findProvider(settings.providers)
            ?: return@withContext Result.failure(IllegalStateException("Provider not found for model ${model.displayName}"))
        val provider = secretKeyManager.populateProviderSecrets(rawProv)
        val handler = providerManager.getProviderByType(provider)

        // Add user message to history
        val userMsg = StoryDirectorMessage(
            role = "user",
            content = userMessage,
            attachmentPaths = attachmentUris,
        )
        val updatedHistory = project.directorChat + userMsg
        saveProject(project.copy(directorChat = updatedHistory))

        // Read memory (enabled by default via ds.enableMemory)
        val memories = if (ds.enableMemory) {
            runCatching {
                memoryRepository.getCombinedMemoriesOfAssistant(assistant.id.toString())
            }.getOrDefault(emptyList()).map { it.content }
        } else {
            emptyList()
        }

        // Build optional Director tools (all OFF by default except read memory)
        val directorTools = mutableListOf<Tool>()
        if (ds.enableMemory && ds.enableMemoryEdit) {
            directorTools += Tool(
                name = "save_memory",
                description = "Save a lasting memory about the user's story preferences, worldbuilding style, or creative notes for ${assistant.name}.",
                parameters = {
                    InputSchema.Obj(
                        properties = buildJsonObject {
                            put("content", buildJsonObject {
                                put("type", "string")
                                put("description", "Concise factual memory to remember")
                            })
                        },
                        required = listOf("content"),
                    )
                },
                execute = { args ->
                    val content = args.jsonObject["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (content.isBlank()) error("content is required")
                    memoryRepository.addMemory(assistant.id.toString(), content)
                    buildJsonObject {
                        put("saved", true)
                        put("content", content)
                    }
                },
            )
        }
        if (ds.enableImageGenTool) {
            directorTools += Tool(
                name = "generate_image",
                description = "Generate an image (or up to 4 concurrent variations) using LastChat's selected image generation model.",
                parameters = {
                    InputSchema.Obj(
                        properties = buildJsonObject {
                            put("prompt", buildJsonObject {
                                put("type", "string")
                                put("description", "Detailed visual prompt to generate")
                            })
                            put("aspect_ratio", buildJsonObject {
                                put("type", "string")
                                put("description", "square, landscape, or portrait")
                            })
                            put("count", buildJsonObject {
                                put("type", "integer")
                                put("description", "Number of images to generate, 1 to 4")
                            })
                        },
                        required = listOf("prompt"),
                    )
                },
                execute = { args ->
                    val paramsObj = args.jsonObject
                    val imgPrompt = paramsObj["prompt"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (imgPrompt.isBlank()) error("prompt is required")
                    val ratio = when (paramsObj["aspect_ratio"]?.jsonPrimitive?.contentOrNull?.lowercase()) {
                        "landscape", "wide" -> ImageAspectRatio.LANDSCAPE
                        "portrait", "tall" -> ImageAspectRatio.PORTRAIT
                        else -> ImageAspectRatio.SQUARE
                    }
                    val count = paramsObj["count"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()?.coerceIn(1, 4) ?: 1
                    val imgModel = settings.findModelById(settings.imageGenerationModelId)
                        ?: error("No image generation model selected")
                    val imgRawProv = imgModel.findProvider(settings.providers)
                        ?: error("Image generation provider not found")
                    val imgProvider = secretKeyManager.populateProviderSecrets(imgRawProv)
                    val targetProvider = providerManager.getProviderByType(imgProvider)
                    val items = when (imgModel.imageGenerationMethod ?: ImageGenerationMethod.DIFFUSION) {
                        ImageGenerationMethod.DIFFUSION -> {
                            val singleParams = ImageGenerationParams(
                                model = imgModel,
                                prompt = imgPrompt,
                                numOfImages = 1,
                                aspectRatio = ratio,
                                customHeaders = imgModel.customHeaders,
                                customBody = imgModel.customBodies,
                            )
                            coroutineScope {
                                (0 until count).map {
                                    async { targetProvider.generateImage(imgProvider, singleParams).items }
                                }.awaitAll().flatten()
                            }
                        }
                        ImageGenerationMethod.MULTIMODAL -> {
                            val m = imgModel.copy(outputModalities = imgModel.outputModalities + Modality.IMAGE)
                            val pText = when (ratio) {
                                ImageAspectRatio.LANDSCAPE -> "$imgPrompt (16:9 landscape aspect ratio)"
                                ImageAspectRatio.PORTRAIT -> "$imgPrompt (9:16 portrait aspect ratio)"
                                ImageAspectRatio.SQUARE -> imgPrompt
                            }
                            val textParams = TextGenerationParams(model = m, tools = emptyList(), customHeaders = imgModel.customHeaders, customBody = imgModel.customBodies)
                            coroutineScope {
                                (0 until count).map {
                                    async {
                                        val res = targetProvider.generateText(imgProvider, listOf(UIMessage.user(pText)), textParams)
                                        res.choices.flatMap { c ->
                                            c.message?.parts.orEmpty().filterIsInstance<UIMessagePart.Image>().map { ImageGenerationItem(it.url, "image/png") }
                                        }
                                    }
                                }.awaitAll().flatten()
                            }
                        }
                    }
                    val imagesDir = context.getImagesDir()
                    val markdowns = items.take(count).mapIndexed { idx, item ->
                        val file = File(imagesDir, "director_${System.currentTimeMillis()}_$idx.png")
                        val saved = context.createImageFileFromBase64(item.data, file.absolutePath)
                        "![Generated image](file://${saved.absolutePath})"
                    }
                    buildJsonObject {
                        put("count", markdowns.size)
                        put("markdown_images", markdowns.joinToString("\n"))
                    }
                },
            )
        }

        val systemPrompt = buildString {
            appendLine("You are ${assistant.name}, the user's creative partner, editor, and story director.")
            if (assistant.systemPrompt.isNotBlank()) {
                appendLine(assistant.systemPrompt)
            }
            if (ds.enableMemory && memories.isNotEmpty()) {
                appendLine("\n### Your Memories & Shared Context with the User:")
                memories.take(15).forEach { appendLine("- $it") }
            }
            appendLine("\n### Current Story Overview:")
            appendLine("Title: ${project.title}")
            appendLine("Genre: ${project.genre} • Tone: ${project.tone}")
            appendLine("Premise: ${project.premise}")
            if (project.bible != null) {
                appendLine("Style Guidelines: ${project.bible.styleGuidelines}")
                appendLine("Characters: " + project.bible.characters.joinToString { "${it.name} (${it.role})" })
                appendLine("Beats: " + project.bible.beats.joinToString { "Beat ${it.index + 1}: ${it.title}" })
            }
            appendLine("\n### Story Director Instructions:")
            appendLine("Chat with the user in your authentic voice, personality, and humor. Format responses cleanly in Markdown.")
            appendLine("Help brainstorm, critique, suggest plot twists, or steer scenes.")
            appendLine("If the user asks you to modify, add, or rewrite the Story Bible (premise, characters, world rules, beats, or style), fulfill the request in conversation, and ALSO include an updated Story Bible JSON block fenced as ```updated_bible ... ``` at the end.")
            appendLine("The app will automatically detect the ```updated_bible ... ``` block and update the Story Bible in real-time!")
            if (ds.enableGenerativeUiTool) {
                appendLine("\n### Generative UI Enabled:")
                appendLine("When presenting structured interactive cards, character matrices, timelines, or tables, use rich Markdown tables or structured fenced `a2ui` / `html` blocks.")
            }
            if (ds.enableMemory && ds.enableMemoryEdit) {
                appendLine("\n### Memory Saving Enabled:")
                appendLine("When the user shares a lasting preference or creative canon you should remember across chats, call `save_memory`.")
            }
            if (ds.enableImageGenTool) {
                appendLine("\n### Image Generation Enabled:")
                appendLine("When the user asks for character art, scenes, or mood images, call `generate_image` and include the returned markdown image(s) in your reply.")
            }
        }

        val messages = mutableListOf<UIMessage>()
        messages.add(UIMessage.system(systemPrompt))
        updatedHistory.takeLast(12).forEach { msg ->
            if (msg.role == "user") {
                val parts = mutableListOf<UIMessagePart>()
                if (msg.content.isNotBlank()) parts.add(UIMessagePart.Text(msg.content))
                msg.attachmentPaths.forEach { uriStr ->
                    parts.add(UIMessagePart.Image(url = uriStr))
                }
                messages.add(UIMessage(role = MessageRole.USER, parts = parts))
            } else {
                messages.add(UIMessage.assistant(msg.content))
            }
        }

        val responseBuilder = StringBuilder()
        val reasoningBuilder = StringBuilder()
        val currentJob = coroutineContext[Job]
        if (currentJob != null) activeJobs[projectId] = currentJob

        try {
            handler.streamText(
                providerSetting = provider,
                messages = messages,
                params = TextGenerationParams(
                    model = model,
                    temperature = 0.7f,
                    maxTokens = 3000,
                    thinkingBudget = ds.directorThinkingBudget,
                    tools = directorTools,
                )
            ).collect { chunk ->
                val deltaMsg = chunk.choices.firstOrNull()?.delta
                val reasoningDelta = deltaMsg?.toStreamReasoningDeltaText().orEmpty()
                if (reasoningDelta.isNotEmpty()) {
                    reasoningBuilder.append(reasoningDelta)
                    onReasoningChunk(reasoningDelta)
                }
                val delta = deltaMsg?.toStreamDeltaText().orEmpty()
                if (delta.isNotEmpty()) {
                    responseBuilder.append(delta)
                    onChunk(delta)
                }
            }

            val fullText = responseBuilder.toString()
            val assistantMsg = StoryDirectorMessage(
                role = "assistant",
                content = fullText,
                reasoning = reasoningBuilder.toString().takeIf { it.isNotBlank() },
                modelName = model.displayName,
            )

            // Check if updated_bible block was emitted (preserve existing character avatars!)
            val existingAvatars = project.bible?.characters
                ?.mapNotNull { c -> c.avatarPath?.let { c.name.lowercase() to it } }
                ?.toMap() ?: emptyMap()

            var newBible: StoryBible? = project.bible
            val bibleBlock = Regex("""(?s)```(?:updated_bible|json)?\s*(\{.*?\})\s*```""").find(fullText)
            if (bibleBlock != null) {
                val candidateJson = extractJsonPayload(bibleBlock.groupValues[1])
                val json = runCatching { JSONObject(candidateJson) }.getOrNull()
                if (json != null && (json.has("characters") || json.has("beats") || json.has("style_guidelines"))) {
                    val charsArray = json.optJSONArray("characters")
                    val characters = if (charsArray != null) {
                        (0 until charsArray.length()).map { i ->
                            val c = charsArray.getJSONObject(i)
                            val cName = c.optString("name", "Character ${i + 1}")
                            StoryCharacter(
                                name = cName,
                                role = c.optString("role", "Protagonist"),
                                description = c.optString("description", ""),
                                motive = c.optString("motive", ""),
                                avatarPath = existingAvatars[cName.lowercase()],
                            )
                        }
                    } else project.bible?.characters ?: emptyList()

                    val rulesArray = json.optJSONArray("world_rules")
                    val rules = if (rulesArray != null) {
                        (0 until rulesArray.length()).map { rulesArray.getString(it) }
                    } else project.bible?.worldRules ?: emptyList()

                    val beatsArray = json.optJSONArray("beats")
                    val beats = if (beatsArray != null && beatsArray.length() > 0) {
                        (0 until beatsArray.length()).map { i ->
                            val b = beatsArray.getJSONObject(i)
                            StoryBeat(
                                index = i,
                                title = b.optString("title", "Beat ${i + 1}"),
                                objective = b.optString("objective", "Advance the plot"),
                                targetWords = b.optInt("target_words", 1000),
                                status = if (i == 0) BeatStatus.Writing else BeatStatus.Queued
                            )
                        }
                    } else project.bible?.beats ?: emptyList()

                    newBible = StoryBible(
                        title = project.title,
                        premise = json.optString("premise", project.premise),
                        genre = json.optString("genre", project.genre),
                        tone = json.optString("tone", project.tone),
                        styleGuidelines = json.optString("style_guidelines", project.bible?.styleGuidelines ?: "Visceral narrative."),
                        characters = characters,
                        worldRules = rules,
                        beats = beats,
                    )
                }
            }

            val finalProject = project.copy(
                bible = newBible,
                directorChat = updatedHistory + assistantMsg,
                updatedAt = System.currentTimeMillis()
            )
            saveProject(finalProject)
            Result.success(assistantMsg)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            activeJobs.remove(projectId)
        }
    }

    private suspend fun syncToWorkspace(project: StoryProject) = withContext(Dispatchers.IO) {
        runCatching {
            val wsStoriesDir = getWorkspaceStoriesDir() ?: return@runCatching
            val projectDir = File(wsStoriesDir, project.id)
            if (!projectDir.exists()) projectDir.mkdirs()

            // 1. JSON
            File(projectDir, "project.json").writeText(JsonInstant.encodeToString(project))

            // 2. Full Manuscript Markdown
            val mdFile = File(projectDir, "manuscript.md")
            val md = buildString {
                appendLine("# ${project.title}")
                appendLine("Genre: ${project.genre} • Tone: ${project.tone} • Total Words: ${project.totalWords}")
                appendLine()
                appendLine("## Premise")
                appendLine(project.premise)
                appendLine()
                project.bible?.beats?.forEach { beat ->
                    appendLine("## Beat ${beat.index + 1}: ${beat.title}")
                    if (beat.content.isNotBlank()) {
                        appendLine(beat.content)
                        appendLine()
                    }
                }
            }
            mdFile.writeText(md)

            updateWorkspaceIndex(wsStoriesDir)
        }.onFailure { Log.e(TAG, "Failed to sync story to workspace", it) }
    }

    private suspend fun getWorkspaceStoriesDir(): File? = withContext(Dispatchers.IO) {
        val workspace = workspaceDao.getAll().firstOrNull() ?: return@withContext null
        val dir = File(context.filesDir, "workspaces/${workspace.root}/files/stories")
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    private fun updateWorkspaceIndex(storiesDir: File) {
        runCatching {
            val projectDirs = storiesDir.listFiles { f -> f.isDirectory } ?: return
            val catalog = projectDirs.mapNotNull { dir ->
                val f = File(dir, "project.json")
                if (f.exists()) {
                    runCatching {
                        val p = JsonInstant.decodeFromString<StoryProject>(f.readText())
                        mapOf(
                            "id" to p.id,
                            "title" to p.title,
                            "genre" to p.genre,
                            "status" to p.status.name,
                            "totalWords" to p.totalWords,
                            "path" to "/workspace/stories/${p.id}/manuscript.md",
                            "assistantId" to (p.assistantId ?: "")
                        )
                    }.getOrNull()
                } else null
            }
            File(storiesDir, "index.json").writeText(JsonInstant.encodeToString(catalog))
        }
    }
}
