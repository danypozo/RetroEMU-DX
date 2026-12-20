package com.example

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * EmulationStation gamelist repository.
 */
class GamelistRepository {

    /**
     * Sincronización automática de lista de ROMs escaneadas (desde SAF o File) con gamelist.xml.
     * Crea o actualiza automáticamente el archivo si hay ROMs presentes, sin crear carpetas fantasmas.
     */
    suspend fun syncRomsListToGamelist(
        context: Context,
        systemId: String,
        systemUri: Uri?,
        systemDir: File?,
        roms: List<RomItem>,
        forceOverwrite: Boolean = false
    ): List<GameEntry> = withContext(Dispatchers.IO) {
        if (roms.isEmpty()) {
            if (forceOverwrite) {
                try {
                    val resolvedUri = systemUri ?: SystemPathResolver.getRomDirectoryUri(context, systemId)
                    val resolvedDir = systemDir
                        ?: resolvedUri?.let { try { BoxartManager.resolveDirectoryFromUri(it) } catch (_: Exception) { null } }
                        ?: SystemPathResolver.getRomDirectory(context, systemId, autoCreate = false)
                    if (resolvedDir != null && resolvedDir.exists()) {
                        val staleXml = File(resolvedDir, GAMELIST_FILENAME)
                        if (staleXml.exists()) staleXml.delete()
                    }
                    if (resolvedUri != null && resolvedUri.scheme == "content") {
                        SafFastHelper.findChildByName(context, resolvedUri, GAMELIST_FILENAME, ignoreCase = true)?.let {
                            DocumentFile.fromSingleUri(context, it.uri)?.delete()
                        }
                    }
                } catch (_: Exception) {}
            }
            return@withContext emptyList()
        }
        try {
            var existingGames: List<GameEntry> = emptyList()

            val resolvedUri = systemUri ?: SystemPathResolver.getRomDirectoryUri(context, systemId)
            val resolvedDir = systemDir
                ?: resolvedUri?.let { try { BoxartManager.resolveDirectoryFromUri(it) } catch (_: Exception) { null } }
                ?: SystemPathResolver.getRomDirectory(context, systemId, autoCreate = false)

            // 1. Intentar cargar gamelist.xml físico si existe
            val gamelistFile = if (resolvedDir != null && resolvedDir.exists()) File(resolvedDir, GAMELIST_FILENAME) else null
            if (gamelistFile != null && gamelistFile.exists() && gamelistFile.length() > 0) {
                existingGames = GamelistXmlParser.parse(gamelistFile)
            }

            // 2. Si no hay físico, intentar cargar via SAF
            var safXmlUri: Uri? = null
            if (existingGames.isEmpty() && resolvedUri != null && resolvedUri.scheme == "content") {
                try {
                    val xmlChild = SafFastHelper.findChildByName(context, resolvedUri, GAMELIST_FILENAME, ignoreCase = true)
                    if (xmlChild != null && !xmlChild.isDirectory && xmlChild.sizeBytes != 0L) {
                        safXmlUri = xmlChild.uri
                        context.contentResolver.openInputStream(xmlChild.uri)?.use { stream ->
                            existingGames = GamelistXmlParser.parse(stream)
                        }
                    }
                } catch (e: Exception) {
                    Log.w("GamelistRepository", "Error leyendo gamelist SAF para $systemId: ${e.message}")
                }
            }

            val existingMap = existingGames.associateBy { normalizePath(it.path) }
            val existingByFolder = HashMap<String, GameEntry>(existingGames.size * 2)
            val existingBySimpleSameFolder = HashMap<String, GameEntry>(existingGames.size * 2)
            val existingByStemSameFolder = HashMap<String, GameEntry>(existingGames.size * 2)
            val existingByEntryNameSameFolder = HashMap<String, GameEntry>(existingGames.size * 2)
            val existingByEntryStemNoFolder = HashMap<String, GameEntry>(existingGames.size * 2)
            for (entry in existingGames) {
                val entryNorm = normalizePath(entry.path)
                val entrySimple = File(entry.path).name.lowercase()
                val entryStem = File(entry.path).nameWithoutExtension.lowercase()
                val entryFolder = if (entryNorm.contains('/')) entryNorm.substringBefore('/') else ""
                if (entryFolder.isNotBlank()) {
                    existingByFolder.putIfAbsent(entryFolder, entry)
                }
                existingBySimpleSameFolder.putIfAbsent("$entryFolder\u0000$entrySimple", entry)
                if (entryStem.isNotBlank()) {
                    existingByStemSameFolder.putIfAbsent("$entryFolder\u0000$entryStem", entry)
                    existingByEntryStemNoFolder.putIfAbsent(entryStem, entry)
                }
                val entryNameLower = entry.name.trim().lowercase()
                if (entryNameLower.isNotBlank()) {
                    existingByEntryNameSameFolder.putIfAbsent("$entryFolder\u0000$entryNameLower", entry)
                }
            }
            val sysLower = systemId.lowercase().trim()
            val isArcade = SystemPathResolver.isArcadeSystem(systemId) || sysLower in setOf("arcade", "mame", "fba", "neogeo", "neogeocd", "neocd", "cps1", "cps2", "cps3", "naomi", "naomi2", "atomiswave", "triforce")
            val updatedGames = mutableListOf<GameEntry>()

            val biosFileNames = setOf(
                "neogeo.zip", "neocd.zip", "neocdz.zip", "neocd.bin", "uni-bioscd.rom",
                "neocd_z.rom", "neocd_f.rom", "neocd_t.rom", "top-sp1.bin", "front-sp1.bin", "000-lo.lo",
                "naomi.zip", "naomi2.zip", "awbios.zip", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip"
            )
            if (resolvedDir != null && resolvedDir.exists()) {
                for (sub in listOf("images", "marquees", "videos", "bezels", "text")) {
                    val subDir = File(resolvedDir, sub)
                    if (subDir.exists() && subDir.isDirectory) {
                        subDir.listFiles()?.forEach { f ->
                            if (f.isFile && BoxartManager.isGenericLauncherFileName(f.nameWithoutExtension.removeSuffix("_es").removeSuffix("_en"))) {
                                try { f.delete() } catch (_: Exception) {}
                            }
                        }
                    }
                }
            }
            val mediaIndex = if (resolvedDir != null && resolvedDir.exists()) MediaDirIndex(resolvedDir) else null

            for (rom in roms) {
                val romSimpleName = File(rom.fileName).name
                if (romSimpleName.lowercase() in biosFileNames) continue
                val romExtLower = rom.extension.lowercase().trimStart('.').ifBlank { romSimpleName.substringAfterLast('.', "").lowercase() }
                if (sysLower == "neogeo" && romExtLower !in setOf("zip", "7z", "neo")) continue
                if ((sysLower == "neogeocd" || sysLower == "neocd") && romExtLower !in setOf("chd", "cue", "ccd", "iso")) continue
                if (sysLower == "psp" && romExtLower !in setOf("iso", "cso", "chd", "pbp", "zip", "7z")) continue
                val relPath = if (rom.fileName.startsWith("./")) rom.fileName else "./${rom.fileName}"
                val normRel = normalizePath(relPath)
                val cleanRel = rom.fileName.replace('\\', '/').trimStart('.').trimStart('/')
                val romFolderPart = if (cleanRel.contains('/')) cleanRel.substringBefore('/') else ""
                val romFolderNorm = romFolderPart.lowercase()
                val isGeneric = BoxartManager.isGenericLauncherFileName(romSimpleName)
                val rawStem = BoxartManager.resolveRomMediaStem(rom.fileName, rom.internalTitle)
                val lookupName = if (isGeneric && romFolderPart.isNotBlank()) romFolderPart else romSimpleName
                val neoGeoMeta = if (isArcade) {
                    ArcadeNameDictionary.getGameMetadata(lookupName)
                        ?: ArcadeNameDictionary.getGameMetadata(rawStem)
                        ?: ArcadeNameDictionary.getGameMetadata(rom.fileName)
                } else null
                val canonicalArcadeTitle = if (isArcade) {
                    ArcadeNameDictionary.getCanonicalTitle(lookupName) ?: neoGeoMeta?.title
                } else null
                val shortArcadeNames = if (isArcade) ArcadeNameDictionary.resolveReverseShortNames(lookupName) else emptyList()
                val safeInternalTitle = rom.internalTitle.takeIf {
                    it.isNotBlank() && !it.equals(rawStem, ignoreCase = true) && !BoxartManager.isGenericLauncherFileName(it) &&
                        !(romFolderPart.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(romFolderPart, it))
                }
                val extraStems = shortArcadeNames + listOfNotNull(canonicalArcadeTitle, safeInternalTitle, romFolderPart.takeIf { it.isNotBlank() && !it.equals(rawStem, ignoreCase = true) })

                val resolvedMedia = if (resolvedDir != null && resolvedDir.exists()) {
                    resolveStrictMedia(mediaIndex, resolvedDir, rawStem, extraStems)
                } else {
                    ResolvedMedia(
                        image = "./images/$rawStem.png",
                        bezel = "",
                        video = "./videos/$rawStem.mp4",
                        marquee = "./marquees/$rawStem.png"
                    )
                }

                val rawExistingEntry = existingMap[normRel]
                    ?: existingMap[normalizePath(rom.fileName)]
                    ?: (if (!isGeneric && romFolderNorm.isBlank()) {
                        existingMap[normalizePath(romSimpleName)] ?: existingMap[normalizePath("./$romSimpleName")]
                    } else null)
                    ?: (if (romFolderNorm.isNotBlank()) {
                        existingByFolder[romFolderNorm]
                            ?: existingMap[romFolderNorm]
                            ?: (if (!isGeneric) existingByEntryStemNoFolder[romFolderNorm] else null)
                    } else null)
                    ?: (if (!isGeneric) {
                        existingBySimpleSameFolder["$romFolderNorm\u0000${romSimpleName.lowercase()}"]
                            ?: existingByStemSameFolder["$romFolderNorm\u0000${rawStem.lowercase()}"]
                    } else null)
                    ?: (if (canonicalArcadeTitle != null) existingByEntryNameSameFolder["$romFolderNorm\u0000${canonicalArcadeTitle.lowercase()}"] else null)
                    ?: (if (safeInternalTitle != null) existingByEntryNameSameFolder["$romFolderNorm\u0000${safeInternalTitle.lowercase()}"] else null)

                val existingEntry = rawExistingEntry?.takeIf { entry ->
                    !(romFolderPart.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(romFolderPart, entry.name))
                }

                if (existingEntry != null) {
                    val cleanExisting = if (isArcade) {
                        canonicalArcadeTitle
                            ?: neoGeoMeta?.title
                            ?: if (existingEntry.name.isBlank() || BoxartManager.isGenericLauncherFileName(existingEntry.name) || existingEntry.name.equals(rawStem, ignoreCase = true) || existingEntry.name.equals(romSimpleName, ignoreCase = true) || existingEntry.name.contains("_")) {
                                ArcadeNameDictionary.resolveName(lookupName, isArcade)
                            } else {
                                existingEntry.name
                            }
                    } else {
                        existingEntry.name.trim().takeIf { it.isNotBlank() && !BoxartManager.isGenericLauncherFileName(it) }
                            ?: safeInternalTitle
                            ?: (if (romFolderPart.isNotBlank()) ArcadeNameDictionary.cleanConsoleRomTitle(romFolderPart).ifBlank { romFolderPart } else null)
                            ?: ArcadeNameDictionary.resolveName(lookupName, false)
                    }
                    val cleanImage = if (existingEntry.image.contains("bezel", ignoreCase = true) || existingEntry.image.contains("overlay", ignoreCase = true) || BoxartManager.isGenericLauncherFileName(File(existingEntry.image).nameWithoutExtension)) {
                        resolvedMedia.image
                    } else {
                        existingEntry.image.ifBlank { resolvedMedia.image }
                    }
                    val cleanVideo = if (BoxartManager.isGenericLauncherFileName(File(existingEntry.video).nameWithoutExtension)) {
                        resolvedMedia.video
                    } else {
                        existingEntry.video.ifBlank { resolvedMedia.video }
                    }
                    val cleanMarquee = if (BoxartManager.isGenericLauncherFileName(File(existingEntry.marquee).nameWithoutExtension)) {
                        resolvedMedia.marquee
                    } else {
                        existingEntry.marquee.ifBlank { resolvedMedia.marquee }
                    }
                    val cleanBezel = if (existingEntry.bezel.isNotBlank() && !BoxartManager.isGenericLauncherFileName(File(existingEntry.bezel).nameWithoutExtension)) {
                        existingEntry.bezel
                    } else {
                        resolvedMedia.bezel.ifBlank {
                            if (existingEntry.image.contains("bezel", ignoreCase = true)) existingEntry.image else ""
                        }
                    }
                    val updated = existingEntry.copy(
                        path = relPath,
                        name = cleanExisting,
                        desc = if (isArcade) NeoGeoDatabase.sanitizeDescriptionToSpanish(existingEntry.desc, neoGeoMeta) else existingEntry.desc,
                        image = cleanImage,
                        video = cleanVideo,
                        marquee = cleanMarquee,
                        bezel = cleanBezel,
                        releaseDate = existingEntry.releaseDate.ifBlank { neoGeoMeta?.releaseDate ?: "" },
                        developer = existingEntry.developer.ifBlank { neoGeoMeta?.developer ?: "" },
                        publisher = existingEntry.publisher.ifBlank { neoGeoMeta?.publisher ?: "" },
                        genre = if (isArcade) NeoGeoDatabase.sanitizeGenreToSpanish(existingEntry.genre, neoGeoMeta) else existingEntry.genre,
                        players = existingEntry.players.ifBlank { neoGeoMeta?.players ?: "" }
                    )
                    BoxartManager.registerGamelistMetadata(resolvedDir, systemId, rom, updated)
                    updatedGames.add(updated)
                } else {
                    val resolvedTitle = canonicalArcadeTitle
                        ?: neoGeoMeta?.title
                        ?: safeInternalTitle
                        ?: (if (romFolderPart.isNotBlank()) ArcadeNameDictionary.cleanConsoleRomTitle(romFolderPart).ifBlank { romFolderPart } else null)
                        ?: ArcadeNameDictionary.resolveName(lookupName, isArcade)
                    val newEntry = GameEntry(
                        path = relPath,
                        name = resolvedTitle,
                        desc = neoGeoMeta?.desc ?: "",
                        image = resolvedMedia.image,
                        video = resolvedMedia.video,
                        marquee = resolvedMedia.marquee,
                        bezel = resolvedMedia.bezel,
                        releaseDate = neoGeoMeta?.releaseDate ?: "",
                        developer = neoGeoMeta?.developer ?: "",
                        publisher = neoGeoMeta?.publisher ?: "",
                        genre = neoGeoMeta?.genre ?: "",
                        players = neoGeoMeta?.players ?: ""
                    )
                    BoxartManager.registerGamelistMetadata(resolvedDir, systemId, rom, newEntry)
                    updatedGames.add(newEntry)
                }
            }

            val gamelistFileExists = (gamelistFile != null && gamelistFile.exists() && gamelistFile.length() > 20L) || safXmlUri != null
            val hadEnglishDesc = existingGames.any { NeoGeoDatabase.isEnglishDescription(it.desc) }
            val needDiskWrite = forceOverwrite || !gamelistFileExists || existingGames.isEmpty() || updatedGames.size != existingGames.size || updatedGames != existingGames || hadEnglishDesc
            if (needDiskWrite && updatedGames.isNotEmpty()) {
                GamelistXmlWriter.writeWithUri(
                    context = context,
                    systemId = systemId,
                    systemUri = resolvedUri ?: systemUri,
                    systemDir = resolvedDir ?: systemDir,
                    games = updatedGames
                )
            } else {
                Log.d("GamelistRepository", "gamelist.xml ya existe para $systemId (${existingGames.size} juegos). Cargado directamente en memoria sin regrabar.")
            }
            updatedGames
        } catch (e: Exception) {
            Log.e("GamelistRepository", "Error sincronizando ROMs a gamelist para $systemId: ${e.message}", e)
            emptyList()
        }
    }

