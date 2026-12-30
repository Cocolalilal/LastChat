package me.rerere.rikkahub.data.datastore

import org.junit.Assert.*
import org.junit.Test

class DurableSecretStoreTest {
    private class Fake(
        val values: MutableMap<String, String> = mutableMapOf(),
        val outcomes: ArrayDeque<Boolean> = ArrayDeque(),
    ) : SecretBackend {
        var commits = 0
        var corruptNextReadback = false
        override fun get(key: String) = values[key]
        override fun keys() = values.keys.toSet()
        override fun commit(changes: Map<String, String?>): Boolean {
            commits++
            // Simulate Android's memory update even if disk commit fails.
            changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
            if (corruptNextReadback) {
                corruptNextReadback = false
                changes.keys.firstOrNull()?.let { values[it] = "bad-readback" }
            }
            return if (outcomes.isEmpty()) true else outcomes.removeFirst()
        }
    }

    @Test fun unavailableInitializationNeverFallsBackOrReportsSave() {
        var attempted = 0
        val store = DurableSecretStore { attempted++; error("dummy-secret-should-not-leak") }
        assertNull(store.get("existing"))
        val failure = assertThrows(SecureStorageException::class.java) { store.put("new", "dummy-secret") }
        assertFalse(failure.message!!.contains("dummy-secret"))
        assertEquals(2, attempted)
    }

    @Test fun failedCommitRestoresOldAndDoesNotStoreNew() {
        val backend = Fake(mutableMapOf("old" to "keep"), ArrayDeque(listOf(false, true)))
        val store = DurableSecretStore { backend }
        assertThrows(SecureStorageException::class.java) {
            store.transaction {
                store.put("new", "new-value")
                store.remove("old")
            }
        }
        assertEquals(mapOf("old" to "keep"), backend.values)
        assertEquals(2, backend.commits)
        assertEquals("keep", store.get("old"))
        assertNull(store.get("new"))
    }

    @Test fun readbackMismatchAlsoRestoresPriorCredential() {
        val backend = Fake(mutableMapOf("key" to "keep")).apply { corruptNextReadback = true }
        val store = DurableSecretStore { backend }
        assertThrows(SecureStorageException::class.java) { store.put("key", "replacement") }
        assertEquals("keep", store.get("key"))
        assertEquals(2, backend.commits)
    }

    @Test fun failedRollbackQuarantinesReadAndWrite() {
        val backend = Fake(mutableMapOf("key" to "keep"), ArrayDeque(listOf(false, false)))
        val store = DurableSecretStore { backend }
        assertThrows(SecureStorageException::class.java) { store.put("key", "replacement") }
        assertNull(store.get("key"))
        assertThrows(SecureStorageException::class.java) { store.put("key", "another") }
        assertEquals(2, backend.commits)
    }

    @Test fun successfulBatchUsesOneCommitAndReadback() {
        val backend = Fake(mutableMapOf("old" to "keep"))
        val store = DurableSecretStore { backend }
        val result = store.transaction {
            store.put("new", "new-value")
            assertEquals("new-value", store.get("new"))
            store.remove("old")
            assertNull(store.get("old"))
            "saved"
        }
        assertEquals("saved", result)
        assertEquals(mapOf("new" to "new-value"), backend.values)
        assertEquals(1, backend.commits)
    }

    @Test fun batchBodyFailureDiscardsStagingWithoutAnyCommit() {
        val backend = Fake(mutableMapOf("old" to "keep"))
        val store = DurableSecretStore { backend }
        assertThrows(IllegalArgumentException::class.java) {
            store.transaction {
                store.remove("old")
                throw IllegalArgumentException("abort")
            }
        }
        assertEquals("keep", store.get("old"))
        assertEquals(0, backend.commits)
    }
}
