package me.rerere.common.io;

import static org.junit.Assert.*;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class StagedAttachmentTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();

    @Test public void streamsFileLargerThanHeapWithoutSizeCap() throws Exception {
        File f = new File(dir.getRoot(), "video");
        byte[] chunk = new byte[StagedAttachment.CHUNK];
        int chunks = 768;
        try (StagedAttachment s = new StagedAttachment(f, -1, Long.MAX_VALUE)) {
            for (int i = 0; i < chunks; i++) { chunk[0] = (byte) i; s.write(chunk); }
            assertFalse(f.exists()); assertEquals((long) chunk.length * chunks, s.commit());
        }
        assertEquals(48L * 1024 * 1024, f.length());
        try (java.io.RandomAccessFile file = new java.io.RandomAccessFile(f, "r")) {
            file.seek(767L * chunk.length); assertEquals(255, file.read());
        }
    }
    @Test public void partialAndCancelledWritesNeverBecomeAttachments() throws Exception {
        File f = new File(dir.getRoot(), "cut");
        try (StagedAttachment s = new StagedAttachment(f, 4, Long.MAX_VALUE)) {
            s.write(42);
            try { s.commit(); fail("premature EOF"); } catch (EOFException expected) {}
        }
        assertFalse(f.exists()); assertEquals(0, dir.getRoot().list().length);
    }
    @Test public void legacyTransportCapRejectsExcessWithoutOrphans() throws Exception {
        File f = new File(dir.getRoot(), "legacy");
        try (StagedAttachment s = new StagedAttachment(f, -1, 1)) {
            try { s.write(new byte[2]); fail("cap"); } catch (StagedAttachment.TooLarge expected) {}
        }
        assertEquals(0, dir.getRoot().list().length);
    }
    @Test public void declaredLengthCannotBeExceeded() throws Exception {
        File f = new File(dir.getRoot(), "over");
        try (StagedAttachment s = new StagedAttachment(f, 2, Long.MAX_VALUE)) {
            s.write(3); s.write(4);
            try { s.write(5); fail("grew"); } catch (EOFException expected) {}
        }
        assertFalse(f.exists());
    }
    @Test public void existingUserFileIsNeverOverwritten() throws Exception {
        File f = dir.newFile("original");
        Files.write(f.toPath(), new byte[]{1});
        try { new StagedAttachment(f, -1, Long.MAX_VALUE); fail("overwrote"); } catch (IOException expected) {}
        assertArrayEquals(new byte[]{1}, Files.readAllBytes(f.toPath()));
    }
    @Test public void lowSpaceAndLongArithmetic() {
        assertFalse(StagedAttachment.hasSpace(0, 0));
        assertTrue(StagedAttachment.hasSpace(StagedAttachment.RESERVE, 0));
        assertFalse(StagedAttachment.hasSpace(StagedAttachment.RESERVE, 1));
        assertFalse(StagedAttachment.hasSpace(Long.MAX_VALUE, Long.MAX_VALUE));
        assertTrue(StagedAttachment.hasSpace(Long.MAX_VALUE, Long.MAX_VALUE - StagedAttachment.RESERVE));
    }
    @Test public void dedupCleanupOwnsOnlyCanonicalChildren() throws Exception {
        File parent = dir.newFolder("upload");
        File sibling = dir.newFolder("upload-backup");
        assertTrue(StagedAttachment.isStoredChild(parent, new File(parent, "clip")));
        assertFalse(StagedAttachment.isStoredChild(parent, parent));
        assertFalse(StagedAttachment.isStoredChild(parent, new File(sibling, "keep")));
        assertFalse(StagedAttachment.isStoredChild(parent, new File(parent, "../upload-backup/keep")));
    }
    @Test public void panoramaAndSmallScreenBudget() {
        assertEquals(1, MediaMemoryBudget.sampleSize(1280, 800, 2048));
        assertEquals(16, MediaMemoryBudget.sampleSize(32768, 80, 2048));
        assertEquals(16, MediaMemoryBudget.sampleSize(80, 32768, 2048));
        assertEquals(4, MediaMemoryBudget.sampleSize(4097, 8, 2048));
        assertEquals(2*1024*1024L, MediaMemoryBudget.inlineBytes(64*1024*1024L));
        assertEquals(12*1024*1024L, MediaMemoryBudget.inlineBytes(Long.MAX_VALUE));
    }
}
