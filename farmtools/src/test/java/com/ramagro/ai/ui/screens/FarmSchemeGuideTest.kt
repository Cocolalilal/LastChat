package com.ramagro.ai.ui.screens

import org.junit.Assert.*
import org.junit.Test
import java.net.URI
import com.ramagro.ai.data.seed.AgriData

class FarmSchemeGuideTest {
    @Test fun everyBundledSchemeHasBilingualOfficialGuide() {
        val allowed = setOf("pmkisan.gov.in", "pmfby.gov.in", "rules.myscheme.gov.in", "soilhealth.dac.gov.in", "rajkisan.rajasthan.gov.in")
        for (scheme in AgriData.OFFLINE_SCHEMES) {
            val en = requireNotNull(farmSchemeGuide(scheme.id, true))
            val hi = requireNotNull(farmSchemeGuide(scheme.id, false))
            assertEquals(en.url, hi.url)
            assertEquals("https", URI(en.url).scheme)
            assertTrue(URI(en.url).host in allowed)
            assertTrue(en.purpose.isNotBlank() && en.check.isNotBlank() && en.action.isNotBlank())
            assertNotEquals(en.purpose, hi.purpose)
        }
        assertNull(farmSchemeGuide("unknown", true))
    }
    @Test fun unknownApplicationWindowsAreNeverAdvertisedAsOpenOrExpired() {
        val records = AgriData.OFFLINE_SCHEMES.map { requireNotNull(farmSchemeGuide(it.id, true)) }
        assertTrue(records.all { it.applicationStart == null && it.applicationEnd == null })
        assertTrue(records.all { it.referenceCheckedOn == "2026-12-30" })
        assertTrue(records.all { SchemeApplicationFilter.ALL.accepts(it.applicationStatus) })
        assertTrue(records.all { SchemeApplicationFilter.CHECK_PORTAL.accepts(it.applicationStatus) })
        assertFalse(records.any { SchemeApplicationFilter.OPEN_VERIFIED.accepts(it.applicationStatus) })
        assertFalse(records.any { SchemeApplicationFilter.CLOSED_VERIFIED.accepts(it.applicationStatus) })
    }
}
