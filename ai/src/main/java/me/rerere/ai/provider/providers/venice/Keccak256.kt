package me.rerere.ai.provider.providers.venice

/**
 * Pure Kotlin multiplatform Keccak-256 (Ethereum / pre-NIST sponge with 0x01 domain byte).
 * Used to derive 20-byte Ethereum signing addresses from uncompressed secp256k1 public keys
 * and verify Venice TEE `signing_address` / TDX `REPORTDATA` bindings.
 */
internal object Keccak256 {
    private const val RATE_BYTES = 136
    private const val RATE_LANES = RATE_BYTES / 8 // 17
    private const val ROUNDS = 24

    private val RC = longArrayOf(
        0x0000000000000001L, 0x0000000000008082L, -0x7fffffffffff7f76L, -0x7fffffff7fff8000L,
        0x000000000000808bL, 0x0000000080000001L, -0x7fffffff7fff7f7fL, -0x7fffffffffff7ff7L,
        0x000000000000008aL, 0x0000000000000088L, 0x0000000080008009L, 0x000000008000000aL,
        0x000000008000808bL, -0x7fffffffffffff75L, -0x7fffffffffff7f77L, -0x7fffffffffff7ffdL,
        -0x7fffffffffff7ffeL, -0x7fffffffffffff80L, 0x000000000000800aL, -0x7fffffff7ffffff6L,
        -0x7fffffff7fff7f7fL, -0x7fffffffffff7f80L, 0x0000000080000001L, -0x7fffffff7fff7ff8L,
    )

    // Rotation offsets indexed by x + 5 * y
    private val RHO = intArrayOf(
        0, 1, 62, 28, 27,
        36, 44, 6, 55, 20,
        3, 10, 43, 25, 39,
        41, 45, 15, 21, 8,
        18, 2, 61, 56, 14,
    )

    // Dest index under pi(x, y) = (y, (2*x + 3*y) % 5) indexed by x + 5 * y
    private val PI_DEST = IntArray(25).also { dest ->
        for (y in 0 until 5) {
            for (x in 0 until 5) {
                val newX = y
                val newY = (2 * x + 3 * y) % 5
                dest[x + 5 * y] = newX + 5 * newY
            }
        }
    }

    fun digest(input: ByteArray): ByteArray {
        val state = LongArray(25)
        val block = ByteArray(RATE_BYTES)
        val b = LongArray(25)
        val c = LongArray(5)
        val d = LongArray(5)
        return try {
            var offset = 0
            while (offset + RATE_BYTES <= input.size) {
                absorbBlock(state, input, offset, b, c, d)
                offset += RATE_BYTES
            }
            val remaining = input.size - offset
            if (remaining > 0) {
                input.copyInto(block, destinationOffset = 0, startIndex = offset, endIndex = input.size)
            }
            block[remaining] = 0x01
            block[RATE_BYTES - 1] = (block[RATE_BYTES - 1].toInt() xor 0x80).toByte()
            absorbBlock(state, block, 0, b, c, d)

            val out = ByteArray(32)
            for (lane in 0 until 4) {
                val v = state[lane]
                val base = lane * 8
                for (byteIdx in 0 until 8) {
                    out[base + byteIdx] = ((v ushr (byteIdx * 8)) and 0xFFL).toByte()
                }
            }
            out
        } finally {
            state.fill(0L)
            block.fill(0)
            b.fill(0L)
            c.fill(0L)
            d.fill(0L)
        }
    }

    fun ethereumAddressFromUncompressedPubKey(uncompressed65: ByteArray): ByteArray {
        require(uncompressed65.size == 65 && uncompressed65[0] == 0x04.toByte()) {
            "Expected 65-byte uncompressed secp256k1 public key"
        }
        val body = uncompressed65.copyOfRange(1, 65)
        val hash = digest(body)
        return try {
            hash.copyOfRange(12, 32)
        } finally {
            body.fill(0)
            hash.fill(0)
        }
    }

    private fun absorbBlock(
        state: LongArray,
        src: ByteArray,
        srcOffset: Int,
        b: LongArray,
        c: LongArray,
        d: LongArray,
    ) {
        for (i in 0 until RATE_LANES) {
            val base = srcOffset + i * 8
            val lane = (src[base].toLong() and 0xFFL) or
                ((src[base + 1].toLong() and 0xFFL) shl 8) or
                ((src[base + 2].toLong() and 0xFFL) shl 16) or
                ((src[base + 3].toLong() and 0xFFL) shl 24) or
                ((src[base + 4].toLong() and 0xFFL) shl 32) or
                ((src[base + 5].toLong() and 0xFFL) shl 40) or
                ((src[base + 6].toLong() and 0xFFL) shl 48) or
                ((src[base + 7].toLong() and 0xFFL) shl 56)
            state[i] = state[i] xor lane
        }
        keccakF1600(state, b, c, d)
    }

    private fun keccakF1600(state: LongArray, b: LongArray, c: LongArray, d: LongArray) {
        for (round in 0 until ROUNDS) {
            // Theta
            for (x in 0 until 5) {
                c[x] = state[x] xor state[x + 5] xor state[x + 10] xor state[x + 15] xor state[x + 20]
            }
            for (x in 0 until 5) {
                val cPrev = c[(x + 4) % 5]
                val cNext = c[(x + 1) % 5]
                d[x] = cPrev xor cNext.rotateLeft(1)
            }
            for (yOffset in 0 until 25 step 5) {
                for (x in 0 until 5) {
                    state[yOffset + x] = state[yOffset + x] xor d[x]
                }
            }

            // Rho and Pi
            for (i in 0 until 25) {
                val r = RHO[i]
                val v = state[i]
                b[PI_DEST[i]] = if (r == 0) v else v.rotateLeft(r)
            }

            // Chi
            for (yOffset in 0 until 25 step 5) {
                for (x in 0 until 5) {
                    val b0 = b[yOffset + x]
                    val b1 = b[yOffset + ((x + 1) % 5)]
                    val b2 = b[yOffset + ((x + 2) % 5)]
                    state[yOffset + x] = b0 xor (b1.inv() and b2)
                }
            }

            // Iota
            state[0] = state[0] xor RC[round]
        }
    }
}
