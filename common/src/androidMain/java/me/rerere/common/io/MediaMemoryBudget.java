package me.rerere.common.io;

/** Safety limits for JSON/Base64 memory, not the size of files stored in a chat. */
public final class MediaMemoryBudget {
    private MediaMemoryBudget() {}
    public static long inlineBytes(long heap) {
        return Math.max(512 * 1024L, Math.min(12 * 1024 * 1024L, heap / 32));
    }
    public static int sampleSize(int width, int height, int edge) {
        if (width <= 0 || height <= 0 || edge < 1) throw new IllegalArgumentException("Invalid image dimensions");
        int scale = 1;
        long largest = Math.max(width, height);
        while ((largest + scale - 1L) / scale > edge && scale <= (1 << 29)) scale *= 2;
        return scale;
    }
    public static String sizeMessage() {
        return "File remains attached locally. It is too large to send inline on this device. Choose a shorter clip, smaller copy, or an excerpt.";
    }
}
