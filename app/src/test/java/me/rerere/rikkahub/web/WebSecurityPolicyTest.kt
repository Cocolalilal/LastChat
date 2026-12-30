package me.rerere.rikkahub.web

import java.nio.file.Files
import org.junit.Test
import org.junit.Assert.*

class WebSecurityPolicyTest {
    @Test fun webServerRequiresBothAuthAndNonblankPassword() {
        assertFalse(WebSecurityPolicy.canStartWebServer(false, "dummy-password"))
        assertFalse(WebSecurityPolicy.canStartWebServer(true, " "))
        assertTrue(WebSecurityPolicy.canStartWebServer(true, "dummy-password"))
    }
    @Test fun onlyCompletedMediaAndNoEscapingSymlinkAllowed() {
        val base = Files.createTempDirectory("web-security-test").toFile()
        try {
            val files = base.resolve("files").apply { mkdirs() }
            val upload = files.resolve("upload").apply { mkdirs() }
            val secret = files.resolve("datastore").apply { mkdirs() }.resolve("preferences.pb").apply { writeText("dummy") }
            assertTrue(WebSecurityPolicy.isAllowedMediaFile(files, upload.resolve("photo.jpg")))
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, secret))
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, files.resolve("workspaces/private.txt")))
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, upload.resolve(".lastchat-tmp.part")))
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, upload.resolve("temp.part")))
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, upload.resolve("../datastore/preferences.pb")))
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, base.resolve("files-neighbour/upload/photo.jpg")))
            Files.createSymbolicLink(upload.resolve("escape").toPath(), secret.toPath())
            assertFalse(WebSecurityPolicy.isAllowedMediaFile(files, upload.resolve("escape")))
        } finally { base.deleteRecursively() }
    }
    @Test fun queryCredentialsOnlyForReadOnlyMediaAndNoActiveMime() {
        assertTrue(WebSecurityPolicy.permitsQueryToken("GET", "/api/files/content"))
        assertTrue(WebSecurityPolicy.permitsQueryToken("GET", "/api/files/path/upload/photo.jpg"))
        assertFalse(WebSecurityPolicy.permitsQueryToken("POST", "/api/files/content"))
        assertFalse(WebSecurityPolicy.permitsQueryToken("DELETE", "/api/files/path/upload/photo.jpg"))
        assertFalse(WebSecurityPolicy.permitsQueryToken("GET", "/api/settings"))
        assertNull(WebSecurityPolicy.inlineMediaType("text/html"))
        assertNull(WebSecurityPolicy.inlineMediaType("application/javascript"))
        assertNull(WebSecurityPolicy.inlineMediaType("image/svg+xml"))
        assertEquals("image/jpeg", WebSecurityPolicy.inlineMediaType("IMAGE/JPEG; charset=UTF-8"))
    }
    @Test fun credentialAttemptsExpireAndSuccessfulLoginResetsLimiter() {
        var time = 0L
        val limit = WebAuthAttemptLimiter(2, 100) { time }
        assertTrue(limit.allow()); assertTrue(limit.allow()); assertFalse(limit.allow())
        time = 100
        assertTrue(limit.allow()); assertTrue(limit.allow()); assertFalse(limit.allow())
        limit.successfulLogin()
        assertTrue(limit.allow())
    }
}
