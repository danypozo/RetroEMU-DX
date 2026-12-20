package com.example

import com.github.luben.zstd.Zstd
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale

/**
 * Codificador y verificador real RVZ v1 (especificación oficial WiaAndRvz.md / WIABlob.h de Dolphin)
 * utilizando Zstandard (zstd-jni, licencia BSD).
 *
 * - GameCube / Triforce (.iso / .gcm): sin cifrar, compresión Zstd completa + bloques de ceros a 0 bytes.
 * - Wii (.iso / .wbfs + partes divididas .wbf1/.wbf2...): lectura nativa WBFS según Dolphin WbfsBlob.cpp
 *   con expansión virtual de sectores y eliminación de bloques vacíos.
 *   No se incluyen claves criptográficas propietarias de Nintendo.
 */
object RvzAndWbfsEngine {

    private val RVZ_MAGIC = byteArrayOf('R'.code.toByte(), 'V'.code.toByte(), 'Z'.code.toByte(), 0x01)
    private const val RVZ_VERSION = 0x01000000
    private const val RVZ_VERSION_COMPATIBLE = 0x00030000
    private const val HEADER_1_SIZE = 0x48 // 72 bytes
    private const val HEADER_2_SIZE = 0xDC // 220 bytes
    private const val PART_ENTRY_SIZE = 0x30 // 48 bytes
    private const val RAW_DATA_ENTRY_SIZE = 0x18 // 24 bytes
    private const val RVZ_GROUP_ENTRY_SIZE = 0x0C // 12 bytes
    private const val DISC_HEADER_COPY_SIZE = 0x80 // 128 bytes
    private const val COMPRESSION_ZSTD = 5
    private const val CHUNK_SIZE = 0x20000 // 128 KiB (Dolphin default)
    private const val SECTOR_SIZE = 0x8000 // 32 KiB
    private const val COMPRESSED_FLAG = 0x80000000.toInt()
    private const val SIZE_MASK = 0x7FFFFFFF

    const val DISC_TYPE_GAMECUBE = 1
    const val DISC_TYPE_WII = 2

    private const val WII_SINGLE_LAYER_SIZE = 4_699_979_776L
    private const val WII_DUAL_LAYER_SIZE = 8_511_160_320L

    private fun sha1(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size): ByteArray {
        val md = MessageDigest.getInstance("SHA-1")
        md.update(bytes, offset, length)
        return md.digest()
    }

    private fun mapUiLevelToZstdLevel(uiLevel: Int): Int = when {
        uiLevel <= 1 -> 1
        uiLevel >= 9 -> 15
        else -> 6
    }

    private fun isAllZero(buffer: ByteArray, length: Int): Boolean {
        var i = 0
        while (i < length) {
            if (buffer[i].toInt() != 0) return false
            i++
        }
        return true
    }

    interface DiscSource : AutoCloseable {
        val virtualSize: Long
        val discType: Int
        fun readAt(offset: Long, dest: ByteArray, destOffset: Int, length: Int): Int
    }

    class LinearIsoSource(file: File, override val discType: Int) : DiscSource {
        private val raf = RandomAccessFile(file, "r")
        override val virtualSize: Long = file.length()

        override fun readAt(offset: Long, dest: ByteArray, destOffset: Int, length: Int): Int {
            if (offset >= virtualSize || length <= 0) return 0
            val toRead = minOf(length.toLong(), virtualSize - offset).toInt()
            raf.seek(offset)
            var total = 0
            while (total < toRead) {
                val r = raf.read(dest, destOffset + total, toRead - total)
                if (r < 0) break
                total += r
            }
            return total
        }

        override fun close() {
            raf.close()
        }
    }

    /**
     * Lector nativo de imágenes Wii .wbfs (incluye soporte multiparte .wbfs + .wbf1/.wbf2...).
     * Sigue exactamente el layout de libwbfs / Dolphin WbfsBlob.cpp:
     * - Offset 0x00: cabecera WBFS (magic, hd_sec_count, hd_sec_shift, wbfs_sec_shift, disc_table).
     * - Offset hd_sec_size + slot * disc_info_size: cabecera de disco (0x100) + tabla wlba_table (u16 BE).
     */
    class WbfsDiscSource(file: File) : DiscSource {
        private data class PartFile(val raf: RandomAccessFile, val baseAddress: Long, val size: Long)

