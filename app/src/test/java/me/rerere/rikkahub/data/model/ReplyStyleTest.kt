package me.rerere.rikkahub.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplyStyleTest {
    @Test fun modelDefaultIsAByteForByteOptOutEvenForWhitespaceOrCode() {
        listOf("", "  ", "\n{\"key\": 1}\n", "Use {{char}}; keep `code` as entered.").forEach {
            assertEquals(it, ReplyStyle.MODEL_DEFAULT.applyTo(it))
        }
    }

    @Test fun defaultAdaptsToTheQuestionRatherThanAlwaysGeneratingSections() {
        val prompt = ReplyStyle.ADAPTIVE.applyTo("")
        assertTrue(prompt.contains("simple questions"))
        assertTrue(prompt.contains("only when helpful"))
        assertTrue(prompt.contains("Markdown"))
        assertFalse(prompt.contains("ChatGPT"))
    }

    @Test fun guidanceNeverReplacesThePersonaAndHonorsExplicitOutputContracts() {
        val persona = "Speak Hindi as Mira. When asked for JSON, return only valid JSON."
        ReplyStyle.entries.filterNot { it == ReplyStyle.MODEL_DEFAULT }.forEach { style ->
            val guided = style.applyTo(persona)
            assertTrue(guided.startsWith(persona + "\n\n"))
            assertTrue(guided.contains("requested format"))
            assertTrue(guided.contains("raw JSON, plain text or code only"))
            assertEquals(guided, style.applyTo(persona)) // repeated sends rebuild from the same saved prompt
        }
    }

    @Test fun conciseAndDetailedSendMeaningfullyDifferentGuidance() {
        val concise = ReplyStyle.CONCISE.applyTo("")
        val detailed = ReplyStyle.DETAILED.applyTo("")
        assertNotEquals(concise, detailed)
        assertTrue(concise.contains("few short sentences"))
        assertTrue(detailed.contains("examples"))
    }
    @Test fun mobileFormattingUsesCompactTablesAndRealSourceLinks() {
        val prompt = ReplyStyle.ADAPTIVE.applyTo("")
        assertTrue(prompt.contains("short descriptive headings"))
        assertTrue(prompt.contains("two compact columns"))
        assertTrue(prompt.contains("Prefer bullets over long prose"))
        assertTrue(prompt.contains("never invent a source or a link"))
    }

}
