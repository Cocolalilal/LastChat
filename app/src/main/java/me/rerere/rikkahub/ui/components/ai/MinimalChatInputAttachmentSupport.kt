package me.rerere.rikkahub.ui.components.ai

import android.content.Context
import android.net.Uri
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.utils.getFileNameFromUri
import me.rerere.rikkahub.data.repository.ChatAttachmentManager

private const val PDF_MIME_TYPE = "application/pdf"

internal data class ImportedPickerFiles(
    val imageUris: List<Uri>,
    val documents: List<UIMessagePart.Document>,
    val unsupportedFileNames: List<String>,
    val failedFileNames: List<String>,
)

private data class PendingDocumentImport(
    val sourceUri: Uri,
    val fileName: String,
    val mimeType: String,
)

internal suspend fun Context.prepareImportedPickerFiles(
    selectedUris: List<Uri>,
    isWorkspaceEnabled: Boolean,
): ImportedPickerFiles {
    val imageUris = mutableListOf<Uri>()
    val documentsToImport = mutableListOf<PendingDocumentImport>()
    val unsupportedFileNames = mutableListOf<String>()

    selectedUris.forEach { uri ->
        val mimeType = contentResolver.getType(uri).orEmpty()
        val fileName = getFileNameFromUri(uri) ?: "file"
        val isNativelySupported =
            mimeType.startsWith("image/") ||
                mimeType.startsWith("text/") ||
                mimeType == PDF_MIME_TYPE

        if (!isWorkspaceEnabled && !isNativelySupported) {
            unsupportedFileNames.add(fileName)
            return@forEach
        }

        if (mimeType.startsWith("image/")) {
            imageUris.add(uri)
        } else {
            documentsToImport.add(
                PendingDocumentImport(
                    sourceUri = uri,
                    fileName = fileName,
                    mimeType = mimeType.ifEmpty { "application/octet-stream" }
                )
            )
        }
    }

    val importedImages = mutableListOf<Uri>()
    val importedDocuments = mutableListOf<UIMessagePart.Document>()
    val failedFileNames = mutableListOf<String>()
    // A storage, read-permission or decode error belongs to this file, not the entire picker result.
    suspend fun importOne(uri: Uri, name: String, mime: String? = null): Uri? {
        val result = try {
            ChatAttachmentManager.importChatFile(uri, fileNameHint = name, mimeHint = mime)?.uri
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (result == null) failedFileNames.add(name)
        return result
    }
    for (uri in imageUris) {
        importOne(uri, getFileNameFromUri(uri) ?: "image")?.let(importedImages::add)
    }
    for (document in documentsToImport) {
        val localUri = importOne(document.sourceUri, document.fileName, document.mimeType) ?: continue
        importedDocuments.add(
            UIMessagePart.Document(
                url = localUri.toString(), fileName = document.fileName, mime = document.mimeType,
            )
        )
    }

    return ImportedPickerFiles(
        imageUris = importedImages,
        documents = importedDocuments,
        unsupportedFileNames = unsupportedFileNames,
        failedFileNames = failedFileNames,
    )
}