        private val parts = mutableListOf<PartFile>()
        private val totalSize: Long
        override val discType: Int = DISC_TYPE_WII
        private val hdSecSize: Int
        private val wbfsSecSize: Int
        private val wbfsSecShift: Int
        private val wlbaTable: IntArray
        override val virtualSize: Long

        init {
            var acc = 0L
            val firstRaf = RandomAccessFile(file, "r")
            val firstLen = file.length()
            parts.add(PartFile(firstRaf, acc, firstLen))
            acc += firstLen

            if (file.name.length >= 4 && file.extension.equals("wbfs", true)) {
                val baseNameNoLast = file.name.dropLast(1)
                val parent = file.parentFile
                if (parent != null) {
                    for (idx in 1..9) {
                        val nextPart = File(parent, "$baseNameNoLast$idx")
                        if (!nextPart.exists() || !nextPart.isFile || nextPart.length() <= 0L) break
                        val pRaf = RandomAccessFile(nextPart, "r")
                        val pLen = nextPart.length()
                        parts.add(PartFile(pRaf, acc, pLen))
                        acc += pLen
                    }
                }
            }
            totalSize = acc

            try {
                val head = ByteArray(16)
                firstRaf.seek(0L)
                firstRaf.readFully(head)
                val magic = String(head, 0, 4, Charsets.US_ASCII)
                if (magic != "WBFS") {
                    throw IllegalArgumentException("Cabecera WBFS inválida: '$magic'")
                }
                val hdSecShift = head[8].toInt() and 0xFF
                wbfsSecShift = head[9].toInt() and 0xFF
                if (hdSecShift < 9 || hdSecShift > 16 || wbfsSecShift < 15 || wbfsSecShift > 25) {
                    throw IllegalArgumentException("Tamaños de sector WBFS no válidos (hd=$hdSecShift, wbfs=$wbfsSecShift)")
                }
                hdSecSize = 1 shl hdSecShift
                wbfsSecSize = 1 shl wbfsSecShift
                if (wbfsSecSize < SECTOR_SIZE) {
                    throw IllegalArgumentException("Tamaño de sector WBFS inferior a 32 KiB: $wbfsSecSize")
                }

                val discTableSize = (hdSecSize - 12).coerceAtLeast(1)
                val discTable = ByteArray(discTableSize)
                firstRaf.seek(12L)
                firstRaf.readFully(discTable)
                val slotIndex = discTable.indexOfFirst { it.toInt() != 0 }
                if (slotIndex < 0) {
                    throw IllegalArgumentException("El archivo WBFS no contiene ningún disco")
                }

                val wiiFullDualBytes = 143432L * 2L * SECTOR_SIZE.toLong()
                val blocksPerDisc = ((wiiFullDualBytes + wbfsSecSize - 1L) / wbfsSecSize).toInt()
                val discInfoSize = (((0x100L + blocksPerDisc * 2L) + hdSecSize - 1L) / hdSecSize) * hdSecSize
                val wlbaOffset = hdSecSize.toLong() + slotIndex.toLong() * discInfoSize + 0x100L

                val maxSingleSectors = ((WII_SINGLE_LAYER_SIZE + wbfsSecSize - 1L) / wbfsSecSize).toInt()
                val maxReadableEntries = minOf(
                    blocksPerDisc,
                    ((firstLen - wlbaOffset).coerceAtLeast(0L) / 2L).toInt()
                )
                if (maxReadableEntries <= 0) {
                    throw IllegalArgumentException("Tabla wlba_table WBFS fuera de rango")
                }

                val rawTable = ByteArray(maxReadableEntries * 2)
                firstRaf.seek(wlbaOffset)
                firstRaf.readFully(rawTable)
                val bb = ByteBuffer.wrap(rawTable).order(ByteOrder.BIG_ENDIAN)
                wlbaTable = IntArray(maxReadableEntries)
                var highestUsedBlock = -1
                for (i in 0 until maxReadableEntries) {
                    val mapped = bb.short.toInt() and 0xFFFF
                    wlbaTable[i] = mapped
                    if (mapped != 0) highestUsedBlock = i
                }

                virtualSize = if (highestUsedBlock >= maxSingleSectors) {
                    WII_DUAL_LAYER_SIZE
                } else {
                    WII_SINGLE_LAYER_SIZE
                }
            } catch (t: Throwable) {
                close()
                throw t
            }
        }

