package me.rerere.rikkahub.data.datastore

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Android Keystore-encrypted credential storage. Never erase encrypted preferences on failure. */
class SecureStore private constructor(private val durable: DurableSecretStore) {
    companion object { private const val PREFS_NAME = "encrypted_secrets" }

    // Production always uses the Keystore-encrypted factory. JVM tests inject a fake backend.
    constructor(context: Context) : this(DurableSecretStore {
        val appContext = context.applicationContext
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        val prefs = EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
        object : SecretBackend {
            override fun get(key: String): String? = prefs.getString(key, null)
            override fun keys(): Set<String> = prefs.all.keys.toSet()
            override fun commit(changes: Map<String, String?>): Boolean {
                val editor = prefs.edit()
                changes.forEach { (key, value) ->
                    if (value == null) editor.remove(key) else editor.putString(key, value)
                }
                return editor.commit()
            }
        }
    })

    internal constructor(testBackend: SecretBackend) : this(DurableSecretStore { testBackend })

    fun putSecret(key: String, value: String) = durable.put(key, value)
    fun getSecret(key: String): String? = durable.get(key)
    fun removeSecret(key: String) = durable.remove(key)
    fun hasSecret(key: String): Boolean = durable.get(key) != null
    fun getAllKeys(): Set<String> = durable.keys()
    fun getSecretForExport(key: String): String? = getSecret(key)
    fun importSecret(key: String, plaintextValue: String) = putSecret(key, plaintextValue)
    fun clearAll() = durable.clear()
    internal fun <T> transaction(block: () -> T): T = durable.transaction(block)
}
