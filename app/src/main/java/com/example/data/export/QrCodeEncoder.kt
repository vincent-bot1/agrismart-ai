package com.example.data.export

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level L, Versions 1..6).
 * Supports up to 134 UTF-8 bytes — plenty for certificate verification URLs and reference codes.
 * Zero external dependencies and fully unit-testable on the JVM.
 */
object QrCodeEncoder {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val eccCodewordsPerBlock: Int,
        val blocks: Int,
        val alignmentCenters: IntArray
    )

    // ISO/IEC 18004 Table 9 & Annex E (ECC Level L, Versions 1..6)
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 21, 19, 7, 1, intArrayOf()),
        VersionSpec(2, 25, 34, 10, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, 1, intArrayOf(6, 26)),
        VersionSpec(5, 37, 108, 26, 1, intArrayOf(6, 30)),
        VersionSpec(6, 41, 136, 18, 2, intArrayOf(6, 34))
    )

    // Precomputed GF(256) log/exp tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    /**
     * Encodes [content] into a square boolean matrix where `true` represents a dark module.
     * Inputs exceeding Version 6 byte capacity are truncated cleanly to 134 UTF-8 bytes.
     */
    fun encode(content: String): Array<BooleanArray> {
        val rawBytes = content.toByteArray(Charsets.UTF_8)
        val payload = if (rawBytes.size > 134) rawBytes.copyOf(134) else rawBytes

        val spec = VERSION_SPECS.firstOrNull { payload.size + 2 <= it.dataCodewords }
            ?: VERSION_SPECS.last()

        val dataCodewords = buildDataCodewords(payload, spec.dataCodewords)
        val allCodewords = interleaveWithEcc(dataCodewords, spec)

        val size = spec.size
        val matrix = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        placeFinderPattern(matrix, isFunction, 0, 0)
        placeFinderPattern(matrix, isFunction, 0, size - 7)
        placeFinderPattern(matrix, isFunction, size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setFunctionModule(matrix, isFunction, 6, i, dark)
            setFunctionModule(matrix, isFunction, i, 6, dark)
        }

        // Alignment patterns (Versions 2..6)
        if (spec.alignmentCenters.isNotEmpty()) {
            for (r in spec.alignmentCenters) {
                for (c in spec.alignmentCenters) {
                    val overlapsFinder =
                        (r <= 8 && c <= 8) ||
                            (r <= 8 && c >= size - 9) ||
                            (r >= size - 9 && c <= 8)
                    if (!overlapsFinder) {
                        placeAlignmentPattern(matrix, isFunction, r, c)
                    }
                }
            }
        }

        // Dark module
        setFunctionModule(matrix, isFunction, 4 * spec.version + 9, 8, true)

        // Reserve format info strips
        reserveFormatInfo(isFunction, size)

        // Place data bits in zig-zag order
        placeCodewords(matrix, isFunction, allCodewords)

        // Pick best mask pattern (0..7) by simple penalty score
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix = matrix
        for (mask in 0..7) {
            val candidate = Array(size) { r -> matrix[r].clone() }
            applyMask(candidate, isFunction, mask)
            writeFormatInfo(candidate, size, eccLevelL = 1, mask = mask)
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = candidate
            }
        }
        // Ensure format info is written for bestMask
        writeFormatInfo(bestMatrix, size, eccLevelL = 1, mask = bestMask)
        return bestMatrix
    }

    private fun buildDataCodewords(payload: ByteArray, capacityBytes: Int): IntArray {
        val bits = ArrayList<Int>(capacityBytes * 8)
        // Byte mode indicator: 0100
        appendBits(bits, 0b0100, 4)
        // Character count indicator (8 bits for Versions 1..9 in byte mode)
        appendBits(bits, payload.size, 8)
        for (b in payload) {
            appendBits(bits, b.toInt() and 0xFF, 8)
        }
        val maxBits = capacityBytes * 8
        val terminator = minOf(4, maxBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val result = IntArray(capacityBytes)
        var idx = 0
        var pos = 0
        while (pos + 8 <= bits.size && idx < capacityBytes) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[pos + k]
            }
            result[idx++] = v
            pos += 8
        }
        var padIndex = 0
        val padBytes = intArrayOf(0xEC, 0x11)
        while (idx < capacityBytes) {
            result[idx++] = padBytes[padIndex and 1]
            padIndex++
        }
        return result
    }

    private fun appendBits(target: MutableList<Int>, value: Int, bitCount: Int) {
        for (i in bitCount - 1 downTo 0) {
            target.add((value ushr i) and 1)
        }
    }

    private fun interleaveWithEcc(data: IntArray, spec: VersionSpec): IntArray {
        val blockDataLen = spec.dataCodewords / spec.blocks
        val dataBlocks = Array(spec.blocks) { b ->
            data.copyOfRange(b * blockDataLen, (b + 1) * blockDataLen)
        }
        val eccBlocks = Array(spec.blocks) { b ->
            computeReedSolomon(dataBlocks[b], spec.eccCodewordsPerBlock)
        }
        val out = IntArray(spec.dataCodewords + spec.blocks * spec.eccCodewordsPerBlock)
        var cursor = 0
        for (i in 0 until blockDataLen) {
            for (b in 0 until spec.blocks) {
                out[cursor++] = dataBlocks[b][i]
            }
        }
        for (i in 0 until spec.eccCodewordsPerBlock) {
            for (b in 0 until spec.blocks) {
                out[cursor++] = eccBlocks[b][i]
            }
        }
        return out
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val factor = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun computeReedSolomon(data: IntArray, eccLen: Int): IntArray {
        val gen = rsGeneratorPoly(eccLen)
        val remainder = IntArray(eccLen)
        for (byte in data) {
            val factor = byte xor remainder[0]
            System.arraycopy(remainder, 1, remainder, 0, eccLen - 1)
            remainder[eccLen - 1] = 0
            for (j in 0 until eccLen) {
                remainder[j] = remainder[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return remainder
    }

    private fun setFunctionModule(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        r: Int,
        c: Int,
        dark: Boolean
    ) {
        matrix[r][c] = dark
        isFunction[r][c] = true
    }

    private fun placeFinderPattern(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        top: Int,
        left: Int
    ) {
        val size = matrix.size
        for (dr in -1..7) {
            for (dc in -1..7) {
                val r = top + dr
                val c = left + dc
                if (r !in 0 until size || c !in 0 until size) continue
                val inOuter = dr in 0..6 && dc in 0..6
                val isBorder = inOuter && (dr == 0 || dr == 6 || dc == 0 || dc == 6)
                val isCenter = dr in 2..4 && dc in 2..4
                setFunctionModule(matrix, isFunction, r, c, isBorder || isCenter)
            }
        }
    }

    private fun placeAlignmentPattern(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        centerR: Int,
        centerC: Int
    ) {
        for (dr in -2..2) {
            for (dc in -2..2) {
                val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                val dark = dist != 1
                setFunctionModule(matrix, isFunction, centerR + dr, centerC + dc, dark)
            }
        }
    }

    private fun reserveFormatInfo(isFunction: Array<BooleanArray>, size: Int) {
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in 0..7) {
            isFunction[8][size - 1 - i] = true
            isFunction[size - 1 - i][8] = true
        }
    }

    private fun placeCodewords(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        codewords: IntArray
    ) {
        val size = matrix.size
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var up = true
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val r = if (up) size - 1 - step else step
                for (dx in 0..1) {
                    val c = right - dx
                    if (!isFunction[r][c]) {
                        val dark = if (bitIdx < totalBits) {
                            ((codewords[bitIdx ushr 3] ushr (7 - (bitIdx and 7))) and 1) == 1
                        } else {
                            false
                        }
                        matrix[r][c] = dark
                        bitIdx++
                    }
                }
            }
            up = !up
            right -= 2
        }
    }

    private fun applyMask(matrix: Array<BooleanArray>, isFunction: Array<BooleanArray>, mask: Int) {
        val size = matrix.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunction[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> (r * c) % 2 + (r * c) % 3 == 0
                    6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                    else -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                }
                if (invert) matrix[r][c] = !matrix[r][c]
            }
        }
    }

    private fun writeFormatInfo(matrix: Array<BooleanArray>, size: Int, eccLevelL: Int, mask: Int) {
        val data = (eccLevelL shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy
        for (i in 0..5) matrix[8][i] = ((bits ushr (14 - i)) and 1) == 1
        matrix[8][7] = ((bits ushr 8) and 1) == 1
        matrix[8][8] = ((bits ushr 7) and 1) == 1
        matrix[7][8] = ((bits ushr 6) and 1) == 1
        for (i in 9..14) matrix[14 - i][8] = ((bits ushr (14 - i)) and 1) == 1

        // Second copy
        for (i in 0..6) matrix[size - 1 - i][8] = ((bits ushr (14 - i)) and 1) == 1
        for (i in 7..14) matrix[8][size - 15 + i] = ((bits ushr (14 - i)) and 1) == 1
    }

    private fun computePenalty(matrix: Array<BooleanArray>): Int {
        val size = matrix.size
        var penalty = 0
        for (r in 0 until size) {
            var runLen = 1
            for (c in 1 until size) {
                if (matrix[r][c] == matrix[r][c - 1]) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty++
                } else {
                    runLen = 1
                }
            }
        }
        for (c in 0 until size) {
            var runLen = 1
            for (r in 1 until size) {
                if (matrix[r][c] == matrix[r - 1][c]) {
                    runLen++
                    if (runLen == 5) penalty += 3 else if (runLen > 5) penalty++
                } else {
                    runLen = 1
                }
            }
        }
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val v = matrix[r][c]
                if (v == matrix[r][c + 1] && v == matrix[r + 1][c] && v == matrix[r + 1][c + 1]) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
