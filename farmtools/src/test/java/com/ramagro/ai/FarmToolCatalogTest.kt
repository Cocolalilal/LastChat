package com.ramagro.ai

import com.ramagro.ai.ui.screens.FarmToolCatalog
import com.ramagro.ai.ui.screens.FarmToolGroup
import com.ramagro.ai.ui.screens.localInitial
import org.junit.Assert.*
import org.junit.Test

class FarmToolCatalogTest {
    @Test fun workingRoutesAreUniqueAndRetiredExamplesNotDiscoverable() {
        val routes = FarmToolCatalog.items.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        assertEquals(setOf("weather", "calendar", "diary", "scanner", "radar", "map", "farms", "reports", "community",
            "calculator", "graincalc", "token", "natural", "agrigpt", "schemes", "articles",
            "notifications", "profile"), routes.toSet())
        assertFalse(routes.contains("bazaar"))
        assertFalse(routes.contains("dealers"))
    }

    @Test fun directoryHasRealBilingualLabelsAndDescriptions() {
        assertEquals(FarmToolGroup.entries.toSet(), FarmToolCatalog.items.map { it.group }.toSet())
        assertTrue(FarmToolCatalog.items.all { it.title(true).isNotBlank() && it.title(false).isNotBlank() &&
            it.detail(true).isNotBlank() && it.detail(false).isNotBlank() })
    }

    @Test fun searchMatchesHindiAndEnglishAndMultipleTerms() {
        assertTrue(FarmToolCatalog.search("  NPK fertilizer ").any { it.route == "calculator" })
        assertTrue(FarmToolCatalog.search("बीघा पानी").any { it.route == "graincalc" })
        assertTrue(FarmToolCatalog.search("फ़सल अवलोकन").any { it.route == "scanner" })
        assertTrue(FarmToolCatalog.search("QR slip").any { it.route == "token" })
        assertTrue(FarmToolCatalog.search("crop calendar").any { it.route == "calendar" })
        assertTrue(FarmToolCatalog.search("खेती डायरी").any { it.route == "diary" })
    }

    @Test fun emptyAndUnknownSearchDoesNotInventResults() {
        assertTrue(FarmToolCatalog.search("    ").isEmpty())
        assertTrue(FarmToolCatalog.search("unknowntest123").isEmpty())
        assertTrue(FarmToolCatalog.search("mandi").isEmpty())
    }

    @Test fun initialsAreLocalUnicodeAndBlankNamesHaveNeutralInitial() {
        assertEquals("F", localInitial("   ", true))
        assertEquals("क", localInitial("", false))
        assertEquals("R", localInitial(" Rohit ", true))
        assertEquals("🐝", localInitial("🐝 किसान", false))
        assertTrue(localInitial("किसान", false).startsWith("क"))
    }
}