        private fun readLinearFromParts(globalPos: Long, dest: ByteArray, destOffset: Int, length: Int): Int {
            if (globalPos >= totalSize || length <= 0) return 0
            var copied = 0
            while (copied < length && globalPos + copied < totalSize) {
                val cur = globalPos + copied
                val part = parts.firstOrNull { cur >= it.baseAddress && cur < it.baseAddress + it.size } ?: break
                val localPos = cur - part.baseAddress
                val canRead = minOf((length - copied).toLong(), part.size - localPos).toInt()
                part.raf.seek(localPos)
                val r = part.raf.read(dest, destOffset + copied, canRead)
                if (r <= 0) break
                copied += r
            }
            return copied
        }

        override fun readAt(offset: Long, dest: ByteArray, destOffset: Int, length: Int): Int {
            if (offset >= virtualSize || length <= 0) return 0
            val totalToRead = minOf(length.toLong(), virtualSize - offset).toInt()
            var copied = 0
            while (copied < totalToRead) {
                val curOff = offset + copied
                val blockIdx = (curOff ushr wbfsSecShift).toInt()
                val offInBlock = (curOff and (wbfsSecSize.toLong() - 1L)).toInt()
                val chunk = minOf(totalToRead - copied, wbfsSecSize - offInBlock)
                val physBlock = if (blockIdx in wlbaTable.indices) wlbaTable[blockIdx] else 0
                if (physBlock == 0) {
                    dest.fill(0, destOffset + copied, destOffset + copied + chunk)
                } else {
                    val filePos = physBlock.toLong() * wbfsSecSize.toLong() + offInBlock.toLong()
                    val rTotal = readLinearFromParts(filePos, dest, destOffset + copied, chunk)
                    if (rTotal < chunk) {
                        dest.fill(0, destOffset + copied + rTotal, destOffset + copied + chunk)
                    }
                }
                copied += chunk
            }
            return copied
        }

        override fun close() {
            parts.forEach { runCatching { it.raf.close() } }
        }
    }

    fun detectDiscType(file: File, systemId: String): Int {
        val lowerSys = systemId.lowercase(Locale.ROOT)
        if (lowerSys == "wii") return DISC_TYPE_WII
        if (lowerSys in setOf("gc", "gchd", "triforce")) return DISC_TYPE_GAMECUBE
        if (file.extension.equals("wbfs", true)) return DISC_TYPE_WII
        runCatching {
            RandomAccessFile(file, "r").use { raf ->
                if (raf.length() >= 0x20) {
                    val magicBuf = ByteArray(4)
                    raf.seek(0x18)
                    raf.readFully(magicBuf)
                    if (magicBuf[0] == 0x5D.toByte() && magicBuf[1] == 0x1C.toByte() &&
                        magicBuf[2] == 0x9E.toByte() && magicBuf[3] == 0xA3.toByte()
                    ) {
                        return DISC_TYPE_WII
                    }
                }
            }
        }
        return DISC_TYPE_GAMECUBE
    }

    fun openSource(file: File, systemId: String): DiscSource {
        return if (file.extension.equals("wbfs", true)) {
            WbfsDiscSource(file)
        } else {
            LinearIsoSource(file, detectDiscType(file, systemId))
        }
    }

    data class RvzEncodeResult(
        val success: Boolean,
        val verified: Boolean,
        val outputBytes: Long,
        val virtualIsoBytes: Long,
        val message: String
    )

    fun convertToRvzV1(
        sourceFile: File,
        destRvzFile: File,
        systemId: String,
        compressionLevel: Int = 6,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): RvzEncodeResult {
        if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() < 0x8000L) {
            return RvzEncodeResult(false, false, 0L, 0L, "Imagen fuente inválida o demasiado pequeña")
        }

