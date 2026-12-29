package com.ramagro.ai

import org.junit.Test
import org.junit.Assert.*

class FarmDestinationsTest {
    @Test fun nativeDirectoryIncludesAllRoutesNotJustMenuMocks() {
        assertEquals(22, FarmDestinations.pages.size)
        assertTrue(FarmDestinations.pages.containsAll(listOf("home","scanner","services","report","reports","profile")))
    }
    @Test fun restoreNeverOpensUnknownRoutesOrRemovesExitHome() {
        assertEquals(listOf("home","reports","report"), FarmDestinations.restore(listOf("unused","home","reports","report")))
        assertEquals(listOf("home"), FarmDestinations.restore(emptyList()))
        assertEquals(64, FarmDestinations.restore(List(120){"farms"}).size)
    }
}
