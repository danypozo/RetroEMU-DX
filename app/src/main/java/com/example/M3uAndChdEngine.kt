package com.example

import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Generador real de listas multidisco .m3u + codificador y verificador CHD v5 (MComprHD)
 * usando códec estándar `zlib` (raw deflate -MAX_WBITS) y metadatos oficiales `CHT2` / `DVD `.
 */
object M3uAndChdEngine {

    private const val CHD_V5_HEADER_SIZE = 124
    private const val CHD_V5_VERSION = 5
    private const val CHD_CODEC_ZLIB = 0x7A6C6962 // 'zlib'
    private const val CHD_META_CD_TRACK_V2 = 0x43485432 // 'CHT2'
    private const val CHD_META_DVD = 0x44564420 // 'DVD '
    private const val CHD_MDFLAG_CHECKSUM = 0x01

    private const val CD_SECTOR_RAW = 2352
    private const val CD_SECTOR_SUB = 96
    private const val CD_FRAME_SIZE = CD_SECTOR_RAW + CD_SECTOR_SUB // 2448
    private const val CD_FRAMES_PER_HUNK = 8
    private const val CD_HUNK_BYTES = CD_FRAME_SIZE * CD_FRAMES_PER_HUNK // 19584
    private const val CD_TRACK_PAD = 4

    private const val ISO_UNIT_BYTES = 2048
    private const val ISO_HUNK_BYTES = 2048 * 8 // 16384

    private const val COMP_TYPE_0 = 0
    private const val COMP_NONE = 4

    // =========================================================================
    // MULTI-DISC .M3U GENERATOR
    // =========================================================================

    private val DISC_REGEX = Regex(
        """(?i)\s*[\(\[\-_]?\s*(?:disc|disk|cd)\s*0*(\d+)(?:\s*(?:of|de|/)\s*\d+)?\s*[\)\]]?"""
    )

    private val MULTI_DISC_EXTS = setOf("chd", "cue", "gdi", "iso", "pbp", "rvz", "gcz", "ciso", "gcm")

    fun scanMultiDiscGroups(systemId: String, systemDisplayName: String, directory: File): List<MultiDiscGroup> {
        if (!directory.exists() || !directory.isDirectory) return emptyList()
        val files = directory.listFiles()?.filter {
            it.isFile && it.extension.lowercase(Locale.ROOT) in MULTI_DISC_EXTS
        } ?: return emptyList()

        data class ParsedDisc(val file: File, val baseTitle: String, val discNumber: Int)

        val parsed = files.mapNotNull { file ->
            val nameNoExt = file.nameWithoutExtension
            val match = DISC_REGEX.find(nameNoExt) ?: return@mapNotNull null
            val discNum = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val base = nameNoExt.removeRange(match.range)
                .replace(Regex("""\s{2,}"""), " ")
                .trim(' ', '-', '_', '.')
            if (base.isBlank()) null else ParsedDisc(file, base, discNum)
        }

        return parsed
            .groupBy { it.baseTitle.lowercase(Locale.ROOT) }
            .values
            .filter { group -> group.map { it.discNumber }.distinct().size >= 2 }
            .map { group ->
                val sorted = group.sortedBy { it.discNumber }
                val baseTitle = sorted.first().baseTitle
                val m3uFile = File(directory, "$baseTitle.m3u")
                MultiDiscGroup(
                    systemId = systemId,
                    systemDisplayName = systemDisplayName,
                    baseTitle = baseTitle,
                    directory = directory,
                    discFiles = sorted.map { it.file },
                    outputM3uFile = m3uFile,
                    alreadyExists = m3uFile.exists()
                )
            }
            .sortedBy { it.baseTitle.lowercase(Locale.ROOT) }
    }

