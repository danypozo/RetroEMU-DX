package com.example

import android.content.Context
import java.io.File
import java.util.Locale

/**
 * Escanea carpetas físicas de sistemas configuradas en RetroEMU para detectar
 * ROMs convertibles a CHD v5, CSO v1, ZIP o listas multidisco .m3u.
 */
object RomConverterScanner {

    val CD_CHD_SYSTEMS = setOf("psx", "saturn", "dreamcast", "segacd", "pcenginecd", "neogeocd", "megadrive_msu")
    val PSP_SYSTEMS = setOf("psp")
    val RVZ_INFO_SYSTEMS = setOf("gc", "gchd", "wii", "triforce")
    val ZIP_RECOMMENDED_SYSTEMS = setOf(
        "nes", "gb", "gbc", "gba", "snes", "satellaview", "sufami",
        "sms", "sg1000", "gamegear", "genesis", "sega32x",
        "pce", "supergrafx", "ngp", "ngpc", "wonderswan", "wonderswancolor",
        "atari2600", "atari5200", "atari7800", "lynx", "n64", "nds"
    )
    val ALREADY_COMPRESSED_EXTS = setOf("zip", "7z", "chd", "rvz", "cso", "gcz", "wbfs", "pbp", "m3u")

    private val NON_ROM_EXTS = setOf("txt", "xml", "json", "png", "jpg", "jpeg", "webp", "mp4", "srm", "sav", "state", "cfg", "cht", "tmp", "bak", "nfo")

    data class SystemConverterOption(
        val id: String,
        val displayName: String,
        val emoji: String,
        val recommendedLabel: String,
        val isRvzOnlyNotice: Boolean = false
    )

    fun getSelectableSystems(): List<SystemConverterOption> {
        val list = mutableListOf(
            SystemConverterOption("ALL", "Todos los sistemas compatibles", "🧰", "CHD / RVZ / CSO / ZIP / M3U")
        )
        for (sys in RetroSystemRegistry.systems) {
            when {
                sys.id in CD_CHD_SYSTEMS -> list.add(
                    SystemConverterOption(sys.id, sys.displayName, sys.emoji, "Recomendado: CHD v5 (+ M3U)")
                )
                sys.id in PSP_SYSTEMS -> list.add(
                    SystemConverterOption(sys.id, sys.displayName, sys.emoji, "Recomendado: CSO v1 (o CHD)")
                )
                sys.id in RVZ_INFO_SYSTEMS -> list.add(
                    SystemConverterOption(
                        sys.id,
                        sys.displayName,
                        sys.emoji,
                        if (sys.id == "wii") "RVZ v1 (ISO/WBFS → RVZ · + M3U)" else "Recomendado: RVZ v1 (Zstd · + M3U)",
                        isRvzOnlyNotice = false
                    )
                )
                sys.id in ZIP_RECOMMENDED_SYSTEMS -> list.add(
                    SystemConverterOption(
                        sys.id,
                        sys.displayName,
                        sys.emoji,
                        if (sys.id == "nds") "ZIP factible (ahorra 35–55%, tarda unos s al abrir)" else "Recomendado: ZIP"
                    )
                )
            }
        }
        return list
    }

    fun resolveSystemFolder(context: Context, systemId: String): File? {
        return runCatching {
            SystemPathResolver.getRomDirectory(context, systemId, autoCreate = false)
        }.getOrNull()?.takeIf { it.exists() && it.isDirectory }
    }

