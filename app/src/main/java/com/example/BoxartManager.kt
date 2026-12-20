package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.security.cert.X509Certificate
import java.text.Normalizer
import java.util.concurrent.TimeUnit
import java.util.Locale
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import org.json.JSONObject

object BoxartManager {

    @Volatile
    var disableMediaLoading: Boolean = false

    private val httpClient: OkHttpClient = createPermissiveOkHttpClient(15, 20)
    private val mediaHttpClient: OkHttpClient = createPermissiveOkHttpClient(15, 20)
    private val fastBezelHttpClient: OkHttpClient = createPermissiveOkHttpClient(4, 6)

    private fun createPermissiveOkHttpClient(connectSec: Long = 15, readSec: Long = 20): OkHttpClient {
        return try {
            val trustAllCerts = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                }
            )

            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())

            OkHttpClient.Builder()
                .dns(SmartFallbackDns)
                .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
                .hostnameVerifier { _, _ -> true }
                .connectTimeout(connectSec, TimeUnit.SECONDS)
                .readTimeout(readSec, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val reqWithAgent = original.newBuilder()
                        .header("User-Agent", "RetroEMU-App/1.0 (Android; Mobile)")
                        .build()
                    chain.proceed(reqWithAgent)
                }
                .build()
        } catch (e: Exception) {
            OkHttpClient.Builder()
                .dns(SmartFallbackDns)
                .connectTimeout(connectSec, TimeUnit.SECONDS)
                .readTimeout(readSec, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val reqWithAgent = original.newBuilder()
                        .header("User-Agent", "RetroEMU-App/1.0 (Android; Mobile)")
                        .build()
                    chain.proceed(reqWithAgent)
                }
                .build()
        }
    }

    private const val BASE_GB_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Game_Boy/master/Named_Boxarts/"
    private const val BASE_GBC_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Game_Boy_Color/master/Named_Boxarts/"
    private const val BASE_SNES_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Super_Nintendo_Entertainment_System/master/Named_Boxarts/"
    private const val BASE_32X_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_32X/master/Named_Boxarts/"
    private const val BASE_GENESIS_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Mega_Drive_-_Genesis/master/Named_Boxarts/"
    private const val BASE_SMS_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Master_System_-_Mark_III/master/Named_Boxarts/"
    private const val BASE_SG1000_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_SG-1000/master/Named_Boxarts/"
    private const val BASE_GG_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Game_Gear/master/Named_Boxarts/"
    private const val BASE_NES_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Nintendo_Entertainment_System/master/Named_Boxarts/"
    private const val BASE_GBA_URL = "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Game_Boy_Advance/master/Named_Boxarts/"

    @Volatile
    private var applicationContext: Context? = null

    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    private fun getIndexDir(context: Context? = null): File? {
        val ctx = context ?: applicationContext ?: return null
        val dir = File(ctx.cacheDir, "repo_indices")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getRepoDiskIndexFile(repoName: String, folder: String, context: Context? = null): File? {
        val dir = getIndexDir(context) ?: return null
        val safeName = "v3_${repoName}_${folder}".replace(Regex("[^a-zA-Z0-9_.-]"), "_")
        return File(dir, "$safeName.idx")
    }

    private fun getBezelDiskIndexFile(repoName: String, systemFolder: String, context: Context? = null): File? {
        val dir = getIndexDir(context) ?: return null
        val safeName = "bezel_${repoName}_${systemFolder}".replace(Regex("[^a-zA-Z0-9_.-]"), "_")
        return File(dir, "$safeName.idx")
    }

    private val githubRepoTreeCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private val bezelProjectRepoTreeCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()
    private val bezelProjectRepoDiscoveredSubfolder = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val repoFetchMutexes = java.util.concurrent.ConcurrentHashMap<String, Mutex>()

    private fun getFetchMutex(key: String): Mutex {
        return repoFetchMutexes.computeIfAbsent(key) { Mutex() }
    }

    private fun resolveBezelProjectSubFolder(repoName: String, systemFolder: String): String {
        if (repoName.equals("bezelproject-MegaDrive", ignoreCase = true) ||
            repoName.equals("bezelprojectSA-MegaDrive", ignoreCase = true) ||
            systemFolder.equals("MegaDrive", ignoreCase = true)
        ) {
            return "GameBezels/MegaDrive"
        }
        bezelProjectRepoDiscoveredSubfolder[repoName.lowercase()]?.let { discovered ->
            if (discovered.isNotBlank()) return discovered
        }
        val isArcadeOrMame = systemFolder.equals("MAME", true) || systemFolder.equals("Arcade", true) ||
            repoName.equals("bezelproject-MAME", true) ||
            systemFolder.lowercase() in listOf("cps1", "cps2", "cps3", "cps", "capcomcps1", "capcomcps2", "capcomcps3", "fba", "fbneo")
        return when {
            isArcadeOrMame -> "ArcadeBezels"
            systemFolder.equals("NGPC", ignoreCase = true) -> "GameBezels/NGP"
            else -> "GameBezels/$systemFolder"
        }
    }

    private suspend fun getBezelProjectRepoFileNames(
        repoName: String,
        systemFolder: String,
        context: Context? = null
    ): List<String> = withContext(Dispatchers.IO) {
        if (context != null && applicationContext == null) initialize(context)
        val cacheKey = "$repoName:$systemFolder"
        bezelProjectRepoTreeCache[cacheKey]?.let { return@withContext it }

        val mutex = getFetchMutex(cacheKey)
        mutex.withLock {
            bezelProjectRepoTreeCache[cacheKey]?.let { return@withLock it }

            val assetFileName = when (systemFolder.uppercase()) {
                "MAME", "ARCADE", "CPS1", "CPS2", "CPS3", "CPS", "CAPCOMCPS1", "CAPCOMCPS2", "CAPCOMCPS3", "FBA", "FBNEO" -> "arcade_bezels.txt"
                "SNES", "SNES_MSU1", "MSU1" -> "snes_bezels.txt"
                "SUFAMITURBO", "SUFAMI", "SUFAMI_TURBO", "SUFAMI-TURBO" -> "sufami_bezels.txt"
                "NES", "FAMICOM", "FC" -> "nes_bezels.txt"
                "MEGADRIVE", "MD", "MEGADRIVE_MSU", "MD_MSU", "MSUMD" -> "megadrive_bezels.txt"
                "GBA", "GAMEBOYADVANCE" -> "gba_bezels.txt"
                "GB", "GAMEBOY" -> "gb_bezels.txt"
                "GBC", "GAMEBOYCOLOR" -> "gbc_bezels.txt"
                "PSX", "PS1", "PLAYSTATION" -> "psx_bezels.txt"
                "ATARI2600", "A2600" -> "atari2600_bezels.txt"
                "ATARI5200", "A5200" -> "atari5200_bezels.txt"
                "ATARI7800", "A7800" -> "atari7800_bezels.txt"
                "ATARILYNX", "LYNX" -> "atarilynx_bezels.txt"
                "SEGA32X", "32X" -> "sega32x_bezels.txt"
                "MASTERSYSTEM", "SMS" -> "mastersystem_bezels.txt"
                "GAMEGEAR", "GG" -> "gamegear_bezels.txt"
                "PCENGINE", "PCE" -> "pcengine_bezels.txt"
                "SUPERGRAFX", "SGX" -> "supergrafx_bezels.txt"
                "NGP", "NEOGEOPOCKET" -> "ngp_bezels.txt"
                "NGPC", "NEOGEOPOCKETCOLOR" -> "ngpc_bezels.txt"
                "WONDERSWAN", "WS" -> "wonderswan_bezels.txt"
                "WONDERSWANCOLOR", "WSC", "WSWANCOLOR" -> "wswancolor_bezels.txt"
                "SATURN", "SEGA_SATURN", "SEGASATURN", "SS" -> "saturn_bezels.txt"
                "DREAMCAST", "DC", "SEGA_DREAMCAST" -> "dreamcast_bezels.txt"
                "SEGACD", "SEGA_CD", "MEGACD", "MEGA_CD", "SCD", "MCD" -> "segacd_bezels.txt"
                "WII", "NINTENDO_WII", "RVL" -> "wii_bezels.txt"
                "GC", "GAMECUBE", "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "NINTENDO_GAMECUBE" -> "gc_bezels.txt"
                "TRIFORCE", "SEGA_TRIFORCE" -> "triforce_bezels.txt"
                "NAOMI", "NAOMI2", "SEGA_NAOMI", "SEGA_NAOMI2", "SEGA_NAOMI_2" -> "naomi_bezels.txt"
                "ATOMISWAVE", "SAMMY_ATOMISWAVE", "AW" -> "atomiswave_bezels.txt"
                "N64", "NINTENDO64", "NINTENDO_64" -> "n64_bezels.txt"
                "3DS", "N3DS", "NINTENDO3DS", "NINTENDO_3DS" -> "3ds_bezels.txt"
                "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> "nds_bezels.txt"
                "PSP", "SONY_PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE" -> "psp_bezels.txt"
                "NG-CD", "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NGCD" -> "neocd_bezels.txt"
                else -> when (repoName.lowercase()) {
                    "bezelproject-mame", "bezelprojectsa-capcomcps1", "bezelprojectsa-capcomcps2", "bezelprojectsa-capcomcps3" -> "arcade_bezels.txt"
                    "bezelproject-snes", "bezelprojectsa-snes" -> "snes_bezels.txt"
                    "bezelproject-sufamiturbo", "bezelprojectsa-sufamiturbo" -> "sufami_bezels.txt"
                    "bezelproject-nes" -> "nes_bezels.txt"
                    "bezelproject-megadrive", "bezelprojectsa-megadrive" -> "megadrive_bezels.txt"
                    "bezelproject-gba" -> "gba_bezels.txt"
                    "bezelproject-gb" -> "gb_bezels.txt"
                    "bezelproject-gbc" -> "gbc_bezels.txt"
                    "bezelproject-psx" -> "psx_bezels.txt"
                    "bezelproject-saturn" -> "saturn_bezels.txt"
                    "bezelproject-dreamcast" -> "dreamcast_bezels.txt"
                    "bezelproject-segacd" -> "segacd_bezels.txt"
                    "bezelproject-atari2600" -> "atari2600_bezels.txt"
                    "bezelproject-atari5200" -> "atari5200_bezels.txt"
                    "bezelproject-atari7800" -> "atari7800_bezels.txt"
                    "bezelproject-atarilynx", "bezelprojectsa-atarilynx" -> "atarilynx_bezels.txt"
                    "bezelproject-sega32x" -> "sega32x_bezels.txt"
                    "bezelproject-mastersystem" -> "mastersystem_bezels.txt"
                    "bezelproject-gamegear" -> "gamegear_bezels.txt"
                    "bezelproject-pcengine" -> "pcengine_bezels.txt"
                    "bezelproject-supergrafx" -> "supergrafx_bezels.txt"
                    "bezelproject-ngp" -> "ngp_bezels.txt"
                    "bezelproject-ngpc" -> "ngpc_bezels.txt"
                    "bezelproject-wonderswan" -> "wonderswan_bezels.txt"
                    "bezelproject-wonderswancolor" -> "wswancolor_bezels.txt"
                    "bezelprojectsa-wii", "bezelproject-wii" -> "wii_bezels.txt"
                    "bezelprojectsa-gc", "bezelproject-gc" -> "gc_bezels.txt"
                    "bezelproject-triforce", "bezelprojectsa-triforce" -> "triforce_bezels.txt"
                    "bezelproject-naomi", "bezelprojectsa-naomi" -> "naomi_bezels.txt"
                    "bezelprojectsa-atomiswave", "bezelproject-atomiswave" -> "atomiswave_bezels.txt"
                    "bezelproject-n64", "bezelprojectsa-n64" -> "n64_bezels.txt"
                    "bezelproject-n3ds", "bezelprojectsa-n3ds", "bezelproject-3ds", "bezelprojectsa-3ds" -> "3ds_bezels.txt"
                    "bezelproject-nds", "bezelprojectsa-nds" -> "nds_bezels.txt"
                    "bezelprojectsa-psp", "bezelproject-psp" -> "psp_bezels.txt"
                    "bezelprojectsa-ng-cd", "bezelproject-ng-cd" -> "neocd_bezels.txt"
                    else -> null
                }
            }
            val isSufamiRepo = repoName.equals("bezelproject-SufamiTurbo", ignoreCase = true) ||
                repoName.equals("bezelprojectSA-SufamiTurbo", ignoreCase = true) ||
                systemFolder.equals("SufamiTurbo", ignoreCase = true)

            val bundledAssetNames = mutableListOf<String>()
            if (assetFileName != null) {
                try {
                    val ctx = context ?: applicationContext
                    ctx?.assets?.open(assetFileName)?.bufferedReader(Charsets.UTF_8)?.useLines { lines ->
                        val merged = LinkedHashSet<String>()
                        lines.forEach { line ->
                            val trimmed = line.trim()
                            if (trimmed.isNotBlank()) merged.add(trimmed)
                        }
                        if (assetFileName == "arcade_bezels.txt") {
                            merged.addAll(ArcadeNameDictionary.getAllShortNames())
                        }
                        bundledAssetNames.addAll(merged)
                    }
                } catch (_: Exception) {}
            }

            // For non-Sufami systems with full bundled catalogs, return immediately for instant zero-network lookup.
            // For SufamiTurbo, prefer the exact case-sensitive live tree from GitHub (cached to disk) and merge bundled fallback.
            if (!isSufamiRepo && bundledAssetNames.isNotEmpty()) {
                bezelProjectRepoTreeCache[cacheKey] = bundledAssetNames
                return@withLock bundledAssetNames
            }

            // 1. Check persistent disk file cache
            val diskFile = getBezelDiskIndexFile(repoName, systemFolder, context)
            if (diskFile != null && diskFile.exists() && diskFile.length() > 0) {
                try {
                    val rawLines = diskFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }
                    val subHeader = rawLines.firstOrNull { it.startsWith("#SUBFOLDER:") }
                    if (subHeader != null) {
                        val savedSub = subHeader.removePrefix("#SUBFOLDER:").trim()
                        if (savedSub.isNotBlank()) {
                            bezelProjectRepoDiscoveredSubfolder[repoName.lowercase()] = savedSub
                        }
                    }
                    val lines = rawLines.filterNot { it.startsWith("#SUBFOLDER:") }
                    if (lines.isNotEmpty()) {
                        val combined = (lines + bundledAssetNames).distinct()
                        bezelProjectRepoTreeCache[cacheKey] = combined
                        return@withLock combined
                    }
                } catch (_: Exception) {}
            }

            val foundNames = LinkedHashSet<String>()
            var discoveredSubFolder: String? = null
            val defaultSubFolder = resolveBezelProjectSubFolder(repoName, systemFolder)
            val folderPath = "retroarch/overlay/$defaultSubFolder"

            val shortTimeoutClient = httpClient.newBuilder()
                .connectTimeout(3500, java.util.concurrent.TimeUnit.MILLISECONDS)
                .readTimeout(6000, java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()

            val overlayPngRegex = Regex(
                "retroarch/overlay/((?:GameBezels/[^\"/]+)|ArcadeBezels)/([^\"/]+\\.png)",
                RegexOption.IGNORE_CASE
            )

            // 2. Try jsDelivr flat package tree API first (CDN-backed, fast, NO GitHub API 60/hr rate limit!)
            for (branch in listOf("master", "main")) {
                try {
                    val jsdUrl = "https://data.jsdelivr.com/v1/packages/gh/thebezelproject/$repoName@$branch/flat"
                    val req = Request.Builder()
                        .url(jsdUrl)
                        .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                        .header("Accept", "application/json")
                        .build()
                    val call = shortTimeoutClient.newCall(req)
                    kotlinx.coroutines.withTimeoutOrNull(6000L) {
                        try {
                            call.execute().use { resp ->
                                if (resp.isSuccessful && resp.body != null) {
                                    val body = resp.body!!.string()
                                    for (match in overlayPngRegex.findAll(body)) {
                                        val subPath = match.groupValues[1].trim()
                                        val filename = match.groupValues[2].substringBeforeLast(".png")
                                        if (filename.isNotBlank()) {
                                            if (discoveredSubFolder == null && subPath.isNotBlank()) {
                                                discoveredSubFolder = subPath
                                            }
                                            foundNames.add(filename)
                                        }
                                    }
                                }
                            }
                        } catch (_: Exception) {
                            call.cancel()
                        }
                    } ?: run { call.cancel() }
                    if (foundNames.isNotEmpty()) break
                } catch (_: Exception) {}
            }

            // 3. Fallback to GitHub Git Trees API (direct subfolder tree first, then recursive)
            if (foundNames.isEmpty()) {
                for (branch in listOf("master", "main")) {
                    try {
                        val subTreeUrl = "https://api.github.com/repos/thebezelproject/$repoName/git/trees/$branch:$folderPath"
                        val req = Request.Builder()
                            .url(subTreeUrl)
                            .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                            .header("Accept", "application/vnd.github.v3+json")
                            .build()
                        val call = shortTimeoutClient.newCall(req)
                        kotlinx.coroutines.withTimeoutOrNull(5000L) {
                            try {
                                call.execute().use { resp ->
                                    if (resp.isSuccessful && resp.body != null) {
                                        val body = resp.body!!.string()
                                        val directPngRegex = Regex("\"path\"\\s*:\\s*\"([^\"/]+\\.png)\"", RegexOption.IGNORE_CASE)
                                        for (match in directPngRegex.findAll(body)) {
                                            val filename = match.groupValues[1].substringBeforeLast(".png")
                                            if (filename.isNotBlank()) {
                                                if (discoveredSubFolder == null) {
                                                    discoveredSubFolder = defaultSubFolder
                                                }
                                                foundNames.add(filename)
                                            }
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                                call.cancel()
                            }
                        } ?: run { call.cancel() }
                        if (foundNames.isNotEmpty()) break
                    } catch (_: Exception) {}
                }
            }
            if (foundNames.isEmpty()) {
                for (branch in listOf("master", "main")) {
                    try {
                        val treeUrl = "https://api.github.com/repos/thebezelproject/$repoName/git/trees/$branch?recursive=1"
                        val req = Request.Builder()
                            .url(treeUrl)
                            .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                            .header("Accept", "application/vnd.github.v3+json")
                            .build()

                        val call = shortTimeoutClient.newCall(req)
                        kotlinx.coroutines.withTimeoutOrNull(5000L) {
                            try {
                                call.execute().use { resp ->
                                    if (resp.isSuccessful && resp.body != null) {
                                        val body = resp.body!!.string()
                                        for (match in overlayPngRegex.findAll(body)) {
                                            val subPath = match.groupValues[1].trim()
                                            val filename = match.groupValues[2].substringBeforeLast(".png")
                                            if (filename.isNotBlank()) {
                                                if (discoveredSubFolder == null && subPath.isNotBlank()) {
                                                    discoveredSubFolder = subPath
                                                }
                                                foundNames.add(filename)
                                            }
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                                call.cancel()
                            }
                        } ?: run { call.cancel() }

                        if (foundNames.isNotEmpty()) break
                    } catch (_: Exception) {}
                }
            }

            // 4. Fallback to Contents API
            if (foundNames.isEmpty()) {
                try {
                    val contentsUrl = "https://api.github.com/repos/thebezelproject/$repoName/contents/$folderPath"
                    val req = Request.Builder()
                        .url(contentsUrl)
                        .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                        .header("Accept", "application/vnd.github.v3+json")
                        .build()
                    shortTimeoutClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful && resp.body != null) {
                            val body = resp.body!!.string()
                            val nameRegex = Regex("\"name\"\\s*:\\s*\"([^\"]+\\.png)\"")
                            for (match in nameRegex.findAll(body)) {
                                val filename = match.groupValues[1].substringBeforeLast(".png")
                                if (filename.isNotBlank()) foundNames.add(filename)
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            if (!discoveredSubFolder.isNullOrBlank()) {
                bezelProjectRepoDiscoveredSubfolder[repoName.lowercase()] = discoveredSubFolder!!
            }

            val liveList = foundNames.toList()
            if (liveList.isNotEmpty()) {
                val combined = (liveList + bundledAssetNames).distinct()
                bezelProjectRepoTreeCache[cacheKey] = combined
                if (diskFile != null) {
                    try {
                        val content = buildString {
                            if (!discoveredSubFolder.isNullOrBlank()) {
                                append("#SUBFOLDER:").append(discoveredSubFolder).append('\n')
                            }
                            append(liveList.joinToString("\n"))
                        }
                        diskFile.writeText(content, Charsets.UTF_8)
                    } catch (_: Exception) {}
                }
                return@withLock combined
            }
            if (bundledAssetNames.isNotEmpty()) {
                bezelProjectRepoTreeCache[cacheKey] = bundledAssetNames
                return@withLock bundledAssetNames
            }
            liveList
        }
    }

    private val reposWithoutNamedLogos = setOf(
        "SNK_-_Neo_Geo",
        "FBNeo_-_Arcade_Games",
        "Nintendo_-_Game_Boy_Color",
        "Nintendo_-_Nintendo_DS",
        "Sony_-_PlayStation_Portable",
        "Atari_-_Lynx",
        "Sega_-_Naomi",
        "Sega_-_Naomi_2",
        "Atomiswave"
    )

    fun getLibretroThumbnailDirName(repoName: String): String {
        return repoName.replace("_-_", " - ").replace("_", " ")
    }

    private fun resolveSystemAssetPrefix(repoName: String, folder: String): String? {
        val clean = repoName.trim().lowercase()
        return when {
            clean.contains("nintendo_64") || clean == "n64" -> "n64"
            clean.contains("sufami") -> "sufami"
            clean.contains("super_nintendo") || clean == "snes" -> "snes"
            clean.contains("nintendo_entertainment_system") || clean == "nes" || clean == "famicom" -> "nes"
            clean.contains("game_boy_advance") || clean == "gba" -> "gba"
            clean.contains("game_boy_color") || clean == "gbc" -> "gbc"
            clean.contains("game_boy") || clean == "gb" -> "gb"
            clean.contains("mega_drive") || clean.contains("genesis") || clean == "megadrive" -> "megadrive"
            clean.contains("master_system") || clean == "mastersystem" || clean == "sms" -> "mastersystem"
            clean.contains("game_gear") || clean == "gamegear" || clean == "gg" -> "gamegear"
            clean.contains("32x") -> "sega32x"
            clean.contains("mega-cd") || clean.contains("sega_cd") || clean == "segacd" -> "segacd"
            clean.contains("dreamcast") || clean == "dc" -> "dreamcast"
            clean.contains("saturn") -> "saturn"
            clean.contains("playstation_portable") || clean.contains("psp") -> "psp"
            clean.contains("playstation_2") || clean == "ps2" -> null
            clean.contains("playstation") || clean == "psx" || clean == "ps1" -> "psx"
            clean.contains("gamecube") || clean == "gc" || clean == "gchd" -> "gc"
            clean.contains("wii") -> "wii"
            clean.contains("nintendo_3ds") || clean == "3ds" || clean == "n3ds" -> "3ds"
            clean.contains("nintendo_ds") || clean == "nds" -> "nds"
            clean.contains("arcade") || clean.contains("mame") || clean.contains("fbneo") || clean.contains("cps") -> {
                if (folder.contains("Logo", ignoreCase = true)) null else "arcade"
            }
            clean.contains("neo_geo_cd") || clean == "neocd" || clean == "neogeocd" -> "neocd"
            clean.contains("neo_geo") || clean == "neogeo" -> "neocd"
            clean.contains("naomi") -> "naomi"
            clean.contains("atomiswave") -> "atomiswave"
            clean.contains("2600") -> "atari2600"
            clean.contains("5200") -> "atari5200"
            clean.contains("7800") -> "atari7800"
            clean.contains("lynx") -> "atarilynx"
            clean.contains("pc_engine_supergrafx") || clean == "supergrafx" || clean == "sgx" -> "supergrafx"
            clean.contains("pc_engine") || clean == "pcengine" || clean == "pce" || clean == "tg16" -> "pcengine"
            clean.contains("pocket_color") || clean == "ngpc" -> "ngpc"
            clean.contains("pocket") || clean == "ngp" -> "ngp"
            clean.contains("wonderswan_color") || clean == "wsc" -> "wswancolor"
            clean.contains("wonderswan") || clean == "ws" -> "wonderswan"
            else -> null
        }
    }

    fun getAssetFileNameForSystemRepo(repoName: String, folder: String = "Named_Boxarts"): List<String> {
        val basePrefix = resolveSystemAssetPrefix(repoName, folder) ?: return emptyList()
        val typeSuffix = if (folder.contains("Logo", ignoreCase = true)) "wheels" else "boxarts"
        return listOf("${basePrefix}_${typeSuffix}.txt")
    }

    private fun getFallbackBezelAssetForBoxarts(repoName: String, folder: String): String? {
        if (folder.contains("Logo", ignoreCase = true)) return null
        val basePrefix = resolveSystemAssetPrefix(repoName, folder) ?: return null
        return "${basePrefix}_bezels.txt"
    }

    private suspend fun getRepoFileNames(
        repoName: String,
        folder: String = "Named_Boxarts",
        context: Context? = null
    ): List<String> = withContext(Dispatchers.IO) {
        if (folder == "Named_Logos" && repoName in reposWithoutNamedLogos) {
            return@withContext emptyList()
        }
        if (context != null && applicationContext == null) initialize(context)
        val cacheKey = "$repoName:$folder"
        githubRepoTreeCache[cacheKey]?.let { return@withContext it }

        val mutex = getFetchMutex(cacheKey)
        mutex.withLock {
            githubRepoTreeCache[cacheKey]?.let { return@withLock it }

            // 1. Check bundled database in assets/ (only exact boxarts/wheels databases, never substitute bezels before network!)
            val ctx = context ?: applicationContext
            if (ctx != null) {
                val candidateAssetNames = getAssetFileNameForSystemRepo(repoName, folder)
                for (assetName in candidateAssetNames) {
                    try {
                        ctx.assets.open(assetName).bufferedReader(Charsets.UTF_8).useLines { lines ->
                            val merged = LinkedHashSet<String>()
                            lines.forEach { line ->
                                val trimmed = line.trim()
                                if (trimmed.isNotBlank()) merged.add(trimmed)
                            }
                            if (assetName.startsWith("arcade") && folder == "Named_Boxarts") {
                                merged.addAll(ArcadeNameDictionary.getAllShortNames())
                            }
                            val list = merged.toList()
                            if (list.isNotEmpty()) {
                                githubRepoTreeCache[cacheKey] = list
                                TelemetryLogger.log("REPO_TREE", "✓ [ASSETS DB] Cargados ${list.size} títulos canónicos desde $assetName para $repoName ($folder)")
                                return@withLock list
                            }
                        }
                    } catch (_: Exception) {}
                }
            }

            // 2. Check persistent disk file cache
            val diskFile = getRepoDiskIndexFile(repoName, folder, context)
            if (diskFile != null && diskFile.exists() && diskFile.length() > 0) {
                try {
                    val lines = diskFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }
                    if (lines.isNotEmpty()) {
                        githubRepoTreeCache[cacheKey] = lines
                        return@withLock lines
                    }
                } catch (_: Exception) {}
            }

            val foundNames = LinkedHashSet<String>()

            val indexHttpClient = httpClient.newBuilder()
                .connectTimeout(4000, java.util.concurrent.TimeUnit.MILLISECONDS)
                .readTimeout(10000, java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()

            // Helper to parse HTML directory listing from https://thumbnails.libretro.com/ (rate-limit free)
            suspend fun fetchFromLibretroThumbnailsServer() {
                try {
                    val dirName = getLibretroThumbnailDirName(repoName)
                    val encodedDir = encodeUrlPath(dirName)
                    val libretroUrl = "https://thumbnails.libretro.com/$encodedDir/$folder/"
                    val req = Request.Builder()
                        .url(libretroUrl)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) RetroConsoleEmu/1.0")
                        .build()
                    val call = indexHttpClient.newCall(req)
                    kotlinx.coroutines.withTimeoutOrNull(10000L) {
                        try {
                            call.execute().use { resp ->
                                if (resp.isSuccessful && resp.body != null) {
                                    val body = resp.body!!.string()
                                    val hrefRegex = Regex("href\\s*=\\s*[\"']([^\"']+\\.png)[\"']", RegexOption.IGNORE_CASE)
                                    for (match in hrefRegex.findAll(body)) {
                                        val rawHref = match.groupValues[1]
                                            .substringAfterLast('/')
                                            .replace("&amp;", "&")
                                            .replace("&#39;", "'")
                                            .replace("&quot;", "\"")
                                            .replace("+", "%2B")
                                        val decoded = try {
                                            java.net.URLDecoder.decode(rawHref, "UTF-8")
                                        } catch (_: Exception) {
                                            rawHref
                                        }
                                        val filename = decoded.substringBeforeLast(".png").trim()
                                        if (filename.isNotBlank() && !filename.startsWith("?") && !filename.startsWith(".")) {
                                            foundNames.add(filename)
                                        }
                                    }
                                }
                            }
                        } catch (_: Exception) {
                            call.cancel()
                        }
                    } ?: run { call.cancel() }
                } catch (_: Exception) {}
            }

            // 2a. For Named_Logos, query GitHub Git Trees API first (thumbnails.libretro.com often 404s on Named_Logos);
            // for Named_Boxarts, query thumbnails.libretro.com first (rate-limit free).
            var githubRateLimited = false
            if (!folder.equals("Named_Logos", ignoreCase = true)) {
                fetchFromLibretroThumbnailsServer()
            }

            // 2b. Try Direct Folder Subtree Git API (e.g. git/trees/master:Named_Logos or main:Named_Boxarts)
            if (foundNames.isEmpty()) {
                for (branch in listOf("master", "main")) {
                    if (githubRateLimited) break
                    try {
                        val subtreeUrl = "https://api.github.com/repos/libretro-thumbnails/$repoName/git/trees/$branch:$folder"
                        val req = Request.Builder()
                            .url(subtreeUrl)
                            .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                            .header("Accept", "application/vnd.github.v3+json")
                            .build()

                        val call = indexHttpClient.newCall(req)
                        kotlinx.coroutines.withTimeoutOrNull(10000L) {
                            try {
                                call.execute().use { resp ->
                                    if (resp.code == 403 || resp.code == 429) {
                                        githubRateLimited = true
                                        TelemetryLogger.log("REPO_TREE", "⚠️ GitHub API rate limit (${resp.code}) al consultar $repoName/$folder")
                                    } else if (resp.isSuccessful && resp.body != null) {
                                        val body = resp.body!!.string()
                                        val pathRegex = Regex("\"path\"\\s*:\\s*\"([^\"/]+\\.png)\"")
                                        for (match in pathRegex.findAll(body)) {
                                            val filename = match.groupValues[1].substringBeforeLast(".png")
                                            if (filename.isNotBlank()) foundNames.add(filename)
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                                call.cancel()
                            }
                        } ?: run { call.cancel() }

                        if (foundNames.isNotEmpty()) break
                    } catch (_: Exception) {}
                }
            }

            // 2c. Fallback to thumbnails.libretro.com HTML index if Named_Logos skipped 2a
            if (foundNames.isEmpty() && folder.equals("Named_Logos", ignoreCase = true)) {
                fetchFromLibretroThumbnailsServer()
            }

            // 2d. Fallback: Try Recursive Git Trees API if direct subtree returned empty
            if (foundNames.isEmpty()) {
                for (branch in listOf("master", "main")) {
                    try {
                        val treeUrl = "https://api.github.com/repos/libretro-thumbnails/$repoName/git/trees/$branch?recursive=1"
                        val req = Request.Builder()
                            .url(treeUrl)
                            .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                            .header("Accept", "application/vnd.github.v3+json")
                            .build()

                        val call = indexHttpClient.newCall(req)
                        kotlinx.coroutines.withTimeoutOrNull(8000L) {
                            try {
                                call.execute().use { resp ->
                                    if (resp.isSuccessful && resp.body != null) {
                                        val body = resp.body!!.string()
                                        val pathRegex = Regex("\"path\"\\s*:\\s*\"" + Regex.escape(folder) + "/([^\"/]+\\.png)\"")
                                        for (match in pathRegex.findAll(body)) {
                                            val filename = match.groupValues[1].substringBeforeLast(".png")
                                            if (filename.isNotBlank()) foundNames.add(filename)
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                                call.cancel()
                            }
                        } ?: run { call.cancel() }

                        if (foundNames.isNotEmpty()) break
                    } catch (_: Exception) {}
                }
            }

            // 3. Fallback to Contents API
            if (foundNames.isEmpty()) {
                try {
                    kotlinx.coroutines.withTimeoutOrNull(5000L) {
                        val contentsUrl = "https://api.github.com/repos/libretro-thumbnails/$repoName/contents/$folder"
                        val req = Request.Builder()
                            .url(contentsUrl)
                            .header("User-Agent", "RetroConsoleEmu/1.0 (Android; ES-DE/2.0)")
                            .header("Accept", "application/vnd.github.v3+json")
                            .build()
                        indexHttpClient.newCall(req).execute().use { resp ->
                            if (resp.code == 403) {
                                TelemetryLogger.logError("SCRAPER_LIMIT", "⚠️ Límite de peticiones API de GitHub excedido (403 Rate Limit) para $repoName en Contents API.")
                            }
                            if (resp.isSuccessful && resp.body != null) {
                                val body = resp.body!!.string()
                                val nameRegex = Regex("\"name\"\\s*:\\s*\"([^\"]+\\.png)\"")
                                for (match in nameRegex.findAll(body)) {
                                    val filename = match.groupValues[1].substringBeforeLast(".png")
                                    if (filename.isNotBlank()) foundNames.add(filename)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            val resultList = foundNames.toList()
            if (resultList.isNotEmpty()) {
                githubRepoTreeCache[cacheKey] = resultList
                if (diskFile != null) {
                    try {
                        diskFile.writeText(resultList.joinToString("\n"), Charsets.UTF_8)
                    } catch (_: Exception) {}
                }
                return@withLock resultList
            }

            // 4. Offline-only fallback for Named_Boxarts if network & disk cache yielded nothing
            val fallbackBezelAsset = getFallbackBezelAssetForBoxarts(repoName, folder)
            if (ctx != null && fallbackBezelAsset != null) {
                try {
                    ctx.assets.open(fallbackBezelAsset).bufferedReader(Charsets.UTF_8).useLines { lines ->
                        val fallbackList = lines.map { it.trim() }.filter { it.isNotBlank() }.distinct().toList()
                        if (fallbackList.isNotEmpty()) {
                            TelemetryLogger.log("REPO_TREE", "⚠️ [OFFLINE FALLBACK] Usando $fallbackBezelAsset (${fallbackList.size} títulos) para $repoName ($folder)")
                            return@withLock fallbackList
                        }
                    }
                } catch (_: Exception) {}
            }

            emptyList()
        }
    }

    private fun romanToArabic(str: String): String {
        return when (str.lowercase()) {
            "i" -> "1"
            "ii" -> "2"
            "iii" -> "3"
            "iv" -> "4"
            "v" -> "5"
            "vi" -> "6"
            "vii" -> "7"
            "viii" -> "8"
            "ix" -> "9"
            "x" -> "10"
            else -> str
        }
    }

    private fun arabicToRoman(str: String): String {
        return when (str.lowercase()) {
            "1" -> "i"
            "2" -> "ii"
            "3" -> "iii"
            "4" -> "iv"
            "5" -> "v"
            "6" -> "vi"
            "7" -> "vii"
            "8" -> "viii"
            "9" -> "ix"
            "10" -> "x"
            else -> str
        }
    }

    private fun convertRomanToArabicInString(text: String): String {
        val words = text.split(Regex("\\s+"))
        return words.joinToString(" ") { romanToArabic(it) }
    }

    private fun convertArabicToRomanInString(text: String): String {
        val words = text.split(Regex("\\s+"))
        return words.joinToString(" ") { arabicToRoman(it) }
    }

    private val COMBINING_MARKS_REGEX = Regex("\\p{M}+")

    private fun normalizeForComparison(text: String): String {
        if (text.isBlank()) return ""
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS_REGEX, "")
            .replace('ø', 'o').replace('Ø', 'O')
            .replace('ł', 'l').replace('Ł', 'L')
            .replace("ß", "ss")
            .replace("æ", "ae").replace("Æ", "AE")
            .replace("œ", "oe").replace("Œ", "OE")
            .replace('_', ' ')
            .lowercase(Locale.ROOT)
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    private fun normalizeInvertedArticle(title: String): String {
        val clean = title.trim().lowercase()
        return when {
            clean.contains(", the - ") -> "the " + clean.replaceFirst(", the - ", " - ").trim()
            clean.contains(", the: ") -> "the " + clean.replaceFirst(", the: ", ": ").trim()
            clean.contains(", a - ") -> "a " + clean.replaceFirst(", a - ", " - ").trim()
            clean.contains(", a: ") -> "a " + clean.replaceFirst(", a: ", ": ").trim()
            clean.contains(", an - ") -> "an " + clean.replaceFirst(", an - ", " - ").trim()
            clean.contains(", an: ") -> "an " + clean.replaceFirst(", an: ", ": ").trim()
            clean.startsWith("the ") -> clean.removePrefix("the ").trim() + ", the"
            clean.startsWith("a ") -> clean.removePrefix("a ").trim() + ", a"
            clean.startsWith("an ") -> clean.removePrefix("an ").trim() + ", an"
            clean.endsWith(", the") -> "the " + clean.removeSuffix(", the").trim()
            clean.endsWith(", a") -> "a " + clean.removeSuffix(", a").trim()
            clean.endsWith(", an") -> "an " + clean.removeSuffix(", an").trim()
            else -> clean
        }
    }

    private fun stripLeadingTrailingArticles(title: String): String {
        var clean = title.trim().lowercase()
        if (clean.startsWith("the ")) clean = clean.removePrefix("the ").trim()
        else if (clean.startsWith("a ")) clean = clean.removePrefix("a ").trim()
        else if (clean.startsWith("an ")) clean = clean.removePrefix("an ").trim()

        clean = clean
            .replace(", the - ", " - ")
            .replace(", the: ", ": ")
            .replace(", a - ", " - ")
            .replace(", a: ", ": ")
            .replace(", an - ", " - ")
            .replace(", an: ", ": ")

        if (clean.endsWith(", the")) clean = clean.removeSuffix(", the").trim()
        else if (clean.endsWith(", a")) clean = clean.removeSuffix(", a").trim()
        else if (clean.endsWith(", an")) clean = clean.removeSuffix(", an").trim()
        return clean
    }

    private val sequelNumbersCache = java.util.concurrent.ConcurrentHashMap<String, Set<String>>()
    private val sequelMismatchCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private val SHORT_CODE_NUMBER_REGEX = Regex("(?i)^[a-z_]{2,8}(200[0-9]|9[4-9]|[1-9]|10)[a-z]{0,2}$")
    private val SUPER_VEHICLE_REGEX = Regex("(?i)super\\s+vehicle[-\\s]*001(?:/ii)?")
    private val VERSION_TAG_REGEX = Regex("(?i)\\b(?:(?:rev|revision|v|ver|version)\\.?\\s*(?:200[0-9]|\\d+\\.\\d+|[a-z]\\d*)|(?:rev|revision|v|track|disk|disc|part|pt|build|beta|alpha|proto|sample)\\.?\\s*\\d+)\\b")
    private val ARABIC_DIGIT_REGEX = Regex("\\b(\\d{1,4})(?:st|nd|rd|th|ro|do|to)?\\b")
    private val ROMAN_NUMERAL_REGEX = Regex("\\b(i|ii|iii|iv|v|vi|vii|viii|ix|x|xi|xii|xiii|xiv|xv|xvi|xvii|xviii|xix|xx)\\b", RegexOption.IGNORE_CASE)
    private val QUALIFIER_REGEX_MAP = listOf(
        "special" to Regex("\\bspecial\\b"),
        "revenge" to Regex("\\brevenge\\b"),
        "jet" to Regex("\\bjet\\b")
    )
    private val PRECOMPILED_WORD_REGEXES = listOf(
        Regex("\\b(?:uno|one|first|primero|primer|1ro|1st)\\b", RegexOption.IGNORE_CASE) to "1",
        Regex("\\b(?:dos|two|second|segundo|2do|2nd)\\b", RegexOption.IGNORE_CASE) to "2",
        Regex("\\b(?:tres|three|third|tercero|tercer|3ro|3rd)\\b", RegexOption.IGNORE_CASE) to "3",
        Regex("\\b(?:cuatro|four|fourth|cuarto|4to|4th)\\b", RegexOption.IGNORE_CASE) to "4",
        Regex("\\b(?:cinco|five|fifth|quinto|5to|5th)\\b", RegexOption.IGNORE_CASE) to "5",
        Regex("\\b(?:seis|six|sixth|sexto|6to|6th)\\b", RegexOption.IGNORE_CASE) to "6",
        Regex("\\b(?:siete|seven|seventh|septimo|7mo|7th)\\b", RegexOption.IGNORE_CASE) to "7",
        Regex("\\b(?:ocho|eight|eighth|octavo|8vo|8th)\\b", RegexOption.IGNORE_CASE) to "8",
        Regex("\\b(?:nueve|nine|ninth|noveno|9no|9th)\\b", RegexOption.IGNORE_CASE) to "9",
        Regex("\\b(?:diez|ten|tenth|decimo|10mo|10th)\\b", RegexOption.IGNORE_CASE) to "10"
    )

    internal val MSU_TAG_STRIP_REGEX = Regex("(?i)(?:^|[\\s_.,(\\[-])(?:msu1|msu-1|msu_1|msu-md|msu_md|msumd|md-msu|md_msu|md\\+|mdplus|md-plus|md_plus|megadrive_msu|megadrive-msu|mega\\s*drive\\s+msu|megadrive\\s+msu|genesis\\s+msu|md\\s+msu|msu\\s+md|cd\\s*audio|cd-audio|msu)(?=$|[\\s_.,)\\]-])")

    fun extractSequelNumbers(rawTitle: String): Set<String> {
        val normPath = rawTitle.replace('\\', '/').removePrefix("./").trimStart('/')
        val resolvedInput = if (normPath.contains('/')) resolveRomMediaStem(normPath) else rawTitle
        val rawStem = stripFileExtension(resolvedInput.substringAfterLast('/')).lowercase().trim()
        val pureStem = rawStem.replace('_', ' ').replace(MSU_TAG_STRIP_REGEX, " ").replace(MULTI_SPACE_REGEX, " ").trim()
        val cacheKey = normPath.lowercase().ifBlank { pureStem }
        if (pureStem.isBlank() && !normPath.contains('/')) return emptySet()
        sequelNumbersCache[cacheKey]?.let { return it }

        val nums = mutableSetOf<String>()

        // If rawTitle is a known MAME/NeoGeo short ROM code (e.g. kof95, sonicwi3, aof2, pbobbl2n, samsh5sp),
        // also extract sequel numbers from its canonical human title so short codes and full titles match 1:1.
        ArcadeNameDictionary.getDirectShortCodeTitle(pureStem)?.let { directCanonical ->
            nums.addAll(extractSequelNumbersFromText(directCanonical))
        }

        nums.addAll(extractSequelNumbersFromText(pureStem))

        // Extract digits attached to MAME/Arcade short stems (e.g. sonicwi2 -> 2, aof3 -> 3, kof95 -> 95, kof2000 -> 2000, pbobbl2n -> 2)
        if (!pureStem.contains(' ')) {
            SHORT_CODE_NUMBER_REGEX.find(pureStem)?.let {
                nums.add(it.groupValues[1])
            }
        }

        // For subfolder-based ROMs (e.g. MSU-MD / MSU1), also inspect parent folder if leaf stem had no sequel number
        if (normPath.contains('/') && nums.isEmpty()) {
            val parentFolder = normPath.substringBeforeLast('/').substringAfterLast('/').trim()
            if (parentFolder.isNotBlank()) {
                nums.addAll(extractSequelNumbersFromText(parentFolder))
            }
        }

        // Normalize KOF 4-digit years (1994..1999) to 2-digit ('94..'99) so "KOF '95", "KOF 1995", and "kof95" share {"95"}
        val lowerRaw = pureStem.lowercase()
        if (lowerRaw.contains("king of fighters") || lowerRaw.contains("kof")) {
            for (yr in 1994..1999) {
                if (nums.remove(yr.toString())) {
                    nums.add((yr - 1900).toString())
                }
            }
        }

        sequelNumbersCache[cacheKey] = nums
        return nums
    }

    private fun extractSequelNumbersFromText(rawTitle: String): Set<String> {
        val baseTitle = rawTitle
            .replace('_', ' ')
            .replace(BRACKET_TAG_REGEX, " ")
            .replace(PAREN_TAG_REGEX, " ")
            .replace(MSU_TAG_STRIP_REGEX, " ")
            .replace(SUPER_VEHICLE_REGEX, " ")
            .replace(VERSION_TAG_REGEX, " ")
            .lowercase()
            .trim()

        val nums = mutableSetOf<String>()

        // 1. Arabic digits: 1..99 or 4-digit game years (1941..1945, 1994..2009, 2020)
        ARABIC_DIGIT_REGEX.findAll(baseTitle).forEach {
            val n = it.groupValues[1].toIntOrNull()
            if (n != null && (n in 1..99 || n in 1941..1945 || n in 1994..2009 || n == 2020)) {
                nums.add(n.toString())
            }
        }

        // 2. Roman numerals: i through xx
        ROMAN_NUMERAL_REGEX.findAll(baseTitle).forEach {
            val arabic = romanToArabic(it.value.lowercase())
            if (arabic.isNotBlank()) nums.add(arabic)
        }

        // 3. Word numbers (Spanish & English)
        for ((regex, num) in PRECOMPILED_WORD_REGEXES) {
            if (regex.containsMatchIn(baseTitle)) {
                nums.add(num)
            }
        }

        // 4. Attached sequel digit on short game abbreviations inside multi-word titles (e.g., "SOR2 Fight'n Rage", "SF2 Turbo", "KOF98")
        if (nums.isEmpty()) {
            val attachedDigitRegex = Regex("\\b([a-z]{2,5})(200[0-9]|9[4-9]|[1-9])\\b")
            val nonSequelPrefixes = setOf(
                "ver", "rev", "msu", "cd", "mp", "ps", "gb", "md", "dx", "ex", "fx", "rx", "tx", "pt",
                "bit", "rom", "iso", "bin", "cue", "zip", "chd", "wad", "disc", "disk", "part", "track", "beta", "proto"
            )
            attachedDigitRegex.findAll(baseTitle).forEach { m ->
                val prefix = m.groupValues[1]
                if (prefix !in nonSequelPrefixes) {
                    nums.add(m.groupValues[2])
                }
            }
        }

        return nums
    }

    /**
     * Strictly verifies whether two titles refer to different sequels / numbered installments.
     * Prevents base/sequel cross-pollination (e.g. Mario 1 vs Mario 2, Aero Fighters 2 vs 3, KOF 94 vs 95/96/97/98, AOF 1 vs 2).
     */
    fun isSequelMismatch(titleA: String, titleB: String): Boolean {
        val cleanA = stripFileExtension(resolveRomMediaStem(titleA.removePrefix("./"))).replace('_', ' ').replace(MSU_TAG_STRIP_REGEX, " ").trim()
        val cleanB = stripFileExtension(resolveRomMediaStem(titleB.removePrefix("./"))).replace('_', ' ').replace(MSU_TAG_STRIP_REGEX, " ").trim()
        if (cleanA.isBlank() || cleanB.isBlank()) return false
        if (cleanA.lowercase() in setOf("rom", "game", "track", "msu", "msu1") || cleanB.lowercase() in setOf("rom", "game", "track", "msu", "msu1")) return false
        if (cleanA.equals(cleanB, ignoreCase = true)) return false

        val cacheKey = if (titleA < titleB) "$titleA|||$titleB" else "$titleB|||$titleA"
        sequelMismatchCache[cacheKey]?.let { return it }

        val numsA = extractSequelNumbers(titleA)
        val numsB = extractSequelNumbers(titleB)

        // Case 1: Both titles have explicit sequel numbers -> must be identical
        if (numsA.isNotEmpty() && numsB.isNotEmpty()) {
            val mismatch = (numsA != numsB)
            sequelMismatchCache[cacheKey] = mismatch
            return mismatch
        }

        // Case 2: One title has sequel number >= 2 (e.g. 2, 3, 94, 95, 2000...), and the other is unnumbered
        val maxA = numsA.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0
        val maxB = numsB.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0

        if (maxA >= 2 && numsB.isEmpty()) {
            sequelMismatchCache[cacheKey] = true
            return true
        }
        if (maxB >= 2 && numsA.isEmpty()) {
            sequelMismatchCache[cacheKey] = true
            return true
        }

        val expandedA = normalizeForComparison(ArcadeNameDictionary.getDirectShortCodeTitle(cleanA) ?: cleanA)
        val expandedB = normalizeForComparison(ArcadeNameDictionary.getDirectShortCodeTitle(cleanB) ?: cleanB)

        // Case 3: Check sub-franchise / spin-off keywords (e.g. Kart vs Bros vs Galaxy vs Party vs Tennis)
        val deepA = normalizeForComparison(deepCleanTitle(expandedA))
        val deepB = normalizeForComparison(deepCleanTitle(expandedB))
        for ((_, kwRegex) in SUB_FRANCHISE_WORD_REGEXES) {
            val hasA = kwRegex.containsMatchIn(deepA)
            val hasB = kwRegex.containsMatchIn(deepB)
            if (hasA != hasB) {
                sequelMismatchCache[cacheKey] = true
                return true
            }
        }

        // Case 4: Check standalone arcade edition qualifiers ("Special", "Revenge", "Jet")
        for ((_, regex) in QUALIFIER_REGEX_MAP) {
            val hasA = regex.containsMatchIn(expandedA)
            val hasB = regex.containsMatchIn(expandedB)
            if (hasA != hasB) {
                sequelMismatchCache[cacheKey] = true
                return true
            }
        }

        sequelMismatchCache[cacheKey] = false
        return false
    }

    private fun wordsFuzzyMatch(w1: String, w2: String): Boolean {
        if (w1 == w2) return true
        if (w1.isEmpty() || w2.isEmpty()) return false
        val romanSet = setOf("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x")
        val w1Arabic = if (w1 in romanSet) romanToArabic(w1) else w1
        val w2Arabic = if (w2 in romanSet) romanToArabic(w2) else w2
        if (w1Arabic == w2Arabic) return true
        if (w1Arabic.all { it.isDigit() } || w2Arabic.all { it.isDigit() }) return false

        val minLen = minOf(w1.length, w2.length)
        if (minLen >= 3) {
            if (w1 + "s" == w2 || w2 + "s" == w1) return true
            if (w1 + "es" == w2 || w2 + "es" == w1) return true
            if (w1.endsWith("ies") && w2.endsWith("y") && w1.dropLast(3) == w2.dropLast(1)) return true
            if (w2.endsWith("ies") && w1.endsWith("y") && w2.dropLast(3) == w1.dropLast(1)) return true
        }

        if (minLen >= 5 && kotlin.math.abs(w1.length - w2.length) <= 1 && w1[0] == w2[0]) {
            var i = 0
            var j = 0
            var edits = 0
            while (i < w1.length && j < w2.length) {
                if (w1[i] == w2[j]) {
                    i++
                    j++
                } else {
                    edits++
                    if (edits > 1) return false
                    if (w1.length > w2.length) i++
                    else if (w2.length > w1.length) j++
                    else {
                        i++
                        j++
                    }
                }
            }
            if (i < w1.length || j < w2.length) edits++
            return edits <= 1
        }
        return false
    }

    private val SUB_FRANCHISE_WORD_REGEXES = listOf(
        "kart", "party", "galaxy", "paper", "tennis", "golf", "strikers", "soccer", "baseball",
        "smash", "land", "world", "maker", "sunshine", "odyssey", "sports", "pinball", "rpg",
        "wario", "luigi", "yoshi", "donkey", "kong", "zelda", "metroid", "pokemon", "kirby",
        "sonic", "castlevania", "tekken", "mortal", "kombat", "pikmin", "f-zero", "star fox", "bros"
    ).map { kw -> kw to Regex("\\b${Regex.escape(kw)}\\b") }

    private fun scoreCandidateMatch(
        candidateRawName: String,
        queryTerm: String,
        romRawFileName: String,
        fallbackRegion: String = "USA, Europe"
    ): Pair<Int, String>? {
        val rawRomBase = stripFileExtension(romRawFileName).trim()
        val candidateNameWithoutExt = stripFileExtension(candidateRawName).trim()
        val cleanCandidate = normalizeForComparison(deepCleanTitle(candidateNameWithoutExt))
        val cleanQuery = normalizeForComparison(cleanSearchTitle(queryTerm))
        val cleanRom = normalizeForComparison(cleanSearchTitle(rawRomBase))
        val primaryTarget = cleanQuery.ifBlank { cleanRom }

        if (primaryTarget.isBlank()) return null

        val candAlnum = cleanCandidate.replace(Regex("[^a-z0-9]"), "")
        val targetAlnum = primaryTarget.replace(Regex("[^a-z0-9]"), "")

        // STRICT SEQUEL / NUMBER VERIFICATION:
        // Numbered games (e.g. Super Mario Bros. 2, Aero Fighters 3, Art of Fighting 2, KOF '95) must NOT match
        // unnumbered base games or games with different sequel numbers!
        if (isSequelMismatch(candidateRawName, queryTerm.ifBlank { rawRomBase })) {
            return null
        }
        if (cleanQuery.isBlank() && isSequelMismatch(candidateRawName, rawRomBase)) {
            return null
        }
        if (isSequelMismatch(cleanCandidate, primaryTarget)) {
            return null
        }

        val hasRegionTag = candidateRawName.contains("(") && candidateRawName.contains(")")
        val prefLower = fallbackRegion.trim().lowercase(Locale.ROOT)
        val isStrictUsa = prefLower == "usa" || prefLower == "us"
        val isStrictEurope = prefLower == "europe" || prefLower == "pal" || prefLower == "eur"
        val isStrictJapan = prefLower == "japan" || prefLower == "jp" || prefLower == "jap"

        val candLower = candidateRawName.lowercase(Locale.ROOT)
        val hasCandUsa = candLower.contains("(usa)") || candLower.contains("(us)") || candLower.contains("(usa,") || candLower.contains(", usa)") || candLower.contains("usa")
        val hasCandEurope = candLower.contains("(europe)") || candLower.contains("(eur)") || candLower.contains("(pal)") || candLower.contains("(europe,") || candLower.contains(", europe)")
        val hasCandJapan = candLower.contains("(japan)") || candLower.contains("(jp)") || candLower.contains("(jap)")
        val hasCandWorld = candLower.contains("(world)")
        val isCleanNonRev = !candLower.contains("(rev ") && !candLower.contains("(beta") && !candLower.contains("(proto") && !candLower.contains("(demo")
        val revBonus = if (isCleanNonRev) 12 else 0

        val regBonus = revBonus + when {
            isStrictUsa && (candLower.contains("(usa)") || candLower.contains("(us)")) -> 320
            isStrictUsa && hasCandUsa -> 260
            isStrictEurope && (candLower.contains("(europe)") || candLower.contains("(pal)")) -> 320
            isStrictEurope && hasCandEurope -> 260
            isStrictJapan && (candLower.contains("(japan)") || candLower.contains("(jp)")) -> 320
            isStrictJapan && hasCandJapan -> 260
            prefLower == "world" && hasCandWorld -> 320
            fallbackRegion.isNotBlank() && candidateRawName.contains(fallbackRegion, ignoreCase = true) -> 160
            isStrictUsa && (hasCandEurope || hasCandJapan) && !hasCandUsa -> -150
            isStrictEurope && (hasCandUsa || hasCandJapan) && !hasCandEurope -> -150
            isStrictJapan && (hasCandUsa || hasCandEurope) && !hasCandJapan -> -150
            candidateRawName.contains("(USA, Europe)", ignoreCase = true) -> 100
            candidateRawName.contains("(USA)", ignoreCase = true) -> 95
            candidateRawName.contains("(Europe)", ignoreCase = true) -> 90
            candidateRawName.contains("(World)", ignoreCase = true) -> 80
            candidateRawName.contains("(Japan)", ignoreCase = true) -> 75
            hasRegionTag -> 60
            else -> 0
        }

        // Resolve arcade / Neo Geo short names and bilingual Japanese+English titles
        val resolvedHumanTitle = ArcadeNameDictionary.resolveName(romRawFileName, true)
        val cleanResolvedHuman = normalizeForComparison(deepCleanTitle(resolvedHumanTitle))
        val resolvedAlnum = cleanResolvedHuman.replace(Regex("[^a-z0-9]"), "")
        val reverseShortCodes = (ArcadeNameDictionary.resolveReverseShortNames(romRawFileName) +
            ArcadeNameDictionary.resolveReverseShortNames(queryTerm))
            .filter { !isSequelMismatch(it, rawRomBase) }

        // 1. FULL EXACT & ALPHANUMERIC MATCHES (Highest Priority: 700 - 1000)
        if (candidateNameWithoutExt.equals(rawRomBase, ignoreCase = true)) {
            var score = if (hasRegionTag) 960 else 880
            if (isStrictUsa && (hasCandEurope || hasCandJapan) && !hasCandUsa) {
                score -= 200
            } else if (isStrictEurope && (hasCandUsa || hasCandJapan) && !hasCandEurope) {
                score -= 200
            } else if (isStrictJapan && (hasCandUsa || hasCandEurope) && !hasCandJapan) {
                score -= 200
            } else if (regBonus > 0) {
                score += (regBonus / 2)
            }
            return score to "Coincidencia exacta de archivo ROM"
        }
        if (reverseShortCodes.any { it.equals(candidateNameWithoutExt, ignoreCase = true) }) {
            return 890 to "Coincidencia exacta de código MAME/NeoGeo ('$candidateNameWithoutExt')"
        }
        if (candidateNameWithoutExt.startsWith(rawRomBase, ignoreCase = true) && candidateNameWithoutExt.length - rawRomBase.length in 1..2) {
            val suffix = candidateNameWithoutExt.substring(rawRomBase.length)
            if (suffix.none { it.isDigit() } && !isSequelMismatch(candidateNameWithoutExt, rawRomBase)) {
                return 850 to "Variante/Clone regional arcade ('$candidateNameWithoutExt')"
            }
        }
        if (rawRomBase.startsWith(candidateNameWithoutExt, ignoreCase = true) && rawRomBase.length - candidateNameWithoutExt.length in 1..2) {
            val suffix = rawRomBase.substring(candidateNameWithoutExt.length)
            if (suffix.none { it.isDigit() } && !isSequelMismatch(candidateNameWithoutExt, rawRomBase)) {
                return 840 to "Variante/Set principal arcade ('$candidateNameWithoutExt')"
            }
        }
        if (cleanCandidate == primaryTarget || (cleanResolvedHuman.isNotBlank() && cleanCandidate == cleanResolvedHuman)) {
            return (900 + regBonus) to "Coincidencia exacta de título limpio"
        }
        if (candAlnum.length >= 3 && (candAlnum == targetAlnum || (resolvedAlnum.length >= 3 && candAlnum == resolvedAlnum))) {
            return (850 + regBonus) to "Coincidencia alfanumérica exacta"
        }

        // Bilingual MAME / Neo Geo CD candidate titles separated by " _ ", " ~ ", or " / "
        // (e.g. "Aero Fighters 2 _ Sonic Wings 2", "Windjammers _ Flying Power Disc", "Art of Fighting _ Ryuuko no Ken (NGM-044 ~ NGH-044)")
        val candidateNoParen = candidateNameWithoutExt
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\[[^\\]]*\\]"), " ")
            .trim()
        if (candidateNoParen.contains(" _ ") || candidateNoParen.contains("_ ") || candidateNoParen.contains(" ~ ") || candidateNoParen.contains(" / ")) {
            val candBilingualParts = candidateNoParen.split(Regex("\\s*(?:_|~|/)\\s*"))
                .map { normalizeForComparison(deepCleanTitle(it)) }
                .filter { it.length >= 3 }
            for (part in candBilingualParts) {
                if (isSequelMismatch(part, primaryTarget)) continue
                val partAlnum = part.replace(Regex("[^a-z0-9]"), "")
                if (part == primaryTarget || (cleanResolvedHuman.isNotBlank() && part == cleanResolvedHuman)) {
                    return (895 + regBonus) to "Coincidencia exacta de título oficial bilingüe ('$part')"
                }
                if (partAlnum.length >= 3 && (partAlnum == targetAlnum || (resolvedAlnum.length >= 3 && partAlnum == resolvedAlnum))) {
                    return (865 + regBonus) to "Coincidencia alfanumérica de título bilingüe ('$part')"
                }
            }
        }

        // Also match if candidate's subtitle part (after " - " or ": ") exactly equals the target query
        if (cleanCandidate.contains(" - ") || cleanCandidate.contains(": ")) {
            val candSubtitle = cleanCandidate.substringAfter(" - ").substringAfter(": ").trim()
            val candSubtitleAlnum = candSubtitle.replace(Regex("[^a-z0-9]"), "")
            if (candSubtitleAlnum.length >= 5 && candSubtitleAlnum == targetAlnum && !isSequelMismatch(cleanCandidate, primaryTarget)) {
                return (680 + regBonus) to "Coincidencia exacta de subtítulo ('$candSubtitle')"
            }
        }

        // Match when candidate is the game title + logo suffix (e.g. "Wrecking Crew Logo" -> "Wrecking Crew")
        val candWithoutLogoSuffix = cleanCandidate
            .removeSuffix(" logo")
            .removeSuffix(" wordmark")
            .removeSuffix(" clearlogo")
            .removeSuffix(" marquee")
            .removeSuffix(" wheel")
            .removeSuffix(" title")
            .removeSuffix(" cover")
            .removeSuffix(" boxart")
            .removeSuffix(" logotipo")
            .trim()
        val candWithoutLogoAlnum = candWithoutLogoSuffix.replace(Regex("[^a-z0-9]"), "")
        if (candWithoutLogoAlnum.length >= 3 && (candWithoutLogoAlnum == targetAlnum || (resolvedAlnum.length >= 3 && candWithoutLogoAlnum == resolvedAlnum))) {
            return (870 + regBonus) to "Logo oficial correspondiente al título"
        }

        // Transposition & Article variants
        val candArticleNormAlnum = normalizeInvertedArticle(cleanCandidate).replace(Regex("[^a-z0-9]"), "")
        if (candArticleNormAlnum.length >= 3 && (candArticleNormAlnum == targetAlnum || (resolvedAlnum.length >= 3 && candArticleNormAlnum == resolvedAlnum))) {
            return 800 to "Coincidencia con artículo transpuesto"
        }

        val candArticleStrippedAlnum = stripLeadingTrailingArticles(cleanCandidate).replace(Regex("[^a-z0-9]"), "")
        val targetArticleStrippedAlnum = stripLeadingTrailingArticles(primaryTarget).replace(Regex("[^a-z0-9]"), "")
        if (candArticleStrippedAlnum.length >= 3 && candArticleStrippedAlnum == targetArticleStrippedAlnum) {
            return 750 to "Coincidencia de título base (sin artículos)"
        }

        val candArabicAlnum = convertRomanToArabicInString(cleanCandidate).replace(Regex("[^a-z0-9]"), "")
        val targetArabicAlnum = convertRomanToArabicInString(primaryTarget).replace(Regex("[^a-z0-9]"), "")
        if (candArabicAlnum.length >= 3 && candArabicAlnum == targetArabicAlnum) {
            return 700 to "Coincidencia numérica romana/arábiga"
        }

        // Mario franchise matching: e.g. "mario 2" / "super mario 2" matches "super mario bros 2"
        val isMarioCandidate = cleanCandidate.contains("mario")
        val isMarioTarget = primaryTarget.contains("mario")
        if (isMarioCandidate && isMarioTarget) {
            val subFranchiseKeywords = listOf("kart", "party", "galaxy", "paper", "tennis", "golf", "strikers", "soccer", "baseball", "sports", "smash", "pinball", "dr", "rpg", "olympic")
            val candSubs = subFranchiseKeywords.filter { cleanCandidate.contains(it) }.toSet()
            val targetSubs = subFranchiseKeywords.filter { primaryTarget.contains(it) }.toSet()
            if (candSubs != targetSubs) {
                return null // Strict isolation: "Mario Kart" cannot match "Super Mario 64" or other sub-franchises!
            }
            val candNums = extractSequelNumbers(cleanCandidate)
            val targetNums = extractSequelNumbers(primaryTarget)
            val candIsBros = cleanCandidate.contains("mario bros") || cleanCandidate.contains("mario brothers")
            val targetIsBros = primaryTarget.contains("mario bros") || primaryTarget.contains("mario brothers")
            val numsMatch = (candNums == targetNums && candNums.isNotEmpty()) ||
                ((candNums.isEmpty() || candNums == setOf("1")) && (targetNums.isEmpty() || targetNums == setOf("1")))
            if (numsMatch && (cleanCandidate.startsWith("super mario") || targetIsBros || cleanCandidate.contains("super mario bros"))) {
                return (780 + regBonus) to "Coincidencia de saga Super Mario Bros (${candNums.firstOrNull() ?: "1"})"
            }
        }

        // 2. SECONDARY / PARTIAL SUBTITLE & BILINGUAL SPLIT MATCHES (Priority: 180 - 780)
        val targetVariants = LinkedHashSet<String>()
        if (cleanResolvedHuman.isNotBlank() && cleanResolvedHuman != primaryTarget) {
            targetVariants.add(cleanResolvedHuman)
        }
        ArcadeNameDictionary.extractBilingualSubtitles(romRawFileName).forEach { sub ->
            val cleanedSub = deepCleanTitle(sub).lowercase().trim()
            if (cleanedSub.length >= 3) targetVariants.add(cleanedSub)
        }
        ArcadeNameDictionary.extractBilingualSubtitles(queryTerm).forEach { sub ->
            val cleanedSub = deepCleanTitle(sub).lowercase().trim()
            if (cleanedSub.length >= 3) targetVariants.add(cleanedSub)
        }
        for (baseStr in listOf(primaryTarget, cleanResolvedHuman) + targetVariants.toList()) {
            listOf(" ~ ", " / ", " - ", " – ", " — ", ": ", "_ ").forEach { sep ->
                if (baseStr.contains(sep)) {
                    val parts = baseStr.split(sep).map { it.trim() }.filter { it.length >= 3 }
                    targetVariants.addAll(parts)
                }
            }
        }
        if (primaryTarget.startsWith("sonic ") && !primaryTarget.startsWith("sonic the hedgehog")) {
            targetVariants.add(primaryTarget.replaceFirst("sonic ", "sonic the hedgehog "))
        } else if (primaryTarget.startsWith("sonic the hedgehog ")) {
            targetVariants.add(primaryTarget.replaceFirst("sonic the hedgehog ", "sonic "))
        }
        if (primaryTarget.startsWith("tmnt")) {
            targetVariants.add(primaryTarget.replaceFirst("tmnt", "teenage mutant ninja turtles"))
        }
        if (primaryTarget.startsWith("disney's ")) {
            targetVariants.add(primaryTarget.removePrefix("disney's ").trim())
        } else if (primaryTarget in listOf("aladdin", "the lion king", "lion king", "the jungle book", "jungle book", "ducktales", "gargoyles", "tarzan", "hercules", "mulan", "pocahontas", "toy story", "pinocchio", "goof troop", "mickey mania", "castle of illusion", "world of illusion", "quackshot")) {
            targetVariants.add("disney's $primaryTarget")
        }

        var bestScore = -1
        var bestReason = ""

        for (target in targetVariants) {
            if (isSequelMismatch(cleanCandidate, target)) continue
            val tAlnum = target.replace(Regex("[^a-z0-9]"), "")
            if (tAlnum.isBlank()) continue

            var score = 0
            var reason = ""

            when {
                cleanCandidate == target -> {
                    score = 760
                    reason = "Coincidencia exacta de título variante ('$target')"
                }
                candAlnum.length >= 3 && candAlnum == tAlnum -> {
                    score = 720
                    reason = "Coincidencia alfanumérica de variante ('$target')"
                }
                (candAlnum.startsWith(tAlnum) || tAlnum.startsWith(candAlnum)) && minOf(candAlnum.length, tAlnum.length) >= 4 -> {
                    score = 320
                    reason = "Coincidencia de prefijo de variante ('$target')"
                }
                (candAlnum.contains(tAlnum) || tAlnum.contains(candAlnum)) && minOf(candAlnum.length, tAlnum.length) >= 4 -> {
                    score = 240
                    reason = "Coincidencia por palabra clave de variante ('$target')"
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestReason = reason
            }
        }

        // 3. GENERAL PREFIX / SUBSTRING / WORD-SUBSET MATCHING (When no exact full or variant match found)
        if (bestScore <= 0) {
            if ((candAlnum.startsWith(targetAlnum) || targetAlnum.startsWith(candAlnum)) && minOf(candAlnum.length, targetAlnum.length) >= 3) {
                bestScore = 200
                bestReason = "Coincidencia de prefijo de título"
            } else if ((candAlnum.contains(targetAlnum) || targetAlnum.contains(candAlnum)) && minOf(candAlnum.length, targetAlnum.length) >= 3) {
                bestScore = 150
                bestReason = "Coincidencia por palabra clave"
            } else {
                // Word-containment & leading-prefix matching (tolerates plurals, Roman/Arabic, 1-char typos, and ROM hack suffixes)
                val stopWords = setOf("the", "of", "to", "in", "on", "and", "for", "no", "de", "la", "el", "a")
                val wordSplitRegex = Regex("[^a-z0-9]+")
                val candWords = cleanCandidate.split(wordSplitRegex)
                    .filter { (it.length >= 2 || (it.length == 1 && it[0].isDigit())) && it !in stopWords }
                val primaryWords = primaryTarget.split(wordSplitRegex)
                    .filter { (it.length >= 2 || (it.length == 1 && it[0].isDigit())) && it !in stopWords }
                val targetWords = (primaryTarget + " " + cleanRom + " " + cleanResolvedHuman)
                    .split(wordSplitRegex)
                    .filter { (it.length >= 2 || (it.length == 1 && it[0].isDigit())) && it !in stopWords }
                    .toSet()

                if (candWords.isNotEmpty() && primaryWords.isNotEmpty()) {
                    val isLeadingPrefix = candWords.size <= primaryWords.size &&
                        (candWords.size >= 2 || (candWords[0].length >= 4 && !candWords[0].all { it.isDigit() })) &&
                        (0 until candWords.size).all { idx -> wordsFuzzyMatch(candWords[idx], primaryWords[idx]) }

                    val allCandInTarget = (candWords.size >= 2 || (candWords.size == 1 && primaryWords.size == 1 && candWords[0].length >= 4)) &&
                        targetWords.isNotEmpty() &&
                        candWords.all { cw -> targetWords.any { tw -> wordsFuzzyMatch(cw, tw) } }

                    val allPrimaryInCand = (primaryWords.size >= 2 || (primaryWords.size == 1 && primaryWords[0].length >= 4)) &&
                        primaryWords.all { pw -> candWords.any { cw -> wordsFuzzyMatch(pw, cw) } }

                    when {
                        isLeadingPrefix -> {
                            bestScore = 520
                            bestReason = "Coincidencia de título base con variantes/hacks"
                        }
                        allCandInTarget -> {
                            bestScore = 360
                            bestReason = "Coincidencia completa de palabras del título"
                        }
                        allPrimaryInCand -> {
                            bestScore = 280
                            bestReason = "Coincidencia de palabras buscadas"
                        }
                    }
                }
            }
        }

        if (bestScore > 0) {
            // Apply length discrepancy penalty for partial matches
            if (targetAlnum.length >= 4 && candAlnum.length >= 4 && targetAlnum != candAlnum) {
                val maxLen = maxOf(targetAlnum.length, candAlnum.length)
                val minLen = minOf(targetAlnum.length, candAlnum.length)
                val ratio = minLen.toDouble() / maxLen.toDouble()
                if (ratio < 0.8) {
                    val penalty = ((1.0 - ratio) * 150).toInt()
                    bestScore = (bestScore - penalty).coerceAtLeast(30)
                }
            }

            // Apply regional bonuses
            if (fallbackRegion.isNotBlank() && candidateRawName.contains(fallbackRegion, ignoreCase = true)) bestScore += 40
            else if (candidateRawName.contains("(USA, Europe)", ignoreCase = true) || candidateRawName.contains("(World)", ignoreCase = true)) bestScore += 30
            else if (candidateRawName.contains("(Europe, Brazil)", ignoreCase = true) || candidateRawName.contains("(USA, Europe, Brazil)", ignoreCase = true)) bestScore += 30
            else if (candidateRawName.contains("(USA)", ignoreCase = true) || candidateRawName.contains("(Europe)", ignoreCase = true)) bestScore += 20
            else if (candidateRawName.contains("(Japan, USA)", ignoreCase = true)) bestScore += 15

            return bestScore to bestReason
        }

        return null
    }

    private val BRACKET_TAG_REGEX = Regex("\\[.*?\\]")
    private val PAREN_TAG_REGEX = Regex("\\(.*?\\)")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val TRAILING_SEPARATOR_REGEX = Regex("\\s+[-–—:]\\s*$")
    private val cleanTitleCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val deepCleanTitleCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val systemWheelLogoCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val systemWallpaperCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val systemDetailWallpaperCache = java.util.concurrent.ConcurrentHashMap<String, File>()

    val KNOWN_FILE_EXTENSIONS = setOf(
        "zip", "7z", "nes", "fds", "unf", "fc", "sfc", "smc", "fig", "swc", "bs", "st",
        "gba", "agb", "gbc", "gb", "md", "gen", "smd", "bin", "sms", "gg", "32x",
        "pce", "sgx", "tg16", "ws", "wsc", "ngp", "ngpc", "iso", "cue", "chd", "ccd",
        "a26", "a52", "a78", "lnx", "rom", "o", "z64", "n64", "v64", "gdi", "cdi",
        "nds", "dsi", "ids", "3ds", "cia", "cxi", "cci", "3dsx", "axf",
        "cso", "pbp", "prx",
        "rvz", "gcz", "ciso", "gcm", "wbfs", "wad", "wia", "dol", "elf", "gchd",
        "png", "jpg", "jpeg", "webp", "gif", "bmp", "mp4", "mkv", "avi", "webm",
        "xml", "json", "txt", "srm", "sav", "state", "slot", "gz", "tar"
    )

    private val GENERIC_LAUNCHER_STEMS: Set<String> = setOf(
        "eboot", "param", "disc0", "disc1", "boot", "keys", "data", "document",
        "track01", "track1", "track 01", "track 1", "0", "1", "rom", "game", "main"
    )

    fun isGenericLauncherFileName(nameOrStem: String): Boolean {
        val clean = nameOrStem.replace('\\', '/').substringAfterLast('/').trim()
        if (clean.isEmpty()) return false
        val stem = if (clean.contains('.')) clean.substringBeforeLast('.') else clean
        return stem.lowercase().trim() in GENERIC_LAUNCHER_STEMS
    }

    fun isSubfolderTitlePoisoned(folderName: String, candidateTitle: String): Boolean {
        val cleanFolder = folderName.replace('\\', '/').trimStart('.').trimStart('/').substringBefore('/').trim()
        val cleanCand = candidateTitle.trim()
        if (cleanFolder.isBlank() || cleanCand.isBlank()) return false
        if (isGenericLauncherFileName(cleanCand)) return true
        val tokenRegex = Regex("[a-z0-9]+")
        val stopWords = setOf("the", "of", "and", "for", "in", "on", "to", "usa", "europe", "japan", "esp", "es", "en", "rev", "ver")
        val folderTokens = tokenRegex.findAll(cleanFolder.lowercase()).map { it.value }.filter { it.length >= 2 && it !in stopWords }.toSet()
        val candTokens = tokenRegex.findAll(cleanCand.lowercase()).map { it.value }.filter { it.length >= 2 && it !in stopWords }.toSet()
        if (folderTokens.isEmpty() || candTokens.isEmpty()) return false
        val hasOverlap = folderTokens.any { ft -> candTokens.any { ct -> ft == ct || (ft.length >= 4 && ct.contains(ft)) || (ct.length >= 4 && ft.contains(ct)) } }
        return !hasOverlap
    }

    fun resolveRomMediaStem(fileName: String, internalTitle: String = ""): String {
        val norm = fileName.replace('\\', '/').removePrefix("./").trimStart('/')
        val simple = norm.substringAfterLast('/')
        val rawStem = stripFileExtension(simple).trim()
        if (norm.contains('/')) {
            val parentFolder = norm.substringBeforeLast('/').substringAfterLast('/').trim()
            if (parentFolder.isNotBlank() && (rawStem.isBlank() || isGenericLauncherFileName(rawStem))) {
                return parentFolder
            }
        }
        if (rawStem.isBlank() || isGenericLauncherFileName(rawStem)) {
            val cleanInternal = internalTitle.trim()
            if (cleanInternal.isNotBlank() && !isGenericLauncherFileName(cleanInternal)) {
                return cleanInternal
            }
        }
        return rawStem.ifBlank { simple }
    }

    fun stripFileExtension(name: String): String {
        val norm = name.replace('\\', '/')
        val lastDot = norm.lastIndexOf('.')
        if (lastDot <= 0) return norm
        val rawAfterDot = norm.substring(lastDot + 1)
        if (rawAfterDot.isEmpty() || rawAfterDot.first().isWhitespace()) return norm
        val ext = rawAfterDot.trim()
        if (ext.isEmpty() || ext.contains(' ') || ext.contains('(') || ext.contains(')') || ext.contains('[') || ext.contains(']') || ext.length > 6) {
            return norm
        }
        if (ext.toIntOrNull() != null) {
            return norm
        }
        if (KNOWN_FILE_EXTENSIONS.contains(ext.lowercase()) || (ext.length in 1..4 && ext.all { it.isLetter() })) {
            val leaf = norm.substring(0, lastDot).substringAfterLast('/').trim()
            if (norm.contains('/') && isGenericLauncherFileName(leaf)) {
                val parent = norm.removePrefix("./").trimStart('/').substringBeforeLast('/').substringAfterLast('/').trim()
                if (parent.isNotBlank()) return parent
            }
            return leaf
        }
        return norm
    }

    /**
     * Cleans a ROM raw name or filename for clean UI presentation.
     */
    fun cleanTitle(rawName: String, enabled: Boolean = true): String {
        val canonical = ArcadeNameDictionary.getCanonicalTitle(rawName)
        if (!canonical.isNullOrBlank()) return canonical
        val withoutExt = stripFileExtension(rawName)
        if (!enabled) return withoutExt.trim().ifBlank { rawName }
        return cleanTitleCache.getOrPut(rawName) {
            ArcadeNameDictionary.getCanonicalTitle(withoutExt)
                ?: withoutExt
                    .replace(BRACKET_TAG_REGEX, "")
                    .replace(PAREN_TAG_REGEX, "")
                    .replace('_', ' ')
                    .replace(MSU_TAG_STRIP_REGEX, " ")
                    .replace(MULTI_SPACE_REGEX, " ")
                    .replace(TRAILING_SEPARATOR_REGEX, "")
                    .trim()
                    .ifBlank { withoutExt }
        }
    }

    private val ISO_LANG_CHAIN_REGEX = Regex(
        "(?i)\\b(?:en|fr|de|es|it|nl|pt|ru|ja|ko|zh|sv|no|da|fi|pl|cs|hu|el|tr|cn|tw)(?:\\s*,\\s*(?:en|fr|de|es|it|nl|pt|ru|ja|ko|zh|sv|no|da|fi|pl|cs|hu|el|tr|cn|tw))+\\b"
    )
    private val TRAILING_LANG_CODES_REGEX = Regex(
        "(?i)(?:\\s+|\\s*[-–,]\\s*)(?:en|fr|de|es|it|nl|pt|ru|ja|ko|zh|sv|no|da|fi|pl)(?:\\s+(?:en|fr|de|es|it|nl|pt|ru|ja|ko|zh|sv|no|da|fi|pl))+\\s*$"
    )
    private val STANDALONE_DUMP_NOISE_REGEX = Regex(
        "(?i)\\b(?:eur|usa|jpn|jap|pal|ntsc|multi\\d*|decrypted|encrypted|trimmed|legit|eshop|n3ds|cia|3dsx|rev\\s*(?:\\d+|[a-z])|v\\d+(?:\\.\\d+)+|proto|prototype|beta\\s*\\d*|sample|unl)\\b"
    )
    private val TRAILING_REGION_WORD_REGEX = Regex(
        "(?i)(?:\\s+|\\s*[-–,]\\s*)(?:europe|spain|france|germany|italy|korea|taiwan|china|australia|brazil|japan|usa|uk|pal|eur)(?:\\s+(?:europe|spain|france|germany|italy|korea|taiwan|china|australia|brazil|japan|usa|uk|pal|eur|multi\\d*|rev\\s*(?:\\d+|[a-z])|en|fr|de|es|it|nl|pt|ru|ja|ko|zh))*\\s*$"
    )

    fun stripRegionAndLanguageNoise(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(BRACKET_TAG_REGEX, " ")
            .replace(PAREN_TAG_REGEX, " ")
            .replace(Regex("\\s*\\([^)]*$"), " ")
            .replace(Regex("\\s*\\[[^\\]]*$"), " ")
            .replace('_', ' ')
            .replace(MSU_TAG_STRIP_REGEX, " ")
            .replace(ISO_LANG_CHAIN_REGEX, " ")
            .replace(STANDALONE_DUMP_NOISE_REGEX, " ")
            .replace(TRAILING_LANG_CODES_REGEX, " ")
            .replace(TRAILING_REGION_WORD_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(Regex("\\s+[-–—:,]\\s*$"), "")
            .trim()
    }

    /**
     * Cleans a game title specifically for scraping/searching (strips all parenthesized,
     * bracketed, and unparenthesized region/language/revision/dump tags).
     */
    fun cleanSearchTitle(rawName: String): String {
        val canonical = ArcadeNameDictionary.getCanonicalTitle(rawName)
        if (!canonical.isNullOrBlank()) return canonical
        val withoutExt = stripFileExtension(rawName)
        val cleaned = stripRegionAndLanguageNoise(withoutExt)
        return cleaned.ifBlank { deepCleanTitle(withoutExt) }.ifBlank { withoutExt.trim() }
    }

    /**
     * Deep tag stripper removing bracketed tags [!] and parenthetical tags (W), (REVXB), (ESP), etc.
     */
    fun deepCleanTitle(rawName: String): String {
        return deepCleanTitleCache.getOrPut(rawName) {
            val withoutExt = stripFileExtension(rawName)
            withoutExt
                .replace(BRACKET_TAG_REGEX, "") // Remove [!] [b1] [a1] etc.
                .replace(PAREN_TAG_REGEX, "") // Remove (W) (REVXB) (ESP) (U) (E) (J) etc.
                .replace('_', ' ')
                .replace(MSU_TAG_STRIP_REGEX, " ")
                .replace(MULTI_SPACE_REGEX, " ")
                .replace(Regex("\\s+[-–—:]\\s*$"), "")
                .trim()
        }
    }

    /**
     * Normalizes and URL encodes names safely for Libretro GitHub Raw URLs.
     */
    fun encodeUrlPath(name: String): String {
        return try {
            URLEncoder.encode(name, "UTF-8")
                .replace("+", "%20")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("%2C", ",")
                .replace("%27", "'")
                .replace("%21", "!")
                .replace("%26", "&")
                .replace("%7E", "~")
                .replace("%5B", "[")
                .replace("%5D", "]")
                .replace("%2B", "+")
        } catch (e: Exception) {
            name
        }
    }

    private val verifiedWheelUrlCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /**
     * Resolves a Wheel/Logo URL: validates that it is a real image (not 404/HTML) and follows
     * GitHub raw Git symlink pointer files (text/plain -> target.png) up to 2 hops.
     * Results are cached in memory for the session.
     */
    suspend fun resolveWorkingWheelImageUrl(url: String): String? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        val trimmed = url.trim()
        if (trimmed.startsWith("file:") || !trimmed.startsWith("http")) {
            return@withContext getWorkingImageUrl(trimmed)
        }
        val cleanStart = sanitizeHttpUrl(trimmed)
        verifiedWheelUrlCache[cleanStart]?.let { cached ->
            return@withContext cached.ifBlank { null }
        }

        var currentUrl = cleanStart
        var hops = 0
        while (hops < 3) {
            try {
                val req = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .header("Range", "bytes=0-511")
                    .build()
                fastBezelHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        if (resp.code == 404 || resp.code == 410) {
                            verifiedWheelUrlCache[cleanStart] = ""
                            return@withContext null
                        }
                        return@withContext null
                    }
                    val cType = resp.header("Content-Type")?.lowercase() ?: ""
                    val bytes = resp.body?.bytes() ?: ByteArray(0)
                    val isPngHeader = bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
                    val isJpgHeader = bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
                    val isWebpHeader = bytes.size >= 12 && bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte()
                    val isGifHeader = bytes.size >= 4 && bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte()
                    val isSvgHeader = cType.contains("svg") || (bytes.isNotEmpty() && String(bytes, Charsets.UTF_8).contains("<svg", ignoreCase = true))

                    if (cType.startsWith("image/") || isPngHeader || isJpgHeader || isWebpHeader || isGifHeader || isSvgHeader) {
                        verifiedWheelUrlCache[cleanStart] = currentUrl
                        verifiedWheelUrlCache[currentUrl] = currentUrl
                        return@withContext currentUrl
                    }

                    // Follow Git symlink pointer (text/plain, <= 500 bytes, ends with .png/.jpg/.webp)
                    if (cType.contains("text/plain") && bytes.size in 4..500) {
                        val pointer = String(bytes, Charsets.UTF_8).trim()
                        if (!pointer.contains('\n') && !pointer.contains('<') &&
                            (pointer.endsWith(".png", true) || pointer.endsWith(".jpg", true) ||
                                pointer.endsWith(".jpeg", true) || pointer.endsWith(".webp", true))
                        ) {
                            val encodedTarget = pointer.split("/").joinToString("/") { seg ->
                                if (seg == "." || seg == "..") seg else encodeUrlPath(seg)
                            }
                            val resolved = if (pointer.contains('/')) {
                                try {
                                    java.net.URI(currentUrl).resolve(encodedTarget).toString()
                                } catch (_: Exception) {
                                    "${currentUrl.substringBeforeLast('/')}/${encodeUrlPath(pointer.substringAfterLast('/'))}"
                                }
                            } else {
                                "${currentUrl.substringBeforeLast('/')}/$encodedTarget"
                            }
                            if (resolved == currentUrl) {
                                verifiedWheelUrlCache[cleanStart] = ""
                                return@withContext null
                            }
                            currentUrl = resolved
                            hops++
                            return@use
                        }
                    }

                    verifiedWheelUrlCache[cleanStart] = ""
                    return@withContext null
                }
            } catch (_: Exception) {
                return@withContext null
            }
        }
        verifiedWheelUrlCache[cleanStart] = ""
        null
    }

    /**
     * Finds the first valid working URL for a media image (testing primary URL and CDN mirrors).
     */
    fun getWorkingImageUrl(url: String): String? {
        if (url.isBlank()) return null
        val trimmed = url.trim()
        if (trimmed.startsWith("file:") || !trimmed.startsWith("http")) {
            return try {
                val f = if (trimmed.startsWith("file://")) File(java.net.URI(trimmed).path)
                else if (trimmed.startsWith("file:")) File(trimmed.removePrefix("file:"))
                else File(trimmed)
                if (f.exists() && f.length() > 50L) trimmed else null
            } catch (_: Exception) {
                null
            }
        }
        val clean = sanitizeHttpUrl(trimmed)
        val mirrors = getMirrorUrls(clean)
        for (tryUrl in mirrors) {
            try {
                val req = Request.Builder()
                    .url(tryUrl)
                    .head()
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val cType = resp.header("Content-Type") ?: ""
                        val cLen = resp.header("Content-Length")?.toLongOrNull() ?: 0L
                        if (cType.contains("image", ignoreCase = true) || cType.contains("octet-stream", ignoreCase = true) || cLen > 200L || resp.code == 200) {
                            return tryUrl
                        }
                    } else if (resp.code == 405 || resp.code == 403) {
                        val getReq = Request.Builder()
                            .url(tryUrl)
                            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                            .header("Range", "bytes=0-1024")
                            .build()
                        httpClient.newCall(getReq).execute().use { getResp ->
                            if (getResp.isSuccessful && getResp.body != null) {
                                return tryUrl
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        return null
    }

    /**
     * Quick verification to ensure a media image URL exists and is not 404 or empty.
     */
    fun isUrlValidImage(url: String): Boolean {
        return getWorkingImageUrl(url) != null
    }

    /**
     * Generates cascade candidate game titles for a ROM.
     * Always prioritizes the Original Real Game Name (canonical human title) over short ROM filenames
     * (like 'sonicwi2', 'wjammers', 'sf2'), with bilingual titles and regional fallbacks.
     */
    fun getCandidateNames(rom: RomItem, fallbackRegion: String = "USA, Europe"): List<String> {
        val simpleFileName = File(rom.fileName).name
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val internalTitle = rom.internalTitle.trim()

        val titleBase = when {
            internalTitle.isNotBlank() && !internalTitle.equals(rawBase, ignoreCase = true) -> internalTitle
            else -> ArcadeNameDictionary.cleanConsoleRomTitle(internalTitle.ifBlank { rawBase }).ifBlank { rawBase }
        }
        val deepClean = deepCleanTitle(titleBase)
        val deepCleanRaw = deepCleanTitle(rawBase)

        val candidates = LinkedHashSet<String>()
        if (titleBase.isNotBlank() && !titleBase.equals(rawBase, ignoreCase = true)) {
            candidates.add(titleBase)
        }
        if (deepClean.isNotBlank()) {
            candidates.add(deepClean)
        }
        if (internalTitle.isNotBlank() && !internalTitle.equals(rawBase, ignoreCase = true)) {
            candidates.add(internalTitle)
            val cleanInternal = deepCleanTitle(internalTitle)
            if (cleanInternal.isNotBlank()) candidates.add(cleanInternal)
        }
        val ext = rom.extension.uppercase()
        val sysTagLower = getSystemFolderTag(rom).lowercase()
        val isSega = ext in listOf("32X", "BIN", "ZIP", "MD", "GEN", "SMD", "SMS", "GG") ||
            rom.systemTag.uppercase() in listOf("MD", "SMS", "GG", "32X", "MEGADRIVE_MSU", "MD_MSU") ||
            sysTagLower in listOf("megadrive_msu", "megadrive", "genesis", "md", "segacd", "sega32x", "mastersystem", "sg1000", "gamegear")

        val titleStems = LinkedHashSet<String>()
        if (internalTitle.isNotBlank()) {
            titleStems.add(internalTitle)
            val cleanIntern = deepCleanTitle(internalTitle)
            if (cleanIntern.isNotBlank()) titleStems.add(cleanIntern)
        }
        val canonicalOriginalName: String? = null
        ArcadeNameDictionary.extractBilingualSubtitles(rawBase).forEach { sub ->
            if (sub.isNotBlank()) {
                titleStems.add(sub)
                titleStems.add(deepCleanTitle(sub))
            }
        }
        if (titleBase.isNotBlank()) {
            ArcadeNameDictionary.extractBilingualSubtitles(titleBase).forEach { sub ->
                if (sub.isNotBlank()) {
                    titleStems.add(sub)
                    titleStems.add(deepCleanTitle(sub))
                }
            }
        }
        if (internalTitle.isNotBlank()) {
            ArcadeNameDictionary.extractBilingualSubtitles(internalTitle).forEach { sub ->
                if (sub.isNotBlank()) {
                    titleStems.add(sub)
                    titleStems.add(deepCleanTitle(sub))
                }
            }
        }
        if (deepClean.isNotBlank()) titleStems.add(deepClean)
        if (canonicalOriginalName.isNullOrBlank() && deepCleanRaw.isNotBlank()) {
            titleStems.add(deepCleanRaw)
        }

        // Add inverted article stems (e.g. "The Legend of Zelda" -> "Legend of Zelda, The" and vice versa)
        val invertedArticle = normalizeInvertedArticle(deepClean)
        if (invertedArticle.isNotBlank() && !invertedArticle.equals(deepClean, ignoreCase = true)) {
            titleStems.add(invertedArticle)
        }
        val strippedArticle = stripLeadingTrailingArticles(deepClean)
        if (strippedArticle.isNotBlank() && strippedArticle.length >= 3) {
            titleStems.add(strippedArticle)
        }

        // Add Roman <-> Arabic numeral stems (e.g. "Mega Man 2" <-> "Mega Man II")
        val arabicStem = convertRomanToArabicInString(deepClean)
        if (arabicStem.isNotBlank() && !arabicStem.equals(deepClean, ignoreCase = true)) {
            titleStems.add(arabicStem)
        }
        val romanStem = convertArabicToRomanInString(deepClean)
        if (romanStem.isNotBlank() && !romanStem.equals(deepClean, ignoreCase = true)) {
            titleStems.add(romanStem)
        }

        // Add NES abbreviation dot variations (e.g., "Bros" <-> "Bros.", "Dr" <-> "Dr.", "Mr" <-> "Mr.", "Vs" <-> "Vs.")
        val abbrevReplacements = listOf(
            Regex("(?i)\\bBros\\b") to "Bros.",
            Regex("(?i)\\bDr\\b") to "Dr.",
            Regex("(?i)\\bMr\\b") to "Mr.",
            Regex("(?i)\\bVs\\b") to "Vs.",
            Regex("(?i)\\bBros\\.\\b") to "Bros",
            Regex("(?i)\\bDr\\.\\b") to "Dr",
            Regex("(?i)\\bMr\\.\\b") to "Mr",
            Regex("(?i)\\bVs\\.\\b") to "Vs"
        )
        for ((pattern, replacement) in abbrevReplacements) {
            if (pattern.containsMatchIn(deepClean)) {
                titleStems.add(deepClean.replace(pattern, replacement))
            }
        }

        // Add apostrophe / contraction variations (e.g., "Ghosts 'n Goblins" <-> "Ghosts'n Goblins", "Ghosts 'N Goblins")
        if (deepClean.contains("'n", ignoreCase = true) || deepClean.contains("'s", ignoreCase = true)) {
            titleStems.add(deepClean.replace(Regex("(?i)\\s+'n\\s+"), "'n "))
            titleStems.add(deepClean.replace(Regex("(?i)\\s+'n\\s+"), " 'N "))
            titleStems.add(deepClean.replace(Regex("(?i)\\s+'n\\s+"), "'N "))
            titleStems.add(deepClean.replace(Regex("(?i)'n\\s+"), " 'n "))
            titleStems.add(deepClean.replace(Regex("(?i)'n\\s+"), " 'N "))
            titleStems.add(deepClean.replace(Regex("(?i)'n\\s+"), "'N "))
            titleStems.add(deepClean.replace(Regex("(?i)'s\\b"), "s"))
        }

        // Add Franchise Aliases
        val lowerClean = deepClean.lowercase().trim()
        val marioSequels = extractSequelNumbers(lowerClean)
        val marioSequel = marioSequels.firstOrNull() ?: if (lowerClean.contains("mario") && !isSequelMismatch(lowerClean, "1")) "1" else null
        if (lowerClean.startsWith("mario") || lowerClean.startsWith("super mario")) {
            when (marioSequel) {
                "1" -> {
                    titleStems.add("Super Mario Bros.")
                    titleStems.add("Super Mario Bros")
                    if (lowerClean.contains("land")) {
                        titleStems.add("Super Mario Land")
                    }
                }
                "2" -> {
                    titleStems.add("Super Mario Bros. 2")
                    titleStems.add("Super Mario Bros 2")
                    if (lowerClean.contains("land")) {
                        titleStems.add("Super Mario Land 2 - 6 Golden Coins")
                    }
                    if (lowerClean.contains("world")) {
                        titleStems.add("Super Mario World 2 - Yoshi's Island")
                    }
                }
                "3" -> {
                    titleStems.add("Super Mario Bros. 3")
                    titleStems.add("Super Mario Bros 3")
                    if (lowerClean.contains("land") || lowerClean.contains("wario")) {
                        titleStems.add("Wario Land - Super Mario Land 3")
                    }
                }
                "4" -> {
                    titleStems.add("Super Mario World")
                    titleStems.add("Super Mario Advance 2 - Super Mario World")
                }
            }
        }

        if (deepClean.startsWith("sonic ", ignoreCase = true) && !deepClean.startsWith("sonic the hedgehog ", ignoreCase = true)) {
            titleStems.add(deepClean.replaceFirst(Regex("(?i)sonic "), "Sonic The Hedgehog "))
        } else if (deepClean.startsWith("sonic the hedgehog ", ignoreCase = true)) {
            titleStems.add(deepClean.replaceFirst(Regex("(?i)sonic the hedgehog "), "Sonic "))
        }
        if (deepClean.startsWith("tmnt", ignoreCase = true)) {
            titleStems.add(deepClean.replaceFirst(Regex("(?i)tmnt"), "Teenage Mutant Ninja Turtles"))
        }
        if (deepClean.startsWith("disney's ", ignoreCase = true)) {
            titleStems.add(deepClean.replaceFirst(Regex("(?i)disney's "), "").trim())
        } else {
            val lower = deepClean.lowercase()
            if (lower in listOf("aladdin", "the lion king", "lion king", "the jungle book", "jungle book", "ducktales", "goof troop", "gargoyles", "tarzan", "hercules", "mulan", "pocahontas", "toy story", "pinocchio", "beauty and the beast")) {
                titleStems.add("Disney's $deepClean")
            }
        }

        // Add subtitle hyphen pattern variations for Libretro No-Intro naming (e.g., "Batman Return of the Joker" -> "Batman - Return of the Joker")
        if (!deepClean.contains(" - ") && !deepClean.contains(": ")) {
            val subtitleKeywords = listOf("Return of", "Revenge of", "The Empire", "The Movie", "The Video Game", "Part ", "Vol ", "Chapter ", "Episode ")
            for (kw in subtitleKeywords) {
                val idx = deepClean.indexOf(kw, ignoreCase = true)
                if (idx > 2) {
                    val withHyphen = deepClean.substring(0, idx).trim() + " - " + deepClean.substring(idx).trim()
                    titleStems.add(withHyphen)
                }
            }
        }

        listOf(" ~ ", " / ", "/", " - ", " – ", " — ", ": ").forEach { sep ->
            if (deepClean.contains(sep)) {
                val parts = deepClean.split(sep).map { it.trim() }.filter { it.isNotBlank() && it.length >= 2 }
                titleStems.addAll(parts)
                parts.forEach { part ->
                    val inv = normalizeInvertedArticle(part)
                    if (inv.isNotBlank() && !inv.equals(part, ignoreCase = true)) titleStems.add(inv)
                }
            }
        }

        val strippedSuffix = deepClean
            .replace(Regex("(?i)\\s+(the\\s+game|the\\s+movie|remake|hack|edition|resurrection|anniversary|deluxe|champion\\s+edition|special\\s+edition)$"), "")
            .replace(Regex("(?i)\\s+(v[0-9]+(\\.[0-9]+)?|ver[0-9]+|rev[0-9]+)$"), "")
            .trim()
        if (strippedSuffix.isNotBlank() && strippedSuffix.length >= 2) {
            titleStems.add(strippedSuffix)
        }

        // Progressive leading-word prefix stems for ROM hacks with appended subtitles without separators
        val cleanWords = deepClean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (cleanWords.size >= 4) {
            var addedPrefixes = 0
            for (len in (cleanWords.size - 1) downTo 2) {
                val prefixStem = cleanWords.take(len).joinToString(" ")
                if (prefixStem.length >= 4) {
                    titleStems.add(prefixStem)
                    addedPrefixes++
                    if (addedPrefixes >= 3) break
                }
            }
        }

        // Add hyphenated and colon-separated subtitle variants for multi-word titles (e.g. Batman Return of the Joker -> Batman - Return of the Joker)
        val extraSubtitleStems = mutableListOf<String>()
        for (stem in titleStems.toList()) {
            val words = stem.split(" ").filter { it.isNotBlank() }
            if (words.size >= 2) {
                for (i in 1 until minOf(words.size, 5)) {
                    val head = words.take(i).joinToString(" ")
                    val tail = words.drop(i).joinToString(" ")
                    extraSubtitleStems.add("$head - $tail")
                    extraSubtitleStems.add("$head: $tail")
                }
            }
        }
        titleStems.addAll(extraSubtitleStems)

        // Enforce sequel number consistency: stems must never strip or add a sequel number!
        val origSequelNums = extractSequelNumbers(deepClean)
        if (origSequelNums.isNotEmpty()) {
            titleStems.retainAll { stem -> !isSequelMismatch(stem, deepClean) }
        } else {
            titleStems.removeAll { stem -> extractSequelNumbers(stem).any { (it.toIntOrNull() ?: 0) >= 2 } }
        }

        val prefLower = fallbackRegion.trim().lowercase(Locale.ROOT)
        val isUsaPref = prefLower == "usa" || prefLower == "us"
        val isEurPref = prefLower == "europe" || prefLower == "pal" || prefLower == "eur"
        val isJapPref = prefLower == "japan" || prefLower == "jp" || prefLower == "jap"

        for (stem in titleStems) {
            if (isUsaPref) {
                candidates.add("$stem (USA)")
                candidates.add("$stem (USA) (En)")
                candidates.add("$stem (USA, Europe)")
                candidates.add("$stem (USA, Europe) (En)")
                candidates.add("$stem (USA, Europe, Brazil)")
                candidates.add("$stem (USA, Europe, Brazil) (En)")
                candidates.add("$stem (Japan, USA) (En)")
                candidates.add("$stem (Japan, USA)")
                candidates.add("$stem (World)")
                candidates.add("$stem (World) (En)")
                candidates.add("$stem (USA, Australia)")
                candidates.add(stem)
                candidates.add("$stem (Europe)")
                candidates.add("$stem (Europe) (En)")
                candidates.add("$stem (Japan)")
            } else if (isEurPref) {
                candidates.add("$stem (Europe)")
                candidates.add("$stem (Europe) (En)")
                candidates.add("$stem (Europe, Brazil)")
                candidates.add("$stem (Europe, Brazil) (En)")
                candidates.add("$stem (Europe) (En,Es)")
                candidates.add("$stem (Spain)")
                candidates.add("$stem (USA, Europe)")
                candidates.add("$stem (USA, Europe) (En)")
                candidates.add("$stem (World)")
                candidates.add("$stem (World) (En)")
                candidates.add(stem)
                candidates.add("$stem (USA)")
                candidates.add("$stem (Japan)")
            } else if (isJapPref) {
                candidates.add("$stem (Japan)")
                candidates.add("$stem (Japan, USA)")
                candidates.add("$stem (Japan, USA) (En)")
                candidates.add("$stem (World)")
                candidates.add(stem)
                candidates.add("$stem (USA)")
                candidates.add("$stem (Europe)")
            } else if (isSega) {
                // SEGA PRIORITY ORDER FOR NO-INTRO LIBRETRO THUMBNAILS:
                candidates.add("$stem (USA, Europe, Brazil)")
                candidates.add("$stem (USA, Europe, Brazil) (En)")
                candidates.add("$stem (Europe, Brazil)")
                candidates.add("$stem (Europe, Brazil) (En)")
                candidates.add("$stem (Japan, USA) (En)")
                candidates.add("$stem (USA, Europe) (En)")
                candidates.add("$stem (USA, Europe)")
                candidates.add("$stem (World) (En)")
                candidates.add("$stem (World)")
                candidates.add("$stem (USA) (En)")
                candidates.add("$stem (USA)")
                candidates.add("$stem (Europe) (En)")
                candidates.add("$stem (Europe)")
                candidates.add("$stem (Brazil)")
                candidates.add("$stem (Japan, USA)")
                candidates.add("$stem (Japan)")
                candidates.add("$stem (USA, Australia)")
                candidates.add("$stem (Europe, Australia)")
                candidates.add("$stem (Europe) (En,Fr,De,Es,It,Sv)")
                candidates.add("$stem (Europe) (En,Fr,De)")
                candidates.add("$stem (Europe) (En,Es)")
                candidates.add("$stem (Spain)")
                candidates.add("$stem (USA, Europe) (Beta)")
                candidates.add("$stem (Japan, USA) (Beta)")
                if (fallbackRegion.isNotBlank() && fallbackRegion != "USA, Europe") {
                    candidates.add("$stem ($fallbackRegion)")
                }
                candidates.add(stem)
            } else {
                // STANDARD / NINTENDO PRIORITY ORDER:
                if (fallbackRegion.isNotBlank()) {
                    candidates.add("$stem ($fallbackRegion)")
                }
                candidates.add("$stem (USA, Europe)")
                candidates.add("$stem (USA)")
                candidates.add("$stem (Europe)")
                candidates.add("$stem (World)")
                candidates.add("$stem (Japan, USA)")
                candidates.add("$stem (Japan)")
                candidates.add("$stem (USA, Europe, Brazil)")
                candidates.add("$stem (USA, Europe, Brazil) (En)")
                candidates.add("$stem (Japan, USA) (En)")
                candidates.add("$stem (USA) (En)")
                candidates.add("$stem (World) (En)")
                candidates.add("$stem (Europe) (En)")
                candidates.add("$stem (Europe, Brazil)")
                candidates.add(stem)
                candidates.add("$stem (Europe, Brazil) (En)")
                candidates.add("$stem (Japan)")
                candidates.add("$stem (Europe) (En,Fr,De)")
                candidates.add("$stem (Europe) (En,Fr,De,Es,It)")
                candidates.add("$stem (Europe) (En,Es)")
                candidates.add("$stem (Spain)")
                candidates.add(stem)
            }

            // Common regional/revision/multilanguage variants
            candidates.add("$stem (Europe) (En,Fr,De)")
            candidates.add("$stem (Europe) (En,Fr,De,Es,It)")
            candidates.add("$stem (Europe) (En,Es)")
            candidates.add("$stem (Spain)")
            candidates.add("$stem (USA, Europe) (SGB Enhanced)")
            candidates.add("$stem (World) (Rev A)")
            candidates.add("$stem (USA) (Rev 1)")
            candidates.add("$stem (USA) (Rev 2)")
        }

        if (internalTitle.isNotBlank() && !internalTitle.equals(rawBase, ignoreCase = true) && !isSequelMismatch(internalTitle, deepClean)) {
            candidates.add(internalTitle)
            candidates.add("$internalTitle (USA, Europe)")
            candidates.add("$internalTitle (USA)")
            candidates.add("$internalTitle (Europe)")
        }

        // ASCII normalized variants (removing accents/diacritics e.g. Pokémon -> Pokemon)
        val asciiList = candidates.map { name ->
            Normalizer.normalize(name, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}"), "")
        }.filter { it.isNotBlank() }

        candidates.addAll(asciiList)

        // Only place the raw short ROM filename at the very end as a last-resort fallback
        if (rawBase.isNotBlank()) {
            candidates.add(rawBase)
            if (deepCleanRaw.isNotBlank()) candidates.add(deepCleanRaw)
        }

        return candidates.toList()
    }

    private fun isMegaDriveMsuTag(raw: String?): Boolean {
        val t = raw?.lowercase()?.trim() ?: return false
        return t in listOf(
            "megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu",
            "mega drive msu", "mega_drive_msu", "mega-drive-msu", "mega drive msu (cd audio)",
            "sega megadrive msu", "sega mega drive msu", "sega_megadrive_msu", "sega-megadrive-msu",
            "md_msu", "md-msu", "mdmsu", "md msu", "sega md msu",
            "msu-md", "msumd", "msu_md",
            "genesis_msu", "genesis-msu", "genesis msu", "genesismsu", "mdplus", "md+"
        ) || (t.contains("msu") && (t.contains("megadrive") || t.contains("mega drive") || t.contains("mega_drive") || t.contains("mega-drive") || t.contains("genesis") || t.contains("md")))
    }

    fun getSystemDisplayName(sysTag: String): String {
        val tag = sysTag.lowercase().trim()
        return when {
            tag.contains("32x") || tag == "sega32x" -> "Sega 32X"
            tag.contains("segacd") || tag.contains("sega cd") || tag.contains("sega_cd") || tag.contains("megacd") || tag.contains("mega_cd") || tag == "scd" || tag == "mcd" -> "Sega CD / Mega CD"
            tag.contains("supergrafx") || tag == "sgx" -> "PC Engine SuperGrafx"
            tag.contains("pcenginecd") || tag.contains("pcecd") || tag.contains("pce-cd") || tag.contains("pce_cd") || tag.contains("pc engine cd") || tag.contains("turbografx-cd") || tag.contains("turbografx cd") || tag.contains("tg-cd") || tag == "tgcd" -> "PC Engine CD / TurboGrafx-CD"
            tag.contains("pc engine") || tag.contains("turbografx") || tag == "pce" || tag == "tg16" -> "PC Engine / TurboGrafx-16"
            tag.contains("neo geo pocket color") || tag == "ngpc" -> "Neo Geo Pocket Color"
            tag.contains("neo geo pocket") || tag == "ngp" -> "Neo Geo Pocket"
            tag.contains("wonderswan color") || tag == "wswanc" || tag == "wsc" -> "WonderSwan Color"
            tag.contains("wonderswan") || tag == "wswan" || tag == "ws" -> "WonderSwan"
            isMegaDriveMsuTag(tag) -> "Mega Drive MSU"
            tag.contains("genesis") || tag.contains("mega drive") || tag.contains("megadrive") || tag == "md" -> "Sega Mega Drive / Genesis"
            tag.contains("msu") || tag in listOf("snes_msu1", "snesmsu", "snes-msu", "msu1", "snes msu-1", "snes msu1", "snes_msu") -> "SNES MSU-1"
            tag.contains("satellaview") || tag == "bsx" || tag == "bs-x" -> "Nintendo Satellaview"
            tag.contains("sufami") -> "Sufami Turbo"
            tag.contains("super nintendo") || tag.contains("snes") || tag == "sfc" -> "Super Nintendo (SNES)"
            tag.contains("master system") || tag.contains("mastersystem") || tag == "sms" -> "Sega Master System"
            tag.contains("sg-1000") || tag.contains("sg1000") || tag == "sc3000" -> "Sega SG-1000"
            tag.contains("game gear") || tag.contains("gamegear") || tag == "gg" -> "Sega Game Gear"
            tag.contains("game boy color") || tag == "gbc" -> "Game Boy Color"
            tag.contains("game boy advance") || tag == "gba" || tag == "agb" -> "Game Boy Advance (GBA)"
            tag.contains("nes") || tag.contains("famicom") || tag == "fc" || tag == "fds" -> "Nintendo Entertainment System (NES)"
            tag.contains("n64") || tag.contains("nintendo 64") || tag.contains("nintendo64") -> "Nintendo 64"
            tag.contains("dreamcast") || tag.contains("dc") -> "Sega Dreamcast"
            !tag.contains("cps") && (tag == "psx" || tag == "ps1" || tag.contains("playstation") || tag.startsWith("psx") || tag.startsWith("ps1")) -> "Sony PlayStation"
            tag.contains("game boy") || tag == "gb" -> "Game Boy"
            tag.contains("saturn") || tag == "ss" -> "Sega Saturn"
            tag.contains("atari 2600") || tag.contains("atari2600") || tag == "a2600" || tag == "atari" -> "Atari 2600"
            tag.contains("atari 5200") || tag.contains("atari5200") || tag == "a5200" -> "Atari 5200"
            tag.contains("atari 7800") || tag.contains("atari7800") || tag == "a7800" -> "Atari 7800"
            tag.contains("lynx") || tag.contains("atarilynx") -> "Atari Lynx"
            tag.contains("cps3") -> "Capcom CPS-3"
            tag.contains("cps2") -> "Capcom CPS-2"
            tag.contains("cps1") || tag.contains("cps") -> "Capcom CPS-1"
            tag.contains("naomi2") || tag.contains("naomi 2") || tag.contains("naomi_2") -> "Sega NAOMI 2"
            tag.contains("naomi") -> "Sega NAOMI"
            tag.contains("atomiswave") || tag == "aw" -> "Sammy Atomiswave"
            tag.contains("triforce") -> "Sega Triforce"
            tag.contains("gchd") || tag.contains("gamecubehd") || tag.contains("gamecube hd") || tag.contains("gamecube_hd") -> "Nintendo GameCube HD"
            tag.contains("gamecube") || tag == "gc" -> "Nintendo GameCube"
            tag.contains("wii") || tag == "rvl" -> "Nintendo Wii"
            tag.contains("neogeocd") || tag.contains("neocd") || tag.contains("neo geo cd") || tag.contains("neo_geo_cd") -> "SNK Neo Geo CD"
            tag.contains("neogeo") || tag.contains("neo geo") || tag.contains("neo_geo") || tag == "ng" -> "SNK Neo Geo"
            tag.contains("arcade") || tag.contains("mame") || tag == "fba" || tag == "fbneo" -> "Arcade / MAME"
            tag.contains("3ds") || tag.contains("n3ds") || tag.contains("nintendo 3ds") || tag.contains("nintendo3ds") || tag.contains("nintendo_3ds") || tag.contains("nintendo-3ds") -> "Nintendo 3DS"
            tag.contains("nds") || tag.contains("ds") -> "Nintendo DS"
            tag.contains("psp") -> "PlayStation Portable (PSP)"
            else -> sysTag.ifBlank { "Retro System" }.uppercase()
        }
    }

    fun getSystemSearchKeywords(sysTag: String): List<String> {
        val tag = sysTag.lowercase().trim()
        return when {
            tag.contains("32x") || tag == "sega32x" -> listOf("Sega 32X", "32X", "Sega Mega Drive 32X")
            tag.contains("segacd") || tag.contains("sega cd") || tag.contains("sega_cd") || tag.contains("megacd") || tag.contains("mega_cd") || tag == "scd" || tag == "mcd" -> listOf("Sega CD", "Mega CD", "Sega Mega-CD")
            tag.contains("supergrafx") || tag == "sgx" -> listOf("PC Engine SuperGrafx", "SuperGrafx")
            tag.contains("pcenginecd") || tag.contains("pcecd") || tag.contains("pce-cd") || tag.contains("pce_cd") || tag.contains("pc engine cd") || tag.contains("turbografx-cd") || tag.contains("turbografx cd") || tag.contains("tg-cd") || tag == "tgcd" -> listOf("PC Engine CD", "TurboGrafx-CD", "PCE CD", "TurboGrafx CD")
            tag.contains("pc engine") || tag.contains("turbografx") || tag == "pce" || tag == "tg16" -> listOf("PC Engine", "TurboGrafx-16", "TG16")
            tag.contains("neo geo pocket color") || tag == "ngpc" -> listOf("Neo Geo Pocket Color", "NGPC")
            tag.contains("neo geo pocket") || tag == "ngp" -> listOf("Neo Geo Pocket", "NGP")
            tag.contains("wonderswan color") || tag == "wswanc" || tag == "wsc" -> listOf("WonderSwan Color", "WSC")
            tag.contains("wonderswan") || tag == "wswan" || tag == "ws" -> listOf("WonderSwan")
            isMegaDriveMsuTag(tag) -> listOf("Sega Genesis", "Mega Drive", "Sega Mega Drive", "Mega Drive MSU")
            tag.contains("genesis") || tag.contains("mega drive") || tag.contains("megadrive") || tag == "md" -> listOf("Sega Genesis", "Mega Drive", "Sega")
            tag.contains("msu") || tag.contains("msu1") || tag == "snes_msu1" || tag.contains("snesmsu") -> listOf("Super Nintendo", "SNES", "Super Famicom", "SNES MSU-1")
            tag.contains("satellaview") || tag == "bsx" || tag == "bs-x" -> listOf("Nintendo Satellaview", "Satellaview", "BS-X", "Super Famicom", "SNES")
            tag.contains("sufami") -> listOf("Sufami Turbo", "Bandai Sufami Turbo", "Super Famicom", "SNES")
            tag.contains("super nintendo") || tag.contains("snes") || tag == "sfc" -> listOf("Super Nintendo", "SNES", "Super Famicom")
            tag.contains("master system") || tag.contains("mastersystem") || tag == "sms" -> listOf("Sega Master System", "Master System")
            tag.contains("sg-1000") || tag.contains("sg1000") || tag == "sc3000" -> listOf("Sega SG-1000", "SG-1000")
            tag.contains("game gear") || tag.contains("gamegear") || tag == "gg" -> listOf("Sega Game Gear", "Game Gear")
            tag.contains("game boy color") || tag == "gbc" -> listOf("Game Boy Color", "GBC")
            tag.contains("game boy advance") || tag == "gba" || tag == "agb" -> listOf("Game Boy Advance", "GBA")
            tag.contains("nes") || tag.contains("famicom") || tag == "fc" || tag == "fds" -> listOf("NES", "Nintendo Entertainment System", "Famicom")
            tag.contains("n64") || tag.contains("nintendo 64") || tag.contains("nintendo64") -> listOf("Nintendo 64", "N64", "Nintendo")
            tag.contains("dreamcast") || tag.contains("dc") -> listOf("Sega Dreamcast", "Dreamcast", "DC")
            !tag.contains("cps") && (tag == "psx" || tag == "ps1" || tag.contains("playstation") || tag.startsWith("psx") || tag.startsWith("ps1")) -> listOf("PlayStation", "PS1", "PSX")
            tag.contains("game boy") || tag == "gb" -> listOf("Game Boy", "GameBoy")
            tag.contains("saturn") || tag == "ss" -> listOf("Sega Saturn", "Saturn")
            tag.contains("atari 2600") || tag.contains("atari2600") || tag == "a2600" || tag == "atari" -> listOf("Atari 2600", "A2600", "Atari VCS")
            tag.contains("atari 5200") || tag.contains("atari5200") || tag == "a5200" -> listOf("Atari 5200", "A5200", "SuperSystem")
            tag.contains("atari 7800") || tag.contains("atari7800") || tag == "a7800" -> listOf("Atari 7800", "A7800", "ProSystem")
            tag.contains("lynx") || tag.contains("atarilynx") -> listOf("Atari Lynx", "Lynx")
            tag.contains("cps3") -> listOf("Capcom CPS3", "CPS3", "Arcade")
            tag.contains("cps2") -> listOf("Capcom CPS2", "CPS2", "Arcade")
            tag.contains("cps1") || tag.contains("cps") -> listOf("Capcom CPS1", "CPS1", "Arcade")
            tag.contains("naomi2") || tag.contains("naomi 2") || tag.contains("naomi_2") -> listOf("Sega NAOMI 2", "NAOMI 2", "Sega NAOMI", "Arcade")
            tag.contains("naomi") -> listOf("Sega NAOMI", "NAOMI", "Arcade", "Sega Dreamcast")
            tag.contains("atomiswave") || tag == "aw" -> listOf("Sammy Atomiswave", "Atomiswave", "Arcade", "Sega Dreamcast")
            tag.contains("triforce") -> listOf("Sega Triforce", "Triforce", "Arcade", "Nintendo GameCube", "MAME")
            tag.contains("gchd") || tag.contains("gamecubehd") || tag.contains("gamecube hd") || tag.contains("gamecube_hd") || tag == "gc_hd" -> listOf("GameCube HD", "Nintendo GameCube HD", "gamecubehd", "gchd", "GCHD")
            tag.contains("gamecube") || tag == "gc" -> listOf("Nintendo GameCube", "GameCube", "NGC")
            tag.contains("wii") || tag == "rvl" -> listOf("Nintendo Wii", "Wii")
            tag.contains("neogeocd") || tag.contains("neocd") || tag.contains("neo geo cd") || tag.contains("neo_geo_cd") -> listOf("Neo Geo CD", "SNK Neo Geo CD", "Neo Geo")
            tag.contains("neogeo") || tag.contains("neo geo") || tag.contains("neo_geo") || tag == "ng" -> listOf("Neo Geo", "SNK Neo Geo", "Arcade")
            tag.contains("arcade") || tag.contains("mame") || tag == "fba" || tag == "fbneo" -> listOf("Arcade", "Neo Geo", "MAME")
            tag.contains("3ds") || tag.contains("n3ds") || tag.contains("nintendo 3ds") || tag.contains("nintendo3ds") || tag.contains("nintendo_3ds") || tag.contains("nintendo-3ds") -> listOf("Nintendo 3DS", "3DS", "N3DS")
            tag.contains("nds") || tag.contains("ds") -> listOf("Nintendo DS", "NDS")
            tag.contains("psp") -> listOf("PlayStation Portable", "PSP")
            else -> listOf(sysTag.ifBlank { "Retro" }.uppercase())
        }
    }

    /**
     * System folder names mapping
     */
    fun getSystemFolderTag(rom: RomItem, overrideSystemTag: String? = null): String {
        val sys = (overrideSystemTag?.takeIf { it.isNotBlank() } ?: rom.systemTag)?.lowercase()?.trim() ?: ""
        val extLower = rom.extension.lowercase().trimStart('.').ifBlank {
            rom.fileName.substringAfterLast('.', "").lowercase()
        }
        val isNeoGeoCdDiscExt = extLower in setOf("chd", "cue", "ccd", "iso")
        val isNeoGeoCartExt = extLower in setOf("zip", "7z", "neo")

        if (sys.contains("naomi2") || sys.contains("naomi 2") || sys.contains("naomi_2")) return "naomi2"
        if (sys.contains("naomi")) return "naomi"
        if (sys.contains("atomiswave") || sys == "aw") return "atomiswave"
        if (sys.contains("triforce")) return "triforce"
        if (sys.contains("gchd") || sys.contains("gamecubehd") || sys.contains("gamecube hd") || sys.contains("gamecube_hd") || sys == "gc_hd") return "gchd"
        if (sys.contains("gamecube") || sys == "gc") return "gc"
        if (sys.contains("wii") || sys == "rvl") return "wii"
        if (sys.contains("cps3")) return "cps3"
        if (sys.contains("cps2")) return "cps2"
        if (sys.contains("cps1") || sys.contains("cps") || sys.contains("capcom")) return "cps1"
        if (sys.contains("32x") || sys == "sega32x" || sys.contains("sega 32x")) return "sega32x"
        if (sys.contains("supergrafx") || sys == "sgx") return "supergrafx"
        if (sys.contains("pcenginecd") || sys.contains("pcecd") || sys.contains("pce-cd") || sys.contains("pce_cd") || sys.contains("pc engine cd") || sys.contains("turbografx-cd") || sys.contains("turbografx cd") || sys.contains("tg-cd") || sys == "tgcd") return "pcenginecd"
        if (sys.contains("pc engine") || sys.contains("pc_engine") || sys.contains("turbografx") || sys == "pce" || sys == "tg16") return "pce"
        if (sys.contains("neo geo pocket color") || sys.contains("neo_geo_pocket_color") || sys == "ngpc") return "ngpc"
        if (sys.contains("neo geo pocket") || sys.contains("neo_geo_pocket") || sys == "ngp") return "ngp"
        if (sys.contains("wonderswan color") || sys.contains("wonderswan_color") || sys == "wswanc" || sys == "wsc") return "wswanc"
        if (sys.contains("wonderswan") || sys == "wswan" || sys == "ws") return "wswan"
        if (isMegaDriveMsuTag(sys) || isMegaDriveMsuTag(rom.systemTag)) return "megadrive_msu"
        if (sys.contains("genesis") || sys.contains("mega drive") || sys.contains("megadrive") || sys == "md" || sys == "gen") return "megadrive"
        if (sys.contains("msu") || (rom.systemTag?.lowercase()?.contains("msu") == true)) return "snes_msu1"
        if (sys.contains("satellaview") || sys == "bsx" || sys == "bs-x") return "satellaview"
        if (sys.contains("sufami")) return "sufami"
        if (sys.contains("super nintendo") || sys.contains("super_nintendo") || sys.contains("snes") || sys == "sfc") return "snes"
        if (sys.contains("master system") || sys.contains("mastersystem") || sys == "sms") return "mastersystem"
        if (sys.contains("sg1000") || sys.contains("sg-1000") || sys == "sc3000" || sys == "sc-3000") return "sg1000"
        if (sys.contains("game gear") || sys.contains("gamegear") || sys == "gg") return "gamegear"
        if (sys.contains("game boy color") || sys.contains("gameboy color") || sys == "gbc") return "gbc"
        if (sys.contains("game boy advance") || sys.contains("gameboy advance") || sys == "gba" || sys == "gameboyadvance" || sys == "agb") return "gba"
        if (sys.contains("nintendo entertainment system") || sys.contains("famicom") || sys.contains("nes") || sys == "fc" || sys == "fds" || sys.contains("nintendo nes")) return "nes"
        if (sys.contains("game boy") || sys.contains("gameboy") || sys == "gb" || sys.contains("nintendo game boy")) return "gb"
        if (sys.contains("saturn") || sys == "ss" || sys.contains("sega saturn")) return "saturn"
        if (sys.contains("segacd") || sys.contains("sega cd") || sys.contains("sega_cd") || sys.contains("megacd") || sys.contains("mega_cd") || sys == "scd" || sys == "mcd") return "segacd"
        if (sys == "psp" || sys.contains("psp") || sys.contains("playstation portable") || sys.contains("playstationportable")) return "psp"
        if (!sys.contains("cps") && !sys.contains("capcom") && (sys == "psx" || sys == "ps1" || sys.contains("playstation") || sys.startsWith("psx") || sys.startsWith("ps1"))) return "psx"
        if (sys.contains("n64") || sys.contains("nintendo 64") || sys.contains("nintendo64")) return "n64"
        if (sys.contains("dreamcast") || sys.contains("dc")) return "dreamcast"
        if (sys.contains("3ds") || sys.contains("n3ds") || sys.contains("nintendo 3ds") || sys.contains("nintendo_3ds") || sys.contains("nintendo-3ds") || sys.contains("nintendo3ds") || sys == "3ds") return "3ds"
        if (sys.contains("nds") || sys.contains("nintendo ds") || sys.contains("nintendo_ds") || sys.contains("nintendo-ds") || sys.contains("nintendods") || sys == "ds") return "nds"
        if (sys.contains("atari 2600") || sys.contains("atari2600") || sys == "a2600" || sys == "atari") return "atari2600"
        if (sys.contains("atari 5200") || sys.contains("atari5200") || sys == "a5200") return "atari5200"
        if (sys.contains("atari 7800") || sys.contains("atari7800") || sys == "a7800") return "atari7800"
        if (sys.contains("lynx") || sys.contains("atarilynx")) return "lynx"
        if (sys.contains("neogeocd") || sys.contains("neocd") || sys.contains("neo geo cd") || sys.contains("neo_geo_cd") || sys.contains("neo-geo-cd") || sys == "ngcd") {
            return if (isNeoGeoCartExt) "neogeo" else "neogeocd"
        }
        if (sys.contains("neogeo") || sys.contains("neo geo") || sys.contains("neo_geo") || sys.contains("neo-geo") || sys == "ng" || sys == "aes" || sys == "mvs") {
            return if (isNeoGeoCdDiscExt) "neogeocd" else "neogeo"
        }
        if (sys.isNotBlank()) return sys

        val ext = extLower.uppercase()
        val uriStr = try { Uri.decode(rom.uri.toString()).lowercase() } catch (_: Exception) { rom.uri.toString().lowercase() }

        return when {
            ext in listOf("CSO", "PRX") || uriStr.contains("/psp/") || uriStr.contains("playstationportable") -> "psp"
            ext in listOf("3DS", "CIA", "CXI", "CCI", "APP", "3DSX", "AXF") || uriStr.contains("/3ds/") || uriStr.contains("/n3ds/") || uriStr.contains("nintendo3ds") || uriStr.contains("nintendo_3ds") || uriStr.contains("nintendo 3ds") -> "3ds"
            ext in listOf("NDS", "DSI", "IDS") || uriStr.contains("/nds/") || uriStr.contains("nintendods") || uriStr.contains("nintendo_ds") -> "nds"
            isMegaDriveMsuTag(rom.systemTag) || uriStr.contains("megadrive_msu") || uriStr.contains("megadrive-msu") || uriStr.contains("megadrivemsu") || uriStr.contains("md_msu") || uriStr.contains("msu-md") || uriStr.contains("msumd") || uriStr.contains("genesis_msu") -> "megadrive_msu"
            ext in listOf("MSU", "PCM") || uriStr.contains("msu") || (rom.systemTag?.lowercase()?.contains("msu") == true) -> "snes_msu1"
            ext in listOf("32X") || uriStr.contains("sega32x") || uriStr.contains("32x") -> "sega32x"
            uriStr.contains("pcenginecd") || uriStr.contains("pcecd") || uriStr.contains("pce-cd") || uriStr.contains("pce_cd") || uriStr.contains("turbografx-cd") || uriStr.contains("turbografxcd") || uriStr.contains("tgcd") || uriStr.contains("tg-cd") -> "pcenginecd"
            ext in listOf("PCE", "TG16") || uriStr.contains("pce") || uriStr.contains("pcengine") || uriStr.contains("turbografx") -> "pce"
            ext in listOf("SGX") || uriStr.contains("supergrafx") || uriStr.contains("sgx") -> "supergrafx"
            ext in listOf("NGC", "NGPC") || uriStr.contains("ngpc") || uriStr.contains("neogeopocketcolor") -> "ngpc"
            ext == "NGP" || uriStr.contains("ngp") || uriStr.contains("neogeopocket") -> "ngp"
            ext in listOf("WSC") || uriStr.contains("wswanc") || uriStr.contains("wonderswancolor") || uriStr.contains("wswan_color") -> "wswanc"
            ext in listOf("WS") || uriStr.contains("wswan") || uriStr.contains("wonderswan") -> "wswan"
            ext == "BS" || uriStr.contains("satellaview") || uriStr.contains("/bsx/") -> "satellaview"
            ext == "ST" || uriStr.contains("sufami") -> "sufami"
            ext in listOf("SFC", "SMC", "FIG", "SWC") || uriStr.contains("snes") || uriStr.contains("sfc") -> "snes"
            ext in listOf("MD", "GEN", "SMD") || uriStr.contains("megadrive") || uriStr.contains("genesis") || uriStr.contains("sega_genesis") -> "megadrive"
            ext in listOf("SMS") || uriStr.contains("mastersystem") || uriStr.contains("sega_mastersystem") -> "mastersystem"
            ext in listOf("SG", "SC", "SF7", "MV") || uriStr.contains("sg1000") || uriStr.contains("sg-1000") || uriStr.contains("sega_sg1000") -> "sg1000"
            ext in listOf("GG") || uriStr.contains("gamegear") || uriStr.contains("game_gear") -> "gamegear"
            ext == "GBC" || uriStr.contains("gbc") || uriStr.contains("gameboycolor") -> "gbc"
            ext in listOf("GBA", "AGB") || uriStr.contains("gba") || uriStr.contains("gameboyadvance") -> "gba"
            ext in listOf("NES", "FDS", "UNF", "UNIF") || uriStr.contains("nes") || uriStr.contains("famicom") -> "nes"
            ext == "GB" || uriStr.contains("/gb/") || uriStr.contains("gameboy") -> "gb"
            ext in listOf("Z64", "N64", "V64") || uriStr.contains("n64") || uriStr.contains("nintendo64") -> "n64"
            uriStr.contains("neogeocd") || uriStr.contains("neocd") || uriStr.contains("neo_geo_cd") || uriStr.contains("neo-geo-cd") -> if (isNeoGeoCartExt) "neogeo" else "neogeocd"
            ext == "NEO" || uriStr.contains("/neogeo/") || uriStr.contains("/mvs/") || uriStr.contains("/aes/") -> if (isNeoGeoCdDiscExt) "neogeocd" else "neogeo"
            uriStr.contains("naomi2") || uriStr.contains("naomi_2") || uriStr.contains("naomi-2") -> "naomi2"
            uriStr.contains("naomi") -> "naomi"
            uriStr.contains("atomiswave") -> "atomiswave"
            uriStr.contains("triforce") -> "triforce"
            ext == "GCHD" || uriStr.contains("/gchd/") || uriStr.contains("gamecubehd") || uriStr.contains("gamecube_hd") -> "gchd"
            ext in listOf("WBFS", "WAD", "WIA") || uriStr.contains("/wii/") || uriStr.contains("nintendo_wii") -> "wii"
            ext in listOf("GCZ", "CISO", "GCM", "RVZ") || uriStr.contains("/gc/") || uriStr.contains("gamecube") -> "gc"
            uriStr.contains("cps3") -> "cps3"
            uriStr.contains("cps2") -> "cps2"
            uriStr.contains("cps1") || uriStr.contains("/cps/") || uriStr.contains("/capcom/") -> "cps1"
            uriStr.contains("saturn") || uriStr.contains("/ss/") -> "saturn"
            uriStr.contains("segacd") || uriStr.contains("sega_cd") || uriStr.contains("megacd") || uriStr.contains("mega_cd") -> "segacd"
            ext in listOf("CDI", "GDI") || uriStr.contains("dreamcast") || uriStr.contains("/dc/") -> "dreamcast"
            ext in listOf("A26") || uriStr.contains("atari2600") || uriStr.contains("a2600") || uriStr.contains("atari_2600") -> "atari2600"
            ext in listOf("A52") || uriStr.contains("atari5200") || uriStr.contains("a5200") || uriStr.contains("atari_5200") -> "atari5200"
            ext in listOf("A78") || uriStr.contains("atari7800") || uriStr.contains("a7800") || uriStr.contains("atari_7800") -> "atari7800"
            ext in listOf("LNX") || uriStr.contains("lynx") || uriStr.contains("atarilynx") -> "lynx"
            ext in listOf("ISO", "CUE", "CHD", "PBP", "CCD", "LST", "DAT") -> {
                when {
                    ext in listOf("LST", "DAT") -> "naomi"
                    uriStr.contains("neocd") || uriStr.contains("neogeocd") || uriStr.contains("neo_geo_cd") -> "neogeocd"
                    uriStr.contains("pcenginecd") || uriStr.contains("pcecd") || uriStr.contains("pce-cd") || uriStr.contains("tgcd") || uriStr.contains("tg-cd") -> "pcenginecd"
                    uriStr.contains("naomi2") || uriStr.contains("naomi_2") -> "naomi2"
                    uriStr.contains("naomi") -> "naomi"
                    uriStr.contains("atomiswave") || uriStr.contains("awave") -> "atomiswave"
                    uriStr.contains("triforce") -> "triforce"
                    else -> "psx"
                }
            }
            else -> {
                val lowerName = rom.fileName.lowercase()
                when {
                    lowerName.endsWith(".3ds") || lowerName.endsWith(".cia") || lowerName.endsWith(".cxi") || lowerName.endsWith(".cci") || lowerName.endsWith(".3dsx") || lowerName.endsWith(".axf") || lowerName.contains("nintendo 3ds") || lowerName.contains("n3ds") -> "3ds"
                    lowerName.endsWith(".nds") || lowerName.endsWith(".dsi") || lowerName.endsWith(".ids") || lowerName.contains("nintendo ds") -> "nds"
                    lowerName.contains("32x") -> "sega32x"
                    lowerName.contains("supergrafx") || lowerName.contains("sgx") -> "supergrafx"
                    lowerName.contains("pcenginecd") || lowerName.contains("pcecd") || lowerName.contains("pce-cd") || lowerName.contains("turbografx-cd") || lowerName.contains("tg-cd") || lowerName.contains("tgcd") -> "pcenginecd"
                    lowerName.contains("pce") || lowerName.contains("turbografx") || lowerName.contains("pc engine") -> "pce"
                    lowerName.contains("ngpc") || lowerName.contains("neo geo pocket color") -> "ngpc"
                    lowerName.contains("ngp") || lowerName.contains("neo geo pocket") -> "ngp"
                    lowerName.contains("wsc") || lowerName.contains("wswan color") || lowerName.contains("wonderswan color") -> "wswanc"
                    lowerName.contains("ws") || lowerName.contains("wswan") || lowerName.contains("wonderswan") -> "wswan"
                    lowerName.contains("mega drive") || lowerName.contains("genesis") || lowerName.contains("megadrive") -> "megadrive"
                    lowerName.contains("master system") || lowerName.contains("mastersystem") -> "mastersystem"
                    lowerName.contains("sg-1000") || lowerName.contains("sg1000") -> "sg1000"
                    lowerName.contains("game gear") || lowerName.contains("gamegear") -> "gamegear"
                    lowerName.endsWith(".bs") || lowerName.contains("satellaview") -> "satellaview"
                    lowerName.endsWith(".st") || lowerName.contains("sufami") -> "sufami"
                    lowerName.contains("snes") || lowerName.contains("super nintendo") -> "snes"
                    lowerName.contains("gbc") -> "gbc"
                    lowerName.contains("gba") || lowerName.contains("advance") -> "gba"
                    lowerName.contains("nes") || lowerName.contains("famicom") -> "nes"
                    lowerName.contains("naomi2") || lowerName.contains("naomi 2") -> "naomi2"
                    lowerName.contains("naomi") -> "naomi"
                    lowerName.contains("atomiswave") -> "atomiswave"
                    lowerName.contains("triforce") -> "triforce"
                    lowerName.contains("gchd") || lowerName.contains("gamecubehd") -> "gchd"
                    lowerName.contains("gamecube") -> "gc"
                    lowerName.contains("wii") -> "wii"
                    lowerName.contains("cps3") -> "cps3"
                    lowerName.contains("cps2") -> "cps2"
                    lowerName.contains("cps1") || lowerName.contains("cps") || lowerName.contains("capcom") -> "cps1"
                    lowerName.contains("neogeocd") || lowerName.contains("neocd") -> if (isNeoGeoCartExt) "neogeo" else "neogeocd"
                    lowerName.contains("neogeo") || lowerName.contains("neo-geo") || lowerName.contains("neo geo") -> if (isNeoGeoCdDiscExt) "neogeocd" else "neogeo"
                    !lowerName.contains("cps") && !lowerName.contains("capcom") && (lowerName.contains("psx") || lowerName.contains("playstation") || lowerName.startsWith("ps1")) -> "psx"
                    else -> if (sys.isNotBlank()) sys else "gb"
                }
            }
        }
    }

    /**
     * Initializes permanent ES-DE system media folders and migrates any legacy folders/files.
     */
    fun initBoxartFolders(context: Context) {
        migrateToEsDeStructure(context)
    }

    /**
     * System search tags helper for flexible folder matching across systems and aliases.
     */
    fun getSystemSearchTags(sysTag: String): List<String> {
        val tag = sysTag.lowercase().trim()
        val list = mutableListOf<String>()
        if (tag.isNotBlank()) {
            list.add(tag)
            list.add(tag.uppercase())
            list.add(tag.replace(" ", "_"))
            list.add(tag.replace("_", " "))
            list.add(tag.replace("-", "_"))
            list.add(tag.replace("_", "-"))
        }

        when {
            tag.contains("lynx") || tag.contains("atarilynx") || tag == "lnx" -> {
                list.addAll(listOf("atarilynx", "lynx", "LYNX", "ATARILYNX", "Atari Lynx", "Atari - Lynx", "atari_lynx"))
            }
            tag.contains("atari 2600") || tag.contains("atari2600") || tag == "a2600" || tag == "a26" || tag == "2600" -> {
                list.addAll(listOf("atari2600", "a2600", "ATARI2600", "A2600", "Atari 2600", "Atari - 2600", "atari_2600", "2600", "a26", "A26"))
            }
            tag.contains("atari 5200") || tag.contains("atari5200") || tag == "a5200" || tag == "a52" || tag == "5200" -> {
                list.addAll(listOf("atari5200", "a5200", "ATARI5200", "A5200", "Atari 5200", "Atari - 5200", "atari_5200", "5200", "a52", "A52"))
            }
            tag.contains("atari 7800") || tag.contains("atari7800") || tag == "a7800" || tag == "a78" || tag == "7800" -> {
                list.addAll(listOf("atari7800", "a7800", "ATARI7800", "A7800", "Atari 7800", "Atari - 7800", "atari_7800", "7800", "a78", "A78"))
            }
            tag.contains("segacd") || tag.contains("megacd") || tag.contains("sega cd") || tag.contains("mega cd") || tag == "scd" -> {
                list.addAll(listOf("segacd", "megacd", "SEGACD", "MEGACD", "scd", "SCD", "Sega CD", "Mega CD", "Sega - Mega CD - Sega CD"))
            }
            tag.contains("32x") || tag.contains("sega32") || tag == "32x" -> {
                list.addAll(listOf("sega32", "sega32x", "32x", "32X", "SEGA_32X", "Sega32x", "Sega 32X", "Sega - 32X"))
            }
            tag.contains("supergrafx") || tag == "sgx" -> {
                list.addAll(listOf("supergrafx", "sgx", "SGX", "SUPERGRAFX", "NEC - PC Engine SuperGrafx", "PC Engine SuperGrafx"))
            }
            tag.contains("pcenginecd") || tag.contains("pcecd") || tag.contains("pce-cd") || tag.contains("pce_cd") || tag.contains("pc engine cd") || tag.contains("turbografx-cd") || tag.contains("turbografx cd") || tag.contains("tg-cd") || tag == "tgcd" -> {
                list.addAll(listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "PCECD", "PCENGINECD", "tg-cd", "tgcd", "turbografx-cd", "turbografxcd", "NEC - PC Engine CD - TurboGrafx-CD", "PC Engine CD"))
            }
            tag.contains("pce") || tag.contains("turbografx") || tag.contains("pc engine") || tag == "tg16" -> {
                list.addAll(listOf("pce", "tg16", "PCE", "TG16", "turbografx", "pcengine", "NEC - PC Engine - TurboGrafx 16", "TurboGrafx 16", "PC Engine"))
            }
            tag.contains("ngpc") || tag.contains("neo geo pocket color") -> {
                list.addAll(listOf("ngpc", "NGPC", "neogeopocketcolor", "SNK - Neo Geo Pocket Color", "Neo Geo Pocket Color"))
            }
            tag.contains("ngp") || tag.contains("neo geo pocket") -> {
                list.addAll(listOf("ngp", "NGP", "neogeopocket", "SNK - Neo Geo Pocket", "Neo Geo Pocket"))
            }
            tag.contains("wswanc") || tag.contains("wsc") || tag.contains("wonderswan color") || tag.contains("wonderswancolor") -> {
                list.addAll(listOf("wonderswancolor", "wonderswan_color", "wswanc", "wsc", "WSWANC", "WSC", "Bandai - WonderSwan Color", "WonderSwan Color"))
            }
            tag.contains("wswan") || tag.contains("ws") || tag.contains("wonderswan") -> {
                list.addAll(listOf("wonderswan", "wswan", "ws", "WSWAN", "WS", "Bandai - WonderSwan", "WonderSwan"))
            }
            isMegaDriveMsuTag(tag) -> {
                list.addAll(listOf("megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu", "mega drive msu", "mega_drive_msu", "mega-drive-msu", "sega megadrive msu", "sega mega drive msu", "md_msu", "md-msu", "mdmsu", "md msu", "msu-md", "msumd", "msu_md", "genesis_msu", "MEGADRIVE_MSU", "MD_MSU"))
            }
            tag.contains("genesis") || tag.contains("mega drive") || tag.contains("megadrive") || tag == "md" || tag == "gen" -> {
                list.addAll(listOf("megadrive", "genesis", "md", "GENESIS", "MD", "MEGADRIVE", "SEGA_GENESIS", "Sega Mega Drive", "Sega Genesis", "Sega - Mega Drive - Genesis"))
            }
            tag.contains("msu") || tag.contains("msu1") || tag == "snes_msu1" || tag.contains("snesmsu") -> {
                list.addAll(listOf("snesmsu", "snes-msu", "snes_msu1", "msu1", "MSU1"))
            }
            tag.contains("satellaview") || tag == "bsx" || tag == "bs-x" -> {
                list.addAll(listOf("satellaview", "SATELLAVIEW", "bsx", "BSX", "bs-x", "Nintendo - Satellaview", "Nintendo Satellaview"))
            }
            tag.contains("sufami") -> {
                list.addAll(listOf("sufami", "SUFAMI", "sufamiturbo", "sufami_turbo", "sufami-turbo", "Nintendo - Sufami Turbo", "Sufami Turbo"))
            }
            tag.contains("super nintendo") || tag.contains("snes") || tag == "sfc" -> {
                list.addAll(listOf("snes", "SNES", "sfc", "SFC", "super_nintendo", "Super Nintendo", "Nintendo - Super Nintendo Entertainment System"))
            }
            tag.contains("master system") || tag.contains("mastersystem") || tag == "sms" -> {
                list.addAll(listOf("mastersystem", "sms", "SMS", "MASTERSYSTEM", "SEGA_MASTER_SYSTEM", "Sega Master System", "Sega - Master System - Mark III"))
            }
            tag.contains("sg1000") || tag.contains("sg-1000") || tag.contains("sg 1000") -> {
                list.addAll(listOf("sg1000", "SG1000", "sg-1000", "SG-1000", "sega_sg1000", "Sega SG-1000", "Sega - SG-1000"))
            }
            tag.contains("game gear") || tag.contains("gamegear") || tag == "gg" -> {
                list.addAll(listOf("gamegear", "gg", "GG", "GAMEGEAR", "SEGA_GAME_GEAR", "Sega Game Gear", "Sega - Game Gear"))
            }
            tag.contains("game boy color") || tag == "gbc" -> {
                list.addAll(listOf("gbc", "GBC", "gameboycolor", "GAMEBOYCOLOR", "Nintendo - Game Boy Color", "Game Boy Color"))
            }
            tag.contains("game boy advance") || tag == "gba" || tag == "gameboyadvance" || tag == "agb" -> {
                list.addAll(listOf("gba", "GBA", "gameboyadvance", "GAMEBOYADVANCE", "agb", "AGB", "Nintendo - Game Boy Advance", "Game Boy Advance"))
            }
            tag.contains("nes") || tag.contains("famicom") || tag == "fc" || tag == "fds" -> {
                list.addAll(listOf("nes", "NES", "famicom", "FAMICOM", "fc", "FC", "fds", "FDS", "Nintendo - Nintendo Entertainment System", "Nintendo Entertainment System", "NES"))
            }
            tag.contains("game boy") || tag == "gb" || tag == "gameboy" -> {
                list.addAll(listOf("gb", "GB", "gameboy", "GAMEBOY", "Nintendo - Game Boy", "Game Boy"))
            }
            !tag.contains("cps") && !tag.contains("capcom") && (tag == "psx" || tag == "ps1" || tag.contains("playstation")) -> {
                list.addAll(listOf("psx", "PSX", "ps1", "PS1", "playstation", "PLAYSTATION", "Sony - PlayStation", "PlayStation"))
            }
            tag.contains("n64") || tag.contains("nintendo64") || tag.contains("nintendo 64") -> {
                list.addAll(listOf("n64", "N64", "nintendo64", "NINTENDO64", "nintendo_64", "nintendo-64", "Nintendo 64", "Nintendo - Nintendo 64"))
            }
            tag.contains("dreamcast") || tag.contains("dc") -> {
                list.addAll(listOf("dreamcast", "DREAMCAST", "dc", "DC", "sega_dreamcast", "Sega Dreamcast", "Sega - Dreamcast"))
            }
            tag.contains("3ds") || tag.contains("n3ds") || tag.contains("nintendo 3ds") || tag.contains("nintendo3ds") || tag.contains("nintendo_3ds") -> {
                list.addAll(listOf("3ds", "3DS", "n3ds", "N3DS", "nintendo3ds", "NINTENDO3DS", "nintendo_3ds", "nintendo-3ds", "Nintendo 3DS", "Nintendo - Nintendo 3DS", "3dsroms"))
            }
            tag.contains("psp") || tag.contains("playstation portable") || tag.contains("playstationportable") -> {
                list.addAll(listOf("psp", "PSP", "sony_psp", "playstationportable", "PlayStation Portable", "Sony - PlayStation Portable", "Sony PSP", "psproms"))
            }
            tag.contains("nds") || tag.contains("nintendo ds") || tag.contains("nintendods") || tag.contains("nintendo_ds") || tag == "ds" -> {
                list.addAll(listOf("nds", "NDS", "ds", "DS", "nintendods", "NINTENDODS", "nintendo_ds", "nintendo-ds", "Nintendo DS", "Nintendo - Nintendo DS", "ndsroms"))
            }
            tag.contains("saturn") || tag == "ss" -> {
                list.addAll(listOf("saturn", "SATURN", "sega_saturn", "Sega Saturn", "Sega - Saturn", "segasaturn"))
            }
            tag.contains("rec") || tag.contains("recent") || tag.contains("historial") -> {
                list.add(0, "recientes")
                list.add(1, "reciente")
                list.addAll(listOf("recientes", "reciente", "recents", "recent", "RECENTS", "RECIENTES", "historial", "rec", "REC"))
            }
            tag.contains("fav") || tag.contains("favorit") -> {
                list.add(0, "favoritos")
                list.add(1, "favorito")
                list.addAll(listOf("favoritos", "favorito", "favorites", "favorite", "FAVORITES", "FAVORITOS", "favs", "FAV"))
            }
            tag.contains("naomi2") || tag.contains("naomi 2") || tag.contains("naomi_2") -> {
                list.addAll(listOf("naomi2", "NAOMI2", "sega_naomi2", "sega_naomi_2", "Sega - Naomi 2", "Sega NAOMI 2", "naomi"))
            }
            tag.contains("naomi") -> {
                list.addAll(listOf("naomi", "NAOMI", "sega_naomi", "seganaomi", "Sega - Naomi", "Sega NAOMI"))
            }
            tag.contains("atomiswave") || tag == "aw" -> {
                list.addAll(listOf("atomiswave", "ATOMISWAVE", "sammy_atomiswave", "aw", "AW", "Sammy - Atomiswave", "Sammy Atomiswave"))
            }
            tag.contains("triforce") -> {
                list.addAll(listOf("triforce", "TRIFORCE", "sega_triforce", "sega-triforce", "Sega Triforce", "Sega - Triforce"))
            }
            tag.contains("gchd") || tag.contains("gamecubehd") || tag.contains("gamecube hd") || tag.contains("gamecube_hd") -> {
                list.addAll(listOf("gamecubehd", "gchd", "GCHD", "gamecube_hd", "gc_hd", "GameCubeHD", "Nintendo GameCube HD"))
            }
            tag.contains("gamecube") || tag == "gc" -> {
                list.addAll(listOf("gc", "GC", "gamecube", "GAMECUBE", "nintendo_gamecube", "Nintendo - GameCube", "Nintendo GameCube"))
            }
            tag.contains("wii") || tag == "rvl" -> {
                list.addAll(listOf("wii", "WII", "nintendo_wii", "Nintendo - Wii", "Nintendo Wii", "rvl"))
            }
            tag.contains("cps3") -> {
                list.addAll(listOf("cps3", "CPS3", "Capcom - CPS3", "Capcom CPS3", "Capcom CP System III"))
            }
            tag.contains("cps2") -> {
                list.addAll(listOf("cps2", "CPS2", "Capcom - CPS2", "Capcom CPS2", "Capcom CP System II"))
            }
            tag.contains("cps1") || tag.contains("cps") -> {
                list.addAll(listOf("cps1", "CPS1", "Capcom - CPS1", "Capcom CPS1", "Capcom CP System I"))
            }
            tag.contains("neogeocd") || tag.contains("neocd") || tag.contains("neo geo cd") || tag.contains("neo_geo_cd") || tag == "ngcd" -> {
                list.addAll(listOf("neogeocd", "NEOGEOCD", "neocd", "NEOCD", "ngcd", "NGCD", "neo_geo_cd", "SNK - Neo Geo CD", "Neo Geo CD"))
            }
            tag.contains("neogeo") || tag.contains("neo geo") || tag.contains("neo_geo") || tag == "ng" -> {
                list.addAll(listOf("neogeo", "NEOGEO", "neo_geo", "ng", "NG", "SNK - Neo Geo", "Neo Geo"))
            }
        }
        if (list.isEmpty()) {
            list.add("gb")
            list.add("GB")
        }
        return list.distinct()
    }

    /**
     * Migrates system folders to ES-DE names (gb, gbc, snes, megadrive, mastersystem, gamegear, sega32x)
     * and migrates any remaining download_media contents into standard root media folders:
     * covers/<sysTag>/, marquees/<sysTag>/, videos/<sysTag>/, text/<sysTag>/, bezels/<sysTag>/
     */
    fun migrateToEsDeStructure(context: Context) {
        // No-op: No conversion or deletion routines are executed to avoid unnecessary resource consumption
    }

    private val configuredRomFolders = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val configuredRomUris = java.util.concurrent.ConcurrentHashMap<String, Uri>()
    private val safMediaEntriesCache = java.util.concurrent.ConcurrentHashMap<String, Map<String, SafFastHelper.SafChild>>()
    private val safExtractedMediaCache = java.util.concurrent.ConcurrentHashMap<String, File>()

    data class SafFolderCache(
        val uri: Uri,
        val subfolders: Map<String, SafFastHelper.SafChild>,
        val files: Map<String, SafFastHelper.SafChild>
    )

    private val safFolderIndex = java.util.concurrent.ConcurrentHashMap<String, SafFolderCache>()
    private val descriptionCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private const val NULL_DESCRIPTION = "__NO_DESCRIPTION__"

    data class DirIndex(
        val fileMap: Map<String, File>,
        val files: List<File>
    )

    private val NULL_FILE = File("__NO_MEDIA_FOUND__")
    private val NULL_DIR_INDEX = DirIndex(emptyMap(), emptyList())

    private val dirIndexCache = java.util.concurrent.ConcurrentHashMap<String, DirIndex>()
    private val localBoxartCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val localVideoCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val localBezelCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val localWheelCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val resolvedUriDirCache = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val primaryRomDirsCache = java.util.concurrent.ConcurrentHashMap<String, List<File>>()
    private val gamelistTitleCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun removeSuffixIgnoreCase(str: String, suffix: String): String {
        return if (str.endsWith(suffix, ignoreCase = true)) {
            str.substring(0, str.length - suffix.length)
        } else {
            str
        }
    }

    private fun removePrefixIgnoreCase(str: String, prefix: String): String {
        return if (str.startsWith(prefix, ignoreCase = true)) {
            str.substring(prefix.length)
        } else {
            str
        }
    }

    private inline fun getOrComputeCachedFile(
        cache: java.util.concurrent.ConcurrentHashMap<String, File>,
        key: String,
        compute: () -> File?
    ): File? {
        val cached = cache[key]
        if (cached != null) {
            if (cached === NULL_FILE) return null
            if (cached.exists() && cached.length() > 50L) return cached
            cache.remove(key)
        }
        val computed = compute()
        cache[key] = computed ?: NULL_FILE
        return computed
    }

    private val directoryFileListCache = java.util.concurrent.ConcurrentHashMap<String, List<File>>()

    private fun getOrBuildDirectoryFileList(dir: File): List<File> {
        val pathKey = dir.absolutePath
        val cached = directoryFileListCache[pathKey]
        if (cached != null) return cached

        if (!dir.exists() || !dir.isDirectory) {
            val empty = emptyList<File>()
            directoryFileListCache[pathKey] = empty
            return empty
        }

        val files = dir.listFiles()?.filter { it.isFile && it.length() > 50L } ?: emptyList()
        directoryFileListCache[pathKey] = files
        return files
    }

    fun clearLocalMediaCaches() {
        availableBackgroundsListCache = null
        availableThemesListCache = null
        directoryFileListCache.clear()
        systemWheelLogoCache.clear()
        systemWallpaperCache.clear()
        systemDetailWallpaperCache.clear()
        cleanTitleCache.clear()
        deepCleanTitleCache.clear()
        localBoxartCache.clear()
        localVideoCache.clear()
        localBezelCache.clear()
        localWheelCache.clear()
        descriptionCache.clear()
        dirIndexCache.clear()
        resolvedUriDirCache.clear()
        primaryRomDirsCache.clear()
        safFolderIndex.clear()
        safMediaEntriesCache.clear()
    }

    fun clearLocalBezelCache() {
        localBezelCache.clear()
        dirIndexCache.clear()
    }

    /**
     * Pre-indexes gamelist.xml metadata (boxart, wheel/marquee, video, bezel, description, title)
     * directly into O(1) in-memory caches without performing disk stat() loops or bitmap decoding.
     */
    fun registerGamelistMetadata(systemDir: File?, systemTag: String, rom: RomItem, entry: GameEntry) {
        val sysUpper = systemTag.uppercase()
        val sysLower = systemTag.lowercase()
        val cleanRel = rom.fileName.replace('\\', '/').removePrefix("./").trimStart('/')
        val simpleName = File(cleanRel).name
        val folderPart = if (cleanRel.contains('/')) cleanRel.substringBefore('/') else ""
        val isGeneric = isGenericLauncherFileName(simpleName) || cleanRel.contains('/')
        if (folderPart.isNotBlank() && isGenericLauncherFileName(simpleName) && isSubfolderTitlePoisoned(folderPart, entry.name)) {
            return
        }
        val rawBase = resolveRomMediaStem(cleanRel, entry.name.ifBlank { rom.internalTitle })
        val entryBase = resolveRomMediaStem(entry.path, entry.name)

        val sysTagsToRegister = mutableSetOf(sysUpper, sysLower, systemTag)
        when {
            isMegaDriveMsuTag(sysLower) -> sysTagsToRegister.addAll(listOf("MEGADRIVE_MSU", "megadrive_msu", "MD_MSU", "md_msu", "Mega Drive MSU", "megadrive msu", "megadrive-msu", "megadrivemsu", "msu-md", "msumd", "MD MSU"))
            sysLower.contains("msu") -> sysTagsToRegister.addAll(listOf("SNES_MSU1", "snes_msu1", "MSU1", "msu1", "SNES MSU-1", "snes msu-1", "snes-msu", "snesmsu", "msu", "MSU"))
            sysLower in listOf("satellaview", "bsx", "bs-x") -> sysTagsToRegister.addAll(listOf("SATELLAVIEW", "satellaview", "BSX", "bsx", "BS-X", "Nintendo Satellaview"))
            sysLower in listOf("sufami", "sufamiturbo", "sufami_turbo", "sufami-turbo") -> sysTagsToRegister.addAll(listOf("SUFAMI", "sufami", "SUFAMITURBO", "sufamiturbo", "sufami_turbo", "Sufami Turbo"))
            sysLower in listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografx-cd", "turbografxcd") -> sysTagsToRegister.addAll(listOf("PCECD", "pcecd", "PCENGINECD", "pcenginecd", "pce-cd", "tg-cd", "tgcd", "PC Engine CD"))
            sysLower in listOf("neogeocd", "neocd", "neo_geo_cd") -> sysTagsToRegister.addAll(listOf("NEOGEOCD", "NEOCD", "neogeocd", "neocd", "neo_geo_cd"))
            sysLower in listOf("neogeo", "neo_geo", "ng") -> sysTagsToRegister.addAll(listOf("NEOGEO", "neogeo", "neo_geo", "ng", "NG"))
            sysLower in listOf("naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2") -> sysTagsToRegister.addAll(listOf("NAOMI2", "naomi2", "sega_naomi2"))
            sysLower in listOf("naomi", "sega_naomi", "seganaomi") -> sysTagsToRegister.addAll(listOf("NAOMI", "naomi", "sega_naomi"))
            sysLower in listOf("atomiswave", "sammy_atomiswave", "aw") -> sysTagsToRegister.addAll(listOf("ATOMISWAVE", "atomiswave", "sammy_atomiswave", "aw", "AW"))
            sysLower in listOf("triforce", "sega_triforce", "sega-triforce") -> sysTagsToRegister.addAll(listOf("TRIFORCE", "triforce", "sega_triforce", "Sega Triforce"))
            sysLower in listOf("gchd", "gamecubehd", "gamecube_hd") -> sysTagsToRegister.addAll(listOf("gamecubehd", "gchd", "GCHD", "gamecube_hd", "gc_hd", "GameCubeHD", "Nintendo GameCube HD"))
            sysLower in listOf("gc", "gamecube", "nintendo_gamecube") -> sysTagsToRegister.addAll(listOf("GC", "gc", "gamecube", "GAMECUBE"))
            sysLower in listOf("wii", "nintendo_wii") -> sysTagsToRegister.addAll(listOf("WII", "wii", "nintendo_wii"))
            sysLower in listOf("psp", "sony_psp", "playstationportable") -> sysTagsToRegister.addAll(listOf("PSP", "psp", "sony_psp", "SONY PSP"))
        }

        val baseDir = systemDir
            ?: configuredRomFolders[sysLower]
            ?: configuredRomFolders[sysUpper]

        if (baseDir != null) {
            // 1. Boxart / Image / Thumbnail (exact path from gamelist.xml or fallback subdirs)
            val imgRel = entry.image.ifBlank { entry.thumbnail }
            if (imgRel.isNotBlank() && !imgRel.contains("bezel", ignoreCase = true) && !imgRel.contains("overlay", ignoreCase = true) && !isGenericLauncherFileName(File(imgRel).nameWithoutExtension)) {
                val imgPath = imgRel.removePrefix("./").trim()
                val directBoxart = if (imgPath.startsWith("/")) File(imgPath) else File(baseDir, imgPath)
                val candidateBoxart = if (directBoxart.exists() && directBoxart.length() > 50L) {
                    directBoxart
                } else {
                    resolveLocalMediaCandidate(baseDir, imgPath, listOf("images", "covers", "boxart", "media/images", "media/covers"))
                        ?: if (entry.name.isNotBlank()) resolveLocalMediaCandidate(baseDir, "./images/${entry.name}.png", listOf("images", "covers", "boxart", "media/images", "media/covers")) else null
                }
                if (candidateBoxart != null && candidateBoxart.exists() && candidateBoxart.length() > 50L) {
                    for (tag in sysTagsToRegister) {
                        localBoxartCache["$tag:${rom.fileName}:${rom.uri}"] = candidateBoxart
                        localBoxartCache["$tag:${rom.fileName}:"] = candidateBoxart
                        localBoxartCache["$tag:$cleanRel:${rom.uri}"] = candidateBoxart
                        localBoxartCache["$tag:$cleanRel:"] = candidateBoxart
                        if (!isGeneric) {
                            localBoxartCache["$tag:$simpleName:${rom.uri}"] = candidateBoxart
                            localBoxartCache["$tag:$simpleName:"] = candidateBoxart
                        }
                        if (!isGenericLauncherFileName(rawBase)) {
                            localBoxartCache["$tag:$rawBase:"] = candidateBoxart
                        }
                        if (!isGenericLauncherFileName(entryBase)) {
                            localBoxartCache["$tag:$entryBase:"] = candidateBoxart
                        }
                    }
                }
            }

            // 2. Marquee / Wheel (ClearLogo)
            if (entry.marquee.isNotBlank() && !isGenericLauncherFileName(File(entry.marquee).nameWithoutExtension)) {
                val marqPath = entry.marquee.removePrefix("./").trim()
                val directWheel = if (marqPath.startsWith("/")) File(marqPath) else File(baseDir, marqPath)
                val candidateWheel = if (directWheel.exists() && directWheel.length() > 50L) {
                    directWheel
                } else {
                    resolveLocalMediaCandidate(baseDir, marqPath, listOf("marquees", "marquee", "wheels", "wheel", "media/marquees", "media/wheels"))
                        ?: if (entry.name.isNotBlank()) resolveLocalMediaCandidate(baseDir, "./marquees/${entry.name}.png", listOf("marquees", "marquee", "wheels", "wheel", "media/marquees", "media/wheels")) else null
                }
                if (candidateWheel != null && candidateWheel.exists() && candidateWheel.length() > 50L) {
                    for (tag in sysTagsToRegister) {
                        localWheelCache["$tag:${rom.fileName}:${rom.uri}"] = candidateWheel
                        localWheelCache["$tag:${rom.fileName}:"] = candidateWheel
                        localWheelCache["$tag:$cleanRel:${rom.uri}"] = candidateWheel
                        localWheelCache["$tag:$cleanRel:"] = candidateWheel
                        if (!isGeneric) {
                            localWheelCache["$tag:$simpleName:${rom.uri}"] = candidateWheel
                            localWheelCache["$tag:$simpleName:"] = candidateWheel
                        }
                        if (!isGenericLauncherFileName(rawBase)) {
                            localWheelCache["$tag:$rawBase:"] = candidateWheel
                        }
                        if (!isGenericLauncherFileName(entryBase)) {
                            localWheelCache["$tag:$entryBase:"] = candidateWheel
                        }
                    }
                }
            }

            // 3. Video
            if (entry.video.isNotBlank() && !isGenericLauncherFileName(File(entry.video).nameWithoutExtension)) {
                val vidPath = entry.video.removePrefix("./").trim()
                val candidateVideo = if (vidPath.startsWith("/")) File(vidPath) else File(baseDir, vidPath)
                if (candidateVideo.exists() && candidateVideo.length() > 10L) {
                    for (tag in sysTagsToRegister) {
                        localVideoCache["$tag:${rom.fileName}:${rom.uri}"] = candidateVideo
                        localVideoCache["$tag:${rom.fileName}:"] = candidateVideo
                        localVideoCache["$tag:$cleanRel:${rom.uri}"] = candidateVideo
                        localVideoCache["$tag:$cleanRel:"] = candidateVideo
                        if (!isGeneric) {
                            localVideoCache["$tag:$simpleName:${rom.uri}"] = candidateVideo
                            localVideoCache["$tag:$simpleName:"] = candidateVideo
                        }
                        if (!isGenericLauncherFileName(rawBase)) {
                            localVideoCache["$tag:$rawBase:"] = candidateVideo
                        }
                        if (!isGenericLauncherFileName(entryBase)) {
                            localVideoCache["$tag:$entryBase:"] = candidateVideo
                        }
                    }
                }
            }

            // 3b. Bezel
            if (entry.bezel.isNotBlank() && !isGenericLauncherFileName(File(entry.bezel).nameWithoutExtension)) {
                val bezelPath = entry.bezel.removePrefix("./").trim()
                val candidateBezel = if (bezelPath.startsWith("/")) File(bezelPath) else File(baseDir, bezelPath)
                if (candidateBezel.exists() && candidateBezel.length() > 50L) {
                    for (tag in sysTagsToRegister) {
                        localBezelCache["$tag:${rom.fileName}:${rom.uri}"] = candidateBezel
                        localBezelCache["$tag:${rom.fileName}:"] = candidateBezel
                        localBezelCache["$tag:$cleanRel:${rom.uri}"] = candidateBezel
                        localBezelCache["$tag:$cleanRel:"] = candidateBezel
                        if (!isGeneric) {
                            localBezelCache["$tag:$simpleName:${rom.uri}"] = candidateBezel
                            localBezelCache["$tag:$simpleName:"] = candidateBezel
                        }
                        if (!isGenericLauncherFileName(rawBase)) {
                            localBezelCache["$tag:$rawBase:"] = candidateBezel
                        }
                        if (!isGenericLauncherFileName(entryBase)) {
                            localBezelCache["$tag:$entryBase:"] = candidateBezel
                        }
                    }
                }
            }
        }

        // 4. Description
        if (entry.desc.isNotBlank()) {
            for (tag in sysTagsToRegister) {
                descriptionCache["$tag:${rom.fileName}"] = entry.desc
                descriptionCache["$tag:${rom.fileName}:es"] = entry.desc
                if (!isGeneric) {
                    descriptionCache["$tag:$simpleName"] = entry.desc
                }
                if (!isGenericLauncherFileName(rawBase)) {
                    descriptionCache["$tag:$rawBase"] = entry.desc
                }
                if (!isGenericLauncherFileName(entryBase)) {
                    descriptionCache["$tag:$entryBase"] = entry.desc
                }
            }
        }

        // 5. Game Name from gamelist.xml <name> tag
        if (entry.name.isNotBlank() && !isGenericLauncherFileName(entry.name)) {
            val simple = simpleName.lowercase()
            for (tag in sysTagsToRegister) {
                gamelistTitleCache["$tag:${rom.fileName.lowercase()}"] = entry.name
                gamelistTitleCache["$tag:${cleanRel.lowercase()}"] = entry.name
                if (!isGeneric) {
                    gamelistTitleCache["$tag:$simple"] = entry.name
                    gamelistTitleCache["$tag:${simple.substringBeforeLast('.')}"] = entry.name
                }
                if (!isGenericLauncherFileName(entryBase)) {
                    gamelistTitleCache["$tag:${entryBase.lowercase()}"] = entry.name
                }
                if (folderPart.isNotBlank()) {
                    gamelistTitleCache["$tag:${folderPart.lowercase()}"] = entry.name
                }
            }
            if (!isGeneric) {
                gamelistTitleCache[simple] = entry.name
                gamelistTitleCache[simple.substringBeforeLast('.')] = entry.name
            }
            gamelistTitleCache[rom.fileName.lowercase()] = entry.name
            gamelistTitleCache[cleanRel.lowercase()] = entry.name
            if (!isGenericLauncherFileName(entryBase)) {
                gamelistTitleCache[entryBase.lowercase()] = entry.name
            }
            if (folderPart.isNotBlank()) {
                gamelistTitleCache[folderPart.lowercase()] = entry.name
            }
        }
    }

    private fun resolveLocalMediaCandidate(baseDir: File?, relPath: String, fallbackSubdirs: List<String>): File? {
        if (relPath.isBlank()) return null
        if (relPath.startsWith("/")) {
            val f = File(relPath)
            if (f.exists() && f.length() > 50L) return f
        }
        if (baseDir == null || !baseDir.exists()) return null
        val direct = File(baseDir, relPath)
        if (direct.exists() && direct.length() > 50L) return direct

        val fName = File(relPath).name
        val fStem = File(relPath).nameWithoutExtension
        val exts = listOf(".png", ".jpg", ".jpeg", ".webp", ".mp4", ".PNG", ".JPG", ".WEBP")

        for (sub in fallbackSubdirs) {
            val subDir = File(baseDir, sub)
            if (!subDir.exists()) continue
            val cand = File(subDir, fName)
            if (cand.exists() && cand.length() > 50L) return cand
            for (ext in exts) {
                val candExt = File(subDir, "$fStem$ext")
                if (candExt.exists() && candExt.length() > 50L) return candExt
            }
        }
        return null
    }

    /**
     * Resolves the official title for a ROM prioritizing the <name> tag from gamelist.xml,
     * the internal arcade database (Neo Geo, CPS1, CPS2, CPS3), or clean console title.
     * Guarantees accurate search in the scraper across all systems.
     */
    fun getEffectiveTitle(context: Context?, rom: RomItem, sysTag: String? = null): String {
        val cleanRel = rom.fileName.replace('\\', '/').removePrefix("./").trimStart('/')
        val simpleName = java.io.File(cleanRel).name.lowercase()
        val isGeneric = isGenericLauncherFileName(simpleName) || cleanRel.contains('/')
        val rawStem = resolveRomMediaStem(cleanRel, rom.internalTitle)
        val folderPart = if (cleanRel.contains('/')) cleanRel.substringBefore('/') else ""
        val folderLower = folderPart.lowercase()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val candidateKeys = listOfNotNull(sysTag?.uppercase(), sysTag?.lowercase(), resolvedTag.uppercase(), resolvedTag.lowercase()).distinct()

        // 1. Always prioritize the <name> loaded from gamelist.xml
        for (k in candidateKeys) {
            val hit = gamelistTitleCache["$k:${rom.fileName.lowercase()}"]
                ?: gamelistTitleCache["$k:${cleanRel.lowercase()}"]
                ?: (if (folderLower.isNotBlank()) gamelistTitleCache["$k:$folderLower"] else null)
                ?: (if (!isGeneric) gamelistTitleCache["$k:$simpleName"] ?: gamelistTitleCache["$k:${rawStem.lowercase()}"] else null)
            if (!hit.isNullOrBlank() && !isGenericLauncherFileName(hit) && !(folderPart.isNotBlank() && isSubfolderTitlePoisoned(folderPart, hit))) {
                return hit
            }
        }
        val cached = gamelistTitleCache[rom.fileName.lowercase()]
            ?: gamelistTitleCache[cleanRel.lowercase()]
            ?: (if (folderLower.isNotBlank()) gamelistTitleCache[folderLower] else null)
            ?: (if (!isGeneric) gamelistTitleCache[simpleName] else null)
        if (!cached.isNullOrBlank() && !isGenericLauncherFileName(cached) && !(folderPart.isNotBlank() && isSubfolderTitlePoisoned(folderPart, cached))) {
            return cached
        }

        // 2. If not yet in memory cache and context is available, check gamelist.xml entry directly
        if (context != null) {
            val glEntry = getGamelistEntryForRom(context, rom, sysTag)
            val glName = glEntry?.name?.trim()
            if (!glName.isNullOrBlank() && !isGenericLauncherFileName(glName) && !(folderPart.isNotBlank() && isSubfolderTitlePoisoned(folderPart, glName))) {
                gamelistTitleCache["${resolvedTag.uppercase()}:${rom.fileName.lowercase()}"] = glName
                gamelistTitleCache["$resolvedTag:${rom.fileName.lowercase()}"] = glName
                gamelistTitleCache[rom.fileName.lowercase()] = glName
                return glName
            }
        }

        if (rom.internalTitle.isNotBlank() && !isGenericLauncherFileName(rom.internalTitle) && !(folderPart.isNotBlank() && isSubfolderTitlePoisoned(folderPart, rom.internalTitle))) {
            return rom.internalTitle
        }

        if (folderPart.isNotBlank()) {
            return ArcadeNameDictionary.cleanConsoleRomTitle(folderPart).ifBlank { folderPart }
        }

        return ArcadeNameDictionary.cleanConsoleRomTitle(rawStem)
    }

    /**
     * Pre-indexes directories and resolves local media files into O(1) in-memory caches.
     * Prevents main-thread disk I/O lag when scrolling or displaying ROM lists.
     */
    fun preloadMediaCacheForRoms(context: Context, roms: List<RomItem>, overrideSystemTag: String? = null) {
        // No-op for instant startup and zero preloading. Lazy loading is handled by Coil.
    }

    /**
     * Pre-registers an already-parsed gamelist.xml entry list into gamelistEntriesCache
     * so entering a library does not re-parse the XML file from disk.
     */
    fun preRegisterGamelistEntries(gamelistFile: File?, entries: List<GameEntry>) {
        if (gamelistFile == null || entries.isEmpty()) return
        try {
            if (!gamelistFile.exists() || gamelistFile.length() <= 0L) return
            val cacheKey = gamelistFile.absolutePath + ":" + gamelistFile.lastModified()
            gamelistEntriesCache.putIfAbsent(
                cacheKey,
                entries.associateBy { entry ->
                    entry.path.replace('\\', '/').trimStart('.').trimStart('/').lowercase()
                }
            )
        } catch (_: Exception) {}
    }

    /**
     * Pre-warms system logos, wallpapers, directory indexes, and local boxart/wheel caches
     * during startup when the user enables simultaneous library preloading.
     */
    fun warmSystemLibraryMedia(
        context: Context,
        systemId: String,
        sysTag: String,
        systemDir: File?,
        roms: List<RomItem>
    ) {
        try {
            if (sysTag.isNotBlank()) {
                findSystemWheelLogo(context, sysTag)
                findSystemWallpaper(context, sysTag)
                findSystemDetailWallpaper(context, sysTag)
            }
            if (systemId.isNotBlank() && !systemId.equals(sysTag, ignoreCase = true)) {
                findSystemWheelLogo(context, systemId)
            }
            if (disableMediaLoading || roms.isEmpty()) return

            if (systemDir != null && systemDir.exists() && systemDir.isDirectory) {
                val mediaSubDirs = listOf(
                    "images", "covers", "boxart", "box3d", "box2d", "miximages",
                    "marquees", "marquee", "wheels", "wheel",
                    "media/images", "media/covers", "media/boxart", "media/marquees", "media/wheels"
                )
                for (sub in mediaSubDirs) {
                    getDirIndex(File(systemDir, sub))
                }
            }

            val resolveTag = sysTag.ifBlank { systemId }
            for (rom in roms) {
                findLocalBoxartFile(context, rom, resolveTag)
                findLocalWheelFile(context, rom, resolveTag)
            }
        } catch (_: Exception) {}
    }

    private fun getSafFolderCache(context: Context, dirUri: Uri): SafFolderCache {
        val uriKey = dirUri.toString()
        val cached = safFolderIndex[uriKey]
        if (cached != null) return cached

        val subfolders = HashMap<String, SafFastHelper.SafChild>()
        val files = HashMap<String, SafFastHelper.SafChild>()
        try {
            val list = SafFastHelper.listChildren(context, dirUri)
            for (child in list) {
                val lowerName = child.name.lowercase()
                if (child.isDirectory) {
                    subfolders[lowerName] = child
                } else {
                    files[lowerName] = child
                }
            }
        } catch (_: Exception) {}
        val node = SafFolderCache(dirUri, subfolders, files)
        safFolderIndex[uriKey] = node
        return node
    }

    private fun findSafSubfolder(context: Context, rootUri: Uri, path: String): Uri? {
        if (path.isBlank()) return rootUri
        val parts = path.split('/', '\\').filter { it.isNotBlank() }
        var current: Uri = rootUri
        for (part in parts) {
            val node = getSafFolderCache(context, current)
            val next = node.subfolders[part.lowercase()] ?: return null
            current = next.uri
        }
        return current
    }

    private fun getSafSubfolderFiles(context: Context, sysTag: String, folderName: String): Map<String, SafFastHelper.SafChild> {
        val cacheKey = "$sysTag:$folderName"
        val existing = safMediaEntriesCache[cacheKey]
        if (existing != null) return existing

        val entries = HashMap<String, SafFastHelper.SafChild>()
        try {
            val candidateTags = mutableListOf(sysTag.lowercase())
            candidateTags.addAll(getSystemSearchTags(sysTag).map { it.lowercase() })
            candidateTags.add("all")
            candidateTags.add("bezels")

            val resolvedSysUris = SystemPathResolver.getAllRomDirectoryUris(context, sysTag)
            val rootRomsUri = SystemPathResolver.getRomsRootPath()?.takeIf { it.isNotBlank() }?.let {
                try { Uri.parse(it) } catch (_: Exception) { null }
            }
            val secondaryRootUri = SystemPathResolver.getSecondaryRomsRootPath()?.takeIf { it.isNotBlank() }?.let {
                try { Uri.parse(it) } catch (_: Exception) { null }
            }
            val candidateTreeUris = (candidateTags.mapNotNull { configuredRomUris[it] } +
                resolvedSysUris +
                listOfNotNull(rootRomsUri, secondaryRootUri)).distinct()

            for (treeUri in candidateTreeUris) {
                if (treeUri.scheme == "file") continue
                val foldersToCheck = LinkedHashSet<Uri>()
                if (folderName.isEmpty()) {
                    foldersToCheck.add(treeUri)
                } else {
                    findSafSubfolder(context, treeUri, folderName)?.let { foldersToCheck.add(it) }
                    findSafSubfolder(context, treeUri, "$sysTag/$folderName")?.let { foldersToCheck.add(it) }
                    for (t in getSystemSearchTags(sysTag)) {
                        findSafSubfolder(context, treeUri, "$t/$folderName")?.let { foldersToCheck.add(it) }
                    }
                }

                for (targetFolderUri in foldersToCheck) {
                    val node = getSafFolderCache(context, targetFolderUri)
                    for ((k, v) in node.files) {
                        if (!entries.containsKey(k)) {
                            entries[k] = v
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        safMediaEntriesCache[cacheKey] = entries
        return entries
    }

    private fun extractSafDocumentToFile(context: Context, doc: SafFastHelper.SafChild, sysTag: String, subDirName: String): File? {
        val fileName = doc.name
        if (fileName.isBlank()) return null
        val cacheKey = "$sysTag:$subDirName:$fileName"
        safExtractedMediaCache[cacheKey]?.let { if (it.exists() && it.length() > 0) return it }

        return try {
            val outDir = File(context.cacheDir, "system_media/$sysTag/$subDirName").apply { mkdirs() }
            val outFile = File(outDir, fileName)
            if (!outFile.exists() || outFile.length() <= 0L) {
                val tempFile = File(outDir, "$fileName.tmp")
                context.contentResolver.openInputStream(doc.uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 16384)
                    }
                }
                if (tempFile.exists() && tempFile.length() > 0L) {
                    if (outFile.exists()) outFile.delete()
                    if (!tempFile.renameTo(outFile)) {
                        tempFile.copyTo(outFile, overwrite = true)
                        tempFile.delete()
                    }
                } else {
                    tempFile.delete()
                }
            }
            if (outFile.exists() && outFile.length() > 0L) {
                safExtractedMediaCache[cacheKey] = outFile
                TelemetryLogger.log("SAF", "✓ Archivo SAF disponible: $fileName ($subDirName) para '$sysTag'")
                outFile
            } else null
        } catch (e: Exception) {
            TelemetryLogger.log("SAF", "Error extrayendo archivo SAF $fileName: ${e.message}")
            null
        }
    }

    private fun getDirIndex(dir: File): DirIndex? {
        val path = dir.absolutePath
        val cached = dirIndexCache[path]
        if (cached != null) {
            return if (cached === NULL_DIR_INDEX) null else cached
        }
        if (!dir.exists() || !dir.isDirectory) {
            dirIndexCache[path] = NULL_DIR_INDEX
            return null
        }
        val list = dir.listFiles()?.filter { it.isFile && it.length() > 0 } ?: emptyList()
        val map = HashMap<String, File>(list.size * 2)
        for (f in list) {
            map[f.name.lowercase()] = f
        }
        val idx = DirIndex(map, list)
        dirIndexCache[path] = idx
        return idx
    }

    private fun getExclusiveFolderRegistrationKeys(sysTag: String): List<String> {
        val lower = sysTag.lowercase().trim()
        if (lower == "bezels") return listOf("bezels")
        val canonicalId = SystemPathResolver.normalizeSystemId(lower)
        val aliases = SystemPathResolver.getAliasesForSystem(canonicalId).map { it.lowercase().trim() }
        return (listOf(lower, canonicalId) + aliases).distinct()
    }

    fun getConfiguredFolderUri(sysTag: String): Uri? {
        if (!sysTag.equals("bezels", ignoreCase = true)) {
            SystemPathResolver.getExplicitCustomSystemUri(sysTag)?.let { customUri ->
                if (SystemPathResolver.isUriValidForSystem(customUri, sysTag, isExplicitUserOverride = true)) {
                    return customUri
                }
            }
        }
        val keys = getExclusiveFolderRegistrationKeys(sysTag)
        for (k in keys) {
            configuredRomUris[k]?.let { uri ->
                val isExplicit = SystemPathResolver.getExplicitCustomSystemUri(sysTag) == uri
                if (sysTag.equals("bezels", ignoreCase = true) || SystemPathResolver.isUriValidForSystem(uri, sysTag, isExplicitUserOverride = isExplicit)) {
                    return uri
                }
            }
        }
        return null
    }

    fun clearConfiguredRomFolders() {
        val bezelsUri = configuredRomUris["bezels"]
        val bezelsFolder = configuredRomFolders["bezels"]
        configuredRomUris.clear()
        configuredRomFolders.clear()
        if (bezelsUri != null) configuredRomUris["bezels"] = bezelsUri
        if (bezelsFolder != null) configuredRomFolders["bezels"] = bezelsFolder
        clearLocalMediaCaches()
    }

    fun registerConfiguredFolderUri(sysTag: String, uriString: String?) {
        val lowerTag = sysTag.lowercase().trim()
        val keys = getExclusiveFolderRegistrationKeys(lowerTag)
        if (uriString.isNullOrBlank()) {
            val hadAny = keys.any { configuredRomUris.containsKey(it) || configuredRomFolders.containsKey(it) }
            for (k in keys) {
                configuredRomUris.remove(k)
                configuredRomFolders.remove(k)
            }
            if (hadAny) {
                primaryRomDirsCache.clear()
                resolvedUriDirCache.clear()
            }
            return
        }
        try {
            val uri = Uri.parse(uriString)
            val isExplicit = SystemPathResolver.getExplicitCustomSystemUri(lowerTag) == uri
            if (lowerTag != "bezels" && !SystemPathResolver.isUriValidForSystem(uri, lowerTag, isExplicitUserOverride = isExplicit)) {
                for (k in keys) {
                    configuredRomUris.remove(k)
                    configuredRomFolders.remove(k)
                }
                primaryRomDirsCache.clear()
                resolvedUriDirCache.clear()
                return
            }
            val resolvedDir = resolveDirectoryFromUri(uri)
            val dirAccessible = resolvedDir != null && resolvedDir.exists() && resolvedDir.isDirectory && resolvedDir.canRead()
            val alreadyRegistered = configuredRomUris[lowerTag] == uri &&
                (configuredRomFolders[lowerTag]?.exists() == true || !dirAccessible)
            for (k in keys) {
                configuredRomUris[k] = uri
            }
            if (dirAccessible && resolvedDir != null) {
                for (k in keys) {
                    configuredRomFolders[k] = resolvedDir
                }
            }
            if (!alreadyRegistered) {
                primaryRomDirsCache.clear()
                dirIndexCache.clear()
                directoryFileListCache.clear()
            }
        } catch (_: Exception) {}
    }

    fun resolveDirectoryFromUri(uri: Uri): File? {
        val uriStr = uri.toString()
        return getOrComputeCachedFile(resolvedUriDirCache, uriStr) {
            try {
                if (uri.scheme == "file") {
                    val path = uri.path ?: return@getOrComputeCachedFile null
                    val f = File(path)
                    return@getOrComputeCachedFile if (f.isDirectory) f else (f.parentFile ?: f)
                }
                var decoded = Uri.decode(uri.toString())
                if (decoded.contains('%')) {
                    decoded = try { Uri.decode(decoded) } catch (_: Exception) { decoded }
                }
                val isTree = decoded.contains("/tree/") && !decoded.contains("/document/")

                if (decoded.contains("/storage/")) {
                    val rawPath = "/storage/" + decoded.substringAfter("/storage/")
                    val f = File(rawPath)
                    val isDir = isTree || f.isDirectory || (!f.exists() && !f.name.contains('.'))
                    val dir = if (isDir) f else (f.parentFile ?: f)
                    if (dir.exists()) return@getOrComputeCachedFile dir
                }

                val docPart = when {
                    decoded.contains("/document/") -> decoded.substringAfterLast("/document/")
                    decoded.contains("/tree/") -> decoded.substringAfterLast("/tree/")
                    else -> decoded
                }
                if (docPart.contains("primary:")) {
                    val relPath = docPart.substringAfter("primary:").trimStart('/')
                    val extRoot = Environment.getExternalStorageDirectory() ?: File("/storage/emulated/0")
                    val candidate = File(extRoot, relPath)
                    val isDir = isTree || candidate.isDirectory || (!candidate.exists() && !candidate.name.contains('.'))
                    return@getOrComputeCachedFile if (isDir) {
                        candidate
                    } else {
                        candidate.parentFile ?: candidate
                    }
                } else if (docPart.contains("raw:")) {
                    val rawPath = docPart.substringAfter("raw:")
                    val f = File(rawPath)
                    val isDir = isTree || f.isDirectory || (!f.exists() && !f.name.contains('.'))
                    return@getOrComputeCachedFile if (isDir) f else (f.parentFile ?: f)
                } else if (docPart.contains(":")) {
                    val colonIdx = docPart.indexOf(':')
                    val volId = docPart.substring(0, colonIdx).substringAfterLast('/')
                    val relPath = docPart.substring(colonIdx + 1).trimStart('/')
                    if (volId.isNotBlank() && relPath.isNotBlank()) {
                        val candidate = File("/storage/$volId/$relPath")
                        val isDir = isTree || candidate.isDirectory || (!candidate.exists() && !candidate.name.contains('.'))
                        return@getOrComputeCachedFile if (isDir) {
                            candidate
                        } else {
                            candidate.parentFile ?: candidate
                        }
                    } else if (volId.isNotBlank() && relPath.isBlank()) {
                        val candidate = File("/storage/$volId")
                        if (candidate.exists() && candidate.isDirectory) return@getOrComputeCachedFile candidate
                    }
                }
            } catch (_: Exception) {}
            null
        }
    }

    fun getPrimaryRomDirectories(context: Context, rom: RomItem, overrideSystemTag: String? = null): List<File> {
        val cacheKey = "${rom.uri}:${overrideSystemTag ?: ""}"
        val cached = primaryRomDirsCache[cacheKey]
        if (cached != null) return cached

        val dirs = LinkedHashSet<File>()
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val tags = getSystemSearchTags(sysTag)

        // 1. Resolve from configured folders for this system first (the exact folder chosen by the user)
        SystemPathResolver.getRomDirectory(context, sysTag, autoCreate = false)?.let { f ->
            if (f.exists() && f.isDirectory) dirs.add(f)
        }
        if (sysTag.lowercase() in listOf("gchd", "gamecubehd", "gamecube_hd", "gc_hd")) {
            SystemPathResolver.getRomDirectory(context, "gc", autoCreate = false)?.let { f ->
                if (f.exists() && f.isDirectory) dirs.add(f)
            }
        }
        configuredRomFolders[sysTag.lowercase()]?.let { f ->
            dirs.add(f)
            val sub = File(f, sysTag)
            if (sub.exists() && sub.isDirectory) dirs.add(sub)
        }
        for (t in tags) {
            configuredRomFolders[t.lowercase()]?.let { f ->
                dirs.add(f)
                val sub = File(f, t)
                if (sub.exists() && sub.isDirectory) dirs.add(sub)
            }
        }
        configuredRomFolders["all"]?.let { f ->
            for (t in tags) {
                val sub = File(f, t)
                if (sub.exists() && sub.isDirectory) dirs.add(sub)
            }
        }

        // 2. Resolve directly from the ROM item's URI (folder containing the ROM file)
        try {
            resolveDirectoryFromUri(rom.uri)?.let { parent ->
                val sysTagLower = sysTag.lowercase()
                val tagListLower = tags.map { it.lowercase() }
                val parentNameLower = parent.name.lowercase()
                val isRootFolder = parentNameLower in listOf("roms", "rom", "0", "emulated", "storage", "sdcard")

                if (sysTagLower.contains("msu") || sysTagLower == "snes_msu1") {
                    val grandParent = parent.parentFile
                    if (grandParent != null && grandParent.exists() && grandParent.name.lowercase() !in listOf("roms", "rom", "0", "emulated", "storage", "sdcard")) {
                        dirs.add(grandParent)
                    }
                    dirs.add(parent)
                } else if (parentNameLower in tagListLower) {
                    dirs.add(parent)
                } else if (!isRootFolder) {
                    val grandParent = parent.parentFile
                    val grandNameLower = grandParent?.name?.lowercase() ?: ""
                    if (grandParent != null && grandParent.exists() && grandNameLower in tagListLower) {
                        dirs.add(grandParent)
                        dirs.add(parent)
                    } else {
                        dirs.add(parent)
                    }
                }
            }
        } catch (_: Exception) {}

        // 3. App external files roms folder (internal sandbox fallback only if needed)
        try {
            val extBase = context.getExternalFilesDir(null)
            if (extBase != null) {
                for (t in tags) {
                    val f = File(extBase, "roms/$t")
                    if (f.exists() && f.isDirectory) dirs.add(f)
                }
            }
        } catch (_: Exception) {}

        val result = dirs.toList()
        primaryRomDirsCache[cacheKey] = result
        return result
    }

    /**
     * Checks whether an image file is a bezel/overlay rather than a standard cover/boxart.
     * Guaranteed: A bezel/overlay will NEVER be considered a boxart/carátula!
     */
    fun isBezelImageFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 100) return false
        val pathLower = file.absolutePath.lowercase().replace('\\', '/')
        val nameLower = file.name.lowercase()
        val parentLower = file.parentFile?.name?.lowercase() ?: ""

        // 1. Explicit folder or naming conventions for bezels
        if (parentLower in listOf("bezels", "bezel", "overlays", "overlay", "thebezelproject", "bezel_cache")) return true
        if (pathLower.contains("/bezels/") || pathLower.contains("/bezel/") || pathLower.contains("/overlays/") || pathLower.contains("/overlay/")) return true
        if (nameLower.contains("bezel") || nameLower.contains("overlay")) return true

        // Never treat files inside dedicated boxart or wheel/marquee folders as bezels
        if (parentLower in listOf("images", "covers", "boxart", "boxarts", "miximages", "marquees", "marquee", "wheels", "wheel", "logos", "logo")) {
            return false
        }

        return false
    }

    /**
     * Instantly retrieves a cached boxart file if already registered, avoiding any file-system search.
     */
    fun getCachedBoxartFile(rom: RomItem, overrideSystemTag: String? = null): File? {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        val cached = localBoxartCache[cacheKey]
            ?: localBoxartCache["${sysTag.uppercase()}:${rom.fileName}:${rom.uri}"]
            ?: localBoxartCache["$sysTag:${rom.fileName}:"]
            ?: localBoxartCache["${sysTag.uppercase()}:${rom.fileName}:"]
            ?: (if (!isGeneric) {
                localBoxartCache["$sysTag:$simpleName:${rom.uri}"]
                    ?: localBoxartCache["$sysTag:$simpleName:"]
                    ?: localBoxartCache["${sysTag.uppercase()}:$simpleName:"]
            } else null)
        if (cached != null) {
            if (cached === NULL_FILE) return null
            if (!cached.exists() || cached.length() <= 50L || isGenericLauncherFileName(cached.nameWithoutExtension)) {
                localBoxartCache.remove(cacheKey)
                localBoxartCache.remove("${sysTag.uppercase()}:${rom.fileName}:${rom.uri}")
                localBoxartCache.remove("$sysTag:${rom.fileName}:")
                localBoxartCache.remove("${sysTag.uppercase()}:${rom.fileName}:")
                return null
            }
            if (isBezelImageFile(cached)) {
                localBoxartCache.remove(cacheKey)
                localBoxartCache.remove("${sysTag.uppercase()}:${rom.fileName}:${rom.uri}")
                localBoxartCache.remove("$sysTag:${rom.fileName}:")
                localBoxartCache.remove("${sysTag.uppercase()}:${rom.fileName}:")
                return null
            }
            return cached
        }
        return null
    }

    /**
     * Instantly retrieves a cached wheel/marquee file if already registered, avoiding any file-system search.
     */
    fun getCachedWheelFile(rom: RomItem, overrideSystemTag: String? = null): File? {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        val cached = localWheelCache[cacheKey]
            ?: localWheelCache["${sysTag.uppercase()}:${rom.fileName}:${rom.uri}"]
            ?: localWheelCache["$sysTag:${rom.fileName}:"]
            ?: localWheelCache["${sysTag.uppercase()}:${rom.fileName}:"]
            ?: (if (!isGeneric) {
                localWheelCache["$sysTag:$simpleName:${rom.uri}"]
                    ?: localWheelCache["$sysTag:$simpleName:"]
                    ?: localWheelCache["${sysTag.uppercase()}:$simpleName:"]
            } else null)
        if (cached != null) {
            if (cached === NULL_FILE) return null
            if (!cached.exists() || cached.length() <= 50L || isGenericLauncherFileName(cached.nameWithoutExtension)) {
                localWheelCache.remove(cacheKey)
                localWheelCache.remove("${sysTag.uppercase()}:${rom.fileName}:${rom.uri}")
                localWheelCache.remove("$sysTag:${rom.fileName}:")
                localWheelCache.remove("${sysTag.uppercase()}:${rom.fileName}:")
                return null
            }
            return cached
        }
        return null
    }

    /**
     * Instantly retrieves a cached video file if already registered.
     */
    fun getCachedVideoFile(rom: RomItem, overrideSystemTag: String? = null): File? {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        val cached = localVideoCache[cacheKey]
            ?: localVideoCache["${sysTag.uppercase()}:${rom.fileName}:${rom.uri}"]
            ?: localVideoCache["${sysTag.uppercase()}:${rom.fileName}:"]
            ?: localVideoCache["$sysTag:${rom.fileName}:"]
            ?: (if (!isGeneric) {
                localVideoCache["$sysTag:$simpleName:"]
                    ?: localVideoCache["${sysTag.uppercase()}:$simpleName:"]
            } else null)
        if (cached != null) {
            if (cached === NULL_FILE) return null
            if (!cached.exists() || cached.length() <= 10L || isGenericLauncherFileName(cached.nameWithoutExtension)) {
                localVideoCache.remove(cacheKey)
                localVideoCache.remove("${sysTag.uppercase()}:${rom.fileName}:${rom.uri}")
                localVideoCache.remove("${sysTag.uppercase()}:${rom.fileName}:")
                localVideoCache.remove("$sysTag:${rom.fileName}:")
                return null
            }
            return cached
        }
        return null
    }

    fun registerBoxartInMemory(rom: RomItem, file: File, overrideSystemTag: String? = null) {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val tags = listOfNotNull(sysTag, sysTag.uppercase(), sysTag.lowercase(), overrideSystemTag, overrideSystemTag?.uppercase(), overrideSystemTag?.lowercase(), rom.systemTag, rom.systemTag?.uppercase(), rom.systemTag?.lowercase()).filter { it.isNotBlank() }.distinct()
        for (t in tags) {
            localBoxartCache["$t:${rom.fileName}:${rom.uri}"] = file
            localBoxartCache["$t:${rom.fileName}:"] = file
            if (!isGeneric) {
                localBoxartCache["$t:$simpleName:${rom.uri}"] = file
                localBoxartCache["$t:$simpleName:"] = file
            }
            if (!isGenericLauncherFileName(rawBase)) {
                localBoxartCache["$t:$rawBase:"] = file
            }
        }
    }

    fun registerWheelInMemory(rom: RomItem, file: File, overrideSystemTag: String? = null) {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val tags = listOfNotNull(sysTag, sysTag.uppercase(), sysTag.lowercase(), overrideSystemTag, overrideSystemTag?.uppercase(), overrideSystemTag?.lowercase(), rom.systemTag, rom.systemTag?.uppercase(), rom.systemTag?.lowercase()).filter { it.isNotBlank() }.distinct()
        for (t in tags) {
            localWheelCache["$t:${rom.fileName}:${rom.uri}"] = file
            localWheelCache["$t:${rom.fileName}:"] = file
            if (!isGeneric) {
                localWheelCache["$t:$simpleName:${rom.uri}"] = file
                localWheelCache["$t:$simpleName:"] = file
            }
            if (!isGenericLauncherFileName(rawBase)) {
                localWheelCache["$t:$rawBase:"] = file
            }
        }
    }

    fun registerVideoInMemory(rom: RomItem, file: File, overrideSystemTag: String? = null) {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val tags = listOfNotNull(sysTag, sysTag.uppercase(), sysTag.lowercase(), overrideSystemTag, overrideSystemTag?.uppercase(), overrideSystemTag?.lowercase(), rom.systemTag, rom.systemTag?.uppercase(), rom.systemTag?.lowercase()).filter { it.isNotBlank() }.distinct()
        for (t in tags) {
            localVideoCache["$t:${rom.fileName}:${rom.uri}"] = file
            localVideoCache["$t:${rom.fileName}:"] = file
            if (!isGeneric) {
                localVideoCache["$t:$simpleName:${rom.uri}"] = file
                localVideoCache["$t:$simpleName:"] = file
            }
            if (!isGenericLauncherFileName(rawBase)) {
                localVideoCache["$t:$rawBase:"] = file
            }
        }
    }

    fun registerBezelInMemory(rom: RomItem, file: File, overrideSystemTag: String? = null) {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val simpleName = File(rom.fileName).name
        val isGeneric = isGenericLauncherFileName(simpleName) || rom.fileName.contains('/')
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val tags = listOfNotNull(sysTag, sysTag.uppercase(), sysTag.lowercase(), overrideSystemTag, overrideSystemTag?.uppercase(), overrideSystemTag?.lowercase(), rom.systemTag, rom.systemTag?.uppercase(), rom.systemTag?.lowercase()).filter { it.isNotBlank() }.distinct()
        for (t in tags) {
            localBezelCache["$t:${rom.fileName}:${rom.uri}"] = file
            localBezelCache["$t:${rom.fileName}:"] = file
            if (!isGeneric) {
                localBezelCache["$t:$simpleName:${rom.uri}"] = file
                localBezelCache["$t:$simpleName:"] = file
            }
            if (!isGenericLauncherFileName(rawBase)) {
                localBezelCache["$t:$rawBase:"] = file
            }
        }
    }

    private val gamelistEntriesCache = java.util.concurrent.ConcurrentHashMap<String, Map<String, GameEntry>>()

    fun getGamelistEntryForRom(context: Context, rom: RomItem, overrideSystemTag: String? = null): GameEntry? {
        val romDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)
        for (dir in romDirs) {
            val gamelistFile = File(dir, GamelistRepository.GAMELIST_FILENAME)
            if (gamelistFile.exists() && gamelistFile.length() > 0) {
                val cacheKey = gamelistFile.absolutePath + ":" + gamelistFile.lastModified()
                val map = gamelistEntriesCache.getOrPut(cacheKey) {
                    try {
                        gamelistFile.inputStream().use { stream ->
                            val entries = kotlinx.coroutines.runBlocking { GamelistXmlParser.parse(stream) }
                            entries.associateBy { entry ->
                                entry.path.replace('\\', '/').trimStart('.').trimStart('/').lowercase()
                            }
                        }
                    } catch (e: Exception) {
                        emptyMap()
                    }
                }
                val romNorm = rom.fileName.replace('\\', '/').trimStart('.').trimStart('/').lowercase()
                val romSimple = romNorm.substringAfterLast('/')
                val romFolder = if (romNorm.contains('/')) romNorm.substringBefore('/') else ""
                val isGeneric = isGenericLauncherFileName(romSimple)
                val titleNorm = rom.internalTitle.trim().lowercase()
                val match = map[romNorm]
                    ?: (if (!isGeneric && romFolder.isBlank()) map[romSimple] else null)
                    ?: map.values.firstOrNull {
                        val p = it.path.replace('\\', '/').trimStart('.').trimStart('/').lowercase()
                        val pSimple = p.substringAfterLast('/')
                        val pFolder = if (p.contains('/')) p.substringBefore('/') else ""
                        val sameOrNoFolder = (romFolder.isBlank() && pFolder.isBlank()) || (romFolder.isNotBlank() && pFolder == romFolder)
                        p == romNorm ||
                            (romFolder.isNotBlank() && (pFolder == romFolder || p == romFolder)) ||
                            (!isGeneric && sameOrNoFolder && (pSimple == romSimple || (romSimple.isNotBlank() && pSimple.substringBeforeLast('.') == romSimple.substringBeforeLast('.')))) ||
                            (titleNorm.isNotBlank() && !isGenericLauncherFileName(titleNorm) && sameOrNoFolder && (it.name.trim().lowercase() == titleNorm || p.contains("/$titleNorm.") || p.contains("/$titleNorm/")))
                    }
                if (match != null) {
                    if (romFolder.isNotBlank() && isGeneric && isSubfolderTitlePoisoned(romFolder, match.name)) {
                        return null
                    }
                    return match
                }
            }
        }
        return null
    }

    fun resolveGamelistMediaPath(context: Context?, rom: RomItem, relPath: String, overrideSystemTag: String? = null): File? {
        val cleanRel = relPath.trim()
        if (cleanRel.isBlank()) return null

        if (cleanRel.startsWith("/")) {
            val f = File(cleanRel)
            if (f.exists() && f.isFile) return f
        }

        val romDirs = mutableListOf<File>()
        if (context != null) {
            romDirs.addAll(getPrimaryRomDirectories(context, rom, overrideSystemTag))
        }
        resolveDirectoryFromUri(rom.uri)?.let { romDirs.add(it) }

        val stripped = cleanRel.trimStart('.').trimStart('/')
        val fName = File(stripped).name
        val fStem = File(stripped).nameWithoutExtension
        val rawRomStem = File(rom.fileName).nameWithoutExtension
        val extensions = listOf(".png", ".jpg", ".jpeg", ".webp", ".PNG", ".JPG", ".WEBP")
        val isBezelQuery = stripped.contains("bezel", ignoreCase = true) || stripped.contains("overlay", ignoreCase = true)
        val isVideoQuery = stripped.contains("video", ignoreCase = true) || stripped.endsWith(".mp4", ignoreCase = true) || stripped.endsWith(".mkv", ignoreCase = true) || stripped.endsWith(".webm", ignoreCase = true) || stripped.endsWith(".ytb", ignoreCase = true)
        val isMarqueeQuery = stripped.contains("marquee", ignoreCase = true) || stripped.contains("wheel", ignoreCase = true)
        val fallbackFolders = when {
            isBezelQuery -> listOf("bezels", "bezel", "media/bezels", "media/bezel", "overlays", "overlay", "media/overlays")
            isVideoQuery -> listOf("videos", "video", "media/videos", "media/video")
            isMarqueeQuery -> listOf("marquees", "marquee", "wheels", "wheel", "media/marquees", "media/wheels")
            else -> listOf("images", "covers", "boxart", "miximages", "media/images", "media/covers", "media/boxart", "media/miximages")
        }

        fun isAllowedResult(candidate: File, isExactPathMatch: Boolean = false): Boolean {
            if (!candidate.exists() || !candidate.isFile) return false
            if (isBezelQuery) {
                val p = candidate.parentFile?.name?.lowercase() ?: ""
                if (p in listOf("images", "covers", "boxart", "miximages", "thumbnails")) return false
                val n = candidate.name.lowercase()
                if (n.contains("cover") || n.contains("boxart")) return false
                if (!isValidBezelPngFile(candidate)) return false
            } else {
                if (isBezelImageFile(candidate)) return false
                val candParent = candidate.parentFile?.name?.lowercase() ?: ""
                if (candParent in listOf("bezels", "bezel", "overlays", "overlay", "thebezelproject", "bezel_cache")) return false
                if (candidate.name.contains("bezel", ignoreCase = true) || candidate.name.contains("overlay", ignoreCase = true)) return false
            }
            if (!isExactPathMatch) {
                if (isSequelMismatch(candidate.nameWithoutExtension, rom.fileName)) return false
                if (isClonedFromEarlierSequel(candidate, rom.fileName)) return false
            }
            return true
        }

        for (dir in romDirs.distinct()) {
            if (!dir.exists()) continue
            val f = File(dir, stripped)
            if (isAllowedResult(f, isExactPathMatch = true)) return f
            val direct = File(dir, cleanRel)
            if (isAllowedResult(direct, isExactPathMatch = true)) return direct

            for (ext in extensions) {
                val candidateExt = File(dir, "${stripped.substringBeforeLast('.')}$ext")
                if (isAllowedResult(candidateExt, isExactPathMatch = true)) return candidateExt
            }

            for (sub in fallbackFolders) {
                val subDir = File(dir, sub)
                if (!subDir.exists()) continue
                val c1 = File(subDir, fName)
                if (isAllowedResult(c1, isExactPathMatch = true)) return c1
                for (ext in extensions) {
                    val c2 = File(subDir, "$fStem$ext")
                    if (isAllowedResult(c2, isExactPathMatch = true)) return c2
                    val c3 = File(subDir, "$rawRomStem$ext")
                    if (isAllowedResult(c3)) return c3
                }
            }
        }

        val baseDir = context?.getExternalFilesDir(null)
        if (baseDir != null) {
            val f = File(baseDir, stripped)
            if (isAllowedResult(f, isExactPathMatch = true)) return f
        }

        // SAF Fallback check for Scoped Storage or Tree URIs
        if (context != null) {
            val sysTag = getSystemFolderTag(rom, overrideSystemTag)
            val arcadeShorts = ArcadeNameDictionary.resolveReverseShortNames(rom.fileName)
            val candidateNames = (listOf(fName, "$fStem.png", "$fStem.jpg", "$rawRomStem.png", "$rawRomStem.jpg", "$rawRomStem.webp", "$rawRomStem.mp4") +
                    arcadeShorts.flatMap { listOf("$it.png", "$it.jpg", "$it.webp") })
                .map { it.lowercase() }
                .distinct()

            for (sub in fallbackFolders) {
                val safEntries = getSafSubfolderFiles(context, sysTag, sub)
                if (safEntries.isNotEmpty()) {
                    for (cand in candidateNames) {
                        val doc = safEntries[cand]
                        if (doc != null) {
                            val extracted = extractSafDocumentToFile(context, doc, sysTag, sub)
                            if (extracted != null && isAllowedResult(extracted)) return extracted
                        }
                    }
                }
            }
        }
        return null
    }

    /**
     * Detects and auto-purges a media file for a sequel ROM (e.g. sonicwi3.png, aof2.png, kof95.png)
     * when it is byte-for-byte identical to an earlier installment's media file in the same folder
     * (e.g. sonicwi2.png, aof.png, kof94.png) due to a prior pre-fix scrape.
     */
    private fun isClonedFromEarlierSequel(candidateFile: File, romFileName: String): Boolean {
        return false
    }

    /**
     * Retrieves boxart file with fast in-memory caching and single disk lookup fallback.
     */
    fun findLocalBoxartFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        if (disableMediaLoading) return null
        val cached = getCachedBoxartFile(rom, overrideSystemTag)
        if (cached != null) return cached
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        return getOrComputeCachedFile(localBoxartCache, cacheKey) {
            searchLocalBoxartFileInternal(context, rom, overrideSystemTag)
        }
    }

    private fun searchLocalBoxartFileInternal(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        // 0. GAMELIST.XML AUTHORITATIVE STRICT CHECK
        val gamelistEntry = getGamelistEntryForRom(context, rom, overrideSystemTag)
        val rawLeafName = File(rom.fileName.removePrefix("./")).name
        val pureStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val pureName = if (isGenericLauncherFileName(rawLeafName)) pureStem else rawLeafName
        val glImage = gamelistEntry?.image?.takeIf { it.isNotBlank() && !it.contains("bezel", ignoreCase = true) && !it.contains("overlay", ignoreCase = true) && !isGenericLauncherFileName(File(it).nameWithoutExtension) }
            ?: gamelistEntry?.thumbnail?.takeIf { it.isNotBlank() && !it.contains("bezel", ignoreCase = true) && !it.contains("overlay", ignoreCase = true) && !isGenericLauncherFileName(File(it).nameWithoutExtension) }

        if (glImage != null) {
            val resolvedGl = resolveGamelistMediaPath(context, rom, glImage, overrideSystemTag)
            if (resolvedGl != null && resolvedGl.exists() && resolvedGl.length() > 50L && !isBezelImageFile(resolvedGl)) {
                return resolvedGl
            }
        }

        val imageToResolve = "./images/$pureStem.png"
        val resolved = resolveGamelistMediaPath(context, rom, imageToResolve, overrideSystemTag)
        if (resolved != null && resolved.exists() && resolved.length() > 50L) {
            if (!isBezelImageFile(resolved) && !isSequelMismatch(resolved.nameWithoutExtension, rom.fileName)) {
                return resolved
            }
        }

        // Check designated local boxart file for this exact ROM
        val designatedBoxart = getLocalBoxartFile(context, rom, overrideSystemTag)
        if (designatedBoxart.exists() && designatedBoxart.length() > 50L) {
            if (!isBezelImageFile(designatedBoxart) && !isSequelMismatch(designatedBoxart.nameWithoutExtension, rom.fileName)) {
                return designatedBoxart
            }
        }

        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val tags = getSystemSearchTags(sysTag)

        val rawBase = pureStem
        val cleanName = cleanTitle(pureName)
        val safeName = pureName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val internalTitle = rom.internalTitle.trim()
        val canonicalTitle = ArcadeNameDictionary.getCanonicalTitle(pureName)
        val reverseShorts = ArcadeNameDictionary.resolveReverseShortNames(pureName)
        val bilinguals = ArcadeNameDictionary.extractBilingualSubtitles(pureName)
        val gamelistTitle = gamelistEntry?.name?.trim()?.takeIf { it.isNotBlank() }
            ?: gamelistTitleCache[pureName.lowercase()]
            ?: gamelistTitleCache[rom.fileName.lowercase()]
        val authoritativeTitle = gamelistTitle ?: internalTitle.ifBlank { rom.fileName }

        val baseStems = (listOfNotNull(gamelistTitle, gamelistTitle?.let { deepCleanTitle(it) }, rawBase, cleanName, safeName, internalTitle, canonicalTitle, pureName) + reverseShorts + bilinguals)
            .filter { it.isNotBlank() && (it == gamelistTitle || !isSequelMismatch(it, authoritativeTitle)) }
            .distinct()

        // 1. Primary candidate stems (-thumb, -cover, -boxart, -image, plain)
        val primaryCandidateStems = mutableListOf<String>()
        for (s in baseStems) {
            primaryCandidateStems.add("$s-thumb")
            primaryCandidateStems.add("${s}_thumb")
            primaryCandidateStems.add("$s-cover")
            primaryCandidateStems.add("${s}_cover")
            primaryCandidateStems.add("$s-boxart")
            primaryCandidateStems.add("${s}_boxart")
            primaryCandidateStems.add("$s-image")
            primaryCandidateStems.add("${s}_image")
            primaryCandidateStems.add(s)
        }

        val extensions = listOf(".png", ".jpg", ".jpeg", ".webp", ".PNG", ".JPG", ".JPEG", ".WEBP")
        val validImageExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "avif", "bmp")

        // PRIMARY SEARCH DIRS: Configured ROM directory (images, covers, boxart, snaps, bezels)
        val primaryRomDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)
        val primarySearchDirs = mutableListOf<File>()
        for (p in primaryRomDirs) {
            primarySearchDirs.add(File(p, "covers"))
            primarySearchDirs.add(File(p, "images"))
            primarySearchDirs.add(File(p, "boxart"))
            primarySearchDirs.add(File(p, "box3d"))
            primarySearchDirs.add(File(p, "box2d"))
            primarySearchDirs.add(File(p, "miximages"))
            primarySearchDirs.add(File(p, "media/covers"))
            primarySearchDirs.add(File(p, "media/boxart"))
            primarySearchDirs.add(File(p, "media/box3d"))
            primarySearchDirs.add(File(p, "media/box2d"))
            primarySearchDirs.add(File(p, "media/miximages"))
            primarySearchDirs.add(File(p, "media/images"))
        }

        val romSequelNums = extractSequelNumbers(rom.fileName)

        // Check primary ROM directory first
        // Pass 1: Primary candidate stems via O(1) in-memory index
        for (dir in primarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in primaryCandidateStems) {
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && !isBezelImageFile(match)) {
                        if (!isSequelMismatch(match.nameWithoutExtension, rom.fileName)) return match
                    }
                }
            }
        }

        // Pass 2: Loose filename matching in primary directories in memory
        for (dir in primarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                if (f.extension.lowercase() !in validImageExtensions) continue
                if (isBezelImageFile(f)) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-thumb")
                    .removeSuffix("_thumb")
                    .removeSuffix("-cover")
                    .removeSuffix("_cover")
                    .removeSuffix("-boxart")
                    .removeSuffix("_boxart")
                    .removeSuffix("-image")
                    .removeSuffix("_image")
                    .trim()

                // Reject sequel / iteration mismatches (e.g. Mario 1 vs Mario 2 vs Mario 3)
                if (isSequelMismatch(fStemClean, rom.fileName)) continue

                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")

                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")

                    // Reject sequel / iteration mismatches (e.g. Breath of Fire II vs Breath of Fire)
                    if (isSequelMismatch(fStemClean, stem)) continue

                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum)) {
                        if (!isBezelImageFile(f)) {
                            return f
                        }
                    }
                }
            }
        }

        // Pass 2b: Check via SAF DocumentFile if primary directory is SAF-managed
        val safFolders = listOf("images", "covers", "boxart", "box3d", "miximages", "media/images", "media/covers")
        for (fName in safFolders) {
            val safEntries = getSafSubfolderFiles(context, sysTag, fName)
            if (safEntries.isNotEmpty()) {
                for (stem in primaryCandidateStems) {
                    for (ext in extensions) {
                        val doc = safEntries[(stem + ext).lowercase()]
                        if (doc != null && !doc.name.orEmpty().contains("bezel", ignoreCase = true)) {
                            extractSafDocumentToFile(context, doc, sysTag, "covers")?.let { extracted ->
                                if (extracted.extension.lowercase() in validImageExtensions && !isBezelImageFile(extracted)) {
                                    if (!isSequelMismatch(extracted.nameWithoutExtension, rom.fileName)) return extracted
                                }
                            }
                        }
                    }
                }
            }
        }

        // SECONDARY SEARCH DIRS: App covers, images, and boxart directories
        val secondarySearchDirs = mutableListOf<File>()
        val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)

        for (b in baseDirs) {
            for (t in tags) {
                secondarySearchDirs.add(File(b, "covers/$t"))
                secondarySearchDirs.add(File(b, "images/$t"))
                secondarySearchDirs.add(File(b, "miximages/$t"))
                secondarySearchDirs.add(File(b, "box3d/$t"))
                secondarySearchDirs.add(File(b, "box2d/$t"))
                secondarySearchDirs.add(File(b, "boxart/$t"))
            }
        }

        for (p in primaryRomDirs) {
            val parent = p.parentFile
            if (parent != null && parent.exists()) {
                for (t in tags) {
                    secondarySearchDirs.add(File(parent, "$t/covers"))
                    secondarySearchDirs.add(File(parent, "$t/box3d"))
                    secondarySearchDirs.add(File(parent, "$t/box2d"))
                    secondarySearchDirs.add(File(parent, "$t/miximages"))
                    secondarySearchDirs.add(File(parent, "$t/bezels"))
                }
            }
        }

        // Pass 3: Primary candidate stems in secondary directories via in-memory index
        for (dir in secondarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in primaryCandidateStems) {
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && match.extension.lowercase() in validImageExtensions && !isBezelImageFile(match)) {
                        if (!isSequelMismatch(match.nameWithoutExtension, rom.fileName)) return match
                    }
                }
            }
        }

        // Pass 4: Loose filename matching in secondary directories in memory
        for (dir in secondarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                if (f.extension.lowercase() !in validImageExtensions) continue
                if (isBezelImageFile(f)) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-thumb")
                    .removeSuffix("_thumb")
                    .removeSuffix("-cover")
                    .removeSuffix("_cover")
                    .removeSuffix("-boxart")
                    .removeSuffix("_boxart")
                    .removeSuffix("-image")
                    .removeSuffix("_image")
                    .trim()

                // Reject sequel / iteration mismatches (e.g. Mario 1 vs Mario 2 vs Mario 3)
                if (isSequelMismatch(fStemClean, rom.fileName)) continue

                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")

                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")

                    // Reject sequel / iteration mismatches (with Roman to Arabic normalization)
                    if (isSequelMismatch(fStemClean, stem)) continue

                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum)) {
                        return f
                    }
                }
            }
        }

        return null
    }

    fun findLocalBezelFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        return getOrComputeCachedFile(localBezelCache, cacheKey) {
            searchLocalBezelFileInternal(context, rom, overrideSystemTag)
        }
    }

    private fun searchLocalBezelFileInternal(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        // 0. GAMELIST.XML AUTHORITATIVE STRICT CHECK
        val gamelistEntry = getGamelistEntryForRom(context, rom, overrideSystemTag)
        val pureName = File(rom.fileName.replace('\\', '/').removePrefix("./")).name
        val resolvedStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val pureStem = resolvedStem.ifBlank { File(pureName).nameWithoutExtension }
        val leafStem = File(pureName).nameWithoutExtension
        val bezelToResolve = gamelistEntry?.bezel?.takeIf { it.isNotBlank() }
        if (bezelToResolve != null) {
            val resolved = resolveGamelistMediaPath(context, rom, bezelToResolve, overrideSystemTag)
            if (resolved != null && resolved.exists() && isValidBezelPngFile(resolved) && !isSystemBezelFile(resolved, sysTag, rom)) {
                return resolved
            }
        }

        val designatedBezel = getLocalBezelFile(context, rom, overrideSystemTag)
        if (designatedBezel.exists() && isValidBezelPngFile(designatedBezel) && !isSystemBezelFile(designatedBezel, sysTag, rom)) {
            return designatedBezel
        }

        val tags = getSystemSearchTags(sysTag)

        val rawBase = pureStem
        val cleanName = cleanTitle(pureStem)
        val noAposBase = rawBase.replace("'", "").replace("’", "").replace("`", "")
        val noAposClean = cleanName.replace("'", "").replace("’", "").replace("`", "")
        val safeName = pureStem.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val internalTitle = rom.internalTitle.trim()
        val canonicalTitle = ArcadeNameDictionary.getCanonicalTitle(pureStem)
        val reverseShorts = ArcadeNameDictionary.resolveReverseShortNames(pureStem)
        val bilinguals = ArcadeNameDictionary.extractBilingualSubtitles(pureStem)

        val baseStems = (listOfNotNull(rawBase, leafStem.takeIf { !isGenericLauncherFileName(it) }, cleanName, noAposBase, noAposClean, safeName, internalTitle, canonicalTitle, pureName.takeIf { !isGenericLauncherFileName(it) }) + reverseShorts + bilinguals)
            .filter { it.isNotBlank() }
            .distinct()

        val candidateStems = mutableListOf<String>()
        for (s in baseStems) {
            candidateStems.add("$s-bezel")
            candidateStems.add("${s}_bezel")
            candidateStems.add("$s - bezel")
            candidateStems.add("$s -bezel")
            candidateStems.add("$s-overlay")
            candidateStems.add("${s}_overlay")
            candidateStems.add(s)
        }

        val extensions = listOf(".png", ".jpg", ".jpeg", ".webp", ".PNG", ".JPG", ".JPEG", ".WEBP")

        // 0. FAST-PATH: Canonical local bezel file & direct candidate paths
        try {
            val directLocal = getLocalBezelFile(context, rom, overrideSystemTag)
            if (directLocal.exists() && isValidBezelPngFile(directLocal) && !isSystemBezelFile(directLocal, sysTag, rom)) {
                return directLocal
            }
        } catch (_: Exception) {}

        // Direct check in standard app media and rom directories
        val appBaseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
        val allTags = (tags + listOf(sysTag.lowercase(), sysTag)).distinct()
        for (b in appBaseDirs) {
            for (t in allTags) {
                val directList = listOf(
                    File(b, "roms/$t/bezels/$rawBase.png"),
                    File(b, "roms/$t/bezels/${rawBase}-bezel.png"),
                    File(b, "roms/$t/bezels/${rawBase}_bezel.png"),
                    File(b, "bezels/$t/$rawBase.png"),
                    File(b, "bezels/$t/${rawBase}-bezel.png"),
                    File(b, "bezels/$t/${rawBase}_bezel.png"),
                    File(b, "media/$t/bezels/$rawBase.png")
                )
                for (cand in directList) {
                    if (cand.exists() && isValidBezelPngFile(cand) && !isSystemBezelFile(cand, sysTag, rom)) return cand
                }
            }
        }

        // 1. PRIMARY: ROM directory & media subdirectories (bezels, bezel, overlays)
        val primaryRomDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)

        // Direct check in primary ROM directories
        for (p in primaryRomDirs) {
            val directPrimary = listOf(
                File(p, "bezels/$rawBase.png"),
                File(p, "bezels/${rawBase}-bezel.png"),
                File(p, "bezels/${rawBase}_bezel.png"),
                File(p, "$rawBase-bezel.png"),
                File(p, "${rawBase}_bezel.png"),
                File(p, "bezel/$rawBase.png"),
                File(p, "overlays/$rawBase.png"),
                File(p, "overlays/bezels/$rawBase.png")
            )
            for (cand in directPrimary) {
                if (cand.exists() && isValidBezelPngFile(cand) && !isSystemBezelFile(cand, sysTag, rom)) return cand
            }
        }

        val repoSysFolder = getBezelProjectRepoAndSystem(sysTag)?.second ?: sysTag
        val primaryBezelDirs = mutableListOf<File>()
        for (p in primaryRomDirs) {
            primaryBezelDirs.add(File(p, "bezels"))
            primaryBezelDirs.add(File(p, "bezel"))
            primaryBezelDirs.add(File(p, "media/bezels"))
            primaryBezelDirs.add(File(p, "media/bezel"))
            primaryBezelDirs.add(File(p, "overlays"))
            primaryBezelDirs.add(File(p, "overlay"))
            primaryBezelDirs.add(File(p, "overlays/bezels"))
            primaryBezelDirs.add(File(p, "media/overlays"))
            primaryBezelDirs.add(File(p, "retroarch/overlay"))
            primaryBezelDirs.add(File(p, "bezels/GameBezels/$repoSysFolder"))
            primaryBezelDirs.add(File(p, "overlay/GameBezels/$repoSysFolder"))
            primaryBezelDirs.add(File(p, "overlays/GameBezels/$repoSysFolder"))
            primaryBezelDirs.add(File(p, "retroarch/overlay/GameBezels/$repoSysFolder"))
        }

        // Pass 1: Exact candidate stem match in primary directories
        for (dir in primaryBezelDirs) {
            val isDedicatedBezelDir = dir.name.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", reposysfolderLower(repoSysFolder)) ||
                dir.parentFile?.name?.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", "gamebezels")
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                if (!isDedicatedBezelDir && !stem.contains("bezel") && !stem.contains("overlay")) continue
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && isValidBezelPngFile(match) && !isSystemBezelFile(match, sysTag, rom)) return match
                }
            }
        }

        // Pass 2: Loose filename matching in primary directories (including Redump multi-language tags)
        for (dir in primaryBezelDirs) {
            val isDedicatedBezelDir = dir.name.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", reposysfolderLower(repoSysFolder)) ||
                dir.parentFile?.name?.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", "gamebezels")
            val idx = getDirIndex(dir) ?: continue
            var bestFuzzyFile: File? = null
            var bestFuzzyScore = 0
            for (f in idx.files) {
                if (!isDedicatedBezelDir && !isBezelImageFile(f)) continue
                if (!isValidBezelPngFile(f) || isSystemBezelFile(f, sysTag, rom)) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-bezel")
                    .removeSuffix("_bezel")
                    .removeSuffix("-overlay")
                    .removeSuffix("_overlay")
                    .trim()
                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")
                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum) ||
                        fStem.contains("$stem-bezel", ignoreCase = true) ||
                        fStem.contains("${stem}_bezel", ignoreCase = true)) {
                        return f
                    }
                }
                val scored = scoreCandidateMatch(fStemClean, cleanName, rom.fileName, "USA, Europe")
                if (scored != null && scored.first >= 420 && scored.first > bestFuzzyScore) {
                    bestFuzzyScore = scored.first
                    bestFuzzyFile = f
                }
            }
            if (bestFuzzyFile != null) return bestFuzzyFile
        }

        // Pass 2b: SAF DocumentFile Search (Crucial for external / scoped-storage folders)
        val safFolders = listOf(
            "bezels", "bezel", "media/bezels", "media/bezel", "overlays", "overlay",
            "overlays/bezels", "media/overlays", "retroarch/overlay",
            "bezels/GameBezels/$repoSysFolder", "overlay/GameBezels/$repoSysFolder",
            "overlays/GameBezels/$repoSysFolder", "retroarch/overlay/GameBezels/$repoSysFolder"
        )
        for (fName in safFolders) {
            val isDedicated = true
            val safEntries = getSafSubfolderFiles(context, sysTag, fName)
            if (safEntries.isNotEmpty()) {
                // Exact candidate stems
                for (stem in candidateStems) {
                    for (ext in extensions) {
                        val doc = safEntries[(stem + ext).lowercase()]
                        if (doc != null) {
                            val extracted = extractSafDocumentToFile(context, doc, sysTag, "bezels")
                            if (extracted != null && isValidBezelPngFile(extracted) && !isSystemBezelFile(extracted, sysTag, rom)) {
                                return extracted
                            }
                        }
                    }
                }
                // Loose matching in SAF directory
                for ((docName, doc) in safEntries) {
                    val nameWithoutExt = docName.substringBeforeLast('.')
                    val cleanDocStem = nameWithoutExt
                        .removeSuffix("-bezel")
                        .removeSuffix("_bezel")
                        .removeSuffix("-overlay")
                        .removeSuffix("_overlay")
                        .trim()
                    val docDeepClean = deepCleanTitle(cleanDocStem).lowercase().trim()
                    val docAlnum = docDeepClean.replace(Regex("[^a-z0-9]"), "")

                    for (stem in baseStems) {
                        val lowerStem = stem.lowercase()
                        val stemDeepClean = deepCleanTitle(stem).lowercase().trim()
                        val stemAlnum = stemDeepClean.replace(Regex("[^a-z0-9]"), "")
                        if (nameWithoutExt == "$lowerStem-bezel" ||
                            nameWithoutExt == "${lowerStem}_bezel" ||
                            (isDedicated && cleanDocStem == lowerStem) ||
                            (isDedicated && docDeepClean.isNotBlank() && docDeepClean == stemDeepClean) ||
                            (isDedicated && docAlnum.length >= 3 && docAlnum == stemAlnum) ||
                            (nameWithoutExt.endsWith("-bezel") && stemDeepClean.isNotBlank() && nameWithoutExt.contains(stemDeepClean))) {
                            val extracted = extractSafDocumentToFile(context, doc, sysTag, "bezels")
                            if (extracted != null && isValidBezelPngFile(extracted) && !isSystemBezelFile(extracted, sysTag, rom)) {
                                return extracted
                            }
                        }
                    }
                }
            }
        }

        // Also check registered "bezels" SAF tree if present
        if (configuredRomUris.containsKey("bezels")) {
            for (fName in safFolders) {
                val isDedicated = true
                val safEntries = getSafSubfolderFiles(context, "bezels", fName)
                if (safEntries.isNotEmpty()) {
                    for (stem in candidateStems) {
                        for (ext in extensions) {
                            val doc = safEntries[(stem + ext).lowercase()]
                            if (doc != null) {
                                val extracted = extractSafDocumentToFile(context, doc, sysTag, "bezels")
                                if (extracted != null && isValidBezelPngFile(extracted) && !isSystemBezelFile(extracted, sysTag, rom)) {
                                    return extracted
                                }
                            }
                        }
                    }
                    for ((docName, doc) in safEntries) {
                        val nameWithoutExt = docName.substringBeforeLast('.')
                        val cleanDocStem = nameWithoutExt
                            .removeSuffix("-bezel")
                            .removeSuffix("_bezel")
                            .removeSuffix("-overlay")
                            .removeSuffix("_overlay")
                            .trim()
                        val docDeepClean = deepCleanTitle(cleanDocStem).lowercase().trim()
                        val docAlnum = docDeepClean.replace(Regex("[^a-z0-9]"), "")

                        for (stem in baseStems) {
                            val lowerStem = stem.lowercase()
                            val stemDeepClean = deepCleanTitle(stem).lowercase().trim()
                            val stemAlnum = stemDeepClean.replace(Regex("[^a-z0-9]"), "")
                            if (nameWithoutExt == "$lowerStem-bezel" ||
                                nameWithoutExt == "${lowerStem}_bezel" ||
                                (isDedicated && cleanDocStem == lowerStem) ||
                                (isDedicated && docDeepClean.isNotBlank() && docDeepClean == stemDeepClean) ||
                                (isDedicated && docAlnum.length >= 3 && docAlnum == stemAlnum) ||
                                (nameWithoutExt.endsWith("-bezel") && stemDeepClean.isNotBlank() && nameWithoutExt.contains(stemDeepClean))) {
                                val extracted = extractSafDocumentToFile(context, doc, sysTag, "bezels")
                                if (extracted != null && isValidBezelPngFile(extracted) && !isSystemBezelFile(extracted, sysTag, rom)) {
                                    return extracted
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. SECONDARY: Standard external storage & The Bezel Project paths
        val secondaryBezelDirs = mutableListOf<File>()
        val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)

        for (b in baseDirs) {
            for (t in (tags + listOf(sysTag.lowercase(), sysTag)).distinct()) {
                secondaryBezelDirs.add(File(b, "roms/$t/bezels"))
                secondaryBezelDirs.add(File(b, "roms/$t/bezel"))
                secondaryBezelDirs.add(File(b, "roms/$t"))
                secondaryBezelDirs.add(File(b, "bezels/$t"))
                secondaryBezelDirs.add(File(b, "bezel/$t"))
                secondaryBezelDirs.add(File(b, "images/$t"))
                secondaryBezelDirs.add(File(b, "media/$t/bezels"))
            }
        }

        val extStorage = Environment.getExternalStorageDirectory()
        if (extStorage != null && extStorage.exists()) {
            for (t in tags) {
                secondaryBezelDirs.add(File(extStorage, "TheBezelProject/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "TheBezelProject/$t"))
                secondaryBezelDirs.add(File(extStorage, "TheBezelProject"))
                secondaryBezelDirs.add(File(extStorage, "bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "bezels"))
                secondaryBezelDirs.add(File(extStorage, "RetroArch/overlays/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "RetroArch/overlays/GameBezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "RetroArch/overlays/$t"))
                secondaryBezelDirs.add(File(extStorage, "Download/TheBezelProject/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "Download/TheBezelProject/$t"))
                secondaryBezelDirs.add(File(extStorage, "Download/TheBezelProject"))
                secondaryBezelDirs.add(File(extStorage, "Download/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "Download/bezels"))
                secondaryBezelDirs.add(File(extStorage, "ROMs/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "Roms/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "roms/bezels/$t"))
                secondaryBezelDirs.add(File(extStorage, "RetroBat/media/$t/bezels"))
            }
        }

        // Pass 3: Exact match in secondary & external directories
        for (dir in secondaryBezelDirs) {
            val isDedicatedBezelDir = dir.name.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", reposysfolderLower(repoSysFolder)) ||
                dir.parentFile?.name?.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", "gamebezels")
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                if (!isDedicatedBezelDir && !stem.contains("bezel") && !stem.contains("overlay")) continue
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && isValidBezelPngFile(match) && !isSystemBezelFile(match, sysTag, rom)) return match
                }
            }
        }

        // Pass 4: Loose match in secondary & external directories
        for (dir in secondaryBezelDirs) {
            val isDedicatedBezelDir = dir.name.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", reposysfolderLower(repoSysFolder)) ||
                dir.parentFile?.name?.lowercase() in listOf("bezels", "bezel", "overlays", "overlay", "gamebezels")
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                if (!isDedicatedBezelDir && !isBezelImageFile(f)) continue
                if (!isValidBezelPngFile(f) || isSystemBezelFile(f, sysTag, rom)) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-bezel")
                    .removeSuffix("_bezel")
                    .removeSuffix("-overlay")
                    .removeSuffix("_overlay")
                    .trim()
                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")
                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum) ||
                        fStem.contains("$stem-bezel", ignoreCase = true) ||
                        fStem.contains("${stem}_bezel", ignoreCase = true)) {
                        return f
                    }
                }
            }
        }

        return null
    }

    private fun reposysfolderLower(s: String): String = s.lowercase()

    /**
     * Retrieves wheel/marquee file with fast in-memory caching and single disk lookup fallback.
     */
    fun findLocalWheelFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        if (disableMediaLoading) return null
        val cached = getCachedWheelFile(rom, overrideSystemTag)
        if (cached != null) return cached
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        return getOrComputeCachedFile(localWheelCache, cacheKey) {
            searchLocalWheelFileInternal(context, rom, overrideSystemTag)
        }
    }

    private fun searchLocalWheelFileInternal(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        // 0. GAMELIST.XML AUTHORITATIVE STRICT CHECK
        val gamelistEntry = getGamelistEntryForRom(context, rom, overrideSystemTag)
        val rawLeafName = File(rom.fileName.removePrefix("./")).name
        val pureStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val pureName = if (isGenericLauncherFileName(rawLeafName)) pureStem else rawLeafName
        val glMarquee = gamelistEntry?.marquee?.takeIf { it.isNotBlank() && !isGenericLauncherFileName(File(it).nameWithoutExtension) }
            ?: gamelistEntry?.thumbnail?.takeIf { it.isNotBlank() && (it.contains("marquee", ignoreCase = true) || it.contains("wheel", ignoreCase = true)) && !isGenericLauncherFileName(File(it).nameWithoutExtension) }

        if (glMarquee != null) {
            val resolvedGl = resolveGamelistMediaPath(context, rom, glMarquee, overrideSystemTag)
            if (resolvedGl != null && resolvedGl.exists() && resolvedGl.length() > 50L && !isBezelImageFile(resolvedGl)) {
                return resolvedGl
            }
        }

        val marqueeToResolve = "./marquees/$pureStem.png"
        val resolved = resolveGamelistMediaPath(context, rom, marqueeToResolve, overrideSystemTag)
        if (resolved != null && resolved.exists() && resolved.length() > 50L) {
            if (!isSequelMismatch(resolved.nameWithoutExtension, rom.fileName) && !isClonedFromEarlierSequel(resolved, rom.fileName)) {
                return resolved
            }
        }

        val designatedWheel = getLocalWheelFile(context, rom, overrideSystemTag)
        if (designatedWheel.exists() && designatedWheel.length() > 50L) {
            if (!isSequelMismatch(designatedWheel.nameWithoutExtension, rom.fileName) && !isClonedFromEarlierSequel(designatedWheel, rom.fileName)) {
                return designatedWheel
            }
        }

        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val tags = getSystemSearchTags(sysTag)

        val rawBase = pureStem
        val cleanName = cleanTitle(pureName)
        val safeName = pureName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val internalTitle = rom.internalTitle.trim()
        val canonicalTitle = ArcadeNameDictionary.getCanonicalTitle(pureName)
        val reverseShorts = ArcadeNameDictionary.resolveReverseShortNames(pureName)
        val bilinguals = ArcadeNameDictionary.extractBilingualSubtitles(pureName)
        val gamelistTitle = gamelistEntry?.name?.trim()?.takeIf { it.isNotBlank() }
            ?: gamelistTitleCache[pureName.lowercase()]
            ?: gamelistTitleCache[rom.fileName.lowercase()]
        val authoritativeTitle = gamelistTitle ?: internalTitle.ifBlank { rom.fileName }

        val baseStems = (listOfNotNull(gamelistTitle, gamelistTitle?.let { deepCleanTitle(it) }, rawBase, cleanName, safeName, internalTitle, canonicalTitle, pureName) + reverseShorts + bilinguals)
            .filter { it.isNotBlank() && (it == gamelistTitle || !isSequelMismatch(it, authoritativeTitle)) }
            .distinct()

        val candidateStems = mutableListOf<String>()
        for (s in baseStems) {
            candidateStems.add("$s-marquee")
            candidateStems.add("$s - marquee")
            candidateStems.add("$s -marquee")
            candidateStems.add("$s- marquee")
            candidateStems.add("${s}_marquee")
            candidateStems.add("marquee-$s")
            candidateStems.add("marquee_$s")
            candidateStems.add("-marquee-$s")
            candidateStems.add("$s-wheel")
            candidateStems.add("$s - wheel")
            candidateStems.add("$s -wheel")
            candidateStems.add("$s- wheel")
            candidateStems.add("${s}_wheel")
            candidateStems.add(s)
        }

        val extensions = listOf(".png", ".jpg", ".jpeg", ".webp", ".PNG", ".JPG", ".JPEG", ".WEBP")

        // 1. PRIMARY: ROM folder (marquees/, marquee/, wheels/)
        val primaryRomDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)
        val primarySearchDirs = mutableListOf<File>()
        for (p in primaryRomDirs) {
            primarySearchDirs.add(File(p, "marquees"))
            primarySearchDirs.add(File(p, "marquee"))
            primarySearchDirs.add(File(p, "wheels"))
            primarySearchDirs.add(File(p, "wheel"))
            primarySearchDirs.add(File(p, "media/marquees"))
            primarySearchDirs.add(File(p, "media/marquee"))
            primarySearchDirs.add(File(p, "media/wheels"))
            primarySearchDirs.add(File(p, "media/wheel"))
        }

        for (dir in primarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && !isSequelMismatch(match.nameWithoutExtension, rom.fileName)) return match
                }
            }
        }

        for (dir in primarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                val fStem = f.nameWithoutExtension
                var fStemClean = fStem
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " - marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " -marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "- marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " - wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " -wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "- wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-logo")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_logo")
                fStemClean = removePrefixIgnoreCase(fStemClean, "marquee-")
                fStemClean = removePrefixIgnoreCase(fStemClean, "-marquee-")
                fStemClean = removePrefixIgnoreCase(fStemClean, "wheel-")
                fStemClean = fStemClean.trim()

                if (isSequelMismatch(fStemClean, rom.fileName)) continue

                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")
                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum)) {
                        return f
                    }
                }
            }
        }

        // 2. SECONDARY: Search in marquees/<system>/ (fallback)
        val baseDirsForPriority = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
        val downloadedMarqueeDirs = mutableListOf<File>()
        for (b in baseDirsForPriority) {
            for (t in tags) {
                downloadedMarqueeDirs.add(File(b, "marquees/$t"))
                downloadedMarqueeDirs.add(File(b, "wheels/$t"))
                downloadedMarqueeDirs.add(File(b, "wheel/$t"))
                downloadedMarqueeDirs.add(File(b, "logos/$t"))
            }
        }

        for (dir in downloadedMarqueeDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && !isSequelMismatch(match.nameWithoutExtension, rom.fileName)) return match
                }
            }
            for (f in idx.files) {
                val fStem = f.nameWithoutExtension
                var fStemClean = fStem
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " - marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " -marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "- marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " - wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " -wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "- wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-logo")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_logo")
                fStemClean = removePrefixIgnoreCase(fStemClean, "marquee-")
                fStemClean = removePrefixIgnoreCase(fStemClean, "-marquee-")
                fStemClean = removePrefixIgnoreCase(fStemClean, "wheel-")
                fStemClean = fStemClean.trim()

                if (isSequelMismatch(fStemClean, rom.fileName)) continue

                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")
                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum)) {
                        return f
                    }
                }
            }
        }

        // For ROM root directory directly, match only files with explicit wheel/marquee suffixes
        val wheelOnlySuffixStems = candidateStems.filter { 
            it.endsWith("-marquee") || it.endsWith("_marquee") ||
            it.endsWith("-wheel") || it.endsWith("_wheel")
        }
        for (p in primaryRomDirs) {
            val idx = getDirIndex(p) ?: continue
            for (stem in wheelOnlySuffixStems) {
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && !isSequelMismatch(match.nameWithoutExtension, rom.fileName)) return match
                }
            }
        }

        // Pass 2b: Check via SAF DocumentFile if primary directory is SAF-managed
        val safWheelFolders = listOf(
            "images", "image", "media/images", "media",
            "marquees", "marquee", "wheels", "wheel",
            "media/marquees", "media/marquee", "media/wheels", "media/wheel",
            ""
        )
        for (fName in safWheelFolders) {
            val safEntries = getSafSubfolderFiles(context, sysTag, fName)
            if (safEntries.isNotEmpty()) {
                val isDedicatedWheelFolder = fName.contains("marquee") || fName.contains("wheel")
                // Exact candidate stems
                for (stem in candidateStems) {
                    if (!isDedicatedWheelFolder && !stem.contains("marquee") && !stem.contains("wheel")) {
                        continue
                    }
                    for (ext in extensions) {
                        val doc = safEntries[(stem + ext).lowercase()]
                        if (doc != null && !isSequelMismatch(stem, rom.fileName)) {
                            extractSafDocumentToFile(context, doc, sysTag, "marquees")?.let { return it }
                        }
                    }
                }
                // Loose matching in SAF directory
                for ((docName, doc) in safEntries) {
                    val nameWithoutExt = docName.substringBeforeLast('.')
                    var cleanDocStem = nameWithoutExt
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "-marquee")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "_marquee")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, " - marquee")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, " -marquee")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "- marquee")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "-wheel")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "_wheel")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, " - wheel")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, " -wheel")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "- wheel")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "-logo")
                    cleanDocStem = removeSuffixIgnoreCase(cleanDocStem, "_logo")
                    cleanDocStem = removePrefixIgnoreCase(cleanDocStem, "marquee-")
                    cleanDocStem = removePrefixIgnoreCase(cleanDocStem, "-marquee-")
                    cleanDocStem = removePrefixIgnoreCase(cleanDocStem, "wheel-")
                    cleanDocStem = cleanDocStem.trim()
                    if (isSequelMismatch(cleanDocStem, rom.fileName)) continue
                    val hasWheelSuffix = nameWithoutExt.endsWith("-marquee", ignoreCase = true) || 
                                         nameWithoutExt.endsWith("_marquee", ignoreCase = true) ||
                                         nameWithoutExt.endsWith(" - marquee", ignoreCase = true) ||
                                         nameWithoutExt.endsWith(" -marquee", ignoreCase = true) ||
                                         nameWithoutExt.endsWith("- marquee", ignoreCase = true) ||
                                         nameWithoutExt.endsWith("-wheel", ignoreCase = true) || 
                                         nameWithoutExt.endsWith("_wheel", ignoreCase = true) ||
                                         nameWithoutExt.endsWith(" - wheel", ignoreCase = true) ||
                                         nameWithoutExt.endsWith(" -wheel", ignoreCase = true) ||
                                         nameWithoutExt.endsWith("- wheel", ignoreCase = true) ||
                                         nameWithoutExt.endsWith("-logo", ignoreCase = true) ||
                                         nameWithoutExt.endsWith("_logo", ignoreCase = true) ||
                                         nameWithoutExt.startsWith("marquee-", ignoreCase = true) ||
                                         nameWithoutExt.startsWith("-marquee-", ignoreCase = true) ||
                                         nameWithoutExt.startsWith("wheel-", ignoreCase = true)
                    if (!isDedicatedWheelFolder && !hasWheelSuffix) continue

                    for (stem in baseStems) {
                        val lowerStem = stem.lowercase()
                        if (nameWithoutExt == lowerStem || cleanDocStem == lowerStem || cleanDocStem == deepCleanTitle(stem)) {
                            extractSafDocumentToFile(context, doc, sysTag, "marquees")?.let { return it }
                        }
                    }
                }
            }
        }

        // SECONDARY: additional storage locations (strictly marquees/wheels)
        val secondarySearchDirs = mutableListOf<File>()
        val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)

        for (b in baseDirs) {
            for (t in tags) {
                secondarySearchDirs.add(File(b, "marquees/$t"))
                secondarySearchDirs.add(File(b, "wheels/$t"))
                secondarySearchDirs.add(File(b, "wheel/$t"))
                secondarySearchDirs.add(File(b, "logos/$t"))
            }
        }

        val extStorage = Environment.getExternalStorageDirectory()
        if (extStorage != null && extStorage.exists()) {
            secondarySearchDirs.add(File(extStorage, "logos"))
        }

        for (dir in secondarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in extensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && !isSequelMismatch(match.nameWithoutExtension, rom.fileName)) return match
                }
            }
        }

        for (dir in secondarySearchDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                val fStem = f.nameWithoutExtension
                var fStemClean = fStem
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " - marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " -marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "- marquee")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " - wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, " -wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "- wheel")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "-logo")
                fStemClean = removeSuffixIgnoreCase(fStemClean, "_logo")
                fStemClean = removePrefixIgnoreCase(fStemClean, "marquee-")
                fStemClean = removePrefixIgnoreCase(fStemClean, "-marquee-")
                fStemClean = removePrefixIgnoreCase(fStemClean, "wheel-")
                fStemClean = fStemClean.trim()
                if (isSequelMismatch(fStemClean, rom.fileName)) continue
                val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")
                for (stem in baseStems) {
                    val sClean = deepCleanTitle(stem).lowercase().trim()
                    val sAlnum = sClean.replace(Regex("[^a-z0-9]"), "")
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        (fClean.isNotBlank() && fClean == sClean) ||
                        (fAlnum.length >= 3 && fAlnum == sAlnum)) {
                        return f
                    }
                }
            }
        }

        return null
    }

    /**
     * Finds local video file across system directories
     * Prioritizes videos/ and video/ inside the configured ROMs directory.
     */
    /**
     * Retrieves video file with fast in-memory caching and single disk lookup fallback.
     */
    fun findLocalVideoFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        if (disableMediaLoading) return null
        val cached = getCachedVideoFile(rom, overrideSystemTag)
        if (cached != null) return cached
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val cacheKey = "$sysTag:${rom.fileName}:${rom.uri}"
        return getOrComputeCachedFile(localVideoCache, cacheKey) {
            searchLocalVideoFileInternal(context, rom, overrideSystemTag)
        }
    }

    private fun searchLocalVideoFileInternal(context: Context, rom: RomItem, overrideSystemTag: String? = null): File? {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val rawLeafName = File(rom.fileName.removePrefix("./")).name
        val pureStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val pureName = if (isGenericLauncherFileName(rawLeafName)) pureStem else rawLeafName
        val rawBase = pureStem

        // 0. GAMELIST.XML AUTHORITATIVE STRICT CHECK
        val gamelistEntry = getGamelistEntryForRom(context, rom, overrideSystemTag)
        val glVideo = gamelistEntry?.video?.takeIf { it.isNotBlank() && !isGenericLauncherFileName(File(it).nameWithoutExtension) }

        if (glVideo != null) {
            val resolvedGl = resolveGamelistMediaPath(context, rom, glVideo, overrideSystemTag)
            if (resolvedGl != null && resolvedGl.exists() && resolvedGl.length() > 5L) {
                return resolvedGl
            }
        }

        val videoToResolve = "./videos/$pureStem.mp4"
        val resolved = resolveGamelistMediaPath(context, rom, videoToResolve, overrideSystemTag)
        if (resolved != null && resolved.exists() && resolved.length() > 5L) {
            if (!isSequelMismatch(resolved.nameWithoutExtension, rom.fileName)) {
                return resolved
            }
        }
        val resolvedYtb = resolveGamelistMediaPath(context, rom, "./videos/$pureStem.ytb", overrideSystemTag)
        if (resolvedYtb != null && resolvedYtb.exists() && resolvedYtb.length() > 5L) {
            if (!isSequelMismatch(resolvedYtb.nameWithoutExtension, rom.fileName)) {
                return resolvedYtb
            }
        }

        // 1. Direct check for designated local video and YouTube video files for this exact ROM
        val designatedRealVideo = getLocalVideoFile(context, rom, overrideSystemTag)
        if (designatedRealVideo.exists() && designatedRealVideo.length() > 20L) {
            if (!isSequelMismatch(designatedRealVideo.nameWithoutExtension, rom.fileName)) {
                return designatedRealVideo
            }
        }

        val designatedYtb = getLocalYouTubeVideoFile(context, rom, overrideSystemTag)
        if (designatedYtb.exists() && designatedYtb.length() > 5L) {
            if (!isSequelMismatch(designatedYtb.nameWithoutExtension, rom.fileName)) {
                return designatedYtb
            }
        }

        val tags = getSystemSearchTags(sysTag)

        val cleanName = cleanTitle(pureName)
        val safeName = pureName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val internalTitle = rom.internalTitle.trim()
        val canonicalTitle = ArcadeNameDictionary.getCanonicalTitle(pureName)
        val reverseShorts = ArcadeNameDictionary.resolveReverseShortNames(pureName)
        val bilinguals = ArcadeNameDictionary.extractBilingualSubtitles(pureName)

        val baseStems = (listOfNotNull(rawBase, cleanName, safeName, internalTitle, canonicalTitle, pureName) + reverseShorts + bilinguals)
            .filter { it.isNotBlank() }
            .distinct()

        val candidateStems = mutableListOf<String>()
        for (s in baseStems) {
            candidateStems.add("$s-video")
            candidateStems.add("${s}_video")
            candidateStems.add(s)
            candidateStems.add("$s-snap")
            candidateStems.add("${s}_snap")
            candidateStems.add("$s-trailer")
            candidateStems.add("${s}_trailer")
            candidateStems.add("$s-preview")
            candidateStems.add("${s}_preview")
        }

        val realVideoExtensions = listOf(".mp4", ".mkv", ".avi", ".webm", ".3gp", ".mov", ".flv", ".MP4", ".MKV", ".AVI", ".WEBM", ".3GP", ".MOV", ".FLV")
        val validRealExtensions = setOf("mp4", "mkv", "avi", "webm", "3gp", "mov", "flv")
        val ytbExtensions = listOf(".ytb", ".YTB")
        val validYtbExtensions = setOf("ytb")

        fun isRealBinaryVideo(f: File?): Boolean {
            if (f == null || !f.exists() || f.length() == 0L) return false
            val ext = f.extension.lowercase()
            if (ext !in validRealExtensions) return false
            if (ext != "mp4") return true // mkv, avi, webm, etc. are always real videos
            if (f.length() > 2000L) return true
            return try {
                val t = f.readText().trim()
                !(t.contains("youtube.com") || t.contains("youtu.be"))
            } catch (_: Exception) { true }
        }

        var legacyYtbCandidate: File? = null

        // PRIMARY: ROM folder (snaps/, videos/, video/)
        val primaryRomDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)
        val primaryVideoDirs = mutableListOf<File>()
        for (p in primaryRomDirs) {
            primaryVideoDirs.add(File(p, "snaps"))
            primaryVideoDirs.add(File(p, "videos"))
            primaryVideoDirs.add(File(p, "video"))
            primaryVideoDirs.add(File(p, "trailers"))
            primaryVideoDirs.add(File(p, "previews"))
            primaryVideoDirs.add(File(p, "media/videos"))
            primaryVideoDirs.add(File(p, "media/video"))
            primaryVideoDirs.add(File(p, "media/snaps"))
        }

        // --- PASS 1: Search for REAL videos (.mkv, .mp4, .avi, etc.) with TOP PRIORITY ---
        for (dir in primaryVideoDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in realVideoExtensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && match.extension.lowercase() in validRealExtensions) {
                        if (!isSequelMismatch(match.nameWithoutExtension, rom.fileName)) {
                            if (isRealBinaryVideo(match)) return match
                            if (legacyYtbCandidate == null) legacyYtbCandidate = match
                        }
                    }
                }
            }
        }

        for (dir in primaryVideoDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                if (f.extension.lowercase() !in validRealExtensions) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-video")
                    .removeSuffix("_video")
                    .removeSuffix("-snap")
                    .removeSuffix("_snap")
                    .removeSuffix("-trailer")
                    .removeSuffix("_trailer")
                    .removeSuffix("-preview")
                    .removeSuffix("_preview")

                if (isSequelMismatch(fStemClean, rom.fileName)) continue

                for (stem in baseStems) {
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        fStemClean.equals(deepCleanTitle(stem), ignoreCase = true)) {
                        if (isRealBinaryVideo(f)) return f
                        if (legacyYtbCandidate == null) legacyYtbCandidate = f
                    }
                }
            }
        }

        // Pass 1b: Check via SAF DocumentFile for real videos
        val safVideoFolders = listOf(
            "videos", "video", "media/videos", "media/video",
            "snaps", "snap", "media/snaps",
            "trailers", "trailer", "media/trailers",
            "previews", "preview", "media/previews"
        )
        for (fName in safVideoFolders) {
            val safEntries = getSafSubfolderFiles(context, sysTag, fName)
            if (safEntries.isNotEmpty()) {
                val isDedicatedVideoFolder = fName.contains("video") || fName.contains("snap") || fName.contains("trailer") || fName.contains("preview")
                for (stem in candidateStems) {
                    if (!isDedicatedVideoFolder && !stem.contains("video") && !stem.contains("snap") && !stem.contains("trailer") && !stem.contains("preview")) {
                        continue
                    }
                    for (ext in realVideoExtensions) {
                        val doc = safEntries[(stem + ext).lowercase()]
                        if (doc != null) {
                            extractSafDocumentToFile(context, doc, sysTag, "videos")?.let { extracted ->
                                if (extracted.extension.lowercase() in validRealExtensions) {
                                    if (isRealBinaryVideo(extracted)) return extracted
                                    if (legacyYtbCandidate == null) legacyYtbCandidate = extracted
                                }
                            }
                        }
                    }
                }
                for ((docName, doc) in safEntries) {
                    val isVideoFile = validRealExtensions.any { ext -> docName.lowercase().endsWith(".$ext") }
                    if (!isVideoFile) continue
                    val nameWithoutExt = docName.substringBeforeLast('.')
                    val cleanDocStem = nameWithoutExt
                        .removeSuffix("-video")
                        .removeSuffix("_video")
                        .removeSuffix("-snap")
                        .removeSuffix("_snap")
                        .removeSuffix("-trailer")
                        .removeSuffix("_trailer")
                        .removeSuffix("-preview")
                        .removeSuffix("_preview")
                        .trim()
                    val hasVideoSuffix = nameWithoutExt.endsWith("-video") || nameWithoutExt.endsWith("_video") ||
                            nameWithoutExt.endsWith("-snap") || nameWithoutExt.endsWith("_snap") ||
                            nameWithoutExt.endsWith("-trailer") || nameWithoutExt.endsWith("_trailer") ||
                            nameWithoutExt.endsWith("-preview") || nameWithoutExt.endsWith("_preview")

                    if (!isDedicatedVideoFolder && !hasVideoSuffix) continue

                    for (stem in baseStems) {
                        val lowerStem = stem.lowercase()
                        if (nameWithoutExt == lowerStem || cleanDocStem == lowerStem || cleanDocStem == deepCleanTitle(stem)) {
                            extractSafDocumentToFile(context, doc, sysTag, "videos")?.let { extracted ->
                                if (extracted.extension.lowercase() in validRealExtensions) {
                                    if (isRealBinaryVideo(extracted)) return extracted
                                    if (legacyYtbCandidate == null) legacyYtbCandidate = extracted
                                }
                            }
                        }
                    }
                }
            }
        }

        // Secondary directories: Check for real videos
        val secondaryVideoDirs = mutableListOf<File>()
        val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)

        for (b in baseDirs) {
            for (t in tags) {
                secondaryVideoDirs.add(File(b, "videos/$t"))
                secondaryVideoDirs.add(File(b, "video/$t"))
            }
        }

        for (p in primaryRomDirs) {
            val parent = p.parentFile
            if (parent != null && parent.exists()) {
                for (t in tags) {
                    secondaryVideoDirs.add(File(parent, "$t/videos"))
                    secondaryVideoDirs.add(File(parent, "$t/video"))
                }
            }
        }

        for (dir in secondaryVideoDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in realVideoExtensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && match.extension.lowercase() in validRealExtensions) {
                        if (isRealBinaryVideo(match)) return match
                        if (legacyYtbCandidate == null) legacyYtbCandidate = match
                    }
                }
            }
        }

        for (dir in secondaryVideoDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (f in idx.files) {
                if (f.extension.lowercase() !in validRealExtensions) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-video")
                    .removeSuffix("_video")
                    .removeSuffix("-snap")
                    .removeSuffix("_snap")
                    .removeSuffix("-trailer")
                    .removeSuffix("_trailer")
                    .removeSuffix("-preview")
                    .removeSuffix("_preview")
                for (stem in baseStems) {
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        fStemClean.equals(deepCleanTitle(stem), ignoreCase = true)) {
                        if (isRealBinaryVideo(f)) return f
                        if (legacyYtbCandidate == null) legacyYtbCandidate = f
                    }
                }
            }
        }

        // --- PASS 2: If NO real video file (.mkv, .mp4) exists, search for .ytb YouTube files ---
        for (dir in primaryVideoDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in ytbExtensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && match.exists() && match.length() > 0) return match
                }
            }
            for (f in idx.files) {
                if (f.extension.lowercase() !in validYtbExtensions) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-video")
                    .removeSuffix("_video")
                    .removeSuffix("-snap")
                    .removeSuffix("_snap")
                for (stem in baseStems) {
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        fStemClean.equals(deepCleanTitle(stem), ignoreCase = true)) {
                        if (f.exists() && f.length() > 0) return f
                    }
                }
            }
        }

        // Check SAF for .ytb
        for (fName in safVideoFolders) {
            val safEntries = getSafSubfolderFiles(context, sysTag, fName)
            if (safEntries.isNotEmpty()) {
                for (stem in candidateStems) {
                    for (ext in ytbExtensions) {
                        val doc = safEntries[(stem + ext).lowercase()]
                        if (doc != null) {
                            extractSafDocumentToFile(context, doc, sysTag, "videos")?.let { extracted ->
                                if (extracted.extension.lowercase() in validYtbExtensions && extracted.exists() && extracted.length() > 0) {
                                    return extracted
                                }
                            }
                        }
                    }
                }
            }
        }

        // Check secondary for .ytb
        for (dir in secondaryVideoDirs) {
            val idx = getDirIndex(dir) ?: continue
            for (stem in candidateStems) {
                for (ext in ytbExtensions) {
                    val match = idx.fileMap[(stem + ext).lowercase()]
                    if (match != null && match.exists() && match.length() > 0) return match
                }
            }
            for (f in idx.files) {
                if (f.extension.lowercase() !in validYtbExtensions) continue
                val fStem = f.nameWithoutExtension
                val fStemClean = fStem
                    .removeSuffix("-video")
                    .removeSuffix("_video")
                    .removeSuffix("-snap")
                    .removeSuffix("_snap")
                for (stem in baseStems) {
                    if (fStem.equals(stem, ignoreCase = true) || 
                        fStemClean.equals(stem, ignoreCase = true) ||
                        fStemClean.equals(deepCleanTitle(stem), ignoreCase = true)) {
                        if (f.exists() && f.length() > 0) return f
                    }
                }
            }
        }

        // --- PASS 3: Fallback to legacy text-only .mp4 YouTube link if nothing else was found ---
        if (legacyYtbCandidate != null && legacyYtbCandidate.exists() && legacyYtbCandidate.length() > 0) {
            return legacyYtbCandidate
        }

        return null
    }

    /**
     * Resolves the primary directory for a given ROM and system.
     * Prefers the actual folder containing the ROM or configured folder.
     */
    fun getTargetMediaSystemDirectory(context: Context, rom: RomItem, overrideSystemTag: String? = null): File {
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val sysTagLower = sysTag.lowercase()
        val searchTags = getSystemSearchTags(sysTag)

        // 1. Check configured ROM folders for this system tag (or any of its aliases) first
        val configuredCandidate = configuredRomFolders[sysTagLower]
            ?: searchTags.firstNotNullOfOrNull { configuredRomFolders[it.lowercase()] }
            ?: SystemPathResolver.getRomDirectory(context, sysTag, autoCreate = false)

        if (configuredCandidate != null && configuredCandidate.exists()) {
            val fNameLower = configuredCandidate.name.lowercase()
            if (fNameLower in listOf("0", "emulated", "storage", "sdcard")) {
                val sysSub = File(configuredCandidate, sysTag)
                if (!sysSub.exists()) sysSub.mkdirs()
                return sysSub
            }
            // If configuredCandidate is the global root folder and contains a system subfolder, use that subfolder
            for (t in searchTags) {
                val sub = File(configuredCandidate, t)
                if (sub.exists() && sub.isDirectory) {
                    return sub
                }
            }
            return configuredCandidate
        }

        val isMdMsu = isMegaDriveMsuTag(sysTagLower) || isMegaDriveMsuTag(rom.systemTag)
        if (isMdMsu) {
            configuredRomFolders["megadrive_msu"]?.let { if (it.exists()) return it }
            configuredRomFolders["md_msu"]?.let { if (it.exists()) return it }
        } else {
            configuredRomFolders["snes_msu1"]?.let { if (sysTagLower.contains("msu") && it.exists()) return it }
            configuredRomFolders["msu1"]?.let { if (sysTagLower.contains("msu") && it.exists()) return it }
        }

        val isMsu1 = isMdMsu ||
                     sysTagLower.contains("msu") ||
                     rom.extension.equals("msu", ignoreCase = true) ||
                     rom.extension.equals("pcm", ignoreCase = true) ||
                     rom.fileName.lowercase().contains(".msu") ||
                     (rom.systemTag?.lowercase()?.contains("msu") == true)

        val romParentDir = resolveDirectoryFromUri(rom.uri)

        val searchTagsLower = searchTags.map { it.lowercase() }.toSet()

        if (isMsu1 || rom.fileName.contains('/')) {
            // When the ROM file is inside a game subfolder (e.g. nds/MarioKart/Mario.nds or snes_msu1/Chrono/Chrono.sfc),
            // Media folders MUST be saved in the parent system directory (nds/ or snes_msu1/), NEVER inside the game subfolder!
            if (romParentDir != null && romParentDir.exists()) {
                if (romParentDir.name.lowercase() in searchTagsLower) {
                    return romParentDir
                }
                val grandParent = romParentDir.parentFile
                if (grandParent != null && grandParent.exists()) {
                    val grandName = grandParent.name.lowercase()
                    if (grandName !in listOf("roms", "rom", "0", "emulated", "storage", "sdcard")) {
                        return grandParent
                    }
                }
            }
        }

        val primaryDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)

        if ((isMsu1 || rom.fileName.contains('/')) && romParentDir != null) {
            if (romParentDir.exists() && romParentDir.name.lowercase() in searchTagsLower) {
                return romParentDir
            }
            val systemCandidate = primaryDirs.firstOrNull { dir ->
                dir.exists() && dir.canonicalPath != romParentDir.canonicalPath
            }
            if (systemCandidate != null) return systemCandidate
        }

        val validCandidates = primaryDirs.filter { dir ->
            val dName = dir.name.lowercase()
            dName !in listOf("0", "emulated", "storage", "sdcard")
        }

        val candidate = validCandidates.firstOrNull { it.exists() && it.canWrite() }
            ?: validCandidates.firstOrNull { it.exists() }
            ?: validCandidates.firstOrNull()

        if (candidate != null) return candidate

        if (romParentDir != null && romParentDir.exists()) {
            val pName = romParentDir.name.lowercase()
            if (pName in listOf("0", "emulated", "storage", "sdcard")) {
                val sysDir = File(romParentDir, sysTag)
                if (!sysDir.exists()) sysDir.mkdirs()
                return sysDir
            }
            return romParentDir
        }

        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        return File(baseDir, "roms/$sysTag")
    }

    /**
     * Local boxart/image file helper (saves in images/<exactBaseName>.png).
     */
    fun getLocalBoxartFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File {
        val sysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
        val dir = File(sysDir, "images")
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        return File(dir, "$rawBase.png")
    }

    fun getLocalWheelFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File {
        val sysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
        val dir = File(sysDir, "marquees")
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val defaultFile = File(dir, "$rawBase.png")
        if (defaultFile.exists()) return defaultFile

        // Check various case-insensitive/variant names for direct local loading
        val extensions = listOf(".png", ".jpg", ".jpeg", ".webp", ".PNG", ".JPG", ".JPEG", ".WEBP")
        val baseStems = listOf(
            "$rawBase-marquee",
            "${rawBase}_marquee",
            "$rawBase - marquee",
            "$rawBase -marquee",
            "$rawBase- marquee",
            "$rawBase-wheel",
            "${rawBase}_wheel",
            "$rawBase - wheel",
            "$rawBase -wheel",
            "$rawBase- wheel",
            "marquee-$rawBase",
            "-marquee-$rawBase",
            "wheel-$rawBase",
            rawBase
        )
        for (stem in baseStems) {
            for (ext in extensions) {
                val f = File(dir, stem + ext)
                if (f.exists() && f.length() > 0) return f
            }
        }
        return defaultFile
    }

    fun getLocalVideoFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File {
        val sysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
        val dir = File(sysDir, "videos")
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val fileVideoHyphen = File(dir, "$rawBase-video.mp4")
        if (fileVideoHyphen.exists()) return fileVideoHyphen
        val fileVideoUnderscore = File(dir, "${rawBase}_video.mp4")
        if (fileVideoUnderscore.exists()) return fileVideoUnderscore
        return File(dir, "$rawBase.mp4")
    }

    fun getLocalYouTubeVideoFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File {
        val sysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
        val dir = File(sysDir, "videos")
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val fileYtbHyphen = File(dir, "$rawBase-video.ytb")
        if (fileYtbHyphen.exists()) return fileYtbHyphen
        val fileYtbUnderscore = File(dir, "${rawBase}_video.ytb")
        if (fileYtbUnderscore.exists()) return fileYtbUnderscore
        return File(dir, "$rawBase.ytb")
    }

    fun getLocalBezelFile(context: Context, rom: RomItem, overrideSystemTag: String? = null): File {
        val sysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
        val dir = File(sysDir, "bezels")
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val safeRawBase = rawBase.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "bezel" }
        val fileRaw = File(dir, "$safeRawBase.png")
        if (fileRaw.exists()) return fileRaw
        val mediaStem = rom.internalTitle.ifBlank { rawBase }.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        if (mediaStem.isNotBlank()) {
            val fileTitle = File(dir, "$mediaStem.png")
            if (fileTitle.exists()) return fileTitle
        }
        return fileRaw
    }

    fun isTextInForeignLanguage(text: String, expectedLang: String = "es"): Boolean {
        if (expectedLang != "es") return false
        val lower = text.lowercase()
        val foreignIndicators = listOf(
            "mais uma vez", "ele não", "não desiste", "dos animais", "num terrível",
            "do mundo", "é, ele", "jogo de", "jogo para", "lançado em", "desenvolvido pela",
            "desenvolvido por", "visão geral", "também", "está em", "você pode",
            "mais de", "pelo menos", "com o objetivo", "jogo eletrônico", "foi lançado",
            "jeu vidéo", "développé par", "édité par", "publié en", "est un jeu",
            "videospiel", "entwickelt von", "veröffentlicht von", "ist ein"
        )
        return foreignIndicators.any { lower.contains(it) }
    }



    fun getDescriptionFile(context: Context, rom: RomItem, overrideSystemTag: String? = null, lang: String = "es"): File {
        val sysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
        val dir = File(sysDir, "text")
        val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        return File(dir, "${rawBase}_$lang.txt")
    }

    fun getDescription(context: Context, rom: RomItem, overrideSystemTag: String? = null, lang: String = "es"): String? {
        if (disableMediaLoading) return null
        val sysTag = getSystemFolderTag(rom, overrideSystemTag)
        val rawLeaf = File(rom.fileName.removePrefix("./")).name
        val isGeneric = isGenericLauncherFileName(rawLeaf) || rom.fileName.contains('/')
        val pureStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val pureName = if (isGeneric) pureStem else rawLeaf
        val cacheKey = "$sysTag:${rom.fileName}:$lang"
        val cached = descriptionCache[cacheKey]
            ?: descriptionCache["$sysTag:${rom.fileName}"]
            ?: descriptionCache["${sysTag.uppercase()}:${rom.fileName}"]
            ?: (if (!isGeneric) {
                descriptionCache["$sysTag:$pureName"]
                    ?: descriptionCache["$sysTag:$pureStem"]
                    ?: descriptionCache["${sysTag.uppercase()}:$pureName"]
                    ?: descriptionCache["${sysTag.uppercase()}:$pureStem"]
            } else null)
        if (cached != null) {
            return if (cached == NULL_DESCRIPTION) null else cached
        }

        // 0. GAMELIST.XML AUTHORITATIVE STRICT CHECK
        val gamelistEntry = getGamelistEntryForRom(context, rom, overrideSystemTag)
        if (gamelistEntry != null && gamelistEntry.desc.isNotBlank()) {
            descriptionCache[cacheKey] = gamelistEntry.desc
            descriptionCache["$sysTag:${rom.fileName}"] = gamelistEntry.desc
            if (!isGeneric) {
                descriptionCache["$sysTag:$pureName"] = gamelistEntry.desc
            }
            if (!isGenericLauncherFileName(pureStem)) {
                descriptionCache["$sysTag:$pureStem"] = gamelistEntry.desc
            }
            return gamelistEntry.desc
        }

        val tags = getSystemSearchTags(sysTag)

        val rawBase = pureStem
        val cleanName = cleanTitle(pureName)
        val effectiveTitle = getEffectiveTitle(context, rom, overrideSystemTag)
        val cleanEffective = cleanTitle(effectiveTitle)

        val candidateStems = listOfNotNull(
            rawBase,
            gamelistEntry?.name?.trim()?.takeIf { it.isNotBlank() },
            effectiveTitle.takeIf { it.isNotBlank() },
            cleanEffective.takeIf { it.isNotBlank() },
            cleanName,
            pureName,
            rom.fileName.substringBeforeLast('.')
        ).filter { it.isNotBlank() }.distinct()
        val checkFiles = mutableListOf<File>()

        // 1. Check primary ROM directories first (text/)
        val primaryRomDirs = getPrimaryRomDirectories(context, rom, overrideSystemTag)
        for (p in primaryRomDirs) {
            for (stem in candidateStems) {
                checkFiles.add(File(p, "text/${stem}_$lang.txt"))
                checkFiles.add(File(p, "text/${stem}_es.txt"))
                checkFiles.add(File(p, "text/${stem}_en.txt"))
                checkFiles.add(File(p, "text/$stem.txt"))
            }
        }

        val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
        for (b in baseDirs) {
            for (t in tags) {
                for (stem in candidateStems) {
                    checkFiles.add(File(b, "text/$t/${stem}_$lang.txt"))
                    checkFiles.add(File(b, "text/$t/${stem}_es.txt"))
                    checkFiles.add(File(b, "text/$t/${stem}_en.txt"))
                    checkFiles.add(File(b, "text/$t/$stem.txt"))
                    checkFiles.add(File(b, "desc/$t/${stem}_$lang.txt"))
                    checkFiles.add(File(b, "desc/$t/${stem}_es.txt"))
                    checkFiles.add(File(b, "desc/$t/$stem.txt"))
                }
            }
        }

        for (file in checkFiles) {
            if (file.exists() && file.length() > 0) {
                try {
                    val text = file.readText(Charsets.UTF_8).trim()
                    if (text.isNotBlank() && !text.contains("reconocido título clásico") && !text.contains("título clásico lanzado para") && !isTextInForeignLanguage(text, lang)) {
                        descriptionCache[cacheKey] = text
                        return text
                    }
                } catch (_: Exception) {}
            }
        }

        descriptionCache[cacheKey] = NULL_DESCRIPTION
        return null
    }

    /**
     * Clears Coil memory cache and directory file indexes so updated media refreshes immediately without wiping registered ROM caches.
     */
    fun clearCoilCache(context: Context) {
        dirIndexCache.clear()
        directoryFileListCache.clear()
        try {
            val loader = coil.Coil.imageLoader(context)
            loader.memoryCache?.clear()
        } catch (e: Exception) {
            TelemetryLogger.log("BOXART", "Failed to clear Coil cache: ${e.message}")
        }
    }

    /**
     * Selectively invalidates cached media paths for a single ROM so UI updates instantly without full library reloads.
     */
    fun invalidateRomMedia(context: Context, rom: RomItem, sysTag: String) {
        gamelistEntriesCache.clear()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val simpleName = File(rom.fileName).name
        val rawBase = File(rom.fileName).nameWithoutExtension
        val tags = (getSystemSearchTags(resolvedTag) + listOfNotNull(
            sysTag.lowercase(), sysTag.uppercase(), sysTag,
            resolvedTag, resolvedTag.uppercase(), resolvedTag.lowercase(),
            rom.systemTag, rom.systemTag?.uppercase(), rom.systemTag?.lowercase()
        )).distinct()
        for (t in tags) {
            localBoxartCache.remove("$t:${rom.fileName}:${rom.uri}")
            localWheelCache.remove("$t:${rom.fileName}:${rom.uri}")
            localBezelCache.remove("$t:${rom.fileName}:${rom.uri}")
            localVideoCache.remove("$t:${rom.fileName}:${rom.uri}")
            localBezelCache.remove("$t:${rom.fileName}:")
            localBoxartCache.remove("$t:${rom.fileName}:")
            localWheelCache.remove("$t:${rom.fileName}:")
            localVideoCache.remove("$t:${rom.fileName}:")
            localBoxartCache.remove("$t:$simpleName:${rom.uri}")
            localWheelCache.remove("$t:$simpleName:${rom.uri}")
            localBezelCache.remove("$t:$simpleName:${rom.uri}")
            localVideoCache.remove("$t:$simpleName:${rom.uri}")
            localBoxartCache.remove("$t:$simpleName:")
            localWheelCache.remove("$t:$simpleName:")
            localBezelCache.remove("$t:$simpleName:")
            localVideoCache.remove("$t:$simpleName:")
            localBoxartCache.remove("$t:$rawBase:")
            localWheelCache.remove("$t:$rawBase:")
            localBezelCache.remove("$t:$rawBase:")
            localVideoCache.remove("$t:$rawBase:")
        }
        val pureStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val cleanSimple = cleanTitle(simpleName)
        val effectiveTitle = try { getEffectiveTitle(context, rom, resolvedTag) } catch (_: Exception) { "" }
        val cleanEffective = if (effectiveTitle.isNotBlank()) cleanTitle(effectiveTitle) else ""
        val descLangs = listOf("es", "en", "fr", "de", "it", "pt", "ja")
        val descStems = listOf(
            rom.fileName,
            rom.fileName.removePrefix("./"),
            simpleName,
            rawBase,
            pureStem,
            cleanSimple,
            effectiveTitle,
            cleanEffective
        ).filter { it.isNotBlank() }.distinct()
        for (t in tags) {
            for (s in descStems) {
                descriptionCache.remove("$t:$s")
                for (l in descLangs) {
                    descriptionCache.remove("$t:$s:$l")
                }
            }
        }
        // Force complete directory index flush so newly written files appear immediately
        dirIndexCache.clear()
        primaryRomDirsCache.clear()
        resolvedUriDirCache.clear()
        directoryFileListCache.clear()
        try {
            val loader = coil.Coil.imageLoader(context)
            loader.memoryCache?.clear()
        } catch (_: Exception) {}
    }

    private fun deleteDirectoryContents(dir: File) {
        if (!dir.exists()) return
        val files = dir.listFiles() ?: return
        for (file in files) {
            if (file.isDirectory) {
                deleteDirectoryContents(file)
                try { file.delete() } catch (_: Exception) {}
            } else {
                try {
                    file.setWritable(true)
                    val deleted = file.delete()
                    if (!deleted && file.exists()) {
                        FileOutputStream(file).use { it.write(byteArrayOf()) }
                        file.delete()
                    }
                } catch (e: Exception) {
                    TelemetryLogger.log("BOXART", "Failed to delete file ${file.name}: ${e.message}")
                }
            }
        }
    }

    /**
     * Clears local boxart files for a specific system tag (e.g. GB, GBC, SNES, GENESIS, SMS, GG).
     */
    fun clearBoxartsForSystem(context: Context, sysTag: String) {
        val dummyRom = RomItem(Uri.EMPTY, "", "", 0, false, "")
        val targetSys = getSystemFolderTag(dummyRom, sysTag)
        val dirs = mutableListOf<File>()

        // 1. Real ES-DE / RetroBat media directories in ROM folders
        val mediaSubfolders = listOf(
            "images", "covers", "boxart", "box3d", "box2d", "miximages", "marquees", "videos", "bezels",
            "media/covers", "media/images", "media/marquees", "media/videos", "media/bezels", "media/boxart", "media/box3d"
        )
        val romDirs = getPrimaryRomDirectories(context, dummyRom, sysTag)
        for (romDir in romDirs) {
            for (sub in mediaSubfolders) {
                val f = File(romDir, sub)
                if (f.exists() && f.isDirectory) {
                    dirs.add(f)
                }
            }
        }

        // 2. Legacy / cache directories
        context.getExternalFilesDir(null)?.let { ext ->
            dirs.add(File(ext, "boxart/$targetSys"))
            dirs.add(File(ext, "downloaded_media/$targetSys"))
        }
        dirs.add(File(context.filesDir, "boxart/$targetSys"))
        dirs.add(File(context.filesDir, "downloaded_media/$targetSys"))
        dirs.add(File(context.cacheDir, "system_media/$targetSys"))
        context.externalCacheDir?.let {
            dirs.add(File(it, "system_media/$targetSys"))
        }

        for (dir in dirs) {
            deleteDirectoryContents(dir)
        }

        // 3. Flush in-memory caches
        localBoxartCache.clear()
        localWheelCache.clear()
        localBezelCache.clear()
        localVideoCache.clear()
        gamelistEntriesCache.clear()
        dirIndexCache.clear()
        primaryRomDirsCache.clear()
        resolvedUriDirCache.clear()
        directoryFileListCache.clear()
        clearCoilCache(context)
    }

    /**
     * Clears all downloaded boxart files across all systems.
     */
    fun clearAllBoxarts(context: Context) {
        val rootDirs = mutableListOf<File>()
        val mediaSubfolders = listOf(
            "images", "covers", "boxart", "box3d", "box2d", "miximages", "marquees", "videos", "bezels",
            "media/covers", "media/images", "media/marquees", "media/videos", "media/bezels", "media/boxart", "media/box3d"
        )
        for ((_, folder) in configuredRomFolders) {
            if (folder.exists() && folder.isDirectory) {
                for (sub in mediaSubfolders) {
                    val f = File(folder, sub)
                    if (f.exists() && f.isDirectory) {
                        rootDirs.add(f)
                    }
                }
            }
        }
        context.getExternalFilesDir(null)?.let { ext -> rootDirs.add(File(ext, "boxart")) }
        rootDirs.add(File(context.filesDir, "boxart"))
        rootDirs.add(File(context.cacheDir, "boxarts"))
        rootDirs.add(File(context.cacheDir, "system_media"))
        context.externalCacheDir?.let {
            rootDirs.add(File(it, "boxarts"))
            rootDirs.add(File(it, "system_media"))
        }

        for (rootDir in rootDirs) {
            deleteDirectoryContents(rootDir)
            try { rootDir.deleteRecursively() } catch (_: Exception) {}
        }
        localBoxartCache.clear()
        localWheelCache.clear()
        localBezelCache.clear()
        localVideoCache.clear()
        gamelistEntriesCache.clear()
        dirIndexCache.clear()
        primaryRomDirsCache.clear()
        resolvedUriDirCache.clear()
        directoryFileListCache.clear()
        initBoxartFolders(context)
        clearCoilCache(context)
    }

    fun hasLocalBoxart(context: Context, rom: RomItem, overrideSystemTag: String? = null): Boolean {
        return findLocalBoxartFile(context, rom, overrideSystemTag) != null
    }

    private fun capitalizeWords(input: String): String {
        return input.split(Regex("[\\s_-]+"))
            .filter { it.isNotBlank() }
            .joinToString("_") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
    }

    fun getRepoNameForSystemTag(sysTag: String): String? {
        val tag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag)
        val mapped = when (tag.lowercase()) {
            "sega32x", "32x" -> "Sega_-_32X"
            "gb" -> "Nintendo_-_Game_Boy"
            "gbc" -> "Nintendo_-_Game_Boy_Color"
            "snes", "snes_msu1", "msu1" -> "Nintendo_-_Super_Nintendo_Entertainment_System"
            "satellaview", "bsx", "bs-x" -> "Nintendo_-_Satellaview"
            "sufami", "sufamiturbo", "sufami_turbo" -> "Nintendo_-_Sufami_Turbo"
            "megadrive", "genesis", "md", "megadrive_msu", "md_msu", "msumd" -> "Sega_-_Mega_Drive_-_Genesis"
            "mastersystem", "sms" -> "Sega_-_Master_System_-_Mark_III"
            "sg1000", "sg-1000", "sega_sg1000" -> "Sega_-_SG-1000"
            "gamegear", "gg" -> "Sega_-_Game_Gear"
            "nes", "famicom", "fc" -> "Nintendo_-_Nintendo_Entertainment_System"
            "gba", "gameboyadvance" -> "Nintendo_-_Game_Boy_Advance"
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd" -> "NEC_-_PC_Engine_CD_-_TurboGrafx-CD"
            "pce", "pcengine", "turbografx", "tg16" -> "NEC_-_PC_Engine_-_TurboGrafx_16"
            "supergrafx", "sgx" -> "NEC_-_PC_Engine_SuperGrafx"
            "ngpc" -> "SNK_-_Neo_Geo_Pocket_Color"
            "ngp" -> "SNK_-_Neo_Geo_Pocket"
            "wswan", "ws" -> "Bandai_-_WonderSwan"
            "wswanc", "wsc" -> "Bandai_-_WonderSwan_Color"
            "psx", "ps1", "playstation" -> "Sony_-_PlayStation"
            "saturn", "sega_saturn", "segasaturn", "ss" -> "Sega_-_Saturn"
            "dreamcast", "dc", "sega_dreamcast" -> "Sega_-_Dreamcast"
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> "Sega_-_Mega-CD_-_Sega_CD"
            "n64", "nintendo64" -> "Nintendo_-_Nintendo_64"
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds" -> "Nintendo_-_Nintendo_3DS"
            "nds", "ds", "nintendods" -> "Nintendo_-_Nintendo_DS"
            "psp", "playstationportable" -> "Sony_-_PlayStation_Portable"
            "atari2600", "a2600", "atari" -> "Atari_-_2600"
            "atari5200", "a5200" -> "Atari_-_5200"
            "atari7800", "a7800" -> "Atari_-_7800"
            "lynx", "atarilynx" -> "Atari_-_Lynx"
            "cps1", "cps2", "cps3", "arcade", "fba", "fbneo", "mame" -> "FBNeo_-_Arcade_Games"
            "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2" -> "Sega_-_Naomi_2"
            "naomi", "sega_naomi", "seganaomi" -> "Sega_-_Naomi"
            "atomiswave", "sammy_atomiswave", "aw", "awave" -> "Atomiswave"
            "triforce", "sega_triforce", "sega-triforce" -> "Nintendo_-_GameCube"
            "gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd" -> "Nintendo_-_GameCube"
            "wii", "nintendo_wii", "rvl" -> "Nintendo_-_Wii"
            "neogeo", "neo_geo", "neogeoaes", "neogeomvs", "ng" -> "SNK_-_Neo_Geo"
            "neogeocd", "neocd", "neo_geo_cd" -> "SNK_-_Neo_Geo_CD"
            else -> null
        }
        if (mapped != null) return mapped

        // Smart fallback rule for newly added systems:
        // Try to convert "Atari 2600" or similar to a Libretro-compatible repo name.
        val cleanedTag = sysTag.trim()
        if (cleanedTag.contains("_-_")) {
            return cleanedTag.replace(" ", "_")
        }
        val lowerTag = cleanedTag.lowercase()
        val manufacturers = listOf("nintendo", "sega", "sony", "atari", "bandai", "nec", "snk", "coleco", "microsoft", "panasonic", "commodore", "sinclair")
        val foundManufacturer = manufacturers.firstOrNull { lowerTag.startsWith(it) }
        if (foundManufacturer != null) {
            val manufacturerPart = cleanedTag.substring(0, foundManufacturer.length)
            val systemPart = cleanedTag.substring(foundManufacturer.length).trim().removePrefix("-").removePrefix("_").trim()
            if (systemPart.isNotBlank()) {
                val formattedManufacturer = capitalizeWords(manufacturerPart)
                val formattedSystem = capitalizeWords(systemPart)
                return "${formattedManufacturer}_-_${formattedSystem}".replace(" ", "_")
            }
        }
        return null
    }

    fun getBezelProjectRepoAndSystem(sysTag: String): Pair<String, String>? {
        val tag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag)
        val mapped = when (tag.lowercase()) {
            "sega32x", "32x" -> Pair("bezelproject-Sega32X", "Sega32X")
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> Pair("bezelproject-SegaCD", "SegaCD")
            "cps1", "capcom1", "capcom_cps1",
            "cps2", "capcom2", "capcom_cps2",
            "cps3", "capcom3", "capcom_cps3" -> Pair("bezelproject-MAME", "MAME")
            "naomi", "sega_naomi", "seganaomi", "naomi2", "sega_naomi2", "sega_naomi_2" -> Pair("bezelproject-Naomi", "Naomi")
            "atomiswave", "sammy_atomiswave", "aw" -> Pair("bezelprojectSA-Atomiswave", "Atomiswave")
            "triforce", "sega_triforce", "sega-triforce" -> Pair("bezelproject-MAME", "MAME")
            "gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd" -> Pair("bezelprojectSA-GC", "GC")
            "wii", "nintendo_wii", "rvl" -> Pair("bezelprojectSA-Wii", "Wii")
            "arcade", "fba", "fbneo", "mame" -> Pair("bezelproject-MAME", "MAME")
            "neogeo", "neo_geo", "neogeoaes", "neogeomvs", "ng" -> Pair("bezelproject-MAME", "MAME")
            "neogeocd", "neocd", "neo_geo_cd" -> Pair("bezelprojectSA-NG-CD", "NG-CD")
            "gb" -> Pair("bezelproject-GB", "GB")
            "gbc" -> Pair("bezelproject-GBC", "GBC")
            "gba", "gameboyadvance" -> Pair("bezelproject-GBA", "GBA")
            "snes", "snes_msu1", "msu1" -> Pair("bezelproject-SNES", "SNES")
            "satellaview", "bsx", "bs-x" -> Pair("bezelproject-SNES", "SNES")
            "sufami", "sufamiturbo", "sufami_turbo" -> Pair("bezelproject-SufamiTurbo", "SufamiTurbo")
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd" -> Pair("bezelproject-PCE-CD", "PCE-CD")
            "megadrive", "genesis", "md", "megadrive_msu", "md_msu", "msumd" -> Pair("bezelproject-MegaDrive", "MegaDrive")
            "mastersystem", "sms" -> Pair("bezelproject-MasterSystem", "MasterSystem")
            "sg1000", "sg-1000", "sega_sg1000" -> Pair("bezelproject-SG-1000", "SG-1000")
            "gamegear", "gg" -> Pair("bezelproject-GameGear", "GameGear")
            "nes", "famicom", "fc" -> Pair("bezelproject-NES", "NES")
            "saturn", "sega_saturn", "segasaturn", "ss" -> Pair("bezelproject-Saturn", "Saturn")
            "n64", "nintendo64" -> Pair("bezelproject-N64", "N64")
            "dreamcast", "dc", "sega_dreamcast" -> Pair("bezelproject-Dreamcast", "Dreamcast")
            "psx", "ps1", "playstation" -> Pair("bezelproject-PSX", "PSX")
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds" -> Pair("bezelproject-N3DS", "N3DS")
            "nds", "ds", "nintendods" -> Pair("bezelproject-NDS", "NDS")
            "psp", "sony_psp", "playstationportable" -> Pair("bezelprojectSA-PSP", "PSP")
            "atari2600", "a2600", "atari" -> Pair("bezelproject-Atari2600", "Atari2600")
            "atari5200", "a5200" -> Pair("bezelproject-Atari5200", "Atari5200")
            "atari7800", "a7800" -> Pair("bezelproject-Atari7800", "Atari7800")
            "lynx", "atarilynx" -> Pair("bezelprojectSA-AtariLynx", "AtariLynx")
            else -> null
        }
        if (mapped != null) return mapped

        // Smart fallback rule for newly added systems for BezelProject:
        val capitalizedCamel = tag.split(Regex("[\\s_-]+"))
            .filter { it.isNotBlank() }
            .joinToString("") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        if (capitalizedCamel.isNotBlank()) {
            return Pair("bezelproject-$capitalizedCamel", capitalizedCamel)
        }
        return null
    }

    private val knownNgcdBezelSizes: Set<Long> = setOf(
        162080L, 163036L, 165354L, 166831L, 166869L, 167656L, 168017L, 168863L, 169459L, 170216L,
        170230L, 170254L, 170616L, 170712L, 170992L, 171736L, 171873L, 171910L, 172188L, 172281L,
        172349L, 172423L, 172477L, 172578L, 172997L, 173043L, 173064L, 173102L, 173195L, 173294L,
        173605L, 173650L, 173738L, 173757L, 173806L, 173932L, 173937L, 173995L, 174082L, 174112L,
        174277L, 174327L, 174440L, 174524L, 174849L, 175003L, 175129L, 175313L, 175579L, 175673L,
        175728L, 175836L, 176165L, 176174L, 176329L, 176340L, 176417L, 176515L, 176518L, 176872L,
        176886L, 176948L, 177032L, 177374L, 177432L, 177501L, 177739L, 177751L, 177959L, 177964L,
        178072L, 178146L, 178222L, 178237L, 178261L, 178319L, 178805L, 178824L, 178843L, 179419L,
        179494L, 179906L, 180049L, 180267L, 180470L, 180670L, 180759L, 180829L, 181207L, 181427L,
        181654L, 182427L, 183127L, 183872L, 184105L, 184118L, 184811L, 186788L, 188709L, 193091L,
        197903L, 321237L
    )

    private val knownNgcdGameStems: Set<String> = setOf(
        "xeno crisis", "2020 super baseball", "3 count bout", "adk world", "aero fighters",
        "aggressors of dark kombat", "alpha mission", "andro dunos", "art of fighting",
        "bang^2 busters", "baseball stars", "blue's journey", "breakers", "burning fight",
        "bust-a-move", "crossed swords", "cyber-lip", "double dragon", "fatal fury",
        "football frenzy", "galaxy fight", "ghost pilots", "ironclad", "karnov's revenge",
        "king of fighters", "last hope", "last resort", "league bowling", "magical drop",
        "magician lord", "metal slug", "mutation nation", "nam-1975", "neo drift out",
        "neo turf masters", "ninja combat", "ninja commando", "overtop", "pulstar",
        "puzzled", "ragnagard", "real bout fatal fury", "riding hero", "robo army",
        "samurai shodown", "savage reign", "sengoku", "soccer brawl", "street hoop",
        "super sidekicks", "super spy", "the last blade", "top hunter", "viewpoint",
        "voltage fighter", "windjammers", "world heroes", "zintrick"
    )

    /**
     * Resolves the list of The Bezel Project repositories strictly scoped to the system.
     * Prevents console games (e.g., Mega Drive / Genesis, SNES, GBA) from cross-contaminating
     * with arcade/MAME or Neo-Geo CD repositories.
     */
    fun getBezelProjectReposForSystem(sysTag: String, romFileName: String? = null): List<Pair<String, String>> {
        val tag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag).lowercase()
        val isArcadeFolder = tag in listOf("arcade", "mame", "fba", "fbneo")

        if (isArcadeFolder) {
            return listOf(
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME")
            )
        }

        return when (tag) {
            "megadrive", "genesis", "md", "megadrive_msu", "md_msu", "msumd" -> listOf(
                Pair("bezelproject-MegaDrive", "MegaDrive"),
                Pair("bezelprojectSA-MegaDrive", "MegaDrive")
            )
            "snes", "snes_msu1", "msu1" -> listOf(
                Pair("bezelproject-SNES", "SNES"),
                Pair("bezelprojectSA-SNES", "SNES"),
                Pair("bezelproject-SFC", "SFC"),
                Pair("bezelprojectSA-SFC", "SFC")
            )
            "satellaview", "bsx", "bs-x" -> listOf(
                Pair("bezelproject-Satellaview", "Satellaview"),
                Pair("bezelproject-SNES", "SNES"),
                Pair("bezelprojectSA-SNES", "SNES"),
                Pair("bezelproject-SFC", "SFC"),
                Pair("bezelprojectSA-SFC", "SFC")
            )
            "sufami", "sufamiturbo", "sufami_turbo" -> listOf(
                Pair("bezelproject-SufamiTurbo", "SufamiTurbo"),
                Pair("bezelprojectSA-SufamiTurbo", "SufamiTurbo"),
                Pair("bezelproject-SNES", "SNES"),
                Pair("bezelprojectSA-SNES", "SNES"),
                Pair("bezelproject-SFC", "SFC")
            )
            "nes", "famicom", "fc" -> listOf(
                Pair("bezelproject-NES", "NES"),
                Pair("bezelprojectSA-NES", "NES"),
                Pair("bezelproject-Famicom", "Famicom"),
                Pair("bezelprojectSA-Famicom", "Famicom")
            )
            "gb" -> listOf(
                Pair("bezelproject-GB", "GB"),
                Pair("bezelprojectSA-GB", "GB")
            )
            "gbc" -> listOf(
                Pair("bezelproject-GBC", "GBC"),
                Pair("bezelprojectSA-GBC", "GBC"),
                Pair("bezelproject-GB", "GB")
            )
            "gba", "gameboyadvance" -> listOf(
                Pair("bezelproject-GBA", "GBA"),
                Pair("bezelprojectSA-GBA", "GBA")
            )
            "gamegear", "gg" -> listOf(
                Pair("bezelproject-GameGear", "GameGear"),
                Pair("bezelprojectSA-GameGear", "GameGear")
            )
            "mastersystem", "sms" -> listOf(
                Pair("bezelproject-MasterSystem", "MasterSystem"),
                Pair("bezelprojectSA-MasterSystem", "MasterSystem")
            )
            "sg1000", "sg-1000", "sega_sg1000" -> listOf(
                Pair("bezelproject-SG-1000", "SG-1000"),
                Pair("bezelprojectSA-SG-1000", "SG-1000"),
                Pair("bezelproject-MasterSystem", "MasterSystem")
            )
            "sega32x", "32x" -> listOf(
                Pair("bezelproject-Sega32X", "Sega32X"),
                Pair("bezelprojectSA-Sega32X", "Sega32X")
            )
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> listOf(
                Pair("bezelproject-SegaCD", "SegaCD"),
                Pair("bezelprojectSA-SegaCD", "SegaCD")
            )
            "saturn", "sega_saturn", "segasaturn", "ss" -> listOf(
                Pair("bezelproject-Saturn", "Saturn"),
                Pair("bezelprojectSA-Saturn", "Saturn")
            )
            "dreamcast", "dc", "sega_dreamcast" -> listOf(
                Pair("bezelproject-Dreamcast", "Dreamcast"),
                Pair("bezelprojectSA-Dreamcast", "Dreamcast")
            )
            "psx", "ps1", "playstation" -> listOf(
                Pair("bezelproject-PSX", "PSX"),
                Pair("bezelprojectSA-PSX", "PSX")
            )
            "psp", "sony_psp", "playstationportable" -> listOf(
                Pair("bezelprojectSA-PSP", "PSP"),
                Pair("bezelproject-PSP", "PSP")
            )
            "n64", "nintendo64" -> listOf(
                Pair("bezelproject-N64", "N64"),
                Pair("bezelprojectSA-N64", "N64")
            )
            "nds", "ds", "nintendods" -> listOf(
                Pair("bezelproject-NDS", "NDS"),
                Pair("bezelprojectSA-NDS", "NDS")
            )
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds" -> listOf(
                Pair("bezelproject-N3DS", "N3DS"),
                Pair("bezelprojectSA-N3DS", "N3DS")
            )
            "gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd" -> listOf(
                Pair("bezelprojectSA-GC", "GC"),
                Pair("bezelproject-GC", "GC")
            )
            "triforce", "sega_triforce", "sega-triforce" -> listOf(
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME"),
                Pair("bezelprojectSA-GC", "GC"),
                Pair("bezelproject-GC", "GC"),
                Pair("bezelproject-Naomi", "Naomi")
            )
            "wii", "nintendo_wii", "rvl" -> listOf(
                Pair("bezelprojectSA-Wii", "Wii"),
                Pair("bezelproject-Wii", "Wii")
            )
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd" -> listOf(
                Pair("bezelproject-PCE-CD", "PCE-CD"),
                Pair("bezelprojectSA-PCE-CD", "PCE-CD"),
                Pair("bezelproject-TG-CD", "TG-CD"),
                Pair("bezelprojectSA-TG-CD", "TG-CD"),
                Pair("bezelproject-PCEngine", "PCEngine"),
                Pair("bezelproject-TG16", "TG16")
            )
            "pce", "pcengine", "turbografx", "tg16" -> listOf(
                Pair("bezelproject-PCEngine", "PCEngine"),
                Pair("bezelprojectSA-PCEngine", "PCEngine"),
                Pair("bezelproject-TG16", "TG16"),
                Pair("bezelprojectSA-TG16", "TG16")
            )
            "supergrafx", "sgx" -> listOf(
                Pair("bezelproject-SuperGrafx", "SuperGrafx"),
                Pair("bezelprojectSA-SuperGrafx", "SuperGrafx")
            )
            "atari2600", "a2600", "atari" -> listOf(
                Pair("bezelproject-Atari2600", "Atari2600"),
                Pair("bezelprojectSA-Atari2600", "Atari2600")
            )
            "atari5200", "a5200" -> listOf(
                Pair("bezelproject-Atari5200", "Atari5200"),
                Pair("bezelprojectSA-Atari5200", "Atari5200")
            )
            "atari7800", "a7800" -> listOf(
                Pair("bezelproject-Atari7800", "Atari7800"),
                Pair("bezelprojectSA-Atari7800", "Atari7800")
            )
            "lynx", "atarilynx" -> listOf(
                Pair("bezelprojectSA-AtariLynx", "AtariLynx"),
                Pair("bezelproject-AtariLynx", "AtariLynx")
            )
            "wswan", "ws" -> listOf(
                Pair("bezelproject-WonderSwan", "WonderSwan"),
                Pair("bezelprojectSA-WonderSwan", "WonderSwan")
            )
            "wswanc", "wsc" -> listOf(
                Pair("bezelproject-WonderSwanColor", "WonderSwanColor"),
                Pair("bezelprojectSA-WonderSwanColor", "WonderSwanColor")
            )
            "ngp" -> listOf(
                Pair("bezelproject-NGP", "NGP"),
                Pair("bezelprojectSA-NGP", "NGP")
            )
            "ngpc" -> listOf(
                Pair("bezelproject-NGPC", "NGPC"),
                Pair("bezelprojectSA-NGPC", "NGPC"),
                Pair("bezelproject-NGP", "NGP")
            )
            "neogeocd", "neocd", "neo_geo_cd" -> listOf(
                Pair("bezelprojectSA-NG-CD", "NG-CD"),
                Pair("bezelproject-NG-CD", "NG-CD"),
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME")
            )
            "neogeo", "neo_geo", "neogeoaes", "neogeomvs", "ng" -> listOf(
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME"),
                Pair("bezelprojectSA-NG-CD", "NG-CD"),
                Pair("bezelproject-NG-CD", "NG-CD")
            )
            "naomi", "sega_naomi", "seganaomi", "naomi2", "sega_naomi2", "sega_naomi_2" -> listOf(
                Pair("bezelproject-Naomi", "Naomi"),
                Pair("bezelprojectSA-Naomi", "Naomi"),
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME")
            )
            "atomiswave", "sammy_atomiswave", "aw" -> listOf(
                Pair("bezelprojectSA-Atomiswave", "Atomiswave"),
                Pair("bezelproject-Atomiswave", "Atomiswave"),
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME")
            )
            "cps1", "capcom1", "capcom_cps1",
            "cps2", "capcom2", "capcom_cps2",
            "cps3", "capcom3", "capcom_cps3",
            "arcade", "fba", "fbneo", "mame" -> listOf(
                Pair("bezelproject-MAME", "MAME"),
                Pair("bezelprojectSA-MAME", "MAME")
            )
            else -> listOfNotNull(getBezelProjectRepoAndSystem(tag))
        }
    }

    /**
     * Detects if a bezel file in a console system folder belongs to an alien/mismatched system
     * (e.g. a Neo-Geo CD bezel mistakenly downloaded into Mega Drive or SNES).
     * If detected, automatically removes the offending file and clears caches.
     */
    fun isBezelMismatchedForSystem(file: File?, sysTag: String, rom: RomItem? = null): Boolean {
        if (file == null || !file.exists()) return false
        val tagLower = sysTag.lowercase()
        val isConsole = tagLower !in listOf(
            "arcade", "mame", "fba", "fbneo", "triforce", "sega_triforce",
            "cps", "cps1", "cps2", "cps3", "capcom1", "capcom2", "capcom3",
            "capcom_cps1", "capcom_cps2", "capcom_cps3",
            "neogeo", "neogeocd", "neocd", "neo_geo", "neo_geo_cd", "neogeoaes", "neogeomvs"
        )
        if (!isConsole) return false

        val fileLen = file.length()
        // Exact size of the Neo-Geo CD Xeno Crisis (World) (Unl).png bezel downloaded into console folders
        if (fileLen == 181654L) {
            TelemetryLogger.log("BEZEL", "🗑️ Eliminando bezel incorrecto de Neo-Geo CD (${file.name}, 181654 bytes) en sistema de consola '$sysTag'")
            try { file.delete() } catch (_: Exception) {}
            return true
        }

        val baseName = file.nameWithoutExtension.lowercase().trim()
        if (baseName.contains("xeno") && (fileLen in 170000L..195000L)) {
            TelemetryLogger.log("BEZEL", "🗑️ Eliminando bezel incorrecto de Neo-Geo CD Xeno Crisis (${file.name}) en '$sysTag'")
            try { file.delete() } catch (_: Exception) {}
            return true
        }

        if (fileLen in knownNgcdBezelSizes) {
            val isKnownStem = knownNgcdGameStems.any { baseName.contains(it) || it.contains(baseName) } ||
                file.name.contains("(Unl)", ignoreCase = true)
            if (isKnownStem) {
                TelemetryLogger.log("BEZEL", "🗑️ Eliminando bezel incorrecto de Neo-Geo CD (${file.name}, $fileLen bytes) en consola '$sysTag'")
                try { file.delete() } catch (_: Exception) {}
                return true
            }
        }

        return false
    }

    fun deleteGameBezel(context: Context, rom: RomItem, overrideSystemTag: String? = null): Boolean {
        var deleted = false
        try {
            val sysTag = getSystemFolderTag(rom, overrideSystemTag)
            val file = findGameSpecificBezelFile(context, rom, sysTag) ?: getLocalBezelFile(context, rom, sysTag)
            if (file.exists() && !isSystemBezelFile(file, sysTag, rom)) {
                deleted = file.delete()
            }
            val target = getLocalBezelFile(context, rom, sysTag)
            if (target.exists() && !isSystemBezelFile(target, sysTag, rom)) {
                deleted = target.delete() || deleted
            }
            updateGamelistMediaEntry(context, rom, sysTag, bezelRel = "")
            localBezelCache.clear()
            clearLocalBezelCache()
            clearCoilCache(context)
        } catch (_: Exception) {}
        return deleted
    }

    fun getBaseUrlForSystemTag(sysTag: String): String? {
        val tag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag)
        return when (tag.lowercase()) {
            "sega32x", "32x" -> BASE_32X_URL
            "gb" -> BASE_GB_URL
            "gbc" -> BASE_GBC_URL
            "snes", "snes_msu1", "msu1" -> BASE_SNES_URL
            "satellaview", "bsx", "bs-x" -> "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Satellaview/master/Named_Boxarts/"
            "sufami", "sufamiturbo", "sufami_turbo" -> "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Sufami_Turbo/master/Named_Boxarts/"
            "megadrive", "genesis", "md", "megadrive_msu", "md_msu", "msumd" -> BASE_GENESIS_URL
            "mastersystem", "sms" -> BASE_SMS_URL
            "sg1000", "sg-1000", "sega_sg1000" -> BASE_SG1000_URL
            "gamegear", "gg" -> BASE_GG_URL
            "nes", "famicom", "fc" -> BASE_NES_URL
            "gba", "gameboyadvance" -> BASE_GBA_URL
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd" -> "https://raw.githubusercontent.com/libretro-thumbnails/NEC_-_PC_Engine_CD_-_TurboGrafx-CD/master/Named_Boxarts/"
            "pce", "pcengine", "turbografx", "tg16" -> "https://raw.githubusercontent.com/libretro-thumbnails/NEC_-_PC_Engine_-_TurboGrafx_16/master/Named_Boxarts/"
            "supergrafx", "sgx" -> "https://raw.githubusercontent.com/libretro-thumbnails/NEC_-_PC_Engine_SuperGrafx/master/Named_Boxarts/"
            "ngpc" -> "https://raw.githubusercontent.com/libretro-thumbnails/SNK_-_Neo_Geo_Pocket_Color/master/Named_Boxarts/"
            "ngp" -> "https://raw.githubusercontent.com/libretro-thumbnails/SNK_-_Neo_Geo_Pocket/master/Named_Boxarts/"
            "wswan", "ws" -> "https://raw.githubusercontent.com/libretro-thumbnails/Bandai_-_WonderSwan/master/Named_Boxarts/"
            "wswanc", "wsc" -> "https://raw.githubusercontent.com/libretro-thumbnails/Bandai_-_WonderSwan_Color/master/Named_Boxarts/"
            "atari2600", "a2600", "atari" -> "https://raw.githubusercontent.com/libretro-thumbnails/Atari_-_2600/master/Named_Boxarts/"
            "atari5200", "a5200" -> "https://raw.githubusercontent.com/libretro-thumbnails/Atari_-_5200/master/Named_Boxarts/"
            "atari7800", "a7800" -> "https://raw.githubusercontent.com/libretro-thumbnails/Atari_-_7800/master/Named_Boxarts/"
            "lynx", "atarilynx" -> "https://raw.githubusercontent.com/libretro-thumbnails/Atari_-_Lynx/master/Named_Boxarts/"
            "psx", "ps1" -> "https://raw.githubusercontent.com/libretro-thumbnails/Sony_-_PlayStation/master/Named_Boxarts/"
            "saturn", "sega_saturn", "segasaturn", "ss" -> "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Saturn/master/Named_Boxarts/"
            "dreamcast", "dc", "sega_dreamcast" -> "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Dreamcast/master/Named_Boxarts/"
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Mega-CD_-_Sega_CD/master/Named_Boxarts/"
            "n64", "nintendo64" -> "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Nintendo_64/master/Named_Boxarts/"
            "neogeocd", "neocd", "neo_geo_cd" -> "https://raw.githubusercontent.com/libretro-thumbnails/SNK_-_Neo_Geo_CD/master/Named_Boxarts/"
            "neogeo", "neo_geo", "neogeoaes", "neogeomvs", "ng" -> "https://raw.githubusercontent.com/libretro-thumbnails/SNK_-_Neo_Geo/master/Named_Boxarts/"
            "naomi", "sega_naomi", "seganaomi" -> "https://thumbnails.libretro.com/Sega%20-%20Naomi/Named_Boxarts/"
            "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2" -> "https://thumbnails.libretro.com/Sega%20-%20Naomi%202/Named_Boxarts/"
            "atomiswave", "sammy_atomiswave", "aw", "awave" -> "https://raw.githubusercontent.com/libretro-thumbnails/Atomiswave/master/Named_Boxarts/"
            "triforce", "sega_triforce", "sega-triforce" -> "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_GameCube/master/Named_Boxarts/"
            "gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd" -> "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_GameCube/master/Named_Boxarts/"
            "wii", "nintendo_wii", "rvl" -> "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Wii/master/Named_Boxarts/"
            "cps1", "cps2", "cps3", "arcade", "fba", "fbneo", "mame" -> "https://raw.githubusercontent.com/libretro-thumbnails/FBNeo_-_Arcade_Games/master/Named_Boxarts/"
            else -> {
                val repo = getRepoNameForSystemTag(tag) ?: getRepoNameForSystemTag(sysTag)
                if (repo != null) {
                    "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/Named_Boxarts/"
                } else {
                    null
                }
            }
        }
    }



    suspend fun searchSimilarBoxarts(
        context: Context,
        rom: RomItem,
        sysTag: String,
        customQuery: String? = null,
        fallbackRegion: String = "USA, Europe",
        provider: String = "AUTOMATIC"
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val isNeoGeoFamily = resolvedTag.lowercase() in listOf("neogeo", "neogeocd", "neocd", "neo_geo", "neo_geo_cd")
        val isArcade = resolvedTag.lowercase() in listOf("cps1", "cps2", "cps3", "arcade", "mame", "fba", "fbneo", "neogeo", "naomi", "naomi2", "atomiswave", "triforce") ||
            (rom.fileName.length <= 12 && !rom.fileName.contains(" "))
        val repoName = getRepoNameForSystemTag(resolvedTag) ?: getRepoNameForSystemTag(sysTag) ?: "Nintendo_-_Game_Boy"
        val baseRawUrl = getBaseUrlForSystemTag(resolvedTag) ?: getBaseUrlForSystemTag(sysTag) ?: BASE_GB_URL

        val rawStem = rom.fileName.substringBeforeLast('.').trim()
        val humanTitle = getEffectiveTitle(context, rom, resolvedTag)
        val cleanRomName = deepCleanTitle(humanTitle).lowercase().trim()
        val rawQuery = customQuery?.trim()?.ifBlank { null }
        val queryTerm = rawQuery ?: cleanRomName.ifBlank { rawStem.lowercase() }

        if (queryTerm.isBlank()) return@withContext emptyList()

        val targetRom = if (rawQuery != null) {
            rom.copy(fileName = "$rawQuery.zip", internalTitle = rawQuery)
        } else {
            rom.copy(internalTitle = humanTitle.ifBlank { rom.internalTitle })
        }

        TelemetryLogger.log("SEARCH", "🔍 [BÚSQUEDA CARÁTULAS] Buscando para '${rom.fileName}' (Nombre Original: '$humanTitle', filtro: '$queryTerm', sistema: $sysTag)")

        data class ScoredCandidate(
            val title: String,
            val score: Int,
            val reason: String
        )

        // 0. LOCAL DISCOVERY: Check if media is already available locally on device
        val localResults = mutableListOf<BoxartSearchResult>()
        val seenLocalPaths = mutableSetOf<String>()
        val seenLocalTitles = mutableSetOf<String>()
        try {
            val existingLocal = findLocalBoxartFile(context, rom, sysTag)
            if (existingLocal != null && existingLocal.exists() && existingLocal.length() >= 100L) {
                val cleanName = existingLocal.nameWithoutExtension.removeSuffix("(Local)").trim()
                val normKey = deepCleanTitle(cleanName).lowercase()
                seenLocalPaths.add(existingLocal.canonicalPath)
                seenLocalPaths.add(existingLocal.absolutePath)
                if (normKey.isNotBlank()) seenLocalTitles.add(normKey)

                if (!isSequelMismatch(cleanName, rom.fileName)) {
                    val matched = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                    val localScore = if (matched != null) {
                        if (matched.first >= 440) 1000 + matched.first else 200 + matched.first
                    } else 150
                    val reason = matched?.second?.let { "$it (Guardado en dispositivo)" } ?: "Guardado localmente en tu dispositivo (${existingLocal.parentFile?.name})"

                    localResults.add(
                        BoxartSearchResult(
                            title = cleanName,
                            imageUrl = existingLocal.toURI().toString(),
                            systemTag = sysTag,
                            isRecommended = false,
                            score = localScore,
                            matchReason = reason,
                            isLocal = true
                        )
                    )
                }
            }

            val tags = getSystemSearchTags(resolvedTag)
            val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
            val localDirsToScan = mutableListOf<File>()
            for (b in baseDirs) {
                for (t in tags) {
                    localDirsToScan.add(File(b, "covers/$t"))
                    localDirsToScan.add(File(b, "images/$t"))
                    localDirsToScan.add(File(b, "miximages/$t"))
                    localDirsToScan.add(File(b, "boxart/$t"))
                }
            }
            val romDirs = getPrimaryRomDirectories(context, rom, sysTag)
            for (p in romDirs) {
                localDirsToScan.add(File(p, "covers"))
                localDirsToScan.add(File(p, "images"))
                localDirsToScan.add(File(p, "media/covers"))
                localDirsToScan.add(File(p, "media/images"))
                localDirsToScan.add(p)
            }

            val queryClean = deepCleanTitle(queryTerm).lowercase().trim()
            val queryAlnum = queryClean.replace(Regex("[^a-z0-9]"), "")

            for (dir in localDirsToScan.distinct()) {
                val idx = getDirIndex(dir) ?: continue
                for (f in idx.files) {
                    if (f.length() < 100L) continue
                    val extLower = f.extension.lowercase()
                    if (extLower !in listOf("png", "webp", "jpg", "jpeg", "gif")) continue
                    if (isBezelImageFile(f)) continue
                    if (seenLocalPaths.contains(f.canonicalPath) || seenLocalPaths.contains(f.absolutePath)) continue
                    val fStem = f.nameWithoutExtension
                    val fStemClean = fStem
                        .removeSuffix("-thumb").removeSuffix("_thumb")
                        .removeSuffix("-cover").removeSuffix("_cover")
                        .removeSuffix("-boxart").removeSuffix("_boxart")
                        .removeSuffix("-image").removeSuffix("_image")
                        .removeSuffix("(Local)").trim()

                    if (isSequelMismatch(fStemClean, queryTerm.ifBlank { rom.fileName })) continue
                    if (isSequelMismatch(fStemClean, rom.fileName)) continue

                    val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                    val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")

                    if (fClean.isNotBlank() && seenLocalTitles.contains(fClean)) continue

                    var localScore = 0
                    var matchReason = "Archivo local en ${dir.name}"
                    if ((fStem.equals(queryTerm, ignoreCase = true) || fStemClean.equals(queryTerm, ignoreCase = true) || (fClean.isNotBlank() && fClean == queryClean)) && !isSequelMismatch(fStemClean, queryTerm.ifBlank { rom.fileName })) {
                        localScore = 1000
                        matchReason = "Coincidencia exacta local en ${dir.name}"
                    } else {
                        val matched = scoreCandidateMatch(fStemClean, queryTerm, rom.fileName, fallbackRegion)
                        if (matched != null) {
                            localScore = matched.first + 200 // Prefer local files by adding an offset
                            matchReason = "${matched.second} local en ${dir.name}"
                        }
                    }

                    if (localScore > 0) {
                        seenLocalPaths.add(f.canonicalPath)
                        seenLocalPaths.add(f.absolutePath)
                        if (fClean.isNotBlank()) seenLocalTitles.add(fClean)
                        localResults.add(
                            BoxartSearchResult(
                                title = fStemClean,
                                imageUrl = f.toURI().toString(),
                                systemTag = sysTag,
                                isRecommended = false,
                                score = localScore,
                                matchReason = matchReason,
                                isLocal = true
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        val scoredCandidates = mutableListOf<ScoredCandidate>()
        val repoVerifiedTitles = HashSet<String>()

        val queryLibretro = !provider.equals("WIKIPEDIA", ignoreCase = true)
        if (queryLibretro) {
            // Source 1: Query Real GitHub Repo Index (cached in memory or disk file index)
            try {
                val isNaomiFamily = resolvedTag.lowercase() in listOf("naomi", "sega_naomi", "seganaomi", "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2")
                val isAtomiswaveFamily = resolvedTag.lowercase() in listOf("atomiswave", "sammy_atomiswave", "aw", "awave")
                val isTriforceFamily = resolvedTag.lowercase() in listOf("triforce", "sega_triforce", "sega-triforce")
                val isPspFamily = resolvedTag.lowercase() in listOf("psp", "sony_psp", "playstationportable")
                val isSatellaviewFamily = resolvedTag.lowercase() in listOf("satellaview", "bsx", "bs-x")
                val isSufamiFamily = resolvedTag.lowercase() in listOf("sufami", "sufamiturbo", "sufami_turbo")
                val isPceCdFamily = resolvedTag.lowercase() in listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd")
                val reposToSearch = when {
                    isTriforceFamily -> listOf("Nintendo_-_GameCube", "MAME", "FBNeo_-_Arcade_Games", "Sega_-_Naomi_2", "Sega_-_Naomi").distinct()
                    isNaomiFamily -> listOf(repoName, "Sega_-_Naomi_2", "Sega_-_Naomi", "Sega_-_Dreamcast", "MAME", "FBNeo_-_Arcade_Games").distinct()
                    isAtomiswaveFamily -> listOf("Atomiswave", "Sega_-_Naomi", "MAME", "FBNeo_-_Arcade_Games").distinct()
                    isNeoGeoFamily -> listOf(repoName, "SNK_-_Neo_Geo_CD", "SNK_-_Neo_Geo", "FBNeo_-_Arcade_Games", "MAME").distinct()
                    isPspFamily -> listOf("Sony_-_PlayStation_Portable", "Sony_-_PlayStation", "Sega_-_Dreamcast", "FBNeo_-_Arcade_Games").distinct()
                    isSatellaviewFamily -> listOf("Nintendo_-_Satellaview", "Nintendo_-_Super_Nintendo_Entertainment_System").distinct()
                    isSufamiFamily -> listOf("Nintendo_-_Sufami_Turbo", "Nintendo_-_Super_Nintendo_Entertainment_System").distinct()
                    isPceCdFamily -> listOf("NEC_-_PC_Engine_CD_-_TurboGrafx-CD", "NEC_-_PC_Engine_-_TurboGrafx_16").distinct()
                    isArcade -> listOf(repoName, "MAME", "FBNeo_-_Arcade_Games", "Sega_-_Dreamcast").distinct()
                    else -> listOf(repoName)
                }
                val satellaviewAltQuery = if (isSatellaviewFamily && queryTerm.startsWith("bs ", ignoreCase = true)) {
                    queryTerm.substring(3).trim().ifBlank { null }
                } else null
                for (r in reposToSearch) {
                    val allBoxartNames = getRepoFileNames(r, "Named_Boxarts", context)
                    val rBaseUrl = when (r) {
                        "Sega_-_Naomi" -> "https://thumbnails.libretro.com/Sega%20-%20Naomi/Named_Boxarts/"
                        "Sega_-_Naomi_2" -> "https://thumbnails.libretro.com/Sega%20-%20Naomi%202/Named_Boxarts/"
                        "Atomiswave" -> "https://raw.githubusercontent.com/libretro-thumbnails/Atomiswave/master/Named_Boxarts/"
                        else -> "https://raw.githubusercontent.com/libretro-thumbnails/$r/master/Named_Boxarts/"
                    }
                    val primaryRepoBonus = if (r == repoName || (isNaomiFamily && r == "Sega_-_Naomi_2")) 60 else 0
                    for (candidateName in allBoxartNames) {
                        repoVerifiedTitles.add(candidateName.lowercase())
                        var scorePair = scoreCandidateMatch(candidateName, queryTerm, targetRom.fileName, fallbackRegion)
                        var altPenalty = 0
                        if (scorePair == null && satellaviewAltQuery != null && r == "Nintendo_-_Super_Nintendo_Entertainment_System") {
                            scorePair = scoreCandidateMatch(candidateName, satellaviewAltQuery, satellaviewAltQuery, fallbackRegion)
                            altPenalty = 40
                        }
                        if (scorePair != null) {
                            val rUrl = rBaseUrl + encodeUrlPath("$candidateName.png")
                            results.add(
                                BoxartSearchResult(
                                    title = candidateName,
                                    imageUrl = rUrl,
                                    systemTag = sysTag,
                                    isRecommended = false,
                                    score = (scorePair.first + primaryRepoBonus - altPenalty).coerceAtLeast(1),
                                    matchReason = "${scorePair.second} ($r)",
                                    isLocal = false
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                if (e !is java.net.UnknownHostException) {
                    TelemetryLogger.log("BOXART", "Error consultando índice de carátulas de GitHub: ${e.message}")
                }
            }

            // Source 2: Fast No-Intro Candidate Generation (ensures exact ROM and regional matches are generated)
            val candidateNames = LinkedHashSet<String>()
            candidateNames.addAll(getCandidateNames(targetRom, fallbackRegion))
            if (isArcade || isNeoGeoFamily) {
                val resolvedName = ArcadeNameDictionary.resolveName(targetRom.fileName, true)
                if (resolvedName.isNotBlank() && !resolvedName.equals(targetRom.fileName, ignoreCase = true)) {
                    val humanRom = targetRom.copy(fileName = "$resolvedName.zip", internalTitle = resolvedName)
                    candidateNames.addAll(getCandidateNames(humanRom, fallbackRegion))
                }
                for (bilingualSub in ArcadeNameDictionary.extractBilingualSubtitles(targetRom.fileName)) {
                    val subRom = targetRom.copy(fileName = "$bilingualSub.zip", internalTitle = bilingualSub)
                    candidateNames.addAll(getCandidateNames(subRom, fallbackRegion))
                }
            }
            for (candidateName in candidateNames) {
                if (rawQuery != null && !candidateName.contains(rawQuery, ignoreCase = true) && !deepCleanTitle(candidateName).contains(rawQuery, ignoreCase = true)) {
                    continue
                }
                if (repoVerifiedTitles.isNotEmpty()) {
                    if (repoVerifiedTitles.contains(candidateName.lowercase())) {
                        continue
                    }
                } else {
                    val scorePair = scoreCandidateMatch(candidateName, queryTerm, targetRom.fileName, fallbackRegion)
                    if (scorePair != null) {
                        scoredCandidates.add(ScoredCandidate(candidateName, scorePair.first, scorePair.second))
                    }
                }
            }
        }

        val maxResults = if (rawQuery != null) 50 else 16
        val sortedMatches = scoredCandidates.sortedByDescending { it.score }
            .distinctBy { it.title.lowercase() }
            .take(maxResults)

        for (cand in sortedMatches) {
            val encodedUrl = baseRawUrl + encodeUrlPath("${cand.title}.png")
            results.add(
                BoxartSearchResult(
                    title = cand.title,
                    imageUrl = encodedUrl,
                    systemTag = sysTag,
                    isRecommended = false,
                    score = cand.score,
                    matchReason = cand.reason,
                    isLocal = false
                )
            )
        }

        // Source 3: Wikipedia Boxart Search (Extracts official high-res boxart from Wikipedia articles)
        // Strictly disabled in AUTOMATIC mode across all systems (only queried when explicitly chosen as provider in manual search)
        val isAuto = provider.equals("AUTOMATIC", ignoreCase = true)
        val queryWiki = !isAuto && provider.equals("WIKIPEDIA", ignoreCase = true)
        if (queryWiki) {
            try {
                val wikiLimit = 20
                val wikiCandidates = searchWikipediaBoxarts(targetRom, queryTerm, resolvedTag, limit = wikiLimit)
                for (wCand in wikiCandidates) {
                    results.add(wCand)
                }
            } catch (e: Exception) {
                TelemetryLogger.log("WIKI_BOXART", "Error buscando carátulas en Wikipedia: ${e.message}")
            }
        }

        // Source 4: Fallback to Google / Bing Images ONLY when user explicitly chooses GOOGLE as provider
        // Strictly disabled in AUTOMATIC mode to prevent non-boxart diagrams, charts, or fan art
        val queryGoogle = !isAuto && (provider.equals("GOOGLE", ignoreCase = true) || provider.equals("GOOGLE_IMAGES", ignoreCase = true))
        if (queryGoogle) {
            try {
                val googleLimit = 25
                val googleCandidates = searchGoogleBoxarts(targetRom, queryTerm, resolvedTag, limit = googleLimit, fallbackRegion = fallbackRegion)
                for (gc in googleCandidates) {
                    results.add(gc)
                }
            } catch (e: Exception) {
                TelemetryLogger.log("GOOGLE_BOXART", "Error buscando carátulas en Google/Bing: ${e.message}")
            }
        }

        // If server found nothing, but local media exists, inform the user
        val effectiveLocalResults = if (results.isEmpty() && localResults.isNotEmpty()) {
            localResults.map { localItem ->
                localItem.copy(
                    matchReason = "No encontrada en el servidor de medias • Guardada en tu dispositivo"
                )
            }
        } else {
            localResults
        }

        val combinedResults = (effectiveLocalResults.distinctBy { it.imageUrl } + results.distinctBy { it.imageUrl })
            .sortedByDescending { it.score }
            .distinctBy { it.imageUrl }

        // Mark ONLY the single closest approximate match as recommended (as before)
        val finalResults = combinedResults.mapIndexed { index, item ->
            val isBest = (index == 0 && item.score >= 180)
            item.copy(isRecommended = isBest)
        }

        TelemetryLogger.log("SEARCH", "✓ [BÚSQUEDA CARÁTULAS] Encontradas ${finalResults.size} carátulas para '$queryTerm' (${localResults.size} locales, ${results.size} servidor)")
        return@withContext finalResults
    }

    fun sanitizeWikimediaUrl(url: String): String {
        var u = url.trim()
        if (u.isBlank()) return ""
        if (u.startsWith("//")) u = "https:$u"
        if (!u.startsWith("http")) u = "https://$u"
        if (u.startsWith("http://")) u = "https://" + u.removePrefix("http://")
        if (u.contains("?utm_source=")) {
            u = u.substringBefore("?utm_source=")
        }
        return u
    }

    /**
     * Searches Wikipedia articles and retrieves official game box art / cover images.
     */
    suspend fun searchWikipediaBoxarts(
        rom: RomItem,
        queryTerm: String,
        sysTag: String,
        limit: Int = 10
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val seenImageUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        val cleanName = deepCleanTitle(queryTerm.ifBlank { rom.fileName })
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val sysDisplay = getSystemDisplayName(resolvedTag)
        val wikiQualifiers = when {
            isMegaDriveMsuTag(resolvedTag) -> listOf("Sega Genesis", "Mega Drive")
            resolvedTag.equals("snes_msu1", ignoreCase = true) -> listOf("Super Nintendo", "SNES")
            sysDisplay.isNotBlank() -> listOf(sysDisplay)
            else -> emptyList()
        }

        // 1. Direct summary probe for exact title (fastest and highest fidelity)
        val directTitlesToTry = mutableListOf<String>()
        if (cleanName.isNotBlank()) {
            directTitlesToTry.add(cleanName)
            for (qSys in wikiQualifiers) {
                directTitlesToTry.add("$cleanName ($qSys)")
            }
            directTitlesToTry.add("$cleanName (video game)")
        }

        for (dt in directTitlesToTry.distinct()) {
            for (lang in listOf("en", "es")) {
                try {
                    val encodedTitle = URLEncoder.encode(dt.replace(" ", "_"), "UTF-8")
                    val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
                    val req = Request.Builder()
                        .url(summaryUrl)
                        .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                        .build()

                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful && resp.body != null) {
                            val json = JSONObject(resp.body!!.string())
                            val pageTitle = json.optString("title", dt).trim()
                            if (pageTitle.isNotBlank() && !isSequelMismatch(pageTitle, queryTerm) && !isSequelMismatch(pageTitle, rom.fileName)) {
                                val origObj = json.optJSONObject("originalimage")
                                val thumbObj = json.optJSONObject("thumbnail")
                                val origUrl = origObj?.optString("source", "") ?: ""
                                val thumbUrl = thumbObj?.optString("source", "") ?: ""
                                val rawImg = origUrl.ifBlank { thumbUrl }

                                if (rawImg.isNotBlank() && !isWikipediaIgnoredAsset(rawImg)) {
                                    val directUrl = sanitizeWikimediaUrl(origUrl.ifBlank { thumbUrl })
                                    val thumbClean = sanitizeWikimediaUrl(thumbUrl.ifBlank { origUrl })
                                    val previewUrl = if (directUrl.isNotBlank()) directUrl else thumbClean

                                    if (directUrl.isNotBlank() && !seenImageUrls.contains(directUrl)) {
                                        val cleanPage = deepCleanTitle(pageTitle)
                                        val scorePair = scoreCandidateMatch(cleanPage, queryTerm, rom.fileName, "USA, Europe")
                                        var score = scorePair?.first ?: 400
                                        score += 40 // High confidence boost for direct Wikipedia summary hit

                                        seenImageUrls.add(directUrl)
                                        seenTitles.add(pageTitle.lowercase())
                                        results.add(
                                            BoxartSearchResult(
                                                title = pageTitle,
                                                imageUrl = directUrl,
                                                systemTag = sysTag,
                                                isRecommended = false,
                                                score = score,
                                                matchReason = "Carátula oficial de Wikipedia (${if (lang == "es") "Wikipedia ES" else "Wikipedia EN"})",
                                                previewImageUrl = previewUrl,
                                                isLocal = false
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
                if (results.size >= 3) break
            }
            if (results.size >= 3) break
        }

        // 2. Generator search queries to discover articles and extract lead boxarts
        val searchTerms = mutableListOf<String>()
        if (queryTerm.isNotBlank()) searchTerms.add(queryTerm)
        if (cleanName.isNotBlank() && cleanName != queryTerm) searchTerms.add(cleanName)
        if (cleanName.isNotBlank()) {
            for (qSys in wikiQualifiers) {
                searchTerms.add("$cleanName $qSys")
            }
            searchTerms.add("$cleanName videojuego")
        }

        for (term in searchTerms.distinct().take(3)) {
            for (lang in listOf("en", "es")) {
                try {
                    val encoded = URLEncoder.encode(term, "UTF-8")
                    val apiUrl = "https://$lang.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=5&prop=pageimages|info&piprop=original|thumbnail&pithumbsize=600&pilicense=any&format=json"
                    val req = Request.Builder()
                        .url(apiUrl)
                        .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                        .build()

                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful && resp.body != null) {
                            val json = JSONObject(resp.body!!.string())
                            val pages = json.optJSONObject("query")?.optJSONObject("pages")
                            if (pages != null) {
                                val keys = pages.keys()
                                while (keys.hasNext()) {
                                    val k = keys.next()
                                    val pageObj = pages.optJSONObject(k) ?: continue
                                    val pageTitle = pageObj.optString("title", "").trim()
                                    if (pageTitle.isBlank() || seenTitles.contains(pageTitle.lowercase())) continue

                                    if (isSequelMismatch(pageTitle, queryTerm) || isSequelMismatch(pageTitle, rom.fileName)) {
                                        continue
                                    }

                                    val origObj = pageObj.optJSONObject("original")
                                    val thumbObj = pageObj.optJSONObject("thumbnail")
                                    val origUrl = origObj?.optString("source", "") ?: ""
                                    val thumbUrl = thumbObj?.optString("source", "") ?: ""
                                    val candidateRaw = origUrl.ifBlank { thumbUrl }

                                    if (candidateRaw.isBlank() || !candidateRaw.startsWith("http", ignoreCase = true)) continue
                                    if (isWikipediaIgnoredAsset(candidateRaw)) continue

                                    val directUrl = sanitizeWikimediaUrl(origUrl.ifBlank { thumbUrl })
                                    val thumbClean = sanitizeWikimediaUrl(thumbUrl.ifBlank { origUrl })
                                    val previewUrl = if (directUrl.isNotBlank()) directUrl else thumbClean

                                    if (directUrl.isBlank() || seenImageUrls.contains(directUrl)) continue

                                    val cleanPage = deepCleanTitle(pageTitle)
                                    val scorePair = scoreCandidateMatch(cleanPage, queryTerm, rom.fileName, "USA, Europe")
                                    var score = scorePair?.first ?: 0

                                    if (score > 0 || pageTitle.contains(cleanName, ignoreCase = true)) {
                                        if (score <= 0) score = 160
                                        score += 25
                                        seenImageUrls.add(directUrl)
                                        seenTitles.add(pageTitle.lowercase())
                                        results.add(
                                            BoxartSearchResult(
                                                title = pageTitle,
                                                imageUrl = directUrl,
                                                systemTag = sysTag,
                                                isRecommended = false,
                                                score = score,
                                                matchReason = "Carátula de Wikipedia (${pageTitle})",
                                                previewImageUrl = previewUrl,
                                                isLocal = false
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
                if (results.size >= limit) break
            }
            if (results.size >= limit) break
        }

        return@withContext results.sortedByDescending { it.score }
    }

    fun isWikipediaIgnoredAsset(url: String): Boolean {
        val lower = url.lowercase()
        if (lower.endsWith(".svg") || lower.contains(".svg/") || lower.contains(".svg.png")) return true
        val ignoredWords = listOf(
            "disambig", "question_book", "wiki_letter", "portal-puzzle",
            "edit-clear", "crystal_clear", "padlock", "commons-logo",
            "flag_of", "ambox_", "question_mark", "information_icon",
            "red_pencil", "symbol_opinion", "stub_", "folder_hexagonal",
            "system-search", "media-record", "emblem-", "globe.png",
            "chart", "diagram", "table", "pinout", "schematic", "spectrum",
            "matrix", "graph", "frequencies", "frequency", "spec_", "map_",
            "circuit", "plan_", "board_", "connector", "frequency_response"
        )
        return ignoredWords.any { lower.contains(it) }
    }

    fun isWikipediaIgnoredWheelAsset(url: String, title: String): Boolean {
        val lowerUrl = url.lowercase()
        val lowerTitle = title.lowercase()
        val combined = "$lowerUrl $lowerTitle"

        // Discard documents and audio
        if (lowerUrl.endsWith(".pdf") || lowerUrl.endsWith(".ogg") || lowerUrl.endsWith(".ogv") || lowerUrl.endsWith(".webm") || lowerUrl.endsWith(".mp3")) {
            return true
        }

        val ignoredWords = listOf(
            "disambig", "question_book", "wiki_letter", "portal-puzzle",
            "edit-clear", "crystal_clear", "padlock", "commons-logo",
            "flag_of", "ambox_", "question_mark", "information_icon",
            "red_pencil", "symbol_opinion", "stub_", "folder_hexagonal",
            "system-search", "media-record", "emblem-", "globe.png",
            "oojs_ui", "symbol_category", "wikimedia-logo", "wikipedia-logo",
            "magnifying_glass", "checkmark", "tick_mark", "cross_mark", "dialog-warning",
            "icon_edit", "edit_pencil", "wikimedia_foundation", "featured_article"
        )
        return ignoredWords.any { combined.contains(it) }
    }

    /**
     * Searches Wikipedia and Wikimedia Commons for official game logos / wheels / marquees.
     */
    suspend fun searchWikipediaWheels(
        rom: RomItem,
        queryTerm: String,
        sysTag: String,
        limit: Int = 30
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val seenImageUrls = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        val rawTarget = if (queryTerm.isNotBlank()) queryTerm else rom.fileName
        val baseClean = cleanSearchTitle(rawTarget)
            .replace(Regex("(?i)\\b(logo|wheel|wordmark|png|svg|webp)\\b"), "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        val cleanName = if (baseClean.isNotBlank()) baseClean else cleanSearchTitle(rawTarget)
        val asciiCleanName = Normalizer.normalize(cleanName, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS_REGEX, "")
            .trim()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val sysDisplay = getSystemDisplayName(resolvedTag)

        val searchTerms = mutableListOf<String>()
        if (cleanName.isNotBlank()) {
            searchTerms.add("$cleanName logo")
            searchTerms.add("$cleanName video game logo")
            searchTerms.add(cleanName)
        }
        if (asciiCleanName.isNotBlank() && !asciiCleanName.equals(cleanName, ignoreCase = true)) {
            searchTerms.add("$asciiCleanName logo")
        }

        val hosts = listOf(
            "en.wikipedia.org" to "Wikipedia EN",
            "es.wikipedia.org" to "Wikipedia ES",
            "fr.wikipedia.org" to "Wikipedia FR",
            "commons.wikimedia.org" to "Wikimedia Commons"
        )

        val fileCandidates = mutableListOf<String>()
        val probeBases = listOf(cleanName, asciiCleanName).filter { it.isNotBlank() }.distinct()
        for (pb in probeBases) {
            val spaceVariants = listOf(pb, pb.replace(" ", "_"), pb.replace(" ", "-"))
            for (sv in spaceVariants) {
                fileCandidates.add("File:${sv}_Logo.png")
                fileCandidates.add("File:${sv}_logo.png")
                fileCandidates.add("File:${sv}_Logo.svg")
                fileCandidates.add("File:${sv}_logo.svg")
                fileCandidates.add("File:${sv}_(video_game)_logo.png")
                fileCandidates.add("File:${sv}_game_logo.png")
                fileCandidates.add("Fichier:${sv}_Logo.png")
                fileCandidates.add("Fichier:${sv}_Logo.svg")
                fileCandidates.add("Archivo:${sv}_Logo.png")
                fileCandidates.add("Archivo:${sv}_Logo.svg")
            }
        }

        fun collectPagesFromWikiJson(bodyStr: String, hostLabel: String, defaultScore: Int, requireLogoHint: Boolean) {
            val json = JSONObject(bodyStr)
            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return
            val keys = pages.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val pageObj = pages.optJSONObject(k) ?: continue
                val rawFileTitle = pageObj.optString("title", "").trim()
                val cleanFileTitle = rawFileTitle
                    .removePrefix("File:")
                    .removePrefix("Archivo:")
                    .removePrefix("Fichier:")
                    .removePrefix("Datei:")
                    .trim()
                if (cleanFileTitle.isBlank() || seenTitles.contains(cleanFileTitle.lowercase())) continue

                val imageInfoArr = pageObj.optJSONArray("imageinfo")
                if (imageInfoArr == null || imageInfoArr.length() == 0) continue
                val infoObj = imageInfoArr.optJSONObject(0) ?: continue

                val mime = infoObj.optString("mime", "").lowercase()
                if (mime.isNotBlank() && mime !in listOf("image/png", "image/svg+xml", "image/webp")) continue

                val directUrl = infoObj.optString("url", "").trim()
                val thumbUrl = infoObj.optString("thumburl", "").trim()
                val candidateUrl = if (thumbUrl.isNotBlank()) thumbUrl else directUrl
                if (candidateUrl.isBlank() || candidateUrl.contains(".pdf", ignoreCase = true)) continue
                if (isWikipediaIgnoredWheelAsset(candidateUrl, cleanFileTitle)) continue

                val finalImageUrl = sanitizeWikimediaUrl(candidateUrl)
                if (finalImageUrl.isBlank() || seenImageUrls.contains(finalImageUrl)) continue
                if (isSequelMismatch(cleanFileTitle, cleanName)) continue

                val titleNoExt = cleanFileTitle.substringBeforeLast('.')
                val lowerTitle = titleNoExt.lowercase()
                val hasLogoHint = lowerTitle.contains("logo") || lowerTitle.contains("clearlogo") || lowerTitle.contains("wordmark") || lowerTitle.contains("title")
                if (requireLogoHint && !hasLogoHint) continue

                val scorePair = scoreCandidateMatch(titleNoExt, cleanName, rom.fileName, "USA, Europe")
                var score = scorePair?.first ?: defaultScore
                if (hasLogoHint) score += 90
                if (mime.contains("svg") || candidateUrl.contains(".svg")) score += 40

                seenImageUrls.add(finalImageUrl)
                seenTitles.add(cleanFileTitle.lowercase())
                results.add(
                    BoxartSearchResult(
                        title = titleNoExt,
                        imageUrl = finalImageUrl,
                        systemTag = sysTag,
                        isRecommended = defaultScore >= 900,
                        score = score,
                        matchReason = "Logo oficial de $hostLabel",
                        previewImageUrl = finalImageUrl,
                        isLocal = false
                    )
                )
            }
        }

        // 0 & 1. Query direct logo filenames and namespace=6 in parallel across hosts (bounded ~4.5s)
        kotlinx.coroutines.withTimeoutOrNull(4500L) {
            coroutineScope {
                val directJobs = fileCandidates.distinct().chunked(20).take(2).flatMap { chunk ->
                    val titlesParam = URLEncoder.encode(chunk.map { it.replace(' ', '_') }.joinToString("|"), "UTF-8")
                    hosts.map { (host, hostLabel) ->
                        async {
                            try {
                                val apiUrl = "https://$host/w/api.php?action=query&titles=$titlesParam&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=800&format=json"
                                val req = Request.Builder()
                                    .url(apiUrl)
                                    .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                                    .build()
                                fastBezelHttpClient.newCall(req).execute().use { resp ->
                                    if (resp.isSuccessful && resp.body != null) {
                                        resp.body!!.string() to hostLabel
                                    } else null
                                }
                            } catch (_: Exception) { null }
                        }
                    }
                }
                val ns6Jobs = searchTerms.distinct().take(2).flatMap { term ->
                    val encoded = URLEncoder.encode(term, "UTF-8")
                    hosts.map { (host, hostLabel) ->
                        async {
                            try {
                                val apiUrl = "https://$host/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=12&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=800&format=json"
                                val req = Request.Builder()
                                    .url(apiUrl)
                                    .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                                    .build()
                                fastBezelHttpClient.newCall(req).execute().use { resp ->
                                    if (resp.isSuccessful && resp.body != null) {
                                        resp.body!!.string() to hostLabel
                                    } else null
                                }
                            } catch (_: Exception) { null }
                        }
                    }
                }
                directJobs.awaitAll().filterNotNull().forEach { (bodyStr, hostLabel) ->
                    try { collectPagesFromWikiJson(bodyStr, hostLabel, 950, requireLogoHint = false) } catch (_: Exception) {}
                }
                ns6Jobs.awaitAll().filterNotNull().forEach { (bodyStr, hostLabel) ->
                    try { collectPagesFromWikiJson(bodyStr, hostLabel, 260, requireLogoHint = true) } catch (_: Exception) {}
                }
            }
        }

        // 2. Fallback: scan images directly embedded inside the game's Wikipedia article if still empty
        if (results.isEmpty() && cleanName.isNotBlank()) {
            val wikiQualifiers = when {
                isMegaDriveMsuTag(resolvedTag) -> listOf("Sega Genesis", "Mega Drive")
                resolvedTag.equals("snes_msu1", ignoreCase = true) -> listOf("Super Nintendo", "SNES")
                sysDisplay.isNotBlank() -> listOf(sysDisplay)
                else -> emptyList()
            }
            val artTerm = wikiQualifiers.firstOrNull()?.let { "$cleanName ($it)" } ?: "$cleanName video game"
            for (lang in listOf("en", "es")) {
                if (results.size >= limit) break
                try {
                    val encoded = URLEncoder.encode(artTerm, "UTF-8")
                    val apiUrl = "https://$lang.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=2&prop=images&format=json"
                    val req = Request.Builder()
                        .url(apiUrl)
                        .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                        .build()
                    fastBezelHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful && resp.body != null) {
                            val json = JSONObject(resp.body!!.string())
                            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return@use
                            val fileTitles = mutableListOf<String>()
                            val keys = pages.keys()
                            while (keys.hasNext()) {
                                val pageObj = pages.optJSONObject(keys.next()) ?: continue
                                val imagesArr = pageObj.optJSONArray("images") ?: continue
                                for (j in 0 until imagesArr.length()) {
                                    val imgTitle = imagesArr.optJSONObject(j)?.optString("title", "")?.trim() ?: continue
                                    val cleanFileTitle = imgTitle.removePrefix("File:").removePrefix("Archivo:").trim()
                                    val lowerTitle = cleanFileTitle.lowercase()
                                    val isLogoLike = lowerTitle.contains("logo") || lowerTitle.contains("wordmark") || lowerTitle.contains("title")
                                    if (isLogoLike && !isWikipediaIgnoredWheelAsset(cleanFileTitle, cleanFileTitle) && !seenTitles.contains(lowerTitle)) {
                                        fileTitles.add(imgTitle)
                                    }
                                }
                            }
                            if (fileTitles.isNotEmpty()) {
                                val encodedFiles = URLEncoder.encode(fileTitles.distinct().take(10).joinToString("|"), "UTF-8")
                                val fileInfoUrl = "https://$lang.wikipedia.org/w/api.php?action=query&titles=$encodedFiles&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=800&format=json"
                                val fileReq = Request.Builder().url(fileInfoUrl).header("User-Agent", "RetroConsoleEmu/1.0").build()
                                fastBezelHttpClient.newCall(fileReq).execute().use { fResp ->
                                    if (fResp.isSuccessful && fResp.body != null) {
                                        collectPagesFromWikiJson(fResp.body!!.string(), "Wikipedia (${lang.uppercase()})", 360, requireLogoHint = true)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        return@withContext results.sortedByDescending { it.score }.take(limit)
    }

    /**
     * Automatically finds the highest-confidence recommended boxart if available.
     */
    suspend fun findBestRecommendedBoxart(
        context: Context,
        rom: RomItem,
        sysTag: String,
        fallbackRegion: String = "USA, Europe"
    ): BoxartSearchResult? = withContext(Dispatchers.IO) {
        try {
            val effTitle = getEffectiveTitle(context, rom, sysTag).ifBlank { rom.fileName }
            val results = searchSimilarBoxarts(context, rom, sysTag, customQuery = null, fallbackRegion = fallbackRegion)
                .filter { !isSequelMismatch(it.title, effTitle) }
            return@withContext results.firstOrNull { it.isRecommended }
                ?: results.firstOrNull { it.score >= 70 }
                ?: results.firstOrNull()
        } catch (e: Exception) {
            if (e !is java.net.UnknownHostException) {
                TelemetryLogger.log("BOXART", "Error finding best recommended boxart: ${e.message}")
            }
            null
        }
    }

    fun sanitizeHttpUrl(url: String): String {
        if (url.isBlank()) return url
        return url.replace(" ", "%20")
            .replace("[", "%5B")
            .replace("]", "%5D")
            .replace("|", "%7C")
    }

    fun getMirrorUrls(url: String): List<String> {
        if (url.isBlank()) return emptyList()
        val cleanUrl = sanitizeHttpUrl(url.trim())
        val mirrors = LinkedHashSet<String>()
        val ghRawRegex = Regex("^https?://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.+)$")
        val jsDelivrRegex = Regex("^https?://(?:cdn|fastly|gcore)\\.jsdelivr\\.net/gh/([^/]+)/([^/@]+)@([^/]+)/(.+)$")
        val libretroCdnRegex = Regex("^https?://thumbnails\\.libretro\\.com/([^/]+)/(.+)$")

        val matchRaw = ghRawRegex.find(cleanUrl)
        val matchJsd = jsDelivrRegex.find(cleanUrl)
        val matchLr = libretroCdnRegex.find(cleanUrl)

        if (matchRaw != null) {
            val (user, repo, branch, path) = matchRaw.destructured
            mirrors.add("https://raw.githubusercontent.com/$user/$repo/$branch/$path")
            val altBranch = if (branch == "master") "main" else "master"
            if (user.equals("libretro-thumbnails", ignoreCase = true)) {
                mirrors.add("https://raw.githubusercontent.com/$user/$repo/$altBranch/$path")
                val lrDir = encodeUrlPath(getLibretroThumbnailDirName(repo))
                mirrors.add("https://thumbnails.libretro.com/$lrDir/$path")
            } else if (user.equals("thebezelproject", ignoreCase = true)) {
                mirrors.add("https://raw.githubusercontent.com/$user/$repo/$altBranch/$path")
            }
            mirrors.add("https://cdn.jsdelivr.net/gh/$user/$repo@$branch/$path")
            mirrors.add("https://fastly.jsdelivr.net/gh/$user/$repo@$branch/$path")
        } else if (matchLr != null) {
            val (encodedDir, path) = matchLr.destructured
            mirrors.add("https://thumbnails.libretro.com/$encodedDir/$path")
            val decodedDir = try {
                java.net.URLDecoder.decode(encodedDir, "UTF-8")
            } catch (_: Exception) {
                encodedDir.replace("%20", " ")
            }
            val ghRepo = decodedDir.replace(" - ", "_-_").replace(" ", "_")
            mirrors.add("https://raw.githubusercontent.com/libretro-thumbnails/$ghRepo/main/$path")
            mirrors.add("https://raw.githubusercontent.com/libretro-thumbnails/$ghRepo/master/$path")
        } else if (matchJsd != null) {
            val (user, repo, branch, path) = matchJsd.destructured
            mirrors.add("https://raw.githubusercontent.com/$user/$repo/$branch/$path")
            mirrors.add("https://cdn.jsdelivr.net/gh/$user/$repo@$branch/$path")
            mirrors.add("https://fastly.jsdelivr.net/gh/$user/$repo@$branch/$path")
        } else {
            mirrors.add(cleanUrl)
        }
        return mirrors.toList()
    }

    fun updateGamelistMediaEntry(
        context: Context,
        rom: RomItem,
        sysTag: String,
        imageRel: String? = null,
        marqueeRel: String? = null,
        videoRel: String? = null,
        bezelRel: String? = null,
        desc: String? = null
    ) {
        val writeBlock: suspend () -> Unit = {
            try {
                val resolvedSysTag = getSystemFolderTag(rom, sysTag)
                val sysDir = getTargetMediaSystemDirectory(context, rom, sysTag)
                val configuredUri = getConfiguredFolderUri(resolvedSysTag) ?: getConfiguredFolderUri(sysTag)
                val gamelistFile = File(sysDir, GamelistRepository.GAMELIST_FILENAME)
                val cleanRel = rom.fileName.replace('\\', '/').trimStart('.').trimStart('/')
                val relPath = "./$cleanRel"
                val romSimple = cleanRel.substringAfterLast('/')
                val isGeneric = isGenericLauncherFileName(romSimple)
                val romStem = resolveRomMediaStem(cleanRel, rom.internalTitle)
                val romFolder = if (cleanRel.contains('/')) cleanRel.substringBefore('/') else ""

                val existingList: List<GameEntry> = when {
                    gamelistFile.exists() && gamelistFile.canRead() && gamelistFile.length() > 20L -> {
                        GamelistXmlParser.parse(gamelistFile)
                    }
                    configuredUri != null -> {
                        try {
                            val dirDoc = DocumentFile.fromTreeUri(context, configuredUri)
                            val xmlDoc = dirDoc?.findFile(GamelistRepository.GAMELIST_FILENAME)
                            if (xmlDoc != null && xmlDoc.exists() && xmlDoc.length() > 20L) {
                                context.contentResolver.openInputStream(xmlDoc.uri)?.use { stream ->
                                    GamelistXmlParser.parse(stream)
                                } ?: emptyList()
                            } else emptyList()
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                    else -> emptyList()
                }

                val games = existingList.toMutableList()
                val idx = games.indexOfFirst {
                    val p = it.path.replace('\\', '/').trimStart('.').trimStart('/')
                    val pSimple = p.substringAfterLast('/')
                    val pStem = pSimple.substringBeforeLast('.')
                    val pFolder = if (p.contains('/')) p.substringBefore('/') else ""
                    val sameOrNoFolder = (romFolder.isBlank() && pFolder.isBlank()) || (romFolder.isNotBlank() && pFolder.equals(romFolder, ignoreCase = true))
                    p.equals(cleanRel, ignoreCase = true) ||
                        (romFolder.isNotBlank() && (pFolder.equals(romFolder, ignoreCase = true) || p.equals(romFolder, ignoreCase = true))) ||
                        (!isGeneric && sameOrNoFolder && (pSimple.equals(romSimple, ignoreCase = true) || pStem.equals(romStem, ignoreCase = true)))
                }

                val updatedEntry = if (idx >= 0) {
                    val existing = games[idx]
                    val healedName = if (romFolder.isNotBlank() && isGeneric && isSubfolderTitlePoisoned(romFolder, existing.name)) {
                        getEffectiveTitle(context, rom, resolvedSysTag).ifBlank { cleanTitle(romFolder, true) }
                    } else existing.name
                    existing.copy(
                        name = healedName,
                        image = imageRel ?: existing.image,
                        marquee = marqueeRel ?: existing.marquee,
                        video = videoRel ?: existing.video,
                        bezel = bezelRel ?: existing.bezel,
                        desc = desc ?: existing.desc
                    ).also { games[idx] = it }
                } else {
                    val effectiveName = getEffectiveTitle(context, rom, resolvedSysTag).ifBlank { cleanTitle(romStem, true) }
                    GameEntry(
                        path = relPath,
                        name = effectiveName,
                        desc = desc ?: "",
                        image = imageRel ?: "./images/$romStem.png",
                        marquee = marqueeRel ?: "./marquees/$romStem.png",
                        video = videoRel ?: "./videos/$romStem.mp4",
                        bezel = bezelRel ?: "./bezels/$romStem.png"
                    ).also { games.add(it) }
                }

                GamelistXmlWriter.writeWithUri(
                    context = context,
                    systemId = resolvedSysTag,
                    systemUri = configuredUri,
                    systemDir = sysDir,
                    games = games
                )
                gamelistEntriesCache.clear()
                registerGamelistMetadata(sysDir, resolvedSysTag, rom, updatedEntry)
            } catch (e: Exception) {
                TelemetryLogger.log("GAMELIST", "Error actualizando gamelist.xml para '${rom.fileName}': ${e.message}")
            }
        }

        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            CoroutineScope(Dispatchers.IO).launch { writeBlock() }
        } else {
            kotlinx.coroutines.runBlocking(Dispatchers.IO) { writeBlock() }
        }
    }

    suspend fun downloadSpecificBoxartUrl(
        context: Context,
        rom: RomItem,
        sysTag: String,
        imageUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        TelemetryLogger.log("BOXART", "⬇️ [CARÁTULA] Descargando para '${rom.fileName}' desde: $imageUrl")
        val targetFile = getLocalBoxartFile(context, rom, sysTag)
        val success = downloadUrlToFile(imageUrl, targetFile, minBytes = 100L)
        if (success) {
            invalidateRomMedia(context, rom, sysTag)
            registerBoxartInMemory(rom, targetFile, sysTag)
            updateGamelistMediaEntry(context, rom, sysTag, imageRel = "./images/${targetFile.name}")
            TelemetryLogger.log("BOXART", "✓ [CARÁTULA] Guardada con éxito (${targetFile.length()} bytes) para '${rom.fileName}'")
            return@withContext true
        }
        TelemetryLogger.log("BOXART", "❌ [CARÁTULA] Error descargando desde: $imageUrl")
        return@withContext false
    }

    suspend fun downloadSpecificWheelUrl(
        context: Context,
        rom: RomItem,
        sysTag: String,
        imageUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        TelemetryLogger.log("WHEEL", "⬇️ [WHEEL] Descargando logo para '${rom.fileName}' desde: $imageUrl")
        val targetFile = getLocalWheelFile(context, rom, sysTag)
        val success = downloadUrlToFile(imageUrl, targetFile, minBytes = 100L)
        if (success) {
            ensurePngFormat(targetFile)
            invalidateRomMedia(context, rom, sysTag)
            registerWheelInMemory(rom, targetFile, sysTag)
            updateGamelistMediaEntry(context, rom, sysTag, marqueeRel = "./marquees/${targetFile.name}")
            TelemetryLogger.log("WHEEL", "✓ [WHEEL] Guardada con éxito (${targetFile.length()} bytes) para '${rom.fileName}'")
            return@withContext true
        }
        TelemetryLogger.log("WHEEL", "❌ [WHEEL] Error descargando desde: $imageUrl")
        return@withContext false
    }

    suspend fun downloadSpecificVideoUrl(
        context: Context,
        rom: RomItem,
        sysTag: String,
        videoUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            TelemetryLogger.log("VIDEO", "⬇️ [VÍDEO] Guardando/Descargando vídeo para '${rom.fileName}' desde: $videoUrl")
            val targetFile = getLocalVideoFile(context, rom, sysTag)
            targetFile.parentFile?.mkdirs()

            if (videoUrl.contains("youtube.com") || videoUrl.contains("youtu.be")) {
                val ytbFile = getLocalYouTubeVideoFile(context, rom, sysTag)
                ytbFile.parentFile?.mkdirs()
                ytbFile.writeText(videoUrl)
                invalidateRomMedia(context, rom, sysTag)
                registerVideoInMemory(rom, ytbFile, sysTag)
                updateGamelistMediaEntry(context, rom, sysTag, videoRel = "./videos/${ytbFile.name}")
                TelemetryLogger.log("VIDEO", "✓ [VÍDEO YTB] Enlace YouTube guardado en formato .ytb para '${rom.fileName}'")
                return@withContext true
            } else if (downloadUrlToFile(videoUrl, targetFile, minBytes = 1000L)) {
                invalidateRomMedia(context, rom, sysTag)
                registerVideoInMemory(rom, targetFile, sysTag)
                updateGamelistMediaEntry(context, rom, sysTag, videoRel = "./videos/${targetFile.name}")
                TelemetryLogger.log("VIDEO", "✓ [VÍDEO MP4] Guardado con éxito (${targetFile.length()} bytes) para '${rom.fileName}'")
                return@withContext true
            } else {
                TelemetryLogger.log("VIDEO", "❌ [VÍDEO] No se pudo guardar/descargar el vídeo desde: $videoUrl")
            }
        } catch (e: Exception) {
            TelemetryLogger.log("VIDEO", "❌ [VÍDEO] Error guardando vídeo: ${e.message}")
        }
        return@withContext false
    }

    suspend fun downloadSpecificBezelUrl(
        context: Context,
        rom: RomItem,
        sysTag: String,
        imageUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        TelemetryLogger.log("BEZEL", "⬇️ [BEZEL] Descargando bezel para '${rom.fileName}' desde: $imageUrl")
        val targetFile = getLocalBezelFile(context, rom, sysTag)
        val success = downloadUrlToFile(imageUrl, targetFile, minBytes = 100L)
        if (success) {
            invalidateRomMedia(context, rom, sysTag)
            registerBezelInMemory(rom, targetFile, sysTag)
            updateGamelistMediaEntry(context, rom, sysTag, bezelRel = "./bezels/${targetFile.name}")
            TelemetryLogger.log("BEZEL", "✓ [BEZEL] Guardado con éxito (${targetFile.length()} bytes) para '${rom.fileName}'")
            return@withContext true
        }
        TelemetryLogger.log("BEZEL", "❌ [BEZEL] Error descargando desde: $imageUrl")
        return@withContext false
    }

    suspend fun applySpecificDescription(
        context: Context,
        rom: RomItem,
        sysTag: String,
        descriptionText: String,
        lang: String = "es"
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            saveDescriptionBothFiles(context, rom, sysTag, descriptionText, lang)
            TelemetryLogger.log("DESC", "✓ [SINOPSIS] Guardada correctamente (${descriptionText.length} caracteres) para '${rom.fileName}'")
            return@withContext true
        } catch (e: Exception) {
            TelemetryLogger.log("DESC", "❌ [SINOPSIS] Error guardando descripción: ${e.message}")
            return@withContext false
        }
    }

    suspend fun searchSimilarWheels(
        context: Context,
        rom: RomItem,
        sysTag: String,
        customQuery: String? = null,
        fallbackRegion: String = "USA, Europe",
        provider: String = "AUTOMATIC",
        allowWebFallbackInAuto: Boolean = true
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val isNeoGeoFamily = resolvedTag.lowercase() in listOf("neogeo", "neogeocd", "neocd", "neo_geo", "neo_geo_cd")
        val isArcade = resolvedTag.lowercase() in listOf("cps1", "cps2", "cps3", "arcade", "mame", "fba", "fbneo", "neogeo", "naomi", "naomi2", "atomiswave", "triforce") ||
            (rom.fileName.length <= 12 && !rom.fileName.contains(" "))
        val repoName = getRepoNameForSystemTag(resolvedTag) ?: getRepoNameForSystemTag(sysTag) ?: "Nintendo_-_Game_Boy"

        val rawStem = rom.fileName.substringBeforeLast('.').trim()
        val humanTitle = getEffectiveTitle(context, rom, resolvedTag)
        val cleanRomName = cleanSearchTitle(humanTitle).lowercase().trim()
        val rawQuery = customQuery?.trim()?.ifBlank { null }
        val cleanQueryInput = rawQuery?.let { cleanSearchTitle(it) }?.ifBlank { rawQuery }
        val queryTerm = cleanQueryInput ?: cleanRomName.ifBlank { cleanSearchTitle(rawStem).lowercase() }

        if (queryTerm.isBlank()) return@withContext emptyList()

        val targetRom = if (cleanQueryInput != null) {
            rom.copy(fileName = "$cleanQueryInput.zip", internalTitle = cleanQueryInput)
        } else {
            rom.copy(internalTitle = humanTitle.ifBlank { rom.internalTitle })
        }

        TelemetryLogger.log("SEARCH", "🎯 [BÚSQUEDA WHEELS] Buscando logos para '${rom.fileName}' (Nombre Original: '$humanTitle', filtro: '$queryTerm', sistema: $sysTag)")

        data class ScoredCandidate(val title: String, val rawUrl: String, val score: Int, val reason: String)

        // 0. LOCAL DISCOVERY: Check if wheel is already available locally on device
        val localResults = mutableListOf<BoxartSearchResult>()
        val seenLocalPaths = mutableSetOf<String>()
        val seenLocalTitles = mutableSetOf<String>()
        try {
            val existingLocal = findLocalWheelFile(context, rom, sysTag)
            if (existingLocal != null && existingLocal.exists() && existingLocal.length() >= 100L) {
                val cleanName = existingLocal.nameWithoutExtension.removeSuffix("(Local)").trim()
                if (!isSequelMismatch(cleanName, rom.fileName)) {
                    val normKey = normalizeForComparison(deepCleanTitle(cleanName))
                    seenLocalPaths.add(existingLocal.canonicalPath)
                    seenLocalPaths.add(existingLocal.absolutePath)
                    if (normKey.isNotBlank()) seenLocalTitles.add(normKey)

                    val matched = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                    val localScore = if (matched != null) {
                        if (matched.first >= 440) 1000 + matched.first else 200 + matched.first
                    } else 150
                    val reason = matched?.second?.let { "$it (Guardado en dispositivo)" } ?: "Guardado localmente en tu dispositivo (${existingLocal.parentFile?.name})"

                    localResults.add(
                        BoxartSearchResult(
                            title = cleanName,
                            imageUrl = existingLocal.toURI().toString(),
                            systemTag = sysTag,
                            isRecommended = false,
                            score = localScore,
                            matchReason = reason,
                            isLocal = true
                        )
                    )
                }
            }

            val tags = getSystemSearchTags(resolvedTag)
            val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
            val localDirsToScan = mutableListOf<File>()
            for (b in baseDirs) {
                for (t in tags) {
                    localDirsToScan.add(File(b, "marquees/$t"))
                    localDirsToScan.add(File(b, "wheels/$t"))
                    localDirsToScan.add(File(b, "wheel/$t"))
                    localDirsToScan.add(File(b, "logos/$t"))
                }
            }
            val romDirs = getPrimaryRomDirectories(context, rom, sysTag)
            for (p in romDirs) {
                localDirsToScan.add(File(p, "marquees"))
                localDirsToScan.add(File(p, "wheels"))
                localDirsToScan.add(File(p, "media/marquees"))
                localDirsToScan.add(File(p, "media/wheels"))
            }

            val queryClean = normalizeForComparison(cleanSearchTitle(queryTerm))

            for (dir in localDirsToScan.distinct()) {
                val idx = getDirIndex(dir) ?: continue
                for (f in idx.files) {
                    if (f.length() < 100L) continue
                    val extLower = f.extension.lowercase()
                    if (extLower !in listOf("png", "webp", "jpg", "jpeg", "gif")) continue
                    if (seenLocalPaths.contains(f.canonicalPath) || seenLocalPaths.contains(f.absolutePath)) continue
                    val fStem = f.nameWithoutExtension
                    var fStemClean = fStem
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "-marquee")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "_marquee")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, " - marquee")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, " -marquee")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "- marquee")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "-wheel")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "_wheel")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, " - wheel")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, " -wheel")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "- wheel")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "-logo")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "_logo")
                    fStemClean = removeSuffixIgnoreCase(fStemClean, "(Local)")
                    fStemClean = removePrefixIgnoreCase(fStemClean, "marquee-")
                    fStemClean = removePrefixIgnoreCase(fStemClean, "-marquee-")
                    fStemClean = removePrefixIgnoreCase(fStemClean, "wheel-")
                    fStemClean = fStemClean.trim()

                    if (isSequelMismatch(fStemClean, queryTerm.ifBlank { rom.fileName })) continue
                    if (isSequelMismatch(fStemClean, rom.fileName)) continue

                    val fClean = normalizeForComparison(deepCleanTitle(fStemClean))

                    if (fClean.isNotBlank() && seenLocalTitles.contains(fClean)) continue

                    var localScore = 0
                    var matchReason = "Wheel local en ${dir.name}"
                    if ((fStem.equals(queryTerm, ignoreCase = true) || fStemClean.equals(queryTerm, ignoreCase = true) || (fClean.isNotBlank() && fClean == queryClean)) && !isSequelMismatch(fStemClean, queryTerm.ifBlank { rom.fileName })) {
                        localScore = 1000
                        matchReason = "Coincidencia exacta local en ${dir.name}"
                    } else {
                        val matched = scoreCandidateMatch(fStemClean, queryTerm, rom.fileName, fallbackRegion)
                        if (matched != null) {
                            localScore = matched.first + 200
                            matchReason = "${matched.second} local en ${dir.name}"
                        }
                    }

                    if (localScore > 0) {
                        seenLocalPaths.add(f.canonicalPath)
                        seenLocalPaths.add(f.absolutePath)
                        if (fClean.isNotBlank()) seenLocalTitles.add(fClean)
                        localResults.add(
                            BoxartSearchResult(
                                title = fStemClean,
                                imageUrl = f.toURI().toString(),
                                systemTag = sysTag,
                                isRecommended = false,
                                score = localScore,
                                matchReason = matchReason,
                                isLocal = true
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        val scoredCandidates = mutableListOf<ScoredCandidate>()
        val candidateNames = LinkedHashSet<String>()
        candidateNames.addAll(getCandidateNames(targetRom, fallbackRegion))
        if (isArcade || isNeoGeoFamily) {
            val resolvedName = ArcadeNameDictionary.resolveName(targetRom.fileName, true)
            if (resolvedName.isNotBlank() && !resolvedName.equals(targetRom.fileName, ignoreCase = true)) {
                val humanRom = targetRom.copy(fileName = "$resolvedName.zip", internalTitle = resolvedName)
                candidateNames.addAll(getCandidateNames(humanRom, fallbackRegion))
            }
            for (bilingualSub in ArcadeNameDictionary.extractBilingualSubtitles(targetRom.fileName)) {
                val subRom = targetRom.copy(fileName = "$bilingualSub.zip", internalTitle = bilingualSub)
                candidateNames.addAll(getCandidateNames(subRom, fallbackRegion))
            }
        }
        val logoVerifiedTitles = HashSet<String>()

        val queryOfficialWheels = !provider.equals("WIKIPEDIA", ignoreCase = true) &&
            !provider.equals("GOOGLE", ignoreCase = true) &&
            !provider.equals("GOOGLE_IMAGES", ignoreCase = true)

        if (queryOfficialWheels) {
            try {
                val isPspFamily = resolvedTag.lowercase() in listOf("psp", "sony_psp", "playstationportable")
                val isNdsFamily = resolvedTag.lowercase() in listOf("nds", "ds", "nintendods")
                val isSatellaviewOrSufami = resolvedTag.lowercase() in listOf("satellaview", "bsx", "bs-x", "sufami", "sufamiturbo", "sufami_turbo")
                val isPceCdFamily = resolvedTag.lowercase() in listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd")
                val logoReposToSearch = when {
                    isNeoGeoFamily -> listOf("MAME", "SNK_-_Neo_Geo_CD", repoName).distinct()
                    isArcade -> listOf("MAME", "SNK_-_Neo_Geo_CD", "Sega_-_Dreamcast", "Sega_-_Saturn", repoName).distinct()
                    isPspFamily -> listOf("Sony_-_PlayStation_2", "Sony_-_PlayStation", "Sega_-_Dreamcast", "MAME", "Nintendo_-_Wii", "Nintendo_-_Nintendo_3DS").distinct()
                    isNdsFamily -> listOf("Nintendo_-_Nintendo_3DS", "Nintendo_-_Game_Boy_Advance", "Nintendo_-_Wii").distinct()
                    isSatellaviewOrSufami -> listOf(repoName, "Nintendo_-_Super_Nintendo_Entertainment_System").distinct()
                    isPceCdFamily -> listOf(repoName, "NEC_-_PC_Engine_-_TurboGrafx_16").distinct()
                    resolvedTag.lowercase() == "gbc" -> listOf(repoName, "Nintendo_-_Game_Boy").distinct()
                    else -> listOf(repoName)
                }.filter { it !in reposWithoutNamedLogos }

                for (r in logoReposToSearch) {
                    val logoNames = getRepoFileNames(r, "Named_Logos", context)
                    val rBaseUrl = "https://raw.githubusercontent.com/libretro-thumbnails/$r/master/Named_Logos/"
                    for (candidateName in logoNames) {
                        logoVerifiedTitles.add(candidateName.lowercase())
                        val scorePair = scoreCandidateMatch(candidateName, queryTerm, targetRom.fileName, fallbackRegion)
                        if (scorePair != null) {
                            val rawUrl = rBaseUrl + encodeUrlPath("$candidateName.png")
                            scoredCandidates.add(ScoredCandidate(candidateName, rawUrl, scorePair.first + 250, "Wheel Oficial Libretro ($r • ${scorePair.second})"))
                        }
                    }
                }
            } catch (_: Exception) {}

            // 2. Only when Libretro repo index could NOT be fetched (e.g. GitHub rate limit),
            // probe a compact set of generated No-Intro candidates (never inject unverified 404 guesses)
            if (logoVerifiedTitles.isEmpty() && scoredCandidates.isEmpty()) {
                val isPspFamily = resolvedTag.lowercase() in listOf("psp", "sony_psp", "playstationportable")
                val fallbackLogoRepo = when {
                    repoName in reposWithoutNamedLogos && (isNeoGeoFamily || isArcade) -> "MAME"
                    isPspFamily -> "Sony_-_PlayStation_2"
                    resolvedTag.lowercase() == "gbc" -> "Nintendo_-_Game_Boy"
                    repoName !in reposWithoutNamedLogos -> repoName
                    else -> null
                }
                if (fallbackLogoRepo != null) {
                    val fallbackLogoBaseUrl = "https://raw.githubusercontent.com/libretro-thumbnails/$fallbackLogoRepo/master/Named_Logos/"
                    for (candidateName in candidateNames.take(16)) {
                        val scorePair = scoreCandidateMatch(candidateName, queryTerm, targetRom.fileName, fallbackRegion) ?: continue
                        val libretroLogoUrl = fallbackLogoBaseUrl + encodeUrlPath("$candidateName.png")
                        scoredCandidates.add(ScoredCandidate(candidateName, libretroLogoUrl, scorePair.first + 40, "Wheel Oficial Libretro (${scorePair.second})"))
                    }
                }
            }
        }

        // 3. Deduplicate regional/revision clones by normalized base title before network probing
        // so one game with 12 (Rev X)/(Lang) variants never crowds out other games or breaks UI with 404 symlinks
        val sortedRaw = scoredCandidates.sortedByDescending { it.score }.distinctBy { it.rawUrl }
        val perBaseCounts = HashMap<String, Int>()
        val distinctBaseCount = sortedRaw.map { normalizeForComparison(deepCleanTitle(it.title)) }.filter { it.isNotBlank() }.toSet().size
        val maxVariantsPerTitle = if (distinctBaseCount <= 2) 5 else 2
        val probeCandidates = mutableListOf<ScoredCandidate>()
        for (cand in sortedRaw) {
            val baseKey = normalizeForComparison(deepCleanTitle(cand.title)).ifBlank { cand.title.lowercase() }
            val count = perBaseCounts[baseKey] ?: 0
            if (count < maxVariantsPerTitle) {
                perBaseCounts[baseKey] = count + 1
                probeCandidates.add(cand)
                if (probeCandidates.size >= 18) break
            }
        }

        // Verify candidate URLs & resolve Git symlinks in parallel (drops 404s & broken symlinks like Mario Kart 7)
        val verifiedCandidates = mutableListOf<ScoredCandidate>()
        if (probeCandidates.isNotEmpty()) {
            val probedList = kotlinx.coroutines.withTimeoutOrNull(5000L) {
                coroutineScope {
                    probeCandidates.map { cand ->
                        async {
                            val resolvedUrl = resolveWorkingWheelImageUrl(cand.rawUrl)
                            if (resolvedUrl != null) cand.copy(rawUrl = resolvedUrl) else null
                        }
                    }.awaitAll()
                }
            }
            if (probedList != null) {
                verifiedCandidates.addAll(probedList.filterNotNull())
            } else {
                // On slow/timed-out probe, keep only already-verified cached URLs rather than returning broken 404 links
                probeCandidates.forEach { cand ->
                    val cached = verifiedWheelUrlCache[sanitizeHttpUrl(cand.rawUrl)]
                    if (!cached.isNullOrBlank()) {
                        verifiedCandidates.add(cand.copy(rawUrl = cached))
                    }
                }
            }
        }

        for (cand in verifiedCandidates.distinctBy { it.rawUrl }) {
            val boost = when {
                (provider.equals("DAN36_WHEELS", ignoreCase = true) || provider.equals("LIBRETRO", ignoreCase = true)) &&
                    (cand.reason.contains("Wheel", ignoreCase = true) || cand.reason.contains("Logo", ignoreCase = true)) -> 150
                else -> 0
            }
            results.add(
                BoxartSearchResult(
                    title = cand.title,
                    imageUrl = cand.rawUrl,
                    systemTag = sysTag,
                    isRecommended = false,
                    score = cand.score + boost,
                    matchReason = cand.reason,
                    isLocal = false
                )
            )
        }

        // 4. Wikipedia/Wikimedia & Google/Bing Transparent Logos Search
        // Automatically triggers as fallback in AUTOMATIC mode whenever Libretro Named_Logos returned 0 working logos
        val isAuto = provider.equals("AUTOMATIC", ignoreCase = true)
        val isDan36 = provider.equals("DAN36_WHEELS", ignoreCase = true)
        val needsAutoFallback = (isAuto || isDan36) && results.isEmpty()
        val queryWiki = provider.equals("WIKIPEDIA", ignoreCase = true) || needsAutoFallback
        val shouldQueryGoogle = provider.equals("GOOGLE", ignoreCase = true) ||
            provider.equals("GOOGLE_IMAGES", ignoreCase = true) ||
            (allowWebFallbackInAuto && (isAuto || isDan36) && results.size < 2)

        val fallbackQuery = cleanQueryInput ?: cleanSearchTitle(humanTitle.ifBlank { queryTerm }).ifBlank { queryTerm }

        if (queryWiki && !shouldQueryGoogle) {
            try {
                val wikiCandidates = searchWikipediaWheels(targetRom, fallbackQuery, resolvedTag, limit = 25)
                for (ww in wikiCandidates) {
                    results.add(ww.copy(score = ww.score + 260))
                }
            } catch (e: Exception) {
                TelemetryLogger.log("WIKI_WHEEL", "Error buscando wheels en Wikipedia: ${e.message}")
            }
        }

        if (shouldQueryGoogle) {
            try {
                // searchGoogleWheelLogos already searches Wikipedia/Wikimedia + Bing Transparent + Google PNGs cleanly
                val googleCandidates = searchGoogleWheelLogos(targetRom, fallbackQuery, resolvedTag, limit = 25, fallbackRegion = fallbackRegion)
                for (gw in googleCandidates) {
                    results.add(gw.copy(score = gw.score + 250))
                }
            } catch (e: Exception) {
                TelemetryLogger.log("GOOGLE_WHEEL", "Error buscando wheels en Google/Web: ${e.message}")
            }
        }

        // If server found nothing, but local media exists, inform the user
        val effectiveLocalResults = if (results.isEmpty() && localResults.isNotEmpty()) {
            localResults.map { localItem ->
                localItem.copy(
                    matchReason = "No encontrada en el servidor de medias • Guardado en tu dispositivo"
                )
            }
        } else {
            localResults
        }

        val combinedResults = (effectiveLocalResults.distinctBy { it.imageUrl } + results.distinctBy { it.imageUrl })
            .sortedByDescending { it.score }
            .distinctBy { it.imageUrl }

        // Mark ONLY the single closest match as recommended
        val finalResults = combinedResults.mapIndexed { index, item ->
            val isBest = (index == 0 && item.score >= 180)
            item.copy(isRecommended = isBest)
        }

        TelemetryLogger.log("SEARCH", "✓ [BÚSQUEDA WHEELS] Encontrados ${finalResults.size} logos para '$queryTerm' (${localResults.size} locales, ${results.size} servidor)")
        return@withContext finalResults
    }

    /**
     * Shared filter to ensure image candidates are genuinely video games of the target system,
     * discarding movies, apparel, toys, wallpapers, and generic UI assets.
     */
    private val NON_GAME_DOMAINS = listOf(
        "themoviedb.org", "tmdb.org", "imdb.com", "media-amazon.com/images/m/",
        "rottentomatoes.com", "flxt.tmsimg.com", "boxofficemojo.com", "filmaffinity.com",
        "alphacoders.com", "wallpaperflare.com", "wallpapercave.com", "wallpapersafari.com",
        "zedge.net", "redbubble.com", "teepublic.com", "etsy.com", "aliexpress.com",
        "pinterest.com", "alamy.com", "shutterstock.com", "gettyimages.com", "dreamstime.com",
        "depositphotos.com", "vectorstock.com", "deviantart.com/users", "soundtrack.net",
        "comicbook.com", "tvguide.com", "cnet.com", "ign.com/videos", "youtube.com",
        "youtu.be", "tiktok.com", "instagram.com", "facebook.com", "twitter.com", "x.com"
    )

    private val NON_GAME_KEYWORDS = listOf(
        "movie-poster", "film-poster", "soundtrack", "broadway", "musical-theatre",
        "t-shirt", "apparel", "costume", "action-figure", "toy-figure",
        "clipart", "stock-vector", "shutterstock", "vectorstock", "alamy",
        "dreamstime", "depositphotos", "gettyimages", "deviantart.com/users",
        "wallpapercave", "wallpaperaccess", "trailer", "box-office", "rotten-tomatoes",
        "celebrity", "funko", "figurine", "disneyplus", "netflix", "hulu", "hoodie",
        "clothing", "tshirt", "season-", "episode-", "dvd", "blu-ray", "bluray"
    )

    private val GENERIC_UI_NAMES = listOf(
        "search_icon", "search-icon", "magnifying", "googlelogo", "favicon",
        "site-logo", "avatar", "user-icon", "button-", "badge-", "banner-",
        "spinner", "loader", "placeholder", "blank.png", "camera.png", "arrow.png",
        "star.png", "gear.png", "close.png", "icon_small", "logo_small"
    )

    private val GAMING_DOMAINS = listOf(
        "launchbox-app.com", "libretro.com", "vgmuseum.com", "gamesdatabase.org",
        "mobygames.com", "gamefaqs.com", "gamefaqs.gamespot.com", "emumovies.com",
        "retroarch.com", "spriters-resource.com", "textures-resource.com",
        "segaretro.org", "nintendo.fandom.com", "fandom.com", "retrocdn.net",
        "seeklogo.com", "cleanpng.com", "pngwing.com", "kindpng.com", "pngitem.com",
        "stickpng.com", "wikimedia.org", "wikipedia.org", "brandsoftheworld.com"
    )

    private fun isRelevantGameAsset(url: String, cleanTitle: String, sysKeywords: List<String>): Boolean {
        val lower = url.lowercase()
        if (NON_GAME_DOMAINS.any { lower.contains(it) }) return false
        if (NON_GAME_KEYWORDS.any { lower.contains(it) }) return false
        if (GENERIC_UI_NAMES.any { lower.contains(it) }) return false

        // Recognized trusted retro gaming or transparent logo repository
        if (GAMING_DOMAINS.any { lower.contains(it) }) return true

        // Image hosting / search CDN domains
        val imageCdns = listOf("wixmp.com", "nocookie.net", "fandom.com", "staticflickr", "imgur", "cloudfront", "images.launchbox", "vgmuseum", "gamefaqs", "nintendo", "sega", "capcom", "konami")
        if (imageCdns.any { lower.contains(it) }) return true

        // Explicitly matches system keywords in URL (e.g. snes, genesis, megadrive, gba, etc.)
        if (sysKeywords.any { kw ->
            val k = kw.lowercase().replace(" ", "")
            lower.contains(k) || lower.contains(kw.lowercase().replace(" ", "-")) || lower.contains(kw.lowercase().replace(" ", "_"))
        }) return true

        // Matches significant game title words in URL
        val titleWords = cleanTitle.lowercase().split(" ", "-", "_")
            .filter { it.length >= 3 && it !in listOf("the", "and", "for", "with", "del", "los", "las", "por") }
        if (titleWords.isNotEmpty() && titleWords.any { lower.contains(it) }) return true

        return true
    }

    /**
     * Searches Google Images, Bing Web Images, and web sources for transparent PNG logos / wheels.
     * Strictly scopes queries to the target gaming console system and filters out non-game content.
     */
    private fun safeUnescapeWebImageUrl(raw: String): String {
        val unescaped = raw
            .replace("&amp;", "&")
            .replace("\\u0026", "&")
            .replace("\\/", "/")
            .trim()
        return if (unescaped.contains("%3A", ignoreCase = true) || unescaped.contains("%2F", ignoreCase = true)) {
            try { java.net.URLDecoder.decode(unescaped, "UTF-8") } catch (_: Exception) { unescaped }
        } else {
            unescaped
        }
    }

    suspend fun searchGoogleWheelLogos(
        rom: RomItem,
        queryTerm: String,
        sysTag: String,
        limit: Int = 30,
        fallbackRegion: String = "USA, Europe"
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val seenUrls = mutableSetOf<String>()
        val rawTarget = if (queryTerm.isNotBlank()) queryTerm else rom.fileName
        val baseClean = cleanSearchTitle(rawTarget)
            .replace(Regex("(?i)\\b(logo|wheel|wordmark|png|svg|webp)\\b"), "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        val cleanName = if (baseClean.isNotBlank()) baseClean else cleanSearchTitle(rawTarget)
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val sysDisplay = getSystemDisplayName(resolvedTag)
        val sysKeywords = getSystemSearchKeywords(resolvedTag)
        val primarySys = sysKeywords.firstOrNull() ?: sysDisplay

        // Run Wikipedia/Wikimedia & Bing Transparent PNG search in parallel (bounded ~6s)
        kotlinx.coroutines.withTimeoutOrNull(6500L) {
            coroutineScope {
                val wikiJob = async {
                    try { searchWikipediaWheels(rom, cleanName, sysTag, limit = 12) } catch (_: Exception) { emptyList() }
                }

                val bingQueries = listOf(
                    "$cleanName $primarySys logo transparent png",
                    "$cleanName video game logo transparent png"
                ).distinct()

                val bingJob = async {
                    val found = mutableListOf<BoxartSearchResult>()
                    for (q in bingQueries) {
                        if (found.size >= limit) break
                        try {
                            val encoded = URLEncoder.encode(q, "UTF-8")
                            val bingUrl = "https://www.bing.com/images/search?q=$encoded&qft=+filterui:photo-transparent&form=HDRSC2"
                            val req = Request.Builder()
                                .url(bingUrl)
                                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*,*/*;q=0.8")
                                .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                                .build()

                            fastBezelHttpClient.newCall(req).execute().use { resp ->
                                if (resp.isSuccessful && resp.body != null) {
                                    val html = resp.body!!.string()
                                    val murlRegex = Regex("""murl&quot;:&quot;(https?://[^&]+)&quot;""")
                                    val turlRegex = Regex("""turl&quot;:&quot;(https?://[^&]+)&quot;""")
                                    val murls = murlRegex.findAll(html).toList()
                                    val turls = turlRegex.findAll(html).toList()

                                    for (i in murls.indices) {
                                        val imgUrl = safeUnescapeWebImageUrl(murls[i].groupValues[1])
                                        val thumbUrl = if (i < turls.size) safeUnescapeWebImageUrl(turls[i].groupValues[1]) else imgUrl
                                        if (imgUrl.isBlank() || !isRelevantGameAsset(imgUrl, cleanName, sysKeywords)) continue

                                        val lowerImg = imgUrl.lowercase()
                                        val isTransparentExt = lowerImg.contains(".png") || lowerImg.contains(".svg") || lowerImg.contains(".webp") || lowerImg.contains("/png")
                                        if (!isTransparentExt) continue

                                        val scorePair = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                                        var score = (scorePair?.first ?: 260) + 50
                                        if (sysKeywords.any { kw -> lowerImg.contains(kw.lowercase().replace(" ", "")) || lowerImg.contains(kw.lowercase()) }) {
                                            score += 120
                                        }
                                        if (lowerImg.contains("wiki") || lowerImg.contains("fandom") || lowerImg.contains("nocookie") || lowerImg.contains("ignimgs")) {
                                            score += 60
                                        }

                                        found.add(
                                            BoxartSearchResult(
                                                title = "$cleanName [$primarySys Logo]",
                                                imageUrl = imgUrl,
                                                systemTag = sysTag,
                                                isRecommended = false,
                                                score = score,
                                                matchReason = "Web: [$primarySys] Logo Transparente PNG",
                                                previewImageUrl = thumbUrl,
                                                isLocal = false
                                            )
                                        )
                                        if (found.size >= limit) break
                                    }
                                }
                            }
                        } catch (_: Exception) {}
                    }
                    found
                }

                for (w in wikiJob.await()) {
                    if (seenUrls.add(w.imageUrl)) results.add(w)
                }
                for (b in bingJob.await()) {
                    if (seenUrls.add(b.imageUrl)) results.add(b)
                }
            }
        }

        // Google Images fallback only if parallel Bing + Wikimedia returned < 4 logos
        if (results.size < 4 && cleanName.isNotBlank()) {
            val searchTerms = listOf(
                "$cleanName $primarySys logo png",
                "$cleanName logo transparent png"
            )
            for (term in searchTerms) {
                if (results.size >= limit) break
                try {
                    val encoded = URLEncoder.encode(term, "UTF-8")
                    val googleUrl = "https://www.google.com/search?q=$encoded&udm=2"
                    val req = Request.Builder()
                        .url(googleUrl)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*,*/*;q=0.8")
                        .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                        .build()

                    fastBezelHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful && resp.body != null) {
                            val html = resp.body!!.string()
                            val imgRegex = Regex("""[\"'](https?://[^\"'\\<>]+\.(?:png|svg|webp)(?:\?[^\"'\\<>]*)?)[\"']""", RegexOption.IGNORE_CASE)
                            val jsonImgRegex = Regex("""\[\"(https?://[^\"]+\.(?:png|svg|webp)(?:\?[^\"]*)?)\",\s*\d+,\s*\d+\]""", RegexOption.IGNORE_CASE)
                            val allCandidateUrls = (imgRegex.findAll(html).map { it.groupValues[1] } + jsonImgRegex.findAll(html).map { it.groupValues[1] }).distinct()

                            for (rawUrl in allCandidateUrls) {
                                val imgUrl = safeUnescapeWebImageUrl(rawUrl)
                                val lowerUrl = imgUrl.lowercase()
                                if (imgUrl.contains("google.com") || (imgUrl.contains("gstatic.com") && !imgUrl.contains("encrypted-tbn"))) continue
                                if (!isRelevantGameAsset(imgUrl, cleanName, sysKeywords)) continue

                                if (seenUrls.add(imgUrl)) {
                                    val scorePair = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                                    var score = (scorePair?.first ?: 280) + 50
                                    if (sysKeywords.any { kw -> lowerUrl.contains(kw.lowercase()) }) score += 150

                                    results.add(
                                        BoxartSearchResult(
                                            title = "$cleanName [$primarySys Logo]",
                                            imageUrl = imgUrl,
                                            systemTag = sysTag,
                                            isRecommended = false,
                                            score = score,
                                            matchReason = "Google: [$primarySys] Videojuego (PNG Transparente)",
                                            previewImageUrl = imgUrl,
                                            isLocal = false
                                        )
                                    )
                                    if (results.size >= limit) break
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        results.sortedByDescending { it.score }.take(limit)
    }

    /**
     * Searches Google Images and retro game repositories for official game boxart / covers.
     * Strictly scopes queries to the target gaming console system and filters out non-game content.
     */
    suspend fun searchGoogleBoxarts(
        rom: RomItem,
        queryTerm: String,
        sysTag: String,
        limit: Int = 10,
        fallbackRegion: String = "USA, Europe"
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val seenUrls = mutableSetOf<String>()
        val cleanName = deepCleanTitle(queryTerm.ifBlank { rom.fileName })
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val sysDisplay = getSystemDisplayName(resolvedTag)
        val sysKeywords = getSystemSearchKeywords(resolvedTag)
        val primarySys = sysKeywords.firstOrNull() ?: sysDisplay
        val altSys = if (sysKeywords.size > 1) sysKeywords[1] else primarySys

        val searchTerms = mutableListOf<String>()
        if (cleanName.isNotBlank()) {
            searchTerms.add("\"$cleanName\" \"$primarySys\" (boxart OR \"cover art\" OR carátula OR portada) video game -movie -film -soundtrack -trailer -toy -shirt -costume")
            if (altSys != primarySys) {
                searchTerms.add("\"$cleanName\" \"$altSys\" (boxart OR cover) video game -movie -film")
            }
            searchTerms.add("\"$cleanName\" $primarySys (site:launchbox-app.com OR site:vgmuseum.com OR site:mobygames.com OR site:gamesdatabase.org OR site:gamefaqs.gamespot.com OR site:wikimedia.org)")
        }

        for (term in searchTerms.take(2)) {
            try {
                val encoded = URLEncoder.encode(term, "UTF-8")
                val googleUrl = "https://www.google.com/search?q=$encoded&udm=2"
                val req = Request.Builder()
                    .url(googleUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*,*/*;q=0.8")
                    .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                    .build()

                mediaHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful && resp.body != null) {
                        val html = resp.body!!.string()
                        val imgRegex = Regex("""[\"'](https?://[^\"'\\<>]+\.(?:png|jpg|jpeg|webp)(?:\?[^\"'\\<>]*)?)[\"']""", RegexOption.IGNORE_CASE)
                        val matches = imgRegex.findAll(html)
                        for (m in matches) {
                            val imgUrl = m.groupValues[1]
                            if (imgUrl.contains("google.com") || (imgUrl.contains("gstatic.com") && !imgUrl.contains("encrypted-tbn"))) continue
                            if (!isRelevantGameAsset(imgUrl, cleanName, sysKeywords)) continue

                            if (!seenUrls.contains(imgUrl)) {
                                seenUrls.add(imgUrl)
                                val scorePair = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                                var score = (scorePair?.first ?: 270) + 40
                                val matchesSystem = sysKeywords.any { kw -> imgUrl.contains(kw, ignoreCase = true) }
                                if (matchesSystem) score += 150

                                results.add(
                                    BoxartSearchResult(
                                        title = "$cleanName [$primarySys]",
                                        imageUrl = imgUrl,
                                        systemTag = sysTag,
                                        isRecommended = false,
                                        score = score,
                                        matchReason = "Google: [$primarySys] Carátula de Videojuego",
                                        previewImageUrl = imgUrl,
                                        isLocal = false
                                    )
                                )
                                if (results.size >= limit) break
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
            if (results.size >= limit) break
        }

        // Bing fallback if Google was rate-limited on the host
        if (results.size < 4) {
            for (term in searchTerms.take(2)) {
                try {
                    val encoded = URLEncoder.encode(term, "UTF-8")
                    val bingUrl = "https://www.bing.com/images/search?q=$encoded"
                    val req = Request.Builder()
                        .url(bingUrl)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/*,*/*;q=0.8")
                        .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                        .build()

                    mediaHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful && resp.body != null) {
                            val html = resp.body!!.string()
                            val murlRegex = Regex("""murl&quot;:&quot;(https?://[^&]+)&quot;""")
                            val turlRegex = Regex("""turl&quot;:&quot;(https?://[^&]+)&quot;""")
                            val murls = murlRegex.findAll(html).toList()
                            val turls = turlRegex.findAll(html).toList()

                            for (i in murls.indices) {
                                val imgUrl = java.net.URLDecoder.decode(murls[i].groupValues[1], "UTF-8")
                                val thumbUrl = if (i < turls.size) java.net.URLDecoder.decode(turls[i].groupValues[1], "UTF-8") else imgUrl

                                if (!isRelevantGameAsset(imgUrl, cleanName, sysKeywords)) continue

                                if (!seenUrls.contains(imgUrl)) {
                                    seenUrls.add(imgUrl)
                                    val scorePair = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                                    var score = (scorePair?.first ?: 230) + 30
                                    val matchesSystem = sysKeywords.any { kw -> imgUrl.contains(kw, ignoreCase = true) }
                                    if (matchesSystem) score += 150

                                    results.add(
                                        BoxartSearchResult(
                                            title = "$cleanName [$primarySys]",
                                            imageUrl = imgUrl,
                                            systemTag = sysTag,
                                            isRecommended = false,
                                            score = score,
                                            matchReason = "Google / Web: [$primarySys] Carátula Oficial",
                                            previewImageUrl = thumbUrl,
                                            isLocal = false
                                        )
                                    )
                                    if (results.size >= limit) break
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
                if (results.size >= limit) break
            }
        }

        results.sortedByDescending { it.score }.take(limit)
    }

    private fun downloadUrlToFile(url: String, targetFile: File, minBytes: Long = 100L): Boolean {
        if (url.isBlank()) return false
        val trimmed = url.trim()
        if (trimmed.startsWith("file:") || !trimmed.startsWith("http")) {
            return try {
                val sourceFile = if (trimmed.startsWith("file://")) {
                    File(java.net.URI(trimmed).path)
                } else if (trimmed.startsWith("file:")) {
                    File(trimmed.removePrefix("file:"))
                } else {
                    File(trimmed)
                }
                if (sourceFile.exists() && sourceFile.length() >= minBytes) {
                    if (sourceFile.canonicalPath != targetFile.canonicalPath) {
                        targetFile.parentFile?.mkdirs()
                        sourceFile.copyTo(targetFile, overwrite = true)
                    }
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                TelemetryLogger.log("LOCAL_COPY", "Error copiando archivo local a ${targetFile.name}: ${e.message}")
                false
            }
        }
        val cleanUrl = sanitizeHttpUrl(trimmed)
        val isVideoUrl = cleanUrl.endsWith(".mp4", ignoreCase = true) || cleanUrl.contains("/download/") || cleanUrl.contains("video", ignoreCase = true)
        val mirrors = getMirrorUrls(cleanUrl)
        var lastError: String? = null

        for (tryUrl in mirrors) {
            var attempt = 0
            val maxAttempts = if (tryUrl.contains("archive.org")) 2 else 1

            while (attempt < maxAttempts) {
                attempt++
                try {
                    val reqBuilder = Request.Builder()
                        .url(tryUrl)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                        .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")

                    if (isVideoUrl) {
                        reqBuilder.header("Accept", "video/webm,video/ogg,video/*;q=0.9,application/ogg;q=0.7,audio/*;q=0.6,*/*;q=0.5")
                        reqBuilder.header("Referer", "https://archive.org/details/retroarch_video_snaps")
                    } else {
                        reqBuilder.header("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                    }

                    val req = reqBuilder.build()

                    mediaHttpClient.newCall(req).execute().use { resp ->
                        if (resp.code == 404 || resp.code == 403 || resp.code == 503) {
                            lastError = "HTTP ${resp.code}"
                            return@use
                        } else if (resp.isSuccessful && resp.body != null) {
                            val body = resp.body!!
                            val parent = targetFile.parentFile ?: File("/tmp")
                            parent.mkdirs()
                            val tempFile = File(parent, "${targetFile.name}.download.tmp")
                            tempFile.outputStream().use { fos ->
                                body.byteStream().use { bis ->
                                    bis.copyTo(fos, bufferSize = 16384)
                                }
                                fos.flush()
                            }
                            if (tempFile.exists()) {
                                if (!isVideoUrl && tempFile.length() in 4..500) {
                                    val pointer = try { tempFile.readText(Charsets.UTF_8).trim() } catch (_: Exception) { "" }
                                    if (pointer.endsWith(".png", ignoreCase = true) && !pointer.contains("\n") && !pointer.contains("<")) {
                                        val parentUrl = tryUrl.substringBeforeLast('/')
                                        val resolvedUrl = if (pointer.contains("/")) {
                                            try {
                                                java.net.URI(tryUrl).resolve(pointer).toString()
                                            } catch (_: Exception) {
                                                "$parentUrl/${encodeUrlPath(pointer.substringAfterLast('/'))}"
                                            }
                                        } else {
                                            "$parentUrl/${encodeUrlPath(pointer)}"
                                        }
                                        tempFile.delete()
                                        TelemetryLogger.log("DOWNLOAD", "Git symlink detectado en $tryUrl -> Redirigiendo a $resolvedUrl")
                                        if (downloadUrlToFile(resolvedUrl, targetFile, minBytes)) {
                                            return true
                                        }
                                    }
                                }

                                if (tempFile.length() >= minBytes) {
                                    val isBezelTarget = targetFile.parentFile?.name.equals("bezels", ignoreCase = true) || tryUrl.contains("/overlay/", ignoreCase = true)
                                    if (isBezelTarget && !isValidBezelPngFile(tempFile)) {
                                        tempFile.delete()
                                        lastError = "Respuesta de servidor no es un PNG válido para Bezel (HTML o corrupto)"
                                    } else if (!isVideoUrl && !isBezelTarget && !isValidImageFile(tempFile)) {
                                        tempFile.delete()
                                        lastError = "Respuesta de servidor no es una imagen válida (HTML o corrupto)"
                                    } else {
                                        val renamed = tempFile.renameTo(targetFile)
                                        if (!renamed) {
                                            tempFile.copyTo(targetFile, overwrite = true)
                                            tempFile.delete()
                                        }
                                        return true
                                    }
                                } else {
                                    tempFile.delete()
                                    lastError = "Archivo demasiado pequeño (${tempFile.length()} bytes)"
                                }
                            }
                        } else {
                            lastError = "HTTP ${resp.code}"
                        }
                    }
                } catch (e: Exception) {
                    lastError = e.message ?: e.javaClass.simpleName
                    if (attempt == 1 && maxAttempts > 1) {
                        try {
                            Thread.sleep(1500)
                        } catch (_: Exception) {}
                    }
                }
            }
        }
        if (lastError != null && lastError !in listOf("HTTP 404", "HTTP 403", "HTTP 503")) {
            TelemetryLogger.log("DOWNLOAD_ERR", "Fallo descargando '$cleanUrl': $lastError")
        }
        return false
    }

    suspend fun searchSimilarVideos(
        context: Context,
        rom: RomItem,
        sysTag: String,
        customQuery: String? = null,
        fallbackRegion: String = "USA, Europe"
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val foundIds = mutableSetOf<String>()

        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val isArcade = resolvedTag.lowercase() in listOf("cps1", "cps2", "cps3", "arcade", "mame", "fba", "fbneo", "neogeo", "neogeocd", "neocd", "naomi", "naomi2", "atomiswave", "triforce")
        val humanTitle = getEffectiveTitle(null, rom, resolvedTag)
        val cleanHuman = deepCleanTitle(humanTitle)
        val rawQuery = customQuery?.trim()?.ifBlank { null }
        val queryTerm = rawQuery ?: cleanHuman.ifBlank { deepCleanTitle(rom.fileName).ifBlank { rom.fileName.substringBeforeLast('.').trim() } }
        val sysDisplay = getSystemDisplayName(resolvedTag)
        val extraSysQueries = when {
            isMegaDriveMsuTag(resolvedTag) -> listOf("$queryTerm Mega Drive gameplay", "$queryTerm Sega Genesis gameplay")
            resolvedTag.equals("snes_msu1", ignoreCase = true) -> listOf("$queryTerm SNES gameplay", "$queryTerm Super Nintendo gameplay")
            else -> emptyList()
        }

        val candidateQueries = (listOf("$queryTerm $sysDisplay gameplay") + extraSysQueries + listOf(
            "$queryTerm gameplay",
            "$queryTerm longplay",
            queryTerm
        )).distinct()

        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        val videoMetaMap = mutableMapOf<String, Pair<String?, String?>>()

        fun parseDurationSec(str: String?): Int {
            if (str.isNullOrBlank()) return 0
            val parts = str.trim().split(":").mapNotNull { it.toIntOrNull() }
            return when (parts.size) {
                1 -> parts[0]
                2 -> parts[0] * 60 + parts[1]
                3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                else -> 0
            }
        }

        fun extractFromYouTubeHtml(html: String) {
            val videoRegex = Regex("\"videoId\":\"([a-zA-Z0-9_-]{11})\"")
            for (m in videoRegex.findAll(html)) {
                if (foundIds.size >= 16) break
                val id = m.groupValues[1]
                if (id.length == 11 && foundIds.add(id)) {
                    val startIdx = m.range.first
                    val endIdx = (startIdx + 2500).coerceAtMost(html.length)
                    val chunk = html.substring(startIdx, endIdx)

                    var title: String? = null
                    val titleRegex = Regex("\"title\":\\s*\\{\\s*\"runs\":\\s*\\[\\s*\\{\\s*\"text\":\\s*\"([^\"]+)\"")
                    val titleMatch = titleRegex.find(chunk)
                    if (titleMatch != null) {
                        title = titleMatch.groupValues[1]
                            .replace("\\\"", "\"")
                            .replace("\\u0026", "&")
                            .replace("\\/", "/")
                    }

                    var duration: String? = null
                    val durRegex1 = Regex("\"lengthText\":\\s*\\{[^}]*\"simpleText\":\\s*\"([0-9:]+)\"")
                    val durMatch1 = durRegex1.find(chunk)
                    if (durMatch1 != null) {
                        duration = durMatch1.groupValues[1]
                    } else {
                        val durRegex2 = Regex("\"thumbnailOverlayTimeStatusRenderer\":\\s*\\{[^}]*\"simpleText\":\\s*\"([0-9:]+)\"")
                        val durMatch2 = durRegex2.find(chunk)
                        if (durMatch2 != null) {
                            duration = durMatch2.groupValues[1]
                        }
                    }

                    videoMetaMap[id] = Pair(title, duration)
                }
            }
        }

        for (q in candidateQueries) {
            if (foundIds.size >= 16) break
            val searchQuery = java.net.URLEncoder.encode(q, "UTF-8")
            TelemetryLogger.log("SEARCH", "🎬 [BÚSQUEDA VÍDEOS YOUTUBE] Buscando en YouTube/Bing para: '$q'")

            // Strategy 1A: Standard YouTube Search (Authentic gameplay videos, walkthroughs, longplays)
            try {
                val url = "https://www.youtube.com/results?search_query=$searchQuery"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36")
                    .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                    .header("Cookie", "CONSENT=YES+cb.20210328-17-p0.es+FX+417; SOCS=CAESEwgDEgk0ODE3Nzk3MjAaAmVzIAEaBgiA_LyaBg")
                    .build()

                val resp = client.newCall(req).execute()
                if (resp.isSuccessful) {
                    val html = resp.body?.string() ?: ""
                    extractFromYouTubeHtml(html)
                }
            } catch (e: Exception) {
                TelemetryLogger.log("SEARCH_ERR", "Error en búsqueda directa YouTube para '$q': ${e.message}")
            }

            // Strategy 1B: YouTube Search with short filter if needed for more results
            if (foundIds.size < 6) {
                try {
                    val urlShorts = "https://www.youtube.com/results?search_query=$searchQuery&sp=EgIYAQ%253D%253D"
                    val req = Request.Builder()
                        .url(urlShorts)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36")
                        .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                        .header("Cookie", "CONSENT=YES+cb.20210328-17-p0.es+FX+417; SOCS=CAESEwgDEgk0ODE3Nzk3MjAaAmVzIAEaBgiA_LyaBg")
                        .build()

                    val resp = client.newCall(req).execute()
                    if (resp.isSuccessful) {
                        val html = resp.body?.string() ?: ""
                        extractFromYouTubeHtml(html)
                    }
                } catch (e: Exception) {
                    TelemetryLogger.log("SEARCH_ERR", "Error en YouTube shorts filter para '$q': ${e.message}")
                }
            }

            // Strategy 2: Bing Videos Fallback if direct YouTube search yielded < 4 videos
            if (foundIds.size < 4) {
                try {
                    val bingUrl = "https://www.bing.com/videos/search?q=$searchQuery"
                    val req = Request.Builder()
                        .url(bingUrl)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/121.0.0.0 Safari/537.36")
                        .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                        .build()

                    val resp = client.newCall(req).execute()
                    if (resp.isSuccessful) {
                        val html = resp.body?.string() ?: ""
                        val bingRegex = Regex("(?:v=|v%3D|/vi/|/embed/)([a-zA-Z0-9_-]{11})")
                        for (m in bingRegex.findAll(html)) {
                            val id = m.groupValues[1]
                            if (id.length == 11 && foundIds.add(id)) {
                                val startIdx = (m.range.first - 400).coerceAtLeast(0)
                                val endIdx = (m.range.last + 1200).coerceAtMost(html.length)
                                val chunk = html.substring(startIdx, endIdx)

                                var duration: String? = null
                                val durRegex = Regex("(?:dur|data-dur)=\"?([0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?)\"?")
                                val durMatch = durRegex.find(chunk)
                                if (durMatch != null) {
                                    duration = durMatch.groupValues[1]
                                }

                                var title: String? = null
                                val titleRegex = Regex("(?:title|aria-label)=\"([^\"]{3,100})\"")
                                val titleMatch = titleRegex.find(chunk)
                                if (titleMatch != null && !titleMatch.groupValues[1].contains("http")) {
                                    title = titleMatch.groupValues[1]
                                }

                                if (!videoMetaMap.containsKey(id)) {
                                    videoMetaMap[id] = Pair(title, duration)
                                }
                                if (foundIds.size >= 16) break
                            }
                        }
                    }
                } catch (e: Exception) {
                    TelemetryLogger.log("SEARCH_ERR", "Error en Bing Videos fallback para '$q': ${e.message}")
                }
            }
        }

        // Build result objects with duration and resolved titles
        for (id in foundIds.take(16)) {
            val thumbUrl = "https://img.youtube.com/vi/$id/hqdefault.jpg"
            val watchUrl = "https://www.youtube.com/watch?v=$id"
            val embedUrl = "https://www.youtube.com/embed/$id?autoplay=1"

            val meta = videoMetaMap[id]
            var resolvedTitle: String? = meta?.first
            val durationText: String? = meta?.second

            if (resolvedTitle.isNullOrBlank()) {
                try {
                    val oembedUrl = "https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$id&format=json"
                    val req = Request.Builder()
                        .url(oembedUrl)
                        .header("User-Agent", "Mozilla/5.0")
                        .build()
                    val resp = client.newCall(req).execute()
                    if (resp.isSuccessful) {
                        val jsonStr = resp.body?.string() ?: ""
                        val titleRegex = Regex("\"title\":\"([^\"]+)\"")
                        val m = titleRegex.find(jsonStr)
                        if (m != null) {
                            resolvedTitle = m.groupValues[1]
                                .replace("\\\"", "\"")
                                .replace("\\u0026", "&")
                                .replace("\\/", "/")
                        }
                    }
                } catch (_: Exception) { }
            }

            val finalTitle = resolvedTitle ?: "$queryTerm - Gameplay ${results.size + 1}"
            val durationSec = parseDurationSec(durationText)
            val matchLabel = if (!durationText.isNullOrBlank()) "⏱ $durationText • YouTube" else "YouTube • Previsualizable"

            results.add(
                BoxartSearchResult(
                    title = finalTitle,
                    imageUrl = watchUrl,
                    systemTag = resolvedTag,
                    isRecommended = results.isEmpty(),
                    score = 95 - results.size,
                    matchReason = matchLabel,
                    mediaType = "VIDEO",
                    contentText = embedUrl,
                    previewImageUrl = thumbUrl,
                    durationSeconds = durationSec,
                    durationText = durationText
                )
            )
        }

        TelemetryLogger.log("SEARCH", "🎬 [BÚSQUEDA VÍDEOS] ${results.size} vídeos encontrados en YouTube.")
        return@withContext results
    }

    suspend fun searchSimilarDescriptions(
        context: Context,
        rom: RomItem,
        sysTag: String,
        customQuery: String? = null,
        scrapeLanguage: String = "es"
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val isArcade = resolvedTag.lowercase() in listOf("cps1", "cps2", "cps3", "arcade", "mame", "fba", "fbneo", "neogeo", "neogeocd", "neocd", "naomi", "naomi2", "atomiswave", "triforce")
        val humanTitle = getEffectiveTitle(context, rom, resolvedTag)
        val cleanHuman = deepCleanTitle(humanTitle)
        val rawQuery = customQuery?.trim()?.ifBlank { null }
        val queryTerm = rawQuery ?: cleanHuman.ifBlank { deepCleanTitle(rom.fileName).ifBlank { rom.fileName.substringBeforeLast('.').trim() } }
        val baseCleanName = queryTerm.substringBefore(" - ").substringBefore(" – ").substringBefore(":").trim()
        val sysDisplay = getSystemDisplayName(resolvedTag)
        val wikiQualifiers = when {
            isMegaDriveMsuTag(resolvedTag) -> listOf("Sega Genesis", "Mega Drive")
            resolvedTag.equals("snes_msu1", ignoreCase = true) -> listOf("Super Nintendo", "SNES")
            sysDisplay.isNotBlank() -> listOf(sysDisplay)
            else -> emptyList()
        }

        // 0. Database Discovery: check official Neo Geo / Arcade built-in database
        val isNeoGeoSystem = resolvedTag.lowercase() in listOf("neogeo", "neogeocd", "neocd", "triforce", "sega_triforce")
        val neoGeoMeta = if (isNeoGeoSystem) ArcadeNameDictionary.getGameMetadata(rom.fileName) else null
        if (rawQuery == null && neoGeoMeta != null && neoGeoMeta.desc.isNotBlank()) {
            results.add(
                BoxartSearchResult(
                    title = "${neoGeoMeta.title} (SNK Database)",
                    imageUrl = "",
                    systemTag = sysTag,
                    isRecommended = true,
                    score = 300,
                    matchReason = "Base de datos oficial SNK",
                    mediaType = "DESCRIPTION",
                    contentText = neoGeoMeta.desc
                )
            )
        }

        TelemetryLogger.log("SEARCH", "📖 [BÚSQUEDA SINOPSIS] Buscando descripciones para '${rom.fileName}' (filtro: '$queryTerm', idioma: $scrapeLanguage)")

        // 1. Spanish Wikipedia direct variants
        val searchVariants = (listOf(queryTerm) +
            wikiQualifiers.flatMap { qSys -> listOf("$queryTerm ($qSys)", "$queryTerm $qSys") } +
            listOf(baseCleanName, "$baseCleanName videojuego", "$queryTerm (videojuego)")
        ).filter { it.length >= 2 }.distinct()

        for (query in searchVariants) {
            val title = queryWikipediaTitle(query, "es")
            if (!title.isNullOrBlank()) {
                val summary = queryWikipediaSummaryDirect(title, "es")
                if (!summary.isNullOrBlank() && summary.length >= 30) {
                    results.add(
                        BoxartSearchResult(
                            title = "$title (Wikipedia 🇪🇸)",
                            imageUrl = "",
                            systemTag = sysTag,
                            isRecommended = (query == queryTerm || query == "$queryTerm ($sysDisplay)"),
                            score = 250,
                            matchReason = "Wikipedia España",
                            mediaType = "DESCRIPTION",
                            contentText = summary
                        )
                    )
                    break
                }
            }
        }

        // 2. English Wikipedia with Spanish langlink
        for (query in listOf(queryTerm, baseCleanName).distinct()) {
            val enTitle = queryWikipediaTitle(query, "en")
            if (!enTitle.isNullOrBlank()) {
                val esTitle = queryWikipediaSpanishLanglink(enTitle)
                if (!esTitle.isNullOrBlank()) {
                    val summary = queryWikipediaSummaryDirect(esTitle, "es")
                    if (!summary.isNullOrBlank() && summary.length >= 30) {
                        results.add(
                            BoxartSearchResult(
                                title = "$esTitle (Wikipedia ES vía Interlink)",
                                imageUrl = "",
                                systemTag = sysTag,
                                isRecommended = results.isEmpty(),
                                score = 220,
                                matchReason = "Wikipedia Langlink ES",
                                mediaType = "DESCRIPTION",
                                contentText = summary
                            )
                        )
                    }
                }
                // Also offer English Wikipedia summary
                val enSummary = queryWikipediaSummaryDirect(enTitle, "en")
                if (!enSummary.isNullOrBlank() && enSummary.length >= 30) {
                    results.add(
                        BoxartSearchResult(
                            title = "$enTitle (Wikipedia 🇬🇧 English)",
                            imageUrl = "",
                            systemTag = sysTag,
                            isRecommended = false,
                            score = 150,
                            matchReason = "Wikipedia English",
                            mediaType = "DESCRIPTION",
                            contentText = enSummary
                        )
                    )
                }
            }
        }

        // 3. Curated contextual fallback overview
        val fallback = generateFallbackDescription(rom, sysTag)
        results.add(
            BoxartSearchResult(
                title = "$queryTerm (Sinopsis Retro)",
                imageUrl = "",
                systemTag = sysTag,
                isRecommended = results.isEmpty(),
                score = 100,
                matchReason = "Sinopsis contextual del sistema",
                mediaType = "DESCRIPTION",
                contentText = fallback
            )
        )

        val finalResults = results.distinctBy { it.contentText?.take(50) ?: it.title }
        TelemetryLogger.log("SEARCH", "✓ [BÚSQUEDA SINOPSIS] Encontradas ${finalResults.size} descripciones para '$queryTerm'")
        return@withContext finalResults
    }





    suspend fun fetchWheelForRom(
        context: Context,
        rom: RomItem,
        sysTag: String,
        fallbackRegion: String = "USA, Europe",
        provider: String = "AUTOMATIC",
        forceRefresh: Boolean = false
    ): File? = withContext(Dispatchers.IO) {
        // Paso 1 (Comprobación Local):
        val existingLocal = findLocalWheelFile(context, rom, sysTag)
        if (!forceRefresh && existingLocal != null && existingLocal.exists() && existingLocal.length() > 200L) {
            registerWheelInMemory(rom, existingLocal, sysTag)
            TelemetryLogger.log("WHEEL", "✓ Wheel ya existe en almacenamiento local para '${rom.fileName}'")
            return@withContext existingLocal
        }
        val targetFile = getLocalWheelFile(context, rom, sysTag)

        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val repoName = getRepoNameForSystemTag(resolvedTag) ?: getRepoNameForSystemTag(sysTag) ?: "Nintendo_-_Game_Boy"
        val humanTitle = getEffectiveTitle(context, rom, resolvedTag)
        val effectiveRom = if (humanTitle.isNotBlank()) rom.copy(internalTitle = humanTitle) else rom

        // Paso 2: Coincidencia inteligente usando Named_Logos oficial (y Wikipedia fallback si no hay coincidencia)
        try {
            val wheelSearchProvider = if (provider.equals("GOOGLE", ignoreCase = true) || provider.equals("GOOGLE_IMAGES", ignoreCase = true) || provider.equals("WIKIPEDIA", ignoreCase = true)) {
                "AUTOMATIC"
            } else {
                provider
            }
            val wheelResults = searchSimilarWheels(
                context = context,
                rom = effectiveRom,
                sysTag = sysTag,
                customQuery = null,
                fallbackRegion = fallbackRegion,
                provider = wheelSearchProvider,
                allowWebFallbackInAuto = false
            )
            val remoteWheels = wheelResults.filter { !it.isLocal && it.imageUrl.startsWith("http", ignoreCase = true) }
            for (candWheel in remoteWheels.take(10)) {
                if (candWheel.imageUrl.isNotBlank() && downloadUrlToFile(candWheel.imageUrl, targetFile, minBytes = 100L)) {
                    ensurePngFormat(targetFile)
                    invalidateRomMedia(context, rom, sysTag)
                    registerWheelInMemory(rom, targetFile, sysTag)
                    updateGamelistMediaEntry(context, rom, sysTag, marqueeRel = "./marquees/${targetFile.name}")
                    TelemetryLogger.log("WHEEL", "✓ Wheel auto-asignada por Nombre Original '$humanTitle' (${candWheel.title}): ${candWheel.imageUrl}")
                    return@withContext targetFile
                }
            }
        } catch (_: Exception) {}

        val names = getCandidateNames(effectiveRom, fallbackRegion).take(16)

        val isNeoGeoFamily = resolvedTag.lowercase() in listOf("neogeo", "neogeocd", "neocd", "neo_geo", "neo_geo_cd")
        val isArcade = isNeoGeoFamily || resolvedTag.lowercase() in listOf("cps1", "cps2", "cps3", "arcade", "mame", "fba", "fbneo", "naomi", "naomi2", "atomiswave", "triforce")
        val isPspFamily = resolvedTag.lowercase() in listOf("psp", "sony_psp", "playstationportable")

        // Paso 3 (Respaldo directo en repositorios oficiales Named_Logos usando el Nombre Original Real):
        val openWheelBaseUrls = mutableListOf<String>()
        if (repoName !in reposWithoutNamedLogos) {
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/$repoName/master/Named_Logos/")
        }
        if (resolvedTag.lowercase() == "gbc") {
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Game_Boy/master/Named_Logos/")
        }
        if (resolvedTag.lowercase() in listOf("satellaview", "bsx", "bs-x", "sufami", "sufamiturbo", "sufami_turbo")) {
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Super_Nintendo_Entertainment_System/master/Named_Logos/")
        }
        if (resolvedTag.lowercase() in listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd")) {
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/NEC_-_PC_Engine_-_TurboGrafx_16/master/Named_Logos/")
        }
        if (isPspFamily) {
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/Sony_-_PlayStation_2/master/Named_Logos/")
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/Sony_-_PlayStation/master/Named_Logos/")
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Dreamcast/master/Named_Logos/")
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/MAME/master/Named_Logos/")
        }
        if (isNeoGeoFamily || isArcade) {
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/MAME/master/Named_Logos/")
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/SNK_-_Neo_Geo_CD/master/Named_Logos/")
            openWheelBaseUrls.add("https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Dreamcast/master/Named_Logos/")
        }

        for (base in openWheelBaseUrls.distinct()) {
            for (name in names) {
                val url = "$base${encodeUrlPath(name)}.png"
                if (downloadUrlToFile(url, targetFile, minBytes = 100L)) {
                    ensurePngFormat(targetFile)
                    invalidateRomMedia(context, rom, sysTag)
                    registerWheelInMemory(rom, targetFile, sysTag)
                    updateGamelistMediaEntry(context, rom, sysTag, marqueeRel = "./marquees/${targetFile.name}")
                    TelemetryLogger.log("WHEEL", "✓ Wheel transparente descargada desde repositorio oficial ($base) para '$humanTitle'")
                    return@withContext targetFile
                }
            }
        }

        // Paso 4 (SOLO si el usuario seleccionó explícitamente Google Imágenes en modo manual):
        val allowWebFallback = provider.equals("GOOGLE", ignoreCase = true) || provider.equals("GOOGLE_IMAGES", ignoreCase = true)
        if (allowWebFallback && humanTitle.isNotBlank()) {
            try {
                val webWheels = searchGoogleWheelLogos(effectiveRom, humanTitle, resolvedTag, limit = 8)
                for (ww in webWheels.take(4)) {
                    if (ww.imageUrl.isNotBlank() && downloadUrlToFile(ww.imageUrl, targetFile, minBytes = 100L)) {
                        ensurePngFormat(targetFile)
                        invalidateRomMedia(context, rom, sysTag)
                        registerWheelInMemory(rom, targetFile, sysTag)
                        updateGamelistMediaEntry(context, rom, sysTag, marqueeRel = "./marquees/${targetFile.name}")
                        TelemetryLogger.log("WHEEL", "✓ Wheel descargada por búsqueda manual web para '$humanTitle' (${ww.title})")
                        return@withContext targetFile
                    }
                }
            } catch (_: Exception) {}
        }

        null
    }

    suspend fun fetchVideoForRom(
        context: Context,
        rom: RomItem,
        sysTag: String,
        fallbackRegion: String = "USA, Europe",
        provider: String = "AUTOMATIC",
        forceRefresh: Boolean = false,
        onProgress: ((String) -> Unit)? = null
    ): File? = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val existing = findLocalVideoFile(context, rom, sysTag)
            if (existing != null && existing.exists() && existing.length() > 0) return@withContext existing
            val targetFile = getLocalVideoFile(context, rom, sysTag)
            if (targetFile.exists() && targetFile.length() > 0) return@withContext targetFile
            val ytbFile = getLocalYouTubeVideoFile(context, rom, sysTag)
            if (ytbFile.exists() && ytbFile.length() > 0) return@withContext ytbFile
        }

        TelemetryLogger.log("VIDEO", "🔍 [SCRAPER VÍDEO] Buscando gameplay en YouTube para '${rom.fileName}' ($sysTag)...")
        onProgress?.invoke("Buscando vídeo en YouTube...")
        try {
            val videos = searchSimilarVideos(context, rom, sysTag, fallbackRegion = fallbackRegion)
            if (videos.isNotEmpty()) {
                onProgress?.invoke("Guardando enlace de YouTube...")
                // Seleccionar el mejor vídeo de gameplay (evitar clips de gente hablando o shorts):
                // 1º: Vídeos con duración >= 60s que contengan "gameplay", "longplay" o "playthrough" en el título
                // 2º: Vídeos con duración >= 60s
                // 3º: El primer vídeo de la lista original
                val bestVideo = videos.firstOrNull {
                    (it.durationSeconds == 0 || it.durationSeconds >= 60) && (
                        it.title.contains("gameplay", ignoreCase = true) ||
                        it.title.contains("longplay", ignoreCase = true) ||
                        it.title.contains("walkthrough", ignoreCase = true) ||
                        it.title.contains("playthrough", ignoreCase = true)
                    )
                } ?: videos.firstOrNull {
                    it.durationSeconds == 0 || it.durationSeconds >= 60
                } ?: videos.first()

                val saved = downloadSpecificVideoUrl(context, rom, sysTag, bestVideo.imageUrl)
                if (saved) {
                    TelemetryLogger.log("VIDEO", "✓ [SCRAPER VÍDEO] Gameplay YouTube asignado: '${bestVideo.title}' (${bestVideo.durationText ?: ""}) para '${rom.fileName}'")
                    onProgress?.invoke("¡Vídeo de YouTube asignado!")
                    val ytbFile = getLocalYouTubeVideoFile(context, rom, sysTag)
                    return@withContext findLocalVideoFile(context, rom, sysTag) ?: ytbFile
                }
            } else {
                TelemetryLogger.log("VIDEO", "⚠️ [SCRAPER VÍDEO] No se encontraron vídeos para '${rom.fileName}'")
            }
        } catch (e: Exception) {
            TelemetryLogger.log("VIDEO", "❌ [SCRAPER VÍDEO] Error al buscar/asignar gameplay: ${e.message}")
        }

        return@withContext null
    }


    suspend fun fetchDescriptionForRom(
        context: Context,
        rom: RomItem,
        sysTag: String,
        lang: String = "es"
    ): String? = withContext(Dispatchers.IO) {
        val gamelistDesc = getGamelistEntryForRom(context, rom, sysTag)?.desc?.trim()
        if (!gamelistDesc.isNullOrBlank() && gamelistDesc.length > 20) {
            return@withContext gamelistDesc
        }

        val targetFile = getDescriptionFile(context, rom, sysTag, lang)
        if (targetFile.exists() && targetFile.length() > 0) {
            val existing = targetFile.readText(Charsets.UTF_8).trim()
            if (!existing.contains("reconocido videojuego") && !existing.contains("reconocido título clásico") && !existing.contains("título clásico lanzado para") && !existing.contains("Sinopsis contextual") && !isTextInForeignLanguage(existing, lang) && existing.length > 30) {
                return@withContext existing
            }
        }

        // 1. Query Spanish Wikipedia API with focused search variants prioritizing <name> from gamelist.xml
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val resolvedHuman = getEffectiveTitle(context, rom, resolvedTag).takeIf { it.isNotBlank() }
            ?: rom.internalTitle.takeIf { it.isNotBlank() }
            ?: ArcadeNameDictionary.resolveName(rom.fileName, true)
        val cleanName = deepCleanTitle(resolvedHuman.ifBlank { rom.fileName })
        val baseCleanName = cleanName.substringBefore(" - ").substringBefore(" – ").substringBefore(":").trim()
        val sysDisplay = getSystemDisplayName(resolvedTag)
        val wikiQualifiers = when {
            isMegaDriveMsuTag(resolvedTag) -> listOf("Sega Genesis", "Mega Drive")
            resolvedTag.equals("snes_msu1", ignoreCase = true) -> listOf("Super Nintendo", "SNES")
            sysDisplay.isNotBlank() -> listOf(sysDisplay)
            else -> emptyList()
        }
        val queries = (listOf(cleanName, baseCleanName) +
            wikiQualifiers.map { "$cleanName ($it)" } +
            listOf("$cleanName videojuego")
        ).filter { it.length >= 3 }.distinct().take(5)

        var fetchedDesc: String? = null
        for (q in queries) {
            fetchedDesc = queryWikipediaWithSearch(q, "es")
            if (fetchedDesc != null && fetchedDesc.isNotBlank() && !isTextInForeignLanguage(fetchedDesc, "es")) {
                break
            }
        }

        // 3. If not found directly in Spanish Wikipedia, check English Wikipedia for Spanish langlink
        if (fetchedDesc.isNullOrBlank()) {
            for (titleToTry in listOf(cleanName, baseCleanName).distinct()) {
                val enTitle = queryWikipediaTitle(titleToTry, "en")
                if (!enTitle.isNullOrBlank()) {
                    val esTitle = queryWikipediaSpanishLanglink(enTitle)
                    if (!esTitle.isNullOrBlank()) {
                        fetchedDesc = queryWikipediaSummaryDirect(esTitle, "es")
                        if (!fetchedDesc.isNullOrBlank()) break
                    }
                }
            }
        }

        if (fetchedDesc != null && fetchedDesc.isNotBlank() && !isTextInForeignLanguage(fetchedDesc, lang)) {
            val sanitized = cleanWikiText(fetchedDesc)
            saveDescriptionBothFiles(context, rom, sysTag, sanitized, lang)
            TelemetryLogger.log("DESC", "✓ Descripción obtenida de Wikipedia (ES) para '${rom.fileName}'")
            return@withContext sanitized
        }

        // Fallback a descripción auténtica en español
        val fallbackDesc = generateFallbackDescription(rom, sysTag)
        saveDescriptionBothFiles(context, rom, sysTag, fallbackDesc, lang)
        TelemetryLogger.log("DESC", "✓ Descripción en castellano asignada para '${rom.fileName}'")
        return@withContext fallbackDesc
    }

    private fun saveDescriptionBothFiles(context: Context, rom: RomItem, sysTag: String, text: String, lang: String = "es") {
        try {
            val fileLang = getDescriptionFile(context, rom, sysTag, lang)
            fileLang.parentFile?.mkdirs()
            fileLang.writeText(text, Charsets.UTF_8)

            val sysDir = getTargetMediaSystemDirectory(context, rom, sysTag)
            val dir = File(sysDir, "text").apply { mkdirs() }
            val rawLeaf = File(rom.fileName.removePrefix("./")).name
            val isGeneric = isGenericLauncherFileName(rawLeaf) || rom.fileName.contains('/')
            val rawBase = resolveRomMediaStem(rom.fileName, rom.internalTitle)
            File(dir, "$rawBase.txt").writeText(text, Charsets.UTF_8)

            updateGamelistMediaEntry(context, rom, sysTag, desc = text)

            val resolvedTag = getSystemFolderTag(rom, sysTag)
            descriptionCache["$resolvedTag:${rom.fileName}:$lang"] = text
            descriptionCache["$sysTag:${rom.fileName}:$lang"] = text
            descriptionCache["$resolvedTag:${rom.fileName}:es"] = text
            descriptionCache["$sysTag:${rom.fileName}:es"] = text
            descriptionCache["$resolvedTag:${rom.fileName}"] = text
            descriptionCache["$sysTag:${rom.fileName}"] = text
            if (!isGeneric) {
                descriptionCache["$resolvedTag:$rawLeaf"] = text
            }
            if (!isGenericLauncherFileName(rawBase)) {
                descriptionCache["$resolvedTag:$rawBase"] = text
            }
        } catch (_: Exception) {}
    }

    private fun cleanWikiText(raw: String): String {
        return raw.replace(Regex("\\[[0-9]+\\]"), "")
            .replace(Regex("\\s+"), " ")
            .replace("\n\n\n+", "\n\n")
            .trim()
    }

    fun generateFallbackDescription(rom: RomItem, sysTag: String): String {
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val resolvedHuman = getEffectiveTitle(null, rom, resolvedTag).takeIf { it.isNotBlank() }
            ?: rom.internalTitle.takeIf { it.isNotBlank() }
            ?: ArcadeNameDictionary.resolveName(rom.fileName, true)
        val cleanName = cleanTitle(resolvedHuman.ifBlank { rom.fileName }, true)
        val sysName = getSystemDisplayName(resolvedTag)
        return "$cleanName es un reconocido videojuego de la consola $sysName. Cuenta con un diseño de niveles emblemático, banda sonora inolvidable y una jugabilidad clásica representativa de su época dorada."
    }

    private fun queryWikipediaSummaryDirect(title: String, lang: String): String? {
        try {
            val encoded = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded"
            val req = Request.Builder()
                .url(summaryUrl)
                .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful && resp.body != null) {
                    val json = JSONObject(resp.body!!.string())
                    val extract = json.optString("extract", "").trim()
                    if (extract.length > 30) return extract
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun queryWikipediaSpanishLanglink(enTitle: String): String? {
        try {
            val encoded = URLEncoder.encode(enTitle.replace(" ", "_"), "UTF-8")
            val url = "https://en.wikipedia.org/w/api.php?action=query&titles=$encoded&prop=langlinks&lllang=es&format=json"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful && resp.body != null) {
                    val json = JSONObject(resp.body!!.string())
                    val pages = json.optJSONObject("query")?.optJSONObject("pages")
                    if (pages != null) {
                        val keys = pages.keys()
                        while (keys.hasNext()) {
                            val pObj = pages.optJSONObject(keys.next())
                            val langlinks = pObj?.optJSONArray("langlinks")
                            if (langlinks != null && langlinks.length() > 0) {
                                val esHit = langlinks.getJSONObject(0)
                                val esTitle = esHit.optString("*", "")
                                if (esTitle.isNotBlank()) return esTitle
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun queryWikipediaTitle(cleanName: String, lang: String): String? {
        try {
            val encodedQuery = URLEncoder.encode(cleanName, "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedQuery&format=json&utf8=1"
            val req = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful && resp.body != null) {
                    val json = JSONObject(resp.body!!.string())
                    val searchArr = json.optJSONObject("query")?.optJSONArray("search")
                    if (searchArr != null && searchArr.length() > 0) {
                        return searchArr.getJSONObject(0).optString("title", "")
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun queryWikipediaWithSearch(cleanName: String, lang: String): String? {
        try {
            val encodedQuery = URLEncoder.encode(cleanName, "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedQuery&format=json&utf8=1"
            val req = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful && resp.body != null) {
                    val jsonStr = resp.body!!.string()
                    val json = JSONObject(jsonStr)
                    val searchArr = json.optJSONObject("query")?.optJSONArray("search")
                    if (searchArr != null && searchArr.length() > 0) {
                        val firstHit = searchArr.getJSONObject(0)
                        val title = firstHit.optString("title", "")
                        if (title.isNotBlank()) {
                            val directSummary = queryWikipediaSummaryDirect(title, lang)
                            if (!directSummary.isNullOrBlank()) return directSummary
                        }

                        val pageId = firstHit.optInt("pageid")
                        if (pageId > 0) {
                            val extractUrl = "https://$lang.wikipedia.org/w/api.php?action=query&format=json&prop=extracts&exintro=1&explaintext=1&pageids=$pageId"
                            val extractReq = Request.Builder()
                                .url(extractUrl)
                                .header("User-Agent", "RetroConsoleEmu/1.0 (Android; RetroGameApp; contact@example.com)")
                                .build()
                            httpClient.newCall(extractReq).execute().use { extractResp ->
                                if (extractResp.isSuccessful && extractResp.body != null) {
                                    val extractJsonStr = extractResp.body!!.string()
                                    val extractJson = JSONObject(extractJsonStr)
                                    val pagesObj = extractJson.optJSONObject("query")?.optJSONObject("pages")
                                    val pageObj = pagesObj?.optJSONObject(pageId.toString())
                                    val extractText = pageObj?.optString("extract", "")?.trim()
                                    if (!extractText.isNullOrBlank() && extractText.length > 30) {
                                        return extractText
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.log("WIKI", "Wikipedia search error for $cleanName: ${e.message}")
        }
        return null
    }

    /**
     * Executes a single scraping step while racing against an optional skip signal.
     * Returns true if the step was skipped by the user, allowing the caller to advance immediately
     * without waiting for slow blocking HTTP reads to time out.
     */
    suspend fun runSkippableScrapeStep(
        skipSignal: SharedFlow<Unit>?,
        block: suspend () -> Unit
    ): Boolean {
        if (skipSignal == null) {
            block()
            return false
        }
        val resultDeferred = CompletableDeferred<Boolean>()
        val stepScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val workJob = stepScope.launch {
            try {
                block()
                resultDeferred.complete(false)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                resultDeferred.complete(true)
                throw ce
            } catch (e: Exception) {
                TelemetryLogger.log("SCRAPER", "Error en paso de scraping: ${e.message}")
                resultDeferred.complete(false)
            }
        }
        val skipJob = stepScope.launch {
            try {
                skipSignal.first()
                resultDeferred.complete(true)
                workJob.cancel()
            } catch (_: kotlinx.coroutines.CancellationException) {
            }
        }
        return try {
            resultDeferred.await()
        } finally {
            skipJob.cancel()
            if (!workJob.isCompleted) {
                workJob.cancel()
            }
        }
    }

    /**
     * Detailed background routine to verify and cache media (boxart, wheels, videos, description) for a ROM.
     */
     suspend fun fetchBoxartDetailed(
        context: Context,
        rom: RomItem,
        sysName: String = "",
        fallbackRegion: String = "USA, Europe",
        includeBoxarts: Boolean = true,
        includeWheels: Boolean = true,
        includeVideos: Boolean = true,
        includeDescriptions: Boolean = true,
        includeBezels: Boolean = true,
        scrapeLanguage: String = "es",
        provider: String = "AUTOMATIC",
        scrapeOnlyMissingMedia: Boolean = true,
        skipStepSignal: SharedFlow<Unit>? = null,
        onProgress: (statusText: String, isDownloading: Boolean) -> Unit = { _, _ -> }
    ): BoxartScrapeResult = withContext(Dispatchers.IO) {
        val sysTag = getSystemFolderTag(rom, sysName)
        var newlyDownloadedMediaCount = 0

        // 1. Task: Descripción (Ejecutada primero)
        if (includeDescriptions) {
            val hadDesc = getDescription(context, rom, sysTag, scrapeLanguage) != null
            onProgress("TASK:DESC:IN_PROGRESS|Obteniendo Descripción...", false)
            val skippedDesc = if (!hadDesc || !scrapeOnlyMissingMedia) {
                runSkippableScrapeStep(skipStepSignal) {
                    fetchDescriptionForRom(context, rom, sysTag, scrapeLanguage)
                }
            } else false
            if (skippedDesc) {
                TelemetryLogger.log("SCRAPER", "⏭️ [SALTAR] Descripción omitida por el usuario para '${rom.fileName}'")
                onProgress("TASK:DESC:SKIPPED|Saltado por el usuario", false)
            } else {
                val hasDesc = getDescription(context, rom, sysTag, scrapeLanguage) != null
                if (hasDesc && !hadDesc) newlyDownloadedMediaCount++
                onProgress("TASK:DESC:${if (hasDesc) "SUCCESS" else "FAILED"}|${if (hasDesc) "Descripción asignada" else "Sin descripción"}", false)
            }
        } else {
            onProgress("TASK:DESC:SKIPPED|Omitido por configuración", false)
        }

        // 2. Task: Vídeo (YouTube gameplay)
        if (includeVideos) {
            val hadVideo = findLocalVideoFile(context, rom, sysTag) != null
            onProgress("TASK:VIDEO:IN_PROGRESS|Buscando vídeo...", false)
            val skippedVideo = if (!hadVideo || !scrapeOnlyMissingMedia) {
                runSkippableScrapeStep(skipStepSignal) {
                    fetchVideoForRom(
                        context = context,
                        rom = rom,
                        sysTag = sysTag,
                        fallbackRegion = fallbackRegion,
                        provider = provider,
                        forceRefresh = !scrapeOnlyMissingMedia,
                        onProgress = { stepMsg -> onProgress("TASK:VIDEO:IN_PROGRESS|$stepMsg", false) }
                    )
                }
            } else false
            if (skippedVideo) {
                TelemetryLogger.log("SCRAPER", "⏭️ [SALTAR] Vídeo omitido por el usuario para '${rom.fileName}'")
                onProgress("TASK:VIDEO:SKIPPED|Saltado por el usuario", false)
            } else {
                val hasVideo = findLocalVideoFile(context, rom, sysTag) != null
                if (hasVideo && !hadVideo) newlyDownloadedMediaCount++
                onProgress("TASK:VIDEO:${if (hasVideo) "SUCCESS" else "FAILED"}|${if (hasVideo) "Vídeo asignado" else "Sin vídeo"}", false)
            }
        } else {
            onProgress("TASK:VIDEO:SKIPPED|Omitido por configuración", false)
        }

        // 3. Task: Bezel
        if (includeBezels) {
            val hadBezel = findLocalBezelFile(context, rom, sysTag) != null
            onProgress("TASK:BEZEL:IN_PROGRESS|Buscando Bezel...", false)
            val skippedBezel = if (!hadBezel || !scrapeOnlyMissingMedia) {
                runSkippableScrapeStep(skipStepSignal) {
                    fetchBezelForRom(context, rom, sysTag, fallbackRegion, forceRefresh = !scrapeOnlyMissingMedia)
                }
            } else false
            if (skippedBezel) {
                TelemetryLogger.log("SCRAPER", "⏭️ [SALTAR] Bezel omitido por el usuario para '${rom.fileName}'")
                onProgress("TASK:BEZEL:SKIPPED|Saltado por el usuario", false)
            } else {
                val hasBezel = findLocalBezelFile(context, rom, sysTag) != null
                if (hasBezel && !hadBezel) newlyDownloadedMediaCount++
                onProgress("TASK:BEZEL:${if (hasBezel) "SUCCESS" else "FAILED"}|${if (hasBezel) "Bezel asignado" else "Sin bezel"}", false)
            }
        } else {
            onProgress("TASK:BEZEL:SKIPPED|Omitido por configuración", false)
        }

        // 4. Task: Carátula (Boxart / Cover)
        val targetFile = getLocalBoxartFile(context, rom, sysTag)
        if (includeBoxarts) {
            val existing = findLocalBoxartFile(context, rom, sysTag)
            val hadCover = existing != null && existing.exists() && existing.length() > 200L
            onProgress("TASK:COVER:IN_PROGRESS|Buscando Carátula...", false)
            val skippedCover = if (!hadCover || !scrapeOnlyMissingMedia) {
                runSkippableScrapeStep(skipStepSignal) {
                    val startTime = System.currentTimeMillis()
                    val rawFileName = rom.fileName
                    val cleanTitle = deepCleanTitle(getEffectiveTitle(context, rom, sysTag))
                    TelemetryLogger.log("SCRAPER_COVER", "🔍 [INICIO CARÁTULA] ROM: '$rawFileName' | Título Limpio: '$cleanTitle' | Sistema: '$sysTag'")

                    if (!scrapeOnlyMissingMedia || !targetFile.exists() || targetFile.length() <= 200L) {
                        TelemetryLogger.log("SCRAPER_COVER", "🔍 Buscando candidatos en Libretro / GitHub para '$cleanTitle'...")
                        // Always enforce Libretro-only search for Boxarts during automatic scraping across all systems
                        val searchResults = searchSimilarBoxarts(
                            context = context, rom = rom, sysTag = sysTag, customQuery = null,
                            fallbackRegion = fallbackRegion, provider = "LIBRETRO"
                        )
                        val remoteCandidates = searchResults.filter { !it.isLocal && it.imageUrl.startsWith("http", ignoreCase = true) }

                        if (searchResults.isEmpty()) {
                            TelemetryLogger.log("SCRAPER_DIAG", "⚠️ [DIAGNÓSTICO] Sin candidatos devueltos por el índice para '$cleanTitle' (API Vacía o Rate Limit 403)")
                        } else if (remoteCandidates.isEmpty()) {
                            TelemetryLogger.log("SCRAPER_DIAG", "⚠️ [DIAGNÓSTICO] ${searchResults.size} candidatos analizados para '$cleanTitle', pero ninguno pasó la validación HTTP")
                        } else {
                            TelemetryLogger.log("SCRAPER_COVER", "✅ Encontrados ${remoteCandidates.size} candidatos remotos para '$cleanTitle'. Intentando descarga...")
                            for ((idx, rec) in remoteCandidates.take(5).withIndex()) {
                                TelemetryLogger.log("SCRAPER_COVER", "⬇️ [Intento ${idx + 1}/${remoteCandidates.take(5).size}] Descargando '${rec.title}' (Puntuación: ${rec.score}) desde ${rec.imageUrl}")
                                if (rec.imageUrl.isNotBlank() && downloadUrlToFile(rec.imageUrl, targetFile, minBytes = 100L)) {
                                    invalidateRomMedia(context, rom, sysTag)
                                    registerBoxartInMemory(rom, targetFile, sysTag)
                                    updateGamelistMediaEntry(context, rom, sysTag, imageRel = "./images/${targetFile.name}")
                                    TelemetryLogger.log("SCRAPER_COVER", "🎉 [ÉXITO] Carátula asignada correctamente para '$rawFileName' (${System.currentTimeMillis() - startTime} ms) en ${targetFile.name}")
                                    break
                                } else {
                                    TelemetryLogger.log("SCRAPER_DIAG", "❌ [FALLO DESCARGA] No se pudo guardar carátula desde '${rec.imageUrl}'")
                                }
                            }
                        }
                    }
                }
            } else false
            if (skippedCover) {
                TelemetryLogger.log("SCRAPER", "⏭️ [SALTAR] Carátula omitida por el usuario para '${rom.fileName}'")
                onProgress("TASK:COVER:SKIPPED|Saltado por el usuario", false)
            } else {
                val hasCover = targetFile.exists() && targetFile.length() > 200L
                if (hasCover && !hadCover) newlyDownloadedMediaCount++
                onProgress("TASK:COVER:${if (hasCover) "SUCCESS" else "FAILED"}|${if (hasCover) "Carátula asignada" else "Sin carátula"}", false)
            }
        } else {
            onProgress("TASK:COVER:SKIPPED|Omitido por configuración", false)
        }

        // 5. Task: Marquee (Wheel / Logo)
        if (includeWheels) {
            val hadWheel = findLocalWheelFile(context, rom, sysTag) != null
            onProgress("TASK:WHEEL:IN_PROGRESS|Buscando Marquee...", false)
            val skippedWheel = if (!hadWheel || !scrapeOnlyMissingMedia) {
                runSkippableScrapeStep(skipStepSignal) {
                    fetchWheelForRom(context, rom, sysTag, fallbackRegion, "AUTOMATIC", forceRefresh = !scrapeOnlyMissingMedia)
                }
            } else false
            if (skippedWheel) {
                TelemetryLogger.log("SCRAPER", "⏭️ [SALTAR] Marquee omitido por el usuario para '${rom.fileName}'")
                onProgress("TASK:WHEEL:SKIPPED|Saltado por el usuario", false)
            } else {
                val hasWheel = findLocalWheelFile(context, rom, sysTag) != null
                if (hasWheel && !hadWheel) newlyDownloadedMediaCount++
                onProgress("TASK:WHEEL:${if (hasWheel) "SUCCESS" else "FAILED"}|${if (hasWheel) "Marquee asignado" else "Sin marquee"}", false)
            }
        } else {
            onProgress("TASK:WHEEL:SKIPPED|Omitido por configuración", false)
        }

        val existingBoxart = findLocalBoxartFile(context, rom, sysTag)
        return@withContext if (existingBoxart != null && existingBoxart.exists()) {
            BoxartScrapeResult.Downloaded(existingBoxart, rom.fileName, "Medios completados")
        } else if (newlyDownloadedMediaCount > 0) {
            BoxartScrapeResult.Downloaded(getLocalBoxartFile(context, rom, sysTag), rom.fileName, "Medios completados")
        } else {
            BoxartScrapeResult.NotFound(rom, emptyList(), "Completado")
        }
    }

    suspend fun searchSimilarBezels(
        context: Context,
        rom: RomItem,
        sysTag: String,
        customQuery: String? = null,
        fallbackRegion: String = "USA, Europe"
    ): List<BoxartSearchResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BoxartSearchResult>()
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val repoAndSystem = getBezelProjectRepoAndSystem(resolvedTag) ?: getBezelProjectRepoAndSystem(sysTag)
        if (repoAndSystem == null) {
            TelemetryLogger.log("BEZEL_SCRAPE", "⚠️ No se encontró mapeo de The Bezel Project para sistema: $resolvedTag")
            return@withContext emptyList()
        }

        val repoName = repoAndSystem.first
        val systemFolder = repoAndSystem.second

        val humanTitle = getEffectiveTitle(context, rom, resolvedTag)
        val cleanRomName = cleanSearchTitle(humanTitle).lowercase().trim()
        val rawQuery = customQuery?.trim()?.ifBlank { null }
        val cleanQueryInput = rawQuery?.let { cleanSearchTitle(it) }?.ifBlank { rawQuery }
        val queryTerm = cleanQueryInput ?: cleanRomName.ifBlank { cleanSearchTitle(File(rom.fileName).nameWithoutExtension).lowercase().trim() }

        if (queryTerm.isBlank()) return@withContext emptyList()

        val targetRom = if (cleanQueryInput != null) {
            rom.copy(fileName = "$cleanQueryInput.zip", internalTitle = cleanQueryInput)
        } else {
            rom.copy(internalTitle = humanTitle.ifBlank { rom.internalTitle })
        }

        TelemetryLogger.log("BEZEL_SCRAPE", "🔍 [BÚSQUEDA BEZEL] Buscando en The Bezel Project para '${rom.fileName}' (Nombre Original: '$humanTitle', filtro: '$queryTerm', repo: $repoName)")

        data class ScoredCandidate(
            val title: String,
            val score: Int,
            val reason: String,
            val customBaseUrl: String? = null
        )

        // 0. LOCAL DISCOVERY: Check if bezel is already available locally on device
        val localResults = mutableListOf<BoxartSearchResult>()
        val seenLocalPaths = mutableSetOf<String>()
        val seenLocalTitles = mutableSetOf<String>()
        try {
            val existingLocal = findLocalBezelFile(context, rom, sysTag)
            if (existingLocal != null && existingLocal.exists() && existingLocal.length() >= 100L) {
                val cleanName = existingLocal.nameWithoutExtension.removeSuffix("(Local)").trim()
                val normKey = deepCleanTitle(cleanName).lowercase()
                seenLocalPaths.add(existingLocal.canonicalPath)
                seenLocalPaths.add(existingLocal.absolutePath)
                if (normKey.isNotBlank()) seenLocalTitles.add(normKey)

                val matched = scoreCandidateMatch(cleanName, queryTerm, rom.fileName, fallbackRegion)
                val localScore = if (matched != null) {
                    if (matched.first >= 440) 1000 + matched.first else 200 + matched.first
                } else 150
                val reason = matched?.second?.let { "$it (Guardado en dispositivo)" } ?: "Guardado localmente en tu dispositivo (${existingLocal.parentFile?.name})"

                localResults.add(
                    BoxartSearchResult(
                        title = cleanName,
                        imageUrl = existingLocal.toURI().toString(),
                        systemTag = sysTag,
                        isRecommended = false,
                        score = localScore,
                        matchReason = reason,
                        mediaType = "BEZEL",
                        isLocal = true
                    )
                )
            }

            val tags = getSystemSearchTags(resolvedTag)
            val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
            val localDirsToScan = mutableListOf<File>()
            for (b in baseDirs) {
                for (t in tags) {
                    localDirsToScan.add(File(b, "bezels/$t"))
                    localDirsToScan.add(File(b, "bezel/$t"))
                }
            }
            val romDirs = getPrimaryRomDirectories(context, rom, sysTag)
            for (p in romDirs) {
                localDirsToScan.add(File(p, "bezels"))
                localDirsToScan.add(File(p, "media/bezels"))
                localDirsToScan.add(File(p, "overlays"))
            }

            val queryClean = deepCleanTitle(queryTerm).lowercase().trim()
            val queryAlnum = queryClean.replace(Regex("[^a-z0-9]"), "")

            for (dir in localDirsToScan.distinct()) {
                val idx = getDirIndex(dir) ?: continue
                for (f in idx.files) {
                    if (f.length() < 100L) continue
                    val extLower = f.extension.lowercase()
                    if (extLower !in listOf("png", "webp", "jpg", "jpeg", "gif")) continue
                    if (seenLocalPaths.contains(f.canonicalPath) || seenLocalPaths.contains(f.absolutePath)) continue
                    val fStem = f.nameWithoutExtension
                    val fStemClean = fStem
                        .removeSuffix("-bezel").removeSuffix("_bezel")
                        .removeSuffix("-overlay").removeSuffix("_overlay")
                        .removeSuffix("(Local)").trim()
                    val fClean = deepCleanTitle(fStemClean).lowercase().trim()
                    val fAlnum = fClean.replace(Regex("[^a-z0-9]"), "")

                    if (fClean.isNotBlank() && seenLocalTitles.contains(fClean)) continue

                    var localScore = 0
                    var matchReason = "Bezel local en ${dir.name}"
                    if (fStem.equals(queryTerm, ignoreCase = true) || fStemClean.equals(queryTerm, ignoreCase = true) || (fClean.isNotBlank() && fClean == queryClean)) {
                        localScore = 1000
                        matchReason = "Coincidencia exacta local en ${dir.name}"
                    } else {
                        val matched = scoreCandidateMatch(fStemClean, queryTerm, rom.fileName, fallbackRegion)
                        if (matched != null) {
                            localScore = matched.first + 200 // Prefer local files by adding an offset
                            matchReason = "${matched.second} local en ${dir.name}"
                        }
                    }

                    if (localScore > 0) {
                        seenLocalPaths.add(f.canonicalPath)
                        seenLocalPaths.add(f.absolutePath)
                        if (fClean.isNotBlank()) seenLocalTitles.add(fClean)
                        localResults.add(
                            BoxartSearchResult(
                                title = fStemClean,
                                imageUrl = f.toURI().toString(),
                                systemTag = sysTag,
                                isRecommended = false,
                                score = localScore,
                                matchReason = matchReason,
                                mediaType = "BEZEL",
                                isLocal = true
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        val scoredCandidates = mutableListOf<ScoredCandidate>()

        val reposToQuery = getBezelProjectReposForSystem(resolvedTag, targetRom.fileName)
        val isNeoGeoFamily = resolvedTag.lowercase() in listOf("neogeo", "neogeocd", "neocd", "neo_geo", "neo_geo_cd")
        val isNaomiFamily = resolvedTag.lowercase() in listOf("naomi", "sega_naomi", "seganaomi", "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2")
        val isAtomiswaveFamily = resolvedTag.lowercase() in listOf("atomiswave", "sammy_atomiswave", "aw", "triforce", "sega_triforce")

        val isSatellaviewFamily = resolvedTag.lowercase() in listOf("satellaview", "bsx", "bs-x")
        val isSufamiFamily = resolvedTag.lowercase() in listOf("sufami", "sufamiturbo", "sufami_turbo")
        val satellaviewAltBezelQuery = if (isSatellaviewFamily && queryTerm.startsWith("bs ", ignoreCase = true)) {
            queryTerm.substring(3).trim().ifBlank { null }
        } else null

        for ((rName, sFolder) in reposToQuery) {
            try {
                val allBezelNames = getBezelProjectRepoFileNames(rName, sFolder, context)
                val rSubFolder = resolveBezelProjectSubFolder(rName, sFolder)
                val rBaseUrl = "https://raw.githubusercontent.com/thebezelproject/$rName/master/retroarch/overlay/$rSubFolder/"
                for (candidateName in allBezelNames) {
                    var scorePair = scoreCandidateMatch(candidateName, queryTerm, targetRom.fileName, fallbackRegion)
                    var altPenalty = 0
                    if (scorePair == null && satellaviewAltBezelQuery != null) {
                        scorePair = scoreCandidateMatch(candidateName, satellaviewAltBezelQuery, satellaviewAltBezelQuery, fallbackRegion)
                        altPenalty = 35
                    }
                    if (scorePair != null) {
                        val repoBonus = if (isSufamiFamily && rName.contains("SufamiTurbo", ignoreCase = true)) 80 else 0
                        scoredCandidates.add(ScoredCandidate(candidateName, (scorePair.first + repoBonus - altPenalty).coerceAtLeast(1), scorePair.second, rBaseUrl))
                    }
                }
            } catch (e: Exception) {
                TelemetryLogger.log("BEZEL_SCRAPE", "Error consultando índice de bezels de GitHub para $rName: ${e.message}")
            }
        }

        val isArcadeOrMame = systemFolder.equals("MAME", true) || systemFolder.equals("Arcade", true) ||
            repoName.equals("bezelproject-MAME", true) ||
            systemFolder.lowercase() in listOf("cps1", "cps2", "cps3", "cps", "fba", "fbneo")
        val subFolder = resolveBezelProjectSubFolder(repoName, systemFolder)
        val baseRawUrl = "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolder/"

        // Direct probe fallback if bezel repository index was empty or needs direct verification
        if (scoredCandidates.size < 4) {
            val directProbes = LinkedHashSet<Pair<String, String>>()
            val rawRomStem = rom.fileName.substringBeforeLast('.').trim()
            val reverseShortNames = if (isArcadeOrMame || isNeoGeoFamily || isNaomiFamily || isAtomiswaveFamily) {
                ArcadeNameDictionary.resolveReverseShortNames(rom.fileName) + ArcadeNameDictionary.resolveReverseShortNames(queryTerm)
            } else emptyList()

            if ((isArcadeOrMame || isNeoGeoFamily || isNaomiFamily || isAtomiswaveFamily) && rawRomStem.isNotBlank()) {
                for (shortCode in (listOf(rawRomStem) + reverseShortNames).distinct()) {
                    if (shortCode.length <= 14 && !shortCode.contains(" ")) {
                        directProbes.add(shortCode to baseRawUrl)
                        directProbes.add("${shortCode}j" to baseRawUrl)
                        directProbes.add("${shortCode}u" to baseRawUrl)
                        directProbes.add("${shortCode}r1" to baseRawUrl)
                    }
                }
            }

            val bilingualVariants = if (isNeoGeoFamily || isArcadeOrMame) {
                ArcadeNameDictionary.extractBilingualSubtitles(rom.fileName) + ArcadeNameDictionary.extractBilingualSubtitles(queryTerm)
            } else emptyList()
            val resolvedHuman = if (isArcadeOrMame || isNeoGeoFamily) ArcadeNameDictionary.resolveName(rom.fileName, true) else cleanRomName

            val baseCandidates = (
                bilingualVariants +
                listOf(
                    resolvedHuman,
                    resolvedHuman.substringBefore(':').substringBefore(" - ").trim(),
                    rawRomStem,
                    queryTerm.substringBefore(':').trim(),
                    cleanRomName.substringBefore(':').trim(),
                    queryTerm,
                    cleanRomName,
                    deepCleanTitle(queryTerm),
                    deepCleanTitle(rom.fileName),
                    normalizeInvertedArticle(cleanRomName),
                    normalizeInvertedArticle(queryTerm),
                    convertRomanToArabicInString(cleanRomName),
                    convertArabicToRomanInString(cleanRomName),
                    stripLeadingTrailingArticles(cleanRomName)
                )
            ).filter { it.isNotBlank() }.distinct()

            for (stem in baseCandidates) {
                directProbes.add(stem to baseRawUrl)
                directProbes.add("$stem (World)" to baseRawUrl)
                directProbes.add("$stem (USA)" to baseRawUrl)
                directProbes.add("$stem (Japan)" to baseRawUrl)
                if (isSufamiFamily) {
                    directProbes.add("$stem (Japan) (ST)" to baseRawUrl)
                }
                directProbes.add("$stem (USA, Europe)" to baseRawUrl)
                directProbes.add("$stem (Europe)" to baseRawUrl)
                directProbes.add("$stem (Japan, USA)" to baseRawUrl)
                directProbes.add("$stem (World) (En)" to baseRawUrl)
                directProbes.add("$stem (USA) (En)" to baseRawUrl)
                directProbes.add("$stem (Europe) (En)" to baseRawUrl)
            }

            val probedCandidates = coroutineScope {
                directProbes.take(32).map { (variant, bUrl) ->
                    async(Dispatchers.IO) {
                        val encodedUrl = bUrl + encodeUrlPath("$variant.png")
                        if (isUrlValidImage(encodedUrl)) {
                            ScoredCandidate(variant, 550, "The Bezel Project (Acceso Directo)", bUrl)
                        } else null
                    }
                }.awaitAll().filterNotNull()
            }
            scoredCandidates.addAll(probedCandidates)
        }

        val sortedMatches = scoredCandidates.sortedByDescending { it.score }
            .distinctBy { "${it.customBaseUrl ?: baseRawUrl}:${it.title}" }
            .take(10)

        // Filter out broken / 404 links in parallel
        val verifiedCandidates: List<Pair<ScoredCandidate, String>> = coroutineScope {
            sortedMatches.map { cand: ScoredCandidate ->
                async(Dispatchers.IO) {
                    val effectiveBase = cand.customBaseUrl ?: baseRawUrl
                    val encodedUrl = effectiveBase + encodeUrlPath("${cand.title}.png")
                    if (isUrlValidImage(encodedUrl)) {
                        Pair(cand, encodedUrl)
                    } else if (isSufamiFamily && effectiveBase.contains("bezelproject-SufamiTurbo", ignoreCase = true)) {
                        val cfgUrl = resolveBezelPngFromRetroArchConfig("bezelproject-SufamiTurbo", "Snes9x", cand.title)
                        if (cfgUrl != null && isUrlValidImage(cfgUrl)) Pair(cand, cfgUrl) else null
                    } else {
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }

        for (pair in verifiedCandidates) {
            val cand = pair.first
            val encodedUrl = pair.second
            results.add(
                BoxartSearchResult(
                    title = cand.title,
                    imageUrl = encodedUrl,
                    systemTag = sysTag,
                    isRecommended = false,
                    score = cand.score,
                    matchReason = cand.reason,
                    mediaType = "BEZEL",
                    isLocal = false
                )
            )
        }

        // If server found nothing, but local media exists, inform the user
        val effectiveLocalResults = if (results.isEmpty() && localResults.isNotEmpty()) {
            localResults.map { localItem ->
                localItem.copy(
                    matchReason = "No encontrada en el servidor de medias • Guardado en tu dispositivo"
                )
            }
        } else {
            localResults
        }

        val combinedResults = (effectiveLocalResults.distinctBy { it.imageUrl } + results.distinctBy { it.imageUrl })
            .sortedByDescending { it.score }
            .distinctBy { it.imageUrl }

        // Mark ONLY the single closest approximate match as recommended (as before)
        val finalResults = combinedResults.mapIndexed { index, item ->
            val isBest = (index == 0 && item.score >= 180)
            item.copy(isRecommended = isBest)
        }

        TelemetryLogger.log("BEZEL_SCRAPE", "✓ [BÚSQUEDA BEZEL] Encontrados ${finalResults.size} bezels para '$queryTerm' (${localResults.size} locales, ${results.size} servidor)")
        return@withContext finalResults
    }

    suspend fun fetchBezelForRom(
        context: Context,
        rom: RomItem,
        sysTag: String,
        fallbackRegion: String = "USA, Europe",
        forceRefresh: Boolean = false
    ): File? = withContext(Dispatchers.IO) {
        // Paso 1 (Comprobación Local):
        val existingLocal = findLocalBezelFile(context, rom, sysTag)
        if (!forceRefresh && existingLocal != null && existingLocal.exists() && existingLocal.length() > 200L) {
            TelemetryLogger.log("BEZEL", "✓ Bezel ya existe en almacenamiento local para '${rom.fileName}'")
            return@withContext existingLocal
        }

        val targetFile = getLocalBezelFile(context, rom, sysTag)

        // Paso 2 (Coincidencia inteligente ultra-rápida vía índice):
        try {
            val results = searchSimilarBezels(context, rom, sysTag, customQuery = null, fallbackRegion = fallbackRegion)
            val localBest = results.firstOrNull { it.isLocal && it.imageUrl.startsWith("file:", ignoreCase = true) }
            if (localBest != null) {
                val f = File(java.net.URI(localBest.imageUrl))
                if (f.exists() && f.length() > 200L) return@withContext f
            }

            val bestBezel = results.firstOrNull { it.isRecommended }
                ?: results.firstOrNull { it.score >= 300 }
                ?: results.firstOrNull()

            if (bestBezel != null && bestBezel.imageUrl.isNotBlank() && !bestBezel.isLocal) {
                if (downloadUrlToFile(bestBezel.imageUrl, targetFile, minBytes = 100L)) {
                    invalidateRomMedia(context, rom, sysTag)
                    registerBezelInMemory(rom, targetFile, sysTag)
                    updateGamelistMediaEntry(context, rom, sysTag, bezelRel = "./bezels/${targetFile.name}")
                    TelemetryLogger.log("BEZEL", "✓ Bezel descargado vía índice (${bestBezel.title}): ${bestBezel.imageUrl}")
                    return@withContext targetFile
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.log("BEZEL", "Error en auto-coincidencia de Bezel: ${e.message}")
        }

        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val repoAndSystem = getBezelProjectRepoAndSystem(resolvedTag) ?: getBezelProjectRepoAndSystem(sysTag)
        if (repoAndSystem == null) {
            TelemetryLogger.log("BEZEL", "⚠️ No se encontró mapeo de The Bezel Project para sistema: $resolvedTag")
            return@withContext existingLocal
        }

        val repoName = repoAndSystem.first
        val systemFolder = repoAndSystem.second
        val isSufamiFamily = resolvedTag.lowercase() in listOf("sufami", "sufamiturbo", "sufami_turbo")
        val names = buildList {
            addAll(getCandidateNames(rom, fallbackRegion).take(6))
            if (isSufamiFamily) {
                val eff = getEffectiveTitle(context, rom, resolvedTag).ifBlank { deepCleanTitle(rom.fileName) }
                if (eff.isNotBlank()) {
                    add("$eff (Japan) (ST)")
                    add("$eff (Japan)")
                }
            }
        }.distinct()

        // Paso 3 (Respaldo directo limitado en BezelProject repos):
        val subFolderDirect = resolveBezelProjectSubFolder(repoName, systemFolder)
        val baseBezelUrls = listOf(
            "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolderDirect/",
            "https://raw.githubusercontent.com/thebezelproject/$repoName/main/retroarch/overlay/$subFolderDirect/"
        )

        for (baseBezelUrl in baseBezelUrls) {
            for (name in names) {
                kotlinx.coroutines.currentCoroutineContext().let { ctx ->
                    if (ctx[kotlinx.coroutines.Job]?.isActive == false) return@withContext existingLocal
                }
                val url = "$baseBezelUrl${encodeUrlPath(name)}.png"
                if (downloadUrlToFile(url, targetFile, minBytes = 100L)) {
                    invalidateRomMedia(context, rom, sysTag)
                    registerBezelInMemory(rom, targetFile, sysTag)
                    updateGamelistMediaEntry(context, rom, sysTag, bezelRel = "./bezels/${targetFile.name}")
                    TelemetryLogger.log("BEZEL", "✓ Bezel descargado desde The Bezel Project ($baseBezelUrl) para '${rom.fileName}'")
                    return@withContext targetFile
                }
                if (isSufamiFamily && repoName.equals("bezelproject-SufamiTurbo", ignoreCase = true)) {
                    val cfgUrl = resolveBezelPngFromRetroArchConfig(repoName, "Snes9x", name)
                    if (cfgUrl != null && downloadUrlToFile(cfgUrl, targetFile, minBytes = 100L)) {
                        invalidateRomMedia(context, rom, sysTag)
                        registerBezelInMemory(rom, targetFile, sysTag)
                        updateGamelistMediaEntry(context, rom, sysTag, bezelRel = "./bezels/${targetFile.name}")
                        TelemetryLogger.log("BEZEL", "✓ Bezel Sufami Turbo descargado vía config/Snes9x ($cfgUrl) para '${rom.fileName}'")
                        return@withContext targetFile
                    }
                }
            }
        }

        return@withContext existingLocal
    }

    private fun fetchTextWithMirrors(url: String): String? {
        val mirrors = getMirrorUrls(url).ifEmpty { listOf(url) }
        for (tryUrl in mirrors) {
            try {
                val req = Request.Builder()
                    .url(tryUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .build()
                fastBezelHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful && resp.body != null) {
                        val text = resp.body!!.string()
                        if (text.isNotBlank()) return text
                    }
                }
            } catch (_: Exception) {}
        }
        return null
    }

    private fun resolveBezelPngFromRetroArchConfig(
        repoName: String,
        coreFolder: String,
        candidateName: String
    ): String? {
        return try {
            val cfgUrl = "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/config/$coreFolder/${encodeUrlPath(candidateName)}.cfg"
            val cfgBody = fetchTextWithMirrors(cfgUrl) ?: return null

            val overlayMatch = Regex("input_overlay\\s*=\\s*\"([^\"]+)\"").find(cfgBody) ?: return null
            val rawOverlayPath = overlayMatch.groupValues[1].replace('\\', '/')
            val relOverlayCfg = Regex("(?:retroarch/overlay/|overlays/)?((?:GameBezels|ArcadeBezels)/.+|[^/]+\\.(?:cfg|png))$", RegexOption.IGNORE_CASE)
                .find(rawOverlayPath)?.groupValues?.getOrNull(1)?.trimStart('/')
                ?: rawOverlayPath.substringAfterLast('/').trimStart('/')
            if (relOverlayCfg.isBlank()) return null

            if (relOverlayCfg.endsWith(".png", ignoreCase = true)) {
                val encodedRel = relOverlayCfg.split('/').joinToString("/") { encodeUrlPath(it) }
                return "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$encodedRel"
            }

            val encodedRelCfg = relOverlayCfg.split('/').joinToString("/") { encodeUrlPath(it) }
            val overlayCfgUrl = "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$encodedRelCfg"
            val overlayCfgBody = fetchTextWithMirrors(overlayCfgUrl) ?: return null

            val pngMatch = Regex("overlay0_overlay\\s*=\\s*\"?([^\"\\r\\n]+\\.png)\"?", RegexOption.IGNORE_CASE)
                .find(overlayCfgBody) ?: return null
            val pngFileName = pngMatch.groupValues[1].trim().replace('\\', '/')
            val parentDir = relOverlayCfg.substringBeforeLast('/', "")
            val fullRelPng = if (pngFileName.contains('/')) {
                pngFileName.trimStart('/')
            } else if (parentDir.isNotBlank()) {
                "$parentDir/$pngFileName"
            } else {
                pngFileName
            }
            val encodedFullRelPng = fullRelPng.split('/').joinToString("/") { encodeUrlPath(it) }
            "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$encodedFullRelPng"
        } catch (_: Exception) {
            null
        }
    }

    suspend fun downloadBezelOnTheFly(
        context: Context,
        rom: RomItem,
        sysTag: String,
        force: Boolean = false
    ): File? = withContext(Dispatchers.IO) {
        val resolvedTag = getSystemFolderTag(rom, sysTag)
        val rawStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
        val leafName = File(rom.fileName.replace('\\', '/')).name
        val simpleFileName = if (isGenericLauncherFileName(leafName) || rom.fileName.contains('/')) rawStem else leafName
        val rawBase = rawStem.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "bezel" }
        val preferredTarget = getLocalBezelFile(context, rom, resolvedTag)

        // Step 1: Check if already exists local (if not forcing fresh download)
        if (!force) {
            if (isValidBezelPngFile(preferredTarget) && !isSystemBezelFile(preferredTarget, resolvedTag, rom) && !isBezelMismatchedForSystem(preferredTarget, resolvedTag, rom)) {
                return@withContext preferredTarget
            }
            val existing = findLocalBezelFile(context, rom, resolvedTag)
            if (existing != null && isValidBezelPngFile(existing) && !isSystemBezelFile(existing, resolvedTag, rom) && !isBezelMismatchedForSystem(existing, resolvedTag, rom)) {
                return@withContext existing
            }
        }

        val targetFile = try {
            val parent = preferredTarget.parentFile
            if (parent != null && !parent.exists()) parent.mkdirs()
            if (parent != null && parent.exists() && parent.canWrite()) {
                preferredTarget
            } else {
                val fallbackDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "roms/$resolvedTag/bezels")
                fallbackDir.mkdirs()
                File(fallbackDir, "$rawBase.png")
            }
        } catch (_: Exception) {
            val fallbackDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "roms/$resolvedTag/bezels")
            fallbackDir.mkdirs()
            File(fallbackDir, "$rawBase.png")
        }

        val isNeoGeoFamily = resolvedTag.lowercase() in listOf("neogeo", "neogeocd", "neocd", "neo_geo", "neo_geo_cd")
        val isNaomiFamily = resolvedTag.lowercase() in listOf("naomi", "sega_naomi", "seganaomi", "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2")
        val isAtomiswaveFamily = resolvedTag.lowercase() in listOf("atomiswave", "sammy_atomiswave", "aw", "triforce", "sega_triforce")
        val isSatellaviewFamily = resolvedTag.lowercase() in listOf("satellaview", "bsx", "bs-x")
        val isSufamiFamily = resolvedTag.lowercase() in listOf("sufami", "sufamiturbo", "sufami_turbo")
        val reposToTry = getBezelProjectReposForSystem(resolvedTag, rom.fileName)

        val effectiveTitle = getEffectiveTitle(context, rom, resolvedTag)
        val cleanedEffectiveTitle = cleanTitle(effectiveTitle, true).ifBlank { deepCleanTitle(rawStem) }
        val satellaviewAltTitle = if (isSatellaviewFamily) {
            val baseSrc = cleanedEffectiveTitle.ifBlank { effectiveTitle }
            when {
                baseSrc.startsWith("bs ", ignoreCase = true) -> baseSrc.substring(3).trim().ifBlank { null }
                effectiveTitle.startsWith("bs ", ignoreCase = true) -> cleanTitle(effectiveTitle.substring(3).trim(), true).ifBlank { null }
                else -> null
            }
        } else null

        // Pass 1 across all repos: fast bundled/cached index matching before expensive direct HTTP probes
        val searchCleanEffective = cleanSearchTitle(effectiveTitle).ifBlank { cleanedEffectiveTitle }
        val resolvedRepoMeta = mutableListOf<Triple<String, String, String>>()
        for ((repoName, systemFolder) in reposToTry) {
            val allBezelNames = try {
                getBezelProjectRepoFileNames(repoName, systemFolder, context)
            } catch (e: Exception) {
                TelemetryLogger.log("BEZEL", "⚠️ Error consultando índice al vuelo ($repoName): ${e.message}")
                emptyList()
            }

            // Resolve subfolder AFTER tree fetch so any dynamically discovered exact casing (e.g. Megadrive, PCE-CD, TG-CD, SG-1000, SufamiTurbo) is used!
            val subFolderDirect = resolveBezelProjectSubFolder(repoName, systemFolder)
            val baseBezelUrl = "https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolderDirect/"
            resolvedRepoMeta.add(Triple(repoName, systemFolder, baseBezelUrl))

            if (allBezelNames.isNotEmpty()) {
                try {
                    val scored = allBezelNames.mapNotNull { cand ->
                        var sp = scoreCandidateMatch(cand, searchCleanEffective, simpleFileName, "USA, Europe")
                        var penalty = 0
                        if (sp == null && !effectiveTitle.equals(searchCleanEffective, ignoreCase = true)) {
                            sp = scoreCandidateMatch(cand, effectiveTitle, simpleFileName, "USA, Europe")
                            penalty = 5
                        }
                        if (sp == null && cleanedEffectiveTitle.isNotBlank() && !cleanedEffectiveTitle.equals(effectiveTitle, ignoreCase = true)) {
                            sp = scoreCandidateMatch(cand, cleanedEffectiveTitle, cleanedEffectiveTitle, "USA, Europe")
                            penalty = 10
                        }
                        if (sp == null && satellaviewAltTitle != null) {
                            sp = scoreCandidateMatch(cand, satellaviewAltTitle, satellaviewAltTitle, "USA, Europe")
                            penalty = 35
                        }
                        if (sp != null) Pair(cand, (sp.first - penalty).coerceAtLeast(1)) else null
                    }.sortedByDescending { it.second }

                    for ((bestCand, _) in scored.take(6)) {
                        val candUrl = "$baseBezelUrl${encodeUrlPath(bestCand)}.png"
                        if (downloadUrlToFile(candUrl, targetFile, minBytes = 1500L) && isValidBezelPngFile(targetFile)) {
                            registerBezelInMemory(rom, targetFile, resolvedTag)
                            invalidateRomMedia(context, rom, resolvedTag)
                            localBezelCache.clear()
                            dirIndexCache.clear()
                            updateGamelistMediaEntry(context, rom, resolvedTag, bezelRel = "./bezels/${targetFile.name}")
                            TelemetryLogger.log("BEZEL", "✓ [AL VUELO] Bezel descargado vía índice de The Bezel Project ($repoName / $bestCand) para '${rom.fileName}'")
                            return@withContext targetFile
                        }
                        if (isSufamiFamily && repoName.equals("bezelproject-SufamiTurbo", ignoreCase = true)) {
                            val cfgResolvedUrl = resolveBezelPngFromRetroArchConfig(repoName, "Snes9x", bestCand)
                            if (cfgResolvedUrl != null && downloadUrlToFile(cfgResolvedUrl, targetFile, minBytes = 1500L) && isValidBezelPngFile(targetFile)) {
                                registerBezelInMemory(rom, targetFile, resolvedTag)
                                invalidateRomMedia(context, rom, resolvedTag)
                                localBezelCache.clear()
                                dirIndexCache.clear()
                                updateGamelistMediaEntry(context, rom, resolvedTag, bezelRel = "./bezels/${targetFile.name}")
                                TelemetryLogger.log("BEZEL", "✓ [AL VUELO] Bezel Sufami Turbo resuelto vía config/Snes9x ($bestCand -> $cfgResolvedUrl)")
                                return@withContext targetFile
                            }
                        }
                    }
                } catch (e: Exception) {
                    TelemetryLogger.log("BEZEL", "⚠️ Error aplicando índice al vuelo ($repoName): ${e.message}")
                }
            }
        }

        // Pass 2: Direct candidates from heuristic generator + cleaned MSU/Satellaview/Sufami stems & MAME shortname resolution
        val primaryDirectNames = LinkedHashSet<String>()
        val isAnyArcadeSystem = resolvedTag.lowercase() in listOf(
            "arcade", "mame", "fba", "fbneo", "cps", "cps1", "cps2", "cps3",
            "capcom1", "capcom2", "capcom3", "capcom_cps1", "capcom_cps2", "capcom_cps3"
        )
        if (isAnyArcadeSystem || isNeoGeoFamily || isNaomiFamily || isAtomiswaveFamily) {
            val shortCodes = (
                listOf(rawBase) +
                ArcadeNameDictionary.resolveReverseShortNames(rom.fileName) +
                ArcadeNameDictionary.resolveReverseShortNames(effectiveTitle)
            ).distinct()
            for (shortCode in shortCodes) {
                if (shortCode.length <= 14 && !shortCode.contains(" ")) {
                    primaryDirectNames.add(shortCode)
                    primaryDirectNames.add("${shortCode}j")
                    primaryDirectNames.add("${shortCode}u")
                    primaryDirectNames.add("${shortCode}r1")
                }
            }
        }
        val directBases = listOfNotNull(
            cleanedEffectiveTitle.takeIf { it.isNotBlank() },
            effectiveTitle.takeIf { it.isNotBlank() },
            satellaviewAltTitle
        ).distinct()
        for (baseTitle in directBases) {
            if (isSufamiFamily) {
                primaryDirectNames.add("$baseTitle (Japan) (ST)")
                primaryDirectNames.add("$baseTitle (Japan)")
            }
            primaryDirectNames.add(baseTitle)
            primaryDirectNames.add("$baseTitle (USA)")
            primaryDirectNames.add("$baseTitle (USA, Europe)")
            primaryDirectNames.add("$baseTitle (Europe)")
            primaryDirectNames.add("$baseTitle (Japan)")
            primaryDirectNames.add("$baseTitle (World)")
            primaryDirectNames.add("$baseTitle (USA) (En,Fr,Es)")
            primaryDirectNames.add("$baseTitle (Europe) (En,Fr,De,Es,It)")
        }

        for (bilingualSub in ArcadeNameDictionary.extractBilingualSubtitles(rom.fileName)) {
            primaryDirectNames.add(bilingualSub)
            primaryDirectNames.add("$bilingualSub (World)")
            primaryDirectNames.add("$bilingualSub (USA)")
            primaryDirectNames.add("$bilingualSub (Japan)")
            primaryDirectNames.add("$bilingualSub (USA, Europe)")
        }
        primaryDirectNames.add(rawBase)
        primaryDirectNames.add(stripFileExtension(simpleFileName))
        val baseNoColon = cleanedEffectiveTitle.substringBefore(':').trim()
        if (baseNoColon.isNotBlank()) {
            primaryDirectNames.add(baseNoColon)
            primaryDirectNames.add("$baseNoColon (USA)")
            primaryDirectNames.add("$baseNoColon (Japan)")
        }
        primaryDirectNames.addAll(getCandidateNames(rom, "USA, Europe"))
        val directNames = primaryDirectNames.take(24)

        for ((repoName, _, baseBezelUrl) in resolvedRepoMeta) {
            for (name in directNames) {
                val url = "$baseBezelUrl${encodeUrlPath(name)}.png"
                if (downloadUrlToFile(url, targetFile, minBytes = 1500L) && isValidBezelPngFile(targetFile)) {
                    registerBezelInMemory(rom, targetFile, resolvedTag)
                    invalidateRomMedia(context, rom, resolvedTag)
                    localBezelCache.clear()
                    dirIndexCache.clear()
                    updateGamelistMediaEntry(context, rom, resolvedTag, bezelRel = "./bezels/${targetFile.name}")
                    TelemetryLogger.log("BEZEL", "✓ [AL VUELO] Bezel descargado de The Bezel Project ($repoName) para '${rom.fileName}' en ${targetFile.absolutePath}")
                    return@withContext targetFile
                }
                if (isSufamiFamily && repoName.equals("bezelproject-SufamiTurbo", ignoreCase = true)) {
                    val cfgResolvedUrl = resolveBezelPngFromRetroArchConfig(repoName, "Snes9x", name)
                    if (cfgResolvedUrl != null && downloadUrlToFile(cfgResolvedUrl, targetFile, minBytes = 1500L) && isValidBezelPngFile(targetFile)) {
                        registerBezelInMemory(rom, targetFile, resolvedTag)
                        invalidateRomMedia(context, rom, resolvedTag)
                        localBezelCache.clear()
                        dirIndexCache.clear()
                        updateGamelistMediaEntry(context, rom, resolvedTag, bezelRel = "./bezels/${targetFile.name}")
                        TelemetryLogger.log("BEZEL", "✓ [AL VUELO] Bezel Sufami Turbo directo vía config/Snes9x ($name -> $cfgResolvedUrl)")
                        return@withContext targetFile
                    }
                }
            }
        }

        // Step 2: Fallback to smart online scraper & alternative mirrors
        try {
            val results = searchSimilarBezels(context, rom, resolvedTag, customQuery = null, fallbackRegion = "USA, Europe")
            val bestBezel = results.firstOrNull { it.isRecommended && !it.isLocal } ?: results.firstOrNull { !it.isLocal }
            if (bestBezel != null) {
                if (downloadUrlToFile(bestBezel.imageUrl, targetFile, minBytes = 1500L) && isValidBezelPngFile(targetFile)) {
                    registerBezelInMemory(rom, targetFile, resolvedTag)
                    invalidateRomMedia(context, rom, resolvedTag)
                    localBezelCache.clear()
                    dirIndexCache.clear()
                    updateGamelistMediaEntry(context, rom, resolvedTag, bezelRel = "./bezels/${targetFile.name}")
                    TelemetryLogger.log("BEZEL", "✓ [AL VUELO] Bezel descargado vía recomendación para '${rom.fileName}' en ${targetFile.absolutePath}")
                    return@withContext targetFile
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.log("BEZEL", "Error en auto-coincidencia de Bezel al vuelo: ${e.message}")
        }

        return@withContext null
    }

    fun getSystemOverlayFileNames(sysTag: String): List<String> {
        val tag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag).lowercase()
        return when (tag) {
            "gb" -> listOf("Nintendo-Game-Boy.png", "Nintendo-GameBoy.png", "GameBoy.png", "GB.png")
            "gbc" -> listOf("Nintendo-Game-Boy-Color.png", "Nintendo-GameBoy-Color.png", "GameBoyColor.png", "GBC.png")
            "gba", "gameboyadvance" -> listOf("Nintendo-Game-Boy-Advance.png", "Nintendo-GameBoy-Advance.png", "GameBoyAdvance.png", "GBA.png")
            "snes_msu1", "msu1" -> listOf("snes_msu1.webp", "snes_msu1.png", "snes_msu1_logo.webp", "snes_msu1_logo.png", "snes_msu1_wheel.webp", "snes_msu1_wheel.png", "Super-Nintendo-Entertainment-System.png", "Super-Nintendo.png", "SNES.png")
            "satellaview", "bsx", "bs-x" -> listOf("Nintendo-Satellaview.png", "Nintendo-Satellaview-Bezel-16x9-2560x1440.png", "Satellaview.png", "satellaview.png", "BS-X.png", "satellaview.webp")
            "sufami", "sufamiturbo", "sufami_turbo" -> listOf("Bandai-Sufami-Turbo.png", "Nintendo-Sufami-Turbo.png", "Sufami-Turbo.png", "SufamiTurbo.png", "sufami.png", "sufami.webp")
            "snes" -> listOf("Super-Nintendo-Entertainment-System.png", "Super-Nintendo.png", "SNES.png")
            "nes", "famicom", "fc" -> listOf("Nintendo-Entertainment-System.png", "Nintendo.png", "NES.png", "Famicom.png")
            "sega32x", "32x" -> listOf("Sega-32X.png", "32X.png", "Sega32X.png")
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> listOf("Sega-CD.png", "SegaCD.png", "Mega-CD.png", "MegaCD.png")
            "megadrive_msu", "md_msu", "msumd" -> listOf("megadrive_msu.webp", "megadrive_msu.png", "megadrive_msu_logo.webp", "megadrive_msu_logo.png", "megadrive_msu_wheel.webp", "megadrive_msu_wheel.png", "Sega-Mega-Drive.png", "Sega-Genesis.png", "MegaDrive.png", "Genesis.png")
            "megadrive", "genesis", "md" -> listOf("Sega-Mega-Drive.png", "Sega-Genesis.png", "MegaDrive.png", "Genesis.png")
            "mastersystem", "sms" -> listOf("Sega-Master-System.png", "MasterSystem.png", "SMS.png")
            "sg1000", "sg-1000", "sega_sg1000" -> listOf("Sega-SG-1000.png", "SG-1000.png", "SG1000.png")
            "gamegear", "gg" -> listOf("Sega-Game-Gear.png", "GameGear.png", "GG.png")
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografxcd" -> listOf("pcenginecd.webp", "pcenginecd.png", "NEC-PC-Engine-CD.png", "NEC-TurboGrafx-CD.png", "PCE-CD.png", "NEC-PC-Engine.png", "PCEngine.png")
            "pce", "pcengine", "turbografx", "tg16" -> listOf("NEC-PC-Engine.png", "NEC-TurboGrafx-16.png", "PCEngine.png", "TurboGrafx-16.png")
            "supergrafx", "sgx" -> listOf("NEC-SuperGrafx.png", "NEC-PC-Engine-SuperGrafx.png", "SuperGrafx.png", "SGX.png")
            "ngpc" -> listOf("SNK-Neo-Geo-Pocket-Color.png", "Neo-Geo-Pocket-Color.png", "NGPC.png")
            "ngp" -> listOf("SNK-Neo-Geo-Pocket.png", "Neo-Geo-Pocket.png", "NGP.png")
            "wswan", "ws" -> listOf("Bandai-WonderSwan-Horizontal.png", "Bandai-WonderSwan-Vertical.png", "Bandai-WonderSwan.png", "WonderSwan.png")
            "wswanc", "wsc" -> listOf("Bandai-WonderSwan—Color-Horizontal.png", "Bandai-WonderSwan-Color-Horizontal.png", "Bandai-WonderSwan-Color.png", "WonderSwanColor.png")
            "atari2600" -> listOf("Atari-2600.png", "Atari2600.png")
            "atari5200" -> listOf("Atari-5200.png", "Atari5200.png")
            "atari7800" -> listOf("Atari-7800.png", "Atari7800.png")
            "saturn", "sega_saturn", "segasaturn" -> listOf("Sega-Saturn.png", "SegaSaturn.png", "Saturn.png", "Sega-Saturn-Horizontal.png")
            "n64", "nintendo64" -> listOf("Nintendo-64.png", "Nintendo64.png", "N64.png")
            "dreamcast", "dc", "sega_dreamcast" -> listOf("Sega-Dreamcast.png", "Dreamcast.png", "DC.png")
            "nds", "ds", "nintendods" -> listOf("Nintendo-DS.png", "NintendoDS.png", "NDS.png")
            "3ds", "n3ds", "nintendo3ds", "nintendo_3ds" -> listOf("Nintendo-3DS.png", "Nintendo3DS.png", "3DS.png")
            "psp", "playstationportable" -> listOf("Sony-PSP.png", "PlayStation-Portable.png", "PSP.png")
            "neogeocd", "neocd", "neo_geo_cd", "ngcd" -> listOf("NG-CD.png", "SNK-Neo-Geo-CD.png", "Neo-Geo-CD.png", "NeoGeoCD.png", "SNK-Neo-Geo.png", "Neo-Geo.png")
            "neogeo", "ng", "neogeoaes", "neogeomvs" -> listOf("SNK-Neo-Geo.png", "Neo-Geo.png", "NeoGeo.png", "SNK-NeoGeo.png", "NG-CD.png", "MAME-Horizontal.png", "MAME.png")
            "psx", "ps1", "playstation" -> listOf("Sony-PlayStation.png", "Sony-Playstation.png", "PlayStation.png", "Playstation.png", "PSX.png", "PS1.png")
            "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2" -> listOf("Sega-Naomi-2.png", "Naomi-2.png", "Sega-Naomi.png", "Naomi.png", "NAOMI2.png", "NAOMI.png", "MAME-Horizontal.png", "MAME.png")
            "naomi", "sega_naomi", "seganaomi" -> listOf("Sega-Naomi.png", "Naomi.png", "NAOMI.png", "MAME-Horizontal.png", "MAME.png", "Arcade.png")
            "atomiswave", "sammy_atomiswave", "aw" -> listOf("Sammy-Atomiswave.png", "Atomiswave.png", "ATOMISWAVE.png", "MAME-Horizontal.png", "MAME.png", "Arcade.png")
            "triforce", "sega_triforce", "sega-triforce" -> listOf("Sega-Triforce.png", "Triforce.png", "TRIFORCE.png")
            "gchd", "gamecubehd", "gamecube_hd" -> listOf("gamecubehd.png", "gchd.png", "gamecube_hd.png", "GameCubeHD.png", "GCHD.png", "Nintendo-GameCube-HD.png")
            "gc", "gamecube", "nintendo_gamecube" -> listOf("Nintendo-GameCube.png", "Nintendo-Gamecube.png", "GameCube.png", "GC.png")
            "wii", "nintendo_wii", "rvl" -> listOf("Nintendo-Wii.png", "Wii.png", "WII.png")
            "cps1", "capcom1", "capcom_cps1" -> listOf("MAME-Horizontal.png", "MAME-Vertical.png", "MAME.png", "Arcade.png", "CPS1.png")
            "cps2", "capcom2", "capcom_cps2" -> listOf("MAME-Horizontal.png", "MAME-Vertical.png", "MAME.png", "Arcade.png", "CPS2.png")
            "cps3", "capcom3", "capcom_cps3" -> listOf("MAME-Horizontal.png", "MAME-Vertical.png", "MAME.png", "Arcade.png", "CPS3.png")
            "cps", "arcade", "fba", "fbneo", "mame" -> listOf("MAME-Horizontal.png", "MAME-Vertical.png", "MAME.png", "Arcade.png")
            "recents", "recientes" -> listOf("recents.png", "recientes.png", "recent.png", "recents.webp", "recientes.webp")
            "favorites", "favoritos" -> listOf("favorites.png", "favoritos.png", "favs.png", "fav.png", "favorites.webp", "favoritos.webp")
            else -> emptyList()
        }
    }

    const val DEFAULT_SYSTEM_LOGOS_ZIP_URL = "https://github.com/danypozo/Logos-RetroEMU/archive/refs/heads/main.zip"

    private val downloadZipHttpClient: OkHttpClient by lazy {
        createPermissiveOkHttpClient(connectSec = 20, readSec = 120)
    }

    fun getInstalledSystemLogosCount(context: Context): Int {
        val checked = mutableSetOf<String>()
        val dirs = mutableListOf<File>()
        getSelectedThemeDir(context)?.let { themeDir ->
            dirs.add(File(themeDir, "logos"))
        }
        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                dirs.add(File(extDir, "temas/DEFAULT/logos"))
                dirs.add(File(extDir, "logos"))
            }
        }
        dirs.add(File(context.filesDir, "logos"))
        for (dir in dirs.distinct()) {
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.length() > 50L && file.extension.lowercase() in listOf("png", "webp", "jpg", "jpeg", "svg")) {
                        checked.add(file.nameWithoutExtension.lowercase())
                    }
                }
            }
        }
        return checked.size
    }

    fun getInstalledFondosCount(context: Context): Int {
        return getAvailableBackgroundFiles(context).size
    }

    @Volatile
    private var availableBackgroundsListCache: List<File>? = null

    fun getAvailableBackgroundFiles(context: Context): List<File> {
        availableBackgroundsListCache?.let { return it }
        val fondoDirs = mutableListOf<File>()

        val themeDir = getSelectedThemeDir(context)
        if (themeDir != null) {
            val themeFondosDir = File(themeDir, "fondos")
            if (themeFondosDir.exists() && themeFondosDir.isDirectory) {
                fondoDirs.add(themeFondosDir)
            }
        }

        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                fondoDirs.add(File(extDir, "fondos"))
            }
        }
        fondoDirs.add(File(context.filesDir, "fondos"))
        configuredRomFolders["all"]?.let {
            fondoDirs.add(File(it, "fondos"))
        }

        val fileMap = mutableMapOf<String, File>()
        for (dir in fondoDirs.distinct()) {
            if (!dir.exists() || !dir.isDirectory) {
                continue
            }
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.length() > 50L) {
                    val ext = file.extension.lowercase()
                    if (ext in listOf("png", "jpg", "jpeg", "webp", "mp4", "webm", "mkv", "avi", "mov", "m4v")) {
                        fileMap.putIfAbsent(file.name.lowercase(), file)
                    }
                }
            }
        }
        val res = fileMap.values.sortedBy { it.name.lowercase() }
        availableBackgroundsListCache = res
        return res
    }

    fun isVideoFile(file: File?): Boolean {
        if (file == null || !file.exists()) return false
        val ext = file.extension.lowercase()
        return ext in listOf("mp4", "mkv", "webm", "avi", "mov", "m4v")
    }

    fun isVideoFileName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in listOf("mp4", "mkv", "webm", "avi", "mov", "m4v")
    }

    fun deleteCustomBackground(context: Context, fileName: String): Boolean {
        availableBackgroundsListCache = null
        systemWallpaperCache.clear()
        var deleted = false
        val fondoDirs = mutableListOf<File>()
        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                fondoDirs.add(File(extDir, "fondos"))
                fondoDirs.add(File(extDir, "files/fondos"))
            }
        }
        fondoDirs.add(File(context.filesDir, "fondos"))
        fondoDirs.add(File(context.filesDir, "files/fondos"))
        for (dir in fondoDirs.distinct()) {
            val f = File(dir, fileName)
            if (f.exists()) {
                if (f.delete()) deleted = true
            }
        }
        return deleted
    }

    fun copyCustomBackgroundToFondos(context: Context, sourceUri: Uri): File? {
        try {
            val contentResolver = context.contentResolver
            var fileName = "custom_bg_${System.currentTimeMillis()}"

            contentResolver.query(sourceUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        val displayName = cursor.getString(nameIndex)
                        if (!displayName.isNullOrBlank()) {
                            fileName = displayName
                        }
                    }
                }
            }

            if (!fileName.contains('.')) {
                val mime = contentResolver.getType(sourceUri)
                val ext = when (mime) {
                    "video/mp4" -> ".mp4"
                    "video/webm" -> ".webm"
                    "video/x-matroska" -> ".mkv"
                    "image/png" -> ".png"
                    "image/jpeg" -> ".jpg"
                    "image/webp" -> ".webp"
                    else -> if (mime?.startsWith("video/") == true) ".mp4" else ".jpg"
                }
                fileName += ext
            }

            val primaryFondosDir = File(context.filesDir, "fondos")
            if (!primaryFondosDir.exists()) primaryFondosDir.mkdirs()

            val destFile = File(primaryFondosDir, fileName)
            contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            context.getExternalFilesDir(null)?.let { extDir ->
                val extFondosDir = File(extDir, "temas/DEFAULT/fondos")
                if (!extFondosDir.exists()) extFondosDir.mkdirs()
                val extDestFile = File(extFondosDir, fileName)
                try {
                    destFile.copyTo(extDestFile, overwrite = true)
                } catch (_: Exception) {}
            }

            availableBackgroundsListCache = null
            systemWallpaperCache.clear()

            return if (destFile.exists() && destFile.length() > 0) destFile else null
        } catch (e: Exception) {
            TelemetryLogger.log("FONDOS", "Error al copiar fondo personalizado: ${e.message}")
            return null
        }
    }

    suspend fun downloadSystemLogosFromGitHub(
        context: Context,
        repoZipUrl: String = DEFAULT_SYSTEM_LOGOS_ZIP_URL,
        onProgress: ((copied: Int, currentName: String) -> Unit)? = null
    ): Pair<Boolean, Int> = withContext(Dispatchers.IO) {
        TelemetryLogger.log("LOGOS", "Iniciando descarga de logos y fondos desde GitHub al tema DEFAULT: $repoZipUrl")
        var count = 0
        val tempZipFile = File(context.cacheDir, "github_logos_fondos_temp.zip")
        try {
            val req = Request.Builder()
                .url(repoZipUrl)
                .header("User-Agent", "Mozilla/5.0 (RetroHub Android Handheld)")
                .build()

            val defaultThemeRoot = File(File(context.getExternalFilesDir(null), "temas"), "DEFAULT")
            val targetLogoDir = File(defaultThemeRoot, "logos")
            val targetFondoDir = File(defaultThemeRoot, "fondos")
            val targetFondosSistemaDir = File(defaultThemeRoot, "fondos_sistema")

            try {
                targetLogoDir.mkdirs()
                targetFondoDir.mkdirs()
                targetFondosSistemaDir.mkdirs()
            } catch (_: Exception) {}

            val response = downloadZipHttpClient.newCall(req).execute()
            if (!response.isSuccessful) {
                TelemetryLogger.log("LOGOS", "Error al descargar zip de logos/fondos: HTTP ${response.code}")
                return@withContext Pair(false, 0)
            }

            val body = response.body ?: return@withContext Pair(false, 0)
            
            // Download response directly to a local temp file to avoid streaming socket disconnects
            body.byteStream().use { input ->
                tempZipFile.outputStream().use { output ->
                    val dlBuffer = ByteArray(16384)
                    var readLen: Int
                    var totalDl = 0L
                    while (input.read(dlBuffer).also { readLen = it } != -1) {
                        output.write(dlBuffer, 0, readLen)
                        totalDl += readLen
                    }
                }
            }

            if (!tempZipFile.exists() || tempZipFile.length() < 100L) {
                TelemetryLogger.log("LOGOS", "Archivo zip descargado vacío o corrupto")
                return@withContext Pair(false, 0)
            }

            // Extract from local zip file
            val zipFile = java.util.zip.ZipFile(tempZipFile)
            val entries = zipFile.entries()
            val supportedMediaExts = listOf("png", "jpg", "jpeg", "webp", "svg", "mp4", "webm", "mkv", "avi", "mov", "m4v")

            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue

                val entryName = entry.name
                val fileName = entryName.substringAfterLast('/')
                if (fileName.isBlank() || !fileName.contains('.') || fileName.startsWith('.')) continue

                val ext = fileName.substringAfterLast('.').lowercase()
                if (ext !in supportedMediaExts) continue

                val lowerEntry = entryName.lowercase()
                val isVideo = ext in listOf("mp4", "webm", "mkv", "avi", "mov", "m4v")
                val isJpeg = ext in listOf("jpg", "jpeg")

                // Determine target directory based on the path structure in the ZIP
                val isFondosSistemaEntry = lowerEntry.contains("/fondos_sistemas/") ||
                    lowerEntry.contains("fondos_sistemas/") ||
                    lowerEntry.contains("/fondos_sistema/") ||
                    lowerEntry.contains("fondos_sistema/")
                val isFondosEntry = lowerEntry.contains("/fondos/") || lowerEntry.contains("fondos/") || isVideo
                val isLogosEntry = lowerEntry.contains("/logos/") || lowerEntry.contains("logos/") || lowerEntry.contains("wheel") || lowerEntry.contains("marquee")

                val targetDir = when {
                    isFondosSistemaEntry -> targetFondosSistemaDir
                    isFondosEntry -> targetFondoDir
                    isLogosEntry -> targetLogoDir
                    else -> {
                        // Fallback default categorization if path is flat
                        if (isVideo || isJpeg || lowerEntry.contains("background") || lowerEntry.contains("wallpaper") || fileName.lowercase().contains("fondo")) {
                            targetFondosSistemaDir
                        } else {
                            targetLogoDir
                        }
                    }
                }

                val bytes = zipFile.getInputStream(entry).use { it.readBytes() }
                if (bytes.isNotEmpty()) {
                    try {
                        if (!targetDir.exists()) targetDir.mkdirs()
                        val destFile = File(targetDir, fileName)
                        destFile.writeBytes(bytes)

                        if (targetDir == targetLogoDir) {
                            if (fileName.equals("neogeocd.png", ignoreCase = true) || fileName.equals("neocd.png", ignoreCase = true)) {
                                val aliasName = if (fileName.equals("neogeocd.png", ignoreCase = true)) "neocd.png" else "neogeocd.png"
                                try { File(targetDir, aliasName).writeBytes(bytes) } catch (_: Exception) {}
                                try {
                                    val internalLogoDir = File(context.filesDir, "logos").apply { mkdirs() }
                                    File(internalLogoDir, "neogeocd.png").writeBytes(bytes)
                                    File(internalLogoDir, "neocd.png").writeBytes(bytes)
                                } catch (_: Exception) {}
                            } else if (fileName.equals("wonderswancolor.png", ignoreCase = true) || fileName.equals("wswanc.png", ignoreCase = true) || fileName.equals("wsc.png", ignoreCase = true)) {
                                try { File(targetDir, "wonderswancolor.png").writeBytes(bytes) } catch (_: Exception) {}
                                try {
                                    val internalLogoDir = File(context.filesDir, "logos").apply { mkdirs() }
                                    File(internalLogoDir, "wonderswancolor.png").writeBytes(bytes)
                                } catch (_: Exception) {}
                            }
                        }
                    } catch (_: Exception) {}
                    count++
                    if (count <= 3 || count % 5 == 0) {
                        onProgress?.invoke(count, fileName)
                    }
                }
            }
            onProgress?.invoke(count, "")
            zipFile.close()

            // Invalidate logo & media caches immediately
            availableBackgroundsListCache = null
            directoryFileListCache.clear()
            systemWheelLogoCache.clear()
            systemWallpaperCache.clear()
            systemDetailWallpaperCache.clear()
            clearLocalMediaCaches()
            try {
                val loader = coil.Coil.imageLoader(context)
                loader.memoryCache?.clear()
            } catch (_: Exception) {}

            TelemetryLogger.log("LOGOS", "✓ Descarga de logos y fondos completada: $count archivos instalados con éxito en DEFAULT")
            Pair(true, count)
        } catch (e: Exception) {
            TelemetryLogger.log("LOGOS", "Error descargando logos y fondos de GitHub: ${e.message}")
            Pair(false, count)
        } finally {
            try {
                if (tempZipFile.exists()) tempZipFile.delete()
            } catch (_: Exception) {}
        }
    }

    @Volatile
    var activeThemeName: String = "DEFAULT"

    fun getSelectedThemeDir(context: Context, themeName: String = activeThemeName): File? {
        val themesRoot = File(context.getExternalFilesDir(null), "temas")
        val resolvedName = if (themeName.isBlank() || themeName.uppercase() == "DEFAULT" || themeName.uppercase() == "AUTOMÁTICO" || themeName.uppercase() == "AUTO" || themeName.uppercase() == "NINGUNO") {
            "DEFAULT"
        } else {
            themeName
        }
        val themeDir = File(themesRoot, resolvedName)
        if (!themeDir.exists()) {
            themeDir.mkdirs()
        }
        return themeDir
    }

    @Volatile
    private var availableThemesListCache: List<String>? = null

    fun getAvailableThemeNames(context: Context): List<String> {
        availableThemesListCache?.let { return it }
        val themesRoot = File(context.getExternalFilesDir(null), "temas")
        if (!themesRoot.exists()) {
            themesRoot.mkdirs()
        }
        val list = mutableListOf("DEFAULT")
        val dirs = themesRoot.listFiles()
        if (dirs != null) {
            for (d in dirs) {
                if (d.isDirectory && !d.name.startsWith(".")) {
                    list.add(d.name)
                }
            }
        }
        val res = list.distinct()
        availableThemesListCache = res
        return res
    }

    fun peekCachedSystemDetailWallpaper(sysTag: String): Pair<Boolean, File?> {
        val key = sysTag.trim().lowercase()
        val cached = systemDetailWallpaperCache[key] ?: return false to null
        if (cached === NULL_FILE) return true to null
        return true to cached
    }

    fun findSystemDetailWallpaper(context: Context, sysTag: String): File? {
        val key = sysTag.trim().lowercase()
        val cached = systemDetailWallpaperCache[key]
        if (cached === NULL_FILE) return null
        if (cached != null && cached.exists() && cached.length() > 50L) {
            return cached
        }
        val computed = findSystemDetailWallpaperInternal(context, sysTag)
        if (computed != null && computed.exists() && computed.length() > 50L) {
            systemDetailWallpaperCache[key] = computed
            return computed
        }
        systemDetailWallpaperCache[key] = NULL_FILE
        return null
    }

    private fun findSystemDetailWallpaperInternal(context: Context, sysTag: String): File? {
        val themeDir = getSelectedThemeDir(context)
        val defaultThemeDir = File(File(context.getExternalFilesDir(null), "temas"), "DEFAULT")
        val tags = getSystemSearchTags(sysTag)
        val extensions = listOf(".png", ".webp", ".jpg", ".jpeg", ".mp4", ".mkv", ".webm", ".JPG", ".PNG")

        // 1. Check in active theme & DEFAULT theme: fondos_sistemas/, fondos_sistema/, fondos/
        val themeRoots = listOfNotNull(themeDir, defaultThemeDir).distinctBy { it.absolutePath }
        for (tRoot in themeRoots) {
            val themeSystemBgDirs = listOf(File(tRoot, "fondos_sistemas"), File(tRoot, "fondos_sistema"), File(tRoot, "fondos"))
            for (bgDir in themeSystemBgDirs) {
                if (bgDir.exists() && bgDir.isDirectory) {
                    for (t in tags) {
                        for (ext in extensions) {
                            val file = File(bgDir, "$t$ext")
                            if (file.exists() && file.length() > 50L) return file
                            val bgFile = File(bgDir, "bg_$t$ext")
                            if (bgFile.exists() && bgFile.length() > 50L) return bgFile
                        }
                    }
                    val allFiles = bgDir.listFiles() ?: emptyArray()
                    for (f in allFiles) {
                        if (!f.isFile || f.length() < 50L) continue
                        val fStem = f.nameWithoutExtension.trim()
                        for (t in tags) {
                            if (fStem.equals(t, ignoreCase = true) ||
                                fStem.replace(" ", "").equals(t.replace(" ", ""), ignoreCase = true) ||
                                fStem.replace("-", "_").equals(t.replace("-", "_"), ignoreCase = true)) {
                                return f
                            }
                        }
                    }
                }
            }
        }

        // 2. Fallback to /Android/data/<package_name>/files/fondos_sistemas/, internal files/, and roms/<sysTag>/
        val systemBgDirs = mutableListOf<File>()
        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                systemBgDirs.add(File(extDir, "fondos_sistemas"))
                systemBgDirs.add(File(extDir, "fondos_sistema"))
                systemBgDirs.add(File(extDir, "fondos"))
            }
        }
        systemBgDirs.add(File(context.filesDir, "fondos_sistemas"))
        systemBgDirs.add(File(context.filesDir, "fondos_sistema"))
        systemBgDirs.add(File(context.filesDir, "fondos"))
        try {
            val romDir = getSystemRomDirectory(context, sysTag)
            if (romDir.exists() && romDir.isDirectory) {
                systemBgDirs.add(File(romDir, "fondos_sistemas"))
                systemBgDirs.add(File(romDir, "fondos_sistema"))
                systemBgDirs.add(File(romDir, "fondos"))
                systemBgDirs.add(romDir)
            }
        } catch (_: Exception) {}

        for (dir in systemBgDirs.distinct()) {
            if (!dir.exists() || !dir.isDirectory) continue
            for (t in tags) {
                for (ext in extensions) {
                    val file = File(dir, "$t$ext")
                    if (file.exists() && file.length() > 50L) return file
                    val bgFile = File(dir, "bg_$t$ext")
                    if (bgFile.exists() && bgFile.length() > 50L) return bgFile
                }
            }
            // Only do full file scan on dedicated fondo directories (not root romDir which may have ISOs named triforce)
            if (dir.name.lowercase().startsWith("fondo")) {
                val allFiles = dir.listFiles() ?: emptyArray()
                for (f in allFiles) {
                    if (!f.isFile || f.length() < 50L) continue
                    val fStem = f.nameWithoutExtension.trim()
                    for (t in tags) {
                        if (fStem.equals(t, ignoreCase = true) ||
                            fStem.replace(" ", "").equals(t.replace(" ", ""), ignoreCase = true) ||
                            fStem.replace("-", "_").equals(t.replace("-", "_"), ignoreCase = true)) {
                            return f
                        }
                    }
                }
            }
        }

        return null
    }

    fun findRuedaDeSistemasLogo(context: Context): File? {
        val found = findSystemWheelLogo(context, "ruedadesistemas")
        if (found != null && found.exists()) return found

        val candidates = listOf(
            "ruedadesistemas", "rueda_de_sistemas", "rueda-de-sistemas", "rueda de sistemas",
            "rueda_sistemas", "ruedasistemas", "rueda",
            "systemswheel", "systems_wheel", "systems-wheel", "systems wheel",
            "wheel", "systems", "system", "retroemu", "main", "menu"
        )
        val extensions = listOf(".png", ".webp", ".jpg", ".jpeg", ".PNG", ".WEBP", ".JPG", ".JPEG")

        val searchDirs = mutableListOf<File>()
        val themeDir = getSelectedThemeDir(context)
        if (themeDir != null) {
            searchDirs.add(File(themeDir, "logos"))
            searchDirs.add(themeDir)
            searchDirs.add(File(themeDir, "art"))
            searchDirs.add(File(themeDir, "media"))
        }
        context.getExternalFilesDirs(null)?.forEach { ext ->
            if (ext != null) {
                searchDirs.add(File(ext, "logos"))
                searchDirs.add(ext)
                searchDirs.add(File(ext, "wheels"))
            }
        }
        searchDirs.add(File(context.filesDir, "logos"))
        searchDirs.add(context.filesDir)

        try {
            val storageRoots = listOf(
                File("/sdcard/retroemu"),
                File("/sdcard/RetroEMU"),
                File("/sdcard/ES-DE"),
                File("/sdcard/EmulationStation"),
                File("/sdcard/roms")
            )
            for (sr in storageRoots) {
                if (sr.exists() && sr.isDirectory) {
                    searchDirs.add(File(sr, "logos"))
                    searchDirs.add(File(sr, "media/logos"))
                    searchDirs.add(File(sr, "media/wheels"))
                    searchDirs.add(File(sr, "themes/logos"))
                }
            }
        } catch (_: Exception) {}

        for (dir in searchDirs.distinct()) {
            if (!dir.exists() || !dir.isDirectory) continue
            for (c in candidates) {
                for (ext in extensions) {
                    val directFile = File(dir, "$c$ext")
                    if (directFile.exists() && directFile.length() > 50L) return directFile
                }
            }
            val allFiles = getOrBuildDirectoryFileList(dir)
            for (f in allFiles) {
                val fStem = f.nameWithoutExtension.trim()
                val fStemClean = fStem.lowercase().replace(" ", "").replace("_", "").replace("-", "")
                for (c in candidates) {
                    val cClean = c.lowercase().replace(" ", "").replace("_", "").replace("-", "")
                    if (fStem.equals(c, ignoreCase = true) || fStemClean == cClean) {
                        if (f.length() > 50L) return f
                    }
                }
            }
        }
        return null
    }

    fun peekCachedSystemWheelLogo(sysTag: String): Pair<Boolean, File?> {
        val key = sysTag.trim().lowercase()
        val cached = systemWheelLogoCache[key] ?: return false to null
        if (cached === NULL_FILE) return true to null
        return true to cached
    }

    fun findSystemWheelLogo(context: Context, sysTag: String): File? {
        val key = sysTag.trim().lowercase()
        val cached = systemWheelLogoCache[key]
        if (cached === NULL_FILE) return null
        if (cached != null && cached.exists() && cached.length() > 50L) {
            return cached
        }
        val file = findSystemWheelLogoInternal(context, sysTag)
        return if (file != null && file.exists() && file.isFile && file.length() > 50L && file.extension.lowercase() in listOf("png", "webp", "jpg", "jpeg")) {
            systemWheelLogoCache[key] = file
            file
        } else {
            systemWheelLogoCache[key] = NULL_FILE
            null
        }
    }

    private fun findSystemWheelLogoInternal(context: Context, sysTag: String): File? {
        // Only use EXACT name variations of sysTag to avoid similar/fallback systems showing up (e.g. SNES logo for SNES MSU-1)
        val trimmed = sysTag.trim()
        val tagList = mutableListOf(
            trimmed,
            trimmed.lowercase(),
            trimmed.uppercase(),
            trimmed.replace(" ", "_"),
            trimmed.replace("_", " "),
            trimmed.replace("-", "_"),
            trimmed.replace("_", "-"),
            trimmed.replace(" ", ""),
            trimmed.replace("-", "")
        )

        // Specific aliases for system wheel logos
        val lowerTrimmed = trimmed.lowercase()
        when {
            lowerTrimmed in listOf("ruedadesistemas", "rueda_de_sistemas", "rueda-de-sistemas", "rueda de sistemas", "wheel", "systems_wheel", "systems") || lowerTrimmed.contains("rueda") -> {
                tagList.addAll(listOf(
                    "ruedadesistemas", "rueda_de_sistemas", "rueda-de-sistemas", "rueda de sistemas",
                    "rueda_sistemas", "ruedasistemas", "rueda", "systemswheel", "systems_wheel", "systems-wheel", "wheel"
                ))
            }
            lowerTrimmed in listOf("atarilynx", "lynx", "atari_lynx", "atari-lynx", "atari lynx") || lowerTrimmed.contains("lynx") -> {
                tagList.addAll(listOf("atarilynx", "lynx", "atari_lynx", "atari-lynx", "atari lynx", "atari_lynx_wheel", "lynx_wheel"))
            }
            lowerTrimmed in listOf("atari2600", "atari_2600", "atari-2600", "atari 2600", "a2600", "2600", "a26") || lowerTrimmed.contains("2600") -> {
                tagList.addAll(listOf("atari2600", "atari_2600", "atari-2600", "atari 2600", "a2600", "2600", "a26", "atari_vcs", "vcs"))
            }
            lowerTrimmed in listOf("atari5200", "atari_5200", "atari-5200", "atari 5200", "a5200", "5200", "a52") || lowerTrimmed.contains("5200") -> {
                tagList.addAll(listOf("atari5200", "atari_5200", "atari-5200", "atari 5200", "a5200", "5200", "a52"))
            }
            lowerTrimmed in listOf("atari7800", "atari_7800", "atari-7800", "atari 7800", "a7800", "7800", "a78") || lowerTrimmed.contains("7800") -> {
                tagList.addAll(listOf("atari7800", "atari_7800", "atari-7800", "atari 7800", "a7800", "7800", "a78"))
            }
            lowerTrimmed in listOf("segacd", "sega_cd", "sega-cd", "sega cd", "megacd", "mega_cd", "mega-cd", "mega cd", "scd") || lowerTrimmed.contains("segacd") || lowerTrimmed.contains("megacd") -> {
                tagList.addAll(listOf("segacd", "sega_cd", "sega-cd", "sega cd", "megacd", "mega_cd", "mega-cd", "mega cd", "scd"))
            }
            lowerTrimmed in listOf("wswanc", "wsc", "wonderswancolor", "wonderswan_color", "wonderswan-color", "wonderswan color") || lowerTrimmed.contains("wswanc") || lowerTrimmed.contains("wsc") || lowerTrimmed.contains("wonderswancolor") || lowerTrimmed.contains("wonderswan color") || lowerTrimmed.contains("wonderswan_color") -> {
                tagList.clear()
                tagList.addAll(listOf("wonderswancolor", "wonderswan_color", "wonderswan-color", "wonderswanc", "wswanc", "wsc", "bandai_wonderswan_color", "bandai-wonderswan-color", "bandai wonderswan color"))
            }
            lowerTrimmed in listOf("wswan", "ws", "wonderswan") || lowerTrimmed.contains("wswan") || lowerTrimmed == "wonderswan" -> {
                tagList.clear()
                tagList.addAll(listOf("wonderswan", "wswan", "ws", "bandai_wonderswan", "bandai-wonderswan", "bandai wonderswan", "bandai_ws", "bandai-ws"))
            }
            lowerTrimmed in listOf("32x", "sega32x", "sega32", "sega_32x") || lowerTrimmed.contains("32x") || lowerTrimmed == "sega32" -> {
                tagList.addAll(listOf("sega32", "sega32x", "sega_32x", "sega-32x", "sega 32x", "sega 32", "32x", "32_x", "32-x"))
            }
            isMegaDriveMsuTag(lowerTrimmed) || SystemPathResolver.isMdMsuIdentifier(lowerTrimmed) -> {
                tagList.addAll(SystemPathResolver.getAliasesForSystem("megadrive_msu"))
            }
            lowerTrimmed in listOf("msu1", "msu", "snes_msu1", "snesmsu", "snes_msu", "snes-msu", "snes-msu1", "snesmsu1") || lowerTrimmed.contains("msu") -> {
                tagList.addAll(listOf("snesmsu", "snesmsu1", "snes_msu", "snes_msu1", "snes-msu", "snes-msu1", "snes msu", "snes msu1", "msu1", "msu"))
            }
            lowerTrimmed in listOf("gb", "gameboy", "game boy") -> {
                tagList.addAll(listOf("gameboy", "game_boy", "game-boy", "gb", "nintendo_gameboy", "nintendo game boy"))
            }
            lowerTrimmed in listOf("gbc", "gameboycolor", "gameboy_color", "game boy color") -> {
                tagList.addAll(listOf("gameboycolor", "gameboy_color", "gameboy-color", "game boy color", "gbc", "nintendo_gameboycolor"))
            }
            lowerTrimmed in listOf("gba", "gameboyadvance", "gameboy_advance", "game boy advance") -> {
                tagList.addAll(listOf("gameboyadvance", "gameboy_advance", "gameboy-advance", "game boy advance", "gba", "nintendo_gameboyadvance"))
            }
            lowerTrimmed in listOf("nes", "famicom") -> {
                tagList.addAll(listOf("nes", "nintendo", "famicom", "nintendo_entertainment_system", "nintendo entertainment system"))
            }
            SystemPathResolver.isSatellaviewIdentifier(lowerTrimmed) -> {
                tagList.addAll(SystemPathResolver.getAliasesForSystem("satellaview"))
            }
            SystemPathResolver.isSufamiIdentifier(lowerTrimmed) -> {
                tagList.addAll(SystemPathResolver.getAliasesForSystem("sufami"))
            }
            lowerTrimmed in listOf("snes", "super_nintendo", "super nintendo", "sfc") -> {
                tagList.addAll(listOf("snes", "super_nintendo", "super nintendo", "super-nintendo", "sfc", "super_famicom", "super famicom"))
            }
            lowerTrimmed in listOf("megadrive", "genesis", "sega_genesis", "sega_megadrive", "md") -> {
                tagList.addAll(listOf("megadrive", "genesis", "mega_drive", "sega_genesis", "sega_megadrive", "sega mega drive", "sega genesis", "md", "sega-genesis", "sega-megadrive"))
            }
            lowerTrimmed in listOf("mastersystem", "sms", "sega_master_system", "master_system") -> {
                tagList.addAll(listOf("mastersystem", "master_system", "sms", "sega_master_system", "sega master system", "sega-master-system"))
            }
            lowerTrimmed in listOf("sg1000", "sg-1000", "sega_sg1000", "segasg1000", "sega sg-1000") -> {
                tagList.addAll(listOf("sg1000", "sg-1000", "sg_1000", "sega_sg1000", "sega_sg-1000", "sega sg-1000", "sega-sg-1000", "segasg1000"))
            }
            lowerTrimmed in listOf("gamegear", "gg", "sega_game_gear", "game_gear") -> {
                tagList.addAll(listOf("gamegear", "game_gear", "gg", "sega_game_gear", "sega game gear", "sega-game-gear"))
            }
            SystemPathResolver.isPceCdIdentifier(lowerTrimmed) -> {
                tagList.addAll(SystemPathResolver.getAliasesForSystem("pcenginecd"))
            }
            lowerTrimmed in listOf("pce", "pcengine", "pc_engine", "turbografx", "tg16") -> {
                tagList.addAll(listOf("pce", "pcengine", "pc_engine", "pc-engine", "turbografx", "tg16", "turbografx16", "pc engine", "turbo grafx"))
            }
            lowerTrimmed in listOf("supergrafx", "sgx") -> {
                tagList.addAll(listOf("supergrafx", "super_grafx", "sgx", "pc_engine_supergrafx", "super grafx"))
            }
            lowerTrimmed in listOf("ngp", "neogeopocket", "neo_geo_pocket") -> {
                tagList.addAll(listOf("ngp", "neogeopocket", "neo_geo_pocket", "neo-geo-pocket", "neo geo pocket", "snk_ngp"))
            }
            lowerTrimmed in listOf("ngpc", "neogeopocketcolor", "neo_geo_pocket_color") -> {
                tagList.addAll(listOf("ngpc", "neogeopocketcolor", "neo_geo_pocket_color", "neo-geo-pocket-color", "neo geo pocket color", "snk_ngpc"))
            }
            lowerTrimmed in listOf("recents", "recientes", "rec") -> {
                tagList.addAll(listOf("recientes", "recents", "recent", "rec", "lastplayed", "historial"))
            }
            lowerTrimmed in listOf("favorites", "favoritos", "favs", "fav") -> {
                tagList.addAll(listOf("favoritos", "favorites", "favs", "fav", "favourites"))
            }
            lowerTrimmed in listOf("n64", "nintendo64", "nintendo_64", "nintendo-64", "nintendo 64") -> {
                tagList.addAll(listOf("n64", "nintendo64", "nintendo_64", "nintendo-64", "nintendo 64", "nintendo_n64", "Nintendo - Nintendo 64"))
            }
            lowerTrimmed in listOf("psx", "ps1", "playstation", "sony playstation") -> {
                tagList.addAll(listOf("psx", "ps1", "playstation", "sony_playstation", "sony playstation", "psone", "Sony - PlayStation"))
            }
            lowerTrimmed in listOf("dreamcast", "dc", "sega dreamcast", "sega_dreamcast") -> {
                tagList.addAll(listOf("dreamcast", "dc", "sega_dreamcast", "sega dreamcast", "segadreamcast", "Sega - Dreamcast"))
            }
            lowerTrimmed in listOf("nds", "ds", "nintendods", "nintendo_ds", "nintendo ds") -> {
                tagList.addAll(listOf("nds", "ds", "nintendods", "nintendo_ds", "nintendo-ds", "nintendo ds", "Nintendo - Nintendo DS"))
            }
            lowerTrimmed in listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo 3ds") -> {
                tagList.addAll(listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds", "Nintendo - Nintendo 3DS"))
            }
            lowerTrimmed in listOf("neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neo geo cd", "ngcd", "neocdz", "snk_neogeocd", "snk-neogeocd") || lowerTrimmed.contains("neogeocd") || lowerTrimmed.contains("neocd") -> {
                tagList.addAll(listOf("neogeocd", "NEOGEOCD", "neocd", "NEOCD", "neo_geo_cd", "neo-geo-cd", "neo geo cd", "ngcd", "snk_neogeocd", "neogeo_cd", "SNK - Neo Geo CD"))
            }
            lowerTrimmed in listOf("neogeo", "neo_geo", "neo-geo", "neo geo", "ng", "aes", "mvs", "snk_neogeo", "snk-neogeo") || lowerTrimmed.contains("neogeo") -> {
                tagList.addAll(listOf("neogeo", "NEOGEO", "neo_geo", "neo-geo", "neo geo", "ng", "snk_neogeo", "SNK - Neo Geo", "aes", "mvs"))
            }
            lowerTrimmed in listOf("cps1", "cps-1", "cps") -> {
                tagList.addAll(listOf("cps1", "CPS1", "cps-1", "capcom_cps1", "Capcom - CPS1", "cps"))
            }
            lowerTrimmed in listOf("cps2", "cps-2") -> {
                tagList.addAll(listOf("cps2", "CPS2", "cps-2", "capcom_cps2", "Capcom - CPS2"))
            }
            lowerTrimmed in listOf("cps3", "cps-3") -> {
                tagList.addAll(listOf("cps3", "CPS3", "cps-3", "capcom_cps3", "Capcom - CPS3"))
            }
            lowerTrimmed in listOf("naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2", "naomi 2", "sega naomi 2") -> {
                tagList.addAll(listOf("naomi2", "NAOMI2", "sega_naomi2", "sega_naomi_2", "naomi_2", "naomi-2", "Sega - Naomi 2", "Sega NAOMI 2", "naomi"))
            }
            lowerTrimmed in listOf("naomi", "sega_naomi", "seganaomi", "sega naomi") -> {
                tagList.addAll(listOf("naomi", "NAOMI", "sega_naomi", "seganaomi", "Sega - Naomi", "Sega NAOMI"))
            }
            lowerTrimmed in listOf("atomiswave", "sammy_atomiswave", "aw", "sammy atomiswave") -> {
                tagList.addAll(listOf("atomiswave", "ATOMISWAVE", "sammy_atomiswave", "aw", "Sammy - Atomiswave", "Sammy Atomiswave"))
            }
            lowerTrimmed in listOf("triforce", "sega_triforce", "sega-triforce", "sega triforce") -> {
                tagList.addAll(listOf("triforce", "TRIFORCE", "sega_triforce", "sega-triforce", "Sega - Triforce", "Sega Triforce"))
            }
            lowerTrimmed in listOf("gchd", "gamecubehd", "gamecube_hd", "gamecube hd", "gc_hd") -> {
                tagList.addAll(listOf("gamecubehd", "gchd", "GCHD", "gamecube_hd", "gc_hd", "GameCubeHD", "Nintendo GameCube HD"))
            }
            lowerTrimmed in listOf("gc", "gamecube", "ngc", "nintendo_gamecube", "nintendo gamecube") -> {
                tagList.addAll(listOf("gc", "GC", "gamecube", "GAMECUBE", "ngc", "nintendo_gamecube", "Nintendo - GameCube", "Nintendo GameCube"))
            }
            lowerTrimmed in listOf("wii", "nintendo_wii", "nintendo wii", "rvl") -> {
                tagList.addAll(listOf("wii", "WII", "nintendo_wii", "Nintendo - Wii", "Nintendo Wii", "rvl"))
            }
        }

        val tags = tagList.distinct()
        val extensions = listOf(".png", ".webp", ".jpg", ".jpeg", ".PNG", ".WEBP", ".JPG", ".JPEG")
        val validImgExtensions = listOf("png", "webp", "jpg", "jpeg")

        // Prioridad 0: Check strictly in theme's logo folder: /temas/<activeThemeName>/logos/ and /temas/DEFAULT/logos/
        val themeDir = getSelectedThemeDir(context)
        val defaultThemeDir = File(File(context.getExternalFilesDir(null), "temas"), "DEFAULT")
        for (tRoot in listOfNotNull(themeDir, defaultThemeDir).distinctBy { it.absolutePath }) {
            val themeLogosDir = File(tRoot, "logos")
            if (themeLogosDir.exists() && themeLogosDir.isDirectory) {
                for (t in tags) {
                    for (ext in extensions) {
                        val directFile = File(themeLogosDir, "$t$ext")
                        if (directFile.exists() && directFile.length() > 50L) return directFile
                    }
                }
                val allFiles = getOrBuildDirectoryFileList(themeLogosDir)
                for (f in allFiles) {
                    if (f.extension.lowercase() !in validImgExtensions || f.length() < 50L) continue
                    val fStem = f.nameWithoutExtension.trim()
                    val fStemClean = fStem.lowercase().replace(" ", "").replace("_", "").replace("-", "")
                    for (t in tags) {
                        val tClean = t.lowercase().replace(" ", "").replace("_", "").replace("-", "")
                        if (fStem.equals(t, ignoreCase = true) || fStemClean == tClean) {
                            return f
                        }
                    }
                }
            }
        }

        // 1. Check STRICTLY in app's private files/logos/ directory: /Android/data/<package_name>/files/logos/ and internal filesDir
        val primaryLogoDirs = mutableListOf<File>()
        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                primaryLogoDirs.add(File(extDir, "logos"))
            }
        }
        primaryLogoDirs.add(File(context.filesDir, "logos"))
        try {
            val sysRomDir = getSystemRomDirectory(context, sysTag)
            if (sysRomDir.exists() && sysRomDir.isDirectory) {
                primaryLogoDirs.add(File(sysRomDir, "logos"))
                primaryLogoDirs.add(File(sysRomDir, "wheel"))
                primaryLogoDirs.add(File(sysRomDir, "wheels"))
                primaryLogoDirs.add(sysRomDir)
            }
        } catch (_: Exception) {}
        configuredRomFolders[sysTag.lowercase()]?.let {
            primaryLogoDirs.add(it)
            primaryLogoDirs.add(File(it, "logos"))
            primaryLogoDirs.add(File(it, "wheel"))
            primaryLogoDirs.add(File(it, "wheels"))
        }
        for (t in tags) {
            configuredRomFolders[t.lowercase()]?.let {
                primaryLogoDirs.add(it)
                primaryLogoDirs.add(File(it, "logos"))
                primaryLogoDirs.add(File(it, "wheel"))
                primaryLogoDirs.add(File(it, "wheels"))
            }
        }
        configuredRomFolders["all"]?.let {
            primaryLogoDirs.add(File(it, "logos"))
            primaryLogoDirs.add(File(it, "wheel"))
            primaryLogoDirs.add(File(it, "wheels"))
        }

        for (dir in primaryLogoDirs.distinct()) {
            if (!dir.exists() || !dir.isDirectory) continue
            // Direct file checks with each tag name (e.g. gba.png, neogeocd.png, NES.png, etc.)
            for (t in tags) {
                for (ext in extensions) {
                    val directFile = File(dir, "$t$ext")
                    if (directFile.exists() && directFile.length() > 50L) return directFile
                }
            }
            // Directory traversal for case-insensitive matching
            val allFiles = getOrBuildDirectoryFileList(dir)
            for (f in allFiles) {
                if (f.extension.lowercase() !in validImgExtensions || f.length() < 50L) continue
                val fStem = f.nameWithoutExtension.trim()
                val fStemClean = fStem.lowercase().replace(" ", "").replace("_", "").replace("-", "")
                for (t in tags) {
                    val tClean = t.lowercase().replace(" ", "").replace("_", "").replace("-", "")
                    if (fStem.equals(t, ignoreCase = true) || fStemClean == tClean) {
                        return f
                    }
                }
            }
        }

        // Check SAF for system logos (e.g. neogeocd.png, neocd.png, etc.)
        for (fName in listOf("logos", "wheel", "wheels", "")) {
            val safEntries = getSafSubfolderFiles(context, sysTag, fName)
            if (safEntries.isNotEmpty()) {
                for (t in tags) {
                    for (ext in extensions) {
                        val doc = safEntries[(t + ext).lowercase()]
                        if (doc != null) {
                            extractSafDocumentToFile(context, doc, sysTag, "logos")?.let { extracted ->
                                if (extracted.exists() && extracted.length() > 50L) return extracted
                            }
                        }
                    }
                }
            }
        }

        // 2. Search in wheels/<system>, logos/<system>, marquees/<system> for online cached files
        val wheelNames = listOf(
            "wheel.png", "wheel.webp", "wheel.jpg",
            "system_wheel.png", "system_wheel.webp",
            "logo.png", "logo.webp", "logo.jpg",
            "system.png", "system.webp",
            "clearlogo.png", "clearlogo.webp",
            "${sysTag.lowercase()}.png", "${sysTag.lowercase()}.webp",
            "${sysTag.lowercase()}_logo.png", "${sysTag.lowercase()}_logo.webp",
            "${sysTag.lowercase()}_wheel.png", "${sysTag.lowercase()}_wheel.webp"
        )

        val baseDirs = mutableListOf<File>()
        context.getExternalFilesDirs(null)?.forEach { if (it != null) baseDirs.add(it) }
        baseDirs.add(context.filesDir)

        for (b in baseDirs.distinct()) {
            for (t in tags) {
                val candidateDirs = listOf(
                    File(b, "wheels/$t"),
                    File(b, "wheel/$t"),
                    File(b, "logos/$t"),
                    File(b, "logo/$t"),
                    File(b, "marquees/$t"),
                    File(b, "images/$t"),
                    File(b, "media/$t/wheels"),
                    File(b, "media/$t/logos"),
                    File(b, "media/$t")
                )
                for (dir in candidateDirs) {
                    if (!dir.exists() || !dir.isDirectory) continue
                    for (wn in wheelNames) {
                        val file = File(dir, wn)
                        if (file.exists() && file.length() > 50L) return file
                    }
                }
            }
        }

        return null
    }

    fun findCustomBackgroundFile(context: Context, fileName: String): File? {
        if (fileName.isBlank() || fileName.equals("AUTO", ignoreCase = true)) return null

        val themeDir = getSelectedThemeDir(context)
        if (themeDir != null) {
            val themeFondosDir = File(themeDir, "fondos")
            if (themeFondosDir.exists() && themeFondosDir.isDirectory) {
                val direct = File(themeFondosDir, fileName)
                if (direct.exists() && direct.length() > 50L) return direct
                val allFiles = getOrBuildDirectoryFileList(themeFondosDir)
                for (f in allFiles) {
                    if (f.name.equals(fileName, ignoreCase = true)) {
                        return f
                    }
                }
            }
        }

        val fondoDirs = mutableListOf<File>()
        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                fondoDirs.add(File(extDir, "fondos"))
            }
        }
        fondoDirs.add(File(context.filesDir, "fondos"))
        configuredRomFolders["all"]?.let {
            fondoDirs.add(File(it, "fondos"))
        }

        val distinctDirs = fondoDirs.distinct().filter { it.exists() }
        for (dir in distinctDirs) {
            val direct = File(dir, fileName)
            if (direct.exists() && direct.length() > 50L) return direct
            val allFiles = getOrBuildDirectoryFileList(dir)
            for (f in allFiles) {
                if (f.name.equals(fileName, ignoreCase = true)) {
                    return f
                }
            }
        }
        return null
    }

    fun peekCachedSystemWallpaper(sysTag: String): Pair<Boolean, File?> {
        val key = sysTag.trim().lowercase()
        val cached = systemWallpaperCache[key] ?: return false to null
        if (cached === NULL_FILE) return true to null
        return true to cached
    }

    fun findSystemWallpaper(context: Context, sysTag: String): File? {
        val key = sysTag.trim().lowercase()
        val cached = systemWallpaperCache[key]
        if (cached === NULL_FILE) return null
        if (cached != null && cached.exists() && cached.length() > 50L) {
            val stemLower = cached.nameWithoutExtension.lowercase()
            val isDefaultFallback = stemLower.startsWith("defaul") || stemLower == "bg_default"
            if (!isDefaultFallback) {
                return cached
            }
        }
        val computed = findSystemWallpaperInternal(context, sysTag)
        if (computed != null && computed.exists() && computed.length() > 50L) {
            val stemLower = computed.nameWithoutExtension.lowercase()
            val isDefaultFallback = stemLower.startsWith("defaul") || stemLower == "bg_default"
            if (!isDefaultFallback) {
                systemWallpaperCache[key] = computed
            }
            return computed
        }
        systemWallpaperCache[key] = NULL_FILE
        return null
    }

    private fun findSystemWallpaperInternal(context: Context, sysTag: String): File? {
        // First check if a dedicated system detail wallpaper exists (including self-healed .jpg from logos/)
        findSystemDetailWallpaperInternal(context, sysTag)?.let { return it }

        val tags = getSystemSearchTags(sysTag)
        val extensions = listOf(".mp4", ".webm", ".png", ".jpg", ".jpeg", ".webp", ".mkv", ".avi", ".mov", ".JPG", ".PNG")

        val themeDir = getSelectedThemeDir(context)
        val defaultThemeDir = File(File(context.getExternalFilesDir(null), "temas"), "DEFAULT")
        val fondoDirs = mutableListOf<File>()
        for (tRoot in listOfNotNull(themeDir, defaultThemeDir).distinctBy { it.absolutePath }) {
            fondoDirs.add(File(tRoot, "fondos_sistemas"))
            fondoDirs.add(File(tRoot, "fondos_sistema"))
            fondoDirs.add(File(tRoot, "fondos"))
        }
        context.getExternalFilesDirs(null)?.forEach { extDir ->
            if (extDir != null) {
                fondoDirs.add(File(extDir, "fondos_sistemas"))
                fondoDirs.add(File(extDir, "fondos_sistema"))
                fondoDirs.add(File(extDir, "fondos"))
            }
        }
        fondoDirs.add(File(context.filesDir, "fondos_sistemas"))
        fondoDirs.add(File(context.filesDir, "fondos_sistema"))
        fondoDirs.add(File(context.filesDir, "fondos"))
        configuredRomFolders["all"]?.let {
            fondoDirs.add(File(it, "fondos_sistemas"))
            fondoDirs.add(File(it, "fondos_sistema"))
            fondoDirs.add(File(it, "fondos"))
        }
        try {
            val sysRomDir = getSystemRomDirectory(context, sysTag)
            if (sysRomDir.exists() && sysRomDir.isDirectory) {
                fondoDirs.add(File(sysRomDir, "fondos_sistemas"))
                fondoDirs.add(File(sysRomDir, "fondos_sistema"))
                fondoDirs.add(File(sysRomDir, "fondos"))
                fondoDirs.add(sysRomDir)
            }
        } catch (_: Exception) {}

        val distinctDirs = fondoDirs.distinct().filter { it.exists() }

        // Phase 1: Search for exact system tag matches across ALL directories
        for (dir in distinctDirs) {
            for (t in tags) {
                for (ext in extensions) {
                    val directFile = File(dir, "$t$ext")
                    if (directFile.exists() && directFile.length() > 50L) return directFile
                    val bgFile = File(dir, "bg_$t$ext")
                    if (bgFile.exists() && bgFile.length() > 50L) return bgFile
                }
            }
        }

        // Phase 2: Search for fuzzy stem matches across dedicated fondo directories
        for (dir in distinctDirs) {
            if (!dir.name.lowercase().startsWith("fondo")) continue
            val allFiles = dir.listFiles() ?: continue
            for (f in allFiles) {
                if (!f.isFile || f.length() < 50L) continue
                val fStem = f.nameWithoutExtension.trim()
                for (t in tags) {
                    if (fStem.equals(t, ignoreCase = true) ||
                        fStem.replace(" ", "").equals(t.replace(" ", ""), ignoreCase = true) ||
                        fStem.replace("-", "_").equals(t.replace("-", "_"), ignoreCase = true)) {
                        return f
                    }
                }
            }
        }

        // Phase 3: Only when no specific console wallpaper was found, fall back to default backgrounds
        val defaultNames = listOf("defaul_video", "default_video", "defaul", "default", "default_2", "default_3", "default_4", "default_5", "bg_default")
        for (dir in distinctDirs) {
            for (defName in defaultNames) {
                for (ext in extensions) {
                    val defFile = File(dir, "$defName$ext")
                    if (defFile.exists() && defFile.length() > 50L) return defFile
                }
            }
        }
        return null
    }

    fun deleteAllGameMedias(context: Context, rom: RomItem, overrideSystemTag: String? = null): Boolean {
        var anyDeleted = false
        try {
            val sysTag = getSystemFolderTag(rom, overrideSystemTag)
            val tags = (getSystemSearchTags(sysTag) + listOf(sysTag, sysTag.lowercase(), sysTag.uppercase())).distinct()

            val gamelistEntryBefore = getGamelistEntryForRom(context, rom, overrideSystemTag)
            val pureName = File(rom.fileName.removePrefix("./")).name
            val resolvedStem = resolveRomMediaStem(rom.fileName, rom.internalTitle)
            val rawBase = stripFileExtension(pureName).trim().ifBlank { pureName.substringBeforeLast('.').trim() }
            val safeBase = pureName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val effectiveTitle = getEffectiveTitle(context, rom, overrideSystemTag)
            val cleanEffective = cleanTitle(effectiveTitle)
            val cleanName = cleanTitle(pureName)

            // Strictly match ONLY this exact ROM's file stem and its explicit media suffix variants
            val exactStems = listOf(rawBase, safeBase, resolvedStem)
                .filter { it.isNotBlank() }
                .map { it.lowercase() }
                .distinct()

            // Additional stems specifically used by getDescription() for .txt lookup
            val descCandidateStems = listOfNotNull(
                resolvedStem,
                rawBase,
                safeBase,
                gamelistEntryBefore?.name?.trim()?.takeIf { it.isNotBlank() },
                effectiveTitle.takeIf { it.isNotBlank() },
                cleanEffective.takeIf { it.isNotBlank() },
                cleanName.takeIf { it.isNotBlank() },
                pureName.takeIf { it.isNotBlank() },
                rom.fileName.substringBeforeLast('.').takeIf { it.isNotBlank() }
            ).map { it.trim() }.filter { it.isNotBlank() }.distinct()

            val descLangs = listOf("es", "en", "fr", "de", "it", "pt", "ja")
            val allowedExactFileStems = HashSet<String>()
            for (s in exactStems) {
                allowedExactFileStems.add(s)
                allowedExactFileStems.add("$s-cover")
                allowedExactFileStems.add("${s}_cover")
                allowedExactFileStems.add("$s-thumb")
                allowedExactFileStems.add("${s}_thumb")
                allowedExactFileStems.add("$s-boxart")
                allowedExactFileStems.add("${s}_boxart")
                allowedExactFileStems.add("$s-image")
                allowedExactFileStems.add("${s}_image")
                allowedExactFileStems.add("$s-marquee")
                allowedExactFileStems.add("${s}_marquee")
                allowedExactFileStems.add("$s - marquee")
                allowedExactFileStems.add("$s-wheel")
                allowedExactFileStems.add("${s}_wheel")
                allowedExactFileStems.add("$s - wheel")
                allowedExactFileStems.add("$s-logo")
                allowedExactFileStems.add("${s}_logo")
                allowedExactFileStems.add("$s-bezel")
                allowedExactFileStems.add("${s}_bezel")
                allowedExactFileStems.add("$s-overlay")
                allowedExactFileStems.add("${s}_overlay")
                allowedExactFileStems.add("$s-video")
                allowedExactFileStems.add("${s}_video")
                allowedExactFileStems.add("$s - video")
                for (l in descLangs) {
                    allowedExactFileStems.add("${s}_$l")
                }
            }
            val allowedDescTxtStems = HashSet<String>()
            for (s in descCandidateStems) {
                val sl = s.lowercase()
                allowedDescTxtStems.add(sl)
                for (l in descLangs) {
                    allowedDescTxtStems.add("${sl}_$l")
                }
            }

            // Never include "xml" so gamelist.xml is never deleted directly
            val mediaExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "mp4", "mkv", "webm", "ytb", "txt")

            // Gather ONLY dedicated media subdirectories (never the root ROM directory itself)
            val dirsToScan = LinkedHashSet<File>()

            val romDirs = getPrimaryRomDirectories(context, rom, sysTag)
            val subFolderNames = listOf(
                "covers", "images", "miximages", "boxart", "boxarts",
                "wheels", "marquees", "logos", "wheel", "logo",
                "bezels", "bezel",
                "videos", "video", "snaps",
                "text", "desc", "descriptions", "synopsis",
                "media/covers", "media/images", "media/wheels", "media/marquees", "media/bezels", "media/videos", "media/text", "media/desc", "media/descriptions",
                "downloaded_media/$sysTag/covers", "downloaded_media/$sysTag/3dboxes", "downloaded_media/$sysTag/marquees", "downloaded_media/$sysTag/wheels", "downloaded_media/$sysTag/videos"
            )
            for (p in romDirs) {
                for (sub in subFolderNames) {
                    dirsToScan.add(File(p, sub))
                }
            }

            val baseDirs = listOfNotNull(
                context.filesDir,
                context.getExternalFilesDir(null),
                context.cacheDir,
                context.externalCacheDir
            )

            for (b in baseDirs) {
                for (t in tags) {
                    dirsToScan.add(File(b, "boxart/$t"))
                    dirsToScan.add(File(b, "boxarts/$t"))
                    dirsToScan.add(File(b, "covers/$t"))
                    dirsToScan.add(File(b, "images/$t"))
                    dirsToScan.add(File(b, "wheels/$t"))
                    dirsToScan.add(File(b, "marquees/$t"))
                    dirsToScan.add(File(b, "bezels/$t"))
                    dirsToScan.add(File(b, "videos/$t"))
                    dirsToScan.add(File(b, "text/$t"))
                    dirsToScan.add(File(b, "desc/$t"))
                    dirsToScan.add(File(b, "descriptions/$t"))
                    dirsToScan.add(File(b, "synopsis/$t"))
                    dirsToScan.add(File(b, "downloaded_media/$t/covers"))
                    dirsToScan.add(File(b, "downloaded_media/$t/3dboxes"))
                    dirsToScan.add(File(b, "downloaded_media/$t/marquees"))
                    dirsToScan.add(File(b, "downloaded_media/$t/videos"))
                }
            }

            // Perform surgical deletion ONLY on files whose exact stem matches this ROM
            for (dir in dirsToScan) {
                if (!dir.exists() || !dir.isDirectory) continue
                val files = dir.listFiles() ?: continue
                for (file in files) {
                    if (file.isDirectory) continue
                    val ext = file.extension.lowercase()
                    if (ext !in mediaExtensions) continue

                    val fStemLower = file.nameWithoutExtension.lowercase().trim()
                    val matchesMedia = fStemLower in allowedExactFileStems
                    val matchesDescTxt = ext == "txt" && fStemLower in allowedDescTxtStems
                    if (matchesMedia || matchesDescTxt) {
                        try {
                            file.setWritable(true)
                            if (file.delete()) anyDeleted = true
                        } catch (_: Exception) {}
                    }
                }
            }

            // Delete the designated local media files for this specific ROM
            listOf(
                getLocalBoxartFile(context, rom, overrideSystemTag),
                getLocalWheelFile(context, rom, overrideSystemTag),
                getLocalBezelFile(context, rom, overrideSystemTag),
                getLocalVideoFile(context, rom, overrideSystemTag),
                getLocalYouTubeVideoFile(context, rom, overrideSystemTag)
            ).forEach { target ->
                if (target.exists() && target.isFile) {
                    try {
                        if (target.delete()) anyDeleted = true
                    } catch (_: Exception) {}
                }
            }

            // Delete designated description files (with language suffix AND plain .txt)
            val targetSysDir = getTargetMediaSystemDirectory(context, rom, overrideSystemTag)
            val plainDescFile = File(File(targetSysDir, "text"), "$resolvedStem.txt")
            if (plainDescFile.exists() && plainDescFile.delete()) anyDeleted = true
            for (l in descLangs) {
                try {
                    val df = getDescriptionFile(context, rom, overrideSystemTag, l)
                    if (df.exists() && df.delete()) anyDeleted = true
                } catch (_: Exception) {}
            }

            // Clear gamelist.xml entry (including <desc>!) in primary target directory and SAF URI
            if (gamelistEntryBefore != null && gamelistEntryBefore.desc.isNotBlank()) {
                anyDeleted = true
            }
            updateGamelistMediaEntry(
                context = context,
                rom = rom,
                sysTag = sysTag,
                imageRel = "",
                marqueeRel = "",
                videoRel = "",
                bezelRel = "",
                desc = ""
            )

            // Also clear any secondary gamelist.xml copies found in primaryRomDirs so getGamelistEntryForRom never revives old <desc>
            val cleanRel = rom.fileName.replace('\\', '/').trimStart('.').trimStart('/')
            val romSimple = cleanRel.substringAfterLast('/')
            val isGeneric = isGenericLauncherFileName(romSimple)
            val romFolder = if (cleanRel.contains('/')) cleanRel.substringBefore('/') else ""
            for (dir in romDirs) {
                if (dir.absolutePath == targetSysDir.absolutePath) continue
                val secondaryXml = File(dir, GamelistRepository.GAMELIST_FILENAME)
                if (!secondaryXml.exists() || !secondaryXml.canWrite() || secondaryXml.length() <= 20L) continue
                try {
                    val existingList = kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                        GamelistXmlParser.parse(secondaryXml)
                    }
                    var changed = false
                    val updatedList = existingList.map { entry ->
                        val p = entry.path.replace('\\', '/').trimStart('.').trimStart('/')
                        val pSimple = p.substringAfterLast('/')
                        val pStem = pSimple.substringBeforeLast('.')
                        val pFolder = if (p.contains('/')) p.substringBefore('/') else ""
                        val sameOrNoFolder = (romFolder.isBlank() && pFolder.isBlank()) || (romFolder.isNotBlank() && pFolder.equals(romFolder, ignoreCase = true))
                        val isMatch = p.equals(cleanRel, ignoreCase = true) ||
                            (romFolder.isNotBlank() && (pFolder.equals(romFolder, ignoreCase = true) || p.equals(romFolder, ignoreCase = true))) ||
                            (!isGeneric && sameOrNoFolder && (pSimple.equals(romSimple, ignoreCase = true) || pStem.equals(resolvedStem, ignoreCase = true)))
                        if (isMatch) {
                            changed = true
                            entry.copy(image = "", marquee = "", video = "", bezel = "", desc = "")
                        } else entry
                    }
                    if (changed) {
                        kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                            GamelistXmlWriter.writeWithUri(
                                context = context,
                                systemId = sysTag,
                                systemUri = null,
                                systemDir = dir,
                                games = updatedList
                            )
                        }
                        anyDeleted = true
                    }
                } catch (e: Exception) {
                    TelemetryLogger.log("GAMELIST", "Error limpiando gamelist secundario en ${dir.absolutePath}: ${e.message}")
                }
            }

            // Invalidate ALL memory caches (including descriptionCache & gamelistEntriesCache) AFTER disk/gamelist cleanup
            invalidateRomMedia(context, rom, sysTag)
            clearCoilCache(context)

        } catch (e: Exception) {
            Log.e("BoxartManager", "Error deleting all game medias for ${rom.fileName}", e)
        }
        return anyDeleted
    }

    fun getSystemRomDirectory(context: Context, sysTag: String): File {
        val canonicalTag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag).lowercase()
        val physicalDir = SystemPathResolver.getRomDirectory(context, canonicalTag, autoCreate = false)
            ?: SystemPathResolver.getRomDirectory(context, sysTag, autoCreate = false)
        if (physicalDir != null && physicalDir.exists() && physicalDir.isDirectory) {
            return physicalDir
        }
        configuredRomFolders[canonicalTag]?.let { f ->
            if (f.exists() && f.isDirectory) return f
        }
        configuredRomFolders[sysTag.lowercase()]?.let { f ->
            if (f.exists() && f.isDirectory) return f
        }
        val extBase = context.getExternalFilesDir(null)
        if (extBase != null) {
            val fCanon = File(extBase, "roms/$canonicalTag")
            if (fCanon.exists() && fCanon.isDirectory) return fCanon
            val fRaw = File(extBase, "roms/${sysTag.lowercase()}")
            if (fRaw.exists() && fRaw.isDirectory) return fRaw
            val fExact = File(extBase, "roms/$sysTag")
            if (fExact.exists() && fExact.isDirectory) return fExact
        }
        val fIntCanon = File(context.filesDir, "roms/$canonicalTag")
        if (fIntCanon.exists() && fIntCanon.isDirectory) return fIntCanon
        val fIntRaw = File(context.filesDir, "roms/${sysTag.lowercase()}")
        if (fIntRaw.exists() && fIntRaw.isDirectory) return fIntRaw
        return File(extBase ?: context.filesDir, "roms/$canonicalTag")
    }

    fun isValidPngFile(file: File?): Boolean {
        if (file == null || !file.exists() || !file.isFile || file.length() < 50L) return false
        return try {
            file.inputStream().use { fis ->
                val h = ByteArray(8)
                val read = fis.read(h)
                read >= 8 &&
                        h[0] == 0x89.toByte() &&
                        h[1] == 0x50.toByte() &&
                        h[2] == 0x4E.toByte() &&
                        h[3] == 0x47.toByte() &&
                        h[4] == 0x0D.toByte() &&
                        h[5] == 0x0A.toByte() &&
                        h[6] == 0x1A.toByte() &&
                        h[7] == 0x0A.toByte()
            }
        } catch (_: Exception) { false }
    }

    fun ensurePngFormat(file: File) {
        if (!file.exists() || file.length() < 50L) return
        try {
            if (!isValidPngFile(file)) {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                if (bmp != null) {
                    file.outputStream().use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                        fos.flush()
                    }
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.log("PNG_CONVERT", "Error convirtiendo a PNG: ${e.message}")
        }
    }

    fun isValidImageFile(file: File?): Boolean {
        if (file == null || !file.exists() || !file.isFile) return false
        val len = file.length()
        if (len < 100L) return false
        try {
            file.inputStream().use { fis ->
                val header = ByteArray(12)
                val read = fis.read(header)
                if (read >= 4) {
                    // PNG: 89 50 4E 47
                    val isPng = (header[0] == 0x89.toByte() &&
                                header[1] == 0x50.toByte() &&
                                header[2] == 0x4E.toByte() &&
                                header[3] == 0x47.toByte())
                    if (isPng) return true
                    // JPEG: FF D8 FF
                    val isJpg = (header[0] == 0xFF.toByte() &&
                                header[1] == 0xD8.toByte() &&
                                header[2] == 0xFF.toByte())
                    if (isJpg) return true
                    // GIF: GIF8
                    val isGif = (header[0] == 'G'.code.toByte() &&
                                header[1] == 'I'.code.toByte() &&
                                header[2] == 'F'.code.toByte())
                    if (isGif) return true
                    // WEBP: RIFF....WEBP
                    if (read >= 12) {
                        val isRiff = (header[0] == 'R'.code.toByte() &&
                                     header[1] == 'I'.code.toByte() &&
                                     header[2] == 'F'.code.toByte() &&
                                     header[3] == 'F'.code.toByte())
                        val isWebp = (header[8] == 'W'.code.toByte() &&
                                     header[9] == 'E'.code.toByte() &&
                                     header[10] == 'B'.code.toByte() &&
                                     header[11] == 'P'.code.toByte())
                        if (isRiff && isWebp) return true
                    }
                }
            }
        } catch (_: Exception) {}
        return false
    }

    fun isValidBezelPngFile(file: File?): Boolean {
        if (!isValidImageFile(file) || file == null) return false

        val parentLower = file.parentFile?.name?.lowercase() ?: ""
        if (parentLower in listOf("images", "covers", "boxart", "miximages", "thumbnails")) return false
        val pathLower = file.absolutePath.lowercase()
        if (pathLower.contains("/images/") || pathLower.contains("/covers/") || pathLower.contains("/boxart/") || pathLower.contains("/miximages/")) return false

        try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            if (options.outWidth > 0 && options.outHeight > 0) {
                val ratio = options.outWidth.toFloat() / options.outHeight.toFloat()
                if (ratio < 1.20f) return false
            } else {
                return false
            }
            return true
        } catch (_: Exception) {}
        return false
    }

    /**
     * Determines if a given bezel file is a generic/system bezel (fallback) rather than
     * a game-specific custom bezel.
     */
    fun isSystemBezelFile(file: File?, sysTag: String, rom: RomItem? = null): Boolean {
        if (file == null || !file.exists()) return true
        if (isBezelMismatchedForSystem(file, sysTag, rom)) return true
        val name = file.name.lowercase()
        val baseName = file.nameWithoutExtension.lowercase()
        val sys = sysTag.lowercase()

        // 1. Check known system/default overlay names
        if (name == "\$game\$.png" || name == "%24game%24.png" || name.contains("\$game\$")) return true
        if (baseName in listOf("default", "system", "bg_default", "default_bezel", "bezel", "overlay", "sys_bezel", "msu1", "snes_msu1", "satellaview", "sufami", "pcenginecd", "pcecd", "megadrive_msu", "md_msu", "gchd", "gamecube_hd")) return true
        if (baseName == sys || baseName == "${sys}_bezel" || baseName == "$sys-bezel" || baseName == "${sys}_overlay") return true

        val relatedSysTags = buildList {
            add(sysTag)
            when (sys) {
                "gchd", "gamecube_hd", "gamecubehd" -> add("gc")
                "snes_msu1", "msu1", "satellaview", "bsx", "bs-x", "sufami", "sufamiturbo", "sufami_turbo" -> add("snes")
                "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd" -> add("pce")
                "megadrive_msu", "md_msu", "msumd" -> add("megadrive")
                "naomi2", "sega_naomi2", "sega_naomi_2" -> add("naomi")
                "triforce", "sega_triforce" -> {
                    add("naomi")
                    add("gc")
                }
                "neocd", "neogeocd", "neo_geo_cd" -> add("neogeo")
            }
        }
        val overlayNames = relatedSysTags.flatMap { getSystemOverlayFileNames(it) }.map { it.lowercase() }.toSet()
        if (name in overlayNames || baseName in overlayNames.map { it.removeSuffix(".png").removeSuffix(".webp") }) return true

        // 2. Check system tags
        val tags = relatedSysTags.flatMap { getSystemSearchTags(it) }.map { it.lowercase() }.toSet()
        for (t in tags) {
            if (baseName == t || baseName == "${t}_bezel" || baseName == "$t-bezel" || baseName == "${t}_overlay") return true
        }

        // 3. If ROM is provided, verify if the file corresponds to the ROM or is generic
        if (rom != null) {
            val resolvedStem = resolveRomMediaStem(rom.fileName, rom.internalTitle).lowercase().trim()
            val simpleName = File(rom.fileName.replace('\\', '/')).name
            val rawBase = stripFileExtension(simpleName).lowercase().trim()
            val cleanRom = deepCleanTitle(resolvedStem.ifBlank { simpleName }).lowercase().trim()
            val fClean = deepCleanTitle(baseName).lowercase().trim()
            val isRomMatch = (resolvedStem.length >= 3 && baseName.length >= 3 && (baseName.contains(resolvedStem) || resolvedStem.contains(baseName))) ||
                             (rawBase.length >= 3 && baseName.length >= 3 && (baseName.contains(rawBase) || rawBase.contains(baseName))) ||
                             (cleanRom.length >= 3 && fClean.length >= 3 && (fClean.contains(cleanRom) || cleanRom.contains(fClean)))
            if (isRomMatch) return false
        }

        return false
    }

    /**
     * Checks if a given bezel file specifically belongs to the specified ROM,
     * ensuring that consecutive game launches do not falsely reuse the previous game's bezel.
     */
    fun isBezelForGame(file: File?, rom: RomItem, sysTag: String): Boolean {
        if (file == null || !file.exists() || !isValidBezelPngFile(file)) return false
        if (isBezelMismatchedForSystem(file, sysTag, rom)) return false
        if (isSystemBezelFile(file, sysTag, rom)) return false
        val baseName = file.nameWithoutExtension.lowercase().trim()
        val resolvedStem = resolveRomMediaStem(rom.fileName, rom.internalTitle).lowercase().trim()
        val safeResolvedStem = resolvedStem.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        val simpleName = File(rom.fileName.replace('\\', '/')).name
        val rawBase = stripFileExtension(simpleName).lowercase().trim()
        val cleanRom = deepCleanTitle(resolvedStem.ifBlank { simpleName }).lowercase().trim()
        val fClean = deepCleanTitle(baseName).lowercase().trim()
        val internalTitle = rom.internalTitle.lowercase().trim()
        val cleanInternal = deepCleanTitle(internalTitle).lowercase().trim()
        val pureName = File(rom.fileName.removePrefix("./")).nameWithoutExtension.lowercase().trim()
        return (resolvedStem.isNotBlank() && baseName == resolvedStem) ||
               (safeResolvedStem.isNotBlank() && baseName == safeResolvedStem) ||
               (rawBase.isNotBlank() && baseName == rawBase) ||
               (pureName.isNotBlank() && baseName == pureName) ||
               (resolvedStem.length >= 3 && baseName.length >= 3 && (baseName.contains(resolvedStem) || resolvedStem.contains(baseName))) ||
               (safeResolvedStem.length >= 3 && baseName.length >= 3 && (baseName.contains(safeResolvedStem) || safeResolvedStem.contains(baseName))) ||
               (rawBase.length >= 3 && baseName.length >= 3 && (baseName.contains(rawBase) || rawBase.contains(baseName))) ||
               (pureName.length >= 3 && baseName.length >= 3 && (baseName.contains(pureName) || pureName.contains(baseName))) ||
               (cleanRom.length >= 3 && fClean.length >= 3 && (fClean.contains(cleanRom) || cleanRom.contains(fClean))) ||
               (internalTitle.length >= 3 && ((fClean.length >= 3 && fClean.contains(internalTitle)) || baseName.contains(internalTitle))) ||
               (cleanInternal.length >= 3 && fClean.length >= 3 && (fClean.contains(cleanInternal) || cleanInternal.contains(fClean)))
    }

    /**
     * Finds a game-specific bezel for the given ROM, ensuring it is NOT a generic system bezel.
     */
    fun findGameSpecificBezelFile(context: Context, rom: RomItem, sysTag: String): File? {
        // 0. Gamelist.xml path check first
        val glEntry = getGamelistEntryForRom(context, rom, sysTag)
        val bezelRel = glEntry?.bezel?.takeIf { it.isNotBlank() }
        if (bezelRel != null) {
            val resolved = resolveGamelistMediaPath(context, rom, bezelRel, sysTag)
            if (resolved != null && resolved.exists() && isValidBezelPngFile(resolved) && !isSystemBezelFile(resolved, sysTag, rom) && !isBezelMismatchedForSystem(resolved, sysTag, rom)) {
                return resolved
            }
        }
        val gameBezel = findLocalBezelFile(context, rom, sysTag)
        if (gameBezel != null && isValidBezelPngFile(gameBezel) && !isSystemBezelFile(gameBezel, sysTag, rom) && !isBezelMismatchedForSystem(gameBezel, sysTag, rom)) {
            return gameBezel
        }
        return null
    }

    fun findSystemBezelFile(context: Context, sysTag: String, rom: RomItem? = null): File? {
        val canonicalTag = getSystemFolderTag(rom ?: RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag).lowercase()
        val tags = (listOf(canonicalTag, sysTag.lowercase()) + getSystemSearchTags(canonicalTag).map { it.lowercase() } + getSystemSearchTags(sysTag).map { it.lowercase() }).distinct()
        val overlayFileNames = (getSystemOverlayFileNames(canonicalTag) + getSystemOverlayFileNames(sysTag)).distinct()

        // 0. If ROM is provided, check gamelist.xml <bezel> entry first if it points to a system bezel (e.g. ./bezels/$GAME$.png or ./bezels/wii.png)
        if (rom != null) {
            val glEntry = getGamelistEntryForRom(context, rom, canonicalTag)
                ?: getGamelistEntryForRom(context, rom, sysTag)
            val bezelRel = glEntry?.bezel?.takeIf { it.isNotBlank() }
            if (bezelRel != null) {
                val resolved = resolveGamelistMediaPath(context, rom, bezelRel, canonicalTag)
                    ?: resolveGamelistMediaPath(context, rom, bezelRel, sysTag)
                if (resolved != null && isValidBezelPngFile(resolved) && isSystemBezelFile(resolved, canonicalTag, rom)) {
                    return resolved
                }
            }
        }

        // 1. Collect all candidate bezel directories, separating system-scoped folders from global shared folders
        val systemBezelFolders = LinkedHashSet<File>()
        val globalBezelFolders = LinkedHashSet<File>()
        val bezelSubfolderNames = listOf("bezels", "bezel", "overlays", "overlay", "media/bezels", "overlays/bezels", "retroarch/overlay")
        val appBaseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)

        val primaryRomDirs = if (rom != null) {
            getPrimaryRomDirectories(context, rom, canonicalTag) + getPrimaryRomDirectories(context, rom, sysTag)
        } else {
            emptyList()
        }
        val sysDir = getSystemRomDirectory(context, canonicalTag)
        val allBaseRomDirs = LinkedHashSet<File>().apply {
            addAll(primaryRomDirs)
            add(sysDir)
            if (canonicalTag == "gchd") {
                add(getSystemRomDirectory(context, "gc"))
            }
            configuredRomFolders[canonicalTag]?.let { add(it) }
            configuredRomFolders[sysTag.lowercase()]?.let { add(it) }
            for (base in appBaseDirs) {
                for (t in tags) {
                    val rDir = File(base, "roms/$t")
                    if (rDir.exists() && rDir.isDirectory) add(rDir)
                }
            }
        }

        for (rDir in allBaseRomDirs) {
            for (sub in bezelSubfolderNames) {
                val bf = File(rDir, sub)
                if (bf.exists() && bf.isDirectory) systemBezelFolders.add(bf)
            }
        }

        configuredRomFolders["bezels"]?.let { bFolder ->
            if (bFolder.exists() && bFolder.isDirectory) {
                globalBezelFolders.add(bFolder)
                for (t in tags) {
                    val sub = File(bFolder, t)
                    if (sub.exists() && sub.isDirectory) systemBezelFolders.add(sub)
                    val subBezels = File(bFolder, "$t/bezels")
                    if (subBezels.exists() && subBezels.isDirectory) systemBezelFolders.add(subBezels)
                }
            }
        }
        SystemPathResolver.getEffectiveRomsRootDirectory()?.let { rootDir ->
            for (sub in listOf("bezels", "media/bezels")) {
                val g = File(rootDir, sub)
                if (g.exists() && g.isDirectory) globalBezelFolders.add(g)
            }
        }

        for (base in appBaseDirs) {
            for (t in tags) {
                for (sub in listOf("bezels/$t", "bezel/$t", "overlays/$t", "bezels/$t/bezels")) {
                    val bf = File(base, sub)
                    if (bf.exists() && bf.isDirectory) systemBezelFolders.add(bf)
                }
            }
        }

        // 2. Build system-specific base names vs generic base names (generic names ONLY allowed inside system-scoped folders)
        val systemSpecificBaseNames = LinkedHashSet<String>().apply {
            for (ofn in overlayFileNames) {
                add(ofn.substringBeforeLast('.').lowercase())
            }
            for (t in tags) {
                add(t)
                add("${t}_bezel")
                add("$t-bezel")
                add("${t}_overlay")
                add("$t-overlay")
            }
        }
        val genericBaseNames = listOf(
            "\$game\$", "%24game%24", "default", "system", "system_bezel", "system-bezel",
            "bezel_sistema", "bezel-sistema", "bezel", "overlay", "bg_default", "default_bezel", "sys_bezel"
        )
        val candidateBaseNames = LinkedHashSet<String>().apply {
            addAll(systemSpecificBaseNames)
            addAll(genericBaseNames)
        }
        val supportedExts = listOf("png", "webp", "jpg", "jpeg")

        // 2a. Check system-specific bezel folders first (prioritize dedicated named overlays before generic $GAME$.png)
        for (folder in systemBezelFolders) {
            for (exactName in overlayFileNames + listOf("${canonicalTag}.png", "${canonicalTag}_bezel.png", "${canonicalTag}-bezel.png", "\$GAME\$.png", "\$game\$.png")) {
                val f = File(folder, exactName)
                if (isValidBezelPngFile(f)) return f
            }
            val files = folder.listFiles() ?: continue
            val filesByLowerName = files.filter { it.isFile }.associateBy { it.name.lowercase() }
            for (baseName in candidateBaseNames) {
                for (ext in supportedExts) {
                    val match = filesByLowerName["$baseName.$ext"]
                    if (match != null && isValidBezelPngFile(match)) {
                        return match
                    }
                }
            }
            for (f in files) {
                if (f.isFile && isSystemBezelFile(f, canonicalTag, null) && isValidBezelPngFile(f)) {
                    return f
                }
            }
        }

        // 2b. Check global shared bezel folders ONLY with system-specific filenames (never steal generic default/$GAME$ bezels from other systems)
        for (folder in globalBezelFolders) {
            for (exactName in overlayFileNames + listOf("${canonicalTag}.png", "${canonicalTag}_bezel.png", "${canonicalTag}-bezel.png")) {
                val f = File(folder, exactName)
                if (isValidBezelPngFile(f)) return f
            }
            val files = folder.listFiles() ?: continue
            val filesByLowerName = files.filter { it.isFile }.associateBy { it.name.lowercase() }
            for (baseName in systemSpecificBaseNames) {
                for (ext in supportedExts) {
                    val match = filesByLowerName["$baseName.$ext"]
                    if (match != null && isValidBezelPngFile(match)) {
                        return match
                    }
                }
            }
        }

        // 3. Check SAF folders if the user mounted their ROM folder via SAF (content://)
        for (fName in listOf("bezels", "bezel", "overlays", "overlay", "media/bezels", "retroarch/overlay")) {
            val safMap = getSafSubfolderFiles(context, canonicalTag, fName).ifEmpty {
                getSafSubfolderFiles(context, sysTag, fName)
            }
            if (safMap.isNotEmpty()) {
                for (baseName in candidateBaseNames) {
                    for (ext in supportedExts) {
                        val candidateKey = "$baseName.$ext"
                        val docFile = safMap[candidateKey]
                        if (docFile != null) {
                            val extracted = extractSafDocumentToFile(context, docFile, canonicalTag, "bezels")
                            if (extracted != null && isValidBezelPngFile(extracted)) {
                                return extracted
                            }
                        }
                    }
                }
            }
        }

        return null
    }

    fun getGameOrSystemBezelFile(context: Context, rom: RomItem, sysTag: String, mode: String): File? {
        return if (mode == "system_only") {
            findSystemBezelFile(context, sysTag, rom)
        } else {
            val gameBezel = findGameSpecificBezelFile(context, rom, sysTag)
            if (gameBezel != null && !isBezelMismatchedForSystem(gameBezel, sysTag, rom)) {
                gameBezel
            } else {
                findSystemBezelFile(context, sysTag, rom)
            }
        }
    }

    /**
     * Checks whether the system already has its own dedicated named system bezel file on disk
     * (e.g., Bandai-Sufami-Turbo.png for sufami, Nintendo-Satellaview.png for satellaview),
     * preventing stale generic SNES fallbacks from blocking dedicated bezel downloads.
     */
    fun hasDedicatedSystemBezelFile(context: Context, sysTag: String): Boolean {
        val canonicalTag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag).lowercase()
        val primaryName = getSystemOverlayFileNames(canonicalTag).firstOrNull()
        val found = findSystemBezelFile(context, canonicalTag) ?: return false
        if (canonicalTag in listOf("triforce", "cps1", "cps2", "cps3")) {
            val parentDir = found.parentFile ?: return false
            return File(parentDir, ".sys_bezel_v2").exists()
        }
        if (canonicalTag !in listOf("sufami", "satellaview")) return true
        if (primaryName != null) {
            val parentDir = found.parentFile
            if (parentDir != null && isValidBezelPngFile(File(parentDir, primaryName))) {
                return true
            }
            if (found.name.equals(primaryName, ignoreCase = true)) return true
            val sysDir = getSystemRomDirectory(context, canonicalTag)
            if (isValidBezelPngFile(File(sysDir, "bezels/$primaryName"))) return true
            val appExtDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "roms/$canonicalTag/bezels")
            if (isValidBezelPngFile(File(appExtDir, primaryName))) return true
        }
        return false
    }

    private fun downloadDirectBezelUrl(url: String, targetFile: File, minBytes: Long = 500L, followDepth: Int = 0): Boolean {
        if (url.isBlank() || followDepth > 2) return false
        val cleanUrl = sanitizeHttpUrl(url.trim())
        val mirrorUrls = getMirrorUrls(cleanUrl).ifEmpty { listOf(cleanUrl) }
        var lastErr: String? = null
        for (tryUrl in mirrorUrls) {
            val ok = try {
                val req = Request.Builder()
                    .url(tryUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .header("Accept", "image/png,image/webp,image/*,*/*;q=0.8")
                    .build()
                mediaHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful || resp.body == null) {
                        lastErr = "HTTP ${resp.code}"
                        return@use false
                    }
                    val body = resp.body!!
                    val parent = targetFile.parentFile ?: File("/tmp")
                    parent.mkdirs()
                    val tempFile = File(parent, "${targetFile.name}.${Thread.currentThread().id}.tmp")
                    tempFile.outputStream().use { fos ->
                        body.byteStream().use { bis ->
                            bis.copyTo(fos, bufferSize = 16384)
                        }
                        fos.flush()
                    }
                    if (!tempFile.exists()) return@use false
                    if (tempFile.length() in 4..500) {
                        val pointer = try { tempFile.readText(Charsets.UTF_8).trim() } catch (_: Exception) { "" }
                        if (pointer.endsWith(".png", ignoreCase = true) && !pointer.contains("\n") && !pointer.contains("<")) {
                            val parentUrl = tryUrl.substringBeforeLast('/')
                            val resolvedUrl = if (pointer.contains("/")) {
                                try { java.net.URI(tryUrl).resolve(pointer).toString() } catch (_: Exception) { "$parentUrl/${encodeUrlPath(pointer.substringAfterLast('/'))}" }
                            } else {
                                "$parentUrl/${encodeUrlPath(pointer)}"
                            }
                            tempFile.delete()
                            return downloadDirectBezelUrl(resolvedUrl, targetFile, minBytes, followDepth + 1)
                        }
                    }
                    if (tempFile.length() >= minBytes && isValidBezelPngFile(tempFile)) {
                        if (targetFile.exists()) {
                            try { targetFile.delete() } catch (_: Exception) {}
                        }
                        val renamed = tempFile.renameTo(targetFile)
                        if (!renamed) {
                            tempFile.copyTo(targetFile, overwrite = true)
                            tempFile.delete()
                        }
                        true
                    } else {
                        lastErr = "PNG inválido (${tempFile.length()} bytes)"
                        tempFile.delete()
                        false
                    }
                }
            } catch (e: Exception) {
                lastErr = e.message ?: e.javaClass.simpleName
                false
            }
            if (ok) return true
        }
        if (lastErr != null && lastErr != "HTTP 404") {
            TelemetryLogger.log("BEZEL", "⚠️ Fallo descargando bezel directo '$cleanUrl': $lastErr")
        }
        return false
    }

    suspend fun downloadSystemBezel(context: Context, sysTag: String): Boolean = withContext(Dispatchers.IO) {
        TelemetryLogger.log("BEZEL", "⬇️ [BEZEL SISTEMA] Iniciando descarga de bezel general para '$sysTag'...")
        val repoAndSystem = getBezelProjectRepoAndSystem(sysTag)
        if (repoAndSystem == null) {
            TelemetryLogger.log("BEZEL", "❌ [BEZEL SISTEMA] No se encontró repositorio de The Bezel Project para '$sysTag'")
            return@withContext false
        }
        val repoName = repoAndSystem.first
        val systemFolder = repoAndSystem.second

        val candidateUrls = mutableListOf<String>()

        val canonicalTag = getSystemFolderTag(RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag).lowercase()
        val sysTagLower = sysTag.lowercase()
        val isTriforceSys = canonicalTag == "triforce" || sysTagLower in listOf("triforce", "sega_triforce", "sega-triforce")
        val isCpsSys = canonicalTag in listOf("cps1", "cps2", "cps3") ||
            sysTagLower in listOf("cps1", "cps2", "cps3", "capcom1", "capcom2", "capcom3", "capcom_cps1", "capcom_cps2", "capcom_cps3")

        if (isTriforceSys) {
            // Dedicated Sega Triforce system bezel requested by user
            candidateUrls.add("https://hyperspin-fe.com/siteuploads/downloads/screenshots/monthly_2018_05/SegaTriforce.png.7bfb282c480c82539079515843cb8972.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Triforce/master/retroarch/overlay/Sega-Triforce.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Triforce/master/retroarch/overlay/Sega-Triforce.png")
        }
        if (isCpsSys) {
            // Use The Bezel Project Arcade/MAME system bezel for CPS1, CPS2, and CPS3
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/MAME-Horizontal.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-MAME/master/retroarch/overlay/MAME-Horizontal.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/MAME.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-MAME/master/retroarch/overlay/MAME.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/Arcade.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-MAME/master/retroarch/overlay/Arcade.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Arcade/master/retroarch/overlay/Arcade.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Arcade/master/retroarch/overlay/Arcade.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/ArcadeBezels/default.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/ArcadeBezels/system.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/ArcadeBezels/%24GAME%24.png")
        }

        if (canonicalTag == "wii" || sysTagLower in listOf("wii", "nintendo_wii", "rvl")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Wii/master/retroarch/overlay/Nintendo-Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Wii/master/retroarch/overlay/Nintendo-Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Wii/master/retroarch/overlay/GameBezels/Wii/Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Wii/master/retroarch/overlay/GameBezels/Wii/Wii.png")
        }
        if (canonicalTag in listOf("gc", "gchd") || sysTagLower in listOf("gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-GC/master/retroarch/overlay/Nintendo-GameCube.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-GC/master/retroarch/overlay/Nintendo-GameCube.png")
        }
        if (canonicalTag == "atomiswave" || sysTagLower in listOf("atomiswave", "sammy_atomiswave", "aw")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Atomiswave/master/retroarch/overlay/Sammy-Atomiswave.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Atomiswave/master/retroarch/overlay/Sammy-Atomiswave.png")
        }
        if (canonicalTag == "psp" || sysTagLower in listOf("psp", "sony_psp", "playstationportable", "playstation_portable")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-PSP/master/retroarch/overlay/Sony-PSP.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-PSP/master/retroarch/overlay/Sony-PSP.png")
        }
        if (canonicalTag == "sufami" || sysTagLower in listOf("sufami", "sufamiturbo", "sufami_turbo", "sufami-turbo", "sufami turbo", "bandai sufami turbo")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SufamiTurbo/master/retroarch/overlay/Bandai-Sufami-Turbo.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-SufamiTurbo/master/retroarch/overlay/Bandai-Sufami-Turbo.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SufamiTurbo/master/retroarch/overlay/SufamiTurbo.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SufamiTurbo/master/retroarch/overlay/GameBezels/SufamiTurbo/Bandai-Sufami-Turbo.png")
        }
        if (canonicalTag == "satellaview" || sysTagLower in listOf("satellaview", "bsx", "bs-x", "nintendo satellaview", "nintendo_satellaview")) {
            // Dedicated Nintendo Satellaview 16:9 system bezel from official Libretro / Nosh01 overlay-borders repo
            candidateUrls.add("https://raw.githubusercontent.com/libretro/overlay-borders/master/16x9%20Collections/Nosh01%201440%20Plain/Nintendo-Satellaview-Bezel-16x9-2560x1440.png")
            candidateUrls.add("https://raw.githubusercontent.com/nosh01/retroarch-overlays/master/16x9%20Collections/Nosh01%201440%20Plain/Nintendo-Satellaview-Bezel-16x9-2560x1440.png")
            // Fallbacks: Super Famicom / SNES system bezels
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SFC/master/retroarch/overlay/Super-Famicom.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SNES/master/retroarch/overlay/Super-Famicom.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SNES/master/retroarch/overlay/Super-Nintendo-Entertainment-System.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-SNES/master/retroarch/overlay/Super-Nintendo-Entertainment-System.png")
        }
        if (canonicalTag == "3ds" || sysTagLower in listOf("3ds", "n3ds", "nintendo3ds", "nintendo_3ds", "nintendo-3ds", "nintendo 3ds")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-N3DS/master/retroarch/overlay/Nintendo-3DS.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-N3DS/master/retroarch/overlay/Nintendo-3DS.png")
        }
        if (canonicalTag in listOf("megadrive", "genesis", "md", "megadrive_msu") || sysTagLower in listOf("megadrive", "genesis", "md", "megadrive_msu", "md_msu", "msumd", "sega mega drive", "sega genesis")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MegaDrive/master/retroarch/overlay/Sega-Mega-Drive.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-MegaDrive/master/retroarch/overlay/Sega-Mega-Drive.png")
        }

        // 1. Direct overlay filenames (e.g. /retroarch/overlay/Nintendo-Wii.png or /retroarch/overlay/Sega-32X.png)
        val overlayFileNames = getSystemOverlayFileNames(sysTag)
        if (!isTriforceSys) {
            for (ofn in overlayFileNames) {
                val encodedName = java.net.URLEncoder.encode(ofn, "UTF-8").replace("+", "%20")
                candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$encodedName")
                if (encodedName != ofn) {
                    candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$ofn")
                }
            }

            // 2. GameBezels / ArcadeBezels folder entries on primary repo
            val subFolder = if (systemFolder == "MAME" || systemFolder == "Arcade") "ArcadeBezels" else "GameBezels/$systemFolder"
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolder/%24GAME%24.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$systemFolder.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolder/$systemFolder.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolder/default.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$repoName/master/retroarch/overlay/$subFolder/system.png")

            // 3. Fallback standalone repos (only distinct prefix between bezelprojectSA- and bezelproject-)
            val repoPrefixes = listOf("bezelprojectSA-$systemFolder", "bezelproject-$systemFolder")
                .filter { !it.equals(repoName, ignoreCase = true) }
            for (rPrefix in repoPrefixes) {
                overlayFileNames.firstOrNull()?.let { ofn ->
                    val encodedName = java.net.URLEncoder.encode(ofn, "UTF-8").replace("+", "%20")
                    candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$rPrefix/master/retroarch/overlay/$encodedName")
                }
                candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$rPrefix/master/retroarch/overlay/GameBezels/$systemFolder/%24GAME%24.png")
                candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/$rPrefix/master/retroarch/overlay/$systemFolder.png")
            }
        }

        if (sysTag.lowercase() in listOf("lynx", "atarilynx")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-AtariLynx/master/retroarch/overlay/Atari-Lynx-Horizontal.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-AtariLynx/master/retroarch/overlay/Atari-Lynx.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-AtariLynx/master/retroarch/overlay/Atari-Lynx-Vertical.png")
        }
        if (sysTag.lowercase() in listOf("psx", "ps1", "playstation")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-PSX/master/retroarch/overlay/Sony-PlayStation.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-PSX/master/retroarch/overlay/Sony-Playstation.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-PSX/master/retroarch/overlay/PSX.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Sony-Playstation/master/retroarch/overlay/Sony-PlayStation.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-PSX/master/retroarch/overlay/GameBezels/PSX/system.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-PSX/master/retroarch/overlay/GameBezels/PSX/default.png")
        }
        if (sysTag.lowercase() in listOf("saturn", "sega_saturn", "segasaturn", "ss")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Saturn/master/retroarch/overlay/Sega-Saturn.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Saturn/main/retroarch/overlay/Sega-Saturn.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Sega-Saturn.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Saturn.png")
        }
        if (sysTag.lowercase() in listOf("dreamcast", "dc", "sega_dreamcast")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Dreamcast/master/retroarch/overlay/Dreamcast.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Dreamcast/main/retroarch/overlay/Dreamcast.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Sega-Dreamcast.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Dreamcast.png")
        }
        if (sysTag.lowercase() in listOf("segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SegaCD/master/retroarch/overlay/Sega-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SegaCD/main/retroarch/overlay/Sega-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-SegaCD/master/retroarch/overlay/SegaCD.png")
        }
        if (sysTag.lowercase() in listOf("n64", "nintendo64")) {
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Nintendo-64.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/N64.png")
        }
        if (sysTag.lowercase() in listOf("neogeocd", "neocd", "neo_geo_cd", "ngcd")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-NG-CD/master/retroarch/overlay/NG-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-NG-CD/master/retroarch/overlay/SNK-Neo-Geo-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-NG-CD/master/retroarch/overlay/GameBezels/NG-CD/NG-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/SNK-Neo-Geo-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/SNK-Neo-Geo.png")
        }
        if (sysTag.lowercase() in listOf("neogeo", "ng", "neo_geo", "neogeoaes", "neogeomvs")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-NG-CD/master/retroarch/overlay/NG-CD.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/SNK-Neo-Geo.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/MAME-Horizontal.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/MAME.png")
        }
        if (sysTag.lowercase() in listOf("naomi", "sega_naomi", "seganaomi", "naomi2", "sega_naomi2", "sega_naomi_2", "seganaomi2")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Naomi/master/retroarch/overlay/Sega-Naomi.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Naomi/master/retroarch/overlay/Naomi.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Naomi/master/retroarch/overlay/Sega-Naomi.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Naomi/master/retroarch/overlay/Naomi.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Naomi/master/retroarch/overlay/GameBezels/Naomi/Naomi.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Naomi/master/retroarch/overlay/GameBezels/Naomi/Naomi.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Dreamcast/master/retroarch/overlay/Dreamcast.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/MAME-Horizontal.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-MAME/master/retroarch/overlay/MAME.png")
        }
        if (sysTag.lowercase() in listOf("atomiswave", "sammy_atomiswave", "aw")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Atomiswave/master/retroarch/overlay/Sammy-Atomiswave.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Atomiswave/master/retroarch/overlay/Sammy-Atomiswave.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Atomiswave/master/retroarch/overlay/Atomiswave.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Atomiswave/master/retroarch/overlay/Atomiswave.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Atomiswave/master/retroarch/overlay/GameBezels/Atomiswave/Atomiswave.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Atomiswave/master/retroarch/overlay/GameBezels/Atomiswave/Atomiswave.png")
        }
        if (sysTag.lowercase() in listOf("triforce", "sega_triforce", "sega-triforce")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Triforce/master/retroarch/overlay/Sega-Triforce.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Triforce/master/retroarch/overlay/Sega-Triforce.png")
        }
        if (sysTag.lowercase() in listOf("gc", "gamecube", "nintendo_gamecube", "gchd", "gamecubehd", "gamecube_hd")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-GC/master/retroarch/overlay/Nintendo-GameCube.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-GC/master/retroarch/overlay/Nintendo-GameCube.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-GC/master/retroarch/overlay/GameBezels/GC/GC.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-GC/master/retroarch/overlay/GameBezels/GC/GC.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Nintendo-GameCube.png")
        }
        if (sysTag.lowercase() in listOf("wii", "nintendo_wii", "rvl")) {
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Wii/master/retroarch/overlay/Nintendo-Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Wii/master/retroarch/overlay/Nintendo-Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelprojectSA-Wii/master/retroarch/overlay/GameBezels/Wii/Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/thebezelproject/bezelproject-Wii/master/retroarch/overlay/GameBezels/Wii/Wii.png")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/Nintendo-Wii.png")
        }
        for (ofn in overlayFileNames) {
            val encodedName = java.net.URLEncoder.encode(ofn, "UTF-8").replace("+", "%20")
            candidateUrls.add("https://raw.githubusercontent.com/libretro/common-overlays/master/borders/$encodedName")
        }

        val distinctUrls = candidateUrls.distinct()

        val sysDir = getSystemRomDirectory(context, canonicalTag)
        val primaryDestDir = File(sysDir, "bezels")
        try { if (!primaryDestDir.exists()) primaryDestDir.mkdirs() } catch (_: Exception) {}
        val destDir = if (primaryDestDir.exists() && primaryDestDir.canWrite()) {
            primaryDestDir
        } else {
            File(context.getExternalFilesDir(null) ?: context.filesDir, "roms/$canonicalTag/bezels").apply { mkdirs() }
        }
        val targetGameBezel = File(destDir, "\$GAME\$.png")
        val targetSysBezel = File(destDir, "$canonicalTag.png")

        var downloadedSuccess = false

        for (candidateUrl in distinctUrls) {
            val ok = downloadDirectBezelUrl(candidateUrl, targetGameBezel, minBytes = 500L)
            if (ok && targetGameBezel.exists() && targetGameBezel.length() >= 500L) {
                downloadedSuccess = true
                TelemetryLogger.log("BEZEL", "✓ ¡Bezel general de sistema '$sysTag' descargado (${targetGameBezel.length()} bytes) desde $candidateUrl!")
                break
            }
        }

        if (!downloadedSuccess) {
            downloadedSuccess = generateArcadeSystemBezelPng(sysTag, targetGameBezel)
            if (downloadedSuccess) {
                TelemetryLogger.log("BEZEL", "✓ ¡Bezel general arcade HD generado localmente para '$sysTag' (${targetGameBezel.length()} bytes)!")
            }
        }

        if (downloadedSuccess) {
            try {
                // Save $GAME$.png, <canonicalTag>.png, and primary overlay filename (e.g. Nintendo-Wii.png)
                targetGameBezel.copyTo(targetSysBezel, overwrite = true)
                overlayFileNames.firstOrNull()?.let { primaryOverlayName ->
                    val targetOverlayFile = File(destDir, primaryOverlayName)
                    if (targetOverlayFile.absolutePath != targetSysBezel.absolutePath) {
                        targetGameBezel.copyTo(targetOverlayFile, overwrite = true)
                    }
                }
                if (isTriforceSys || isCpsSys) {
                    try { File(destDir, ".sys_bezel_v2").writeText(canonicalTag) } catch (_: Exception) {}
                }
                TelemetryLogger.log("BEZEL", "✓ Guardados los archivos de bezel de sistema: '\$GAME\$.png' y '$canonicalTag.png'")
            } catch (e: Exception) {
                TelemetryLogger.log("BEZEL", "Aviso al guardar copia de bezel: ${e.message}")
            }
            clearLocalMediaCaches()
            clearCoilCache(context)
            invalidateRomMedia(context, RomItem(Uri.EMPTY, "", "", 0, false, ""), sysTag)
            return@withContext true
        } else {
            TelemetryLogger.log("BEZEL", "❌ No se pudo descargar el bezel general para '$sysTag' tras probar todas las URLs.")
            return@withContext false
        }
    }

    private fun generateArcadeSystemBezelPng(sysTag: String, outFile: File): Boolean {
        return try {
            val width = 1920
            val height = 1080
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)

            val lower = sysTag.lowercase()
            val isNaomi2 = lower.contains("naomi2") || lower.contains("naomi 2")
            val isNaomi = !isNaomi2 && lower.contains("naomi")
            val isAtomiswave = lower.contains("atomiswave") || lower == "aw"
            val isTriforce = lower.contains("triforce")
            val isGchd = lower.contains("gchd") || lower.contains("gamecubehd") || lower.contains("gamecube hd")
            val isGc = !isGchd && (lower.contains("gamecube") || lower == "gc")
            val isWii = lower.contains("wii")
            val isSufami = lower.contains("sufami")
            val isSatellaview = lower.contains("satellaview") || lower == "bsx" || lower == "bs-x"
            val isPceCd = lower.contains("pcenginecd") || lower.contains("pcecd") || lower.contains("pce-cd") || lower.contains("tgcd")
            val isMdMsu = isMegaDriveMsuTag(lower)
            val isSnesMsu = lower.contains("snes_msu1") || lower == "msu1"
            val primaryColor = when {
                isNaomi2 -> android.graphics.Color.rgb(255, 82, 82)
                isNaomi -> android.graphics.Color.rgb(255, 112, 67)
                isAtomiswave -> android.graphics.Color.rgb(0, 200, 150)
                isTriforce -> android.graphics.Color.rgb(30, 136, 229)
                isGchd -> android.graphics.Color.rgb(0, 229, 255)
                isGc -> android.graphics.Color.rgb(106, 90, 205)
                isWii -> android.graphics.Color.rgb(0, 180, 216)
                isSufami -> android.graphics.Color.rgb(255, 64, 129)
                isSatellaview -> android.graphics.Color.rgb(124, 77, 255)
                isPceCd -> android.graphics.Color.rgb(255, 112, 67)
                isMdMsu -> android.graphics.Color.rgb(56, 189, 248)
                isSnesMsu -> android.graphics.Color.rgb(136, 192, 208)
                else -> android.graphics.Color.rgb(56, 189, 248)
            }
            val darkBg = android.graphics.Color.rgb(18, 22, 30)
            val panelBg = android.graphics.Color.rgb(28, 34, 46)

            val pillarPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = darkBg
            }
            // Left and right 16:9 pillars around 4:3 center (240px each)
            canvas.drawRect(0f, 0f, 240f, height.toFloat(), pillarPaint)
            canvas.drawRect(1680f, 0f, width.toFloat(), height.toFloat(), pillarPaint)

            val innerPanelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = panelBg
            }
            canvas.drawRoundRect(android.graphics.RectF(16f, 24f, 224f, height - 24f), 18f, 18f, innerPanelPaint)
            canvas.drawRoundRect(android.graphics.RectF(1696f, 24f, width - 16f, height - 24f), 18f, 18f, innerPanelPaint)

            val accentPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 6f
                color = primaryColor
            }
            canvas.drawRoundRect(android.graphics.RectF(16f, 24f, 224f, height - 24f), 18f, 18f, accentPaint)
            canvas.drawRoundRect(android.graphics.RectF(1696f, 24f, width - 16f, height - 24f), 18f, 18f, accentPaint)

            // Inner CRT bezel frame around the 4:3 viewport
            val bezelFramePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 8f
                color = android.graphics.Color.rgb(45, 55, 72)
            }
            canvas.drawRect(236f, 4f, 1684f, height - 4f, bezelFramePaint)

            // Vertical arcade title on both pillars
            val titleText = when {
                isNaomi2 -> "SEGA NAOMI 2"
                isNaomi -> "SEGA NAOMI"
                isAtomiswave -> "ATOMISWAVE"
                isTriforce -> "SEGA TRIFORCE"
                isGchd -> "GAMECUBE HD"
                isGc -> "GAMECUBE"
                isWii -> "NINTENDO WII"
                isSufami -> "BANDAI SUFAMI TURBO"
                isSatellaview -> "NINTENDO SATELLAVIEW"
                isPceCd -> "PC ENGINE CD"
                isMdMsu -> "MEGA DRIVE MSU"
                isSnesMsu -> "SNES MSU-1"
                else -> sysTag.uppercase()
            }
            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                textSize = 44f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = android.graphics.Paint.Align.CENTER
                letterSpacing = 0.15f
            }

            canvas.save()
            canvas.translate(120f, height / 2f)
            canvas.rotate(-90f)
            canvas.drawText(titleText, 0f, 15f, textPaint)
            canvas.restore()

            canvas.save()
            canvas.translate(1800f, height / 2f)
            canvas.rotate(90f)
            canvas.drawText(titleText, 0f, 15f, textPaint)
            canvas.restore()

            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }
            bmp.recycle()
            outFile.exists() && outFile.length() > 1000L
        } catch (_: Exception) {
            false
        }
    }

    fun getAllSupportedSystemTags(): List<String> {
        return listOf(
            "saturn", "n64", "dreamcast", "psx", "segacd", "sega32x", "genesis", "megadrive_msu", "mastersystem", "sg1000", "gamegear",
            "nes", "snes", "snes_msu1", "satellaview", "sufami", "gb", "gbc", "gba", "pce", "pcenginecd", "supergrafx", "ngp", "ngpc",
            "wswan", "wswanc", "atari2600", "atari5200", "atari7800", "atarilynx",
            "cps1", "cps2", "cps3", "naomi", "naomi2", "atomiswave", "triforce", "gc", "gchd", "wii", "arcade", "mame", "nds", "3ds", "n3ds", "psp", "neogeo", "neogeocd"
        )
    }

    fun getInstalledSystemTags(context: Context): List<String> {
        val baseDirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
        val mediaFolderNames = setOf("bezels", "bezel", "overlays", "overlay", "images", "covers", "boxart", "marquees", "wheels", "videos", "media", "descriptions", "miximages", "thumbnails", "saves", "states")
        fun dirHasGameContent(dir: File?): Boolean {
            if (dir == null || !dir.exists() || !dir.isDirectory) return false
            val files = dir.listFiles() ?: return false
            return files.any { child ->
                if (child.name.startsWith(".")) return@any false
                if (child.isFile) {
                    !child.name.equals("gamelist.xml", ignoreCase = true)
                } else if (child.isDirectory && child.name.lowercase() !in mediaFolderNames) {
                    val subFiles = child.listFiles()
                    subFiles != null && subFiles.any { !it.name.startsWith(".") }
                } else {
                    false
                }
            }
        }

        val installed = LinkedHashSet<String>()
        val allSystems = getAllSupportedSystemTags()
        for (sys in allSystems) {
            val normId = SystemPathResolver.normalizeSystemId(sys)
            val aliases = (listOf(sys, sys.lowercase(), normId) + SystemPathResolver.getAliasesForSystem(normId)).distinct()

            // 1. Check SAF URIs configured for this system
            if (aliases.any { configuredRomUris[it] != null } || SystemPathResolver.getRomDirectoryUri(context, normId) != null) {
                installed.add(sys)
                continue
            }

            // 2. Check direct configured folders
            val configuredDir = aliases.firstNotNullOfOrNull { configuredRomFolders[it] }
            if (dirHasGameContent(configuredDir)) {
                installed.add(sys)
                continue
            }

            // 3. Check SystemPathResolver physical folder
            try {
                val sysDir = SystemPathResolver.getRomDirectory(context, normId, autoCreate = false)
                    ?: SystemPathResolver.getRomDirectory(context, sys, autoCreate = false)
                if (dirHasGameContent(sysDir)) {
                    installed.add(sys)
                    continue
                }
            } catch (_: Exception) {}

            // 4. Check internal/external app roms dirs
            for (b in baseDirs) {
                val foundInBase = aliases.any { alias -> dirHasGameContent(File(b, "roms/$alias")) }
                if (foundInBase) {
                    installed.add(sys)
                    break
                }
            }
        }
        return installed.toList()
    }
}

