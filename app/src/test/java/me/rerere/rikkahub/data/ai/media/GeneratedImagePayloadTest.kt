package me.rerere.rikkahub.data.ai.media

import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class GeneratedImagePayloadTest {
    @Test fun filenameOnlyContainsKnownSafeParts() {
        val id = UUID.fromString("00000000-0000-0000-0000-000000000001")
        assertEquals("generated_00000000-0000-0000-0000-000000000001_0.jpg", generatedImageFilename(0, "jpg", id))
        assertTrue(runCatching { generatedImageFilename(0, "../bad", id) }.isFailure)
        assertTrue(runCatching { generatedImageFilename(-1, "png", id) }.isFailure)
        assertNotEquals(generatedImageFilename(0,"png"), generatedImageFilename(0,"png"))
    }
    @Test fun actualEncodingNotAdvertisedMimeOrFilenameDeterminesExtension() {
        assertEquals("png", inspectGeneratedImagePayload("iVBORw0KGgoAAAANSUhE", 256).extension)
        assertEquals("jpg", inspectGeneratedImagePayload("data:image/png;base64,/9j/4AAQSkZJRgAB", 256).extension)
        assertEquals("gif", inspectGeneratedImagePayload("R0lGODlhAQABAAAA", 256).extension)
    }
    @Test fun rejectsRemoteStringArbitraryTextAndOversizedImageBeforeWriting() {
        for (data in listOf("https://example.com/image.png", "not image", "data:text/plain;base64,AAAA",
            "data:image/png;base64,AAAAAAAAAAAA", "iVBORw0KGgoA" + "A".repeat(3000))) {
            assertTrue(runCatching { inspectGeneratedImagePayload(data, 256) }.isFailure)
        }
    }
}
