package com.example

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StorageReport(
    val totalMediaSizeBytes: Long = 0L,
    val boxartSizeBytes: Long = 0L,
    val wheelSizeBytes: Long = 0L,
    val bezelSizeBytes: Long = 0L,
    val videoSizeBytes: Long = 0L,
    val cacheTempSizeBytes: Long = 0L,
    val orphanedFileCount: Int = 0,
    val orphanedSizeBytes: Long = 0L
) {
    val cachedCoversCount: Int get() = (boxartSizeBytes / 150000L).toInt().coerceAtLeast(0)
    val formattedCoversSize: String get() = StorageCleanupManager.formatBytes(boxartSizeBytes)
    val orphanedCoversCount: Int get() = orphanedFileCount
    val formattedTempSize: String get() = StorageCleanupManager.formatBytes(cacheTempSizeBytes)
    val totalPurgableBytes: Long get() = cacheTempSizeBytes + orphanedSizeBytes
    val formattedTotalPurgable: String get() = StorageCleanupManager.formatBytes(totalPurgableBytes)
}

data class StorageCleanupResult(
    val purgedFileCount: Int = 0,
    val purgedSizeBytes: Long = 0L
) {
    val formattedPurgedSize: String get() = StorageCleanupManager.formatBytes(purgedSizeBytes)
}

object StorageCleanupManager {

    private val protectedSystemStems: Set<String> by lazy {
        buildSet {
            addAll(BoxartManager.getAllSupportedSystemTags().map { it.lowercase() })
            addAll(
                listOf(
                    "\$game\$", "default", "system", "ruedadesistemas", "gamecubehd",
                    "gb", "gbc", "gba", "nes", "snes", "n64", "gc", "gchd", "wii", "nds", "n3ds", "3ds",
                    "psx", "ps1", "psp", "md", "megadrive", "genesis", "sms", "mastersystem", "sg1000",
                    "gg", "gamegear", "32x", "sega32x", "segacd", "saturn", "dreamcast", "dc", "triforce",
                    "pce", "pcengine", "pcenginecd", "pcecd", "sgx", "supergrafx",
                    "ngp", "ngpc", "ws", "wsc", "wswan", "wswanc",
                    "atari2600", "atari5200", "atari7800", "lynx", "atarilynx",
                    "cps1", "cps2", "cps3", "neogeo", "neogeocd", "neocd", "naomi", "naomi2", "atomiswave",
                    "snes_msu1", "satellaview", "sufami", "megadrive_msu"
                )
            )
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 MB"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format("%.2f GB", mb / 1024.0)
        } else {
            String.format("%.1f MB", mb)
        }
    }

    fun getAllRomsFromState(state: EmulatorState): List<RomItem> {
        return state.romList + state.nesRomList + state.snesRomList + state.snesMsu1RomList + state.satellaviewRomList + state.sufamiRomList + state.gbaRomList +
                state.gbRomList + state.gbcRomList + state.segaGenesisRomList + state.megadriveMsuRomList +
                state.segaSg1000RomList + state.segaMasterSystemRomList +
                state.segaGameGearRomList + state.sega32xRomList + state.pceRomList + state.pceCdRomList + state.sgxRomList +
                state.ngpRomList + state.ngpcRomList + state.wsRomList + state.wscRomList +
                state.atari2600RomList + state.atari5200RomList + state.atari7800RomList +
                state.atariLynxRomList + state.cps1RomList + state.cps2RomList + state.cps3RomList +
                state.n64RomList + state.psxRomList + state.saturnRomList + state.dreamcastRomList + state.segacdRomList +
                state.ndsRomList + state.neoGeoRomList + state.neoGeoCdRomList + state.naomiRomList + state.naomi2RomList +
                state.atomiswaveRomList + state.gcRomList + state.gchdRomList + state.triforceRomList + state.wiiRomList +
                state.n3dsRomList + state.pspRomList
    }

    suspend fun analyzeStorageUsage(context: Context, state: EmulatorState): StorageReport =
        analyzeStorageUsage(context, getAllRomsFromState(state))

    suspend fun performStorageCleanup(context: Context, state: EmulatorState): StorageCleanupResult {
        val (count, bytes) = performStorageCleanup(context, getAllRomsFromState(state))
        return StorageCleanupResult(count, bytes)
    }

