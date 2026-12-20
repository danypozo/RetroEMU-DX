package com.example

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale

enum class DuplicateMatchKind(val label: String, val isSafeDefaultDelete: Boolean) {
    EXACT_CONTENT("Copia exacta (SHA-1 idéntico)", true),
    SAME_TITLE_DIFF_FORMAT("Mismo juego, distinto formato", true),
    SAME_TITLE_DIFF_REGION("Mismo título (otra región/revisión)", false)
}

data class DuplicateFileEntry(
    val id: String,
    val file: File,
    val systemId: String,
    val systemDisplayName: String,
    val systemEmoji: String,
    val sizeBytes: Long,
    val extension: String,
    val isRecommendedKeep: Boolean,
    val companionFiles: List<File> = emptyList()
) {
    val totalReclaimableBytes: Long
        get() = sizeBytes + companionFiles.sumOf { it.length() }
}

data class DuplicateGroup(
    val id: String,
    val systemId: String,
    val systemDisplayName: String,
    val systemEmoji: String,
    val titleKey: String,
    val displayTitle: String,
    val kind: DuplicateMatchKind,
    val entries: List<DuplicateFileEntry>
) {
    val suggestedKeepId: String
        get() = entries.firstOrNull { it.isRecommendedKeep }?.id ?: entries.first().id

    val potentialSavingsBytes: Long
        get() = entries.filter { it.id != suggestedKeepId }.sumOf { it.totalReclaimableBytes }
}

/**
 * Detector inteligente de juegos repetidos en carpetas de sistemas configuradas.
 * Respeta siempre números de disco (Disc 1 / Disc 2), pistas .bin/.img referenciadas por .cue/.gdi,
 * y partes divididas Wii .wbf1-.wbf9.
 */
object DuplicateGamesDetector {

    private val NON_ROM_EXTS = setOf(
        "txt", "xml", "json", "png", "jpg", "jpeg", "webp", "mp4",
        "srm", "sav", "state", "cfg", "cht", "tmp", "bak", "nfo", "m3u",
        "wbf1", "wbf2", "wbf3", "wbf4", "wbf5", "wbf6", "wbf7", "wbf8", "wbf9"
    )

    private val FORMAT_PRIORITY = mapOf(
        "chd" to 100,
        "rvz" to 98,
        "gcz" to 92,
        "cso" to 90,
        "pbp" to 88,
        "7z" to 85,
        "zip" to 82,
        "wia" to 78,
        "wbfs" to 72,
        "cue" to 60,
        "gdi" to 60,
        "iso" to 55,
        "gcm" to 52,
        "img" to 50,
        "bin" to 45
    )

    private val DISC_NUMBER_REGEX = Regex("""(?i)[\(\[]?\s*(?:disc|disk|cd|side|dvd)\s*(\d+|[a-b])\s*[\)\]]?""")
    private val TAG_BRACKETS_REGEX = Regex("""\s*[\(\[][^\)\]]*[\)\]]""")
    private val MULTISPACE_REGEX = Regex("""\s+""")

    fun normalizeTitleWithDisc(fileNameWithoutExt: String): String {
        return fileNameWithoutExt
            .replace('_', ' ')
            .replace('.', ' ')
            .replace(MULTISPACE_REGEX, " ")
            .trim()
            .lowercase(Locale.ROOT)
    }