    private fun normalizePath(rawPath: String): String {
        return rawPath.replace('\\', '/')
            .trimStart('.')
            .trimStart('/')
            .lowercase()
    }

    class MediaDirIndex(val systemDir: File) {
        private val cache = mutableMapOf<String, Map<String, String>>()

        fun find(subdirs: List<String>, stems: List<String>, validExts: List<String>, isImage: Boolean = false): String? {
            for (sub in subdirs) {
                val fileMap = cache.getOrPut(sub) {
                    val dir = File(systemDir, sub)
                    if (!dir.exists() || !dir.isDirectory) {
                        emptyMap()
                    } else {
                        val map = mutableMapOf<String, String>()
                        val files = dir.list() ?: emptyArray()
                        for (fname in files) {
                            val dotIdx = fname.lastIndexOf('.')
                            if (dotIdx > 0) {
                                val stem = fname.substring(0, dotIdx).lowercase().trim()
                                map[stem] = fname
                            }
                        }
                        map
                    }
                }
                if (fileMap.isEmpty()) continue

                for (st in stems) {
                    val stLower = st.lowercase().trim()
                    val candidateName = fileMap[stLower]
                    if (candidateName != null) {
                        val ext = candidateName.substringAfterLast('.', "").lowercase()
                        val isValidExt = validExts.any { it.trimStart('.').equals(ext, ignoreCase = true) }
                        if (isValidExt) {
                            if (isImage) {
                                if (!candidateName.contains("bezel", ignoreCase = true) && !candidateName.contains("overlay", ignoreCase = true)) {
                                    return "./$sub/$candidateName"
                                }
                            } else {
                                return "./$sub/$candidateName"
                            }
                        }
                    }
                }
            }
            return null
        }
    }

