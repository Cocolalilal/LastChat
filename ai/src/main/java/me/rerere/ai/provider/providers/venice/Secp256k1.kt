package me.rerere.ai.provider.providers.venice

/**
 * Pure Kotlin multiplatform secp256k1 elliptic curve implementation for Venice AI E2EE ECDH.
 *
 * Curve parameters (SEC 2 v2):
 *   y^2 = x^3 + 7 (mod p)
 *   p = FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F
 *   n = FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141
 *
 * Designed for streaming E2EE throughput:
 * - Zero heap allocations inside field / Jacobian point inner loops via reusable Scratch buffers
 * - Dedicated squaring (sqrModP) + optimal 255-sqr / 15-mul secp256k1 addition chain inversion
 * - 4-bit fixed-window scalar multiplication with constant-time table lookup & Montgomery batch inversion
 * - Precomputed 64x15 generator table for fast ephemeral key generation
 * - Automatic zeroization of scalar limbs and intermediate buffers
 */
@OptIn(ExperimentalUnsignedTypes::class)
internal object Secp256k1 {
    private val P = uintArrayOf(
        0xFFFFFC2Fu, 0xFFFFFFFEu, 0xFFFFFFFFu, 0xFFFFFFFFu,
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

    class KeyPair(
        val privateKey: ByteArray,
        val publicKeyUncompressed: ByteArray,
    ) {
        val publicKeyHex: String
            get() = publicKeyUncompressed.toLowerHex()

        fun zeroize() {
            privateKey.fill(0)
        }

        override fun toString(): String =
            "Secp256k1.KeyPair(publicKey=${publicKeyHex.take(12)}..., privateKey=[REDACTED])"
    }

    class ParsedPublicKey internal constructor(
        internal val x: UIntArray,
        internal val y: UIntArray,
    )

    private class Scratch {
        val prod = ULongArray(16)
        val acc = ULongArray(10)
        val modTmp = UIntArray(8)

        // invModP slots
        val invX = UIntArray(8)
        val invX2 = UIntArray(8)
        val invX3 = UIntArray(8)
        val invX22 = UIntArray(8)
        val invX44 = UIntArray(8)
        val invT0 = UIntArray(8)
        val invT1 = UIntArray(8)

        // Point op slots
        val a = UIntArray(8)
        val b = UIntArray(8)
        val c = UIntArray(8)
        val d = UIntArray(8)
        val e = UIntArray(8)
        val f = UIntArray(8)
        val t0 = UIntArray(8)
        val t1 = UIntArray(8)
        val z1z1 = UIntArray(8)
        val u2 = UIntArray(8)
        val s2 = UIntArray(8)
        val h = UIntArray(8)
        val r = UIntArray(8)
        val hh = UIntArray(8)
        val hhh = UIntArray(8)
        val u1hh = UIntArray(8)

        // Scalar multiply accumulator & selection slots
        val accX = UIntArray(8)
        val accY = UIntArray(8)
        val accZ = UIntArray(8)
        val sumX = UIntArray(8)
        val sumY = UIntArray(8)
        val sumZ = UIntArray(8)
        val qx = UIntArray(8)
        val qy = UIntArray(8)
        val zInv = UIntArray(8)
        val zInv2 = UIntArray(8)
        val zInv3 = UIntArray(8)

        fun clear() {
            prod.fill(0uL)
            acc.fill(0uL)
            modTmp.fill(0u)
            invX.fill(0u); invX2.fill(0u); invX3.fill(0u); invX22.fill(0u); invX44.fill(0u)
            invT0.fill(0u); invT1.fill(0u)
            a.fill(0u); b.fill(0u); c.fill(0u); d.fill(0u); e.fill(0u); f.fill(0u)
            t0.fill(0u); t1.fill(0u)
            z1z1.fill(0u); u2.fill(0u); s2.fill(0u); h.fill(0u); r.fill(0u)
            hh.fill(0u); hhh.fill(0u); u1hh.fill(0u)
            accX.fill(0u); accY.fill(0u); accZ.fill(0u)
            sumX.fill(0u); sumY.fill(0u); sumZ.fill(0u)
            qx.fill(0u); qy.fill(0u)
            zInv.fill(0u); zInv2.fill(0u); zInv3.fill(0u)
        }
    }

    // 64 x 15 affine multiples of (16^w)*G for w in 0..63, multiplier m in 1..15 (stored at index m - 1).
    private class GeneratorTables(
        val x: Array<Array<UIntArray>>,
        val y: Array<Array<UIntArray>>,
    )

    private val generatorTables: GeneratorTables by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildGeneratorTables()
    }

