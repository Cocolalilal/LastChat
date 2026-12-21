package me.rerere.ai.provider.providers.venice

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

@OptIn(ExperimentalForeignApi::class)
internal actual object VeniceCryptoPlatform {
    actual fun randomBytes(size: Int): ByteArray {
        require(size >= 0) { "Random byte length must be non-negative" }
        if (size == 0) return ByteArray(0)
        val out = ByteArray(size)
        val status = out.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, size.convert(), pinned.addressOf(0))
        }
        check(status == errSecSuccess) { "SecRandomCopyBytes failed with status $status" }
        return out
    }

    actual fun sha256(data: ByteArray): ByteArray = PureSha256.digest(data)

    actual fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val blockSize = 64
        val normalizedKey = if (key.size > blockSize) sha256(key) else key
        val kPad = ByteArray(blockSize)
        val innerPad = ByteArray(blockSize + data.size)
        val outerPad = ByteArray(blockSize + 32)
        var innerHash: ByteArray? = null
        return try {
            normalizedKey.copyInto(kPad)
            for (i in 0 until blockSize) {
                val kb = kPad[i].toInt()
                innerPad[i] = (kb xor 0x36).toByte()
                outerPad[i] = (kb xor 0x5c).toByte()
            }
            data.copyInto(innerPad, destinationOffset = blockSize)
            innerHash = sha256(innerPad)
            innerHash.copyInto(outerPad, destinationOffset = blockSize)
            sha256(outerPad)
        } finally {
            if (normalizedKey !== key) normalizedKey.fill(0)
            kPad.fill(0)
            innerPad.fill(0)
            outerPad.fill(0)
            innerHash?.fill(0)
        }
    }

    actual fun aesGcmEncrypt(key: ByteArray, nonce: ByteArray, plaintext: ByteArray): ByteArray {
        return PureAes256Gcm.encrypt(key, nonce, plaintext)
    }

    actual fun aesGcmDecrypt(key: ByteArray, nonce: ByteArray, ciphertextWithTag: ByteArray): ByteArray {
        return PureAes256Gcm.decrypt(key, nonce, ciphertextWithTag)
    }
}

private object PureSha256 {
    private val K = intArrayOf(
        0x428a2f98, 0x71374491, 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
        0x3956c25b, 0x59f111f1, 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
        0xd807aa98.toInt(), 0x12835b01, 0x243185be, 0x550c7dc3,
        0x72be5d74, 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
        0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6, 0x240ca1cc,
        0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
        0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
        0x650a7354, 0x766a0abb, 0x81c2c92e.toInt(), 0x92722c85.toInt(),
        0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
        0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
        0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814.toInt(), 0x8cc70208.toInt(),
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt(),
    )

    fun digest(input: ByteArray): ByteArray {
        val bitLen = input.size.toLong() * 8L
        val padLen = ((56 - (input.size + 1) % 64) + 64) % 64
        val padded = ByteArray(input.size + 1 + padLen + 8)
        input.copyInto(padded)
        padded[input.size] = 0x80.toByte()
        for (i in 0 until 8) {
            padded[padded.size - 1 - i] = ((bitLen ushr (i * 8)) and 0xFFL).toByte()
        }

        var h0 = 0x6a09e667
        var h1 = 0xbb67ae85.toInt()
        var h2 = 0x3c6ef372
        var h3 = 0xa54ff53a.toInt()
        var h4 = 0x510e527f
        var h5 = 0x9b05688c.toInt()
        var h6 = 0x1f83d9ab
        var h7 = 0x5be0cd19

        val w = IntArray(64)
        var offset = 0
        while (offset < padded.size) {
            for (i in 0 until 16) {
                val base = offset + i * 4
                w[i] = ((padded[base].toInt() and 0xFF) shl 24) or
                    ((padded[base + 1].toInt() and 0xFF) shl 16) or
                    ((padded[base + 2].toInt() and 0xFF) shl 8) or
                    (padded[base + 3].toInt() and 0xFF)
            }
            for (i in 16 until 64) {
                val s0 = w[i - 15].rotateRight(7) xor w[i - 15].rotateRight(18) xor (w[i - 15] ushr 3)
                val s1 = w[i - 2].rotateRight(17) xor w[i - 2].rotateRight(19) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = h0; var b = h1; var c = h2; var d = h3
            var e = h4; var f = h5; var g = h6; var h = h7
            for (i in 0 until 64) {
                val s1 = e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)
                val ch = (e and f) xor (e.inv() and g)
                val temp1 = h + s1 + ch + K[i] + w[i]
                val s0 = a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val temp2 = s0 + maj
                h = g; g = f; f = e; e = d + temp1
                d = c; c = b; b = a; a = temp1 + temp2
            }
            h0 += a; h1 += b; h2 += c; h3 += d
            h4 += e; h5 += f; h6 += g; h7 += h
            offset += 64
        }

        val out = ByteArray(32)
        val hs = intArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)
        for (i in 0 until 8) {
            out[i * 4] = (hs[i] ushr 24).toByte()
            out[i * 4 + 1] = (hs[i] ushr 16).toByte()
            out[i * 4 + 2] = (hs[i] ushr 8).toByte()
            out[i * 4 + 3] = hs[i].toByte()
        }
        return out
    }
}

