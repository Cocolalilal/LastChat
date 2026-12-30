package me.rerere.rikkahub.data.ai.transformers

import androidx.core.net.toFile
import androidx.core.net.toUri
import me.rerere.document.DocxParser

internal class AndroidDocumentPromptParser {
    fun parseDocx(documentUrl: String): String {
        return DocxParser.parse(documentUrl.toUri().toFile())
    }

    fun readText(documentUrl: String): String {
        return documentUrl.toUri().toFile().readText()
    }
}
