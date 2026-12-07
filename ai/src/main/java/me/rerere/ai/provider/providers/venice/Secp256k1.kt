package me.rerere.ai.provider.providers.venice

/**
 * Pure Kotlin multiplatform secp256k1 elliptic curve implementation for Venice AI E2EE ECDH.
 *
 * Curve parameters (SEC 2 v2):
 *   y^2 = x^3 + 7 (mod p)
 *   p = FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F
 *   n = FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141
 */
@OptIn(ExperimentalUnsignedTypes::class)
internal object Secp256k1 {
    private val P = uintArrayOf(
        0xFFFFFC2Fu, 0xFFFFFFFEu, 0xFFFFFFFFu, 0xFFFFFFFFu,
        0xFFFFFFFFu, 0xFFFFFFFFu, 0xFFFFFFFFu, 0xFFFFFFFFu,
    )

    // p - 2, used for modular inversion via Fermat's Little Theorem: a^(p-2) mod p
    private val P_MINUS_2 = uintArrayOf(
        0xFFFFFC2Du, 0xFFFFFFFEu, 0xFFFFFFFFu, 0xFFFFFFFFu,
        0xFFFFFFFFu, 0xFFFFFFFFu, 0xFFFFFFFFu, 0xFFFFFFFFu,
    )

    private val N = uintArrayOf(
        0xD0364141u, 0xBFD25E8Cu, 0xAF48A03Bu, 0xBAAEDCE6u,
        0xFFFFFFFEu, 0xFFFFFFFFu, 0xFFFFFFFFu, 0xFFFFFFFFu,
    )

    private val GX = fromHex32("79be667ef9dcbbac55a06295ce870b07029bfcdb2dce28d959f2815b16f81798")
    private val GY = fromHex32("483ada7726a3c4655da4fbfc0e1108a8fd17b448a68554199c47d08ffb10d4b8")
    private val SEVEN = uintArrayOf(7u, 0u, 0u, 0u, 0u, 0u, 0u, 0u)
    private val ONE = uintArrayOf(1u, 0u, 0u, 0u, 0u, 0u, 0u, 0u)
    private val ZERO = uintArrayOf(0u, 0u, 0u, 0u, 0u, 0u, 0u, 0u)

    data class KeyPair(
        val privateKey: ByteArray,
        val publicKeyUncompressed: ByteArray,
    ) {
        val publicKeyHex: String
            get() = publicKeyUncompressed.toLowerHex()

        fun zeroize() {
            privateKey.fill(0)
        }
    }

    private class AffinePoint(val x: UIntArray, val y: UIntArray)
    private class JacobianPoint(val x: UIntArray, val y: UIntArray, val z: UIntArray, val infinity: Boolean = false)

    private val GENERATOR = AffinePoint(GX, GY)
    private val INFINITY = JacobianPoint(ZERO, ZERO, ZERO, infinity = true)

    /**
     * Generates a fresh ephemeral secp256k1 key pair with private key uniformly sampled in [1, n - 1].
     */
    fun generateKeyPair(): KeyPair {
        while (true) {
            val candidate = VeniceCryptoPlatform.randomBytes(32)
            val scalar = bytesToU256(candidate)
            if (!isZero(scalar) && compare(scalar, N) < 0) {
                val pub = publicKeyFromPrivate(candidate)
                return KeyPair(privateKey = candidate, publicKeyUncompressed = pub)
            }
            candidate.fill(0)
        }
    }

    /**
     * Derives the 65-byte uncompressed public key (0x04 || x || y) for a 32-byte private key.
     */
    fun publicKeyFromPrivate(privateKey: ByteArray): ByteArray {
        val scalar = parseValidScalar(privateKey)
        val point = scalarMultiply(scalar, GENERATOR)
        return encodeUncompressed(point)
    }

    /**
     * Computes the 32-byte big-endian ECDH shared secret (x-coordinate of privateKey * peerPublicKey).
     */
    fun ecdh(privateKey: ByteArray, peerPublicKeyUncompressed: ByteArray): ByteArray {
        val scalar = parseValidScalar(privateKey)
        val peerPoint = parseUncompressedPublicKey(peerPublicKeyUncompressed)
        val shared = scalarMultiply(scalar, peerPoint)
        return u256ToBytes(shared.x)
    }

    /**
     * Validates that [publicKeyUncompressed] is a valid 65-byte uncompressed secp256k1 curve point.
     */
    fun isValidUncompressedPublicKey(publicKeyUncompressed: ByteArray): Boolean {
        return runCatching { parseUncompressedPublicKey(publicKeyUncompressed) }.isSuccess
    }

    private fun parseValidScalar(privateKey: ByteArray): UIntArray {
        require(privateKey.size == 32) { "secp256k1 private key must be 32 bytes (got ${privateKey.size})" }
        val scalar = bytesToU256(privateKey)
        require(!isZero(scalar) && compare(scalar, N) < 0) { "secp256k1 private key out of range [1, n-1]" }
        return scalar
    }

