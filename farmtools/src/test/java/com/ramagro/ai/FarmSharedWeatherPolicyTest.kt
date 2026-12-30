package com.ramagro.ai
import org.junit.Assert.*
import org.junit.Test

class FarmSharedWeatherPolicyTest {
    @Test fun onlyExactlyMatchingPreviouslySelectedPublicTownCanReuse() {
        assertTrue(FarmSharedWeatherPolicy.canReuse("12345", "12345"))
        assertFalse(FarmSharedWeatherPolicy.canReuse("12345", "54321"))
        assertFalse(FarmSharedWeatherPolicy.canReuse(null, "12345"))
        assertFalse(FarmSharedWeatherPolicy.canReuse("12345", null))
        assertFalse(FarmSharedWeatherPolicy.canReuse("", ""))
    }
}