    private fun buildGeneratorTables(): GeneratorTables {
        val scratch = Scratch()
        val jx = Array(64) { Array(15) { UIntArray(8) } }
        val jy = Array(64) { Array(15) { UIntArray(8) } }
        val jz = Array(64) { Array(15) { UIntArray(8) } }

        val curX = UIntArray(8)
        val curY = UIntArray(8)
        val curZ = UIntArray(8)
        val nextX = UIntArray(8)
        val nextY = UIntArray(8)
        val nextZ = UIntArray(8)

        copyLimbs(curX, GX)
        copyLimbs(curY, GY)
        copyLimbs(curZ, ONE)

        for (w in 0 until 64) {
            // Index 0 -> 1 * base_w
            copyLimbs(jx[w][0], curX)
            copyLimbs(jy[w][0], curY)
            copyLimbs(jz[w][0], curZ)

            // Index 1 -> 2 * base_w
            doubleJacobian(jx[w][1], jy[w][1], jz[w][1], curX, curY, curZ, scratch)

            // Indices 2..14 -> (m + 1) * base_w using Jacobian add with m = 2..14
            for (m in 2 until 15) {
                addJacobian(
                    jx[w][m], jy[w][m], jz[w][m],
                    jx[w][m - 1], jy[w][m - 1], jz[w][m - 1],
                    curX, curY, curZ,
                    scratch,
                )
            }

            if (w < 63) {
                // base_{w+1} = 16 * base_w = double(8 * base_w) = double(table[7])
                doubleJacobian(nextX, nextY, nextZ, jx[w][7], jy[w][7], jz[w][7], scratch)
                copyLimbs(curX, nextX)
                copyLimbs(curY, nextY)
                copyLimbs(curZ, nextZ)
            }
        }

        // Batch invert all 64 * 15 Z coordinates with a single invModP call
        val total = 64 * 15
        val prods = Array(total) { UIntArray(8) }
        copyLimbs(prods[0], jz[0][0])
        for (idx in 1 until total) {
            val w = idx / 15
            val m = idx % 15
            mulModP(prods[idx], prods[idx - 1], jz[w][m], scratch)
        }

        val invAll = UIntArray(8)
        invModP(invAll, prods[total - 1], scratch)

        val ax = Array(64) { Array(15) { UIntArray(8) } }
        val ay = Array(64) { Array(15) { UIntArray(8) } }
        for (idx in total - 1 downTo 0) {
            val w = idx / 15
            val m = idx % 15
            if (idx > 0) {
                mulModP(scratch.zInv, invAll, prods[idx - 1], scratch)
                mulModP(invAll, invAll, jz[w][m], scratch)
            } else {
                copyLimbs(scratch.zInv, invAll)
            }
            sqrModP(scratch.zInv2, scratch.zInv, scratch)
            mulModP(scratch.zInv3, scratch.zInv2, scratch.zInv, scratch)
            mulModP(ax[w][m], jx[w][m], scratch.zInv2, scratch)
            mulModP(ay[w][m], jy[w][m], scratch.zInv3, scratch)
        }
        scratch.clear()
        return GeneratorTables(ax, ay)
    }