        val tmpFile = File(destRvzFile.parentFile, ".${destRvzFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        val zstdLevel = mapUiLevelToZstdLevel(compressionLevel)

        try {
            openSource(sourceFile, systemId).use { source ->
                val isoSize = source.virtualSize
                if (isoSize < 0x100L) {
                    return RvzEncodeResult(false, false, 0L, isoSize, "Tamaño de disco virtual inválido")
                }

                val discHeader = ByteArray(DISC_HEADER_COPY_SIZE)
                val hdrRead = source.readAt(0L, discHeader, 0, DISC_HEADER_COPY_SIZE)
                if (hdrRead < DISC_HEADER_COPY_SIZE) {
                    return RvzEncodeResult(false, false, 0L, isoSize, "No se pudo leer la cabecera de disco")
                }

                // Dolphin rounds raw_data_off (0x80) down to 0x0 using sector_size (0x8000), so group 0 starts at 0x0
                val nGroups = ((isoSize + CHUNK_SIZE - 1L) / CHUNK_SIZE).toInt()
                val rawChunk = ByteArray(CHUNK_SIZE)
                val groupDataOffsets = IntArray(nGroups)
                val groupDataSizes = IntArray(nGroups)

                var zeroChunks = 0
                var compressedChunks = 0
                var rawChunks = 0

                RandomAccessFile(tmpFile, "rw").use { out ->
                    out.write(ByteArray(HEADER_1_SIZE + HEADER_2_SIZE))
                    var writePos = (HEADER_1_SIZE + HEADER_2_SIZE).toLong()

                    val padBuf = ByteArray(4)
                    for (g in 0 until nGroups) {
                        if (isCancelled()) {
                            tmpFile.delete()
                            return RvzEncodeResult(false, false, 0L, isoSize, "Cancelado por el usuario")
                        }

                        val discOff = g.toLong() * CHUNK_SIZE.toLong()
                        val expectedLen = minOf(CHUNK_SIZE.toLong(), isoSize - discOff).toInt()
                        val actuallyRead = source.readAt(discOff, rawChunk, 0, expectedLen)
                        if (actuallyRead < expectedLen) {
                            rawChunk.fill(0, actuallyRead, expectedLen)
                        }

                        if (isAllZero(rawChunk, expectedLen)) {
                            groupDataOffsets[g] = 0
                            groupDataSizes[g] = 0
                            zeroChunks++
                        } else {
                            val rem = (writePos and 3L).toInt()
                            if (rem != 0) {
                                val pad = 4 - rem
                                out.write(padBuf, 0, pad)
                                writePos += pad
                            }

                            val inputForZstd = if (expectedLen == CHUNK_SIZE) rawChunk else rawChunk.copyOf(expectedLen)
                            val compressed = Zstd.compress(inputForZstd, zstdLevel)
                            if (compressed.size < expectedLen) {
                                groupDataOffsets[g] = (writePos ushr 2).toInt()
                                groupDataSizes[g] = (compressed.size and SIZE_MASK) or COMPRESSED_FLAG
                                out.write(compressed)
                                writePos += compressed.size.toLong()
                                compressedChunks++
                            } else {
                                groupDataOffsets[g] = (writePos ushr 2).toInt()
                                groupDataSizes[g] = expectedLen and SIZE_MASK
                                out.write(inputForZstd)
                                writePos += expectedLen.toLong()
                                rawChunks++
                            }
                        }

                        if (g % 32 == 0 || g == nGroups - 1) {
                            onProgress(((g + 1).toFloat() / nGroups.toFloat()) * 0.88f)
                        }
                    }

                    val metaRem = (writePos and 3L).toInt()
                    if (metaRem != 0) {
                        val pad = 4 - metaRem
                        out.write(padBuf, 0, pad)
                        writePos += pad
                    }

                    val rawEntryBb = ByteBuffer.allocate(RAW_DATA_ENTRY_SIZE).order(ByteOrder.BIG_ENDIAN)
                    rawEntryBb.putLong(DISC_HEADER_COPY_SIZE.toLong())
                    rawEntryBb.putLong(isoSize - DISC_HEADER_COPY_SIZE.toLong())
                    rawEntryBb.putInt(0)
                    rawEntryBb.putInt(nGroups)
                    val compressedRawEntry = Zstd.compress(rawEntryBb.array(), zstdLevel)
                    val rawDataEntriesOffset = writePos
                    out.write(compressedRawEntry)
                    writePos += compressedRawEntry.size.toLong()

                    val groupsBb = ByteBuffer.allocate(nGroups * RVZ_GROUP_ENTRY_SIZE).order(ByteOrder.BIG_ENDIAN)
                    for (g in 0 until nGroups) {
                        groupsBb.putInt(groupDataOffsets[g])
                        groupsBb.putInt(groupDataSizes[g])
                        groupsBb.putInt(0)
                    }
                    val compressedGroups = Zstd.compress(groupsBb.array(), zstdLevel)
                    val groupEntriesOffset = writePos
                    out.write(compressedGroups)
                    writePos += compressedGroups.size.toLong()

                    val finalFileSize = writePos
                    val emptySha1 = sha1(ByteArray(0))

                    val h2 = ByteBuffer.allocate(HEADER_2_SIZE).order(ByteOrder.BIG_ENDIAN)
                    h2.putInt(source.discType)
                    h2.putInt(COMPRESSION_ZSTD)
                    h2.putInt(zstdLevel)
                    h2.putInt(CHUNK_SIZE)
                    h2.put(discHeader)
                    h2.putInt(0)
                    h2.putInt(PART_ENTRY_SIZE)
                    h2.putLong(0L)
                    h2.put(emptySha1)
                    h2.putInt(1)
                    h2.putLong(rawDataEntriesOffset)
                    h2.putInt(compressedRawEntry.size)
                    h2.putInt(nGroups)
                    h2.putLong(groupEntriesOffset)
                    h2.putInt(compressedGroups.size)
                    h2.put(0.toByte())
                    h2.put(ByteArray(7))
                    val h2Bytes = h2.array()
                    val h2Hash = sha1(h2Bytes)

                    val h1 = ByteBuffer.allocate(HEADER_1_SIZE).order(ByteOrder.BIG_ENDIAN)
                    h1.put(RVZ_MAGIC)
                    h1.putInt(RVZ_VERSION)
                    h1.putInt(RVZ_VERSION_COMPATIBLE)
                    h1.putInt(HEADER_2_SIZE)
                    h1.put(h2Hash)
                    h1.putLong(isoSize)
                    h1.putLong(finalFileSize)
                    val h1Prefix = h1.array().copyOfRange(0, HEADER_1_SIZE - 20)
                    h1.put(sha1(h1Prefix))

                    out.seek(0L)
                    out.write(h1.array())
                    out.write(h2Bytes)
                }

                if (isCancelled()) {
                    tmpFile.delete()
                    return RvzEncodeResult(false, false, 0L, isoSize, "Cancelado por el usuario")
                }

                onProgress(0.90f)
                val verifyError = verifyRvzV1File(tmpFile, expectedIsoSize = isoSize, isCancelled = isCancelled) { vPct ->
                    onProgress(0.90f + vPct * 0.10f)
                }
                if (verifyError != null) {
                    tmpFile.delete()
                    return RvzEncodeResult(false, false, 0L, isoSize, verifyError)
                }

                if (destRvzFile.exists()) destRvzFile.delete()
                if (!tmpFile.renameTo(destRvzFile)) {
                    tmpFile.copyTo(destRvzFile, overwrite = true)
                    tmpFile.delete()
                }

                return RvzEncodeResult(
                    success = true,
                    verified = true,
                    outputBytes = destRvzFile.length(),
                    virtualIsoBytes = isoSize,
                    message = "RVZ v1 verificado ($compressedChunks Zstd, $zeroChunks ceros, $rawChunks raw)"
                )
            }
        } catch (t: Throwable) {
            if (tmpFile.exists()) tmpFile.delete()
            return RvzEncodeResult(false, false, 0L, 0L, t.message ?: "Error al codificar RVZ v1")
        }
    }