    fun generateM3uPlaylist(group: MultiDiscGroup): RomConversionFileResult {
        return try {
            val missing = group.discFiles.filter { !it.exists() }
            if (missing.isNotEmpty()) {
                return RomConversionFileResult(
                    sourceName = group.baseTitle,
                    outputName = group.outputM3uFile.name,
                    originalBytes = 0L,
                    outputBytes = 0L,
                    verified = false,
                    success = false,
                    message = "Falta archivo de disco: ${missing.first().name}"
                )
            }
            val content = group.discFiles.joinToString(separator = "\n", postfix = "\n") { it.name }
            group.outputM3uFile.writeText(content, Charsets.UTF_8)
            val lines = group.outputM3uFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }
            val verified = lines.size == group.discFiles.size &&
                lines.all { File(group.directory, it).exists() }
            RomConversionFileResult(
                sourceName = "${group.baseTitle} (${group.discFiles.size} discos)",
                outputName = group.outputM3uFile.name,
                originalBytes = 0L,
                outputBytes = group.outputM3uFile.length(),
                verified = verified,
                success = verified,
                message = if (verified) "Lista M3U creada (${lines.size} discos)" else "Error verificando M3U"
            )
        } catch (e: Exception) {
            RomConversionFileResult(
                sourceName = group.baseTitle,
                outputName = group.outputM3uFile.name,
                originalBytes = 0L,
                outputBytes = 0L,
                verified = false,
                success = false,
                message = "Error creando M3U: ${e.message ?: e::class.java.simpleName}"
            )
        }
    }

    // =========================================================================
    // CUE / GDI PARSER
    // =========================================================================

    data class DiscTrackSpec(
        val number: Int,
        val file: File,
        val sectorSize: Int,
        val typeTag: String, // MODE1_RAW, MODE2_RAW, MODE1, AUDIO
        val frames: Int,
        val fileOffsetBytes: Long = 0L
    )

    fun parseCueSheet(cueFile: File): List<DiscTrackSpec> {
        val parent = cueFile.parentFile ?: return emptyList()
        val rawLines = runCatching { cueFile.readLines(Charsets.UTF_8) }.getOrElse {
            cueFile.readLines(Charsets.ISO_8859_1)
        }
        val tracks = mutableListOf<DiscTrackSpec>()
        var currentFile: File? = null
        var currentTrackNum = 0
        var currentMode = "MODE1/2352"
        var currentIndex01Msf: Long? = null

        fun flushTrack() {
            val f = currentFile ?: return
            if (currentTrackNum <= 0 || !f.exists()) return
            val sectorSize = when {
                currentMode.contains("2048") -> 2048
                currentMode.contains("2336") -> 2336
                else -> 2352
            }
            val typeTag = when {
                currentMode.contains("AUDIO") -> "AUDIO"
                currentMode.contains("MODE2") -> if (sectorSize == 2352) "MODE2_RAW" else "MODE2"
                else -> if (sectorSize == 2352) "MODE1_RAW" else "MODE1"
            }
            val offsetFrames = currentIndex01Msf ?: 0L
            val offsetBytes = offsetFrames * sectorSize
            val frames = ((f.length() - offsetBytes).coerceAtLeast(0L) / sectorSize).toInt()
            if (frames > 0) {
                tracks.add(DiscTrackSpec(currentTrackNum, f, sectorSize, typeTag, frames, offsetBytes))
            }
        }

        val fileRegex = Regex("""(?i)^\s*FILE\s+"([^"]+)"|^\s*FILE\s+(\S+)""")
        val trackRegex = Regex("""(?i)^\s*TRACK\s+(\d+)\s+(\S+)""")
        val index01Regex = Regex("""(?i)^\s*INDEX\s+01\s+(\d+):(\d+):(\d+)""")

        var tracksInSameFile = 0
        for (line in rawLines) {
            val fm = fileRegex.find(line)
            if (fm != null) {
                if (tracksInSameFile > 0) flushTrack()
                val fname = fm.groupValues[1].ifBlank { fm.groupValues[2] }
                currentFile = resolveCaseInsensitiveFile(parent, fname)
                currentTrackNum = 0
                tracksInSameFile = 0
                currentIndex01Msf = null
                continue
            }
            val tm = trackRegex.find(line)
            if (tm != null) {
                if (tracksInSameFile > 0) flushTrack()
                currentTrackNum = tm.groupValues[1].toIntOrNull() ?: (tracks.size + 1)
                currentMode = tm.groupValues[2].uppercase(Locale.ROOT)
                currentIndex01Msf = null
                tracksInSameFile++
                continue
            }
            val im = index01Regex.find(line)
            if (im != null) {
                val m = im.groupValues[1].toLongOrNull() ?: 0L
                val s = im.groupValues[2].toLongOrNull() ?: 0L
                val f = im.groupValues[3].toLongOrNull() ?: 0L
                // If multiple tracks share one single .bin file, track offset is MSF; single-file tracks start at 0
                currentIndex01Msf = if (tracksInSameFile > 1 || tracks.any { it.file == currentFile }) {
                    (m * 60L + s) * 75L + f
                } else 0L
            }
        }
        if (tracksInSameFile > 0) flushTrack()
        return tracks
    }

    fun parseGdiSheet(gdiFile: File): List<DiscTrackSpec> {
        val parent = gdiFile.parentFile ?: return emptyList()
        val lines = gdiFile.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()
        val tracks = mutableListOf<DiscTrackSpec>()
        val rowRegex = Regex("""^(\d+)\s+(\d+)\s+(\d+)\s+(\d+)\s+(?:"([^"]+)"|(\S+))""")
        for (i in 1 until lines.size) {
            val m = rowRegex.find(lines[i]) ?: continue
            val num = m.groupValues[1].toIntOrNull() ?: continue
            val ctrl = m.groupValues[3].toIntOrNull() ?: 0
            val secSize = m.groupValues[4].toIntOrNull() ?: 2352
            val fname = m.groupValues[5].ifBlank { m.groupValues[6] }
            val file = resolveCaseInsensitiveFile(parent, fname) ?: continue
            val typeTag = if ((ctrl and 4) != 0) {
                if (secSize == 2352) "MODE1_RAW" else "MODE1"
            } else {
                "AUDIO"
            }
            val frames = (file.length() / secSize).toInt()
            if (frames > 0) {
                tracks.add(DiscTrackSpec(num, file, secSize, typeTag, frames))
            }
        }
        return tracks
    }

    private fun resolveCaseInsensitiveFile(dir: File, name: String): File? {
        val direct = File(dir, name)
        if (direct.exists()) return direct
        val targetLower = File(name).name.lowercase(Locale.ROOT)
        return dir.listFiles()?.firstOrNull { it.name.lowercase(Locale.ROOT) == targetLower }
    }

    // =========================================================================
    // CHD v5 ENCODER (MComprHD + zlib + CHT2 / DVD + Huffman map + SHA-1)
    // =========================================================================

    fun convertToChdV5(
        sourceFile: File,
        outputChdFile: File,
        compressionLevel: Int = 6,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): RomConversionFileResult {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            return RomConversionFileResult(sourceFile.name, outputChdFile.name, 0L, 0L, false, false, "Archivo de origen no encontrado.")
        }
        val ext = sourceFile.extension.lowercase(Locale.ROOT)
        return when (ext) {
            "cue" -> {
                val tracks = parseCueSheet(sourceFile)
                if (tracks.isEmpty()) {
                    RomConversionFileResult(sourceFile.name, outputChdFile.name, sourceFile.length(), 0L, false, false, "No se pudieron leer pistas válidas del archivo .cue.")
                } else {
                    encodeCdTracksToChdV5(sourceFile.name, tracks, outputChdFile, compressionLevel, isCancelled, onProgress)
                }
            }
            "gdi" -> {
                val tracks = parseGdiSheet(sourceFile)
                if (tracks.isEmpty()) {
                    RomConversionFileResult(sourceFile.name, outputChdFile.name, sourceFile.length(), 0L, false, false, "No se pudieron leer pistas válidas del archivo .gdi.")
                } else {
                    encodeCdTracksToChdV5(sourceFile.name, tracks, outputChdFile, compressionLevel, isCancelled, onProgress)
                }
            }
            "iso", "img", "bin" -> {
                encodeRawIsoToChdV5(sourceFile, outputChdFile, compressionLevel, isCancelled, onProgress)
            }
            else -> {
                RomConversionFileResult(sourceFile.name, outputChdFile.name, sourceFile.length(), 0L, false, false, "Formato .$ext no compatible con conversión a CHD.")
            }
        }
    }

    private fun encodeCdTracksToChdV5(
        sourceName: String,
        tracks: List<DiscTrackSpec>,
        outputChdFile: File,
        compressionLevel: Int,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): RomConversionFileResult {
        val origBytes = tracks.map { it.file }.distinct().sumOf { it.length() }.coerceAtLeast(1L)
        val paddedFramesPerTrack = tracks.map { ((it.frames + CD_TRACK_PAD - 1) / CD_TRACK_PAD) * CD_TRACK_PAD }
        val totalFrames = paddedFramesPerTrack.sum()
        val logicalBytes = totalFrames.toLong() * CD_FRAME_SIZE.toLong()
        val totalHunks = ((totalFrames + CD_FRAMES_PER_HUNK - 1) / CD_FRAMES_PER_HUNK)

        val metaEntries = tracks.map { t ->
            val metaStr = "TRACK:${t.number} TYPE:${t.typeTag} SUBTYPE:NONE FRAMES:${t.frames} PREGAP:0 PGTYPE:MODE1 PGSUB:NONE POSTGAP:0\u0000"
            CHD_META_CD_TRACK_V2 to metaStr.toByteArray(Charsets.US_ASCII)
        }

        val tmpFile = File(outputChdFile.parentFile ?: File("."), "${outputChdFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        val level = compressionLevel.coerceIn(1, 9)
        val deflater = Deflater(level, true)

        return try {
            outputChdFile.parentFile?.mkdirs()
            val rawSha1 = MessageDigest.getInstance("SHA-1")
            val compTypes = ByteArray(totalHunks)
            val compLengths = IntArray(totalHunks)
            val hunkOffsets = LongArray(totalHunks)
            val hunkCrcs = IntArray(totalHunks)

            val hunkBuf = ByteArray(CD_HUNK_BYTES)
            val compBuf = ByteArray(CD_HUNK_BYTES + 1024)
            val sectorScratch = ByteArray(CD_SECTOR_RAW)

            RandomAccessFile(tmpFile, "rw").use { raf ->
                // Placeholder 124-byte header
                raf.write(ByteArray(CHD_V5_HEADER_SIZE))

                // Write metadata chain immediately after header
                val metaOffset = CHD_V5_HEADER_SIZE.toLong()
                writeMetadataChain(raf, metaEntries)
                val firstHunkOffset = raf.filePointer

                var trackIdx = 0
                var frameInTrack = 0
                var currentStream: BufferedInputStream? = null
                fun openTrackStream(idx: Int) {
                    currentStream?.close()
                    val t = tracks[idx]
                    val fis = FileInputStream(t.file)
                    if (t.fileOffsetBytes > 0L) fis.channel.position(t.fileOffsetBytes)
                    currentStream = BufferedInputStream(fis, 64 * 1024)
                    frameInTrack = 0
                }
                openTrackStream(0)

                try {
                    for (h in 0 until totalHunks) {
                        if (isCancelled()) {
                            tmpFile.delete()
                            return cancelledResult(sourceName, outputChdFile.name, origBytes)
                        }
                        java.util.Arrays.fill(hunkBuf, 0.toByte())
                        for (f in 0 until CD_FRAMES_PER_HUNK) {
                            if (trackIdx >= tracks.size) break
                            val track = tracks[trackIdx]
                            val paddedCount = paddedFramesPerTrack[trackIdx]
                            val destOff = f * CD_FRAME_SIZE
                            if (frameInTrack < track.frames) {
                                val readLen = readFully(currentStream!!, sectorScratch, track.sectorSize)
                                if (track.sectorSize == 2048) {
                                    // Wrap 2048-byte user data at offset 16 inside raw 2352-byte frame
                                    System.arraycopy(sectorScratch, 0, hunkBuf, destOff + 16, minOf(readLen, 2048))
                                } else {
                                    System.arraycopy(sectorScratch, 0, hunkBuf, destOff, minOf(readLen, CD_SECTOR_RAW))
                                }
                            }
                            frameInTrack++
                            if (frameInTrack >= paddedCount) {
                                trackIdx++
                                if (trackIdx < tracks.size) openTrackStream(trackIdx)
                            }
                        }

                        // Hash exact logical bytes into rawsha1
                        val startLogicalByte = h.toLong() * CD_HUNK_BYTES
                        val bytesForSha = minOf(CD_HUNK_BYTES.toLong(), (logicalBytes - startLogicalByte).coerceAtLeast(0L)).toInt()
                        if (bytesForSha > 0) {
                            rawSha1.update(hunkBuf, 0, bytesForSha)
                        }

                        val crc16 = crc16Ccitt(hunkBuf, 0, CD_HUNK_BYTES)
                        hunkCrcs[h] = crc16
                        hunkOffsets[h] = raf.filePointer

                        deflater.reset()
                        deflater.setInput(hunkBuf, 0, CD_HUNK_BYTES)
                        deflater.finish()
                        val compLen = deflater.deflate(compBuf)
                        if (deflater.finished() && compLen > 0 && compLen < CD_HUNK_BYTES) {
                            compTypes[h] = COMP_TYPE_0.toByte()
                            compLengths[h] = compLen
                            raf.write(compBuf, 0, compLen)
                        } else {
                            compTypes[h] = COMP_NONE.toByte()
                            compLengths[h] = CD_HUNK_BYTES
                            raf.write(hunkBuf, 0, CD_HUNK_BYTES)
                        }

                        if (h and 0x1F == 0 || h == totalHunks - 1) {
                            onProgress(((h + 1).toFloat() / totalHunks.toFloat()) * 0.90f)
                        }
                    }
                } finally {
                    currentStream?.close()
                }

                val mapOffset = raf.filePointer
                val rawSha1Bytes = rawSha1.digest()
                val overallSha1Bytes = computeOverallSha1(rawSha1Bytes, metaEntries)
                writeCompressedV5Map(raf, firstHunkOffset, totalHunks, CD_HUNK_BYTES, compTypes, compLengths, hunkOffsets, hunkCrcs)

                raf.seek(0L)
                raf.write(
                    buildV5Header(
                        logicalBytes = logicalBytes,
                        mapOffset = mapOffset,
                        metaOffset = metaOffset,
                        hunkBytes = CD_HUNK_BYTES,
                        unitBytes = CD_FRAME_SIZE,
                        rawSha1 = rawSha1Bytes,
                        overallSha1 = overallSha1Bytes
                    )
                )
            }

            finalizeAndVerifyChd(sourceName, outputChdFile, tmpFile, origBytes, isCancelled, onProgress)
        } catch (e: Exception) {
            tmpFile.delete()
            RomConversionFileResult(sourceName, outputChdFile.name, origBytes, 0L, false, false, "Error creando CHD: ${e.message ?: e::class.java.simpleName}")
        } finally {
            deflater.end()
        }
    }

    private fun encodeRawIsoToChdV5(
        isoFile: File,
        outputChdFile: File,
        compressionLevel: Int,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): RomConversionFileResult {
        val logicalBytes = isoFile.length()
        if (logicalBytes <= 0L) {
            return RomConversionFileResult(isoFile.name, outputChdFile.name, 0L, 0L, false, false, "El archivo ISO está vacío.")
        }
        val totalHunks = ((logicalBytes + ISO_HUNK_BYTES - 1L) / ISO_HUNK_BYTES).toInt()
        val metaEntries = listOf(CHD_META_DVD to ByteArray(0))

        val tmpFile = File(outputChdFile.parentFile ?: File("."), "${outputChdFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()
        val level = compressionLevel.coerceIn(1, 9)
        val deflater = Deflater(level, true)

        return try {
            outputChdFile.parentFile?.mkdirs()
            val rawSha1 = MessageDigest.getInstance("SHA-1")
            val compTypes = ByteArray(totalHunks)
            val compLengths = IntArray(totalHunks)
            val hunkOffsets = LongArray(totalHunks)
            val hunkCrcs = IntArray(totalHunks)
            val hunkBuf = ByteArray(ISO_HUNK_BYTES)
            val compBuf = ByteArray(ISO_HUNK_BYTES + 1024)

            RandomAccessFile(tmpFile, "rw").use { raf ->
                raf.write(ByteArray(CHD_V5_HEADER_SIZE))
                val metaOffset = CHD_V5_HEADER_SIZE.toLong()
                writeMetadataChain(raf, metaEntries)
                val firstHunkOffset = raf.filePointer

                BufferedInputStream(FileInputStream(isoFile), 64 * 1024).use { bis ->
                    for (h in 0 until totalHunks) {
                        if (isCancelled()) {
                            tmpFile.delete()
                            return cancelledResult(isoFile.name, outputChdFile.name, logicalBytes)
                        }
                        val readLen = readFully(bis, hunkBuf, ISO_HUNK_BYTES)
                        if (readLen < ISO_HUNK_BYTES) {
                            java.util.Arrays.fill(hunkBuf, readLen, ISO_HUNK_BYTES, 0.toByte())
                        }
                        rawSha1.update(hunkBuf, 0, readLen)
                        val crc16 = crc16Ccitt(hunkBuf, 0, ISO_HUNK_BYTES)
                        hunkCrcs[h] = crc16
                        hunkOffsets[h] = raf.filePointer

                        deflater.reset()
                        deflater.setInput(hunkBuf, 0, ISO_HUNK_BYTES)
                        deflater.finish()
                        val compLen = deflater.deflate(compBuf)
                        if (deflater.finished() && compLen > 0 && compLen < ISO_HUNK_BYTES) {
                            compTypes[h] = COMP_TYPE_0.toByte()
                            compLengths[h] = compLen
                            raf.write(compBuf, 0, compLen)
                        } else {
                            compTypes[h] = COMP_NONE.toByte()
                            compLengths[h] = ISO_HUNK_BYTES
                            raf.write(hunkBuf, 0, ISO_HUNK_BYTES)
                        }

                        if (h and 0x1F == 0 || h == totalHunks - 1) {
                            onProgress(((h + 1).toFloat() / totalHunks.toFloat()) * 0.90f)
                        }
                    }
                }

                val mapOffset = raf.filePointer
                val rawSha1Bytes = rawSha1.digest()
                val overallSha1Bytes = computeOverallSha1(rawSha1Bytes, metaEntries)
                writeCompressedV5Map(raf, firstHunkOffset, totalHunks, ISO_HUNK_BYTES, compTypes, compLengths, hunkOffsets, hunkCrcs)

                raf.seek(0L)
                raf.write(
                    buildV5Header(
                        logicalBytes = logicalBytes,
                        mapOffset = mapOffset,
                        metaOffset = metaOffset,
                        hunkBytes = ISO_HUNK_BYTES,
                        unitBytes = ISO_UNIT_BYTES,
                        rawSha1 = rawSha1Bytes,
                        overallSha1 = overallSha1Bytes
                    )
                )
            }

            finalizeAndVerifyChd(isoFile.name, outputChdFile, tmpFile, logicalBytes, isCancelled, onProgress)
        } catch (e: Exception) {
            tmpFile.delete()
            RomConversionFileResult(isoFile.name, outputChdFile.name, logicalBytes, 0L, false, false, "Error creando CHD: ${e.message ?: e::class.java.simpleName}")
        } finally {
            deflater.end()
        }
    }

    private fun finalizeAndVerifyChd(
        sourceName: String,
        outputChdFile: File,
        tmpFile: File,
        origBytes: Long,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): RomConversionFileResult {
        if (isCancelled()) {
            tmpFile.delete()
            return cancelledResult(sourceName, outputChdFile.name, origBytes)
        }
        val ok = verifyChdV5File(tmpFile, isCancelled) { vf ->
            onProgress(0.90f + vf * 0.10f)
        }
        if (isCancelled()) {
            tmpFile.delete()
            return cancelledResult(sourceName, outputChdFile.name, origBytes)
        }
        if (!ok) {
            tmpFile.delete()
            return RomConversionFileResult(sourceName, outputChdFile.name, origBytes, 0L, false, false, "La verificación SHA-1 / CRC-16 del CHD v5 falló.")
        }
        if (outputChdFile.exists()) outputChdFile.delete()
        if (!tmpFile.renameTo(outputChdFile)) {
            tmpFile.copyTo(outputChdFile, overwrite = true)
            tmpFile.delete()
        }
        onProgress(1f)
        val outSize = outputChdFile.length()
        val savedPct = if (origBytes > 0) ((origBytes - outSize) * 100L / origBytes) else 0L
        return RomConversionFileResult(
            sourceName = sourceName,
            outputName = outputChdFile.name,
            originalBytes = origBytes,
            outputBytes = outSize,
            verified = true,
            success = true,
            message = if (savedPct >= 0) "CHD v5 verificado (-$savedPct%)" else "CHD v5 verificado"
        )
    }

    private fun buildV5Header(
        logicalBytes: Long,
        mapOffset: Long,
        metaOffset: Long,
        hunkBytes: Int,
        unitBytes: Int,
        rawSha1: ByteArray,
        overallSha1: ByteArray
    ): ByteArray {
        val bb = ByteBuffer.allocate(CHD_V5_HEADER_SIZE).order(ByteOrder.BIG_ENDIAN)
        bb.put("MComprHD".toByteArray(Charsets.US_ASCII))
        bb.putInt(CHD_V5_HEADER_SIZE)
        bb.putInt(CHD_V5_VERSION)
        bb.putInt(CHD_CODEC_ZLIB)
        bb.putInt(0)
        bb.putInt(0)
        bb.putInt(0)
        bb.putLong(logicalBytes)
        bb.putLong(mapOffset)
        bb.putLong(metaOffset)
        bb.putInt(hunkBytes)
        bb.putInt(unitBytes)
        bb.put(rawSha1, 0, 20)
        bb.put(overallSha1, 0, 20)
        bb.put(ByteArray(20)) // parentsha1 = 0
        return bb.array()
    }

    private fun writeMetadataChain(raf: RandomAccessFile, entries: List<Pair<Int, ByteArray>>) {
        for (i in entries.indices) {
            val (tag, payload) = entries[i]
            val isLast = i == entries.lastIndex
            val nextOffset = if (isLast) 0L else (raf.filePointer + 16L + payload.size)
            val hdr = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
            hdr.putInt(tag)
            hdr.put(CHD_MDFLAG_CHECKSUM.toByte())
            hdr.put(((payload.size ushr 16) and 0xFF).toByte())
            hdr.put(((payload.size ushr 8) and 0xFF).toByte())
            hdr.put((payload.size and 0xFF).toByte())
            hdr.putLong(nextOffset)
            raf.write(hdr.array())
            if (payload.isNotEmpty()) raf.write(payload)
        }
    }

    private fun writeCompressedV5Map(
        raf: RandomAccessFile,
        firstOffset: Long,
        totalHunks: Int,
        hunkBytes: Int,
        compTypes: ByteArray,
        compLengths: IntArray,
        hunkOffsets: LongArray,
        hunkCrcs: IntArray
    ) {
        // Build raw 12-byte map entries to compute exact CHD v5 mapcrc (CRC-16/CCITT-FALSE)
        val rawMap = ByteArray(totalHunks * 12)
        for (h in 0 until totalHunks) {
            val p = h * 12
            val type = compTypes[h].toInt() and 0xFF
            val len = compLengths[h]
            val off = hunkOffsets[h]
            val crc = hunkCrcs[h]
            rawMap[p] = type.toByte()
            rawMap[p + 1] = ((len ushr 16) and 0xFF).toByte()
            rawMap[p + 2] = ((len ushr 8) and 0xFF).toByte()
            rawMap[p + 3] = (len and 0xFF).toByte()
            rawMap[p + 4] = ((off ushr 40) and 0xFF).toByte()
            rawMap[p + 5] = ((off ushr 32) and 0xFF).toByte()
            rawMap[p + 6] = ((off ushr 24) and 0xFF).toByte()
            rawMap[p + 7] = ((off ushr 16) and 0xFF).toByte()
            rawMap[p + 8] = ((off ushr 8) and 0xFF).toByte()
            rawMap[p + 9] = (off and 0xFF).toByte()
            rawMap[p + 10] = ((crc ushr 8) and 0xFF).toByte()
            rawMap[p + 11] = (crc and 0xFF).toByte()
        }
        val mapCrc = crc16Ccitt(rawMap, 0, rawMap.size)

        val maxLen = compLengths.maxOrNull() ?: hunkBytes
        val lengthBits = bitsNeeded(maxLen).coerceAtLeast(1)
        val selfBits = 0
        val parentBits = 0

        val bw = BitWriter()
        // Encode 16-symbol Huffman tree with fixed 1-bit codes for COMP_TYPE_0 (0) and COMP_NONE (4)
        // matching MAME huffman_import_tree_rle(numcodes=16, maxbits=8):
        //   sym 0 -> len 1 (escape: 001, 001)
        //   sym 1..3 -> 3 zeros (escape: 001, 000, count-3=000)
        //   sym 4 -> len 1 (escape: 001, 001)
        //   sym 5..15 -> 11 zeros = 10 + 1 (escape: 001, 000, 111=10 zeros; then 000=1 zero)
        val codeLengths = IntArray(16)
        codeLengths[COMP_TYPE_0] = 1
        codeLengths[COMP_NONE] = 1
        writeHuffmanTreeRle(bw, codeLengths)

        // Pass 1: Huffman-coded compression types (COMP_TYPE_0 -> bit 0, COMP_NONE -> bit 1)
        for (h in 0 until totalHunks) {
            val bit = if ((compTypes[h].toInt() and 0xFF) == COMP_TYPE_0) 0 else 1
            bw.writeBits(bit, 1)
        }
        // Pass 2: variable-length compressed lengths + CRC-16
        for (h in 0 until totalHunks) {
            val isCompressed = (compTypes[h].toInt() and 0xFF) == COMP_TYPE_0
            if (isCompressed) {
                bw.writeBits(compLengths[h], lengthBits)
            }
            bw.writeBits(hunkCrcs[h], 16)
        }
        val mapData = bw.toByteArray()

        // 16-byte CHD v5 compressed map header
        val mapHdr = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
        mapHdr.putInt(mapData.size)
        mapHdr.put(((firstOffset ushr 40) and 0xFF).toByte())
        mapHdr.put(((firstOffset ushr 32) and 0xFF).toByte())
        mapHdr.put(((firstOffset ushr 24) and 0xFF).toByte())
        mapHdr.put(((firstOffset ushr 16) and 0xFF).toByte())
        mapHdr.put(((firstOffset ushr 8) and 0xFF).toByte())
        mapHdr.put((firstOffset and 0xFF).toByte())
        mapHdr.putShort(mapCrc.toShort())
        mapHdr.put(lengthBits.toByte())
        mapHdr.put(selfBits.toByte())
        mapHdr.put(parentBits.toByte())
        mapHdr.put(0.toByte())
        raf.write(mapHdr.array())
        raf.write(mapData)
    }

    /**
     * Verificador estricto de integridad CHD v5: lee cabecera de 124 bytes, cadena de metadatos,
     * mapa comprimido Huffman + CRC-16/CCITT-FALSE, descomprime cada hunk verificando su CRC-16
     * y valida tanto `rawsha1` como el `sha1` global.
     */
    fun verifyChdV5File(
        chdFile: File,
        isCancelled: () -> Boolean = { false },
        onProgress: (Float) -> Unit = {}
    ): Boolean {
        val inflater = Inflater(true)
        return try {
            RandomAccessFile(chdFile, "r").use { raf ->
                val hdr = ByteArray(CHD_V5_HEADER_SIZE)
                raf.readFully(hdr)
                val hb = ByteBuffer.wrap(hdr).order(ByteOrder.BIG_ENDIAN)
                val magic = ByteArray(8)
                hb.get(magic)
                if (String(magic, Charsets.US_ASCII) != "MComprHD") return false
                if (hb.int != CHD_V5_HEADER_SIZE) return false
                if (hb.int != CHD_V5_VERSION) return false
                val codec0 = hb.int
                if (codec0 != CHD_CODEC_ZLIB) return false
                hb.int; hb.int; hb.int // codecs 1..3
                val logicalBytes = hb.long
                val mapOffset = hb.long
                val metaOffset = hb.long
                val hunkBytes = hb.int
                val unitBytes = hb.int
                val expectedRawSha1 = ByteArray(20).also { hb.get(it) }
                val expectedOverallSha1 = ByteArray(20).also { hb.get(it) }
                if (logicalBytes <= 0L || hunkBytes <= 0 || unitBytes <= 0) return false

                // Read metadata chain
                val metaEntries = mutableListOf<Pair<Int, ByteArray>>()
                var curMeta = metaOffset
                while (curMeta != 0L) {
                    raf.seek(curMeta)
                    val mHdr = ByteArray(16)
                    raf.readFully(mHdr)
                    val mb = ByteBuffer.wrap(mHdr).order(ByteOrder.BIG_ENDIAN)
                    val tag = mb.int
                    mb.get() // flags
                    val len = ((mb.get().toInt() and 0xFF) shl 16) or
                        ((mb.get().toInt() and 0xFF) shl 8) or
                        (mb.get().toInt() and 0xFF)
                    val nextMeta = mb.long
                    val payload = ByteArray(len)
                    if (len > 0) raf.readFully(payload)
                    metaEntries.add(tag to payload)
                    curMeta = nextMeta
                }

                // Read compressed map header
                raf.seek(mapOffset)
                val mapHdrBytes = ByteArray(16)
                raf.readFully(mapHdrBytes)
                val mh = ByteBuffer.wrap(mapHdrBytes).order(ByteOrder.BIG_ENDIAN)
                val mapBytesLen = mh.int
                val firstOff = readU48(mh)
                val expectedMapCrc = mh.short.toInt() and 0xFFFF
                val lengthBits = mh.get().toInt() and 0xFF
                mh.get() // selfBits
                mh.get() // parentBits
                mh.get() // reserved

                val mapData = ByteArray(mapBytesLen)
                raf.readFully(mapData)
                val br = BitReader(mapData)
                val codeLengths = readHuffmanTreeRle(br, 16)
                val totalHunks = ((logicalBytes + hunkBytes - 1L) / hunkBytes).toInt()
                val compTypes = ByteArray(totalHunks)
                for (h in 0 until totalHunks) {
                    // Decode 1-bit canonical tree: bit 0 -> COMP_TYPE_0, bit 1 -> COMP_NONE
                    val sym = if (codeLengths[COMP_TYPE_0] == 1 && codeLengths[COMP_NONE] == 1) {
                        if (br.readBits(1) == 0) COMP_TYPE_0 else COMP_NONE
                    } else return false
                    compTypes[h] = sym.toByte()
                }
                val compLengths = IntArray(totalHunks)
                val hunkOffsets = LongArray(totalHunks)
                val hunkCrcs = IntArray(totalHunks)
                var curOff = firstOff
                val rawMap = ByteArray(totalHunks * 12)
                for (h in 0 until totalHunks) {
                    val t = compTypes[h].toInt() and 0xFF
                    val len = if (t == COMP_TYPE_0) br.readBits(lengthBits) else hunkBytes
                    val crc = br.readBits(16)
                    compLengths[h] = len
                    hunkOffsets[h] = curOff
                    hunkCrcs[h] = crc
                    val p = h * 12
                    rawMap[p] = t.toByte()
                    rawMap[p + 1] = ((len ushr 16) and 0xFF).toByte()
                    rawMap[p + 2] = ((len ushr 8) and 0xFF).toByte()
                    rawMap[p + 3] = (len and 0xFF).toByte()
                    rawMap[p + 4] = ((curOff ushr 40) and 0xFF).toByte()
                    rawMap[p + 5] = ((curOff ushr 32) and 0xFF).toByte()
                    rawMap[p + 6] = ((curOff ushr 24) and 0xFF).toByte()
                    rawMap[p + 7] = ((curOff ushr 16) and 0xFF).toByte()
                    rawMap[p + 8] = ((curOff ushr 8) and 0xFF).toByte()
                    rawMap[p + 9] = (curOff and 0xFF).toByte()
                    rawMap[p + 10] = ((crc ushr 8) and 0xFF).toByte()
                    rawMap[p + 11] = (crc and 0xFF).toByte()
                    curOff += len
                }
                if (crc16Ccitt(rawMap, 0, rawMap.size) != expectedMapCrc) return false

                // Decompress and verify every hunk CRC-16 + rawsha1
                val rawSha1 = MessageDigest.getInstance("SHA-1")
                val outHunk = ByteArray(hunkBytes)
                for (h in 0 until totalHunks) {
                    if (isCancelled()) return false
                    raf.seek(hunkOffsets[h])
                    val len = compLengths[h]
                    if ((compTypes[h].toInt() and 0xFF) == COMP_NONE) {
                        raf.readFully(outHunk)
                    } else {
                        val comp = ByteArray(len)
                        raf.readFully(comp)
                        inflater.reset()
                        inflater.setInput(comp)
                        var produced = 0
                        while (produced < hunkBytes && !inflater.finished()) {
                            val n = inflater.inflate(outHunk, produced, hunkBytes - produced)
                            if (n == 0) break
                            produced += n
                        }
                        if (produced != hunkBytes) return false
                    }
                    if (crc16Ccitt(outHunk, 0, hunkBytes) != hunkCrcs[h]) return false
                    val startByte = h.toLong() * hunkBytes
                    val toHash = minOf(hunkBytes.toLong(), (logicalBytes - startByte).coerceAtLeast(0L)).toInt()
                    if (toHash > 0) rawSha1.update(outHunk, 0, toHash)
                    if (h and 0x1F == 0 || h == totalHunks - 1) {
                        onProgress((h + 1).toFloat() / totalHunks.toFloat())
                    }
                }
                val actualRawSha1 = rawSha1.digest()
                if (!actualRawSha1.contentEquals(expectedRawSha1)) return false
                val actualOverallSha1 = computeOverallSha1(actualRawSha1, metaEntries)
                actualOverallSha1.contentEquals(expectedOverallSha1)
            }
        } catch (_: Exception) {
            false
        } finally {
            inflater.end()
        }
    }

    private fun computeOverallSha1(rawSha1: ByteArray, metaEntries: List<Pair<Int, ByteArray>>): ByteArray {
        val sorted = metaEntries.sortedWith { a, b ->
            val cmp = a.first.toUInt().compareTo(b.first.toUInt())
            if (cmp != 0) cmp else compareByteArraysUnsigned(a.second, b.second)
        }
        val md = MessageDigest.getInstance("SHA-1")
        md.update(rawSha1, 0, 20)
        val tagBuf = ByteArray(4)
        for ((tag, payload) in sorted) {
            tagBuf[0] = ((tag ushr 24) and 0xFF).toByte()
            tagBuf[1] = ((tag ushr 16) and 0xFF).toByte()
            tagBuf[2] = ((tag ushr 8) and 0xFF).toByte()
            tagBuf[3] = (tag and 0xFF).toByte()
            md.update(tagBuf)
            val metaSha = MessageDigest.getInstance("SHA-1").digest(payload)
            md.update(metaSha)
        }
        return md.digest()
    }

    private fun compareByteArraysUnsigned(a: ByteArray, b: ByteArray): Int {
        val n = minOf(a.size, b.size)
        for (i in 0 until n) {
            val diff = (a[i].toInt() and 0xFF) - (b[i].toInt() and 0xFF)
            if (diff != 0) return diff
        }
        return a.size - b.size
    }

    internal fun crc16Ccitt(data: ByteArray, offset: Int, length: Int): Int {
        var crc = 0xFFFF
        for (i in offset until offset + length) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            for (b in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) ((crc shl 1) xor 0x1021) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc
    }

    private fun writeHuffmanTreeRle(bw: BitWriter, codeLengths: IntArray) {
        var i = 0
        while (i < codeLengths.size) {
            val len = codeLengths[i]
            var run = 1
            while (i + run < codeLengths.size && codeLengths[i + run] == len && run < 10) {
                run++
            }
            if (len == 1) {
                repeat(run) {
                    bw.writeBits(1, 3)
                    bw.writeBits(1, 3)
                }
            } else if (run >= 3) {
                bw.writeBits(1, 3)
                bw.writeBits(len, 3)
                bw.writeBits(run - 3, 3)
            } else {
                repeat(run) {
                    bw.writeBits(len, 3)
                }
            }
            i += run
        }
    }

    private fun readHuffmanTreeRle(br: BitReader, numCodes: Int): IntArray {
        val out = IntArray(numCodes)
        var i = 0
        while (i < numCodes) {
            val nodeBits = br.readBits(3)
            if (nodeBits != 1) {
                out[i++] = nodeBits
            } else {
                val repVal = br.readBits(3)
                if (repVal == 1) {
                    out[i++] = 1
                } else {
                    val repCount = br.readBits(3) + 3
                    repeat(repCount) {
                        if (i < numCodes) out[i++] = repVal
                    }
                }
            }
        }
        return out
    }

    private fun readFully(stream: BufferedInputStream, target: ByteArray, length: Int): Int {
        var total = 0
        while (total < length) {
            val r = stream.read(target, total, length - total)
            if (r <= 0) break
            total += r
        }
        return total
    }

    private fun readU48(bb: ByteBuffer): Long {
        var v = 0L
        repeat(6) {
            v = (v shl 8) or (bb.get().toLong() and 0xFFL)
        }
        return v
    }

    private fun bitsNeeded(value: Int): Int {
        if (value <= 0) return 1
        return 32 - Integer.numberOfLeadingZeros(value)
    }

    private fun cancelledResult(srcName: String, outName: String, origBytes: Long) =
        RomConversionFileResult(srcName, outName, origBytes, 0L, false, false, "Cancelado por el usuario.")

    private class BitWriter {
        private val bytes = java.io.ByteArrayOutputStream()
        private var buffer = 0L
        private var bitsInBuffer = 0

        fun writeBits(value: Int, count: Int) {
            if (count <= 0) return
            val masked = value.toLong() and ((1L shl count) - 1L)
            buffer = (buffer shl count) or masked
            bitsInBuffer += count
            while (bitsInBuffer >= 8) {
                bitsInBuffer -= 8
                bytes.write(((buffer ushr bitsInBuffer) and 0xFFL).toInt())
            }
        }

        fun toByteArray(): ByteArray {
            if (bitsInBuffer > 0) {
                bytes.write(((buffer shl (8 - bitsInBuffer)) and 0xFFL).toInt())
                bitsInBuffer = 0
                buffer = 0L
            }
            return bytes.toByteArray()
        }
    }

    private class BitReader(private val data: ByteArray) {
        private var pos = 0
        private var buffer = 0L
        private var bitsInBuffer = 0

        fun readBits(count: Int): Int {
            while (bitsInBuffer < count && pos < data.size) {
                buffer = (buffer shl 8) or (data[pos++].toLong() and 0xFFL)
                bitsInBuffer += 8
            }
            if (bitsInBuffer < count) return 0
            bitsInBuffer -= count
            return ((buffer ushr bitsInBuffer) and ((1L shl count) - 1L)).toInt()
        }
    }
}
