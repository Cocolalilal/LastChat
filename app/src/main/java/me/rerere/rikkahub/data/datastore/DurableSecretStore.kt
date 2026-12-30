package me.rerere.rikkahub.data.datastore

/** Deliberately generic: never surface an exception message or identifier containing credentials. */
internal class SecureStorageException : IllegalStateException("Secure credential storage is unavailable. Retry after unlocking the device.")

/** Durable, synchronous encrypted preference boundary; commit must confirm disk persistence. */
internal interface SecretBackend {
    fun get(key: String): String?
    fun keys(): Set<String>
    fun commit(changes: Map<String, String?>): Boolean
}

/**
 * No plaintext or RAM-only substitute. Batch mutations atomically commit and verify all values.
 * A failed commit can already have changed SharedPreferences' in-memory view; restore the original
 * values and verify the rollback, then fail. If rollback is not verifiable, this instance is
 * quarantined until process restart rather than serving the possibly uncommitted credentials.
 */
internal class DurableSecretStore(private val open: () -> SecretBackend) {
    private val lock = Any()
    private var backend: SecretBackend? = null
    private var quarantined = false
    private var staged: MutableMap<String, String?>? = null

    private fun storage(): SecretBackend {
        if (quarantined) throw SecureStorageException()
        return backend ?: try {
            open().also { backend = it }
        } catch (_: Exception) { throw SecureStorageException() }
    }

    fun get(key: String): String? = synchronized(lock) {
        val changes = staged
        if (changes != null && changes.containsKey(key)) return@synchronized changes[key]
        try { storage().get(key) }
        catch (_: Exception) {
            if (changes != null) throw SecureStorageException()
            null // read-only degradation because settings rehydration must remain accessible
        }
    }

    fun keys(): Set<String> = synchronized(lock) {
        try {
            val stored = storage().keys()
            val changes = staged ?: return@synchronized stored
            (stored + changes.filterValues { it != null }.keys) - changes.filterValues { it == null }.keys
        } catch (_: Exception) {
            if (staged != null) throw SecureStorageException()
            emptySet()
        }
    }

    fun put(key: String, value: String) = change(key, value)
    fun remove(key: String) = change(key, null)

    private fun change(key: String, value: String?) = synchronized(lock) {
        val changes = staged
        if (changes != null) {
            changes[key] = value
        } else {
            commitVerified(mapOf(key to value))
        }
    }

    /** Only explicit user reset/import may clear keys; initialization never deletes data. */
    fun clear() = transaction {
        keys().forEach { remove(it) }
    }

    fun <T> transaction(block: () -> T): T = synchronized(lock) {
        // The outermost call owns the transaction and the durable acknowledgement.
        if (staged != null) return@synchronized block()
        val changes = linkedMapOf<String, String?>()
        staged = changes
        try {
            val value = block()
            if (changes.isNotEmpty()) commitVerified(changes)
            value
        } finally { staged = null }
    }

    private fun commitVerified(changes: Map<String, String?>) {
        val store = storage()
        val before = try { changes.keys.associateWith(store::get) }
            catch (_: Exception) { throw SecureStorageException() }
        // Skip true no-ops only after the actual encrypted backend read succeeded.
        val actual = changes.filter { (key, value) -> before[key] != value }
        if (actual.isEmpty()) return
        val original = before.filterKeys(actual::containsKey)
        val committed = try {
            store.commit(actual) && actual.all { (key, value) -> store.get(key) == value }
        } catch (_: Exception) { false }
        if (committed) return
        // SharedPreferences modifies its in-memory map even when commit returns false.
        val restored = try {
            store.commit(original) && original.all { (key, value) -> store.get(key) == value }
        } catch (_: Exception) { false }
        if (!restored) quarantined = true
        throw SecureStorageException()
    }
}