    private fun parseUncompressedPublicKey(bytes: ByteArray): AffinePoint {
        require(bytes.size == 65 && bytes[0] == 0x04.toByte()) {
            "Uncompressed secp256k1 public key must be 65 bytes starting with 0x04"
        }
        val x = bytesToU256(bytes, 1)
        val y = bytesToU256(bytes, 33)
        require(compare(x, P) < 0 && compare(y, P) < 0) { "Public key coordinates must be < p" }
        val lhs = mulModP(y, y)
        val rhs = addModP(mulModP(mulModP(x, x), x), SEVEN)
        require(compare(lhs, rhs) == 0) { "Public key point is not on secp256k1 curve" }
        return AffinePoint(x, y)
    }

    private fun encodeUncompressed(point: AffinePoint): ByteArray {
        val out = ByteArray(65)
        out[0] = 0x04
        u256ToBytes(point.x).copyInto(out, 1)
        u256ToBytes(point.y).copyInto(out, 33)
        return out
    }

    private fun scalarMultiply(k: UIntArray, base: AffinePoint): AffinePoint {
        var acc = INFINITY
        for (limbIndex in 7 downTo 0) {
            val limb = k[limbIndex]
            for (bit in 31 downTo 0) {
                if (!acc.infinity) {
                    acc = doubleJacobian(acc)
                }
                if (((limb shr bit) and 1u) != 0u) {
                    acc = addMixed(acc, base)
                }
            }
        }
        require(!acc.infinity) { "Scalar multiplication resulted in point at infinity" }
        return toAffine(acc)
    }

    // dbl-2009-l for short Weierstrass curves with a = 0
    private fun doubleJacobian(p: JacobianPoint): JacobianPoint {
        if (p.infinity || isZero(p.y)) return INFINITY
        val a = mulModP(p.x, p.x)
        val b = mulModP(p.y, p.y)
        val c = mulModP(b, b)
        val xPlusB = addModP(p.x, b)
        val d = mulSmallModP(subModP(subModP(mulModP(xPlusB, xPlusB), a), c), 2u)
        val e = mulSmallModP(a, 3u)
        val f = mulModP(e, e)
        val x3 = subModP(f, mulSmallModP(d, 2u))
        val y3 = subModP(mulModP(e, subModP(d, x3)), mulSmallModP(c, 8u))
        val z3 = mulSmallModP(mulModP(p.y, p.z), 2u)
        return JacobianPoint(x3, y3, z3)
    }

    // madd-2007-bl: Jacobian + Affine
    private fun addMixed(p: JacobianPoint, q: AffinePoint): JacobianPoint {
        if (p.infinity) return JacobianPoint(q.x, q.y, ONE)
        val z1z1 = mulModP(p.z, p.z)
        val u2 = mulModP(q.x, z1z1)
        val s2 = mulModP(q.y, mulModP(p.z, z1z1))
        val h = subModP(u2, p.x)
        val r = subModP(s2, p.y)
        if (isZero(h)) {
            return if (isZero(r)) doubleJacobian(p) else INFINITY
        }
        val hh = mulModP(h, h)
        val hhh = mulModP(h, hh)
        val u1hh = mulModP(p.x, hh)
        val x3 = subModP(subModP(mulModP(r, r), hhh), mulSmallModP(u1hh, 2u))
        val y3 = subModP(mulModP(r, subModP(u1hh, x3)), mulModP(p.y, hhh))
        val z3 = mulModP(p.z, h)
        return JacobianPoint(x3, y3, z3)
    }

    private fun toAffine(p: JacobianPoint): AffinePoint {
        val zInv = invModP(p.z)
        val zInv2 = mulModP(zInv, zInv)
        val zInv3 = mulModP(zInv2, zInv)
        return AffinePoint(mulModP(p.x, zInv2), mulModP(p.y, zInv3))
    }

    private fun addModP(a: UIntArray, b: UIntArray): UIntArray {
        val out = UIntArray(8)
        var carry = 0uL
        for (i in 0 until 8) {
            val sum = a[i].toULong() + b[i].toULong() + carry
            out[i] = sum.toUInt()
            carry = sum shr 32
        }
        return if (carry != 0uL || compare(out, P) >= 0) subRaw(out, P) else out
    }

    private fun subModP(a: UIntArray, b: UIntArray): UIntArray {
        return if (compare(a, b) >= 0) {
            subRaw(a, b)
        } else {
            // (a + P) - b
            val diff = subRaw(b, a)
            subRaw(P, diff)
        }
    }

    private fun mulSmallModP(a: UIntArray, k: UInt): UIntArray {
        val kL = k.toULong()
        val acc = ULongArray(9)
        var carry = 0uL
        for (i in 0 until 8) {
            val prod = a[i].toULong() * kL + carry
            acc[i] = prod and 0xFFFFFFFFuL
            carry = prod shr 32
        }
        acc[8] = carry
        return reduceAcc9(acc)
    }

