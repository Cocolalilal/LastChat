package me.rerere.workspace

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

/**
 * Regression tests for issue #189 (ARMv7 Alpine rootfs rejected with
 * "Rootfs does not contain a usable shell environment").
 *
 * Alpine ships `/bin/sh -> /bin/busybox` as an absolute symlink. Inside the guest PRoot resolves
 * that against the rootfs, but `File.isFile` resolves it against the Android host's `/bin`, so the
 * usable-shell check must resolve symlinks inside the rootfs itself.
 */
class RootfsShellResolutionTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun rootfs(): File = tmp.newFolder()

    private fun File.touchEntry(relative: String, bytes: ByteArray = byteArrayOf(0x7f, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte())) {
        val file = File(this, relative)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    private fun File.symlinkEntry(relative: String, target: String) {
        val file = File(this, relative)
        file.parentFile?.mkdirs()
        file.delete()
        Files.createSymbolicLink(file.toPath(), File(target).toPath())
    }

    @Test
    fun `alpine absolute symlink shell counts as usable rootfs`() {
        val root = rootfs()
        root.touchEntry("bin/busybox")
        root.symlinkEntry("bin/sh", "/bin/busybox")

        // Host-side check follows the link to the host's /bin/busybox, which does not exist.
        assertFalse(File(root, "bin/sh").isFile)

        assertTrue(root.hasUsableRootfs())
        assertNotNull(root.resolveRootfsFile("bin/sh"))
    }

    @Test
    fun `relative symlink chain resolves inside rootfs`() {
        val root = rootfs()
        root.touchEntry("bin/busybox")
        root.symlinkEntry("bin/ash", "busybox")
        root.symlinkEntry("bin/sh", "ash")

        assertTrue(root.hasUsableRootfs())
        assertEquals(File(root, "bin/busybox").canonicalFile, root.resolveRootfsFile("bin/sh")?.canonicalFile)
    }

    @Test
    fun `plain shell files still work`() {
        val root = rootfs()
        root.touchEntry("bin/bash")

        assertTrue(root.hasUsableRootfs())
    }

    @Test
    fun `dangling, looping, directory and escaping symlinks are not usable shells`() {
        val dangling = rootfs()
        dangling.symlinkEntry("bin/sh", "/bin/busybox")
        assertFalse(dangling.hasUsableRootfs())
        assertNull(dangling.resolveRootfsFile("bin/sh"))

        val looping = rootfs()
        looping.symlinkEntry("bin/sh", "/bin/sh")
        assertFalse(looping.hasUsableRootfs())

        val directory = rootfs()
        directory.touchEntry("bin/other")
        directory.symlinkEntry("bin/sh", "/bin")
        assertFalse(directory.hasUsableRootfs())

        val escaping = rootfs()
        escaping.touchEntry("bin/busybox")
        escaping.symlinkEntry("bin/sh", "../../../bin/sh")
        assertNull(escaping.resolveRootfsFile("bin/sh"))
    }

    @Test
    fun `armhf architecture is detected through the symlinked shell`() {
        val root = rootfs()
        val header = ByteArray(64)
        header[0] = 0x7f
        header[1] = 'E'.code.toByte()
        header[2] = 'L'.code.toByte()
        header[3] = 'F'.code.toByte()
        header[4] = 1 // 32-bit
        header[5] = 1 // little-endian
        header[18] = 40 // EM_ARM
        root.touchEntry("bin/busybox", header)
        root.symlinkEntry("bin/sh", "/bin/busybox")

        assertEquals(WorkspaceRootfsArchitecture.ARMHF, root.detectRootfsArchitecture())
    }
}