    fun verifyRvzV1File(
        rvzFile: File,
        expectedIsoSize: Long? = null,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): String? {
        if (!rvzFile.exists() || rvzFile.length() < HEADER_1_SIZE + HEADER_2_SIZE) {
            return "Archivo RVZ incompleto o demasiado pequeño"
        }
        return runCatching {
            RandomAccessFile(rvzFile, "r").use { raf ->
                val h1Bytes = ByteArray(HEADER_1_SIZE)
                raf.readFully(h1Bytes)
                for (i in 0 until 4) {
                    if (h1Bytes[i] != RVZ_MAGIC[i]) return "Firma mágica RVZ inválida"
                }
                val h1 = ByteBuffer.wrap(h1Bytes).order(ByteOrder.BIG_ENDIAN)
                h1.position(4)
                val version = h1.int
                val verCompat = h1.int
                val h2Size = h1.int
                val expectedH2Hash = ByteArray(20).also { h1.get(it) }
                val isoFileSize = h1.long
                val wiaFileSize = h1.long
                val expectedH1Hash = ByteArray(20).also { h1.get(it) }

                if (version != RVZ_VERSION || verCompat > RVZ_VERSION) {
                    return "Versión RVZ no soportada ($version / $verCompat)"
                }
                if (!sha1(h1Bytes, 0, HEADER_1_SIZE - 20).contentEquals(expectedH1Hash)) {
                    return "Hash SHA-1 de cabecera RVZ 1 inválido"
                }
                if (wiaFileSize != rvzFile.length()) {
                    return "Tamaño de archivo RVZ no coincide (${rvzFile.length()} vs $wiaFileSize)"
                }
                if (expectedIsoSize != null && isoFileSize != expectedIsoSize) {
                    return "Tamaño ISO virtual en cabecera no coincide ($isoFileSize vs $expectedIsoSize)"
                }
                if (h2Size < HEADER_2_SIZE - 7) {
                    return "Tamaño de cabecera RVZ 2 inválido ($h2Size)"
                }

                val h2Bytes = ByteArray(h2Size)
                raf.readFully(h2Bytes)
                if (!sha1(h2Bytes).contentEquals(expectedH2Hash)) {
                    return "Hash SHA-1 de cabecera RVZ 2 inválido"
                }

                val h2 = ByteBuffer.wrap(h2Bytes).order(ByteOrder.BIG_ENDIAN)
                val discType = h2.int
                val comprType = h2.int
                h2.int
                val chunkSize = h2.int
                val dhead = ByteArray(DISC_HEADER_COPY_SIZE).also { h2.get(it) }
                val nPart = h2.int
                val partEntrySize = h2.int
                val partOffset = h2.long
                val partHash = ByteArray(20).also { h2.get(it) }
                val nRaw = h2.int
                val rawOff = h2.long
                val rawSize = h2.int
                val nGroups = h2.int
                val grpOff = h2.long
                val grpSize = h2.int

                if (discType !in 1..2) return "Tipo de disco RVZ inválido ($discType)"
                if (comprType != COMPRESSION_ZSTD) return "Método de compresión RVZ no esperado ($comprType)"
                if (chunkSize < SECTOR_SIZE || (chunkSize and (chunkSize - 1)) != 0) {
                    return "chunk_size inválido ($chunkSize)"
                }

                val partBytes = if (nPart > 0) {
                    ByteArray(nPart * partEntrySize).also {
                        raf.seek(partOffset)
                        raf.readFully(it)
                    }
                } else ByteArray(0)
                if (!sha1(partBytes).contentEquals(partHash)) {
                    return "Hash SHA-1 de tabla de particiones RVZ inválido"
                }

                val rawComp = ByteArray(rawSize)
                raf.seek(rawOff)
                raf.readFully(rawComp)
                val rawUncomp = Zstd.decompress(rawComp, nRaw * RAW_DATA_ENTRY_SIZE)
                if (rawUncomp.size != nRaw * RAW_DATA_ENTRY_SIZE) {
                    return "Tabla raw_data RVZ corrupta"
                }

                val grpComp = ByteArray(grpSize)
                raf.seek(grpOff)
                raf.readFully(grpComp)
                val grpUncomp = Zstd.decompress(grpComp, nGroups * RVZ_GROUP_ENTRY_SIZE)
                if (grpUncomp.size != nGroups * RVZ_GROUP_ENTRY_SIZE) {
                    return "Tabla de grupos RVZ corrupta"
                }

                val gbb = ByteBuffer.wrap(grpUncomp).order(ByteOrder.BIG_ENDIAN)
                for (g in 0 until nGroups) {
                    if (isCancelled()) return "Verificación cancelada por el usuario"
                    val off4 = gbb.int.toLong() and 0xFFFFFFFFL
                    val dSizeRaw = gbb.int
                    val packedSize = gbb.int
                    if (packedSize != 0) continue

                    val isCompressed = (dSizeRaw and COMPRESSED_FLAG) != 0
                    val storedSize = dSizeRaw and SIZE_MASK
                    val discOff = g.toLong() * chunkSize.toLong()
                    val expectedChunkLen = minOf(chunkSize.toLong(), isoFileSize - discOff).toInt()

                    if (storedSize == 0) continue

                    val filePos = off4 shl 2
                    if (filePos + storedSize > rvzFile.length()) {
                        return "Bloque RVZ #$g fuera de límites"
                    }
                    val buf = ByteArray(storedSize)
                    raf.seek(filePos)
                    raf.readFully(buf)

                    val decoded = if (isCompressed) Zstd.decompress(buf, expectedChunkLen) else buf
                    if (decoded.size != expectedChunkLen) {
                        return "Bloque RVZ #$g tamaño inválido (${decoded.size} vs $expectedChunkLen)"
                    }
                    if (g == 0 && expectedChunkLen >= DISC_HEADER_COPY_SIZE) {
                        if (!decoded.copyOfRange(0, DISC_HEADER_COPY_SIZE).contentEquals(dhead)) {
                            return "La cabecera de disco en bloque 0 no coincide con dhead"
                        }
                    }

                    if (g % 64 == 0 || g == nGroups - 1) {
                        onProgress((g + 1).toFloat() / nGroups.toFloat())
                    }
                }
            }
            null
        }.getOrElse { t ->
            "Error verificando RVZ: ${t.message ?: "archivo corrupto"}"
        }
    }

