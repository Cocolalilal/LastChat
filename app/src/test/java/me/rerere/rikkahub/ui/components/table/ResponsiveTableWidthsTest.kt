package me.rerere.rikkahub.ui.components.table

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveTableWidthsTest {
    @Test fun twoLongColumnsFitSmallMessageViewports() {
        for (viewport in listOf(240, 280, 320, 360, 400)) {
            val cap = responsiveTableColumnCap(viewport, 2, 80, 200)
            assertTrue(cap >= 80)
            assertTrue(2 * cap <= viewport)
        }
    }

    @Test fun wideTableKeepsReadableColumnsAndCanScroll() {
        val caps = List(4) { responsiveTableColumnCap(280, 4, 80, 200) }
        assertEquals(listOf(200, 200, 200, 200), caps)
        assertTrue(caps.sum() > 280)
    }

    @Test fun veryNarrowViewportUsesReadableMinimumAndScroll() {
        assertEquals(80, responsiveTableColumnCap(120, 2, 80, 200))
        assertEquals(80, responsiveTableColumnCap(0, 2, 80, 60))
    }

    @Test fun unboundedOuterLayoutAndSingleColumnAreSafe() {
        assertEquals(200, responsiveTableColumnCap(Int.MAX_VALUE, 2, 80, 200))
        assertEquals(160, responsiveTableColumnCap(160, 1, 80, 200))
    }
}