    private fun mulModP(a: UIntArray, b: UIntArray): UIntArray {
        val prod = ULongArray(16)
        for (i in 0 until 8) {
            val ai = a[i].toULong()
            var carry = 0uL
            for (j in 0 until 8) {
                val sum = prod[i + j] + ai * b[j].toULong() + carry
                prod[i + j] = sum and 0xFFFFFFFFuL
                carry = sum shr 32
            }
            prod[i + 8] += carry
        }

        // Reduce 512-bit prod modulo p = 2^256 - (2^32 + 977)
        val acc = ULongArray(10)
        for (i in 0 until 8) {
            acc[i] = prod[i]
        }
        for (i in 0 until 8) {
            val hi = prod[i + 8]
            acc[i] += hi * 977uL
            acc[i + 1] += hi
        }
        var carry = 0uL
        for (i in 0 until 10) {
            val sum = acc[i] + carry
            acc[i] = sum and 0xFFFFFFFFuL
            carry = sum shr 32
        }
        val overflow = (acc[9] shl 32) or acc[8]
        acc[8] = 0uL
        acc[9] = 0uL
        if (overflow != 0uL) {
            acc[0] += overflow * 977uL
            acc[1] += overflow
        }
        return reduceAcc9(acc)
    }

    private fun reduceAcc9(acc: ULongArray): UIntArray {
        while (true) {
            var carry = 0uL
            for (i in 0 until 8) {
                val sum = acc[i] + carry
                acc[i] = sum and 0xFFFFFFFFuL
                carry = sum shr 32
            }
            val ov = carry + (if (acc.size > 8) acc[8] else 0uL)
            if (acc.size > 8) acc[8] = 0uL
            if (ov == 0uL) break
            acc[0] += ov * 977uL
            acc[1] += ov
        }
        var out = UIntArray(8) { acc[it].toUInt() }
        while (compare(out, P) >= 0) {
            out = subRaw(out, P)
        }
        return out
    }

    private fun invModP(a: UIntArray): UIntArray {
        require(!isZero(a)) { "Cannot invert zero modulo p" }
        var result = ONE
        var base = a
        for (limbIndex in 0 until 8) {
            val limb = P_MINUS_2[limbIndex]
            for (bit in 0 until 32) {
                if (((limb shr bit) and 1u) != 0u) {
                    result = mulModP(result, base)
                }
                base = mulModP(base, base)
            }
        }
        return result
    }

    private fun subRaw(a: UIntArray, b: UIntArray): UIntArray {
        val out = UIntArray(8)
        var borrow = 0L
        for (i in 0 until 8) {
            val diff = a[i].toLong() - b[i].toLong() - borrow
            if (diff < 0) {
                out[i] = (diff + 0x1_0000_0000L).toUInt()
                borrow = 1L
            } else {
                out[i] = diff.toUInt()
                borrow = 0L
            }
        }
        return out
    }

    private fun compare(a: UIntArray, b: UIntArray): Int {
        for (i in 7 downTo 0) {
            if (a[i] != b[i]) return if (a[i] > b[i]) 1 else -1
        }
        return 0
    }

    private fun isZero(a: UIntArray): Boolean {
        for (i in 0 until 8) {
            if (a[i] != 0u) return false
        }
        return true
    }

    private fun bytesToU256(bytes: ByteArray, offset: Int = 0): UIntArray {
        val limbs = UIntArray(8)
        for (i in 0 until 8) {
            val base = offset + (7 - i) * 4
            limbs[i] = ((bytes[base].toUInt() and 0xFFu) shl 24) or
                ((bytes[base + 1].toUInt() and 0xFFu) shl 16) or
                ((bytes[base + 2].toUInt() and 0xFFu) shl 8) or
                (bytes[base + 3].toUInt() and 0xFFu)
        }
        return limbs
    }

    private fun u256ToBytes(limbs: UIntArray): ByteArray {
        val out = ByteArray(32)
        for (i in 0 until 8) {
            val limb = limbs[7 - i]
            out[i * 4] = (limb shr 24).toByte()
            out[i * 4 + 1] = (limb shr 16).toByte()
            out[i * 4 + 2] = (limb shr 8).toByte()
            out[i * 4 + 3] = limb.toByte()
        }
        return out
    }

    private fun fromHex32(hex: String): UIntArray = bytesToU256(hex.hexToByteArray())
}

internal fun ByteArray.toLowerHex(): String {
    val chars = CharArray(size * 2)
    val hexDigits = "0123456789abcdef"
    for (i in indices) {
        val v = this[i].toInt() and 0xFF
        chars[i * 2] = hexDigits[v ushr 4]
        chars[i * 2 + 1] = hexDigits[v and 0x0F]
    }
    return chars.concatToString()
}

internal fun String.hexToByteArray(): ByteArray {
    val clean = removePrefix("0x").removePrefix("0X")
    require(clean.length % 2 == 0) { "Hex string must have even length" }
    val out = ByteArray(clean.length / 2)
    for (i in out.indices) {
        val hi = hexNibble(clean[i * 2])
        val lo = hexNibble(clean[i * 2 + 1])
        require(hi >= 0 && lo >= 0) { "Invalid hex character in string" }
        out[i] = ((hi shl 4) or lo).toByte()
    }
    return out
}

private fun hexNibble(ch: Char): Int = when (ch) {
    in '0'..'9' -> ch - '0'
    in 'a'..'f' -> ch - 'a' + 10
    in 'A'..'F' -> ch - 'A' + 10
    else -> -1
}
