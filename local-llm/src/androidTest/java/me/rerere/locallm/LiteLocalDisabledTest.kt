package me.rerere.locallm

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LiteLocalDisabledTest {
    @Test
    fun localEntryPointsFailClosedAndDoNotReadOrDeleteLegacyModel() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val legacy = File.createTempFile("preserved-model-", ".litertlm", context.cacheDir)
        try {
            legacy.writeText("legacy file")
            val installed = InstalledLocalModel(
                id = "legacy", displayName = "Legacy model", filePath = legacy.absolutePath,
                commitHash = "old", sizeInBytes = legacy.length()
            )
            val runtime = LiteRtRuntime(context, LocalModelStore(context))
            assertNull(runtime.currentModelId())
            assertTrue(runCatching { runtime.acquire(installed) }.exceptionOrNull() is UnsupportedOperationException)
            assertTrue(runCatching { LiteRtEmbedder(context).embed(installed, listOf("query")) }.exceptionOrNull() is UnsupportedOperationException)
            val catalog = LiteRtCatalog(context)
            assertTrue(catalog.catalog().models.isEmpty())
            assertTrue(catalog.refresh().models.isEmpty())
            assertNull(catalog.updateFor(installed))
            val installer = ModelInstall(context) { error("Key must not be read") }
            assertTrue(runCatching { installer.downloadFromUrl("https://invalid.example/test.litertlm") {} }.exceptionOrNull() is UnsupportedOperationException)
            assertEquals("legacy file", legacy.readText())
            runtime.unload()
            assertEquals(LocalRuntimeState.Idle, runtime.state.value)
        } finally {
            legacy.delete()
        }
    }
}