    fun normalizeBaseTitle(fileNameWithoutExt: String): String {
        val discMatch = DISC_NUMBER_REGEX.find(fileNameWithoutExt)
        val discTag = discMatch?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)?.let { " __disc_$it" } ?: ""
        val withoutTags = fileNameWithoutExt
            .replace(TAG_BRACKETS_REGEX, " ")
            .replace('_', ' ')
            .replace(MULTISPACE_REGEX, " ")
            .replace(Regex("""[^a-zA-Z0-9\s]"""), "")
            .trim()
            .lowercase(Locale.ROOT)
        return (withoutTags + discTag).trim()
    }

    private fun computeQuickSignature(file: File): String {
        val size = file.length()
        val md = MessageDigest.getInstance("SHA-1")
        md.update(size.toString().toByteArray(Charsets.US_ASCII))
        val buf = ByteArray(64 * 1024)
        RandomAccessFile(file, "r").use { raf ->
            val headRead = raf.read(buf, 0, minOf(buf.size.toLong(), size).toInt())
            if (headRead > 0) md.update(buf, 0, headRead)
            if (size > buf.size * 2L) {
                raf.seek(size - buf.size)
                val tailRead = raf.read(buf, 0, buf.size)
                if (tailRead > 0) md.update(buf, 0, tailRead)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun computeFullSha1(file: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        val buf = ByteArray(128 * 1024)
        file.inputStream().buffered(128 * 1024).use { input ->
            while (true) {
                val r = input.read(buf)
                if (r <= 0) break
                md.update(buf, 0, r)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun pickRecommendedKeepIndex(entries: List<DuplicateFileEntry>): Int {
        var bestIdx = 0
        var bestScore = Int.MIN_VALUE
        var bestSize = Long.MAX_VALUE
        entries.forEachIndexed { idx, e ->
            val s = FORMAT_PRIORITY[e.extension.lowercase(Locale.ROOT)] ?: 70
            if (s > bestScore || (s == bestScore && e.sizeBytes < bestSize)) {
                bestScore = s
                bestSize = e.sizeBytes
                bestIdx = idx
            }
        }
        return bestIdx
    }

    fun scanDuplicates(context: Context, systemIdOrAll: String): List<DuplicateGroup> {
        val targetSystems = if (systemIdOrAll == "ALL") {
            RetroSystemRegistry.systems
        } else {
            listOfNotNull(RetroSystemRegistry.getSystemById(systemIdOrAll))
        }

        val allGroups = mutableListOf<DuplicateGroup>()
        for (sys in targetSystems) {
            val dir = RomConverterScanner.resolveSystemFolder(context, sys.id) ?: continue
            allGroups.addAll(scanDirectoryDuplicates(sys.id, sys.displayName, sys.emoji, dir))
        }
        return allGroups.sortedWith(
            compareBy(
                { it.kind.ordinal },
                { -it.potentialSavingsBytes },
                { it.systemDisplayName }
            )
        )
    }

    fun scanDirectoryDuplicates(
        systemId: String,
        systemDisplayName: String,
        systemEmoji: String,
        directory: File
    ): List<DuplicateGroup> {
        val files = directory.listFiles()?.filter {
            it.isFile && !it.name.startsWith(".") &&
                it.extension.lowercase(Locale.ROOT) !in NON_ROM_EXTS &&
                it.length() > 0L
        } ?: return emptyList()

        if (files.size < 2) return emptyList()

        val companionMap = mutableMapOf<String, List<File>>()
        val referencedTrackPaths = mutableSetOf<String>()
        for (f in files) {
            val ext = f.extension.lowercase(Locale.ROOT)
            if (ext == "cue" || ext == "gdi") {
                val tracks = if (ext == "cue") M3uAndChdEngine.parseCueSheet(f) else M3uAndChdEngine.parseGdiSheet(f)
                val trackFiles = tracks.map { it.file }.distinct().filter { it.exists() }
                if (trackFiles.isNotEmpty()) {
                    companionMap[f.canonicalPath] = trackFiles
                    trackFiles.forEach { referencedTrackPaths.add(it.canonicalPath) }
                }
            } else if (ext == "wbfs" && f.name.length >= 4) {
                val prefix = f.name.dropLast(1)
                val splitParts = (1..9).map { File(directory, "$prefix$it") }
                    .takeWhile { it.exists() && it.isFile && it.length() > 0L }
                if (splitParts.isNotEmpty()) {
                    companionMap[f.canonicalPath] = splitParts
                }
            }
        }

        val logicalRoms = files.filter { it.canonicalPath !in referencedTrackPaths }
        if (logicalRoms.size < 2) return emptyList()

        val usedPaths = mutableSetOf<String>()
        val groups = mutableListOf<DuplicateGroup>()

        // 1) Mismo nombre exacto con distinto formato
        val byExactStem = logicalRoms.groupBy { normalizeTitleWithDisc(it.nameWithoutExtension) }
        for ((stem, list) in byExactStem) {
            if (list.size >= 2 && stem.isNotBlank()) {
                val rawEntries = list.map { f ->
                    DuplicateFileEntry(
                        id = "$systemId:${f.absolutePath}",
                        file = f,
                        systemId = systemId,
                        systemDisplayName = systemDisplayName,
                        systemEmoji = systemEmoji,
                        sizeBytes = f.length(),
                        extension = f.extension.lowercase(Locale.ROOT),
                        isRecommendedKeep = false,
                        companionFiles = companionMap[f.canonicalPath].orEmpty()
                    )
                }
                val keepIdx = pickRecommendedKeepIndex(rawEntries)
                val marked = rawEntries.mapIndexed { idx, e -> e.copy(isRecommendedKeep = idx == keepIdx) }
                marked.forEach { usedPaths.add(it.file.canonicalPath) }
                groups.add(
                    DuplicateGroup(
                        id = "$systemId:fmt:$stem",
                        systemId = systemId,
                        systemDisplayName = systemDisplayName,
                        systemEmoji = systemEmoji,
                        titleKey = stem,
                        displayTitle = list.first().nameWithoutExtension,
                        kind = DuplicateMatchKind.SAME_TITLE_DIFF_FORMAT,
                        entries = marked
                    )
                )
            }
        }

        // 2) Copias exactas por tamaño + firma rápida + SHA-1 completo
        val remainingAfterFmt = logicalRoms.filter { it.canonicalPath !in usedPaths }
        val bySize = remainingAfterFmt.groupBy { it.length() }.filter { it.value.size >= 2 }
        for ((size, candidates) in bySize) {
            if (size <= 0L) continue
            val byQuickSig = candidates.groupBy { runCatching { computeQuickSignature(it) }.getOrNull() }
                .filter { it.key != null && it.value.size >= 2 }
            for ((_, quickGroup) in byQuickSig) {
                val byFullSha = quickGroup.groupBy { runCatching { computeFullSha1(it) }.getOrNull() }
                    .filter { it.key != null && it.value.size >= 2 }
                for ((sha, exactFiles) in byFullSha) {
                    val rawEntries = exactFiles.sortedBy { it.name.lowercase(Locale.ROOT) }.map { f ->
                        DuplicateFileEntry(
                            id = "$systemId:${f.absolutePath}",
                            file = f,
                            systemId = systemId,
                            systemDisplayName = systemDisplayName,
                            systemEmoji = systemEmoji,
                            sizeBytes = f.length(),
                            extension = f.extension.lowercase(Locale.ROOT),
                            isRecommendedKeep = false,
                            companionFiles = companionMap[f.canonicalPath].orEmpty()
                        )
                    }
                    val keepIdx = pickRecommendedKeepIndex(rawEntries)
                    val marked = rawEntries.mapIndexed { idx, e -> e.copy(isRecommendedKeep = idx == keepIdx) }
                    marked.forEach { usedPaths.add(it.file.canonicalPath) }
                    groups.add(
                        DuplicateGroup(
                            id = "$systemId:sha:$sha",
                            systemId = systemId,
                            systemDisplayName = systemDisplayName,
                            systemEmoji = systemEmoji,
                            titleKey = sha ?: "",
                            displayTitle = exactFiles.first().nameWithoutExtension,
                            kind = DuplicateMatchKind.EXACT_CONTENT,
                            entries = marked
                        )
                    )
                }
            }
        }

        // 3) Mismo título base con distinta región/revisión (nunca pre-selecciona borrado)
        val remainingAfterSha = logicalRoms.filter { it.canonicalPath !in usedPaths }
        val byBaseTitle = remainingAfterSha.groupBy { normalizeBaseTitle(it.nameWithoutExtension) }
        for ((baseKey, list) in byBaseTitle) {
            if (list.size >= 2 && baseKey.length >= 2) {
                val rawEntries = list.sortedBy { it.name.lowercase(Locale.ROOT) }.map { f ->
                    DuplicateFileEntry(
                        id = "$systemId:${f.absolutePath}",
                        file = f,
                        systemId = systemId,
                        systemDisplayName = systemDisplayName,
                        systemEmoji = systemEmoji,
                        sizeBytes = f.length(),
                        extension = f.extension.lowercase(Locale.ROOT),
                        isRecommendedKeep = false,
                        companionFiles = companionMap[f.canonicalPath].orEmpty()
                    )
                }
                val keepIdx = pickRecommendedKeepIndex(rawEntries)
                val marked = rawEntries.mapIndexed { idx, e -> e.copy(isRecommendedKeep = idx == keepIdx) }
                groups.add(
                    DuplicateGroup(
                        id = "$systemId:reg:$baseKey",
                        systemId = systemId,
                        systemDisplayName = systemDisplayName,
                        systemEmoji = systemEmoji,
                        titleKey = baseKey,
                        displayTitle = list.first().nameWithoutExtension
                            .replace(TAG_BRACKETS_REGEX, " ")
                            .replace(MULTISPACE_REGEX, " ")
                            .trim()
                            .ifBlank { list.first().nameWithoutExtension },
                        kind = DuplicateMatchKind.SAME_TITLE_DIFF_REGION,
                        entries = marked
                    )
                )
            }
        }

        return groups
    }

    data class DuplicateDeleteSummary(
        val deletedFilesCount: Int,
        val failedCount: Int,
        val freedBytes: Long
    )

    fun deleteEntriesSafely(entriesToDelete: List<DuplicateFileEntry>): DuplicateDeleteSummary {
        var deleted = 0
        var failed = 0
        var freed = 0L
        for (entry in entriesToDelete) {
            val size = entry.file.length()
            if (entry.file.exists() && runCatching { entry.file.delete() }.getOrDefault(false)) {
                deleted++
                freed += size
                for (comp in entry.companionFiles) {
                    val compSize = comp.length()
                    if (comp.exists() && runCatching { comp.delete() }.getOrDefault(false)) {
                        freed += compSize
                    }
                }
            } else {
                failed++
            }
        }
        return DuplicateDeleteSummary(deleted, failed, freed)
    }
}