private object PureAes256Gcm {
    private val SBOX = intArrayOf(
        0x63, 0x7c, 0x77, 0x7b, 0xf2, 0x6b, 0x6f, 0xc5, 0x30, 0x01, 0x67, 0x2b, 0xfe, 0xd7, 0xab, 0x76,
        0xca, 0x82, 0xc9, 0x7d, 0xfa, 0x59, 0x47, 0xf0, 0xad, 0xd4, 0xa2, 0xaf, 0x9c, 0xa4, 0x72, 0xc0,
        0xb7, 0xfd, 0x93, 0x26, 0x36, 0x3f, 0xf7, 0xcc, 0x34, 0xa5, 0xe5, 0xf1, 0x71, 0xd8, 0x31, 0x15,
        0x04, 0xc7, 0x23, 0xc3, 0x18, 0x96, 0x05, 0x9a, 0x07, 0x12, 0x80, 0xe2, 0xeb, 0x27, 0xb2, 0x75,
        0x09, 0x83, 0x2c, 0x1a, 0x1b, 0x6e, 0x5a, 0xa0, 0x52, 0x3b, 0xd6, 0xb3, 0x29, 0xe3, 0x2f, 0x84,
        0x53, 0xd1, 0x00, 0xed, 0x20, 0xfc, 0xb1, 0x5b, 0x6a, 0xcb, 0xbe, 0x39, 0x4a, 0x4c, 0x58, 0xcf,
        0xd0, 0xef, 0xaa, 0xfb, 0x43, 0x4d, 0x33, 0x85, 0x45, 0xf9, 0x02, 0x7f, 0x50, 0x3c, 0x9f, 0xa8,
        0x51, 0xa3, 0x40, 0x8f, 0x92, 0x9d, 0x38, 0xf5, 0xbc, 0xb6, 0xda, 0x21, 0x10, 0xff, 0xf3, 0xd2,
        0xcd, 0x0c, 0x13, 0xec, 0x5f, 0x97, 0x44, 0x17, 0xc4, 0xa7, 0x7e, 0x3d, 0x64, 0x5d, 0x19, 0x73,
        0x60, 0x81, 0x4f, 0xdc, 0x22, 0x2a, 0x90, 0x88, 0x46, 0xee, 0xb8, 0x14, 0xde, 0x5e, 0x0b, 0xdb,
        0xe0, 0x32, 0x3a, 0x0a, 0x49, 0x06, 0x24, 0x5c, 0xc2, 0xd3, 0xac, 0x62, 0x91, 0x95, 0xe4, 0x79,
        0xe7, 0xc8, 0x37, 0x6d, 0x8d, 0xd5, 0x4e, 0xa9, 0x6c, 0x56, 0xf4, 0xea, 0x65, 0x7a, 0xae, 0x08,
        0xba, 0x78, 0x25, 0x2e, 0x1c, 0xa6, 0xb4, 0xc6, 0xe8, 0xdd, 0x74, 0x1f, 0x4b, 0xbd, 0x8b, 0x8a,
        0x70, 0x3e, 0xb5, 0x66, 0x48, 0x03, 0xf6, 0x0e, 0x61, 0x35, 0x57, 0xb9, 0x86, 0xc1, 0x1d, 0x9e,
        0xe1, 0xf8, 0x98, 0x11, 0x69, 0xd9, 0x8e, 0x94, 0x9b, 0x1e, 0x87, 0xe9, 0xce, 0x55, 0x28, 0xdf,
        0x8c, 0xa1, 0x89, 0x0d, 0xbf, 0xe6, 0x42, 0x68, 0x41, 0x99, 0x2d, 0x0f, 0xb0, 0x54, 0xbb, 0x16,
    )
    private val RCON = intArrayOf(0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40, 0x80)

