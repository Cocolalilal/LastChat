package me.rerere.rikkahub.data.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.util.Base64

class BrowserSecretsAndRedactorTest {

    @Test
    fun placeholderSubstitutionAndOverwriteProtection() {
        val tmpDir = Files.createTempDirectory("browser_secrets_test").toFile()
        try {
            val store = BrowserSecretsStore(
                metadataDir = tmpDir,
                valueStorage = InMemorySecretValueStorage(),
            )
            val firstSave = store.saveSecret(
                key = "GITHUB_PASS",
                value = "hunter2_secret",
                domain = "github.com",
                kind = BrowserSecretKind.SITE_LOGIN,
            )
            assertTrue(firstSave.isSuccess)
            assertEquals(1, store.revision.value)

            // Duplicate without overwrite fails
            val dupFail = store.saveSecret(
                key = "GITHUB_PASS",
                value = "new_secret",
                overwrite = false,
            )
            assertTrue(dupFail.isFailure)
            assertEquals("hunter2_secret", store.getValue("GITHUB_PASS"))

            // With overwrite=true succeeds and increments revision
            val dupOk = store.saveSecret(
                key = "GITHUB_PASS",
                value = "new_secret_123",
                overwrite = true,
            )
            assertTrue(dupOk.isSuccess)
            assertEquals(2, store.revision.value)

            val resolved = store.resolvePlaceholders("pw={{SECRET:GITHUB_PASS}}")
            assertEquals("pw=new_secret_123", resolved)

            assertFalse(store.formatPromptManifest().contains("new_secret_123"))
            assertTrue(store.formatPromptManifest().contains("GITHUB_PASS"))
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun redactorLongestFirstAndSkipsShortValues() {
        val values = listOf("true", "pass", "sk-short", "sk-short-longer-token-99")
        val input = "flag=true pass=pass a=sk-short-longer-token-99 b=sk-short"
        val (masked, hits) = BrowserSecretRedactor.redact(input, values)
        assertEquals(2, hits)
        assertTrue(masked.contains("flag=true"))
        assertTrue(masked.contains("pass=pass"))
        assertFalse(masked.contains("sk-short-longer-token-99"))
        assertFalse(masked.contains("=sk-short"))
        assertTrue(masked.contains(BrowserSecretRedactor.mask("sk-short-longer-token-99")))
    }

    @Test
    fun redactorScrubsEncodedUpperSpacedAndChunkedLeaks() {
        val secret = "aquaSecretToken9876543210XYZ"
        val b64 = Base64.getEncoder().encodeToString(secret.toByteArray(Charsets.UTF_8))
        val b64Upper = Base64.getEncoder().encodeToString(secret.uppercase().toByteArray(Charsets.UTF_8))
        val hex = secret.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
        val spaced = secret.toCharArray().joinToString(" ")
        val prefix = secret.take(6)
        val chunk = secret.substring(8, 16)

        val leakInput = listOf(
            "upper=${secret.uppercase()}",
            "b64=$b64",
            "b64u=$b64Upper",
            "hex=$hex",
            "spaced=$spaced",
            "prefix=$prefix",
            "chunk=$chunk",
        ).joinToString("\n")

        val (masked, hits) = BrowserSecretRedactor.redact(leakInput, listOf(secret))
        assertTrue("Expected multiple redaction hits, got $hits", hits >= 6)
        assertFalse(masked.contains(secret.uppercase()))
        assertFalse(masked.contains(b64))
        assertFalse(masked.contains(b64Upper))
        assertFalse(masked.contains(hex))
        assertFalse(masked.contains(spaced))
        assertFalse(masked.contains(prefix))
        assertFalse(masked.contains(chunk))
    }

    @Test
    fun envMapForShellIncludesValidAndExcludesReservedKeys() {
        val tmpDir = Files.createTempDirectory("browser_secrets_env_test").toFile()
        try {
            val store = BrowserSecretsStore(
                metadataDir = tmpDir,
                valueStorage = InMemorySecretValueStorage(),
            )
            store.saveSecret(key = "AQUA_API_KEY", value = "a".repeat(40), kind = BrowserSecretKind.ENV_SECRET)
            store.saveSecret(key = "PATH", value = "/evil", kind = BrowserSecretKind.ENV_SECRET)
            store.saveSecret(key = "PROOT_CUSTOM", value = "nope", kind = BrowserSecretKind.ENV_SECRET)

            val envMap = store.envMapForShell()
            assertEquals("a".repeat(40), envMap["AQUA_API_KEY"])
            assertFalse(envMap.containsKey("PATH"))
            assertFalse(envMap.containsKey("PROOT_CUSTOM"))
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}
