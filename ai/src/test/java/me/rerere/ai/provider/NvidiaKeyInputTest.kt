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

    @Test fun refusesEmptyRepeatedSchemesCommandsAndEmbeddedHeadersWithoutEchoingThem() {
        for (bad in listOf("", "Bearer ", "Bearer Bearer fixture-only", "curl -H xyz",
                "fixture-only\r\nX-Extra: true", "Authorization: Basic fixture-only")) {
            val error = assertThrows(NvidiaKeyInputException::class.java) { normalizeNvidiaKey(bad) }
            assertEquals("Enter the NVIDIA API key value.", error.message)
            assertNull(error.cause)
        }
    }
}
