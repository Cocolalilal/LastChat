package me.rerere.rikkahub.data.repository

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SecretKeyManager
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.ai.ui.MessageNode
import me.rerere.rikkahub.data.ai.buildSummarizerGenerationParams
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.db.dao.ConversationDAO
import me.rerere.rikkahub.data.db.dao.MemorySummaryDao
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.utils.JsonInstant
import me.rerere.rikkahub.utils.extractJsonPayload
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "DailyStarterPrompts"

@Serializable
data class StarterPromptPreset(
    val title: String,
    val prompt: String,
    val iconKey: String = "sparkle",
)

@Serializable
data class DailyStarterPromptsCache(
    val dateKey: String = "",
    val assistantId: String,
    val autoRefreshDaily: Boolean = true,
    val prompts: List<StarterPromptPreset> = emptyList(),
)

object DailyStarterPromptsManager {
    private val inFlightAssistantIds = ConcurrentHashMap.newKeySet<String>()
    private val allowedIcons = listOf(
        "edit", "code", "lightbulb", "book", "image",
        "chat", "sparkle", "music", "explore", "heart",
        "palette", "terminal", "mic", "camera", "star",
        "bolt", "movie", "coffee", "flight", "fitness",
    )

    private fun todayDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun getCacheDir(context: Context): File {
        val dir = File(context.filesDir, "daily_starter_prompts")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getCacheFile(context: Context, assistantId: String): File {
        return File(getCacheDir(context), "$assistantId.json")
    }

    suspend fun getCachedPrompts(context: Context, assistantId: String): List<StarterPromptPreset> =
        withContext(Dispatchers.IO) {
            readCache(context, assistantId)?.prompts.orEmpty()
        }

    suspend fun isAutoRefreshEnabled(context: Context, assistantId: String): Boolean =
        withContext(Dispatchers.IO) {
            readCache(context, assistantId)?.autoRefreshDaily ?: true
        }

    suspend fun setAutoRefreshEnabled(
        context: Context,
        assistantId: String,
        enabled: Boolean,
    ): DailyStarterPromptsCache = withContext(Dispatchers.IO) {
        val existing = readCache(context, assistantId)
        val updated = DailyStarterPromptsCache(
            dateKey = existing?.dateKey.orEmpty(),
            assistantId = assistantId,
            autoRefreshDaily = enabled,
            prompts = existing?.prompts.orEmpty(),
        )
        writeCache(context, updated)
        updated
    }

    suspend fun addCustomPrompt(
        context: Context,
        assistantId: String,
        preset: StarterPromptPreset,
    ): List<StarterPromptPreset> = withContext(Dispatchers.IO) {
        val existing = readCache(context, assistantId)
        val cleanTitle = preset.title.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(3)
            .joinToString(" ")
        val cleanPrompt = preset.prompt.trim()
        if (cleanTitle.isBlank() || cleanPrompt.isBlank()) {
            return@withContext existing?.prompts.orEmpty()
        }
        val cleanIcon = preset.iconKey.trim().lowercase().let {
            if (it in allowedIcons) it else "sparkle"
        }
        val updatedList = existing?.prompts.orEmpty() + StarterPromptPreset(
            title = cleanTitle,
            prompt = cleanPrompt,
            iconKey = cleanIcon,
        )
        val updated = DailyStarterPromptsCache(
            dateKey = existing?.dateKey.orEmpty(),
            assistantId = assistantId,
            autoRefreshDaily = existing?.autoRefreshDaily ?: true,
            prompts = updatedList,
        )
        writeCache(context, updated)
        updatedList
    }

    suspend fun updatePrompt(
        context: Context,
        assistantId: String,
        index: Int,
        preset: StarterPromptPreset,
    ): List<StarterPromptPreset> = withContext(Dispatchers.IO) {
        val existing = readCache(context, assistantId) ?: return@withContext emptyList()
        if (index !in existing.prompts.indices) return@withContext existing.prompts
        val cleanTitle = preset.title.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(3)
            .joinToString(" ")
        val cleanPrompt = preset.prompt.trim()
        if (cleanTitle.isBlank() || cleanPrompt.isBlank()) return@withContext existing.prompts
        val cleanIcon = preset.iconKey.trim().lowercase().let {
            if (it in allowedIcons) it else "sparkle"
        }
        val updatedList = existing.prompts.toMutableList().apply {
            this[index] = StarterPromptPreset(title = cleanTitle, prompt = cleanPrompt, iconKey = cleanIcon)
        }
        val updated = existing.copy(prompts = updatedList)
        writeCache(context, updated)
        updatedList
    }

    suspend fun deletePrompt(
        context: Context,
        assistantId: String,
        index: Int,
    ): List<StarterPromptPreset> = withContext(Dispatchers.IO) {
        val existing = readCache(context, assistantId) ?: return@withContext emptyList()
        if (index !in existing.prompts.indices) return@withContext existing.prompts
        val updatedList = existing.prompts.toMutableList().apply { removeAt(index) }
        val updated = existing.copy(prompts = updatedList)
        writeCache(context, updated)
        updatedList
    }

    suspend fun clearPrompts(context: Context, assistantId: String) = withContext(Dispatchers.IO) {
        val existing = readCache(context, assistantId) ?: return@withContext
        writeCache(context, existing.copy(dateKey = "", prompts = emptyList()))
    }

    fun getAllowedIcons(): List<String> = allowedIcons

    suspend fun needsDailyRefresh(context: Context, assistantId: String): Boolean =
        withContext(Dispatchers.IO) {
            val cache = readCache(context, assistantId)
            if (cache != null && !cache.autoRefreshDaily) return@withContext false
            cache == null || cache.dateKey != todayDateKey() || cache.prompts.size < 4
        }

    private fun readCache(context: Context, assistantId: String): DailyStarterPromptsCache? {
        val file = getCacheFile(context, assistantId)
        if (!file.exists()) return null
        return runCatching {
            JsonInstant.decodeFromString<DailyStarterPromptsCache>(file.readText())
        }.getOrNull()
    }

    private fun writeCache(context: Context, cache: DailyStarterPromptsCache) {
        runCatching {
            val file = getCacheFile(context, cache.assistantId)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            val json = JsonInstant.encodeToString(cache)
            tmp.writeText(json)
            if (!tmp.renameTo(file)) {
                file.writeText(json)
                tmp.delete()
            }
        }
    }

    suspend fun refreshIfNeeded(
        context: Context,
        assistant: Assistant,
        settings: Settings,
        providerManager: ProviderManager,
        secretKeyManager: SecretKeyManager,
        conversationDao: ConversationDAO? = null,
        memorySummaryDao: MemorySummaryDao? = null,
        force: Boolean = false,
    ): List<StarterPromptPreset> = withContext(Dispatchers.IO) {
        val assistantId = assistant.id.toString()
        val existing = readCache(context, assistantId)
        val today = todayDateKey()
        if (!force && existing != null && !existing.autoRefreshDaily) {
            return@withContext existing.prompts
        }
        if (!force && existing != null && existing.dateKey == today && existing.prompts.size >= 4) {
            return@withContext existing.prompts
        }
        if (!inFlightAssistantIds.add(assistantId)) {
            return@withContext existing?.prompts.orEmpty()
        }
        try {
            val memorySummaryMarkdown = runCatching {
                memorySummaryDao?.getRawMarkdown(assistantId)?.trim()
            }.getOrNull().orEmpty()

            // Same bounded approach as chat context: title + concise excerpt from the latest turns,
            // never dumping full multi-page conversations.
            val recentChatContext = runCatching {
                conversationDao?.getRecentConversationsOfAssistant(assistantId, limit = 8)
                    .orEmpty()
                    .mapNotNull { conv ->
                        val title = conv.title.trim().take(80)
                        val decodedNodes = runCatching {
                            JsonInstant.decodeFromString<List<MessageNode>>(conv.nodes)
                        }.getOrDefault(emptyList())
                        val excerpts = decodedNodes
                            .asReversed()
                            .mapNotNull { node ->
                                val msg = node.messages.lastOrNull() ?: return@mapNotNull null
                                val txt = msg.toContentText().replace(Regex("\\s+"), " ").trim()
                                if (txt.isBlank()) null else "${msg.role.name.lowercase()}: ${txt.take(120)}"
                            }
                            .take(2)
                            .asReversed()
                            .joinToString(" | ")
                            .ifBlank { conv.contextSummary.replace(Regex("\\s+"), " ").trim().take(180) }
                        when {
                            title.isBlank() && excerpts.isBlank() -> null
                            excerpts.isNotBlank() -> "- $title ($excerpts)"
                            else -> "- $title"
                        }
                    }
                    .joinToString("\n")
            }.getOrDefault("")

            val generated = generateDailyPresets(
                assistant = assistant,
                settings = settings,
                providerManager = providerManager,
                secretKeyManager = secretKeyManager,
                memorySummaryMarkdown = memorySummaryMarkdown,
                recentChatContext = recentChatContext,
            )
            if (generated.isNotEmpty()) {
                writeCache(
                    context,
                    DailyStarterPromptsCache(
                        dateKey = today,
                        assistantId = assistantId,
                        autoRefreshDaily = existing?.autoRefreshDaily ?: true,
                        prompts = generated,
                    )
                )
                return@withContext generated
            }
            existing?.prompts.orEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to refresh daily starter prompts for ${assistant.name}: ${e.message}")
            existing?.prompts.orEmpty()
        } finally {
            inFlightAssistantIds.remove(assistantId)
        }
    }

    private suspend fun generateDailyPresets(
        assistant: Assistant,
        settings: Settings,
        providerManager: ProviderManager,
        secretKeyManager: SecretKeyManager,
        memorySummaryMarkdown: String,
        recentChatContext: String,
    ): List<StarterPromptPreset> {
        val candidateIds = listOfNotNull(
            assistant.backgroundModelId,
            settings.backgroundModelId,
            assistant.chatModelId,
            settings.chatModelId,
        )
        var resolvedPair: Pair<me.rerere.ai.provider.Model, ProviderSetting>? = null
        for (candidateId in candidateIds) {
            val model = settings.findModelById(candidateId) ?: continue
            val rawProv = model.findProvider(settings.providers) ?: continue
            if (!rawProv.enabled) continue
            val populated = secretKeyManager.populateProviderSecrets(rawProv)
            resolvedPair = model to populated
            break
        }
        val (model, provider) = resolvedPair ?: return emptyList()
        val handler = providerManager.getProviderByType(provider)

        // Reuse the exact same parameter construction and streaming engine as MemorySummaryService
        val baseParams = settings.buildSummarizerGenerationParams(
            model = model,
            temperature = assistant.temperature ?: 0.7f,
            maxTokens = assistant.maxTokens,
        )
        val params = baseParams.copy(
            temperature = assistant.temperature,
            topP = assistant.topP,
            maxTokens = assistant.maxTokens,
            thinkingBudget = assistant.memorySummaryThinkingBudget ?: baseParams.thinkingBudget,
            customHeaders = assistant.customHeaders + model.customHeaders,
            customBody = assistant.customBodies + model.customBodies,
        )

        val assistantName = assistant.name.ifBlank { "Assistant" }
        val personaExcerpt = assistant.systemPrompt.trim().take(1800)

        val systemPrompt = buildString {
            appendLine("You generate personalized daily starter prompt presets for a chat assistant.")
            appendLine("Respond ONLY with a valid JSON array matching the requested schema—no prose, no markdown fences.")
        }

        val userPrompt = buildString {
            appendLine("Generate exactly 25 short, diverse, personality-matched starter prompt presets for new chats with \"$assistantName\".")
            if (personaExcerpt.isNotBlank()) {
                appendLine()
                appendLine("Assistant persona / instructions:")
                appendLine(personaExcerpt)
            }
            if (memorySummaryMarkdown.isNotBlank()) {
                appendLine()
                appendLine("Memory summary baseline:")
                appendLine(memorySummaryMarkdown.take(2400))
            }
            if (recentChatContext.isNotBlank()) {
                appendLine()
                appendLine("Recent chats (title + latest excerpts):")
                appendLine(recentChatContext.take(1800))
            }
            appendLine()
            appendLine("Rules:")
            appendLine("- Match $assistantName's tone, personality, memories, and recent conversations.")
            appendLine("- Keep presets varied across casual chat, creative ideas, coding/building, brainstorming, writing, learning, image ideas, music/movies, and playful follow-ups.")
            appendLine("- Each \"title\" MUST be strictly 2 to 3 words maximum (e.g. \"Code Fix\", \"Late Talk\", \"Image Idea\", \"Song Pick\").")
            appendLine("- Each \"prompt\" must be a concise ready-to-send message written from the user to $assistantName.")
            appendLine("- Allowed \"icon\" values: ${allowedIcons.joinToString(", ")}.")
            appendLine("- JSON format: [{\"title\":\"...\",\"prompt\":\"...\",\"icon\":\"sparkle\"}]")
        }

        val responseBuilder = StringBuilder()
        handler.streamText(
            providerSetting = provider,
            messages = listOf(
                UIMessage.system(systemPrompt),
                UIMessage.user(userPrompt),
            ),
            params = params,
        ).collect { chunk ->
            chunk.choices.firstOrNull()?.delta?.parts?.forEach { part ->
                if (part is UIMessagePart.Text) {
                    responseBuilder.append(part.text)
                }
            }
        }

        val rawText = responseBuilder.toString()
        if (rawText.isBlank()) return emptyList()

        val payload = extractJsonPayload(rawText).trim()
        val arrayStart = payload.indexOf('[')
        val arrayEnd = payload.lastIndexOf(']')
        if (arrayStart == -1 || arrayEnd <= arrayStart) return emptyList()

        val jsonArray = JSONArray(payload.substring(arrayStart, arrayEnd + 1))
        val parsed = mutableListOf<StarterPromptPreset>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(3)
                .joinToString(" ")
            val prompt = obj.optString("prompt").trim()
            val icon = obj.optString("icon", "sparkle").trim().lowercase()
            if (title.isNotBlank() && prompt.isNotBlank()) {
                parsed.add(
                    StarterPromptPreset(
                        title = title,
                        prompt = prompt,
                        iconKey = if (icon in allowedIcons) icon else "sparkle",
                    )
                )
            }
        }
        return parsed.distinctBy { it.title.lowercase() }.take(25)
    }
}
