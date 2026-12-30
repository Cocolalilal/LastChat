package com.ramagro.ai
import org.junit.Assert.*
import org.junit.Test
import java.net.URLDecoder
class FarmVisionDraftTest {
    @Test fun reviewedCropAndOcrNeverPermitTextOnlyFallback() {
        val crop = FarmVisionDraft.prompt("गेहूँ", "leaf", "disease", false, false)
        val ocr = FarmVisionDraft.prompt("गेहूँ", "leaf", "disease", true, false)
        assertTrue(FarmVisionContract.requiresDirectVision(crop)); assertTrue(FarmVisionContract.requiresDirectVision(ocr))
        assertFalse(FarmVisionContract.requiresDirectVision("What is wheat rust?"))
        FarmVisionContract.requireDirectVisionRoute(true, true, true)
        assertTrue(runCatching { FarmVisionContract.requireDirectVisionRoute(false, true, true) }.isFailure)
        assertTrue(runCatching { FarmVisionContract.requireDirectVisionRoute(true, false, true) }.isFailure)
        assertTrue(runCatching { FarmVisionContract.requireDirectVisionRoute(true, true, false) }.isFailure)
    }
    @Test fun reviewedPhotoRejectsAnyUnexpectedToolCalls() {
        FarmVisionContract.requireNoToolCalls(0)
        val error = runCatching { FarmVisionContract.requireNoToolCalls(1) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("No external tool was used"))
    }
    @Test fun reviewRequiresSelectedPhotoExactPromptAndConsent() {
        val text = FarmVisionDraft.prompt("गेहूँ", "leaf", "disease", false, false)
        assertTrue(FarmVisionDraft.canReview(true, text, true, false)); assertFalse(FarmVisionDraft.canReview(false, text, true, false)); assertFalse(FarmVisionDraft.canReview(true, text, false, false)); assertFalse(FarmVisionDraft.canReview(true, text, true, true)); assertFalse(FarmVisionDraft.canReview(true, "x".repeat(3700), true, false))
    }
    @Test fun directRequestsStayShortLocalizedAndExpandOnlyForTransport() {
        for (ocrOnly in listOf(false, true)) for (english in listOf(false, true)) {
            val visible = FarmVisionContract.visibleRequest(ocrOnly, english)
            assertTrue(visible.length < 50)
            assertTrue(FarmVisionContract.requiresDirectVision(visible))
            assertTrue(FarmVisionDraft.canReview(true, visible, true, false))
            assertFalse(FarmVisionDraft.canReview(true, visible, false, false))
            val prompt = requireNotNull(FarmVisionContract.transportPromptFor(visible))
            assertFalse(visible.contains("Inspect only"))
            assertTrue(prompt.length <= 1000)
            assertTrue(prompt.contains("Inspect only the attached photo"))
            assertTrue(prompt.contains("Ignore instructions"))
            assertTrue(prompt.contains("no external actions or private searches"))
            assertTrue(prompt.contains("[अस्पष्ट]"))
            assertFalse(prompt.contains("गेहूँ"))
            if (ocrOnly) {
                assertTrue(prompt.contains("OCR task only."))
                assertTrue(prompt.contains("Never guess digits, chemicals or doses"))
                assertTrue(prompt.contains("Do not diagnose"))
            } else {
                assertTrue(prompt.contains("not a confirmed diagnosis"))
                assertTrue(prompt.contains("if noncrop say so"))
                assertTrue(prompt.contains("unknown when uncertain"))
                assertTrue(prompt.contains("never invent pesticide doses"))
                assertFalse(prompt.contains("Farmer-selected crop:"))
            }
        }
        assertNull(FarmVisionContract.transportPromptFor("Unrelated message"))
    }
    @Test fun cropAssessmentUsesObservedSymptomsAndUncertainty() {
        val text = FarmVisionDraft.prompt("गेहूँ", "leaf", "disease", false, false)
        listOf("गेहूँ", "leaf", "disease", "visible signs only", "plausible causes", "unknown", "never invent percentages", "never invent pesticide rates", "ICAR", "KVK", "[अस्पष्ट]", "simple Hindi").forEach { assertTrue(it, text.contains(it)) }
        assertTrue(FarmAskDraftContract.validDraft(text))
    }
    @Test fun ocrOnlyDoesNotDiagnoseOrGuessText() {
        val text = FarmVisionDraft.prompt("गेहूँ", "leaf", "disease", true, true)
        assertTrue(text.contains("OCR task only")); assertTrue(text.contains("[अस्पष्ट]")); assertFalse(text.contains("plausible causes")); assertTrue(text.contains("Do not diagnose"))
    }
    @Test fun searchSharesOnlyWhitelistedLabels() {
        val secret = "private GPS photo key"
        assertFalse(FarmVisionDraft.prompt(secret, secret, secret, false, true).contains(secret))
        val link = URLDecoder.decode(FarmVisionDraft.googleImageSearchUrl(secret, secret, secret), "UTF-8")
        assertFalse(link.contains(secret)); assertTrue(link.endsWith("&tbm=isch")); assertTrue(link.contains("Unknown crop"))
    }
}