    /**
     * Generates a fresh ephemeral secp256k1 key pair with private key uniformly sampled in [1, n - 1].
     */
    fun generateKeyPair(): KeyPair {
        val scalar = UIntArray(8)
        while (true) {
            val candidate = VeniceCryptoPlatform.randomBytes(32)
            bytesToU256Into(scalar, candidate)
            if (!isZero(scalar) && compare(scalar, N) < 0) {
                val pub = try {
                    publicKeyFromScalar(scalar)
                } finally {
                    scalar.fill(0u)
                }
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
        return try {
            publicKeyFromScalar(scalar)
        } finally {
            scalar.fill(0u)
        }
    }

    /**
     * Parses and validates a 65-byte uncompressed secp256k1 public key (0x04 || x || y)
     * for reuse across multiple ECDH encryptions.
     */
    fun parsePublicKey(publicKeyUncompressed: ByteArray): ParsedPublicKey {
        require(publicKeyUncompressed.size == 65 && publicKeyUncompressed[0] == 0x04.toByte()) {
            "Uncompressed secp256k1 public key must be 65 bytes starting with 0x04"
        }
        val x = UIntArray(8)
        val y = UIntArray(8)
        bytesToU256Into(x, publicKeyUncompressed, 1)
        bytesToU256Into(y, publicKeyUncompressed, 33)
        require(compare(x, P) < 0 && compare(y, P) < 0) { "Public key coordinates must be < p" }
        val scratch = Scratch()
        return try {
            val lhs = scratch.a
            val rhs = scratch.b
            sqrModP(lhs, y, scratch)
            sqrModP(rhs, x, scratch)
            mulModP(rhs, rhs, x, scratch)
            addModP(rhs, rhs, SEVEN, scratch)
            require(compare(lhs, rhs) == 0) { "Public key point is not on secp256k1 curve" }
            ParsedPublicKey(x, y)
        } finally {
            scratch.clear()
        }
    }

    /**
     * Computes the 32-byte big-endian ECDH shared secret (x-coordinate of privateKey * peerPublicKey).
     */
    fun ecdh(privateKey: ByteArray, peerPublicKeyUncompressed: ByteArray): ByteArray {
        val peer = parsePublicKey(peerPublicKeyUncompressed)
        return ecdh(privateKey, peer)
    }

    /**
     * Computes the 32-byte big-endian ECDH shared secret against a pre-validated [ParsedPublicKey].
     */
    fun ecdh(privateKey: ByteArray, peerPublicKey: ParsedPublicKey): ByteArray {
        val scalar = parseValidScalar(privateKey)
        val scratch = Scratch()
        return try {
            scalarMultiplyVariableBase(scalar, peerPublicKey, scratch)
            u256ToBytes(scratch.a)
        } finally {
            scalar.fill(0u)
            scratch.clear()
        }
    }

    /**
     * Validates that [publicKeyUncompressed] is a valid 65-byte uncompressed secp256k1 curve point.
     */
    fun isValidUncompressedPublicKey(publicKeyUncompressed: ByteArray): Boolean {
        return runCatching { parsePublicKey(publicKeyUncompressed) }.isSuccess
    }

    private fun publicKeyFromScalar(scalar: UIntArray): ByteArray {
        val tables = generatorTables
        val scratch = Scratch()
        return try {
            var accInfinity = 1u
            scratch.accX.fill(0u)
            scratch.accY.fill(0u)
            scratch.accZ.fill(0u)

            for (w in 0 until 64) {
                val limb = scalar[w ushr 3]
                val nibble = (limb shr ((w and 7) * 4)) and 0xFu
                val nibbleZeroMask = ctEqualMask(nibble, 0u)
                val nibbleNonZeroMask = nibbleZeroMask.inv()

                scratch.qx.fill(0u)
                scratch.qy.fill(0u)
                val wx = tables.x[w]
                val wy = tables.y[w]
                for (m in 0 until 15) {
                    val matchMask = ctEqualMask(nibble, (m + 1).toUInt())
                    val tx = wx[m]
                    val ty = wy[m]
                    for (i in 0 until 8) {
                        scratch.qx[i] = scratch.qx[i] or (tx[i] and matchMask)
                        scratch.qy[i] = scratch.qy[i] or (ty[i] and matchMask)
                    }
                }

                addMixedJacobian(
                    scratch.sumX, scratch.sumY, scratch.sumZ,
                    scratch.accX, scratch.accY, scratch.accZ,
                    scratch.qx, scratch.qy,
                    scratch,
                )

                val isFirstMask = ctEqualMask(accInfinity, 1u)
                val takeQ = nibbleNonZeroMask and isFirstMask
                val takeSum = nibbleNonZeroMask and isFirstMask.inv()
                val keepAcc = nibbleZeroMask

                for (i in 0 until 8) {
                    scratch.accX[i] = (scratch.accX[i] and keepAcc) or (scratch.qx[i] and takeQ) or (scratch.sumX[i] and takeSum)
                    scratch.accY[i] = (scratch.accY[i] and keepAcc) or (scratch.qy[i] and takeQ) or (scratch.sumY[i] and takeSum)
                    scratch.accZ[i] = (scratch.accZ[i] and keepAcc) or (ONE[i] and takeQ) or (scratch.sumZ[i] and takeSum)
                }
                accInfinity = accInfinity and (nibbleZeroMask and 1u)
            }

            require(accInfinity == 0u) { "Scalar multiplication resulted in point at infinity" }
            invModP(scratch.zInv, scratch.accZ, scratch)
            sqrModP(scratch.zInv2, scratch.zInv, scratch)
            mulModP(scratch.zInv3, scratch.zInv2, scratch.zInv, scratch)
            mulModP(scratch.a, scratch.accX, scratch.zInv2, scratch)
            mulModP(scratch.b, scratch.accY, scratch.zInv3, scratch)

            val out = ByteArray(65)
            out[0] = 0x04
            u256ToBytesInto(out, 1, scratch.a)
            u256ToBytesInto(out, 33, scratch.b)
            out
        } finally {
            scratch.clear()
        }
    }

    // Outputs affine x in scratch.a
    private fun scalarMultiplyVariableBase(
        k: UIntArray,
        base: ParsedPublicKey,
        scratch: Scratch,
    ) {
        // Build 4-bit window table: [1P..15P] converted to affine via Montgomery batch inversion
        val jx = Array(15) { UIntArray(8) }
        val jy = Array(15) { UIntArray(8) }
        val jz = Array(15) { UIntArray(8) }
        copyLimbs(jx[0], base.x)
        copyLimbs(jy[0], base.y)
        copyLimbs(jz[0], ONE)

        doubleAffineToJacobian(jx[1], jy[1], jz[1], base.x, base.y, scratch)
        for (m in 2 until 15) {
            addMixedJacobian(
                jx[m], jy[m], jz[m],
                jx[m - 1], jy[m - 1], jz[m - 1],
                base.x, base.y,
                scratch,
            )
        }

        val ax = Array(15) { UIntArray(8) }
        val ay = Array(15) { UIntArray(8) }
        val prods = Array(15) { UIntArray(8) }
        try {
            copyLimbs(ax[0], base.x)
            copyLimbs(ay[0], base.y)
            copyLimbs(prods[1], jz[1])
            for (m in 2 until 15) {
                mulModP(prods[m], prods[m - 1], jz[m], scratch)
            }
            val invAll = scratch.t0
            invModP(invAll, prods[14], scratch)
            for (m in 14 downTo 1) {
                if (m > 1) {
                    mulModP(scratch.zInv, invAll, prods[m - 1], scratch)
                    mulModP(invAll, invAll, jz[m], scratch)
                } else {
                    copyLimbs(scratch.zInv, invAll)
                }
                sqrModP(scratch.zInv2, scratch.zInv, scratch)
                mulModP(scratch.zInv3, scratch.zInv2, scratch.zInv, scratch)
                mulModP(ax[m], jx[m], scratch.zInv2, scratch)
                mulModP(ay[m], jy[m], scratch.zInv3, scratch)
            }

            var accInfinity = 1u
            scratch.accX.fill(0u)
            scratch.accY.fill(0u)
            scratch.accZ.fill(0u)

            for (w in 63 downTo 0) {
                if (w < 63) {
                    repeat(4) {
                        doubleJacobian(
                            scratch.accX, scratch.accY, scratch.accZ,
                            scratch.accX, scratch.accY, scratch.accZ,
                            scratch,
                        )
                    }
                }
                val limb = k[w ushr 3]
                val nibble = (limb shr ((w and 7) * 4)) and 0xFu
                val nibbleZeroMask = ctEqualMask(nibble, 0u)
                val nibbleNonZeroMask = nibbleZeroMask.inv()

                scratch.qx.fill(0u)
                scratch.qy.fill(0u)
                for (m in 0 until 15) {
                    val matchMask = ctEqualMask(nibble, (m + 1).toUInt())
                    val tx = ax[m]
                    val ty = ay[m]
                    for (i in 0 until 8) {
                        scratch.qx[i] = scratch.qx[i] or (tx[i] and matchMask)
                        scratch.qy[i] = scratch.qy[i] or (ty[i] and matchMask)
                    }
                }

                addMixedJacobian(
                    scratch.sumX, scratch.sumY, scratch.sumZ,
                    scratch.accX, scratch.accY, scratch.accZ,
                    scratch.qx, scratch.qy,
                    scratch,
                )

                val isFirstMask = ctEqualMask(accInfinity, 1u)
                val takeQ = nibbleNonZeroMask and isFirstMask
                val takeSum = nibbleNonZeroMask and isFirstMask.inv()
                val keepAcc = nibbleZeroMask

                for (i in 0 until 8) {
                    scratch.accX[i] = (scratch.accX[i] and keepAcc) or (scratch.qx[i] and takeQ) or (scratch.sumX[i] and takeSum)
                    scratch.accY[i] = (scratch.accY[i] and keepAcc) or (scratch.qy[i] and takeQ) or (scratch.sumY[i] and takeSum)
                    scratch.accZ[i] = (scratch.accZ[i] and keepAcc) or (ONE[i] and takeQ) or (scratch.sumZ[i] and takeSum)
                }
                accInfinity = accInfinity and (nibbleZeroMask and 1u)
            }

            require(accInfinity == 0u) { "Scalar multiplication resulted in point at infinity" }
            invModP(scratch.zInv, scratch.accZ, scratch)
            sqrModP(scratch.zInv2, scratch.zInv, scratch)
            mulModP(scratch.a, scratch.accX, scratch.zInv2, scratch)
        } finally {
            jx.forEach { it.fill(0u) }
            jy.forEach { it.fill(0u) }
            jz.forEach { it.fill(0u) }
            ax.forEach { it.fill(0u) }
            ay.forEach { it.fill(0u) }
            prods.forEach { it.fill(0u) }
        }
    }

    private fun parseValidScalar(privateKey: ByteArray): UIntArray {
        require(privateKey.size == 32) { "secp256k1 private key must be 32 bytes (got ${privateKey.size})" }
        val scalar = UIntArray(8)
        bytesToU256Into(scalar, privateKey)
        require(!isZero(scalar) && compare(scalar, N) < 0) { "secp256k1 private key out of range [1, n-1]" }
        return scalar
    }

    private fun doubleAffineToJacobian(
        outX: UIntArray,
        outY: UIntArray,
        outZ: UIntArray,
        px: UIntArray,
        py: UIntArray,
        scratch: Scratch,
    ) {
        doubleJacobian(outX, outY, outZ, px, py, ONE, scratch)
    }

    // dbl-2009-l for short Weierstrass curves with a = 0; safe when out aliases p
    private fun doubleJacobian(
        outX: UIntArray,
        outY: UIntArray,
        outZ: UIntArray,
        px: UIntArray,
        py: UIntArray,
        pz: UIntArray,
        scratch: Scratch,
    ) {
        sqrModP(scratch.a, px, scratch)                  // A = X1^2
        sqrModP(scratch.b, py, scratch)                  // B = Y1^2
        sqrModP(scratch.c, scratch.b, scratch)           // C = B^2
        addModP(scratch.t0, px, scratch.b, scratch)      // X1 + B
        sqrModP(scratch.t0, scratch.t0, scratch)         // (X1 + B)^2
        subModP(scratch.t0, scratch.t0, scratch.a, scratch)
        subModP(scratch.t0, scratch.t0, scratch.c, scratch)
        addModP(scratch.d, scratch.t0, scratch.t0, scratch) // D = 2*((X1 + B)^2 - A - C)
        mulSmallModP(scratch.e, scratch.a, 3u, scratch)  // E = 3*A
        sqrModP(scratch.f, scratch.e, scratch)           // F = E^2
        addModP(scratch.t0, scratch.d, scratch.d, scratch) // 2*D
        mulModP(scratch.t1, py, pz, scratch)             // Y1*Z1 (compute before outY/outZ overwrite)
        subModP(outX, scratch.f, scratch.t0, scratch)    // X3 = F - 2*D
        subModP(scratch.t0, scratch.d, outX, scratch)    // D - X3
        mulModP(scratch.t0, scratch.e, scratch.t0, scratch) // E*(D - X3)
        mulSmallModP(scratch.c, scratch.c, 8u, scratch)  // 8*C
        subModP(outY, scratch.t0, scratch.c, scratch)    // Y3 = E*(D - X3) - 8*C
        addModP(outZ, scratch.t1, scratch.t1, scratch)   // Z3 = 2*Y1*Z1
    }

    // madd-2007-bl: Jacobian (px, py, pz) + Affine (qx, qy)
    private fun addMixedJacobian(
        outX: UIntArray,
        outY: UIntArray,
        outZ: UIntArray,
        px: UIntArray,
        py: UIntArray,
        pz: UIntArray,
        qx: UIntArray,
        qy: UIntArray,
        scratch: Scratch,
    ) {
        sqrModP(scratch.z1z1, pz, scratch)               // Z1Z1 = Z1^2
        mulModP(scratch.u2, qx, scratch.z1z1, scratch)   // U2 = X2*Z1Z1
        mulModP(scratch.t0, pz, scratch.z1z1, scratch)   // Z1*Z1Z1
        mulModP(scratch.s2, qy, scratch.t0, scratch)     // S2 = Y2*Z1*Z1Z1
        subModP(scratch.h, scratch.u2, px, scratch)      // H = U2 - X1
        subModP(scratch.r, scratch.s2, py, scratch)      // R = S2 - Y1
        sqrModP(scratch.hh, scratch.h, scratch)          // HH = H^2
        mulModP(scratch.hhh, scratch.h, scratch.hh, scratch) // HHH = H*HH
        mulModP(scratch.u1hh, px, scratch.hh, scratch)   // U1*HH
        mulModP(scratch.t1, py, scratch.hhh, scratch)    // Y1*HHH
        mulModP(outZ, pz, scratch.h, scratch)            // Z3 = Z1*H
        sqrModP(outX, scratch.r, scratch)                // R^2
        subModP(outX, outX, scratch.hhh, scratch)        // R^2 - HHH
        addModP(scratch.t0, scratch.u1hh, scratch.u1hh, scratch) // 2*U1*HH
        subModP(outX, outX, scratch.t0, scratch)         // X3 = R^2 - HHH - 2*U1*HH
        subModP(scratch.t0, scratch.u1hh, outX, scratch)   // U1*HH - X3
        mulModP(outY, scratch.r, scratch.t0, scratch)    // R*(U1*HH - X3)
        subModP(outY, outY, scratch.t1, scratch)         // Y3 = R*(U1*HH - X3) - Y1*HHH
    }

    // Full Jacobian addition for precomputing generator tables during lazy init
    private fun addJacobian(
        outX: UIntArray,
        outY: UIntArray,
        outZ: UIntArray,
        px: UIntArray,
        py: UIntArray,
        pz: UIntArray,
        qx: UIntArray,
        qy: UIntArray,
        qz: UIntArray,
        scratch: Scratch,
    ) {
        sqrModP(scratch.z1z1, pz, scratch)
        sqrModP(scratch.a, qz, scratch)                  // Z2Z2
        mulModP(scratch.b, px, scratch.a, scratch)       // U1 = X1*Z2Z2
        mulModP(scratch.u2, qx, scratch.z1z1, scratch)   // U2 = X2*Z1Z1
        mulModP(scratch.t0, qz, scratch.a, scratch)      // Z2^3
        mulModP(scratch.c, py, scratch.t0, scratch)      // S1 = Y1*Z2^3
        mulModP(scratch.t0, pz, scratch.z1z1, scratch)   // Z1^3
        mulModP(scratch.s2, qy, scratch.t0, scratch)     // S2 = Y2*Z1^3
        subModP(scratch.h, scratch.u2, scratch.b, scratch) // H = U2 - U1
        subModP(scratch.r, scratch.s2, scratch.c, scratch) // R = S2 - S1
        sqrModP(scratch.hh, scratch.h, scratch)          // HH
        mulModP(scratch.hhh, scratch.h, scratch.hh, scratch) // HHH
        mulModP(scratch.u1hh, scratch.b, scratch.hh, scratch) // V = U1*HH
        sqrModP(outX, scratch.r, scratch)
        subModP(outX, outX, scratch.hhh, scratch)
        addModP(scratch.t0, scratch.u1hh, scratch.u1hh, scratch)
        subModP(outX, outX, scratch.t0, scratch)
        subModP(scratch.t0, scratch.u1hh, outX, scratch)
        mulModP(outY, scratch.r, scratch.t0, scratch)
        mulModP(scratch.t1, scratch.c, scratch.hhh, scratch)
        subModP(outY, outY, scratch.t1, scratch)
        mulModP(outZ, pz, qz, scratch)
        mulModP(outZ, outZ, scratch.h, scratch)
    }

    // Optimal secp256k1 addition chain for a^(p-2) mod p (255 squarings, 15 multiplications).
    // Safe when out aliases a.
    private fun invModP(out: UIntArray, a: UIntArray, scratch: Scratch) {
        copyLimbs(scratch.invX, a)
        val x = scratch.invX
        val x2 = scratch.invX2
        val x3 = scratch.invX3
        val x22 = scratch.invX22
        val x44 = scratch.invX44
        val t0 = scratch.invT0
        val t1 = scratch.invT1

        // x2 = x^(2^2 - 1)
        sqrModP(x2, x, scratch)
        mulModP(x2, x2, x, scratch)

        // x3 = x^(2^3 - 1)
        sqrModP(x3, x2, scratch)
        mulModP(x3, x3, x, scratch)

        // x6 = x^(2^6 - 1)
        sqrNModP(t0, x3, 3, scratch)
        mulModP(t0, t0, x3, scratch)

        // x9 = x^(2^9 - 1)
        sqrNModP(t0, t0, 3, scratch)
        mulModP(t0, t0, x3, scratch)

        // x11 = x^(2^11 - 1)
        sqrNModP(t0, t0, 2, scratch)
        mulModP(t0, t0, x2, scratch)

        // x22 = x^(2^22 - 1)
        sqrNModP(x22, t0, 11, scratch)
        mulModP(x22, x22, t0, scratch)

        // x44 = x^(2^44 - 1)
        sqrNModP(x44, x22, 22, scratch)
        mulModP(x44, x44, x22, scratch)

        // x88 = x^(2^88 - 1)
        sqrNModP(t0, x44, 44, scratch)
        mulModP(t0, t0, x44, scratch)

        // x176 = x^(2^176 - 1)
        sqrNModP(t1, t0, 88, scratch)
        mulModP(t1, t1, t0, scratch)

        // x220 = x^(2^220 - 1)
        sqrNModP(t1, t1, 44, scratch)
        mulModP(t1, t1, x44, scratch)

        // x223 = x^(2^223 - 1)
        sqrNModP(t1, t1, 3, scratch)
        mulModP(t1, t1, x3, scratch)

        // Combine lower bits of p - 2: ...0_1111111111111111111111_00001_011_01
        sqrNModP(t1, t1, 23, scratch)
        mulModP(t1, t1, x22, scratch)

        sqrNModP(t1, t1, 5, scratch)
        mulModP(t1, t1, x, scratch)

        sqrNModP(t1, t1, 3, scratch)
        mulModP(t1, t1, x2, scratch)

        sqrNModP(out, t1, 2, scratch)
        mulModP(out, out, x, scratch)
    }

    private fun sqrNModP(out: UIntArray, a: UIntArray, count: Int, scratch: Scratch) {
        sqrModP(out, a, scratch)
        for (i in 1 until count) {
            sqrModP(out, out, scratch)
        }
    }

    private fun addModP(out: UIntArray, a: UIntArray, b: UIntArray, scratch: Scratch) {
        var carry = 0uL
        for (i in 0 until 8) {
            val sum = a[i].toULong() + b[i].toULong() + carry
            out[i] = sum.toUInt()
            carry = sum shr 32
        }
        val tmp = scratch.modTmp
        var borrow = 0L
        for (i in 0 until 8) {
            val diff = out[i].toLong() - P[i].toLong() - borrow
            tmp[i] = diff.toUInt()
            borrow = (diff shr 63) and 1L
        }
        val useSub = (carry.toInt() and 1) or (1 - (borrow.toInt() and 1))
        val mask = (0 - useSub).toUInt()
        val keep = mask.inv()
        for (i in 0 until 8) {
            out[i] = (out[i] and keep) or (tmp[i] and mask)
        }
    }

    private fun subModP(out: UIntArray, a: UIntArray, b: UIntArray, @Suppress("UNUSED_PARAMETER") scratch: Scratch) {
        var borrow = 0L
        for (i in 0 until 8) {
            val diff = a[i].toLong() - b[i].toLong() - borrow
            out[i] = diff.toUInt()
            borrow = (diff shr 63) and 1L
        }
        val mask = (0L - borrow).toUInt().toULong()
        var carry = 0uL
        for (i in 0 until 8) {
            val sum = out[i].toULong() + (P[i].toULong() and mask) + carry
            out[i] = sum.toUInt()
            carry = sum shr 32
        }
    }

    private fun mulSmallModP(out: UIntArray, a: UIntArray, k: UInt, scratch: Scratch) {
        val acc = scratch.acc
        val kL = k.toULong()
        var carry = 0uL
        for (i in 0 until 8) {
            val prod = a[i].toULong() * kL + carry
            acc[i] = prod and 0xFFFFFFFFuL
            carry = prod shr 32
        }
        acc[8] = carry
        acc[9] = 0uL
        reduceAccToOut(out, scratch)
    }

    private fun sqrModP(out: UIntArray, a: UIntArray, scratch: Scratch) {
        val prod = scratch.prod
        prod.fill(0uL)

        // Off-diagonal cross products i < j
        for (i in 0 until 7) {
            val ai = a[i].toULong()
            var carry = 0uL
            for (j in i + 1 until 8) {
                val sum = prod[i + j] + ai * a[j].toULong() + carry
                prod[i + j] = sum and 0xFFFFFFFFuL
                carry = sum shr 32
            }
            prod[i + 8] += carry
        }

        // Double the cross products across limbs 1..15
        var dblCarry = 0uL
        for (i in 1 until 15) {
            val shifted = (prod[i] shl 1) or dblCarry
            prod[i] = shifted and 0xFFFFFFFFuL
            dblCarry = shifted shr 32
        }
        prod[15] = dblCarry

        // Add diagonal squares a[i]^2
        var diagCarry = 0uL
        for (i in 0 until 8) {
            val ai = a[i].toULong()
            val sq = ai * ai
            val lo = prod[2 * i] + (sq and 0xFFFFFFFFuL) + diagCarry
            prod[2 * i] = lo and 0xFFFFFFFFuL
            val hi = prod[2 * i + 1] + (sq shr 32) + (lo shr 32)
            prod[2 * i + 1] = hi and 0xFFFFFFFFuL
            diagCarry = hi shr 32
        }

        reduceProd512ToOut(out, scratch)
    }

    private fun mulModP(out: UIntArray, a: UIntArray, b: UIntArray, scratch: Scratch) {
        val prod = scratch.prod
        prod.fill(0uL)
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
        reduceProd512ToOut(out, scratch)
    }

    private fun reduceProd512ToOut(out: UIntArray, scratch: Scratch) {
        val prod = scratch.prod
        val acc = scratch.acc
        for (i in 0 until 8) {
            acc[i] = prod[i]
        }
        acc[8] = 0uL
        acc[9] = 0uL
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
        reduceAccToOut(out, scratch)
    }

    private fun reduceAccToOut(out: UIntArray, scratch: Scratch) {
        val acc = scratch.acc
        while (true) {
            var carry = 0uL
            for (i in 0 until 8) {
                val sum = acc[i] + carry
                acc[i] = sum and 0xFFFFFFFFuL
                carry = sum shr 32
            }
            val ov = carry + acc[8]
            acc[8] = 0uL
            if (ov == 0uL) break
            acc[0] += ov * 977uL
            acc[1] += ov
        }
        for (i in 0 until 8) {
            out[i] = acc[i].toUInt()
        }
        // Conditional branchless subtraction if out >= P (note out < 2*P always)
        val tmp = scratch.modTmp
        var borrow = 0L
        for (i in 0 until 8) {
            val diff = out[i].toLong() - P[i].toLong() - borrow
            tmp[i] = diff.toUInt()
            borrow = (diff shr 63) and 1L
        }
        val mask = (0 - (1 - (borrow.toInt() and 1))).toUInt()
        val keep = mask.inv()
        for (i in 0 until 8) {
            out[i] = (out[i] and keep) or (tmp[i] and mask)
        }
    }

    // Returns 0xFFFFFFFFu if a == b, 0u otherwise without secret-dependent branches
    private fun ctEqualMask(a: UInt, b: UInt): UInt {
        val d = (a xor b).toInt()
        val nonZeroBit = (d or -d) ushr 31
        return (nonZeroBit - 1).toUInt()
    }

    private fun copyLimbs(dst: UIntArray, src: UIntArray) {
        src.copyInto(dst, destinationOffset = 0, startIndex = 0, endIndex = 8)
    }

    private fun compare(a: UIntArray, b: UIntArray): Int {
        for (i in 7 downTo 0) {
            if (a[i] != b[i]) return if (a[i] > b[i]) 1 else -1
        }
        return 0
    }

    private fun isZero(a: UIntArray): Boolean {
        var acc = 0u
        for (i in 0 until 8) {
            acc = acc or a[i]
        }
        return acc == 0u
    }

    private fun bytesToU256Into(dst: UIntArray, bytes: ByteArray, offset: Int = 0) {
        for (i in 0 until 8) {
            val base = offset + (7 - i) * 4
            dst[i] = ((bytes[base].toUInt() and 0xFFu) shl 24) or
                ((bytes[base + 1].toUInt() and 0xFFu) shl 16) or
                ((bytes[base + 2].toUInt() and 0xFFu) shl 8) or
                (bytes[base + 3].toUInt() and 0xFFu)
        }
    }

    private fun u256ToBytes(limbs: UIntArray): ByteArray {
        val out = ByteArray(32)
        u256ToBytesInto(out, 0, limbs)
        return out
    }

    private fun u256ToBytesInto(dst: ByteArray, dstOffset: Int, limbs: UIntArray) {
        for (i in 0 until 8) {
            val limb = limbs[7 - i]
            val pos = dstOffset + i * 4
            dst[pos] = (limb shr 24).toByte()
            dst[pos + 1] = (limb shr 16).toByte()
            dst[pos + 2] = (limb shr 8).toByte()
            dst[pos + 3] = limb.toByte()
        }
    }

    private fun fromHex32(hex: String): UIntArray {
        val out = UIntArray(8)
        bytesToU256Into(out, hex.hexToByteArray())
        return out
    }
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
