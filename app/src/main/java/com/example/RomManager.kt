package com.example

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.InputStream
import java.util.Locale

class RomManager(private val context: Context) {

    val supportedExtensions: Set<String> = setOf(
        "32x", "bin", "zip", "7z", "rom", "md", "gen", "smd", "sgd", "68k", "sms", "sg", "sc", "sf7", "mv", "gg",
        "gb", "gbc", "sfc", "smc", "fig", "swc", "bs", "st", "nes", "fds", "unf", "fc",
        "gba", "agb", "pce", "sgx", "cue", "ccd", "chd", "pbp", "iso", "img",
        "m3u", "mdf", "mds", "toc", "ngc", "ngp", "ngpc", "ws", "wsc", "msu",
        "a26", "a52", "a78", "lnx", "lyx", "o", "nds", "ds", "dsi", "ids",
        "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf", "cso", "prx",
        "gdi", "cdi", "z64", "n64", "v64", "neo", "lst", "dat",
        "rvz", "gcz", "ciso", "gcm", "wbfs", "wad", "wia", "dol", "elf", "gchd"
    )

    private val ignoredSubdirectoryNames: Set<String> = setOf(
        "images", "image", "media", "medias", "downloaded_images", "downloaded_media",
        "boxart", "boxarts", "covers", "wheels", "wheel", "marquee", "marquees",
        "videos", "video", "snaps", "screenshots", "bezels", "bezel", "overlays",
        "saves", "savestates", "states", "bios", "system", "cheats", "manuals",
        "music", "themes", "fondos", "logos"
    )

    data class ZipRomInfo(
        val innerFileName: String,
        val innerExtension: String,
        val isColor: Boolean
    )

    private val biosSkipNames: Set<String> = setOf(
        "neogeo.zip", "neocd.zip", "neocdz.zip", "neocd.bin", "uni-bioscd.rom",
        "neocd_z.rom", "neocd_f.rom", "neocd_t.rom", "top-sp1.bin", "front-sp1.bin", "000-lo.lo",
        "naomi.zip", "naomi2.zip", "awbios.zip", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip",
        "segaboot.gcm", "bs-x.bin", "stbios.bin", "syscard3.pce", "syscard2.pce", "syscard1.pce"
    )