    suspend fun analyzeStorageUsage(context: Context, installedRoms: List<RomItem>): StorageReport = withContext(Dispatchers.IO) {
        val activeStemSet = mutableSetOf<String>()
        for (rom in installedRoms) {
            val rawName = File(rom.fileName.removePrefix("./")).name
            val rawStem = File(rawName).nameWithoutExtension.lowercase().trim()
            val cleanStem = BoxartManager.cleanTitle(rawName).lowercase().trim()
            val deepStem = BoxartManager.deepCleanTitle(rawName).lowercase().trim()
            val internalTitle = rom.internalTitle.lowercase().trim()

            if (rawStem.isNotBlank()) activeStemSet.add(rawStem)
            if (cleanStem.isNotBlank()) activeStemSet.add(cleanStem)
            if (deepStem.isNotBlank()) activeStemSet.add(deepStem)
            if (internalTitle.isNotBlank()) activeStemSet.add(internalTitle)
        }

        var totalMedia = 0L
        var boxartSize = 0L
        var wheelSize = 0L
        var bezelSize = 0L
        var videoSize = 0L
        var cacheTempSize = 0L
        var orphanedCount = 0
        var orphanedSize = 0L

        val mediaDirsToScan = mutableListOf<File>()

        // 1. App sandbox directories
        val baseDirs = listOfNotNull(
            context.filesDir,
            context.getExternalFilesDir(null),
            context.cacheDir,
            context.externalCacheDir
        )

        for (b in baseDirs) {
            val subFolders = listOf(
                "boxart", "bezels", "videos", "downloaded_media"
            )
            for (sub in subFolders) {
                mediaDirsToScan.add(File(b, sub))
            }
        }

        // 2. ROM folders media subdirectories
        for (sysTag in BoxartManager.getAllSupportedSystemTags()) {
            val sysDir = BoxartManager.getSystemRomDirectory(context, sysTag)
            val subFolders = listOf(
                "images", "covers", "boxart", "miximages",
                "wheels", "marquees", "logos",
                "bezels", "bezel", "overlays",
                "videos", "video", "text", "media"
            )
            for (sub in subFolders) {
                mediaDirsToScan.add(File(sysDir, sub))
            }
        }

        val scannedFiles = mutableSetOf<String>()

        for (dir in mediaDirsToScan.distinct()) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (f in files) {
                if (f.isDirectory) {
                    val subFiles = f.listFiles() ?: continue
                    for (sf in subFiles) {
                        if (sf.isFile && scannedFiles.add(sf.canonicalPath)) {
                            val len = sf.length()
                            totalMedia += len
                            categorizeAndCheckOrphan(sf, len, activeStemSet,
                                onBoxart = { boxartSize += len },
                                onWheel = { wheelSize += len },
                                onBezel = { bezelSize += len },
                                onVideo = { videoSize += len },
                                onOrphan = { orphanedCount++; orphanedSize += len }
                            )
                        }
                    }
                } else if (f.isFile && scannedFiles.add(f.canonicalPath)) {
                    val len = f.length()
                    totalMedia += len
                    categorizeAndCheckOrphan(f, len, activeStemSet,
                        onBoxart = { boxartSize += len },
                        onWheel = { wheelSize += len },
                        onBezel = { bezelSize += len },
                        onVideo = { videoSize += len },
                        onOrphan = { orphanedCount++; orphanedSize += len }
                    )
                }
            }
        }

        // 3. Cache & Temp Files Size
        val cacheDirs = listOfNotNull(context.cacheDir, context.externalCacheDir)
        for (c in cacheDirs) {
            val files = c.listFiles() ?: continue
            for (f in files) {
                if (f.isFile) {
                    val len = f.length()
                    cacheTempSize += len
                }
            }
        }