    fun decompressRvzV1ToIso(rvzFile: File, destIsoFile: File): Boolean {
        return runCatching {
            RandomAccessFile(rvzFile, "r").use { raf ->
                val h1Bytes = ByteArray(HEADER_1_SIZE)
                raf.readFully(h1Bytes)
                val h1 = ByteBuffer.wrap(h1Bytes).order(ByteOrder.BIG_ENDIAN)
                h1.position(12)
                val h2Size = h1.int
                h1.position(0x24)
                val isoSize = h1.long

                val h2Bytes = ByteArray(h2Size)
                raf.seek(HEADER_1_SIZE.toLong())
                raf.readFully(h2Bytes)
                val h2 = ByteBuffer.wrap(h2Bytes).order(ByteOrder.BIG_ENDIAN)
                h2.position(0x0C)
                val chunkSize = h2.int
                h2.position(0xC4)
                val nGroups = h2.int
                val grpOff = h2.long
                val grpSize = h2.int

                val grpComp = ByteArray(grpSize)
                raf.seek(grpOff)
                raf.readFully(grpComp)
                val grpUncomp = Zstd.decompress(grpComp, nGroups * RVZ_GROUP_ENTRY_SIZE)
                val gbb = ByteBuffer.wrap(grpUncomp).order(ByteOrder.BIG_ENDIAN)

                destIsoFile.outputStream().buffered(128 * 1024).use { out ->
                    val zeroes = ByteArray(chunkSize)
                    for (g in 0 until nGroups) {
                        val off4 = gbb.int.toLong() and 0xFFFFFFFFL
                        val dSizeRaw = gbb.int
                        gbb.int
                        val isCompressed = (dSizeRaw and COMPRESSED_FLAG) != 0
                        val storedSize = dSizeRaw and SIZE_MASK
                        val expectedLen = minOf(chunkSize.toLong(), isoSize - g.toLong() * chunkSize).toInt()
                        if (storedSize == 0) {
                            out.write(zeroes, 0, expectedLen)
                        } else {
                            val buf = ByteArray(storedSize)
                            raf.seek(off4 shl 2)
                            raf.readFully(buf)
                            val decoded = if (isCompressed) Zstd.decompress(buf, expectedLen) else buf
                            out.write(decoded, 0, expectedLen)
                        }
                    }
                }
            }
            true
        }.getOrElse { false }
    }
}