    fun encrypt(key: ByteArray, nonce: ByteArray, plaintext: ByteArray): ByteArray {
        require(key.size == 32 && nonce.size == 12)
        val rk = expandKey256(key)
        val h = aesEncryptBlock(ByteArray(16), rk)
        val j0 = ByteArray(16)
        nonce.copyInto(j0)
        j0[15] = 1
        val icb = inc32(j0)
        val s = ByteArray(16)
        return try {
            val ciphertext = gctr(rk, icb, plaintext)
            val computedS = ghash(h, ciphertext)
            computedS.copyInto(s)
            computedS.fill(0)
            val tag = gctr(rk, j0, s)
            try {
                ciphertext + tag
            } finally {
                tag.fill(0)
            }
        } finally {
            rk.fill(0)
            h.fill(0)
            j0.fill(0)
            icb.fill(0)
            s.fill(0)
        }
    }

    fun decrypt(key: ByteArray, nonce: ByteArray, ciphertextWithTag: ByteArray): ByteArray {
        require(key.size == 32 && nonce.size == 12 && ciphertextWithTag.size >= 16)
        val rk = expandKey256(key)
        val h = aesEncryptBlock(ByteArray(16), rk)
        val j0 = ByteArray(16)
        nonce.copyInto(j0)
        j0[15] = 1
        val icb = inc32(j0)
        val ctLen = ciphertextWithTag.size - 16
        val ciphertext = ciphertextWithTag.copyOfRange(0, ctLen)
        val providedTag = ciphertextWithTag.copyOfRange(ctLen, ciphertextWithTag.size)
        val s = ghash(h, ciphertext)
        val expectedTag = gctr(rk, j0, s)
        return try {
            var diff = 0
            for (i in 0 until 16) {
                diff = diff or ((providedTag[i].toInt() xor expectedTag[i].toInt()) and 0xFF)
            }
            if (diff != 0) error("AES-256-GCM authentication tag mismatch")
            gctr(rk, icb, ciphertext)
        } finally {
            rk.fill(0)
            h.fill(0)
            j0.fill(0)
            icb.fill(0)
            s.fill(0)
            ciphertext.fill(0)
            providedTag.fill(0)
            expectedTag.fill(0)
        }
    }

    private fun expandKey256(key: ByteArray): IntArray {
        val w = IntArray(60)
        for (i in 0 until 8) {
            w[i] = ((key[i * 4].toInt() and 0xFF) shl 24) or
                ((key[i * 4 + 1].toInt() and 0xFF) shl 16) or
                ((key[i * 4 + 2].toInt() and 0xFF) shl 8) or
                (key[i * 4 + 3].toInt() and 0xFF)
        }
        for (i in 8 until 60) {
            var temp = w[i - 1]
            if (i % 8 == 0) {
                temp = subWord(rotWord(temp)) xor (RCON[i / 8 - 1] shl 24)
            } else if (i % 8 == 4) {
                temp = subWord(temp)
            }
            w[i] = w[i - 8] xor temp
        }
        return w
    }

    private fun rotWord(w: Int): Int = (w shl 8) or (w ushr 24)
    private fun subWord(w: Int): Int =
        (SBOX[(w ushr 24) and 0xFF] shl 24) or
            (SBOX[(w ushr 16) and 0xFF] shl 16) or
            (SBOX[(w ushr 8) and 0xFF] shl 8) or
            SBOX[w and 0xFF]

    private fun aesEncryptBlock(input: ByteArray, rk: IntArray): ByteArray {
        val s = IntArray(16) { input[it].toInt() and 0xFF }
        addRoundKey(s, rk, 0)
        for (round in 1..14) {
            for (i in 0 until 16) s[i] = SBOX[s[i]]
            shiftRows(s)
            if (round < 14) mixColumns(s)
            addRoundKey(s, rk, round * 4)
        }
        return ByteArray(16) { s[it].toByte() }
    }