    fun scanCandidates(context: Context, systemIdOrAll: String): List<RomConversionCandidate> {
        val targetSystems = if (systemIdOrAll == "ALL") {
            RetroSystemRegistry.systems.filter {
                it.id in CD_CHD_SYSTEMS || it.id in PSP_SYSTEMS || it.id in RVZ_INFO_SYSTEMS || it.id in ZIP_RECOMMENDED_SYSTEMS
            }
        } else {
            listOfNotNull(RetroSystemRegistry.getSystemById(systemIdOrAll))
        }

        val candidates = mutableListOf<RomConversionCandidate>()
        for (sys in targetSystems) {
            val dir = resolveSystemFolder(context, sys.id) ?: continue
            val files = dir.listFiles()?.filter { it.isFile && !it.name.startsWith(".") } ?: continue

            when {
                sys.id in CD_CHD_SYSTEMS -> {
                    val referencedBins = mutableSetOf<String>()
                    val cueOrGdi = files.filter { it.extension.lowercase(Locale.ROOT) in setOf("cue", "gdi") }
                    for (sheet in cueOrGdi) {
                        val tracks = if (sheet.extension.equals("cue", true)) {
                            M3uAndChdEngine.parseCueSheet(sheet)
                        } else {
                            M3uAndChdEngine.parseGdiSheet(sheet)
                        }
                        if (tracks.isEmpty()) continue
                        val trackFiles = tracks.map { it.file }.distinct()
                        trackFiles.forEach { referencedBins.add(it.canonicalPath) }
                        val totalSize = trackFiles.sumOf { it.length() }
                        val outName = "${sheet.nameWithoutExtension}.chd"
                        if (File(dir, outName).exists()) continue
                        candidates.add(
                            RomConversionCandidate(
                                id = "${sys.id}:${sheet.absolutePath}",
                                sourceFile = sheet,
                                systemId = sys.id,
                                systemDisplayName = sys.displayName,
                                systemEmoji = sys.emoji,
                                sizeBytes = totalSize,
                                targetFormat = ConversionTargetFormat.CHD,
                                extraFiles = trackFiles,
                                description = "${tracks.size} pista(s) → CHD v5",
                                outputFileName = outName
                            )
                        )
                    }
                    // Standalone .iso files
                    for (iso in files.filter { it.extension.equals("iso", true) && it.canonicalPath !in referencedBins }) {
                        val outName = "${iso.nameWithoutExtension}.chd"
                        if (File(dir, outName).exists()) continue
                        candidates.add(
                            RomConversionCandidate(
                                id = "${sys.id}:${iso.absolutePath}",
                                sourceFile = iso,
                                systemId = sys.id,
                                systemDisplayName = sys.displayName,
                                systemEmoji = sys.emoji,
                                sizeBytes = iso.length(),
                                targetFormat = ConversionTargetFormat.CHD,
                                description = "ISO → CHD v5",
                                outputFileName = outName
                            )
                        )
                    }
                }

                sys.id in PSP_SYSTEMS -> {
                    for (iso in files.filter { it.extension.equals("iso", true) }) {
                        val outName = "${iso.nameWithoutExtension}.cso"
                        if (File(dir, outName).exists()) continue
                        candidates.add(
                            RomConversionCandidate(
                                id = "${sys.id}:${iso.absolutePath}",
                                sourceFile = iso,
                                systemId = sys.id,
                                systemDisplayName = sys.displayName,
                                systemEmoji = sys.emoji,
                                sizeBytes = iso.length(),
                                targetFormat = ConversionTargetFormat.CSO_COMPRESS,
                                description = "ISO → CSO v1 (PSP)",
                                outputFileName = outName
                            )
                        )
                    }
                    for (cso in files.filter { it.extension.equals("cso", true) }) {
                        val outName = "${cso.nameWithoutExtension}.iso"
                        if (File(dir, outName).exists()) continue
                        candidates.add(
                            RomConversionCandidate(
                                id = "${sys.id}:${cso.absolutePath}:un",
                                sourceFile = cso,
                                systemId = sys.id,
                                systemDisplayName = sys.displayName,
                                systemEmoji = sys.emoji,
                                sizeBytes = cso.length(),
                                targetFormat = ConversionTargetFormat.CSO_DECOMPRESS,
                                description = "CSO → ISO (Descomprimir)",
                                outputFileName = outName
                            )
                        )
                    }
                }

                sys.id in RVZ_INFO_SYSTEMS -> {
                    val rvzExts = if (sys.id == "wii") setOf("iso", "wbfs") else setOf("iso", "gcm")
                    for (f in files.filter { it.extension.lowercase(Locale.ROOT) in rvzExts }) {
                        val outName = "${f.nameWithoutExtension}.rvz"
                        if (File(dir, outName).exists()) continue
                        val ext = f.extension.lowercase(Locale.ROOT)
                        val splitParts = if (ext == "wbfs" && f.name.length >= 4) {
                            val prefix = f.name.dropLast(1)
                            (1..9).map { File(dir, "$prefix$it") }
                                .takeWhile { it.exists() && it.isFile && it.length() > 0L }
                        } else emptyList()
                        val totalSize = f.length() + splitParts.sumOf { it.length() }
                        val desc = when {
                            sys.id == "wii" && splitParts.isNotEmpty() -> ".wbfs (+${splitParts.size} parte(s)) → .rvz"
                            sys.id == "wii" -> ".${ext} → .rvz (Zstd + ceros)"
                            else -> ".${ext} → .rvz (Zstd verificado)"
                        }
                        candidates.add(
                            RomConversionCandidate(
                                id = "${sys.id}:${f.absolutePath}",
                                sourceFile = f,
                                systemId = sys.id,
                                systemDisplayName = sys.displayName,
                                systemEmoji = sys.emoji,
                                sizeBytes = totalSize,
                                targetFormat = ConversionTargetFormat.RVZ,
                                extraFiles = splitParts,
                                description = desc,
                                outputFileName = outName
                            )
                        )
                    }
                }

                sys.id in ZIP_RECOMMENDED_SYSTEMS -> {
                    val allowedExts = sys.extensions
                        .map { it.trimStart('.').lowercase(Locale.ROOT) }
                        .filter { it !in ALREADY_COMPRESSED_EXTS && it !in NON_ROM_EXTS }
                        .toSet()
                    for (f in files) {
                        val ext = f.extension.lowercase(Locale.ROOT)
                        if (ext in allowedExts) {
                            val outName = "${f.nameWithoutExtension}.zip"
                            if (File(dir, outName).exists()) continue
                            candidates.add(
                                RomConversionCandidate(
                                    id = "${sys.id}:${f.absolutePath}",
                                    sourceFile = f,
                                    systemId = sys.id,
                                    systemDisplayName = sys.displayName,
                                    systemEmoji = sys.emoji,
                                    sizeBytes = f.length(),
                                    targetFormat = ConversionTargetFormat.ZIP_COMPRESS,
                                    description = ".$ext → .zip",
                                    outputFileName = outName
                                )
                            )
                        }
                    }
                }
            }
        }
        return candidates.sortedWith(compareBy({ it.systemDisplayName }, { it.sourceFile.name.lowercase(Locale.ROOT) }))
    }

