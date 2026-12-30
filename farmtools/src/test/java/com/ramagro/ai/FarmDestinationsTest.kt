package com.ramagro.ai

import org.junit.Test
import org.junit.Assert.*

class FarmDestinationsTest {
    @Test fun homeQuickActionsUseOnlyExistingNativeRoutes() {
        assertEquals("scanner", FarmEntry.parse("CropObservation").route)
        assertEquals("map", FarmEntry.parse("FieldMap").route)
        assertEquals(FarmEntry.Home, FarmEntry.parse("unknown"))
        assertEquals(FarmEntry.Home, FarmEntry.parse(null))
        assertTrue(FarmEntry.entries.all { it.route in FarmDestinations.pages })
    }
    @Test fun farmHomeHasTenDifferentToolDestinations() {
        val tools = listOf(FarmEntry.FieldMap, FarmEntry.CropCalendar, FarmEntry.RainIrrigation,
            FarmEntry.Fertilizer, FarmEntry.SeedWater, FarmEntry.PestObservation,
            FarmEntry.FarmDiary, FarmEntry.GovtSchemes, FarmEntry.CropAdvice, FarmEntry.SavedRecords)
        assertEquals(10, tools.map { it.route }.distinct().size)
        assertTrue(tools.all { it.route in FarmDestinations.pages })
        assertFalse(tools.any { it.route == FarmEntry.CropObservation.route })
    }
    @Test fun nativeDirectoryIncludesAllRoutesNotJustMenuMocks() {
        assertEquals(22, FarmDestinations.pages.size)
        assertFalse(FarmDestinations.pages.any { it in setOf("bazaar", "dealers") })
        assertTrue(FarmDestinations.pages.containsAll(listOf("home","scanner","services","report","reports","profile")))
    }
    @Test fun restoreNeverOpensUnknownRoutesOrRemovesExitHome() {
        assertEquals(listOf("home","reports","report"), FarmDestinations.restore(listOf("unused","home","reports","report")))
        assertEquals(listOf("home"), FarmDestinations.restore(emptyList()))
        assertEquals(64, FarmDestinations.restore(List(120){"farms"}).size)
    }
    @Test fun directHostCardsReturnToHostWhileNestedPagesAndFarmDirectoryKeepBackHistory() {
        assertEquals(FarmBackAction.ExitHost, FarmDestinations.backAction(listOf("home", "calendar"), true))
        assertEquals(FarmBackAction.ExitHost, FarmDestinations.backAction(listOf("home", "diary"), true))
        assertEquals(FarmBackAction.Pop, FarmDestinations.backAction(listOf("home", "calendar", "farms"), true))
        assertEquals(FarmBackAction.Pop, FarmDestinations.backAction(listOf("home", "calendar"), false))
        assertEquals(FarmBackAction.Home, FarmDestinations.backAction(listOf("home"), false))
    }

}
