package me.rerere.rikkahub.ui.pages.imggen

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import me.rerere.ai.provider.ImageGenerationMethod
import me.rerere.ai.provider.ImageGenerationParams
import me.rerere.ai.provider.Modality
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.ImageAspectRatio
import me.rerere.ai.ui.ImageGenerationItem
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.db.entity.GenMediaEntity
import me.rerere.rikkahub.data.repository.GenMediaRepository
import me.rerere.rikkahub.utils.createImageFileFromBase64
import me.rerere.rikkahub.utils.getImagesDir
import java.io.File
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@Serializable
data class GeneratedImage(
    val id: Int,
    val prompt: String,
    val filePath: String,
    val timestamp: Long,
    val model: String
)

enum class BatchStatus {
    Generating,
    Completed,
    Failed
}

data class GenerationBatch(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val aspectRatio: ImageAspectRatio,
    val count: Int,
    val sourceImageUri: Uri? = null,
    val status: BatchStatus = BatchStatus.Generating,
    val images: List<GeneratedImage> = emptyList(),
    val error: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

private fun GenMediaEntity.toGeneratedImage(context: Application): GeneratedImage {
    val imagesDir = context.getImagesDir()
    val fullPath = File(imagesDir, this.path.removePrefix("images/")).absolutePath

    return GeneratedImage(
        id = this.id,
        prompt = this.prompt,
        filePath = fullPath,
        timestamp = this.createAt,
        model = this.modelId
    )
}

class ImgGenVM(
    context: Application,
    val settingsStore: SettingsStore,
    val providerManager: ProviderManager,
    val genMediaRepository: GenMediaRepository,
) : AndroidViewModel(context) {
    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt

    private val _numberOfImages = MutableStateFlow(1)
    val numberOfImages: StateFlow<Int> = _numberOfImages

    private val _aspectRatio = MutableStateFlow(ImageAspectRatio.SQUARE)
    val aspectRatio: StateFlow<ImageAspectRatio> = _aspectRatio

    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri: StateFlow<Uri?> = _selectedImageUri

    private val _sessionBatches = MutableStateFlow<List<GenerationBatch>>(emptyList())
    val sessionBatches: StateFlow<List<GenerationBatch>> = _sessionBatches

    private val activeJobs = mutableMapOf<String, Job>()

    val isGenerating: StateFlow<Boolean> = _sessionBatches
        .map { batches -> batches.any { it.status == BatchStatus.Generating } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val activeBatchCount: StateFlow<Int> = _sessionBatches
        .map { batches -> batches.count { it.status == BatchStatus.Generating } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _currentGeneratedImages = MutableStateFlow<List<GeneratedImage>>(emptyList())
    val currentGeneratedImages: StateFlow<List<GeneratedImage>> = _currentGeneratedImages

    val pager = Pager(
        config = PagingConfig(pageSize = 20, enablePlaceholders = false),
        pagingSourceFactory = { genMediaRepository.getAllMedia() }
    )
    val generatedImages: Flow<PagingData<GeneratedImage>> = pager.flow
        .map { pagingData ->
            pagingData.map { entity -> entity.toGeneratedImage(getApplication()) }
        }
        .cachedIn(viewModelScope)

    fun updatePrompt(prompt: String) {
        _prompt.value = prompt
    }

    fun updateNumberOfImages(count: Int) {
        _numberOfImages.value = count.coerceIn(1, 4)
    }

    fun updateAspectRatio(aspectRatio: ImageAspectRatio) {
        _aspectRatio.value = aspectRatio
    }

    fun setSelectedImage(uri: Uri?) {
        _selectedImageUri.value = uri
    }

    fun clearSelectedImage() {
        _selectedImageUri.value = null
    }

    fun clearError() {
        _error.value = null
    }

    /**
     * Launches a new generation batch without cancelling any in-flight batches.
     */
    fun generateImage() {
        val currentPrompt = _prompt.value.trim()
        if (currentPrompt.isBlank()) return

        val batch = GenerationBatch(
            prompt = currentPrompt,
            aspectRatio = _aspectRatio.value,
            count = _numberOfImages.value,
            sourceImageUri = _selectedImageUri.value,
        )

        // Prepend newest batch so users immediately see the live morphing card
        _sessionBatches.update { listOf(batch) + it }
        launchBatch(batch)
    }

    fun retryBatch(batchId: String) {
        val existing = _sessionBatches.value.find { it.id == batchId } ?: return
        val restarted = existing.copy(
            status = BatchStatus.Generating,
            images = emptyList(),
            error = null,
            createdAt = System.currentTimeMillis()
        )
        _sessionBatches.update { list ->
            list.map { if (it.id == batchId) restarted else it }
        }
        launchBatch(restarted)
    }

    fun dismissBatch(batchId: String) {
        cancelBatch(batchId)
        _sessionBatches.update { list -> list.filterNot { it.id == batchId } }
    }

    fun cancelBatch(batchId: String) {
        activeJobs.remove(batchId)?.cancel()
        _sessionBatches.update { list ->
            list.filterNot { it.id == batchId && it.status == BatchStatus.Generating }
        }
    }

    fun cancelGeneration() {
        activeJobs.values.toList().forEach { it.cancel() }
        activeJobs.clear()
        _sessionBatches.update { list ->
            list.filterNot { it.status == BatchStatus.Generating }
        }
    }

    private fun launchBatch(batch: GenerationBatch) {
        val job = viewModelScope.launch {
            try {
                val settings = settingsStore.settingsFlow.first()
                val model = settings.findModelById(settings.imageGenerationModelId)
                    ?: throw IllegalStateException("No model selected")

                val provider = model.findProvider(settings.providers)
                    ?: throw IllegalStateException("Provider not found")

                val providerSetting = settings.providers.find { it.id == provider.id }
                    ?: throw IllegalStateException("Provider setting not found")

                val method = model.imageGenerationMethod ?: ImageGenerationMethod.DIFFUSION

                val items = when (method) {
                    ImageGenerationMethod.MULTIMODAL -> {
                        generateImageViaChat(
                            model = model,
                            providerSetting = providerSetting,
                            provider = provider,
                            prompt = batch.prompt,
                            aspectRatio = batch.aspectRatio,
                            count = batch.count,
                            sourceImageUri = batch.sourceImageUri,
                        )
                    }

                    ImageGenerationMethod.DIFFUSION -> {
                        val targetProvider = providerManager.getProviderByType(provider)
                        val params = ImageGenerationParams(
                            model = model,
                            prompt = batch.prompt,
                            numOfImages = 1,
                            aspectRatio = batch.aspectRatio,
                            customHeaders = model.customHeaders,
                            customBody = model.customBodies
                        )
                        coroutineScope {
                            (0 until batch.count).map {
                                async {
                                    targetProvider.generateImage(providerSetting, params).items
                                }
                            }.awaitAll().flatten()
                        }
                    }
                }

                val newImages = items.take(batch.count).mapIndexed { index, item ->
                    val imageFile = saveImageToStorage(
                        item = item,
                        prompt = batch.prompt,
                        modelName = model.displayName,
                        index = index
                    )
                    GeneratedImage(
                        id = 0,
                        prompt = batch.prompt,
                        filePath = imageFile.absolutePath,
                        timestamp = System.currentTimeMillis(),
                        model = model.displayName
                    )
                }

                _currentGeneratedImages.value = newImages
                _sessionBatches.update { list ->
                    list.map {
                        if (it.id == batch.id) {
                            it.copy(
                                status = BatchStatus.Completed,
                                images = newImages,
                                error = null
                            )
                        } else {
                            it
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) return@launch
                Log.e(TAG, "Failed to generate image batch ${batch.id}", e)
                val msg = e.message ?: "Unknown error occurred"
                _error.value = msg
                _sessionBatches.update { list ->
                    list.map {
                        if (it.id == batch.id) {
                            it.copy(
                                status = BatchStatus.Failed,
                                error = msg
                            )
                        } else {
                            it
                        }
                    }
                }
            } finally {
                activeJobs.remove(batch.id)
            }
        }
        activeJobs[batch.id] = job
    }

    /**
     * Generate image(s) via chat/text generation API for multimodal models.
     * Supports 1–4 variations by running parallel calls when a single call returns fewer than [count].
     */
    private suspend fun generateImageViaChat(
        model: Model,
        providerSetting: ProviderSetting,
        provider: ProviderSetting,
        prompt: String,
        aspectRatio: ImageAspectRatio,
        count: Int,
        sourceImageUri: Uri?,
    ): List<ImageGenerationItem> {
        val modelWithImageOutput = model.copy(
            outputModalities = model.outputModalities + Modality.IMAGE
        )

        val params = TextGenerationParams(
            model = modelWithImageOutput,
            temperature = null,
            topP = null,
            maxTokens = null,
            tools = emptyList(),
            thinkingBudget = null,
            customHeaders = model.customHeaders,
            customBody = model.customBodies
        )

        val effectivePrompt = when (aspectRatio) {
            ImageAspectRatio.LANDSCAPE -> "$prompt (16:9 landscape aspect ratio)"
            ImageAspectRatio.PORTRAIT -> "$prompt (9:16 portrait aspect ratio)"
            ImageAspectRatio.SQUARE -> prompt
        }

        val referenceImagePart = sourceImageUri?.let { uri ->
            try {
                val contentResolver = getApplication<Application>().contentResolver
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    val base64 = base64Encode(bytes)
                    val mimeType = contentResolver.getType(uri) ?: "image/jpeg"
                    UIMessagePart.Image(url = "data:$mimeType;base64,$base64")
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read selected image", e)
                null
            }
        }

        val baseParts = buildList {
            if (referenceImagePart != null) add(referenceImagePart)
            add(UIMessagePart.Text(effectivePrompt))
        }

        val messages = listOf(
            UIMessage(
                role = me.rerere.ai.core.MessageRole.USER,
                parts = baseParts
            )
        )

        val targetProvider = providerManager.getProviderByType(provider)
        val targetCount = count.coerceIn(1, 4)

        val collected = coroutineScope {
            (0 until targetCount).map {
                async {
                    val result = targetProvider.generateText(providerSetting, messages, params)
                    result.choices.flatMap { choice ->
                        choice.message?.parts.orEmpty()
                            .filterIsInstance<UIMessagePart.Image>()
                            .map { part ->
                                ImageGenerationItem(
                                    data = part.url,
                                    mimeType = "image/png"
                                )
                            }
                    }
                }
            }.awaitAll().flatten()
        }

        if (collected.isEmpty()) {
            throw IllegalStateException("No images generated. The model may not support image output or the prompt was rejected.")
        }

        return collected.take(targetCount)
    }

    private suspend fun saveImageToStorage(
        item: ImageGenerationItem,
        prompt: String,
        modelName: String,
        index: Int
    ): File {
        val context = getApplication<Application>()
        val imagesDir = context.getImagesDir()

        val timestamp = System.currentTimeMillis()
        val filename = "${timestamp}_${modelName}_$index.png"
        val imageFile = File(imagesDir, filename)

        val createdFile = context.createImageFileFromBase64(item.data, imageFile.absolutePath)

        val relativePath = "images/${imageFile.name}"
        val entity = GenMediaEntity(
            path = relativePath,
            modelId = modelName,
            prompt = prompt,
            createAt = timestamp,
            assistantId = settingsStore.settingsFlow.value.assistantId.toString(),
        )
        genMediaRepository.insertMedia(entity)

        return createdFile
    }

    fun deleteImage(image: GeneratedImage) {
        viewModelScope.launch {
            try {
                genMediaRepository.deleteMedia(image.id)
                val file = File(image.filePath)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete image", e)
                _error.value = "Failed to delete image"
            }
        }
    }

    companion object {
        private const val TAG = "ImgGenVM"
    }
}

@OptIn(ExperimentalEncodingApi::class)
private fun base64Encode(bytes: ByteArray): String = Base64.encode(bytes)