    fun scanMultiDiscGroups(context: Context, systemIdOrAll: String): List<MultiDiscGroup> {
        val targetSystems = if (systemIdOrAll == "ALL") {
            RetroSystemRegistry.systems.filter { it.id in CD_CHD_SYSTEMS || it.id == "gc" || it.id == "wii" }
        } else {
            listOfNotNull(RetroSystemRegistry.getSystemById(systemIdOrAll))
        }
        val groups = mutableListOf<MultiDiscGroup>()
        for (sys in targetSystems) {
            val dir = resolveSystemFolder(context, sys.id) ?: continue
            groups.addAll(M3uAndChdEngine.scanMultiDiscGroups(sys.id, sys.displayName, dir))
        }
        return groups
    }

    fun buildEstimatedSavings(candidates: List<RomConversionCandidate>): Long {
        var total = 0L
        for (c in candidates) {
            total += when (c.targetFormat) {
                ConversionTargetFormat.CHD -> (c.sizeBytes * 0.45).toLong()
                ConversionTargetFormat.RVZ -> if (c.systemId == "wii") (c.sizeBytes * 0.15).toLong() else (c.sizeBytes * 0.50).toLong()
                ConversionTargetFormat.CSO_COMPRESS -> (c.sizeBytes * 0.35).toLong()
                ConversionTargetFormat.ZIP_COMPRESS -> (c.sizeBytes * 0.38).toLong()
                else -> 0L
            }
        }
        return total
    }
}
