package com.ramagro.ai

import org.junit.Test
import org.junit.Assert.*

class FarmDestinationsTest {
    @Test fun nativeDirectoryIncludesAllRoutesNotJustMenuMocks() {
        assertEquals(20, FarmDestinations.pages.size)
        assertFalse(FarmDestinations.pages.any { it in setOf("bazaar", "dealers") })
        assertTrue(FarmDestinations.pages.containsAll(listOf("home","scanner","services","report","reports","profile")))
    }
    @Test fun restoreNeverOpensUnknownRoutesOrRemovesExitHome() {
        assertEquals(listOf("home","reports","report"), FarmDestinations.restore(listOf("unused","home","reports","report")))
        assertEquals(listOf("home"), FarmDestinations.restore(emptyList()))
        assertEquals(64, FarmDestinations.restore(List(120){"farms"}).size)
    }
}