    private fun resolveStrictMedia(
        mediaIndex: MediaDirIndex?,
        systemDir: File,
        exactBaseName: String,
        extraStems: List<String> = emptyList()
    ): ResolvedMedia {
        val index = mediaIndex ?: MediaDirIndex(systemDir)
        val stems = (listOf(exactBaseName) + extraStems).filter { it.isNotBlank() }.distinct()
        val imageExts = listOf("png", "jpg", "jpeg", "webp")
        val videoExts = listOf("mp4", "mkv", "webm", "avi")

        val imageSubdirs = listOf("images", "covers", "boxart", "miximages", "media/images", "media/covers")
        val foundImage = index.find(imageSubdirs, stems, imageExts, isImage = true) ?: "./images/$exactBaseName.png"

        val marqueeSubdirs = listOf("marquees", "marquee", "wheels", "wheel", "media/marquees", "media/wheels")
        val foundMarquee = index.find(marqueeSubdirs, stems, imageExts) ?: "./marquees/$exactBaseName.png"

        val bezelSubdirs = listOf("bezels", "bezel", "media/bezels")
        val foundBezel = index.find(bezelSubdirs, stems, imageExts) ?: ""

        val videoSubdirs = listOf("videos", "video", "media/videos")
        val foundVideo = index.find(videoSubdirs, stems, videoExts) ?: "./videos/$exactBaseName.mp4"

        return ResolvedMedia(
            image = foundImage,
            bezel = foundBezel,
            video = foundVideo,
            marquee = foundMarquee
        )
    }

    private data class ResolvedMedia(
        val image: String = "",
        val bezel: String = "",
        val video: String = "",
        val marquee: String = ""
    )

    companion object {
        const val GAMELIST_APP_SIGNATURE = "RetroEMU"
        const val GAMELIST_FILENAME = "gamelist.xml"

        val DEFAULT_EXTENSIONS = setOf(
            "zip", "7z", "sfc", "smc", "bs", "st", "nes", "gba", "gbc", "gb", "md", "gen",
            "smd", "sgd", "68k", "32x", "sms", "gg", "pce", "sgx", "ws", "wsc", "ngp", "ngpc", "iso", "cue", "ccd", "toc", "mdf", "mds", "chd", "cdi", "gdi", "bin", "pbp", "m3u", "img",
            "a26", "a52", "a78", "lnx", "lyx", "rom", "o", "z64", "n64", "v64", "nds", "ds", "dsi", "ids", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf", "neo", "lst", "dat",
            "rvz", "gcz", "ciso", "gcm", "wbfs", "wad", "wia", "dol", "elf", "gchd"
        )
    }
}
