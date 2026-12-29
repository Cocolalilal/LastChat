package me.rerere.common.io;

import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** A bounded-memory, same-directory staged file. Only publish after end-of-stream validation. */
public final class StagedAttachment extends OutputStream implements Closeable {
    public static final int CHUNK = 64 * 1024;
    public static final long RESERVE = 64L * 1024 * 1024;
    private static final long SPACE_INTERVAL = 8L * 1024 * 1024;
    public static final class NoSpace extends IOException {
        public NoSpace() { super("Not enough free storage for this attachment. Free space and try again."); }
    }
    public static final class TooLarge extends IOException {
        public TooLarge() { super("This attachment exceeds the transport size limit."); }
    }

    private final File destination, staging;
    private final long expected, max;
    private final OutputStream output;
    private long written, untilCheck;
    private boolean closed, committed;

    public StagedAttachment(File destination, long expected, long max) throws IOException {
        this.destination = destination;
        this.expected = expected;
        this.max = max;
        if (expected < -1 || max < 0) throw new IllegalArgumentException("Invalid file size");
        if (expected > max) throw new TooLarge();
        File directory = destination.getAbsoluteFile().getParentFile();
        if (directory == null || (!directory.isDirectory() && !directory.mkdirs()))
            throw new IOException("Attachment directory unavailable");
        if (destination.exists()) throw new IOException("Will not overwrite an existing attachment");
        if (!hasSpace(directory.getUsableSpace(), Math.max(0, expected))) throw new NoSpace();
        staging = File.createTempFile(".lastchat-", ".part", directory);
        try { output = new BufferedOutputStream(new FileOutputStream(staging), CHUNK); }
        catch (IOException e) { staging.delete(); throw e; }
    }

    /** Canonical path components, not string prefixes: never treat a neighbouring directory as owned. */
    public static boolean isStoredChild(File parent, File candidate) {
        try {
            java.nio.file.Path directory = parent.getCanonicalFile().toPath();
            java.nio.file.Path child = candidate.getCanonicalFile().toPath();
            return !child.equals(directory) && child.startsWith(directory);
        } catch (IOException | SecurityException e) { return false; }
    }

    public static boolean hasSpace(long free, long needed) {
        return free >= RESERVE && needed >= 0 && needed <= free - RESERVE;
    }

    private void checkWrite(int n) throws IOException {
        if (closed) throw new IOException("Attachment is closed");
        if (n > max - written) throw new TooLarge();
        if (expected >= 0 && n > expected - written) throw new EOFException("Attachment size changed");
        if (n > untilCheck) {
            long free = staging.getUsableSpace();
            if (!hasSpace(free, n)) throw new NoSpace();
            untilCheck = Math.min(SPACE_INTERVAL, free - RESERVE);
        }
    }

    @Override public void write(int b) throws IOException {
        checkWrite(1); output.write(b); written++; untilCheck--;
    }
    @Override public void write(byte[] buf, int offset, int len) throws IOException {
        if (offset < 0 || len < 0 || len > buf.length - offset) throw new IndexOutOfBoundsException();
        checkWrite(len); output.write(buf, offset, len); written += len; untilCheck -= len;
    }
    @Override public void flush() throws IOException { output.flush(); }

    public long commit() throws IOException {
        if (closed) throw new IOException("Attachment is closed");
        if (expected >= 0 && written != expected) throw new EOFException("Incomplete attachment");
        output.close();
        if (destination.exists() || !staging.renameTo(destination))
            throw new IOException("Couldn't finalize attachment");
        committed = true;
        closed = true;
        return written;
    }
    @Override public void close() throws IOException {
        if (closed) return;
        closed = true;
        try { output.close(); } finally { if (!committed) staging.delete(); }
    }
}