        StorageReport(
            totalMediaSizeBytes = totalMedia,
            boxartSizeBytes = boxartSize,
            wheelSizeBytes = wheelSize,
            bezelSizeBytes = bezelSize,
            videoSizeBytes = videoSize,
            cacheTempSizeBytes = cacheTempSize,
            orphanedFileCount = orphanedCount,
            orphanedSizeBytes = orphanedSize
        )
    }

    private fun categorizeAndCheckOrphan(
        file: File,
        size: Long,
        activeStems: Set<String>,
        onBoxart: () -> Unit,
        onWheel: () -> Unit,
        onBezel: () -> Unit,
        onVideo: () -> Unit,
        onOrphan: () -> Unit
    ) {
        val pathLower = file.absolutePath.lowercase().replace('\\', '/')
        val nameLower = file.name.lowercase()
        val stemLower = file.nameWithoutExtension.lowercase()
        val deepStem = BoxartManager.deepCleanTitle(stemLower).lowercase()

        val isVideo = nameLower.endsWith(".mp4") || nameLower.endsWith(".mkv") || nameLower.endsWith(".webm") || pathLower.contains("/video")
        val isBezel = pathLower.contains("/bezel") || pathLower.contains("/overlay") || nameLower.contains("bezel") || nameLower.contains("overlay")
        val isWheel = pathLower.contains("/wheel") || pathLower.contains("/marquee") || pathLower.contains("/logo") || nameLower.contains("wheel") || nameLower.contains("marquee")

        when {
            isVideo -> onVideo()
            isBezel -> onBezel()
            isWheel -> onWheel()
            else -> onBoxart()
        }

        // Check if file is system default or belongs to an active installed ROM
        val isSystemDefault = stemLower in protectedSystemStems ||
            nameLower.contains("\$game\$")
        val matchesActiveRom = isSystemDefault || activeStems.any { active ->
            stemLower == active ||
            deepStem == active ||
            stemLower.contains(active) ||
            active.contains(stemLower) ||
            (deepStem.length >= 4 && active.contains(deepStem))
        }

        if (!matchesActiveRom) {
            onOrphan()
        }
    }

    suspend fun performStorageCleanup(context: Context, installedRoms: List<RomItem>): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val activeStemSet = mutableSetOf<String>()
        for (rom in installedRoms) {
            val rawName = File(rom.fileName.removePrefix("./")).name
            val rawStem = File(rawName).nameWithoutExtension.lowercase().trim()
            val cleanStem = BoxartManager.cleanTitle(rawName).lowercase().trim()
            val deepStem = BoxartManager.deepCleanTitle(rawName).lowercase().trim()

            if (rawStem.isNotBlank()) activeStemSet.add(rawStem)
            if (cleanStem.isNotBlank()) activeStemSet.add(cleanStem)
            if (deepStem.isNotBlank()) activeStemSet.add(deepStem)
        }

        var deletedCount = 0
        var freedBytes = 0L

        // 1. Clear Cache & Temp ZIP Extracts
        val cacheDirs = listOfNotNull(context.cacheDir, context.externalCacheDir)
        for (c in cacheDirs) {
            val files = c.listFiles() ?: continue
            for (f in files) {
                if (f.isFile && (f.name.startsWith("temp_") || f.name.endsWith(".tmp") || f.name.contains("zip") || f.name.contains("extract"))) {
                    val len = f.length()
                    if (f.delete()) {
                        deletedCount++
                        freedBytes += len
                    }
                }
            }
        }

        // 2. Clear Orphaned Media Files
        val mediaDirsToScan = mutableListOf<File>()
        val baseDirs = listOfNotNull(context.filesDir, context.getExternalFilesDir(null))
        for (b in baseDirs) {
            val subFolders = listOf(
                "boxart", "bezels", "videos", "downloaded_media"
            )
            for (sub in subFolders) mediaDirsToScan.add(File(b, sub))
        }

        for (dir in mediaDirsToScan.distinct()) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (f in files) {
                if (f.isFile) {
                    val stemLower = f.nameWithoutExtension.lowercase()
                    val deepStem = BoxartManager.deepCleanTitle(stemLower).lowercase()
                    val isSystemDefault = stemLower in protectedSystemStems ||
                        f.name.lowercase().contains("\$game\$")
                    val matchesRom = isSystemDefault || activeStemSet.any { active ->
                        stemLower == active || deepStem == active || stemLower.contains(active) || active.contains(stemLower)
                    }

                    if (!matchesRom) {
                        val len = f.length()
                        if (f.delete()) {
                            deletedCount++
                            freedBytes += len
                        }
                    }
                }
            }
        }

        BoxartManager.clearLocalMediaCaches()
        Pair(deletedCount, freedBytes)
    }
}
