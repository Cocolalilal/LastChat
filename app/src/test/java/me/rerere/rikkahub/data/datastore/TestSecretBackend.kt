package me.rerere.rikkahub.data.datastore

/** Explicit JVM-only fake; no AndroidKeyStore assumption or production fallback. */
internal class TestSecretBackend : SecretBackend {
    private val values = linkedMapOf<String, String>()
    var failNextCommit = false
    override fun get(key: String): String? = values[key]
    override fun keys(): Set<String> = values.keys.toSet()
    override fun commit(changes: Map<String, String?>): Boolean {
        changes.forEach { (key, value) ->
            if (value == null) values.remove(key) else values[key] = value
        }
        if (failNextCommit) {
            failNextCommit = false
            return false
        }
        return true
    }
}

internal fun testSecureStore(backend: TestSecretBackend = TestSecretBackend()): SecureStore = SecureStore(backend)