    private fun addRoundKey(s: IntArray, rk: IntArray, wordOffset: Int) {
        for (c in 0 until 4) {
            val w = rk[wordOffset + c]
            s[c * 4] = s[c * 4] xor ((w ushr 24) and 0xFF)
            s[c * 4 + 1] = s[c * 4 + 1] xor ((w ushr 16) and 0xFF)
            s[c * 4 + 2] = s[c * 4 + 2] xor ((w ushr 8) and 0xFF)
            s[c * 4 + 3] = s[c * 4 + 3] xor (w and 0xFF)
        }
    }

    private fun shiftRows(s: IntArray) {
        var t = s[1]; s[1] = s[5]; s[5] = s[9]; s[9] = s[13]; s[13] = t
        t = s[2]; s[2] = s[10]; s[10] = t; t = s[6]; s[6] = s[14]; s[14] = t
        t = s[15]; s[15] = s[11]; s[11] = s[7]; s[7] = s[3]; s[3] = t
    }

    private fun xtime(a: Int): Int = ((a shl 1) xor (if ((a and 0x80) != 0) 0x1b else 0)) and 0xFF

    private fun mixColumns(s: IntArray) {
        for (c in 0 until 4) {
            val i = c * 4
            val a0 = s[i]; val a1 = s[i + 1]; val a2 = s[i + 2]; val a3 = s[i + 3]
            val t = a0 xor a1 xor a2 xor a3
            s[i] = a0 xor t xor xtime(a0 xor a1)
            s[i + 1] = a1 xor t xor xtime(a1 xor a2)
            s[i + 2] = a2 xor t xor xtime(a2 xor a3)
            s[i + 3] = a3 xor t xor xtime(a3 xor a0)
        }
    }

    private fun inc32(counter: ByteArray): ByteArray {
        val out = counter.copyOf()
        val n = ((out[12].toInt() and 0xFF) shl 24) or
            ((out[13].toInt() and 0xFF) shl 16) or
            ((out[14].toInt() and 0xFF) shl 8) or
            (out[15].toInt() and 0xFF)
        val inc = n + 1
        out[12] = (inc ushr 24).toByte()
        out[13] = (inc ushr 16).toByte()
        out[14] = (inc ushr 8).toByte()
        out[15] = inc.toByte()
        return out
    }

    private fun gctr(rk: IntArray, icb: ByteArray, input: ByteArray): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        val out = ByteArray(input.size)
        var cb = icb.copyOf()
        var offset = 0
        while (offset < input.size) {
            val block = aesEncryptBlock(cb, rk)
            val len = minOf(16, input.size - offset)
            for (i in 0 until len) {
                out[offset + i] = (input[offset + i].toInt() xor block[i].toInt()).toByte()
            }
            cb = inc32(cb)
            offset += len
        }
        return out
    }

    private fun ghash(h: ByteArray, ciphertext: ByteArray): ByteArray {
        var y = ByteArray(16)
        var offset = 0
        while (offset < ciphertext.size) {
            val block = ByteArray(16)
            val len = minOf(16, ciphertext.size - offset)
            ciphertext.copyInto(block, 0, offset, offset + len)
            for (i in 0 until 16) y[i] = (y[i].toInt() xor block[i].toInt()).toByte()
            y = gfMul(y, h)
            offset += 16
        }
        val lenBlock = ByteArray(16)
        val ctBits = ciphertext.size.toLong() * 8L
        for (i in 0 until 8) {
            lenBlock[15 - i] = ((ctBits ushr (i * 8)) and 0xFFL).toByte()
        }
        for (i in 0 until 16) y[i] = (y[i].toInt() xor lenBlock[i].toInt()).toByte()
        return gfMul(y, h)
    }

    private fun gfMul(x: ByteArray, y: ByteArray): ByteArray {
        val z = ByteArray(16)
        val v = y.copyOf()
        for (byteIdx in 0 until 16) {
            val xb = x[byteIdx].toInt() and 0xFF
            for (bit in 7 downTo 0) {
                if (((xb ushr bit) and 1) != 0) {
                    for (i in 0 until 16) z[i] = (z[i].toInt() xor v[i].toInt()).toByte()
                }
                val lsb = v[15].toInt() and 1
                var carry = 0
                for (i in 0 until 16) {
                    val cur = v[i].toInt() and 0xFF
                    v[i] = ((cur ushr 1) or (carry shl 7)).toByte()
                    carry = cur and 1
                }
                if (lsb != 0) {
                    v[0] = (v[0].toInt() xor 0xE1).toByte()
                }
            }
        }
        return z
    }
}
