package com.pulse.music.extension

import okio.Buffer

/**
 * Pure-Kotlin PKZIP reader/writer supporting STORED (method 0) and DEFLATE (method 8, RFC 1951)
 * entries via Central Directory lookup so backups from Android/Desktop (`ZipOutputStream`) and iOS
 * remain 100% interoperable without C-library dependencies.
 */
internal object PulseZipCodec {
    private val crc32Table: IntArray by lazy {
        IntArray(256) { n ->
            var c = n
            repeat(8) {
                c = if ((c and 1) != 0) ((c ushr 1) xor 0xEDB88320.toInt()) else (c ushr 1)
            }
            c
        }
    }

    private fun crc32(data: ByteArray): Int {
        var crc = -1
        for (b in data) {
            crc = (crc ushr 8) xor crc32Table[(crc xor (b.toInt() and 0xFF)) and 0xFF]
        }
        return crc.inv()
    }

    fun writeStoredZip(entries: Map<String, ByteArray>): ByteArray {
        val out = Buffer()
        data class CentralHeader(
            val nameBytes: ByteArray,
            val crc: Int,
            val size: Int,
            val offset: Int,
        )
        val centralHeaders = mutableListOf<CentralHeader>()

        entries.forEach { (name, data) ->
            val nameBytes = name.encodeToByteArray()
            val crc = crc32(data)
            val offset = out.size.toInt()
            centralHeaders += CentralHeader(nameBytes, crc, data.size, offset)

            out.writeIntLe(0x04034B50)
            out.writeShortLe(20)
            out.writeShortLe(0x0800)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeIntLe(crc)
            out.writeIntLe(data.size)
            out.writeIntLe(data.size)
            out.writeShortLe(nameBytes.size)
            out.writeShortLe(0)
            out.write(nameBytes)
            out.write(data)
        }

        val cdOffset = out.size.toInt()
        centralHeaders.forEach { h ->
            out.writeIntLe(0x02014B50)
            out.writeShortLe(20)
            out.writeShortLe(20)
            out.writeShortLe(0x0800)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeIntLe(h.crc)
            out.writeIntLe(h.size)
            out.writeIntLe(h.size)
            out.writeShortLe(h.nameBytes.size)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeShortLe(0)
            out.writeIntLe(0)
            out.writeIntLe(h.offset)
            out.write(h.nameBytes)
        }
        val cdSize = out.size.toInt() - cdOffset

        out.writeIntLe(0x06054B50)
        out.writeShortLe(0)
        out.writeShortLe(0)
        out.writeShortLe(centralHeaders.size)
        out.writeShortLe(centralHeaders.size)
        out.writeIntLe(cdSize)
        out.writeIntLe(cdOffset)
        out.writeShortLe(0)

        return out.readByteArray()
    }

    fun readZipEntries(zipBytes: ByteArray): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        val minPos = (zipBytes.size - 65_557).coerceAtLeast(0)
        var eocdOffset = -1
        for (i in (zipBytes.size - 22) downTo minPos) {
            if (readIntLe(zipBytes, i) == 0x06054B50) {
                eocdOffset = i
                break
            }
        }
        if (eocdOffset < 0) return result

        val totalEntries = readUShortLe(zipBytes, eocdOffset + 10)
        val cdOffset = readUIntLe(zipBytes, eocdOffset + 16).toInt()
        if (cdOffset < 0 || cdOffset >= zipBytes.size) return result