    fun scanFolder(
        treeUri: Uri,
        forceRefresh: Boolean = false,
        overrideSystemTag: String? = null
    ): List<RomItem> {
        val physDir = try {
            if (treeUri.scheme == "file") {
                treeUri.path?.let { File(it) }
            } else {
                BoxartManager.resolveDirectoryFromUri(treeUri)
            }
        } catch (_: Exception) {
            null
        }
        if (physDir != null && physDir.exists() && physDir.isDirectory && physDir.canRead()) {
            return scanPhysicalDirFast(physDir, overrideSystemTag)
        }

        val list = mutableListOf<RomItem>()
        val canonicalTargetSys = overrideSystemTag?.let { SystemPathResolver.normalizeSystemId(it) }
        val isMdMsuSystem = canonicalTargetSys == "megadrive_msu"
        val isSnesMsuSystem = !isMdMsuSystem && (canonicalTargetSys == "snes_msu1" || overrideSystemTag?.contains("msu", ignoreCase = true) == true)
        val isMsuSystem = isSnesMsuSystem || isMdMsuSystem
        val msuTagStripRegex = Regex("""\s*(?:\((?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|mega\s*drive\s+msu|genesis\s+msu|cd[- ]?audio)\)|\[(?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|cd[- ]?audio)\])\s*""", RegexOption.IGNORE_CASE)
        val multiSpaceRegex = Regex("\\s+")
        val isArcadeSys = canonicalTargetSys != null && (
            SystemPathResolver.isArcadeSystem(canonicalTargetSys) ||
            canonicalTargetSys.lowercase(Locale.ROOT) in setOf("arcade", "mame", "fba", "neogeo", "neogeocd", "neocd", "cps1", "cps2", "cps3", "naomi", "naomi2", "atomiswave", "triforce")
        )
        try {
            val files = SafFastHelper.listChildren(context, treeUri)
            val gamelistEntries: List<GameEntry> = try {
                val xmlChild = files.firstOrNull { !it.isDirectory && it.name.equals(GamelistRepository.GAMELIST_FILENAME, ignoreCase = true) }
                if (xmlChild != null && xmlChild.sizeBytes != 0L) {
                    context.contentResolver.openInputStream(xmlChild.uri)?.use { stream ->
                        kotlinx.coroutines.runBlocking { GamelistXmlParser.parse(stream) }
                    } ?: emptyList()
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }

            val findGamelistEntry = buildGamelistLookup(gamelistEntries, msuTagStripRegex, multiSpaceRegex)

            val pspAllowedExts = setOf("iso", "cso", "chd", "pbp", "zip", "7z")
            val isCdAudioSystem = canonicalTargetSys in setOf("pcenginecd", "segacd", "neogeocd", "psx", "saturn", "dreamcast")
            val primarySubfolderExtsPriority = if (isCdAudioSystem) {
                listOf(
                    setOf("m3u"),
                    setOf("chd"),
                    setOf("cue", "gdi", "ccd", "mds", "toc"),
                    setOf("pbp"),
                    setOf("iso", "cso", "rvz", "wbfs", "gcm", "gcz", "wia"),
                    setOf("sfc", "smc", "fig", "swc", "bs", "st", "3ds", "cci", "cia", "nds")
                )
            } else {
                listOf(
                    setOf("m3u"),
                    setOf("chd"),
                    setOf("iso", "cso", "rvz", "wbfs", "gcm", "gcz", "wia"),
                    setOf("pbp"),
                    setOf("cue", "gdi", "ccd", "mds", "toc"),
                    setOf("sfc", "smc", "fig", "swc", "bs", "st", "3ds", "cci", "cia", "nds")
                )
            }

            fun processFile(
                file: SafFastHelper.SafChild,
                parentDirName: String? = null,
                overrideGlEntry: GameEntry? = null,
                overrideSizeBytes: Long? = null,
                displayFolderName: String? = null
            ) {
                if (file.isDirectory) return
                val name = file.name
                val lowerName = name.lowercase(Locale.ROOT)
                if (lowerName in biosSkipNames) return
                val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (canonicalTargetSys == "snes") {
                    val isMsuRom = lowerName.contains("msu1") || lowerName.contains("_msu") || lowerName.contains("(msu") || ext == "msu" || ext == "pcm"
                    if (isMsuRom) return
                }
                if (canonicalTargetSys == "genesis") {
                    val isMdMsuRom = lowerName.contains("msu-md") || lowerName.contains("msumd") || lowerName.contains("md_msu") || lowerName.contains("(md+)") || lowerName.contains("(msu")
                    if (isMdMsuRom) return
                }
                if (canonicalTargetSys == "psp" && ext !in pspAllowedExts) return
                val folderName = parentDirName ?: ""
                val titleFolder = (displayFolderName ?: folderName.substringAfterLast('/')).trim()
                val relativeFileName = if (folderName.isNotBlank()) "$folderName/$name" else name
                val isGeneric = BoxartManager.isGenericLauncherFileName(name)
                val glEntry = (overrideGlEntry ?: findGamelistEntry(relativeFileName, name, titleFolder))?.takeIf { entry ->
                    !(titleFolder.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(titleFolder, entry.name))
                }
                val glName = glEntry?.name?.trim()?.takeIf { it.isNotBlank() && !BoxartManager.isGenericLauncherFileName(it) }
                val canonicalTitle = if (isArcadeSys) {
                    ArcadeNameDictionary.getCanonicalTitle(name)
                        ?: (if (titleFolder.isNotBlank()) ArcadeNameDictionary.getCanonicalTitle(titleFolder) else null)
                } else null
                val title = glName ?: canonicalTitle ?: if (titleFolder.isNotBlank()) {
                    if (isMsuSystem) titleFolder.replace(msuTagStripRegex, " ").replace(multiSpaceRegex, " ").trim().ifBlank { titleFolder } else titleFolder
                } else name.substringBeforeLast('.')

                val mdMsuAllowedExts = listOf("md", "gen", "smd", "sgd", "68k", "bin", "cue", "ccd", "chd", "iso", "m3u", "zip", "7z")
                if (isMdMsuSystem) {
                    if (ext in mdMsuAllowedExts) {
                        val romItem = RomItem(
                            uri = file.uri,
                            fileName = relativeFileName,
                            internalTitle = title,
                            sizeBytes = overrideSizeBytes ?: file.sizeBytes,
                            extension = ext,
                            systemTag = "MEGADRIVE_MSU"
                        )
                        if (glEntry != null) {
                            BoxartManager.registerGamelistMetadata(null, canonicalTargetSys ?: "megadrive_msu", romItem, glEntry)
                        }
                        list.add(romItem)
                    }
                } else if (isSnesMsuSystem) {
                    if (ext in listOf("sfc", "smc", "fig", "swc", "zip", "7z")) {
                        val romItem = RomItem(
                            uri = file.uri,
                            fileName = relativeFileName,
                            internalTitle = title,
                            sizeBytes = file.sizeBytes,
                            extension = ext,
                            systemTag = "SNES_MSU1"
                        )
                        if (glEntry != null) {
                            BoxartManager.registerGamelistMetadata(null, canonicalTargetSys ?: "snes_msu1", romItem, glEntry)
                        }
                        list.add(romItem)
                    }
                } else if (ext in supportedExtensions && ext != "msu" && ext != "pcm") {
                    val romItem = RomItem(
                        uri = file.uri,
                        fileName = relativeFileName,
                        internalTitle = title,
                        sizeBytes = file.sizeBytes,
                        extension = ext,
                        systemTag = overrideSystemTag ?: ""
                    )
                    if (glEntry != null) {
                        BoxartManager.registerGamelistMetadata(null, canonicalTargetSys ?: (overrideSystemTag ?: ""), romItem, glEntry)
                    }
                    list.add(romItem)
                }
            }

            val pceNestedCdFolderNames = setOf("cd", "cdrom", "cd-rom", "cd_rom", "cdrom2", "cd-rom2", "cd_rom2", "supercd", "super cd", "super-cd", "super_cd", "supercdrom", "supercdrom2")

            fun scanSubdirSaf(dirUri: Uri, relFolderPath: String, titleFolderName: String, depth: Int) {
                val folderLower = titleFolderName.lowercase(Locale.ROOT).trim()
                if (titleFolderName.startsWith(".") || folderLower in ignoredSubdirectoryNames) {
                    return
                }
                if (canonicalTargetSys != null && !SystemPathResolver.matchesSystemFolderName(folderLower, canonicalTargetSys)) {
                    if (canonicalTargetSys == "pce" && folderLower in pceNestedCdFolderNames) {
                        return
                    }
                    val belongsToOtherSystem = SystemPathResolver.systemFolderAliases.keys.any { sysKey ->
                        val normKey = SystemPathResolver.normalizeSystemId(sysKey)
                        normKey != canonicalTargetSys && SystemPathResolver.matchesSystemFolderName(folderLower, normKey)
                    }
                    if (belongsToOtherSystem) {
                        return
                    }
                }
                val subFiles = SafFastHelper.listChildren(context, dirUri)
                if (canonicalTargetSys == "snes") {
                    val isMsuFolder = folderLower.contains("msu") || subFiles.any { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        fn.endsWith(".msu") || fn.endsWith(".pcm") || fn.contains("msu1") || fn.contains("_msu")
                    }
                    if (isMsuFolder) return
                }
                if (canonicalTargetSys == "genesis") {
                    val isMdMsuFolder = folderLower.contains("msu") || folderLower.contains("md+") || folderLower.contains("mdplus") || subFiles.any { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        fn.contains("msu-md") || fn.contains("msumd") || fn.contains("(md+)") || fn.contains("mdplus")
                    }
                    if (isMdMsuFolder) return
                }

                val sizeBefore = list.size
                if (isMdMsuSystem) {
                    val mdAllowedExts = listOf("md", "gen", "smd", "sgd", "68k", "bin", "cue", "ccd", "chd", "iso", "m3u", "zip", "7z")
                    val mdRoms = subFiles.filter { f ->
                        !f.isDirectory && f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in mdAllowedExts
                    }
                    val glFolderEntry = findGamelistEntry(relFolderPath, "", titleFolderName)
                    val glPreferredFileName = glFolderEntry?.path?.replace('\\', '/')?.substringAfterLast('/')
                    val cueCandidates = mdRoms.filter { it.name.endsWith(".cue", true) }
                    val binCandidates = mdRoms.filter { it.name.endsWith(".bin", true) }
                    val dataCue = cueCandidates.firstOrNull { cueHasDataTrack(it.uri) && it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: cueCandidates.firstOrNull { cueHasDataTrack(it.uri) }
                    val cartBin = binCandidates.firstOrNull { isMdCartridgeBin(it.uri) && it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: binCandidates.firstOrNull { isMdCartridgeBin(it.uri) }
                        ?: if (cueCandidates.isNotEmpty()) {
                            binCandidates.firstOrNull { f ->
                                val fn = f.name.lowercase(Locale.ROOT)
                                !fn.contains("track") && !fn.contains("pista")
                            }
                        } else null
                    val nonTrackBin = binCandidates.firstOrNull { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        !fn.contains("track") && !fn.contains("pista")
                    }
                    val primaryRom = (if (!glPreferredFileName.isNullOrBlank()) {
                        mdRoms.firstOrNull { it.name.equals(glPreferredFileName, ignoreCase = true) }
                    } else null)
                        ?: mdRoms.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) && it.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in listOf("md", "gen", "smd", "sgd", "68k") }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".md", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".gen", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".smd", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".sgd", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".68k", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".chd", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".iso", true) }
                        ?: dataCue
                        ?: cartBin
                        ?: cueCandidates.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: cueCandidates.firstOrNull()
                        ?: nonTrackBin
                        ?: binCandidates.firstOrNull()
                        ?: mdRoms.firstOrNull()
                    if (primaryRom != null) {
                        val subTotalSize = subFiles.filter { !it.isDirectory }.sumOf { it.sizeBytes }.takeIf { it > 0L }
                        processFile(primaryRom, relFolderPath, glFolderEntry, subTotalSize, titleFolderName)
                    }
                } else if (isSnesMsuSystem) {
                    val sfcOrSmc = subFiles.filter { f ->
                        !f.isDirectory && f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in listOf("sfc", "smc", "fig", "swc", "zip", "7z")
                    }
                    val glFolderEntry = findGamelistEntry(relFolderPath, "", titleFolderName)
                    val glPreferredFileName = glFolderEntry?.path?.replace('\\', '/')?.substringAfterLast('/')
                    val primaryRom = (if (!glPreferredFileName.isNullOrBlank()) {
                        sfcOrSmc.firstOrNull { it.name.equals(glPreferredFileName, ignoreCase = true) }
                    } else null)
                        ?: sfcOrSmc.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: sfcOrSmc.firstOrNull { it.name.endsWith(".sfc", true) }
                        ?: sfcOrSmc.firstOrNull { it.name.endsWith(".smc", true) }
                        ?: sfcOrSmc.firstOrNull()
                    if (primaryRom != null) {
                        processFile(primaryRom, relFolderPath, glFolderEntry, null, titleFolderName)
                    }
                } else {
                    val validSubFiles = subFiles.filter { !it.isDirectory && it.name.lowercase(Locale.ROOT) !in biosSkipNames }
                    val winningTier = primarySubfolderExtsPriority.firstOrNull { tier ->
                        validSubFiles.any { f -> f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in tier }
                    }
                    if (winningTier != null) {
                        val candidates = validSubFiles.filter { f ->
                            f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in winningTier
                        }
                        val preferred = candidates.firstOrNull { it.name.equals("EBOOT.PBP", ignoreCase = true) }
                            ?: candidates.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                            ?: candidates.firstOrNull()
                        if (preferred != null) {
                            processFile(preferred, relFolderPath, null, null, titleFolderName)
                        }
                    } else {
                        validSubFiles.forEach { subFile ->
                            processFile(subFile, relFolderPath, null, null, titleFolderName)
                        }
                    }
                }

                // Soporte seguro de subcarpetas de nivel 2 (ej. pcenginecd/Japan/Juego/juego.cue o megadrive_msu/Hacks/Juego/juego.bin)
                if (list.size == sizeBefore && depth < 2) {
                    subFiles.filter { it.isDirectory }.forEach { grandChild ->
                        val gcName = grandChild.name
                        scanSubdirSaf(grandChild.uri, "$relFolderPath/$gcName", gcName, depth + 1)
                    }
                }
            }

            files.forEach { file ->
                if (file.isDirectory) {
                    val folderName = file.name
                    scanSubdirSaf(file.uri, folderName, folderName, 1)
                } else {
                    processFile(file)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return filterDuplicateDiscBins(list)
    }

    private fun buildGamelistLookup(
        gamelistEntries: List<GameEntry>,
        msuTagStripRegex: Regex,
        multiSpaceRegex: Regex
    ): (String, String, String) -> GameEntry? {
        if (gamelistEntries.isEmpty()) return { _, _, _ -> null }

        val byRel = HashMap<String, GameEntry>(gamelistEntries.size * 2)
        val bySameFolderSimple = HashMap<String, GameEntry>(gamelistEntries.size * 2)
        val bySameFolderStem = HashMap<String, GameEntry>(gamelistEntries.size * 2)
        val byFolder = HashMap<String, GameEntry>(gamelistEntries.size * 2)
        val byClean = HashMap<String, GameEntry>(gamelistEntries.size * 2)
        val byPStem = HashMap<String, GameEntry>(gamelistEntries.size * 2)
        val byEntryName = HashMap<String, GameEntry>(gamelistEntries.size * 2)

        for (entry in gamelistEntries) {
            val p = entry.path.replace('\\', '/').trimStart('.').trimStart('/').trimEnd('/').lowercase(Locale.ROOT)
            val pSimple = p.substringAfterLast('/')
            val pStem = pSimple.substringBeforeLast('.')
            val pFolder = if (p.contains('/')) p.substringBefore('/') else ""
            val pClean = (if (pFolder.isNotBlank()) pFolder else p).replace(msuTagStripRegex, " ").replace(multiSpaceRegex, " ").trim()
            val entryNameNorm = entry.name.lowercase(Locale.ROOT).trim()

            byRel.putIfAbsent(p, entry)
            bySameFolderSimple.putIfAbsent("$pFolder\u0000$pSimple", entry)
            if (pStem.isNotBlank()) {
                bySameFolderStem.putIfAbsent("$pFolder\u0000$pStem", entry)
                byPStem.putIfAbsent(pStem, entry)
            }
            if (pFolder.isNotBlank()) byFolder.putIfAbsent(pFolder, entry)
            if (pClean.isNotBlank()) byClean.putIfAbsent(pClean, entry)
            if (entryNameNorm.isNotBlank() && !BoxartManager.isGenericLauncherFileName(entryNameNorm)) {
                byEntryName.putIfAbsent(entryNameNorm, entry)
            }
        }

        return { relativeFileName, simpleName, folderName ->
            val relNorm = relativeFileName.replace('\\', '/').trimStart('.').trimStart('/').lowercase(Locale.ROOT)
            val simpleNorm = simpleName.lowercase(Locale.ROOT)
            val stemNorm = simpleNorm.substringBeforeLast('.')
            val isGeneric = BoxartManager.isGenericLauncherFileName(simpleNorm)
            val folderNorm = folderName.lowercase(Locale.ROOT).trim()
            val cleanFolderNorm = if (folderNorm.isNotBlank()) {
                folderNorm.replace(msuTagStripRegex, " ").replace(multiSpaceRegex, " ").trim()
            } else ""

            val match = byRel[relNorm]
                ?: if (!isGeneric) {
                    bySameFolderSimple["$folderNorm\u0000$simpleNorm"]
                        ?: (if (stemNorm.isNotBlank()) bySameFolderStem["$folderNorm\u0000$stemNorm"] else null)
                } else {
                    null
                }
                ?: if (folderNorm.isNotBlank()) {
                    byFolder[folderNorm]
                        ?: byRel[folderNorm]
                        ?: (if (cleanFolderNorm.isNotBlank()) byClean[cleanFolderNorm] else null)
                        ?: (if (!isGeneric) byPStem[folderNorm] else null)
                        ?: (if (cleanFolderNorm.isNotBlank()) byEntryName[cleanFolderNorm] else null)
                        ?: byEntryName[folderNorm]
                } else {
                    null
                }

            if (match != null && folderName.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(folderName, match.name)) {
                null
            } else {
                match
            }
        }
    }

    fun scanPhysicalDirFast(
        dir: File,
        overrideSystemTag: String? = null
    ): List<RomItem> {
        val list = mutableListOf<RomItem>()
        val dirNameLower = dir.name.lowercase(Locale.ROOT)
        val rawCanonical = overrideSystemTag?.let { SystemPathResolver.normalizeSystemId(it) }
        val dirCanonical = SystemPathResolver.normalizeSystemId(dir.name)
        val isMdMsuSystem = rawCanonical == "megadrive_msu" || dirCanonical == "megadrive_msu" ||
            dirNameLower == "mdplus" || dirNameLower == "md+"
        val isSnesMsuSystem = !isMdMsuSystem && (rawCanonical == "snes_msu1" || dirCanonical == "snes_msu1" ||
            overrideSystemTag?.contains("msu", ignoreCase = true) == true || dirNameLower.contains("msu"))
        val isMsuSystem = isSnesMsuSystem || isMdMsuSystem
        val canonicalTargetSys = when {
            isMdMsuSystem -> "megadrive_msu"
            isSnesMsuSystem -> "snes_msu1"
            else -> rawCanonical
        }
        val msuTagStripRegex = Regex("""\s*(?:\((?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|mega\s*drive\s+msu|genesis\s+msu|cd[- ]?audio)\)|\[(?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|cd[- ]?audio)\])\s*""", RegexOption.IGNORE_CASE)
        val multiSpaceRegex = Regex("\\s+")
        val isArcadeSys = canonicalTargetSys != null && (
            SystemPathResolver.isArcadeSystem(canonicalTargetSys) ||
            canonicalTargetSys.lowercase(Locale.ROOT) in setOf("arcade", "mame", "fba", "neogeo", "neogeocd", "neocd", "cps1", "cps2", "cps3", "naomi", "naomi2", "atomiswave", "triforce")
        )
        try {
            val files = dir.listFiles() ?: emptyArray()
            val gamelistEntries: List<GameEntry> = try {
                val glFile = File(dir, GamelistRepository.GAMELIST_FILENAME)
                if (glFile.exists() && glFile.canRead() && glFile.length() > 20L) {
                    kotlinx.coroutines.runBlocking { GamelistXmlParser.parse(glFile) }
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }

            val findGamelistEntry = buildGamelistLookup(gamelistEntries, msuTagStripRegex, multiSpaceRegex)

            val pspAllowedExts = setOf("iso", "cso", "chd", "pbp", "zip", "7z")
            val isCdAudioSystem = canonicalTargetSys in setOf("pcenginecd", "segacd", "neogeocd", "psx", "saturn", "dreamcast")
            val primarySubfolderExtsPriority = if (isCdAudioSystem) {
                listOf(
                    setOf("m3u"),
                    setOf("chd"),
                    setOf("cue", "gdi", "ccd", "mds", "toc"),
                    setOf("pbp"),
                    setOf("iso", "cso", "rvz", "wbfs", "gcm", "gcz", "wia"),
                    setOf("sfc", "smc", "fig", "swc", "bs", "st", "3ds", "cci", "cia", "nds")
                )
            } else {
                listOf(
                    setOf("m3u"),
                    setOf("chd"),
                    setOf("iso", "cso", "rvz", "wbfs", "gcm", "gcz", "wia"),
                    setOf("pbp"),
                    setOf("cue", "gdi", "ccd", "mds", "toc"),
                    setOf("sfc", "smc", "fig", "swc", "bs", "st", "3ds", "cci", "cia", "nds")
                )
            }

            fun processPhysFile(file: File, parentDirName: String? = null, overrideGlEntry: GameEntry? = null, displayFolderName: String? = null) {
                if (!file.isFile) return
                val name = file.name
                val lowerName = name.lowercase(Locale.ROOT)
                if (lowerName in biosSkipNames) return
                val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (canonicalTargetSys == "snes") {
                    val isMsuRom = lowerName.contains("msu1") || lowerName.contains("_msu") || lowerName.contains("(msu") || ext == "msu" || ext == "pcm"
                    if (isMsuRom) return
                }
                if (canonicalTargetSys == "genesis") {
                    val isMdMsuRom = lowerName.contains("msu-md") || lowerName.contains("msumd") || lowerName.contains("md_msu") || lowerName.contains("(md+)") || lowerName.contains("(msu")
                    if (isMdMsuRom) return
                }
                if (canonicalTargetSys == "psp" && ext !in pspAllowedExts) return
                val folderName = parentDirName ?: ""
                val titleFolder = (displayFolderName ?: folderName.substringAfterLast('/')).trim()
                val relativeFileName = if (folderName.isNotBlank()) "$folderName/$name" else name
                val isGeneric = BoxartManager.isGenericLauncherFileName(name)
                val glEntry = (overrideGlEntry ?: findGamelistEntry(relativeFileName, name, titleFolder))?.takeIf { entry ->
                    !(titleFolder.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(titleFolder, entry.name))
                }
                val glName = glEntry?.name?.trim()?.takeIf { it.isNotBlank() && !BoxartManager.isGenericLauncherFileName(it) }
                val canonicalTitle = if (isArcadeSys) {
                    ArcadeNameDictionary.getCanonicalTitle(name)
                        ?: (if (titleFolder.isNotBlank()) ArcadeNameDictionary.getCanonicalTitle(titleFolder) else null)
                } else null
                val title = glName ?: canonicalTitle ?: if (titleFolder.isNotBlank()) {
                    if (isMsuSystem) titleFolder.replace(msuTagStripRegex, " ").replace(Regex("\\s+"), " ").trim().ifBlank { titleFolder } else titleFolder
                } else name.substringBeforeLast('.')

                val effectiveSize = if (isMdMsuSystem && folderName.isNotBlank() && file.parentFile != null) {
                    val subTotal = file.parentFile?.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
                    if (subTotal > 0L) subTotal else resolveEffectiveRomSizeBytes(dir, file, ext)
                } else {
                    resolveEffectiveRomSizeBytes(dir, file, ext)
                }
                if (isMdMsuSystem) {
                    if (ext in listOf("md", "gen", "smd", "sgd", "68k", "bin", "cue", "ccd", "chd", "iso", "m3u", "zip", "7z")) {
                        val romItem = RomItem(
                            uri = Uri.fromFile(file),
                            fileName = relativeFileName,
                            internalTitle = title,
                            sizeBytes = effectiveSize,
                            extension = ext,
                            systemTag = "MEGADRIVE_MSU"
                        )
                        if (glEntry != null) {
                            BoxartManager.registerGamelistMetadata(dir, canonicalTargetSys ?: "megadrive_msu", romItem, glEntry)
                        }
                        list.add(romItem)
                    }
                } else if (isSnesMsuSystem) {
                    if (ext in listOf("sfc", "smc", "fig", "swc", "zip", "7z")) {
                        val romItem = RomItem(
                            uri = Uri.fromFile(file),
                            fileName = relativeFileName,
                            internalTitle = title,
                            sizeBytes = effectiveSize,
                            extension = ext,
                            systemTag = "SNES_MSU1"
                        )
                        if (glEntry != null) {
                            BoxartManager.registerGamelistMetadata(dir, canonicalTargetSys ?: "snes_msu1", romItem, glEntry)
                        }
                        list.add(romItem)
                    }
                } else if (ext in supportedExtensions && ext != "msu" && ext != "pcm") {
                    val romItem = RomItem(
                        uri = Uri.fromFile(file),
                        fileName = relativeFileName,
                        internalTitle = title,
                        sizeBytes = effectiveSize,
                        extension = ext,
                        systemTag = overrideSystemTag ?: ""
                    )
                    if (glEntry != null) {
                        BoxartManager.registerGamelistMetadata(dir, canonicalTargetSys ?: (overrideSystemTag ?: ""), romItem, glEntry)
                    }
                    list.add(romItem)
                }
            }

            val pceNestedCdFolderNames = setOf("cd", "cdrom", "cd-rom", "cd_rom", "cdrom2", "cd-rom2", "cd_rom2", "supercd", "super cd", "super-cd", "super_cd", "supercdrom", "supercdrom2")

            fun scanSubdirPhys(subDir: File, relFolderPath: String, titleFolderName: String, depth: Int) {
                val folderLower = titleFolderName.lowercase(Locale.ROOT).trim()
                if (titleFolderName.startsWith(".") || folderLower in ignoredSubdirectoryNames) {
                    return
                }
                if (canonicalTargetSys != null && !SystemPathResolver.matchesSystemFolderName(folderLower, canonicalTargetSys)) {
                    if (canonicalTargetSys == "pce" && folderLower in pceNestedCdFolderNames) {
                        return
                    }
                    val belongsToOtherSystem = SystemPathResolver.systemFolderAliases.keys.any { sysKey ->
                        val normKey = SystemPathResolver.normalizeSystemId(sysKey)
                        normKey != canonicalTargetSys && SystemPathResolver.matchesSystemFolderName(folderLower, normKey)
                    }
                    if (belongsToOtherSystem) {
                        return
                    }
                }
                val subFiles = subDir.listFiles() ?: emptyArray()
                if (canonicalTargetSys == "snes") {
                    val isMsuFolder = folderLower.contains("msu") || subFiles.any { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        fn.endsWith(".msu") || fn.endsWith(".pcm") || fn.contains("msu1") || fn.contains("_msu")
                    }
                    if (isMsuFolder) return
                }
                if (canonicalTargetSys == "genesis") {
                    val isMdMsuFolder = folderLower.contains("msu") || folderLower.contains("md+") || folderLower.contains("mdplus") || subFiles.any { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        fn.contains("msu-md") || fn.contains("msumd") || fn.contains("(md+)") || fn.contains("mdplus")
                    }
                    if (isMdMsuFolder) return
                }

                val sizeBefore = list.size
                if (isMdMsuSystem) {
                    val mdAllowedExts = listOf("md", "gen", "smd", "sgd", "68k", "bin", "cue", "ccd", "chd", "iso", "m3u", "zip", "7z")
                    val mdRoms = subFiles.filter { f ->
                        f.isFile && f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in mdAllowedExts
                    }
                    val glFolderEntry = findGamelistEntry(relFolderPath, "", titleFolderName)
                    val glPreferredFileName = glFolderEntry?.path?.replace('\\', '/')?.substringAfterLast('/')
                    val cueCandidates = mdRoms.filter { it.name.endsWith(".cue", true) }
                    val binCandidates = mdRoms.filter { it.name.endsWith(".bin", true) }
                    val dataCue = cueCandidates.firstOrNull { cueHasDataTrack(it) && it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: cueCandidates.firstOrNull { cueHasDataTrack(it) }
                    val cartBin = binCandidates.firstOrNull { isMdCartridgeBin(it) && it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: binCandidates.firstOrNull { isMdCartridgeBin(it) }
                        ?: if (cueCandidates.isNotEmpty()) {
                            binCandidates.firstOrNull { f ->
                                val fn = f.name.lowercase(Locale.ROOT)
                                !fn.contains("track") && !fn.contains("pista")
                            }
                        } else null
                    val nonTrackBin = binCandidates.firstOrNull { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        !fn.contains("track") && !fn.contains("pista")
                    }
                    val primaryRom = (if (!glPreferredFileName.isNullOrBlank()) {
                        mdRoms.firstOrNull { it.name.equals(glPreferredFileName, ignoreCase = true) }
                    } else null)
                        ?: mdRoms.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) && it.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in listOf("md", "gen", "smd", "sgd", "68k") }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".md", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".gen", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".smd", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".sgd", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".68k", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".chd", true) }
                        ?: mdRoms.firstOrNull { it.name.endsWith(".iso", true) }
                        ?: dataCue
                        ?: cartBin
                        ?: cueCandidates.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: cueCandidates.firstOrNull()
                        ?: nonTrackBin
                        ?: binCandidates.firstOrNull()
                        ?: mdRoms.firstOrNull()
                    if (primaryRom != null) {
                        processPhysFile(primaryRom, relFolderPath, glFolderEntry, titleFolderName)
                    }
                } else if (isSnesMsuSystem) {
                    val sfcOrSmc = subFiles.filter { f ->
                        f.isFile && f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in listOf("sfc", "smc", "fig", "swc", "zip", "7z")
                    }
                    val glFolderEntry = findGamelistEntry(relFolderPath, "", titleFolderName)
                    val glPreferredFileName = glFolderEntry?.path?.replace('\\', '/')?.substringAfterLast('/')
                    val primaryRom = (if (!glPreferredFileName.isNullOrBlank()) {
                        sfcOrSmc.firstOrNull { it.name.equals(glPreferredFileName, ignoreCase = true) }
                    } else null)
                        ?: sfcOrSmc.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                        ?: sfcOrSmc.firstOrNull { it.name.endsWith(".sfc", true) }
                        ?: sfcOrSmc.firstOrNull { it.name.endsWith(".smc", true) }
                        ?: sfcOrSmc.firstOrNull()
                    if (primaryRom != null) {
                        processPhysFile(primaryRom, relFolderPath, glFolderEntry, titleFolderName)
                    }
                } else {
                    val validSubFiles = subFiles.filter { it.isFile && it.name.lowercase(Locale.ROOT) !in biosSkipNames }
                    val winningTier = primarySubfolderExtsPriority.firstOrNull { tier ->
                        validSubFiles.any { f -> f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in tier }
                    }
                    if (winningTier != null) {
                        val candidates = validSubFiles.filter { f ->
                            f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in winningTier
                        }
                        val preferred = candidates.firstOrNull { it.name.equals("EBOOT.PBP", ignoreCase = true) }
                            ?: candidates.firstOrNull { it.name.substringBeforeLast('.').equals(titleFolderName, ignoreCase = true) }
                            ?: candidates.firstOrNull()
                        if (preferred != null) {
                            processPhysFile(preferred, relFolderPath, null, titleFolderName)
                        }
                    } else {
                        for (subFile in validSubFiles) {
                            processPhysFile(subFile, relFolderPath, null, titleFolderName)
                        }
                    }
                }

                // Soporte seguro de subcarpetas de nivel 2 (ej. pcenginecd/Japan/Juego/juego.cue o megadrive_msu/Hacks/Juego/juego.bin)
                if (list.size == sizeBefore && depth < 2) {
                    for (grandChild in subFiles) {
                        if (grandChild.isDirectory) {
                            scanSubdirPhys(grandChild, "$relFolderPath/${grandChild.name}", grandChild.name, depth + 1)
                        }
                    }
                }
            }

            for (file in files) {
                if (file.isDirectory) {
                    val folderName = file.name
                    scanSubdirPhys(file, folderName, folderName, 1)
                } else {
                    processPhysFile(file)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return filterDuplicateDiscBins(list)
    }

    private val cueDataTrackRegex = Regex("""TRACK\s+\d+\s+MODE[12]""", RegexOption.IGNORE_CASE)

    fun cueHasDataTrack(cueFile: File): Boolean {
        if (!cueFile.exists() || !cueFile.isFile || cueFile.length() !in 1L..262144L) return false
        return try {
            cueDataTrackRegex.containsMatchIn(cueFile.readText(Charsets.ISO_8859_1))
        } catch (_: Exception) {
            false
        }
    }

    fun cueHasDataTrack(uri: Uri): Boolean {
        if (uri.scheme == "file") {
            val f = uri.path?.let { File(it) }
            if (f != null) return cueHasDataTrack(f)
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(65536)
                val read = stream.read(buf)
                if (read <= 0) false
                else cueDataTrackRegex.containsMatchIn(String(buf, 0, read, Charsets.ISO_8859_1))
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun hasMdSegaHeader(bytes: ByteArray, length: Int): Boolean {
        if (length < 0x105) return false
        val isCdSync = length >= 12 &&
            bytes[0] == 0x00.toByte() &&
            (1..10).all { bytes[it] == 0xFF.toByte() } &&
            bytes[11] == 0x00.toByte()
        if (isCdSync) return false
        val s0 = bytes[0x100].toInt() and 0xFF
        val s1 = bytes[0x101].toInt() and 0xFF
        val s2 = bytes[0x102].toInt() and 0xFF
        val s3 = bytes[0x103].toInt() and 0xFF
        val s4 = bytes[0x104].toInt() and 0xFF
        val exactSega = (s0 == 'S'.code && s1 == 'E'.code && s2 == 'G'.code && s3 == 'A'.code)
        val spaceSega = (s0 == ' '.code && s1 == 'S'.code && s2 == 'E'.code && s3 == 'G'.code && s4 == 'A'.code)
        return exactSega || spaceSega
    }

    fun isMdCartridgeBin(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 0x200L) return false
        return try {
            file.inputStream().use { stream ->
                val buf = ByteArray(512)
                var total = 0
                while (total < buf.size) {
                    val n = stream.read(buf, total, buf.size - total)
                    if (n <= 0) break
                    total += n
                }
                hasMdSegaHeader(buf, total)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun isMdCartridgeBin(uri: Uri): Boolean {
        if (uri.scheme == "file") {
            val f = uri.path?.let { File(it) }
            if (f != null) return isMdCartridgeBin(f)
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(512)
                var total = 0
                while (total < buf.size) {
                    val n = stream.read(buf, total, buf.size - total)
                    if (n <= 0) break
                    total += n
                }
                hasMdSegaHeader(buf, total)
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun resolveEffectiveRomSizeBytes(systemDir: File?, romFile: File, ext: String): Long {
        if (!romFile.exists()) return 0L
        val directLen = romFile.length()
        val extLower = ext.lowercase(Locale.ROOT)
        if (extLower !in setOf("cue", "gdi", "ccd", "mds", "m3u", "toc") || directLen >= 1024 * 1024L) {
            return directLen
        }
        val parentDir = romFile.parentFile ?: systemDir ?: return directLen
        var tracksTotal = 0L
        val visited = HashSet<String>()

        try {
            if (extLower == "cue" && directLen in 1..65536) {
                val cueText = romFile.readText(Charsets.ISO_8859_1)
                val fileRegex = Regex("""FILE\s+(?:"([^"]+)"|([^\s]+))""", RegexOption.IGNORE_CASE)
                for (match in fileRegex.findAll(cueText)) {
                    val rawRef = (match.groupValues[1].ifBlank { match.groupValues[2] })
                        .replace('\\', '/')
                        .substringAfterLast('/')
                        .trim()
                    if (rawRef.isNotBlank() && visited.add(rawRef.lowercase(Locale.ROOT))) {
                        val trackFile = File(parentDir, rawRef)
                        if (trackFile.exists() && trackFile.isFile) {
                            tracksTotal += trackFile.length()
                        }
                    }
                }
            } else if (extLower == "gdi" && directLen in 1..65536) {
                val lines = romFile.readLines(Charsets.ISO_8859_1)
                val gdiTrackRegex = Regex("""^\s*\d+\s+\d+\s+\d+\s+\d+\s+(?:"([^"]+)"|([^\s]+))""")
                for (line in lines) {
                    val match = gdiTrackRegex.find(line) ?: continue
                    val rawRef = (match.groupValues[1].ifBlank { match.groupValues[2] })
                        .replace('\\', '/')
                        .substringAfterLast('/')
                        .trim()
                    if (rawRef.isNotBlank() && visited.add(rawRef.lowercase(Locale.ROOT))) {
                        val trackFile = File(parentDir, rawRef)
                        if (trackFile.exists() && trackFile.isFile) {
                            tracksTotal += trackFile.length()
                        }
                    }
                }
            } else if (extLower == "m3u" && directLen in 1..65536) {
                val lines = romFile.readLines(Charsets.UTF_8)
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.isBlank() || trimmed.startsWith("#")) continue
                    val cleanRel = trimmed.replace('\\', '/').trimStart('.', '/')
                    val refFile = File(parentDir, cleanRel)
                    if (refFile.exists() && refFile.isFile && visited.add(refFile.absolutePath)) {
                        val refExt = refFile.extension.lowercase(Locale.ROOT)
                        tracksTotal += resolveEffectiveRomSizeBytes(parentDir, refFile, refExt)
                    }
                }
            }
        } catch (_: Exception) {}

        if (tracksTotal == 0L) {
            try {
                val stem = romFile.nameWithoutExtension
                val companionExts = listOf("bin", "img", "iso", "mdf", "raw", "sub")
                for (cExt in companionExts) {
                    val exactCompanion = File(parentDir, "$stem.$cExt")
                    if (exactCompanion.exists() && exactCompanion.isFile) {
                        tracksTotal += exactCompanion.length()
                    } else {
                        val upperCompanion = File(parentDir, "$stem.${cExt.uppercase(Locale.ROOT)}")
                        if (upperCompanion.exists() && upperCompanion.isFile) {
                            tracksTotal += upperCompanion.length()
                        }
                    }
                }
                if (tracksTotal == 0L) {
                    val stemLower = stem.lowercase(Locale.ROOT)
                    val siblings = parentDir.listFiles() ?: emptyArray()
                    for (sib in siblings) {
                        if (!sib.isFile || sib.name.equals(romFile.name, ignoreCase = true)) continue
                        val sibExt = sib.extension.lowercase(Locale.ROOT)
                        if (sibExt in companionExts && sib.name.lowercase(Locale.ROOT).startsWith(stemLower)) {
                            tracksTotal += sib.length()
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        return if (tracksTotal > 0L) tracksTotal + directLen else directLen
    }

    fun filterDuplicateDiscBins(roms: List<RomItem>): List<RomItem> {
        if (roms.isEmpty()) return roms

        val hiddenUris = HashSet<Uri>()
        val aggregatedCueSizes = HashMap<Uri, Long>()

        // Group by directory path
        val byDirectory = roms.groupBy { rom ->
            rom.fileName.replace('\\', '/').trimStart('.').trimStart('/').substringBeforeLast('/', "")
        }

        val trackPattern = Regex("""[\s_\-\.\(]+(?:track|pista|cd|disc|disk)[\s_\-\.#]*\d+[\s_\-\.\)]*""", RegexOption.IGNORE_CASE)
        val cleanRegex = Regex("""[^a-z0-9]""")

        fun normalizeName(raw: String): String {
            val withoutExt = raw.substringAfterLast('/').substringBeforeLast('.')
            val withoutTrack = withoutExt.replace(trackPattern, " ")
            return withoutTrack.lowercase(Locale.ROOT).replace(cleanRegex, "")
        }

        for ((dirPath, dirRoms) in byDirectory) {
            val isSubfolder = dirPath.isNotBlank()
            val isMdMsuDir = dirRoms.any { it.systemTag.equals("MEGADRIVE_MSU", ignoreCase = true) }
            val mdCartItems = if (isMdMsuDir) {
                dirRoms.filter { it.extension.lowercase(Locale.ROOT) in listOf("md", "gen", "smd") }
            } else emptyList()
            val cueItems = dirRoms.filter { it.extension.lowercase(Locale.ROOT) in listOf("cue", "ccd", "gdi", "m3u", "chd", "pbp", "cso", "mds", "toc") }
            val binItems = dirRoms.filter { it.extension.lowercase(Locale.ROOT) in listOf("bin", "img", "raw", "wav", "mdf", "dat", "prx", "elf") }
            val isoItems = dirRoms.filter { it.extension.lowercase(Locale.ROOT) == "iso" }

            // Para Mega Drive MSU en carpeta plana (.md/.gen/.smd + .cue + tracks .bin): ocultar .cue/.bin redundantes
            if (isMdMsuDir && mdCartItems.isNotEmpty() && (cueItems.isNotEmpty() || binItems.isNotEmpty())) {
                for (cart in mdCartItems) {
                    val cartNorm = normalizeName(cart.fileName)
                    var extraBytes = 0L
                    for (other in (cueItems + binItems)) {
                        val otherNorm = normalizeName(other.fileName)
                        if (isSubfolder || otherNorm == cartNorm || (cartNorm.isNotBlank() && otherNorm.contains(cartNorm)) || (otherNorm.isNotBlank() && cartNorm.contains(otherNorm))) {
                            if (hiddenUris.add(other.uri)) {
                                extraBytes += other.sizeBytes
                            }
                        }
                    }
                    if (!isSubfolder && extraBytes > 0L) {
                        aggregatedCueSizes[cart.uri] = cart.sizeBytes + extraBytes
                    }
                }
            }

            if (isSubfolder && (cueItems.isNotEmpty() || isoItems.isNotEmpty()) && binItems.isNotEmpty()) {
                val activeCueItems = cueItems.filter { it.uri !in hiddenUris }
                val activeIsoItems = isoItems.filter { it.uri !in hiddenUris }
                val activeBinItems = binItems.filter { it.uri !in hiddenUris }
                val isCdAudioDir = dirRoms.any {
                    val t = it.systemTag.uppercase(Locale.ROOT)
                    t in setOf("PCECD", "PCENGINECD", "PC ENGINE CD", "SEGACD", "SEGA CD", "NEOCD", "NEOGEOCD", "PSX", "SATURN", "DREAMCAST")
                }
                if ((activeCueItems.isNotEmpty() || activeIsoItems.isNotEmpty()) && activeBinItems.isNotEmpty()) {
                    val dataCue = if (isMdMsuDir) activeCueItems.firstOrNull { cueHasDataTrack(it.uri) } else null
                    val mdCartBin = if (isMdMsuDir && dataCue == null && activeIsoItems.isEmpty()) {
                        activeBinItems.firstOrNull { isMdCartridgeBin(it.uri) }
                            ?: activeBinItems.firstOrNull { !trackPattern.containsMatchIn(it.fileName) }
                    } else null
                    val primaryLauncher = if (mdCartBin != null) {
                        mdCartBin
                    } else if (isCdAudioDir) {
                        activeCueItems.firstOrNull { it.extension.equals("m3u", true) }
                            ?: activeCueItems.firstOrNull { it.extension.equals("chd", true) }
                            ?: activeCueItems.firstOrNull { it.extension.lowercase(Locale.ROOT) in setOf("cue", "gdi", "ccd", "mds", "toc") }
                            ?: activeCueItems.firstOrNull { it.extension.equals("pbp", true) }
                            ?: activeIsoItems.firstOrNull()
                            ?: activeCueItems.first()
                    } else {
                        dataCue
                            ?: activeCueItems.firstOrNull { it.extension.equals("m3u", true) }
                            ?: activeCueItems.firstOrNull { it.extension.equals("chd", true) }
                            ?: activeIsoItems.firstOrNull()
                            ?: activeCueItems.firstOrNull { it.extension.equals("cso", true) }
                            ?: activeCueItems.firstOrNull { it.extension.equals("pbp", true) }
                            ?: activeCueItems.first()
                    }
                    var extraTrackBytes = 0L
                    for (other in (activeBinItems + activeCueItems + activeIsoItems)) {
                        if (other.uri != primaryLauncher.uri) {
                            hiddenUris.add(other.uri)
                            extraTrackBytes += other.sizeBytes
                        }
                    }
                    if (extraTrackBytes > 0L && (primaryLauncher == mdCartBin || primaryLauncher.sizeBytes < 1024 * 1024L)) {
                        aggregatedCueSizes[primaryLauncher.uri] = primaryLauncher.sizeBytes + extraTrackBytes
                    }
                }
            } else if (cueItems.isNotEmpty() && (binItems.isNotEmpty() || isoItems.isNotEmpty())) {
                for (cue in cueItems) {
                    if (cue.uri in hiddenUris) continue
                    val cueNorm = normalizeName(cue.fileName)
                    val matchingBins = (binItems + isoItems).filter { bin ->
                        if (bin.uri in hiddenUris) return@filter false
                        val binNorm = normalizeName(bin.fileName)
                        binNorm == cueNorm || (cueNorm.isNotBlank() && binNorm.contains(cueNorm)) || (binNorm.isNotBlank() && cueNorm.contains(binNorm))
                    }
                    val mdCartBin = if (isMdMsuDir && !cueHasDataTrack(cue.uri)) {
                        matchingBins.firstOrNull { it.extension.equals("bin", true) && isMdCartridgeBin(it.uri) }
                            ?: matchingBins.firstOrNull {
                                it.extension.equals("bin", true) && !trackPattern.containsMatchIn(it.fileName)
                            }
                    } else null
                    if (mdCartBin != null) {
                        hiddenUris.add(cue.uri)
                        var extraTrackBytes = cue.sizeBytes
                        for (bin in matchingBins) {
                            if (bin.uri != mdCartBin.uri) {
                                hiddenUris.add(bin.uri)
                                extraTrackBytes += bin.sizeBytes
                            }
                        }
                        if (extraTrackBytes > 0L) {
                            aggregatedCueSizes[mdCartBin.uri] = mdCartBin.sizeBytes + extraTrackBytes
                        }
                    } else {
                        var extraTrackBytes = 0L
                        for (bin in matchingBins) {
                            hiddenUris.add(bin.uri)
                            extraTrackBytes += bin.sizeBytes
                        }
                        if (cue.sizeBytes < 1024 * 1024L && extraTrackBytes > 0L) {
                            aggregatedCueSizes[cue.uri] = cue.sizeBytes + extraTrackBytes
                        }
                    }
                }
            } else if (binItems.size > 1) {
                val activeBins = binItems.filter { it.uri !in hiddenUris }
                val binsByGame = activeBins.groupBy { if (isSubfolder) dirPath.lowercase(Locale.ROOT) else normalizeName(it.fileName) }
                for ((_, sameGameBins) in binsByGame) {
                    if (sameGameBins.size > 1) {
                        val primaryBin = (if (isMdMsuDir) sameGameBins.firstOrNull { isMdCartridgeBin(it.uri) } else null)
                            ?: sameGameBins.firstOrNull { rom ->
                                val name = rom.fileName.lowercase(Locale.ROOT)
                                !name.contains("track") && !name.contains("pista")
                            } ?: sameGameBins.firstOrNull { rom ->
                                val name = rom.fileName.lowercase(Locale.ROOT)
                                name.contains("track 1") || name.contains("track 01") || name.contains("track1") || name.contains("track01") ||
                                name.contains("pista 1") || name.contains("pista 01") || name.contains("pista1") || name.contains("pista01")
                            } ?: sameGameBins.first()

                        var totalTrackBytes = 0L
                        sameGameBins.forEach { bin ->
                            totalTrackBytes += bin.sizeBytes
                            if (bin.uri != primaryBin.uri) {
                                hiddenUris.add(bin.uri)
                            }
                        }
                        if (totalTrackBytes > primaryBin.sizeBytes) {
                            aggregatedCueSizes[primaryBin.uri] = totalTrackBytes
                        }
                    }
                }
            }
        }

        if (hiddenUris.isEmpty() && aggregatedCueSizes.isEmpty()) return roms
        return roms
            .filter { it.uri !in hiddenUris }
            .map { rom ->
                val updatedSize = aggregatedCueSizes[rom.uri]
                if (updatedSize != null && updatedSize > rom.sizeBytes) {
                    rom.copy(sizeBytes = updatedSize)
                } else {
                    rom
                }
            }
    }

    /**
     * Rescata juegos de Mega Drive MSU-MD colocados directamente dentro de la carpeta de Mega Drive/Genesis
     * (los mismos que el escáner normal de Mega Drive excluye para no mezclar sistemas).
     */
    fun scanEmbeddedMdMsuInDir(genesisDir: File): List<RomItem> {
        if (!genesisDir.exists() || !genesisDir.isDirectory || !genesisDir.canRead()) return emptyList()
        val msuTagStripRegex = Regex("""\s*(?:\((?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|mega\s*drive\s+msu|genesis\s+msu|cd[- ]?audio)\)|\[(?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|cd[- ]?audio)\])\s*""", RegexOption.IGNORE_CASE)
        val mdAllowedExts = listOf("md", "gen", "smd", "sgd", "68k", "bin", "cue", "ccd", "chd", "iso", "m3u", "zip", "7z")
        val results = mutableListOf<RomItem>()
        val files = genesisDir.listFiles() ?: return emptyList()
        for (file in files) {
            if (file.isDirectory) {
                val folderName = file.name
                val folderLower = folderName.lowercase(Locale.ROOT).trim()
                if (folderName.startsWith(".") || folderLower in ignoredSubdirectoryNames) continue
                val subFiles = file.listFiles() ?: emptyArray()
                val isMdMsuFolder = folderLower.contains("msu") || folderLower.contains("md+") || folderLower.contains("mdplus") || subFiles.any { f ->
                    val fn = f.name.lowercase(Locale.ROOT)
                    fn.contains("msu-md") || fn.contains("msumd") || fn.contains("(md+)") || fn.contains("mdplus")
                }
                if (!isMdMsuFolder) continue
                // Si es una subcarpeta contenedora (ej. megadrive/msu-md/Juego/juego.bin), escanearla entera como megadrive_msu
                val directMdRoms = subFiles.filter { f ->
                    f.isFile && f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in mdAllowedExts
                }
                if (directMdRoms.isEmpty() && subFiles.any { it.isDirectory }) {
                    results.addAll(scanPhysicalDirFast(file, overrideSystemTag = "MEGADRIVE_MSU"))
                } else if (directMdRoms.isNotEmpty()) {
                    val cueCandidates = directMdRoms.filter { it.name.endsWith(".cue", true) }
                    val binCandidates = directMdRoms.filter { it.name.endsWith(".bin", true) }
                    val dataCue = cueCandidates.firstOrNull { cueHasDataTrack(it) }
                    val cartBin = binCandidates.firstOrNull { isMdCartridgeBin(it) }
                        ?: binCandidates.firstOrNull { f ->
                            val fn = f.name.lowercase(Locale.ROOT)
                            !fn.contains("track") && !fn.contains("pista")
                        }
                    val primary = directMdRoms.firstOrNull { it.name.endsWith(".md", true) }
                        ?: directMdRoms.firstOrNull { it.name.endsWith(".gen", true) }
                        ?: directMdRoms.firstOrNull { it.name.endsWith(".smd", true) }
                        ?: directMdRoms.firstOrNull { it.name.endsWith(".sgd", true) }
                        ?: directMdRoms.firstOrNull { it.name.endsWith(".68k", true) }
                        ?: directMdRoms.firstOrNull { it.name.endsWith(".chd", true) }
                        ?: dataCue
                        ?: cartBin
                        ?: cueCandidates.firstOrNull()
                        ?: directMdRoms.firstOrNull()
                    if (primary != null) {
                        val cleanTitle = folderName.replace(msuTagStripRegex, " ").replace(Regex("\\s+"), " ").trim().ifBlank { folderName }
                        val subTotal = subFiles.filter { it.isFile }.sumOf { it.length() }.takeIf { it > 0L } ?: primary.length()
                        results.add(
                            RomItem(
                                uri = Uri.fromFile(primary),
                                fileName = "$folderName/${primary.name}",
                                internalTitle = cleanTitle,
                                sizeBytes = subTotal,
                                extension = primary.name.substringAfterLast('.', "").lowercase(Locale.ROOT),
                                systemTag = "MEGADRIVE_MSU"
                            )
                        )
                    }
                }
            } else if (file.isFile) {
                val lowerName = file.name.lowercase(Locale.ROOT)
                val ext = lowerName.substringAfterLast('.', "")
                if (ext in mdAllowedExts && (lowerName.contains("msu-md") || lowerName.contains("msumd") || lowerName.contains("md_msu") || lowerName.contains("(md+)") || lowerName.contains("(msu"))) {
                    val stem = file.name.substringBeforeLast('.')
                    val cleanTitle = stem.replace(msuTagStripRegex, " ").replace(Regex("\\s+"), " ").trim().ifBlank { stem }
                    results.add(
                        RomItem(
                            uri = Uri.fromFile(file),
                            fileName = file.name,
                            internalTitle = cleanTitle,
                            sizeBytes = resolveEffectiveRomSizeBytes(genesisDir, file, ext),
                            extension = ext,
                            systemTag = "MEGADRIVE_MSU"
                        )
                    )
                }
            }
        }
        return filterDuplicateDiscBins(results)
    }

    fun scanEmbeddedMdMsuInSaf(genesisTreeUri: Uri): List<RomItem> {
        val physDir = try {
            if (genesisTreeUri.scheme == "file") genesisTreeUri.path?.let { File(it) }
            else BoxartManager.resolveDirectoryFromUri(genesisTreeUri)
        } catch (_: Exception) { null }
        if (physDir != null && physDir.exists() && physDir.isDirectory && physDir.canRead()) {
            return scanEmbeddedMdMsuInDir(physDir)
        }
        val msuTagStripRegex = Regex("""\s*(?:\((?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|mega\s*drive\s+msu|genesis\s+msu|cd[- ]?audio)\)|\[(?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus|md[-_ ]?msu|cd[- ]?audio)\])\s*""", RegexOption.IGNORE_CASE)
        val mdAllowedExts = listOf("md", "gen", "smd", "sgd", "68k", "bin", "cue", "ccd", "chd", "iso", "m3u", "zip", "7z")
        val results = mutableListOf<RomItem>()
        try {
            val children = SafFastHelper.listChildren(context, genesisTreeUri)
            for (file in children) {
                val name = file.name
                val lowerName = name.lowercase(Locale.ROOT).trim()
                if (file.isDirectory) {
                    if (name.startsWith(".") || lowerName in ignoredSubdirectoryNames) continue
                    val subFiles = SafFastHelper.listChildren(context, file.uri)
                    val isMdMsuFolder = lowerName.contains("msu") || lowerName.contains("md+") || lowerName.contains("mdplus") || subFiles.any { f ->
                        val fn = f.name.lowercase(Locale.ROOT)
                        fn.contains("msu-md") || fn.contains("msumd") || fn.contains("(md+)") || fn.contains("mdplus")
                    }
                    if (!isMdMsuFolder) continue
                    val directMdRoms = subFiles.filter { f ->
                        !f.isDirectory && f.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in mdAllowedExts
                    }
                    if (directMdRoms.isEmpty() && subFiles.any { it.isDirectory }) {
                        results.addAll(scanFolder(file.uri, forceRefresh = true, overrideSystemTag = "MEGADRIVE_MSU"))
                    } else if (directMdRoms.isNotEmpty()) {
                        val cueCandidates = directMdRoms.filter { it.name.endsWith(".cue", true) }
                        val binCandidates = directMdRoms.filter { it.name.endsWith(".bin", true) }
                        val dataCue = cueCandidates.firstOrNull { cueHasDataTrack(it.uri) }
                        val cartBin = binCandidates.firstOrNull { isMdCartridgeBin(it.uri) }
                            ?: binCandidates.firstOrNull { f ->
                                val fn = f.name.lowercase(Locale.ROOT)
                                !fn.contains("track") && !fn.contains("pista")
                            }
                        val primary = directMdRoms.firstOrNull { it.name.endsWith(".md", true) }
                            ?: directMdRoms.firstOrNull { it.name.endsWith(".gen", true) }
                            ?: directMdRoms.firstOrNull { it.name.endsWith(".smd", true) }
                            ?: directMdRoms.firstOrNull { it.name.endsWith(".sgd", true) }
                            ?: directMdRoms.firstOrNull { it.name.endsWith(".68k", true) }
                            ?: directMdRoms.firstOrNull { it.name.endsWith(".chd", true) }
                            ?: dataCue
                            ?: cartBin
                            ?: cueCandidates.firstOrNull()
                            ?: directMdRoms.firstOrNull()
                        if (primary != null) {
                            val cleanTitle = name.replace(msuTagStripRegex, " ").replace(Regex("\\s+"), " ").trim().ifBlank { name }
                            val subTotal = subFiles.filter { !it.isDirectory }.sumOf { it.sizeBytes }.takeIf { it > 0L } ?: primary.sizeBytes
                            results.add(
                                RomItem(
                                    uri = primary.uri,
                                    fileName = "$name/${primary.name}",
                                    internalTitle = cleanTitle,
                                    sizeBytes = subTotal,
                                    extension = primary.name.substringAfterLast('.', "").lowercase(Locale.ROOT),
                                    systemTag = "MEGADRIVE_MSU"
                                )
                            )
                        }
                    }
                } else {
                    val ext = lowerName.substringAfterLast('.', "")
                    if (ext in mdAllowedExts && (lowerName.contains("msu-md") || lowerName.contains("msumd") || lowerName.contains("md_msu") || lowerName.contains("(md+)") || lowerName.contains("(msu"))) {
                        val stem = name.substringBeforeLast('.')
                        val cleanTitle = stem.replace(msuTagStripRegex, " ").replace(Regex("\\s+"), " ").trim().ifBlank { stem }
                        results.add(
                            RomItem(
                                uri = file.uri,
                                fileName = name,
                                internalTitle = cleanTitle,
                                sizeBytes = file.sizeBytes,
                                extension = ext,
                                systemTag = "MEGADRIVE_MSU"
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}
        return filterDuplicateDiscBins(results)
    }

    fun resolvePermittedSafUri(uri: Uri): Uri {
        if (uri.scheme == "file") return uri
        return try {
            val docId = try {
                android.provider.DocumentsContract.getDocumentId(uri)
            } catch (_: Exception) {
                var decoded = uri.toString()
                repeat(2) { decoded = try { Uri.decode(decoded) } catch (_: Exception) { decoded } }
                decoded.substringAfter("/document/", "").substringBefore('?').ifBlank { null }
            }
            if (!docId.isNullOrBlank()) {
                val persisted = context.contentResolver.persistedUriPermissions
                for (perm in persisted) {
                    if (!perm.isReadPermission) continue
                    val treeId = try {
                        android.provider.DocumentsContract.getTreeDocumentId(perm.uri)
                    } catch (_: Exception) {
                        null
                    } ?: continue
                    if (docId == treeId || docId.startsWith("$treeId/") || (treeId.endsWith(":") && docId.startsWith(treeId))) {
                        return android.provider.DocumentsContract.buildDocumentUriUsingTree(perm.uri, docId)
                    }
                }
            }
            uri
        } catch (_: Exception) {
            uri
        }
    }

    fun openRomInputStream(uri: Uri, fallbackFile: File? = null): java.io.InputStream? {
        try {
            if (fallbackFile != null && fallbackFile.exists() && fallbackFile.isFile && fallbackFile.canRead()) {
                return fallbackFile.inputStream()
            }
        } catch (_: Exception) {}
        try {
            val direct = resolveUriToFile(uri)
            if (direct != null && direct.exists() && direct.isFile && direct.canRead()) {
                return direct.inputStream()
            }
        } catch (_: Exception) {}
        try {
            val permittedUri = resolvePermittedSafUri(uri)
            if (permittedUri != uri) {
                context.contentResolver.openInputStream(permittedUri)?.let { return it }
            }
        } catch (_: Exception) {}
        return try {
            context.contentResolver.openInputStream(uri)
        } catch (_: Exception) {
            null
        }
    }

    fun parseSingleRom(uri: Uri, overrideSystemTag: String? = null): RomItem? {
        try {
            val directFile = resolveUriToFile(uri)
            val permittedUri = resolvePermittedSafUri(uri)
            val doc = if (directFile == null || !directFile.exists()) {
                try { DocumentFile.fromSingleUri(context, permittedUri) } catch (_: Exception) { null }
            } else null
            val docExists = try { doc != null && doc.exists() } catch (_: Exception) { false }
            val exists = (directFile != null && directFile.exists()) || docExists
            if (exists) {
                val name = directFile?.name?.takeIf { it.isNotBlank() }
                    ?: try { doc?.name?.takeIf { it.isNotBlank() } } catch (_: Exception) { null }
                    ?: try {
                        var dec = uri.toString()
                        repeat(2) { dec = Uri.decode(dec) }
                        dec.substringAfterLast('/').substringAfterLast(':').substringBefore('?')
                    } catch (_: Exception) { "unknown" }
                val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val parent = directFile?.parentFile
                val parentNameLower = parent?.name?.lowercase(Locale.ROOT)?.trim() ?: ""
                val isParentSystemOrRootFolder = parent == null ||
                    parentNameLower in listOf("0", "emulated", "storage", "sdcard", "roms", "rom", "snes_msu1", "snes", "satellaview", "sufami", "pcenginecd", "pcecd", "megadrive_msu", "megadrive") ||
                    SystemPathResolver.resolveFolderSystemFromPath("/$parentNameLower/") != null
                val folderName = if (!isParentSystemOrRootFolder) parent!!.name else ""
                val rawResolvedSysTag = overrideSystemTag?.trim()?.takeIf { it.isNotBlank() }
                    ?: SystemPathResolver.resolveFolderSystemFromPath(directFile?.absolutePath ?: "")
                    ?: SystemPathResolver.resolveFolderSystemFromPath(uri.toString())
                    ?: SystemPathResolver.resolveSystemFromPath(directFile?.absolutePath ?: uri.toString(), ext)
                    ?: ""
                val resolvedSysTag = when {
                    rawResolvedSysTag.uppercase() in setOf("NEOGEO", "NEO_GEO", "NEO GEO", "SNK NEO GEO", "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO GEO CD", "SNK NEO GEO CD") -> {
                        if (ext in setOf("chd", "cue", "ccd", "iso")) "NEOCD"
                        else if (ext in setOf("zip", "7z", "neo")) "NEOGEO"
                        else if (rawResolvedSysTag.uppercase().contains("CD")) "NEOCD"
                        else "NEOGEO"
                    }
                    else -> rawResolvedSysTag
                }

                if (ext == "msu" || ext == "pcm") {
                    val baseName = name.substringBeforeLast('.')
                    if (directFile != null) {
                        val sibling = File(parent, "$baseName.sfc").takeIf { it.exists() && it.length() > 0 }
                            ?: File(parent, "$baseName.smc").takeIf { it.exists() && it.length() > 0 }
                            ?: parent?.listFiles { f ->
                                val e = f.extension.lowercase()
                                (e == "sfc" || e == "smc" || e == "fig" || e == "swc") && f.length() > 0
                            }?.firstOrNull()
                        if (sibling != null) {
                            val title = folderName.ifBlank { sibling.nameWithoutExtension }
                            return RomItem(
                                uri = Uri.fromFile(sibling),
                                fileName = if (folderName.isNotBlank()) "$folderName/${sibling.name}" else sibling.name,
                                internalTitle = title,
                                sizeBytes = sibling.length(),
                                extension = sibling.extension.lowercase(Locale.ROOT),
                                systemTag = overrideSystemTag?.takeIf { it.isNotBlank() } ?: "SNES_MSU1"
                            )
                        }
                    }
                }
                val canonicalTitle = ArcadeNameDictionary.getCanonicalTitle(name)
                    ?: (if (folderName.isNotBlank()) ArcadeNameDictionary.getCanonicalTitle(folderName) else null)
                val title = canonicalTitle ?: if (folderName.isNotBlank() && (resolvedSysTag.contains("msu", ignoreCase = true) || ext in listOf("sfc", "smc", "msu", "md", "gen", "smd"))) {
                    folderName.replace(Regex("""\s*\((?:msu(?:[-_ ]?(?:1|md))?|md\+|mdplus)\)\s*""", RegexOption.IGNORE_CASE), " ").replace(Regex("\\s+"), " ").trim().ifBlank { folderName }
                } else name.substringBeforeLast('.')
                val sizeBytes = directFile?.length()?.takeIf { it > 0L }
                    ?: try { doc?.length()?.takeIf { it > 0L } } catch (_: Exception) { null }
                    ?: 0L
                val effectiveUri = if (directFile != null && directFile.exists() && directFile.canRead()) {
                    Uri.fromFile(directFile)
                } else {
                    permittedUri
                }
                return RomItem(
                    uri = effectiveUri,
                    fileName = if (folderName.isNotBlank()) "$folderName/$name" else name,
                    internalTitle = title,
                    sizeBytes = sizeBytes,
                    extension = ext,
                    systemTag = resolvedSysTag
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    fun readRomBytes(uri: Uri, systemTag: String? = null): ByteArray? {
        return try {
            openRomInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            null
        }
    }

    fun scanCores(coresFolderUri: Uri? = null, selectedFileName: String? = null): List<LocalCoreItem> {
        val list = mutableListOf<LocalCoreItem>()
        val seenNames = mutableSetOf<String>()

        fun addCoreFile(f: File) {
            if (f.isFile && f.name.endsWith(".so", ignoreCase = true) && f.length() > 0) {
                val cleanName = f.name.removePrefix("lib").removeSuffix(".so")
                val normKey = cleanName.lowercase(Locale.ROOT)
                if (seenNames.add(normKey)) {
                    val displayName = cleanName.replace('_', ' ').split(' ')
                        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
                    list.add(
                        LocalCoreItem(
                            fileName = f.name,
                            displayName = displayName,
                            filePath = f.absolutePath,
                            isSelected = (f.name == selectedFileName || f.name.removePrefix("lib") == selectedFileName?.removePrefix("lib"))
                        )
                    )
                }
            }
        }

        try {
            // 1. Bundled APK native libraries (guaranteed SELinux execution permissions on Android 14-17+)
            val nativeDir = try { File(context.applicationInfo.nativeLibraryDir) } catch (_: Exception) { null }
            if (nativeDir != null && nativeDir.exists() && nativeDir.isDirectory) {
                nativeDir.listFiles()?.forEach { addCoreFile(it) }
            }

            // 2. Downloaded cores in codeCacheDir and filesDir
            val codeCacheDir = File(context.codeCacheDir, "cores")
            if (codeCacheDir.exists() && codeCacheDir.isDirectory) {
                codeCacheDir.listFiles()?.forEach { addCoreFile(it) }
            }
            val internalDir = File(context.filesDir, "cores")
            if (internalDir.exists() && internalDir.isDirectory) {
                internalDir.listFiles()?.forEach { addCoreFile(it) }
            }

            // 3. User configured SAF folder
            if (coresFolderUri != null) {
                SafFastHelper.listChildren(context, coresFolderUri).forEach { f ->
                    if (!f.isDirectory) {
                        val name = f.name
                        if (name.endsWith(".so", ignoreCase = true)) {
                            val normKey = name.removePrefix("lib").removeSuffix(".so").lowercase(Locale.ROOT)
                            if (seenNames.add(normKey)) {
                                list.add(
                                    LocalCoreItem(
                                        fileName = name,
                                        displayName = name.removePrefix("lib").substringBeforeLast('.').replace('_', ' '),
                                        filePath = f.uri.toString(),
                                        isSelected = (name == selectedFileName)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return list
    }

    fun takePersistablePermission(treeUri: Uri) {
        try {
            val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, takeFlags)
        } catch (e: Exception) {
            // ignore
        }
    }

    fun clearCache() {
        try {
            val cacheDir = context.cacheDir
            cacheDir.listFiles()?.forEach { it.delete() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun inspectZip(uri: Uri): ZipRomInfo? {
        return try {
            val directFile = resolveUriToFile(uri)
            val name = directFile?.name
                ?: try { DocumentFile.fromSingleUri(context, resolvePermittedSafUri(uri))?.name } catch (_: Exception) { null }
                ?: uri.lastPathSegment ?: ""
            val ext = name.substringAfterLast('.', "").lowercase()
            var result: ZipRomInfo? = null
            if (ext == "zip") {
                if (directFile != null && directFile.exists() && directFile.canRead()) {
                    java.util.zip.ZipFile(directFile).use { zipFile ->
                        val entries = zipFile.entries()
                        while (entries.hasMoreElements() && result == null) {
                            val entry = entries.nextElement()
                            if (!entry.isDirectory && !entry.name.startsWith("__MACOSX") && !entry.name.startsWith(".")) {
                                val entryName = File(entry.name).name
                                val innerExt = entryName.substringAfterLast('.', "").lowercase()
                                val isColor = entryName.contains("color", true) || entryName.contains("[c]", true)
                                result = ZipRomInfo(entryName, innerExt, isColor)
                            }
                        }
                    }
                } else {
                    openRomInputStream(uri, directFile)?.use { input ->
                        java.util.zip.ZipInputStream(input).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null && result == null) {
                                if (!entry.isDirectory && !entry.name.startsWith("__MACOSX") && !entry.name.startsWith(".")) {
                                    val entryName = File(entry.name).name
                                    val innerExt = entryName.substringAfterLast('.', "").lowercase()
                                    val isColor = entryName.contains("color", true) || entryName.contains("[c]", true)
                                    result = ZipRomInfo(entryName, innerExt, isColor)
                                }
                                entry = zis.nextEntry
                            }
                        }
                    }
                }
            } else if (ext == "7z") {
                val target7z = if (directFile != null && directFile.exists() && directFile.canRead()) directFile else null
                val tempFile = if (target7z == null) File(context.cacheDir, "temp_inspect_${System.currentTimeMillis()}.7z") else null
                try {
                    if (tempFile != null) {
                        openRomInputStream(uri, directFile)?.use { input ->
                            tempFile.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                    val fileToRead = target7z ?: tempFile
                    if (fileToRead != null && fileToRead.exists()) {
                        org.apache.commons.compress.archivers.sevenz.SevenZFile.builder().setFile(fileToRead).get().use { sevenZFile ->
                            var entry = sevenZFile.nextEntry
                            while (entry != null && result == null) {
                                if (!entry.isDirectory && !entry.name.startsWith("__MACOSX") && !entry.name.startsWith(".")) {
                                    val entryName = File(entry.name).name
                                    val innerExt = entryName.substringAfterLast('.', "").lowercase()
                                    val isColor = entryName.contains("color", true) || entryName.contains("[c]", true)
                                    result = ZipRomInfo(entryName, innerExt, isColor)
                                }
                                entry = sevenZFile.nextEntry
                            }
                        }
                    }
                } finally {
                    tempFile?.delete()
                }
            }
            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun isGameBoyRomBytes(bytes: ByteArray): Boolean {
        return bytes.size >= 0x144
    }

    fun resolveUriToFile(uri: Uri): File? {
        return try {
            if (uri.scheme == "file") {
                uri.path?.let { File(it) }
            } else {
                var decoded = uri.toString()
                repeat(2) { decoded = try { Uri.decode(decoded) } catch (_: Exception) { decoded } }
                when {
                    decoded.contains("/storage/") -> {
                        val path = "/storage/" + decoded.substringAfter("/storage/").substringBefore('?')
                        val f = File(path)
                        if (f.exists()) return f
                    }
                    decoded.contains("primary:") -> {
                        val sub = decoded.substringAfterLast("primary:").substringBefore('?')
                        val f = File("/storage/emulated/0/$sub")
                        if (f.exists()) return f
                    }
                    decoded.contains(":") -> {
                        val docSegment = decoded.substringAfter("/document/", "").substringBefore('?')
                            .ifEmpty { decoded.substringAfter("/tree/", "").substringBefore('?') }
                        val vol = docSegment.substringBefore(":", "")
                        val sub = docSegment.substringAfter(":", "")
                        if (vol.isNotBlank() && sub.isNotBlank() && vol != "primary") {
                            val f = File("/storage/$vol/$sub")
                            if (f.exists()) return f
                        }
                    }
                }
                BoxartManager.resolveDirectoryFromUri(uri)?.let { parentDir ->
                    if (parentDir.isFile && parentDir.exists()) return parentDir
                    val fastName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
                    if (!fastName.isNullOrBlank()) {
                        val directFile = File(parentDir, fastName)
                        if (directFile.exists()) return directFile
                    }
                    val doc = try { DocumentFile.fromSingleUri(context, resolvePermittedSafUri(uri)) } catch (_: Exception) { null }
                    val fileName = try { doc?.name } catch (_: Exception) { null }
                    if (!fileName.isNullOrBlank()) {
                        val directFile = File(parentDir, fileName)
                        if (directFile.exists()) return directFile
                    }
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
