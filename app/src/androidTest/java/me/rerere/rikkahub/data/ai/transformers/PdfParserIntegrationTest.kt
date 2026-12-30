package me.rerere.rikkahub.data.ai.transformers

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PdfParserIntegrationTest {
    @Test
    fun liteKeepsExistingPdfWithoutParsingIt() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "lite-test-existing.pdf")
        val content = "%PDF-1.7 synthetic fixture"
        file.writeText(content)
        try {
            assertTrue(isPdfAttachment(file.name, "application/octet-stream"))
            assertFalse(isSupportedTextDocument(file.toURI().toString(), file.name, "text/plain"))
            assertTrue(litePdfUnsupportedNotice(file.name).contains("not available"))
            assertTrue(file.readText() == content)
        } finally {
            file.delete()
        }
    }
}