        var pos = cdOffset
        repeat(totalEntries) {
            if (pos + 46 > zipBytes.size || readIntLe(zipBytes, pos) != 0x02014B50) return result
            val method = readUShortLe(zipBytes, pos + 10)
            val compSize = readUIntLe(zipBytes, pos + 20)
            val nameLen = readUShortLe(zipBytes, pos + 28)
            val extraLen = readUShortLe(zipBytes, pos + 30)
            val commentLen = readUShortLe(zipBytes, pos + 32)
            val localHeaderOffset = readUIntLe(zipBytes, pos + 42).toInt()
            val nameStart = pos + 46
            if (nameStart + nameLen > zipBytes.size) return result
            val name = zipBytes.decodeToString(nameStart, nameStart + nameLen)
            pos = nameStart + nameLen + extraLen + commentLen

            if (name.endsWith("/") || localHeaderOffset < 0 || localHeaderOffset + 30 > zipBytes.size) return@repeat
            if (readIntLe(zipBytes, localHeaderOffset) != 0x04034B50) return@repeat
            val localNameLen = readUShortLe(zipBytes, localHeaderOffset + 26)
            val localExtraLen = readUShortLe(zipBytes, localHeaderOffset + 28)
            val dataStart = localHeaderOffset + 30 + localNameLen + localExtraLen
            val dataEnd = (dataStart.toLong() + compSize).toInt()
            if (dataStart < 0 || dataEnd < dataStart || dataEnd > zipBytes.size) return@repeat

            val payload = zipBytes.copyOfRange(dataStart, dataEnd)
            when (method) {
                0 -> result[name] = payload
                8 -> result[name] = inflateRawDeflate(payload)
            }
        }
        return result
    }

    private fun readUShortLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun readIntLe(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    private fun readUIntLe(bytes: ByteArray, offset: Int): Long =
        readIntLe(bytes, offset).toLong() and 0xFFFFFFFFL

    private val CL_ORDER = intArrayOf(16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15)
    private val LEN_BASE =
        intArrayOf(
            3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31,
            35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258,
        )
    private val LEN_EXTRA =
        intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2,
            3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0,
        )
    private val DIST_BASE =
        intArrayOf(
            1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193,
            257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577,
        )
    private val DIST_EXTRA =
        intArrayOf(
            0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6,
            7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13,
        )

    private class HuffmanTree(lengths: IntArray) {
        private val maxBits = (lengths.maxOrNull() ?: 0).coerceAtLeast(1)
        private val counts = IntArray(16)
        private val offsets = IntArray(16)
        private val symbols: IntArray

        init {
            for (len in lengths) {
                if (len > 0) counts[len]++
            }
            var total = 0
            for (bits in 1..15) {
                offsets[bits] = total
                total += counts[bits]
            }
            symbols = IntArray(total)
            val nextOffsets = offsets.copyOf()
            for (sym in lengths.indices) {
                val len = lengths[sym]
                if (len > 0) {
                    symbols[nextOffsets[len]++] = sym
                }
            }
        }

        fun decode(reader: BitReader): Int {
            var code = 0
            var first = 0
            var index = 0
            for (len in 1..maxBits) {
                code = code or reader.readBit()
                val count = counts[len]
                if (code - count < first) {
                    return symbols[index + (code - first)]
                }
                index += count
                first += count
                first = first shl 1
                code = code shl 1
            }
            error("Invalid Huffman code in deflate stream")
        }
    }

    private class BitReader(private val data: ByteArray) {
        private var bytePos = 0
        private var bitBuf = 0
        private var bitCount = 0

        fun readBit(): Int {
            if (bitCount == 0) {
                bitBuf = if (bytePos < data.size) (data[bytePos++].toInt() and 0xFF) else 0
                bitCount = 8
            }
            val bit = bitBuf and 1
            bitBuf = bitBuf ushr 1
            bitCount--
            return bit
        }

        fun readBits(n: Int): Int {
            var value = 0
            for (i in 0 until n) {
                value = value or (readBit() shl i)
            }
            return value
        }

        fun alignByte() {
            bitBuf = 0
            bitCount = 0
        }

        fun readAlignedByte(): Int = if (bytePos < data.size) (data[bytePos++].toInt() and 0xFF) else 0
    }

    private val FIXED_LIT_TREE: HuffmanTree by lazy {
        val lengths = IntArray(288) { i ->
            when {
                i <= 143 -> 8
                i <= 255 -> 9
                i <= 279 -> 7
                else -> 8
            }
        }
        HuffmanTree(lengths)
    }

    private val FIXED_DIST_TREE: HuffmanTree by lazy {
        HuffmanTree(IntArray(32) { 5 })
    }

    fun inflateRawDeflate(compressed: ByteArray): ByteArray {
        val reader = BitReader(compressed)
        var out = ByteArray(maxOf(64, compressed.size * 2))
        var outSize = 0

        fun appendByte(b: Byte) {
            if (outSize == out.size) {
                out = out.copyOf(out.size * 2)
            }
            out[outSize++] = b
        }

        var isFinal = false
        while (!isFinal) {
            isFinal = reader.readBit() == 1
            when (val blockType = reader.readBits(2)) {
                0 -> {
                    reader.alignByte()
                    val len = reader.readAlignedByte() or (reader.readAlignedByte() shl 8)
                    val nlen = reader.readAlignedByte() or (reader.readAlignedByte() shl 8)
                    require((len xor 0xFFFF) == nlen) { "Corrupt stored deflate block" }
                    repeat(len) { appendByte(reader.readAlignedByte().toByte()) }
                }

                1, 2 -> {
                    val litTree: HuffmanTree
                    val distTree: HuffmanTree
                    if (blockType == 1) {
                        litTree = FIXED_LIT_TREE
                        distTree = FIXED_DIST_TREE
                    } else {
                        val hlit = reader.readBits(5) + 257
                        val hdist = reader.readBits(5) + 1
                        val hclen = reader.readBits(4) + 4
                        val clLengths = IntArray(19)
                        for (i in 0 until hclen) {
                            clLengths[CL_ORDER[i]] = reader.readBits(3)
                        }
                        val clTree = HuffmanTree(clLengths)
                        val totalCodes = hlit + hdist
                        val lengths = IntArray(totalCodes)
                        var idx = 0
                        while (idx < totalCodes) {
                            val sym = clTree.decode(reader)
                            when {
                                sym < 16 -> lengths[idx++] = sym
                                sym == 16 -> {
                                    val prev = if (idx > 0) lengths[idx - 1] else 0
                                    val rep = 3 + reader.readBits(2)
                                    repeat(rep) { if (idx < totalCodes) lengths[idx++] = prev }
                                }
                                sym == 17 -> {
                                    val rep = 3 + reader.readBits(3)
                                    idx += rep
                                }
                                else -> {
                                    val rep = 11 + reader.readBits(7)
                                    idx += rep
                                }
                            }
                        }
                        litTree = HuffmanTree(lengths.copyOfRange(0, hlit))
                        distTree = HuffmanTree(lengths.copyOfRange(hlit, totalCodes))
                    }

                    while (true) {
                        val sym = litTree.decode(reader)
                        when {
                            sym < 256 -> appendByte(sym.toByte())
                            sym == 256 -> break
                            else -> {
                                val lenIdx = sym - 257
                                val length = LEN_BASE[lenIdx] + reader.readBits(LEN_EXTRA[lenIdx])
                                val distIdx = distTree.decode(reader)
                                val distance = DIST_BASE[distIdx] + reader.readBits(DIST_EXTRA[distIdx])
                                repeat(length) {
                                    appendByte(out[outSize - distance])
                                }
                            }
                        }
                    }
                }

                else -> error("Invalid deflate block type: $blockType")
            }
        }
        return out.copyOf(outSize)
    }
}
