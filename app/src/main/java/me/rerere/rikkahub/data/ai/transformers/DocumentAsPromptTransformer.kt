package me.rerere.rikkahub.data.ai.transformers

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart

object DocumentAsPromptTransformer : InputMessageTransformer {
    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> {
        return withContext(Dispatchers.IO) {
            val parser = AndroidDocumentPromptParser()
            messages.map { message ->
                message.copy(
                    parts = message.parts.toMutableList().apply {
                        // Change only the outgoing model input; never mutate persisted attachment records.
                        replaceAll { part ->
                            if (part is UIMessagePart.Document &&
                                isPdfAttachment(part.fileName, part.mime)) {
                                UIMessagePart.Text(litePdfUnsupportedNotice(part.fileName))
                            } else if (part is UIMessagePart.Audio ||
                                (part is UIMessagePart.Document && part.mime.trim().startsWith("audio/", ignoreCase = true))) {
                                // Legacy attachments stay stored, but no audio bytes/URLs enter the model prompt.
                                UIMessagePart.Text("[Audio attachment preserved locally. Voice and audio processing are unavailable in LastChat Lite.]")
                            } else {
                                part
                            }
                        }
                        val documents = filterIsInstance<UIMessagePart.Document>()
                        if (documents.isNotEmpty()) {
                            documents.forEach { document ->
                                // Storage and model input are different: never expand a large local file
                                // into one prompt or run full-document OCR just because it was attached.
                                val localSource = runCatching { java.io.File(java.net.URI(document.url)) }.getOrNull()
                                if (localSource != null && localSource.isFile && localSource.length() > MAX_TEXT_FILE_SIZE_BYTES) {
                                    add(0, UIMessagePart.Text(
                                        "Attachment stored locally: ${document.fileName}. Its contents were not sent to the model; select a smaller excerpt or page range."
                                    ))
                                    return@forEach
                                }
                                val prompt = when (document.mime) {
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> parser.parseDocx(document.url)
                                        .let { buildTextDocumentPrompt(document.fileName, it) }

                                    else -> {
                                        if (isSupportedTextDocument(document.url, document.fileName, document.mime)) {
                                            buildTextDocumentPrompt(document.fileName, parser.readText(document.url))
                                        } else {
                                            null
                                        }
                                    }
                                }
                                if (prompt != null) {
                                    add(0, UIMessagePart.Text(prompt))
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    private fun buildTextDocumentPrompt(fileName: String, content: String): String {
        return """
            ## user sent a file: $fileName
            <content>
            ```
            $content
            ```
            </content>
        """.trimIndent()
    }
}
