package me.rerere.rikkahub.data.ai.transformers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentAsPromptTransformerTest {
    @Test
    fun `PDF detection catches MIME aliases and misleading MIME for file name`() {
        assertTrue(isPdfAttachment("invoice.PDF", "image/jpeg"))
        assertTrue(isPdfAttachment("unknown", " Application/PDF; charset=UTF-8"))
        assertFalse(isPdfAttachment("crop.jpg", "image/jpeg"))
        assertFalse(isPdfAttachment("label.txt", "text/plain"))
    }

    @Test
    fun `PDF notice explicitly prevents inference and preserves title`() {
        val notice = litePdfUnsupportedNotice("report.pdf")
        assertTrue(notice.contains("report.pdf"))
        assertTrue(notice.contains("contents have not been read or sent"))
        assertTrue(notice.contains("Do not infer PDF contents"))
        assertTrue(notice.contains("page images/text"))
    }

    @Test
    fun `PDF cannot be accidentally treated as a text file`() {
        val file = kotlin.io.path.createTempFile(suffix = ".pdf").toFile()
        try {
            file.writeText("%PDF-1.7 test file")
            assertFalse(isSupportedTextDocument(file.toURI().toString(), "report.pdf", "text/plain"))
            assertTrue(file.exists())
        } finally {
            file.delete()
        }
    }

    @Test
    fun `isArchiveOrBinaryFile correctly identifies archives and binary formats`() {
        assertTrue(isArchiveOrBinaryFile("archive.zip", "application/zip"))
        assertTrue(isArchiveOrBinaryFile("data.tar.gz", "application/gzip"))
        assertTrue(isArchiveOrBinaryFile("app.apk", "application/vnd.android.package-archive"))
        assertTrue(isArchiveOrBinaryFile("binary.bin", "application/octet-stream"))
        
        assertFalse(isArchiveOrBinaryFile("document.txt", "text/plain"))
        assertFalse(isArchiveOrBinaryFile("code.kt", "text/x-kotlin"))
        assertFalse(isArchiveOrBinaryFile("config.json", "application/json"))
    }
}
