package me.rerere.ai.provider

import org.junit.Assert.*
import org.junit.Test

class NvidiaKeyInputTest {
    @Test fun rawAndPastedSingleHeaderAreEquivalent() {
        val expected = "fixture-only_23"
        for (input in listOf(expected, " \t$expected\r\n", "Bearer $expected",
                " authorization: bEaReR\t$expected ", "AUTHORIZATION:\tBearer  $expected")) {
            assertEquals(expected, normalizeNvidiaKey(input))
        }
    }

    @Test fun legacyHeaderIsOneCandidateBeforeTheRouletteSplitsOnWhitespace() {
        assertEquals(listOf("fixture-only"), nvidiaLegacyKeys("Authorization: Bearer fixture-only"))
        assertEquals(listOf("fixture-only"), nvidiaLegacyKeys("Bearer    fixture-only"))
        assertEquals(listOf("first", "second", "third"), nvidiaLegacyKeys(" first,second\nthird "))
        assertTrue(nvidiaLegacyKeys("  ").isEmpty())
        assertThrows(NvidiaKeyInputException::class.java) { nvidiaLegacyKeys("Bearer a\r\nX: b") }
    }

    @Test fun hostedBalanceAllowsOnlyTheManagedHttpsOrigin() {
        val root = "https://integrate.api.nvidia.com/v1"
        assertEquals("$root/credits", nvidiaBalanceEndpoint(root, "/credits"))
        assertEquals("$root/credits?currency=USD", nvidiaBalanceEndpoint(root, "credits?currency=USD"))
        val same = "https://integrate.api.nvidia.com:443/account/credits"
        assertEquals(same, nvidiaBalanceEndpoint(root, same))
        for (unsafe in listOf("https://other.example/credits", "http://integrate.api.nvidia.com/credits",
                "https://user@integrate.api.nvidia.com/credits", "//other.example/credits",
                "https://integrate.api.nvidia.com:444/credits", "credits#fragment", "bad value")) {
            val err = assertThrows(IllegalArgumentException::class.java) { nvidiaBalanceEndpoint(root, unsafe) }
            assertEquals("A hosted NVIDIA balance URL must use the same HTTPS origin.", err.message)
        }
    }

    @Test fun refusesEmptyRepeatedSchemesCommandsAndEmbeddedHeadersWithoutEchoingThem() {
        for (bad in listOf("", "Bearer ", "Bearer Bearer fixture-only", "curl -H xyz",
                "fixture-only\r\nX-Extra: true", "Authorization: Basic fixture-only")) {
            val error = assertThrows(NvidiaKeyInputException::class.java) { normalizeNvidiaKey(bad) }
            assertEquals("Enter the NVIDIA API key value.", error.message)
            assertNull(error.cause)
        }
    }
}
