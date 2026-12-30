package com.ramagro.ai.ui.screens

import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.*

class FarmCalendarLogicTest {
    @Test fun realSowingDatesOnly() {
        assertEquals(LocalDate.of(2026, 12, 5), savedSowingDate("2026-12-05"))
        assertEquals(LocalDate.of(2026, 12, 5), savedSowingDate("5/12/2026"))
        assertNull(savedSowingDate("2026-02-30"))
        assertNull(savedSowingDate(""))
    }
    @Test fun cropAgeDoesNotFabricateFutureAge() {
        val today = LocalDate.of(2026, 12, 30)
        assertEquals(25L, cropAge(today.minusDays(25), today))
        assertNull(cropAge(today.plusDays(1), today))
    }
    @Test fun monthGridOnlyContainsRealDatesAndMondayFirst() {
        val feb = monthGrid(java.time.YearMonth.of(2024, 2))
        assertEquals(0, feb.size % 7)
        assertEquals(3, feb.indexOf(LocalDate.of(2024, 2, 1)))
        assertEquals(29, feb.filterNotNull().size)
        assertEquals(LocalDate.of(2024, 2, 29), feb.filterNotNull().last())
        assertEquals(28, monthGrid(java.time.YearMonth.of(2026, 2)).filterNotNull().size)
    }
}
