package me.rerere.rikkahub.data.db

object NodesChunker {
    // Android cursors read through a 2 MB CursorWindow, so a multi-megabyte `nodes`
    // cell cannot be read with SELECT *: Room throws SQLiteBlobTooBigException before
    // any mapping code runs. Reading SQLite substr slices keeps each cursor cell small.
    // 256 Ki characters is at most 1 MiB of UTF-8 (4 bytes per astral character),
    // leaving headroom under the 2 MB window for cursor metadata and other columns.
    const val CHUNK_LENGTH = 256 * 1024

    /**
     * Assembles a text value from [totalLength] (as reported by SQLite `length()`)
     * using [readChunk], where [readChunk] takes a 0-based character offset and a
     * character count and returns the matching slice (SQLite `substr` is 1-based, so
     * the DAO adds 1). Stops when the known length is reached or a short chunk is
     * returned, so a truncated value is not padded with stale data.
     */
    suspend fun assemble(
        totalLength: Int?,
        readChunk: suspend (start: Int, length: Int) -> String?,
    ): String? {
        if (totalLength == null) return null
        if (totalLength <= 0) return ""
        val builder = StringBuilder(totalLength)
        var offset = 0
        while (offset < totalLength) {
            val take = minOf(CHUNK_LENGTH, totalLength - offset)
            val chunk = readChunk(offset, take) ?: return null
            if (chunk.isEmpty()) break
            builder.append(chunk)
            // SQLite counts characters (code points) while Kotlin counts UTF-16 units,
            // so only a shorter-than-requested chunk proves the source ended early.
            if (chunk.length < take) break
            offset += take
        }
        return builder.toString()
    }
}
