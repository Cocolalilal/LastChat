package me.rerere.document

import com.artifex.mupdf.fitz.ColorSpace
import com.artifex.mupdf.fitz.Matrix
import com.artifex.mupdf.fitz.PDFDocument
import java.io.File

data class PdfPageContent(
    val pageNumber: Int,
    val text: String,
)

object PdfParser {
    private const val DEFAULT_RENDER_DPI = 150

    fun parserPdf(file: File): String {
        return extractPages(file).joinToString(separator = "") { page ->
            buildString {
                append("---")
                append("Page ${page.pageNumber}:\n")
                append(page.text)
                appendLine()
            }
        }
    }

    fun extractPages(file: File): List<PdfPageContent> {
        val document = PDFDocument.openDocument(file.absolutePath).asPDF()
        return try {
            val pages = document.countPages()
            // A PDF's compressed size is not a bound on extraction or per-page OCR work.
            require(pages in 0..120) { "PDF is stored locally. Select a section of at most 120 pages to send." }
            var characters = 0L
            buildList(capacity = pages) {
                for (pageIndex in 0 until pages) {
                    val page = document.loadPage(pageIndex)
                    try {
                        val structuredText = page.toStructuredText()
                        try {
                            val text = structuredText.asText()
                            characters += text.length
                            require(characters <= 2_000_000L) { "PDF text is too large. Select an excerpt to send." }
                            add(
                                PdfPageContent(
                                    pageNumber = pageIndex + 1,
                                    text = text
                                )
                            )
                        } finally {
                            structuredText.destroy()
                        }
                    } finally {
                        page.destroy()
                    }
                }
            }
        } finally {
            document.destroy()
        }
    }

    fun renderPageAsPng(
        file: File,
        pageIndex: Int,
        outputFile: File,
        dpi: Int = DEFAULT_RENDER_DPI,
    ): File {
        outputFile.parentFile?.mkdirs()

        val document = PDFDocument.openDocument(file.absolutePath).asPDF()
        return try {
            val page = document.loadPage(pageIndex)
            try {
                val scale = dpi / 72f
                val pixmap = page.toPixmap(
                    Matrix.Scale(scale, scale),
                    ColorSpace.DeviceRGB,
                    false
                )
                try {
                    pixmap.saveAsPNG(outputFile.absolutePath)
                } finally {
                    pixmap.destroy()
                }
            } finally {
                page.destroy()
            }
            outputFile
        } finally {
            document.destroy()
        }
    }
}
