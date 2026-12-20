package com.example

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Motores reales y verificados para:
 * - Compresión / extracción ZIP (PKWARE estándar + verificación CRC-32 bit a bit)
 * - Compresión / descompresión CSO v1 para Sony PSP (CISO header + raw deflate por sector de 2048 B)
 */
object RomZipAndCsoEngine {

    private const val IO_BUFFER_SIZE = 64 * 1024
    private const val CSO_BLOCK_SIZE = 2048
    private const val CSO_HEADER_SIZE = 24
    private val CSO_MAGIC = byteArrayOf('C'.code.toByte(), 'I'.code.toByte(), 'S'.code.toByte(), 'O'.code.toByte())

    // =========================================================================
    // ZIP COMPRESS / VERIFY / EXTRACT
    // =========================================================================

    fun compressFilesToZip(
        sourceFiles: List<File>,
        outputZipFile: File,
        compressionLevel: Int = 6,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): RomConversionFileResult {
        val validSources = sourceFiles.filter { it.exists() && it.isFile }
        if (validSources.isEmpty()) {
            return RomConversionFileResult(
                sourceName = outputZipFile.nameWithoutExtension,
                outputName = outputZipFile.name,
                originalBytes = 0L,
                outputBytes = 0L,
                verified = false,
                success = false,
                message = "No se encontró el archivo de origen."
            )
        }
        val totalInputBytes = validSources.sumOf { it.length() }.coerceAtLeast(1L)
        val level = compressionLevel.coerceIn(1, 9)
        val tmpFile = File(outputZipFile.parentFile ?: File("."), "${outputZipFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        val expectedCrcs = LinkedHashMap<String, Pair<Long, Long>>() // entryName -> (size, crc32)
        val buf = ByteArray(IO_BUFFER_SIZE)
        var processedBytes = 0L

        return try {
            outputZipFile.parentFile?.mkdirs()
            ZipOutputStream(BufferedOutputStream(FileOutputStream(tmpFile), IO_BUFFER_SIZE)).use { zos ->
                zos.setLevel(level)
                for (src in validSources) {
                    if (isCancelled()) {
                        tmpFile.delete()
                        return cancelledResult(src.name, outputZipFile.name, totalInputBytes)
                    }
                    val entry = ZipEntry(src.name)
                    entry.time = src.lastModified()
                    zos.putNextEntry(entry)

                    val crc = CRC32()
                    var entryBytes = 0L
                    BufferedInputStream(FileInputStream(src), IO_BUFFER_SIZE).use { bis ->
                        while (true) {
                            if (isCancelled()) {
                                tmpFile.delete()
                                return cancelledResult(src.name, outputZipFile.name, totalInputBytes)
                            }
                            val read = bis.read(buf)
                            if (read <= 0) break
                            zos.write(buf, 0, read)
                            crc.update(buf, 0, read)
                            entryBytes += read
                            processedBytes += read
                            // Reserve last 10% for CRC verification pass
                            onProgress(((processedBytes.toFloat() / totalInputBytes.toFloat()) * 0.90f).coerceIn(0f, 0.90f))
                        }
                    }
                    zos.closeEntry()
                    expectedCrcs[src.name] = entryBytes to crc.value
                }
                zos.finish()
            }

            if (isCancelled()) {
                tmpFile.delete()
                return cancelledResult(validSources.first().name, outputZipFile.name, totalInputBytes)
            }

            // Verification pass: re-open ZIP and validate CRC-32 & exact byte count for every entry
            val verifiedOk = verifyZipIntegrity(tmpFile, expectedCrcs, isCancelled) { vFrac ->
                onProgress(0.90f + (vFrac * 0.10f))
            }
            if (isCancelled()) {
                tmpFile.delete()
                return cancelledResult(validSources.first().name, outputZipFile.name, totalInputBytes)
            }
            if (!verifiedOk) {
                tmpFile.delete()
                return RomConversionFileResult(
                    sourceName = validSources.first().name,
                    outputName = outputZipFile.name,
                    originalBytes = totalInputBytes,
                    outputBytes = 0L,
                    verified = false,
                    success = false,
                    message = "La verificación CRC-32 del archivo ZIP falló."
                )
            }

            if (outputZipFile.exists()) outputZipFile.delete()
            if (!tmpFile.renameTo(outputZipFile)) {
                tmpFile.copyTo(outputZipFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f)

            val outSize = outputZipFile.length()
            val savedPct = if (totalInputBytes > 0) ((totalInputBytes - outSize) * 100L / totalInputBytes) else 0L
            RomConversionFileResult(
                sourceName = if (validSources.size == 1) validSources.first().name else "${validSources.size} archivos",
                outputName = outputZipFile.name,
                originalBytes = totalInputBytes,
                outputBytes = outSize,
                verified = true,
                success = true,
                message = if (savedPct >= 0) "ZIP verificado (-$savedPct%)" else "ZIP verificado"
            )
        } catch (e: Exception) {
            tmpFile.delete()
            RomConversionFileResult(
                sourceName = validSources.first().name,
                outputName = outputZipFile.name,
                originalBytes = totalInputBytes,
                outputBytes = 0L,
                verified = false,
                success = false,
                message = "Error creando ZIP: ${e.message ?: e::class.java.simpleName}"
            )
        }
    }

    private fun verifyZipIntegrity(
        zipFile: File,
        expectedEntries: Map<String, Pair<Long, Long>>,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): Boolean {
        val buf = ByteArray(IO_BUFFER_SIZE)
        var verifiedCount = 0
        val total = expectedEntries.size.coerceAtLeast(1)
        return try {
            ZipFile(zipFile).use { zf ->
                for ((name, expected) in expectedEntries) {
                    if (isCancelled()) return false
                    val entry = zf.getEntry(name) ?: return false
                    val crc = CRC32()
                    var count = 0L
                    zf.getInputStream(entry).use { ins ->
                        while (true) {
                            if (isCancelled()) return false
                            val read = ins.read(buf)
                            if (read <= 0) break
                            crc.update(buf, 0, read)
                            count += read
                        }
                    }
                    if (count != expected.first || crc.value != expected.second) return false
                    verifiedCount++
                    onProgress(verifiedCount.toFloat() / total.toFloat())
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun extractZip(
        zipFile: File,
        destDir: File,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): RomConversionFileResult {
        if (!zipFile.exists() || !zipFile.isFile) {
            return RomConversionFileResult(zipFile.name, destDir.name, 0L, 0L, false, false, "No existe el ZIP.")
        }
        val totalZipBytes = zipFile.length().coerceAtLeast(1L)
        val createdFiles = mutableListOf<File>()
        val buf = ByteArray(IO_BUFFER_SIZE)
        var totalExtractedBytes = 0L

        return try {
            destDir.mkdirs()
            val canonicalDest = destDir.canonicalPath
            val totalEntries = runCatching { ZipFile(zipFile).use { it.size() } }.getOrDefault(1).coerceAtLeast(1)
            var entryIdx = 0

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile), IO_BUFFER_SIZE)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (isCancelled()) {
                        createdFiles.forEach { it.delete() }
                        return cancelledResult(zipFile.name, destDir.name, totalZipBytes)
                    }
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val safeName = File(entry.name).name
                    val target = File(destDir, safeName)
                    if (!target.canonicalPath.startsWith(canonicalDest + File.separator)) {
                        zis.closeEntry()
                        continue
                    }
                    val tmpOut = File(destDir, "$safeName.tmp")
                    if (tmpOut.exists()) tmpOut.delete()
                    BufferedOutputStream(FileOutputStream(tmpOut), IO_BUFFER_SIZE).use { bos ->
                        while (true) {
                            if (isCancelled()) {
                                tmpOut.delete()
                                createdFiles.forEach { it.delete() }
                                return cancelledResult(zipFile.name, destDir.name, totalZipBytes)
                            }
                            val read = zis.read(buf)
                            if (read <= 0) break
                            bos.write(buf, 0, read)
                            totalExtractedBytes += read
                        }
                    }
                    if (target.exists()) target.delete()
                    if (!tmpOut.renameTo(target)) {
                        tmpOut.copyTo(target, overwrite = true)
                        tmpOut.delete()
                    }
                    createdFiles.add(target)
                    zis.closeEntry()
                    entryIdx++
                    onProgress((entryIdx.toFloat() / totalEntries.toFloat()).coerceIn(0f, 1f))
                }
            }
            onProgress(1f)
            if (createdFiles.isEmpty()) {
                RomConversionFileResult(zipFile.name, "", totalZipBytes, 0L, false, false, "El ZIP no contenía archivos.")
            } else {
                RomConversionFileResult(
                    sourceName = zipFile.name,
                    outputName = createdFiles.first().name,
                    originalBytes = totalZipBytes,
                    outputBytes = totalExtractedBytes,
                    verified = true,
                    success = true,
                    message = "Extraídos ${createdFiles.size} archivo(s)"
                )
            }
        } catch (e: Exception) {
            createdFiles.forEach { it.delete() }
            RomConversionFileResult(
                sourceName = zipFile.name,
                outputName = "",
                originalBytes = totalZipBytes,
                outputBytes = 0L,
                verified = false,
                success = false,
                message = "Error extrayendo ZIP: ${e.message ?: e::class.java.simpleName}"
            )
        }
    }

    // =========================================================================
    // PSP CISO v1 (ISO <-> CSO)
    // =========================================================================

    fun compressIsoToCso(
        isoFile: File,
        outputCsoFile: File,
        compressionLevel: Int = 6,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): RomConversionFileResult {
        if (!isoFile.exists() || !isoFile.isFile) {
            return RomConversionFileResult(isoFile.name, outputCsoFile.name, 0L, 0L, false, false, "No existe el ISO.")
        }
        val totalBytes = isoFile.length()
        if (totalBytes <= 0L) {
            return RomConversionFileResult(isoFile.name, outputCsoFile.name, 0L, 0L, false, false, "El archivo ISO está vacío.")
        }
        val numBlocks = ((totalBytes + CSO_BLOCK_SIZE - 1L) / CSO_BLOCK_SIZE).toInt()
        if (numBlocks <= 0) {
            return RomConversionFileResult(isoFile.name, outputCsoFile.name, totalBytes, 0L, false, false, "Tamaño ISO no soportado.")
        }

        val tmpFile = File(outputCsoFile.parentFile ?: File("."), "${outputCsoFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        val level = compressionLevel.coerceIn(1, 9)
        val indexTable = IntArray(numBlocks + 1)
        val sourceCrc = CRC32()
        val readBuf = ByteArray(CSO_BLOCK_SIZE)
        val compBuf = ByteArray(CSO_BLOCK_SIZE + 512)
        val deflater = Deflater(level, true)

        return try {
            outputCsoFile.parentFile?.mkdirs()
            RandomAccessFile(tmpFile, "rw").use { raf ->
                // Write placeholder header + index table
                val header = ByteBuffer.allocate(CSO_HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN).apply {
                    put(CSO_MAGIC)
                    putInt(CSO_HEADER_SIZE)
                    putLong(totalBytes)
                    putInt(CSO_BLOCK_SIZE)
                    put(1.toByte()) // version 1
                    put(0.toByte()) // align = 0 (byte-aligned offsets)
                    putShort(0)     // reserved
                }.array()
                raf.write(header)
                val indexOffset = raf.filePointer
                raf.write(ByteArray((numBlocks + 1) * 4))

                BufferedInputStream(FileInputStream(isoFile), IO_BUFFER_SIZE).use { bis ->
                    for (blockIdx in 0 until numBlocks) {
                        if (isCancelled()) {
                            tmpFile.delete()
                            return cancelledResult(isoFile.name, outputCsoFile.name, totalBytes)
                        }
                        var filled = 0
                        while (filled < CSO_BLOCK_SIZE) {
                            val r = bis.read(readBuf, filled, CSO_BLOCK_SIZE - filled)
                            if (r <= 0) break
                            filled += r
                        }
                        if (filled > 0) {
                            sourceCrc.update(readBuf, 0, filled)
                        }
                        if (filled < CSO_BLOCK_SIZE) {
                            java.util.Arrays.fill(readBuf, filled, CSO_BLOCK_SIZE, 0.toByte())
                        }

                        val curPos = raf.filePointer.toInt()
                        deflater.reset()
                        deflater.setInput(readBuf, 0, CSO_BLOCK_SIZE)
                        deflater.finish()
                        val compLen = deflater.deflate(compBuf)
                        val isCompressed = deflater.finished() && compLen > 0 && compLen < CSO_BLOCK_SIZE

                        if (isCompressed) {
                            indexTable[blockIdx] = curPos
                            raf.write(compBuf, 0, compLen)
                        } else {
                            // Bit 31 marks uncompressed raw block
                            indexTable[blockIdx] = curPos or Int.MIN_VALUE
                            raf.write(readBuf, 0, CSO_BLOCK_SIZE)
                        }

                        if (blockIdx and 0x3F == 0 || blockIdx == numBlocks - 1) {
                            onProgress(((blockIdx + 1).toFloat() / numBlocks.toFloat()) * 0.90f)
                        }
                    }
                    indexTable[numBlocks] = raf.filePointer.toInt()
                }

                // Write real index table back
                raf.seek(indexOffset)
                val tableBuf = ByteBuffer.allocate((numBlocks + 1) * 4).order(ByteOrder.LITTLE_ENDIAN)
                for (entry in indexTable) tableBuf.putInt(entry)
                raf.write(tableBuf.array())
            }

            if (isCancelled()) {
                tmpFile.delete()
                return cancelledResult(isoFile.name, outputCsoFile.name, totalBytes)
            }

            val verifiedOk = verifyCsoAgainstCrc(tmpFile, totalBytes, sourceCrc.value, isCancelled) { vf ->
                onProgress(0.90f + vf * 0.10f)
            }
            if (isCancelled()) {
                tmpFile.delete()
                return cancelledResult(isoFile.name, outputCsoFile.name, totalBytes)
            }
            if (!verifiedOk) {
                tmpFile.delete()
                return RomConversionFileResult(isoFile.name, outputCsoFile.name, totalBytes, 0L, false, false, "La verificación del CSO falló.")
            }

            if (outputCsoFile.exists()) outputCsoFile.delete()
            if (!tmpFile.renameTo(outputCsoFile)) {
                tmpFile.copyTo(outputCsoFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f)

            val outSize = outputCsoFile.length()
            val savedPct = ((totalBytes - outSize) * 100L / totalBytes).coerceAtLeast(0L)
            RomConversionFileResult(
                sourceName = isoFile.name,
                outputName = outputCsoFile.name,
                originalBytes = totalBytes,
                outputBytes = outSize,
                verified = true,
                success = true,
                message = "CSO v1 verificado (-$savedPct%)"
            )
        } catch (e: Exception) {
            tmpFile.delete()
            RomConversionFileResult(
                sourceName = isoFile.name,
                outputName = outputCsoFile.name,
                originalBytes = totalBytes,
                outputBytes = 0L,
                verified = false,
                success = false,
                message = "Error creando CSO: ${e.message ?: e::class.java.simpleName}"
            )
        } finally {
            deflater.end()
        }
    }

    fun decompressCsoToIso(
        csoFile: File,
        outputIsoFile: File,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): RomConversionFileResult {
        if (!csoFile.exists() || !csoFile.isFile) {
            return RomConversionFileResult(csoFile.name, outputIsoFile.name, 0L, 0L, false, false, "No existe el CSO.")
        }
        val origSize = csoFile.length()
        val tmpFile = File(outputIsoFile.parentFile ?: File("."), "${outputIsoFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        val inflater = Inflater(true)

        return try {
            outputIsoFile.parentFile?.mkdirs()
            RandomAccessFile(csoFile, "r").use { raf ->
                val headerBytes = ByteArray(CSO_HEADER_SIZE)
                raf.readFully(headerBytes)
                val hb = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
                val magic = ByteArray(4)
                hb.get(magic)
                if (!magic.contentEquals(CSO_MAGIC)) {
                    return RomConversionFileResult(csoFile.name, outputIsoFile.name, origSize, 0L, false, false, "Archivo CSO inválido (cabecera incorrecta).")
                }
                hb.int // headerSize
                val totalBytes = hb.long
                val blockSize = hb.int
                hb.get() // version
                val align = hb.get().toInt() and 0xFF
                val numBlocks = ((totalBytes + blockSize - 1L) / blockSize).toInt()

                val tableBytes = ByteArray((numBlocks + 1) * 4)
                raf.readFully(tableBytes)
                val tb = ByteBuffer.wrap(tableBytes).order(ByteOrder.LITTLE_ENDIAN)
                val indexTable = IntArray(numBlocks + 1) { tb.int }

                val outBuf = ByteArray(blockSize)
                var remaining = totalBytes

                BufferedOutputStream(FileOutputStream(tmpFile), IO_BUFFER_SIZE).use { bos ->
                    for (i in 0 until numBlocks) {
                        if (isCancelled()) {
                            tmpFile.delete()
                            return cancelledResult(csoFile.name, outputIsoFile.name, origSize)
                        }
                        val rawIdx = indexTable[i]
                        val plain = (rawIdx and Int.MIN_VALUE) != 0
                        val startPos = (rawIdx and 0x7FFFFFFF).toLong() shl align
                        val endPos = (indexTable[i + 1] and 0x7FFFFFFF).toLong() shl align
                        val readLen = (endPos - startPos).toInt().coerceAtLeast(0)
                        raf.seek(startPos)

                        val writeCount = minOf(remaining, blockSize.toLong()).toInt()
                        if (plain) {
                            val raw = ByteArray(readLen)
                            raf.readFully(raw)
                            bos.write(raw, 0, minOf(writeCount, raw.size))
                        } else {
                            val comp = ByteArray(readLen)
                            raf.readFully(comp)
                            inflater.reset()
                            inflater.setInput(comp)
                            var produced = 0
                            while (produced < blockSize && !inflater.finished()) {
                                val n = inflater.inflate(outBuf, produced, blockSize - produced)
                                if (n == 0) break
                                produced += n
                            }
                            if (produced < writeCount) {
                                tmpFile.delete()
                                return RomConversionFileResult(csoFile.name, outputIsoFile.name, origSize, 0L, false, false, "Bloque CSO corrupto en sector $i.")
                            }
                            bos.write(outBuf, 0, writeCount)
                        }
                        remaining -= writeCount
                        if (i and 0x3F == 0 || i == numBlocks - 1) {
                            onProgress((i + 1).toFloat() / numBlocks.toFloat())
                        }
                    }
                }
                if (tmpFile.length() != totalBytes) {
                    tmpFile.delete()
                    return RomConversionFileResult(csoFile.name, outputIsoFile.name, origSize, 0L, false, false, "Tamaño descomprimido no coincide.")
                }
            }

            if (outputIsoFile.exists()) outputIsoFile.delete()
            if (!tmpFile.renameTo(outputIsoFile)) {
                tmpFile.copyTo(outputIsoFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f)
            RomConversionFileResult(
                sourceName = csoFile.name,
                outputName = outputIsoFile.name,
                originalBytes = origSize,
                outputBytes = outputIsoFile.length(),
                verified = true,
                success = true,
                message = "ISO restaurado y verificado"
            )
        } catch (e: Exception) {
            tmpFile.delete()
            RomConversionFileResult(csoFile.name, outputIsoFile.name, origSize, 0L, false, false, "Error descomprimiendo CSO: ${e.message ?: e::class.java.simpleName}")
        } finally {
            inflater.end()
        }
    }

    private fun verifyCsoAgainstCrc(
        csoFile: File,
        expectedTotalBytes: Long,
        expectedCrc32: Long,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): Boolean {
        val inflater = Inflater(true)
        return try {
            RandomAccessFile(csoFile, "r").use { raf ->
                val hdr = ByteArray(CSO_HEADER_SIZE)
                raf.readFully(hdr)
                val hb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
                val magic = ByteArray(4)
                hb.get(magic)
                if (!magic.contentEquals(CSO_MAGIC)) return false
                hb.int
                val totalBytes = hb.long
                val blockSize = hb.int
                if (totalBytes != expectedTotalBytes || blockSize != CSO_BLOCK_SIZE) return false
                hb.get()
                val align = hb.get().toInt() and 0xFF
                val numBlocks = ((totalBytes + blockSize - 1L) / blockSize).toInt()
                val tableBytes = ByteArray((numBlocks + 1) * 4)
                raf.readFully(tableBytes)
                val tb = ByteBuffer.wrap(tableBytes).order(ByteOrder.LITTLE_ENDIAN)
                val indexTable = IntArray(numBlocks + 1) { tb.int }

                val crc = CRC32()
                val outBuf = ByteArray(blockSize)
                var remaining = totalBytes
                for (i in 0 until numBlocks) {
                    if (isCancelled()) return false
                    val rawIdx = indexTable[i]
                    val plain = (rawIdx and Int.MIN_VALUE) != 0
                    val startPos = (rawIdx and 0x7FFFFFFF).toLong() shl align
                    val endPos = (indexTable[i + 1] and 0x7FFFFFFF).toLong() shl align
                    val readLen = (endPos - startPos).toInt()
                    raf.seek(startPos)
                    val writeCount = minOf(remaining, blockSize.toLong()).toInt()
                    if (plain) {
                        val raw = ByteArray(readLen)
                        raf.readFully(raw)
                        crc.update(raw, 0, minOf(writeCount, raw.size))
                    } else {
                        val comp = ByteArray(readLen)
                        raf.readFully(comp)
                        inflater.reset()
                        inflater.setInput(comp)
                        var produced = 0
                        while (produced < blockSize && !inflater.finished()) {
                            val n = inflater.inflate(outBuf, produced, blockSize - produced)
                            if (n == 0) break
                            produced += n
                        }
                        if (produced < writeCount) return false
                        crc.update(outBuf, 0, writeCount)
                    }
                    remaining -= writeCount
                    if (i and 0x3F == 0 || i == numBlocks - 1) {
                        onProgress((i + 1).toFloat() / numBlocks.toFloat())
                    }
                }
                crc.value == expectedCrc32
            }
        } catch (_: Exception) {
            false
        } finally {
            inflater.end()
        }
    }

    private fun cancelledResult(srcName: String, outName: String, origBytes: Long) =
        RomConversionFileResult(
            sourceName = srcName,
            outputName = outName,
            originalBytes = origBytes,
            outputBytes = 0L,
            verified = false,
            success = false,
            message = "Cancelado por el usuario."
        )
}
