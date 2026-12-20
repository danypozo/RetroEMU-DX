package com.example

import android.app.Application
import android.util.Log
import android.content.Context
import android.content.Intent
import androidx.documentfile.provider.DocumentFile
import android.graphics.Bitmap
import android.net.Uri
import android.os.PowerManager
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GameBoyViewModel(application: Application) : AndroidViewModel(application) {

    val nativeLibretro = NativeLibretro()
    private val audio = GameBoyAudio()
    val romManager = RomManager(application)
    val preferences = AppPreferences(application)
    val coreUpdater = CoreUpdaterManager(application)

    private val _uiState = MutableStateFlow(EmulatorState())
    val uiState: StateFlow<EmulatorState> = _uiState.asStateFlow()

    private val _activeSystems = MutableStateFlow<List<RetroSystem>>(emptyList())
    val activeSystems: StateFlow<List<RetroSystem>> = _activeSystems.asStateFlow()

    /**
     * Recalcula la lista de sistemas activos basándose en la lista maestra y la presencia de juegos/xml en storage,
     * garantizando reactividad y filtrado dinámico al estilo de EmulationStation / ES-DE.
     */
    fun updateActiveSystems() {
        viewModelScope.launch(Dispatchers.IO) {
            val masterList = RetroSystemRegistry.systems
            val uiStateNow = _uiState.value
            val activeSystemIds = mutableSetOf<String>()

            // 1. Fast O(1) in-memory check from systemGameCounts and loaded ROM lists
            for ((key, count) in uiStateNow.systemGameCounts) {
                if (count > 0) {
                    activeSystemIds.add(SystemPathResolver.normalizeSystemId(key))
                }
            }

            if (uiStateNow.nesRomList.isNotEmpty()) activeSystemIds.add("nes")
            if (uiStateNow.sega32xRomList.isNotEmpty()) activeSystemIds.add("sega32x")
            if (uiStateNow.segacdRomList.isNotEmpty()) activeSystemIds.add("segacd")
            if (uiStateNow.gbRomList.isNotEmpty()) activeSystemIds.add("gb")
            if (uiStateNow.gbcRomList.isNotEmpty()) activeSystemIds.add("gbc")
            if (uiStateNow.gbaRomList.isNotEmpty()) activeSystemIds.add("gba")
            if (uiStateNow.snesRomList.isNotEmpty()) activeSystemIds.add("snes")
            if (uiStateNow.snesMsu1RomList.isNotEmpty()) activeSystemIds.add("snes_msu1")
            if (uiStateNow.satellaviewRomList.isNotEmpty()) activeSystemIds.add("satellaview")
            if (uiStateNow.sufamiRomList.isNotEmpty()) activeSystemIds.add("sufami")
            if (uiStateNow.segaGenesisRomList.isNotEmpty()) activeSystemIds.add("genesis")
            if (uiStateNow.megadriveMsuRomList.isNotEmpty()) activeSystemIds.add("megadrive_msu")
            if (uiStateNow.segaSg1000RomList.isNotEmpty()) activeSystemIds.add("sg1000")
            if (uiStateNow.segaMasterSystemRomList.isNotEmpty()) activeSystemIds.add("sms")
            if (uiStateNow.segaGameGearRomList.isNotEmpty()) activeSystemIds.add("gamegear")
            if (uiStateNow.pceRomList.isNotEmpty()) activeSystemIds.add("pce")
            if (uiStateNow.pceCdRomList.isNotEmpty()) activeSystemIds.add("pcenginecd")
            if (uiStateNow.sgxRomList.isNotEmpty()) activeSystemIds.add("supergrafx")
            if (uiStateNow.ngpRomList.isNotEmpty()) activeSystemIds.add("ngp")
            if (uiStateNow.ngpcRomList.isNotEmpty()) activeSystemIds.add("ngpc")
            if (uiStateNow.wsRomList.isNotEmpty()) activeSystemIds.add("ws")
            if (uiStateNow.wscRomList.isNotEmpty()) activeSystemIds.add("wsc")
            if (uiStateNow.atari2600RomList.isNotEmpty()) activeSystemIds.add("atari2600")
            if (uiStateNow.atari5200RomList.isNotEmpty()) activeSystemIds.add("atari5200")
            if (uiStateNow.atari7800RomList.isNotEmpty()) activeSystemIds.add("atari7800")
            if (uiStateNow.atariLynxRomList.isNotEmpty()) activeSystemIds.add("lynx")
            if (uiStateNow.cps1RomList.isNotEmpty()) activeSystemIds.add("cps1")
            if (uiStateNow.cps2RomList.isNotEmpty()) activeSystemIds.add("cps2")
            if (uiStateNow.cps3RomList.isNotEmpty()) activeSystemIds.add("cps3")
            if (uiStateNow.n64RomList.isNotEmpty()) activeSystemIds.add("n64")
            if (uiStateNow.psxRomList.isNotEmpty()) activeSystemIds.add("psx")
            if (uiStateNow.saturnRomList.isNotEmpty()) activeSystemIds.add("saturn")
            if (uiStateNow.dreamcastRomList.isNotEmpty()) activeSystemIds.add("dreamcast")
            if (uiStateNow.ndsRomList.isNotEmpty()) activeSystemIds.add("nds")
            if (uiStateNow.neoGeoRomList.isNotEmpty()) activeSystemIds.add("neogeo")
            if (uiStateNow.neoGeoCdRomList.isNotEmpty()) activeSystemIds.add("neogeocd")
            if (uiStateNow.naomiRomList.isNotEmpty()) activeSystemIds.add("naomi")
            if (uiStateNow.naomi2RomList.isNotEmpty()) activeSystemIds.add("naomi2")
            if (uiStateNow.atomiswaveRomList.isNotEmpty()) activeSystemIds.add("atomiswave")
            if (uiStateNow.gcRomList.isNotEmpty()) activeSystemIds.add("gc")
            if (uiStateNow.gchdRomList.isNotEmpty()) activeSystemIds.add("gchd")
            if (uiStateNow.triforceRomList.isNotEmpty()) activeSystemIds.add("triforce")
            if (uiStateNow.wiiRomList.isNotEmpty()) activeSystemIds.add("wii")
            if (uiStateNow.n3dsRomList.isNotEmpty()) {
                activeSystemIds.add("n3ds")
                activeSystemIds.add("3ds")
            }
            if (uiStateNow.pspRomList.isNotEmpty()) activeSystemIds.add("psp")

            // 2. Only touch storage if memory counts are completely empty
            if (activeSystemIds.isEmpty()) {
                val activeFromStorage = SystemPathResolver.getActiveSystems(getApplication(), masterList)
                activeFromStorage.forEach { activeSystemIds.add(SystemPathResolver.normalizeSystemId(it.id)) }
            }

            val finalActiveList = masterList.filter { sys ->
                activeSystemIds.contains(SystemPathResolver.normalizeSystemId(sys.id))
            }

            _activeSystems.value = finalActiveList
            _uiState.update { it.copy(activeSystems = finalActiveList) }
        }
    }

    // Video Framebuffer - Direct Bitmap rendering
    private var frameBitmap: Bitmap = Bitmap.createBitmap(160, 144, Bitmap.Config.ARGB_8888)
    private val _currentBitmap = MutableStateFlow<Bitmap?>(null)
    val currentBitmap: StateFlow<Bitmap?> = _currentBitmap.asStateFlow()

    private val _frameTick = MutableStateFlow(0L)
    val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

    // Audio Buffer (Sized generously to prevent audio stutter/lag across high-sample-rate Sega & SNES cores)
    private val audioSamples = ShortArray(8192)

    // Touch & Physical Gamepad Button Masks
    private var touchButtonMask = 0
    private var physicalButtonMask = 0

    // Emulation Thread / Job
    private var emulationJob: Job? = null
    private var loadGameJob: Job? = null
    private var onboardingInspectJob: Job? = null
    private var raBannerJob: Job? = null
    @Volatile private var stopCleanupJob: Job? = null
    @Volatile private var pendingSaveStateJob: Job? = null
    private val emulationLoopToken = java.util.concurrent.atomic.AtomicLong(0L)
    private val activeLoadToken = java.util.concurrent.atomic.AtomicLong(0L)
    private val stopEpoch = java.util.concurrent.atomic.AtomicLong(0L)
    private val cleanupScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    @Volatile private var currentSessionFramesExecuted: Long = 0L
    private val initJob: Job
    private val emulationThreadDispatcher = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "LibretroEmuThread").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
        }
    }.asCoroutineDispatcher()

    val paletteNames = listOf(
        "Game Boy LCD Original (Verde DMG)",
        "Verde BGB Clásico",
        "Pocket Grayscale (Gris)",
        "Warm Sepia (Sepia)",
        "Game Boy Light (Teal)",
        "Cyberpunk Neon"
    )

    fun getFileFromStorageUri(uri: Uri): File? {
        try {
            if (uri.scheme == "file") {
                val f = File(uri.path ?: return null)
                if (f.exists() || f.mkdirs()) return f
            }
            val docId = try {
                android.provider.DocumentsContract.getTreeDocumentId(uri)
            } catch (_: Exception) {
                uri.path
            } ?: return null

            val split = docId.split(":")
            if (split.size >= 2) {
                val type = split[0]
                val relativePath = split[1]
                val baseFile = if (type.equals("primary", ignoreCase = true)) {
                    android.os.Environment.getExternalStorageDirectory()
                } else {
                    File("/storage/$type")
                }
                val targetDir = File(baseFile, relativePath)
                if (targetDir.exists() || targetDir.mkdirs()) {
                    return targetDir
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.log("STORAGE", "Error resolving Uri to File: ${e.message}")
        }
        return null
    }

    fun getBaseSavesDir(systemTag: String? = null): File {
        val ui = _uiState.value
        val customUri = when (systemTag?.uppercase()) {
            "32X", "SEGA_32X" -> ui.selectedSega32xSavesFolderUri
            "GB" -> ui.selectedGbSavesFolderUri
            "GBC" -> ui.selectedGbcSavesFolderUri
            "SNES" -> ui.selectedSnesSavesFolderUri
            "SATELLAVIEW", "BSX", "BS-X" -> ui.selectedSatellaviewSavesFolderUri
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> ui.selectedSufamiSavesFolderUri
            "GENESIS", "MD" -> ui.selectedSegaGenesisSavesFolderUri
            "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> ui.selectedSegaSg1000SavesFolderUri
            "MASTERSYSTEM", "SMS" -> ui.selectedSegaMasterSystemSavesFolderUri
            "GAMEGEAR", "GG" -> ui.selectedSegaGameGearSavesFolderUri
            "NES", "FC" -> ui.selectedNesSavesFolderUri
            "GBA", "AGB" -> ui.selectedGbaSavesFolderUri
            "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> ui.selectedPceCdSavesFolderUri
            "PCE" -> ui.selectedPceSavesFolderUri
            "SGX" -> ui.selectedSgxSavesFolderUri
            "NGP" -> ui.selectedNgpSavesFolderUri
            "NGPC" -> ui.selectedNgpcSavesFolderUri
            "WS" -> ui.selectedWsSavesFolderUri
            "WSC" -> ui.selectedWscSavesFolderUri
            "ATARI2600", "A2600" -> ui.selectedAtari2600SavesFolderUri
            "ATARI5200", "A5200" -> ui.selectedAtari5200SavesFolderUri
            "ATARI7800", "A7800" -> ui.selectedAtari7800SavesFolderUri
            "LYNX", "ATARILYNX" -> ui.selectedAtariLynxSavesFolderUri
            "CPS1" -> ui.selectedCps1SavesFolderUri
            "CPS2" -> ui.selectedCps2SavesFolderUri
            "CPS3" -> ui.selectedCps3SavesFolderUri
            "NEOGEO", "NG" -> ui.selectedNeoGeoSavesFolderUri
            "NEOGEOCD", "NEOCD" -> ui.selectedNeoGeoCdSavesFolderUri
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> ui.selectedNaomiSavesFolderUri
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> ui.selectedNaomi2SavesFolderUri
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" -> ui.selectedAtomiswaveSavesFolderUri
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> ui.selectedGcSavesFolderUri
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> ui.selectedGchdSavesFolderUri ?: ui.selectedGcSavesFolderUri
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> ui.selectedTriforceSavesFolderUri
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> ui.selectedWiiSavesFolderUri
            "N64", "NINTENDO64", "NINTENDO 64" -> ui.selectedN64SavesFolderUri
            "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> ui.selectedPsxSavesFolderUri
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> ui.selectedSegaCdSavesFolderUri
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> ui.selectedNdsSavesFolderUri
            "N3DS", "3DS", "NINTENDO_3DS", "NINTENDO 3DS", "NINTENDO3DS" -> ui.selectedN3dsSavesFolderUri
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> ui.selectedSaturnSavesFolderUri
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST", "SEGADREAMCAST" -> ui.selectedDreamcastSavesFolderUri
            "SNES_MSU1", "MSU1" -> ui.selectedSnesMsu1SavesFolderUri
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> ui.selectedMegadriveMsuSavesFolderUri
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE" -> ui.selectedPspSavesFolderUri
            else -> ui.selectedGlobalSavesFolderUri
        } ?: ui.selectedGlobalSavesFolderUri

        if (customUri != null) {
            val resolved = getFileFromStorageUri(customUri)
            if (resolved != null) {
                val isDolphinSys = systemTag?.uppercase() in listOf(
                    "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE",
                    "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD",
                    "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE",
                    "WII", "NINTENDO_WII", "NINTENDOWII", "RVL"
                )
                if (!isDolphinSys || GameCubeHdHelper.isDirectoryPosixWritableForDolphin(resolved)) {
                    return resolved
                } else {
                    TelemetryLogger.log("WII_NAND", "⚠️ La ruta de guardados personalizada '${resolved.absolutePath}' no soporta operaciones POSIX de Dolphin; usando almacenamiento interno seguro de la app.")
                }
            }
        }

        val ext = getApplication<Application>().getExternalFilesDir("saves")
        if (ext != null) {
            ext.mkdirs()
            return ext
        }
        return File(getApplication<Application>().filesDir, "saves").apply { mkdirs() }
    }

    fun getBaseSavestatesDir(systemTag: String? = null): File {
        val ui = _uiState.value
        val customUri = when (systemTag?.uppercase()) {
            "32X", "SEGA_32X" -> ui.selectedSega32xSavesFolderUri
            "GB" -> ui.selectedGbSavesFolderUri
            "GBC" -> ui.selectedGbcSavesFolderUri
            "SNES" -> ui.selectedSnesSavesFolderUri
            "SATELLAVIEW", "BSX", "BS-X" -> ui.selectedSatellaviewSavesFolderUri
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> ui.selectedSufamiSavesFolderUri
            "GENESIS", "MD" -> ui.selectedSegaGenesisSavesFolderUri
            "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> ui.selectedSegaSg1000SavesFolderUri
            "MASTERSYSTEM", "SMS" -> ui.selectedSegaMasterSystemSavesFolderUri
            "GAMEGEAR", "GG" -> ui.selectedSegaGameGearSavesFolderUri
            "NES", "FC" -> ui.selectedNesSavesFolderUri
            "GBA", "AGB" -> ui.selectedGbaSavesFolderUri
            "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> ui.selectedPceCdSavesFolderUri
            "PCE" -> ui.selectedPceSavesFolderUri
            "SGX" -> ui.selectedSgxSavesFolderUri
            "NGP" -> ui.selectedNgpSavesFolderUri
            "NGPC" -> ui.selectedNgpcSavesFolderUri
            "WS" -> ui.selectedWsSavesFolderUri
            "WSC" -> ui.selectedWscSavesFolderUri
            "ATARI2600", "A2600" -> ui.selectedAtari2600SavesFolderUri
            "ATARI5200", "A5200" -> ui.selectedAtari5200SavesFolderUri
            "ATARI7800", "A7800" -> ui.selectedAtari7800SavesFolderUri
            "LYNX", "ATARILYNX" -> ui.selectedAtariLynxSavesFolderUri
            "CPS1" -> ui.selectedCps1SavesFolderUri
            "CPS2" -> ui.selectedCps2SavesFolderUri
            "CPS3" -> ui.selectedCps3SavesFolderUri
            "NEOGEO", "NG" -> ui.selectedNeoGeoSavesFolderUri
            "NEOGEOCD", "NEOCD" -> ui.selectedNeoGeoCdSavesFolderUri
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> ui.selectedNaomiSavesFolderUri
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> ui.selectedNaomi2SavesFolderUri
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" -> ui.selectedAtomiswaveSavesFolderUri
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> ui.selectedGcSavesFolderUri
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> ui.selectedGchdSavesFolderUri ?: ui.selectedGcSavesFolderUri
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> ui.selectedTriforceSavesFolderUri
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> ui.selectedWiiSavesFolderUri
            "N64", "NINTENDO64", "NINTENDO 64" -> ui.selectedN64SavesFolderUri
            "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> ui.selectedPsxSavesFolderUri
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> ui.selectedSegaCdSavesFolderUri
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> ui.selectedNdsSavesFolderUri
            "N3DS", "3DS", "NINTENDO_3DS", "NINTENDO 3DS", "NINTENDO3DS" -> ui.selectedN3dsSavesFolderUri
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> ui.selectedSaturnSavesFolderUri
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST", "SEGADREAMCAST" -> ui.selectedDreamcastSavesFolderUri
            "SNES_MSU1", "MSU1" -> ui.selectedSnesMsu1SavesFolderUri
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> ui.selectedMegadriveMsuSavesFolderUri
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE" -> ui.selectedPspSavesFolderUri
            else -> ui.selectedGlobalSavesFolderUri
        } ?: ui.selectedGlobalSavesFolderUri

        if (customUri != null) {
            val resolved = getFileFromStorageUri(customUri)
            if (resolved != null) {
                val statesSubfolder = File(resolved, "savestates").apply { mkdirs() }
                return statesSubfolder
            }
        }

        val ext = getApplication<Application>().getExternalFilesDir("savestates")
        if (ext != null) {
            ext.mkdirs()
            return ext
        }
        return File(getApplication<Application>().filesDir, "savestates").apply { mkdirs() }
    }

    fun getBaseSystemDir(): File {
        return File(getApplication<Application>().filesDir, "system").apply {
            mkdirs()
            setReadable(true, false)
            setWritable(true, false)
        }
    }

    init {
        BoxartManager.initialize(application)

        val systemFolder = getBaseSystemDir()
        val savesFolder = getBaseSavesDir()
        val statesFolder = getBaseSavestatesDir()

        File(application.filesDir, "cores").apply {
            mkdirs()
            setReadable(true, false)
            setWritable(true, false)
            setExecutable(true, false)
        }

        try {
            nativeLibretro.nativeInit(systemFolder.absolutePath, savesFolder.absolutePath)
            RetroAchievementsManager.registerNativeBridge(nativeLibretro)
            val crashPath = File(File(application.filesDir, "Logs").apply { mkdirs() }, "crash_report.log").absolutePath
            val dailyPath = TelemetryLogger.getTodayLogFile(application).absolutePath
            runCatching { nativeLibretro.nativeSetCrashLogPaths(crashPath, dailyPath) }
            TelemetryLogger.log("INIT", "NativeLibretro frontend initialized (systemDir=${systemFolder.absolutePath}, saveDir=${savesFolder.absolutePath})")
        } catch (t: Throwable) {
            TelemetryLogger.logError("INIT", "Failed to initialize native JNI bridge: ${t.message}", t)
        }

        // Clean any leftover temporary extracted ROM/disc caches from previous crashed/killed sessions
        viewModelScope.launch(Dispatchers.IO) {
            cleanTempRomCaches(reason = "startup")
        }

        // Observe native RetroAchievements (rcheevos) events
        viewModelScope.launch {
            RetroAchievementsManager.events.collect { event ->
                when (event) {
                    is RaEvent.GameLoaded -> {
                        val achJson = withContext(Dispatchers.IO) {
                            runCatching { nativeLibretro.nativeRaGetGameAchievementsJson() }.getOrDefault("[]")
                        }
                        val rawParsed = RetroAchievementsManager.parseGameAchievementsJson(achJson)
                        val parsedAchievements = RaTranslationManager.applyCachedTranslations(getApplication(), rawParsed)
                        val matchStatus = when {
                            event.gameId > 0 && event.totalCount > 0 -> RaGameMatchStatus.ACTIVE
                            event.gameId > 0 -> RaGameMatchStatus.NO_ACHIEVEMENTS
                            else -> RaGameMatchStatus.HASH_MISMATCH
                        }
                        val detailMsg = when (matchStatus) {
                            RaGameMatchStatus.ACTIVE -> "Hash verificado (${event.hash.ifBlank { "-" }}) · ${event.unlockedCount}/${event.totalCount} logros"
                            RaGameMatchStatus.NO_ACHIEVEMENTS -> "Juego identificado (Hash ${event.hash.ifBlank { "-" }}), pero sin logros publicados."
                            else -> "El hash no coincide con ningún juego oficial."
                        }
                        _uiState.update {
                            it.copy(
                                retroAchievements = it.retroAchievements.copy(
                                    gameId = event.gameId,
                                    gameTitle = event.title,
                                    gameHash = event.hash,
                                    matchStatus = matchStatus,
                                    matchStatusDetail = detailMsg,
                                    unlockedCount = event.unlockedCount,
                                    totalCount = event.totalCount,
                                    gameAchievements = parsedAchievements,
                                    emulatorWarning = null,
                                    translationError = null
                                )
                            )
                        }
                        val loadedRom = _uiState.value.currentGameRom
                        val loadedSys = _uiState.value.systemTag.ifBlank { loadedRom?.systemTag.orEmpty() }
                        if (loadedRom != null && loadedSys.isNotBlank()) {
                            recordRaRomBadgeSummary(
                                rom = loadedRom,
                                systemTag = loadedSys,
                                hash = event.hash,
                                matchStatus = matchStatus,
                                statusDetail = detailMsg,
                                raGameId = event.gameId,
                                raGameTitle = event.title,
                                unlockedCount = event.unlockedCount,
                                totalCount = event.totalCount,
                                earnedPoints = parsedAchievements.filter { it.unlocked }.sumOf { it.points },
                                totalPoints = parsedAchievements.sumOf { it.points },
                                isLoggedIn = _uiState.value.raIsLoggedIn
                            )
                        }
                        if (matchStatus == RaGameMatchStatus.ACTIVE) {
                            val modeTag = if (_uiState.value.raHardcoreMode) "HARDCORE" else "SOFTCORE"
                            if (_uiState.value.retroAchievements.translateSpanish &&
                                parsedAchievements.any { it.titleEs.isBlank() }
                            ) {
                                translateCurrentGameAchievementsIfNeeded()
                            }
                            TelemetryLogger.log(
                                "RA",
                                "🏆 Logros ACTIVOS en «${event.title.ifBlank { "ID ${event.gameId}" }}» (${event.unlockedCount}/${event.totalCount} logros · $modeTag · Hash: ${event.hash.ifBlank { "-" }})"
                            )
                            showRaBanner(
                                RaBannerNotification(
                                    kind = RaBannerKind.GAME_LOADED,
                                    badgeLabel = "LOGROS ACTIVOS · $modeTag",
                                    title = event.title.ifBlank { "Juego identificado" },
                                    description = "${event.unlockedCount} de ${event.totalCount} logros · Hash verificado",
                                    points = 0,
                                    isHardcore = _uiState.value.raHardcoreMode
                                ),
                                durationMs = 4800L
                            )
                        } else if (matchStatus == RaGameMatchStatus.NO_ACHIEVEMENTS) {
                            TelemetryLogger.log(
                                "RA",
                                "⚠️ «${event.title.ifBlank { "ID ${event.gameId}" }}» reconocido (Hash: ${event.hash.ifBlank { "-" }}), pero no tiene logros publicados."
                            )
                            showRaBanner(
                                RaBannerNotification(
                                    kind = RaBannerKind.WARNING,
                                    badgeLabel = "RETROACHIEVEMENTS · SIN LOGROS",
                                    title = event.title.ifBlank { "Juego identificado" },
                                    description = "Este juego no tiene logros disponibles en RetroAchievements.",
                                    points = 0
                                ),
                                durationMs = 4500L
                            )
                        }
                    }
                    is RaEvent.GameLoadFailed -> {
                        val lowerErr = event.message.lowercase()
                        val isHashMismatch = event.errorCode == -29 || // RC_NO_GAME_LOADED
                            event.errorCode == -39 || // RC_NOT_FOUND
                            lowerErr.contains("unknown game") ||
                            lowerErr.contains("hash") ||
                            lowerErr.contains("not found")
                        val status = if (isHashMismatch) RaGameMatchStatus.HASH_MISMATCH else RaGameMatchStatus.ERROR
                        val gameName = _uiState.value.currentGameTitle.ifBlank {
                            _uiState.value.currentGameRom?.fileName ?: "la ROM actual"
                        }
                        val hashShort = if (event.hash.isNotBlank()) event.hash.take(12) + "…" else "sin hash"
                        val detailMsg = if (isHashMismatch) {
                            "El hash de «$gameName» ($hashShort) no coincide con RetroAchievements. Usa una versión No-Intro o Redump compatible."
                        } else {
                            event.message.ifBlank { "No se pudieron obtener los logros (${event.errorCode})." }
                        }
                        _uiState.update {
                            it.copy(
                                retroAchievements = it.retroAchievements.copy(
                                    gameId = 0,
                                    gameTitle = "",
                                    gameHash = event.hash,
                                    matchStatus = status,
                                    matchStatusDetail = detailMsg,
                                    unlockedCount = 0,
                                    totalCount = 0,
                                    gameAchievements = emptyList()
                                )
                            )
                        }
                        if (isHashMismatch) {
                            val failedRom = _uiState.value.currentGameRom
                            val failedSys = _uiState.value.systemTag.ifBlank { failedRom?.systemTag.orEmpty() }
                            if (failedRom != null && failedSys.isNotBlank()) {
                                recordRaRomBadgeSummary(
                                    rom = failedRom,
                                    systemTag = failedSys,
                                    hash = event.hash,
                                    matchStatus = RaGameMatchStatus.HASH_MISMATCH,
                                    statusDetail = detailMsg,
                                    raGameId = 0,
                                    raGameTitle = "",
                                    unlockedCount = 0,
                                    totalCount = 0,
                                    earnedPoints = 0,
                                    totalPoints = 0,
                                    isLoggedIn = _uiState.value.raIsLoggedIn
                                )
                            }
                        }
                        TelemetryLogger.log(
                            "RA_HASH",
                            "⚠️ ${if (isHashMismatch) "HASH NO COINCIDE" else "ERROR RA"} para «$gameName» (Hash: ${event.hash.ifBlank { "-" }}, code=${event.errorCode}): ${event.message}"
                        )
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.WARNING,
                                badgeLabel = if (isHashMismatch) "RETROACHIEVEMENTS · HASH NO COINCIDE" else "RETROACHIEVEMENTS · ERROR",
                                title = if (isHashMismatch) "Logros no disponibles (Hash incompatible)" else "Error al verificar logros",
                                description = detailMsg
                            ),
                            durationMs = 6200L
                        )
                    }
                    is RaEvent.AchievementTriggered -> {
                        if (event.title.startsWith("Warning:", ignoreCase = true) ||
                            event.title.contains("Unknown Emulator", ignoreCase = true)
                        ) {
                            val warnDetail = "RetroAchievements bloquea el modo Hardcore en emuladores aún no registrados («${event.title}»). Desactiva Hardcore en Ajustes > 🏆 Logros para jugar y desbloquear en Softcore."
                            _uiState.update { cur ->
                                cur.copy(retroAchievements = cur.retroAchievements.copy(emulatorWarning = warnDetail))
                            }
                            TelemetryLogger.log("RA", "⚠️ $warnDetail")
                            showRaBanner(
                                RaBannerNotification(
                                    kind = RaBannerKind.WARNING,
                                    badgeLabel = "RETROACHIEVEMENTS · HARDCORE BLOQUEADO",
                                    title = "Emulador no reconocido para Hardcore",
                                    description = warnDetail,
                                    isHardcore = event.isHardcore
                                ),
                                durationMs = 7000L
                            )
                            return@collect
                        }
                        if (_uiState.value.hapticEnabled) {
                            runCatching {
                                val vib = getApplication<Application>().getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                    vib?.vibrate(android.os.VibrationEffect.createOneShot(60L, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                                } else {
                                    @Suppress("DEPRECATION")
                                    vib?.vibrate(60L)
                                }
                            }
                        }
                        val modeLabel = if (event.isHardcore) "HARDCORE" else "SOFTCORE"
                        val achTitle = event.title.ifBlank { "Logro desbloqueado" }
                        val achDesc = event.description.ifBlank { "Has completado el objetivo del logro (+${event.points} pts)." }
                        val nowMs = System.currentTimeMillis()
                        val dateTimeStr = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(nowMs))
                        val achJson = withContext(Dispatchers.IO) {
                            runCatching { nativeLibretro.nativeRaGetGameAchievementsJson() }.getOrDefault("[]")
                        }
                        val refreshedAchievements = RaTranslationManager.applyCachedTranslations(
                            getApplication(),
                            RetroAchievementsManager.parseGameAchievementsJson(achJson)
                        )
                        val existingMatch = _uiState.value.raGameAchievements.firstOrNull {
                            it.title.equals(achTitle, ignoreCase = true)
                        }
                        val translatedPair = if (existingMatch != null && existingMatch.titleEs.isNotBlank()) {
                            existingMatch.titleEs to existingMatch.descriptionEs.ifBlank { achDesc }
                        } else {
                            val cachedTx = RaTranslationManager.getCachedForAchievement(
                                getApplication(),
                                existingMatch?.id ?: 0,
                                achTitle,
                                achDesc
                            )
                            if (cachedTx != null) {
                                cachedTx.titleEs to cachedTx.descriptionEs.ifBlank { achDesc }
                            } else if (_uiState.value.retroAchievements.translateSpanish) {
                                val singleTx = RaTranslationManager.translateSingleAchievement(
                                    context = getApplication(),
                                    gameTitle = _uiState.value.raGameTitle.ifBlank { _uiState.value.currentGameTitle },
                                    title = achTitle,
                                    description = achDesc
                                ).getOrNull()
                                if (singleTx != null) {
                                    singleTx.titleEs to singleTx.descriptionEs.ifBlank { achDesc }
                                } else "" to ""
                            } else "" to ""
                        }
                        val achTitleEs = translatedPair.first
                        val achDescEs = translatedPair.second
                        var updatedHistoryToSave: List<RaUnlockedLogEntry>? = null
                        _uiState.update { cur ->
                            val newUnlocked = if (refreshedAchievements.isNotEmpty()) {
                                refreshedAchievements.count { it.unlocked }
                            } else {
                                (cur.raUnlockedCount + 1).let { count ->
                                    if (cur.raTotalCount > 0) count.coerceAtMost(cur.raTotalCount) else count
                                }
                            }
                            val entry = RaUnlockedLogEntry(
                                timestampMs = nowMs,
                                formattedDateTime = dateTimeStr,
                                gameTitle = cur.currentGameTitle.ifBlank { cur.raGameTitle }.ifBlank { "Juego #${cur.raGameId}" },
                                gameId = cur.raGameId,
                                achievementTitle = achTitle,
                                achievementDescription = achDesc,
                                achievementTitleEs = achTitleEs,
                                achievementDescriptionEs = achDescEs,
                                points = event.points,
                                isHardcore = event.isHardcore,
                                systemTag = cur.systemTag
                            )
                            val newHistory = (listOf(entry) + cur.raUnlockedHistory).take(1000)
                            updatedHistoryToSave = newHistory
                            val nextAchievements = if (refreshedAchievements.isNotEmpty()) {
                                RaTranslationManager.applyCachedTranslations(getApplication(), refreshedAchievements)
                            } else {
                                cur.raGameAchievements.map { item ->
                                    if (item.title.equals(achTitle, ignoreCase = true)) {
                                        item.copy(
                                            titleEs = item.titleEs.ifBlank { achTitleEs },
                                            descriptionEs = item.descriptionEs.ifBlank { achDescEs },
                                            unlocked = true,
                                            unlockedHardcore = item.unlockedHardcore || event.isHardcore,
                                            unlockEpochSec = nowMs / 1000L
                                        )
                                    } else item
                                }
                            }
                            cur.copy(
                                retroAchievements = cur.retroAchievements.copy(
                                    unlockedCount = newUnlocked,
                                    userScore = if (event.isHardcore) cur.raUserScore + event.points else cur.raUserScore,
                                    softcoreScore = if (!event.isHardcore) cur.raSoftcoreScore + event.points else cur.raSoftcoreScore,
                                    gameAchievements = nextAchievements,
                                    unlockedHistory = newHistory
                                )
                            )
                        }
                        updatedHistoryToSave?.let { hist ->
                            val folderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
                            viewModelScope.launch(Dispatchers.IO) {
                                UserConfigManager.exportRaUnlockedHistory(getApplication(), folderStr, hist)
                            }
                        }
                        val useSpanishBanner = _uiState.value.retroAchievements.translateSpanish
                        val bannerTitle = if (useSpanishBanner && achTitleEs.isNotBlank()) achTitleEs else achTitle
                        val bannerDesc = if (useSpanishBanner && achDescEs.isNotBlank()) achDescEs else achDesc
                        TelemetryLogger.log("RA_UNLOCK", "🏆 [${_uiState.value.currentGameTitle.ifBlank { _uiState.value.raGameTitle }}] $achTitle (+${event.points} pts · $modeLabel): $achDesc")
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.ACHIEVEMENT_UNLOCKED,
                                badgeLabel = "¡LOGRO DESBLOQUEADO! · $modeLabel",
                                title = bannerTitle,
                                description = bannerDesc,
                                points = event.points,
                                isHardcore = event.isHardcore
                            ),
                            durationMs = 6500L
                        )
                    }
                    is RaEvent.GameCompleted -> {
                        val achJson = withContext(Dispatchers.IO) {
                            runCatching { nativeLibretro.nativeRaGetGameAchievementsJson() }.getOrDefault("[]")
                        }
                        val refreshedAchievements = RetroAchievementsManager.parseGameAchievementsJson(achJson)
                        if (refreshedAchievements.isNotEmpty()) {
                            _uiState.update { cur ->
                                cur.copy(retroAchievements = cur.retroAchievements.copy(gameAchievements = refreshedAchievements))
                            }
                        }
                        val badge = if (event.isHardcore) "MASTERED" else "BEATEN"
                        TelemetryLogger.log("RA", "🏆 Juego completado al 100% ($badge): ${event.title}")
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.GAME_COMPLETED,
                                badgeLabel = "¡JUEGO COMPLETADO AL 100%! · $badge",
                                title = event.title.ifBlank { "Juego completado" },
                                description = "Has desbloqueado todos los logros disponibles.",
                                points = 0,
                                isHardcore = event.isHardcore
                            ),
                            durationMs = 6500L
                        )
                    }
                    is RaEvent.ResetRequired -> {
                        TelemetryLogger.log("RA", "⚠️ Reinicio requerido para Hardcore: ${event.message}")
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.WARNING,
                                badgeLabel = "RETROACHIEVEMENTS · HARDCORE",
                                title = "Reinicio necesario",
                                description = event.message,
                                isHardcore = true
                            ),
                            durationMs = 5200L
                        )
                    }
                    is RaEvent.ServerError -> {
                        TelemetryLogger.log("RA", "⚠️ Error servidor RA: ${event.message}")
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.WARNING,
                                badgeLabel = "AVISO RETROACHIEVEMENTS",
                                title = "Error de conexión",
                                description = event.message
                            ),
                            durationMs = 4800L
                        )
                    }
                    is RaEvent.EmulatorWarning -> {
                        val isUnknownEmu = event.title.contains("Unknown Emulator", ignoreCase = true) ||
                            event.message.contains("Hardcore unlocks cannot be earned", ignoreCase = true)
                        val bannerTitle = if (isUnknownEmu) {
                            "Modo Hardcore bloqueado por el servidor"
                        } else {
                            event.title.ifBlank { "Aviso de RetroAchievements" }
                        }
                        val detailMsg = if (isUnknownEmu) {
                            "RetroAchievements solo permite Hardcore en emuladores registrados en su web («${event.title}»). Desactiva Hardcore en Ajustes > 🏆 Logros para desbloquear logros en modo Softcore."
                        } else {
                            listOf(event.title, event.message).filter { it.isNotBlank() }.joinToString(": ")
                        }
                        _uiState.update { cur ->
                            cur.copy(
                                retroAchievements = cur.retroAchievements.copy(
                                    emulatorWarning = detailMsg
                                )
                            )
                        }
                        TelemetryLogger.log("RA", "⚠️ $detailMsg")
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.WARNING,
                                badgeLabel = if (isUnknownEmu) "HARDCORE NO DISPONIBLE · USA SOFTCORE" else "AVISO RETROACHIEVEMENTS",
                                title = bannerTitle,
                                description = detailMsg,
                                isHardcore = event.isHardcore
                            ),
                            durationMs = 7200L
                        )
                    }
                }
            }
        }

        try {
            updateCoreInfo()
        } catch (t: Throwable) {
            TelemetryLogger.logError("INIT", "Failed to update core info at launch: ${t.message}", t)
        }
        try {
            refreshAvailableCores()
        } catch (t: Throwable) {
            TelemetryLogger.logError("INIT", "Failed to refresh available cores at launch: ${t.message}", t)
        }

        viewModelScope.launch(Dispatchers.IO) {
            val count = BoxartManager.getInstalledSystemLogosCount(application)
            _uiState.update { it.copy(downloadedLogosCount = count) }
        }

        // Observe Core Updater Status
        viewModelScope.launch {
            coreUpdater.updateStatus.collect { status ->
                if (status is CoreUpdateStatus.Success) {
                    refreshAvailableCores()
                }
            }
        }

        // Load saved user preferences and persistent Libretro settings from DataStore
        initJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val initialPrefsMap = getApplication<Application>().dataStore.data.first().asMap()
                val initialUserFolderStr = initialPrefsMap.entries
                    .firstOrNull { it.key.name == "user_config_folder_uri" }
                    ?.value as? String
                UserConfigManager.activeUserConfigFolderUri = initialUserFolderStr
                val initialOnboardingDone = (initialPrefsMap.entries
                    .firstOrNull { it.key.name == "onboarding_completed" }
                    ?.value as? Boolean) == true
                if (!initialOnboardingDone && initialPrefsMap.size <= 3) {
                    isImportingUserConfig = true
                    try {
                        val restoredSettingsCount = UserConfigExtensions.importAppSettings(getApplication(), initialUserFolderStr)
                        val restoredPathsCount = UserConfigExtensions.importPathsConfig(getApplication(), initialUserFolderStr)
                        if (restoredSettingsCount > 0 || restoredPathsCount > 0) {
                            TelemetryLogger.log("USER_CONFIG", "Auto-restored $restoredSettingsCount settings and $restoredPathsCount paths on fresh install")
                        }
                    } finally {
                        isImportingUserConfig = false
                    }
                }

                val savedSettings = preferences.settingsFlow.first()
                UserConfigManager.activeUserConfigFolderUri = savedSettings.userConfigFolderUri

                // Load custom key mappings
                KeyMappingManager.loadFromJson(savedSettings.keyMappingJson)
                KeyMappingManager.loadPerSystemFromJson(savedSettings.perSystemKeyMappingJson)
                KeyMappingManager.setMenuButtonKeyCode(savedSettings.menuButtonKeyCode)
                KeyMappingManager.setHotkeyButtonKeyCode(savedSettings.hotkeyButtonKeyCode)
                KeyMappingManager.loadHotkeyMappingsFromJson(savedSettings.hotkeyMappingsJson)

                var rootPath = savedSettings.romsRootPath
                val secondaryRootPath = savedSettings.secondaryRomsRootPath
                AppPreferences.saveSyncOrientationSettings(
                    getApplication(),
                    mode = savedSettings.screenOrientationMode,
                    lastOrientation = savedSettings.lastDeviceOrientation
                )
                SystemPathResolver.setRomsRootPath(rootPath)
                SystemPathResolver.setSecondaryRomsRootPath(secondaryRootPath)
                SystemPathResolver.setExplicitCustomSystemUris(savedSettings.customSystemFolderUris)
                if (!rootPath.isNullOrBlank()) {
                    val configuredPhys = try { BoxartManager.resolveDirectoryFromUri(Uri.parse(rootPath)) } catch (_: Exception) { null }
                    if (configuredPhys != null && !configuredPhys.exists()) {
                        val effectiveRoot = SystemPathResolver.getEffectiveRomsRootDirectory()
                        if (effectiveRoot != null && effectiveRoot.exists()) {
                            rootPath = Uri.fromFile(effectiveRoot).toString()
                            SystemPathResolver.setRomsRootPath(rootPath)
                            SystemPathResolver.setExplicitCustomSystemUris(savedSettings.customSystemFolderUris)
                            preferences.setRomsRootPath(rootPath)
                            clearPerSystemFolderOverrides()
                        }
                    }
                }
                val romsRootUri = rootPath?.let { Uri.parse(it) }
                val secondaryRomsRootUri = secondaryRootPath?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                val isOnboardingDone = savedSettings.isOnboardingCompleted || (!rootPath.isNullOrBlank())

                val restoredPaletteIdx = savedSettings.paletteId.coerceIn(0, paletteNames.size - 1)
                val palName = paletteNames[restoredPaletteIdx]
                val filterMode = DisplayFilterMode.fromString(savedSettings.displayFilter)
                val aspectMode = AspectRatioMode.fromString(savedSettings.aspectRatioMode)
                val restoredRecentsJson = if (!savedSettings.recentRomsJson.isNullOrBlank()) {
                    savedSettings.recentRomsJson
                } else {
                    UserConfigExtensions.importRecents(getApplication(), savedSettings.userConfigFolderUri)?.also { imported ->
                        if (imported.isNotBlank() && imported != "[]") {
                            preferences.setRecentRomsJson(imported)
                            TelemetryLogger.log("USER_CONFIG", "Auto-restored recent games from user folder")
                        }
                    }
                }
                val restoredRecents = deserializeRomItems(restoredRecentsJson)
                val restoredCounts = preferences.loadSystemGameCountsFromFile()
                    .ifEmpty { parseSystemGameCountsJson(savedSettings.systemGameCountsJson) }

                // Immediately apply saved settings, recentRomsList, and systemGameCounts to UI state
                // so the library wheel and recents are never empty even if the user navigates before scan finishes.
                _uiState.update {
                    it.copy(
                        isOnboardingCompleted = isOnboardingDone,
                        currentPaletteIndex = restoredPaletteIdx,
                        displayFilter = filterMode,
                        aspectRatioMode = aspectMode,
                        showBezel = savedSettings.showBezel,
                        bezelLoadingMode = savedSettings.bezelLoadingMode,
                        bezelsFolderUri = savedSettings.lastBezelsFolderUri,
                        showOsd = savedSettings.showOsd,
                        skipBiosBySystem = try {
                            val map = mutableMapOf<String, Boolean>()
                            savedSettings.skipBiosBySystemJson?.let {
                                val json = org.json.JSONObject(it)
                                json.keys().forEach { key -> map[key] = json.getBoolean(key) }
                            }
                            map
                        } catch (e: Exception) { emptyMap() },
                        resolutionScaleBySystem = try {
                            val map = mutableMapOf<String, Int>()
                            savedSettings.resolutionScaleBySystemJson?.let {
                                val json = org.json.JSONObject(it)
                                json.keys().forEach { key -> map[key] = json.getInt(key) }
                            }
                            map
                        } catch (e: Exception) { emptyMap() },
                        autoHideControlsWithGamepad = savedSettings.autoHideControlsWithGamepad,
                        ignoredGamepadDevices = savedSettings.ignoredGamepadDevices,
                        turboMultiplier = savedSettings.turboMultiplier,
                        rewindMultiplier = savedSettings.rewindMultiplier,
                        enableRewindHeavySystems = savedSettings.enableRewindHeavySystems,
                        isMuted = savedSettings.isMuted,
                        saveSlot = savedSettings.saveSlot,
                        favoriteRoms = savedSettings.favoriteRoms,
                        selectedRomsRootPathUri = romsRootUri,
                        selectedSecondaryRomsRootPathUri = secondaryRomsRootUri,
                        selectedUserConfigFolderUri = savedSettings.userConfigFolderUri?.let { Uri.parse(it) },
                        selectedGlobalSavesFolderUri = savedSettings.lastGlobalSavesFolderUri?.let { Uri.parse(it) },
                        customSystemFolderUris = savedSettings.customSystemFolderUris,
                        appSettings = savedSettings,
                        segaSixButtonLayout = savedSettings.segaSixButtonLayout,
                        cleanRomTitles = savedSettings.cleanRomTitles,
                        controlsOpacity = savedSettings.controlsOpacity,
                        landscapeControlsOpacity = savedSettings.landscapeControlsOpacity,
                        controlsScale = savedSettings.controlsScale,
                        hapticEnabled = savedSettings.hapticEnabled,
                        hapticIntensity = savedSettings.hapticIntensity,
                        scraperFallbackRegion = savedSettings.scraperFallbackRegion,
                        autoAcceptRecommendedBoxart = savedSettings.autoAcceptRecommendedBoxart,
                        librarySortAscending = savedSettings.librarySortAscending,
                        showRecentsTab = savedSettings.showRecentsTab,
                        librarySystemSortMode = savedSettings.librarySystemSortMode,
                        autoDownloadBoxart = savedSettings.autoDownloadBoxart,
                        ignoredBoxartRoms = savedSettings.ignoredBoxartRoms,
                        scrapeIncludeBoxarts = savedSettings.scrapeIncludeBoxarts,
                        scrapeIncludeWheels = savedSettings.scrapeIncludeWheels,
                        scrapeIncludeVideos = savedSettings.scrapeIncludeVideos,
                        scrapeIncludeDescriptions = savedSettings.scrapeIncludeDescriptions,
                        scrapeIncludeBezels = savedSettings.scrapeIncludeBezels,
                        scrapeOnlyMissingMedia = savedSettings.scrapeOnlyMissingMedia,
                        scrapeLanguage = savedSettings.scrapeLanguage,
                        addExternalLaunchesToRecents = savedSettings.addExternalLaunchesToRecents,
                        screenRotation = savedSettings.screenRotation,
                        screenScale = savedSettings.screenScale,
                        screenScaleX = savedSettings.screenScaleX,
                        screenScaleY = savedSettings.screenScaleY,
                        bezelScaleX = savedSettings.bezelScaleX,
                        bezelScaleY = savedSettings.bezelScaleY,
                        screenOffsetX = savedSettings.screenOffsetX,
                        screenOffsetY = savedSettings.screenOffsetY,
                        downloadBezelOnLaunch = savedSettings.downloadBezelOnLaunch,
                        showMarqueeInsteadOfName = savedSettings.showMarqueeInsteadOfName,
                        disableMediaLoading = savedSettings.disableMediaLoading,
                        preloadLibrariesOnStartup = savedSettings.preloadLibrariesOnStartup,
                        startupFlags = it.startupFlags.copy(
                            continuePreloadInBackground = savedSettings.preloadLibrariesOnStartup
                        ),
                        customBackgroundFileName = savedSettings.customBackgroundFileName,
                        selectedThemeName = savedSettings.selectedThemeName,
                        menuButtonKeyCode = savedSettings.menuButtonKeyCode,
                        hotkeyButtonKeyCode = savedSettings.hotkeyButtonKeyCode,
                        hotkeyMappingsJson = savedSettings.hotkeyMappingsJson ?: KeyMappingManager.hotkeyMappingsToJson(),
                        recentRomsList = restoredRecents,
                        romList = if (it.selectedLibraryTab == LibraryTab.RECENTS && restoredRecents.isNotEmpty()) restoredRecents else it.romList,
                        systemGameCounts = restoredCounts,
                        retroAchievements = it.retroAchievements.copy(
                            enabled = savedSettings.raEnabled,
                            hardcoreMode = savedSettings.raHardcoreMode,
                            translateSpanish = savedSettings.raTranslateSpanish,
                            username = savedSettings.raUsername,
                            password = savedSettings.raPassword,
                            token = savedSettings.raToken,
                            userScore = savedSettings.raUserScore,
                            softcoreScore = savedSettings.raSoftcoreScore,
                            isLoggedIn = savedSettings.raUsername.isNotBlank() && savedSettings.raToken.isNotBlank(),
                            unlockedHistory = UserConfigManager.importRaUnlockedHistory(getApplication(), savedSettings.userConfigFolderUri)
                        )
                    )
                }

                KeyMappingManager.setUserIgnoredDeviceNames(savedSettings.ignoredGamepadDevices)
                refreshHardwareGamepads()

                nativeLibretro.nativeSetPalette(restoredPaletteIdx)
                val initialSkip = savedSettings.skipBiosBySystemJson?.let {
                    try {
                        val json = org.json.JSONObject(it)
                        json.optBoolean("psx", false)
                    } catch (_: Exception) { false }
                } ?: false
                nativeLibretro.nativeSetSkipBios(initialSkip)
                nativeLibretro.nativeSetCoreResolutionScale(1)
                nativeLibretro.nativeSetSelectedBios("psx", savedSettings.selectedPsxBios ?: "scph5501.bin")
                nativeLibretro.nativeSetSaturnLanguage(savedSettings.saturnLanguage)
                nativeLibretro.nativeSetBiosLanguage(savedSettings.biosLanguage)
                nativeLibretro.nativeSetSelectedBios("n3ds_lang", savedSettings.n3dsLanguage)
                nativeLibretro.nativeSetSelectedBios("psp_lang", savedSettings.pspLanguage)
                nativeLibretro.nativeSetDreamcastSettings(savedSettings.dreamcastRegion, savedSettings.dreamcastLanguage, savedSettings.dreamcastBootToBios)
                audio.setMuted(savedSettings.isMuted)
                syncRetroAchievementsConfigToNative()

                val hasRoot = !rootPath.isNullOrBlank() || !secondaryRootPath.isNullOrBlank() || SystemPathResolver.getEffectiveRomsRootDirectory() != null
                fun resolveValidSysUri(savedUriStr: String?, sysId: String): Uri? {
                    val normId = SystemPathResolver.normalizeSystemId(sysId)
                    val explicitCustom = (savedSettings.customSystemFolderUris[normId] ?: savedSettings.customSystemFolderUris[sysId])
                        ?.takeIf { it.isNotBlank() }?.let { try { Uri.parse(it) } catch (_: Exception) { null } }
                    if (explicitCustom != null && SystemPathResolver.isUriValidForSystem(explicitCustom, sysId, isExplicitUserOverride = true)) {
                        return explicitCustom
                    }
                    val savedUri = savedUriStr?.takeIf { it.isNotBlank() }
                        ?.let { try { Uri.parse(it) } catch (_: Exception) { null } }
                        ?.takeIf { SystemPathResolver.isUriValidForSystem(it, sysId) }
                    return savedUri ?: if (hasRoot) SystemPathResolver.getRomDirectoryUri(getApplication(), sysId) else null
                }

                val gbFolderUri = resolveValidSysUri(savedSettings.lastGbFolderUri ?: savedSettings.lastFolderUri, "gb")
                val gbcFolderUri = resolveValidSysUri(savedSettings.lastGbcFolderUri, "gbc")
                val snesFolderUri = resolveValidSysUri(savedSettings.lastSnesFolderUri, "snes")
                val snesMsu1FolderUri = resolveValidSysUri(savedSettings.lastSnesMsu1FolderUri, "snes_msu1")
                val satellaviewFolderUri = resolveValidSysUri(savedSettings.lastSatellaviewFolderUri, "satellaview")
                val sufamiFolderUri = resolveValidSysUri(savedSettings.lastSufamiFolderUri, "sufami")
                val genesisFolderUri = resolveValidSysUri(savedSettings.lastSegaGenesisFolderUri, "genesis")
                val megadriveMsuFolderUri = resolveValidSysUri(savedSettings.lastMegadriveMsuFolderUri, "megadrive_msu")
                val sg1000FolderUri = resolveValidSysUri(savedSettings.lastSegaSg1000FolderUri, "sg1000")
                val smsFolderUri = resolveValidSysUri(savedSettings.lastSegaMasterSystemFolderUri, "sms")
                val ggFolderUri = resolveValidSysUri(savedSettings.lastSegaGameGearFolderUri, "gamegear")
                val sega32xFolderUri = resolveValidSysUri(savedSettings.last32xFolderUri, "sega32x")
                val segacdFolderUri = resolveValidSysUri(savedSettings.lastSegacdFolderUri, "segacd")
                val nesFolderUri = resolveValidSysUri(savedSettings.lastNesFolderUri, "nes")
                val gbaFolderUri = resolveValidSysUri(savedSettings.lastGbaFolderUri, "gba")
                val pceFolderUri = resolveValidSysUri(savedSettings.lastPceFolderUri, "pce")
                val pceCdFolderUri = resolveValidSysUri(savedSettings.lastPceCdFolderUri, "pcenginecd")
                val sgxFolderUri = resolveValidSysUri(savedSettings.lastSgxFolderUri, "supergrafx")
                val ngpFolderUri = resolveValidSysUri(savedSettings.lastNgpFolderUri, "ngp")
                val ngpcFolderUri = resolveValidSysUri(savedSettings.lastNgpcFolderUri, "ngpc")
                val wsFolderUri = resolveValidSysUri(savedSettings.lastWsFolderUri, "wonderswan")
                val wscFolderUri = resolveValidSysUri(savedSettings.lastWscFolderUri, "wonderswancolor")
                val atari2600FolderUri = resolveValidSysUri(savedSettings.lastAtari2600FolderUri, "atari2600")
                val atari5200FolderUri = resolveValidSysUri(savedSettings.lastAtari5200FolderUri, "atari5200")
                val atari7800FolderUri = resolveValidSysUri(savedSettings.lastAtari7800FolderUri, "atari7800")
                val atariLynxFolderUri = resolveValidSysUri(savedSettings.lastAtariLynxFolderUri, "lynx")
                val cps1FolderUri = resolveValidSysUri(null, "cps1")
                val cps2FolderUri = resolveValidSysUri(null, "cps2")
                val cps3FolderUri = resolveValidSysUri(null, "cps3")
                val n64FolderUri = resolveValidSysUri(savedSettings.lastN64FolderUri, "n64")
                val psxFolderUri = resolveValidSysUri(savedSettings.lastPsxFolderUri, "psx")
                val saturnFolderUri = resolveValidSysUri(savedSettings.lastSaturnFolderUri, "saturn")
                val dreamcastFolderUri = resolveValidSysUri(savedSettings.lastDreamcastFolderUri, "dreamcast")
                val ndsFolderUri = resolveValidSysUri(savedSettings.lastNdsFolderUri, "nds")
                val neoGeoFolderUri = resolveValidSysUri(savedSettings.lastNeoGeoFolderUri, "neogeo")
                val neoGeoCdFolderUri = resolveValidSysUri(savedSettings.lastNeoGeoCdFolderUri, "neogeocd")
                val naomiFolderUri = resolveValidSysUri(savedSettings.lastNaomiFolderUri, "naomi")
                val naomi2FolderUri = resolveValidSysUri(savedSettings.lastNaomi2FolderUri, "naomi2")
                val atomiswaveFolderUri = resolveValidSysUri(savedSettings.lastAtomiswaveFolderUri, "atomiswave")
                val gcFolderUri = resolveValidSysUri(savedSettings.lastGcFolderUri, "gc")
                val gchdFolderUri = resolveValidSysUri(savedSettings.lastGchdFolderUri, "gchd")
                val triforceFolderUri = resolveValidSysUri(savedSettings.lastTriforceFolderUri, "triforce")
                val wiiFolderUri = resolveValidSysUri(savedSettings.lastWiiFolderUri, "wii")
                val n3dsFolderUri = resolveValidSysUri(savedSettings.lastN3dsFolderUri, "n3ds")
                val pspFolderUri = resolveValidSysUri(savedSettings.lastPspFolderUri, "psp")

                val biosFolderUri = savedSettings.lastBiosFolderUri?.let { Uri.parse(it) }
                val bezelsFolderUri = savedSettings.lastBezelsFolderUri?.let { Uri.parse(it) }
                if (bezelsFolderUri != null) {
                    BoxartManager.registerConfiguredFolderUri("bezels", bezelsFolderUri.toString())
                }
                val currentBiosStatus = BiosManager.checkBiosStatus(getApplication())
                val legacyFolderUri = savedSettings.lastFolderUri?.let { Uri.parse(it) }
                val coresFolderUri = savedSettings.lastCoresFolderUri?.let { Uri.parse(it) }
                val savedCoreFileName = savedSettings.selectedCoreFileName
                val localCores = romManager.scanCores(coresFolderUri, savedCoreFileName ?: savedSettings.lastCorePath)

                _uiState.update {
                    it.copy(
                        availableLocalCores = localCores,
                        selectedFolderUri = legacyFolderUri,
                        selectedSega32xFolderUri = sega32xFolderUri,
                        selectedSegacdFolderUri = segacdFolderUri,
                        selectedGbFolderUri = gbFolderUri,
                        selectedGbcFolderUri = gbcFolderUri,
                        selectedSnesFolderUri = snesFolderUri,
                        selectedSnesMsu1FolderUri = snesMsu1FolderUri,
                        selectedSatellaviewFolderUri = satellaviewFolderUri,
                        selectedSufamiFolderUri = sufamiFolderUri,
                        selectedSegaGenesisFolderUri = genesisFolderUri,
                        selectedMegadriveMsuFolderUri = megadriveMsuFolderUri,
                        selectedSegaSg1000FolderUri = sg1000FolderUri,
                        selectedSegaMasterSystemFolderUri = smsFolderUri,
                        selectedSegaGameGearFolderUri = ggFolderUri,
                        selectedNesFolderUri = nesFolderUri,
                        selectedGbaFolderUri = gbaFolderUri,
                        selectedPceFolderUri = pceFolderUri,
                        selectedPceCdFolderUri = pceCdFolderUri,
                        selectedSgxFolderUri = sgxFolderUri,
                        selectedNgpFolderUri = ngpFolderUri,
                        selectedNgpcFolderUri = ngpcFolderUri,
                        selectedWsFolderUri = wsFolderUri,
                        selectedWscFolderUri = wscFolderUri,
                        selectedAtari2600FolderUri = atari2600FolderUri,
                        selectedAtari5200FolderUri = atari5200FolderUri,
                        selectedAtari7800FolderUri = atari7800FolderUri,
                        selectedAtariLynxFolderUri = atariLynxFolderUri,
                        selectedCps1FolderUri = cps1FolderUri,
                        selectedCps2FolderUri = cps2FolderUri,
                        selectedCps3FolderUri = cps3FolderUri,
                        selectedN64FolderUri = n64FolderUri,
                        selectedPsxFolderUri = psxFolderUri,
                        selectedSaturnFolderUri = saturnFolderUri,
                        selectedDreamcastFolderUri = dreamcastFolderUri,
                        selectedNdsFolderUri = ndsFolderUri,
                        selectedNeoGeoFolderUri = neoGeoFolderUri,
                        selectedNeoGeoCdFolderUri = neoGeoCdFolderUri,
                        selectedNaomiFolderUri = naomiFolderUri,
                        selectedNaomi2FolderUri = naomi2FolderUri,
                        selectedAtomiswaveFolderUri = atomiswaveFolderUri,
                        selectedGcFolderUri = gcFolderUri,
                        selectedGchdFolderUri = gchdFolderUri,
                        selectedTriforceFolderUri = triforceFolderUri,
                        selectedWiiFolderUri = wiiFolderUri,
                        selectedN3dsFolderUri = n3dsFolderUri,
                        selectedPspFolderUri = pspFolderUri,
                        selectedBiosFolderUri = biosFolderUri,
                        biosStatus = currentBiosStatus,
                        savesFolders = SystemSavesFolderUris(
                            selectedSega32xSavesFolderUri = savedSettings.last32xSavesFolderUri?.let { Uri.parse(it) },
                            selectedGbSavesFolderUri = savedSettings.lastGbSavesFolderUri?.let { Uri.parse(it) },
                            selectedGbcSavesFolderUri = savedSettings.lastGbcSavesFolderUri?.let { Uri.parse(it) },
                            selectedSnesSavesFolderUri = savedSettings.lastSnesSavesFolderUri?.let { Uri.parse(it) },
                            selectedSnesMsu1SavesFolderUri = savedSettings.lastSnesMsu1SavesFolderUri?.let { Uri.parse(it) },
                            selectedSatellaviewSavesFolderUri = savedSettings.lastSatellaviewSavesFolderUri?.let { Uri.parse(it) },
                            selectedSufamiSavesFolderUri = savedSettings.lastSufamiSavesFolderUri?.let { Uri.parse(it) },
                            selectedSegaGenesisSavesFolderUri = savedSettings.lastGenesisSavesFolderUri?.let { Uri.parse(it) },
                            selectedMegadriveMsuSavesFolderUri = savedSettings.lastMegadriveMsuSavesFolderUri?.let { Uri.parse(it) },
                            selectedSegaSg1000SavesFolderUri = savedSettings.lastSg1000SavesFolderUri?.let { Uri.parse(it) },
                            selectedSegaMasterSystemSavesFolderUri = savedSettings.lastMasterSystemSavesFolderUri?.let { Uri.parse(it) },
                            selectedSegaGameGearSavesFolderUri = savedSettings.lastGameGearSavesFolderUri?.let { Uri.parse(it) },
                            selectedNesSavesFolderUri = savedSettings.lastNesSavesFolderUri?.let { Uri.parse(it) },
                            selectedGbaSavesFolderUri = savedSettings.lastGbaSavesFolderUri?.let { Uri.parse(it) },
                            selectedPceSavesFolderUri = savedSettings.lastPceSavesFolderUri?.let { Uri.parse(it) },
                            selectedPceCdSavesFolderUri = savedSettings.lastPceCdSavesFolderUri?.let { Uri.parse(it) },
                            selectedSgxSavesFolderUri = savedSettings.lastSgxSavesFolderUri?.let { Uri.parse(it) },
                            selectedNgpSavesFolderUri = savedSettings.lastNgpSavesFolderUri?.let { Uri.parse(it) },
                            selectedNgpcSavesFolderUri = savedSettings.lastNgpcSavesFolderUri?.let { Uri.parse(it) },
                            selectedWsSavesFolderUri = savedSettings.lastWsSavesFolderUri?.let { Uri.parse(it) },
                            selectedWscSavesFolderUri = savedSettings.lastWscSavesFolderUri?.let { Uri.parse(it) },
                            selectedAtari2600SavesFolderUri = savedSettings.lastAtari2600SavesFolderUri?.let { Uri.parse(it) },
                            selectedAtari5200SavesFolderUri = savedSettings.lastAtari5200SavesFolderUri?.let { Uri.parse(it) },
                            selectedAtari7800SavesFolderUri = savedSettings.lastAtari7800SavesFolderUri?.let { Uri.parse(it) },
                            selectedAtariLynxSavesFolderUri = savedSettings.lastAtariLynxSavesFolderUri?.let { Uri.parse(it) },
                            selectedCps1SavesFolderUri = savedSettings.lastCps1SavesFolderUri?.let { Uri.parse(it) },
                            selectedCps2SavesFolderUri = savedSettings.lastCps2SavesFolderUri?.let { Uri.parse(it) },
                            selectedCps3SavesFolderUri = savedSettings.lastCps3SavesFolderUri?.let { Uri.parse(it) },
                            selectedN64SavesFolderUri = savedSettings.lastN64SavesFolderUri?.let { Uri.parse(it) },
                            selectedPsxSavesFolderUri = savedSettings.lastPsxSavesFolderUri?.let { Uri.parse(it) },
                            selectedSaturnSavesFolderUri = savedSettings.lastSaturnSavesFolderUri?.let { Uri.parse(it) },
                            selectedSegaCdSavesFolderUri = savedSettings.lastSegaCdSavesFolderUri?.let { Uri.parse(it) },
                            selectedDreamcastSavesFolderUri = savedSettings.lastDreamcastSavesFolderUri?.let { Uri.parse(it) },
                            selectedNdsSavesFolderUri = savedSettings.lastNdsSavesFolderUri?.let { Uri.parse(it) },
                            selectedN3dsSavesFolderUri = savedSettings.lastN3dsSavesFolderUri?.let { Uri.parse(it) },
                            selectedNeoGeoSavesFolderUri = savedSettings.lastNeoGeoSavesFolderUri?.let { Uri.parse(it) },
                            selectedNeoGeoCdSavesFolderUri = savedSettings.lastNeoGeoCdSavesFolderUri?.let { Uri.parse(it) },
                            selectedNaomiSavesFolderUri = savedSettings.lastNaomiSavesFolderUri?.let { Uri.parse(it) },
                            selectedNaomi2SavesFolderUri = savedSettings.lastNaomi2SavesFolderUri?.let { Uri.parse(it) },
                            selectedAtomiswaveSavesFolderUri = savedSettings.lastAtomiswaveSavesFolderUri?.let { Uri.parse(it) },
                            selectedGcSavesFolderUri = savedSettings.lastGcSavesFolderUri?.let { Uri.parse(it) },
                            selectedGchdSavesFolderUri = savedSettings.lastGchdSavesFolderUri?.let { Uri.parse(it) },
                            selectedTriforceSavesFolderUri = savedSettings.lastTriforceSavesFolderUri?.let { Uri.parse(it) },
                            selectedWiiSavesFolderUri = savedSettings.lastWiiSavesFolderUri?.let { Uri.parse(it) },
                            selectedPspSavesFolderUri = savedSettings.lastPspSavesFolderUri?.let { Uri.parse(it) }
                        )
                    )
                }

                TelemetryLogger.log("SETTINGS", "Restored settings: Palette=$palName, Filter=${filterMode.name}, Favorites=${savedSettings.favoriteRoms.size}")
                BoxartManager.activeThemeName = savedSettings.selectedThemeName
                BoxartManager.disableMediaLoading = savedSettings.disableMediaLoading

                // Register configured ROM folder URIs with BoxartManager for priority media lookup
                BoxartManager.registerConfiguredFolderUri("gb", (gbFolderUri ?: legacyFolderUri)?.toString())
                BoxartManager.registerConfiguredFolderUri("gbc", gbcFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("gba", gbaFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("snes", snesFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("snes_msu1", snesMsu1FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("satellaview", satellaviewFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("sufami", sufamiFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("megadrive_msu", megadriveMsuFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("md_msu", megadriveMsuFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("megadrive", genesisFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("genesis", genesisFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("sg1000", sg1000FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("mastersystem", smsFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("gamegear", ggFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("sega32x", sega32xFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("segacd", segacdFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("nes", nesFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("pce", pceFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("pcenginecd", pceCdFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("pcecd", pceCdFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("supergrafx", sgxFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("ngp", ngpFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("ngpc", ngpcFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("wswan", wsFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("wswanc", wscFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("atari2600", atari2600FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("atari5200", atari5200FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("atari7800", atari7800FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("lynx", atariLynxFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("cps1", cps1FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("cps2", cps2FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("cps3", cps3FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("n64", n64FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("psx", psxFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("saturn", saturnFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("dreamcast", dreamcastFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("nds", ndsFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("neogeo", neoGeoFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("neogeocd", neoGeoCdFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("naomi", naomiFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("naomi2", naomi2FolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("atomiswave", atomiswaveFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("gc", gcFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("gchd", gchdFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("triforce", triforceFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("wii", wiiFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("n3ds", n3dsFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("3ds", n3dsFolderUri?.toString())
                BoxartManager.registerConfiguredFolderUri("psp", pspFolderUri?.toString())

                // Auto-restore from user config folder if local state is empty (e.g. fresh install)
                val userConfigFolderStr = savedSettings.userConfigFolderUri
                if (savedSettings.favoriteRoms.isEmpty()) {
                    val importedFavs = UserConfigManager.importFavorites(getApplication(), userConfigFolderStr)
                    if (!importedFavs.isNullOrEmpty()) {
                        preferences.setFavoriteRoms(importedFavs)
                        _uiState.update { it.copy(favoriteRoms = importedFavs) }
                        TelemetryLogger.log("USER_CONFIG", "Auto-restored ${importedFavs.size} favorites from user folder")
                    }
                }
                if (savedSettings.keyMappingJson.isNullOrBlank()) {
                    val keyOk = UserConfigManager.importKeyMappings(getApplication(), userConfigFolderStr)
                    if (keyOk) {
                        preferences.setKeyMappingJson(KeyMappingManager.toJson("GLOBAL"))
                        preferences.setPerSystemKeyMappingJson(KeyMappingManager.perSystemToJson())
                        TelemetryLogger.log("USER_CONFIG", "Auto-restored key mappings from user folder")
                    }
                }
                if (savedSettings.customControlsPositionsJson.isNullOrBlank()) {
                    val importedLayout = UserConfigManager.importControlsLayout(getApplication(), userConfigFolderStr)
                    if (!importedLayout.isNullOrBlank()) {
                        preferences.setCustomControlsPositionsJson(importedLayout)
                        _uiState.update { it.copy(appSettings = it.appSettings.copy(customControlsPositionsJson = importedLayout)) }
                        TelemetryLogger.log("USER_CONFIG", "Auto-restored controls layout from user folder")
                    }
                }
                if (savedSettings.raUsername.isBlank() || (savedSettings.raToken.isBlank() && savedSettings.raPassword.isBlank())) {
                    restoreRaFromUserConfigIfNeeded(userConfigFolderStr, allowSilentRefresh = true)
                } else if (savedSettings.raToken.isBlank() && savedSettings.raPassword.isNotBlank()) {
                    refreshRaSessionWithPasswordInBackground(
                        username = savedSettings.raUsername,
                        password = savedSettings.raPassword,
                        enabled = savedSettings.raEnabled,
                        hardcore = savedSettings.raHardcoreMode
                    )
                }
                val persistedBadges = RaRomCacheManager.loadAll(getApplication())
                if (persistedBadges.isNotEmpty()) {
                    _uiState.update { cur ->
                        cur.copy(
                            retroAchievements = cur.retroAchievements.copy(
                                romBadgeCache = persistedBadges + cur.retroAchievements.romBadgeCache
                            )
                        )
                    }
                }
                val biosImportSummary = UserConfigExtensions.importBiosFolder(getApplication(), userConfigFolderStr)
                if (biosImportSummary.copiedFiles > 0) {
                    val updatedBiosStatus = BiosManager.checkBiosStatus(getApplication())
                    _uiState.update {
                        it.copy(
                            biosStatus = updatedBiosStatus,
                            biosRefreshKey = System.currentTimeMillis()
                        )
                    }
                }
                startAutoUserConfigBackupObserver()

                if (!isOnboardingDone) {
                    _uiState.update { it.copy(isAppInitializing = false) }
                    return@launch
                }

                if (!savedSettings.isOnboardingCompleted) {
                    preferences.setOnboardingCompleted(true)
                }
                if (!savedSettings.hasCompletedFirstRunScan) {
                    preferences.setHasCompletedFirstRunScan(true)
                }

                // Fast startup: load gamelists in memory or create missing gamelists
                triggerFullStartupScan(forceRefreshStorage = false)
            } catch (e: Exception) {
                TelemetryLogger.logError("SETTINGS", "Error reading saved settings", e)
                _uiState.update { it.copy(isAppInitializing = false) }
            }
        }
    }

    private fun GameEntry.toRomItem(systemDir: File, systemId: String): RomItem {
        val cleanRel = this.path.replace('\\', '/').trimStart('.').trimStart('/')
        val fileName = cleanRel.ifBlank { this.path.substringAfterLast("/") }
        val rawFile = File(systemDir, fileName)
        val normSysId = SystemPathResolver.normalizeSystemId(systemId)
        val isMdSystem = normSysId in setOf("megadrive_msu", "genesis", "sega32x")
        val isCdAudioSys = normSysId in setOf("pcenginecd", "segacd", "neogeocd", "psx", "saturn", "dreamcast")
        val file = if (rawFile.isDirectory) {
            val subs = rawFile.listFiles() ?: emptyArray()
            subs.firstOrNull { it.name.equals("EBOOT.PBP", true) }
                ?: subs.firstOrNull { it.name.endsWith(".m3u", true) }
                ?: subs.firstOrNull { it.name.endsWith(".chd", true) }
                ?: (if (isCdAudioSys) {
                    subs.firstOrNull { it.name.endsWith(".cue", true) }
                        ?: subs.firstOrNull { it.name.endsWith(".ccd", true) }
                        ?: subs.firstOrNull { it.name.endsWith(".gdi", true) }
                        ?: subs.firstOrNull { it.name.endsWith(".toc", true) }
                        ?: subs.firstOrNull { it.name.endsWith(".mds", true) }
                } else null)
                ?: subs.firstOrNull { it.name.endsWith(".iso", true) }
                ?: subs.firstOrNull { it.name.endsWith(".cso", true) }
                ?: subs.firstOrNull { it.name.endsWith(".pbp", true) }
                ?: subs.firstOrNull { it.name.endsWith(".md", true) }
                ?: subs.firstOrNull { it.name.endsWith(".gen", true) }
                ?: subs.firstOrNull { it.name.endsWith(".smd", true) }
                ?: subs.firstOrNull { it.name.endsWith(".sgd", true) }
                ?: subs.firstOrNull { it.name.endsWith(".68k", true) }
                ?: if (isMdSystem) {
                    subs.firstOrNull { it.name.endsWith(".bin", true) && !it.name.contains("track", ignoreCase = true) }
                        ?: subs.firstOrNull { it.name.endsWith(".bin", true) }
                        ?: subs.firstOrNull { it.name.endsWith(".cue", true) }
                } else {
                    subs.firstOrNull { it.name.endsWith(".cue", true) }
                }
                ?: subs.firstOrNull { it.name.endsWith(".sfc", true) }
                ?: subs.firstOrNull { it.name.endsWith(".smc", true) }
                ?: subs.firstOrNull { it.name.endsWith(".bs", true) }
                ?: subs.firstOrNull { it.name.endsWith(".st", true) }
                ?: subs.firstOrNull { it.name.endsWith(".zip", true) }
                ?: subs.firstOrNull { it.name.endsWith(".bin", true) }
                ?: rawFile
        } else rawFile
        val effectiveFileName = if (rawFile.isDirectory && file != rawFile) "$fileName/${file.name}" else fileName
        val uri = Uri.fromFile(file)
        val ext = file.name.substringAfterLast('.', "").uppercase()
        val isColor = ext == "GBC" || ext == "GBA" || ext == "SFX" || ext == "SFC" || ext == "SMC" || ext == "MD"
        val folderPart = if (effectiveFileName.contains('/')) effectiveFileName.substringBefore('/') else ""
        val isGeneric = BoxartManager.isGenericLauncherFileName(file.name)
        val isPoisoned = folderPart.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(folderPart, this.name)
        val cleanFolderTitle = if (folderPart.isNotBlank()) {
            folderPart.replace(Regex("""\s*\((?:msu-?md|md\+|mdplus|msu-?1?)\)\s*""", RegexOption.IGNORE_CASE), "").trim()
        } else ""
        val rawStem = BoxartManager.resolveRomMediaStem(effectiveFileName, if (isPoisoned) cleanFolderTitle else this.name)
        val sysLower = systemId.lowercase()
        val resolvedTitle = when {
            isPoisoned || BoxartManager.isGenericLauncherFileName(this.name) -> {
                cleanFolderTitle.ifBlank { rawStem }
            }
            this.name.trim().isNotBlank() -> this.name.trim()
            cleanFolderTitle.isNotBlank() -> cleanFolderTitle
            else -> rawFile.name.replace(Regex("""\s*\((?:msu-?md|md\+|mdplus|msu-?1?)\)\s*""", RegexOption.IGNORE_CASE), "").trim().ifBlank { rawStem }
        }

        val cleanImg = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.image).nameWithoutExtension)) "" else this.image
        val cleanMarq = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.marquee).nameWithoutExtension)) "" else this.marquee
        val cleanVid = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.video).nameWithoutExtension)) "" else this.video
        val cleanBez = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.bezel).nameWithoutExtension)) "" else this.bezel
        val effectiveEntry = this.copy(
            name = resolvedTitle,
            desc = if (isPoisoned) "" else this.desc,
            image = cleanImg.ifBlank { "./images/$rawStem.png" },
            marquee = cleanMarq.ifBlank { "./marquees/$rawStem.png" },
            video = cleanVid.ifBlank { "./videos/$rawStem.mp4" },
            bezel = cleanBez
        )
        val normalizedSysTag = if (SystemPathResolver.normalizeSystemId(sysLower) == "megadrive_msu") {
            "MEGADRIVE_MSU"
        } else if (SystemPathResolver.normalizeSystemId(sysLower) == "satellaview") {
            "SATELLAVIEW"
        } else if (SystemPathResolver.normalizeSystemId(sysLower) == "sufami") {
            "SUFAMI"
        } else if (SystemPathResolver.normalizeSystemId(sysLower) == "pcenginecd") {
            "PCECD"
        } else if (sysLower in listOf("snes_msu1", "msu1") || sysLower.contains("msu")) {
            "SNES_MSU1"
        } else if (sysLower == "neogeocd" || sysLower == "neocd") {
            "NEOCD"
        } else {
            systemId.uppercase()
        }
        val resolvedSizeBytes = romManager.resolveEffectiveRomSizeBytes(systemDir, file, ext)
        val item = RomItem(
            uri = uri,
            fileName = effectiveFileName,
            internalTitle = resolvedTitle,
            sizeBytes = resolvedSizeBytes,
            isColor = isColor,
            extension = ext,
            systemTag = normalizedSysTag
        )
        BoxartManager.registerGamelistMetadata(systemDir, systemId, item, effectiveEntry)
        return item
    }

    private fun GameEntry.toRomItemFromUri(systemUri: Uri, systemId: String, context: Context): RomItem {
        val systemDir = BoxartManager.resolveDirectoryFromUri(systemUri)
        if (systemDir != null && systemDir.exists() && systemDir.isDirectory && systemDir.canRead()) {
            return toRomItem(systemDir, systemId)
        }
        val cleanRel = this.path.replace('\\', '/').trimStart('.').trimStart('/')
        val fileName = cleanRel.ifBlank { this.path.substringAfterLast("/") }
        val childUri = SafFastHelper.buildChildDocumentUri(systemUri, fileName)
        val ext = fileName.substringAfterLast(".").uppercase()
        val isColor = ext == "GBC" || ext == "GBA" || ext == "SFX" || ext == "SFC" || ext == "SMC" || ext == "MD"
        val folderPart = if (fileName.contains('/')) fileName.substringBefore('/') else ""
        val isGeneric = BoxartManager.isGenericLauncherFileName(File(fileName).name)
        val isPoisoned = folderPart.isNotBlank() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(folderPart, this.name)
        val cleanFolderTitle = if (folderPart.isNotBlank()) {
            folderPart.replace(Regex("""\s*\((?:msu-?md|md\+|mdplus|msu-?1?)\)\s*""", RegexOption.IGNORE_CASE), "").trim()
        } else ""
        val rawStem = BoxartManager.resolveRomMediaStem(fileName, if (isPoisoned) cleanFolderTitle else this.name)
        val sysLower = systemId.lowercase()
        val resolvedTitle = when {
            isPoisoned || BoxartManager.isGenericLauncherFileName(this.name) -> {
                cleanFolderTitle.ifBlank { rawStem }
            }
            this.name.trim().isNotBlank() -> this.name.trim()
            cleanFolderTitle.isNotBlank() -> cleanFolderTitle
            else -> File(fileName).name.replace(Regex("""\s*\((?:msu-?md|md\+|mdplus|msu-?1?)\)\s*""", RegexOption.IGNORE_CASE), "").trim().ifBlank { rawStem }
        }

        val cleanImg = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.image).nameWithoutExtension)) "" else this.image
        val cleanMarq = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.marquee).nameWithoutExtension)) "" else this.marquee
        val cleanVid = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.video).nameWithoutExtension)) "" else this.video
        val cleanBez = if (isPoisoned || BoxartManager.isGenericLauncherFileName(File(this.bezel).nameWithoutExtension)) "" else this.bezel
        val effectiveEntry = this.copy(
            name = resolvedTitle,
            desc = if (isPoisoned) "" else this.desc,
            image = cleanImg.ifBlank { "./images/$rawStem.png" },
            marquee = cleanMarq.ifBlank { "./marquees/$rawStem.png" },
            video = cleanVid.ifBlank { "./videos/$rawStem.mp4" },
            bezel = cleanBez
        )
        val normalizedSysTag = if (SystemPathResolver.normalizeSystemId(sysLower) == "megadrive_msu") {
            "MEGADRIVE_MSU"
        } else if (SystemPathResolver.normalizeSystemId(sysLower) == "satellaview") {
            "SATELLAVIEW"
        } else if (SystemPathResolver.normalizeSystemId(sysLower) == "sufami") {
            "SUFAMI"
        } else if (SystemPathResolver.normalizeSystemId(sysLower) == "pcenginecd") {
            "PCECD"
        } else if (sysLower in listOf("snes_msu1", "msu1") || sysLower.contains("msu")) {
            "SNES_MSU1"
        } else if (sysLower == "neogeocd" || sysLower == "neocd") {
            "NEOCD"
        } else {
            systemId.uppercase()
        }
        val resolvedSizeBytes = if (childUri.scheme == "file") {
            childUri.path?.let { File(it) }?.takeIf { it.exists() }?.let { f ->
                romManager.resolveEffectiveRomSizeBytes(f.parentFile, f, ext)
            } ?: 0L
        } else {
            0L
        }
        val item = RomItem(
            uri = childUri,
            fileName = fileName,
            internalTitle = resolvedTitle,
            sizeBytes = resolvedSizeBytes,
            isColor = isColor,
            extension = ext,
            systemTag = normalizedSysTag
        )
        BoxartManager.registerGamelistMetadata(null, systemId, item, effectiveEntry)
        return item
    }

    private fun applySyncedGamelistTitles(roms: List<RomItem>, syncedEntries: List<GameEntry>): List<RomItem> {
        if (syncedEntries.isEmpty()) return roms
        val entriesByRelPath = syncedEntries.associateBy {
            it.path.replace('\\', '/').trimStart('.').trimStart('/').trimEnd('/').lowercase(Locale.ROOT)
        }
        val entriesByFolder = syncedEntries
            .filter { it.path.replace('\\', '/').trimStart('.').trimStart('/').contains('/') }
            .associateBy {
                it.path.replace('\\', '/').trimStart('.').trimStart('/').substringBefore('/').lowercase(Locale.ROOT)
            }
        val entriesBySimple = syncedEntries
            .filterNot {
                val p = it.path.replace('\\', '/').trimStart('.').trimStart('/')
                p.contains('/') || BoxartManager.isGenericLauncherFileName(File(p).name)
            }
            .associateBy { File(it.path).name.lowercase(Locale.ROOT) }
        val entriesByStem = syncedEntries
            .filterNot {
                val p = it.path.replace('\\', '/').trimStart('.').trimStart('/')
                p.contains('/') || BoxartManager.isGenericLauncherFileName(File(p).name)
            }
            .associateBy { File(it.path).nameWithoutExtension.lowercase(Locale.ROOT) }

        return roms.map { rom ->
            val relNorm = rom.fileName.replace('\\', '/').trimStart('.').trimStart('/').trimEnd('/').lowercase(Locale.ROOT)
            val simple = relNorm.substringAfterLast('/')
            val stem = simple.substringBeforeLast('.')
            val subFolder = if (relNorm.contains('/')) relNorm.substringBefore('/') else ""
            val isGeneric = BoxartManager.isGenericLauncherFileName(simple)
            val matched = entriesByRelPath[relNorm]
                ?: (if (subFolder.isNotEmpty()) entriesByFolder[subFolder] ?: entriesByRelPath[subFolder] else null)
                ?: (if (!isGeneric && subFolder.isEmpty()) entriesBySimple[simple] ?: entriesByStem[stem] else null)
            if (matched != null && matched.name.isNotBlank() && !BoxartManager.isGenericLauncherFileName(matched.name) &&
                !(subFolder.isNotEmpty() && isGeneric && BoxartManager.isSubfolderTitlePoisoned(subFolder, matched.name))
            ) {
                rom.copy(internalTitle = matched.name)
            } else {
                rom
            }
        }
    }

    private fun isDedicatedFolderForSystem(systemId: String, systemDir: File?, targetUri: Uri?): Boolean {
        val aliases = SystemPathResolver.getAliasesForSystem(systemId).map { it.lowercase() }.toSet()
        if (systemDir != null && (aliases.contains(systemDir.name.lowercase().trim()) || SystemPathResolver.matchesSystemFolderName(systemDir.name, systemId))) {
            return true
        }
        if (targetUri != null) {
            val decoded = try { Uri.decode(Uri.decode(targetUri.toString())) } catch (_: Exception) { targetUri.toString() }
            val clean = decoded.lowercase().substringBefore('?').replace('\\', '/').replace(':', '/').trimEnd('/')
            val lastSegment = clean.substringAfterLast('/')
            if (aliases.contains(lastSegment) || SystemPathResolver.matchesSystemFolderName(lastSegment, systemId)) return true
            for (alias in aliases) {
                if (clean.contains("/$alias/") || clean.endsWith("/$alias")) return true
            }
        }
        return false
    }

    private fun isMdMsuRom(r: RomItem): Boolean {
        val cleanRel = r.fileName.replace('\\', '/').lowercase(Locale.ROOT)
        val tagLower = r.systemTag.lowercase(Locale.ROOT)
        val uriLower = try { Uri.decode(Uri.decode(r.uri.toString())).lowercase(Locale.ROOT) } catch (_: Exception) { r.uri.toString().lowercase(Locale.ROOT) }
        return SystemPathResolver.normalizeSystemId(tagLower) == "megadrive_msu" ||
            SystemPathResolver.isMdMsuIdentifier(tagLower) ||
            SystemPathResolver.isMdMsuIdentifier(uriLower) ||
            uriLower.contains("megadrive_msu") || uriLower.contains("megadrive-msu") || uriLower.contains("megadrivemsu") ||
            uriLower.contains("megadrive msu") || uriLower.contains("mega drive msu") || uriLower.contains("mega_drive_msu") || uriLower.contains("mega-drive-msu") ||
            uriLower.contains("sega megadrive msu") || uriLower.contains("sega mega drive msu") ||
            uriLower.contains("md_msu") || uriLower.contains("md-msu") || uriLower.contains("md msu") || uriLower.contains("msu-md") || uriLower.contains("msumd") || uriLower.contains("genesis_msu") ||
            cleanRel.contains("msu-md") || cleanRel.contains("msumd") || cleanRel.contains("(md+)") || cleanRel.contains("(mdplus)")
    }

    private fun rescueEmbeddedMdMsuFromGenesis(
        genesisDir: File?,
        genesisUri: Uri?,
        countsMap: MutableMap<String, Int>? = null
    ): List<RomItem> {
        val rescued = try {
            if (genesisDir != null && genesisDir.exists() && genesisDir.canRead()) {
                romManager.scanEmbeddedMdMsuInDir(genesisDir)
            } else if (genesisUri != null) {
                romManager.scanEmbeddedMdMsuInSaf(genesisUri)
            } else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        if (rescued.isEmpty()) return emptyList()
        loadedSystems.add(LibraryTab.MEGADRIVE_MSU)
        var mergedSize = rescued.size
        _uiState.update { curr ->
            val updatedMdMsu = (curr.megadriveMsuRomList + rescued).distinctBy { it.fileName.lowercase(Locale.ROOT) }
            mergedSize = updatedMdMsu.size
            val updatedCounts = curr.systemGameCounts.toMutableMap().apply {
                this["megadrive_msu"] = mergedSize
                this["MEGADRIVE_MSU"] = mergedSize
                this["MD_MSU"] = mergedSize
                this["Mega Drive MSU"] = mergedSize
                this["Mega Drive MSU (CD Audio)"] = mergedSize
            }
            curr.copy(
                megadriveMsuRomList = updatedMdMsu,
                romList = if (curr.selectedLibraryTab == LibraryTab.MEGADRIVE_MSU) updatedMdMsu else curr.romList,
                systemGameCounts = updatedCounts
            )
        }
        if (countsMap != null) {
            synchronized(countsMap) {
                countsMap["megadrive_msu"] = mergedSize
                countsMap["MEGADRIVE_MSU"] = mergedSize
                countsMap["MD_MSU"] = mergedSize
                countsMap["Mega Drive MSU"] = mergedSize
                countsMap["Mega Drive MSU (CD Audio)"] = mergedSize
            }
        }
        return rescued
    }

    private fun isMsu1Rom(r: RomItem): Boolean {
        if (isMdMsuRom(r)) return false
        val cleanRel = r.fileName.replace('\\', '/').lowercase(Locale.ROOT)
        val ext = r.extension.lowercase(Locale.ROOT).trimStart('.')
        return ext == "msu" || ext == "pcm" ||
            cleanRel.contains("msu1") || cleanRel.contains("_msu") || cleanRel.contains("(msu") ||
            r.systemTag.contains("msu", ignoreCase = true) ||
            r.uri.toString().lowercase(Locale.ROOT).contains("msu")
    }

    private fun filterAndTagSystemRoms(
        systemId: String,
        displayName: String,
        rawRoms: List<RomItem>,
        systemDir: File?,
        targetUri: Uri?,
        fromGamelist: Boolean = false
    ): List<RomItem> {
        val deduped = romManager.filterDuplicateDiscBins(rawRoms)
        val sysLower = systemId.lowercase()
        val normSys = SystemPathResolver.normalizeSystemId(sysLower)
        val canonicalTag = when (normSys) {
            "megadrive_msu" -> "MEGADRIVE_MSU"
            "snes_msu1", "msu1" -> "SNES_MSU1"
            "satellaview" -> "SATELLAVIEW"
            "sufami" -> "SUFAMI"
            "pcenginecd" -> "PCECD"
            "neogeocd", "neocd" -> "NEOCD"
            "neogeo" -> "NEOGEO"
            "naomi", "seganaomi", "sega_naomi" -> "NAOMI"
            "naomi2", "naomi_2", "sega_naomi_2", "seganaomi2" -> "NAOMI2"
            "atomiswave", "awave", "sammy_atomiswave" -> "ATOMISWAVE"
            "gc", "gamecube", "ngc", "nintendo_gamecube" -> "GC"
            "gchd", "gamecube_hd", "gamecubehd", "gc_hd" -> "GCHD"
            "triforce", "sega_triforce", "sega-triforce", "segatriforce", "namco_triforce" -> "TRIFORCE"
            "wii", "nintendo_wii", "nintendowii", "rvl" -> "WII"
            "n3ds", "3ds", "nintendo3ds", "nintendo_3ds" -> "3DS"
            "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable" -> "PSP"
            "cps1" -> "CPS1"
            "cps2" -> "CPS2"
            "cps3" -> "CPS3"
            else -> displayName
        }
        if (sysLower == "snes") {
            return deduped.filterNot { r -> isMsu1Rom(r) }.map { r ->
                if (r.systemTag.isBlank() || !r.systemTag.equals(canonicalTag, ignoreCase = true)) {
                    r.copy(systemTag = canonicalTag)
                } else r
            }
        }
        if (sysLower == "snes_msu1" || sysLower == "msu1") {
            return deduped.map { r ->
                r.copy(systemTag = "SNES_MSU1")
            }
        }
        if (sysLower in listOf("genesis", "megadrive", "md")) {
            return deduped.filterNot { r -> isMdMsuRom(r) }.map { r ->
                if (r.systemTag.isBlank() || !r.systemTag.equals(canonicalTag, ignoreCase = true)) {
                    r.copy(systemTag = canonicalTag)
                } else r
            }
        }
        if (normSys == "megadrive_msu") {
            return deduped.map { r ->
                r.copy(systemTag = "MEGADRIVE_MSU")
            }
        }
        if (sysLower in listOf("psp", "sony_psp", "playstationportable", "playstation_portable")) {
            val pspExts = setOf("iso", "cso", "chd", "pbp", "zip", "7z")
            return deduped.filter { r ->
                val extLower = r.extension.lowercase().trimStart('.').ifBlank {
                    r.fileName.substringAfterLast('.', "").lowercase()
                }
                extLower in pspExts
            }.map { r ->
                r.copy(systemTag = canonicalTag)
            }
        }
        if (sysLower !in listOf("cps1", "cps2", "cps3", "neogeo", "neogeocd", "neocd", "naomi", "naomi2", "atomiswave")) {
            return deduped.map { r ->
                if (r.systemTag.isBlank() || !r.systemTag.equals(canonicalTag, ignoreCase = true)) {
                    r.copy(systemTag = canonicalTag)
                } else r
            }
        }
        val isDedicated = isDedicatedFolderForSystem(systemId, systemDir, targetUri)
        val discExts = setOf("chd", "cue", "iso", "ccd", "mdf", "mds", "img")
        val neoGeoCartExts = setOf("zip", "7z", "neo")
        val neoGeoCdDiscExts = setOf("chd", "cue", "ccd", "iso")
        val naomiAtomiswaveExts = setOf("zip", "7z", "lst", "bin", "dat", "chd")
        val biosZips = setOf(
            "neogeo.zip", "neogeo.7z", "neocd.zip", "neocdz.zip", "uni-bios.zip", "pgm.zip", "qsound.zip", "ym2608.zip",
            "naomi.zip", "naomi.7z", "naomi2.zip", "naomi2.7z", "awbios.zip", "awbios.7z", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip"
        )
        return deduped.filter { rom ->
            val cleanRel = rom.fileName.replace('\\', '/').trimStart('.').trimStart('/')
            val baseFileName = cleanRel.substringAfterLast('/').lowercase()
            if (baseFileName in biosZips) return@filter false
            if (!fromGamelist && systemDir != null && systemDir.exists() && systemDir.isDirectory) {
                val f1 = File(systemDir, cleanRel)
                val f2 = File(systemDir, rom.fileName.substringAfterLast('/'))
                if (!f1.exists() && !f2.exists()) return@filter false
            }
            val extLower = rom.extension.lowercase().trimStart('.').ifBlank {
                rom.fileName.substringAfterLast('.', "").lowercase()
            }
            if (isDedicated) {
                return@filter when (sysLower) {
                    "cps1", "cps2" -> extLower !in discExts
                    "neogeo" -> extLower in neoGeoCartExts
                    "neogeocd", "neocd" -> extLower in neoGeoCdDiscExts
                    "naomi", "naomi2", "atomiswave" -> extLower in naomiAtomiswaveExts
                    else -> true
                }
            }
            val isDisc = extLower in discExts
            val isNeoGeoCartExt = extLower in neoGeoCartExts
            val isNeoGeoCdDiscExt = extLower in neoGeoCdDiscExts
            when (sysLower) {
                "cps1", "cps2" -> !isDisc
                "cps3" -> true
                "neogeo" -> isNeoGeoCartExt || extLower == "neo"
                "neogeocd", "neocd" -> isNeoGeoCdDiscExt
                "naomi", "naomi2", "atomiswave" -> extLower in naomiAtomiswaveExts
                else -> true
            }
        }.map { r ->
            r.copy(
                systemTag = canonicalTag
            )
        }
    }

    fun updateCoreInfo() {
        val info = try {
            nativeLibretro.nativeGetCoreInfo() ?: CoreInfo("No Core Loaded", "-", "gb|gbc|zip|7z", false)
        } catch (e: Throwable) {
            CoreInfo("No Core Loaded", "-", "gb|gbc|zip|7z", false)
        }
        val lowerName = info.name.lowercase()
        val currentTag = _uiState.value.systemTag
        val is32x = currentTag == "32X" || (lowerName.contains("picodrive") && currentTag == "32X") || lowerName.contains("32x")
        val isSnes = lowerName.contains("snes") || lowerName.contains("bsnes") || currentTag == "SNES"
        val isGg = currentTag == "GG" || (lowerName.contains("gearsystem") && currentTag == "GG") || (lowerName.contains("genesis_plus_gx") && currentTag == "GG")
        val isSms = currentTag == "SMS" || (lowerName.contains("gearsystem") && currentTag != "GG") || (lowerName.contains("genesis_plus_gx") && currentTag == "SMS")
        val isGenesis = !is32x && ((currentTag == "MD" || currentTag == "GENESIS") ||
                ((lowerName.contains("genesis") || lowerName.contains("picodrive") || lowerName.contains("blastem")) && currentTag != "GG" && currentTag != "SMS"))
        val isPce = currentTag == "PCE" || lowerName.contains("mednafen_pce")
        val isSgx = currentTag == "SGX" || lowerName.contains("supergrafx")
        val isNgp = currentTag == "NGP"
        val isNgpc = currentTag == "NGPC" || lowerName.contains("mednafen_ngp") || lowerName.contains("ngp")
        val isWs = currentTag == "WS" || (lowerName.contains("wswan") && currentTag != "WSC")
        val isWsc = currentTag == "WSC" || (lowerName.contains("wswan") && currentTag == "WSC")
        _uiState.update {
            it.copy(
                coreInfo = info
            )
        }
        TelemetryLogger.log("CORE", "Active Core: ${info.name} v${info.version} (dynamic: ${info.isDynamic})")
    }

    fun refreshAvailableCores() {
        val onlineCores = coreUpdater.getAvailableCores()
        val localCores = romManager.scanCores(_uiState.value.selectedCoresFolderUri, _uiState.value.selectedCoreFileName)
        _uiState.update {
            it.copy(
                availableOnlineCores = onlineCores,
                availableLocalCores = localCores
            )
        }
    }

    private var mediaPreloadJob: Job? = null

    fun preloadMediaCache(roms: List<RomItem>, systemName: String = "") {
        if (roms.isEmpty()) return
        mediaPreloadJob?.cancel()
        mediaPreloadJob = viewModelScope.launch(Dispatchers.IO) {
            roms.forEach { rom ->
                BoxartManager.findLocalBoxartFile(getApplication(), rom)
                BoxartManager.findLocalWheelFile(getApplication(), rom)
            }
        }
    }

    private fun scanAndLoadFolder(
        treeUri: Uri,
        systemTag: String,
        systemDisplayName: String,
        savePref: suspend (String) -> Unit,
        updateRomList: (List<RomItem>, EmulatorState) -> EmulatorState
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isScanningLibrary = true,
                    scanningStatusMessage = "Escaneando biblioteca de $systemDisplayName..."
                )
            }
            savePref(treeUri.toString())
            val systemDir = BoxartManager.resolveDirectoryFromUri(treeUri)
            val rawRoms = romManager.scanFolder(treeUri, forceRefresh = true, overrideSystemTag = systemDisplayName)
            val roms = filterAndTagSystemRoms(systemTag, systemDisplayName, rawRoms, systemDir, treeUri)
            if (systemTag.equals("snes", ignoreCase = true)) {
                val msu1Found = rawRoms.filter { isMsu1Rom(it) }.map { r ->
                    val currentTitle = r.internalTitle.ifBlank { r.fileName.substringBeforeLast('.') }
                    val cleanTitle = if (currentTitle.contains("(MSU1)", ignoreCase = true) || currentTitle.contains("(MSU-1)", ignoreCase = true)) {
                        currentTitle.replace(Regex("(?i)\\s*\\(MSU-?1\\)\\s*"), " ").replace(Regex("\\s+"), " ").trim()
                    } else currentTitle
                    r.copy(systemTag = "SNES_MSU1", internalTitle = cleanTitle)
                }
                if (msu1Found.isNotEmpty()) {
                    _uiState.update { curr ->
                        val updatedMsu1 = (curr.snesMsu1RomList + msu1Found).distinctBy { it.fileName }
                        curr.copy(
                            snesMsu1RomList = updatedMsu1,
                            romList = if (curr.selectedLibraryTab == LibraryTab.SNES_MSU1) updatedMsu1 else curr.romList
                        )
                    }
                }
            }
            val updatedCounts = _uiState.value.systemGameCounts.toMutableMap().apply {
                put(systemTag.lowercase(), roms.size)
                put(systemTag.uppercase(), roms.size)
                put(systemDisplayName, roms.size)
            }
            _uiState.update { current ->
                val next = updateRomList(roms, current)
                next.copy(
                    isScanningLibrary = false,
                    scanningStatusMessage = null,
                    systemGameCounts = updatedCounts
                )
            }
            preferences.saveSystemGameCounts(updatedCounts)
            TelemetryLogger.log("STORAGE", "$systemDisplayName folder configured: $treeUri. Found ${roms.size} games.")
            if (roms.isNotEmpty()) {
                val repository = GamelistRepository()
                repository.syncRomsListToGamelist(
                    context = getApplication(),
                    systemId = systemTag,
                    systemUri = treeUri,
                    systemDir = BoxartManager.resolveDirectoryFromUri(treeUri),
                    roms = roms
                )
            }
            updateActiveSystems()
            preloadMediaCache(roms, systemDisplayName)
            scrapeBoxartsInBackground(roms, systemTag)
        }
    }

    fun onGbFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedGbFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("gb", treeUri.toString())
        scanAndLoadFolder(treeUri, "gb", "Game Boy", { preferences.setLastGbFolderUri(it) }) { roms, state ->
            state.copy(gbRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAME_BOY) roms else state.romList)
        }
    }

    fun onGbcFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedGbcFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("gbc", treeUri.toString())
        scanAndLoadFolder(treeUri, "gbc", "Game Boy Color", { preferences.setLastGbcFolderUri(it) }) { roms, state ->
            state.copy(gbcRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAME_BOY_COLOR) roms else state.romList)
        }
    }

    fun onSnesFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSnesFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("snes", treeUri.toString())
        scanAndLoadFolder(treeUri, "snes", "Super Nintendo", { preferences.setLastSnesFolderUri(it) }) { roms, state ->
            state.copy(snesRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SNES) roms else state.romList)
        }
    }

    fun onSnesMsu1FolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSnesMsu1FolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("snes_msu1", treeUri.toString())
        scanAndLoadFolder(treeUri, "snes_msu1", "SNES MSU-1", { preferences.setLastSnesMsu1FolderUri(it) }) { roms, state ->
            state.copy(snesMsu1RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SNES_MSU1) roms else state.romList)
        }
    }

    fun onSegaGenesisFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSegaGenesisFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("genesis", treeUri.toString())
        BoxartManager.registerConfiguredFolderUri("megadrive", treeUri.toString())
        scanAndLoadFolder(treeUri, "genesis", "Sega Genesis", { preferences.setLastSegaGenesisFolderUri(it) }) { roms, state ->
            state.copy(segaGenesisRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_GENESIS) roms else state.romList)
        }
    }

    fun onMegadriveMsuFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedMegadriveMsuFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("megadrive_msu", treeUri.toString())
        BoxartManager.registerConfiguredFolderUri("md_msu", treeUri.toString())
        scanAndLoadFolder(treeUri, "megadrive_msu", "Mega Drive MSU", { preferences.setLastMegadriveMsuFolderUri(it) }) { roms, state ->
            state.copy(megadriveMsuRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.MEGADRIVE_MSU) roms else state.romList)
        }
    }

    fun onSegaSg1000FolderSelected(treeUri: Uri) {
        onCustomSystemFolderSelected("sg1000", treeUri)
    }

    fun onCustomSystemFolderSelected(systemId: String, treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        val normId = SystemPathResolver.normalizeSystemId(systemId)
        val uriStr = treeUri.toString()
        SystemPathResolver.setExplicitCustomSystemUri(normId, uriStr)
        BoxartManager.registerConfiguredFolderUri(normId, uriStr)
        BoxartManager.registerConfiguredFolderUri(systemId, uriStr)
        val sys = RetroSystemRegistry.systems.firstOrNull { SystemPathResolver.normalizeSystemId(it.id) == normId }
        val displayName = sys?.displayName ?: systemId.uppercase()

        _uiState.update { state ->
            val updatedCustomMap = state.customSystemFolderUris.toMutableMap().apply {
                put(normId, uriStr)
            }
            updateSelectedFolderUriForSystem(normId, treeUri, state).copy(
                customSystemFolderUris = updatedCustomMap,
                statusMessage = "Escaneando carpeta personalizada de $displayName..."
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCustomSystemFolderUri(normId, uriStr)
            if (normId == "sg1000") {
                preferences.setLastSegaSg1000FolderUri(uriStr)
            } else if (normId == "megadrive_msu") {
                preferences.setLastMegadriveMsuFolderUri(uriStr)
            } else if (normId == "satellaview") {
                preferences.setLastSatellaviewFolderUri(uriStr)
            } else if (normId == "sufami") {
                preferences.setLastSufamiFolderUri(uriStr)
            } else if (normId == "pcenginecd") {
                preferences.setLastPceCdFolderUri(uriStr)
            }
            val sysDir = BoxartManager.resolveDirectoryFromUri(treeUri)
            val roms = if (normId.equals("gchd", ignoreCase = true)) {
                GameCubeHdHelper.scanGameCubeHdRoms(
                    context = getApplication(),
                    gchdTreeUri = treeUri,
                    gchdDir = sysDir,
                    existingGcRoms = _uiState.value.gcRomList,
                    gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                )
            } else {
                val rawRoms = romManager.scanFolder(treeUri, forceRefresh = true, overrideSystemTag = displayName)
                filterAndTagSystemRoms(normId, displayName, rawRoms, sysDir, treeUri)
            }
            val countsMap = _uiState.value.systemGameCounts.toMutableMap()
            countsMap[normId] = roms.size
            countsMap[systemId] = roms.size
            countsMap[displayName] = roms.size
            if (normId == "sg1000") {
                countsMap["SG1000"] = roms.size
            } else if (normId == "megadrive_msu") {
                countsMap["MEGADRIVE_MSU"] = roms.size
                countsMap["MD_MSU"] = roms.size
                countsMap["Mega Drive MSU"] = roms.size
            } else if (normId == "satellaview") {
                countsMap["SATELLAVIEW"] = roms.size
                countsMap["satellaview"] = roms.size
                countsMap["Nintendo Satellaview"] = roms.size
            } else if (normId == "sufami") {
                countsMap["SUFAMI"] = roms.size
                countsMap["sufami"] = roms.size
                countsMap["Sufami Turbo"] = roms.size
            } else if (normId == "pcenginecd") {
                countsMap["PCECD"] = roms.size
                countsMap["pcecd"] = roms.size
                countsMap["pcenginecd"] = roms.size
                countsMap["PC Engine CD"] = roms.size
            }
            val countsSnapshot = countsMap.toMap()
            preferences.saveSystemGameCounts(countsSnapshot)
            _uiState.update { current ->
                updateSelectedFolderUriForSystem(normId, treeUri, updateRomListForSystem(normId, roms, current)).copy(
                    systemGameCounts = countsSnapshot,
                    statusMessage = "✓ Ruta personalizada de $displayName actualizada (${roms.size} juegos)"
                )
            }
            if (roms.isNotEmpty() && !normId.equals("gchd", ignoreCase = true)) {
                try {
                    GamelistRepository().syncRomsListToGamelist(
                        context = getApplication(),
                        systemId = normId,
                        systemUri = treeUri,
                        systemDir = sysDir,
                        roms = roms
                    )
                } catch (_: Exception) {}
            }
            updateActiveSystems()
            preloadMediaCache(roms, displayName)
            scrapeBoxartsInBackground(roms, normId)
        }
    }

    fun onResetSystemFolderToDefault(systemId: String) {
        val normId = SystemPathResolver.normalizeSystemId(systemId)
        SystemPathResolver.setExplicitCustomSystemUri(normId, null)
        val sys = RetroSystemRegistry.systems.firstOrNull { SystemPathResolver.normalizeSystemId(it.id) == normId }
        val displayName = sys?.displayName ?: systemId.uppercase()

        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCustomSystemFolderUri(normId, null)
            if (normId == "sg1000") {
                preferences.setLastSegaSg1000FolderUri(null)
            } else if (normId == "megadrive_msu") {
                preferences.setLastMegadriveMsuFolderUri(null)
            } else if (normId == "satellaview") {
                preferences.setLastSatellaviewFolderUri(null)
            } else if (normId == "sufami") {
                preferences.setLastSufamiFolderUri(null)
            } else if (normId == "pcenginecd") {
                preferences.setLastPceCdFolderUri(null)
            }
            val defaultUri = SystemPathResolver.getRomDirectoryUri(getApplication(), normId)
            BoxartManager.registerConfiguredFolderUri(normId, defaultUri?.toString())
            BoxartManager.registerConfiguredFolderUri(systemId, defaultUri?.toString())
            val sysDir = if (defaultUri != null) {
                try { BoxartManager.resolveDirectoryFromUri(defaultUri) } catch (_: Exception) { null }
            } else {
                SystemPathResolver.getRomDirectory(getApplication(), normId, autoCreate = false)
            }
            val roms = if (defaultUri != null || (sysDir != null && sysDir.exists() && sysDir.isDirectory)) {
                if (normId.equals("gchd", ignoreCase = true)) {
                    GameCubeHdHelper.scanGameCubeHdRoms(
                        context = getApplication(),
                        gchdTreeUri = defaultUri,
                        gchdDir = sysDir,
                        existingGcRoms = _uiState.value.gcRomList,
                        gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                    )
                } else {
                    val rawRoms = if (sysDir != null && sysDir.exists() && sysDir.canRead()) {
                        romManager.scanPhysicalDirFast(sysDir, overrideSystemTag = displayName)
                    } else if (defaultUri != null) {
                        romManager.scanFolder(defaultUri, forceRefresh = true, overrideSystemTag = displayName)
                    } else emptyList()
                    filterAndTagSystemRoms(normId, displayName, rawRoms, sysDir, defaultUri)
                }
            } else emptyList()

            val countsMap = _uiState.value.systemGameCounts.toMutableMap()
            countsMap[normId] = roms.size
            countsMap[systemId] = roms.size
            countsMap[displayName] = roms.size
            if (normId == "sg1000") {
                countsMap["SG1000"] = roms.size
            } else if (normId == "megadrive_msu") {
                countsMap["MEGADRIVE_MSU"] = roms.size
                countsMap["MD_MSU"] = roms.size
                countsMap["Mega Drive MSU"] = roms.size
            } else if (normId == "satellaview") {
                countsMap["SATELLAVIEW"] = roms.size
                countsMap["satellaview"] = roms.size
                countsMap["Nintendo Satellaview"] = roms.size
            } else if (normId == "sufami") {
                countsMap["SUFAMI"] = roms.size
                countsMap["sufami"] = roms.size
                countsMap["Sufami Turbo"] = roms.size
            } else if (normId == "pcenginecd") {
                countsMap["PCECD"] = roms.size
                countsMap["pcecd"] = roms.size
                countsMap["pcenginecd"] = roms.size
                countsMap["PC Engine CD"] = roms.size
            }
            val countsSnapshot = countsMap.toMap()
            preferences.saveSystemGameCounts(countsSnapshot)

            _uiState.update { current ->
                val updatedCustomMap = current.customSystemFolderUris.toMutableMap().apply {
                    remove(normId)
                    remove(systemId)
                }
                updateSelectedFolderUriForSystem(normId, defaultUri, updateRomListForSystem(normId, roms, current)).copy(
                    customSystemFolderUris = updatedCustomMap,
                    systemGameCounts = countsSnapshot,
                    statusMessage = "✓ Ruta de $displayName restablecida a Principal (${roms.size} juegos)"
                )
            }
            updateActiveSystems()
        }
    }

    fun onSegaMasterSystemFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSegaMasterSystemFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("mastersystem", treeUri.toString())
        scanAndLoadFolder(treeUri, "mastersystem", "Sega Master System", { preferences.setLastSegaMasterSystemFolderUri(it) }) { roms, state ->
            state.copy(segaMasterSystemRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_MASTER_SYSTEM) roms else state.romList)
        }
    }

    fun onSegaGameGearFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSegaGameGearFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("gamegear", treeUri.toString())
        scanAndLoadFolder(treeUri, "gamegear", "Sega Game Gear", { preferences.setLastSegaGameGearFolderUri(it) }) { roms, state ->
            state.copy(segaGameGearRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_GAME_GEAR) roms else state.romList)
        }
    }

    fun onSega32xFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSega32xFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("sega32x", treeUri.toString())
        scanAndLoadFolder(treeUri, "sega32x", "Sega 32X", { preferences.setLast32xFolderUri(it) }) { roms, state ->
            state.copy(sega32xRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_32X) roms else state.romList)
        }
    }

    fun onNesFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedNesFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("nes", treeUri.toString())
        scanAndLoadFolder(treeUri, "nes", "NES", { preferences.setLastNesFolderUri(it) }) { roms, state ->
            state.copy(nesRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NES) roms else state.romList)
        }
    }

    fun onGbaFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedGbaFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("gba", treeUri.toString())
        scanAndLoadFolder(treeUri, "gba", "Game Boy Advance", { preferences.setLastGbaFolderUri(it) }) { roms, state ->
            state.copy(gbaRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAME_BOY_ADVANCE) roms else state.romList)
        }
    }

    fun onPceFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedPceFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("pce", treeUri.toString())
        scanAndLoadFolder(treeUri, "pce", "PC Engine", { preferences.setLastPceFolderUri(it) }) { roms, state ->
            state.copy(pceRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.PC_ENGINE) roms else state.romList)
        }
    }

    fun onSgxFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedSgxFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("supergrafx", treeUri.toString())
        BoxartManager.registerConfiguredFolderUri("sgx", treeUri.toString())
        scanAndLoadFolder(treeUri, "supergrafx", "SuperGrafx", { preferences.setLastSgxFolderUri(it) }) { roms, state ->
            state.copy(sgxRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SUPERGRAFX) roms else state.romList)
        }
    }

    fun onNgpFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedNgpFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("ngp", treeUri.toString())
        scanAndLoadFolder(treeUri, "ngp", "Neo Geo Pocket", { preferences.setLastNgpFolderUri(it) }) { roms, state ->
            state.copy(ngpRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET) roms else state.romList)
        }
    }

    fun onNgpcFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedNgpcFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("ngpc", treeUri.toString())
        scanAndLoadFolder(treeUri, "ngpc", "Neo Geo Pocket Color", { preferences.setLastNgpcFolderUri(it) }) { roms, state ->
            state.copy(ngpcRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET_COLOR) roms else state.romList)
        }
    }

    fun onWsFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedWsFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("wswan", treeUri.toString())
        BoxartManager.registerConfiguredFolderUri("ws", treeUri.toString())
        scanAndLoadFolder(treeUri, "wswan", "WonderSwan", { preferences.setLastWsFolderUri(it) }) { roms, state ->
            state.copy(wsRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.WONDERSWAN) roms else state.romList)
        }
    }

    fun onWscFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedWscFolderUri = treeUri) }
        BoxartManager.registerConfiguredFolderUri("wswanc", treeUri.toString())
        BoxartManager.registerConfiguredFolderUri("wsc", treeUri.toString())
        scanAndLoadFolder(treeUri, "wswanc", "WonderSwan Color", { preferences.setLastWscFolderUri(it) }) { roms, state ->
            state.copy(wscRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.WONDERSWAN_COLOR) roms else state.romList)
        }
    }

    private suspend fun clearPerSystemFolderOverrides() {
        preferences.setLastFolderUri(null)
        preferences.setLastNesFolderUri(null)
        preferences.setLastGbaFolderUri(null)
        preferences.setLast32xFolderUri(null)
        preferences.setLastSegacdFolderUri(null)
        preferences.setLastGbFolderUri(null)
        preferences.setLastGbcFolderUri(null)
        preferences.setLastSnesFolderUri(null)
        preferences.setLastSnesMsu1FolderUri(null)
        preferences.setLastSatellaviewFolderUri(null)
        preferences.setLastSufamiFolderUri(null)
        preferences.setLastSegaGenesisFolderUri(null)
        preferences.setLastMegadriveMsuFolderUri(null)
        preferences.setLastSegaSg1000FolderUri(null)
        preferences.setLastSegaMasterSystemFolderUri(null)
        preferences.setLastSegaGameGearFolderUri(null)
        preferences.setLastPceFolderUri(null)
        preferences.setLastPceCdFolderUri(null)
        preferences.setLastSgxFolderUri(null)
        preferences.setLastNgpFolderUri(null)
        preferences.setLastNgpcFolderUri(null)
        preferences.setLastWsFolderUri(null)
        preferences.setLastWscFolderUri(null)
        preferences.setLastAtari2600FolderUri(null)
        preferences.setLastAtari5200FolderUri(null)
        preferences.setLastAtari7800FolderUri(null)
        preferences.setLastAtariLynxFolderUri(null)
        preferences.setLastN64FolderUri(null)
        preferences.setLastPsxFolderUri(null)
        preferences.setLastSaturnFolderUri(null)
        preferences.setLastDreamcastFolderUri(null)
        preferences.setLastNdsFolderUri(null)
        preferences.setLastNeoGeoFolderUri(null)
        preferences.setLastNeoGeoCdFolderUri(null)
        preferences.setLastNaomiFolderUri(null)
        preferences.setLastNaomi2FolderUri(null)
        preferences.setLastAtomiswaveFolderUri(null)
        preferences.setLastGcFolderUri(null)
        preferences.setLastGchdFolderUri(null)
        preferences.setLastTriforceFolderUri(null)
        preferences.setLastWiiFolderUri(null)
        preferences.setLastN3dsFolderUri(null)
        preferences.setLastPspFolderUri(null)
    }

    private fun loadGamelistEntriesFast(
        context: Context,
        systemDir: File?,
        systemUri: Uri?
    ): List<GameEntry> {
        val gamelistFile = if (systemDir != null && systemDir.exists() && systemDir.isDirectory && systemDir.canRead()) {
            File(systemDir, "gamelist.xml")
        } else null
        if (gamelistFile != null && gamelistFile.exists() && gamelistFile.canRead() && gamelistFile.length() > 20L) {
            return try {
                kotlinx.coroutines.runBlocking { GamelistXmlParser.parse(gamelistFile) }.also { entries ->
                    if (entries.isNotEmpty()) {
                        BoxartManager.preRegisterGamelistEntries(gamelistFile, entries)
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        if (systemUri != null && systemUri.scheme == "content") {
            return try {
                val xmlChild = SafFastHelper.findChildByName(context, systemUri, "gamelist.xml", ignoreCase = true)
                if (xmlChild != null && !xmlChild.isDirectory && xmlChild.sizeBytes != 0L) {
                    context.contentResolver.openInputStream(xmlChild.uri)?.use { stream ->
                        kotlinx.coroutines.runBlocking { GamelistXmlParser.parse(stream) }
                    } ?: emptyList()
                } else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
        return emptyList()
    }

    private fun hasPoisonedOrGenericGamelistEntries(entries: List<GameEntry>): Boolean {
        return entries.any { entry ->
            val clean = entry.path.replace('\\', '/').trimStart('.').trimStart('/')
            val fPart = if (clean.contains('/')) clean.substringBefore('/') else ""
            fPart.isNotBlank() && BoxartManager.isGenericLauncherFileName(File(clean).name) &&
                (BoxartManager.isSubfolderTitlePoisoned(fPart, entry.name) ||
                    BoxartManager.isGenericLauncherFileName(File(entry.image).nameWithoutExtension))
        }
    }

    private fun scanAdditionalSystemDirsForMergedRoms(
        context: Context,
        systemId: String,
        systemDisplayName: String,
        primaryUri: Uri?,
        primaryRoms: List<RomItem>,
        forceRefresh: Boolean
    ): List<RomItem> {
        val allUris = SystemPathResolver.getAllRomDirectoryUris(context, systemId)
        if (allUris.size <= 1) return primaryRoms
        val primaryKey = primaryUri?.let {
            try { BoxartManager.resolveDirectoryFromUri(it)?.canonicalPath?.lowercase() } catch (_: Exception) { null }
                ?: it.toString().lowercase()
        }
        val combined = primaryRoms.toMutableList()
        val seenKeys = primaryRoms.mapTo(mutableSetOf()) { it.uri.toString().lowercase() }
        val seenNames = primaryRoms.mapTo(mutableSetOf()) { it.fileName.lowercase() }
        for (extraUri in allUris) {
            val extraKey = try {
                BoxartManager.resolveDirectoryFromUri(extraUri)?.canonicalPath?.lowercase()
            } catch (_: Exception) { null } ?: extraUri.toString().lowercase()
            if (extraKey == primaryKey) continue
            val extraDir = try { BoxartManager.resolveDirectoryFromUri(extraUri) } catch (_: Exception) { null }
            val canReadExtraDir = extraDir != null && extraDir.exists() && extraDir.isDirectory && extraDir.canRead()

            var taggedExtra: List<RomItem> = emptyList()
            var loadedExtraFromGamelist = false

            if (!forceRefresh) {
                val gameEntries = loadGamelistEntriesFast(context, extraDir, extraUri)
                if (gameEntries.isNotEmpty() && !hasPoisonedOrGenericGamelistEntries(gameEntries)) {
                    val mapped = gameEntries.map { entry ->
                        if (canReadExtraDir && extraDir != null) {
                            entry.toRomItem(extraDir, systemId)
                        } else {
                            entry.toRomItemFromUri(extraUri, systemId, context)
                        }
                    }
                    val filtered = filterAndTagSystemRoms(systemId, systemDisplayName, mapped, extraDir, extraUri, fromGamelist = true)
                    if (filtered.isNotEmpty() && filtered.size == mapped.size) {
                        taggedExtra = filtered
                        loadedExtraFromGamelist = true
                    }
                }
            }

            if (!loadedExtraFromGamelist) {
                val rawExtra = if (canReadExtraDir && extraDir != null) {
                    romManager.scanPhysicalDirFast(extraDir, overrideSystemTag = systemDisplayName)
                } else {
                    romManager.scanFolder(extraUri, forceRefresh = forceRefresh, overrideSystemTag = systemDisplayName)
                }
                taggedExtra = filterAndTagSystemRoms(systemId, systemDisplayName, rawExtra, extraDir, extraUri, fromGamelist = false)
                if (taggedExtra.isNotEmpty()) {
                    try {
                        val syncedEntries = kotlinx.coroutines.runBlocking {
                            GamelistRepository().syncRomsListToGamelist(
                                context = context,
                                systemId = systemId,
                                systemUri = extraUri,
                                systemDir = extraDir,
                                roms = taggedExtra,
                                forceOverwrite = true
                            )
                        }
                        if (extraDir != null && syncedEntries.isNotEmpty()) {
                            BoxartManager.preRegisterGamelistEntries(File(extraDir, "gamelist.xml"), syncedEntries)
                        }
                        taggedExtra = applySyncedGamelistTitles(taggedExtra, syncedEntries)
                    } catch (_: Exception) {}
                }
            }

            for (rom in taggedExtra) {
                val uKey = rom.uri.toString().lowercase()
                val fKey = rom.fileName.lowercase()
                if (uKey !in seenKeys && fKey !in seenNames) {
                    seenKeys.add(uKey)
                    seenNames.add(fKey)
                    combined.add(rom)
                }
            }
        }
        return combined
    }

    fun onRomsRootFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        val uriStr = treeUri.toString()
        val preservedCustomUris = _uiState.value.customSystemFolderUris.ifEmpty {
            kotlinx.coroutines.runBlocking { preferences.settingsFlow.first().customSystemFolderUris }
        }
        BoxartManager.clearConfiguredRomFolders()
        SystemPathResolver.setRomsRootPath(uriStr)
        SystemPathResolver.setSecondaryRomsRootPath(_uiState.value.selectedSecondaryRomsRootPathUri?.toString())
        SystemPathResolver.setExplicitCustomSystemUris(preservedCustomUris)
        loadedSystems.clear()
        _uiState.update { it.copy(selectedRomsRootPathUri = treeUri, customSystemFolderUris = preservedCustomUris) }
        
        viewModelScope.launch(Dispatchers.IO) {
            clearPerSystemFolderOverrides()
            preferences.setRomsRootPath(uriStr)
            rescanConfiguredRootsInternal("Escaneando carpeta raíz de ROMs...", forceRefreshPrimary = true)
            TelemetryLogger.log("STORAGE", "Roms root folder configured: $treeUri")
        }
    }

    private suspend fun rescanConfiguredRootsInternal(
        scanningBanner: String,
        forceRefreshPrimary: Boolean = true,
        forceRefreshSecondary: Boolean = true
    ) {
        _uiState.update {
            it.copy(
                isScanningLibrary = true,
                scanningStatusMessage = scanningBanner
            )
        }

        val context: Context = getApplication()
        SystemPathResolver.invalidateSubfolderCache()
        val systemsList = RetroSystemRegistry.systems
        val countsMap = mutableMapOf<String, Int>()
        val repository = GamelistRepository()
        val semaphore = Semaphore(8)

        coroutineScope {
            systemsList.map { sys ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val sysDirUri = SystemPathResolver.getRomDirectoryUri(context, sys.id)
                        if (sysDirUri != null) {
                            BoxartManager.registerConfiguredFolderUri(sys.id, sysDirUri.toString())
                            val sysDir = BoxartManager.resolveDirectoryFromUri(sysDirUri)
                            val canReadPrimaryDir = sysDir != null && sysDir.exists() && sysDir.isDirectory && sysDir.canRead()
                            var isLoadedFromGamelist = false
                            var roms: List<RomItem>

                            if (sys.id.equals("gchd", ignoreCase = true)) {
                                roms = GameCubeHdHelper.scanGameCubeHdRoms(
                                    context = context,
                                    gchdTreeUri = sysDirUri,
                                    gchdDir = sysDir,
                                    existingGcRoms = _uiState.value.gcRomList,
                                    gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                                )
                                isLoadedFromGamelist = true
                            } else {
                                roms = emptyList()
                                if (!forceRefreshPrimary) {
                                    val gameEntries = loadGamelistEntriesFast(context, sysDir, sysDirUri)
                                    if (gameEntries.isNotEmpty() && !hasPoisonedOrGenericGamelistEntries(gameEntries)) {
                                        val loadedRoms = gameEntries.map { entry ->
                                            if (canReadPrimaryDir && sysDir != null) {
                                                entry.toRomItem(sysDir, sys.id)
                                            } else {
                                                entry.toRomItemFromUri(sysDirUri, sys.id, context)
                                            }
                                        }
                                        val filtered = filterAndTagSystemRoms(sys.id, sys.displayName, loadedRoms, sysDir, sysDirUri, fromGamelist = true)
                                        if (filtered.isNotEmpty() && filtered.size == loadedRoms.size) {
                                            roms = filtered
                                            isLoadedFromGamelist = true
                                        }
                                    }
                                }
                                if (!isLoadedFromGamelist) {
                                    val rawRoms = romManager.scanFolder(sysDirUri, forceRefresh = forceRefreshPrimary, overrideSystemTag = sys.displayName)
                                    roms = filterAndTagSystemRoms(sys.id, sys.displayName, rawRoms, sysDir, sysDirUri)
                                }
                                roms = scanAdditionalSystemDirsForMergedRoms(context, sys.id, sys.displayName, sysDirUri, roms, forceRefresh = forceRefreshSecondary)
                            }

                            val snapshotCounts = synchronized(countsMap) {
                                countsMap[sys.id] = roms.size
                                countsMap[sys.displayName] = roms.size
                                when (sys.id.lowercase()) {
                                    "megadrive_msu" -> {
                                        countsMap["MEGADRIVE_MSU"] = roms.size
                                        countsMap["MD_MSU"] = roms.size
                                        countsMap["Mega Drive MSU"] = roms.size
                                    }
                                    "pcenginecd" -> {
                                        countsMap["PCECD"] = roms.size
                                        countsMap["pcecd"] = roms.size
                                        countsMap["PC Engine CD"] = roms.size
                                    }
                                    "satellaview" -> {
                                        countsMap["SATELLAVIEW"] = roms.size
                                        countsMap["BS-X"] = roms.size
                                        countsMap["Nintendo Satellaview"] = roms.size
                                    }
                                    "sufami" -> {
                                        countsMap["SUFAMI"] = roms.size
                                        countsMap["Sufami Turbo"] = roms.size
                                    }
                                    "neogeocd" -> {
                                        countsMap["NEOCD"] = roms.size
                                        countsMap["neocd"] = roms.size
                                        countsMap["NEOGEOCD"] = roms.size
                                    }
                                    "n3ds", "3ds" -> {
                                        countsMap["3DS"] = roms.size
                                        countsMap["3ds"] = roms.size
                                        countsMap["n3ds"] = roms.size
                                    }
                                    "psp" -> {
                                        countsMap["PSP"] = roms.size
                                        countsMap["psp"] = roms.size
                                    }
                                }
                                countsMap.toMap()
                            }
                            _uiState.update { current ->
                                updateSelectedFolderUriForSystem(sys.id, sysDirUri, updateRomListForSystem(sys.id, roms, current))
                                    .copy(systemGameCounts = snapshotCounts)
                            }
                            if (sys.id.equals("genesis", ignoreCase = true) && SystemPathResolver.getRomDirectoryUri(context, "megadrive_msu") == null) {
                                rescueEmbeddedMdMsuFromGenesis(sysDir, sysDirUri, countsMap)
                            }
                            if (roms.isNotEmpty() && !sys.id.equals("gchd", ignoreCase = true) && (!isLoadedFromGamelist || forceRefreshPrimary)) {
                                try {
                                    repository.syncRomsListToGamelist(
                                        context = context,
                                        systemId = sys.id,
                                        systemUri = sysDirUri,
                                        systemDir = sysDir,
                                        roms = roms
                                    )
                                } catch (_: Exception) {}
                            }
                        } else {
                            if (sys.id.equals("megadrive_msu", ignoreCase = true) && _uiState.value.megadriveMsuRomList.isNotEmpty()) {
                                return@withPermit
                            }
                            BoxartManager.registerConfiguredFolderUri(sys.id, null)
                            val snapshotCounts = synchronized(countsMap) {
                                countsMap[sys.id] = 0
                                countsMap[sys.displayName] = 0
                                when (sys.id.lowercase()) {
                                    "megadrive_msu" -> {
                                        countsMap["MEGADRIVE_MSU"] = 0
                                        countsMap["MD_MSU"] = 0
                                        countsMap["Mega Drive MSU"] = 0
                                    }
                                    "pcenginecd" -> {
                                        countsMap["PCECD"] = 0
                                        countsMap["pcecd"] = 0
                                        countsMap["PC Engine CD"] = 0
                                    }
                                    "satellaview" -> {
                                        countsMap["SATELLAVIEW"] = 0
                                        countsMap["BS-X"] = 0
                                        countsMap["Nintendo Satellaview"] = 0
                                    }
                                    "sufami" -> {
                                        countsMap["SUFAMI"] = 0
                                        countsMap["Sufami Turbo"] = 0
                                    }
                                }
                                countsMap.toMap()
                            }
                            _uiState.update { current ->
                                updateSelectedFolderUriForSystem(sys.id, null, updateRomListForSystem(sys.id, emptyList(), current))
                                    .copy(systemGameCounts = snapshotCounts)
                            }
                        }
                    }
                }
            }.awaitAll()
        }
        preferences.saveSystemGameCounts(countsMap)

        updateActiveSystems()

        _uiState.update {
            it.copy(
                isScanningLibrary = false,
                scanningStatusMessage = null
            )
        }
    }

    fun onSecondaryRomsRootFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        val uriStr = treeUri.toString()
        SystemPathResolver.setSecondaryRomsRootPath(uriStr)
        loadedSystems.clear()
        _uiState.update { it.copy(selectedSecondaryRomsRootPathUri = treeUri) }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setSecondaryRomsRootPath(uriStr)
            rescanConfiguredRootsInternal(
                scanningBanner = "Escaneando ruta secundaria de ROMs...",
                forceRefreshPrimary = false,
                forceRefreshSecondary = true
            )
            TelemetryLogger.log("STORAGE", "Secondary ROMs root folder configured: $treeUri")
        }
    }

    fun clearSecondaryRomsRootFolder() {
        SystemPathResolver.setSecondaryRomsRootPath(null)
        loadedSystems.clear()
        _uiState.update { it.copy(selectedSecondaryRomsRootPathUri = null) }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setSecondaryRomsRootPath(null)
            rescanConfiguredRootsInternal(
                scanningBanner = "Actualizando biblioteca...",
                forceRefreshPrimary = false,
                forceRefreshSecondary = false
            )
            TelemetryLogger.log("STORAGE", "Secondary ROMs root folder cleared")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setOnboardingCompleted(true)
            preferences.setHasCompletedFirstRunScan(true)
            _uiState.update {
                it.copy(
                    isOnboardingCompleted = true,
                    isScanningLibrary = false,
                    isAppInitializing = false
                )
            }
        }
    }

    fun onOnboardingRootFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        val uriStr = treeUri.toString()
        val secondaryUri = _uiState.value.selectedSecondaryRomsRootPathUri
        BoxartManager.clearConfiguredRomFolders()
        SystemPathResolver.setRomsRootPath(uriStr)
        SystemPathResolver.setSecondaryRomsRootPath(secondaryUri?.toString())
        loadedSystems.clear()
        _uiState.update {
            it.copy(selectedRomsRootPathUri = treeUri)
        }
        onboardingInspectJob?.cancel()
        onboardingInspectJob = viewModelScope.launch(Dispatchers.IO) {
            val preservedCustomUris = _uiState.value.customSystemFolderUris.ifEmpty {
                preferences.settingsFlow.first().customSystemFolderUris
            }
            SystemPathResolver.setExplicitCustomSystemUris(preservedCustomUris)
            clearPerSystemFolderOverrides()
            preferences.setRomsRootPath(uriStr)
            val detected = SystemPathResolver.inspectDetectedSystems(
                getApplication(),
                listOf(treeUri, secondaryUri)
            )
            _uiState.update {
                it.copy(
                    customSystemFolderUris = preservedCustomUris,
                    onboardingDetectedSystems = detected
                )
            }
            val biosUri = SystemPathResolver.findBiosFolder(getApplication(), treeUri)
            if (biosUri != null) {
                onBiosFolderSelected(biosUri)
            }
        }
    }

    fun onOnboardingSecondaryRootFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        val uriStr = treeUri.toString()
        val primaryUri = _uiState.value.selectedRomsRootPathUri
        SystemPathResolver.setSecondaryRomsRootPath(uriStr)
        loadedSystems.clear()
        _uiState.update {
            it.copy(selectedSecondaryRomsRootPathUri = treeUri)
        }
        onboardingInspectJob?.cancel()
        onboardingInspectJob = viewModelScope.launch(Dispatchers.IO) {
            preferences.setSecondaryRomsRootPath(uriStr)
            val detected = SystemPathResolver.inspectDetectedSystems(
                getApplication(),
                listOf(primaryUri, treeUri)
            )
            _uiState.update {
                it.copy(onboardingDetectedSystems = detected)
            }
            if (_uiState.value.selectedBiosFolderUri == null) {
                val biosUri = SystemPathResolver.findBiosFolder(getApplication(), treeUri)
                if (biosUri != null) {
                    onBiosFolderSelected(biosUri)
                }
            }
        }
    }

    fun onOnboardingClearSecondaryRootFolder() {
        SystemPathResolver.setSecondaryRomsRootPath(null)
        val primaryUri = _uiState.value.selectedRomsRootPathUri
        loadedSystems.clear()
        _uiState.update {
            it.copy(selectedSecondaryRomsRootPathUri = null)
        }
        onboardingInspectJob?.cancel()
        onboardingInspectJob = viewModelScope.launch(Dispatchers.IO) {
            preferences.setSecondaryRomsRootPath(null)
            val detected = SystemPathResolver.inspectDetectedSystems(
                getApplication(),
                listOf(primaryUri)
            )
            _uiState.update {
                it.copy(onboardingDetectedSystems = detected)
            }
        }
    }

    fun downloadLogosFromGitHub(
        onSuccess: ((Int) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        if (_uiState.value.isDownloadingLogos) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { 
                it.copy(
                    isDownloadingLogos = true, 
                    logoDownloadProgress = "Iniciando descarga...",
                    logoDownloadCurrentFile = null,
                    statusMessage = "Descargando logos y fondos desde GitHub..."
                ) 
            }
            val (success, count) = BoxartManager.downloadSystemLogosFromGitHub(getApplication()) { copied, name ->
                _uiState.update { 
                    it.copy(
                        logoDownloadProgress = "$copied archivos descargados e instalados",
                        logoDownloadCurrentFile = name,
                        statusMessage = "Descargando logos y fondos ($copied): $name"
                    ) 
                }
            }
            val totalCount = BoxartManager.getInstalledSystemLogosCount(getApplication()) + BoxartManager.getInstalledFondosCount(getApplication())
            _uiState.update {
                it.copy(
                    isDownloadingLogos = false,
                    logoDownloadProgress = null,
                    logoDownloadCurrentFile = null,
                    downloadedLogosCount = totalCount,
                    boxartRefreshTick = it.boxartRefreshTick + 1,
                    statusMessage = if (success) "✓ $count logos y fondos instalados desde GitHub" else "Error al descargar logos"
                )
            }
            if (success) {
                _frameTick.value++
                withContext(Dispatchers.Main) {
                    onSuccess?.invoke(count)
                }
            } else {
                withContext(Dispatchers.Main) {
                    onError?.invoke("No se pudieron descargar los logos de GitHub")
                }
            }
        }
    }

    fun setCustomBackgroundFileName(name: String) {
        BoxartManager.clearLocalMediaCaches()
        _uiState.update { it.copy(customBackgroundFileName = name, boxartRefreshTick = it.boxartRefreshTick + 1) }
        _frameTick.value++
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCustomBackgroundFileName(name)
        }
    }

    fun setSelectedThemeName(name: String) {
        BoxartManager.clearLocalMediaCaches()
        BoxartManager.activeThemeName = name
        _uiState.update { it.copy(selectedThemeName = name, boxartRefreshTick = it.boxartRefreshTick + 1) }
        _frameTick.value++
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setSelectedThemeName(name)
        }
    }

    fun deleteCustomBackground(fileName: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val success = BoxartManager.deleteCustomBackground(context, fileName)
            if (_uiState.value.customBackgroundFileName.equals(fileName, ignoreCase = true)) {
                setCustomBackgroundFileName("AUTO")
            } else {
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
            }
            _frameTick.value++
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun addCustomBackground(uri: Uri, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val copiedFile = BoxartManager.copyCustomBackgroundToFondos(context, uri)
            if (copiedFile != null) {
                val fileName = copiedFile.name
                setCustomBackgroundFileName(fileName)
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
                _frameTick.value++
                withContext(Dispatchers.Main) {
                    onResult(true, "Fondo '$fileName' añadido con éxito.")
                }
            } else {
                withContext(Dispatchers.Main) {
                    onResult(false, "No se pudo copiar el archivo seleccionado a la carpeta de fondos.")
                }
            }
        }
    }

    fun onboardingScanAndInitialize(onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val savedSettings = try { preferences.settingsFlow.first() } catch (_: Exception) { AppSettings() }
            val shouldLoadGlobalOps = _uiState.value.loadGlobalOperationsOnSetup
            val preloadLibraries = savedSettings.preloadLibrariesOnStartup || _uiState.value.preloadLibrariesOnStartup

            // FASE 0 (Opcional): Cargar Operaciones Globales guardadas si existen
            if (shouldLoadGlobalOps) {
                _uiState.update {
                    it.copy(
                        isScanningLibrary = true,
                        startupProgress = 0.01f,
                        startupStatusMessage = "Cargando operaciones globales...",
                        startupDetailsMessage = "Restaurando favoritos, mandos y controles..."
                    )
                }
                try {
                    val userFolderStr = savedSettings.userConfigFolderUri ?: _uiState.value.selectedUserConfigFolderUri?.toString()
                    val (favs, keyOk, layout) = UserConfigManager.importAll(context, userFolderStr)
                    if (favs != null) {
                        preferences.setFavoriteRoms(favs)
                    }
                    if (keyOk) {
                        preferences.setKeyMappingJson(KeyMappingManager.toJson("GLOBAL"))
                        preferences.setPerSystemKeyMappingJson(KeyMappingManager.perSystemToJson())
                        preferences.setHotkeyButtonKeyCode(KeyMappingManager.getHotkeyButtonKeyCode())
                        preferences.setHotkeyMappingsJson(KeyMappingManager.hotkeyMappingsToJson())
                    }
                    if (layout != null) {
                        preferences.setCustomControlsPositionsJson(layout)
                    }
                    val menuCode = KeyMappingManager.getMenuButtonKeyCode()
                    val hotkeyCode = KeyMappingManager.getHotkeyButtonKeyCode()
                    val hotkeyJson = KeyMappingManager.hotkeyMappingsToJson()
                    _uiState.update { state ->
                        var s = state
                        if (favs != null) s = s.copy(favoriteRoms = favs)
                        if (layout != null) s = s.copy(appSettings = s.appSettings.copy(customControlsPositionsJson = layout))
                        if (keyOk) s = s.copy(menuButtonKeyCode = menuCode, hotkeyButtonKeyCode = hotkeyCode, hotkeyMappingsJson = hotkeyJson)
                        s
                    }
                } catch (e: Exception) {
                    TelemetryLogger.logError("USER_CONFIG", "Error cargando operaciones globales en setup", e)
                }
            }
            // Restaurar sesión de RetroAchievements desde la Carpeta de Usuario si aún no hay sesión local (ej. tras reinstalar)
            runCatching {
                val userFolderStr = savedSettings.userConfigFolderUri ?: _uiState.value.selectedUserConfigFolderUri?.toString()
                restoreRaFromUserConfigIfNeeded(userFolderStr, allowSilentRefresh = true)
            }

            // FASE 1: Descargar en primer plano logos, iconos y fondos de sistemas con progreso visible
            _uiState.update {
                it.copy(
                    isScanningLibrary = true,
                    isDownloadingLogos = true,
                    startupProgress = 0.02f,
                    startupStatusMessage = "Descargando logos, iconos y fondos...",
                    startupDetailsMessage = "Conectando con el repositorio oficial...",
                    startupTotalGamesFound = 0
                )
            }

            if (BoxartManager.getInstalledSystemLogosCount(context) == 0 || BoxartManager.getInstalledFondosCount(context) == 0) {
                try {
                    val (success, copiedCount) = BoxartManager.downloadSystemLogosFromGitHub(context) { currentCount, fileName ->
                        val stepProgress = (0.02f + (currentCount.coerceAtMost(120).toFloat() / 120f) * 0.38f).coerceIn(0.02f, 0.40f)
                        _uiState.update { state ->
                            state.copy(
                                startupProgress = stepProgress,
                                startupStatusMessage = "Instalando logos e iconos ($currentCount)...",
                                startupDetailsMessage = "Archivo: $fileName",
                                logoDownloadProgress = "$currentCount archivos descargados e instalados",
                                logoDownloadCurrentFile = fileName
                            )
                        }
                    }
                    val totalCount = BoxartManager.getInstalledSystemLogosCount(context) + BoxartManager.getInstalledFondosCount(context)
                    _uiState.update { state ->
                        state.copy(
                            isDownloadingLogos = false,
                            logoDownloadProgress = null,
                            logoDownloadCurrentFile = null,
                            downloadedLogosCount = totalCount,
                            boxartRefreshTick = state.boxartRefreshTick + 1,
                            startupProgress = 0.40f,
                            startupStatusMessage = if (success) "Logos e iconos instalados ($copiedCount archivos)" else "Logos verificados",
                            startupDetailsMessage = "Preparando descarga de bezels de sistema..."
                        )
                    }
                } catch (e: Exception) {
                    TelemetryLogger.logError("LOGOS", "Error en descarga inicial de logos", e)
                    _uiState.update { state ->
                        state.copy(
                            isDownloadingLogos = false,
                            logoDownloadProgress = null,
                            logoDownloadCurrentFile = null,
                            startupProgress = 0.40f
                        )
                    }
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        isDownloadingLogos = false,
                        startupProgress = 0.40f,
                        startupStatusMessage = "Logos e iconos verificados",
                        startupDetailsMessage = "Preparando bezels de sistema..."
                    )
                }
            }

            val systemsList = RetroSystemRegistry.systems
            val totalActive = systemsList.size.coerceAtLeast(1)

            // FASE 2: Descargar en primer plano los bezels de sistema para los sistemas con carpeta activa
            val activeSystemsForBezels = systemsList.filter { sys ->
                val sysDirUri = SystemPathResolver.getRomDirectoryUri(context, sys.id)
                val sysDir = if (sysDirUri != null) {
                    try { BoxartManager.resolveDirectoryFromUri(sysDirUri) } catch (_: Exception) { null }
                } else {
                    SystemPathResolver.getRomDirectory(context, sys.id, autoCreate = false)
                }
                sysDirUri != null || (sysDir != null && sysDir.exists() && sysDir.isDirectory)
            }

            if (activeSystemsForBezels.isNotEmpty()) {
                val totalBezelSys = activeSystemsForBezels.size.coerceAtLeast(1)
                val completedBezels = java.util.concurrent.atomic.AtomicInteger(0)
                val bezelSemaphore = Semaphore(6)
                _uiState.update {
                    it.copy(
                        startupProgress = 0.42f,
                        startupStatusMessage = "Descargando bezels de sistema (0/$totalBezelSys)...",
                        startupDetailsMessage = "Verificando sistemas activos..."
                    )
                }
                coroutineScope {
                    activeSystemsForBezels.map { sys ->
                        async(Dispatchers.IO) {
                            bezelSemaphore.withPermit {
                                try {
                                    if (!BoxartManager.hasDedicatedSystemBezelFile(context, sys.id)) {
                                        BoxartManager.downloadSystemBezel(context, sys.id)
                                    }
                                } catch (_: Exception) {}
                                val done = completedBezels.incrementAndGet()
                                val bezelProgress = (0.40f + (done.toFloat() / totalBezelSys.toFloat()) * 0.30f).coerceIn(0.40f, 0.70f)
                                _uiState.update {
                                    it.copy(
                                        startupProgress = bezelProgress,
                                        startupStatusMessage = "Descargando bezels de sistema ($done/$totalBezelSys)...",
                                        startupDetailsMessage = sys.displayName
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
            } else {
                _uiState.update {
                    it.copy(
                        startupProgress = 0.70f,
                        startupStatusMessage = "Bezels de sistema verificados",
                        startupDetailsMessage = "Iniciando análisis de biblioteca..."
                    )
                }
            }

            // FASE 3: Escanear carpetas de juegos y generar/cargar gamelist.xml en primer plano
            var totalFound = 0
            val scanCountsMap = _uiState.value.systemGameCounts.toMutableMap()
            val completedCount = java.util.concurrent.atomic.AtomicInteger(0)
            val semaphore = Semaphore(8)

            coroutineScope {
                systemsList.map { sys ->
                    async(Dispatchers.IO) {
                    semaphore.withPermit {
                        try {
                            val sysDirUri = SystemPathResolver.getRomDirectoryUri(context, sys.id)
                            val sysDir = if (sysDirUri != null) {
                                try { BoxartManager.resolveDirectoryFromUri(sysDirUri) } catch (_: Exception) { null }
                            } else {
                                SystemPathResolver.getRomDirectory(context, sys.id, autoCreate = false)
                            }

                            if (sysDirUri != null) {
                                BoxartManager.registerConfiguredFolderUri(sys.id, sysDirUri.toString())
                            }

                            var roms: List<RomItem> = emptyList()
                            var isLoadedFromGamelist = false

                            if (sysDirUri != null || (sysDir != null && sysDir.exists() && sysDir.isDirectory)) {
                                if (sys.id.equals("gchd", ignoreCase = true)) {
                                    roms = GameCubeHdHelper.scanGameCubeHdRoms(
                                        context = context,
                                        gchdTreeUri = sysDirUri,
                                        gchdDir = sysDir,
                                        existingGcRoms = _uiState.value.gcRomList,
                                        gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                                    )
                                    isLoadedFromGamelist = true
                                } else {
                                    val canReadSysDir = sysDir != null && sysDir.exists() && sysDir.isDirectory && sysDir.canRead()
                                    val gamelistFile = if (canReadSysDir && sysDir != null) File(sysDir, "gamelist.xml") else null
                                    val gameEntries = if (gamelistFile != null && gamelistFile.exists() && gamelistFile.canRead() && gamelistFile.length() > 20) {
                                        GamelistXmlParser.parse(gamelistFile)
                                    } else if (sysDirUri != null) {
                                        try {
                                            val xmlChild = SafFastHelper.findChildByName(context, sysDirUri, "gamelist.xml", ignoreCase = true)
                                            if (xmlChild != null && !xmlChild.isDirectory && xmlChild.sizeBytes != 0L) {
                                                context.contentResolver.openInputStream(xmlChild.uri)?.use { stream ->
                                                    GamelistXmlParser.parse(stream)
                                                } ?: emptyList()
                                            } else emptyList()
                                        } catch (_: Exception) {
                                            emptyList()
                                        }
                                    } else emptyList()

                                    if (gameEntries.isNotEmpty()) {
                                        val loadedRoms = gameEntries.map { entry ->
                                            if (canReadSysDir && sysDir != null) {
                                                entry.toRomItem(sysDir, sys.id)
                                            } else {
                                                entry.toRomItemFromUri(sysDirUri!!, sys.id, context)
                                            }
                                        }
                                        val hadPoisonedOrDuplicates = gameEntries.any { entry ->
                                            val clean = entry.path.replace('\\', '/').trimStart('.').trimStart('/')
                                            val fPart = if (clean.contains('/')) clean.substringBefore('/') else ""
                                            fPart.isNotBlank() && BoxartManager.isGenericLauncherFileName(File(clean).name) &&
                                                (BoxartManager.isSubfolderTitlePoisoned(fPart, entry.name) || BoxartManager.isGenericLauncherFileName(File(entry.image).nameWithoutExtension))
                                        }
                                        roms = filterAndTagSystemRoms(sys.id, sys.displayName, loadedRoms, sysDir, sysDirUri, fromGamelist = true)
                                        isLoadedFromGamelist = roms.isNotEmpty() && !hadPoisonedOrDuplicates && roms.size == loadedRoms.size
                                    }

                                    if (!isLoadedFromGamelist) {
                                        val rawRoms = if (sysDir != null && sysDir.exists() && sysDir.canRead()) {
                                            romManager.scanPhysicalDirFast(sysDir, overrideSystemTag = sys.displayName)
                                        } else if (sysDirUri != null) {
                                            romManager.scanFolder(sysDirUri, forceRefresh = false, overrideSystemTag = sys.displayName)
                                        } else emptyList()

                                        roms = filterAndTagSystemRoms(sys.id, sys.displayName, rawRoms, sysDir, sysDirUri, fromGamelist = false)
                                        if (roms.isNotEmpty()) {
                                            try {
                                                GamelistRepository().syncRomsListToGamelist(
                                                    context = context,
                                                    systemId = sys.id,
                                                    systemUri = sysDirUri,
                                                    systemDir = sysDir,
                                                    roms = roms,
                                                    forceOverwrite = true
                                                )
                                            } catch (_: Exception) {}
                                        }
                                    }
                                    if (!sys.id.equals("gchd", ignoreCase = true)) {
                                        roms = scanAdditionalSystemDirsForMergedRoms(context, sys.id, sys.displayName, sysDirUri, roms, forceRefresh = false)
                                    }
                                    if (sys.id.equals("genesis", ignoreCase = true) && SystemPathResolver.getRomDirectoryUri(context, "megadrive_msu") == null) {
                                        rescueEmbeddedMdMsuFromGenesis(sysDir, sysDirUri, scanCountsMap)
                                    }
                                }
                                val countsSnapshot = synchronized(scanCountsMap) {
                                    val preserveRescuedMdMsu = sys.id.equals("megadrive_msu", ignoreCase = true) &&
                                        roms.isEmpty() && (scanCountsMap["megadrive_msu"] ?: 0) > 0
                                    if (!preserveRescuedMdMsu) {
                                        totalFound += roms.size
                                        scanCountsMap[sys.id] = roms.size
                                        scanCountsMap[sys.displayName] = roms.size
                                        if (sys.id.equals("neogeo", ignoreCase = true)) {
                                            scanCountsMap["NEOGEO"] = roms.size
                                        } else if (sys.id.equals("neogeocd", ignoreCase = true)) {
                                            scanCountsMap["NEOCD"] = roms.size
                                            scanCountsMap["neocd"] = roms.size
                                            scanCountsMap["NEOGEOCD"] = roms.size
                                        } else if (sys.id.equals("naomi", ignoreCase = true)) {
                                            scanCountsMap["NAOMI"] = roms.size
                                        } else if (sys.id.equals("naomi2", ignoreCase = true)) {
                                            scanCountsMap["NAOMI2"] = roms.size
                                        } else if (sys.id.equals("atomiswave", ignoreCase = true)) {
                                            scanCountsMap["ATOMISWAVE"] = roms.size
                                        } else if (sys.id.equals("gc", ignoreCase = true)) {
                                            scanCountsMap["GC"] = roms.size
                                        } else if (sys.id.equals("gchd", ignoreCase = true)) {
                                            scanCountsMap["GCHD"] = roms.size
                                        } else if (sys.id.equals("wii", ignoreCase = true)) {
                                            scanCountsMap["WII"] = roms.size
                                        } else if (sys.id.equals("triforce", ignoreCase = true)) {
                                            scanCountsMap["TRIFORCE"] = roms.size
                                        } else if (sys.id.equals("psp", ignoreCase = true)) {
                                            scanCountsMap["PSP"] = roms.size
                                        } else if (sys.id.equals("megadrive_msu", ignoreCase = true)) {
                                            scanCountsMap["MEGADRIVE_MSU"] = roms.size
                                            scanCountsMap["MD_MSU"] = roms.size
                                            scanCountsMap["Mega Drive MSU"] = roms.size
                                        } else if (sys.id.equals("satellaview", ignoreCase = true)) {
                                            scanCountsMap["SATELLAVIEW"] = roms.size
                                            scanCountsMap["satellaview"] = roms.size
                                            scanCountsMap["BS-X"] = roms.size
                                            scanCountsMap["Nintendo Satellaview"] = roms.size
                                        } else if (sys.id.equals("sufami", ignoreCase = true)) {
                                            scanCountsMap["SUFAMI"] = roms.size
                                            scanCountsMap["sufami"] = roms.size
                                            scanCountsMap["Sufami Turbo"] = roms.size
                                        } else if (sys.id.equals("pcenginecd", ignoreCase = true)) {
                                            scanCountsMap["PCECD"] = roms.size
                                            scanCountsMap["pcecd"] = roms.size
                                            scanCountsMap["pcenginecd"] = roms.size
                                            scanCountsMap["PC Engine CD"] = roms.size
                                        }
                                    }
                                    scanCountsMap.toMap()
                                }

                                val tabForSys = when (sys.id.lowercase()) {
                                    "nes" -> LibraryTab.NES
                                    "gba" -> LibraryTab.GAME_BOY_ADVANCE
                                    "sega32x" -> LibraryTab.SEGA_32X
                                    "segacd", "sega_cd", "megacd", "mega_cd", "scd" -> LibraryTab.SEGA_CD
                                    "gb" -> LibraryTab.GAME_BOY
                                    "gbc" -> LibraryTab.GAME_BOY_COLOR
                                    "snes" -> LibraryTab.SNES
                                    "snes_msu1" -> LibraryTab.SNES_MSU1
                                    "satellaview", "bsx", "bs-x" -> LibraryTab.SATELLAVIEW
                                    "sufami", "sufamiturbo", "sufami_turbo" -> LibraryTab.SUFAMI_TURBO
                                    "megadrive_msu", "md_msu", "msumd", "msu-md" -> LibraryTab.MEGADRIVE_MSU
                                    "genesis", "megadrive" -> LibraryTab.SEGA_GENESIS
                                    "sg1000", "sega_sg1000", "sega-sg1000" -> LibraryTab.SEGA_SG1000
                                    "sms" -> LibraryTab.SEGA_MASTER_SYSTEM
                                    "gamegear" -> LibraryTab.SEGA_GAME_GEAR
                                    "pce" -> LibraryTab.PC_ENGINE
                                    "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd" -> LibraryTab.PC_ENGINE_CD
                                    "supergrafx" -> LibraryTab.SUPERGRAFX
                                    "ngp" -> LibraryTab.NEO_GEO_POCKET
                                    "ngpc" -> LibraryTab.NEO_GEO_POCKET_COLOR
                                    "wonderswan" -> LibraryTab.WONDERSWAN
                                    "wonderswancolor" -> LibraryTab.WONDERSWAN_COLOR
                                    "atari2600", "a2600" -> LibraryTab.ATARI_2600
                                    "atari5200", "a5200" -> LibraryTab.ATARI_5200
                                    "atari7800", "a7800" -> LibraryTab.ATARI_7800
                                    "lynx", "atarilynx" -> LibraryTab.ATARI_LYNX
                                    "cps1" -> LibraryTab.CPS1
                                    "cps2" -> LibraryTab.CPS2
                                    "cps3" -> LibraryTab.CPS3
                                    "n64", "nintendo64" -> LibraryTab.NINTENDO_64
                                    "psx", "playstation", "ps1" -> LibraryTab.PLAYSTATION
                                    "saturn", "sega_saturn", "segasaturn", "ss" -> LibraryTab.SATURN
                                    "dreamcast", "dc", "sega_dreamcast" -> LibraryTab.DREAMCAST
                                    "nds", "ds", "nintendods", "nintendo_ds" -> LibraryTab.NINTENDO_DS
                                    "neogeo", "neo_geo", "ng", "neogeoaes", "neogeomvs" -> LibraryTab.NEO_GEO
                                    "neogeocd", "neo_geo_cd", "neocd", "ngcd" -> LibraryTab.NEO_GEO_CD
                                    "naomi", "seganaomi", "sega_naomi" -> LibraryTab.NAOMI
                                    "naomi2", "naomi_2", "sega_naomi_2", "seganaomi2" -> LibraryTab.NAOMI_2
                                    "atomiswave", "awave", "sammy_atomiswave" -> LibraryTab.ATOMISWAVE
                                    "gc", "gamecube", "ngc", "nintendo_gamecube" -> LibraryTab.GAMECUBE
                                    "gchd", "gamecube_hd", "gamecubehd", "gc_hd" -> LibraryTab.GAMECUBE_HD
                                    "triforce", "sega_triforce", "sega-triforce", "segatriforce", "namco_triforce" -> LibraryTab.TRIFORCE
                                    "wii", "nintendo_wii", "nintendowii", "rvl" -> LibraryTab.WII
                                    "n3ds", "3ds", "nintendo3ds", "nintendo_3ds" -> LibraryTab.NINTENDO_3DS
                                    "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable" -> LibraryTab.SONY_PSP
                                    else -> null
                                }
                                if (tabForSys != null) {
                                    loadedSystems.add(tabForSys)
                                }

                                _uiState.update { current ->
                                    if (sys.id.equals("megadrive_msu", ignoreCase = true) && roms.isEmpty() && current.megadriveMsuRomList.isNotEmpty()) {
                                        current.copy(
                                            startupTotalGamesFound = totalFound,
                                            systemGameCounts = countsSnapshot
                                        )
                                    } else {
                                        updateSelectedFolderUriForSystem(sys.id, sysDirUri, updateRomListForSystem(sys.id, roms, current)).copy(
                                            startupTotalGamesFound = totalFound,
                                            systemGameCounts = countsSnapshot
                                        )
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            TelemetryLogger.logError("STORAGE", "Error en escaneo inicial de ${sys.displayName}", e)
                        } finally {
                            val done = completedCount.incrementAndGet()
                            val scanProgress = (0.70f + (done.toFloat() / totalActive.toFloat()) * 0.24f).coerceIn(0.70f, 0.94f)
                            _uiState.update {
                                it.copy(
                                    startupProgress = scanProgress,
                                    startupStatusMessage = "Analizando ${sys.displayName}...",
                                    startupDetailsMessage = "Creando gamelist ($done/$totalActive)..."
                                )
                            }
                        }
                    }
                }
            }.awaitAll()
            }

            preferences.saveSystemGameCounts(synchronized(scanCountsMap) { scanCountsMap.toMap() })
            preferences.setOnboardingCompleted(true)
            preferences.setHasCompletedFirstRunScan(true)

            updateActiveSystems()

            _uiState.update {
                val activeList = when (it.selectedLibraryTab) {
                    LibraryTab.NES -> it.nesRomList
                    LibraryTab.SNES -> it.snesRomList
                    LibraryTab.SNES_MSU1 -> it.snesMsu1RomList
                    LibraryTab.SATELLAVIEW -> it.satellaviewRomList
                    LibraryTab.SUFAMI_TURBO -> it.sufamiRomList
                    LibraryTab.GAME_BOY -> it.gbRomList
                    LibraryTab.GAME_BOY_COLOR -> it.gbcRomList
                    LibraryTab.GAME_BOY_ADVANCE -> it.gbaRomList
                    LibraryTab.SEGA_GENESIS -> it.segaGenesisRomList
                    LibraryTab.MEGADRIVE_MSU -> it.megadriveMsuRomList
                    LibraryTab.SEGA_SG1000 -> it.segaSg1000RomList
                    LibraryTab.SEGA_MASTER_SYSTEM -> it.segaMasterSystemRomList
                    LibraryTab.SEGA_GAME_GEAR -> it.segaGameGearRomList
                    LibraryTab.SEGA_32X -> it.sega32xRomList
                    LibraryTab.SEGA_CD -> it.segacdRomList
                    LibraryTab.PC_ENGINE -> it.pceRomList
                    LibraryTab.PC_ENGINE_CD -> it.pceCdRomList
                    LibraryTab.SUPERGRAFX -> it.sgxRomList
                    LibraryTab.NEO_GEO_POCKET -> it.ngpRomList
                    LibraryTab.NEO_GEO_POCKET_COLOR -> it.ngpcRomList
                    LibraryTab.WONDERSWAN -> it.wsRomList
                    LibraryTab.WONDERSWAN_COLOR -> it.wscRomList
                    LibraryTab.ATARI_2600 -> it.atari2600RomList
                    LibraryTab.ATARI_5200 -> it.atari5200RomList
                    LibraryTab.ATARI_7800 -> it.atari7800RomList
                    LibraryTab.ATARI_LYNX -> it.atariLynxRomList
                    LibraryTab.CPS1 -> it.cps1RomList
                    LibraryTab.CPS2 -> it.cps2RomList
                    LibraryTab.CPS3 -> it.cps3RomList
                    LibraryTab.NINTENDO_64 -> it.n64RomList
                    LibraryTab.PLAYSTATION -> it.psxRomList
                    LibraryTab.SATURN -> it.saturnRomList
                    LibraryTab.DREAMCAST -> it.dreamcastRomList
                    LibraryTab.NINTENDO_DS -> it.ndsRomList
                    LibraryTab.NEO_GEO -> it.neoGeoRomList
                    LibraryTab.NEO_GEO_CD -> it.neoGeoCdRomList
                    LibraryTab.NAOMI -> it.naomiRomList
                    LibraryTab.NAOMI_2 -> it.naomi2RomList
                    LibraryTab.ATOMISWAVE -> it.atomiswaveRomList
                    LibraryTab.GAMECUBE -> it.gcRomList
                    LibraryTab.GAMECUBE_HD -> it.gchdRomList
                    LibraryTab.TRIFORCE -> it.triforceRomList
                    LibraryTab.WII -> it.wiiRomList
                    LibraryTab.NINTENDO_3DS -> it.n3dsRomList
                    LibraryTab.SONY_PSP -> it.pspRomList
                    LibraryTab.RECENTS -> it.recentRomsList
                    else -> it.romList
                }
                it.copy(
                    romList = activeList,
                    systemGameCounts = scanCountsMap
                )
            }

            // FASE 4: Precargar gamelists y bibliotecas en el primer arranque tras la instalación
            if (preloadLibraries) {
                _uiState.update {
                    it.copy(
                        startupProgress = 0.96f,
                        startupStatusMessage = "Precargando gamelists y bibliotecas...",
                        startupDetailsMessage = "Indexando carátulas, marquees y listas..."
                    )
                }
                try {
                    prewarmAllLoadedLibraries()
                } catch (_: Exception) {}
            }

            _uiState.update {
                it.copy(
                    startupProgress = 1.0f,
                    startupStatusMessage = "¡Biblioteca configurada con éxito!",
                    startupDetailsMessage = "$totalFound juegos listos para jugar",
                    isScanningLibrary = false,
                    isOnboardingCompleted = true,
                    isAppInitializing = false
                )
            }

            delay(400)
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    private fun updateSelectedFolderUriForSystem(systemId: String, uri: Uri?, state: EmulatorState): EmulatorState {
        return when (SystemPathResolver.normalizeSystemId(systemId)) {
            "nes" -> state.copy(selectedNesFolderUri = uri)
            "gb" -> state.copy(selectedGbFolderUri = uri)
            "gbc" -> state.copy(selectedGbcFolderUri = uri)
            "gba" -> state.copy(selectedGbaFolderUri = uri)
            "snes" -> state.copy(selectedSnesFolderUri = uri)
            "snes_msu1" -> state.copy(selectedSnesMsu1FolderUri = uri)
            "satellaview" -> state.copy(selectedSatellaviewFolderUri = uri)
            "sufami" -> state.copy(selectedSufamiFolderUri = uri)
            "megadrive_msu" -> state.copy(selectedMegadriveMsuFolderUri = uri)
            "sg1000" -> state.copy(selectedSegaSg1000FolderUri = uri)
            "sms", "mastersystem" -> state.copy(selectedSegaMasterSystemFolderUri = uri)
            "gamegear", "gg" -> state.copy(selectedSegaGameGearFolderUri = uri)
            "genesis", "megadrive", "md" -> state.copy(selectedSegaGenesisFolderUri = uri)
            "sega32x", "32x" -> state.copy(selectedSega32xFolderUri = uri)
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> state.copy(selectedSegacdFolderUri = uri)
            "pcenginecd" -> state.copy(selectedPceCdFolderUri = uri)
            "pce", "pcengine" -> state.copy(selectedPceFolderUri = uri)
            "supergrafx", "sgx" -> state.copy(selectedSgxFolderUri = uri)
            "ngp" -> state.copy(selectedNgpFolderUri = uri)
            "ngpc" -> state.copy(selectedNgpcFolderUri = uri)
            "wonderswan", "wswan", "ws" -> state.copy(selectedWsFolderUri = uri)
            "wonderswancolor", "wswanc", "wsc" -> state.copy(selectedWscFolderUri = uri)
            "atari2600", "a2600", "atari" -> state.copy(selectedAtari2600FolderUri = uri)
            "atari5200", "a5200" -> state.copy(selectedAtari5200FolderUri = uri)
            "atari7800", "a7800" -> state.copy(selectedAtari7800FolderUri = uri)
            "lynx", "atarilynx" -> state.copy(selectedAtariLynxFolderUri = uri)
            "cps1", "cps-1" -> state.copy(selectedCps1FolderUri = uri)
            "cps2", "cps-2" -> state.copy(selectedCps2FolderUri = uri)
            "cps3", "cps-3" -> state.copy(selectedCps3FolderUri = uri)
            "n64", "nintendo64" -> state.copy(selectedN64FolderUri = uri)
            "psx", "playstation", "ps1" -> state.copy(selectedPsxFolderUri = uri)
            "saturn", "sega_saturn", "segasaturn", "ss", "sega-saturn" -> state.copy(selectedSaturnFolderUri = uri)
            "dreamcast", "dc", "sega_dreamcast", "segadreamcast" -> state.copy(selectedDreamcastFolderUri = uri)
            "nds", "ds", "nintendods", "nintendo_ds" -> state.copy(selectedNdsFolderUri = uri)
            "neogeo", "neo_geo", "ng", "neogeoaes", "neogeomvs", "snk_neogeo" -> state.copy(selectedNeoGeoFolderUri = uri)
            "neogeocd", "neo_geo_cd", "neocd", "ngcd", "snk_neogeocd" -> state.copy(selectedNeoGeoCdFolderUri = uri)
            "naomi", "seganaomi", "sega_naomi" -> state.copy(selectedNaomiFolderUri = uri)
            "naomi2", "naomi_2", "sega_naomi_2", "seganaomi2" -> state.copy(selectedNaomi2FolderUri = uri)
            "atomiswave", "awave", "sammy_atomiswave" -> state.copy(selectedAtomiswaveFolderUri = uri)
            "gc", "gamecube", "ngc", "nintendo_gamecube" -> state.copy(selectedGcFolderUri = uri)
            "gchd", "gamecube_hd", "gamecubehd", "gc_hd" -> state.copy(selectedGchdFolderUri = uri)
            "triforce", "sega_triforce", "sega-triforce", "segatriforce", "namco_triforce" -> state.copy(selectedTriforceFolderUri = uri)
            "wii", "nintendo_wii", "nintendowii", "rvl" -> state.copy(selectedWiiFolderUri = uri)
            "n3ds", "3ds", "nintendo3ds", "nintendo_3ds" -> state.copy(selectedN3dsFolderUri = uri)
            "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable" -> state.copy(selectedPspFolderUri = uri)
            else -> state
        }
    }
    
    private fun updateRomListForSystem(systemId: String, roms: List<RomItem>, state: EmulatorState): EmulatorState {
        return when (SystemPathResolver.normalizeSystemId(systemId)) {
            "nes" -> state.copy(nesRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NES) roms else state.romList)
            "gb" -> state.copy(gbRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAME_BOY) roms else state.romList)
            "gbc" -> state.copy(gbcRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAME_BOY_COLOR) roms else state.romList)
            "gba" -> state.copy(gbaRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAME_BOY_ADVANCE) roms else state.romList)
            "snes" -> state.copy(snesRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SNES) roms else state.romList)
            "snes_msu1" -> state.copy(snesMsu1RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SNES_MSU1) roms else state.romList)
            "satellaview" -> state.copy(satellaviewRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SATELLAVIEW) roms else state.romList)
            "sufami" -> state.copy(sufamiRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SUFAMI_TURBO) roms else state.romList)
            "megadrive_msu" -> state.copy(megadriveMsuRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.MEGADRIVE_MSU) roms else state.romList)
            "sg1000" -> state.copy(segaSg1000RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_SG1000) roms else state.romList)
            "sms", "mastersystem" -> state.copy(segaMasterSystemRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_MASTER_SYSTEM) roms else state.romList)
            "gamegear" -> state.copy(segaGameGearRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_GAME_GEAR) roms else state.romList)
            "genesis", "megadrive" -> state.copy(segaGenesisRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_GENESIS) roms else state.romList)
            "sega32x" -> state.copy(sega32xRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_32X) roms else state.romList)
            "segacd", "sega_cd", "megacd", "mega_cd", "scd", "mcd" -> state.copy(segacdRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SEGA_CD) roms else state.romList)
            "pcenginecd" -> state.copy(pceCdRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.PC_ENGINE_CD) roms else state.romList)
            "pce" -> state.copy(pceRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.PC_ENGINE) roms else state.romList)
            "supergrafx" -> state.copy(sgxRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SUPERGRAFX) roms else state.romList)
            "ngp" -> state.copy(ngpRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET) roms else state.romList)
            "ngpc" -> state.copy(ngpcRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET_COLOR) roms else state.romList)
            "wonderswan" -> state.copy(wsRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.WONDERSWAN) roms else state.romList)
            "wonderswancolor" -> state.copy(wscRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.WONDERSWAN_COLOR) roms else state.romList)
            "atari2600", "a2600", "atari" -> state.copy(atari2600RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.ATARI_2600) roms else state.romList)
            "atari5200", "a5200" -> state.copy(atari5200RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.ATARI_5200) roms else state.romList)
            "atari7800", "a7800" -> state.copy(atari7800RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.ATARI_7800) roms else state.romList)
            "lynx", "atarilynx" -> state.copy(atariLynxRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.ATARI_LYNX) roms else state.romList)
            "cps1", "cps-1" -> state.copy(cps1RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.CPS1) roms else state.romList)
            "cps2", "cps-2" -> state.copy(cps2RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.CPS2) roms else state.romList)
            "cps3", "cps-3" -> state.copy(cps3RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.CPS3) roms else state.romList)
            "n64", "nintendo64" -> state.copy(n64RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NINTENDO_64) roms else state.romList)
            "psx", "playstation", "ps1" -> state.copy(psxRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.PLAYSTATION) roms else state.romList)
            "saturn", "sega_saturn", "segasaturn", "ss", "sega-saturn" -> state.copy(saturnRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SATURN) roms else state.romList)
            "dreamcast", "dc", "sega_dreamcast", "segadreamcast" -> state.copy(dreamcastRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.DREAMCAST) roms else state.romList)
            "nds", "ds", "nintendods", "nintendo_ds" -> state.copy(ndsRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NINTENDO_DS) roms else state.romList)
            "neogeo", "ng", "snk_neogeo" -> state.copy(neoGeoRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NEO_GEO) roms else state.romList)
            "neogeocd", "neocd", "snk_neogeocd" -> state.copy(neoGeoCdRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NEO_GEO_CD) roms else state.romList)
            "naomi", "seganaomi", "sega_naomi" -> state.copy(naomiRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NAOMI) roms else state.romList)
            "naomi2", "naomi_2", "sega_naomi_2", "seganaomi2" -> state.copy(naomi2RomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NAOMI_2) roms else state.romList)
            "atomiswave", "awave", "sammy_atomiswave" -> state.copy(atomiswaveRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.ATOMISWAVE) roms else state.romList)
            "gc", "gamecube", "ngc", "nintendo_gamecube" -> state.copy(gcRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAMECUBE) roms else state.romList)
            "gchd", "gamecube_hd", "gamecubehd", "gc_hd" -> state.copy(gchdRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.GAMECUBE_HD) roms else state.romList)
            "triforce", "sega_triforce", "sega-triforce", "segatriforce", "namco_triforce" -> state.copy(triforceRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.TRIFORCE) roms else state.romList)
            "wii", "nintendo_wii", "nintendowii", "rvl" -> state.copy(wiiRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.WII) roms else state.romList)
            "n3ds", "3ds", "nintendo3ds", "nintendo_3ds" -> state.copy(n3dsRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.NINTENDO_3DS) roms else state.romList)
            "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable" -> state.copy(pspRomList = roms, romList = if (state.selectedLibraryTab == LibraryTab.SONY_PSP) roms else state.romList)
            else -> state
        }
    }

    fun onBezelsFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(bezelsFolderUri = treeUri.toString()) }
        BoxartManager.registerConfiguredFolderUri("bezels", treeUri.toString())
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setBezelsFolderUri(treeUri.toString())
            TelemetryLogger.log("BEZEL", "Configured custom Bezels folder: $treeUri")
            reloadCustomBezel()
        }
    }

    fun clearBezelsFolder() {
        _uiState.update { it.copy(bezelsFolderUri = null) }
        BoxartManager.registerConfiguredFolderUri("bezels", "")
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setBezelsFolderUri(null)
            reloadCustomBezel()
        }
    }

    fun clearLibrary(tab: LibraryTab) {
        viewModelScope.launch(Dispatchers.IO) {
            when (tab) {
                LibraryTab.NES -> {
                    preferences.setLastNesFolderUri(null)
                    _uiState.update { it.copy(selectedNesFolderUri = null, nesRomList = emptyList()) }
                }
                LibraryTab.GAME_BOY_ADVANCE -> {
                    preferences.setLastGbaFolderUri(null)
                    _uiState.update { it.copy(selectedGbaFolderUri = null, gbaRomList = emptyList()) }
                }
                LibraryTab.SEGA_32X -> {
                    preferences.setLast32xFolderUri(null)
                    _uiState.update { it.copy(selectedSega32xFolderUri = null, sega32xRomList = emptyList()) }
                }
                LibraryTab.GAME_BOY -> {
                    preferences.setLastGbFolderUri(null)
                    _uiState.update { it.copy(selectedGbFolderUri = null, gbRomList = emptyList()) }
                }
                LibraryTab.GAME_BOY_COLOR -> {
                    preferences.setLastGbcFolderUri(null)
                    _uiState.update { it.copy(selectedGbcFolderUri = null, gbcRomList = emptyList()) }
                }
                LibraryTab.SNES -> {
                    preferences.setLastSnesFolderUri(null)
                    _uiState.update { it.copy(selectedSnesFolderUri = null, snesRomList = emptyList()) }
                }
                LibraryTab.SNES_MSU1 -> {
                    preferences.setLastSnesMsu1FolderUri(null)
                    _uiState.update { it.copy(selectedSnesMsu1FolderUri = null, snesMsu1RomList = emptyList()) }
                }
                LibraryTab.SATELLAVIEW -> {
                    preferences.setLastSatellaviewFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("satellaview", null)
                    _uiState.update { it.copy(selectedSatellaviewFolderUri = null, satellaviewRomList = emptyList()) }
                }
                LibraryTab.SUFAMI_TURBO -> {
                    preferences.setLastSufamiFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("sufami", null)
                    _uiState.update { it.copy(selectedSufamiFolderUri = null, sufamiRomList = emptyList()) }
                }
                LibraryTab.SEGA_GENESIS -> {
                    preferences.setLastSegaGenesisFolderUri(null)
                    _uiState.update { it.copy(selectedSegaGenesisFolderUri = null, segaGenesisRomList = emptyList()) }
                }
                LibraryTab.MEGADRIVE_MSU -> {
                    preferences.setLastMegadriveMsuFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("megadrive_msu", null)
                    _uiState.update { it.copy(selectedMegadriveMsuFolderUri = null, megadriveMsuRomList = emptyList()) }
                }
                LibraryTab.SEGA_SG1000 -> {
                    preferences.setLastSegaSg1000FolderUri(null)
                    preferences.setCustomSystemFolderUri("sg1000", null)
                    SystemPathResolver.setExplicitCustomSystemUri("sg1000", null)
                    BoxartManager.registerConfiguredFolderUri("sg1000", null)
                    _uiState.update { it.copy(selectedSegaSg1000FolderUri = null, segaSg1000RomList = emptyList(), customSystemFolderUris = it.customSystemFolderUris - "sg1000") }
                }
                LibraryTab.SEGA_MASTER_SYSTEM -> {
                    preferences.setLastSegaMasterSystemFolderUri(null)
                    _uiState.update { it.copy(selectedSegaMasterSystemFolderUri = null, segaMasterSystemRomList = emptyList()) }
                }
                LibraryTab.SEGA_GAME_GEAR -> {
                    preferences.setLastSegaGameGearFolderUri(null)
                    _uiState.update { it.copy(selectedSegaGameGearFolderUri = null, segaGameGearRomList = emptyList()) }
                }
                LibraryTab.PC_ENGINE -> {
                    preferences.setLastPceFolderUri(null)
                    _uiState.update { it.copy(selectedPceFolderUri = null, pceRomList = emptyList()) }
                }
                LibraryTab.PC_ENGINE_CD -> {
                    preferences.setLastPceCdFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("pcenginecd", null)
                    BoxartManager.registerConfiguredFolderUri("pcecd", null)
                    _uiState.update { it.copy(selectedPceCdFolderUri = null, pceCdRomList = emptyList()) }
                }
                LibraryTab.SUPERGRAFX -> {
                    preferences.setLastSgxFolderUri(null)
                    _uiState.update { it.copy(selectedSgxFolderUri = null, sgxRomList = emptyList()) }
                }
                LibraryTab.NEO_GEO_POCKET -> {
                    preferences.setLastNgpFolderUri(null)
                    _uiState.update { it.copy(selectedNgpFolderUri = null, ngpRomList = emptyList()) }
                }
                LibraryTab.NEO_GEO_POCKET_COLOR -> {
                    preferences.setLastNgpcFolderUri(null)
                    _uiState.update { it.copy(selectedNgpcFolderUri = null, ngpcRomList = emptyList()) }
                }
                LibraryTab.WONDERSWAN -> {
                    preferences.setLastWsFolderUri(null)
                    _uiState.update { it.copy(selectedWsFolderUri = null, wsRomList = emptyList()) }
                }
                LibraryTab.WONDERSWAN_COLOR -> {
                    preferences.setLastWscFolderUri(null)
                    _uiState.update { it.copy(selectedWscFolderUri = null, wscRomList = emptyList()) }
                }
                LibraryTab.ATARI_2600 -> {
                    preferences.setLastAtari2600FolderUri(null)
                    _uiState.update { it.copy(selectedAtari2600FolderUri = null, atari2600RomList = emptyList()) }
                }
                LibraryTab.ATARI_5200 -> {
                    preferences.setLastAtari5200FolderUri(null)
                    _uiState.update { it.copy(selectedAtari5200FolderUri = null, atari5200RomList = emptyList()) }
                }
                LibraryTab.ATARI_7800 -> {
                    preferences.setLastAtari7800FolderUri(null)
                    _uiState.update { it.copy(selectedAtari7800FolderUri = null, atari7800RomList = emptyList()) }
                }
                LibraryTab.ATARI_LYNX -> {
                    preferences.setLastAtariLynxFolderUri(null)
                    _uiState.update { it.copy(selectedAtariLynxFolderUri = null, atariLynxRomList = emptyList()) }
                }
                LibraryTab.CPS1 -> {
                    _uiState.update { it.copy(selectedCps1FolderUri = null, cps1RomList = emptyList()) }
                }
                LibraryTab.CPS2 -> {
                    _uiState.update { it.copy(selectedCps2FolderUri = null, cps2RomList = emptyList()) }
                }
                LibraryTab.CPS3 -> {
                    _uiState.update { it.copy(selectedCps3FolderUri = null, cps3RomList = emptyList()) }
                }
                LibraryTab.NINTENDO_64 -> {
                    _uiState.update { it.copy(selectedN64FolderUri = null, n64RomList = emptyList()) }
                }
                LibraryTab.PLAYSTATION -> {
                    _uiState.update { it.copy(selectedPsxFolderUri = null, psxRomList = emptyList()) }
                }
                LibraryTab.SATURN -> {
                    preferences.setLastSaturnFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("saturn", null)
                    _uiState.update { it.copy(selectedSaturnFolderUri = null, saturnRomList = emptyList()) }
                }
                LibraryTab.DREAMCAST -> {
                    preferences.setLastDreamcastFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("dreamcast", null)
                    _uiState.update { it.copy(selectedDreamcastFolderUri = null, dreamcastRomList = emptyList()) }
                }
                LibraryTab.NINTENDO_DS -> {
                    preferences.setLastNdsFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("nds", null)
                    _uiState.update { it.copy(selectedNdsFolderUri = null, ndsRomList = emptyList()) }
                }
                LibraryTab.NEO_GEO -> {
                    preferences.setLastNeoGeoFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("neogeo", null)
                    _uiState.update { it.copy(selectedNeoGeoFolderUri = null, neoGeoRomList = emptyList()) }
                }
                LibraryTab.NEO_GEO_CD -> {
                    preferences.setLastNeoGeoCdFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("neogeocd", null)
                    _uiState.update { it.copy(selectedNeoGeoCdFolderUri = null, neoGeoCdRomList = emptyList()) }
                }
                LibraryTab.NAOMI -> {
                    preferences.setLastNaomiFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("naomi", null)
                    _uiState.update { it.copy(selectedNaomiFolderUri = null, naomiRomList = emptyList()) }
                }
                LibraryTab.NAOMI_2 -> {
                    preferences.setLastNaomi2FolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("naomi2", null)
                    _uiState.update { it.copy(selectedNaomi2FolderUri = null, naomi2RomList = emptyList()) }
                }
                LibraryTab.ATOMISWAVE -> {
                    preferences.setLastAtomiswaveFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("atomiswave", null)
                    _uiState.update { it.copy(selectedAtomiswaveFolderUri = null, atomiswaveRomList = emptyList()) }
                }
                LibraryTab.GAMECUBE -> {
                    preferences.setLastGcFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("gc", null)
                    _uiState.update { it.copy(selectedGcFolderUri = null, gcRomList = emptyList()) }
                }
                LibraryTab.GAMECUBE_HD -> {
                    preferences.setLastGchdFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("gchd", null)
                    _uiState.update { it.copy(selectedGchdFolderUri = null, gchdRomList = emptyList()) }
                }
                LibraryTab.WII -> {
                    preferences.setLastWiiFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("wii", null)
                    _uiState.update { it.copy(selectedWiiFolderUri = null, wiiRomList = emptyList()) }
                }
                LibraryTab.TRIFORCE -> {
                    preferences.setLastTriforceFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("triforce", null)
                    _uiState.update { it.copy(selectedTriforceFolderUri = null, triforceRomList = emptyList()) }
                }
                LibraryTab.NINTENDO_3DS -> {
                    preferences.setLastN3dsFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("n3ds", null)
                    _uiState.update { it.copy(selectedN3dsFolderUri = null, n3dsRomList = emptyList()) }
                }
                LibraryTab.SONY_PSP -> {
                    preferences.setLastPspFolderUri(null)
                    BoxartManager.registerConfiguredFolderUri("psp", null)
                    _uiState.update { it.copy(selectedPspFolderUri = null, pspRomList = emptyList()) }
                }
                else -> {}
            }
            _uiState.update {
                val activeList = when (it.selectedLibraryTab) {
                    LibraryTab.NES -> it.nesRomList
                    LibraryTab.GAME_BOY_ADVANCE -> it.gbaRomList
                    LibraryTab.SEGA_32X -> it.sega32xRomList
                    LibraryTab.SEGA_CD -> it.segacdRomList
                    LibraryTab.GAME_BOY -> it.gbRomList
                    LibraryTab.GAME_BOY_COLOR -> it.gbcRomList
                    LibraryTab.SNES -> it.snesRomList
                    LibraryTab.SNES_MSU1 -> it.snesMsu1RomList
                    LibraryTab.SATELLAVIEW -> it.satellaviewRomList
                    LibraryTab.SUFAMI_TURBO -> it.sufamiRomList
                    LibraryTab.SEGA_GENESIS -> it.segaGenesisRomList
                    LibraryTab.MEGADRIVE_MSU -> it.megadriveMsuRomList
                    LibraryTab.SEGA_SG1000 -> it.segaSg1000RomList
                    LibraryTab.SEGA_MASTER_SYSTEM -> it.segaMasterSystemRomList
                    LibraryTab.SEGA_GAME_GEAR -> it.segaGameGearRomList
                    LibraryTab.PC_ENGINE -> it.pceRomList
                    LibraryTab.PC_ENGINE_CD -> it.pceCdRomList
                    LibraryTab.SUPERGRAFX -> it.sgxRomList
                    LibraryTab.NEO_GEO_POCKET -> it.ngpRomList
                    LibraryTab.NEO_GEO_POCKET_COLOR -> it.ngpcRomList
                    LibraryTab.WONDERSWAN -> it.wsRomList
                    LibraryTab.WONDERSWAN_COLOR -> it.wscRomList
                    LibraryTab.ATARI_2600 -> it.atari2600RomList
                    LibraryTab.ATARI_5200 -> it.atari5200RomList
                    LibraryTab.ATARI_7800 -> it.atari7800RomList
                    LibraryTab.ATARI_LYNX -> it.atariLynxRomList
                    LibraryTab.CPS1 -> it.cps1RomList
                    LibraryTab.CPS2 -> it.cps2RomList
                    LibraryTab.CPS3 -> it.cps3RomList
                    LibraryTab.NINTENDO_64 -> it.n64RomList
                    LibraryTab.PLAYSTATION -> it.psxRomList
                    LibraryTab.SATURN -> it.saturnRomList
                    LibraryTab.DREAMCAST -> it.dreamcastRomList
                    LibraryTab.NINTENDO_DS -> it.ndsRomList
                    LibraryTab.NEO_GEO -> it.neoGeoRomList
                    LibraryTab.NEO_GEO_CD -> it.neoGeoCdRomList
                    LibraryTab.NAOMI -> it.naomiRomList
                    LibraryTab.NAOMI_2 -> it.naomi2RomList
                    LibraryTab.ATOMISWAVE -> it.atomiswaveRomList
                    LibraryTab.GAMECUBE -> it.gcRomList
                    LibraryTab.GAMECUBE_HD -> it.gchdRomList
                    LibraryTab.TRIFORCE -> it.triforceRomList
                    LibraryTab.WII -> it.wiiRomList
                    LibraryTab.NINTENDO_3DS -> it.n3dsRomList
                    LibraryTab.SONY_PSP -> it.pspRomList
                    else -> emptyList()
                }
                it.copy(romList = activeList)
            }
            TelemetryLogger.log("STORAGE", "Cleared library for system: $tab")
        }
    }

    fun clearAllLibraries() {
        viewModelScope.launch(Dispatchers.IO) {
            clearPerSystemFolderOverrides()
            preferences.clearCustomSystemFolders()
            SystemPathResolver.setExplicitCustomSystemUris(emptyMap())
            BoxartManager.clearConfiguredRomFolders()

            _uiState.update {
                it.copy(
                    selectedNesFolderUri = null, nesRomList = emptyList(),
                    selectedGbaFolderUri = null, gbaRomList = emptyList(),
                    selectedSega32xFolderUri = null, sega32xRomList = emptyList(),
                    selectedSegacdFolderUri = null, segacdRomList = emptyList(),
                    selectedGbFolderUri = null, gbRomList = emptyList(),
                    selectedGbcFolderUri = null, gbcRomList = emptyList(),
                    selectedSnesFolderUri = null, snesRomList = emptyList(),
                    selectedSnesMsu1FolderUri = null, snesMsu1RomList = emptyList(),
                    selectedSatellaviewFolderUri = null, satellaviewRomList = emptyList(),
                    selectedSufamiFolderUri = null, sufamiRomList = emptyList(),
                    selectedSegaGenesisFolderUri = null, segaGenesisRomList = emptyList(),
                    selectedMegadriveMsuFolderUri = null, megadriveMsuRomList = emptyList(),
                    selectedSegaSg1000FolderUri = null, segaSg1000RomList = emptyList(),
                    selectedSegaMasterSystemFolderUri = null, segaMasterSystemRomList = emptyList(),
                    selectedSegaGameGearFolderUri = null, segaGameGearRomList = emptyList(),
                    selectedPceFolderUri = null, pceRomList = emptyList(),
                    selectedPceCdFolderUri = null, pceCdRomList = emptyList(),
                    selectedSgxFolderUri = null, sgxRomList = emptyList(),
                    selectedNgpFolderUri = null, ngpRomList = emptyList(),
                    selectedNgpcFolderUri = null, ngpcRomList = emptyList(),
                    selectedWsFolderUri = null, wsRomList = emptyList(),
                    selectedWscFolderUri = null, wscRomList = emptyList(),
                    selectedAtari2600FolderUri = null, atari2600RomList = emptyList(),
                    selectedAtari5200FolderUri = null, atari5200RomList = emptyList(),
                    selectedAtari7800FolderUri = null, atari7800RomList = emptyList(),
                    selectedAtariLynxFolderUri = null, atariLynxRomList = emptyList(),
                    selectedCps1FolderUri = null, cps1RomList = emptyList(),
                    selectedCps2FolderUri = null, cps2RomList = emptyList(),
                    selectedCps3FolderUri = null, cps3RomList = emptyList(),
                    selectedN64FolderUri = null, n64RomList = emptyList(),
                    selectedPsxFolderUri = null, psxRomList = emptyList(),
                    selectedSaturnFolderUri = null, saturnRomList = emptyList(),
                    selectedDreamcastFolderUri = null, dreamcastRomList = emptyList(),
                    selectedNdsFolderUri = null, ndsRomList = emptyList(),
                    selectedNeoGeoFolderUri = null, neoGeoRomList = emptyList(),
                    selectedNeoGeoCdFolderUri = null, neoGeoCdRomList = emptyList(),
                    selectedNaomiFolderUri = null, naomiRomList = emptyList(),
                    selectedNaomi2FolderUri = null, naomi2RomList = emptyList(),
                    selectedAtomiswaveFolderUri = null, atomiswaveRomList = emptyList(),
                    selectedGcFolderUri = null, gcRomList = emptyList(),
                    selectedGchdFolderUri = null, gchdRomList = emptyList(),
                    selectedTriforceFolderUri = null, triforceRomList = emptyList(),
                    selectedWiiFolderUri = null, wiiRomList = emptyList(),
                    selectedN3dsFolderUri = null, n3dsRomList = emptyList(),
                    selectedPspFolderUri = null, pspRomList = emptyList(),
                    customSystemFolderUris = emptyMap(),
                    systemGameCounts = emptyMap(),
                    romList = emptyList()
                )
            }
            preferences.saveSystemGameCounts(emptyMap())
            romManager.clearCache()
            TelemetryLogger.log("STORAGE", "Cleared all library paths and caches.")
        }
    }

    fun onBiosFolderSelected(treeUri: Uri) {
        _uiState.update { it.copy(selectedBiosFolderUri = treeUri) }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setLastBiosFolderUri(treeUri.toString())
            val syncResult = BiosManager.syncFromSafTree(getApplication(), treeUri)
            UserConfigExtensions.exportBiosFolder(getApplication(), _uiState.value.selectedUserConfigFolderUri?.toString())
            val updatedStatus = BiosManager.checkBiosStatus(getApplication())
            _uiState.update {
                it.copy(
                    biosStatus = updatedStatus,
                    biosRefreshKey = System.currentTimeMillis(),
                    statusMessage = syncResult.message
                )
            }
            TelemetryLogger.log("BIOS", syncResult.message)
        }
    }

    fun onImportBiosFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val syncResult = BiosManager.importBiosFromUris(getApplication(), uris)
            UserConfigExtensions.exportBiosFolder(getApplication(), _uiState.value.selectedUserConfigFolderUri?.toString())
            val updatedStatus = BiosManager.checkBiosStatus(getApplication())
            _uiState.update {
                it.copy(
                    biosStatus = updatedStatus,
                    biosRefreshKey = System.currentTimeMillis(),
                    statusMessage = syncResult.message
                )
            }
            TelemetryLogger.log("BIOS", syncResult.message)
        }
    }

    fun refreshBiosStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val updatedStatus = BiosManager.checkBiosStatus(getApplication())
            val statusLog = BiosManager.logAllBiosStatus(getApplication())
            _uiState.update {
                it.copy(
                    biosStatus = updatedStatus,
                    biosRefreshKey = System.currentTimeMillis(),
                    statusMessage = "📋 Estado de BIOS verificado y registrado en Telemetría Log"
                )
            }
        }
    }

    fun onCustomSavesFolderSelected(sysTag: String, treeUri: Uri?) {
        if (treeUri != null) {
            romManager.takePersistablePermission(treeUri)
        }
        val uriStr = treeUri?.toString()
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCustomSavesFolderUri(sysTag, uriStr)
            _uiState.update { ui ->
                if (sysTag.equals("GLOBAL", ignoreCase = true)) {
                    ui.copy(selectedGlobalSavesFolderUri = treeUri)
                } else {
                    ui.withSavesFolderUri(sysTag, treeUri)
                }
            }
            TelemetryLogger.log("STORAGE", "Custom saves location set for $sysTag: $uriStr")
        }
    }

    private val activeBackgroundScrapes = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun scrapeBoxartsInBackground(roms: List<RomItem>, sysName: String = "") {
        if (!_uiState.value.autoDownloadBoxart) return
        if (roms.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val state = _uiState.value
            val ignored = state.ignoredBoxartRoms
            val candidates = roms.take(150)
            for (rom in candidates) {
                if (!_uiState.value.autoDownloadBoxart) break
                if (ignored.contains(rom.fileName)) continue
                val effectiveSysTag = BoxartManager.getSystemFolderTag(rom, sysName)
                val scrapeKey = "${effectiveSysTag.lowercase()}:${rom.fileName.lowercase()}"
                if (!activeBackgroundScrapes.add(scrapeKey)) continue
                try {
                    val incBoxart = state.scrapeIncludeBoxarts && !state.disableMediaLoading
                    val incWheel = state.scrapeIncludeWheels && !state.disableMediaLoading
                    val incDesc = state.scrapeIncludeDescriptions && !state.disableMediaLoading
                    val incVideo = state.scrapeIncludeVideos && !state.disableMediaLoading
                    val incBezel = state.scrapeIncludeBezels

                    val missingBoxart = incBoxart && !BoxartManager.hasLocalBoxart(context, rom, effectiveSysTag)
                    val missingWheel = incWheel && BoxartManager.findLocalWheelFile(context, rom, effectiveSysTag) == null
                    val missingDesc = incDesc && BoxartManager.getDescription(context, rom, effectiveSysTag, state.scrapeLanguage) == null
                    val missingVideo = incVideo && BoxartManager.findLocalVideoFile(context, rom, effectiveSysTag) == null
                    val missingBezel = incBezel && BoxartManager.findLocalBezelFile(context, rom, effectiveSysTag) == null

                    if (missingBoxart || missingWheel || missingDesc || missingVideo || missingBezel) {
                        BoxartManager.fetchBoxartDetailed(
                            context = context,
                            rom = rom,
                            sysName = effectiveSysTag,
                            fallbackRegion = state.scraperFallbackRegion,
                            includeBoxarts = missingBoxart,
                            includeWheels = missingWheel,
                            includeVideos = missingVideo,
                            includeDescriptions = missingDesc,
                            includeBezels = missingBezel,
                            scrapeLanguage = state.scrapeLanguage,
                            provider = "AUTOMATIC",
                            scrapeOnlyMissingMedia = true
                        )

                        if (missingBoxart && !BoxartManager.hasLocalBoxart(context, rom, effectiveSysTag) && _uiState.value.autoAcceptRecommendedBoxart) {
                            val rec = BoxartManager.findBestRecommendedBoxart(context, rom, effectiveSysTag, state.scraperFallbackRegion)
                            if (rec != null) {
                                BoxartManager.downloadSpecificBoxartUrl(context, rom, effectiveSysTag, rec.imageUrl)
                            }
                        }

                        _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
                        delay(400)
                    }
                } catch (e: Exception) {
                    // Silently ignore background scrape errors
                } finally {
                    activeBackgroundScrapes.remove(scrapeKey)
                }
            }
        }
    }

    private val loadedSystems = java.util.Collections.synchronizedSet(mutableSetOf<LibraryTab>())
    private val warmedSystems = java.util.Collections.synchronizedSet(mutableSetOf<LibraryTab>())
    private var currentLazyLoadJob: Job? = null
    private var startupPreloadJob: Job? = null

    val libraryNavEvents = MutableSharedFlow<LibraryNavAction>(extraBufferCapacity = 32)

    fun onLibraryNavAction(action: LibraryNavAction) {
        libraryNavEvents.tryEmit(action)
    }

    private fun warmSystemOnDemandIfNeeded(tab: LibraryTab, roms: List<RomItem>) {
        if (roms.isEmpty() || !warmedSystems.add(tab)) return
        val context = getApplication<Application>()
        val sysId = systemIdForLibraryTab(tab) ?: return
        val detailTag = detailTagForLibraryTab(tab) ?: sysId
        val wheelTag = wheelLogoTagForLibraryTab(tab) ?: detailTag
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val sysDir = SystemPathResolver.getRomDirectory(context, sysId, autoCreate = false)
                BoxartManager.warmSystemLibraryMedia(context, sysId, detailTag, sysDir, roms)
                if (!wheelTag.equals(detailTag, ignoreCase = true)) {
                    BoxartManager.warmSystemLibraryMedia(context, sysId, wheelTag, sysDir, emptyList())
                }
                LibraryPreloadCache.precomputeAndPut(
                    tab = tab,
                    activeRomList = roms,
                    cleanRomTitles = _uiState.value.cleanRomTitles,
                    librarySortAscending = _uiState.value.librarySortAscending
                )
            } catch (_: Exception) {}
        }
    }

    fun loadSystemRomsLazy(tab: LibraryTab, forceRefresh: Boolean = false) {
        if (tab == LibraryTab.RECENTS || tab == LibraryTab.FAVORITES) {
            return
        }

        val existingRoms = when (tab) {
            LibraryTab.NES -> _uiState.value.nesRomList
            LibraryTab.GAME_BOY_ADVANCE -> _uiState.value.gbaRomList
            LibraryTab.SEGA_32X -> _uiState.value.sega32xRomList
            LibraryTab.SEGA_CD -> _uiState.value.segacdRomList
            LibraryTab.GAME_BOY -> _uiState.value.gbRomList
            LibraryTab.GAME_BOY_COLOR -> _uiState.value.gbcRomList
            LibraryTab.SNES -> _uiState.value.snesRomList
            LibraryTab.SNES_MSU1 -> _uiState.value.snesMsu1RomList
            LibraryTab.SATELLAVIEW -> _uiState.value.satellaviewRomList
            LibraryTab.SUFAMI_TURBO -> _uiState.value.sufamiRomList
            LibraryTab.SEGA_GENESIS -> _uiState.value.segaGenesisRomList
            LibraryTab.MEGADRIVE_MSU -> _uiState.value.megadriveMsuRomList
            LibraryTab.SEGA_SG1000 -> _uiState.value.segaSg1000RomList
            LibraryTab.SEGA_MASTER_SYSTEM -> _uiState.value.segaMasterSystemRomList
            LibraryTab.SEGA_GAME_GEAR -> _uiState.value.segaGameGearRomList
            LibraryTab.PC_ENGINE -> _uiState.value.pceRomList
            LibraryTab.PC_ENGINE_CD -> _uiState.value.pceCdRomList
            LibraryTab.SUPERGRAFX -> _uiState.value.sgxRomList
            LibraryTab.NEO_GEO_POCKET -> _uiState.value.ngpRomList
            LibraryTab.NEO_GEO_POCKET_COLOR -> _uiState.value.ngpcRomList
            LibraryTab.WONDERSWAN -> _uiState.value.wsRomList
            LibraryTab.WONDERSWAN_COLOR -> _uiState.value.wscRomList
            LibraryTab.ATARI_2600 -> _uiState.value.atari2600RomList
            LibraryTab.ATARI_5200 -> _uiState.value.atari5200RomList
            LibraryTab.ATARI_7800 -> _uiState.value.atari7800RomList
            LibraryTab.ATARI_LYNX -> _uiState.value.atariLynxRomList
            LibraryTab.CPS1 -> _uiState.value.cps1RomList
            LibraryTab.CPS2 -> _uiState.value.cps2RomList
            LibraryTab.CPS3 -> _uiState.value.cps3RomList
            LibraryTab.NINTENDO_64 -> _uiState.value.n64RomList
            LibraryTab.PLAYSTATION -> _uiState.value.psxRomList
            LibraryTab.SATURN -> _uiState.value.saturnRomList
            LibraryTab.DREAMCAST -> _uiState.value.dreamcastRomList
            LibraryTab.NINTENDO_DS -> _uiState.value.ndsRomList
            LibraryTab.NEO_GEO -> _uiState.value.neoGeoRomList
            LibraryTab.NEO_GEO_CD -> _uiState.value.neoGeoCdRomList
            LibraryTab.NAOMI -> _uiState.value.naomiRomList
            LibraryTab.NAOMI_2 -> _uiState.value.naomi2RomList
            LibraryTab.ATOMISWAVE -> _uiState.value.atomiswaveRomList
            LibraryTab.GAMECUBE -> _uiState.value.gcRomList
            LibraryTab.GAMECUBE_HD -> _uiState.value.gchdRomList
            LibraryTab.TRIFORCE -> _uiState.value.triforceRomList
            LibraryTab.WII -> _uiState.value.wiiRomList
            LibraryTab.NINTENDO_3DS -> _uiState.value.n3dsRomList
            LibraryTab.SONY_PSP -> _uiState.value.pspRomList
            else -> emptyList()
        }
        if (!forceRefresh && (loadedSystems.contains(tab) || existingRoms.isNotEmpty())) {
            loadedSystems.add(tab)
            if (existingRoms.isNotEmpty()) {
                warmSystemOnDemandIfNeeded(tab, existingRoms)
                val lazySysId = when (tab) {
                    LibraryTab.SNES_MSU1 -> "snes_msu1"
                    LibraryTab.MEGADRIVE_MSU -> "megadrive_msu"
                    else -> ""
                }
                scrapeBoxartsInBackground(existingRoms, lazySysId)
            }
            return
        }

        currentLazyLoadJob?.cancel()
        currentLazyLoadJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoadingSystemRoms = true, loadingSystemTab = tab) }
            try {
                val context = getApplication<Application>()
                val systemId = when (tab) {
                    LibraryTab.NES -> "nes"
                    LibraryTab.GAME_BOY_ADVANCE -> "gba"
                    LibraryTab.SEGA_32X -> "sega32x"
                    LibraryTab.SEGA_CD -> "segacd"
                    LibraryTab.GAME_BOY -> "gb"
                    LibraryTab.GAME_BOY_COLOR -> "gbc"
                    LibraryTab.SNES -> "snes"
                    LibraryTab.SNES_MSU1 -> "snes_msu1"
                    LibraryTab.SATELLAVIEW -> "satellaview"
                    LibraryTab.SUFAMI_TURBO -> "sufami"
                    LibraryTab.SEGA_GENESIS -> "genesis"
                    LibraryTab.MEGADRIVE_MSU -> "megadrive_msu"
                    LibraryTab.SEGA_SG1000 -> "sg1000"
                    LibraryTab.SEGA_MASTER_SYSTEM -> "sms"
                    LibraryTab.SEGA_GAME_GEAR -> "gamegear"
                    LibraryTab.PC_ENGINE -> "pce"
                    LibraryTab.PC_ENGINE_CD -> "pcenginecd"
                    LibraryTab.SUPERGRAFX -> "supergrafx"
                    LibraryTab.NEO_GEO_POCKET -> "ngp"
                    LibraryTab.NEO_GEO_POCKET_COLOR -> "ngpc"
                    LibraryTab.WONDERSWAN -> "wonderswan"
                    LibraryTab.WONDERSWAN_COLOR -> "wonderswancolor"
                    LibraryTab.ATARI_2600 -> "atari2600"
                    LibraryTab.ATARI_5200 -> "atari5200"
                    LibraryTab.ATARI_7800 -> "atari7800"
                    LibraryTab.ATARI_LYNX -> "lynx"
                    LibraryTab.CPS1 -> "cps1"
                    LibraryTab.CPS2 -> "cps2"
                    LibraryTab.CPS3 -> "cps3"
                    LibraryTab.NINTENDO_64 -> "n64"
                    LibraryTab.PLAYSTATION -> "psx"
                    LibraryTab.SATURN -> "saturn"
                    LibraryTab.DREAMCAST -> "dreamcast"
                    LibraryTab.NINTENDO_DS -> "nds"
                    LibraryTab.NEO_GEO -> "neogeo"
                    LibraryTab.NEO_GEO_CD -> "neogeocd"
                    LibraryTab.NAOMI -> "naomi"
                    LibraryTab.NAOMI_2 -> "naomi2"
                    LibraryTab.ATOMISWAVE -> "atomiswave"
                    LibraryTab.GAMECUBE -> "gc"
                    LibraryTab.GAMECUBE_HD -> "gchd"
                    LibraryTab.TRIFORCE -> "triforce"
                    LibraryTab.WII -> "wii"
                    LibraryTab.NINTENDO_3DS -> "n3ds"
                    LibraryTab.SONY_PSP -> "psp"
                    else -> return@launch
                }
                val systemName = when (tab) {
                    LibraryTab.NES -> "NES"
                    LibraryTab.GAME_BOY_ADVANCE -> "Game Boy Advance"
                    LibraryTab.SEGA_32X -> "Sega 32X"
                    LibraryTab.SEGA_CD -> "Sega CD"
                    LibraryTab.GAME_BOY -> "Game Boy"
                    LibraryTab.GAME_BOY_COLOR -> "Game Boy Color"
                    LibraryTab.SNES -> "Super Nintendo"
                    LibraryTab.SNES_MSU1 -> "SNES MSU-1"
                    LibraryTab.SATELLAVIEW -> "Nintendo Satellaview"
                    LibraryTab.SUFAMI_TURBO -> "Sufami Turbo"
                    LibraryTab.SEGA_GENESIS -> "Sega Genesis"
                    LibraryTab.MEGADRIVE_MSU -> "Mega Drive MSU"
                    LibraryTab.SEGA_SG1000 -> "Sega SG-1000"
                    LibraryTab.SEGA_MASTER_SYSTEM -> "Sega Master System"
                    LibraryTab.SEGA_GAME_GEAR -> "Sega Game Gear"
                    LibraryTab.PC_ENGINE -> "PC Engine"
                    LibraryTab.PC_ENGINE_CD -> "PC Engine CD"
                    LibraryTab.SUPERGRAFX -> "SuperGrafx"
                    LibraryTab.NEO_GEO_POCKET -> "Neo Geo Pocket"
                    LibraryTab.NEO_GEO_POCKET_COLOR -> "Neo Geo Pocket Color"
                    LibraryTab.WONDERSWAN -> "WonderSwan"
                    LibraryTab.WONDERSWAN_COLOR -> "WonderSwan Color"
                    LibraryTab.ATARI_2600 -> "Atari 2600"
                    LibraryTab.ATARI_5200 -> "Atari 5200"
                    LibraryTab.ATARI_7800 -> "Atari 7800"
                    LibraryTab.ATARI_LYNX -> "Atari Lynx"
                    LibraryTab.CPS1 -> "Capcom CPS1"
                    LibraryTab.CPS2 -> "Capcom CPS2"
                    LibraryTab.CPS3 -> "Capcom CPS3"
                    LibraryTab.NINTENDO_64 -> "Nintendo 64"
                    LibraryTab.PLAYSTATION -> "Sony PlayStation"
                    LibraryTab.SATURN -> "Sega Saturn"
                    LibraryTab.DREAMCAST -> "Sega Dreamcast"
                    LibraryTab.NINTENDO_DS -> "Nintendo DS"
                    LibraryTab.NINTENDO_3DS -> "Nintendo 3DS"
                    LibraryTab.NEO_GEO -> "SNK Neo Geo"
                    LibraryTab.NEO_GEO_CD -> "SNK Neo Geo CD"
                    LibraryTab.NAOMI -> "Sega NAOMI"
                    LibraryTab.NAOMI_2 -> "Sega NAOMI 2"
                    LibraryTab.ATOMISWAVE -> "Sammy Atomiswave"
                    LibraryTab.GAMECUBE -> "Nintendo GameCube"
                    LibraryTab.GAMECUBE_HD -> "Nintendo GameCube HD"
                    LibraryTab.TRIFORCE -> "Sega Triforce"
                    LibraryTab.WII -> "Nintendo Wii"
                    LibraryTab.SONY_PSP -> "Sony PSP"
                    else -> systemId
                }

                // Instant in-memory load if gamelist was already parsed/scanned for this tab
                val cachedSystemRoms = when (tab) {
                    LibraryTab.NES -> _uiState.value.nesRomList
                    LibraryTab.GAME_BOY_ADVANCE -> _uiState.value.gbaRomList
                    LibraryTab.SEGA_32X -> _uiState.value.sega32xRomList
                    LibraryTab.SEGA_CD -> _uiState.value.segacdRomList
                    LibraryTab.GAME_BOY -> _uiState.value.gbRomList
                    LibraryTab.GAME_BOY_COLOR -> _uiState.value.gbcRomList
                    LibraryTab.SNES -> _uiState.value.snesRomList
                    LibraryTab.SNES_MSU1 -> _uiState.value.snesMsu1RomList
                    LibraryTab.SATELLAVIEW -> _uiState.value.satellaviewRomList
                    LibraryTab.SUFAMI_TURBO -> _uiState.value.sufamiRomList
                    LibraryTab.SEGA_GENESIS -> _uiState.value.segaGenesisRomList
                    LibraryTab.MEGADRIVE_MSU -> _uiState.value.megadriveMsuRomList
                    LibraryTab.SEGA_SG1000 -> _uiState.value.segaSg1000RomList
                    LibraryTab.SEGA_MASTER_SYSTEM -> _uiState.value.segaMasterSystemRomList
                    LibraryTab.SEGA_GAME_GEAR -> _uiState.value.segaGameGearRomList
                    LibraryTab.PC_ENGINE -> _uiState.value.pceRomList
                    LibraryTab.PC_ENGINE_CD -> _uiState.value.pceCdRomList
                    LibraryTab.SUPERGRAFX -> _uiState.value.sgxRomList
                    LibraryTab.NEO_GEO_POCKET -> _uiState.value.ngpRomList
                    LibraryTab.NEO_GEO_POCKET_COLOR -> _uiState.value.ngpcRomList
                    LibraryTab.WONDERSWAN -> _uiState.value.wsRomList
                    LibraryTab.WONDERSWAN_COLOR -> _uiState.value.wscRomList
                    LibraryTab.ATARI_2600 -> _uiState.value.atari2600RomList
                    LibraryTab.ATARI_5200 -> _uiState.value.atari5200RomList
                    LibraryTab.ATARI_7800 -> _uiState.value.atari7800RomList
                    LibraryTab.ATARI_LYNX -> _uiState.value.atariLynxRomList
                    LibraryTab.CPS1 -> _uiState.value.cps1RomList
                    LibraryTab.CPS2 -> _uiState.value.cps2RomList
                    LibraryTab.CPS3 -> _uiState.value.cps3RomList
                    LibraryTab.NINTENDO_64 -> _uiState.value.n64RomList
                    LibraryTab.PLAYSTATION -> _uiState.value.psxRomList
                    LibraryTab.SATURN -> _uiState.value.saturnRomList
                    LibraryTab.DREAMCAST -> _uiState.value.dreamcastRomList
                    LibraryTab.NINTENDO_DS -> _uiState.value.ndsRomList
                    LibraryTab.NEO_GEO -> _uiState.value.neoGeoRomList
                    LibraryTab.NEO_GEO_CD -> _uiState.value.neoGeoCdRomList
                    LibraryTab.NAOMI -> _uiState.value.naomiRomList
                    LibraryTab.NAOMI_2 -> _uiState.value.naomi2RomList
                    LibraryTab.ATOMISWAVE -> _uiState.value.atomiswaveRomList
                    LibraryTab.GAMECUBE -> _uiState.value.gcRomList
                    LibraryTab.GAMECUBE_HD -> _uiState.value.gchdRomList
                    LibraryTab.TRIFORCE -> _uiState.value.triforceRomList
                    LibraryTab.WII -> _uiState.value.wiiRomList
                    LibraryTab.NINTENDO_3DS -> _uiState.value.n3dsRomList
                    LibraryTab.SONY_PSP -> _uiState.value.pspRomList
                    else -> emptyList()
                }

                if (!forceRefresh && loadedSystems.contains(tab) && cachedSystemRoms.isNotEmpty()) {
                    _uiState.update { current ->
                        if (current.selectedLibraryTab == tab) {
                            current.copy(romList = cachedSystemRoms)
                        } else {
                            current
                        }
                    }
                    return@launch
                }

                val stateTargetUri = when (tab) {
                    LibraryTab.NES -> _uiState.value.selectedNesFolderUri
                    LibraryTab.GAME_BOY_ADVANCE -> _uiState.value.selectedGbaFolderUri
                    LibraryTab.SEGA_32X -> _uiState.value.selectedSega32xFolderUri
                    LibraryTab.SEGA_CD -> _uiState.value.selectedSegacdFolderUri
                    LibraryTab.GAME_BOY -> _uiState.value.selectedGbFolderUri
                    LibraryTab.GAME_BOY_COLOR -> _uiState.value.selectedGbcFolderUri
                    LibraryTab.SNES -> _uiState.value.selectedSnesFolderUri
                    LibraryTab.SNES_MSU1 -> _uiState.value.selectedSnesMsu1FolderUri
                    LibraryTab.SATELLAVIEW -> _uiState.value.selectedSatellaviewFolderUri
                    LibraryTab.SUFAMI_TURBO -> _uiState.value.selectedSufamiFolderUri
                    LibraryTab.SEGA_GENESIS -> _uiState.value.selectedSegaGenesisFolderUri
                    LibraryTab.MEGADRIVE_MSU -> _uiState.value.selectedMegadriveMsuFolderUri
                    LibraryTab.SEGA_SG1000 -> _uiState.value.selectedSegaSg1000FolderUri
                    LibraryTab.SEGA_MASTER_SYSTEM -> _uiState.value.selectedSegaMasterSystemFolderUri
                    LibraryTab.SEGA_GAME_GEAR -> _uiState.value.selectedSegaGameGearFolderUri
                    LibraryTab.PC_ENGINE -> _uiState.value.selectedPceFolderUri
                    LibraryTab.PC_ENGINE_CD -> _uiState.value.selectedPceCdFolderUri
                    LibraryTab.SUPERGRAFX -> _uiState.value.selectedSgxFolderUri
                    LibraryTab.NEO_GEO_POCKET -> _uiState.value.selectedNgpFolderUri
                    LibraryTab.NEO_GEO_POCKET_COLOR -> _uiState.value.selectedNgpcFolderUri
                    LibraryTab.WONDERSWAN -> _uiState.value.selectedWsFolderUri
                    LibraryTab.WONDERSWAN_COLOR -> _uiState.value.selectedWscFolderUri
                    LibraryTab.ATARI_2600 -> _uiState.value.selectedAtari2600FolderUri
                    LibraryTab.ATARI_5200 -> _uiState.value.selectedAtari5200FolderUri
                    LibraryTab.ATARI_7800 -> _uiState.value.selectedAtari7800FolderUri
                    LibraryTab.ATARI_LYNX -> _uiState.value.selectedAtariLynxFolderUri
                    LibraryTab.CPS1 -> _uiState.value.selectedCps1FolderUri
                    LibraryTab.CPS2 -> _uiState.value.selectedCps2FolderUri
                    LibraryTab.CPS3 -> _uiState.value.selectedCps3FolderUri
                    LibraryTab.NINTENDO_64 -> _uiState.value.selectedN64FolderUri
                    LibraryTab.PLAYSTATION -> _uiState.value.selectedPsxFolderUri
                    LibraryTab.SATURN -> _uiState.value.selectedSaturnFolderUri
                    LibraryTab.DREAMCAST -> _uiState.value.selectedDreamcastFolderUri
                    LibraryTab.NINTENDO_DS -> _uiState.value.selectedNdsFolderUri
                    LibraryTab.NEO_GEO -> _uiState.value.selectedNeoGeoFolderUri
                    LibraryTab.NEO_GEO_CD -> _uiState.value.selectedNeoGeoCdFolderUri
                    LibraryTab.NAOMI -> _uiState.value.selectedNaomiFolderUri
                    LibraryTab.NAOMI_2 -> _uiState.value.selectedNaomi2FolderUri
                    LibraryTab.ATOMISWAVE -> _uiState.value.selectedAtomiswaveFolderUri
                    LibraryTab.GAMECUBE -> _uiState.value.selectedGcFolderUri
                    LibraryTab.GAMECUBE_HD -> _uiState.value.selectedGchdFolderUri
                    LibraryTab.TRIFORCE -> _uiState.value.selectedTriforceFolderUri
                    LibraryTab.WII -> _uiState.value.selectedWiiFolderUri
                    LibraryTab.NINTENDO_3DS -> _uiState.value.selectedN3dsFolderUri
                    LibraryTab.SONY_PSP -> _uiState.value.selectedPspFolderUri
                    else -> null
                }
                val targetUri = stateTargetUri?.takeIf { SystemPathResolver.isUriValidForSystem(it, systemId) }
                    ?: SystemPathResolver.getRomDirectoryUri(context, systemId)

                val systemDir = if (targetUri != null) {
                    try { BoxartManager.resolveDirectoryFromUri(targetUri) } catch (_: Exception) { null }
                } else {
                    SystemPathResolver.getRomDirectory(context, systemId, autoCreate = false)
                }

                if (targetUri == null && (systemDir == null || !systemDir.exists())) {
                    return@launch
                }

                val canReadSystemDir = systemDir != null && systemDir.exists() && systemDir.isDirectory && systemDir.canRead()
                var roms: List<RomItem> = emptyList()
                val gamelistFile = if (canReadSystemDir && systemDir != null) File(systemDir, "gamelist.xml") else null
                if (!forceRefresh && gamelistFile != null && gamelistFile.exists() && gamelistFile.canRead()) {
                    try {
                        val gameEntries = GamelistXmlParser.parse(gamelistFile)
                        val hadPoisoned = gameEntries.any { entry ->
                            val clean = entry.path.replace('\\', '/').trimStart('.').trimStart('/')
                            val fPart = if (clean.contains('/')) clean.substringBefore('/') else ""
                            fPart.isNotBlank() && BoxartManager.isGenericLauncherFileName(File(clean).name) &&
                                (BoxartManager.isSubfolderTitlePoisoned(fPart, entry.name) || BoxartManager.isGenericLauncherFileName(File(entry.image).nameWithoutExtension))
                        }
                        if (gameEntries.isNotEmpty() && !hadPoisoned) {
                            val mapped = gameEntries.map { it.toRomItem(systemDir!!, systemId) }
                            val filtered = filterAndTagSystemRoms(systemId, systemName, mapped, systemDir, targetUri, fromGamelist = true)
                            if (filtered.size == mapped.size) {
                                roms = filtered
                            }
                        }
                    } catch (_: Exception) {}
                } else if (!forceRefresh && targetUri != null) {
                    try {
                        val xmlChild = SafFastHelper.findChildByName(context, targetUri, "gamelist.xml", ignoreCase = true)
                        if (xmlChild != null && !xmlChild.isDirectory && xmlChild.sizeBytes != 0L) {
                            context.contentResolver.openInputStream(xmlChild.uri)?.use { stream ->
                                val gameEntries = GamelistXmlParser.parse(stream)
                                val hadPoisoned = gameEntries.any { entry ->
                                    val clean = entry.path.replace('\\', '/').trimStart('.').trimStart('/')
                                    val fPart = if (clean.contains('/')) clean.substringBefore('/') else ""
                                    fPart.isNotBlank() && BoxartManager.isGenericLauncherFileName(File(clean).name) &&
                                        (BoxartManager.isSubfolderTitlePoisoned(fPart, entry.name) || BoxartManager.isGenericLauncherFileName(File(entry.image).nameWithoutExtension))
                                }
                                if (gameEntries.isNotEmpty() && !hadPoisoned) {
                                    val mapped = gameEntries.map { it.toRomItemFromUri(targetUri, systemId, context) }
                                    val filtered = filterAndTagSystemRoms(systemId, systemName, mapped, systemDir, targetUri, fromGamelist = true)
                                    if (filtered.size == mapped.size) {
                                        roms = filtered
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }

                if (tab == LibraryTab.GAMECUBE_HD) {
                    roms = GameCubeHdHelper.scanGameCubeHdRoms(
                        context = context,
                        gchdTreeUri = targetUri,
                        gchdDir = systemDir,
                        existingGcRoms = _uiState.value.gcRomList,
                        gcFolderUriFallback = _uiState.value.selectedGcFolderUri,
                        gamelistEntries = roms
                    )
                } else if (roms.isEmpty()) {
                    roms = if (targetUri != null) {
                        romManager.scanFolder(targetUri, forceRefresh = forceRefresh, overrideSystemTag = systemName)
                    } else if (systemDir != null) {
                        romManager.scanFolder(Uri.fromFile(systemDir), forceRefresh = forceRefresh, overrideSystemTag = systemName)
                    } else emptyList()
                }

                roms = filterAndTagSystemRoms(systemId, systemName, roms, systemDir, targetUri)
                if (tab != LibraryTab.GAMECUBE_HD) {
                    roms = scanAdditionalSystemDirsForMergedRoms(context, systemId, systemName, targetUri, roms, forceRefresh = forceRefresh)
                }
                loadedSystems.add(tab)
                warmSystemOnDemandIfNeeded(tab, roms)
                val sysTag = when (tab) {
                    LibraryTab.NES -> "NES"
                    LibraryTab.GAME_BOY_ADVANCE -> "GBA"
                    LibraryTab.SEGA_32X -> "32X"
                    LibraryTab.SEGA_CD -> "SEGACD"
                    LibraryTab.GAME_BOY -> "GB"
                    LibraryTab.GAME_BOY_COLOR -> "GBC"
                    LibraryTab.SNES -> "SNES"
                    LibraryTab.SNES_MSU1 -> "MSU1"
                    LibraryTab.SATELLAVIEW -> "SATELLAVIEW"
                    LibraryTab.SUFAMI_TURBO -> "SUFAMI"
                    LibraryTab.SEGA_GENESIS -> "MEGADRIVE"
                    LibraryTab.MEGADRIVE_MSU -> "MEGADRIVE_MSU"
                    LibraryTab.SEGA_SG1000 -> "SG1000"
                    LibraryTab.SEGA_MASTER_SYSTEM -> "MASTERSYSTEM"
                    LibraryTab.SEGA_GAME_GEAR -> "GAMEGEAR"
                    LibraryTab.PC_ENGINE -> "PCE"
                    LibraryTab.PC_ENGINE_CD -> "PCECD"
                    LibraryTab.SUPERGRAFX -> "SUPERGRAFX"
                    LibraryTab.NEO_GEO_POCKET -> "NGP"
                    LibraryTab.NEO_GEO_POCKET_COLOR -> "NGPC"
                    LibraryTab.WONDERSWAN -> "WSWAN"
                    LibraryTab.WONDERSWAN_COLOR -> "WSWANC"
                    LibraryTab.ATARI_2600 -> "ATARI2600"
                    LibraryTab.ATARI_5200 -> "ATARI5200"
                    LibraryTab.ATARI_7800 -> "ATARI7800"
                    LibraryTab.ATARI_LYNX -> "LYNX"
                    LibraryTab.CPS1 -> "CPS1"
                    LibraryTab.CPS2 -> "CPS2"
                    LibraryTab.CPS3 -> "CPS3"
                    LibraryTab.NINTENDO_64 -> "N64"
                    LibraryTab.PLAYSTATION -> "PSX"
                    LibraryTab.SATURN -> "SATURN"
                    LibraryTab.DREAMCAST -> "DREAMCAST"
                    LibraryTab.NINTENDO_DS -> "NDS"
                    LibraryTab.NEO_GEO -> "NEOGEO"
                    LibraryTab.NEO_GEO_CD -> "NEOCD"
                    LibraryTab.NAOMI -> "NAOMI"
                    LibraryTab.NAOMI_2 -> "NAOMI2"
                    LibraryTab.ATOMISWAVE -> "ATOMISWAVE"
                    LibraryTab.GAMECUBE -> "GC"
                    LibraryTab.GAMECUBE_HD -> "GCHD"
                    LibraryTab.TRIFORCE -> "TRIFORCE"
                    LibraryTab.WII -> "WII"
                    LibraryTab.NINTENDO_3DS -> "3DS"
                    LibraryTab.SONY_PSP -> "PSP"
                    else -> systemId
                }

                val updatedCounts = _uiState.value.systemGameCounts.toMutableMap().apply {
                    put(systemId, roms.size)
                    put(sysTag, roms.size)
                    put(systemName, roms.size)
                    if (systemId == "n3ds") {
                        put("3ds", roms.size)
                    }
                }

                _uiState.update { current ->
                    val updated = when (tab) {
                        LibraryTab.NES -> current.copy(nesRomList = roms)
                        LibraryTab.GAME_BOY_ADVANCE -> current.copy(gbaRomList = roms)
                        LibraryTab.SEGA_32X -> current.copy(sega32xRomList = roms)
                        LibraryTab.SEGA_CD -> current.copy(segacdRomList = roms)
                        LibraryTab.GAME_BOY -> current.copy(gbRomList = roms)
                        LibraryTab.GAME_BOY_COLOR -> current.copy(gbcRomList = roms)
                        LibraryTab.SNES -> current.copy(snesRomList = roms)
                        LibraryTab.SNES_MSU1 -> current.copy(snesMsu1RomList = roms)
                        LibraryTab.SATELLAVIEW -> current.copy(satellaviewRomList = roms)
                        LibraryTab.SUFAMI_TURBO -> current.copy(sufamiRomList = roms)
                        LibraryTab.SEGA_GENESIS -> current.copy(segaGenesisRomList = roms)
                        LibraryTab.MEGADRIVE_MSU -> current.copy(megadriveMsuRomList = roms)
                        LibraryTab.SEGA_SG1000 -> current.copy(segaSg1000RomList = roms)
                        LibraryTab.SEGA_MASTER_SYSTEM -> current.copy(segaMasterSystemRomList = roms)
                        LibraryTab.SEGA_GAME_GEAR -> current.copy(segaGameGearRomList = roms)
                        LibraryTab.PC_ENGINE -> current.copy(pceRomList = roms)
                        LibraryTab.PC_ENGINE_CD -> current.copy(pceCdRomList = roms)
                        LibraryTab.SUPERGRAFX -> current.copy(sgxRomList = roms)
                        LibraryTab.NEO_GEO_POCKET -> current.copy(ngpRomList = roms)
                        LibraryTab.NEO_GEO_POCKET_COLOR -> current.copy(ngpcRomList = roms)
                        LibraryTab.WONDERSWAN -> current.copy(wsRomList = roms)
                        LibraryTab.WONDERSWAN_COLOR -> current.copy(wscRomList = roms)
                        LibraryTab.ATARI_2600 -> current.copy(atari2600RomList = roms)
                        LibraryTab.ATARI_5200 -> current.copy(atari5200RomList = roms)
                        LibraryTab.ATARI_7800 -> current.copy(atari7800RomList = roms)
                        LibraryTab.ATARI_LYNX -> current.copy(atariLynxRomList = roms)
                        LibraryTab.CPS1 -> current.copy(cps1RomList = roms)
                        LibraryTab.CPS2 -> current.copy(cps2RomList = roms)
                        LibraryTab.CPS3 -> current.copy(cps3RomList = roms)
                        LibraryTab.NINTENDO_64 -> current.copy(n64RomList = roms)
                        LibraryTab.PLAYSTATION -> current.copy(psxRomList = roms)
                        LibraryTab.SATURN -> current.copy(saturnRomList = roms)
                        LibraryTab.DREAMCAST -> current.copy(dreamcastRomList = roms)
                        LibraryTab.NINTENDO_DS -> current.copy(ndsRomList = roms)
                        LibraryTab.NEO_GEO -> current.copy(neoGeoRomList = roms)
                        LibraryTab.NEO_GEO_CD -> current.copy(neoGeoCdRomList = roms)
                        LibraryTab.NAOMI -> current.copy(naomiRomList = roms)
                        LibraryTab.NAOMI_2 -> current.copy(naomi2RomList = roms)
                        LibraryTab.ATOMISWAVE -> current.copy(atomiswaveRomList = roms)
                        LibraryTab.GAMECUBE -> current.copy(gcRomList = roms)
                        LibraryTab.GAMECUBE_HD -> current.copy(gchdRomList = roms)
                        LibraryTab.TRIFORCE -> current.copy(triforceRomList = roms)
                        LibraryTab.WII -> current.copy(wiiRomList = roms)
                        LibraryTab.NINTENDO_3DS -> current.copy(n3dsRomList = roms)
                        LibraryTab.SONY_PSP -> current.copy(pspRomList = roms)
                        else -> current
                    }
                    val withCounts = if (!current.isAppInitializing) updated.copy(systemGameCounts = updatedCounts) else updated
                    if (withCounts.selectedLibraryTab == tab) {
                        withCounts.copy(romList = roms)
                    } else {
                        withCounts
                    }
                }
                updateActiveSystems()
                if (!_uiState.value.isAppInitializing) {
                    preferences.saveSystemGameCounts(updatedCounts)
                }

                if ((_uiState.value.showBezel || _uiState.value.downloadBezelOnLaunch) && sysTag.isNotBlank() && roms.isNotEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        if (!BoxartManager.hasDedicatedSystemBezelFile(context, sysTag)) {
                            val ok = BoxartManager.downloadSystemBezel(context, sysTag)
                            if (ok) notifyBoxartsChanged()
                        }
                    }
                }
                if (roms.isNotEmpty()) {
                    scrapeBoxartsInBackground(roms, systemId)
                }
            } catch (e: Exception) {
                TelemetryLogger.logError("STORAGE", "Error loading ROMs for $tab", e)
            } finally {
                _uiState.update { it.copy(isLoadingSystemRoms = false, loadingSystemTab = null) }
            }
        }
    }

    fun setInSystemDetailView(inDetail: Boolean) {
        _uiState.update { it.copy(isInSystemDetailView = inDetail) }
        if (inDetail) {
            val tab = _uiState.value.selectedLibraryTab
            loadSystemRomsLazy(tab)
            viewModelScope.launch(Dispatchers.IO) {
                val currentList = _uiState.value.romList
                if (currentList.isNotEmpty()) {
                    BoxartManager.preloadMediaCacheForRoms(getApplication(), currentList)
                }
            }
        }
    }

    fun onSelectLibraryTab(tab: LibraryTab) {
        _uiState.update {
            val list = when (tab) {
                LibraryTab.NES -> it.nesRomList
                LibraryTab.GAME_BOY_ADVANCE -> it.gbaRomList
                LibraryTab.SEGA_32X -> it.sega32xRomList
                LibraryTab.SEGA_CD -> it.segacdRomList
                LibraryTab.RECENTS -> it.recentRomsList
                LibraryTab.GAME_BOY -> it.gbRomList
                LibraryTab.GAME_BOY_COLOR -> it.gbcRomList
                LibraryTab.SNES -> it.snesRomList
                LibraryTab.SNES_MSU1 -> it.snesMsu1RomList
                LibraryTab.SATELLAVIEW -> it.satellaviewRomList
                LibraryTab.SUFAMI_TURBO -> it.sufamiRomList
                LibraryTab.SEGA_GENESIS -> it.segaGenesisRomList
                LibraryTab.MEGADRIVE_MSU -> it.megadriveMsuRomList
                LibraryTab.SEGA_SG1000 -> it.segaSg1000RomList
                LibraryTab.SEGA_MASTER_SYSTEM -> it.segaMasterSystemRomList
                LibraryTab.SEGA_GAME_GEAR -> it.segaGameGearRomList
                LibraryTab.PC_ENGINE -> it.pceRomList
                LibraryTab.PC_ENGINE_CD -> it.pceCdRomList
                LibraryTab.SUPERGRAFX -> it.sgxRomList
                LibraryTab.NEO_GEO_POCKET -> it.ngpRomList
                LibraryTab.NEO_GEO_POCKET_COLOR -> it.ngpcRomList
                LibraryTab.WONDERSWAN -> it.wsRomList
                LibraryTab.WONDERSWAN_COLOR -> it.wscRomList
                LibraryTab.ATARI_2600 -> it.atari2600RomList
                LibraryTab.ATARI_5200 -> it.atari5200RomList
                LibraryTab.ATARI_7800 -> it.atari7800RomList
                LibraryTab.ATARI_LYNX -> it.atariLynxRomList
                LibraryTab.CPS1 -> it.cps1RomList
                LibraryTab.CPS2 -> it.cps2RomList
                LibraryTab.CPS3 -> it.cps3RomList
                LibraryTab.NINTENDO_64 -> it.n64RomList
                LibraryTab.PLAYSTATION -> it.psxRomList
                LibraryTab.SATURN -> it.saturnRomList
                LibraryTab.DREAMCAST -> it.dreamcastRomList
                LibraryTab.NINTENDO_DS -> it.ndsRomList
                LibraryTab.NEO_GEO -> it.neoGeoRomList
                LibraryTab.NEO_GEO_CD -> it.neoGeoCdRomList
                LibraryTab.NAOMI -> it.naomiRomList
                LibraryTab.NAOMI_2 -> it.naomi2RomList
                LibraryTab.ATOMISWAVE -> it.atomiswaveRomList
                LibraryTab.GAMECUBE -> it.gcRomList
                LibraryTab.GAMECUBE_HD -> it.gchdRomList
                LibraryTab.TRIFORCE -> it.triforceRomList
                LibraryTab.WII -> it.wiiRomList
                LibraryTab.NINTENDO_3DS -> it.n3dsRomList
                LibraryTab.SONY_PSP -> it.pspRomList
                LibraryTab.FAVORITES -> collectFavoriteRoms(it, it.favoriteRoms)
            }
            if (!it.isGameLoaded) {
                val sysTag = when (tab) {
                    LibraryTab.NES -> "nes"
                    LibraryTab.GAME_BOY_ADVANCE -> "gba"
                    LibraryTab.SEGA_32X -> "sega32x"
                    LibraryTab.SEGA_CD -> "segacd"
                    LibraryTab.RECENTS -> "REC"
                    LibraryTab.GAME_BOY -> "gb"
                    LibraryTab.GAME_BOY_COLOR -> "gbc"
                    LibraryTab.SNES -> "snes"
                    LibraryTab.SNES_MSU1 -> "snes_msu1"
                    LibraryTab.SATELLAVIEW -> "satellaview"
                    LibraryTab.SUFAMI_TURBO -> "sufami"
                    LibraryTab.SEGA_GENESIS -> "megadrive"
                    LibraryTab.MEGADRIVE_MSU -> "megadrive_msu"
                    LibraryTab.SEGA_SG1000 -> "sg1000"
                    LibraryTab.SEGA_MASTER_SYSTEM -> "mastersystem"
                    LibraryTab.SEGA_GAME_GEAR -> "gamegear"
                    LibraryTab.PC_ENGINE -> "pce"
                    LibraryTab.PC_ENGINE_CD -> "pcenginecd"
                    LibraryTab.SUPERGRAFX -> "sgx"
                    LibraryTab.NEO_GEO_POCKET -> "ngp"
                    LibraryTab.NEO_GEO_POCKET_COLOR -> "ngpc"
                    LibraryTab.WONDERSWAN -> "ws"
                    LibraryTab.WONDERSWAN_COLOR -> "wsc"
                    LibraryTab.ATARI_2600 -> "atari2600"
                    LibraryTab.ATARI_5200 -> "atari5200"
                    LibraryTab.ATARI_7800 -> "atari7800"
                    LibraryTab.ATARI_LYNX -> "lynx"
                    LibraryTab.CPS1 -> "cps1"
                    LibraryTab.CPS2 -> "cps2"
                    LibraryTab.CPS3 -> "cps3"
                    LibraryTab.NINTENDO_64 -> "n64"
                    LibraryTab.PLAYSTATION -> "psx"
                    LibraryTab.SATURN -> "saturn"
                    LibraryTab.DREAMCAST -> "dreamcast"
                    LibraryTab.NINTENDO_DS -> "nds"
                    LibraryTab.NEO_GEO -> "neogeo"
                    LibraryTab.NEO_GEO_CD -> "neogeocd"
                    LibraryTab.NAOMI -> "naomi"
                    LibraryTab.NAOMI_2 -> "naomi2"
                    LibraryTab.ATOMISWAVE -> "atomiswave"
                    LibraryTab.GAMECUBE -> "gc"
                    LibraryTab.GAMECUBE_HD -> "gchd"
                    LibraryTab.TRIFORCE -> "triforce"
                    LibraryTab.WII -> "wii"
                    LibraryTab.NINTENDO_3DS -> "n3ds"
                    LibraryTab.SONY_PSP -> "psp"
                    LibraryTab.FAVORITES -> it.systemTag
                }
                it.copy(
                    selectedLibraryTab = tab,
                    romList = list,
                    systemTag = sysTag
                )
            } else {
                it.copy(selectedLibraryTab = tab, romList = list)
            }
        }

        // Only load ROM files if currently inside the system game list view
        if (_uiState.value.isInSystemDetailView) {
            loadSystemRomsLazy(tab)
            viewModelScope.launch(Dispatchers.IO) {
                val currentList = _uiState.value.romList
                if (currentList.isNotEmpty()) {
                    BoxartManager.preloadMediaCacheForRoms(getApplication(), currentList)
                }
            }
        }
    }

    fun toggleFavorite(rom: RomItem) {
        val currentFavs = _uiState.value.favoriteRoms
        val isNowFav = !rom.isFavorite(currentFavs)
        val key = rom.toFavoriteKey()
        val sys = rom.systemTag.lowercase().trim()
        val altColonKey = if (sys.isNotBlank()) "$sys:${rom.fileName}" else key

        val newFavs = if (isNowFav) {
            // Remove legacy bare fileName if present so other systems don't inherit it, and add scoped key
            (currentFavs - rom.fileName) + key
        } else {
            // Remove scoped keys and legacy bare fileName
            currentFavs - key - altColonKey - rom.fileName
        }
        
        _uiState.update {
            val updated = it.copy(favoriteRoms = newFavs)
            val updatedRomList = when (it.selectedLibraryTab) {
                LibraryTab.NES -> it.nesRomList
                LibraryTab.GAME_BOY_ADVANCE -> it.gbaRomList
                LibraryTab.RECENTS -> it.recentRomsList
                LibraryTab.SEGA_32X -> it.sega32xRomList
                LibraryTab.SEGA_CD -> it.segacdRomList
                LibraryTab.GAME_BOY -> it.gbRomList
                LibraryTab.GAME_BOY_COLOR -> it.gbcRomList
                LibraryTab.SNES -> it.snesRomList
                LibraryTab.SNES_MSU1 -> it.snesMsu1RomList
                LibraryTab.SATELLAVIEW -> it.satellaviewRomList
                LibraryTab.SUFAMI_TURBO -> it.sufamiRomList
                LibraryTab.SEGA_GENESIS -> it.segaGenesisRomList
                LibraryTab.MEGADRIVE_MSU -> it.megadriveMsuRomList
                LibraryTab.SEGA_SG1000 -> it.segaSg1000RomList
                LibraryTab.SEGA_MASTER_SYSTEM -> it.segaMasterSystemRomList
                LibraryTab.SEGA_GAME_GEAR -> it.segaGameGearRomList
                LibraryTab.PC_ENGINE -> it.pceRomList
                LibraryTab.PC_ENGINE_CD -> it.pceCdRomList
                LibraryTab.SUPERGRAFX -> it.sgxRomList
                LibraryTab.NEO_GEO_POCKET -> it.ngpRomList
                LibraryTab.NEO_GEO_POCKET_COLOR -> it.ngpcRomList
                LibraryTab.WONDERSWAN -> it.wsRomList
                LibraryTab.WONDERSWAN_COLOR -> it.wscRomList
                LibraryTab.ATARI_2600 -> it.atari2600RomList
                LibraryTab.ATARI_5200 -> it.atari5200RomList
                LibraryTab.ATARI_7800 -> it.atari7800RomList
                LibraryTab.ATARI_LYNX -> it.atariLynxRomList
                LibraryTab.CPS1 -> it.cps1RomList
                LibraryTab.CPS2 -> it.cps2RomList
                LibraryTab.CPS3 -> it.cps3RomList
                LibraryTab.NINTENDO_64 -> it.n64RomList
                LibraryTab.PLAYSTATION -> it.psxRomList
                LibraryTab.DREAMCAST -> it.dreamcastRomList
                LibraryTab.SATURN -> it.saturnRomList
                LibraryTab.NINTENDO_DS -> it.ndsRomList
                LibraryTab.NEO_GEO -> it.neoGeoRomList
                LibraryTab.NEO_GEO_CD -> it.neoGeoCdRomList
                LibraryTab.NAOMI -> it.naomiRomList
                LibraryTab.NAOMI_2 -> it.naomi2RomList
                LibraryTab.ATOMISWAVE -> it.atomiswaveRomList
                LibraryTab.GAMECUBE -> it.gcRomList
                LibraryTab.GAMECUBE_HD -> it.gchdRomList
                LibraryTab.TRIFORCE -> it.triforceRomList
                LibraryTab.WII -> it.wiiRomList
                LibraryTab.NINTENDO_3DS -> it.n3dsRomList
                LibraryTab.SONY_PSP -> it.pspRomList
                LibraryTab.FAVORITES -> collectFavoriteRoms(it, newFavs)
            }
            updated.copy(romList = updatedRomList)
        }

        viewModelScope.launch(Dispatchers.IO) {
            preferences.setFavoriteRoms(newFavs)
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            UserConfigManager.exportFavorites(getApplication(), userFolderStr, newFavs)
        }
        TelemetryLogger.log("FAVORITES", "Toggled favorite for $key (${rom.fileName}): $isNowFav (auto-saved to user config)")
    }

    private fun collectFavoriteRoms(state: EmulatorState, favSet: Set<String>): List<RomItem> {
        if (favSet.isEmpty()) return emptyList()
        val result = ArrayList<RomItem>(favSet.size)
        val seen = HashSet<String>(favSet.size * 2)
        val allLists = listOf(
            state.nesRomList, state.gbaRomList, state.sega32xRomList, state.segacdRomList,
            state.gbRomList, state.gbcRomList, state.snesRomList, state.snesMsu1RomList,
            state.satellaviewRomList, state.sufamiRomList, state.segaGenesisRomList, state.megadriveMsuRomList,
            state.segaSg1000RomList, state.segaMasterSystemRomList, state.segaGameGearRomList, state.pceRomList,
            state.pceCdRomList, state.sgxRomList, state.ngpRomList, state.ngpcRomList,
            state.wsRomList, state.wscRomList, state.atari2600RomList, state.atari5200RomList,
            state.atari7800RomList, state.atariLynxRomList, state.cps1RomList, state.cps2RomList,
            state.cps3RomList, state.n64RomList, state.psxRomList, state.saturnRomList,
            state.dreamcastRomList, state.ndsRomList, state.neoGeoRomList, state.neoGeoCdRomList,
            state.naomiRomList, state.naomi2RomList, state.atomiswaveRomList, state.gcRomList,
            state.gchdRomList, state.triforceRomList, state.wiiRomList, state.n3dsRomList, state.pspRomList
        )
        for (roms in allLists) {
            for (r in roms) {
                if (r.isFavorite(favSet)) {
                    val key = "${r.systemTag.lowercase()}/${r.fileName}"
                    if (seen.add(key)) {
                        result.add(r)
                    }
                }
            }
        }
        return result
    }

    fun triggerFullStartupScan(forceRefreshStorage: Boolean = false) {
        startupPreloadJob?.cancel()
        startupPreloadJob = viewModelScope.launch(Dispatchers.IO) {
            val savedSettings = preferences.settingsFlow.first()
            val preloadLibraries = savedSettings.preloadLibrariesOnStartup
            if (forceRefreshStorage) {
                loadedSystems.clear()
                warmedSystems.clear()
            }
            _uiState.update {
                it.copy(
                    isAppInitializing = true,
                    startupFlags = it.startupFlags.copy(
                        isStartupPhase1Complete = false,
                        startupPhase = 1,
                        continuePreloadInBackground = preloadLibraries,
                        isBackgroundLibraryPreloadActive = false,
                        isStartupPreloadStoppedOnDemand = false
                    ),
                    startupProgress = 0.0f,
                    startupStatusMessage = if (forceRefreshStorage) "Fase 1/2: Buscando cambios..." else "Fase 1/2: Cargando gamelists...",
                    startupCurrentSystem = "",
                    startupSystemIndex = 0,
                    startupSystemTotal = 0,
                    startupDetailsMessage = "Leyendo archivos gamelist.xml..."
                )
            }
            val context = getApplication<Application>()
            SystemPathResolver.invalidateSubfolderCache()

            var rootPath = savedSettings.romsRootPath
            val secondaryRootPath = savedSettings.secondaryRomsRootPath
            SystemPathResolver.setRomsRootPath(rootPath)
            SystemPathResolver.setSecondaryRomsRootPath(secondaryRootPath)
            SystemPathResolver.setExplicitCustomSystemUris(savedSettings.customSystemFolderUris)
            if (!rootPath.isNullOrBlank()) {
                val configuredPhys = try { BoxartManager.resolveDirectoryFromUri(Uri.parse(rootPath)) } catch (_: Exception) { null }
                if (configuredPhys != null && !configuredPhys.exists()) {
                    val effectiveRoot = SystemPathResolver.getEffectiveRomsRootDirectory()
                    if (effectiveRoot != null && effectiveRoot.exists()) {
                        rootPath = Uri.fromFile(effectiveRoot).toString()
                        SystemPathResolver.setRomsRootPath(rootPath)
                        SystemPathResolver.setExplicitCustomSystemUris(savedSettings.customSystemFolderUris)
                        preferences.setRomsRootPath(rootPath)
                        clearPerSystemFolderOverrides()
                        _uiState.update { it.copy(selectedRomsRootPathUri = Uri.fromFile(effectiveRoot)) }
                    }
                }
            }
            val hasRoot = !rootPath.isNullOrBlank() || !secondaryRootPath.isNullOrBlank() || SystemPathResolver.getEffectiveRomsRootDirectory() != null
            fun resolveScanUri(savedUriStr: String?, sysId: String): Uri? {
                val normId = SystemPathResolver.normalizeSystemId(sysId)
                val explicitCustom = (savedSettings.customSystemFolderUris[normId] ?: savedSettings.customSystemFolderUris[sysId])
                    ?.takeIf { it.isNotBlank() }?.let { try { Uri.parse(it) } catch (_: Exception) { null } }
                if (explicitCustom != null && SystemPathResolver.isUriValidForSystem(explicitCustom, sysId, isExplicitUserOverride = true)) {
                    return explicitCustom
                }
                val savedUri = savedUriStr?.takeIf { it.isNotBlank() }
                    ?.let { try { Uri.parse(it) } catch (_: Exception) { null } }
                    ?.takeIf { SystemPathResolver.isUriValidForSystem(it, sysId) }
                return savedUri ?: if (hasRoot) SystemPathResolver.getRomDirectoryUri(getApplication(), sysId) else null
            }

            val gbFolderUri = resolveScanUri(savedSettings.lastGbFolderUri ?: savedSettings.lastFolderUri, "gb")
            val gbcFolderUri = resolveScanUri(savedSettings.lastGbcFolderUri, "gbc")
            val snesFolderUri = resolveScanUri(savedSettings.lastSnesFolderUri, "snes")
            val snesMsu1FolderUri = resolveScanUri(savedSettings.lastSnesMsu1FolderUri, "snes_msu1")
            val satellaviewFolderUri = resolveScanUri(savedSettings.lastSatellaviewFolderUri, "satellaview")
            val sufamiFolderUri = resolveScanUri(savedSettings.lastSufamiFolderUri, "sufami")
            val genesisFolderUri = resolveScanUri(savedSettings.lastSegaGenesisFolderUri, "genesis")
            val megadriveMsuFolderUri = resolveScanUri(savedSettings.lastMegadriveMsuFolderUri, "megadrive_msu")
            val sg1000FolderUri = resolveScanUri(savedSettings.lastSegaSg1000FolderUri, "sg1000")
            val smsFolderUri = resolveScanUri(savedSettings.lastSegaMasterSystemFolderUri, "sms")
            val ggFolderUri = resolveScanUri(savedSettings.lastSegaGameGearFolderUri, "gamegear")
            val sega32xFolderUri = resolveScanUri(savedSettings.last32xFolderUri, "sega32x")
            val segacdFolderUri = resolveScanUri(savedSettings.lastSegacdFolderUri, "segacd")
            val nesFolderUri = resolveScanUri(savedSettings.lastNesFolderUri, "nes")
            val gbaFolderUri = resolveScanUri(savedSettings.lastGbaFolderUri, "gba")
            val pceFolderUri = resolveScanUri(savedSettings.lastPceFolderUri, "pce")
            val pceCdFolderUri = resolveScanUri(savedSettings.lastPceCdFolderUri, "pcenginecd")
            val sgxFolderUri = resolveScanUri(savedSettings.lastSgxFolderUri, "supergrafx")
            val ngpFolderUri = resolveScanUri(savedSettings.lastNgpFolderUri, "ngp")
            val ngpcFolderUri = resolveScanUri(savedSettings.lastNgpcFolderUri, "ngpc")
            val wsFolderUri = resolveScanUri(savedSettings.lastWsFolderUri, "wonderswan")
            val wscFolderUri = resolveScanUri(savedSettings.lastWscFolderUri, "wonderswancolor")
            val atari2600FolderUri = resolveScanUri(savedSettings.lastAtari2600FolderUri, "atari2600")
            val atari5200FolderUri = resolveScanUri(savedSettings.lastAtari5200FolderUri, "atari5200")
            val atari7800FolderUri = resolveScanUri(savedSettings.lastAtari7800FolderUri, "atari7800")
            val atariLynxFolderUri = resolveScanUri(savedSettings.lastAtariLynxFolderUri, "lynx")
            val cps1FolderUri = resolveScanUri(null, "cps1")
            val cps2FolderUri = resolveScanUri(null, "cps2")
            val cps3FolderUri = resolveScanUri(null, "cps3")
            val n64FolderUri = resolveScanUri(savedSettings.lastN64FolderUri, "n64")
            val psxFolderUri = resolveScanUri(savedSettings.lastPsxFolderUri, "psx")
            val saturnFolderUri = resolveScanUri(savedSettings.lastSaturnFolderUri, "saturn")
            val dreamcastFolderUri = resolveScanUri(savedSettings.lastDreamcastFolderUri, "dreamcast")
            val ndsFolderUri = resolveScanUri(savedSettings.lastNdsFolderUri, "nds")
            val neoGeoFolderUri = resolveScanUri(savedSettings.lastNeoGeoFolderUri, "neogeo")
            val neoGeoCdFolderUri = resolveScanUri(savedSettings.lastNeoGeoCdFolderUri, "neogeocd")
            val naomiFolderUri = resolveScanUri(savedSettings.lastNaomiFolderUri, "naomi")
            val naomi2FolderUri = resolveScanUri(savedSettings.lastNaomi2FolderUri, "naomi2")
            val atomiswaveFolderUri = resolveScanUri(savedSettings.lastAtomiswaveFolderUri, "atomiswave")
            val gcFolderUri = resolveScanUri(savedSettings.lastGcFolderUri, "gc")
            val gchdFolderUri = resolveScanUri(savedSettings.lastGchdFolderUri, "gchd")
            val triforceFolderUri = resolveScanUri(savedSettings.lastTriforceFolderUri, "triforce")
            val wiiFolderUri = resolveScanUri(savedSettings.lastWiiFolderUri, "wii")
            val n3dsFolderUri = resolveScanUri(savedSettings.lastN3dsFolderUri, "n3ds")
            val pspFolderUri = resolveScanUri(savedSettings.lastPspFolderUri, "psp")

            data class SystemScanTarget(
                val name: String,
                val systemId: String,
                val uri: Uri?,
                val updater: (List<RomItem>, EmulatorState) -> EmulatorState
            )

            val scanTargets = listOf(
                SystemScanTarget("Super Nintendo", "snes", snesFolderUri) { r, s -> s.copy(snesRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SNES) r else s.romList) },
                SystemScanTarget("SNES MSU-1", "snes_msu1", snesMsu1FolderUri) { r, s -> s.copy(snesMsu1RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SNES_MSU1) r else s.romList) },
                SystemScanTarget("Nintendo Satellaview", "satellaview", satellaviewFolderUri) { r, s -> s.copy(satellaviewRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SATELLAVIEW) r else s.romList) },
                SystemScanTarget("Sufami Turbo", "sufami", sufamiFolderUri) { r, s -> s.copy(sufamiRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SUFAMI_TURBO) r else s.romList) },
                SystemScanTarget("Game Boy Advance", "gba", gbaFolderUri) { r, s -> s.copy(gbaRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.GAME_BOY_ADVANCE) r else s.romList) },
                SystemScanTarget("Game Boy", "gb", gbFolderUri) { r, s -> s.copy(gbRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.GAME_BOY) r else s.romList) },
                SystemScanTarget("Game Boy Color", "gbc", gbcFolderUri) { r, s -> s.copy(gbcRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.GAME_BOY_COLOR) r else s.romList) },
                SystemScanTarget("NES", "nes", nesFolderUri) { r, s -> s.copy(nesRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NES) r else s.romList) },
                SystemScanTarget("Sega Genesis", "genesis", genesisFolderUri) { r, s -> s.copy(segaGenesisRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SEGA_GENESIS) r else s.romList) },
                SystemScanTarget("Mega Drive MSU", "megadrive_msu", megadriveMsuFolderUri) { r, s -> s.copy(megadriveMsuRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.MEGADRIVE_MSU) r else s.romList) },
                SystemScanTarget("Sega SG-1000", "sg1000", sg1000FolderUri) { r, s -> s.copy(segaSg1000RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SEGA_SG1000) r else s.romList) },
                SystemScanTarget("Sega 32X", "sega32x", sega32xFolderUri) { r, s -> s.copy(sega32xRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SEGA_32X) r else s.romList) },
                SystemScanTarget("Sega CD", "segacd", segacdFolderUri) { r, s -> s.copy(segacdRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SEGA_CD) r else s.romList) },
                SystemScanTarget("Sega Master System", "sms", smsFolderUri) { r, s -> s.copy(segaMasterSystemRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SEGA_MASTER_SYSTEM) r else s.romList) },
                SystemScanTarget("Sega Game Gear", "gamegear", ggFolderUri) { r, s -> s.copy(segaGameGearRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SEGA_GAME_GEAR) r else s.romList) },
                SystemScanTarget("PC Engine", "pce", pceFolderUri) { r, s -> s.copy(pceRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.PC_ENGINE) r else s.romList) },
                SystemScanTarget("PC Engine CD", "pcenginecd", pceCdFolderUri) { r, s -> s.copy(pceCdRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.PC_ENGINE_CD) r else s.romList) },
                SystemScanTarget("SuperGrafx", "supergrafx", sgxFolderUri) { r, s -> s.copy(sgxRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SUPERGRAFX) r else s.romList) },
                SystemScanTarget("Neo Geo Pocket", "ngp", ngpFolderUri) { r, s -> s.copy(ngpRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET) r else s.romList) },
                SystemScanTarget("Neo Geo Pocket Color", "ngpc", ngpcFolderUri) { r, s -> s.copy(ngpcRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET_COLOR) r else s.romList) },
                SystemScanTarget("WonderSwan", "wonderswan", wsFolderUri) { r, s -> s.copy(wsRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.WONDERSWAN) r else s.romList) },
                SystemScanTarget("WonderSwan Color", "wonderswancolor", wscFolderUri) { r, s -> s.copy(wscRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.WONDERSWAN_COLOR) r else s.romList) },
                SystemScanTarget("Atari 2600", "atari2600", atari2600FolderUri) { r, s -> s.copy(atari2600RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.ATARI_2600) r else s.romList) },
                SystemScanTarget("Atari 5200", "atari5200", atari5200FolderUri) { r, s -> s.copy(atari5200RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.ATARI_5200) r else s.romList) },
                SystemScanTarget("Atari 7800", "atari7800", atari7800FolderUri) { r, s -> s.copy(atari7800RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.ATARI_7800) r else s.romList) },
                SystemScanTarget("Atari Lynx", "lynx", atariLynxFolderUri) { r, s -> s.copy(atariLynxRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.ATARI_LYNX) r else s.romList) },
                SystemScanTarget("Capcom CPS1", "cps1", cps1FolderUri) { r, s -> s.copy(cps1RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.CPS1) r else s.romList) },
                SystemScanTarget("Capcom CPS2", "cps2", cps2FolderUri) { r, s -> s.copy(cps2RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.CPS2) r else s.romList) },
                SystemScanTarget("Capcom CPS3", "cps3", cps3FolderUri) { r, s -> s.copy(cps3RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.CPS3) r else s.romList) },
                SystemScanTarget("Nintendo 64", "n64", n64FolderUri) { r, s -> s.copy(n64RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NINTENDO_64) r else s.romList) },
                SystemScanTarget("Sony PlayStation", "psx", psxFolderUri) { r, s -> s.copy(psxRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.PLAYSTATION) r else s.romList) },
                SystemScanTarget("Sega Saturn", "saturn", saturnFolderUri) { r, s -> s.copy(saturnRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SATURN) r else s.romList) },
                SystemScanTarget("Sega Dreamcast", "dreamcast", dreamcastFolderUri) { r, s -> s.copy(dreamcastRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.DREAMCAST) r else s.romList) },
                SystemScanTarget("Nintendo DS", "nds", ndsFolderUri) { r, s -> s.copy(ndsRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NINTENDO_DS) r else s.romList) },
                SystemScanTarget("SNK Neo Geo", "neogeo", neoGeoFolderUri) { r, s -> s.copy(neoGeoRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NEO_GEO) r else s.romList) },
                SystemScanTarget("SNK Neo Geo CD", "neogeocd", neoGeoCdFolderUri) { r, s -> s.copy(neoGeoCdRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NEO_GEO_CD) r else s.romList) },
                SystemScanTarget("Sega NAOMI", "naomi", naomiFolderUri) { r, s -> s.copy(naomiRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NAOMI) r else s.romList) },
                SystemScanTarget("Sega NAOMI 2", "naomi2", naomi2FolderUri) { r, s -> s.copy(naomi2RomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NAOMI_2) r else s.romList) },
                SystemScanTarget("Sammy Atomiswave", "atomiswave", atomiswaveFolderUri) { r, s -> s.copy(atomiswaveRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.ATOMISWAVE) r else s.romList) },
                SystemScanTarget("Nintendo GameCube", "gc", gcFolderUri) { r, s -> s.copy(gcRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.GAMECUBE) r else s.romList) },
                SystemScanTarget("Nintendo GameCube HD", "gchd", gchdFolderUri) { r, s -> s.copy(gchdRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.GAMECUBE_HD) r else s.romList) },
                SystemScanTarget("Sega Triforce", "triforce", triforceFolderUri) { r, s -> s.copy(triforceRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.TRIFORCE) r else s.romList) },
                SystemScanTarget("Nintendo Wii", "wii", wiiFolderUri) { r, s -> s.copy(wiiRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.WII) r else s.romList) },
                SystemScanTarget("Nintendo 3DS", "n3ds", n3dsFolderUri) { r, s -> s.copy(n3dsRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.NINTENDO_3DS) r else s.romList) },
                SystemScanTarget("Sony PSP", "psp", pspFolderUri) { r, s -> s.copy(pspRomList = r, romList = if (s.selectedLibraryTab == LibraryTab.SONY_PSP) r else s.romList) }
            )

            fun mapSystemIdToTab(systemId: String): LibraryTab? = when (systemId) {
                "nes" -> LibraryTab.NES
                "gba" -> LibraryTab.GAME_BOY_ADVANCE
                "sega32x" -> LibraryTab.SEGA_32X
                "segacd", "sega_cd", "megacd", "mega_cd", "scd" -> LibraryTab.SEGA_CD
                "gb" -> LibraryTab.GAME_BOY
                "gbc" -> LibraryTab.GAME_BOY_COLOR
                "snes" -> LibraryTab.SNES
                "snes_msu1" -> LibraryTab.SNES_MSU1
                "satellaview", "bsx", "bs-x" -> LibraryTab.SATELLAVIEW
                "sufami", "sufamiturbo", "sufami_turbo" -> LibraryTab.SUFAMI_TURBO
                "megadrive_msu", "md_msu", "msumd", "msu-md" -> LibraryTab.MEGADRIVE_MSU
                "genesis" -> LibraryTab.SEGA_GENESIS
                "sg1000", "sega_sg1000", "sega-sg1000" -> LibraryTab.SEGA_SG1000
                "sms" -> LibraryTab.SEGA_MASTER_SYSTEM
                "gamegear" -> LibraryTab.SEGA_GAME_GEAR
                "pce" -> LibraryTab.PC_ENGINE
                "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd" -> LibraryTab.PC_ENGINE_CD
                "supergrafx" -> LibraryTab.SUPERGRAFX
                "ngp" -> LibraryTab.NEO_GEO_POCKET
                "ngpc" -> LibraryTab.NEO_GEO_POCKET_COLOR
                "wonderswan" -> LibraryTab.WONDERSWAN
                "wonderswancolor" -> LibraryTab.WONDERSWAN_COLOR
                "atari2600", "a2600" -> LibraryTab.ATARI_2600
                "atari5200", "a5200" -> LibraryTab.ATARI_5200
                "atari7800", "a7800" -> LibraryTab.ATARI_7800
                "lynx", "atarilynx" -> LibraryTab.ATARI_LYNX
                "cps1" -> LibraryTab.CPS1
                "cps2" -> LibraryTab.CPS2
                "cps3" -> LibraryTab.CPS3
                "n64", "nintendo64" -> LibraryTab.NINTENDO_64
                "psx", "playstation", "ps1" -> LibraryTab.PLAYSTATION
                "saturn", "sega_saturn", "segasaturn", "ss" -> LibraryTab.SATURN
                "dreamcast", "dc", "sega_dreamcast" -> LibraryTab.DREAMCAST
                "nds", "ds", "nintendods", "nintendo_ds" -> LibraryTab.NINTENDO_DS
                "neogeo", "neo_geo", "ng", "neogeoaes", "neogeomvs" -> LibraryTab.NEO_GEO
                "neogeocd", "neo_geo_cd", "neocd", "ngcd" -> LibraryTab.NEO_GEO_CD
                "naomi", "seganaomi", "sega_naomi" -> LibraryTab.NAOMI
                "naomi2", "seganaomi2", "sega_naomi2", "naomi_2" -> LibraryTab.NAOMI_2
                "atomiswave", "awave", "sammy_atomiswave" -> LibraryTab.ATOMISWAVE
                "gc", "gamecube", "ngc" -> LibraryTab.GAMECUBE
                "gchd", "gamecubehd", "gamecube_hd" -> LibraryTab.GAMECUBE_HD
                "triforce", "sega_triforce", "segatriforce" -> LibraryTab.TRIFORCE
                "wii", "nintendowii" -> LibraryTab.WII
                "n3ds", "3ds", "nintendo3ds", "nintendo_3ds" -> LibraryTab.NINTENDO_3DS
                "psp", "sony_psp", "sony psp", "playstationportable" -> LibraryTab.SONY_PSP
                else -> null
            }

            fun recordCounts(scanCountsMap: MutableMap<String, Int>, target: SystemScanTarget, romCount: Int): Map<String, Int> {
                return synchronized(scanCountsMap) {
                    val preserveRescuedMdMsu = target.systemId == "megadrive_msu" &&
                        romCount == 0 && target.uri == null && (scanCountsMap["megadrive_msu"] ?: 0) > 0
                    if (!preserveRescuedMdMsu) {
                        scanCountsMap[target.systemId] = romCount
                        scanCountsMap[target.name] = romCount
                        if (target.systemId == "n3ds") {
                            scanCountsMap["3ds"] = romCount
                            scanCountsMap["3DS"] = romCount
                        } else if (target.systemId == "megadrive_msu") {
                            scanCountsMap["MEGADRIVE_MSU"] = romCount
                            scanCountsMap["MD_MSU"] = romCount
                            scanCountsMap["megadrive_msu"] = romCount
                            scanCountsMap["Mega Drive MSU"] = romCount
                        } else if (target.systemId == "satellaview") {
                            scanCountsMap["SATELLAVIEW"] = romCount
                            scanCountsMap["satellaview"] = romCount
                            scanCountsMap["BS-X"] = romCount
                            scanCountsMap["Nintendo Satellaview"] = romCount
                        } else if (target.systemId == "sufami") {
                            scanCountsMap["SUFAMI"] = romCount
                            scanCountsMap["sufami"] = romCount
                            scanCountsMap["Sufami Turbo"] = romCount
                        } else if (target.systemId == "pcenginecd") {
                            scanCountsMap["PCECD"] = romCount
                            scanCountsMap["pcenginecd"] = romCount
                            scanCountsMap["pcecd"] = romCount
                            scanCountsMap["PC Engine CD"] = romCount
                        }
                    }
                    scanCountsMap.toMap()
                }
            }

            data class Phase1Result(
                val target: SystemScanTarget,
                val targetUri: Uri?,
                val systemDir: File?,
                val canReadSystemDir: Boolean,
                val roms: List<RomItem>,
                val isLoadedFromGamelist: Boolean
            )

            val totalActive = scanTargets.size
            val scanCountsMap = _uiState.value.systemGameCounts.toMutableMap()
            val phase1Count = java.util.concurrent.atomic.AtomicInteger(0)
            val totalFoundAtomic = java.util.concurrent.atomic.AtomicInteger(0)
            val semaphore = Semaphore(8)

            for (target in scanTargets) {
                val targetUri = target.uri ?: SystemPathResolver.getRomDirectoryUri(context, target.systemId)
                BoxartManager.registerConfiguredFolderUri(target.systemId, targetUri?.toString())
            }

            // =========================================================================
            // FASE 1/2: CARGA RÁPIDA DE GAMELISTS XML (habilita entrar a la biblioteca)
            // =========================================================================
            val phase1Results = coroutineScope {
                scanTargets.map { target ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val targetUri = target.uri ?: SystemPathResolver.getRomDirectoryUri(context, target.systemId)
                            val systemDir = if (targetUri != null) {
                                try { BoxartManager.resolveDirectoryFromUri(targetUri) } catch (_: Exception) { null }
                            } else {
                                SystemPathResolver.getRomDirectory(context, target.systemId, autoCreate = false)
                            }
                            val canReadSystemDir = systemDir != null && systemDir.exists() && systemDir.isDirectory && systemDir.canRead()
                            var roms: List<RomItem> = emptyList()
                            var isLoadedFromGamelist = false

                            try {
                                if (!forceRefreshStorage && (targetUri != null || canReadSystemDir) && target.systemId != "gchd") {
                                    val gamelistFile = if (canReadSystemDir && systemDir != null) File(systemDir, "gamelist.xml") else null
                                    val gameEntries = if (gamelistFile != null && gamelistFile.exists() && gamelistFile.canRead() && gamelistFile.length() > 20) {
                                        GamelistXmlParser.parse(gamelistFile)
                                    } else if (targetUri != null) {
                                        try {
                                            val xmlChild = SafFastHelper.findChildByName(context, targetUri, "gamelist.xml", ignoreCase = true)
                                            if (xmlChild != null && !xmlChild.isDirectory && xmlChild.sizeBytes != 0L) {
                                                context.contentResolver.openInputStream(xmlChild.uri)?.use { stream ->
                                                    GamelistXmlParser.parse(stream)
                                                } ?: emptyList()
                                            } else emptyList()
                                        } catch (_: Exception) { emptyList() }
                                    } else emptyList()

                                    if (gamelistFile != null && gameEntries.isNotEmpty()) {
                                        BoxartManager.preRegisterGamelistEntries(gamelistFile, gameEntries)
                                    }
                                    if (gameEntries.isNotEmpty()) {
                                        val loadedRoms = gameEntries.map { entry ->
                                            if (canReadSystemDir && systemDir != null) {
                                                entry.toRomItem(systemDir, target.systemId)
                                            } else {
                                                entry.toRomItemFromUri(targetUri!!, target.systemId, context)
                                            }
                                        }
                                        val hadPoisoned = gameEntries.any { entry ->
                                            val clean = entry.path.replace('\\', '/').trimStart('.').trimStart('/')
                                            val fPart = if (clean.contains('/')) clean.substringBefore('/') else ""
                                            fPart.isNotBlank() && BoxartManager.isGenericLauncherFileName(File(clean).name) &&
                                                (BoxartManager.isSubfolderTitlePoisoned(fPart, entry.name) || BoxartManager.isGenericLauncherFileName(File(entry.image).nameWithoutExtension))
                                        }
                                        roms = filterAndTagSystemRoms(target.systemId, target.name, loadedRoms, systemDir, targetUri, fromGamelist = true)
                                        isLoadedFromGamelist = roms.isNotEmpty() && !hadPoisoned && roms.size == loadedRoms.size
                                        if (isLoadedFromGamelist) {
                                            if (target.systemId == "snes") {
                                                val discoveredMsu1 = loadedRoms.filter { isMsu1Rom(it) }.map { r ->
                                                    val currentTitle = r.internalTitle.ifBlank { r.fileName.substringBeforeLast('.') }
                                                    val cleanTitle = currentTitle.replace(Regex("(?i)\\s*\\(MSU-?1\\)\\s*"), " ").replace(Regex("\\s+"), " ").trim()
                                                    r.copy(systemTag = "SNES_MSU1", internalTitle = cleanTitle)
                                                }
                                                if (discoveredMsu1.isNotEmpty()) {
                                                    _uiState.update { curr ->
                                                        val updatedMsu1 = (curr.snesMsu1RomList + discoveredMsu1).distinctBy { it.fileName }
                                                        curr.copy(
                                                            snesMsu1RomList = updatedMsu1,
                                                            romList = if (curr.selectedLibraryTab == LibraryTab.SNES_MSU1) updatedMsu1 else curr.romList
                                                        )
                                                    }
                                                }
                                            }
                                            if (target.systemId == "genesis" && megadriveMsuFolderUri == null) {
                                                val rescued = rescueEmbeddedMdMsuFromGenesis(systemDir, targetUri, scanCountsMap)
                                                if (rescued.isNotEmpty()) totalFoundAtomic.addAndGet(rescued.size)
                                            }
                                            val tabForTarget = mapSystemIdToTab(target.systemId)
                                            if (tabForTarget != null) {
                                                loadedSystems.add(tabForTarget)
                                            }
                                            val totalNow = totalFoundAtomic.addAndGet(roms.size)
                                            val countsSnapshot = recordCounts(scanCountsMap, target, roms.size)
                                            _uiState.update { current ->
                                                updateSelectedFolderUriForSystem(target.systemId, targetUri, target.updater(roms, current)).copy(
                                                    startupTotalGamesFound = totalNow,
                                                    systemGameCounts = countsSnapshot
                                                )
                                            }
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("RetroEMU", "Phase 1 gamelist read failed for ${target.name}", e)
                            } finally {
                                val done = phase1Count.incrementAndGet()
                                _uiState.update {
                                    it.copy(
                                        startupFlags = it.startupFlags.copy(startupPhase = 1),
                                        startupProgress = (done.toFloat() / totalActive.toFloat()) * 0.40f,
                                        startupStatusMessage = "Cargando gamelists...",
                                        startupCurrentSystem = target.name,
                                        startupSystemIndex = done,
                                        startupSystemTotal = totalActive
                                    )
                                }
                            }
                            Phase1Result(target, targetUri, systemDir, canReadSystemDir, roms, isLoadedFromGamelist)
                        }
                    }
                }.awaitAll()
            }

            if (!isActive) return@launch

            updateActiveSystems()
            val phase1TotalGames = totalFoundAtomic.get().coerceAtLeast(_uiState.value.startupTotalGamesFound)
            val canContinueInBg = _uiState.value.continuePreloadInBackground

            // Habilitar inmediatamente la entrada a la biblioteca al terminar la Fase 1
            _uiState.update {
                it.copy(
                    isAppInitializing = if (!canContinueInBg) false else it.isAppInitializing,
                    startupFlags = it.startupFlags.copy(
                        isStartupPhase1Complete = true,
                        startupPhase = 2,
                        isBackgroundLibraryPreloadActive = canContinueInBg,
                        isStartupPreloadStoppedOnDemand = !canContinueInBg
                    ),
                    startupProgress = if (canContinueInBg) 0.40f else 1.0f,
                    startupStatusMessage = if (canContinueInBg) "Precargando biblioteca..." else "Gamelists listos (carga a demanda)",
                    startupCurrentSystem = "",
                    startupSystemIndex = 0,
                    startupSystemTotal = totalActive,
                    startupDetailsMessage = if (canContinueInBg) {
                        "$phase1TotalGames en gamelists • Ya puedes entrar a la biblioteca"
                    } else {
                        "$phase1TotalGames en gamelists • Sistemas pendientes cargarán al abrirlos"
                    }
                )
            }

            if (!canContinueInBg) {
                preferences.saveSystemGameCounts(synchronized(scanCountsMap) { scanCountsMap.toMap() })
                return@launch
            }

            // =========================================================================
            // FASE 2/2: PRECARGA DE BIBLIOTECA (cancelable / configurable en 2.º plano)
            // =========================================================================
            val phase2Count = java.util.concurrent.atomic.AtomicInteger(0)
            coroutineScope {
                phase1Results.map { p1 ->
                    async(Dispatchers.IO) {
                        if (!isActive) return@async
                        semaphore.withPermit {
                            if (!isActive) return@withPermit
                            val target = p1.target
                            val targetUri = p1.targetUri
                            val systemDir = p1.systemDir
                            val canReadSystemDir = p1.canReadSystemDir
                            var roms = p1.roms
                            var isLoadedFromGamelist = p1.isLoadedFromGamelist

                            try {
                                if (targetUri != null || canReadSystemDir) {
                                    if (target.systemId == "gchd") {
                                        roms = GameCubeHdHelper.scanGameCubeHdRoms(
                                            context = context,
                                            gchdTreeUri = targetUri,
                                            gchdDir = systemDir,
                                            existingGcRoms = _uiState.value.gcRomList,
                                            gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                                        )
                                        isLoadedFromGamelist = true
                                    } else {
                                        var discoveredMsu1: List<RomItem> = emptyList()
                                        if (!isLoadedFromGamelist) {
                                            val rawRoms = if (systemDir != null && systemDir.exists() && systemDir.canRead()) {
                                                romManager.scanPhysicalDirFast(systemDir, overrideSystemTag = target.name)
                                            } else if (targetUri != null) {
                                                romManager.scanFolder(targetUri, forceRefresh = true, overrideSystemTag = target.name)
                                            } else emptyList()

                                            if (target.systemId == "snes") {
                                                discoveredMsu1 = rawRoms.filter { isMsu1Rom(it) }
                                            }
                                            var filteredRoms = filterAndTagSystemRoms(target.systemId, target.name, rawRoms, systemDir, targetUri, fromGamelist = false)
                                            try {
                                                val gamelistFile = if (canReadSystemDir && systemDir != null) File(systemDir, "gamelist.xml") else null
                                                val syncedEntries = GamelistRepository().syncRomsListToGamelist(
                                                    context = context,
                                                    systemId = target.systemId,
                                                    systemUri = targetUri,
                                                    systemDir = systemDir,
                                                    roms = filteredRoms,
                                                    forceOverwrite = true
                                                )
                                                if (gamelistFile != null && syncedEntries.isNotEmpty()) {
                                                    BoxartManager.preRegisterGamelistEntries(gamelistFile, syncedEntries)
                                                }
                                                filteredRoms = applySyncedGamelistTitles(filteredRoms, syncedEntries)
                                            } catch (_: Exception) {}
                                            roms = filteredRoms
                                        }

                                        val mergedRoms = scanAdditionalSystemDirsForMergedRoms(context, target.systemId, target.name, targetUri, roms, forceRefresh = forceRefreshStorage)
                                        val deltaAdded = (mergedRoms.size - if (isLoadedFromGamelist) p1.roms.size else 0).coerceAtLeast(0)
                                        roms = mergedRoms

                                        if (target.systemId == "snes" && discoveredMsu1.isNotEmpty()) {
                                            val msu1Found = discoveredMsu1.map { r ->
                                                val currentTitle = r.internalTitle.ifBlank { r.fileName.substringBeforeLast('.') }
                                                val cleanTitle = if (currentTitle.contains("(MSU1)", ignoreCase = true) || currentTitle.contains("(MSU-1)", ignoreCase = true)) {
                                                    currentTitle.replace(Regex("(?i)\\s*\\(MSU-?1\\)\\s*"), " ").replace(Regex("\\s+"), " ").trim()
                                                } else currentTitle
                                                r.copy(systemTag = "SNES_MSU1", internalTitle = cleanTitle)
                                            }
                                            _uiState.update { curr ->
                                                val updatedMsu1 = (curr.snesMsu1RomList + msu1Found).distinctBy { it.fileName }
                                                curr.copy(
                                                    snesMsu1RomList = updatedMsu1,
                                                    romList = if (curr.selectedLibraryTab == LibraryTab.SNES_MSU1) updatedMsu1 else curr.romList
                                                )
                                            }
                                        }
                                        if (target.systemId == "genesis" && megadriveMsuFolderUri == null && !isLoadedFromGamelist) {
                                            val rescued = rescueEmbeddedMdMsuFromGenesis(systemDir, targetUri, scanCountsMap)
                                            if (rescued.isNotEmpty()) {
                                                totalFoundAtomic.addAndGet(rescued.size)
                                            }
                                        }
                                        if (!isLoadedFromGamelist || deltaAdded > 0) {
                                            totalFoundAtomic.addAndGet(deltaAdded)
                                        }
                                    }
                                }

                                val tabForTarget = mapSystemIdToTab(target.systemId)
                                if (tabForTarget != null && isActive) {
                                    loadedSystems.add(tabForTarget)
                                    val detailTag = detailTagForLibraryTab(tabForTarget) ?: target.systemId
                                    val wheelTag = wheelLogoTagForLibraryTab(tabForTarget) ?: detailTag
                                    BoxartManager.warmSystemLibraryMedia(context, target.systemId, detailTag, systemDir, roms)
                                    if (!wheelTag.equals(detailTag, ignoreCase = true)) {
                                        BoxartManager.warmSystemLibraryMedia(context, target.systemId, wheelTag, systemDir, emptyList())
                                    }
                                    LibraryPreloadCache.precomputeAndPut(
                                        tab = tabForTarget,
                                        activeRomList = roms,
                                        cleanRomTitles = savedSettings.cleanRomTitles,
                                        librarySortAscending = savedSettings.librarySortAscending
                                    )
                                    warmedSystems.add(tabForTarget)
                                }
                                val countsSnapshot = recordCounts(scanCountsMap, target, roms.size)
                                val totalNow = totalFoundAtomic.get()
                                _uiState.update { current ->
                                    if (target.systemId == "megadrive_msu" && roms.isEmpty() && current.megadriveMsuRomList.isNotEmpty() && targetUri == null) {
                                        current.copy(startupTotalGamesFound = totalNow)
                                    } else {
                                        updateSelectedFolderUriForSystem(target.systemId, targetUri, target.updater(roms, current)).copy(
                                            startupTotalGamesFound = totalNow,
                                            systemGameCounts = countsSnapshot
                                        )
                                    }
                                }
                            } catch (e: kotlinx.coroutines.CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e("RetroEMU", "Failed to load ${target.name} during startup phase 2", e)
                            } finally {
                                val done = phase2Count.incrementAndGet()
                                _uiState.update {
                                    if (!it.isBackgroundLibraryPreloadActive) it
                                    else it.copy(
                                        startupFlags = it.startupFlags.copy(startupPhase = 2),
                                        startupProgress = 0.40f + (done.toFloat() / totalActive.toFloat()) * 0.60f,
                                        startupStatusMessage = "Precargando biblioteca...",
                                        startupCurrentSystem = target.name,
                                        startupSystemIndex = done,
                                        startupSystemTotal = totalActive
                                    )
                                }
                            }
                        }
                    }
                }.awaitAll()
            }

            if (!isActive) return@launch

            val finalCountsSnapshot = synchronized(scanCountsMap) { scanCountsMap.toMap() }
            preferences.saveSystemGameCounts(finalCountsSnapshot)

            prewarmSpecialAndDerivedLibraries(context, _uiState.value)

            val totalFinal = totalFoundAtomic.get().coerceAtLeast(_uiState.value.startupTotalGamesFound)
            _uiState.update {
                val activeList = romListForLibraryTab(it, it.selectedLibraryTab)
                it.copy(
                    romList = activeList,
                    startupProgress = 1.0f,
                    startupFlags = it.startupFlags.copy(
                        startupPhase = 2,
                        isBackgroundLibraryPreloadActive = false
                    ),
                    startupStatusMessage = "¡Gamelists y bibliotecas listas!",
                    startupDetailsMessage = "$totalFinal juegos listos para jugar",
                    isAppInitializing = false
                )
            }
            updateActiveSystems()

            if (savedSettings.showBezel || savedSettings.downloadBezelOnLaunch) {
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val allSystems = _uiState.value.activeSystems
                            .map { SystemPathResolver.normalizeSystemId(it.id) }
                            .distinct()
                        var anyDownloaded = false
                        for (sys in allSystems) {
                            val hasDedicated = BoxartManager.hasDedicatedSystemBezelFile(context, sys)
                            if (!hasDedicated) {
                                val ok = BoxartManager.downloadSystemBezel(context, sys)
                                if (ok) anyDownloaded = true
                            }
                        }
                        if (anyDownloaded) {
                            notifyBoxartsChanged()
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.log("BEZEL", "Aviso al auto-descargar bezels: ${e.message}")
                    }
                }
            }
        }
    }

    fun setContinuePreloadInBackground(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setPreloadLibrariesOnStartup(enabled)
        }
        if (!enabled) {
            val phase1Done = _uiState.value.isStartupPhase1Complete
            if (phase1Done) {
                startupPreloadJob?.cancel()
                startupPreloadJob = null
            }
            _uiState.update {
                it.copy(
                    preloadLibrariesOnStartup = false,
                    startupFlags = it.startupFlags.copy(
                        continuePreloadInBackground = false,
                        isBackgroundLibraryPreloadActive = false,
                        isStartupPreloadStoppedOnDemand = phase1Done
                    ),
                    startupProgress = if (phase1Done) 1.0f else it.startupProgress,
                    startupStatusMessage = if (phase1Done) "Precarga detenida — Modo a demanda" else it.startupStatusMessage,
                    startupDetailsMessage = if (phase1Done) "Los sistemas pendientes cargarán al abrirlos" else "Al terminar Fase 1 se activará el modo a demanda"
                )
            }
            if (phase1Done) {
                updateActiveSystems()
            }
        } else {
            val needsResume = _uiState.value.isStartupPreloadStoppedOnDemand && !loadedSystems.containsAll(LibraryTab.entries.filter { it != LibraryTab.RECENTS && it != LibraryTab.FAVORITES })
            _uiState.update {
                it.copy(
                    preloadLibrariesOnStartup = true,
                    startupFlags = it.startupFlags.copy(
                        continuePreloadInBackground = true,
                        isStartupPreloadStoppedOnDemand = false
                    )
                )
            }
            if (needsResume && _uiState.value.isAppInitializing) {
                triggerFullStartupScan(forceRefreshStorage = false)
            }
        }
    }

    fun stopBackgroundLibraryPreload() {
        startupPreloadJob?.cancel()
        startupPreloadJob = null
        viewModelScope.launch {
            preferences.setPreloadLibrariesOnStartup(false)
        }
        _uiState.update {
            it.copy(
                preloadLibrariesOnStartup = false,
                startupFlags = it.startupFlags.copy(
                    continuePreloadInBackground = false,
                    isBackgroundLibraryPreloadActive = false,
                    isStartupPreloadStoppedOnDemand = true
                ),
                startupProgress = 1.0f,
                startupStatusMessage = "Precarga detenida — Modo a demanda",
                startupDetailsMessage = "Los sistemas pendientes cargarán al abrirlos"
            )
        }
        updateActiveSystems()
    }

    private fun isRaHardcoreActive(): Boolean {
        val s = _uiState.value
        return s.raEnabled && s.raIsLoggedIn && s.raHardcoreMode
    }

    private fun showRaBanner(notification: RaBannerNotification, durationMs: Long = 5200L) {
        raBannerJob?.cancel()
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    activeBanner = notification,
                    activeBannerText = notification.title
                )
            )
        }
        raBannerJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { cur ->
                if (cur.retroAchievements.activeBanner == notification) {
                    cur.copy(
                        retroAchievements = cur.retroAchievements.copy(
                            activeBanner = null,
                            activeBannerText = null
                        )
                    )
                } else {
                    cur
                }
            }
        }
    }

    private fun buildCurrentSavedRaSession(): UserConfigManager.SavedRaSession? {
        val ra = _uiState.value.retroAchievements
        if (ra.username.isBlank() || (ra.token.isBlank() && ra.password.isBlank())) return null
        return UserConfigManager.SavedRaSession(
            enabled = ra.enabled,
            hardcoreMode = ra.hardcoreMode,
            username = ra.username,
            password = ra.password,
            token = ra.token,
            userScore = ra.userScore,
            softcoreScore = ra.softcoreScore
        )
    }

    private fun syncRaSessionToUserConfigFolderAsync() {
        val session = buildCurrentSavedRaSession() ?: return
        val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
        viewModelScope.launch(Dispatchers.IO) {
            UserConfigManager.exportRetroAchievements(getApplication(), userFolderStr, session)
        }
    }

    private fun refreshRaSessionWithPasswordInBackground(
        username: String,
        password: String,
        enabled: Boolean,
        hardcore: Boolean
    ) {
        if (username.isBlank() || password.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val result = RetroAchievementsManager.loginWithPassword(username, password)
            if (result.success) {
                preferences.saveRaCredentials(
                    username = result.username,
                    password = password,
                    token = result.token,
                    score = result.score,
                    softcoreScore = result.softcoreScore
                )
                preferences.setRaEnabled(enabled)
                preferences.setRaHardcoreMode(hardcore)
                _uiState.update {
                    it.copy(
                        retroAchievements = it.retroAchievements.copy(
                            enabled = enabled,
                            hardcoreMode = hardcore,
                            username = result.username,
                            password = password,
                            token = result.token,
                            userScore = result.score,
                            softcoreScore = result.softcoreScore,
                            isLoggedIn = true,
                            isLoggingIn = false,
                            statusMessage = "✅ Sesión restaurada como ${result.username} (${result.score} pts Hardcore / ${result.softcoreScore} pts Softcore)"
                        )
                    )
                }
                syncRetroAchievementsConfigToNative()
                syncRaSessionToUserConfigFolderAsync()
            }
        }
    }

    private suspend fun restoreRaFromUserConfigIfNeeded(
        userConfigFolderStr: String?,
        allowSilentRefresh: Boolean = true,
        forceOverwriteExisting: Boolean = false
    ): Boolean {
        val currentRa = _uiState.value.retroAchievements
        if (!forceOverwriteExisting && currentRa.isLoggedIn && currentRa.username.isNotBlank() && currentRa.token.isNotBlank()) {
            return false
        }
        val imported = UserConfigManager.importRetroAchievements(getApplication(), userConfigFolderStr) ?: return false
        preferences.saveRaCredentials(
            username = imported.username,
            password = imported.password,
            token = imported.token,
            score = imported.userScore,
            softcoreScore = imported.softcoreScore
        )
        preferences.setRaEnabled(imported.enabled)
        preferences.setRaHardcoreMode(imported.hardcoreMode)
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    enabled = imported.enabled,
                    hardcoreMode = imported.hardcoreMode,
                    username = imported.username,
                    password = imported.password,
                    token = imported.token,
                    userScore = imported.userScore,
                    softcoreScore = imported.softcoreScore,
                    isLoggedIn = imported.token.isNotBlank(),
                    statusMessage = if (imported.token.isNotBlank()) {
                        "✅ Sesión restaurada desde Carpeta de Usuario (${imported.username})"
                    } else {
                        "↻ Credenciales de ${imported.username} restauradas, verificando sesión..."
                    }
                )
            )
        }
        syncRetroAchievementsConfigToNative()
        if (allowSilentRefresh && imported.password.isNotBlank()) {
            refreshRaSessionWithPasswordInBackground(
                username = imported.username,
                password = imported.password,
                enabled = imported.enabled,
                hardcore = imported.hardcoreMode
            )
        }
        TelemetryLogger.log("USER_CONFIG", "Auto-restored RetroAchievements session for ${imported.username}")
        return true
    }

    private fun syncRetroAchievementsConfigToNative() {
        val s = _uiState.value
        runCatching {
            nativeLibretro.nativeRaSetConfig(
                enabled = s.raEnabled && s.raIsLoggedIn,
                hardcore = s.raHardcoreMode,
                username = s.raUsername,
                token = s.raToken
            )
        }
    }

    fun setRaEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    enabled = enabled,
                    statusMessage = if (!enabled) "RetroAchievements desactivado" else it.raStatusMessage
                )
            )
        }
        viewModelScope.launch { preferences.setRaEnabled(enabled) }
        syncRetroAchievementsConfigToNative()
        syncRaSessionToUserConfigFolderAsync()
    }

    fun setRaHardcoreMode(hardcore: Boolean) {
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    hardcoreMode = hardcore,
                    emulatorWarning = if (!hardcore) null else it.retroAchievements.emulatorWarning
                )
            )
        }
        viewModelScope.launch { preferences.setRaHardcoreMode(hardcore) }
        syncRetroAchievementsConfigToNative()
        syncRaSessionToUserConfigFolderAsync()
    }

    fun loginRetroAchievements(username: String, password: String) {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            _uiState.update {
                it.copy(
                    retroAchievements = it.retroAchievements.copy(
                        isLoggingIn = false,
                        statusMessage = "⚠️ Introduce tu usuario y contraseña de RetroAchievements."
                    )
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    isLoggingIn = true,
                    username = cleanUser,
                    password = password,
                    statusMessage = "Verificando credenciales con retroachievements.org..."
                )
            )
        }
        viewModelScope.launch {
            val result = RetroAchievementsManager.loginWithPassword(cleanUser, password)
            if (result.success) {
                preferences.saveRaCredentials(
                    username = result.username,
                    password = password,
                    token = result.token,
                    score = result.score,
                    softcoreScore = result.softcoreScore
                )
                preferences.setRaEnabled(true)
                val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
                val currentHardcore = _uiState.value.raHardcoreMode
                withContext(Dispatchers.IO) {
                    UserConfigManager.exportRetroAchievements(
                        getApplication(),
                        userFolderStr,
                        UserConfigManager.SavedRaSession(
                            enabled = true,
                            hardcoreMode = currentHardcore,
                            username = result.username,
                            password = password,
                            token = result.token,
                            userScore = result.score,
                            softcoreScore = result.softcoreScore
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        retroAchievements = it.retroAchievements.copy(
                            enabled = true,
                            username = result.username,
                            password = password,
                            token = result.token,
                            userScore = result.score,
                            softcoreScore = result.softcoreScore,
                            isLoggedIn = true,
                            isLoggingIn = false,
                            statusMessage = "✅ Conectado como ${result.username} (${result.score} pts Hardcore / ${result.softcoreScore} pts Softcore) · Guardado en Carpeta de Usuario"
                        )
                    )
                }
                syncRetroAchievementsConfigToNative()
            } else {
                _uiState.update {
                    it.copy(
                        retroAchievements = it.retroAchievements.copy(
                            isLoggingIn = false,
                            statusMessage = "❌ ${result.errorMessage ?: "Error al iniciar sesión"}"
                        )
                    )
                }
            }
        }
    }

    fun logoutRetroAchievements() {
        val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
        viewModelScope.launch(Dispatchers.IO) {
            preferences.clearRaSession()
            UserConfigManager.clearRetroAchievements(getApplication(), userFolderStr)
        }
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    enabled = false,
                    username = "",
                    password = "",
                    token = "",
                    userScore = 0,
                    softcoreScore = 0,
                    isLoggedIn = false,
                    isLoggingIn = false,
                    gameId = 0,
                    gameTitle = "",
                    unlockedCount = 0,
                    totalCount = 0,
                    activeBannerText = null,
                    activeBanner = null,
                    statusMessage = "Sesión de RetroAchievements cerrada."
                )
            )
        }
        syncRetroAchievementsConfigToNative()
    }

    fun setRaTranslateSpanish(enabled: Boolean) {
        _uiState.update {
            it.copy(
                retroAchievements = it.retroAchievements.copy(
                    translateSpanish = enabled,
                    translationError = null
                )
            )
        }
        viewModelScope.launch { preferences.setRaTranslateSpanish(enabled) }
        if (enabled) {
            translateCurrentGameAchievementsIfNeeded()
        }
    }

    private var raTranslateJob: Job? = null

    fun translateCurrentGameAchievementsIfNeeded(forceRetry: Boolean = false) {
        val snap = _uiState.value
        val items = snap.raGameAchievements
        if (items.isEmpty()) return
        if (!snap.retroAchievements.translateSpanish && !forceRetry) return

        val withCache = RaTranslationManager.applyCachedTranslations(getApplication(), items)
        if (withCache != items) {
            _uiState.update { cur ->
                cur.copy(retroAchievements = cur.retroAchievements.copy(gameAchievements = withCache))
            }
        }
        if (withCache.none { it.titleEs.isBlank() && it.title.isNotBlank() }) {
            _uiState.update { cur ->
                cur.copy(retroAchievements = cur.retroAchievements.copy(isTranslating = false, translationError = null))
            }
            return
        }

        if (raTranslateJob?.isActive == true && !forceRetry) return
        raTranslateJob?.cancel()
        val gameTitle = snap.raGameTitle.ifBlank { snap.currentGameTitle }
        raTranslateJob = viewModelScope.launch {
            _uiState.update { cur ->
                cur.copy(retroAchievements = cur.retroAchievements.copy(isTranslating = true, translationError = null))
            }
            val result = RaTranslationManager.translateAchievements(
                context = getApplication(),
                gameTitle = gameTitle,
                items = withCache,
                onBatchTranslated = { partial ->
                    _uiState.update { cur ->
                        cur.copy(
                            retroAchievements = cur.retroAchievements.copy(
                                gameAchievements = partial
                            )
                        )
                    }
                }
            )
            result.fold(
                onSuccess = { translated ->
                    _uiState.update { cur ->
                        val updatedHist = cur.raUnlockedHistory.map { entry ->
                            if (entry.achievementTitleEs.isBlank()) {
                                val tx = RaTranslationManager.getCachedForAchievement(
                                    getApplication(),
                                    0,
                                    entry.achievementTitle,
                                    entry.achievementDescription
                                )
                                if (tx != null) {
                                    entry.copy(
                                        achievementTitleEs = tx.titleEs,
                                        achievementDescriptionEs = tx.descriptionEs
                                    )
                                } else entry
                            } else entry
                        }
                        cur.copy(
                            retroAchievements = cur.retroAchievements.copy(
                                gameAchievements = translated,
                                unlockedHistory = updatedHist,
                                isTranslating = false,
                                translationError = null
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { cur ->
                        cur.copy(
                            retroAchievements = cur.retroAchievements.copy(
                                isTranslating = false,
                                translationError = err.localizedMessage ?: "No se pudieron traducir los logros."
                            )
                        )
                    }
                }
            )
        }
    }

    fun refreshCurrentGameAchievements() {
        viewModelScope.launch(Dispatchers.IO) {
            val achJson = runCatching { nativeLibretro.nativeRaGetGameAchievementsJson() }.getOrDefault("[]")
            val parsed = RaTranslationManager.applyCachedTranslations(
                getApplication(),
                RetroAchievementsManager.parseGameAchievementsJson(achJson)
            )
            if (parsed.isNotEmpty() || _uiState.value.raMatchStatus == RaGameMatchStatus.ACTIVE) {
                _uiState.update { cur ->
                    cur.copy(
                        retroAchievements = cur.retroAchievements.copy(
                            gameAchievements = parsed,
                            unlockedCount = if (parsed.isNotEmpty()) parsed.count { it.unlocked } else cur.raUnlockedCount,
                            totalCount = if (parsed.isNotEmpty()) parsed.size else cur.raTotalCount
                        )
                    )
                }
                if (_uiState.value.retroAchievements.translateSpanish && parsed.any { it.titleEs.isBlank() }) {
                    translateCurrentGameAchievementsIfNeeded()
                }
            }
        }
    }

    fun clearRaUnlockedHistory() {
        val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
        viewModelScope.launch(Dispatchers.IO) {
            UserConfigManager.clearRaUnlockedHistory(getApplication(), userFolderStr)
        }
        _uiState.update { cur ->
            cur.copy(
                retroAchievements = cur.retroAchievements.copy(unlockedHistory = emptyList()),
                statusMessage = "Historial de logros limpiado"
            )
        }
        TelemetryLogger.log("RA", "Historial de logros desbloqueados limpiado por el usuario.")
    }

    private val raInspectionCache = android.util.LruCache<String, RaRomInspectionResult>(48)
    private val raBackgroundSemaphore = kotlinx.coroutines.sync.Semaphore(2)
    private val raInFlightBadgeKeys = java.util.Collections.synchronizedSet(HashSet<String>())
    private var raBadgePersistJob: Job? = null
    private var raSystemScanJob: Job? = null

    private fun recordRaRomBadgeSummary(
        rom: RomItem,
        systemTag: String,
        hash: String,
        matchStatus: RaGameMatchStatus,
        statusDetail: String,
        raGameId: Int,
        raGameTitle: String,
        unlockedCount: Int,
        totalCount: Int,
        earnedPoints: Int,
        totalPoints: Int,
        isLoggedIn: Boolean
    ) {
        if (matchStatus == RaGameMatchStatus.IDLE || matchStatus == RaGameMatchStatus.LOADING) return
        val key = RaRomCacheManager.buildRomKey(rom, systemTag)
        val summary = RaRomBadgeSummary(
            romKey = key,
            systemTag = systemTag,
            hash = hash,
            matchStatus = matchStatus,
            statusDetail = statusDetail,
            raGameId = raGameId,
            raGameTitle = raGameTitle,
            unlockedCount = unlockedCount,
            totalCount = totalCount,
            earnedPoints = earnedPoints,
            totalPoints = totalPoints,
            isLoggedIn = isLoggedIn,
            updatedAtMs = System.currentTimeMillis()
        )
        _uiState.update { cur ->
            val updated = cur.retroAchievements.romBadgeCache + (key to summary)
            cur.copy(retroAchievements = cur.retroAchievements.copy(romBadgeCache = updated))
        }
        if (matchStatus != RaGameMatchStatus.ERROR) {
            scheduleRaBadgeCachePersist()
        }
    }

    private fun scheduleRaBadgeCachePersist() {
        raBadgePersistJob?.cancel()
        raBadgePersistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(800L)
            val snapshot = _uiState.value.retroAchievements.romBadgeCache
            RaRomCacheManager.saveAll(getApplication(), snapshot)
        }
    }

    fun requestBackgroundRaBadgeInspection(rom: RomItem, systemTag: String) {
        val consoleId = RetroAchievementsManager.consoleIdForSystemTag(systemTag)
        if (consoleId <= 0) return
        val ext = rom.extension.lowercase().ifBlank {
            rom.fileName.substringAfterLast('.', "").lowercase()
        }
        // Skip compressed disc formats that cannot be pre-hashed quickly in background scroll
        if (ext in listOf("chd", "rvz", "gcz", "wbfs", "wia", "ciso")) return

        val key = RaRomCacheManager.buildRomKey(rom, systemTag)
        val stateSnap = _uiState.value
        val existing = stateSnap.retroAchievements.romBadgeCache[key]
        if (existing != null) {
            val needsLoggedInUpgrade = stateSnap.raIsLoggedIn &&
                existing.matchStatus == RaGameMatchStatus.ACTIVE &&
                existing.totalCount == 0 &&
                !existing.isLoggedIn
            if (!needsLoggedInUpgrade && existing.matchStatus != RaGameMatchStatus.ERROR) {
                return
            }
        }
        if (!raInFlightBadgeKeys.add(key)) return

        _uiState.update { cur ->
            cur.copy(
                retroAchievements = cur.retroAchievements.copy(
                    inspectingRomKeys = cur.retroAchievements.inspectingRomKeys + key
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                raBackgroundSemaphore.withPermit {
                    inspectRomRetroAchievements(rom, systemTag, forceRefresh = false)
                }
            } catch (_: Exception) {
            } finally {
                raInFlightBadgeKeys.remove(key)
                _uiState.update { cur ->
                    cur.copy(
                        retroAchievements = cur.retroAchievements.copy(
                            inspectingRomKeys = cur.retroAchievements.inspectingRomKeys - key
                        )
                    )
                }
            }
        }
    }

    fun scanSystemRetroAchievements(roms: List<RomItem>, systemTagResolver: (RomItem) -> String) {
        if (roms.isEmpty()) return
        raSystemScanJob?.cancel()
        raSystemScanJob = viewModelScope.launch(Dispatchers.IO) {
            val candidates = roms.mapNotNull { rom ->
                val sysTag = systemTagResolver(rom)
                val consoleId = RetroAchievementsManager.consoleIdForSystemTag(sysTag)
                val ext = rom.extension.lowercase().ifBlank {
                    rom.fileName.substringAfterLast('.', "").lowercase()
                }
                if (consoleId > 0 && ext !in listOf("chd", "rvz", "gcz", "wbfs", "wia", "ciso")) {
                    rom to sysTag
                } else null
            }
            if (candidates.isEmpty()) {
                _uiState.update {
                    it.copy(statusMessage = "No hay ROMs compatibles con comprobación previa en esta lista.")
                }
                return@launch
            }
            _uiState.update { cur ->
                cur.copy(
                    retroAchievements = cur.retroAchievements.copy(
                        isScanningLibraryBadges = true,
                        scanProgressCurrent = 0,
                        scanProgressTotal = candidates.size
                    )
                )
            }
            var checked = 0
            var foundWithAchievements = 0
            try {
                for ((rom, sysTag) in candidates) {
                    if (!isActive) break
                    val key = RaRomCacheManager.buildRomKey(rom, sysTag)
                    val snap = _uiState.value
                    val cached = snap.retroAchievements.romBadgeCache[key]
                    val alreadyGood = cached != null &&
                        cached.matchStatus != RaGameMatchStatus.ERROR &&
                        !(snap.raIsLoggedIn && cached.matchStatus == RaGameMatchStatus.ACTIVE && cached.totalCount == 0 && !cached.isLoggedIn)

                    val status = if (alreadyGood) {
                        cached!!.matchStatus
                    } else {
                        val res = raBackgroundSemaphore.withPermit {
                            inspectRomRetroAchievements(rom, sysTag, forceRefresh = false)
                        }
                        res.matchStatus
                    }
                    if (status == RaGameMatchStatus.ACTIVE) {
                        foundWithAchievements++
                    }
                    checked++
                    _uiState.update { cur ->
                        cur.copy(
                            retroAchievements = cur.retroAchievements.copy(
                                scanProgressCurrent = checked,
                                scanProgressTotal = candidates.size
                            )
                        )
                    }
                }
                RaRomCacheManager.saveAll(getApplication(), _uiState.value.retroAchievements.romBadgeCache)
                if (isActive) {
                    _uiState.update { cur ->
                        cur.copy(
                            statusMessage = "🏆 RetroAchievements: $foundWithAchievements de $checked juegos con logros compatibles."
                        )
                    }
                }
            } finally {
                _uiState.update { cur ->
                    cur.copy(
                        retroAchievements = cur.retroAchievements.copy(
                            isScanningLibraryBadges = false,
                            scanProgressCurrent = 0,
                            scanProgressTotal = 0
                        )
                    )
                }
            }
        }
    }

    fun cancelSystemRetroAchievementsScan() {
        raSystemScanJob?.cancel()
        raSystemScanJob = null
        _uiState.update { cur ->
            cur.copy(
                retroAchievements = cur.retroAchievements.copy(
                    isScanningLibraryBadges = false,
                    scanProgressCurrent = 0,
                    scanProgressTotal = 0
                )
            )
        }
    }

    suspend fun inspectRomRetroAchievements(
        rom: RomItem,
        systemTag: String,
        forceRefresh: Boolean = false
    ): RaRomInspectionResult = withContext(Dispatchers.IO) {
        val stateSnap = _uiState.value
        val activeGame = stateSnap.currentGameRom
        if (stateSnap.isGameLoaded &&
            activeGame != null &&
            (activeGame.fileName == rom.fileName || activeGame.uri == rom.uri) &&
            stateSnap.raMatchStatus != RaGameMatchStatus.IDLE &&
            stateSnap.raMatchStatus != RaGameMatchStatus.LOADING &&
            !forceRefresh
        ) {
            val achs = stateSnap.raGameAchievements
            val activeResult = RaRomInspectionResult(
                romFileName = rom.fileName,
                systemTag = systemTag,
                consoleId = RetroAchievementsManager.consoleIdForSystemTag(systemTag),
                hash = stateSnap.raGameHash,
                matchStatus = stateSnap.raMatchStatus,
                statusDetail = stateSnap.raMatchStatusDetail ?: "",
                raGameId = stateSnap.raGameId,
                raGameTitle = stateSnap.raGameTitle.ifBlank { stateSnap.currentGameTitle },
                achievements = achs,
                unlockedCount = stateSnap.raUnlockedCount,
                totalCount = stateSnap.raTotalCount,
                earnedPoints = achs.filter { it.unlocked }.sumOf { it.points },
                totalPoints = achs.sumOf { it.points },
                isLoggedIn = stateSnap.raIsLoggedIn
            )
            recordRaRomBadgeSummary(
                rom = rom,
                systemTag = systemTag,
                hash = activeResult.hash,
                matchStatus = activeResult.matchStatus,
                statusDetail = activeResult.statusDetail,
                raGameId = activeResult.raGameId,
                raGameTitle = activeResult.raGameTitle,
                unlockedCount = activeResult.unlockedCount,
                totalCount = activeResult.totalCount,
                earnedPoints = activeResult.earnedPoints,
                totalPoints = activeResult.totalPoints,
                isLoggedIn = activeResult.isLoggedIn
            )
            return@withContext activeResult
        }

        val normSys = systemTag.trim().uppercase()
        val consoleId = RetroAchievementsManager.consoleIdForSystemTag(normSys)
        if (consoleId <= 0) {
            val unsupported = RaRomInspectionResult(
                romFileName = rom.fileName,
                systemTag = systemTag,
                consoleId = 0,
                matchStatus = RaGameMatchStatus.UNSUPPORTED_SYSTEM,
                statusDetail = "El sistema $systemTag no cuenta con soporte en RetroAchievements.",
                isLoggedIn = stateSnap.raIsLoggedIn
            )
            recordRaRomBadgeSummary(
                rom = rom,
                systemTag = systemTag,
                hash = "",
                matchStatus = unsupported.matchStatus,
                statusDetail = unsupported.statusDetail,
                raGameId = 0,
                raGameTitle = "",
                unlockedCount = 0,
                totalCount = 0,
                earnedPoints = 0,
                totalPoints = 0,
                isLoggedIn = stateSnap.raIsLoggedIn
            )
            return@withContext unsupported
        }

        val cacheKey = "${rom.uri}|${rom.sizeBytes}|$normSys|${stateSnap.raUsername}|${stateSnap.raIsLoggedIn}"
        if (!forceRefresh) {
            raInspectionCache.get(cacheKey)?.let { cached ->
                return@withContext cached
            }
        }

        val persistedKey = RaRomCacheManager.buildRomKey(rom, systemTag)
        val persistedBadge = if (!forceRefresh) stateSnap.retroAchievements.romBadgeCache[persistedKey] else null

        // 1. Compute official rcheevos MD5 hash (or reuse persisted verified hash if format can't be pre-hashed)
        val computedHash = computeRaHashForRom(rom, normSys, consoleId)
        val hash = computedHash.ifBlank { persistedBadge?.hash.orEmpty() }
        if (hash.isBlank()) {
            val isChdOrDisc = rom.extension.lowercase() in listOf("chd", "rvz", "gcz", "wbfs", "wia", "ciso")
            val detail = if (isChdOrDisc) {
                "No se puede calcular el hash previo de este formato comprimido (${rom.extension.uppercase()}). Inicia el juego una vez para registrar y guardar sus logros."
            } else {
                "No se pudo leer la ROM para calcular su hash RetroAchievements."
            }
            return@withContext RaRomInspectionResult(
                romFileName = rom.fileName,
                systemTag = systemTag,
                consoleId = consoleId,
                matchStatus = RaGameMatchStatus.ERROR,
                statusDetail = detail,
                isLoggedIn = stateSnap.raIsLoggedIn
            )
        }

        // 2. Resolve hash -> RA Game ID (no credentials required)
        val gameId = if (persistedBadge != null &&
            persistedBadge.hash.equals(hash, ignoreCase = true) &&
            persistedBadge.raGameId > 0 &&
            !forceRefresh
        ) {
            persistedBadge.raGameId
        } else {
            val gameIdResult = RetroAchievementsManager.resolveHashGameId(hash)
            gameIdResult.getOrElse { err ->
                return@withContext RaRomInspectionResult(
                    romFileName = rom.fileName,
                    systemTag = systemTag,
                    consoleId = consoleId,
                    hash = hash,
                    matchStatus = RaGameMatchStatus.ERROR,
                    statusDetail = "Error al consultar RetroAchievements (${err.localizedMessage ?: "sin conexión"}).",
                    isLoggedIn = stateSnap.raIsLoggedIn
                )
            }
        }

        if (gameId <= 0) {
            val res = RaRomInspectionResult(
                romFileName = rom.fileName,
                systemTag = systemTag,
                consoleId = consoleId,
                hash = hash,
                matchStatus = RaGameMatchStatus.HASH_MISMATCH,
                statusDetail = "El hash (${hash.take(12)}…) no coincide con ningún juego oficial de RetroAchievements.",
                raGameId = 0,
                isLoggedIn = stateSnap.raIsLoggedIn
            )
            raInspectionCache.put(cacheKey, res)
            recordRaRomBadgeSummary(
                rom = rom,
                systemTag = systemTag,
                hash = hash,
                matchStatus = res.matchStatus,
                statusDetail = res.statusDetail,
                raGameId = 0,
                raGameTitle = "",
                unlockedCount = 0,
                totalCount = 0,
                earnedPoints = 0,
                totalPoints = 0,
                isLoggedIn = stateSnap.raIsLoggedIn
            )
            return@withContext res
        }

        // 3. Hash IS compatible! Fetch achievements & progress if logged in
        if (!stateSnap.raIsLoggedIn || stateSnap.raUsername.isBlank() || stateSnap.raToken.isBlank()) {
            val res = RaRomInspectionResult(
                romFileName = rom.fileName,
                systemTag = systemTag,
                consoleId = consoleId,
                hash = hash,
                matchStatus = RaGameMatchStatus.ACTIVE,
                statusDetail = "Hash compatible (Juego ID #$gameId). Inicia sesión en Ajustes > 🏆 Logros para cargar la lista de logros y tu progreso.",
                raGameId = gameId,
                raGameTitle = BoxartManager.cleanTitle(rom.fileName, true),
                isLoggedIn = false
            )
            raInspectionCache.put(cacheKey, res)
            recordRaRomBadgeSummary(
                rom = rom,
                systemTag = systemTag,
                hash = hash,
                matchStatus = res.matchStatus,
                statusDetail = res.statusDetail,
                raGameId = gameId,
                raGameTitle = res.raGameTitle,
                unlockedCount = 0,
                totalCount = 0,
                earnedPoints = 0,
                totalPoints = 0,
                isLoggedIn = false
            )
            return@withContext res
        }

        val patchRes = RetroAchievementsManager.fetchGamePatchWithUnlocks(
            username = stateSnap.raUsername,
            token = stateSnap.raToken,
            gameId = gameId
        )
        val result = patchRes.fold(
            onSuccess = { patch ->
                val achs = RaTranslationManager.applyCachedTranslations(getApplication(), patch.achievements)
                val unlocked = achs.count { it.unlocked }
                val total = achs.size
                val earnedPts = achs.filter { it.unlocked }.sumOf { it.points }
                val totalPts = achs.sumOf { it.points }
                val status = if (total > 0) RaGameMatchStatus.ACTIVE else RaGameMatchStatus.NO_ACHIEVEMENTS
                val detail = if (total > 0) {
                    "Hash compatible (${hash.take(10)}…) · $unlocked/$total logros ($earnedPts/$totalPts pts)"
                } else {
                    "Hash compatible (${hash.take(10)}…), pero este juego no tiene logros publicados."
                }
                RaRomInspectionResult(
                    romFileName = rom.fileName,
                    systemTag = systemTag,
                    consoleId = consoleId,
                    hash = hash,
                    matchStatus = status,
                    statusDetail = detail,
                    raGameId = patch.gameId,
                    raGameTitle = patch.title.ifBlank { BoxartManager.cleanTitle(rom.fileName, true) },
                    achievements = achs,
                    unlockedCount = unlocked,
                    totalCount = total,
                    earnedPoints = earnedPts,
                    totalPoints = totalPts,
                    isLoggedIn = true
                )
            },
            onFailure = { err ->
                RaRomInspectionResult(
                    romFileName = rom.fileName,
                    systemTag = systemTag,
                    consoleId = consoleId,
                    hash = hash,
                    matchStatus = RaGameMatchStatus.ACTIVE,
                    statusDetail = "Hash compatible (ID #$gameId), pero falló la carga de logros: ${err.localizedMessage ?: "error de red"}.",
                    raGameId = gameId,
                    isLoggedIn = true
                )
            }
        )
        raInspectionCache.put(cacheKey, result)
        recordRaRomBadgeSummary(
            rom = rom,
            systemTag = systemTag,
            hash = result.hash,
            matchStatus = result.matchStatus,
            statusDetail = result.statusDetail,
            raGameId = result.raGameId,
            raGameTitle = result.raGameTitle,
            unlockedCount = result.unlockedCount,
            totalCount = result.totalCount,
            earnedPoints = result.earnedPoints,
            totalPoints = result.totalPoints,
            isLoggedIn = result.isLoggedIn
        )
        result
    }

    private fun isLikelyArchiveRomEntry(entryName: String): Boolean {
        val clean = File(entryName).name
        if (clean.isBlank() || clean.startsWith(".") || entryName.startsWith("__MACOSX")) return false
        val ext = clean.substringAfterLast('.', "").lowercase()
        if (ext in setOf("txt", "nfo", "md", "pdf", "doc", "rtf", "html", "htm", "xml", "json", "png", "jpg", "jpeg", "gif", "webp", "bmp", "srm", "sav", "state", "ips", "bps", "ups", "xdelta", "cht", "cfg", "ini", "url", "lnk", "diz", "sfv", "md5", "sha1", "mp3", "wav", "ogg")) {
            return false
        }
        return true
    }

    private fun isPreferredArchiveRomExt(entryName: String): Boolean {
        val ext = File(entryName).name.substringAfterLast('.', "").lowercase()
        return ext in setOf(
            "gb", "gbc", "gba", "nes", "fds", "sfc", "smc", "fig", "swc", "bs",
            "md", "gen", "smd", "bin", "32x", "sms", "gg", "sg",
            "pce", "sgx", "ngp", "ngc", "ws", "wsc",
            "a26", "a52", "a78", "lnx",
            "z64", "n64", "v64", "ndd", "nds", "dsi", "ids",
            "cue", "iso", "pbp", "gdi", "cdi", "gcm", "3ds", "cci", "cxi", "cia", "rom", "neo"
        )
    }

    private fun readBoundedStreamToByteArray(input: java.io.InputStream, maxBytes: Long): ByteArray? {
        val baos = java.io.ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        var total = 0L
        var len: Int
        while (input.read(buf).also { len = it } > 0) {
            total += len
            if (total > maxBytes) return null
            baos.write(buf, 0, len)
        }
        return baos.toByteArray()
    }

    private fun hashStreamViaTempFileIfLarge(
        consoleId: Int,
        entryName: String,
        input: java.io.InputStream,
        knownSize: Long,
        maxInMemoryBytes: Long,
        maxTotalBytes: Long
    ): String {
        if (knownSize in 1L..maxInMemoryBytes) {
            val bytes = readBoundedStreamToByteArray(input, maxInMemoryBytes) ?: return ""
            return if (bytes.isNotEmpty()) nativeLibretro.nativeRaGenerateHash(consoleId, entryName, bytes) else ""
        }
        val safeExt = entryName.substringAfterLast('.', "").lowercase().takeIf { it.length in 1..6 } ?: "rom"
        val tmp = File(getApplication<Application>().cacheDir, "ra_hash_${System.nanoTime()}.$safeExt")
        return try {
            var total = 0L
            tmp.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var len: Int
                while (input.read(buf).also { len = it } > 0) {
                    total += len
                    if (total > maxTotalBytes) return ""
                    out.write(buf, 0, len)
                }
            }
            if (total <= 0L) ""
            else nativeLibretro.nativeRaGenerateHash(consoleId, tmp.absolutePath, null)
        } finally {
            tmp.delete()
        }
    }

    private fun computeRaHashForRom(rom: RomItem, sysTag: String, consoleId: Int): String {
        return try {
            val ext = rom.extension.lowercase().ifBlank {
                rom.fileName.substringAfterLast('.', "").lowercase()
            }
            val directFile = romManager.resolveUriToFile(rom.uri)
            val isArcade = sysTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NAOMI", "NAOMI2", "ATOMISWAVE", "TRIFORCE", "ARCADE")
            if (isArcade && ext in listOf("zip", "7z", "neo")) {
                val pathName = directFile?.absolutePath ?: File(rom.fileName).name
                return nativeLibretro.nativeRaGenerateHash(consoleId, pathName, null)
            }

            // MSU-1 (.msu/.pcm) -> resolve companion .sfc/.smc
            var targetFile: File? = directFile
            var targetUri: Uri = rom.uri
            if (ext in listOf("msu", "pcm")) {
                val baseName = (directFile?.nameWithoutExtension ?: rom.fileName.substringBeforeLast('.')).trim()
                val parentDir = directFile?.parentFile ?: BoxartManager.resolveDirectoryFromUri(rom.uri)
                val companion = parentDir?.let { dir ->
                    listOf("sfc", "smc", "fig", "swc").firstNotNullOfOrNull { e ->
                        File(dir, "$baseName.$e").takeIf { it.exists() && it.length() > 0 }
                    } ?: dir.listFiles { f ->
                        f.extension.lowercase() in listOf("sfc", "smc", "fig", "swc") && f.length() > 0
                    }?.firstOrNull()
                }
                if (companion != null) {
                    targetFile = companion
                    targetUri = Uri.fromFile(companion)
                }
            } else if (sysTag == "MEGADRIVE_MSU" && ext !in listOf("md", "gen", "smd", "zip", "7z")) {
                val parentDir = directFile?.parentFile ?: BoxartManager.resolveDirectoryFromUri(rom.uri)
                val baseName = (directFile?.nameWithoutExtension ?: rom.fileName.substringBeforeLast('.')).trim()
                val mdCompanion = parentDir?.listFiles { f ->
                    f.isFile && f.extension.lowercase() in listOf("md", "gen", "smd") && f.length() > 0L
                }?.let { arr ->
                    arr.firstOrNull { it.nameWithoutExtension.equals(baseName, ignoreCase = true) } ?: arr.firstOrNull()
                }
                if (mdCompanion != null) {
                    targetFile = mdCompanion
                    targetUri = Uri.fromFile(mdCompanion)
                }
            }

            val effExt = (targetFile?.extension ?: ext).lowercase()
            val maxInMemoryBytes = 32L * 1024L * 1024L
            val maxExtractBytes = 128L * 1024L * 1024L

            if (effExt == "zip") {
                if (targetFile != null && targetFile.exists() && targetFile.canRead()) {
                    try {
                        java.util.zip.ZipFile(targetFile).use { zip ->
                            val candidates = zip.entries().asSequence()
                                .filter { !it.isDirectory && isLikelyArchiveRomEntry(it.name) }
                                .sortedWith(
                                    compareByDescending<java.util.zip.ZipEntry> { isPreferredArchiveRomExt(it.name) }
                                        .thenByDescending { it.size }
                                )
                                .toList()
                            for (entry in candidates) {
                                val entryName = File(entry.name).name
                                if (entry.size > maxExtractBytes) continue
                                val h = zip.getInputStream(entry).use { stream ->
                                    hashStreamViaTempFileIfLarge(
                                        consoleId = consoleId,
                                        entryName = entryName,
                                        input = stream,
                                        knownSize = entry.size,
                                        maxInMemoryBytes = maxInMemoryBytes,
                                        maxTotalBytes = maxExtractBytes
                                    )
                                }
                                if (h.isNotBlank()) return h
                            }
                        }
                    } catch (_: Exception) {
                        // Fall through to SAF ZipInputStream below
                    }
                }
                romManager.openRomInputStream(targetUri, targetFile)?.use { input ->
                    java.util.zip.ZipInputStream(input).use { zis ->
                        var fallbackHash = ""
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory && isLikelyArchiveRomEntry(entry.name)) {
                                val entryName = File(entry.name).name
                                val preferred = isPreferredArchiveRomExt(entry.name)
                                val h = hashStreamViaTempFileIfLarge(
                                    consoleId = consoleId,
                                    entryName = entryName,
                                    input = zis,
                                    knownSize = entry.size,
                                    maxInMemoryBytes = maxInMemoryBytes,
                                    maxTotalBytes = maxExtractBytes
                                )
                                if (h.isNotBlank()) {
                                    if (preferred) return h
                                    if (fallbackHash.isBlank()) fallbackHash = h
                                }
                            }
                            entry = zis.nextEntry
                        }
                        if (fallbackHash.isNotBlank()) return fallbackHash
                    }
                }
                return ""
            }

            if (effExt == "7z") {
                val sevenZFileObj = if (targetFile != null && targetFile.exists() && targetFile.canRead() && targetFile.length() <= maxExtractBytes) {
                    targetFile
                } else null
                val temp7z = if (sevenZFileObj == null && (rom.sizeBytes == 0L || rom.sizeBytes <= maxExtractBytes)) {
                    val tmp = File(getApplication<Application>().cacheDir, "ra_inspect_${System.nanoTime()}.7z")
                    val copiedOk = try {
                        var copied = 0L
                        var overflow = false
                        romManager.openRomInputStream(targetUri, targetFile)?.use { input ->
                            tmp.outputStream().use { out ->
                                val buf = ByteArray(64 * 1024)
                                var len: Int
                                while (input.read(buf).also { len = it } > 0) {
                                    copied += len
                                    if (copied > maxExtractBytes) {
                                        overflow = true
                                        break
                                    }
                                    out.write(buf, 0, len)
                                }
                            }
                        }
                        !overflow && copied > 0L
                    } catch (_: Exception) {
                        false
                    }
                    if (copiedOk) tmp else {
                        tmp.delete()
                        null
                    }
                } else null
                try {
                    val src = sevenZFileObj ?: temp7z
                    if (src != null && src.exists()) {
                        org.apache.commons.compress.archivers.sevenz.SevenZFile.builder().setFile(src).get().use { sz ->
                            var fallbackHash = ""
                            var entry = sz.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory && isLikelyArchiveRomEntry(entry.name)) {
                                    val entryName = File(entry.name).name
                                    if (entry.size in 1L..maxExtractBytes) {
                                        val preferred = isPreferredArchiveRomExt(entry.name)
                                        val h = if (entry.size <= maxInMemoryBytes) {
                                            val baos = java.io.ByteArrayOutputStream()
                                            val buf = ByteArray(64 * 1024)
                                            var len: Int
                                            while (sz.read(buf).also { len = it } > 0) {
                                                baos.write(buf, 0, len)
                                            }
                                            nativeLibretro.nativeRaGenerateHash(consoleId, entryName, baos.toByteArray())
                                        } else {
                                            val safeExt = entryName.substringAfterLast('.', "").lowercase().takeIf { it.length in 1..6 } ?: "rom"
                                            val tmpEntry = File(getApplication<Application>().cacheDir, "ra_7z_entry_${System.nanoTime()}.$safeExt")
                                            try {
                                                tmpEntry.outputStream().use { out ->
                                                    val buf = ByteArray(64 * 1024)
                                                    var len: Int
                                                    while (sz.read(buf).also { len = it } > 0) {
                                                        out.write(buf, 0, len)
                                                    }
                                                }
                                                nativeLibretro.nativeRaGenerateHash(consoleId, tmpEntry.absolutePath, null)
                                            } finally {
                                                tmpEntry.delete()
                                            }
                                        }
                                        if (h.isNotBlank()) {
                                            if (preferred) return h
                                            if (fallbackHash.isBlank()) fallbackHash = h
                                        }
                                    }
                                }
                                entry = sz.nextEntry
                            }
                            if (fallbackHash.isNotBlank()) return fallbackHash
                        }
                    }
                } finally {
                    temp7z?.delete()
                }
                return ""
            }

            // Direct physical file (fast path for both small ROMs and large ISOs/CUEs without full RAM copy)
            if (targetFile != null && targetFile.exists() && targetFile.canRead()) {
                val directHash = nativeLibretro.nativeRaGenerateHash(consoleId, targetFile.absolutePath, null)
                if (directHash.isNotBlank()) return directHash
            }

            // Fallback 1: disc_cache if already cached
            val cachedDisc = File(File(getApplication<Application>().cacheDir, "disc_cache"), File(rom.fileName).name)
            if (cachedDisc.exists() && cachedDisc.length() > 0) {
                val cachedHash = nativeLibretro.nativeRaGenerateHash(consoleId, cachedDisc.absolutePath, null)
                if (cachedHash.isNotBlank()) return cachedHash
            }

            // Fallback 2: SAF stream (in-memory for <= 32MB, temp file for <= 128MB)
            if (rom.sizeBytes == 0L || rom.sizeBytes <= maxExtractBytes) {
                val entryName = File(rom.fileName).name
                romManager.openRomInputStream(targetUri, targetFile)?.use { stream ->
                    val h = hashStreamViaTempFileIfLarge(
                        consoleId = consoleId,
                        entryName = entryName,
                        input = stream,
                        knownSize = rom.sizeBytes,
                        maxInMemoryBytes = maxInMemoryBytes,
                        maxTotalBytes = maxExtractBytes
                    )
                    if (h.isNotBlank()) return h
                }
            }
            ""
        } catch (_: Exception) {
            ""
        }
    }

    fun forceGenerateGamelists(
        selectedSystemIds: Set<String>? = null,
        onProgress: (String) -> Unit = {},
        onComplete: (String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val normalizedFilterIds = selectedSystemIds
                ?.map { it.lowercase().trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
            val isSelectiveRefresh = normalizedFilterIds != null

            _uiState.update {
                it.copy(
                    statusMessage = if (isSelectiveRefresh) "Refrescando sistemas seleccionados..." else "Refrescando biblioteca y gamelists...",
                    isScanningLibrary = true,
                    scanningStatusMessage = if (isSelectiveRefresh) "Iniciando revisión selectiva..." else "Iniciando revisión de carpetas y gamelist.xml..."
                )
            }

            SystemPathResolver.invalidateSubfolderCache()
            val latestSettings = preferences.settingsFlow.first()
            SystemPathResolver.setSecondaryRomsRootPath(latestSettings.secondaryRomsRootPath)
            SystemPathResolver.setExplicitCustomSystemUris(latestSettings.customSystemFolderUris)
            var rootPath = latestSettings.romsRootPath
            if (!rootPath.isNullOrBlank()) {
                val configuredPhys = try { BoxartManager.resolveDirectoryFromUri(Uri.parse(rootPath)) } catch (_: Exception) { null }
                if (configuredPhys != null && !configuredPhys.exists()) {
                    val effectiveRoot = SystemPathResolver.getEffectiveRomsRootDirectory()
                    if (effectiveRoot != null && effectiveRoot.exists()) {
                        rootPath = Uri.fromFile(effectiveRoot).toString()
                        SystemPathResolver.setRomsRootPath(rootPath)
                        SystemPathResolver.setExplicitCustomSystemUris(latestSettings.customSystemFolderUris)
                        preferences.setRomsRootPath(rootPath)
                        clearPerSystemFolderOverrides()
                        _uiState.update { it.copy(selectedRomsRootPathUri = Uri.fromFile(effectiveRoot)) }
                    }
                }
            }

            data class SyncTarget(
                val displayName: String,
                val systemId: String,
                val uri: Uri?,
                val previousList: List<RomItem>,
                val updater: (List<RomItem>) -> Unit
            )

            val st = _uiState.value
            val systemsToSync = listOf(
                SyncTarget("Nintendo NES", "nes", st.selectedNesFolderUri, st.nesRomList) { r -> _uiState.update { it.copy(nesRomList = r) } },
                SyncTarget("Game Boy Advance", "gba", st.selectedGbaFolderUri, st.gbaRomList) { r -> _uiState.update { it.copy(gbaRomList = r) } },
                SyncTarget("Sega 32X", "sega32x", st.selectedSega32xFolderUri, st.sega32xRomList) { r -> _uiState.update { it.copy(sega32xRomList = r) } },
                SyncTarget("Sega CD", "segacd", st.selectedSegacdFolderUri, st.segacdRomList) { r -> _uiState.update { it.copy(segacdRomList = r) } },
                SyncTarget("Game Boy", "gb", st.selectedGbFolderUri, st.gbRomList) { r -> _uiState.update { it.copy(gbRomList = r) } },
                SyncTarget("Game Boy Color", "gbc", st.selectedGbcFolderUri, st.gbcRomList) { r -> _uiState.update { it.copy(gbcRomList = r) } },
                SyncTarget("Super Nintendo", "snes", st.selectedSnesFolderUri, st.snesRomList) { r -> _uiState.update { it.copy(snesRomList = r) } },
                SyncTarget("SNES MSU-1", "snes_msu1", st.selectedSnesMsu1FolderUri, st.snesMsu1RomList) { r -> _uiState.update { it.copy(snesMsu1RomList = r) } },
                SyncTarget("Nintendo Satellaview", "satellaview", st.selectedSatellaviewFolderUri, st.satellaviewRomList) { r -> _uiState.update { it.copy(satellaviewRomList = r) } },
                SyncTarget("Sufami Turbo", "sufami", st.selectedSufamiFolderUri, st.sufamiRomList) { r -> _uiState.update { it.copy(sufamiRomList = r) } },
                SyncTarget("Sega Genesis", "genesis", st.selectedSegaGenesisFolderUri, st.segaGenesisRomList) { r -> _uiState.update { it.copy(segaGenesisRomList = r) } },
                SyncTarget("Mega Drive MSU", "megadrive_msu", st.selectedMegadriveMsuFolderUri, st.megadriveMsuRomList) { r -> _uiState.update { it.copy(megadriveMsuRomList = r) } },
                SyncTarget("Sega SG-1000", "sg1000", st.selectedSegaSg1000FolderUri, st.segaSg1000RomList) { r -> _uiState.update { it.copy(segaSg1000RomList = r) } },
                SyncTarget("Sega Master System", "sms", st.selectedSegaMasterSystemFolderUri, st.segaMasterSystemRomList) { r -> _uiState.update { it.copy(segaMasterSystemRomList = r) } },
                SyncTarget("Sega Game Gear", "gamegear", st.selectedSegaGameGearFolderUri, st.segaGameGearRomList) { r -> _uiState.update { it.copy(segaGameGearRomList = r) } },
                SyncTarget("PC Engine", "pce", st.selectedPceFolderUri, st.pceRomList) { r -> _uiState.update { it.copy(pceRomList = r) } },
                SyncTarget("PC Engine CD", "pcenginecd", st.selectedPceCdFolderUri, st.pceCdRomList) { r -> _uiState.update { it.copy(pceCdRomList = r) } },
                SyncTarget("SuperGrafx", "supergrafx", st.selectedSgxFolderUri, st.sgxRomList) { r -> _uiState.update { it.copy(sgxRomList = r) } },
                SyncTarget("Neo Geo Pocket", "ngp", st.selectedNgpFolderUri, st.ngpRomList) { r -> _uiState.update { it.copy(ngpRomList = r) } },
                SyncTarget("Neo Geo Pocket Color", "ngpc", st.selectedNgpcFolderUri, st.ngpcRomList) { r -> _uiState.update { it.copy(ngpcRomList = r) } },
                SyncTarget("WonderSwan", "wonderswan", st.selectedWsFolderUri, st.wsRomList) { r -> _uiState.update { it.copy(wsRomList = r) } },
                SyncTarget("WonderSwan Color", "wonderswancolor", st.selectedWscFolderUri, st.wscRomList) { r -> _uiState.update { it.copy(wscRomList = r) } },
                SyncTarget("Atari 2600", "atari2600", st.selectedAtari2600FolderUri, st.atari2600RomList) { r -> _uiState.update { it.copy(atari2600RomList = r) } },
                SyncTarget("Atari 5200", "atari5200", st.selectedAtari5200FolderUri, st.atari5200RomList) { r -> _uiState.update { it.copy(atari5200RomList = r) } },
                SyncTarget("Atari 7800", "atari7800", st.selectedAtari7800FolderUri, st.atari7800RomList) { r -> _uiState.update { it.copy(atari7800RomList = r) } },
                SyncTarget("Atari Lynx", "lynx", st.selectedAtariLynxFolderUri, st.atariLynxRomList) { r -> _uiState.update { it.copy(atariLynxRomList = r) } },
                SyncTarget("Capcom CPS1", "cps1", st.selectedCps1FolderUri, st.cps1RomList) { r -> _uiState.update { it.copy(cps1RomList = r) } },
                SyncTarget("Capcom CPS2", "cps2", st.selectedCps2FolderUri, st.cps2RomList) { r -> _uiState.update { it.copy(cps2RomList = r) } },
                SyncTarget("Capcom CPS3", "cps3", st.selectedCps3FolderUri, st.cps3RomList) { r -> _uiState.update { it.copy(cps3RomList = r) } },
                SyncTarget("Nintendo 64", "n64", st.selectedN64FolderUri, st.n64RomList) { r -> _uiState.update { it.copy(n64RomList = r) } },
                SyncTarget("Sony PlayStation", "psx", st.selectedPsxFolderUri, st.psxRomList) { r -> _uiState.update { it.copy(psxRomList = r) } },
                SyncTarget("Sega Saturn", "saturn", st.selectedSaturnFolderUri, st.saturnRomList) { r -> _uiState.update { it.copy(saturnRomList = r) } },
                SyncTarget("Sega Dreamcast", "dreamcast", st.selectedDreamcastFolderUri, st.dreamcastRomList) { r -> _uiState.update { it.copy(dreamcastRomList = r) } },
                SyncTarget("Nintendo DS", "nds", st.selectedNdsFolderUri, st.ndsRomList) { r -> _uiState.update { it.copy(ndsRomList = r) } },
                SyncTarget("SNK Neo Geo", "neogeo", st.selectedNeoGeoFolderUri, st.neoGeoRomList) { r -> _uiState.update { it.copy(neoGeoRomList = r) } },
                SyncTarget("SNK Neo Geo CD", "neogeocd", st.selectedNeoGeoCdFolderUri, st.neoGeoCdRomList) { r -> _uiState.update { it.copy(neoGeoCdRomList = r) } },
                SyncTarget("Sega NAOMI", "naomi", st.selectedNaomiFolderUri, st.naomiRomList) { r -> _uiState.update { it.copy(naomiRomList = r) } },
                SyncTarget("Sega NAOMI 2", "naomi2", st.selectedNaomi2FolderUri, st.naomi2RomList) { r -> _uiState.update { it.copy(naomi2RomList = r) } },
                SyncTarget("Sammy Atomiswave", "atomiswave", st.selectedAtomiswaveFolderUri, st.atomiswaveRomList) { r -> _uiState.update { it.copy(atomiswaveRomList = r) } },
                SyncTarget("Nintendo GameCube", "gc", st.selectedGcFolderUri, st.gcRomList) { r -> _uiState.update { it.copy(gcRomList = r) } },
                SyncTarget("Nintendo GameCube HD", "gchd", st.selectedGchdFolderUri, st.gchdRomList) { r -> _uiState.update { it.copy(gchdRomList = r) } },
                SyncTarget("Sega Triforce", "triforce", st.selectedTriforceFolderUri, st.triforceRomList) { r -> _uiState.update { it.copy(triforceRomList = r) } },
                SyncTarget("Nintendo Wii", "wii", st.selectedWiiFolderUri, st.wiiRomList) { r -> _uiState.update { it.copy(wiiRomList = r) } },
                SyncTarget("Nintendo 3DS", "n3ds", st.selectedN3dsFolderUri, st.n3dsRomList) { r -> _uiState.update { it.copy(n3dsRomList = r) } },
                SyncTarget("Sony PSP", "psp", st.selectedPspFolderUri, st.pspRomList) { r -> _uiState.update { it.copy(pspRomList = r) } }
            )

            val activeTargets = if (normalizedFilterIds == null) {
                systemsToSync
            } else {
                systemsToSync.filter { it.systemId.lowercase() in normalizedFilterIds }
            }

            var writtenCount = 0
            var systemsCount = 0
            var anyFolderFound = false
            var totalAdded = 0
            var totalRemoved = 0
            val refreshCountsMap = _uiState.value.systemGameCounts.toMutableMap()
            val repository = GamelistRepository()

            val initialProgressMsg = when {
                !isSelectiveRefresh -> "Iniciando revisión de biblioteca y gamelist.xml..."
                activeTargets.size == 1 -> "Escaneando cambios en ${activeTargets.first().displayName}..."
                else -> "Revisando ${activeTargets.size} sistemas seleccionados..."
            }
            withContext(Dispatchers.Main) {
                onProgress(initialProgressMsg)
            }

            for (target in activeTargets) {
                val sysDisplayName = target.displayName
                val sysId = target.systemId
                val configuredUri = target.uri?.takeIf { SystemPathResolver.isUriValidForSystem(it, sysId) }
                val targetUri = configuredUri ?: SystemPathResolver.getRomDirectoryUri(context, sysId)
                BoxartManager.registerConfiguredFolderUri(sysId, targetUri?.toString())
                _uiState.update { current -> updateSelectedFolderUriForSystem(sysId, targetUri, current) }

                val systemDir = if (targetUri != null) {
                    try { BoxartManager.resolveDirectoryFromUri(targetUri) } catch (_: Exception) { null }
                } else {
                    SystemPathResolver.getRomDirectory(context, sysId, autoCreate = false)
                }

                val folderActuallyExists = (systemDir != null && systemDir.exists() && systemDir.isDirectory) ||
                    (systemDir == null && targetUri != null)

                if (folderActuallyExists) {
                    anyFolderFound = true
                    withContext(Dispatchers.Main) {
                        onProgress("Escaneando cambios en $sysDisplayName...")
                    }
                    _uiState.update { it.copy(scanningStatusMessage = "Escaneando $sysDisplayName...") }

                    val scanned = if (sysId == "gchd") {
                        GameCubeHdHelper.scanGameCubeHdRoms(
                            context,
                            targetUri,
                            systemDir,
                            _uiState.value.gcRomList,
                            _uiState.value.selectedGcFolderUri
                        )
                    } else if (systemDir != null && systemDir.exists() && systemDir.canRead()) {
                        romManager.scanPhysicalDirFast(systemDir, overrideSystemTag = sysDisplayName)
                    } else if (targetUri != null) {
                        romManager.scanFolder(targetUri, forceRefresh = true, overrideSystemTag = sysDisplayName)
                    } else {
                        emptyList()
                    }

                    var filteredScanned = if (sysId == "gchd") scanned else filterAndTagSystemRoms(sysId, sysDisplayName, scanned, systemDir, targetUri)
                    if (sysId != "gchd") {
                        filteredScanned = scanAdditionalSystemDirsForMergedRoms(context, sysId, sysDisplayName, targetUri, filteredScanned, forceRefresh = true)
                    }

                    // Calcular juegos añadidos o eliminados respecto a la lista anterior
                    val prevKeys = target.previousList.map { it.fileName.lowercase() }.toSet()
                    val currKeys = filteredScanned.map { it.fileName.lowercase() }.toSet()
                    totalAdded += (currKeys - prevKeys).size
                    totalRemoved += (prevKeys - currKeys).size

                    var syncedRoms = filteredScanned
                    if (filteredScanned.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            onProgress("Sincronizando gamelist.xml de $sysDisplayName (${filteredScanned.size} juegos)...")
                        }
                        try {
                            val syncedEntries = repository.syncRomsListToGamelist(
                                context = context,
                                systemId = sysId,
                                systemUri = targetUri,
                                systemDir = systemDir,
                                roms = filteredScanned,
                                forceOverwrite = true
                            )
                            if (syncedEntries.isNotEmpty()) {
                                writtenCount += syncedEntries.size
                                systemsCount++
                                syncedRoms = applySyncedGamelistTitles(filteredScanned, syncedEntries)
                            }
                        } catch (e: Exception) {
                            Log.e("RetroEMU", "Error generando gamelist para $sysId: ${e.message}", e)
                        }
                        target.updater(syncedRoms)
                        scrapeBoxartsInBackground(syncedRoms, sysId)
                    } else {
                        try {
                            repository.syncRomsListToGamelist(
                                context = context,
                                systemId = sysId,
                                systemUri = targetUri,
                                systemDir = systemDir,
                                roms = emptyList(),
                                forceOverwrite = true
                            )
                        } catch (_: Exception) {}
                        target.updater(emptyList())
                    }
                    if (sysId == "genesis" && SystemPathResolver.getRomDirectoryUri(context, "megadrive_msu") == null) {
                        rescueEmbeddedMdMsuFromGenesis(systemDir, targetUri, refreshCountsMap)
                    }

                    refreshCountsMap[sysId] = syncedRoms.size
                    refreshCountsMap[sysDisplayName] = syncedRoms.size
                    when (sysId.lowercase()) {
                        "neogeo" -> refreshCountsMap["NEOGEO"] = syncedRoms.size
                        "neogeocd" -> {
                            refreshCountsMap["NEOCD"] = syncedRoms.size
                            refreshCountsMap["neocd"] = syncedRoms.size
                            refreshCountsMap["NEOGEOCD"] = syncedRoms.size
                        }
                        "naomi" -> refreshCountsMap["NAOMI"] = syncedRoms.size
                        "naomi2" -> {
                            refreshCountsMap["NAOMI2"] = syncedRoms.size
                            refreshCountsMap["naomi2"] = syncedRoms.size
                        }
                        "atomiswave" -> refreshCountsMap["ATOMISWAVE"] = syncedRoms.size
                        "gc" -> {
                            refreshCountsMap["GC"] = syncedRoms.size
                            refreshCountsMap["gc"] = syncedRoms.size
                            refreshCountsMap["GAMECUBE"] = syncedRoms.size
                        }
                        "gchd" -> {
                            refreshCountsMap["GCHD"] = syncedRoms.size
                            refreshCountsMap["gchd"] = syncedRoms.size
                            refreshCountsMap["GAMECUBE_HD"] = syncedRoms.size
                        }
                        "triforce" -> {
                            refreshCountsMap["TRIFORCE"] = syncedRoms.size
                            refreshCountsMap["triforce"] = syncedRoms.size
                            refreshCountsMap["SEGA_TRIFORCE"] = syncedRoms.size
                        }
                        "megadrive_msu" -> {
                            refreshCountsMap["MEGADRIVE_MSU"] = syncedRoms.size
                            refreshCountsMap["MD_MSU"] = syncedRoms.size
                            refreshCountsMap["megadrive_msu"] = syncedRoms.size
                        }
                        "satellaview" -> {
                            refreshCountsMap["SATELLAVIEW"] = syncedRoms.size
                            refreshCountsMap["satellaview"] = syncedRoms.size
                            refreshCountsMap["BS-X"] = syncedRoms.size
                        }
                        "sufami" -> {
                            refreshCountsMap["SUFAMI"] = syncedRoms.size
                            refreshCountsMap["sufami"] = syncedRoms.size
                        }
                        "pcenginecd" -> {
                            refreshCountsMap["PCECD"] = syncedRoms.size
                            refreshCountsMap["pcenginecd"] = syncedRoms.size
                            refreshCountsMap["pcecd"] = syncedRoms.size
                        }
                        "wii" -> {
                            refreshCountsMap["WII"] = syncedRoms.size
                            refreshCountsMap["wii"] = syncedRoms.size
                        }
                        "n3ds", "3ds" -> {
                            refreshCountsMap["3DS"] = syncedRoms.size
                            refreshCountsMap["3ds"] = syncedRoms.size
                            refreshCountsMap["n3ds"] = syncedRoms.size
                        }
                        "psp" -> {
                            refreshCountsMap["PSP"] = syncedRoms.size
                            refreshCountsMap["psp"] = syncedRoms.size
                        }
                    }
                } else {
                    if (sysId.equals("megadrive_msu", ignoreCase = true)) {
                        if (isSelectiveRefresh) {
                            // If user explicitly refreshed Mega Drive MSU without a dedicated folder,
                            // re-check Genesis folder for embedded Mega Drive MSU games.
                            val genUri = st.selectedSegaGenesisFolderUri?.takeIf { SystemPathResolver.isUriValidForSystem(it, "genesis") }
                                ?: SystemPathResolver.getRomDirectoryUri(context, "genesis")
                            val genDir = if (genUri != null) {
                                try { BoxartManager.resolveDirectoryFromUri(genUri) } catch (_: Exception) { null }
                            } else {
                                SystemPathResolver.getRomDirectory(context, "genesis", autoCreate = false)
                            }
                            if ((genDir != null && genDir.exists()) || genUri != null) {
                                anyFolderFound = true
                                val prevKeys = target.previousList.map { it.fileName.lowercase() }.toSet()
                                val rescued = rescueEmbeddedMdMsuFromGenesis(genDir, genUri, refreshCountsMap)
                                val currKeys = rescued.map { it.fileName.lowercase() }.toSet()
                                totalAdded += (currKeys - prevKeys).size
                                totalRemoved += (prevKeys - currKeys).size
                                writtenCount += rescued.size
                                if (rescued.isNotEmpty()) systemsCount++
                                continue
                            }
                        } else if (_uiState.value.megadriveMsuRomList.isNotEmpty()) {
                            continue
                        }
                    }
                    totalRemoved += target.previousList.size
                    refreshCountsMap[sysId] = 0
                    refreshCountsMap[sysDisplayName] = 0
                    when (sysId.lowercase()) {
                        "megadrive_msu" -> {
                            refreshCountsMap["MEGADRIVE_MSU"] = 0
                            refreshCountsMap["MD_MSU"] = 0
                            refreshCountsMap["Mega Drive MSU"] = 0
                        }
                        "pcenginecd" -> {
                            refreshCountsMap["PCECD"] = 0
                            refreshCountsMap["pcecd"] = 0
                            refreshCountsMap["PC Engine CD"] = 0
                        }
                        "satellaview" -> {
                            refreshCountsMap["SATELLAVIEW"] = 0
                            refreshCountsMap["BS-X"] = 0
                        }
                        "sufami" -> {
                            refreshCountsMap["SUFAMI"] = 0
                        }
                    }
                    target.updater(emptyList())
                }
            }

            preferences.saveSystemGameCounts(refreshCountsMap)

            _uiState.update {
                val activeList = when (it.selectedLibraryTab) {
                    LibraryTab.NES -> it.nesRomList
                    LibraryTab.GAME_BOY_ADVANCE -> it.gbaRomList
                    LibraryTab.SEGA_32X -> it.sega32xRomList
                    LibraryTab.SEGA_CD -> it.segacdRomList
                    LibraryTab.RECENTS -> it.recentRomsList
                    LibraryTab.GAME_BOY -> it.gbRomList
                    LibraryTab.GAME_BOY_COLOR -> it.gbcRomList
                    LibraryTab.SNES -> it.snesRomList
                    LibraryTab.SNES_MSU1 -> it.snesMsu1RomList
                    LibraryTab.SATELLAVIEW -> it.satellaviewRomList
                    LibraryTab.SUFAMI_TURBO -> it.sufamiRomList
                    LibraryTab.SEGA_GENESIS -> it.segaGenesisRomList
                    LibraryTab.MEGADRIVE_MSU -> it.megadriveMsuRomList
                    LibraryTab.SEGA_SG1000 -> it.segaSg1000RomList
                    LibraryTab.SEGA_MASTER_SYSTEM -> it.segaMasterSystemRomList
                    LibraryTab.SEGA_GAME_GEAR -> it.segaGameGearRomList
                    LibraryTab.PC_ENGINE -> it.pceRomList
                    LibraryTab.PC_ENGINE_CD -> it.pceCdRomList
                    LibraryTab.SUPERGRAFX -> it.sgxRomList
                    LibraryTab.NEO_GEO_POCKET -> it.ngpRomList
                    LibraryTab.NEO_GEO_POCKET_COLOR -> it.ngpcRomList
                    LibraryTab.WONDERSWAN -> it.wsRomList
                    LibraryTab.WONDERSWAN_COLOR -> it.wscRomList
                    LibraryTab.ATARI_2600 -> it.atari2600RomList
                    LibraryTab.ATARI_5200 -> it.atari5200RomList
                    LibraryTab.ATARI_7800 -> it.atari7800RomList
                    LibraryTab.ATARI_LYNX -> it.atariLynxRomList
                    LibraryTab.CPS1 -> it.cps1RomList
                    LibraryTab.CPS2 -> it.cps2RomList
                    LibraryTab.CPS3 -> it.cps3RomList
                    LibraryTab.NINTENDO_64 -> it.n64RomList
                    LibraryTab.PLAYSTATION -> it.psxRomList
                    LibraryTab.DREAMCAST -> it.dreamcastRomList
                    LibraryTab.SATURN -> it.saturnRomList
                    LibraryTab.NINTENDO_DS -> it.ndsRomList
                    LibraryTab.NEO_GEO -> it.neoGeoRomList
                    LibraryTab.NEO_GEO_CD -> it.neoGeoCdRomList
                    LibraryTab.NAOMI -> it.naomiRomList
                    LibraryTab.NAOMI_2 -> it.naomi2RomList
                    LibraryTab.ATOMISWAVE -> it.atomiswaveRomList
                    LibraryTab.GAMECUBE -> it.gcRomList
                    LibraryTab.GAMECUBE_HD -> it.gchdRomList
                    LibraryTab.TRIFORCE -> it.triforceRomList
                    LibraryTab.WII -> it.wiiRomList
                    LibraryTab.NINTENDO_3DS -> it.n3dsRomList
                    LibraryTab.SONY_PSP -> it.pspRomList
                    LibraryTab.FAVORITES -> collectFavoriteRoms(it, it.favoriteRoms)
                }
                it.copy(
                    romList = activeList,
                    systemGameCounts = refreshCountsMap,
                    isScanningLibrary = false,
                    scanningStatusMessage = null,
                    statusMessage = "Biblioteca y gamelists actualizados ($writtenCount juegos)"
                )
            }

            val currentActiveList = _uiState.value.romList
            if (currentActiveList.isNotEmpty()) {
                preloadMediaCache(currentActiveList, _uiState.value.selectedLibraryTab.name)
            }
            updateActiveSystems()
            if (totalAdded > 0 || totalRemoved > 0) {
                notifyBoxartsChanged()
            }

            withContext(Dispatchers.Main) {
                val diffSummary = buildList {
                    if (totalAdded > 0) add("+$totalAdded añadidos")
                    if (totalRemoved > 0) add("-$totalRemoved eliminados")
                }.joinToString(", ").let { if (it.isNotEmpty()) " ($it)" else " (sin altas ni bajas)" }

                if (isSelectiveRefresh) {
                    val msg = when {
                        activeTargets.size == 1 -> {
                            val singleName = activeTargets.first().displayName
                            if (anyFolderFound || totalRemoved > 0) {
                                "¡$singleName actualizado! $writtenCount juegos$diffSummary."
                            } else {
                                "No se encontró carpeta o juegos en $singleName."
                            }
                        }
                        anyFolderFound || totalRemoved > 0 -> {
                            "¡${activeTargets.size} sistemas actualizados! $writtenCount juegos en $systemsCount sistemas con ROMs$diffSummary."
                        }
                        else -> {
                            "No se encontraron carpetas ni juegos en los ${activeTargets.size} sistemas seleccionados."
                        }
                    }
                    onComplete(msg)
                } else if (systemsCount > 0 || totalRemoved > 0) {
                    onComplete("¡Biblioteca y gamelist.xml actualizados! $writtenCount juegos en $systemsCount sistemas$diffSummary.")
                } else {
                    onComplete("No se detectaron juegos. Asegúrate de configurar la Carpeta Raíz de ROMs en Rutas.")
                }
            }
        }
    }

    fun onCoresFolderSelected(treeUri: Uri) {
        romManager.takePersistablePermission(treeUri)
        _uiState.update { it.copy(selectedCoresFolderUri = treeUri) }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setLastCoresFolderUri(treeUri.toString())
            val localCores = romManager.scanCores(treeUri, _uiState.value.selectedCoreFileName)
            _uiState.update { it.copy(availableLocalCores = localCores) }
            TelemetryLogger.log("CORE_STORAGE", "Cores folder configured: $treeUri. Found ${localCores.size} cores.")
        }
    }

    fun onSelectActiveCore(core: LocalCoreItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = withContext(emulationThreadDispatcher) {
                nativeLibretro.nativeLoadCore(core.filePath)
            }
            if (success) {
                preferences.setLastCorePath(core.filePath)
                preferences.setSelectedCoreFileName(core.fileName)
                val fn = core.fileName.lowercase()
                val dn = core.displayName.lowercase()
                val currentSystemTag = _uiState.value.systemTag.uppercase()

                val isDreamcast = fn.contains("flycast") || fn.contains("reicast") || fn.contains("redream") || fn.contains("dreamcast") || dn.contains("dreamcast") || dn.contains("flycast") || currentSystemTag in listOf("DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST")
                val isPsx = fn.contains("swanstation") || fn.contains("duckstation") || fn.contains("pcsx") || fn.contains("beetle_psx") || fn.contains("mednafen_psx") || (fn.contains("psx") && !fn.contains("pce")) || dn.contains("playstation") || dn.contains("psx") || currentSystemTag in listOf("PSX", "PLAYSTATION", "PS1")
                val isN64 = fn.contains("parallel_n64") || fn.contains("mupen64plus") || fn.contains("n64") || dn.contains("nintendo 64") || dn.contains("n64") || currentSystemTag in listOf("N64", "NINTENDO64", "NINTENDO_64")
                val isSnes = fn.contains("snes") || fn.contains("bsnes") || dn.contains("snes")
                val isNes = !isSnes && (fn.contains("fceumm") || fn.contains("nestopia") || fn.contains("quicknes") || (fn.contains("nes") && !fn.contains("snes")) || (dn.contains("nes") && !dn.contains("snes")) || dn.contains("famicom"))
                val isGba = fn.contains("mgba") || fn.contains("gpsp") || fn.contains("vba") || fn.contains("gba") || dn.contains("gba") || dn.contains("advance")
                val isMegadriveMsu = currentSystemTag in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD")
                val isGenesis = fn.contains("picodrive") || fn.contains("genesis") || dn.contains("genesis") || dn.contains("32x")
                val isSmsOrGg = fn.contains("gearsystem") || dn.contains("gear")
                val isPce = fn.contains("pce") || fn.contains("mednafen_pce") || fn.contains("beetle_pce") || dn.contains("pc engine") || dn.contains("turbografx")
                val isSgx = fn.contains("supergrafx") || fn.contains("sgx")
                val isNgp = fn.contains("ngp") || dn.contains("neo geo pocket")
                val isWs = fn.contains("wswan") || fn.contains("wonderswan") || dn.contains("wonderswan")
                val isAtari2600 = fn.contains("stella") || fn.contains("2600")
                val isAtari5200 = fn.contains("a5200") || fn.contains("5200")
                val isAtari7800 = fn.contains("prosystem") || fn.contains("7800")
                val isLynx = fn.contains("handy") || fn.contains("lynx")
                val isNds = fn.contains("melon") || fn.contains("desmume") || fn.contains("nds") || dn.contains("nintendo ds") || dn.contains("melonds") || dn.contains("desmume") || currentSystemTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS")
                val isNeoGeoCd = fn.contains("neocd") || dn.contains("neo geo cd") || dn.contains("neocd") || currentSystemTag in listOf("NEOGEOCD", "NEO_GEO_CD", "NEOCD")
                val isNeoGeo = (fn.contains("fbneo") || dn.contains("neo geo")) && currentSystemTag in listOf("NEOGEO", "NEO_GEO", "NG")
                val isNaomi2 = currentSystemTag in listOf("NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2")
                val isNaomi = currentSystemTag in listOf("NAOMI", "SEGA_NAOMI", "SEGANAOMI")
                val isAtomiswave = currentSystemTag in listOf("ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE")
                val isGchd = currentSystemTag in listOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD")
                val isGc = currentSystemTag in listOf("GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE")
                val isTriforce = currentSystemTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE")
                val isWii = currentSystemTag in listOf("WII", "NINTENDO_WII", "NINTENDOWII", "RVL")
                val isPsp = fn.contains("ppsspp") || dn.contains("ppsspp") || dn.contains("psp") || currentSystemTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE")

                when {
                    isNaomi2 -> preferences.setPreferredNaomi2CoreFile(core.fileName)
                    isNaomi -> preferences.setPreferredNaomiCoreFile(core.fileName)
                    isAtomiswave -> preferences.setPreferredAtomiswaveCoreFile(core.fileName)
                    isGchd -> preferences.setPreferredGchdCoreFile(core.fileName)
                    isGc -> preferences.setPreferredGcCoreFile(core.fileName)
                    isTriforce -> preferences.setPreferredTriforceCoreFile(core.fileName)
                    isWii -> preferences.setPreferredWiiCoreFile(core.fileName)
                    isPsp -> preferences.setPreferredPspCoreFile(core.fileName)
                    isNeoGeoCd -> preferences.setPreferredNeoGeoCdCoreFile(core.fileName)
                    isNeoGeo -> preferences.setPreferredNeoGeoCoreFile(core.fileName)
                    isDreamcast -> preferences.setPreferredDreamcastCoreFile(core.fileName)
                    isPsx -> preferences.setPreferredPsxCoreFile(core.fileName)
                    isN64 -> preferences.setPreferredN64CoreFile(core.fileName)
                    isNds -> preferences.setPreferredNdsCoreFile(core.fileName)
                    isSnes -> {
                        preferences.setPreferredSnesCoreFile(core.fileName)
                        preferences.setPreferredSnesMsu1CoreFile(core.fileName)
                    }
                    isNes -> preferences.setPreferredNesCoreFile(core.fileName)
                    isGba -> preferences.setPreferredGbaCoreFile(core.fileName)
                    isMegadriveMsu -> preferences.setPreferredMegadriveMsuCoreFile(core.fileName)
                    isGenesis -> preferences.setPreferredGenesisCoreFile(core.fileName)
                    isSmsOrGg -> {
                        preferences.setPreferredSg1000CoreFile(core.fileName)
                        preferences.setPreferredMasterSystemCoreFile(core.fileName)
                        preferences.setPreferredGameGearCoreFile(core.fileName)
                    }
                    isPce -> preferences.setPreferredPceCoreFile(core.fileName)
                    isSgx -> preferences.setPreferredSgxCoreFile(core.fileName)
                    isNgp -> {
                        preferences.setPreferredNgpCoreFile(core.fileName)
                        preferences.setPreferredNgpcCoreFile(core.fileName)
                    }
                    isWs -> {
                        preferences.setPreferredWsCoreFile(core.fileName)
                        preferences.setPreferredWscCoreFile(core.fileName)
                    }
                    isAtari2600 -> preferences.setPreferredAtari2600CoreFile(core.fileName)
                    isAtari5200 -> preferences.setPreferredAtari5200CoreFile(core.fileName)
                    isAtari7800 -> preferences.setPreferredAtari7800CoreFile(core.fileName)
                    isLynx -> preferences.setPreferredAtariLynxCoreFile(core.fileName)
                    else -> {
                        if (currentSystemTag == "GBC") {
                            preferences.setPreferredGbcCoreFile(core.fileName)
                        } else {
                            preferences.setPreferredGbCoreFile(core.fileName)
                        }
                    }
                }
                updateCoreInfo()
                val updatedCores = romManager.scanCores(_uiState.value.selectedCoresFolderUri, core.fileName)
                _uiState.update {
                    it.copy(
                        selectedCoreFileName = core.fileName,
                        availableLocalCores = updatedCores,
                        statusMessage = "Núcleo activo: ${core.displayName}"
                    )
                }
                TelemetryLogger.log("CORE", "Selected and loaded active core: ${core.displayName} (${core.filePath})")
            } else {
                val lastErr = nativeLibretro.nativeGetLastError().ifBlank { "Error desconocido al ejecutar dlopen" }
                TelemetryLogger.logError("CORE", "Failed to load core: ${core.filePath} ($lastErr)")
                _uiState.update { it.copy(statusMessage = "Error al cargar ${core.displayName}: $lastErr") }
            }
        }
    }

    private suspend fun ensureInitialized() {
        try {
            initJob.join()
        } catch (e: Exception) {
            TelemetryLogger.logError("INIT", "Init job synchronization error", e)
        }
    }

    fun resolveSystemFromPath(pathOrUri: String, extOverride: String? = null): String? {
        return SystemPathResolver.resolveSystemFromPath(pathOrUri, extOverride)
    }

    fun dismissStartupSplash() {
        val keepBg = _uiState.value.continuePreloadInBackground && _uiState.value.isBackgroundLibraryPreloadActive
        if (!keepBg) {
            startupPreloadJob?.cancel()
            startupPreloadJob = null
        }
        updateActiveSystems()
        _uiState.update {
            it.copy(
                startupProgress = if (keepBg) it.startupProgress else 1.0f,
                startupFlags = it.startupFlags.copy(
                    isBackgroundLibraryPreloadActive = keepBg,
                    isStartupPreloadStoppedOnDemand = !keepBg && it.isStartupPreloadStoppedOnDemand
                ),
                isAppInitializing = false
            )
        }
    }

    fun onExternalRomLaunched(uri: Uri, extraSystemTag: String? = null) {
        val rawTitle = try {
            val decoded = Uri.decode(uri.toString())
            val lastSegment = decoded.substringAfterLast('/').substringBefore('?')
            if (lastSegment.isNotBlank()) {
                val base = lastSegment.substringBeforeLast('.')
                base.replace("_", " ").trim()
            } else ""
        } catch (_: Exception) { "" }

        val directFile = try { romManager.resolveUriToFile(uri) } catch (_: Exception) { null }
        // 1. Evaluar SIEMPRE la carpeta contenedora (/dreamcast/, /dc/, /psx/, /segacd/, /pce/, /saturn/) antes que cualquier extensión
        val folderDetectedSys = SystemPathResolver.resolveFolderSystemFromPath(directFile?.absolutePath ?: "")
            ?: SystemPathResolver.resolveFolderSystemFromPath(uri.toString())

        val detectedSys = folderDetectedSys
            ?: extraSystemTag?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
                SystemPathResolver.resolveFolderSystemFromPath("/$raw/") ?: raw.uppercase()
            }
            ?: resolveSystemFromPath(directFile?.absolutePath ?: uri.toString())
            ?: ""

        _uiState.update { 
            it.copy(
                isAppInitializing = false, 
                isLaunchingExternalRom = true,
                currentGameTitle = rawTitle.ifBlank { it.currentGameTitle },
                systemTag = if (detectedSys.isNotBlank()) detectedSys else it.systemTag
            ) 
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                ensureInitialized()
                val effectiveExtraSystem = folderDetectedSys ?: extraSystemTag?.takeIf { it.isNotBlank() } ?: detectedSys.takeIf { it.isNotBlank() }
                TelemetryLogger.log("INTENT", "Handling external launch intent for URI: $uri (ExtraSystem: $extraSystemTag, ResolvedSystem: $effectiveExtraSystem)")
                val parsedRom = romManager.parseSingleRom(uri, effectiveExtraSystem)
                if (parsedRom != null) {
                    val savesStatus = getRomSavesStatus(parsedRom)
                    if (savesStatus.availableSlots.isNotEmpty()) {
                        TelemetryLogger.log("INTENT", "External launch detected existing savestates for ${parsedRom.fileName}. Prompting resume.")
                        _uiState.update {
                            it.copy(
                                pendingExternalResumeStatus = savesStatus,
                                showExternalResumeDialog = true,
                                isLaunchingExternalRom = false
                            )
                        }
                    } else {
                        TelemetryLogger.log("INTENT", "External launch with no prior savestates. Starting ${parsedRom.fileName} directly.")
                        loadRom(parsedRom, StartGameMode.NORMAL, isExternalLaunch = true)
                    }
                } else {
                    TelemetryLogger.logError("ROM", "Unsupported or invalid single ROM format for external launch: $uri")
                    _uiState.update { it.copy(statusMessage = "Formato de ROM no compatible: $uri", isLaunchingExternalRom = false) }
                }
            } catch (e: Throwable) {
                TelemetryLogger.logError("INTENT", "Crash / Error during external ROM launch for $uri", e)
                _uiState.update { it.copy(statusMessage = "Error al iniciar ROM externa: ${e.message}", isLaunchingExternalRom = false) }
            }
        }
    }

    fun dismissExternalResumeDialog() {
        _uiState.update {
            it.copy(
                showExternalResumeDialog = false,
                pendingExternalResumeStatus = null
            )
        }
    }

    fun confirmExternalResumeWithMode(startMode: StartGameMode, slot: Int? = null) {
        val status = _uiState.value.pendingExternalResumeStatus
        _uiState.update {
            it.copy(
                showExternalResumeDialog = false,
                pendingExternalResumeStatus = null
            )
        }
        if (status != null) {
            loadRom(status.rom, startMode, slot, isExternalLaunch = true)
        }
    }

    fun confirmInGameResumeWithMode(startMode: StartGameMode, slot: Int? = null) {
        val currentRom = _uiState.value.currentGameRom
        if (currentRom != null) {
            when (startMode) {
                StartGameMode.LOAD_SAVESTATE -> {
                    _uiState.update {
                        it.copy(
                            showInGameResumeDialog = false,
                            inGameResumeStatus = null
                        )
                    }
                    if (slot != null) {
                        loadStateFromSlot(slot)
                    } else {
                        _uiState.update { it.copy(isPaused = false) }
                    }
                }
                StartGameMode.FRESH_START -> {
                    _uiState.update {
                        it.copy(
                            showInGameResumeDialog = false,
                            inGameResumeStatus = null
                        )
                    }
                    if (currentSessionFramesExecuted <= 0L) {
                        // Game was just freshly loaded into the core and is still paused at Frame 0:
                        // unpause directly without tearing down/rebuilding 3D hardware contexts via nativeReset().
                        _uiState.update { it.copy(isPaused = false) }
                    } else {
                        viewModelScope.launch(emulationThreadDispatcher) {
                            try {
                                nativeLibretro.nativeReset()
                                nativeLibretro.nativeRunFrame()
                                if (!nativeLibretro.nativeIsHwRenderActive() || !nativeLibretro.nativeHasSurface()) {
                                    nativeLibretro.nativeRenderToBitmap(frameBitmap)
                                    _currentBitmap.value = frameBitmap
                                    _frameTick.value++
                                }
                            } catch (e: Exception) {
                                TelemetryLogger.logError("GAME", "Error resetting for fresh start", e)
                            } finally {
                                _uiState.update { it.copy(isPaused = false) }
                            }
                        }
                    }
                }
                StartGameMode.NORMAL, StartGameMode.CONFIRMED_NORMAL -> {
                    _uiState.update {
                        it.copy(
                            showInGameResumeDialog = false,
                            inGameResumeStatus = null,
                            isPaused = false
                        )
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    showInGameResumeDialog = false,
                    inGameResumeStatus = null,
                    isPaused = false
                )
            }
        }
    }

    fun dismissInGameResumeDialog() {
        _uiState.update {
            it.copy(
                showInGameResumeDialog = false,
                inGameResumeStatus = null,
                isPaused = false
            )
        }
    }

    fun loadCoreFromPath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = withContext(emulationThreadDispatcher) {
                nativeLibretro.nativeLoadCore(path)
            }
            if (success) {
                val fileName = File(path).name
                preferences.setLastCorePath(path)
                preferences.setSelectedCoreFileName(fileName)
                updateCoreInfo()
                refreshAvailableCores()
                TelemetryLogger.log("CORE", "Successfully loaded Libretro dynamic core from: $path ($fileName)")
                _uiState.update {
                    it.copy(
                        selectedCoreFileName = fileName,
                        statusMessage = "Núcleo Libretro cargado: $fileName"
                    )
                }
            } else {
                val lastErr = nativeLibretro.nativeGetLastError().ifBlank { "Error desconocido al ejecutar dlopen" }
                TelemetryLogger.logError("CORE", "nativeLoadCore failed for: $path ($lastErr)")
                _uiState.update { it.copy(statusMessage = "Error al cargar núcleo Libretro (.so): $lastErr") }
            }
        }
    }

    fun downloadAndUpdateCore(coreOption: CoreDownloadOption) {
        viewModelScope.launch {
            val wasInstalled = coreOption.isInstalled
            val actionName = if (wasInstalled) "Actualizando" else "Instalando"
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    getApplication(),
                    if (wasInstalled) "Comprobando y actualizando núcleo ${coreOption.displayName}..." else "Descargando núcleo ${coreOption.displayName}...",
                    Toast.LENGTH_SHORT
                ).show()
            }
            _uiState.update { it.copy(statusMessage = "$actionName núcleo ${coreOption.displayName}...") }

            val result = coreUpdater.downloadOrUpdateCore(coreOption)
            result.onSuccess { corePath ->
                refreshAvailableCores()
                val successMessage = if (wasInstalled) {
                    "✓ Núcleo ${coreOption.displayName} actualizado a la versión más reciente"
                } else {
                    "✓ Núcleo ${coreOption.displayName} instalado correctamente"
                }
                _uiState.update { it.copy(statusMessage = successMessage) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(getApplication(), successMessage, Toast.LENGTH_LONG).show()
                }

                if (!_uiState.value.isGameLoaded || _uiState.value.selectedCoreFileName == null) {
                    loadCoreFromPath(corePath)
                }
            }.onFailure { err ->
                val errorMsg = "Error al actualizar ${coreOption.displayName}: ${err.localizedMessage ?: "No se pudo conectar con Libretro"}"
                _uiState.update { it.copy(statusMessage = errorMsg) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(getApplication(), errorMsg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun deleteCore(coreFileName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val isActive = _uiState.value.selectedCoreFileName.equals(coreFileName, ignoreCase = true) ||
                _uiState.value.coreInfo.name.contains(coreFileName.removeSuffix(".so"), ignoreCase = true)
            if (isActive) {
                try { nativeLibretro.nativeUnloadGame() } catch (_: Exception) {}
                try { nativeLibretro.nativeUnloadCore() } catch (_: Exception) {}
                preferences.setSelectedCoreFileName(null)
                preferences.setLastCorePath(null)
            }
            val deleted = coreUpdater.deleteCore(coreFileName)
            if (deleted) {
                if (isActive) {
                    updateCoreInfo()
                }
                refreshAvailableCores()
                TelemetryLogger.log("CORE", "Núcleo eliminado con éxito: $coreFileName")
                _uiState.update { it.copy(statusMessage = "Núcleo '$coreFileName' eliminado correctamente") }
            } else {
                refreshAvailableCores()
                TelemetryLogger.logError("CORE", "No se pudo eliminar el núcleo: $coreFileName")
                _uiState.update { it.copy(statusMessage = "Error al eliminar el núcleo $coreFileName") }
            }
        }
    }

    fun addRecentRom(rom: RomItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val extLower = rom.extension.lowercase().trimStart('.').ifBlank {
                rom.fileName.substringAfterLast('.', "").lowercase()
            }
            val rawTag = if (!rom.systemTag.isNullOrBlank()) {
                rom.systemTag
            } else {
                getSystemFolderTag(rom)
            }
            val resolvedTag = when {
                rawTag.uppercase() in setOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD", "NINTENDO GAMECUBE HD") -> "GCHD"
                rawTag.uppercase() in setOf("GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE", "NINTENDO_GAMECUBE") -> "GC"
                rawTag.uppercase() in setOf("NEOGEO", "NEO_GEO", "NEO GEO", "SNK NEO GEO", "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO GEO CD", "SNK NEO GEO CD") -> {
                    if (extLower in setOf("chd", "cue", "ccd", "iso")) "NEOCD"
                    else if (extLower in setOf("zip", "7z", "neo")) "NEOGEO"
                    else if (rawTag.uppercase().contains("CD")) "NEOCD"
                    else "NEOGEO"
                }
                else -> rawTag
            }
            val finalRom = rom.copy(systemTag = resolvedTag)
            val currentRecents = _uiState.value.recentRomsList.toMutableList()
            currentRecents.removeAll {
                val sameRom = it.fileName.equals(finalRom.fileName, ignoreCase = true) ||
                        it.uri.toString() == finalRom.uri.toString()
                val itSys = (it.systemTag ?: "").uppercase()
                val finalSys = resolvedTag.uppercase()
                if ((itSys == "GC" || itSys == "GCHD") && (finalSys == "GC" || finalSys == "GCHD")) {
                    sameRom && itSys == finalSys
                } else {
                    sameRom
                }
            }
            currentRecents.add(0, finalRom)
            val updated = currentRecents.take(20)
            _uiState.update { it.copy(recentRomsList = updated) }
            val json = serializeRomItems(updated)
            preferences.setRecentRomsJson(json)
            UserConfigExtensions.exportRecents(getApplication(), _uiState.value.selectedUserConfigFolderUri?.toString(), json)
        }
    }

    private fun serializeRomItems(items: List<RomItem>): String {
        val array = org.json.JSONArray()
        for (item in items) {
            val obj = org.json.JSONObject().apply {
                put("uri", item.uri.toString())
                put("fileName", item.fileName)
                put("internalTitle", item.internalTitle)
                put("sizeBytes", item.sizeBytes)
                put("isColor", item.isColor)
                put("extension", item.extension)
                put("systemTag", item.systemTag ?: "")
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun deserializeRomItems(jsonStr: String?): List<RomItem> {
        if (jsonStr.isNullOrBlank()) return emptyList()
        val list = mutableListOf<RomItem>()
        try {
            val array = org.json.JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val uriStr = obj.optString("uri", "")
                if (uriStr.isNotBlank()) {
                    var sysTag = obj.optString("systemTag", "").ifBlank { null }
                    val fileName = obj.optString("fileName", "")
                    val ext = obj.optString("extension", "")
                    val extLower = ext.lowercase().trimStart('.').ifBlank { fileName.substringAfterLast('.', "").lowercase() }
                    val uri = Uri.parse(uriStr)
                    val rawRom = RomItem(
                        uri = uri,
                        fileName = fileName,
                        internalTitle = obj.optString("internalTitle", ""),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        isColor = obj.optBoolean("isColor", false),
                        extension = ext,
                        systemTag = sysTag ?: ""
                    )
                    // If tag is missing or defaulted to GB when the ROM is actually from another system, re-detect
                    if (sysTag.isNullOrBlank() || (sysTag.equals("gb", ignoreCase = true) && !ext.equals("gb", ignoreCase = true))) {
                        sysTag = BoxartManager.getSystemFolderTag(rawRom, null)
                    }
                    if (sysTag != null && sysTag.uppercase() in setOf("NEOGEO", "NEO_GEO", "NEO GEO", "SNK NEO GEO", "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO GEO CD", "SNK NEO GEO CD")) {
                        sysTag = if (extLower in setOf("chd", "cue", "ccd", "iso")) "NEOCD"
                        else if (extLower in setOf("zip", "7z", "neo")) "NEOGEO"
                        else if (sysTag.uppercase().contains("CD")) "NEOCD"
                        else "NEOGEO"
                    }
                    list.add(rawRom.copy(systemTag = sysTag ?: ""))
                }
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("RECENTS", "Error deserializing recents JSON", e)
        }
        return list
    }

    private fun parseSystemGameCountsJson(jsonStr: String?): Map<String, Int> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        val map = mutableMapOf<String, Int>()
        try {
            val json = org.json.JSONObject(jsonStr)
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = json.optInt(key, 0)
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("SETTINGS", "Error deserializing system game counts JSON", e)
        }
        return map
    }

    fun setAddExternalLaunchesToRecents(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAddExternalLaunchesToRecents(enabled)
        }
        _uiState.update { it.copy(addExternalLaunchesToRecents = enabled) }
    }

    fun setDownloadBezelOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDownloadBezelOnLaunch(enabled)
        }
        _uiState.update { it.copy(downloadBezelOnLaunch = enabled) }
        val currentRom = _uiState.value.currentGameRom
        if (enabled && _uiState.value.isGameLoaded && currentRom != null && _uiState.value.bezelLoadingMode != "system_only") {
            startBezelResolutionAndRetry(currentRom, _uiState.value.systemTag)
        }
    }

    fun setShowMarqueeInsteadOfName(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setShowMarqueeInsteadOfName(enabled)
        }
        _uiState.update { it.copy(showMarqueeInsteadOfName = enabled) }
    }

    fun setDisableMediaLoading(enabled: Boolean) {
        BoxartManager.disableMediaLoading = enabled
        _uiState.update { it.copy(disableMediaLoading = enabled) }
        viewModelScope.launch {
            preferences.setDisableMediaLoading(enabled)
            notifyBoxartsChanged()
        }
    }

    fun setLoadGlobalOperationsOnSetup(enabled: Boolean) {
        _uiState.update { it.copy(loadGlobalOperationsOnSetup = enabled) }
    }

    fun setPreloadLibrariesOnStartup(enabled: Boolean) {
        _uiState.update {
            it.copy(
                preloadLibrariesOnStartup = enabled,
                statusMessage = if (enabled) {
                    "Precarga simultánea de gamelists y bibliotecas activada"
                } else {
                    "Precarga simultánea de bibliotecas desactivada"
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setPreloadLibrariesOnStartup(enabled)
            if (enabled && !_uiState.value.isAppInitializing) {
                prewarmAllLoadedLibraries()
            }
        }
    }

    private fun detailTagForLibraryTab(tab: LibraryTab): String? = when (tab) {
        LibraryTab.NES -> "NES"
        LibraryTab.GAME_BOY_ADVANCE -> "GBA"
        LibraryTab.SEGA_32X -> "32X"
        LibraryTab.SEGA_CD -> "SEGACD"
        LibraryTab.GAME_BOY -> "GB"
        LibraryTab.GAME_BOY_COLOR -> "GBC"
        LibraryTab.SNES -> "SNES"
        LibraryTab.SNES_MSU1 -> "MSU1"
        LibraryTab.SATELLAVIEW -> "SATELLAVIEW"
        LibraryTab.SUFAMI_TURBO -> "SUFAMI"
        LibraryTab.MEGADRIVE_MSU -> "MEGADRIVE_MSU"
        LibraryTab.SEGA_GENESIS -> "MD"
        LibraryTab.SEGA_MASTER_SYSTEM -> "SMS"
        LibraryTab.SEGA_SG1000 -> "SG1000"
        LibraryTab.SEGA_GAME_GEAR -> "GG"
        LibraryTab.PC_ENGINE -> "PCE"
        LibraryTab.PC_ENGINE_CD -> "PCECD"
        LibraryTab.SUPERGRAFX -> "SGX"
        LibraryTab.NEO_GEO_POCKET -> "NGP"
        LibraryTab.NEO_GEO_POCKET_COLOR -> "NGPC"
        LibraryTab.WONDERSWAN -> "WS"
        LibraryTab.WONDERSWAN_COLOR -> "WSC"
        LibraryTab.ATARI_2600 -> "ATARI2600"
        LibraryTab.ATARI_5200 -> "ATARI5200"
        LibraryTab.ATARI_7800 -> "ATARI7800"
        LibraryTab.ATARI_LYNX -> "LYNX"
        LibraryTab.CPS1 -> "CPS1"
        LibraryTab.CPS2 -> "CPS2"
        LibraryTab.CPS3 -> "CPS3"
        LibraryTab.NINTENDO_64 -> "N64"
        LibraryTab.PLAYSTATION -> "PSX"
        LibraryTab.DREAMCAST -> "DREAMCAST"
        LibraryTab.SATURN -> "SATURN"
        LibraryTab.NINTENDO_DS -> "NDS"
        LibraryTab.NINTENDO_3DS -> "3DS"
        LibraryTab.SONY_PSP -> "PSP"
        LibraryTab.NEO_GEO -> "NEOGEO"
        LibraryTab.NEO_GEO_CD -> "NEOGEOCD"
        LibraryTab.NAOMI -> "NAOMI"
        LibraryTab.NAOMI_2 -> "NAOMI2"
        LibraryTab.ATOMISWAVE -> "ATOMISWAVE"
        LibraryTab.GAMECUBE -> "GC"
        LibraryTab.GAMECUBE_HD -> "GCHD"
        LibraryTab.TRIFORCE -> "TRIFORCE"
        LibraryTab.WII -> "WII"
        LibraryTab.RECENTS -> "RECENTS"
        LibraryTab.FAVORITES -> "FAVORITES"
    }

    private fun wheelLogoTagForLibraryTab(tab: LibraryTab): String? = when (tab) {
        LibraryTab.SEGA_GENESIS -> "MEGADRIVE"
        LibraryTab.SEGA_MASTER_SYSTEM -> "MASTERSYSTEM"
        LibraryTab.SEGA_GAME_GEAR -> "GAMEGEAR"
        LibraryTab.SUPERGRAFX -> "SUPERGRAFX"
        LibraryTab.WONDERSWAN -> "wonderswan"
        LibraryTab.WONDERSWAN_COLOR -> "wonderswancolor"
        else -> detailTagForLibraryTab(tab)
    }

    private fun systemIdForLibraryTab(tab: LibraryTab): String? = when (tab) {
        LibraryTab.NES -> "nes"
        LibraryTab.GAME_BOY_ADVANCE -> "gba"
        LibraryTab.SEGA_32X -> "sega32x"
        LibraryTab.SEGA_CD -> "segacd"
        LibraryTab.GAME_BOY -> "gb"
        LibraryTab.GAME_BOY_COLOR -> "gbc"
        LibraryTab.SNES -> "snes"
        LibraryTab.SNES_MSU1 -> "snes_msu1"
        LibraryTab.SATELLAVIEW -> "satellaview"
        LibraryTab.SUFAMI_TURBO -> "sufami"
        LibraryTab.SEGA_GENESIS -> "genesis"
        LibraryTab.MEGADRIVE_MSU -> "megadrive_msu"
        LibraryTab.SEGA_SG1000 -> "sg1000"
        LibraryTab.SEGA_MASTER_SYSTEM -> "sms"
        LibraryTab.SEGA_GAME_GEAR -> "gamegear"
        LibraryTab.PC_ENGINE -> "pce"
        LibraryTab.PC_ENGINE_CD -> "pcenginecd"
        LibraryTab.SUPERGRAFX -> "supergrafx"
        LibraryTab.NEO_GEO_POCKET -> "ngp"
        LibraryTab.NEO_GEO_POCKET_COLOR -> "ngpc"
        LibraryTab.WONDERSWAN -> "wonderswan"
        LibraryTab.WONDERSWAN_COLOR -> "wonderswancolor"
        LibraryTab.ATARI_2600 -> "atari2600"
        LibraryTab.ATARI_5200 -> "atari5200"
        LibraryTab.ATARI_7800 -> "atari7800"
        LibraryTab.ATARI_LYNX -> "lynx"
        LibraryTab.CPS1 -> "cps1"
        LibraryTab.CPS2 -> "cps2"
        LibraryTab.CPS3 -> "cps3"
        LibraryTab.NINTENDO_64 -> "n64"
        LibraryTab.PLAYSTATION -> "psx"
        LibraryTab.DREAMCAST -> "dreamcast"
        LibraryTab.SATURN -> "saturn"
        LibraryTab.NINTENDO_DS -> "nds"
        LibraryTab.NINTENDO_3DS -> "n3ds"
        LibraryTab.SONY_PSP -> "psp"
        LibraryTab.NEO_GEO -> "neogeo"
        LibraryTab.NEO_GEO_CD -> "neogeocd"
        LibraryTab.NAOMI -> "naomi"
        LibraryTab.NAOMI_2 -> "naomi2"
        LibraryTab.ATOMISWAVE -> "atomiswave"
        LibraryTab.GAMECUBE -> "gc"
        LibraryTab.GAMECUBE_HD -> "gchd"
        LibraryTab.TRIFORCE -> "triforce"
        LibraryTab.WII -> "wii"
        LibraryTab.RECENTS, LibraryTab.FAVORITES -> null
    }

    private fun romListForLibraryTab(state: EmulatorState, tab: LibraryTab): List<RomItem> = when (tab) {
        LibraryTab.NES -> state.nesRomList
        LibraryTab.GAME_BOY_ADVANCE -> state.gbaRomList
        LibraryTab.SEGA_32X -> state.sega32xRomList
        LibraryTab.SEGA_CD -> state.segacdRomList
        LibraryTab.RECENTS -> state.recentRomsList
        LibraryTab.GAME_BOY -> state.gbRomList
        LibraryTab.GAME_BOY_COLOR -> state.gbcRomList
        LibraryTab.SNES -> state.snesRomList
        LibraryTab.SNES_MSU1 -> state.snesMsu1RomList
        LibraryTab.SATELLAVIEW -> state.satellaviewRomList
        LibraryTab.SUFAMI_TURBO -> state.sufamiRomList
        LibraryTab.SEGA_GENESIS -> state.segaGenesisRomList
        LibraryTab.MEGADRIVE_MSU -> state.megadriveMsuRomList
        LibraryTab.SEGA_SG1000 -> state.segaSg1000RomList
        LibraryTab.SEGA_MASTER_SYSTEM -> state.segaMasterSystemRomList
        LibraryTab.SEGA_GAME_GEAR -> state.segaGameGearRomList
        LibraryTab.PC_ENGINE -> state.pceRomList
        LibraryTab.PC_ENGINE_CD -> state.pceCdRomList
        LibraryTab.SUPERGRAFX -> state.sgxRomList
        LibraryTab.NEO_GEO_POCKET -> state.ngpRomList
        LibraryTab.NEO_GEO_POCKET_COLOR -> state.ngpcRomList
        LibraryTab.WONDERSWAN -> state.wsRomList
        LibraryTab.WONDERSWAN_COLOR -> state.wscRomList
        LibraryTab.ATARI_2600 -> state.atari2600RomList
        LibraryTab.ATARI_5200 -> state.atari5200RomList
        LibraryTab.ATARI_7800 -> state.atari7800RomList
        LibraryTab.ATARI_LYNX -> state.atariLynxRomList
        LibraryTab.CPS1 -> state.cps1RomList
        LibraryTab.CPS2 -> state.cps2RomList
        LibraryTab.CPS3 -> state.cps3RomList
        LibraryTab.NINTENDO_64 -> state.n64RomList
        LibraryTab.PLAYSTATION -> state.psxRomList
        LibraryTab.SATURN -> state.saturnRomList
        LibraryTab.DREAMCAST -> state.dreamcastRomList
        LibraryTab.NINTENDO_DS -> state.ndsRomList
        LibraryTab.NEO_GEO -> state.neoGeoRomList
        LibraryTab.NEO_GEO_CD -> state.neoGeoCdRomList
        LibraryTab.NAOMI -> state.naomiRomList
        LibraryTab.NAOMI_2 -> state.naomi2RomList
        LibraryTab.ATOMISWAVE -> state.atomiswaveRomList
        LibraryTab.GAMECUBE -> state.gcRomList
        LibraryTab.GAMECUBE_HD -> state.gchdRomList
        LibraryTab.TRIFORCE -> state.triforceRomList
        LibraryTab.WII -> state.wiiRomList
        LibraryTab.NINTENDO_3DS -> state.n3dsRomList
        LibraryTab.SONY_PSP -> state.pspRomList
        LibraryTab.FAVORITES -> collectFavoriteRoms(state, state.favoriteRoms)
    }

    private fun prewarmSpecialAndDerivedLibraries(context: Context, state: EmulatorState) {
        try {
            BoxartManager.warmSystemLibraryMedia(context, "recents", "RECENTS", null, emptyList())
            BoxartManager.warmSystemLibraryMedia(context, "favorites", "FAVORITES", null, emptyList())

            LibraryPreloadCache.precomputeAndPut(
                tab = LibraryTab.RECENTS,
                activeRomList = state.recentRomsList,
                cleanRomTitles = state.cleanRomTitles,
                librarySortAscending = state.librarySortAscending
            )

            // Re-ensure derived MSU-1 and Mega Drive MSU lists are cached with final EmulatorState list references
            val derivedTabs = listOf(LibraryTab.SNES_MSU1, LibraryTab.MEGADRIVE_MSU)
            for (tab in derivedTabs) {
                val roms = romListForLibraryTab(state, tab)
                if (roms.isNotEmpty()) {
                    val sysId = systemIdForLibraryTab(tab) ?: ""
                    val detailTag = detailTagForLibraryTab(tab) ?: sysId
                    val sysDir = SystemPathResolver.getRomDirectory(context, sysId, autoCreate = false)
                    BoxartManager.warmSystemLibraryMedia(context, sysId, detailTag, sysDir, roms)
                    LibraryPreloadCache.precomputeAndPut(
                        tab = tab,
                        activeRomList = roms,
                        cleanRomTitles = state.cleanRomTitles,
                        librarySortAscending = state.librarySortAscending
                    )
                }
            }
        } catch (_: Exception) {}
    }

    private suspend fun prewarmAllLoadedLibraries() {
        val context = getApplication<Application>()
        val state = _uiState.value
        val semaphore = Semaphore(6)
        coroutineScope {
            LibraryTab.entries.map { tab ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val roms = romListForLibraryTab(state, tab)
                        val sysId = systemIdForLibraryTab(tab)
                        val detailTag = detailTagForLibraryTab(tab)
                        val wheelTag = wheelLogoTagForLibraryTab(tab)
                        if (sysId != null && detailTag != null) {
                            val sysDir = SystemPathResolver.getRomDirectory(context, sysId, autoCreate = false)
                            BoxartManager.warmSystemLibraryMedia(context, sysId, detailTag, sysDir, roms)
                            if (wheelTag != null && !wheelTag.equals(detailTag, ignoreCase = true)) {
                                BoxartManager.warmSystemLibraryMedia(context, sysId, wheelTag, sysDir, emptyList())
                            }
                        }
                        if (roms.isNotEmpty()) {
                            LibraryPreloadCache.precomputeAndPut(
                                tab = tab,
                                activeRomList = roms,
                                cleanRomTitles = state.cleanRomTitles,
                                librarySortAscending = state.librarySortAscending
                            )
                        }
                    }
                }
            }.awaitAll()
        }
        prewarmSpecialAndDerivedLibraries(context, _uiState.value)
    }

    fun clearRecentRoms() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(recentRomsList = emptyList()) }
            preferences.setRecentRomsJson("[]")
            UserConfigExtensions.exportRecents(getApplication(), _uiState.value.selectedUserConfigFolderUri?.toString(), "[]")
        }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun loadGame(
        rom: RomItem,
        startMode: StartGameMode = StartGameMode.NORMAL,
        savestateSlot: Int? = null
    ) = loadRom(rom, startMode, savestateSlot)

    fun loadRom(
        rom: RomItem,
        startMode: StartGameMode = StartGameMode.NORMAL,
        savestateSlot: Int? = null,
        isExternalLaunch: Boolean = false
    ) {
        android.util.Log.i("ROM_LAUNCH", "Ejecutando proceso de carga para ${rom.fileName}...")
        TelemetryLogger.log("ROM_LAUNCH", "Ejecutando proceso de carga para ${rom.fileName}...")

        val activeLibraryTab = _uiState.value.selectedLibraryTab
        val launchRomWithContextTag = when {
            !isExternalLaunch && activeLibraryTab == LibraryTab.GAMECUBE_HD -> rom.copy(systemTag = "GCHD")
            !isExternalLaunch && activeLibraryTab == LibraryTab.GAMECUBE -> rom.copy(systemTag = "GC")
            !isExternalLaunch && activeLibraryTab == LibraryTab.TRIFORCE -> rom.copy(systemTag = "TRIFORCE")
            else -> rom
        }

        if (!isExternalLaunch || _uiState.value.addExternalLaunchesToRecents) {
            addRecentRom(launchRomWithContextTag)
        }

        // Immediately wipe any visual remnants of the previous game synchronously
        _currentBitmap.value = null
        frameBitmap = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        _frameTick.value++

        val initialSysTag = getSystemFolderTag(launchRomWithContextTag)
        val initialBadgeSysTag = when (initialSysTag.lowercase()) {
            "neogeocd", "neocd" -> "NEOCD"
            "neogeo" -> "NEOGEO"
            "gchd" -> "GCHD"
            "gc" -> "GC"
            "triforce" -> "TRIFORCE"
            else -> initialSysTag.uppercase()
        }
        val cleanTitle = rom.internalTitle.takeIf { it.isNotBlank() }
            ?: BoxartManager.getEffectiveTitle(getApplication(), rom, initialSysTag)
            .ifBlank { BoxartManager.cleanTitle(rom.fileName) }

        KeyMappingManager.markGameSessionStarted(400L)
        touchButtonMask = 0
        physicalButtonMask = 0

        _uiState.update {
            it.copy(
                isGameLoaded = false,
                showPauseMenu = false,
                currentCustomBezelFile = null,
                statusMessage = null,
                currentGameTitle = cleanTitle,
                currentGameRom = rom.copy(systemTag = initialBadgeSysTag),
                lastPlayedRomFileName = rom.fileName,
                systemTag = initialBadgeSysTag,
                isPaused = false,
                fps = 0
            )
        }

        val loadToken = activeLoadToken.incrementAndGet()
        loadGameJob?.cancel()
        loadGameJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                android.util.Log.i("ROM_LAUNCH", "Corrutina iniciada para ${rom.fileName} en Dispatchers.IO...")
                TelemetryLogger.log("ROM", "Iniciando carga de ROM: ${rom.fileName} (${rom.extension}) [Modo: $startMode]")
                
                // 1. Stop previous emulation loop only if a game/core/job is active; otherwise await any in-flight stop cleanup
                val currentSnap = _uiState.value
                if (currentSnap.isGameLoaded || emulationJob?.isActive == true || currentSnap.coreInfo.isDynamic) {
                    val prevStopJob = stopEmulationInternal(clearUiState = false, cancelActiveLoad = false)
                    prevStopJob.join()
                } else {
                    try { stopCleanupJob?.join() } catch (_: Throwable) {}
                }
                if (!isActive || activeLoadToken.get() != loadToken) return@launch
                _uiState.update { it.copy(isGameLoaded = false) }

                val initialBezel = if (_uiState.value.showBezel) {
                    BoxartManager.getGameOrSystemBezelFile(getApplication(), launchRomWithContextTag, initialSysTag, _uiState.value.bezelLoadingMode)
                } else null
                _uiState.update { it.copy(currentCustomBezelFile = initialBezel) }

                ensureInitialized()
                val prefSettings = preferences.settingsFlow.first()
                val ext = rom.extension.lowercase()
                val fileNameLower = rom.fileName.lowercase()
                val uriStrLower = try { Uri.decode(rom.uri.toString()).lowercase() } catch (_: Exception) { rom.uri.toString().lowercase() }
                val tab = _uiState.value.selectedLibraryTab

                android.util.Log.i("ROM_LAUNCH", "Inspeccionando archivo ROM/ZIP: ${rom.uri}")
                val zipInfo = try {
                    if (ext == "zip" || ext == "7z") romManager.inspectZip(rom.uri) else null
                } catch (e: Exception) {
                    android.util.Log.e("ROM_LAUNCH", "Error inspeccionando zip", e)
                    TelemetryLogger.logError("ROM", "Error inspeccionando zip: ${e.message}")
                    null
                }
                val innerExt = zipInfo?.innerExtension?.lowercase() ?: ext
                val innerFileName = zipInfo?.innerFileName

                val rawTagUpper = rom.systemTag?.uppercase()?.trim() ?: ""
                val isExplicitGchdLaunch = when {
                    !isExternalLaunch && tab == LibraryTab.GAMECUBE -> false
                    !isExternalLaunch && tab == LibraryTab.GAMECUBE_HD -> true
                    else -> rawTagUpper in listOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD", "NINTENDO GAMECUBE HD")
                }
                val isExplicitGcOrGchd = isExplicitGchdLaunch ||
                    rawTagUpper in listOf("GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE", "NINTENDO_GAMECUBE") ||
                    (!isExternalLaunch && tab == LibraryTab.GAMECUBE)

                var effectiveRomItem = when {
                    isExplicitGchdLaunch -> rom.copy(systemTag = "GCHD")
                    !isExternalLaunch && tab == LibraryTab.GAMECUBE -> rom.copy(systemTag = "GC")
                    else -> rom
                }
                var resolvedFile = romManager.resolveUriToFile(effectiveRomItem.uri)
                if (isExplicitGcOrGchd && (resolvedFile == null || !resolvedFile.exists() || resolvedFile.length() <= 1024 * 1024L)) {
                    val fallbackGcRom = GameCubeHdHelper.resolveRealGcRom(
                        context = getApplication(),
                        rom = effectiveRomItem,
                        existingGcRoms = _uiState.value.gcRomList,
                        gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                    )
                    if (fallbackGcRom != null) {
                        effectiveRomItem = if (isExplicitGchdLaunch) fallbackGcRom.copy(systemTag = "GCHD") else fallbackGcRom.copy(systemTag = "GC")
                        resolvedFile = romManager.resolveUriToFile(effectiveRomItem.uri)
                    }
                }
                val resolvedPhysicalPath = resolvedFile?.absolutePath ?: ""

                // 1. HIGHEST PRIORITY: Container Folder Path in URI / Physical File Path / FileName
                // (Preserve GCHD if launched as GameCube HD even though its base disc lives in /roms/gc/)
                var resolvedSystem: String? = if (isExplicitGchdLaunch) {
                    "GCHD"
                } else {
                    SystemPathResolver.resolveFolderSystemFromPath(resolvedPhysicalPath)
                        ?: SystemPathResolver.resolveFolderSystemFromPath(effectiveRomItem.uri.toString())
                        ?: SystemPathResolver.resolveFolderSystemFromPath(effectiveRomItem.fileName)
                }

                // 2. Second priority: explicit systemTag from RomItem
                if (resolvedSystem == null) {
                    val rawTag = effectiveRomItem.systemTag?.uppercase()?.trim()
                    resolvedSystem = when (rawTag) {
                        "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD", "NINTENDO GAMECUBE HD" -> "GCHD"
                        "GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE", "NINTENDO_GAMECUBE" -> "GC"
                        "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> "TRIFORCE"
                        "WII", "NINTENDO WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> "WII"
                        "NAOMI2", "NAOMI_2", "NAOMI 2", "SEGA NAOMI 2", "SEGA_NAOMI_2", "SEGANAOMI2" -> "NAOMI2"
                        "DREAMCAST", "DC", "SEGA DREAMCAST", "SEGA_DREAMCAST", "SEGADREAMCAST", "SEGA-DREAMCAST" -> "DREAMCAST"
                        "SATURN", "SEGA SATURN", "SEGA_SATURN", "SEGASATURN", "SEGA-SATURN" -> "SATURN"
                        "SNES_MSU1", "MSU1", "SNES MSU-1", "SNES_MSU-1", "MSU", "SNESMSU1" -> "SNES_MSU1"
                        "SATELLAVIEW", "BSX", "BS-X", "NINTENDO SATELLAVIEW", "NINTENDO_SATELLAVIEW", "NINTENDO - SATELLAVIEW" -> "SATELLAVIEW"
                        "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO", "SUFAMI TURBO", "NINTENDO - SUFAMI TURBO" -> "SUFAMI"
                        "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MEGA DRIVE MSU", "MEGADRIVE MSU", "MDPLUS", "MD+" -> "MEGADRIVE_MSU"
                        "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000", "SG-1000", "SG 1000" -> "SG1000"
                        "SMS", "MASTERSYSTEM", "SEGA MASTER SYSTEM" -> "SMS"
                        "GG", "GAMEGEAR", "SEGA GAME GEAR" -> "GG"
                        "SEGACD", "SCD", "SEGA CD", "SEGA_CD", "MEGACD", "MEGA CD" -> "SEGACD"
                        "MD", "GENESIS", "MEGADRIVE", "SEGA GENESIS", "SEGA MEGA DRIVE" -> "MD"
                        "32X", "SEGA32X", "SEGA 32X" -> "32X"
                        "NES", "FAMICOM" -> "NES"
                        "SNES", "SFC", "SUPER NINTENDO" -> "SNES"
                        "GBA", "GAME BOY ADVANCE" -> "GBA"
                        "GBC", "GAME BOY COLOR" -> "GBC"
                        "GB", "GAME BOY" -> "GB"
                        "PCECD", "PCE-CD", "PCE_CD", "PCENGINECD", "TGCD", "TG-CD", "TURBOGRAFX-CD", "TURBOGRAFX CD", "PC ENGINE CD", "PC ENGINE CD / TURBOGRAFX-CD" -> "PCECD"
                        "PCE", "PC ENGINE", "PCENGINE", "TURBOGRAFX", "TG16" -> "PCE"
                        "SGX", "SUPERGRAFX" -> "SGX"
                        "NGP", "NEO GEO POCKET" -> "NGP"
                        "NGPC", "NEO GEO POCKET COLOR" -> "NGPC"
                        "WS", "WONDERSWAN" -> "WS"
                        "WSC", "WONDERSWAN COLOR" -> "WSC"
                        "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> "ATARI2600"
                        "ATARI5200", "A5200", "ATARI 5200" -> "ATARI5200"
                        "ATARI7800", "A7800", "ATARI 7800" -> "ATARI7800"
                        "LYNX", "ATARILYNX", "ATARI LYNX" -> "LYNX"
                        "CPS1", "CAPCOM1" -> "CPS1"
                        "CPS2", "CAPCOM2" -> "CPS2"
                        "CPS3", "CAPCOM3" -> "CPS3"
                        "N64", "NINTENDO64", "NINTENDO 64", "NINTENDO_64", "Z64", "V64" -> "N64"
                        "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION", "PSONE" -> "PSX"
                        "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "DSI" -> "NDS"
                        "3DS", "N3DS", "NINTENDO3DS", "NINTENDO_3DS", "NINTENDO 3DS" -> "3DS"
                        "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP" -> "PSP"
                        "NEOGEO", "NEO_GEO", "NEO-GEO", "NEO GEO", "NG", "MVS", "AES", "SNK_NEOGEO", "SNK-NEOGEO", "SNKNEOGEO", "SNK NEO GEO", "SNK - NEO GEO" -> "NEOGEO"
                        "NEOGEOCD", "NEO_GEO_CD", "NEO-GEO-CD", "NEOGEO_CD", "NEOGEO-CD", "NEO GEO CD", "NEOGEO CD", "NEOCD", "NGCD", "NEOCDZ", "SNK_NEOGEOCD", "SNK-NEOGEOCD", "SNKNEOGEOCD", "SNK NEO GEO CD", "SNK - NEO GEO CD" -> "NEOGEOCD"
                        "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "SEGA-NAOMI", "SEGA NAOMI" -> "NAOMI"
                        "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "SAMMY-ATOMISWAVE", "SAMMY ATOMISWAVE" -> "ATOMISWAVE"
                        else -> null
                    }
                }


                // 4. Fourth priority: Check if it's found in system ROM lists by exact URI
                if (resolvedSystem == null) {
                    val uri = rom.uri
                    val name = rom.fileName
                    resolvedSystem = when {
                        _uiState.value.saturnRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SATURN"
                        _uiState.value.segacdRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SEGACD"
                        _uiState.value.dreamcastRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "DREAMCAST"
                        _uiState.value.megadriveMsuRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "MEGADRIVE_MSU"
                        _uiState.value.segaGenesisRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "MD"
                        _uiState.value.segaSg1000RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SG1000"
                        _uiState.value.segaMasterSystemRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SMS"
                        _uiState.value.segaGameGearRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "GG"
                        _uiState.value.sega32xRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "32X"
                        _uiState.value.nesRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NES"
                        _uiState.value.snesMsu1RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SNES_MSU1"
                        _uiState.value.satellaviewRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SATELLAVIEW"
                        _uiState.value.sufamiRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SUFAMI"
                        _uiState.value.snesRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SNES"
                        _uiState.value.gbaRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "GBA"
                        _uiState.value.gbcRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "GBC"
                        _uiState.value.sgxRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "SGX"
                        _uiState.value.pceCdRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "PCECD"
                        _uiState.value.pceRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "PCE"
                        _uiState.value.ngpcRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NGPC"
                        _uiState.value.ngpRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NGP"
                        _uiState.value.wscRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "WSC"
                        _uiState.value.wsRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "WS"
                        _uiState.value.atari2600RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "ATARI2600"
                        _uiState.value.atari5200RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "ATARI5200"
                        _uiState.value.atari7800RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "ATARI7800"
                        _uiState.value.atariLynxRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "LYNX"
                        _uiState.value.cps1RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "CPS1"
                        _uiState.value.cps2RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "CPS2"
                        _uiState.value.cps3RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "CPS3"
                        _uiState.value.n64RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "N64"
                        _uiState.value.psxRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "PSX"
                        _uiState.value.ndsRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NDS"
                        _uiState.value.neoGeoRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NEOGEO"
                        _uiState.value.neoGeoCdRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NEOGEOCD"
                        _uiState.value.naomiRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NAOMI"
                        _uiState.value.naomi2RomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "NAOMI2"
                        _uiState.value.atomiswaveRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "ATOMISWAVE"
                        _uiState.value.gchdRomList.any { it.uri == uri } -> "GCHD"
                        _uiState.value.gcRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "GC"
                        _uiState.value.triforceRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "TRIFORCE"
                        _uiState.value.wiiRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "WII"
                        _uiState.value.n3dsRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "3DS"
                        _uiState.value.pspRomList.any { it.uri == uri || it.fileName.equals(name, ignoreCase = true) } -> "PSP"
                        else -> null
                    }
                }

                // 4. Fourth priority: Currently active library tab (ONLY when launched inside the app library, never on external Intent launch)
                if (resolvedSystem == null && !isExternalLaunch) {
                    resolvedSystem = when (tab) {
                        LibraryTab.SATURN -> "SATURN"
                        LibraryTab.DREAMCAST -> "DREAMCAST"
                        LibraryTab.MEGADRIVE_MSU -> "MEGADRIVE_MSU"
                        LibraryTab.SEGA_GENESIS -> "MD"
                        LibraryTab.SEGA_SG1000 -> "SG1000"
                        LibraryTab.SEGA_MASTER_SYSTEM -> "SMS"
                        LibraryTab.SEGA_GAME_GEAR -> "GG"
                        LibraryTab.SEGA_32X -> "32X"
                        LibraryTab.SEGA_CD -> "SEGACD"
                        LibraryTab.NES -> "NES"
                        LibraryTab.SNES_MSU1 -> "SNES_MSU1"
                        LibraryTab.SATELLAVIEW -> "SATELLAVIEW"
                        LibraryTab.SUFAMI_TURBO -> "SUFAMI"
                        LibraryTab.SNES -> "SNES"
                        LibraryTab.GAME_BOY_ADVANCE -> "GBA"
                        LibraryTab.GAME_BOY_COLOR -> "GBC"
                        LibraryTab.GAME_BOY -> "GB"
                        LibraryTab.PC_ENGINE -> "PCE"
                        LibraryTab.PC_ENGINE_CD -> "PCECD"
                        LibraryTab.SUPERGRAFX -> "SGX"
                        LibraryTab.NEO_GEO_POCKET -> "NGP"
                        LibraryTab.NEO_GEO_POCKET_COLOR -> "NGPC"
                        LibraryTab.WONDERSWAN -> "WS"
                        LibraryTab.WONDERSWAN_COLOR -> "WSC"
                        LibraryTab.ATARI_2600 -> "ATARI2600"
                        LibraryTab.ATARI_5200 -> "ATARI5200"
                        LibraryTab.ATARI_7800 -> "ATARI7800"
                        LibraryTab.ATARI_LYNX -> "LYNX"
                        LibraryTab.CPS1 -> "CPS1"
                        LibraryTab.CPS2 -> "CPS2"
                        LibraryTab.CPS3 -> "CPS3"
                        LibraryTab.NINTENDO_64 -> "N64"
                        LibraryTab.PLAYSTATION -> "PSX"
                        LibraryTab.NINTENDO_DS -> "NDS"
                        LibraryTab.NEO_GEO -> "NEOGEO"
                        LibraryTab.NEO_GEO_CD -> "NEOGEOCD"
                        LibraryTab.NAOMI -> "NAOMI"
                        LibraryTab.NAOMI_2 -> "NAOMI2"
                        LibraryTab.ATOMISWAVE -> "ATOMISWAVE"
                        LibraryTab.GAMECUBE_HD -> "GCHD"
                        LibraryTab.GAMECUBE -> "GC"
                        LibraryTab.TRIFORCE -> "TRIFORCE"
                        LibraryTab.WII -> "WII"
                        LibraryTab.NINTENDO_3DS -> "3DS"
                        LibraryTab.SONY_PSP -> "PSP"
                        else -> null
                    }
                }

                // 5. Fifth priority: Inner extension / file extension fallback via resolveSystemFromPath
                if (resolvedSystem == null) {
                    resolvedSystem = SystemPathResolver.resolveSystemFromPath(
                        resolvedPhysicalPath.ifBlank { rom.uri.toString() },
                        innerExt
                    )
                }

                // 6. Final fallback: Disc vs Cartridge check
                if (resolvedSystem == null) {
                    if (ext in listOf("chd", "pbp", "cue", "ccd", "bin", "iso", "cdi", "gdi", "img", "m3u") || innerExt in listOf("chd", "pbp", "cue", "ccd", "bin", "iso", "cdi", "gdi", "img", "m3u")) {
                        resolvedSystem = when {
                            uriStrLower.contains("saturn") || uriStrLower.contains("/ss/") || fileNameLower.contains("saturn") -> "SATURN"
                            uriStrLower.contains("dreamcast") || uriStrLower.contains("/dc/") || fileNameLower.contains("dreamcast") || fileNameLower.contains("dc") -> "DREAMCAST"
                            uriStrLower.contains("neogeocd") || uriStrLower.contains("neo_geo_cd") || uriStrLower.contains("neocd") || uriStrLower.contains("ngcd") || fileNameLower.contains("neocd") -> "NEOGEOCD"
                            uriStrLower.contains("segacd") || uriStrLower.contains("sega cd") || uriStrLower.contains("megacd") || uriStrLower.contains("mega_cd") -> "SEGACD"
                            uriStrLower.contains("pcenginecd") || uriStrLower.contains("pcecd") || uriStrLower.contains("pce-cd") || uriStrLower.contains("tgcd") || uriStrLower.contains("tg-cd") || fileNameLower.contains("pcecd") -> "PCECD"
                            else -> "PSX"
                        }
                    } else {
                        if (ext != "zip" && ext != "7z") {
                            val romBytes = romManager.readRomBytes(rom.uri)
                            if (romBytes != null && romBytes.size >= 0x144 && romManager.isGameBoyRomBytes(romBytes)) {
                                val cgbFlag = romBytes[0x143].toInt() and 0xFF
                                resolvedSystem = if ((cgbFlag and 0x80) != 0 || ext == "gbc" || innerExt == "gbc") "GBC" else "GB"
                            }
                        }
                        if (resolvedSystem == null) {
                            resolvedSystem = if (ext == "gbc" || innerExt == "gbc") "GBC" else "GB"
                        }
                    }
                }

                // Strict format enforcement for Neo Geo (.zip/.7z/.neo) vs Neo Geo CD (.chd/.cue/.ccd/.iso)
                val isDiscExtForNeoGeo = ext in setOf("chd", "cue", "ccd", "iso") || innerExt in setOf("chd", "cue", "ccd", "iso")
                val isCartExtForNeoGeo = ext in setOf("zip", "7z", "neo") && !isDiscExtForNeoGeo
                if (resolvedSystem in listOf("NEOGEO", "NEOGEOCD", "NEOCD")) {
                    resolvedSystem = when {
                        isDiscExtForNeoGeo -> "NEOGEOCD"
                        isCartExtForNeoGeo -> "NEOGEO"
                        resolvedSystem == "NEOCD" -> "NEOGEOCD"
                        else -> resolvedSystem
                    }
                }

                val sysTag = resolvedSystem
                val uiBadgeSysTag = if (sysTag == "NEOGEOCD") "NEOCD" else sysTag
                val isNesRom = sysTag == "NES"
                val isGbaRom = sysTag == "GBA"
                val is32xRom = sysTag == "32X"
                val isMdMsuRom = sysTag in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD")
                val isGenesisRom = sysTag == "MD"
                val isSg1000Rom = sysTag == "SG1000"
                val isMasterSystemRom = sysTag == "SMS"
                val isGameGearRom = sysTag == "GG"
                val isSnesMsu1Rom = sysTag == "SNES_MSU1" || sysTag == "MSU1"
                val isSnesRom = sysTag == "SNES" || isSnesMsu1Rom || sysTag == "SATELLAVIEW" || sysTag == "SUFAMI"
                val isPceRom = sysTag == "PCE" || sysTag == "PCECD"
                val isSgxRom = sysTag == "SGX"
                val isNgpRom = sysTag == "NGP"
                val isNgpcRom = sysTag == "NGPC"
                val isWsRom = sysTag == "WS"
                val isWscRom = sysTag == "WSC"
                val isAtari2600Rom = sysTag == "ATARI2600"
                val isAtari5200Rom = sysTag == "ATARI5200"
                val isAtari7800Rom = sysTag == "ATARI7800"
                val isAtariLynxRom = sysTag == "LYNX"
                val isCps1Rom = sysTag == "CPS1"
                val isCps2Rom = sysTag == "CPS2"
                val isCps3Rom = sysTag == "CPS3"
                val isN64Rom = sysTag == "N64"
                val isPsxRom = sysTag == "PSX"
                val isDreamcastRom = sysTag == "DREAMCAST"
                val isNaomiRom = sysTag == "NAOMI"
                val isNaomi2Rom = sysTag == "NAOMI2"
                val isAtomiswaveRom = sysTag == "ATOMISWAVE"
                val isGchdRom = sysTag == "GCHD"
                val isGcRom = sysTag == "GC" || isGchdRom
                val isTriforceRom = sysTag == "TRIFORCE"
                val isWiiRom = sysTag == "WII"
                val isSaturnRom = sysTag == "SATURN"
                val isNdsRom = sysTag == "NDS"
                val isN3dsRom = sysTag == "3DS"
                val isPspRom = sysTag == "PSP"
                val isGbcRom = sysTag == "GBC"
                val isGbRom = sysTag == "GB"

                _uiState.update {
                    it.copy(
                        currentGameRom = effectiveRomItem.copy(systemTag = uiBadgeSysTag),
                        systemTag = uiBadgeSysTag
                    )
                }

                // Configure native directories and per-system core options BEFORE retro_init() inside setupCoreForSystem
                val preInitContext = getApplication<android.app.Application>()
                val preInitSysDir = BiosManager.getSystemDir(preInitContext).apply { mkdirs() }.absolutePath
                val preInitSysFolder = getSystemFolderTag(effectiveRomItem)
                val predictedCoreFile = when (sysTag) {
                    "GCHD" -> prefSettings.preferredGchdCoreFile ?: "dolphin_libretro_android.so"
                    "GC" -> prefSettings.preferredGcCoreFile ?: "dolphin_libretro_android.so"
                    "TRIFORCE" -> prefSettings.preferredTriforceCoreFile ?: "dolphin_libretro_android.so"
                    "WII" -> prefSettings.preferredWiiCoreFile ?: "dolphin_libretro_android.so"
                    else -> null
                }
                val preInitCoreFolder = if (isGcRom || isGchdRom || isTriforceRom || isWiiRom) "dolphin-emu" else getCoreFolderTag(predictedCoreFile)
                val preInitSaveDirFile = File(File(getBaseSavesDir(sysTag), preInitSysFolder), preInitCoreFolder).apply { mkdirs() }
                val preInitSaveDir = preInitSaveDirFile.absolutePath
                if (isGcRom || isGchdRom || isTriforceRom || isWiiRom) {
                    GameCubeHdHelper.ensureDolphinSysAndWiiNandPrepared(
                        context = preInitContext,
                        sysDirFile = File(preInitSysDir),
                        saveDirFile = preInitSaveDirFile,
                        romFile = resolvedFile,
                        romUri = effectiveRomItem.uri,
                        fallbackFileName = effectiveRomItem.fileName,
                        isWii = isWiiRom,
                        isTriforce = isTriforceRom,
                        triforceFolderUri = _uiState.value.selectedTriforceFolderUri
                    )
                    if (isGchdRom) {
                        GameCubeHdHelper.prepareHdTexturesForLaunch(
                            context = preInitContext,
                            rom = effectiveRomItem,
                            gchdFolderUri = _uiState.value.selectedGchdFolderUri,
                            saveDirFile = preInitSaveDirFile,
                            sysDirFile = File(preInitSysDir),
                            extraSaveDirs = listOfNotNull(
                                preInitSaveDirFile.parentFile,
                                File(getBaseSavesDir("GC"), "gc/dolphin-emu"),
                                File(getBaseSavesDir("GCHD"), "gchd/dolphin-emu")
                            )
                        )
                    } else {
                        GameCubeHdHelper.disableHdTexturesForStandardLaunch(
                            context = preInitContext,
                            saveDirFile = preInitSaveDirFile,
                            sysDirFile = File(preInitSysDir),
                            extraSaveDirs = listOfNotNull(
                                preInitSaveDirFile.parentFile,
                                File(getBaseSavesDir("GC"), "gc/dolphin-emu"),
                                File(getBaseSavesDir("GCHD"), "gchd/dolphin-emu")
                            )
                        )
                    }
                }
                // Sync BIOS files from ROM directory into /system/ before core initialization only for systems that need them
                val relevantBiosNames = when (sysTag.uppercase()) {
                    "NEOGEO", "NEOGEOCD" -> listOf(
                        "neogeo.zip", "neocd.zip", "neocdz.zip", "neocd.bin", "uni-bioscd.rom", "neocd_z.rom", "neocd_f.rom", "neocd_t.rom", "top-sp1.bin", "front-sp1.bin", "000-lo.lo"
                    )
                    "NAOMI" -> listOf("naomi.zip", "hod2bios.zip", "f355bios.zip", "f355dlx.zip", "airlbios.zip")
                    "NAOMI2" -> listOf("naomi2.zip", "naomi.zip")
                    "ATOMISWAVE" -> listOf("awbios.zip")
                    "3DS", "N3DS" -> listOf("aes_keys.txt", "seeddb.bin", "boot9.bin", "boot11.bin")
                    "SATELLAVIEW", "BSX", "BS-X" -> listOf("BS-X.bin")
                    "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> listOf("STBIOS.bin")
                    "PCECD", "PCENGINECD", "PCE-CD", "TGCD", "TG-CD" -> listOf("syscard3.pce", "syscard2.pce", "syscard1.pce")
                    else -> emptyList()
                }
                if (relevantBiosNames.isNotEmpty()) {
                    try {
                        val romParentDir = resolvedFile?.parentFile ?: BoxartManager.resolveDirectoryFromUri(rom.uri)
                        val sysDirObj = File(preInitSysDir)
                        val fbneoDirObj = File(sysDirObj, "fbneo")
                        val neocdDirObj = File(sysDirObj, "neocd")
                        val dcDirObj = File(sysDirObj, "dc")
                        val citraSysdataObj = File(sysDirObj, "Citra/sysdata")
                        val citraSaveSysdataObj = File(preInitSaveDirFile, "Citra/sysdata")
                        if (romParentDir != null && romParentDir.exists()) {
                            for (bName in relevantBiosNames) {
                                val destCheck = File(sysDirObj, bName)
                                if (destCheck.exists() && destCheck.length() > 0 && sysTag.uppercase() !in listOf("3DS", "N3DS")) continue
                                val candidateInRomDir = romParentDir.listFiles()?.firstOrNull { it.isFile && it.name.equals(bName, ignoreCase = true) && it.length() > 0 }
                                if (candidateInRomDir != null) {
                                    val destDirs = when (sysTag.uppercase()) {
                                        "NEOGEO" -> listOf(sysDirObj, fbneoDirObj)
                                        "NEOGEOCD" -> listOf(sysDirObj, fbneoDirObj, neocdDirObj)
                                        "NAOMI", "NAOMI2", "ATOMISWAVE" -> listOf(sysDirObj, dcDirObj)
                                        "3DS", "N3DS" -> listOf(sysDirObj, citraSysdataObj, citraSaveSysdataObj)
                                        else -> listOf(sysDirObj)
                                    }
                                    for (destDir in destDirs) {
                                        if (!destDir.exists()) destDir.mkdirs()
                                        val dest = File(destDir, bName)
                                        if (!dest.exists() || dest.length() == 0L) {
                                            try {
                                                candidateInRomDir.copyTo(dest, overwrite = true)
                                                dest.setReadable(true, false)
                                            } catch (_: Exception) {}
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }
                BiosManager.ensureDefaultBiosLinks(preInitContext)
                if (sysTag.uppercase() in listOf("SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO")) {
                    val sufamiBios = BiosManager.checkSystemBios(preInitContext, "sufami")
                    if (!sufamiBios.isComplete) {
                        TelemetryLogger.log("BIOS", "⚠️ Falta la BIOS obligatoria de Sufami Turbo (STBIOS.bin / 256 KB).")
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                getApplication(),
                                "⚠️ Falta la BIOS obligatoria de Sufami Turbo (STBIOS.bin). Instálala en Ajustes → BIOS.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                nativeLibretro.nativeSetSystemDirectory(preInitSysDir)
                nativeLibretro.nativeSetSaveDirectory(preInitSaveDir)
                nativeLibretro.nativeSetSelectedBios("psx", prefSettings.selectedPsxBios ?: "scph5501.bin")
                nativeLibretro.nativeSetSelectedBios("system_tag", sysTag)
                nativeLibretro.nativeSetSkipBios(getSkipBiosValueForTag(sysTag))
                nativeLibretro.nativeSetCoreResolutionScale(_uiState.value.getResolutionScaleForSystem(sysTag))
                nativeLibretro.nativeSetSaturnLanguage(prefSettings.saturnLanguage)
                nativeLibretro.nativeSetBiosLanguage(prefSettings.biosLanguage)
                nativeLibretro.nativeSetSelectedBios("n3ds_lang", prefSettings.n3dsLanguage)
                nativeLibretro.nativeSetSelectedBios("psp_lang", prefSettings.pspLanguage)
                nativeLibretro.nativeSetDreamcastSettings(prefSettings.dreamcastRegion, prefSettings.dreamcastLanguage, prefSettings.dreamcastBootToBios)
                nativeLibretro.nativeSetWiiSettings(prefSettings.wiiSensorBarPosition, prefSettings.wiiControllerMode)
                KeyMappingManager.setActiveSystemTag(sysTag)

                var currentCore = _uiState.value.coreInfo

                val available = _uiState.value.availableLocalCores.ifEmpty {
                    romManager.scanCores(_uiState.value.selectedCoresFolderUri, null)
                }

                currentCore = setupCoreForSystem(
                    prefSettings = prefSettings,
                    available = available,
                    sysTag = sysTag
                )

                if (!currentCore.isDynamic) {
                    TelemetryLogger.log("CORE", "ROM launch rejected: Libretro .so core is required.")
                    _uiState.update { it.copy(showCoreRequiredDialog = true) }
                    return@launch
                }

                var targetUri = effectiveRomItem.uri
                var targetFile = resolvedFile

                val isDiscBased = sysTag in listOf("PSX", "DREAMCAST", "NAOMI", "NAOMI2", "ATOMISWAVE", "SATURN", "MD", "PCE", "PCECD", "SEGACD", "NEOGEOCD", "GC", "GCHD", "TRIFORCE", "WII", "3DS", "PSP") || ext in listOf("chd", "iso", "cso", "pbp", "img", "m3u", "cue", "ccd", "bin", "cdi", "gdi", "rvz", "gcz", "ciso", "gcm", "wbfs", "wia", "wad", "dol", "elf", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf")
                val isArcadeRomSet = sysTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NEOGEOCD", "NAOMI", "NAOMI2", "ATOMISWAVE")
                val isArchive = (ext == "zip" || ext == "7z") && !isArcadeRomSet

                // 1. FAST ARCHIVE EXTRACTION CACHE: For non-arcade archives (.zip/.7z), extract to disk cache so Libretro cores receive uncompressed physical ROM files.
                // Arcade / SNK Neo Geo ROMsets (.zip/.7z) MUST NOT be extracted because FinalBurn Neo requires the intact romset archive with its exact driver filename!
                if (isArchive) {
                    try {
                        val cacheDir = File(getApplication<Application>().cacheDir, "rom_cache")
                        val simpleArchiveName = File(rom.fileName).name
                        val safeGameDirName = simpleArchiveName.replace("[^a-zA-Z0-9_.-]".toRegex(), "_")
                        cleanTempRomCaches(reason = "before_extract", keepRomDirName = safeGameDirName, keepDiscFileName = null)
                        val safeGameDir = File(cacheDir, safeGameDirName).apply { mkdirs() }
                        
                        val existingFiles = safeGameDir.listFiles()?.filter { f ->
                            val e = f.extension.lowercase()
                            (e in romManager.supportedExtensions || f.length() > 0) && f.length() > 0
                        } ?: emptyList()
                        val existingRom = if (isDiscBased) {
                            existingFiles.firstOrNull { it.extension.lowercase() in listOf("chd", "cue", "ccd", "m3u", "iso", "cso", "pbp", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx") } ?: existingFiles.firstOrNull()
                        } else {
                            existingFiles.firstOrNull()
                        }

                        if (existingRom != null && existingRom.exists() && existingRom.length() > 0) {
                            targetFile = existingRom
                            targetUri = Uri.fromFile(existingRom)
                            TelemetryLogger.log("ROM", "Reusing fast disk cache for archive ${rom.fileName}: ${existingRom.absolutePath} (${existingRom.length()} bytes)")
                        } else {
                            _uiState.update { it.copy(statusMessage = "⚡ Descomprimiendo ROM...") }
                            if (ext == "zip") {
                                romManager.openRomInputStream(rom.uri, resolvedFile)?.buffered(128 * 1024)?.use { inStream ->
                                    val zis = java.util.zip.ZipInputStream(inStream)
                                    var entry = zis.nextEntry
                                    var mainRomFile: File? = null
                                    while (entry != null) {
                                        if (!entry.isDirectory && !entry.name.contains("__MACOSX") && !entry.name.startsWith(".")) {
                                            val entryFileName = File(entry.name).name
                                            val eExt = entryFileName.substringAfterLast('.', "").lowercase()
                                            if (eExt in romManager.supportedExtensions || eExt in listOf("bin", "iso", "cso", "img", "chd", "pbp", "prx", "cue", "ccd", "rom", "nes", "sfc", "smc", "gb", "gbc", "gba", "md", "sg", "sc", "sf7", "mv", "sms", "gg", "32x", "nds", "dsi", "ids", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf")) {
                                                val outFile = File(safeGameDir, entryFileName)
                                                outFile.outputStream().buffered(128 * 1024).use { outStream ->
                                                    zis.copyTo(outStream, bufferSize = 128 * 1024)
                                                }
                                                val isPreferredDiscMain = isDiscBased && eExt in listOf("chd", "cue", "ccd", "m3u", "iso", "cso", "pbp", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx")
                                                val currentMainExt = mainRomFile?.extension?.lowercase() ?: ""
                                                if (mainRomFile == null || isPreferredDiscMain || (!isDiscBased && eExt != "cue" && eExt != "ccd") || (isDiscBased && currentMainExt !in listOf("chd", "cue", "ccd", "m3u", "iso", "cso", "pbp", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx"))) {
                                                    mainRomFile = outFile
                                                }
                                            }
                                        }
                                        entry = zis.nextEntry
                                    }
                                    if (mainRomFile != null && mainRomFile.exists()) {
                                        targetFile = mainRomFile
                                        targetUri = Uri.fromFile(mainRomFile)
                                        TelemetryLogger.log("ROM", "Extracted archive to cache: ${mainRomFile.absolutePath} (${mainRomFile.length()} bytes)")
                                    }
                                }
                            } else if (ext == "7z") {
                                val direct7z = resolvedFile?.takeIf { it.exists() && it.canRead() }
                                val tempFile = if (direct7z == null) File(getApplication<Application>().cacheDir, "temp_7z_${System.currentTimeMillis()}.7z") else null
                                try {
                                    if (tempFile != null) {
                                        romManager.openRomInputStream(rom.uri, resolvedFile)?.buffered(128 * 1024)?.use { input ->
                                            tempFile.outputStream().buffered(128 * 1024).use { output ->
                                                input.copyTo(output, bufferSize = 128 * 1024)
                                            }
                                        }
                                    }
                                    val sevenZSource = direct7z ?: tempFile
                                    if (sevenZSource != null && sevenZSource.exists()) {
                                        org.apache.commons.compress.archivers.sevenz.SevenZFile.builder().setFile(sevenZSource).get().use { sevenZFile ->
                                            var entry = sevenZFile.nextEntry
                                            var mainRomFile: File? = null
                                            while (entry != null) {
                                                if (!entry.isDirectory && !entry.name.contains("__MACOSX") && !entry.name.startsWith(".")) {
                                                    val entryFileName = File(entry.name).name
                                                    val eExt = entryFileName.substringAfterLast('.', "").lowercase()
                                                    if (eExt in romManager.supportedExtensions || eExt in listOf("bin", "iso", "cso", "img", "chd", "pbp", "prx", "cue", "ccd", "rom", "nes", "sfc", "smc", "gb", "gbc", "gba", "md", "sg", "sc", "sf7", "mv", "sms", "gg", "32x", "nds", "dsi", "ids", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf")) {
                                                        val outFile = File(safeGameDir, entryFileName)
                                                        outFile.outputStream().buffered(128 * 1024).use { outStream ->
                                                            val buffer = ByteArray(128 * 1024)
                                                            var len: Int
                                                            while (sevenZFile.read(buffer).also { len = it } > 0) {
                                                                outStream.write(buffer, 0, len)
                                                            }
                                                        }
                                                        val isPreferredDiscMain = isDiscBased && eExt in listOf("chd", "cue", "ccd", "m3u", "iso", "cso", "pbp", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx")
                                                        val currentMainExt = mainRomFile?.extension?.lowercase() ?: ""
                                                        if (mainRomFile == null || isPreferredDiscMain || (!isDiscBased && eExt != "cue" && eExt != "ccd") || (isDiscBased && currentMainExt !in listOf("chd", "cue", "ccd", "m3u", "iso", "cso", "pbp", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx"))) {
                                                            mainRomFile = outFile
                                                        }
                                                    }
                                                }
                                                entry = sevenZFile.nextEntry
                                            }
                                            if (mainRomFile != null && mainRomFile.exists()) {
                                                targetFile = mainRomFile
                                                targetUri = Uri.fromFile(mainRomFile)
                                                TelemetryLogger.log("ROM", "Extracted 7z archive to cache: ${mainRomFile.absolutePath} (${mainRomFile.length()} bytes)")
                                            }
                                        }
                                    }
                                } finally {
                                    tempFile?.delete()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.logError("ROM", "Error extracting archive: ${e.message}", e)
                    }
                }

                val currentTargetFile = targetFile
                if (currentTargetFile == null || !currentTargetFile.exists()) {
                    val uriStr = rom.uri.toString()
                    var decodedUri = uriStr
                    repeat(2) { decodedUri = try { Uri.decode(decodedUri) } catch (_: Exception) { decodedUri } }
                    var resolvedPath = when {
                        decodedUri.contains("/document/primary:") -> {
                            "/storage/emulated/0/" + decodedUri.substringAfter("/document/primary:").substringBefore("?")
                        }
                        decodedUri.contains("/tree/primary:") && decodedUri.contains("/document/") -> {
                            val docPart = decodedUri.substringAfterLast("/")
                            if (docPart.startsWith("primary:")) {
                                "/storage/emulated/0/" + docPart.substringAfter("primary:").substringBefore("?")
                            } else {
                                "/storage/emulated/0/" + decodedUri.substringAfter("/tree/primary:").substringBefore("/document/").substringBefore("?")
                            }
                        }
                        decodedUri.contains("primary:") -> {
                            "/storage/emulated/0/" + decodedUri.substringAfter("primary:").substringBefore("?")
                        }
                        decodedUri.contains("/storage/") -> {
                            val sIdx = decodedUri.indexOf("/storage/")
                            decodedUri.substring(sIdx).substringBefore("?")
                        }
                        else -> null
                    }

                    if (resolvedPath == null && decodedUri.contains(":")) {
                        val docSegment = decodedUri.substringAfter("/document/", "").substringBefore("?")
                            .ifEmpty { decodedUri.substringAfter("/tree/", "").substringBefore("?") }
                        val vol = docSegment.substringBefore(":", "")
                        val sub = docSegment.substringAfter(":", "")
                        if (vol.isNotBlank() && sub.isNotBlank() && vol != "primary") {
                            val candidateSd = "/storage/$vol/$sub"
                            if (File(candidateSd).exists()) {
                                resolvedPath = candidateSd
                            }
                        }
                    }

                    if (resolvedPath != null) {
                        val candidate = File(resolvedPath)
                        if (candidate.exists() && candidate.canRead()) {
                            targetFile = candidate
                            targetUri = Uri.fromFile(candidate)
                            TelemetryLogger.log("ROM_PERF", "⚡ [ZERO-COPY ACTIVO] Ruta física directa resuelta: ${candidate.absolutePath} (${candidate.length()} bytes)")
                            android.util.Log.i("ROM_PERF", "⚡ [ZERO-COPY ACTIVO] Ruta directa: ${candidate.absolutePath}")
                        }
                    }
                }

                // Fallback de seguridad adicional para GameCube / GameCube HD: si targetFile aún no existe o es de 0 bytes, buscar en roms/gc/
                val curGcCheckFile = targetFile
                if ((isGcRom || isGchdRom) && (curGcCheckFile == null || !curGcCheckFile.exists() || curGcCheckFile.length() <= 1024 * 1024L)) {
                    val resolvedGcRom = GameCubeHdHelper.resolveRealGcRom(
                        context = getApplication(),
                        rom = effectiveRomItem,
                        existingGcRoms = _uiState.value.gcRomList,
                        gcFolderUriFallback = _uiState.value.selectedGcFolderUri
                    )
                    if (resolvedGcRom != null) {
                        targetUri = resolvedGcRom.uri
                        targetFile = romManager.resolveUriToFile(resolvedGcRom.uri)
                    }
                }

                val curCheckFile = targetFile
                val isDiscImage = (curCheckFile?.extension?.lowercase() in listOf("chd", "iso", "cso", "pbp", "img", "m3u", "cue", "ccd", "bin", "cdi", "gdi", "rvz", "gcz", "ciso", "gcm", "wbfs", "wia", "wad", "dol", "elf", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf")) ||
                        (ext in listOf("chd", "iso", "cso", "pbp", "img", "m3u", "cue", "ccd", "bin", "cdi", "gdi", "rvz", "gcz", "ciso", "gcm", "wbfs", "wia", "wad", "dol", "elf", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf")) || (curCheckFile != null && curCheckFile.length() > 32 * 1024 * 1024L)

                // If targetFile is not a direct physical file (e.g. SAF content URI from another provider)
                // and the file is a disc image (.chd, .iso, etc.) or an Arcade/NeoGeo ROMset (.zip/.7z), stream-copy intact to local disk cache so Libretro has a real path with the exact filename.
                if ((curCheckFile == null || !curCheckFile.exists() || !curCheckFile.canRead()) && (isDiscImage || isArcadeRomSet)) {
                    try {
                        val cacheDir = File(getApplication<Application>().cacheDir, "disc_cache")
                        cacheDir.mkdirs()
                        val safeSimpleName = File(rom.fileName).name
                        cleanTempRomCaches(reason = "before_disc_copy", keepRomDirName = null, keepDiscFileName = safeSimpleName)
                        val destFile = File(cacheDir, safeSimpleName)
                        if (!destFile.exists() || destFile.length() == 0L) {
                            TelemetryLogger.log("ROM_PERF", "⚠️ [AVISO DE COPIA] Copiando $safeSimpleName (${rom.sizeBytes} bytes) a disc_cache... Esto ralentizará el arranque.")
                            android.util.Log.w("ROM_PERF", "⚠️ [AVISO DE COPIA] Copiando a disc_cache: $safeSimpleName")
                            _uiState.update { it.copy(statusMessage = "Cargando ROM ($safeSimpleName)...") }
                            romManager.openRomInputStream(rom.uri, resolvedFile)?.buffered(128 * 1024)?.use { input ->
                                destFile.outputStream().buffered(128 * 1024).use { output ->
                                    input.copyTo(output, bufferSize = 128 * 1024)
                                }
                            }
                            TelemetryLogger.log("ROM_PERF", "✅ [COPIA COMPLETADA] Guardado en disc_cache: ${destFile.absolutePath}")
                        } else {
                            TelemetryLogger.log("ROM_PERF", "ℹ️ [CACHÉ EXISTENTE] Reutilizando copia previa en disc_cache: ${destFile.absolutePath}")
                        }
                        if (destFile.exists() && destFile.length() > 0) {
                            // If this is an Arcade/NeoGeo/NAOMI/Atomiswave ROMset in disc_cache, also copy its specific BIOS zip alongside it
                            if (isArcadeRomSet) {
                                val neededArcadeBios = when (sysTag.uppercase()) {
                                    "NEOGEO", "NEOGEOCD" -> listOf("neogeo.zip")
                                    "NAOMI" -> listOf("naomi.zip")
                                    "NAOMI2" -> listOf("naomi2.zip")
                                    "ATOMISWAVE" -> listOf("awbios.zip")
                                    else -> emptyList()
                                }
                                for (arcadeBios in neededArcadeBios) {
                                    val sysBios = File(preInitSysDir, arcadeBios).takeIf { it.exists() && it.length() > 0 }
                                        ?: File(File(preInitSysDir, "dc"), arcadeBios).takeIf { it.exists() && it.length() > 0 }
                                        ?: File(File(preInitSysDir, "fbneo"), arcadeBios).takeIf { it.exists() && it.length() > 0 }
                                    if (sysBios != null) {
                                        val cacheBios = File(cacheDir, arcadeBios)
                                        if (!cacheBios.exists()) {
                                            try { sysBios.copyTo(cacheBios, overwrite = false) } catch (_: Exception) {}
                                        }
                                    }
                                }
                            }
                            targetFile = destFile
                            targetUri = Uri.fromFile(destFile)
                            TelemetryLogger.log("ROM", "ROM/Disc image cached to local filesystem: ${destFile.absolutePath} (${destFile.length()} bytes)")
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.logError("ROM", "Error caching disc image for direct path loading", e)
                    }
                }

                val isMsuExt = ext in listOf("msu", "pcm") ||
                        (targetFile?.extension?.lowercase() in listOf("msu", "pcm")) ||
                        (resolvedFile?.extension?.lowercase() in listOf("msu", "pcm")) ||
                        rom.fileName.endsWith(".msu", ignoreCase = true) ||
                        rom.fileName.endsWith(".pcm", ignoreCase = true)

                if (isMsuExt) {
                    try {
                        val baseName = (targetFile?.nameWithoutExtension ?: resolvedFile?.nameWithoutExtension ?: rom.fileName.substringBeforeLast('.')).trim()
                        var companionFile: File? = null

                        // CASO A: Ruta física directa (java.io.File o resolución desde URI)
                        val romPath = targetFile?.absolutePath ?: resolvedFile?.absolutePath ?: run {
                            if (rom.uri.scheme == "file") rom.uri.path else null
                        } ?: BoxartManager.resolveDirectoryFromUri(rom.uri)?.let { dir ->
                            val f = File(dir, rom.fileName)
                            if (f.exists()) f.absolutePath else null
                        } ?: run {
                            val decoded = try { Uri.decode(rom.uri.toString()) } catch (_: Exception) { rom.uri.toString() }
                            val sIdx = decoded.indexOf("/storage/")
                            if (sIdx != -1) {
                                val f = File(decoded.substring(sIdx).substringBefore('?'))
                                if (f.exists()) f.absolutePath else null
                            } else null
                        }

                        val parentDir = if (!romPath.isNullOrBlank()) {
                            val f = File(romPath)
                            if (f.isDirectory) f else f.parentFile
                        } else {
                            BoxartManager.resolveDirectoryFromUri(rom.uri)
                        }

                        if (parentDir != null && parentDir.exists()) {
                            val candidateSfc = File(parentDir, "$baseName.sfc")
                            val candidateSmc = File(parentDir, "$baseName.smc")
                            val candidateFig = File(parentDir, "$baseName.fig")
                            val candidateSwc = File(parentDir, "$baseName.swc")

                            companionFile = when {
                                candidateSfc.exists() && candidateSfc.length() > 0 -> candidateSfc
                                candidateSmc.exists() && candidateSmc.length() > 0 -> candidateSmc
                                candidateFig.exists() && candidateFig.length() > 0 -> candidateFig
                                candidateSwc.exists() && candidateSwc.length() > 0 -> candidateSwc
                                else -> parentDir.listFiles { f ->
                                    val e = f.extension.lowercase()
                                    (e in listOf("sfc", "smc", "fig", "swc")) && f.length() > 0
                                }?.firstOrNull { f ->
                                    f.nameWithoutExtension.equals(baseName, ignoreCase = true) ||
                                    f.nameWithoutExtension.lowercase().contains(baseName.lowercase()) ||
                                    baseName.lowercase().contains(f.nameWithoutExtension.lowercase())
                                } ?: parentDir.listFiles { f ->
                                    val e = f.extension.lowercase()
                                    (e in listOf("sfc", "smc", "fig", "swc")) && f.length() > 0
                                }?.firstOrNull()
                            }
                        }

                        // CASO B: Si se utiliza Storage Access Framework (SAF / content:// Uri)
                        if (companionFile == null || !companionFile.exists()) {
                            val msuFolderUri: Uri? = _uiState.value.selectedSnesMsu1FolderUri
                                ?: prefSettings.lastSnesMsu1FolderUri?.let { Uri.parse(it) }
                            var parentDoc: DocumentFile? = if (msuFolderUri != null) DocumentFile.fromTreeUri(getApplication(), msuFolderUri) else null

                            if (parentDoc == null) {
                                try {
                                    if (android.provider.DocumentsContract.isDocumentUri(getApplication(), rom.uri)) {
                                        val docId = android.provider.DocumentsContract.getDocumentId(rom.uri)
                                        if (docId.contains('/')) {
                                            val parentDocId = docId.substringBeforeLast('/')
                                            val treeUri = android.provider.DocumentsContract.buildTreeDocumentUri(rom.uri.authority, parentDocId)
                                            parentDoc = DocumentFile.fromTreeUri(getApplication(), treeUri)
                                        }
                                    }
                                } catch (_: Exception) {}
                            }

                            val siblingDoc = parentDoc?.findFile("$baseName.sfc")
                                ?: parentDoc?.findFile("$baseName.smc")
                                ?: parentDoc?.findFile("$baseName.fig")
                                ?: parentDoc?.findFile("$baseName.swc")
                                ?: parentDoc?.listFiles()?.firstOrNull { f ->
                                    val fn = f.name ?: ""
                                    val e = fn.substringAfterLast('.', "").lowercase()
                                    (e in listOf("sfc", "smc", "fig", "swc")) &&
                                            (fn.substringBeforeLast('.').equals(baseName, ignoreCase = true) ||
                                             fn.substringBeforeLast('.').lowercase().contains(baseName.lowercase())) &&
                                            f.length() > 0
                                } ?: parentDoc?.listFiles()?.firstOrNull { f ->
                                    val fn = f.name ?: ""
                                    val e = fn.substringAfterLast('.', "").lowercase()
                                    (e in listOf("sfc", "smc", "fig", "swc")) && f.length() > 0
                                }

                            if (siblingDoc != null) {
                                TelemetryLogger.log("ROM", "MSU-1 SAF: Redirigiendo a ${siblingDoc.name}")
                                val physicalDir = BoxartManager.resolveDirectoryFromUri(rom.uri)
                                val physicalSibling = if (physicalDir != null && physicalDir.exists()) {
                                    File(physicalDir, siblingDoc.name ?: "$baseName.sfc").takeIf { it.exists() && it.length() > 0 }
                                } else null

                                if (physicalSibling != null) {
                                    companionFile = physicalSibling
                                    targetUri = Uri.fromFile(physicalSibling)
                                } else {
                                    targetUri = siblingDoc.uri
                                }
                            }
                        }

                        if (companionFile != null && companionFile.exists() && companionFile.length() > 0) {
                            targetFile = companionFile
                            targetUri = Uri.fromFile(companionFile)
                            TelemetryLogger.log("ROM", "MSU-1: Redirigiendo de .msu a ROM real: ${companionFile.name} (${companionFile.length()} bytes)")
                        } else {
                            TelemetryLogger.logError("ROM", "Error: No se encontró archivo .sfc o .smc junto al .msu para $baseName")
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.logError("MSU1", "Error resolving companion for MSU1", e)
                    }
                }

                // Mega Drive MSU-MD / MD+ safeguard:
                // - If MD+ cartridge (.md/.gen/.smd or .bin cartridge with audio-only .cue), load the cartridge ROM in the same folder.
                // - If Mode-1 CD MSU-MD (.cue with MODE1/MODE2, .chd, .iso), launch directly by fullpath in Genesis Plus GX.
                if (isMdMsuRom) {
                    val curExt = (targetFile?.extension ?: ext).lowercase()
                    if (curExt !in listOf("md", "gen", "smd")) {
                        try {
                            val parentDir = targetFile?.parentFile ?: BoxartManager.resolveDirectoryFromUri(targetUri)
                            if (parentDir != null && parentDir.exists()) {
                                val baseName = (targetFile?.nameWithoutExtension ?: File(effectiveRomItem.fileName).nameWithoutExtension)
                                val mdCandidates = parentDir.listFiles { f ->
                                    f.isFile && f.extension.lowercase() in listOf("md", "gen", "smd") && f.length() > 0L
                                }?.sortedByDescending { it.extension.equals("md", ignoreCase = true) } ?: emptyList()
                                val mdCompanion = mdCandidates.firstOrNull { f ->
                                    f.nameWithoutExtension.equals(baseName, ignoreCase = true)
                                } ?: mdCandidates.firstOrNull()
                                if (mdCompanion != null && mdCompanion.exists()) {
                                    targetFile = mdCompanion
                                    targetUri = Uri.fromFile(mdCompanion)
                                    TelemetryLogger.log("ROM", "MSU-MD: Redirigiendo a ROM de cartucho: ${mdCompanion.name} (${mdCompanion.length()} bytes)")
                                } else if (curExt == "cue") {
                                    val isDataCue = targetFile?.let { romManager.cueHasDataTrack(it) } ?: romManager.cueHasDataTrack(targetUri)
                                    if (!isDataCue) {
                                        val binCandidates = parentDir.listFiles { f ->
                                            f.isFile && f.extension.equals("bin", ignoreCase = true) && f.length() > 0L
                                        } ?: emptyArray()
                                        val cartBin = binCandidates.firstOrNull {
                                            it.nameWithoutExtension.equals(baseName, ignoreCase = true) && romManager.isMdCartridgeBin(it)
                                        } ?: binCandidates.firstOrNull { romManager.isMdCartridgeBin(it) }
                                            ?: binCandidates.firstOrNull { f ->
                                                val fn = f.name.lowercase()
                                                f.nameWithoutExtension.equals(baseName, ignoreCase = true) || (!fn.contains("track") && !fn.contains("pista"))
                                            }
                                        if (cartBin != null && cartBin.exists()) {
                                            targetFile = cartBin
                                            targetUri = Uri.fromFile(cartBin)
                                            TelemetryLogger.log("ROM", "MD+: Redirigiendo de .cue de audio a cartucho .bin: ${cartBin.name} (${cartBin.length()} bytes)")
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            TelemetryLogger.logError("MSUMD", "Error resolving cartridge/disc for MSU-MD", e)
                        }
                    }
                }

                val finalTargetFile = targetFile
                val finalTargetExt = (finalTargetFile?.extension ?: ext).lowercase()
                val hasPhysicalFile = finalTargetFile != null && finalTargetFile.exists() && finalTargetFile.canRead() && finalTargetFile.length() > 0
                val requiresFullpathDiskCore = isPsxRom || isDreamcastRom || isNaomiRom || isNaomi2Rom || isAtomiswaveRom || isSaturnRom || isGcRom || isGchdRom || isTriforceRom || isWiiRom || isN3dsRom || isPspRom || sysTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NEOGEOCD", "NAOMI", "NAOMI2", "ATOMISWAVE", "SEGACD", "GC", "GCHD", "TRIFORCE", "WII", "3DS", "PSP") || (sysTag == "PCE" && isDiscImage) || (isMdMsuRom && finalTargetExt in listOf("cue", "chd", "iso", "ccd", "m3u"))

                TelemetryLogger.log("ROM", "Loading ROM: ${effectiveRomItem.fileName} (${if (hasPhysicalFile) finalTargetFile!!.length() else effectiveRomItem.sizeBytes} bytes, ext: ${finalTargetFile?.extension ?: effectiveRomItem.extension}, system: $sysTag, mode=$startMode)")

                // Dual load handling:
                // Only pass null bytes for true disc images / arcade fullpath games > 64MB! Cartridge games (N64, SNES, MSU-1, GBA, etc.) must always deliver their ROM bytes!
                val finalRomBytes = if (hasPhysicalFile && (requiresFullpathDiskCore || finalTargetFile!!.length() > 64 * 1024 * 1024L)) {
                    null
                } else {
                    (if (hasPhysicalFile && finalTargetFile!!.length() > 0) {
                        try { finalTargetFile.readBytes() } catch (_: Exception) { null }
                    } else null)
                        ?: romManager.readRomBytes(targetUri, sysTag)
                        ?: romManager.readRomBytes(rom.uri, sysTag)
                }

                if (finalRomBytes == null && !hasPhysicalFile) {
                    TelemetryLogger.logError("ROM", "Could not read ROM bytes for ${effectiveRomItem.fileName}")
                    _uiState.update { it.copy(statusMessage = "Error: No se pudo leer el archivo de la ROM") }
                    return@launch
                }

                val cleanSimpleFileName = File(effectiveRomItem.fileName).name
                val cleanBaseRomName = cleanSimpleFileName.substringBeforeLast('.')
                val extractedTargetName = finalTargetFile?.name?.takeIf { !it.endsWith(".zip", ignoreCase = true) && !it.endsWith(".7z", ignoreCase = true) }
                val effectiveRomName = when {
                    sysTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NEOGEOCD", "NAOMI", "NAOMI2", "ATOMISWAVE", "GC", "GCHD", "TRIFORCE", "WII", "3DS", "PSP") -> finalTargetFile?.name ?: cleanSimpleFileName
                    !innerFileName.isNullOrBlank() -> File(innerFileName).name
                    isDreamcastRom || isNaomiRom || isNaomi2Rom || isAtomiswaveRom || isSaturnRom || isPsxRom || isGcRom || isTriforceRom || isWiiRom || isN3dsRom || isPspRom || ext in listOf("chd", "cdi", "gdi", "rvz", "gcz", "ciso", "cso", "gcm", "wbfs", "wia", "wad", "pbp", "prx", "3ds", "cia", "cxi", "cci", "app", "3dsx", "axf") -> extractedTargetName ?: cleanSimpleFileName
                    isSg1000Rom -> extractedTargetName ?: "$cleanBaseRomName.sg"
                    isMasterSystemRom -> extractedTargetName ?: "$cleanBaseRomName.sms"
                    isGameGearRom -> extractedTargetName ?: "$cleanBaseRomName.gg"
                    isGenesisRom || isMdMsuRom -> extractedTargetName ?: "$cleanBaseRomName.md"
                    is32xRom -> extractedTargetName ?: "$cleanBaseRomName.32x"
                    isNesRom -> extractedTargetName ?: "$cleanBaseRomName.nes"
                    isSnesRom -> extractedTargetName ?: "$cleanBaseRomName.sfc"
                    isGbaRom -> extractedTargetName ?: "$cleanBaseRomName.gba"
                    isPceRom -> extractedTargetName ?: "$cleanBaseRomName.pce"
                    isSgxRom -> extractedTargetName ?: "$cleanBaseRomName.sgx"
                    isNgpRom -> extractedTargetName ?: "$cleanBaseRomName.ngp"
                    isNgpcRom -> extractedTargetName ?: "$cleanBaseRomName.ngc"
                    isWsRom -> extractedTargetName ?: "$cleanBaseRomName.ws"
                    isWscRom -> extractedTargetName ?: "$cleanBaseRomName.wsc"
                    isN64Rom -> extractedTargetName ?: "$cleanBaseRomName.${if (ext in listOf("z64", "v64")) ext else "n64"}"
                    isNdsRom -> extractedTargetName ?: "$cleanBaseRomName.${if (ext in listOf("dsi", "ids")) ext else "nds"}"
                    sysTag == "GBC" -> extractedTargetName ?: "$cleanBaseRomName.gbc"
                    sysTag == "GB" -> extractedTargetName ?: "$cleanBaseRomName.gb"
                    else -> extractedTargetName ?: finalTargetFile?.name ?: cleanSimpleFileName
                }

                val romPathToPass = if (hasPhysicalFile) {
                    if (sysTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NEOGEOCD", "NAOMI", "NAOMI2", "ATOMISWAVE", "GC", "GCHD", "TRIFORCE", "WII", "3DS", "PSP")) {
                        finalTargetFile!!.absolutePath
                    } else if (finalTargetFile!!.extension.lowercase() in listOf("zip", "7z")) {
                        File(finalTargetFile.parentFile, effectiveRomName).absolutePath
                    } else {
                        finalTargetFile.absolutePath
                    }
                } else {
                    effectiveRomName
                }
                val context = getApplication<android.app.Application>()
                val sysDirFile = BiosManager.getSystemDir(context).apply { mkdirs() }
                val saveSysFolder = getSystemFolderTag(effectiveRomItem)
                val saveCoreFolder = if (isGcRom || isGchdRom || isTriforceRom || isWiiRom) "dolphin-emu" else getCoreFolderTag()
                val saveDirFile = File(File(getBaseSavesDir(sysTag), saveSysFolder), saveCoreFolder).apply { mkdirs() }
                val sysDir = sysDirFile.absolutePath
                val saveDir = saveDirFile.absolutePath
                nativeLibretro.nativeSetSystemDirectory(sysDir)
                nativeLibretro.nativeSetSaveDirectory(saveDir)

                if ((isGcRom || isGchdRom || isTriforceRom || isWiiRom) && (saveDir != preInitSaveDir || finalTargetFile != resolvedFile)) {
                    GameCubeHdHelper.ensureDolphinSysAndWiiNandPrepared(
                        context = context,
                        sysDirFile = sysDirFile,
                        saveDirFile = saveDirFile,
                        romFile = finalTargetFile,
                        romUri = targetUri,
                        fallbackFileName = effectiveRomItem.fileName,
                        isWii = isWiiRom,
                        isTriforce = isTriforceRom,
                        triforceFolderUri = _uiState.value.selectedTriforceFolderUri
                    )
                }

                if (isGchdRom) {
                    GameCubeHdHelper.prepareHdTexturesForLaunch(
                        context = context,
                        rom = effectiveRomItem.copy(uri = targetUri),
                        gchdFolderUri = _uiState.value.selectedGchdFolderUri,
                        saveDirFile = saveDirFile,
                        sysDirFile = sysDirFile,
                        extraSaveDirs = listOfNotNull(
                            File(preInitSaveDir),
                            saveDirFile.parentFile,
                            File(getBaseSavesDir("GC"), "gc/dolphin-emu"),
                            File(getBaseSavesDir("GCHD"), "gchd/dolphin-emu")
                        )
                    )
                } else if (isGcRom || isTriforceRom || isWiiRom) {
                    GameCubeHdHelper.disableHdTexturesForStandardLaunch(
                        context = context,
                        saveDirFile = saveDirFile,
                        sysDirFile = sysDirFile,
                        extraSaveDirs = listOfNotNull(
                            File(preInitSaveDir),
                            saveDirFile.parentFile,
                            File(getBaseSavesDir("GC"), "gc/dolphin-emu"),
                            File(getBaseSavesDir("GCHD"), "gchd/dolphin-emu")
                        )
                    )
                }

                // Pre-create GLideN64 shader and cache directories for N64 games
                if (isN64Rom) {
                    try {
                        val mupenSys = File(sysDirFile, "Mupen64plus").apply { mkdirs() }
                        File(mupenSys, "shaders").mkdirs()
                        File(mupenSys, "cache").mkdirs()
                        val mupenSave = File(saveDirFile, "Mupen64plus").apply { mkdirs() }
                        File(mupenSave, "shaders").mkdirs()
                        File(mupenSave, "cache").mkdirs()
                    } catch (e: Exception) {
                        TelemetryLogger.logError("N64", "Error creating GLideN64 directories", e)
                    }
                }

                val byteCount = finalRomBytes?.size ?: 0
                val activePsxBios = prefSettings.selectedPsxBios ?: "scph5501.bin"
                nativeLibretro.nativeSetSelectedBios("psx", activePsxBios)
                val sysTagCurrent = sysTag.ifBlank { _uiState.value.systemTag }
                nativeLibretro.nativeSetSelectedBios("system_tag", sysTagCurrent)
                val skip = getSkipBiosValueForTag(sysTagCurrent)
                BiosManager.applySkipBiosFileRename(getApplication(), sysTagCurrent, skip)
                nativeLibretro.nativeSetSkipBios(skip)
                nativeLibretro.nativeSetCoreResolutionScale(_uiState.value.getResolutionScaleForSystem(sysTagCurrent))
                val preLoadOverclock = resolveCpuOverclockForTag(sysTagCurrent, prefSettings)
                nativeLibretro.nativeSetCpuOverclock(preLoadOverclock)
                nativeLibretro.nativeSetSaturnLanguage(prefSettings.saturnLanguage)
                nativeLibretro.nativeSetBiosLanguage(prefSettings.biosLanguage)
                nativeLibretro.nativeSetSelectedBios("n3ds_lang", prefSettings.n3dsLanguage)
                nativeLibretro.nativeSetSelectedBios("psp_lang", prefSettings.pspLanguage)
                nativeLibretro.nativeSetDreamcastSettings(prefSettings.dreamcastRegion, prefSettings.dreamcastLanguage, prefSettings.dreamcastBootToBios)
                nativeLibretro.nativeSetWiiSettings(prefSettings.wiiSensorBarPosition, prefSettings.wiiControllerMode)
                KeyMappingManager.setActiveSystemTag(sysTagCurrent)
                val biosFile = File(sysDirFile, activePsxBios)
                val biosExists = biosFile.exists() && biosFile.length() > 0
                TelemetryLogger.log("BIOS", "Directorio system pasado a Libretro: $sysDir")
                TelemetryLogger.log("PSX BIOS", "Skip BIOS: $skip | Archivo: $activePsxBios | Existe: $biosExists")
                android.util.Log.i("PSX_BIOS", "[PSX BIOS] Skip BIOS: $skip | Archivo: $activePsxBios | Existe: $biosExists | SysDir: $sysDir")

                // For 3D HW systems (N64, Dreamcast, Saturn, PSP, and PSX SwanStation), ensure ANativeWindow is mounted in Compose before nativeLoadGame runs context_reset()
                val currentCoreName = currentCore.name.lowercase()
                val prefPsxCore = prefSettings.preferredPsxCoreFile?.lowercase() ?: ""
                val isSwanStationCore = currentCoreName.contains("swanstation") || currentCoreName.contains("duckstation") ||
                        prefPsxCore.contains("swanstation") || prefPsxCore.contains("duckstation")
                val isHwSystem = isN64Rom || isDreamcastRom || isNaomiRom || isNaomi2Rom || isAtomiswaveRom || isSaturnRom || isGcRom || isGchdRom || isTriforceRom || isWiiRom || isPspRom || (isPsxRom && isSwanStationCore)
                val isInitialBezelValid = initialBezel != null && !BoxartManager.isBezelMismatchedForSystem(initialBezel, sysTag, effectiveRomItem)
                val preResolvedBezel = if (!prefSettings.showBezel) {
                    null
                } else if (sysTag.equals(initialSysTag, ignoreCase = true) && isInitialBezelValid) {
                    initialBezel
                } else {
                    BoxartManager.getGameOrSystemBezelFile(getApplication(), effectiveRomItem, sysTag, _uiState.value.bezelLoadingMode)
                }
                if (isHwSystem) {
                    _uiState.update {
                        it.copy(
                            isHwRenderActive = true,
                            currentGameTitle = BoxartManager.cleanTitle(effectiveRomItem.fileName.ifBlank { effectiveRomItem.internalTitle }),
                            currentGameRom = effectiveRomItem.copy(systemTag = uiBadgeSysTag),
                            currentCustomBezelFile = preResolvedBezel,
                            aspectRatioMode = when {
                                sysTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE") -> AspectRatioMode.WIDESCREEN_16_9
                                preResolvedBezel != null || sysTag !in listOf("GB", "GBC", "DMG", "GBA", "WS", "WSC", "NGP", "NGPC") -> AspectRatioMode.CRT_4_3
                                else -> AspectRatioMode.ORIGINAL_10_9
                            },
                            showBezel = prefSettings.showBezel,
                            systemTag = uiBadgeSysTag,
                            coreRotationDegrees = 0,
                            coreVideoAspectRatio = 0f
                        )
                    }
                    var waitCount = 0
                    while (!nativeLibretro.nativeHasSurface() && waitCount < 35) {
                        delay(15)
                        waitCount++
                    }
                    TelemetryLogger.log("HW_SURFACE", "ANativeWindow synchronization before nativeLoadGame: hasSurface=${nativeLibretro.nativeHasSurface()} (${waitCount * 15}ms)")
                }

                val introStartTime = if ((isTriforceRom || isPspRom) && !skip) {
                    val introFile = if (isPspRom) {
                        BiosManager.ensurePspBiosIntroExtracted(getApplication())
                    } else {
                        BiosManager.ensureTriforceBiosIntroExtracted(getApplication())
                    }
                    val defaultAssetName = if (isPspRom) "psp_bios_intro.mp4" else "triforce_bios_intro.mp4"
                    val introPath = if (introFile != null) {
                        introFile.absolutePath
                    } else {
                        defaultAssetName
                    }
                    val sysLabel = if (isPspRom) "Sony PSP" else "Sega Triforce"
                    TelemetryLogger.log("BIOS", "🎬 Reproduciendo intro oficial BIOS $sysLabel en paralelo con la carga del juego ($introPath)")
                    BiosIntroPlaybackManager.startIntro(introPath, _uiState.value.isMuted)
                    System.currentTimeMillis()
                } else {
                    BiosIntroPlaybackManager.stopIntro()
                    0L
                }

                android.util.Log.i("ROM_LAUNCH", "Invocando nativeLoadGame ($byteCount bytes, skipBios=$skip, psxBios=$activePsxBios) con ruta: $romPathToPass")
                TelemetryLogger.log("ROM_LAUNCH", "Invocando nativeLoadGame ($byteCount bytes, skipBios=$skip, psxBios=$activePsxBios) con ruta: $romPathToPass")
                TelemetryLogger.flushPendingLogsToDiskSync()
                val loaded = withContext(emulationThreadDispatcher + kotlinx.coroutines.NonCancellable) {
                    if (activeLoadToken.get() != loadToken) {
                        false
                    } else {
                        nativeLibretro.nativeLoadGame(finalRomBytes, romPathToPass)
                    }
                }
                if (!isActive || activeLoadToken.get() != loadToken) {
                    BiosIntroPlaybackManager.stopIntro()
                    if (loaded) {
                        cleanupScope.launch(emulationThreadDispatcher) {
                            runCatching { nativeLibretro.nativeUnloadGame() }
                            runCatching { nativeLibretro.nativeUnloadCore() }
                        }
                    }
                    return@launch
                }
                if (!loaded) {
                    BiosIntroPlaybackManager.stopIntro()
                    if (isHwSystem) {
                        _uiState.update { it.copy(isGameLoaded = false, isHwRenderActive = false) }
                    }
                    val lastErr = nativeLibretro.nativeGetLastError().ifBlank { "Error devuelto por el núcleo" }
                    android.util.Log.e("ROM_LAUNCH", "Libretro core returned false on load_game para $effectiveRomName: $lastErr")
                    TelemetryLogger.logError("ROM", "Libretro core returned false on load_game for $effectiveRomName: $lastErr")
                    withContext(emulationThreadDispatcher + kotlinx.coroutines.NonCancellable) {
                        runCatching { nativeLibretro.nativeUnloadGame() }
                        runCatching { nativeLibretro.nativeUnloadCore() }
                    }
                    _uiState.update { it.copy(statusMessage = "⚠️ El núcleo no pudo iniciar '$effectiveRomName'. Prueba a cambiar de núcleo en Ajustes ⚙️ > Sistema (no es un fallo de la ROM).") }
                    return@launch
                }

                if (introStartTime > 0L) {
                    val maxVideoDurationMs = 7500L
                    while (isActive &&
                           activeLoadToken.get() == loadToken &&
                           BiosIntroPlaybackManager.activeIntroVideoPath.value != null &&
                           (System.currentTimeMillis() - introStartTime) < maxVideoDurationMs &&
                           !getSkipBiosValueForTag(sysTagCurrent)) {
                        delay(25)
                    }
                    BiosIntroPlaybackManager.stopIntro()
                }
                if (!isActive || activeLoadToken.get() != loadToken) {
                    cleanupScope.launch(emulationThreadDispatcher) {
                        runCatching { nativeLibretro.nativeUnloadGame() }
                        runCatching { nativeLibretro.nativeUnloadCore() }
                    }
                    return@launch
                }

                TelemetryLogger.log("GAME", "Game '${rom.internalTitle}' loaded into core successfully.")

                // Reset frameBitmap and currentBitmap so no previous console screen can linger
                val initW = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else 640 }
                val initH = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else 480 }
                frameBitmap = Bitmap.createBitmap(initW, initH, Bitmap.Config.ARGB_8888).apply {
                    eraseColor(android.graphics.Color.BLACK)
                }
                _currentBitmap.value = null

                // Set system-specific CPU Overclock across all 45 systems
                val sysTagUpper = sysTag.uppercase()
                val sysOverclock = when (sysTagUpper) {
                    "NES", "NINTENDO_NES", "FC" -> prefSettings.cpuOverclockNes
                    "GB" -> prefSettings.cpuOverclockGb
                    "GBC" -> prefSettings.cpuOverclockGbc
                    "GBA", "GAME_BOY_ADVANCE", "AGB" -> prefSettings.cpuOverclockGba
                    "SNES", "SUPER_NINTENDO" -> prefSettings.cpuOverclockSnes
                    "SNES_MSU1", "MSU1", "SNES_MSU" -> prefSettings.cpuOverclockSnesMsu1
                    "SATELLAVIEW", "BSX", "BS-X" -> prefSettings.cpuOverclockSatellaview
                    "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> prefSettings.cpuOverclockSufami
                    "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> prefSettings.cpuOverclockSg1000
                    "SMS", "MASTER_SYSTEM", "SEGA_MASTER_SYSTEM" -> prefSettings.cpuOverclockMasterSystem
                    "GG", "GAME_GEAR", "SEGA_GAME_GEAR" -> prefSettings.cpuOverclockGameGear
                    "GENESIS", "SEGA_GENESIS", "MD", "MEGADRIVE" -> prefSettings.cpuOverclockGenesis
                    "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> prefSettings.cpuOverclockMegadriveMsu
                    "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> prefSettings.cpuOverclockSegaCd
                    "32X", "SEGA_32X" -> prefSettings.cpuOverclock32x
                    "PCE", "PC_ENGINE", "TURBOGRAFX" -> prefSettings.cpuOverclockPce
                    "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> prefSettings.cpuOverclockPceCd
                    "SGX", "SUPERGRAFX" -> prefSettings.cpuOverclockSgx
                    "NGP", "NEO_GEO_POCKET" -> prefSettings.cpuOverclockNgp
                    "NGPC", "NEO_GEO_POCKET_COLOR" -> prefSettings.cpuOverclockNgpc
                    "WS", "WONDERSWAN" -> prefSettings.cpuOverclockWs
                    "WSC", "WONDERSWAN_COLOR" -> prefSettings.cpuOverclockWsc
                    "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> prefSettings.cpuOverclockAtari2600
                    "ATARI5200", "A5200", "ATARI 5200" -> prefSettings.cpuOverclockAtari5200
                    "ATARI7800", "A7800", "ATARI 7800" -> prefSettings.cpuOverclockAtari7800
                    "LYNX", "ATARILYNX", "ATARI LYNX" -> prefSettings.cpuOverclockAtariLynx
                    "CPS1" -> prefSettings.cpuOverclockCps1
                    "CPS2" -> prefSettings.cpuOverclockCps2
                    "CPS3" -> prefSettings.cpuOverclockCps3
                    "NEOGEO", "NEO_GEO", "NG", "MVS", "AES" -> prefSettings.cpuOverclockNeoGeo
                    "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NGCD" -> prefSettings.cpuOverclockNeoGeoCd
                    "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> prefSettings.cpuOverclockPsx
                    "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> prefSettings.cpuOverclockSaturn
                    "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGADREAMCAST", "SEGA DREAMCAST" -> prefSettings.cpuOverclockDreamcast
                    "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "SEGA NAOMI" -> prefSettings.cpuOverclockNaomi
                    "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> prefSettings.cpuOverclockNaomi2
                    "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "SAMMY ATOMISWAVE" -> prefSettings.cpuOverclockAtomiswave
                    "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> prefSettings.cpuOverclockGc
                    "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> prefSettings.cpuOverclockGchd
                    "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> prefSettings.cpuOverclockTriforce
                    "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> prefSettings.cpuOverclockWii
                    "N64", "NINTENDO64", "NINTENDO_64", "NINTENDO 64" -> prefSettings.cpuOverclockN64
                    "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> prefSettings.cpuOverclockNds
                    "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS", "CITRA" -> prefSettings.cpuOverclockN3ds
                    "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PLAYSTATION PORTABLE", "PPSSPP" -> prefSettings.cpuOverclockPsp
                    else -> when {
                        is32xRom -> prefSettings.cpuOverclock32x
                        isMdMsuRom -> prefSettings.cpuOverclockMegadriveMsu
                        isGenesisRom -> prefSettings.cpuOverclockGenesis
                        isSg1000Rom -> prefSettings.cpuOverclockSg1000
                        isMasterSystemRom -> prefSettings.cpuOverclockMasterSystem
                        isGameGearRom -> prefSettings.cpuOverclockGameGear
                        isSnesRom -> prefSettings.cpuOverclockSnes
                        isPceRom -> prefSettings.cpuOverclockPce
                        isSgxRom -> prefSettings.cpuOverclockSgx
                        isNgpRom -> prefSettings.cpuOverclockNgp
                        isNgpcRom -> prefSettings.cpuOverclockNgpc
                        isWsRom -> prefSettings.cpuOverclockWs
                        isWscRom -> prefSettings.cpuOverclockWsc
                        isGbcRom -> prefSettings.cpuOverclockGbc
                        else -> prefSettings.cpuOverclockGb
                    }
                }
                _uiState.update { it.copy(cpuOverclock = sysOverclock) }
                val savedPaletteIdx = prefSettings.paletteId.coerceIn(0, paletteNames.size - 1)
                val activeNativePaletteIdx = if (isGbRom && !effectiveRomItem.isColor) savedPaletteIdx else 0

                // Load saved cheats list for this ROM
                val loadedCheats = CheatManager.loadCheatsForGame(getApplication(), rom.fileName, rom.internalTitle)

                // Execute all post-load JNI calls on emulationThreadDispatcher where the core's libco cothread and EGLContext live
                val hwRenderNow = withContext(emulationThreadDispatcher + kotlinx.coroutines.NonCancellable) {
                    if (activeLoadToken.get() != loadToken) {
                        false
                    } else {
                        nativeLibretro.nativeSetCpuOverclock(sysOverclock)
                        nativeLibretro.nativeSetPalette(activeNativePaletteIdx)
                        nativeLibretro.nativeRewindReset()

                        // Load battery save (SRAM) if present from saves/ directory (unless starting fresh)
                        if (startMode != StartGameMode.FRESH_START) {
                            loadSRAMForRom(rom)
                        }

                        if (!isRaHardcoreActive()) {
                            CheatManager.applyCheats(nativeLibretro, loadedCheats)
                        } else {
                            nativeLibretro.nativeCheatReset()
                        }

                        // Run 1 initial frame so cores like melonDS initialize their memory/video buffers
                        // before pausing for the savestate resume prompt or loading a savestate
                        nativeLibretro.nativeRunFrame()
                        val raConsoleId = RetroAchievementsManager.consoleIdForSystemTag(sysTagCurrent)
                        val raSnap = _uiState.value
                        if (raSnap.raEnabled && raSnap.raIsLoggedIn) {
                            if (raConsoleId > 0) {
                                _uiState.update { cur ->
                                    cur.copy(
                                        retroAchievements = cur.retroAchievements.copy(
                                            gameId = 0,
                                            gameTitle = "",
                                            gameHash = "",
                                            matchStatus = RaGameMatchStatus.LOADING,
                                            matchStatusDetail = "Calculando hash y verificando logros...",
                                            unlockedCount = 0,
                                            totalCount = 0,
                                            gameAchievements = emptyList(),
                                            emulatorWarning = null
                                        )
                                    )
                                }
                                TelemetryLogger.log("RA", "Verificando hash de «$effectiveRomName» en RetroAchievements (consola RA #$raConsoleId)...")
                                val okLoad = runCatching {
                                    nativeLibretro.nativeRaLoadGame(raConsoleId, romPathToPass, finalRomBytes)
                                }.getOrDefault(false)
                                if (!okLoad) {
                                    _uiState.update { cur ->
                                        cur.copy(
                                            retroAchievements = cur.retroAchievements.copy(
                                                matchStatus = RaGameMatchStatus.ERROR,
                                                matchStatusDetail = "No se pudo iniciar el lector de hash para «$effectiveRomName»."
                                            )
                                        )
                                    }
                                    TelemetryLogger.log("RA_HASH", "⚠️ No se pudo invocar nativeRaLoadGame para «$effectiveRomName».")
                                }
                            } else {
                                val msg = "El sistema $sysTagCurrent no cuenta con soporte en RetroAchievements."
                                _uiState.update { cur ->
                                    cur.copy(
                                        retroAchievements = cur.retroAchievements.copy(
                                            gameId = 0,
                                            gameTitle = "",
                                            gameHash = "",
                                            matchStatus = RaGameMatchStatus.UNSUPPORTED_SYSTEM,
                                            matchStatusDetail = msg,
                                            unlockedCount = 0,
                                            totalCount = 0,
                                            gameAchievements = emptyList()
                                        )
                                    )
                                }
                                TelemetryLogger.log("RA", "ℹ️ $msg")
                                showRaBanner(
                                    RaBannerNotification(
                                        kind = RaBannerKind.WARNING,
                                        badgeLabel = "RETROACHIEVEMENTS",
                                        title = "Sistema sin soporte de logros",
                                        description = msg
                                    ),
                                    durationMs = 3800L
                                )
                            }
                        } else {
                            val msg = if (!raSnap.raEnabled) {
                                "RetroAchievements desactivado en Ajustes > 🏆 Logros."
                            } else {
                                "Inicia sesión en Ajustes > 🏆 Logros para activar logros."
                            }
                            _uiState.update { cur ->
                                cur.copy(
                                    retroAchievements = cur.retroAchievements.copy(
                                        gameId = 0,
                                        gameTitle = "",
                                        gameHash = "",
                                        matchStatus = RaGameMatchStatus.DISABLED,
                                        matchStatusDetail = msg,
                                        unlockedCount = 0,
                                        totalCount = 0,
                                        gameAchievements = emptyList()
                                    )
                                )
                            }
                        }
                        val vW = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else initW }
                        val vH = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else initH }
                        if (frameBitmap.width != vW || frameBitmap.height != vH) {
                            frameBitmap = Bitmap.createBitmap(vW, vH, Bitmap.Config.ARGB_8888)
                        }
                        val usesOffscreenCanvasInit = sysTag.contains("3DS", ignoreCase = true) || sysTag.contains("NDS", ignoreCase = true) || sysTag.equals("DS", ignoreCase = true)
                        if ((usesOffscreenCanvasInit || !nativeLibretro.nativeIsHwRenderActive() || !nativeLibretro.nativeHasSurface()) && nativeLibretro.nativeRenderToBitmap(frameBitmap)) {
                            _currentBitmap.value = frameBitmap
                            _frameTick.value++
                        }

                        nativeLibretro.nativeIsHwRenderActive()
                    }
                }
                if (!isActive || activeLoadToken.get() != loadToken) {
                    BiosIntroPlaybackManager.stopIntro()
                    cleanupScope.launch(emulationThreadDispatcher) {
                        runCatching { nativeLibretro.nativeUnloadGame() }
                        runCatching { nativeLibretro.nativeUnloadCore() }
                    }
                    return@launch
                }
                val customBezelFile = if (!prefSettings.showBezel) {
                    null
                } else {
                    preResolvedBezel ?: BoxartManager.getGameOrSystemBezelFile(getApplication(), effectiveRomItem, sysTag, _uiState.value.bezelLoadingMode)
                }

                refreshSaveSlots(rom)

                if (!isActive || activeLoadToken.get() != loadToken) {
                    BiosIntroPlaybackManager.stopIntro()
                    cleanupScope.launch(emulationThreadDispatcher) {
                        runCatching { nativeLibretro.nativeUnloadGame() }
                        runCatching { nativeLibretro.nativeUnloadCore() }
                    }
                    return@launch
                }

                // If starting normally and savestates exist, show full in-game resume dialog immediately and keep emulation paused
                val latestSavestate = _uiState.value.saveSlots.filter { it.exists }.maxByOrNull { it.timestamp }
                val showResume = (startMode == StartGameMode.NORMAL && latestSavestate != null && !isRaHardcoreActive())
                val savesStatus = if (showResume) getRomSavesStatus(rom) else null

                KeyMappingManager.markGameSessionStarted(380L)
                touchButtonMask = 0
                physicalButtonMask = 0
                try { nativeLibretro.nativeSetJoypadState(0) } catch (_: Exception) {}

                val initCoreRot = nativeLibretro.nativeGetCoreRotation()
                val initCoreAspect = nativeLibretro.nativeGetVideoAspectRatio()

                _uiState.update {
                    it.copy(
                        isGameLoaded = true,
                        showPauseMenu = false,
                        isHwRenderActive = hwRenderNow,
                        coreRotationDegrees = initCoreRot,
                        coreVideoAspectRatio = initCoreAspect,
                        currentGameTitle = BoxartManager.cleanTitle(effectiveRomItem.fileName.ifBlank { effectiveRomItem.internalTitle }),
                        currentGameRom = effectiveRomItem.copy(systemTag = uiBadgeSysTag),
                        currentCustomBezelFile = customBezelFile,
                        aspectRatioMode = when {
                            sysTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE") -> AspectRatioMode.WIDESCREEN_16_9
                            customBezelFile != null || sysTag !in listOf("GB", "GBC", "DMG", "GBA", "WS", "WSC", "NGP", "NGPC") -> AspectRatioMode.CRT_4_3
                            else -> AspectRatioMode.ORIGINAL_10_9
                        },
                        currentPaletteIndex = savedPaletteIdx,
                        isPaused = showResume,
                        isFastForward = false,
                        isRewinding = false,
                        showBezel = prefSettings.showBezel,
                        cheats = loadedCheats,
                        statusMessage = "Jugando a ${BoxartManager.cleanTitle(effectiveRomItem.fileName.ifBlank { effectiveRomItem.internalTitle })}",
                        systemTag = uiBadgeSysTag,
                        lastPlayedRomFileName = rom.fileName,
                        pendingSavestateBanner = null,
                        showInGameResumeDialog = showResume,
                        inGameResumeStatus = savesStatus
                    )
                }

                // Initiate on-the-fly bezel download and active retry mechanism if bezels are enabled
                if (prefSettings.showBezel) {
                    startBezelResolutionAndRetry(effectiveRomItem, sysTag)
                }

                val sampleRate = nativeLibretro.nativeGetAudioSampleRate()
                audio.start(if (sampleRate > 0) sampleRate else 44100)

                // If user requested resuming from a specific savestate slot, load it immediately (unless RA Hardcore blocks savestates)
                if (startMode == StartGameMode.LOAD_SAVESTATE && savestateSlot != null && !isRaHardcoreActive()) {
                    loadStateFromSlot(savestateSlot)
                } else {
                    if (startMode == StartGameMode.LOAD_SAVESTATE && isRaHardcoreActive()) {
                        showRaBanner(
                            RaBannerNotification(
                                kind = RaBannerKind.WARNING,
                                badgeLabel = "RETROACHIEVEMENTS · HARDCORE",
                                title = "Save States bloqueados",
                                description = "En modo Hardcore el juego inicia desde cero.",
                                isHardcore = true
                            ),
                            4500L
                        )
                    }
                    startEmulationLoop()
                }
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                TelemetryLogger.logError("ROM", "Exception during loadRom for ${rom.fileName}", e)
                _uiState.update { it.copy(statusMessage = "Error al iniciar juego: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isLaunchingExternalRom = false) }
            }
        }
    }

    @Synchronized
    private fun startEmulationLoop() {
        val loopToken = emulationLoopToken.incrementAndGet()
        emulationJob?.cancel()
        emulationJob = viewModelScope.launch(emulationThreadDispatcher) {
            try {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_AUDIO)
            } catch (_: Throwable) {}
            var frameCount = 0
            var totalEmulationFrames = 0L
            currentSessionFramesExecuted = 0L
            var lastFpsCalc = System.nanoTime()
            val avFps = nativeLibretro.nativeGetAvFps().let { if (it in 45.0..60.1) it.toFloat() else 60.0f }
            val targetNanosPerFrame = (1_000_000_000.0 / avFps).toLong()
            var nextFrameNanos = System.nanoTime() + targetNanosPerFrame

            val isNdsOr3dsSystem = _uiState.value.systemTag.equals("NDS", ignoreCase = true) ||
                    _uiState.value.systemTag.contains("nds", ignoreCase = true) ||
                    _uiState.value.systemTag.contains("3ds", ignoreCase = true)
            if (_uiState.value.isHwRenderActive && !isNdsOr3dsSystem) {
                var waitSurface = 0
                while (!nativeLibretro.nativeHasSurface() && waitSurface < 30 && emulationLoopToken.get() == loopToken) {
                    delay(16)
                    waitSurface++
                }
                nextFrameNanos = System.nanoTime() + targetNanosPerFrame
            }

            while (isActive && emulationLoopToken.get() == loopToken && _uiState.value.isGameLoaded) {
                if (_uiState.value.isPaused) {
                    delay(50)
                    nextFrameNanos = System.nanoTime() + targetNanosPerFrame
                    continue
                }
                if (emulationLoopToken.get() != loopToken) break

                val isN64Or3d = _uiState.value.systemTag.contains("n64", ignoreCase = true) ||
                        _uiState.value.systemTag.contains("3ds", ignoreCase = true) ||
                        _uiState.value.systemTag.contains("dreamcast", ignoreCase = true) ||
                        _uiState.value.systemTag.contains("naomi", ignoreCase = true) ||
                        _uiState.value.systemTag.contains("atomiswave", ignoreCase = true) ||
                        _uiState.value.systemTag.contains("dc", ignoreCase = true) ||
                        _uiState.value.isHwRenderActive
                val defaultW = if (isN64Or3d) 640 else 256
                val defaultH = if (isN64Or3d) 480 else 224
                val vWidth = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else defaultW }
                val vHeight = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else defaultH }
                if (frameBitmap.width != vWidth || frameBitmap.height != vHeight) {
                    frameBitmap = Bitmap.createBitmap(vWidth, vHeight, Bitmap.Config.ARGB_8888)
                }

                // 1. Fluid Rewind Mode with Configurable Rewind Multiplier
                if (_uiState.value.isRewinding) {
                    val rewindMult = _uiState.value.rewindMultiplier
                    val stepsToRewind = rewindMult.toInt().coerceIn(1, 4)
                    var hadAnyRewindStep = false
                    for (step in 0 until stepsToRewind) {
                        val ok = nativeLibretro.nativeRewindStep()
                        if (ok) hadAnyRewindStep = true
                    }
                    if (hadAnyRewindStep) {
                        val hadFrame = nativeLibretro.nativeRenderToBitmap(frameBitmap)
                        if (hadFrame) {
                            _currentBitmap.value = frameBitmap
                        }
                        _frameTick.value++
                    }
                    // Discard pending audio during rewind for clean experience
                    nativeLibretro.nativeGetAudioSamples(audioSamples)
                    delay(18) // Smooth rate
                    nextFrameNanos = System.nanoTime() + targetNanosPerFrame
                    continue
                }

                // 2. Normal / Turbo Fast Forward Execution
                val isTurbo = _uiState.value.isFastForward
                val turboMult = if (isTurbo) _uiState.value.turboMultiplier else 1.0f
                val framesToRun = if (isTurbo) turboMult.toInt().coerceIn(1, 4) else 1

                for (step in 0 until framesToRun) {
                    nativeLibretro.nativeRunFrame()
                }

                // Capture rewind state:
                // 2D systems (GB, GBC, GBA, NES, SNES, Genesis, NeoGeo, Arcade, Atari, PCE, etc.): Always active and fluid (tiny states < 200KB).
                // Heavy 3D / large-RAM CD systems (N64, PSX, Saturn, Dreamcast, 3DS, NeoGeo CD, CPS3, HW render): Disabled by default to guarantee rock-solid 60 FPS without frame drops,
                // or optionally enabled by user in Settings with an adaptive cadence.
                totalEmulationFrames++
                currentSessionFramesExecuted = totalEmulationFrames
                val isHeavySystem = isCurrentSystemHeavy3D()
                val tagLower = _uiState.value.systemTag.lowercase()
                val shouldRecordRewind = !isHeavySystem || _uiState.value.enableRewindHeavySystems
                if (shouldRecordRewind) {
                    val isVeryHeavySystem = tagLower.contains("3ds") || tagLower.contains("dreamcast") || tagLower.contains("naomi") || tagLower.contains("atomiswave") || tagLower.contains("saturn") || tagLower.contains("neogeocd") || tagLower.contains("neocd") || tagLower.contains("gc") || tagLower.contains("wii")
                    val rewindCadence = when {
                        isVeryHeavySystem -> 12L
                        isHeavySystem -> 8L
                        else -> 4L
                    }
                    if (totalEmulationFrames % rewindCadence == 0L) {
                        nativeLibretro.nativeRecordRewindFrame()
                    }
                }

                // Auto-save SRAM (Battery Save) periodically (~every 5 seconds / 300 frames).
                // Skip periodic in-frame polling for NAND/SD-based 3D systems (3DS, GameCube, Wii) which manage
                // their own virtual NAND/SD filesystem natively and flush on pause/savestate/exit.
                val usesNativeNandSaves = tagLower.contains("3ds") || tagLower.contains("gc") || tagLower.contains("wii")
                if (!usesNativeNandSaves && totalEmulationFrames % 300L == 0L) {
                    saveSRAM()
                }

                // Periodic automatic bezel check (every ~4 seconds / 240 frames)
                // If a system bezel or no bezel is currently showing and a game-specific bezel has finished downloading or appeared on disk,
                // apply it automatically without the user having to press any buttons or open any menus.
                // Guard with !isHeavySystem to prevent background image cache churn during HW 3D emulation
                if (!isHeavySystem && totalEmulationFrames % 240L == 0L) {
                    val currentBezel = _uiState.value.currentCustomBezelFile
                    val isSys = BoxartManager.isSystemBezelFile(currentBezel, _uiState.value.systemTag, _uiState.value.currentGameRom)
                    if (currentBezel == null || isSys) {
                        checkAndApplyGameBezelIfAvailable()
                    }
                }

                // Fetch and render video frame to bitmap (always for dual-screen 3DS/NDS, or when HW acceleration is disabled or hardware surface is detached)
                val hwActive = nativeLibretro.nativeIsHwRenderActive()
                val curCoreRot = nativeLibretro.nativeGetCoreRotation()
                val curCoreAspect = nativeLibretro.nativeGetVideoAspectRatio()
                if (_uiState.value.isHwRenderActive != hwActive ||
                    _uiState.value.coreRotationDegrees != curCoreRot ||
                    _uiState.value.coreVideoAspectRatio != curCoreAspect) {
                    _uiState.update {
                        it.copy(
                            isHwRenderActive = hwActive,
                            coreRotationDegrees = curCoreRot,
                            coreVideoAspectRatio = curCoreAspect
                        )
                    }
                }
                val usesDualScreenCanvas = tagLower.contains("3ds") || tagLower.contains("nds") || tagLower == "ds"
                if (usesDualScreenCanvas || !hwActive || !nativeLibretro.nativeHasSurface()) {
                    val vWidth = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else 640 }
                    val vHeight = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else 480 }
                    if (frameBitmap.width != vWidth || frameBitmap.height != vHeight) {
                        frameBitmap = Bitmap.createBitmap(vWidth, vHeight, Bitmap.Config.ARGB_8888)
                    }
                    val hadFrame = nativeLibretro.nativeRenderToBitmap(frameBitmap)
                    if (hadFrame) {
                        _currentBitmap.value = frameBitmap
                        _frameTick.value++
                    }
                } else {
                    _frameTick.value++
                }

                // Audio batch transfer (Drains all buffered samples to prevent audio lag accumulation)
                if (!_uiState.value.isMuted) {
                    var count = nativeLibretro.nativeGetAudioSamples(audioSamples)
                    while (count > 0) {
                        audio.write(audioSamples, count)
                        if (count < audioSamples.size) break
                        count = nativeLibretro.nativeGetAudioSamples(audioSamples)
                    }
                }

                frameCount++
                val now = System.nanoTime()
                if (now - lastFpsCalc >= 1_000_000_000L) {
                    val currentFps = frameCount
                    frameCount = 0
                    lastFpsCalc = now
                    _uiState.update { it.copy(fps = currentFps) }
                }

                // Accurate and rock-solid frame pacing (bypassed in Turbo mode for maximum speed)
                if (!isTurbo) {
                    val frameTargetTime = nextFrameNanos
                    var curNanos = System.nanoTime()
                    var remainingNanos = frameTargetTime - curNanos

                    if (remainingNanos > 1_500_000L) {
                        val sleepMs = (remainingNanos - 1_000_000L) / 1_000_000L
                        if (sleepMs > 0) {
                            try {
                                Thread.sleep(sleepMs)
                            } catch (_: InterruptedException) {}
                        }
                    }

                    // Precise microsecond-level spin-wait to hit target frame timestamp exactly
                    while (isActive && emulationLoopToken.get() == loopToken && System.nanoTime() < frameTargetTime) {
                        // Tight wait prevents high-refresh display jitter and exits immediately on stop
                    }

                    val afterFrameNanos = System.nanoTime()
                    nextFrameNanos = frameTargetTime + targetNanosPerFrame

                    // Strict protection against burst catch-up speedups and audio pitch jitter:
                    // Always maintain at least 85% of a frame interval before the next frame completes,
                    // and resync cleanly to afterFrameNanos + targetNanosPerFrame if behind by >= 1 frame.
                    val minNextFrameNanos = afterFrameNanos + (targetNanosPerFrame * 85L / 100L)
                    if (nextFrameNanos < minNextFrameNanos) {
                        nextFrameNanos = afterFrameNanos + targetNanosPerFrame
                    }
                } else {
                    try {
                        Thread.sleep(1)
                    } catch (_: InterruptedException) {}
                    nextFrameNanos = System.nanoTime() + targetNanosPerFrame
                }
                kotlinx.coroutines.yield()
            }
        }
    }

    fun setHardwareSurface(surface: android.view.Surface?) {
        nativeLibretro.nativeSetSurface(surface)
    }

    fun isHwRenderActive(): Boolean {
        return nativeLibretro.nativeIsHwRenderActive()
    }

    fun setRewinding(isRewind: Boolean) {
        if (isRewind && isRaHardcoreActive()) {
            _uiState.update {
                it.copy(
                    isRewinding = false,
                    statusMessage = "⚠️ Rebobinado bloqueado en Modo Hardcore (RetroAchievements)"
                )
            }
            return
        }
        if (isRewind && isCurrentSystemHeavy3D() && !_uiState.value.enableRewindHeavySystems) {
            _uiState.update {
                it.copy(
                    isRewinding = false,
                    statusMessage = "Rebobinado 3D desactivado para mantener 60 FPS (Actívalo en Ajustes)"
                )
            }
            return
        }
        if (_uiState.value.isRewinding != isRewind) {
            _uiState.update {
                it.copy(
                    isRewinding = isRewind,
                    statusMessage = if (isRewind) "Retrocediendo..." else null
                )
            }
            TelemetryLogger.log("GAME", if (isRewind) "Rewind: ON" else "Rewind: OFF")
        }
    }

    fun onJoypadButtonChange(mask: Int) {
        val hasRewind = (mask and NativeLibretro.BTN_REWIND) != 0
        setRewinding(hasRewind)

        val coreMask = mask and (NativeLibretro.BTN_REWIND or NativeLibretro.BTN_TURBO).inv()
        touchButtonMask = coreMask
        updateCombinedInput()
    }

    fun setGamepadConnected(connected: Boolean, deviceName: String? = null) {
        val cleanName = if (connected) deviceName?.trim()?.takeIf { it.isNotEmpty() } else null
        if (_uiState.value.isGamepadConnected != connected || _uiState.value.connectedGamepadName != cleanName) {
            _uiState.update {
                it.copy(
                    isGamepadConnected = connected,
                    connectedGamepadName = cleanName
                )
            }
            TelemetryLogger.log("GAMEPAD", "Hardware Gamepad state changed: connected=$connected, device=${cleanName ?: "none"}")
        }
    }

    fun refreshHardwareGamepads() {
        val activeName = KeyMappingManager.findActivePhysicalGamepad(getApplication())
        setGamepadConnected(activeName != null, activeName)
    }

    fun toggleIgnoreInputDevice(deviceName: String) {
        val cleanName = deviceName.trim()
        if (cleanName.isEmpty()) return
        val current = _uiState.value.ignoredGamepadDevices
        val existingMatch = current.firstOrNull { it.equals(cleanName, ignoreCase = true) }
        val isNowIgnored: Boolean
        val updated = if (existingMatch != null) {
            isNowIgnored = false
            current.filterNot { it.equals(cleanName, ignoreCase = true) }.toSet()
        } else {
            isNowIgnored = true
            current + cleanName
        }

        KeyMappingManager.setUserIgnoredDeviceNames(updated)
        _uiState.update {
            it.copy(
                ignoredGamepadDevices = updated,
                appSettings = it.appSettings.copy(ignoredGamepadDevices = updated)
            )
        }
        refreshHardwareGamepads()

        viewModelScope.launch(Dispatchers.IO) {
            preferences.setIgnoredGamepadDevices(updated)
        }
        TelemetryLogger.log(
            "GAMEPAD",
            if (isNowIgnored) "Dispositivo ignorado por el usuario: '$cleanName'" else "Dispositivo restaurado por el usuario: '$cleanName'"
        )
        Toast.makeText(
            getApplication(),
            if (isNowIgnored) "Dispositivo ignorado: $cleanName" else "Dispositivo restaurado: $cleanName",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun clearPhysicalGamepadInput() {
        setRewinding(false)
        physicalButtonMask = 0
        updateCombinedInput()
    }

    fun onPhysicalGamepadMask(mask: Int, fromRealGamepad: Boolean = false, deviceName: String? = null) {
        val hasRewind = (mask and NativeLibretro.BTN_REWIND) != 0
        setRewinding(hasRewind)

        // Clear action bits from core joypad mask
        val coreMask = mask and (NativeLibretro.BTN_REWIND or NativeLibretro.BTN_TURBO).inv()
        physicalButtonMask = coreMask

        if (fromRealGamepad && mask != 0 && !_uiState.value.isGamepadConnected) {
            val cleanName = deviceName?.trim()?.takeIf { it.isNotEmpty() }
            _uiState.update {
                it.copy(
                    isGamepadConnected = true,
                    connectedGamepadName = cleanName ?: it.connectedGamepadName
                )
            }
        }
        updateCombinedInput()
    }

    fun onPhysicalGamepadMaskChange(mask: Int, fromRealGamepad: Boolean = false, deviceName: String? = null) =
        onPhysicalGamepadMask(mask, fromRealGamepad, deviceName)

    fun onAnalogStick(port: Int = 0, stickId: Int = 0, x: Float, y: Float) {
        nativeLibretro.nativeSetAnalogStick(port, stickId, x, y)
    }

    private fun updateCombinedInput() {
        val combined = touchButtonMask or physicalButtonMask
        if (combined != 0 && BiosIntroPlaybackManager.activeIntroVideoPath.value != null) {
            if (System.currentTimeMillis() - BiosIntroPlaybackManager.startTimestampMs > 350L) {
                BiosIntroPlaybackManager.stopIntro()
            }
        }
        nativeLibretro.nativeSetJoypadState(combined)
    }

    fun togglePause() {
        _uiState.update {
            val next = !it.isPaused
            if (next) {
                audio.flush()
            }
            TelemetryLogger.log("GAME", if (next) "Emulation Paused" else "Emulation Resumed")
            it.copy(isPaused = next, statusMessage = if (next) "Pausa" else "Reanudado")
        }
        if (!_uiState.value.isPaused && _uiState.value.isGameLoaded) {
            val sampleRate = nativeLibretro.nativeGetAudioSampleRate()
            audio.start(if (sampleRate > 0) sampleRate else 44100)
            if (emulationJob?.isActive != true) {
                startEmulationLoop()
            }
        }
    }

    fun pauseEmulation() {
        if (_uiState.value.isGameLoaded && !_uiState.value.isPaused) {
            audio.flush()
            viewModelScope.launch(emulationThreadDispatcher) {
                saveSRAM(force = true)
                if (_uiState.value.isHwRenderActive) {
                    val hwW = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else 640 }
                    val hwH = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else 480 }
                    if (frameBitmap.width != hwW || frameBitmap.height != hwH) {
                        frameBitmap = Bitmap.createBitmap(hwW, hwH, Bitmap.Config.ARGB_8888)
                    }
                    if (nativeLibretro.nativeRenderToBitmap(frameBitmap)) {
                        _currentBitmap.value = frameBitmap
                    }
                }
            }
            _uiState.update {
                TelemetryLogger.log("GAME", "Emulation Paused (Menu / Background)")
                it.copy(isPaused = true, statusMessage = "Pausa")
            }
        }
    }

    fun resumeEmulation() {
        if (_uiState.value.isGameLoaded && _uiState.value.isPaused) {
            _uiState.update {
                TelemetryLogger.log("GAME", "Emulation Resumed")
                it.copy(isPaused = false, statusMessage = "Reanudado")
            }
            checkAndApplyGameBezelIfAvailable()
            val sampleRate = nativeLibretro.nativeGetAudioSampleRate()
            audio.start(if (sampleRate > 0) sampleRate else 44100)
            if (emulationJob?.isActive != true) {
                startEmulationLoop()
            }
        }
    }

    fun togglePauseMenu() {
        val next = !_uiState.value.showPauseMenu
        if (next && _uiState.value.isHwRenderActive) {
            viewModelScope.launch(emulationThreadDispatcher) {
                val hwW = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else 640 }
                val hwH = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else 480 }
                if (frameBitmap.width != hwW || frameBitmap.height != hwH) {
                    frameBitmap = Bitmap.createBitmap(hwW, hwH, Bitmap.Config.ARGB_8888)
                }
                if (nativeLibretro.nativeRenderToBitmap(frameBitmap)) {
                    _currentBitmap.value = frameBitmap
                }
            }
        }
        _uiState.update {
            it.copy(showPauseMenu = next)
        }
        if (!next) {
            checkAndApplyGameBezelIfAvailable()
        }
    }

    fun toggleFastForward() {
        _uiState.update {
            val next = !it.isFastForward
            TelemetryLogger.log("GAME", "Fast Forward: $next (${it.turboMultiplier}x)")
            it.copy(isFastForward = next, statusMessage = if (next) "Avanzando..." else "Velocidad normal")
        }
    }

    fun toggleMute() {
        _uiState.update {
            val next = !it.isMuted
            audio.setMuted(next)
            BiosIntroPlaybackManager.setMuted(next)
            viewModelScope.launch(Dispatchers.IO) { preferences.setMuted(next) }
            TelemetryLogger.log("AUDIO", "Mute Audio: $next")
            it.copy(isMuted = next, statusMessage = if (next) "Audio Silenciado" else "Audio Activado")
        }
    }

    fun resetGame() {
        if (!_uiState.value.isGameLoaded) {
            _uiState.update { it.copy(statusMessage = "No hay juego en ejecución para reiniciar") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val curSys = _uiState.value.systemTag.uppercase()
                val skip = getSkipBiosValueForTag(curSys)
                if (!skip && curSys in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE")) {
                    val isPsp = curSys.contains("PSP") || curSys.contains("PORTABLE")
                    val introFile = if (isPsp) {
                        BiosManager.ensurePspBiosIntroExtracted(getApplication())
                    } else {
                        BiosManager.ensureTriforceBiosIntroExtracted(getApplication())
                    }
                    val introPath = if (introFile != null) {
                        introFile.absolutePath
                    } else if (isPsp) {
                        "psp_bios_intro.mp4"
                    } else {
                        "triforce_bios_intro.mp4"
                    }
                    BiosIntroPlaybackManager.startIntro(introPath, _uiState.value.isMuted)
                }
                nativeLibretro.nativeReset()
                TelemetryLogger.log("GAME", "Game Reset triggered safely")
                _uiState.update { it.copy(statusMessage = "Juego Reiniciado") }
            } catch (e: Exception) {
                TelemetryLogger.logError("GAME", "Reset failed", e)
            }
        }
    }

    fun selectPalette(paletteIndex: Int) {
        if (_uiState.value.currentGameRom?.isColor == true) {
            _uiState.update { it.copy(statusMessage = "Las paletas monocromáticas no son compatibles con Game Boy Color") }
            return
        }
        val clamped = paletteIndex.coerceIn(0, paletteNames.size - 1)
        nativeLibretro.nativeSetPalette(clamped)
        viewModelScope.launch(Dispatchers.IO) { preferences.setPaletteId(clamped) }
        TelemetryLogger.log("VIDEO", "Selected Palette: ${paletteNames[clamped]} (Live updated)")

        nativeLibretro.nativeRenderToBitmap(frameBitmap)
        _currentBitmap.value = frameBitmap
        _frameTick.value++

        _uiState.update {
            it.copy(
                currentPaletteIndex = clamped,
                statusMessage = "Paleta: ${paletteNames[clamped]}"
            )
        }
    }

    fun cycleDisplayFilter() {
        val filters = DisplayFilterMode.values()
        val currentIdx = filters.indexOf(_uiState.value.displayFilter).coerceAtLeast(0)
        val nextFilter = filters[(currentIdx + 1) % filters.size]
        setDisplayFilter(nextFilter)
    }

    fun setDisplayFilter(filter: DisplayFilterMode) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setDisplayFilter(filter.name) }
        TelemetryLogger.log("VIDEO", "Display Filter set to ${filter.displayName}")
        _uiState.update {
            it.copy(
                displayFilter = filter,
                statusMessage = "Filtro: ${filter.displayName}"
            )
        }
    }

    fun cycleAspectRatio() {
        val modes = AspectRatioMode.values()
        val currentIdx = modes.indexOf(_uiState.value.aspectRatioMode).coerceAtLeast(0)
        val nextMode = modes[(currentIdx + 1) % modes.size]
        setAspectRatioMode(nextMode)
    }

    fun setAspectRatioMode(mode: AspectRatioMode) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setAspectRatioMode(mode.name) }
        TelemetryLogger.log("VIDEO", "Aspect Ratio set to ${mode.displayName}")
        _uiState.update {
            it.copy(
                aspectRatioMode = mode,
                statusMessage = "Aspecto: ${mode.displayName}"
            )
        }
    }

    fun clearLogs() {
        TelemetryLogger.appendNativeLogsToDailyFile(getNativeLogs(), resetTrackerAfter = true)
        TelemetryLogger.clear()
        nativeLibretro.nativeClearTelemetryLogs()
        _uiState.update { it.copy(statusMessage = "Pantalla de logs limpiada (el archivo .log continúa)") }
    }

    fun setShowBezel(show: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setShowBezel(show)
        }
        TelemetryLogger.log("VIDEO", "Overlay & Bezels: $show")
        val currentRom = _uiState.value.currentGameRom
        val sysTag = _uiState.value.systemTag
        val bezelFile = if (show && currentRom != null) {
            BoxartManager.getGameOrSystemBezelFile(getApplication(), currentRom, sysTag, _uiState.value.bezelLoadingMode)
        } else {
            null
        }
        _uiState.update {
            it.copy(
                showBezel = show,
                currentCustomBezelFile = bezelFile,
                statusMessage = if (show) "Overlay y Bezels ACTIVADOS" else "Sin Overlay ni Bezels (Pantalla Completa)"
            )
        }
        if (show && currentRom != null) {
            startBezelResolutionAndRetry(currentRom, sysTag)
        }
    }

    fun toggleOsd() {
        val newShow = !_uiState.value.showOsd
        setShowOsd(newShow)
    }

    fun setShowOsd(show: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setShowOsd(show) }
        TelemetryLogger.log("OSD", "Telemetry OSD: $show")
        _uiState.update {
            it.copy(
                showOsd = show,
                statusMessage = if (show) "Telemetría OSD ACTIVADA" else "Telemetría OSD DESACTIVADA"
            )
        }
    }

    fun setBezelLoadingMode(mode: String) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setBezelLoadingMode(mode) }
        TelemetryLogger.log("VIDEO", "Bezel Loading Mode: $mode")
        val currentRom = _uiState.value.currentGameRom
        val sysTag = _uiState.value.systemTag
        val bezelFile = if (_uiState.value.showBezel && currentRom != null) {
            BoxartManager.getGameOrSystemBezelFile(getApplication(), currentRom, sysTag, mode)
        } else {
            null
        }
        _uiState.update {
            it.copy(
                bezelLoadingMode = mode,
                currentCustomBezelFile = bezelFile,
                statusMessage = "Modo de bezel cambiado a: ${if (mode == "system_only") "Solo Sistema" else "Personalizado / Sistema"}"
            )
        }
        if (_uiState.value.showBezel && currentRom != null) {
            startBezelResolutionAndRetry(currentRom, sysTag)
        }
    }

    private var bezelRetryJob: Job? = null

    /**
     * Actively and automatically attempts to resolve and apply a game-specific or system bezel in background.
     * If the current bezel is a generic system bezel or null, it runs a continuous background loop
     * (fast checks every 1s initially, and every 2.5s thereafter, up to 60 attempts / ~2.5 minutes)
     * to immediately detect and apply downloaded or scraped bezels without any user button presses.
     */
    private fun startBezelResolutionAndRetry(rom: RomItem, sysTag: String) {
        bezelRetryJob?.cancel()
        bezelRetryJob = viewModelScope.launch(Dispatchers.IO) {
            val prefSettings = preferences.settingsFlow.first()
            if (!_uiState.value.showBezel && !prefSettings.showBezel) {
                return@launch
            }

            var attempts = 0
            val maxAttempts = 60
            while (isActive && attempts < maxAttempts) {
                attempts++
                val currentRom = _uiState.value.currentGameRom
                if (!_uiState.value.isGameLoaded || (currentRom != null && !currentRom.fileName.equals(rom.fileName, ignoreCase = true) && currentRom.uri != rom.uri)) {
                    break
                }

                val currentMode = _uiState.value.bezelLoadingMode
                val currentBezel = _uiState.value.currentCustomBezelFile
                val isCurrentSystem = BoxartManager.isSystemBezelFile(currentBezel, sysTag, rom)

                if (currentMode == "system_only") {
                    if (currentBezel != null && isCurrentSystem && BoxartManager.isValidBezelPngFile(currentBezel)) {
                        break
                    }
                    BoxartManager.clearLocalBezelCache()
                    val sysBezel = BoxartManager.findSystemBezelFile(getApplication(), sysTag, rom)
                    if (sysBezel != null) {
                        BoxartManager.clearCoilCache(getApplication())
                        _uiState.update {
                            it.copy(
                                currentCustomBezelFile = sysBezel,
                                boxartRefreshTick = it.boxartRefreshTick + 1
                            )
                        }
                        _frameTick.value++
                        TelemetryLogger.log("BEZEL", "✓ [BEZEL SISTEMA DETECTADO] Bezel de sistema aplicado (modo system_only): ${sysBezel.name}")
                        break
                    }
                    if (attempts <= 3) {
                        val sysDlOk = BoxartManager.downloadSystemBezel(getApplication(), sysTag)
                        if (sysDlOk) {
                            val dlSysBezel = BoxartManager.findSystemBezelFile(getApplication(), sysTag, rom)
                            if (dlSysBezel != null) {
                                BoxartManager.clearCoilCache(getApplication())
                                _uiState.update {
                                    it.copy(
                                        currentCustomBezelFile = dlSysBezel,
                                        boxartRefreshTick = it.boxartRefreshTick + 1
                                    )
                                }
                                _frameTick.value++
                                TelemetryLogger.log("BEZEL", "✓ [BEZEL SISTEMA AL VUELO] Bezel de sistema descargado y aplicado: ${dlSysBezel.name}")
                                break
                            }
                        }
                    }
                    delay(1500L)
                    continue
                }

                // If current bezel is already an actual game bezel specifically for THIS game, auto-resolution succeeded
                val isBezelForThisGame = currentBezel != null && BoxartManager.isBezelForGame(currentBezel, rom, sysTag)
                if (isBezelForThisGame && BoxartManager.isValidBezelPngFile(currentBezel)) {
                    break
                }
                // If current bezel belongs to another game or is mismatched for this system, discard it and fallback to system bezel
                if (currentBezel != null && (!isCurrentSystem && !isBezelForThisGame || BoxartManager.isBezelMismatchedForSystem(currentBezel, sysTag, rom))) {
                    val sysBezel = BoxartManager.findSystemBezelFile(getApplication(), sysTag, rom)
                    _uiState.update { it.copy(currentCustomBezelFile = sysBezel) }
                }

                // 1. Check if game-specific bezel now exists on disk (downloaded, transferred or scraped)
                BoxartManager.clearLocalBezelCache()
                val gameBezel = BoxartManager.findGameSpecificBezelFile(getApplication(), rom, sysTag)
                if (gameBezel != null) {
                    BoxartManager.clearCoilCache(getApplication())
                    _uiState.update {
                        it.copy(
                            currentCustomBezelFile = gameBezel,
                            boxartRefreshTick = it.boxartRefreshTick + 1
                        )
                    }
                    _frameTick.value++
                    TelemetryLogger.log("BEZEL", "✓ [REINTENTO BEZEL AUTOMÁTICO] Bezel de juego detectado y aplicado al vuelo: ${gameBezel.name} (intento $attempts)")
                    break
                }

                // 1b. If no bezel is currently active at all, check if a system bezel exists on disk
                if (_uiState.value.currentCustomBezelFile == null) {
                    val sysBezel = BoxartManager.findSystemBezelFile(getApplication(), sysTag, rom)
                    if (sysBezel != null) {
                        BoxartManager.clearCoilCache(getApplication())
                        _uiState.update {
                            it.copy(
                                currentCustomBezelFile = sysBezel,
                                boxartRefreshTick = it.boxartRefreshTick + 1
                            )
                        }
                        _frameTick.value++
                        TelemetryLogger.log("BEZEL", "✓ [BEZEL SISTEMA DETECTADO] Bezel de sistema aplicado: ${sysBezel.name}")
                    }
                }

                // 2. Trigger on-the-fly download if enabled and not yet completed
                val shouldDownloadOnLaunch = prefSettings.downloadBezelOnLaunch || _uiState.value.downloadBezelOnLaunch
                if (shouldDownloadOnLaunch && attempts <= 4) {
                    try {
                        val downloaded = BoxartManager.downloadBezelOnTheFly(getApplication(), rom, sysTag, force = false)
                        if (downloaded != null && BoxartManager.isValidBezelPngFile(downloaded) && !BoxartManager.isSystemBezelFile(downloaded, sysTag, rom)) {
                            BoxartManager.clearCoilCache(getApplication())
                            _uiState.update {
                                it.copy(
                                    currentCustomBezelFile = downloaded,
                                    boxartRefreshTick = it.boxartRefreshTick + 1
                                )
                            }
                            _frameTick.value++
                            TelemetryLogger.log("BEZEL", "✓ [AL VUELO AUTOMÁTICO] Bezel de juego descargado y aplicado: ${downloaded.name} (intento $attempts)")
                            break
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.log("BEZEL", "⚠️ [AL VUELO] Intento $attempts de descarga: ${e.message}")
                    }
                }

                // 2b. Ensure dedicated system bezel is downloaded if none is active (independent of per-game downloadBezelOnLaunch)
                if ((_uiState.value.currentCustomBezelFile == null || !BoxartManager.hasDedicatedSystemBezelFile(getApplication(), sysTag)) && attempts <= 2) {
                    try {
                        val sysDlOk = BoxartManager.downloadSystemBezel(getApplication(), sysTag)
                        if (sysDlOk) {
                            val sysBezel = BoxartManager.findSystemBezelFile(getApplication(), sysTag, rom)
                            if (sysBezel != null && (_uiState.value.currentCustomBezelFile == null || BoxartManager.isSystemBezelFile(_uiState.value.currentCustomBezelFile, sysTag, rom))) {
                                BoxartManager.clearCoilCache(getApplication())
                                _uiState.update {
                                    it.copy(
                                        currentCustomBezelFile = sysBezel,
                                        boxartRefreshTick = it.boxartRefreshTick + 1
                                    )
                                }
                                _frameTick.value++
                                TelemetryLogger.log("BEZEL", "✓ [BEZEL SISTEMA AL VUELO] Bezel de sistema descargado y aplicado: ${sysBezel.name}")
                            }
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.log("BEZEL", "⚠️ [BEZEL SISTEMA] Intento $attempts de descarga: ${e.message}")
                    }
                }

                val sleepInterval = if (attempts < 10) 1000L else 2500L
                delay(sleepInterval)
            }
        }
    }

    private var isCheckingBezel = java.util.concurrent.atomic.AtomicBoolean(false)

    /**
     * Checks if a game-specific bezel is available and replaces the system bezel if so.
     * Can be invoked periodically, on menu toggle, resume, or settings change.
     */
    fun checkAndApplyGameBezelIfAvailable() {
        val currentRom = _uiState.value.currentGameRom ?: return
        val sysTag = _uiState.value.systemTag
        val currentBezel = _uiState.value.currentCustomBezelFile
        if (!_uiState.value.showBezel) return

        if (currentBezel == null || BoxartManager.isSystemBezelFile(currentBezel, sysTag, currentRom)) {
            if (!isCheckingBezel.compareAndSet(false, true)) return
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    BoxartManager.clearLocalBezelCache()
                    if (_uiState.value.bezelLoadingMode != "system_only") {
                        val gameBezel = BoxartManager.findGameSpecificBezelFile(getApplication(), currentRom, sysTag)
                        if (gameBezel != null) {
                            BoxartManager.clearCoilCache(getApplication())
                            _uiState.update {
                                it.copy(
                                    currentCustomBezelFile = gameBezel,
                                    boxartRefreshTick = it.boxartRefreshTick + 1
                                )
                            }
                            _frameTick.value++
                            TelemetryLogger.log("BEZEL", "✓ [REINTENTO BEZEL AUTOMÁTICO] Bezel específico detectado y aplicado: ${gameBezel.name}")
                            return@launch
                        }
                    }
                    if (_uiState.value.currentCustomBezelFile == null) {
                        val sysBezel = BoxartManager.findSystemBezelFile(getApplication(), sysTag, currentRom)
                        if (sysBezel != null) {
                            BoxartManager.clearCoilCache(getApplication())
                            _uiState.update {
                                it.copy(
                                    currentCustomBezelFile = sysBezel,
                                    boxartRefreshTick = it.boxartRefreshTick + 1
                                )
                            }
                            _frameTick.value++
                            TelemetryLogger.log("BEZEL", "✓ [REINTENTO BEZEL SISTEMA] Bezel de sistema detectado y aplicado: ${sysBezel.name}")
                        }
                    }
                    if (_uiState.value.bezelLoadingMode != "system_only" && bezelRetryJob?.isActive != true) {
                        startBezelResolutionAndRetry(currentRom, sysTag)
                    }
                } finally {
                    isCheckingBezel.set(false)
                }
            }
        }
    }

    fun reloadCustomBezel() {
        val currentRom = _uiState.value.currentGameRom ?: return
        val sysTag = _uiState.value.systemTag
        viewModelScope.launch(Dispatchers.IO) {
            BoxartManager.clearLocalBezelCache()
            BoxartManager.clearCoilCache(getApplication())
            val bezelFile = BoxartManager.getGameOrSystemBezelFile(getApplication(), currentRom, sysTag, _uiState.value.bezelLoadingMode)
            _uiState.update {
                it.copy(
                    currentCustomBezelFile = bezelFile,
                    boxartRefreshTick = it.boxartRefreshTick + 1
                )
            }
            _frameTick.value++
            TelemetryLogger.log("BEZEL", "Reloaded bezel for ${currentRom.fileName}: ${bezelFile?.absolutePath}")
            if (_uiState.value.showBezel && _uiState.value.bezelLoadingMode != "system_only" && BoxartManager.isSystemBezelFile(bezelFile, sysTag, currentRom)) {
                startBezelResolutionAndRetry(currentRom, sysTag)
            }
        }
    }

    fun setCoreResolutionScaleForSystem(sysTag: String, scale: Int) {
        val currentTag = sysTag.ifBlank { _uiState.value.systemTag }.ifBlank { "GLOBAL" }
        val isGlobalTag = currentTag.equals("GLOBAL", ignoreCase = true)
        val clamped = if (!isGlobalTag && !supports3dInternalScaling(currentTag)) 1 else scale.coerceIn(1, 4)

        val newMap = _uiState.value.resolutionScaleBySystem.toMutableMap()
        if (isGlobalTag) {
            newMap["GLOBAL"] = clamped
        } else {
            val tagsToAdd = mutableSetOf(currentTag, currentTag.lowercase(), currentTag.uppercase())
            val norm = SystemPathResolver.normalizeSystemId(currentTag)
            tagsToAdd.add(norm)
            tagsToAdd.add(norm.lowercase())
            tagsToAdd.add(norm.uppercase())
            tagsToAdd.forEach { t -> newMap[t] = clamped }
        }

        try {
            val json = org.json.JSONObject()
            newMap.forEach { (k, v) -> json.put(k, v) }
            viewModelScope.launch(Dispatchers.IO) {
                preferences.setResolutionScaleBySystemJson(json.toString())
            }
        } catch (e: Exception) {
            Log.e("GameBoyViewModel", "Error saving resolution scale map", e)
        }

        val activeSys = _uiState.value.systemTag
        val activeNorm = SystemPathResolver.normalizeSystemId(activeSys)
        val norm = SystemPathResolver.normalizeSystemId(currentTag)
        val isCurrentRunningGame = _uiState.value.isGameLoaded && activeSys.isNotBlank() &&
            (norm == activeNorm || currentTag.equals(activeSys, ignoreCase = true))
        val isGlobalSetting = currentTag.equals("GLOBAL", ignoreCase = true)
        val affectsRunningNative = isGlobalSetting || isCurrentRunningGame

        if (affectsRunningNative) {
            nativeLibretro.nativeSetCoreResolutionScale(clamped)
        }

        val label = when (clamped) {
            1 -> "1x (Nativo Original)"
            2 -> "2x (Alta Definición HD)"
            3 -> "3x (Full HD 1080p)"
            else -> "4x (Ultra HD 4K)"
        }
        TelemetryLogger.log("SYSTEM", "Core Resolution Scale for $currentTag set to ${clamped}x")
        _uiState.update {
            it.copy(
                resolutionScaleBySystem = newMap,
                statusMessage = "Escalado de Core ($currentTag): $label"
            )
        }
    }

    fun onSelectActiveBios(sysKey: String, biosFileName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val trimmed = biosFileName.trim()
            val prefBios = if (trimmed.equals("auto", ignoreCase = true)) "" else trimmed
            if (prefBios.isNotBlank()) {
                BiosManager.activateSystemBios(app, sysKey, prefBios)
            } else {
                BiosManager.ensureDefaultBiosLinks(app)
            }
            if (sysKey.lowercase() in listOf("psx", "ps1", "playstation", "sony_playstation")) {
                preferences.setSelectedPsxBios(prefBios)
            }
            nativeLibretro.nativeSetSelectedBios(sysKey, if (prefBios.isBlank()) "auto" else prefBios)
            _uiState.update {
                it.copy(
                    biosRefreshKey = it.biosRefreshKey + 1,
                    statusMessage = if (prefBios.isBlank()) "🔄 BIOS $sysKey: Detección automática por región" else "⭐ BIOS activa establecida: $prefBios"
                )
            }
        }
    }

    fun setSegaSixButtonLayout(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setSegaSixButtonLayout(enabled) }
        TelemetryLogger.log("CONTROLS", "Sega Mega Drive 6-Button Layout: $enabled")
        _uiState.update {
            it.copy(
                segaSixButtonLayout = enabled,
                statusMessage = if (enabled) "Mega Drive: Modo 6 Botones (X, Y, Z / A, B, C)" else "Mega Drive: Modo Clásico 3 Botones (A, B, C)"
            )
        }
    }

    fun toggleSegaSixButtonLayout() {
        setSegaSixButtonLayout(!_uiState.value.segaSixButtonLayout)
    }

    fun setScreenScale(scale: Float) {
        val clampedScale = (Math.round(scale * 100f) / 100f).coerceIn(0.40f, 1.40f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setScreenScale(clampedScale) }
        TelemetryLogger.log("VIDEO", "Screen scale set to ${(clampedScale * 100).toInt()}%")
        _uiState.update {
            it.copy(
                screenScale = clampedScale,
                statusMessage = "Escala de Pantalla: ${(clampedScale * 100).toInt()}%"
            )
        }
    }

    fun setScreenScaleX(scaleX: Float) {
        val clamped = (Math.round(scaleX * 100f) / 100f).coerceIn(0.50f, 1.40f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setScreenScaleX(clamped) }
        _uiState.update {
            it.copy(
                screenScaleX = clamped,
                statusMessage = "Ancho de Pantalla (X): ${(clamped * 100).toInt()}%"
            )
        }
    }

    fun setScreenScaleY(scaleY: Float) {
        val clamped = (Math.round(scaleY * 100f) / 100f).coerceIn(0.50f, 1.40f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setScreenScaleY(clamped) }
        _uiState.update {
            it.copy(
                screenScaleY = clamped,
                statusMessage = "Alto de Pantalla (Y): ${(clamped * 100).toInt()}%"
            )
        }
    }

    fun setBezelScaleX(scaleX: Float) {
        val clamped = (Math.round(scaleX * 100f) / 100f).coerceIn(0.70f, 1.40f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setBezelScaleX(clamped) }
        _uiState.update {
            it.copy(
                bezelScaleX = clamped,
                statusMessage = "Apertura / Ancho Bezel (X): ${(clamped * 100).toInt()}%"
            )
        }
    }

    fun setBezelScaleY(scaleY: Float) {
        val clamped = (Math.round(scaleY * 100f) / 100f).coerceIn(0.70f, 1.40f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setBezelScaleY(clamped) }
        _uiState.update {
            it.copy(
                bezelScaleY = clamped,
                statusMessage = "Alto Bezel (Y): ${(clamped * 100).toInt()}%"
            )
        }
    }

    fun setScreenOffsetX(offsetX: Float) {
        val clampedOffset = (Math.round(offsetX * 10f) / 10f).coerceIn(-300f, 300f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setScreenOffsetX(clampedOffset) }
        _uiState.update {
            it.copy(
                screenOffsetX = clampedOffset
            )
        }
    }

    fun setScreenOffsetY(offsetY: Float) {
        val clampedOffset = (Math.round(offsetY * 10f) / 10f).coerceIn(-350f, 350f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setScreenOffsetY(clampedOffset) }
        _uiState.update {
            it.copy(
                screenOffsetY = clampedOffset
            )
        }
    }

    fun resetScreenGeometry() {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScreenScale(1.0f)
            preferences.setScreenScaleX(1.0f)
            preferences.setScreenScaleY(1.0f)
            preferences.setBezelScaleX(1.0f)
            preferences.setBezelScaleY(1.0f)
            preferences.setScreenOffsetX(0f)
            preferences.setScreenOffsetY(0f)
        }
        TelemetryLogger.log("VIDEO", "Screen scale and position reset to default")
        _uiState.update {
            it.copy(
                screenScale = 1.0f,
                screenScaleX = 1.0f,
                screenScaleY = 1.0f,
                bezelScaleX = 1.0f,
                bezelScaleY = 1.0f,
                screenOffsetX = 0f,
                screenOffsetY = 0f,
                statusMessage = "Pantalla y Bezel restablecidos al 100% y centrados"
            )
        }
    }

    fun setAutoHideControlsWithGamepad(autoHide: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setAutoHideControlsWithGamepad(autoHide) }
        TelemetryLogger.log("INPUT", "Auto-hide on-screen controls with Gamepad: $autoHide")
        _uiState.update {
            it.copy(
                autoHideControlsWithGamepad = autoHide,
                statusMessage = if (autoHide) "Auto-ocultar botones táctiles ACTIVADO" else "Botones táctiles siempre visibles"
            )
        }
    }

    fun saveKeyMapping(joypadBit: Int, keyCode: Int, systemTag: String? = null) {
        val sys = KeyMappingManager.cleanSystemTag(systemTag)
        KeyMappingManager.setCustomMapping(joypadBit, keyCode, sys)
        viewModelScope.launch(Dispatchers.IO) {
            if (sys == "GLOBAL") {
                val json = KeyMappingManager.toJson("GLOBAL")
                preferences.setKeyMappingJson(json)
            } else {
                val perSysJson = KeyMappingManager.perSystemToJson()
                preferences.setPerSystemKeyMappingJson(perSysJson)
            }
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            UserConfigManager.exportKeyMappings(getApplication(), userFolderStr)
        }
        TelemetryLogger.log("INPUT", "Custom key mapping saved ($sys) for bit $joypadBit -> KeyCode $keyCode")
    }

    fun resetKeyMappings(systemTag: String? = null) {
        val sys = KeyMappingManager.cleanSystemTag(systemTag)
        KeyMappingManager.resetToDefaults(sys)
        viewModelScope.launch(Dispatchers.IO) {
            if (sys == "GLOBAL") {
                preferences.setKeyMappingJson(null)
            } else {
                val perSysJson = KeyMappingManager.perSystemToJson()
                preferences.setPerSystemKeyMappingJson(if (perSysJson == "{}") null else perSysJson)
            }
        }
        TelemetryLogger.log("INPUT", "Key mappings reset to defaults for $sys")
        _uiState.update { it.copy(statusMessage = "Controles restablecidos ($sys)") }
    }

    fun setWiiSensorBarPosition(pos: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setWiiSensorBarPosition(pos)
        }
        nativeLibretro.nativeSetWiiSettings(pos, _uiState.value.appSettings.wiiControllerMode)
        _uiState.update { it.copy(appSettings = it.appSettings.copy(wiiSensorBarPosition = pos), statusMessage = "Barra IR Wii: ${if (pos == "top") "Arriba de la TV" else "Abajo de la TV"}") }
    }

    fun setWiiControllerMode(mode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setWiiControllerMode(mode)
        }
        nativeLibretro.nativeSetWiiSettings(_uiState.value.appSettings.wiiSensorBarPosition, mode)
        _uiState.update { it.copy(appSettings = it.appSettings.copy(wiiControllerMode = mode), statusMessage = "Modo Mando Wii: ${if (mode == "real_wiimote") "Mando Original de Wii (Real)" else "Mando Emulado"}") }
    }

    fun setGcShowCStickOverlay(show: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setGcShowCStickOverlay(show)
        }
        _uiState.update { it.copy(appSettings = it.appSettings.copy(gcShowCStickOverlay = show)) }
    }

    fun saveControlOffsets(systemTag: String, isLandscape: Boolean, offsets: ControlGroupOffsets, syncGroup: Boolean = true) {
        val currentJson = _uiState.value.appSettings.customControlsPositionsJson
        val updatedJson = ControlsLayoutManager.saveOffsets(currentJson, systemTag, isLandscape, offsets, syncGroup)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCustomControlsPositionsJson(updatedJson)
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            UserConfigManager.exportControlsLayout(getApplication(), userFolderStr, updatedJson)
        }
        val group = ControlsLayoutManager.getControlStyleGroup(systemTag)
        _uiState.update {
            it.copy(
                appSettings = it.appSettings.copy(customControlsPositionsJson = updatedJson),
                statusMessage = if (syncGroup) {
                    "Posición de controles guardada para ${group.badge} ${group.displayName} (Grupo sincronizado)"
                } else {
                    "Posición de controles guardada para ${KeyMappingManager.cleanSystemTag(systemTag)}"
                }
            )
        }
    }

    fun resetControlOffsets(systemTag: String, isLandscape: Boolean, syncGroup: Boolean = true) {
        val currentJson = _uiState.value.appSettings.customControlsPositionsJson
        val updatedJson = ControlsLayoutManager.resetOffsets(currentJson, systemTag, isLandscape, syncGroup)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCustomControlsPositionsJson(updatedJson)
        }
        val group = ControlsLayoutManager.getControlStyleGroup(systemTag)
        _uiState.update {
            it.copy(
                appSettings = it.appSettings.copy(customControlsPositionsJson = updatedJson),
                statusMessage = if (syncGroup) {
                    "Posición restablecida para ${group.badge} ${group.displayName}"
                } else {
                    "Posición de controles restablecida por defecto"
                }
            )
        }
    }

    fun setUserConfigFolderUri(treeUri: Uri?) {
        if (treeUri != null && treeUri.toString().startsWith("content://")) {
            try {
                romManager.takePersistablePermission(treeUri)
            } catch (e: Exception) {
                TelemetryLogger.logError("USER_CONFIG", "Error taking persistable permission: ${e.message}", e)
            }
        }
        val uriStr = treeUri?.toString()
        UserConfigManager.activeUserConfigFolderUri = uriStr
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setUserConfigFolderUri(uriStr)
            val restored = restoreRaFromUserConfigIfNeeded(uriStr, allowSilentRefresh = true)
            if (!restored) {
                buildCurrentSavedRaSession()?.let { session ->
                    UserConfigManager.exportRetroAchievements(getApplication(), uriStr, session)
                }
            }
        }
        _uiState.update {
            it.copy(
                selectedUserConfigFolderUri = treeUri,
                statusMessage = if (treeUri != null) "Carpeta de usuario configurada" else "Carpeta de usuario restablecida por defecto"
            )
        }
    }

    @Volatile
    private var isImportingUserConfig = false

    private var autoUserConfigBackupObserverJob: Job? = null
    private var autoUserConfigBackupDebounceJob: Job? = null

    private fun startAutoUserConfigBackupObserver() {
        if (autoUserConfigBackupObserverJob?.isActive == true) return
        autoUserConfigBackupObserverJob = viewModelScope.launch(Dispatchers.IO) {
            var isFirstEmission = true
            getApplication<Application>().dataStore.data.collect {
                if (isFirstEmission) {
                    isFirstEmission = false
                    return@collect
                }
                if (isImportingUserConfig) return@collect
                autoUserConfigBackupDebounceJob?.cancel()
                autoUserConfigBackupDebounceJob = viewModelScope.launch(Dispatchers.IO) {
                    kotlinx.coroutines.delay(1500L)
                    if (isImportingUserConfig) return@launch
                    val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
                        ?: UserConfigManager.activeUserConfigFolderUri
                    UserConfigExtensions.exportAppSettings(getApplication(), userFolderStr)
                    UserConfigExtensions.exportPathsConfig(getApplication(), userFolderStr)
                }
            }
        }
    }

    private suspend fun applyRestoredSettingsAndPathsToUi(triggerScan: Boolean) {
        val savedSettings = preferences.settingsFlow.first()
        val rootPath = savedSettings.romsRootPath
        val secondaryRootPath = savedSettings.secondaryRomsRootPath
        AppPreferences.saveSyncOrientationSettings(
            getApplication(),
            mode = savedSettings.screenOrientationMode,
            lastOrientation = savedSettings.lastDeviceOrientation
        )
        SystemPathResolver.setRomsRootPath(rootPath)
        SystemPathResolver.setSecondaryRomsRootPath(secondaryRootPath)
        SystemPathResolver.setExplicitCustomSystemUris(savedSettings.customSystemFolderUris)

        val restoredPaletteIdx = savedSettings.paletteId.coerceIn(0, paletteNames.size - 1)
        val filterMode = DisplayFilterMode.fromString(savedSettings.displayFilter)
        val aspectMode = AspectRatioMode.fromString(savedSettings.aspectRatioMode)
        val romsRootUri = rootPath?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val secondaryRomsRootUri = secondaryRootPath?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

        val skipBiosMap = try {
            val map = mutableMapOf<String, Boolean>()
            savedSettings.skipBiosBySystemJson?.let {
                val json = org.json.JSONObject(it)
                json.keys().forEach { key -> map[key] = json.getBoolean(key) }
            }
            map
        } catch (_: Exception) { emptyMap() }

        val resScaleMap = try {
            val map = mutableMapOf<String, Int>()
            savedSettings.resolutionScaleBySystemJson?.let {
                val json = org.json.JSONObject(it)
                json.keys().forEach { key -> map[key] = json.getInt(key) }
            }
            map
        } catch (_: Exception) { emptyMap() }

        _uiState.update {
            it.copy(
                currentPaletteIndex = restoredPaletteIdx,
                displayFilter = filterMode,
                aspectRatioMode = aspectMode,
                showBezel = savedSettings.showBezel,
                bezelLoadingMode = savedSettings.bezelLoadingMode,
                bezelsFolderUri = savedSettings.lastBezelsFolderUri,
                showOsd = savedSettings.showOsd,
                skipBiosBySystem = skipBiosMap,
                resolutionScaleBySystem = resScaleMap,
                autoHideControlsWithGamepad = savedSettings.autoHideControlsWithGamepad,
                ignoredGamepadDevices = savedSettings.ignoredGamepadDevices,
                turboMultiplier = savedSettings.turboMultiplier,
                rewindMultiplier = savedSettings.rewindMultiplier,
                enableRewindHeavySystems = savedSettings.enableRewindHeavySystems,
                isMuted = savedSettings.isMuted,
                saveSlot = savedSettings.saveSlot,
                selectedRomsRootPathUri = romsRootUri,
                selectedSecondaryRomsRootPathUri = secondaryRomsRootUri,
                selectedGlobalSavesFolderUri = savedSettings.lastGlobalSavesFolderUri?.let { Uri.parse(it) },
                customSystemFolderUris = savedSettings.customSystemFolderUris,
                appSettings = savedSettings,
                segaSixButtonLayout = savedSettings.segaSixButtonLayout,
                cleanRomTitles = savedSettings.cleanRomTitles,
                controlsOpacity = savedSettings.controlsOpacity,
                landscapeControlsOpacity = savedSettings.landscapeControlsOpacity,
                controlsScale = savedSettings.controlsScale,
                hapticEnabled = savedSettings.hapticEnabled,
                hapticIntensity = savedSettings.hapticIntensity,
                scraperFallbackRegion = savedSettings.scraperFallbackRegion,
                autoAcceptRecommendedBoxart = savedSettings.autoAcceptRecommendedBoxart,
                librarySortAscending = savedSettings.librarySortAscending,
                showRecentsTab = savedSettings.showRecentsTab,
                librarySystemSortMode = savedSettings.librarySystemSortMode,
                autoDownloadBoxart = savedSettings.autoDownloadBoxart,
                ignoredBoxartRoms = savedSettings.ignoredBoxartRoms,
                scrapeIncludeBoxarts = savedSettings.scrapeIncludeBoxarts,
                scrapeIncludeWheels = savedSettings.scrapeIncludeWheels,
                scrapeIncludeVideos = savedSettings.scrapeIncludeVideos,
                scrapeIncludeDescriptions = savedSettings.scrapeIncludeDescriptions,
                scrapeIncludeBezels = savedSettings.scrapeIncludeBezels,
                scrapeOnlyMissingMedia = savedSettings.scrapeOnlyMissingMedia,
                scrapeLanguage = savedSettings.scrapeLanguage,
                addExternalLaunchesToRecents = savedSettings.addExternalLaunchesToRecents,
                screenRotation = savedSettings.screenRotation,
                screenScale = savedSettings.screenScale,
                screenScaleX = savedSettings.screenScaleX,
                screenScaleY = savedSettings.screenScaleY,
                bezelScaleX = savedSettings.bezelScaleX,
                bezelScaleY = savedSettings.bezelScaleY,
                screenOffsetX = savedSettings.screenOffsetX,
                screenOffsetY = savedSettings.screenOffsetY,
                downloadBezelOnLaunch = savedSettings.downloadBezelOnLaunch,
                showMarqueeInsteadOfName = savedSettings.showMarqueeInsteadOfName,
                disableMediaLoading = savedSettings.disableMediaLoading,
                preloadLibrariesOnStartup = savedSettings.preloadLibrariesOnStartup,
                customBackgroundFileName = savedSettings.customBackgroundFileName,
                selectedThemeName = savedSettings.selectedThemeName,
                retroAchievements = it.retroAchievements.copy(
                    enabled = savedSettings.raEnabled,
                    hardcoreMode = savedSettings.raHardcoreMode,
                    translateSpanish = savedSettings.raTranslateSpanish
                )
            )
        }

        KeyMappingManager.setUserIgnoredDeviceNames(savedSettings.ignoredGamepadDevices)
        runCatching {
            nativeLibretro.nativeSetPalette(restoredPaletteIdx)
            nativeLibretro.nativeSetSkipBios(skipBiosMap["psx"] ?: false)
            nativeLibretro.nativeSetSelectedBios("psx", savedSettings.selectedPsxBios ?: "scph5501.bin")
            nativeLibretro.nativeSetSaturnLanguage(savedSettings.saturnLanguage)
            nativeLibretro.nativeSetBiosLanguage(savedSettings.biosLanguage)
            nativeLibretro.nativeSetSelectedBios("n3ds_lang", savedSettings.n3dsLanguage)
            nativeLibretro.nativeSetSelectedBios("psp_lang", savedSettings.pspLanguage)
        }

        if (triggerScan && !rootPath.isNullOrBlank()) {
            triggerFullStartupScan(forceRefreshStorage = false)
        }
    }

    fun exportUserConfigFavorites(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigManager.exportFavorites(getApplication(), userFolderStr, _uiState.value.favoriteRoms)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigFavorites(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val imported = UserConfigManager.importFavorites(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                if (imported != null) {
                    preferences.setFavoriteRoms(imported)
                    _uiState.update { it.copy(favoriteRoms = imported, statusMessage = "✓ ${imported.size} favoritos cargados") }
                    onResult?.invoke(true, "✓ Se cargaron ${imported.size} juegos favoritos")
                } else {
                    val msg = "❌ No se encontró favorites.json o está vacío"
                    _uiState.update { it.copy(statusMessage = msg) }
                    onResult?.invoke(false, msg)
                }
            }
        }
    }

    fun exportUserConfigKeyMappings(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigManager.exportKeyMappings(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigKeyMappings(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val ok = UserConfigManager.importKeyMappings(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                if (ok) {
                    preferences.setKeyMappingJson(KeyMappingManager.toJson("GLOBAL"))
                    preferences.setPerSystemKeyMappingJson(KeyMappingManager.perSystemToJson())
                    val hotkeyCode = KeyMappingManager.getHotkeyButtonKeyCode()
                    val hotkeyJson = KeyMappingManager.hotkeyMappingsToJson()
                    preferences.setHotkeyButtonKeyCode(hotkeyCode)
                    preferences.setHotkeyMappingsJson(hotkeyJson)
                    val menuCode = KeyMappingManager.getMenuButtonKeyCode()
                    _uiState.update {
                        it.copy(
                            menuButtonKeyCode = menuCode,
                            hotkeyButtonKeyCode = hotkeyCode,
                            hotkeyMappingsJson = hotkeyJson,
                            statusMessage = "✓ Configuración de mandos cargada"
                        )
                    }
                    onResult?.invoke(true, "✓ Configuración de mandos cargada con éxito")
                } else {
                    val msg = "❌ No se encontró key_mappings.json o contiene errores"
                    _uiState.update { it.copy(statusMessage = msg) }
                    onResult?.invoke(false, msg)
                }
            }
        }
    }

    fun exportUserConfigControlsLayout(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val layoutJson = _uiState.value.appSettings.customControlsPositionsJson
            val (ok, msg) = UserConfigManager.exportControlsLayout(getApplication(), userFolderStr, layoutJson)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigControlsLayout(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val layoutJson = UserConfigManager.importControlsLayout(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                if (layoutJson != null) {
                    preferences.setCustomControlsPositionsJson(layoutJson)
                    _uiState.update { it.copy(appSettings = it.appSettings.copy(customControlsPositionsJson = layoutJson), statusMessage = "✓ Posiciones de controles cargadas") }
                    onResult?.invoke(true, "✓ Posiciones de controles cargadas con éxito")
                } else {
                    val msg = "❌ No se encontró controls_layout.json o está vacío"
                    _uiState.update { it.copy(statusMessage = msg) }
                    onResult?.invoke(false, msg)
                }
            }
        }
    }

    fun exportUserConfigRetroAchievements(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val session = buildCurrentSavedRaSession()
            if (session == null) {
                val msg = "❌ Inicia sesión en RetroAchievements antes de guardar."
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(statusMessage = msg) }
                    onResult?.invoke(false, msg)
                }
                return@launch
            }
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigManager.exportRetroAchievements(getApplication(), userFolderStr, session)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigRetroAchievements(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val ok = restoreRaFromUserConfigIfNeeded(userFolderStr, allowSilentRefresh = true, forceOverwriteExisting = true)
            withContext(Dispatchers.Main) {
                val msg = if (ok) {
                    "✓ Sesión RetroAchievements restaurada (${_uiState.value.raUsername})"
                } else {
                    "❌ No se encontró ${UserConfigManager.FILE_RETROACHIEVEMENTS} válido"
                }
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun exportUserConfigAppSettings(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigExtensions.exportAppSettings(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigAppSettings(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            isImportingUserConfig = true
            val count = try {
                UserConfigExtensions.importAppSettings(getApplication(), userFolderStr)
            } finally {
                isImportingUserConfig = false
            }
            if (count > 0) {
                applyRestoredSettingsAndPathsToUi(triggerScan = false)
            }
            withContext(Dispatchers.Main) {
                val msg = if (count > 0) "✓ Restaurados $count ajustes generales y por consola"
                else "❌ No se encontró ${UserConfigManager.FILE_APP_SETTINGS} válido"
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(count > 0, msg)
            }
        }
    }

    fun exportUserConfigPaths(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigExtensions.exportPathsConfig(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigPaths(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            isImportingUserConfig = true
            val count = try {
                UserConfigExtensions.importPathsConfig(getApplication(), userFolderStr)
            } finally {
                isImportingUserConfig = false
            }
            if (count > 0) {
                applyRestoredSettingsAndPathsToUi(triggerScan = true)
            }
            withContext(Dispatchers.Main) {
                val msg = if (count > 0) "✓ Restauradas $count rutas de ROMs y partidas"
                else "❌ No se encontró ${UserConfigManager.FILE_PATHS_CONFIG} válido"
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(count > 0, msg)
            }
        }
    }

    fun exportUserConfigRecents(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val json = serializeRomItems(_uiState.value.recentRomsList)
            val (ok, msg) = UserConfigExtensions.exportRecents(getApplication(), userFolderStr, json)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigRecents(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val rawJson = UserConfigExtensions.importRecents(getApplication(), userFolderStr)
            val importedList = deserializeRomItems(rawJson)
            if (rawJson != null) {
                preferences.setRecentRomsJson(rawJson)
            }
            withContext(Dispatchers.Main) {
                if (rawJson != null) {
                    val msg = "✓ Cargados ${importedList.size} juegos recientes"
                    _uiState.update {
                        it.copy(
                            recentRomsList = importedList,
                            romList = if (it.selectedLibraryTab == LibraryTab.RECENTS) importedList else it.romList,
                            statusMessage = msg
                        )
                    }
                    onResult?.invoke(true, msg)
                } else {
                    val msg = "❌ No se encontró ${UserConfigManager.FILE_RECENTS} válido"
                    _uiState.update { it.copy(statusMessage = msg) }
                    onResult?.invoke(false, msg)
                }
            }
        }
    }

    fun exportUserConfigRaCaches(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigExtensions.exportRaCaches(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigRaCaches(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (txCount, badges) = UserConfigExtensions.importRaCaches(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                if (txCount > 0 || badges.isNotEmpty()) {
                    val msg = "✓ Cachés RA cargadas ($txCount traducciones · ${badges.size} ROMs)"
                    _uiState.update { cur ->
                        cur.copy(
                            retroAchievements = cur.retroAchievements.copy(
                                romBadgeCache = badges + cur.retroAchievements.romBadgeCache
                            ),
                            statusMessage = msg
                        )
                    }
                    onResult?.invoke(true, msg)
                } else {
                    val msg = "❌ No se encontraron cachés de RetroAchievements en la carpeta"
                    _uiState.update { it.copy(statusMessage = msg) }
                    onResult?.invoke(false, msg)
                }
            }
        }
    }

    fun exportUserConfigBios(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (ok, msg) = UserConfigExtensions.exportBiosFolder(getApplication(), userFolderStr)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun importUserConfigBios(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val summary = UserConfigExtensions.importBiosFolder(getApplication(), userFolderStr)
            val updatedStatus = BiosManager.checkBiosStatus(getApplication())
            withContext(Dispatchers.Main) {
                val ok = summary.totalFiles > 0
                val msg = if (ok) {
                    "✓ BIOS restauradas (${summary.copiedFiles} nuevas · ${summary.totalFiles} totales)"
                } else {
                    "❌ No se encontraron archivos BIOS en bios/"
                }
                _uiState.update {
                    it.copy(
                        biosStatus = updatedStatus,
                        biosRefreshKey = System.currentTimeMillis(),
                        statusMessage = msg
                    )
                }
                onResult?.invoke(ok, msg)
            }
        }
    }

    fun exportAllUserConfig(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            val (baseOk, _) = UserConfigManager.exportAll(
                context = getApplication(),
                folderUriOrPath = userFolderStr,
                favorites = _uiState.value.favoriteRoms,
                layoutJson = _uiState.value.appSettings.customControlsPositionsJson,
                raSession = buildCurrentSavedRaSession()
            )
            val (settingsOk, _) = UserConfigExtensions.exportAppSettings(getApplication(), userFolderStr)
            val (pathsOk, _) = UserConfigExtensions.exportPathsConfig(getApplication(), userFolderStr)
            val (recentsOk, _) = UserConfigExtensions.exportRecents(
                getApplication(),
                userFolderStr,
                serializeRomItems(_uiState.value.recentRomsList)
            )
            val (raCachesOk, _) = UserConfigExtensions.exportRaCaches(getApplication(), userFolderStr)
            val (biosOk, _) = UserConfigExtensions.exportBiosFolder(getApplication(), userFolderStr)

            val allOk = baseOk && settingsOk && pathsOk && recentsOk && raCachesOk && biosOk
            val msg = if (allOk) {
                "✓ Copia completa guardada (ajustes, rutas, recientes, favoritos, mandos, overlays, RA y BIOS)"
            } else {
                "⚠️ Copia parcial guardada en Carpeta de Usuario"
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(statusMessage = msg) }
                onResult?.invoke(allOk, msg)
            }
        }
    }

    fun importAllUserConfig(onResult: ((Boolean, String) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
            var restoredCount = 0
            var restoredPathsCount = 0
            var importedRecentsList: List<RomItem>? = null
            var importedBadges: Map<String, RaRomBadgeSummary> = emptyMap()
            var biosCopiedTotal = 0

            isImportingUserConfig = true
            val (favs, keyOk, layout) = try {
                val settingsCount = UserConfigExtensions.importAppSettings(getApplication(), userFolderStr)
                if (settingsCount > 0) restoredCount++

                restoredPathsCount = UserConfigExtensions.importPathsConfig(getApplication(), userFolderStr)
                if (restoredPathsCount > 0) restoredCount++

                val recentsRaw = UserConfigExtensions.importRecents(getApplication(), userFolderStr)
                if (recentsRaw != null) {
                    preferences.setRecentRomsJson(recentsRaw)
                    importedRecentsList = deserializeRomItems(recentsRaw)
                    restoredCount++
                }

                UserConfigManager.importAll(getApplication(), userFolderStr)
            } finally {
                isImportingUserConfig = false
            }

            val raRestored = restoreRaFromUserConfigIfNeeded(userFolderStr, allowSilentRefresh = true, forceOverwriteExisting = true)
            if (favs != null) {
                preferences.setFavoriteRoms(favs)
                restoredCount++
            }
            if (keyOk) {
                preferences.setKeyMappingJson(KeyMappingManager.toJson("GLOBAL"))
                preferences.setPerSystemKeyMappingJson(KeyMappingManager.perSystemToJson())
                preferences.setHotkeyButtonKeyCode(KeyMappingManager.getHotkeyButtonKeyCode())
                preferences.setHotkeyMappingsJson(KeyMappingManager.hotkeyMappingsToJson())
                restoredCount++
            }
            if (layout != null) {
                preferences.setCustomControlsPositionsJson(layout)
                restoredCount++
            }
            if (raRestored) {
                restoredCount++
            }
            val (txCount, badges) = UserConfigExtensions.importRaCaches(getApplication(), userFolderStr)
            if (txCount > 0 || badges.isNotEmpty()) {
                importedBadges = badges
                restoredCount++
            }
            val biosSummary = UserConfigExtensions.importBiosFolder(getApplication(), userFolderStr)
            if (biosSummary.totalFiles > 0) {
                biosCopiedTotal = biosSummary.totalFiles
                restoredCount++
            }
            val updatedBiosStatus = if (biosCopiedTotal > 0) BiosManager.checkBiosStatus(getApplication()) else null
            val importedHistory = UserConfigManager.importRaUnlockedHistory(getApplication(), userFolderStr)

            applyRestoredSettingsAndPathsToUi(triggerScan = restoredPathsCount > 0)

            withContext(Dispatchers.Main) {
                val menuCode = KeyMappingManager.getMenuButtonKeyCode()
                val hotkeyCode = KeyMappingManager.getHotkeyButtonKeyCode()
                val hotkeyJson = KeyMappingManager.hotkeyMappingsToJson()
                _uiState.update { state ->
                    var s = state
                    if (favs != null) s = s.copy(favoriteRoms = favs)
                    if (layout != null) s = s.copy(appSettings = s.appSettings.copy(customControlsPositionsJson = layout))
                    if (keyOk) s = s.copy(menuButtonKeyCode = menuCode, hotkeyButtonKeyCode = hotkeyCode, hotkeyMappingsJson = hotkeyJson)
                    if (importedRecentsList != null) {
                        s = s.copy(
                            recentRomsList = importedRecentsList!!,
                            romList = if (s.selectedLibraryTab == LibraryTab.RECENTS) importedRecentsList!! else s.romList
                        )
                    }
                    if (importedHistory.isNotEmpty() || importedBadges.isNotEmpty()) {
                        s = s.copy(
                            retroAchievements = s.retroAchievements.copy(
                                unlockedHistory = if (importedHistory.isNotEmpty()) importedHistory else s.retroAchievements.unlockedHistory,
                                romBadgeCache = if (importedBadges.isNotEmpty()) importedBadges + s.retroAchievements.romBadgeCache else s.retroAchievements.romBadgeCache
                            )
                        )
                    }
                    if (updatedBiosStatus != null) {
                        s = s.copy(biosStatus = updatedBiosStatus, biosRefreshKey = System.currentTimeMillis())
                    }
                    s.copy(statusMessage = "✓ Restaurados $restoredCount bloques desde Carpeta de Usuario")
                }
                val summary = if (restoredCount > 0) {
                    "✓ Se restauraron $restoredCount bloques de configuración con éxito"
                } else {
                    "❌ No se encontraron archivos de configuración válidos en la carpeta"
                }
                onResult?.invoke(restoredCount > 0, summary)
            }
        }
    }

    fun getUserConfigStatus(): UserConfigManager.UserConfigFolderStatus {
        val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
        return UserConfigManager.getStatus(getApplication(), userFolderStr)
    }

    fun createUserConfigShareIntent(): Intent? {
        val userFolderStr = _uiState.value.selectedUserConfigFolderUri?.toString()
        return UserConfigManager.createShareIntent(getApplication(), userFolderStr)
    }

    fun closePauseMenu() {
        _uiState.update { it.copy(showPauseMenu = false) }
    }

    fun setMenuButtonKeyCode(keyCode: Int) {
        KeyMappingManager.setMenuButtonKeyCode(keyCode)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setMenuButtonKeyCode(keyCode)
        }
        TelemetryLogger.log("INPUT", "Menu open button set to KeyCode $keyCode")
        _uiState.update { it.copy(menuButtonKeyCode = keyCode, statusMessage = "Botón de menú configurado") }
    }

    fun setHotkeyButtonKeyCode(keyCode: Int) {
        KeyMappingManager.setHotkeyButtonKeyCode(keyCode)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setHotkeyButtonKeyCode(keyCode)
        }
        _uiState.update {
            it.copy(
                hotkeyButtonKeyCode = keyCode,
                statusMessage = "Botón Hotkey: ${KeyMappingManager.getKeyName(keyCode)}"
            )
        }
    }

    fun setHotkeyActionKeyCode(action: String, keyCode: Int) {
        KeyMappingManager.setHotkeyActionKeyCode(action, keyCode)
        val json = KeyMappingManager.hotkeyMappingsToJson()
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setHotkeyMappingsJson(json)
        }
        _uiState.update {
            it.copy(
                hotkeyMappingsJson = json,
                statusMessage = "Atajo actualizado: ${KeyMappingManager.getKeyName(keyCode)}"
            )
        }
    }

    fun resetHotkeyMappings() {
        KeyMappingManager.resetHotkeyMappingsToDefaults()
        val hotkeyCode = KeyMappingManager.getHotkeyButtonKeyCode()
        val json = KeyMappingManager.hotkeyMappingsToJson()
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setHotkeyButtonKeyCode(hotkeyCode)
            preferences.setHotkeyMappingsJson(json)
        }
        _uiState.update {
            it.copy(
                hotkeyButtonKeyCode = hotkeyCode,
                hotkeyMappingsJson = json,
                statusMessage = "Atajos Hotkey restablecidos"
            )
        }
    }

    private fun resolveCpuOverclockForTag(systemTag: String, prefSettings: AppSettings): Float {
        return when (systemTag.uppercase()) {
            "NES", "NINTENDO_NES", "FC" -> prefSettings.cpuOverclockNes
            "GB" -> prefSettings.cpuOverclockGb
            "GBC" -> prefSettings.cpuOverclockGbc
            "GBA", "GAME_BOY_ADVANCE", "AGB" -> prefSettings.cpuOverclockGba
            "SNES", "SUPER_NINTENDO" -> prefSettings.cpuOverclockSnes
            "SNES_MSU1", "MSU1", "SNES_MSU" -> prefSettings.cpuOverclockSnesMsu1
            "SATELLAVIEW", "BSX", "BS-X" -> prefSettings.cpuOverclockSatellaview
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> prefSettings.cpuOverclockSufami
            "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> prefSettings.cpuOverclockSg1000
            "SMS", "MASTER_SYSTEM", "SEGA_MASTER_SYSTEM" -> prefSettings.cpuOverclockMasterSystem
            "GG", "GAME_GEAR", "SEGA_GAME_GEAR" -> prefSettings.cpuOverclockGameGear
            "GENESIS", "SEGA_GENESIS", "MD", "MEGADRIVE" -> prefSettings.cpuOverclockGenesis
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> prefSettings.cpuOverclockMegadriveMsu
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> prefSettings.cpuOverclockSegaCd
            "32X", "SEGA_32X" -> prefSettings.cpuOverclock32x
            "PCE", "PC_ENGINE", "TURBOGRAFX" -> prefSettings.cpuOverclockPce
            "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> prefSettings.cpuOverclockPceCd
            "SGX", "SUPERGRAFX" -> prefSettings.cpuOverclockSgx
            "NGP", "NEO_GEO_POCKET" -> prefSettings.cpuOverclockNgp
            "NGPC", "NEO_GEO_POCKET_COLOR" -> prefSettings.cpuOverclockNgpc
            "WS", "WONDERSWAN" -> prefSettings.cpuOverclockWs
            "WSC", "WONDERSWAN_COLOR" -> prefSettings.cpuOverclockWsc
            "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> prefSettings.cpuOverclockAtari2600
            "ATARI5200", "A5200", "ATARI 5200" -> prefSettings.cpuOverclockAtari5200
            "ATARI7800", "A7800", "ATARI 7800" -> prefSettings.cpuOverclockAtari7800
            "LYNX", "ATARILYNX", "ATARI LYNX" -> prefSettings.cpuOverclockAtariLynx
            "CPS1" -> prefSettings.cpuOverclockCps1
            "CPS2" -> prefSettings.cpuOverclockCps2
            "CPS3" -> prefSettings.cpuOverclockCps3
            "NEOGEO", "NEO_GEO", "NG", "MVS", "AES" -> prefSettings.cpuOverclockNeoGeo
            "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NGCD" -> prefSettings.cpuOverclockNeoGeoCd
            "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> prefSettings.cpuOverclockPsx
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> prefSettings.cpuOverclockSaturn
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGADREAMCAST", "SEGA DREAMCAST" -> prefSettings.cpuOverclockDreamcast
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "SEGA NAOMI" -> prefSettings.cpuOverclockNaomi
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> prefSettings.cpuOverclockNaomi2
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "SAMMY ATOMISWAVE" -> prefSettings.cpuOverclockAtomiswave
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> prefSettings.cpuOverclockGc
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> prefSettings.cpuOverclockGchd
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> prefSettings.cpuOverclockTriforce
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> prefSettings.cpuOverclockWii
            "N64", "NINTENDO64", "NINTENDO_64", "NINTENDO 64" -> prefSettings.cpuOverclockN64
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> prefSettings.cpuOverclockNds
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS", "CITRA" -> prefSettings.cpuOverclockN3ds
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PLAYSTATION PORTABLE", "PPSSPP" -> prefSettings.cpuOverclockPsp
            else -> prefSettings.cpuOverclockGb
        }
    }

    private fun canonicalOverclockFamily(tag: String): String {
        return when (tag.uppercase().trim()) {
            "NES", "NINTENDO_NES", "FC" -> "NES"
            "GB" -> "GB"
            "GBC" -> "GBC"
            "GBA", "GAME_BOY_ADVANCE", "AGB" -> "GBA"
            "SNES", "SUPER_NINTENDO" -> "SNES"
            "SNES_MSU1", "MSU1", "SNES_MSU" -> "SNES_MSU1"
            "SATELLAVIEW", "BSX", "BS-X" -> "SATELLAVIEW"
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> "SUFAMI"
            "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> "SG1000"
            "SEGA_MASTER_SYSTEM", "SMS", "MASTER_SYSTEM" -> "SMS"
            "SEGA_GAME_GEAR", "GG", "GAME_GEAR" -> "GG"
            "SEGA_GENESIS", "GENESIS", "MD", "MEGADRIVE" -> "MD"
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> "MEGADRIVE_MSU"
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> "SEGACD"
            "32X", "SEGA_32X" -> "32X"
            "PCE", "PC_ENGINE", "TURBOGRAFX" -> "PCE"
            "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> "PCECD"
            "SGX", "SUPERGRAFX" -> "SGX"
            "NGP", "NEO_GEO_POCKET" -> "NGP"
            "NGPC", "NEO_GEO_POCKET_COLOR" -> "NGPC"
            "WS", "WONDERSWAN" -> "WS"
            "WSC", "WONDERSWAN_COLOR" -> "WSC"
            "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> "ATARI2600"
            "ATARI5200", "A5200", "ATARI 5200" -> "ATARI5200"
            "ATARI7800", "A7800", "ATARI 7800" -> "ATARI7800"
            "LYNX", "ATARILYNX", "ATARI LYNX" -> "LYNX"
            "CPS1" -> "CPS1"
            "CPS2" -> "CPS2"
            "CPS3" -> "CPS3"
            "NEOGEO", "NEO_GEO", "NG", "MVS", "AES" -> "NEOGEO"
            "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NGCD" -> "NEOGEOCD"
            "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> "PSX"
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> "SATURN"
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGADREAMCAST", "SEGA DREAMCAST" -> "DREAMCAST"
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "SEGA NAOMI" -> "NAOMI"
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> "NAOMI2"
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "SAMMY ATOMISWAVE" -> "ATOMISWAVE"
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> "GC"
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> "GCHD"
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> "TRIFORCE"
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> "WII"
            "N64", "NINTENDO64", "NINTENDO_64", "NINTENDO 64" -> "N64"
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> "NDS"
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS", "CITRA" -> "3DS"
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PLAYSTATION PORTABLE", "PPSSPP" -> "PSP"
            else -> tag.uppercase().trim()
        }
    }

    fun setCpuOverclockForSystem(systemTag: String, multiplier: Float) {
        val clamped = (Math.round(multiplier * 10f) / 10f).coerceIn(1.0f, 4.0f)
        val upper = systemTag.uppercase()
        val targetFamily = canonicalOverclockFamily(upper)
        viewModelScope.launch(Dispatchers.IO) {
            when (targetFamily) {
                "32X" -> preferences.setCpuOverclock32x(clamped)
                "GB" -> preferences.setCpuOverclockGb(clamped)
                "GBC" -> preferences.setCpuOverclockGbc(clamped)
                "SNES" -> preferences.setCpuOverclockSnes(clamped)
                "SNES_MSU1" -> preferences.setCpuOverclockSnesMsu1(clamped)
                "SATELLAVIEW" -> preferences.setCpuOverclockSatellaview(clamped)
                "SUFAMI" -> preferences.setCpuOverclockSufami(clamped)
                "MD" -> preferences.setCpuOverclockGenesis(clamped)
                "MEGADRIVE_MSU" -> preferences.setCpuOverclockMegadriveMsu(clamped)
                "SEGACD" -> preferences.setCpuOverclockSegaCd(clamped)
                "SG1000" -> preferences.setCpuOverclockSg1000(clamped)
                "SMS" -> preferences.setCpuOverclockMasterSystem(clamped)
                "GG" -> preferences.setCpuOverclockGameGear(clamped)
                "NES" -> preferences.setCpuOverclockNes(clamped)
                "GBA" -> preferences.setCpuOverclockGba(clamped)
                "N64" -> preferences.setCpuOverclockN64(clamped)
                "PSX" -> preferences.setCpuOverclockPsx(clamped)
                "SATURN" -> preferences.setCpuOverclockSaturn(clamped)
                "DREAMCAST" -> preferences.setCpuOverclockDreamcast(clamped)
                "NDS" -> preferences.setCpuOverclockNds(clamped)
                "3DS" -> preferences.setCpuOverclockN3ds(clamped)
                "PSP" -> preferences.setCpuOverclockPsp(clamped)
                "CPS1" -> preferences.setCpuOverclockCps1(clamped)
                "CPS2" -> preferences.setCpuOverclockCps2(clamped)
                "CPS3" -> preferences.setCpuOverclockCps3(clamped)
                "NEOGEO" -> preferences.setCpuOverclockNeoGeo(clamped)
                "NEOGEOCD" -> preferences.setCpuOverclockNeoGeoCd(clamped)
                "PCE" -> preferences.setCpuOverclockPce(clamped)
                "PCECD" -> preferences.setCpuOverclockPceCd(clamped)
                "SGX" -> preferences.setCpuOverclockSgx(clamped)
                "NGP" -> preferences.setCpuOverclockNgp(clamped)
                "NGPC" -> preferences.setCpuOverclockNgpc(clamped)
                "WS" -> preferences.setCpuOverclockWs(clamped)
                "WSC" -> preferences.setCpuOverclockWsc(clamped)
                "ATARI2600" -> preferences.setCpuOverclockAtari2600(clamped)
                "ATARI5200" -> preferences.setCpuOverclockAtari5200(clamped)
                "ATARI7800" -> preferences.setCpuOverclockAtari7800(clamped)
                "LYNX" -> preferences.setCpuOverclockAtariLynx(clamped)
                "NAOMI" -> preferences.setCpuOverclockNaomi(clamped)
                "NAOMI2" -> preferences.setCpuOverclockNaomi2(clamped)
                "ATOMISWAVE" -> preferences.setCpuOverclockAtomiswave(clamped)
                "GC" -> preferences.setCpuOverclockGc(clamped)
                "GCHD" -> preferences.setCpuOverclockGchd(clamped)
                "TRIFORCE" -> preferences.setCpuOverclockTriforce(clamped)
                "WII" -> preferences.setCpuOverclockWii(clamped)
            }
        }

        val currentFamily = canonicalOverclockFamily(_uiState.value.systemTag)
        val isCurrentSystem = targetFamily == currentFamily

        if (isCurrentSystem && _uiState.value.isGameLoaded) {
            nativeLibretro.nativeSetCpuOverclock(clamped)
            _uiState.update { it.copy(cpuOverclock = clamped) }
        }

        _uiState.update { state ->
            state.updateCpuOverclock(upper, clamped).copy(
                statusMessage = "Overclock $systemTag: ${clamped}x"
            )
        }
        TelemetryLogger.log("CPU", "Configured Overclock for $systemTag ($targetFamily): ${clamped}x")
    }

    fun setPreferredCoreForSystem(systemTag: String, core: LocalCoreItem) {
        val upper = systemTag.uppercase()
        viewModelScope.launch(Dispatchers.IO) {
            when (upper) {
                "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> preferences.setPreferredSaturnCoreFile(core.fileName)
                "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD" -> preferences.setPreferredSegaCdCoreFile(core.fileName)
                "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST" -> preferences.setPreferredDreamcastCoreFile(core.fileName)
                "PSX", "PLAYSTATION", "PS1" -> preferences.setPreferredPsxCoreFile(core.fileName)
                "N64", "NINTENDO64", "NINTENDO_64" -> preferences.setPreferredN64CoreFile(core.fileName)
                "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> preferences.setPreferredNdsCoreFile(core.fileName)
                "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS" -> preferences.setPreferredN3dsCoreFile(core.fileName)
                "32X", "SEGA_32X" -> preferences.setPreferred32xCoreFile(core.fileName)
                "GB" -> preferences.setPreferredGbCoreFile(core.fileName)
                "GBC" -> preferences.setPreferredGbcCoreFile(core.fileName)
                "SNES_MSU1", "MSU1", "SNES_MSU" -> preferences.setPreferredSnesMsu1CoreFile(core.fileName)
                "SATELLAVIEW", "BSX", "BS-X", "NINTENDO_SATELLAVIEW", "NINTENDO SATELLAVIEW" -> preferences.setPreferredSatellaviewCoreFile(core.fileName)
                "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO", "SUFAMI TURBO" -> preferences.setPreferredSufamiCoreFile(core.fileName)
                "SNES" -> preferences.setPreferredSnesCoreFile(core.fileName)
                "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> preferences.setPreferredMegadriveMsuCoreFile(core.fileName)
                "SEGA_GENESIS", "GENESIS", "MD" -> preferences.setPreferredGenesisCoreFile(core.fileName)
                "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> preferences.setPreferredSg1000CoreFile(core.fileName)
                "SEGA_MASTER_SYSTEM", "SMS", "MASTER_SYSTEM" -> preferences.setPreferredMasterSystemCoreFile(core.fileName)
                "SEGA_GAME_GEAR", "GG", "GAME_GEAR" -> preferences.setPreferredGameGearCoreFile(core.fileName)
                "NES", "NINTENDO_NES", "FC" -> preferences.setPreferredNesCoreFile(core.fileName)
                "GBA", "GAME_BOY_ADVANCE", "AGB" -> preferences.setPreferredGbaCoreFile(core.fileName)
                "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD", "TURBOGRAFX-CD", "PC ENGINE CD" -> preferences.setPreferredPceCdCoreFile(core.fileName)
                "PCE", "PC_ENGINE", "TURBOGRAFX" -> preferences.setPreferredPceCoreFile(core.fileName)
                "SGX", "SUPERGRAFX" -> preferences.setPreferredSgxCoreFile(core.fileName)
                "NGP", "NEO_GEO_POCKET" -> preferences.setPreferredNgpCoreFile(core.fileName)
                "NGPC" -> preferences.setPreferredNgpcCoreFile(core.fileName)
                "WS", "WONDERSWAN" -> preferences.setPreferredWsCoreFile(core.fileName)
                "WSC", "WONDERSWAN_COLOR" -> preferences.setPreferredWscCoreFile(core.fileName)
                "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> preferences.setPreferredAtari2600CoreFile(core.fileName)
                "ATARI5200", "A5200", "ATARI 5200" -> preferences.setPreferredAtari5200CoreFile(core.fileName)
                "ATARI7800", "A7800", "ATARI 7800" -> preferences.setPreferredAtari7800CoreFile(core.fileName)
                "LYNX", "ATARILYNX", "ATARI LYNX" -> preferences.setPreferredAtariLynxCoreFile(core.fileName)
                "NEOGEO", "NEO_GEO", "NG", "SNK_NEOGEO" -> preferences.setPreferredNeoGeoCoreFile(core.fileName)
                "NEOGEOCD", "NEO_GEO_CD", "NEOCD", "NGCD", "SNK_NEOGEOCD" -> preferences.setPreferredNeoGeoCdCoreFile(core.fileName)
                "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "SEGA NAOMI" -> preferences.setPreferredNaomiCoreFile(core.fileName)
                "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2", "SEGA NAOMI 2" -> preferences.setPreferredNaomi2CoreFile(core.fileName)
                "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "SAMMY ATOMISWAVE" -> preferences.setPreferredAtomiswaveCoreFile(core.fileName)
                "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> preferences.setPreferredGcCoreFile(core.fileName)
                "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> preferences.setPreferredGchdCoreFile(core.fileName)
                "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> preferences.setPreferredTriforceCoreFile(core.fileName)
                "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> preferences.setPreferredWiiCoreFile(core.fileName)
                "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP" -> preferences.setPreferredPspCoreFile(core.fileName)
            }

            val currentTag = _uiState.value.systemTag
            val isCurrentSystem = currentTag.equals(upper, ignoreCase = true) ||
                (upper in listOf("PSX", "PLAYSTATION", "PS1") && currentTag in listOf("PSX", "PLAYSTATION", "PS1")) ||
                (upper in listOf("N64", "NINTENDO64", "NINTENDO_64") && currentTag in listOf("N64", "NINTENDO64", "NINTENDO_64")) ||
                (upper in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS") && currentTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS")) ||
                (upper in listOf("3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS") && currentTag in listOf("3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS")) ||
                (upper in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP") && currentTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP")) ||
                (upper in listOf("NEOGEO", "NEO_GEO", "NG") && currentTag in listOf("NEOGEO", "NEO_GEO", "NG")) ||
                (upper in listOf("NEOGEOCD", "NEO_GEO_CD", "NEOCD") && currentTag in listOf("NEOGEOCD", "NEO_GEO_CD", "NEOCD")) ||
                (upper in listOf("NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2") && currentTag in listOf("NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2")) ||
                (upper in listOf("NAOMI", "SEGA_NAOMI", "SEGANAOMI") && currentTag in listOf("NAOMI", "SEGA_NAOMI", "SEGANAOMI")) ||
                (upper in listOf("ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE") && currentTag in listOf("ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE")) ||
                (upper in listOf("GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE") && currentTag in listOf("GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE")) ||
                (upper in listOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD") && currentTag in listOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD")) ||
                (upper in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE") && currentTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE")) ||
                (upper in listOf("WII", "NINTENDO_WII", "NINTENDOWII", "RVL") && currentTag in listOf("WII", "NINTENDO_WII", "NINTENDOWII", "RVL")) ||
                (upper in listOf("SNES_MSU1", "MSU1", "SNES_MSU") && currentTag in listOf("SNES_MSU1", "MSU1", "SNES_MSU")) ||
                (upper in listOf("SATELLAVIEW", "BSX", "BS-X", "NINTENDO_SATELLAVIEW", "NINTENDO SATELLAVIEW") && currentTag in listOf("SATELLAVIEW", "BSX", "BS-X")) ||
                (upper in listOf("SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO", "SUFAMI TURBO") && currentTag in listOf("SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO")) ||
                (upper in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+") && currentTag in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD")) ||
                (upper in listOf("PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD", "TURBOGRAFX-CD", "PC ENGINE CD") && currentTag in listOf("PCECD", "PCENGINECD", "PCE-CD")) ||
                (upper == "32X" && currentTag == "32X") ||
                (upper == "GB" && currentTag == "GB") ||
                (upper == "GBC" && currentTag == "GBC") ||
                (upper == "SNES" && currentTag == "SNES") ||
                (upper.contains("GENESIS") && currentTag == "MD") ||
                (upper.contains("SG1000") && currentTag == "SG1000") ||
                (upper.contains("MASTER") && currentTag == "SMS") ||
                (upper.contains("GEAR") && currentTag == "GG") ||
                (upper.contains("NES") && currentTag == "NES") ||
                (upper.contains("GBA") && currentTag == "GBA") ||
                (upper in listOf("PCE", "PC_ENGINE", "TURBOGRAFX") && currentTag == "PCE") ||
                (upper.contains("SGX") && currentTag == "SGX") ||
                (upper.contains("NGPC") && currentTag == "NGPC") ||
                (upper.contains("NGP") && currentTag == "NGP") ||
                (upper.contains("WSC") && currentTag == "WSC") ||
                (upper == "WS" && currentTag == "WS") ||
                (upper.contains("2600") && currentTag.contains("2600")) ||
                (upper.contains("5200") && currentTag.contains("5200")) ||
                (upper.contains("7800") && currentTag.contains("7800")) ||
                (upper.contains("LYNX") && currentTag.contains("LYNX"))

            if (isCurrentSystem && _uiState.value.isGameLoaded) {
                withContext(emulationThreadDispatcher) {
                    nativeLibretro.nativeLoadCore(core.filePath)
                }
                preferences.setLastCorePath(core.filePath)
                preferences.setSelectedCoreFileName(core.fileName)
                updateCoreInfo()
            }

            val updatedCores = romManager.scanCores(_uiState.value.selectedCoresFolderUri, core.fileName)
            _uiState.update { state ->
                state.updatePreferredCore(upper, core.fileName).copy(
                    availableLocalCores = updatedCores,
                    statusMessage = "Núcleo activo $systemTag: ${core.displayName}"
                )
            }
            TelemetryLogger.log("CORE", "Preferred core for $systemTag set to ${core.displayName}")
        }
    }

    fun setSaturnLanguage(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setSaturnLanguage(language)
        }
        nativeLibretro.nativeSetSaturnLanguage(language)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(saturnLanguage = language))
        }
        TelemetryLogger.log("SATURN", "Idioma de Sega Saturn establecido a: $language")
    }

    fun setBiosLanguage(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setBiosLanguage(language)
        }
        nativeLibretro.nativeSetBiosLanguage(language)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(biosLanguage = language))
        }
        TelemetryLogger.log("BIOS", "Idioma de BIOS/Sistema establecido a: $language")
    }

    fun setN3dsLanguage(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setN3dsLanguage(language)
        }
        nativeLibretro.nativeSetSelectedBios("n3ds_lang", language)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(n3dsLanguage = language))
        }
        TelemetryLogger.log("3DS", "Idioma de consola Nintendo 3DS establecido a: $language")
    }

    fun setPspLanguage(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setPspLanguage(language)
        }
        nativeLibretro.nativeSetSelectedBios("psp_lang", language)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(pspLanguage = language))
        }
        TelemetryLogger.log("PSP", "Idioma de consola Sony PSP establecido a: $language")
    }

    fun setDreamcastRegion(region: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setDreamcastRegion(region)
        }
        nativeLibretro.nativeSetDreamcastSettings(region, _uiState.value.dreamcastLanguage, _uiState.value.dreamcastBootToBios)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(dreamcastRegion = region))
        }
        TelemetryLogger.log("DREAMCAST", "Región de Sega Dreamcast establecida a: $region")
    }

    fun setDreamcastLanguage(language: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setDreamcastLanguage(language)
        }
        nativeLibretro.nativeSetDreamcastSettings(_uiState.value.dreamcastRegion, language, _uiState.value.dreamcastBootToBios)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(dreamcastLanguage = language))
        }
        TelemetryLogger.log("DREAMCAST", "Idioma de Sega Dreamcast establecido a: $language")
    }

    fun setDreamcastBootToBios(bootToBios: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setDreamcastBootToBios(bootToBios)
        }
        nativeLibretro.nativeSetDreamcastSettings(_uiState.value.dreamcastRegion, _uiState.value.dreamcastLanguage, bootToBios)
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(dreamcastBootToBios = bootToBios))
        }
        TelemetryLogger.log("DREAMCAST", "Animación intro original Dreamcast (Boot to BIOS) establecida a: $bootToBios")
    }

    // -------------------------------------------------------------
    // Savestates (savestates/<SYSTEM>/<CORE>/) & SRAM (saves/<SYSTEM>/<CORE>/) Management
    // -------------------------------------------------------------
    fun getSystemFolderTag(rom: RomItem): String {
        val extLower = rom.extension.lowercase().trimStart('.').ifBlank {
            rom.fileName.substringAfterLast('.', "").lowercase()
        }
        val isNeoGeoCdDiscExt = extLower in setOf("chd", "cue", "ccd", "iso")
        val isNeoGeoCartExt = extLower in setOf("zip", "7z", "neo")

        // 0. Preserve GCHD explicit tag even when the underlying disc lives in /roms/gc/
        val explicitRawTag = rom.systemTag?.lowercase()?.trim()
        if (explicitRawTag in listOf("gchd", "gamecube_hd", "gamecubehd", "gc_hd", "nintendo gamecube hd")) {
            return "gchd"
        }

        // 1. Highest priority: Container folder path in URI or fileName
        val folderSys = SystemPathResolver.resolveFolderSystemFromPath(rom.uri.toString())
            ?: SystemPathResolver.resolveFolderSystemFromPath(rom.fileName)
        if (folderSys != null) {
            return when (folderSys) {
                "DREAMCAST" -> "dreamcast"
                "PSX" -> "psx"
                "SATURN" -> "saturn"
                "MEGADRIVE_MSU" -> "megadrive_msu"
                "MD" -> "megadrive"
                "PCECD" -> "pcenginecd"
                "PCE" -> "pce"
                "32X" -> "sega32x"
                "SNES_MSU1" -> "snes_msu1"
                "SATELLAVIEW" -> "satellaview"
                "SUFAMI" -> "sufami"
                "SNES" -> "snes"
                "GBA" -> "gba"
                "GBC" -> "gbc"
                "GB" -> "gb"
                "NES" -> "nes"
                "SG1000" -> "sg1000"
                "SMS" -> "mastersystem"
                "GG" -> "gamegear"
                "SGX" -> "sgx"
                "NGPC" -> "ngpc"
                "NGP" -> "ngp"
                "WSC" -> "wsc"
                "WS" -> "ws"
                "N64" -> "n64"
                "ATARI2600" -> "atari2600"
                "ATARI5200" -> "atari5200"
                "ATARI7800" -> "atari7800"
                "LYNX" -> "lynx"
                "CPS3" -> "cps3"
                "CPS2" -> "cps2"
                "CPS1" -> "cps1"
                "NDS" -> "nds"
                "3DS" -> "3ds"
                "NEOGEO" -> if (isNeoGeoCdDiscExt) "neogeocd" else "neogeo"
                "NEOGEOCD" -> if (isNeoGeoCartExt) "neogeo" else "neogeocd"
                "NAOMI2" -> "naomi2"
                "NAOMI" -> "naomi"
                "ATOMISWAVE" -> "atomiswave"
                "GCHD" -> "gchd"
                "GC" -> "gc"
                "TRIFORCE" -> "triforce"
                "WII" -> "wii"
                "PSP" -> "psp"
                else -> folderSys.lowercase()
            }
        }

        // 2. Second priority: All explicit system tags on RomItem (checked BEFORE ArcadeNameDictionary so console ROMs like PSX are never misidentified as CPS2)
        val rawTag = rom.systemTag?.lowercase()?.trim()
        if (!rawTag.isNullOrBlank()) {
            when {
                rawTag in listOf("neogeocd", "neocd", "neo_geo_cd", "neo-geo-cd", "neogeo_cd", "neogeo-cd", "neo geo cd", "neogeo cd", "snk_neogeocd", "snk neogeocd", "snk neo geo cd", "snk - neo geo cd", "ngcd", "neocdz") -> {
                    return if (isNeoGeoCartExt) "neogeo" else "neogeocd"
                }
                rawTag in listOf("neogeo", "neo_geo", "neo-geo", "neo geo", "snk_neogeo", "snk neogeo", "snk neo geo", "snk - neo geo", "mvs", "aes", "ng") -> {
                    return if (isNeoGeoCdDiscExt) "neogeocd" else "neogeo"
                }
                rawTag in listOf("naomi2", "naomi_2", "naomi-2", "naomi 2", "sega_naomi2", "sega_naomi_2", "sega naomi 2", "seganaomi2") -> return "naomi2"
                rawTag in listOf("naomi", "sega_naomi", "seganaomi", "sega-naomi", "sega naomi") -> return "naomi"
                rawTag in listOf("atomiswave", "awave", "sammy_atomiswave", "sammy-atomiswave", "sammy atomiswave", "aw") -> return "atomiswave"
                rawTag in listOf("gchd", "gamecubehd", "gamecube_hd", "gamecube-hd", "gamecube hd", "gc_hd", "gc-hd") -> return "gchd"
                rawTag in listOf("gc", "gamecube", "ngc", "nintendo_gamecube", "nintendo-gamecube", "nintendo gamecube") -> return "gc"
                rawTag in listOf("triforce", "sega_triforce", "sega-triforce", "sega triforce", "segatriforce", "namco_triforce") -> return "triforce"
                rawTag in listOf("wii", "nintendo_wii", "nintendo-wii", "nintendo wii", "rvl") -> return "wii"
                rawTag in listOf("dreamcast", "dc", "sega dreamcast", "segadreamcast", "sega_dreamcast") -> return "dreamcast"
                rawTag in listOf("saturn", "sega saturn", "segasaturn", "sega_saturn") -> return "saturn"
                rawTag in listOf("psx", "playstation", "ps1", "sony playstation") -> return "psx"
                rawTag.contains("cps3") -> return "cps3"
                rawTag.contains("cps2") -> return "cps2"
                rawTag.contains("cps1") || rawTag == "cps" || rawTag.contains("capcom") -> return "cps1"
                rawTag in listOf("sg1000", "sega_sg1000", "sega-sg1000", "sega sg-1000", "sg-1000") -> return "sg1000"
                rawTag in listOf("sms", "mastersystem", "sega master system") -> return "mastersystem"
                rawTag in listOf("gg", "gamegear", "sega game gear") -> return "gamegear"
                rawTag in listOf("megadrive_msu", "megadrive-msu", "megadrivemsu", "megadrive msu", "mega drive msu", "md_msu", "md-msu", "mdmsu", "msu-md", "msumd", "msu_md", "genesis_msu", "genesis-msu", "mdplus", "md+") -> return "megadrive_msu"
                rawTag in listOf("md", "genesis", "megadrive", "sega genesis", "sega mega drive", "segacd", "scd", "sega cd", "megacd") -> return "megadrive"
                rawTag in listOf("32x", "sega32x", "sega 32x") -> return "sega32x"
                rawTag in listOf("nes", "famicom") -> return "nes"
                rawTag in listOf("snes", "sfc", "super nintendo") -> return "snes"
                rawTag in listOf("msu1", "snes_msu1", "snes msu-1", "msu", "snesmsu1", "snesmsu", "snes-msu") -> return "snes_msu1"
                rawTag in listOf("satellaview", "bsx", "bs-x", "nintendo satellaview", "nintendo_satellaview", "nintendo - satellaview") -> return "satellaview"
                rawTag in listOf("sufami", "sufamiturbo", "sufami_turbo", "sufami turbo", "nintendo - sufami turbo") -> return "sufami"
                rawTag in listOf("gba", "game boy advance") -> return "gba"
                rawTag in listOf("gbc", "game boy color") -> return "gbc"
                rawTag in listOf("gb", "game boy") -> return "gb"
                rawTag in listOf("pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd", "turbografx-cd", "turbografx cd", "pc engine cd", "pc engine cd / turbografx-cd") -> return "pcenginecd"
                rawTag in listOf("pce", "pc engine", "pcengine", "turbografx", "tg16") -> return "pce"
                rawTag in listOf("sgx", "supergrafx") -> return "sgx"
                rawTag in listOf("ngp", "neo geo pocket") -> return "ngp"
                rawTag in listOf("ngpc", "neo geo pocket color") -> return "ngpc"
                rawTag in listOf("ws", "wonderswan") -> return "ws"
                rawTag in listOf("wsc", "wonderswan color") -> return "wsc"
                rawTag in listOf("atari2600", "a2600", "atari 2600", "atari") -> return "atari2600"
                rawTag in listOf("atari5200", "a5200", "atari 5200") -> return "atari5200"
                rawTag in listOf("atari7800", "a7800", "atari 7800") -> return "atari7800"
                rawTag in listOf("lynx", "atarilynx", "atari lynx") -> return "lynx"
                rawTag in listOf("n64", "nintendo64", "nintendo 64") -> return "n64"
                rawTag in listOf("nds", "ds", "nintendods", "nintendo ds", "nintendo_ds", "dsi") -> return "nds"
                rawTag in listOf("3ds", "n3ds", "nintendo3ds", "nintendo 3ds", "nintendo_3ds") -> return "3ds"
                rawTag in listOf("psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable", "ppsspp") -> return "psp"
            }
        }


        val ext = rom.extension.lowercase()
        val innerExt = if (ext == "zip" || ext == "7z") {
            romManager.inspectZip(rom.uri)?.innerExtension?.lowercase() ?: ext
        } else {
            ext
        }

        val resolvedByExtOrPath = SystemPathResolver.resolveSystemFromPath(rom.uri.toString(), innerExt)
        if (resolvedByExtOrPath != null) {
            return when (resolvedByExtOrPath) {
                "DREAMCAST" -> "dreamcast"
                "PSX" -> "psx"
                "SATURN" -> "saturn"
                "MEGADRIVE_MSU" -> "megadrive_msu"
                "MD" -> "megadrive"
                "PCECD" -> "pcenginecd"
                "PCE" -> "pce"
                "32X" -> "sega32x"
                "SNES_MSU1" -> "snes_msu1"
                "SATELLAVIEW" -> "satellaview"
                "SUFAMI" -> "sufami"
                "SNES" -> "snes"
                "GBA" -> "gba"
                "GBC" -> "gbc"
                "GB" -> "gb"
                "NES" -> "nes"
                "SG1000" -> "sg1000"
                "SMS" -> "mastersystem"
                "GG" -> "gamegear"
                "SGX" -> "sgx"
                "NGPC" -> "ngpc"
                "NGP" -> "ngp"
                "WSC" -> "wsc"
                "WS" -> "ws"
                "N64" -> "n64"
                "ATARI2600" -> "atari2600"
                "ATARI5200" -> "atari5200"
                "ATARI7800" -> "atari7800"
                "LYNX" -> "lynx"
                "CPS3" -> "cps3"
                "CPS2" -> "cps2"
                "CPS1" -> "cps1"
                "NDS" -> "nds"
                "3DS" -> "3ds"
                "NEOGEO" -> "neogeo"
                "NEOGEOCD" -> "neogeocd"
                "NAOMI2" -> "naomi2"
                "NAOMI" -> "naomi"
                "ATOMISWAVE" -> "atomiswave"
                "GCHD" -> "gchd"
                "GC" -> "gc"
                "TRIFORCE" -> "triforce"
                "WII" -> "wii"
                "PSP" -> "psp"
                else -> "gb"
            }
        }

        return when (_uiState.value.selectedLibraryTab) {
            LibraryTab.SATURN -> "saturn"
            LibraryTab.DREAMCAST -> "dreamcast"
            LibraryTab.PLAYSTATION -> "psx"
            LibraryTab.NINTENDO_64 -> "n64"
            LibraryTab.NINTENDO_DS -> "nds"
            LibraryTab.NINTENDO_3DS -> "3ds"
            LibraryTab.SEGA_32X -> "sega32x"
            LibraryTab.MEGADRIVE_MSU -> "megadrive_msu"
            LibraryTab.SEGA_GENESIS -> "megadrive"
            LibraryTab.SEGA_SG1000 -> "sg1000"
            LibraryTab.SEGA_MASTER_SYSTEM -> "mastersystem"
            LibraryTab.SEGA_GAME_GEAR -> "gamegear"
            LibraryTab.SNES_MSU1 -> "snes_msu1"
            LibraryTab.SATELLAVIEW -> "satellaview"
            LibraryTab.SUFAMI_TURBO -> "sufami"
            LibraryTab.SNES -> "snes"
            LibraryTab.NES -> "nes"
            LibraryTab.GAME_BOY_ADVANCE -> "gba"
            LibraryTab.GAME_BOY_COLOR -> "gbc"
            LibraryTab.PC_ENGINE -> "pce"
            LibraryTab.PC_ENGINE_CD -> "pcenginecd"
            LibraryTab.SUPERGRAFX -> "sgx"
            LibraryTab.NEO_GEO_POCKET_COLOR -> "ngpc"
            LibraryTab.NEO_GEO_POCKET -> "ngp"
            LibraryTab.WONDERSWAN_COLOR -> "wsc"
            LibraryTab.WONDERSWAN -> "ws"
            LibraryTab.ATARI_2600 -> "atari2600"
            LibraryTab.ATARI_5200 -> "atari5200"
            LibraryTab.ATARI_7800 -> "atari7800"
            LibraryTab.ATARI_LYNX -> "lynx"
            LibraryTab.CPS1 -> "cps1"
            LibraryTab.CPS2 -> "cps2"
            LibraryTab.CPS3 -> "cps3"
            LibraryTab.NEO_GEO -> "neogeo"
            LibraryTab.NEO_GEO_CD -> "neogeocd"
            LibraryTab.NAOMI -> "naomi"
            LibraryTab.NAOMI_2 -> "naomi2"
            LibraryTab.ATOMISWAVE -> "atomiswave"
            LibraryTab.GAMECUBE -> "gc"
            LibraryTab.GAMECUBE_HD -> "gchd"
            LibraryTab.TRIFORCE -> "triforce"
            LibraryTab.WII -> "wii"
            LibraryTab.SONY_PSP -> "psp"
            else -> "gb"
        }
    }

    fun getCoreFolderTag(customCoreName: String? = null): String {
        val nameToUse = if (!customCoreName.isNullOrBlank()) {
            customCoreName
        } else {
            val currentName = _uiState.value.coreInfo.name
            if (currentName.isNotBlank() && currentName != "No Core Loaded") {
                currentName
            } else {
                _uiState.value.selectedCoreFileName ?: "default_core"
            }
        }

        val clean = nameToUse
            .substringBeforeLast('.')
            .removeSuffix("_libretro_android")
            .removeSuffix("_android")
            .trim()
            .replace(" ", "_")

        return if (clean.isNotBlank()) clean else "default_core"
    }

    private fun getSavestatesSearchDirectories(systemTag: String, coreTag: String): List<File> {
        val list = mutableListOf<File>()
        val bases = listOf(getBaseSavestatesDir(systemTag), getBaseSavestatesDir(null)).distinct()
        val sysCandidates = listOf(systemTag, systemTag.lowercase(), systemTag.uppercase()).distinct()

        for (base in bases) {
            for (sysName in sysCandidates) {
                val sysDir = File(base, sysName)
                // 1. Primary path: savestates/<SYSTEM>/<CORE>/
                list.add(File(sysDir, coreTag))
                // 2. All core subdirectories under savestates/<SYSTEM>/* (e.g. melonDS, melonDS_DS, default_core)
                if (sysDir.exists() && sysDir.isDirectory) {
                    sysDir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                        list.add(subDir)
                    }
                    // 3. System path for legacy flat files directly in savestates/<SYSTEM>/
                    list.add(sysDir)
                }
            }
            // 4. Fallback: root savestates folder
            list.add(base)
        }

        return list.distinct()
    }

    private fun getSavesSearchDirectories(systemTag: String, coreTag: String, rom: RomItem? = null): List<File> {
        val list = mutableListOf<File>()
        val bases = listOf(getBaseSavesDir(systemTag), getBaseSavesDir(null)).distinct()
        val sysCandidates = listOf(systemTag, systemTag.lowercase(), systemTag.uppercase()).distinct()

        for (base in bases) {
            for (sysName in sysCandidates) {
                val sysDir = File(base, sysName)
                // 1. Primary path: saves/<SYSTEM>/<CORE>/
                list.add(File(sysDir, coreTag))
                // 2. All core subdirectories under saves/<SYSTEM>/*
                if (sysDir.exists() && sysDir.isDirectory) {
                    sysDir.listFiles()?.filter { it.isDirectory }?.forEach { subDir ->
                        list.add(subDir)
                    }
                    // 3. System path for legacy flat files directly in saves/<SYSTEM>/
                    list.add(sysDir)
                }
            }
            // 4. Fallback: root saves folder
            list.add(base)
        }

        // 5. Check savestates directories in case user accidentally placed .srm/.sav/.dsv there
        val savestatesBases = listOf(getBaseSavestatesDir(systemTag), getBaseSavestatesDir(null)).distinct()
        for (savestatesBase in savestatesBases) {
            for (sysName in sysCandidates) {
                val sysDir = File(savestatesBase, sysName)
                list.add(File(sysDir, coreTag))
                if (sysDir.exists() && sysDir.isDirectory) {
                    sysDir.listFiles()?.filter { it.isDirectory }?.forEach { list.add(it) }
                    list.add(sysDir)
                }
            }
            list.add(savestatesBase)
        }

        // 6. ROM's local directory if file path
        if (rom != null && rom.uri.scheme == "file") {
            try {
                val romFile = File(rom.uri.path ?: "")
                if (romFile.parentFile != null && romFile.parentFile!!.exists()) {
                    list.add(romFile.parentFile!!)
                }
            } catch (e: Exception) {
                // ignore
            }
        }

        return list.distinct()
    }

    private fun findMatchingSaveFile(dirs: List<File>, rom: RomItem): File? {
        val fnWithoutZip = rom.fileName.removeSuffix(".zip").removeSuffix(".ZIP").removeSuffix(".7z").removeSuffix(".7Z")
        val fnBase = fnWithoutZip.substringBeforeLast('.')
        val cleanTitle = BoxartManager.cleanTitle(rom.fileName.ifBlank { rom.internalTitle }, true)

        val targetNamesLower = listOf(
            rom.fileName.lowercase(),
            fnWithoutZip.lowercase(),
            fnBase.lowercase(),
            cleanTitle.lowercase(),
            rom.internalTitle.lowercase()
        ).filter { it.isNotBlank() }.distinct()

        // Pass 1: Exact name match (case-insensitive, ending with .srm, .sav, or .dsv)
        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile || file.length() == 0L) continue
                val nameLower = file.name.lowercase()
                if (!nameLower.endsWith(".srm") && !nameLower.endsWith(".sav") && !nameLower.endsWith(".dsv")) continue

                val nameWithoutExt = nameLower.removeSuffix(".srm").removeSuffix(".sav").removeSuffix(".dsv")
                for (target in targetNamesLower) {
                    val targetWithoutExt = target.substringBeforeLast('.')
                    if (nameWithoutExt == target || nameWithoutExt == targetWithoutExt) {
                        return file
                    }
                }
            }
        }

        // Pass 2: Substring/Fuzzy match (e.g. "super mario world" matches "super mario world (usa).srm")
        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile || file.length() == 0L) continue
                val nameLower = file.name.lowercase()
                if (!nameLower.endsWith(".srm") && !nameLower.endsWith(".sav") && !nameLower.endsWith(".dsv")) continue

                val nameWithoutExt = nameLower.removeSuffix(".srm").removeSuffix(".sav").removeSuffix(".dsv")
                val cleanLower = cleanTitle.lowercase()
                if (cleanLower.length >= 4 && (nameWithoutExt.contains(cleanLower) || cleanLower.contains(nameWithoutExt))) {
                    return file
                }
            }
        }

        return null
    }

    fun loadSRAMForRom(rom: RomItem): Boolean {
        try {
            val sysTag = getSystemFolderTag(rom)
            val coreTag = getCoreFolderTag()

            val dirs = getSavesSearchDirectories(sysTag, coreTag, rom)
            val existingFile = findMatchingSaveFile(dirs, rom)

            if (existingFile != null && existingFile.exists() && existingFile.length() > 0) {
                val ok = nativeLibretro.nativeLoadSRAM(existingFile.absolutePath)
                TelemetryLogger.log("SRAM", "Loaded SRAM Battery Save from ${existingFile.path}: $ok (${existingFile.length()} bytes)")
                return ok
            } else {
                TelemetryLogger.log("SRAM", "No existing battery save found for ${rom.fileName} in search directories.")
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("SRAM", "Error loading SRAM for ${rom.fileName}", e)
        }
        return false
    }

    fun dismissSavestateBanner() {
        _uiState.update { it.copy(pendingSavestateBanner = null) }
    }

    fun loadPendingSavestateBanner() {
        val banner = _uiState.value.pendingSavestateBanner
        _uiState.update { it.copy(pendingSavestateBanner = null) }
        if (banner != null) {
            loadStateFromSlot(banner.slot)
        }
    }

    fun getRomSavesStatus(rom: RomItem): RomSavesStatus {
        val sysTag = getSystemFolderTag(rom)
        val coreTag = getCoreFolderTag()

        val savesDirs = getSavesSearchDirectories(sysTag, coreTag, rom)
        val existingSram = findMatchingSaveFile(savesDirs, rom)

        val hasSram = existingSram != null && existingSram.exists() && existingSram.length() > 0
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val sramDate = if (hasSram && existingSram!!.lastModified() > 0) dateFormat.format(Date(existingSram.lastModified())) else null

        val savestateDirs = getSavestatesSearchDirectories(sysTag, coreTag)

        val fnWithoutZip = rom.fileName.removeSuffix(".zip").removeSuffix(".ZIP").removeSuffix(".7z").removeSuffix(".7Z")
        val fnBase = fnWithoutZip.substringBeforeLast('.')
        val pureStem = fnBase.substringAfterLast('/')
        val folderName = if (rom.fileName.contains('/')) rom.fileName.substringBeforeLast('/').substringAfterLast('/') else ""
        val fileNamesToCheck = listOf(
            rom.fileName,
            fnWithoutZip,
            fnBase,
            pureStem,
            folderName,
            rom.internalTitle,
            BoxartManager.cleanTitle(rom.fileName.ifBlank { rom.internalTitle }, true)
        ).filter { it.isNotBlank() }.distinct()

        val slots = (1..5).mapNotNull { slot ->
            var stateFile: File? = null
            var snapFile: File? = null

            for (fn in fileNamesToCheck) {
                for (dir in savestateDirs) {
                    val stateFileName = if (slot <= 0) "$fn.state" else "$fn.state$slot"
                    val cand = File(dir, stateFileName)
                    if (cand.exists() && cand.length() > 0) {
                        stateFile = cand
                        val previewFileName = "$stateFileName.png"
                        val snapCand = File(dir, previewFileName)
                        val snapLegacySlot = File(dir, "$fn.slot$slot.png")
                        val snapLegacyStatePng = File(dir, "$fn.state$slot.png")
                        if (snapCand.exists()) snapFile = snapCand
                        else if (snapLegacySlot.exists()) snapFile = snapLegacySlot
                        else if (snapLegacyStatePng.exists()) snapFile = snapLegacyStatePng
                        break
                    }
                }
                if (stateFile != null) break
            }

            if (stateFile != null && (snapFile == null || !snapFile.exists())) {
                for (fn in fileNamesToCheck) {
                    for (dir in savestateDirs) {
                        val stateFileName = if (slot <= 0) "$fn.state" else "$fn.state$slot"
                        val snapCand = File(dir, "$stateFileName.png")
                        val snapLegacySlot = File(dir, "$fn.slot$slot.png")
                        val snapLegacyStatePng = File(dir, "$fn.state$slot.png")
                        if (snapCand.exists() && snapCand.length() > 0) {
                            snapFile = snapCand
                            break
                        } else if (snapLegacySlot.exists() && snapLegacySlot.length() > 0) {
                            snapFile = snapLegacySlot
                            break
                        } else if (snapLegacyStatePng.exists() && snapLegacyStatePng.length() > 0) {
                            snapFile = snapLegacyStatePng
                            break
                        }
                    }
                    if (snapFile != null) break
                }
            }

            val validState = stateFile
            if (validState != null && validState.exists() && validState.length() > 0) {
                val t = validState.lastModified()
                val validSnap = snapFile
                SaveSlotInfo(
                    slot = slot,
                    exists = true,
                    timestamp = t,
                    thumbnailFile = if (validSnap != null && validSnap.exists() && validSnap.length() > 0) validSnap else null,
                    formattedDate = if (t > 0) dateFormat.format(Date(t)) else "Guardado"
                )
            } else {
                null
            }
        }

        val latestSlot = slots.maxByOrNull { it.timestamp }
        return RomSavesStatus(
            rom = rom,
            hasSram = hasSram,
            sramDate = sramDate,
            latestSaveSlot = latestSlot,
            availableSlots = slots
        )
    }

    fun saveSRAM(
        force: Boolean = false,
        romOverride: RomItem? = null,
        sysTagOverride: String? = null,
        coreTagOverride: String? = null
    ) {
        val rom = romOverride ?: _uiState.value.currentGameRom ?: return
        if (!force && romOverride == null && !_uiState.value.isGameLoaded) return
        try {
            val sramSize = nativeLibretro.nativeGetSRAMSize()
            if (sramSize <= 0) return // Game has no SRAM support (e.g. Tetris)

            val sysTag = sysTagOverride ?: getSystemFolderTag(rom)
            val coreTag = coreTagOverride ?: getCoreFolderTag()

            val savesDir = File(File(getBaseSavesDir(sysTag), sysTag), coreTag).apply { mkdirs() }
            val baseName = rom.fileName.substringBeforeLast('.')
            val srmFile = File(savesDir, "$baseName.srm")

            srmFile.parentFile?.mkdirs()

            // Clean up legacy .sav file if it exists so we only maintain a clean .srm
            val legacySavFile = File(savesDir, "$baseName.sav")
            if (legacySavFile.exists()) {
                try {
                    if (!srmFile.exists() || srmFile.length() == 0L) {
                        legacySavFile.copyTo(srmFile, overwrite = true)
                    }
                    legacySavFile.delete()
                } catch (e: Exception) {
                    // ignore
                }
            }

            val ok = nativeLibretro.nativeSaveSRAM(srmFile.absolutePath)
            if (ok && srmFile.exists()) {
                TelemetryLogger.log("SRAM", "Saved Cartridge Battery Save to ${srmFile.path} (${srmFile.length()} bytes)")
            }
        } catch (e: Exception) {
            TelemetryLogger.logError("SRAM", "Error saving SRAM for ${rom.fileName}", e)
        }
    }

    fun saveState(silentOnFailure: Boolean = false) {
        saveStateToSlot(_uiState.value.saveSlot, silentOnFailure = silentOnFailure)
    }

    fun saveStateToSlot(slot: Int, silentOnFailure: Boolean = false) {
        val rom = _uiState.value.currentGameRom ?: return
        val epochAtStart = stopEpoch.get()
        val clampedSlot = slot.coerceIn(0, 5)
        val sysTag = getSystemFolderTag(rom)
        val coreTag = getCoreFolderTag()

        val savestatesDir = File(File(getBaseSavestatesDir(sysTag), sysTag), coreTag).apply { mkdirs() }

        val baseName = rom.fileName.substringBeforeLast('.')
        val stateFileName = if (clampedSlot <= 0) "$baseName.state" else "$baseName.state$clampedSlot"
        val previewFileName = "$stateFileName.png"

        val saveFile = File(savestatesDir, stateFileName)
        val snapFile = File(savestatesDir, previewFileName)

        // Crucial fix: Ensure parent directories exist for subfolders (e.g., SNES MSU-1 games inside folders)
        saveFile.parentFile?.mkdirs()
        snapFile.parentFile?.mkdirs()

        // Launch on cleanupScope + emulationThreadDispatcher (FIFO single thread) so if stopEmulation() is called
        // immediately after saveState(), nativeSaveState and saveSRAM execute BEFORE stopEmulationInternal() unloads the game
        // even if MainActivity finishes or clears UI state right after.
        val saveJob = cleanupScope.launch(emulationThreadDispatcher) {
            val vWidth = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else 640 }
            val vHeight = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else 480 }
            if (frameBitmap.width != vWidth || frameBitmap.height != vHeight) {
                frameBitmap = Bitmap.createBitmap(vWidth, vHeight, Bitmap.Config.ARGB_8888)
            }
            val hadFrame = nativeLibretro.nativeRenderToBitmap(frameBitmap)
            if (hadFrame) {
                _currentBitmap.value = frameBitmap
            }
            val sourceBitmap = if (hadFrame) {
                frameBitmap
            } else {
                _currentBitmap.value ?: frameBitmap
            }
            val capturedBitmap = try {
                Bitmap.createBitmap(sourceBitmap)
            } catch (e: Exception) {
                sourceBitmap
            }
            val success = nativeLibretro.nativeSaveState(saveFile.absolutePath)
            saveSRAM(force = true, romOverride = rom, sysTagOverride = sysTag, coreTagOverride = coreTag)

            if (success) {
                withContext(Dispatchers.IO) {
                    // Save snapshot screenshot of current game frame
                    try {
                        FileOutputStream(snapFile).use { out ->
                            capturedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                            out.flush()
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.logError("SAVESTATE", "Failed to save slot screenshot", e)
                    }
                    if (_uiState.value.currentGameRom?.fileName == rom.fileName) {
                        refreshSaveSlots(rom)
                    }
                }
            }

            TelemetryLogger.log("SAVESTATE", "Save state (Slot $clampedSlot) to ${saveFile.path}: $success")
            val canUpdateUi = stopEpoch.get() == epochAtStart &&
                _uiState.value.isGameLoaded &&
                _uiState.value.currentGameRom?.fileName == rom.fileName
            if (canUpdateUi && (success || !silentOnFailure)) {
                _uiState.update {
                    it.copy(statusMessage = if (success) "Estado Guardado (Ranura $clampedSlot)" else "Error al Guardar Estado")
                }
            }
        }
        pendingSaveStateJob = saveJob
    }

    fun loadState() {
        loadStateFromSlot(_uiState.value.saveSlot)
    }

    fun loadStateFromSlot(slot: Int) {
        if (isRaHardcoreActive()) {
            _uiState.update {
                it.copy(statusMessage = "⚠️ Cargar Save States está deshabilitado en Modo Hardcore (RetroAchievements)")
            }
            return
        }
        val rom = _uiState.value.currentGameRom ?: return
        val clampedSlot = slot.coerceIn(0, 5)
        val sysTag = getSystemFolderTag(rom)
        val coreTag = getCoreFolderTag()

        val dirsToSearch = getSavestatesSearchDirectories(sysTag, coreTag)

        val fnWithoutZip = if (rom.fileName.endsWith(".zip", true) || rom.fileName.endsWith(".7z", true)) {
            rom.fileName.substringBeforeLast('.')
        } else {
            rom.fileName
        }
        val baseName = fnWithoutZip.substringBeforeLast('.')
        val rawBaseName = rom.fileName.substringBeforeLast('.')
        val pureStem = baseName.substringAfterLast('/')
        val folderName = if (rom.fileName.contains('/')) rom.fileName.substringBeforeLast('/').substringAfterLast('/') else ""

        val fileNamesToTry = listOf(
            baseName,
            rawBaseName,
            pureStem,
            folderName,
            fnWithoutZip,
            rom.fileName,
            rom.internalTitle,
            BoxartManager.cleanTitle(rom.fileName.ifBlank { rom.internalTitle }, true)
        ).filter { it.isNotBlank() }.distinct()

        var saveFile: File? = null
        for (dir in dirsToSearch) {
            for (fn in fileNamesToTry) {
                val stateFileName = if (clampedSlot <= 0) "$fn.state" else "$fn.state$clampedSlot"
                val candidate = File(dir, stateFileName)
                if (candidate.exists() && candidate.length() > 0) {
                    saveFile = candidate
                    break
                }
                val candidateLegacy = File(dir, "$fn.sfc.state$clampedSlot")
                if (candidateLegacy.exists() && candidateLegacy.length() > 0) {
                    saveFile = candidateLegacy
                    break
                }
            }
            if (saveFile != null) break
        }

        val finalSaveFile = saveFile
        viewModelScope.launch(emulationThreadDispatcher) {
            val ok = finalSaveFile != null && nativeLibretro.nativeLoadState(finalSaveFile.absolutePath)
            if (ok) {
                val vWidth = nativeLibretro.nativeGetVideoWidth().let { if (it > 0) it else frameBitmap.width.coerceAtLeast(256) }
                val vHeight = nativeLibretro.nativeGetVideoHeight().let { if (it > 0) it else frameBitmap.height.coerceAtLeast(224) }
                if (frameBitmap.width != vWidth || frameBitmap.height != vHeight) {
                    frameBitmap = Bitmap.createBitmap(vWidth, vHeight, Bitmap.Config.ARGB_8888)
                }
                if (!nativeLibretro.nativeIsHwRenderActive() || !nativeLibretro.nativeHasSurface()) {
                    if (nativeLibretro.nativeRenderToBitmap(frameBitmap)) {
                        _currentBitmap.value = frameBitmap
                    }
                }
                _frameTick.value++
            }
            TelemetryLogger.log("SAVESTATE", "Load state (Slot $clampedSlot) from ${finalSaveFile?.path}: $ok (exists: ${finalSaveFile != null})")
            _uiState.update {
                it.copy(
                    saveSlot = clampedSlot,
                    isPaused = if (ok) false else it.isPaused,
                    showInGameResumeDialog = false,
                    showPauseMenu = if (ok) false else it.showPauseMenu,
                    statusMessage = if (ok) "Estado Cargado (Ranura $clampedSlot)" else "Ranura $clampedSlot Vacía"
                )
            }
            if (ok) {
                val sampleRate = nativeLibretro.nativeGetAudioSampleRate()
                audio.start(if (sampleRate > 0) sampleRate else 44100)
                startEmulationLoop()
            }
        }
    }

    fun refreshSaveSlots(rom: RomItem? = _uiState.value.currentGameRom) {
        if (rom == null) {
            _uiState.update { it.copy(saveSlots = emptyList()) }
            return
        }
        val sysTag = getSystemFolderTag(rom)
        val coreTag = getCoreFolderTag()
        val dirsToSearch = getSavestatesSearchDirectories(sysTag, coreTag)
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

        val baseName = rom.fileName.substringBeforeLast('.')
        val pureStem = baseName.substringAfterLast('/')
        val folderName = if (rom.fileName.contains('/')) rom.fileName.substringBeforeLast('/').substringAfterLast('/') else ""

        val fileNamesToTry = listOf(
            baseName,
            pureStem,
            folderName,
            rom.fileName,
            rom.internalTitle,
            BoxartManager.cleanTitle(rom.fileName.ifBlank { rom.internalTitle }, true)
        ).filter { it.isNotBlank() }.distinct()

        val list = (1..5).map { slot ->
            var stateFile: File? = null
            var snapFile: File? = null

            for (dir in dirsToSearch) {
                for (fn in fileNamesToTry) {
                    val stateFileName = if (slot <= 0) "$fn.state" else "$fn.state$slot"
                    val candidateState = File(dir, stateFileName)
                    if (candidateState.exists() && candidateState.length() > 0) {
                        stateFile = candidateState
                        val previewFileName = "$stateFileName.png"
                        val candidateSnap = File(dir, previewFileName)
                        val candidateLegacySlot = File(dir, "$fn.slot$slot.png")
                        val candidateLegacyStatePng = File(dir, "$fn.state$slot.png")
                        if (candidateSnap.exists()) snapFile = candidateSnap
                        else if (candidateLegacySlot.exists()) snapFile = candidateLegacySlot
                        else if (candidateLegacyStatePng.exists()) snapFile = candidateLegacyStatePng
                        break
                    }
                }
                if (stateFile != null) break
            }

            if (stateFile != null && (snapFile == null || !snapFile.exists())) {
                for (dir in dirsToSearch) {
                    for (fn in fileNamesToTry) {
                        val stateFileName = if (slot <= 0) "$fn.state" else "$fn.state$slot"
                        val candidateSnap = File(dir, "$stateFileName.png")
                        val candidateLegacySlot = File(dir, "$fn.slot$slot.png")
                        val candidateLegacyStatePng = File(dir, "$fn.state$slot.png")
                        if (candidateSnap.exists() && candidateSnap.length() > 0) {
                            snapFile = candidateSnap
                            break
                        } else if (candidateLegacySlot.exists() && candidateLegacySlot.length() > 0) {
                            snapFile = candidateLegacySlot
                            break
                        } else if (candidateLegacyStatePng.exists() && candidateLegacyStatePng.length() > 0) {
                            snapFile = candidateLegacyStatePng
                            break
                        }
                    }
                    if (snapFile != null) break
                }
            }

            val exists = stateFile != null && stateFile.exists()
            val time = if (exists) stateFile!!.lastModified() else 0L
            val dateStr = if (exists && time > 0L) dateFormat.format(Date(time)) else "Sin datos guardados"
            val validThumb = if (snapFile != null && snapFile.exists() && snapFile.length() > 0) snapFile else null

            SaveSlotInfo(
                slot = slot,
                exists = exists,
                timestamp = time,
                thumbnailFile = validThumb,
                formattedDate = dateStr
            )
        }
        _uiState.update { it.copy(saveSlots = list) }
    }

    fun selectSaveSlot(slot: Int) {
        val clamped = slot.coerceIn(1, 5)
        viewModelScope.launch(Dispatchers.IO) { preferences.setSaveSlot(clamped) }
        TelemetryLogger.log("SAVESTATE", "Active Save Slot changed to $clamped")
        _uiState.update { it.copy(saveSlot = clamped, statusMessage = "Ranura Activa: $clamped") }
    }

    fun setTurboMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(1.5f, 4.0f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setTurboMultiplier(clamped) }
        _uiState.update { it.copy(turboMultiplier = clamped, statusMessage = "Velocidad Turbo: ${String.format("%.1f", clamped)}x") }
    }

    fun setRewindMultiplier(multiplier: Float) {
        val clamped = multiplier.coerceIn(1.0f, 4.0f)
        viewModelScope.launch(Dispatchers.IO) { preferences.setRewindMultiplier(clamped) }
        _uiState.update { it.copy(rewindMultiplier = clamped, statusMessage = "Velocidad Rebobinado: ${String.format("%.1f", clamped)}x") }
    }

    fun setEnableRewindHeavySystems(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { preferences.setEnableRewindHeavySystems(enabled) }
        _uiState.update {
            it.copy(
                enableRewindHeavySystems = enabled,
                statusMessage = if (enabled) "Rebobinado 3D activado (Requiere CPU potente)" else "Rebobinado 3D desactivado (60 FPS asegurados)"
            )
        }
        if (!enabled && isCurrentSystemHeavy3D()) {
            nativeLibretro.nativeRewindReset()
        }
    }

    fun isCurrentSystemHeavy3D(): Boolean {
        val tagLower = _uiState.value.systemTag.lowercase()
        return tagLower.contains("3ds") ||
               tagLower.contains("dreamcast") ||
               tagLower.contains("naomi") ||
               tagLower.contains("atomiswave") ||
               tagLower.contains("saturn") ||
               tagLower.contains("n64") ||
               tagLower.contains("psx") ||
               tagLower.contains("ps1") ||
               tagLower.contains("nds") ||
               tagLower == "ds" ||
               tagLower.contains("gc") ||
               tagLower.contains("wii") ||
               tagLower.contains("neogeocd") ||
               tagLower.contains("neocd") ||
               tagLower.contains("cps3") ||
               tagLower.contains("segacd") ||
               tagLower.contains("megacd") ||
               tagLower.contains("triforce") ||
               tagLower.contains("psp") ||
               nativeLibretro.nativeIsHwRenderActive()
    }

    fun addCheat(name: String, code: String, type: CheatType) {
        if (isRaHardcoreActive()) {
            _uiState.update { it.copy(statusMessage = "⚠️ Trucos desactivados en Modo Hardcore (RetroAchievements)") }
            return
        }
        val rom = _uiState.value.currentGameRom
        val newItem = CheatItem(name = name, code = code, type = type, isEnabled = true)
        val currentCheats = _uiState.value.cheats + newItem
        _uiState.update { it.copy(cheats = currentCheats, statusMessage = "Truco añadido: $name") }
        if (rom != null) {
            CheatManager.saveCheatsForGame(getApplication(), rom.fileName, currentCheats)
        }
        CheatManager.applyCheats(nativeLibretro, currentCheats)
    }

    fun toggleCheat(cheat: CheatItem, isEnabled: Boolean) {
        if (isEnabled && isRaHardcoreActive()) {
            _uiState.update { it.copy(statusMessage = "⚠️ Trucos desactivados en Modo Hardcore (RetroAchievements)") }
            return
        }
        val rom = _uiState.value.currentGameRom
        val updatedCheats = _uiState.value.cheats.map {
            if (it.id == cheat.id) it.copy(isEnabled = isEnabled) else it
        }
        _uiState.update { it.copy(cheats = updatedCheats) }
        if (rom != null) {
            CheatManager.saveCheatsForGame(getApplication(), rom.fileName, updatedCheats)
        }
        CheatManager.applyCheats(nativeLibretro, updatedCheats)
    }

    fun removeCheat(cheat: CheatItem) {
        val rom = _uiState.value.currentGameRom
        val updatedCheats = _uiState.value.cheats.filter { it.id != cheat.id }
        _uiState.update { it.copy(cheats = updatedCheats, statusMessage = "Truco eliminado") }
        if (rom != null) {
            CheatManager.saveCheatsForGame(getApplication(), rom.fileName, updatedCheats)
        }
        CheatManager.applyCheats(nativeLibretro, updatedCheats)
    }

    // Lifecycle auto-pause handling
    fun onAppBackgrounded() {
        val currentRom = _uiState.value.currentGameRom
        if (_uiState.value.isGameLoaded) {
            val sysTag = currentRom?.let { getSystemFolderTag(it) }
            val coreTag = getCoreFolderTag()
            cleanupScope.launch(emulationThreadDispatcher) {
                saveSRAM(force = true, romOverride = currentRom, sysTagOverride = sysTag, coreTagOverride = coreTag)
            }
            if (!_uiState.value.isPaused) {
                _uiState.update { it.copy(isPaused = true, statusMessage = "Pausa") }
                audio.stop()
                TelemetryLogger.log("LIFECYCLE", "App sent to background: Emulation auto-paused and SRAM saved")
            }
        }
        cleanupScope.launch(Dispatchers.IO) {
            TelemetryLogger.appendNativeLogsToDailyFile(getNativeLogs())
            TelemetryLogger.flushPendingLogsToDisk()
        }
    }

    fun onAppForegrounded() {
        if (_uiState.value.isGameLoaded && !_uiState.value.isPaused) {
            audio.start()
            TelemetryLogger.log("LIFECYCLE", "App foregrounded: Emulation active")
        } else if (!_uiState.value.isGameLoaded &&
            _uiState.value.isOnboardingCompleted &&
            !_uiState.value.isAppInitializing &&
            !_uiState.value.isStartupPhase1Complete &&
            !_uiState.value.isBackgroundLibraryPreloadActive &&
            !_uiState.value.isScanningLibrary &&
            loadedSystems.size <= 1 &&
            _uiState.value.systemGameCounts.count { it.value > 0 } <= 1
        ) {
            // Safety recovery if process was restored or interrupted with incomplete library counts
            triggerFullStartupScan(forceRefreshStorage = false)
        }
    }

    fun getNativeLogs(): String {
        return try {
            nativeLibretro.nativeGetTelemetryLogs() ?: ""
        } catch (e: Exception) {
            TelemetryLogger.logError("JNI", "Error reading native telemetry", e)
            ""
        }
    }

    private fun resolveSystemDisplayName(sysTag: String): String = when (sysTag.uppercase()) {
        "32X" -> "Sega 32X"
        "MD", "GENESIS", "MEGADRIVE" -> "Sega Mega Drive"
        "SG1000", "SEGA_SG1000", "SEGA-SG1000" -> "Sega SG-1000"
        "SMS", "MASTERSYSTEM" -> "Sega Master System"
        "GG", "GAMEGEAR" -> "Sega Game Gear"
        "SNES" -> "Super Nintendo"
        "GBC" -> "Game Boy Color"
        "GBA", "GAME_BOY_ADVANCE" -> "Game Boy Advance"
        "NES", "FC" -> "Nintendo NES"
        "PCE" -> "PC Engine"
        "SGX" -> "SuperGrafx"
        "NGP" -> "Neo Geo Pocket"
        "NGPC" -> "Neo Geo Pocket Color"
        "WS" -> "WonderSwan"
        "WSC" -> "WonderSwan Color"
        "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> "Nintendo DS"
        "3DS", "N3DS", "NINTENDO3DS", "NINTENDO_3DS" -> "Nintendo 3DS"
        "PSX", "PS1", "PLAYSTATION" -> "Sony PlayStation"
        "N64", "NINTENDO64" -> "Nintendo 64"
        "SATURN", "SEGA_SATURN" -> "Sega Saturn"
        "DREAMCAST", "DC" -> "Sega Dreamcast"
        "TRIFORCE", "SEGA_TRIFORCE", "SEGATRIFORCE" -> "Sega Triforce"
        "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE" -> "Sony PSP"
        else -> "Game Boy"
    }

    private fun stopEmulationInternal(
        clearUiState: Boolean = false,
        cancelActiveLoad: Boolean = true,
        sysNameForLog: String? = null
    ): Job {
        emulationLoopToken.incrementAndGet()
        stopEpoch.incrementAndGet()
        if (cancelActiveLoad) {
            activeLoadToken.incrementAndGet()
            loadGameJob?.cancel()
            loadGameJob = null
        }
        BiosIntroPlaybackManager.stopIntro()

        val stateSnapshot = _uiState.value
        val wasGameLoaded = stateSnapshot.isGameLoaded
        val romSnapshot = stateSnapshot.currentGameRom
        val sysTagSnapshot = romSnapshot?.let { getSystemFolderTag(it) }
        val coreTagSnapshot = getCoreFolderTag()

        val job = emulationJob
        emulationJob = null
        if (wasGameLoaded || job?.isActive == true || stateSnapshot.coreInfo.isDynamic) {
            try { nativeLibretro.nativePrepareStop() } catch (_: Throwable) {}
        }

        TelemetryLogger.log(
            "STOP_FLOW",
            "stopEmulationInternal iniciado (clearUiState=$clearUiState, wasGameLoaded=$wasGameLoaded, rom=${romSnapshot?.fileName}, sys=$sysTagSnapshot)"
        )

        job?.cancel()

        bezelRetryJob?.cancel()
        bezelRetryJob = null

        audio.stop()
        GamepadManager.reset()
        touchButtonMask = 0
        physicalButtonMask = 0
        try { nativeLibretro.nativeSetJoypadState(0) } catch (_: Exception) {}

        _currentBitmap.value = null
        _frameTick.value++

        _uiState.update { current ->
            if (clearUiState) {
                current.copy(
                    isGameLoaded = false,
                    isHwRenderActive = false,
                    coreRotationDegrees = 0,
                    coreVideoAspectRatio = 0f,
                    showPauseMenu = false,
                    showInGameResumeDialog = false,
                    inGameResumeStatus = null,
                    currentGameTitle = "",
                    currentGameRom = null,
                    currentCustomBezelFile = null,
                    isPaused = false,
                    isFastForward = false,
                    isRewinding = false,
                    fps = 0,
                    statusMessage = null,
                    isLaunchingExternalRom = false,
                    retroAchievements = current.retroAchievements.copy(
                        gameId = 0,
                        gameTitle = "",
                        gameHash = "",
                        matchStatus = RaGameMatchStatus.IDLE,
                        matchStatusDetail = null,
                        unlockedCount = 0,
                        totalCount = 0,
                        gameAchievements = emptyList(),
                        activeBannerText = null,
                        activeBanner = null,
                        emulatorWarning = null
                    )
                )
            } else {
                current.copy(
                    isGameLoaded = false,
                    isHwRenderActive = false,
                    coreRotationDegrees = 0,
                    coreVideoAspectRatio = 0f,
                    showPauseMenu = false,
                    showInGameResumeDialog = false,
                    inGameResumeStatus = null,
                    retroAchievements = current.retroAchievements.copy(
                        gameId = 0,
                        gameTitle = "",
                        gameHash = "",
                        matchStatus = RaGameMatchStatus.IDLE,
                        matchStatusDetail = null,
                        unlockedCount = 0,
                        totalCount = 0,
                        gameAchievements = emptyList(),
                        activeBannerText = null,
                        activeBanner = null,
                        emulatorWarning = null
                    )
                )
            }
        }

        val previousCleanup = stopCleanupJob
        val activeSaveJob = pendingSaveStateJob
        val cleanupJob = cleanupScope.launch {
            try {
                previousCleanup?.join()
            } catch (_: Throwable) {}
            try {
                activeSaveJob?.join()
            } catch (_: Throwable) {}
            try {
                // Execute SRAM save and core unload asynchronously on the single-threaded FIFO emulationThreadDispatcher
                // (strictly after any in-flight nativeRunFrame or queued saveStateToSlot completes) without blocking the UI thread.
                withContext(emulationThreadDispatcher) {
                    if (wasGameLoaded && romSnapshot != null) {
                        TelemetryLogger.log("STOP_FLOW", "Guardando SRAM antes de descargar núcleo...")
                        saveSRAM(
                            force = true,
                            romOverride = romSnapshot,
                            sysTagOverride = sysTagSnapshot,
                            coreTagOverride = coreTagSnapshot
                        )
                    }
                    TelemetryLogger.log("STOP_FLOW", "Ejecutando nativeUnloadGame()...")
                    nativeLibretro.nativeUnloadGame()
                    TelemetryLogger.log("STOP_FLOW", "Ejecutando nativeUnloadCore()...")
                    nativeLibretro.nativeUnloadCore()
                    audio.stop()
                    frameBitmap = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(android.graphics.Color.BLACK)
                    }
                    TelemetryLogger.log("STOP_FLOW", "nativeUnloadCore() finalizado en hilo nativo.")
                }
            } catch (e: Throwable) {
                TelemetryLogger.logError("EMU", "Error unloading core asynchronously", e)
            }
            if (!_uiState.value.isGameLoaded && loadGameJob?.isActive != true) {
                cleanTempRomCaches(reason = "stop_emulation")
            }
            try {
                TelemetryLogger.appendNativeLogsToDailyFile(getNativeLogs())
                if (!sysNameForLog.isNullOrBlank()) {
                    TelemetryLogger.log("EMU", "Emulation stopped cleanly for $sysNameForLog")
                }
                TelemetryLogger.flushPendingLogsToDiskSync()
            } catch (_: Throwable) {}
        }
        stopCleanupJob = cleanupJob
        return cleanupJob
    }

    suspend fun awaitStopCleanup() {
        try {
            stopCleanupJob?.join()
        } catch (_: Throwable) {}
    }

    fun cancelPendingLoadIfAny() {
        if (loadGameJob?.isActive == true || !_uiState.value.isGameLoaded) {
            stopEmulationInternal(clearUiState = true, cancelActiveLoad = true)
        }
    }

    fun stopEmulation() {
        val sysName = resolveSystemDisplayName(_uiState.value.systemTag)
        stopEmulationInternal(clearUiState = true, cancelActiveLoad = true, sysNameForLog = sysName)
    }

    /**
     * Deletes temporary extracted ROM/disc copies from cacheDir/rom_cache and cacheDir/disc_cache
     * so compressed ROMs (.zip/.7z) never accumulate double storage on the phone or handheld.
     * Never touches saves, savestates, BIOS, or user ROM folders.
     */
    private fun cleanTempRomCaches(
        reason: String,
        keepRomDirName: String? = null,
        keepDiscFileName: String? = null
    ) {
        try {
            var freedBytes = 0L
            fun deleteRecursivelyCounting(target: File) {
                if (!target.exists()) return
                if (target.isDirectory) {
                    target.listFiles()?.forEach { deleteRecursivelyCounting(it) }
                } else {
                    freedBytes += target.length()
                }
                runCatching { target.delete() }
            }

            val baseCache = getApplication<Application>().cacheDir
            val romCacheDir = File(baseCache, "rom_cache")
            if (romCacheDir.exists() && romCacheDir.isDirectory) {
                romCacheDir.listFiles()?.forEach { child ->
                    if (keepRomDirName == null || child.name != keepRomDirName) {
                        deleteRecursivelyCounting(child)
                    }
                }
            }
            val discCacheDir = File(baseCache, "disc_cache")
            if (discCacheDir.exists() && discCacheDir.isDirectory) {
                discCacheDir.listFiles()?.forEach { child ->
                    if (keepDiscFileName == null || child.name != keepDiscFileName) {
                        deleteRecursivelyCounting(child)
                    }
                }
            }
            if (freedBytes > 0L) {
                TelemetryLogger.log("CACHE", "Limpieza automática de caché temporal ($reason): liberados ${formatRomBytes(freedBytes)}")
            }
        } catch (e: Throwable) {
            TelemetryLogger.logError("CACHE", "Error limpiando caché temporal ($reason)", e)
        }
    }

    fun setScreenRotation(rotation: Int) {
        val validRotation = when (rotation) {
            90, 180, 270 -> rotation
            else -> 0
        }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScreenRotation(validRotation)
        }
        _uiState.update { it.copy(screenRotation = validRotation) }
    }

    fun cycleScreenRotation() {
        val current = _uiState.value.screenRotation
        val next = when (current) {
            0 -> 90
            90 -> 180
            180 -> 270
            else -> 0
        }
        setScreenRotation(next)
        val msg = when (next) {
            90 -> "Rotación: 90° (Vertical / Tate)"
            180 -> "Rotación: 180° (Invertido)"
            270 -> "Rotación: 270° (Vertical Invertido)"
            else -> "Rotación: 0° (Normal)"
        }
        showStatusMessage(msg)
    }

    fun setScreenOrientationMode(mode: String) {
        val validMode = when (mode.uppercase()) {
            "LANDSCAPE", "PORTRAIT", "DEVICE_LOCK" -> mode.uppercase()
            else -> "DEVICE_LOCK"
        }
        AppPreferences.saveSyncOrientationSettings(getApplication(), mode = validMode)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScreenOrientationMode(validMode)
        }
        _uiState.update { state ->
            state.copy(appSettings = state.appSettings.copy(screenOrientationMode = validMode))
        }
        val label = when (validMode) {
            "LANDSCAPE" -> "Orientación: Forzar Horizontal"
            "PORTRAIT" -> "Orientación: Forzar Vertical"
            else -> "Orientación: Según bloqueo del dispositivo (Horizontal al lanzar en horizontal)"
        }
        showStatusMessage(label)
    }

    fun setLastDeviceOrientation(orientation: String, showToast: Boolean = false) {
        val validOrientation = if (orientation.equals("PORTRAIT", ignoreCase = true)) "PORTRAIT" else "LANDSCAPE"
        AppPreferences.saveSyncOrientationSettings(
            getApplication(),
            lastOrientation = validOrientation
        )
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setLastDeviceOrientation(validOrientation)
        }
        _uiState.update { state ->
            state.copy(
                appSettings = state.appSettings.copy(
                    lastDeviceOrientation = validOrientation
                )
            )
        }
        if (showToast) {
            showStatusMessage(
                if (validOrientation == "LANDSCAPE") "Pantalla cambiada a Horizontal"
                else "Pantalla cambiada a Vertical"
            )
        }
    }

    fun setCleanRomTitles(clean: Boolean) {
        _uiState.update { it.copy(cleanRomTitles = clean, statusMessage = if (clean) "Limpieza de nombres activada" else "Limpieza de nombres desactivada") }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setCleanRomTitles(clean)
            if (_uiState.value.preloadLibrariesOnStartup) {
                prewarmAllLoadedLibraries()
            }
        }
    }

    fun setLibrarySortAscending(ascending: Boolean) {
        _uiState.update { it.copy(librarySortAscending = ascending, statusMessage = if (ascending) "Orden de juegos: A-Z (Ascendente)" else "Orden de juegos: Z-A (Descendente)") }
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setLibrarySortAscending(ascending)
            if (_uiState.value.preloadLibrariesOnStartup) {
                prewarmAllLoadedLibraries()
            }
        }
    }

    fun setShowRecentsTab(show: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setShowRecentsTab(show)
        }
        _uiState.update { state ->
            val newTab = if (!show && state.selectedLibraryTab == LibraryTab.RECENTS) LibraryTab.SEGA_32X else state.selectedLibraryTab
            state.copy(showRecentsTab = show, selectedLibraryTab = newTab, statusMessage = if (show) "Pestaña Recientes activada" else "Pestaña Recientes desactivada")
        }
    }

    fun setLibrarySystemSortMode(mode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setLibrarySystemSortMode(mode)
        }
        _uiState.update { it.copy(librarySystemSortMode = mode, statusMessage = if (mode == "RELEASE_YEAR") "Orden por Año de Lanzamiento" else "Orden por Nombre de Sistema") }
    }

    fun setScraperFallbackRegion(region: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScraperFallbackRegion(region)
        }
        _uiState.update { it.copy(scraperFallbackRegion = region, statusMessage = "Región preferida de carátulas: $region") }
    }

    fun setScrapeIncludeBoxarts(include: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeIncludeBoxarts(include)
        }
        _uiState.update { it.copy(scrapeIncludeBoxarts = include, statusMessage = if (include) "Scraper: Incluir carátulas" else "Scraper: Omitir carátulas") }
    }

    fun setScrapeIncludeWheels(include: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeIncludeWheels(include)
        }
        _uiState.update { it.copy(scrapeIncludeWheels = include, statusMessage = if (include) "Scraper: Incluir Wheels/Logos" else "Scraper: Omitir Wheels/Logos") }
    }

    fun setScrapeIncludeVideos(include: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeIncludeVideos(include)
        }
        _uiState.update { it.copy(scrapeIncludeVideos = include, statusMessage = if (include) "Scraper: Incluir Vídeos" else "Scraper: Omitir Vídeos") }
    }

    fun setScrapeIncludeDescriptions(include: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeIncludeDescriptions(include)
        }
        _uiState.update { it.copy(scrapeIncludeDescriptions = include, statusMessage = if (include) "Scraper: Incluir Descripción" else "Scraper: Omitir Descripción") }
    }

    fun setScrapeIncludeBezels(include: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeIncludeBezels(include)
        }
        _uiState.update { it.copy(scrapeIncludeBezels = include, statusMessage = if (include) "Scraper: Incluir Bezels (Marcos)" else "Scraper: Omitir Bezels (Marcos)") }
    }

    fun setScrapeOnlyMissingMedia(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeOnlyMissingMedia(enabled)
        }
        _uiState.update { it.copy(scrapeOnlyMissingMedia = enabled, statusMessage = if (enabled) "Scraper: Solo medias faltantes" else "Scraper: Re-descargar todo") }
    }

    fun dismissScraperSummaryDialog() {
        _uiState.update { it.copy(showScraperSummaryDialog = false) }
    }

    fun setScrapeLanguage(lang: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setScrapeLanguage(lang)
        }
        _uiState.update { it.copy(scrapeLanguage = lang, statusMessage = "Idioma de scraper: $lang") }
    }

    fun setAutoAcceptRecommendedBoxart(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setAutoAcceptRecommendedBoxart(enabled)
        }
        _uiState.update {
            it.copy(
                autoAcceptRecommendedBoxart = enabled,
                statusMessage = if (enabled) "Auto-aceptar carátulas recomendadas activado" else "Auto-aceptar carátulas recomendadas desactivado"
            )
        }
    }

    fun setAutoDownloadBoxart(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setAutoDownloadBoxart(enabled)
        }
        _uiState.update {
            it.copy(
                autoDownloadBoxart = enabled,
                statusMessage = if (enabled) "Descarga automática de carátula, wheel, descripción y vídeo activada" else "Descarga automática de medios desactivada"
            )
        }
        if (enabled) {
            val s = _uiState.value
            val allLoadedLists = listOf(
                "nes" to s.nesRomList,
                "gba" to s.gbaRomList,
                "sega32x" to s.sega32xRomList,
                "segacd" to s.segacdRomList,
                "gb" to s.gbRomList,
                "gbc" to s.gbcRomList,
                "snes" to s.snesRomList,
                "snes_msu1" to s.snesMsu1RomList,
                "satellaview" to s.satellaviewRomList,
                "sufami" to s.sufamiRomList,
                "megadrive_msu" to s.megadriveMsuRomList,
                "genesis" to s.segaGenesisRomList,
                "sg1000" to s.segaSg1000RomList,
                "sms" to s.segaMasterSystemRomList,
                "gamegear" to s.segaGameGearRomList,
                "pce" to s.pceRomList,
                "pcenginecd" to s.pceCdRomList,
                "supergrafx" to s.sgxRomList,
                "ngp" to s.ngpRomList,
                "ngpc" to s.ngpcRomList,
                "wonderswan" to s.wsRomList,
                "wonderswancolor" to s.wscRomList,
                "atari2600" to s.atari2600RomList,
                "atari5200" to s.atari5200RomList,
                "atari7800" to s.atari7800RomList,
                "lynx" to s.atariLynxRomList,
                "cps1" to s.cps1RomList,
                "cps2" to s.cps2RomList,
                "cps3" to s.cps3RomList,
                "n64" to s.n64RomList,
                "psx" to s.psxRomList,
                "saturn" to s.saturnRomList,
                "dreamcast" to s.dreamcastRomList,
                "nds" to s.ndsRomList,
                "neogeo" to s.neoGeoRomList,
                "neogeocd" to s.neoGeoCdRomList,
                "naomi" to s.naomiRomList,
                "naomi2" to s.naomi2RomList,
                "atomiswave" to s.atomiswaveRomList,
                "gc" to s.gcRomList,
                "gchd" to s.gchdRomList,
                "triforce" to s.triforceRomList,
                "wii" to s.wiiRomList,
                "n3ds" to s.n3dsRomList,
                "psp" to s.pspRomList
            )
            for ((sysId, list) in allLoadedLists) {
                if (list.isNotEmpty()) {
                    scrapeBoxartsInBackground(list, sysId)
                }
            }
        }
    }

    fun clearIgnoredBoxartRoms() {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.clearIgnoredBoxartRoms()
            _uiState.update {
                it.copy(
                    ignoredBoxartRoms = emptySet(),
                    statusMessage = "Lista de carátulas omitidas restablecida"
                )
            }
        }
    }

    fun clearBoxartsForSystem(sysTag: String) {
        viewModelScope.launch(Dispatchers.IO) {
            BoxartManager.clearBoxartsForSystem(getApplication(), sysTag)
            _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1, statusMessage = "Carátulas de $sysTag eliminadas") }
        }
    }

    fun clearAllBoxarts() {
        viewModelScope.launch(Dispatchers.IO) {
            BoxartManager.clearAllBoxarts(getApplication())
            _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1, statusMessage = "Todas las carátulas eliminadas") }
        }
    }

    fun notifyBoxartsChanged() {
        val context = getApplication<Application>()
        BoxartManager.clearCoilCache(context)
        _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
    }

    private var singleRomScrapeJob: Job? = null
    private val _skipScrapeStepSignal = MutableSharedFlow<Unit>(replay = 0, extraBufferCapacity = 4)

    fun skipCurrentScrapeStep() {
        _skipScrapeStepSignal.tryEmit(Unit)
        TelemetryLogger.log("SCRAPER", "⏭️ Usuario solicitó saltar el paso actual del scraper")
        if (_uiState.value.isScraping) {
            _uiState.update { it.copy(scrapingItemStatus = "Saltando paso actual...") }
        }
    }

    fun scrapeSingleRom(
        rom: RomItem,
        sysTag: String,
        provider: String? = null,
        onProgress: (String) -> Unit = {},
        onResult: (String) -> Unit = {}
    ) {
        singleRomScrapeJob?.cancel()
        singleRomScrapeJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                TelemetryLogger.log("SCRAPER", "🔍 [SCRAPER INDIVIDUAL] Petición para '${rom.fileName}' | Sistema recibido: '$sysTag'")
                preferences.removeIgnoredBoxartRom(rom.fileName)
                _uiState.update { it.copy(ignoredBoxartRoms = it.ignoredBoxartRoms - rom.fileName) }
                val context = getApplication<Application>()
                val state = _uiState.value
                val effectiveProvider = provider ?: "AUTOMATIC"
                val skippedTasks = java.util.Collections.synchronizedSet(mutableSetOf<String>())
                withContext(Dispatchers.Main) {
                    onProgress("Iniciando búsqueda de medios...")
                }
                val result = BoxartManager.fetchBoxartDetailed(
                    context = context,
                    rom = rom,
                    sysName = sysTag,
                    fallbackRegion = state.scraperFallbackRegion,
                    includeBoxarts = true,
                    includeWheels = true,
                    includeVideos = true,
                    includeDescriptions = true,
                    includeBezels = true,
                    scrapeLanguage = state.scrapeLanguage,
                    provider = effectiveProvider,
                    scrapeOnlyMissingMedia = false,
                    skipStepSignal = _skipScrapeStepSignal,
                    onProgress = { statusText, _ ->
                        if (statusText.startsWith("TASK:")) {
                            val taskInfo = statusText.substringBefore("|").removePrefix("TASK:").split(":")
                            if (taskInfo.size >= 2 && taskInfo[1] == "SKIPPED") {
                                skippedTasks.add(taskInfo[0])
                            }
                        }
                        viewModelScope.launch(Dispatchers.Main) {
                            onProgress(statusText)
                        }
                    }
                )

                // If game does not have a video yet and the user didn't skip video, attempt fallback check
                var newlySavedVideo = false
                if ("VIDEO" !in skippedTasks && BoxartManager.findLocalVideoFile(context, rom, sysTag) == null) {
                    withContext(Dispatchers.Main) { onProgress("Buscando vídeo de YouTube...") }
                    BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                        val vf = BoxartManager.fetchVideoForRom(
                            context = context,
                            rom = rom,
                            sysTag = sysTag,
                            fallbackRegion = state.scraperFallbackRegion,
                            provider = effectiveProvider,
                            forceRefresh = false,
                            onProgress = { step -> viewModelScope.launch(Dispatchers.Main) { onProgress(step) } }
                        )
                        if (vf != null && vf.exists()) {
                            newlySavedVideo = true
                        }
                    }
                }

                var msg = when (result) {
                    is BoxartScrapeResult.Downloaded -> {
                        if (newlySavedVideo || BoxartManager.findLocalVideoFile(context, rom, sysTag) != null) {
                            "¡Medios y vídeo descargados para ${rom.fileName}!"
                        } else {
                            "¡Medios descargados para ${rom.fileName}!"
                        }
                    }
                    is BoxartScrapeResult.AlreadyExists -> {
                        if (newlySavedVideo) {
                            "¡Vídeo de YouTube guardado correctamente!"
                        } else if (BoxartManager.findLocalVideoFile(context, rom, sysTag) != null) {
                            "Medios y vídeo ya guardados localmente"
                        } else {
                            "Medios ya guardados localmente"
                        }
                    }
                    is BoxartScrapeResult.NotFound -> {
                        if ("COVER" in skippedTasks) {
                            if (BoxartManager.findLocalVideoFile(context, rom, sysTag) != null) {
                                "¡Vídeo de YouTube guardado!"
                            } else {
                                "Búsqueda finalizada"
                            }
                        } else {
                            withContext(Dispatchers.Main) { onProgress("Buscando recomendación inteligente...") }
                            var rec: BoxartSearchResult? = null
                            val skippedRec = BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                rec = BoxartManager.findBestRecommendedBoxart(context, rom, sysTag, state.scraperFallbackRegion)
                            }
                            val foundRec = if (skippedRec) null else rec
                            if (foundRec != null) {
                                withContext(Dispatchers.Main) { onProgress("Descargando carátula recomendada...") }
                                val success = BoxartManager.downloadSpecificBoxartUrl(context, rom, sysTag, foundRec.imageUrl)
                                if (success) {
                                    // Also fetch non-skipped wheel, bezel, description and video if enabled
                                    if (state.scrapeIncludeWheels && "WHEEL" !in skippedTasks) {
                                        BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                            BoxartManager.fetchWheelForRom(context, rom, sysTag, state.scraperFallbackRegion)
                                        }
                                    }
                                    if (state.scrapeIncludeBezels && "BEZEL" !in skippedTasks) {
                                        BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                            BoxartManager.fetchBezelForRom(context, rom, sysTag, state.scraperFallbackRegion)
                                        }
                                    }
                                    if (state.scrapeIncludeDescriptions && "DESC" !in skippedTasks) {
                                        BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                            BoxartManager.fetchDescriptionForRom(context, rom, sysTag, state.scrapeLanguage)
                                        }
                                    }
                                    if ("VIDEO" !in skippedTasks) {
                                        BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                            BoxartManager.fetchVideoForRom(context, rom, sysTag, state.scraperFallbackRegion)
                                        }
                                    }
                                    "¡Medios asignados!: ${foundRec.title}"
                                } else {
                                    if (BoxartManager.findLocalVideoFile(context, rom, sysTag) != null) {
                                        "¡Vídeo de YouTube guardado!"
                                    } else {
                                        "No se encontraron medios en repositorios"
                                    }
                                }
                            } else {
                                // Still attempt non-skipped wheel/description/video if boxart wasn't found
                                if (state.scrapeIncludeWheels && "WHEEL" !in skippedTasks) {
                                    BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                        BoxartManager.fetchWheelForRom(context, rom, sysTag, state.scraperFallbackRegion)
                                    }
                                }
                                if (state.scrapeIncludeDescriptions && "DESC" !in skippedTasks) {
                                    BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                        BoxartManager.fetchDescriptionForRom(context, rom, sysTag, state.scrapeLanguage)
                                    }
                                }
                                if ("VIDEO" !in skippedTasks) {
                                    BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                        BoxartManager.fetchVideoForRom(context, rom, sysTag, state.scraperFallbackRegion)
                                    }
                                }
                                if (BoxartManager.findLocalVideoFile(context, rom, sysTag) != null) {
                                    "¡Vídeo de YouTube asignado para ${rom.fileName}!"
                                } else if (skippedTasks.isNotEmpty()) {
                                    "Búsqueda finalizada (algunos pasos fueron saltados)"
                                } else {
                                    "No se encontraron medios en repositorios"
                                }
                            }
                        }
                    }
                }
                BoxartManager.clearCoilCache(context)
                _uiState.update { it.copy(statusMessage = msg, boxartRefreshTick = it.boxartRefreshTick + 1) }
                withContext(Dispatchers.Main) {
                    onResult(msg)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) {
                    withContext(Dispatchers.Main) {
                        onResult("Búsqueda cancelada")
                    }
                    return@launch
                }
                TelemetryLogger.log("SCRAPE_ERROR", "Error scrapeando rom ${rom.fileName}: ${e.message}")
                val context = getApplication<Application>()
                BoxartManager.clearCoilCache(context)
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1, statusMessage = "Error en scraping: ${e.localizedMessage ?: "Error de red"}") }
                withContext(Dispatchers.Main) {
                    onResult("Error al scrapear medios")
                }
            }
        }
    }

    fun deleteBoxartForRom(rom: RomItem, sysTag: String, permanent: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            val localFile = BoxartManager.findLocalBoxartFile(context, rom, sysTag)
            if (localFile != null && localFile.exists()) {
                localFile.delete()
            }
            BoxartManager.clearCoilCache(context)
            if (permanent) {
                preferences.addIgnoredBoxartRom(rom.fileName)
            }
            val updatedIgnored = if (permanent) _uiState.value.ignoredBoxartRoms + rom.fileName else _uiState.value.ignoredBoxartRoms
            _uiState.update {
                it.copy(
                    ignoredBoxartRoms = updatedIgnored,
                    boxartRefreshTick = it.boxartRefreshTick + 1,
                    statusMessage = if (permanent) "Carátula borrada definitivamente para ${rom.fileName}" else "Carátula eliminada para ${rom.fileName}"
                )
            }
        }
    }

    fun deleteAllMediasForRom(rom: RomItem, sysTag: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            BoxartManager.deleteAllGameMedias(context, rom, sysTag)
            _uiState.update {
                it.copy(
                    boxartRefreshTick = it.boxartRefreshTick + 1,
                    statusMessage = "Todos los medios eliminados para ${rom.fileName}"
                )
            }
        }
    }

    fun deleteGameBezel(rom: RomItem, sysTag: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            BoxartManager.deleteGameBezel(context, rom, sysTag)
            val sysBezel = BoxartManager.findSystemBezelFile(context, sysTag, rom)
            _uiState.update {
                it.copy(
                    currentCustomBezelFile = sysBezel,
                    boxartRefreshTick = it.boxartRefreshTick + 1,
                    statusMessage = "Bezel del juego eliminado, aplicado bezel de sistema"
                )
            }
            _frameTick.value++
            TelemetryLogger.log("BEZEL", "✓ Bezel del juego eliminado para '${rom.fileName}', aplicado bezel de sistema")
        }
    }

    fun searchSimilarBoxarts(
        rom: RomItem,
        sysTag: String,
        customQuery: String? = null,
        provider: String? = null,
        onResult: (List<BoxartSearchResult>) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val effectiveProvider = provider ?: "AUTOMATIC"
            val results = BoxartManager.searchSimilarBoxarts(
                context = getApplication(),
                rom = rom,
                sysTag = sysTag,
                customQuery = customQuery,
                fallbackRegion = state.scraperFallbackRegion,
                provider = effectiveProvider
            )
            withContext(Dispatchers.Main) {
                onResult(results)
            }
        }
    }

    fun searchSimilarWheels(
        rom: RomItem,
        sysTag: String,
        customQuery: String?,
        provider: String? = null,
        onResult: (List<BoxartSearchResult>) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val effectiveProvider = provider ?: "AUTOMATIC"
            val results = BoxartManager.searchSimilarWheels(
                context = getApplication(),
                rom = rom,
                sysTag = sysTag,
                customQuery = customQuery,
                fallbackRegion = state.scraperFallbackRegion,
                provider = effectiveProvider
            )
            withContext(Dispatchers.Main) {
                onResult(results)
            }
        }
    }

    fun downloadSpecificBoxartUrl(rom: RomItem, sysTag: String, imageUrl: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.removeIgnoredBoxartRom(rom.fileName)
            val success = BoxartManager.downloadSpecificBoxartUrl(getApplication(), rom, sysTag, imageUrl)
            if (success) {
                val updatedIgnored = _uiState.value.ignoredBoxartRoms - rom.fileName
                _uiState.update { it.copy(ignoredBoxartRoms = updatedIgnored, boxartRefreshTick = it.boxartRefreshTick + 1) }
            }
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun downloadSpecificWheelUrl(rom: RomItem, sysTag: String, imageUrl: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = BoxartManager.downloadSpecificWheelUrl(getApplication(), rom, sysTag, imageUrl)
            if (success) {
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
            }
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun searchSimilarVideos(rom: RomItem, sysTag: String, customQuery: String?, onResult: (List<BoxartSearchResult>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val results = BoxartManager.searchSimilarVideos(
                context = getApplication(),
                rom = rom,
                sysTag = sysTag,
                customQuery = customQuery,
                fallbackRegion = state.scraperFallbackRegion
            )
            withContext(Dispatchers.Main) {
                onResult(results)
            }
        }
    }

    fun downloadSpecificVideoUrl(rom: RomItem, sysTag: String, videoUrl: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = BoxartManager.downloadSpecificVideoUrl(getApplication(), rom, sysTag, videoUrl)
            if (success) {
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
            }
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun searchSimilarDescriptions(rom: RomItem, sysTag: String, customQuery: String?, onResult: (List<BoxartSearchResult>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val results = BoxartManager.searchSimilarDescriptions(
                context = getApplication(),
                rom = rom,
                sysTag = sysTag,
                customQuery = customQuery,
                scrapeLanguage = state.scrapeLanguage
            )
            withContext(Dispatchers.Main) {
                onResult(results)
            }
        }
    }

    fun applySpecificDescription(rom: RomItem, sysTag: String, descriptionText: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val success = BoxartManager.applySpecificDescription(
                context = getApplication(),
                rom = rom,
                sysTag = sysTag,
                descriptionText = descriptionText,
                lang = state.scrapeLanguage
            )
            if (success) {
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
            }
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun searchSimilarBezels(rom: RomItem, sysTag: String, customQuery: String?, onResult: (List<BoxartSearchResult>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            val results = BoxartManager.searchSimilarBezels(
                context = getApplication(),
                rom = rom,
                sysTag = sysTag,
                customQuery = customQuery,
                fallbackRegion = state.scraperFallbackRegion
            )
            withContext(Dispatchers.Main) {
                onResult(results)
            }
        }
    }

    fun downloadSpecificBezelUrl(rom: RomItem, sysTag: String, imageUrl: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = BoxartManager.downloadSpecificBezelUrl(getApplication(), rom, sysTag, imageUrl)
            if (success) {
                _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }
            }
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun setControlsOpacity(opacity: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setControlsOpacity(opacity)
        }
        _uiState.update { it.copy(controlsOpacity = opacity) }
    }

    fun setLandscapeControlsOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.08f, 1.0f)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setLandscapeControlsOpacity(clamped)
        }
        _uiState.update { it.copy(landscapeControlsOpacity = clamped) }
    }

    fun setControlsScale(scale: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setControlsScale(scale)
        }
        _uiState.update { it.copy(controlsScale = scale) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setHapticEnabled(enabled)
        }
        _uiState.update { it.copy(hapticEnabled = enabled) }
    }

    fun setHapticIntensity(intensity: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setHapticIntensity(intensity)
        }
        _uiState.update { it.copy(hapticIntensity = intensity) }
    }

    private var scraperJob: Job? = null

    fun cancelScraping() {
        scraperJob?.cancel()
        scraperJob = null
        singleRomScrapeJob?.cancel()
        singleRomScrapeJob = null
        _uiState.update {
            it.copy(
                isScraping = false,
                statusMessage = "Scraper cancelado"
            )
        }
    }

    fun scrapeSelectedSystems(
        include32x: Boolean = true,
        includeGb: Boolean = true,
        includeGbc: Boolean = true,
        includeSnes: Boolean = true,
        includeMsu1: Boolean = true,
        includeSatellaview: Boolean = true,
        includeSufami: Boolean = true,
        includeMdMsu: Boolean = true,
        includeGenesis: Boolean = true,
        includeSg1000: Boolean = true,
        includeSms: Boolean = true,
        includeGg: Boolean = true,
        includeNes: Boolean = true,
        includeGba: Boolean = true,
        includePce: Boolean = true,
        includePceCd: Boolean = true,
        includeSgx: Boolean = true,
        includeNgp: Boolean = true,
        includeNgpc: Boolean = true,
        includeWs: Boolean = true,
        includeWsc: Boolean = true,
        includeAtari2600: Boolean = true,
        includeAtari5200: Boolean = true,
        includeAtari7800: Boolean = true,
        includeAtariLynx: Boolean = true,
        includeCps1: Boolean = true,
        includeCps2: Boolean = true,
        includeCps3: Boolean = true,
        includeSegacd: Boolean = true,
        includeN64: Boolean = true,
        includePsx: Boolean = true,
        includeSaturn: Boolean = true,
        includeDreamcast: Boolean = true,
        includeNds: Boolean = true,
        includeN3ds: Boolean = true,
        includeNeoGeo: Boolean = true,
        includeNeoGeoCd: Boolean = true,
        includeNaomi: Boolean = true,
        includeNaomi2: Boolean = true,
        includeAtomiswave: Boolean = true,
        includeGc: Boolean = true,
        includeGchd: Boolean = true,
        includeTriforce: Boolean = true,
        includeWii: Boolean = true,
        includePsp: Boolean = true
    ) {
        if (_uiState.value.isScraping) return
        scraperJob?.cancel()

        scraperJob = viewModelScope.launch(Dispatchers.IO) {
            val systemList = mutableListOf<Pair<String, List<RomItem>>>()
            val state = _uiState.value
            if (include32x && state.sega32xRomList.isNotEmpty()) systemList.add("Sega 32X" to state.sega32xRomList)
            if (includeGb && state.gbRomList.isNotEmpty()) systemList.add("Nintendo Game Boy" to state.gbRomList)
            if (includeGbc && state.gbcRomList.isNotEmpty()) systemList.add("Game Boy Color" to state.gbcRomList)
            if (includeSnes && state.snesRomList.isNotEmpty()) systemList.add("Super Nintendo" to state.snesRomList)
            if (includeMsu1 && state.snesMsu1RomList.isNotEmpty()) systemList.add("SNES MSU-1" to state.snesMsu1RomList)
            if (includeSatellaview && state.satellaviewRomList.isNotEmpty()) systemList.add("Nintendo Satellaview" to state.satellaviewRomList)
            if (includeSufami && state.sufamiRomList.isNotEmpty()) systemList.add("Sufami Turbo" to state.sufamiRomList)
            if (includeMdMsu && state.megadriveMsuRomList.isNotEmpty()) systemList.add("Mega Drive MSU" to state.megadriveMsuRomList)
            if (includeGenesis && state.segaGenesisRomList.isNotEmpty()) systemList.add("Sega Mega Drive" to state.segaGenesisRomList)
            if (includeSg1000 && state.segaSg1000RomList.isNotEmpty()) systemList.add("Sega SG-1000" to state.segaSg1000RomList)
            if (includeSms && state.segaMasterSystemRomList.isNotEmpty()) systemList.add("Sega Master System" to state.segaMasterSystemRomList)
            if (includeGg && state.segaGameGearRomList.isNotEmpty()) systemList.add("Sega Game Gear" to state.segaGameGearRomList)
            if (includeNes && state.nesRomList.isNotEmpty()) systemList.add("Nintendo NES" to state.nesRomList)
            if (includeGba && state.gbaRomList.isNotEmpty()) systemList.add("Game Boy Advance" to state.gbaRomList)
            if (includePce && state.pceRomList.isNotEmpty()) systemList.add("PC Engine / TG16" to state.pceRomList)
            if (includePceCd && state.pceCdRomList.isNotEmpty()) systemList.add("PC Engine CD" to state.pceCdRomList)
            if (includeSgx && state.sgxRomList.isNotEmpty()) systemList.add("PC Engine SuperGrafx" to state.sgxRomList)
            if (includeNgp && state.ngpRomList.isNotEmpty()) systemList.add("Neo Geo Pocket" to state.ngpRomList)
            if (includeNgpc && state.ngpcRomList.isNotEmpty()) systemList.add("Neo Geo Pocket Color" to state.ngpcRomList)
            if (includeWs && state.wsRomList.isNotEmpty()) systemList.add("WonderSwan" to state.wsRomList)
            if (includeWsc && state.wscRomList.isNotEmpty()) systemList.add("WonderSwan Color" to state.wscRomList)
            if (includeAtari2600 && state.atari2600RomList.isNotEmpty()) systemList.add("Atari 2600" to state.atari2600RomList)
            if (includeAtari5200 && state.atari5200RomList.isNotEmpty()) systemList.add("Atari 5200" to state.atari5200RomList)
            if (includeAtari7800 && state.atari7800RomList.isNotEmpty()) systemList.add("Atari 7800" to state.atari7800RomList)
            if (includeAtariLynx && state.atariLynxRomList.isNotEmpty()) systemList.add("Atari Lynx" to state.atariLynxRomList)
            if (includeCps1 && state.cps1RomList.isNotEmpty()) systemList.add("Capcom CPS1" to state.cps1RomList)
            if (includeCps2 && state.cps2RomList.isNotEmpty()) systemList.add("Capcom CPS2" to state.cps2RomList)
            if (includeCps3 && state.cps3RomList.isNotEmpty()) systemList.add("Capcom CPS3" to state.cps3RomList)
            if (includeSegacd && state.segacdRomList.isNotEmpty()) systemList.add("Sega CD" to state.segacdRomList)
            if (includeN64 && state.n64RomList.isNotEmpty()) systemList.add("Nintendo 64" to state.n64RomList)
            if (includePsx && state.psxRomList.isNotEmpty()) systemList.add("Sony PlayStation" to state.psxRomList)
            if (includeSaturn && state.saturnRomList.isNotEmpty()) systemList.add("Sega Saturn" to state.saturnRomList)
            if (includeDreamcast && state.dreamcastRomList.isNotEmpty()) systemList.add("Sega Dreamcast" to state.dreamcastRomList)
            if (includeNds && state.ndsRomList.isNotEmpty()) systemList.add("Nintendo DS" to state.ndsRomList)
            if (includeN3ds && state.n3dsRomList.isNotEmpty()) systemList.add("Nintendo 3DS" to state.n3dsRomList)
            if (includeNeoGeo && state.neoGeoRomList.isNotEmpty()) systemList.add("SNK - Neo Geo" to state.neoGeoRomList)
            if (includeNeoGeoCd && state.neoGeoCdRomList.isNotEmpty()) systemList.add("SNK - Neo Geo CD" to state.neoGeoCdRomList)
            if (includeNaomi && state.naomiRomList.isNotEmpty()) systemList.add("Sega NAOMI" to state.naomiRomList)
            if (includeNaomi2 && state.naomi2RomList.isNotEmpty()) systemList.add("Sega NAOMI 2" to state.naomi2RomList)
            if (includeAtomiswave && state.atomiswaveRomList.isNotEmpty()) systemList.add("Sammy Atomiswave" to state.atomiswaveRomList)
            if (includeGc && state.gcRomList.isNotEmpty()) systemList.add("Nintendo GameCube" to state.gcRomList)
            if (includeGchd && state.gchdRomList.isNotEmpty()) systemList.add("Nintendo GameCube HD" to state.gchdRomList)
            if (includeTriforce && state.triforceRomList.isNotEmpty()) systemList.add("Sega Triforce" to state.triforceRomList)
            if (includeWii && state.wiiRomList.isNotEmpty()) systemList.add("Nintendo Wii" to state.wiiRomList)
            if (includePsp && state.pspRomList.isNotEmpty()) systemList.add("Sony PSP" to state.pspRomList)

            val totalItems = systemList.sumOf { it.second.size }
            if (totalItems == 0) {
                _uiState.update { it.copy(statusMessage = "No hay ROMs en los sistemas seleccionados") }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isScraping = true,
                    scrapingTotalItems = totalItems,
                    scrapingProcessedItems = 0,
                    scrapingProgress = 0f,
                    scrapingCurrentSystem = "Iniciando...",
                    scrapingCurrentItem = "",
                    scrapingItemStatus = "Iniciando búsqueda...",
                    scrapingIsDownloading = false,
                    scrapingFoundCount = 0,
                    scrapingNotFoundCount = 0,
                    scrapingAlreadyCachedCount = 0,
                    scrapingCurrentFoundName = "",
                    statusMessage = "Iniciando descarga de carátulas para $totalItems juegos..."
                )
            }
            TelemetryLogger.log("SCRAPER", "=== INICIANDO SCRAPER DE CARÁTULAS PARA $totalItems JUEGOS ===")

            var processed = 0
            val context = getApplication<Application>()
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val wakeLock = try {
                powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RetroArch::ScraperWakeLock")?.apply {
                    setReferenceCounted(false)
                    acquire(45 * 60 * 1000L) // 45 min safety timeout
                }
            } catch (e: Exception) {
                TelemetryLogger.log("SCRAPER", "Aviso WakeLock: ${e.message}")
                null
            }

            val semaphore = Semaphore(3)
            val mutex = Mutex()
            val jobs = mutableListOf<Job>()

            try {
                for ((sysName, romList) in systemList) {
                if (!isActive) break
                for (rom in romList) {
                    if (!isActive) break
                    val job = launch(Dispatchers.IO) {
                        semaphore.withPermit {
                            if (!isActive) return@withPermit
                            val cleanTitle = BoxartManager.cleanTitle(rom.fileName, true)

                            mutex.withLock {
                                _uiState.update {
                                    it.copy(
                                        scrapingCurrentSystem = sysName,
                                        scrapingCurrentItem = cleanTitle,
                                        scrapingItemStatus = "Buscando...",
                                        scrapingIsDownloading = false,
                                        statusMessage = "Scrapeando $sysName: $cleanTitle"
                                    )
                                }
                            }

                            val itemIndex = processed + 1
                            TelemetryLogger.log("SCRAPER", "▶️ [$itemIndex/$totalItems] Iniciando '$cleanTitle' ($sysName) [Prov: AUTOMATIC]")

                            val result = kotlinx.coroutines.withTimeoutOrNull(45_000L) {
                                BoxartManager.fetchBoxartDetailed(
                                    context = context,
                                    rom = rom,
                                    sysName = sysName,
                                    fallbackRegion = state.scraperFallbackRegion,
                                    includeBoxarts = state.scrapeIncludeBoxarts && !state.disableMediaLoading,
                                    includeWheels = state.scrapeIncludeWheels && !state.disableMediaLoading,
                                    includeVideos = state.scrapeIncludeVideos && !state.disableMediaLoading,
                                    includeDescriptions = state.scrapeIncludeDescriptions && !state.disableMediaLoading,
                                    includeBezels = state.scrapeIncludeBezels,
                                    scrapeLanguage = state.scrapeLanguage,
                                    provider = "AUTOMATIC",
                                    scrapeOnlyMissingMedia = state.scrapeOnlyMissingMedia,
                                    skipStepSignal = _skipScrapeStepSignal,
                                    onProgress = { statusText, isDownloading ->
                                        _uiState.update { ui ->
                                            if (ui.scrapingCurrentItem == cleanTitle) {
                                                ui.copy(
                                                    scrapingItemStatus = statusText,
                                                    scrapingIsDownloading = isDownloading
                                                )
                                            } else ui
                                        }
                                    }
                                )
                            } ?: run {
                                TelemetryLogger.log("SCRAPER_DIAG", "⏱️ [TIMEOUT] '${rom.fileName}' ($sysName) superó 45s de espera. Se salta para evitar que el scraper se trabe.")
                                BoxartScrapeResult.NotFound(rom = rom, attemptedUrls = emptyList(), reason = "Tiempo límite excedido (45s)")
                            }

                            var finalResult = result
                            val stillMissingBoxart = state.scrapeIncludeBoxarts && !state.disableMediaLoading && !BoxartManager.hasLocalBoxart(context, rom, sysName)
                            if ((finalResult is BoxartScrapeResult.NotFound || stillMissingBoxart) && state.autoAcceptRecommendedBoxart) {
                                _uiState.update { ui ->
                                    if (ui.scrapingCurrentItem == cleanTitle) {
                                        ui.copy(scrapingItemStatus = "Buscando recomendada en Libretro...")
                                    } else ui
                                }
                                var rec: BoxartSearchResult? = null
                                val skippedRec = BoxartManager.runSkippableScrapeStep(_skipScrapeStepSignal) {
                                    rec = kotlinx.coroutines.withTimeoutOrNull(20_000L) {
                                        BoxartManager.findBestRecommendedBoxart(context, rom, sysName, state.scraperFallbackRegion)
                                    }
                                }
                                val matchedRec = if (skippedRec) null else rec
                                if (matchedRec != null) {
                                    val downloaded = BoxartManager.downloadSpecificBoxartUrl(context, rom, sysName, matchedRec.imageUrl)
                                    if (downloaded) {
                                        val localFile = BoxartManager.getLocalBoxartFile(context, rom, sysName)
                                        finalResult = BoxartScrapeResult.Downloaded(localFile, matchedRec.title, matchedRec.imageUrl)
                                        TelemetryLogger.log("BOXART_AUTO_REC", "✓ '${rom.fileName}' -> Auto-aceptada recomendada '${matchedRec.title}'")
                                    }
                                }
                            }

                            TelemetryLogger.log("SCRAPER", "⏹️ [$itemIndex/$totalItems] Fin '$cleanTitle' ($sysName) -> ${finalResult.javaClass.simpleName}")

                            mutex.withLock {
                                processed++
                                val progress = (processed.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
                                _uiState.update { ui ->
                                    when (finalResult) {
                                        is BoxartScrapeResult.AlreadyExists -> ui.copy(
                                            scrapingProcessedItems = processed,
                                            scrapingProgress = progress,
                                            scrapingAlreadyCachedCount = ui.scrapingAlreadyCachedCount + 1,
                                            scrapingItemStatus = "En caché local"
                                        )
                                        is BoxartScrapeResult.Downloaded -> ui.copy(
                                            scrapingProcessedItems = processed,
                                            scrapingProgress = progress,
                                            scrapingFoundCount = ui.scrapingFoundCount + 1,
                                            scrapingCurrentFoundName = finalResult.matchedName,
                                            scrapingItemStatus = "¡Asignada! (${finalResult.matchedName})"
                                        )
                                        is BoxartScrapeResult.NotFound -> ui.copy(
                                            scrapingProcessedItems = processed,
                                            scrapingProgress = progress,
                                            scrapingNotFoundCount = ui.scrapingNotFoundCount + 1,
                                            scrapingItemStatus = "Sin coincidencia No-Intro"
                                        )
                                    }
                                }
                            }
                        }
                    }
                    jobs.add(job)
                }
            }
            jobs.joinAll()
            _uiState.update { it.copy(boxartRefreshTick = it.boxartRefreshTick + 1) }

            // Build system-by-system scrape summary report
            val summaryList = mutableListOf<SystemScrapeSummary>()
            for ((sysName, romList) in systemList) {
                var completedCount = 0
                val missingGames = mutableListOf<MissingGameInfo>()
                for (rom in romList) {
                    val missingItems = mutableListOf<String>()
                    if (state.scrapeIncludeBoxarts && !BoxartManager.hasLocalBoxart(context, rom, sysName)) {
                        missingItems.add("Carátula")
                    }
                    if (state.scrapeIncludeWheels && BoxartManager.findLocalWheelFile(context, rom, sysName) == null) {
                        missingItems.add("Wheel / Marquee")
                    }
                    if (state.scrapeIncludeVideos && BoxartManager.findLocalVideoFile(context, rom, sysName) == null) {
                        missingItems.add("Vídeo")
                    }
                    if (state.scrapeIncludeDescriptions && BoxartManager.getDescription(context, rom, sysName, state.scrapeLanguage) == null) {
                        missingItems.add("Descripción")
                    }
                    if (state.scrapeIncludeBezels && BoxartManager.findLocalBezelFile(context, rom, sysName) == null) {
                        missingItems.add("Bezel (Marco)")
                    }

                    if (missingItems.isEmpty()) {
                        completedCount++
                    } else {
                        missingGames.add(MissingGameInfo(BoxartManager.cleanTitle(rom.fileName, true), missingItems))
                    }
                }
                summaryList.add(SystemScrapeSummary(sysName, romList.size, completedCount, missingGames))
            }

            val finalState = _uiState.value
            val summaryLog = buildString {
                appendLine("==================================================")
                appendLine("📊 RESUMEN COMPLETO DEL SCRAPEADOR DE CARÁTULAS")
                appendLine("Total juegos procesados: ${finalState.scrapingProcessedItems} / $totalItems")
                appendLine("  🟢 Descargadas exitosamente: ${finalState.scrapingFoundCount}")
                appendLine("  ⚪ Ya estaban en caché local: ${finalState.scrapingAlreadyCachedCount}")
                appendLine("  🔴 No encontradas (sin coincidencia): ${finalState.scrapingNotFoundCount}")
                if (finalState.scrapingNotFoundCount > 0) {
                    appendLine("--------------------------------------------------")
                    appendLine("🔍 INSTRUCCIONES PARA RESOLVER JUEGOS SIN CARÁTULA:")
                    appendLine("1. Revisa las entradas [BOXART_NOT_FOUND] más arriba en este log de telemetría.")
                    appendLine("2. Renombra el archivo ROM para incluir la región No-Intro. Ejemplo: 'Super Mario Land (USA, Europe).gb'")
                    appendLine("3. Puedes revisar los nombres exactos del repositorio en https://github.com/libretro/libretro-thumbnails")
                }
                appendLine("==================================================")
            }
            TelemetryLogger.log("SCRAPER_SUMMARY", summaryLog)

            _uiState.update {
                it.copy(
                    isScraping = false,
                    scrapingProgress = 1f,
                    scrapingProcessedItems = processed,
                    boxartRefreshTick = it.boxartRefreshTick + 1,
                    scraperSummaryList = summaryList,
                    showScraperSummaryDialog = true,
                    statusMessage = "✓ Scraper completado: ${it.scrapingFoundCount} descargadas/completadas"
                )
            }
            } finally {
                try {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                } catch (_: Exception) {}
            }
        }
    }

    fun dismissCoreRequiredDialog() {
        _uiState.update { it.copy(showCoreRequiredDialog = false) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun getSkipBiosValueForTag(sysTag: String): Boolean {
        val map = _uiState.value.skipBiosBySystem
        if (map.containsKey(sysTag)) return map[sysTag] == true
        if (map.containsKey(sysTag.lowercase())) return map[sysTag.lowercase()] == true
        if (map.containsKey(sysTag.uppercase())) return map[sysTag.uppercase()] == true
        val norm = sysTag.uppercase()
        when {
            norm in listOf("PSX", "PS1", "PLAYSTATION", "SONY_PLAYSTATION") -> {
                for (k in listOf("PSX", "psx", "PS1", "ps1", "PlayStation", "playstation")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("GB", "GAMEBOY", "GAME_BOY") -> {
                for (k in listOf("GB", "gb", "Game Boy", "gameboy", "game_boy")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("GBC", "GAMEBOYCOLOR", "GAME_BOY_COLOR") -> {
                for (k in listOf("GBC", "gbc", "Game Boy Color", "gameboycolor")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("GBA", "GAMEBOYADVANCE", "GAME_BOY_ADVANCE") -> {
                for (k in listOf("GBA", "gba", "Game Boy Advance", "gameboyadvance")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS") -> {
                for (k in listOf("NDS", "nds", "Nintendo DS", "nintendo ds", "nintendods", "ds", "DS")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO-GEO-CD", "NGCD", "NEOCDZ", "SNK NEO GEO CD") -> {
                for (k in listOf("NEOGEOCD", "neogeocd", "NEOCD", "neocd", "NEO_GEO_CD", "neo_geo_cd", "NGCD", "ngcd", "NEOCDZ", "neocdz")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("NEOGEO", "NEO_GEO", "NEO-GEO", "AES", "MVS", "SNK NEO GEO") -> {
                for (k in listOf("NEOGEO", "neogeo", "NEO_GEO", "neo_geo", "NEO-GEO", "neo-geo", "AES", "aes", "MVS", "mvs")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("SEGACD", "MEGA_CD", "MEGACD", "SCD", "SEGA_CD") -> {
                for (k in listOf("SEGACD", "segacd", "MEGA_CD", "mega_cd", "MEGACD", "megacd", "SCD", "scd", "SEGA_CD", "sega_cd")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("SATURN", "SEGA_SATURN") -> {
                for (k in listOf("SATURN", "saturn", "SEGA_SATURN", "sega_saturn")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("DREAMCAST", "DC", "SEGA_DREAMCAST") -> {
                for (k in listOf("DREAMCAST", "dreamcast", "DC", "dc", "SEGA_DREAMCAST", "sega_dreamcast")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("NAOMI", "SEGA_NAOMI", "SEGANAOMI") -> {
                for (k in listOf("NAOMI", "naomi", "SEGA_NAOMI", "sega_naomi", "SEGANAOMI", "seganaomi")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE") -> {
                for (k in listOf("ATOMISWAVE", "atomiswave", "AWAVE", "awave", "SAMMY_ATOMISWAVE", "sammy_atomiswave")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE") -> {
                for (k in listOf("TRIFORCE", "triforce", "SEGA_TRIFORCE", "sega_triforce", "SEGA-TRIFORCE", "sega-triforce", "Sega Triforce")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE") -> {
                for (k in listOf("GC", "gc", "GAMECUBE", "gamecube", "NGC", "ngc")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD") -> {
                for (k in listOf("GCHD", "gchd", "GAMECUBE_HD", "gamecube_hd", "GAMECUBEHD", "gamecubehd")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
            norm in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATION_PORTABLE", "PLAYSTATIONPORTABLE", "PPSSPP") -> {
                for (k in listOf("PSP", "psp", "SONY_PSP", "sony_psp", "SONY PSP", "Sony PSP", "PlayStation Portable", "ppsspp", "PPSSPP")) {
                    if (map.containsKey(k)) return map[k] == true
                }
            }
        }
        return false
    }

    fun setSkipBiosForSystem(sysTag: String, skip: Boolean) {
        if (skip) {
            BiosIntroPlaybackManager.stopIntro()
        }
        nativeLibretro.nativeSetSkipBios(skip)
        val effTag = sysTag.ifBlank { _uiState.value.systemTag }.ifBlank { "PSX" }
        viewModelScope.launch(Dispatchers.IO) {
            val newMap = _uiState.value.skipBiosBySystem.toMutableMap()
            val tagsToAdd = mutableSetOf(effTag, effTag.lowercase(), effTag.uppercase())
            when (effTag.uppercase()) {
                "GB", "GAMEBOY", "GAME_BOY" -> tagsToAdd.addAll(listOf("GB", "gb", "Game Boy", "gameboy", "game_boy"))
                "GBC", "GAMEBOYCOLOR", "GAME_BOY_COLOR" -> tagsToAdd.addAll(listOf("GBC", "gbc", "Game Boy Color", "gameboycolor"))
                "GBA", "GAMEBOYADVANCE", "GAME_BOY_ADVANCE" -> tagsToAdd.addAll(listOf("GBA", "gba", "Game Boy Advance", "gameboyadvance"))
                "PSX", "PS1", "PLAYSTATION", "SONY_PLAYSTATION" -> tagsToAdd.addAll(listOf("PSX", "psx", "PS1", "ps1", "PlayStation", "playstation"))
                "NES", "FAMICOM" -> tagsToAdd.addAll(listOf("NES", "nes", "Famicom", "famicom"))
                "SNES", "SFC", "SNES_MSU1", "MSU1" -> tagsToAdd.addAll(listOf("SNES", "snes", "sfc", "SNES_MSU1", "snes_msu1", "MSU1", "msu1"))
                "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> tagsToAdd.addAll(listOf("NDS", "nds", "Nintendo DS", "nintendo ds", "nintendods", "ds", "DS"))
                "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO-GEO-CD", "NGCD", "NEOCDZ", "SNK NEO GEO CD" ->
                    tagsToAdd.addAll(listOf("NEOGEOCD", "neogeocd", "NEOCD", "neocd", "NEO_GEO_CD", "neo_geo_cd", "NGCD", "ngcd", "NEOCDZ", "neocdz"))
                "NEOGEO", "NEO_GEO", "NEO-GEO", "AES", "MVS", "SNK NEO GEO" ->
                    tagsToAdd.addAll(listOf("NEOGEO", "neogeo", "NEO_GEO", "neo_geo", "NEO-GEO", "neo-geo", "AES", "aes", "MVS", "mvs"))
                "SEGACD", "MEGA_CD", "MEGACD", "SCD", "SEGA_CD" ->
                    tagsToAdd.addAll(listOf("SEGACD", "segacd", "MEGA_CD", "mega_cd", "MEGACD", "megacd", "SCD", "scd", "SEGA_CD", "sega_cd"))
                "SATURN", "SEGA_SATURN" ->
                    tagsToAdd.addAll(listOf("SATURN", "saturn", "SEGA_SATURN", "sega_saturn"))
                "DREAMCAST", "DC", "SEGA_DREAMCAST" ->
                    tagsToAdd.addAll(listOf("DREAMCAST", "dreamcast", "DC", "dc", "SEGA_DREAMCAST", "sega_dreamcast"))
                "NAOMI", "SEGA_NAOMI", "SEGANAOMI" ->
                    tagsToAdd.addAll(listOf("NAOMI", "naomi", "SEGA_NAOMI", "sega_naomi", "SEGANAOMI", "seganaomi"))
                "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" ->
                    tagsToAdd.addAll(listOf("ATOMISWAVE", "atomiswave", "AWAVE", "awave", "SAMMY_ATOMISWAVE", "sammy_atomiswave"))
                "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" ->
                    tagsToAdd.addAll(listOf("TRIFORCE", "triforce", "SEGA_TRIFORCE", "sega_triforce", "SEGA-TRIFORCE", "sega-triforce", "Sega Triforce"))
                "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" ->
                    tagsToAdd.addAll(listOf("GC", "gc", "GAMECUBE", "gamecube", "NGC", "ngc"))
                "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" ->
                    tagsToAdd.addAll(listOf("GCHD", "gchd", "GAMECUBE_HD", "gamecube_hd", "GAMECUBEHD", "gamecubehd"))
                "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATION_PORTABLE", "PLAYSTATIONPORTABLE", "PPSSPP" ->
                    tagsToAdd.addAll(listOf("PSP", "psp", "SONY_PSP", "sony_psp", "SONY PSP", "Sony PSP", "PlayStation Portable", "ppsspp", "PPSSPP"))
                "SATELLAVIEW", "BSX", "BS-X" ->
                    tagsToAdd.addAll(listOf("SATELLAVIEW", "satellaview", "BSX", "bsx", "BS-X", "bs-x"))
                "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" ->
                    tagsToAdd.addAll(listOf("SUFAMI", "sufami", "SUFAMITURBO", "sufamiturbo", "SUFAMI_TURBO", "sufami_turbo"))
                "PCECD", "PCENGINECD", "PCE-CD", "TGCD", "TG-CD" ->
                    tagsToAdd.addAll(listOf("PCECD", "pcecd", "PCENGINECD", "pcenginecd", "PCE-CD", "pce-cd", "TGCD", "tgcd"))
            }
            tagsToAdd.forEach { t -> newMap[t] = skip }
            _uiState.update { it.copy(skipBiosBySystem = newMap) }
            BiosManager.applySkipBiosFileRename(getApplication(), effTag, skip)
            val json = org.json.JSONObject()
            newMap.forEach { (k, v) -> json.put(k, v) }
            preferences.setSkipBiosJson(json.toString())
        }
        TelemetryLogger.log("SYSTEM", "Skip BIOS Intros ($effTag): $skip")
        _uiState.update {
            it.copy(
                statusMessage = if (skip) "⚡ FastBoot Activado ($effTag) - Skip BIOS" else "🎬 Modo BIOS Oficial ($effTag) - Animación Activa"
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopEmulation()
        GamepadManager.reset()
    }

    private data class CoreSystemSpec(
        val prefFile: String?,
        val keywords: List<String>,
        val coreOptionId: String,
        val statusLabel: String
    )

    private fun findBestCoreForKeywords(
        prefFile: String?,
        available: List<LocalCoreItem>,
        keywords: List<String>
    ): LocalCoreItem? {
        if (!prefFile.isNullOrBlank()) {
            val prefNorm = prefFile.removePrefix("lib").lowercase()
            val exact = available.firstOrNull {
                it.fileName.removePrefix("lib").lowercase() == prefNorm
            }
            if (exact != null) return exact
            val matchPref = available.firstOrNull {
                val itemNorm = it.fileName.removePrefix("lib").lowercase()
                itemNorm.contains(prefNorm) || prefNorm.contains(itemNorm)
            }
            if (matchPref != null) return matchPref
        }
        for (kw in keywords) {
            val kwLower = kw.lowercase()
            val match = available.firstOrNull {
                it.fileName.lowercase().contains(kwLower) || it.displayName.lowercase().contains(kwLower)
            }
            if (match != null) return match
        }
        return null
    }

    private suspend fun savePreferredCoreForSystem(
        coreFile: String,
        sysTag: String
    ) {
        when (sysTag) {
            "NES" -> preferences.setPreferredNesCoreFile(coreFile)
            "GBA" -> preferences.setPreferredGbaCoreFile(coreFile)
            "32X" -> preferences.setPreferred32xCoreFile(coreFile)
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD" -> preferences.setPreferredMegadriveMsuCoreFile(coreFile)
            "MD" -> preferences.setPreferredGenesisCoreFile(coreFile)
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD" -> preferences.setPreferredSegaCdCoreFile(coreFile)
            "SG1000", "SEGA_SG1000", "SEGA-SG1000" -> preferences.setPreferredSg1000CoreFile(coreFile)
            "SMS" -> preferences.setPreferredMasterSystemCoreFile(coreFile)
            "GG" -> preferences.setPreferredGameGearCoreFile(coreFile)
            "SNES_MSU1", "MSU1" -> preferences.setPreferredSnesMsu1CoreFile(coreFile)
            "SATELLAVIEW", "BSX", "BS-X" -> preferences.setPreferredSatellaviewCoreFile(coreFile)
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> preferences.setPreferredSufamiCoreFile(coreFile)
            "SNES" -> preferences.setPreferredSnesCoreFile(coreFile)
            "GBC" -> preferences.setPreferredGbcCoreFile(coreFile)
            "PCECD", "PCENGINECD", "PCE-CD", "TGCD", "TG-CD" -> preferences.setPreferredPceCdCoreFile(coreFile)
            "PCE" -> preferences.setPreferredPceCoreFile(coreFile)
            "SGX" -> preferences.setPreferredSgxCoreFile(coreFile)
            "NGP" -> preferences.setPreferredNgpCoreFile(coreFile)
            "NGPC" -> preferences.setPreferredNgpcCoreFile(coreFile)
            "WS" -> preferences.setPreferredWsCoreFile(coreFile)
            "WSC" -> preferences.setPreferredWscCoreFile(coreFile)
            "ATARI2600" -> preferences.setPreferredAtari2600CoreFile(coreFile)
            "ATARI5200" -> preferences.setPreferredAtari5200CoreFile(coreFile)
            "ATARI7800" -> preferences.setPreferredAtari7800CoreFile(coreFile)
            "LYNX" -> preferences.setPreferredAtariLynxCoreFile(coreFile)
            "CPS1", "CPS2", "CPS3" -> { /* fbneo is standard */ }
            "NEOGEO", "NEO_GEO", "NG" -> preferences.setPreferredNeoGeoCoreFile(coreFile)
            "NEOGEOCD", "NEO_GEO_CD", "NEOCD" -> preferences.setPreferredNeoGeoCdCoreFile(coreFile)
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> preferences.setPreferredNaomiCoreFile(coreFile)
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> preferences.setPreferredNaomi2CoreFile(coreFile)
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" -> preferences.setPreferredAtomiswaveCoreFile(coreFile)
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> preferences.setPreferredGcCoreFile(coreFile)
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> preferences.setPreferredGchdCoreFile(coreFile)
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> preferences.setPreferredTriforceCoreFile(coreFile)
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> preferences.setPreferredWiiCoreFile(coreFile)
            "N64", "NINTENDO64", "NINTENDO_64" -> preferences.setPreferredN64CoreFile(coreFile)
            "PSX", "PLAYSTATION", "PS1" -> preferences.setPreferredPsxCoreFile(coreFile)
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST" -> preferences.setPreferredDreamcastCoreFile(coreFile)
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> preferences.setPreferredSaturnCoreFile(coreFile)
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> preferences.setPreferredNdsCoreFile(coreFile)
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "CITRA" -> preferences.setPreferredN3dsCoreFile(coreFile)
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP" -> preferences.setPreferredPspCoreFile(coreFile)
            else -> preferences.setPreferredGbCoreFile(coreFile)
        }
    }

    private suspend fun setupCoreForSystem(
        prefSettings: AppSettings,
        available: List<LocalCoreItem>,
        sysTag: String
    ): CoreInfo {
        val spec = when (sysTag) {
            "NES" -> CoreSystemSpec(prefSettings.preferredNesCoreFile, listOf("fceumm", "nestopia", "quicknes", "nes"), "fceumm", "NES (FCEUmm)")
            "GBA" -> CoreSystemSpec(prefSettings.preferredGbaCoreFile, listOf("mgba", "gpsp", "vba", "gba"), "mgba", "GBA (mGBA)")
            "32X" -> CoreSystemSpec(prefSettings.preferred32xCoreFile, listOf("picodrive", "32x"), "picodrive", "Sega 32X (PicoDrive)")
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD" -> CoreSystemSpec(prefSettings.preferredMegadriveMsuCoreFile ?: "genesis_plus_gx_libretro_android.so", listOf("genesis_plus_gx", "picodrive", "genesis", "megadrive"), "genesis_plus_gx", "Mega Drive MSU (Genesis Plus GX)")
            "MD" -> CoreSystemSpec(prefSettings.preferredGenesisCoreFile, listOf("genesis_plus_gx", "picodrive", "blastem", "genesis", "megadrive"), "genesis_plus_gx", "Genesis (Genesis Plus GX)")
            "SG1000", "SEGA_SG1000", "SEGA-SG1000" -> CoreSystemSpec(prefSettings.preferredSg1000CoreFile, listOf("gearsystem", "genesis_plus_gx", "picodrive", "sg1000"), "gearsystem", "Sega SG-1000 (Gearsystem)")
            "SMS" -> CoreSystemSpec(prefSettings.preferredMasterSystemCoreFile, listOf("genesis_plus_gx", "gearsystem", "sms"), "genesis_plus_gx", "Master System")
            "GG" -> CoreSystemSpec(prefSettings.preferredGameGearCoreFile, listOf("genesis_plus_gx", "gearsystem", "gg"), "genesis_plus_gx", "Game Gear")
            "SNES_MSU1", "MSU1" -> {
                val pref = prefSettings.preferredSnesMsu1CoreFile ?: "snes9x_libretro_android.so"
                val defaultId = if (pref.contains("bsnes")) "bsnes" else "snes9x"
                val label = if (pref.contains("bsnes")) "SNES MSU-1 (bsnes)" else "SNES MSU-1 (Snes9x)"
                val kw = if (pref.contains("bsnes")) listOf("bsnes", "snes9x", "snes") else listOf("snes9x", "bsnes", "snes")
                CoreSystemSpec(pref, kw, defaultId, label)
            }
            "SATELLAVIEW", "BSX", "BS-X" -> CoreSystemSpec(
                prefSettings.preferredSatellaviewCoreFile ?: "snes9x_libretro_android.so",
                listOf("snes9x", "snes9x2010", "bsnes", "snes"),
                "snes9x",
                "Nintendo Satellaview (Snes9x)"
            )
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> CoreSystemSpec(
                prefSettings.preferredSufamiCoreFile ?: "snes9x_libretro_android.so",
                listOf("snes9x", "snes9x2010", "bsnes", "snes"),
                "snes9x",
                "Sufami Turbo (Snes9x)"
            )
            "SNES" -> {
                val kw = listOf("snes9x2010", "snes9x2005", "snes9x2002", "snes9x", "snes", "bsnes")
                CoreSystemSpec(prefSettings.preferredSnesCoreFile, kw, "snes9x2010", "SNES (Snes9x 2010)")
            }
            "GBC" -> CoreSystemSpec(prefSettings.preferredGbcCoreFile ?: prefSettings.preferredGbCoreFile, listOf("gambatte", "sameboy", "gearboy", "mgba", "gbc"), "gambatte", "GBC (Gambatte)")
            "PCECD", "PCENGINECD", "PCE-CD", "TGCD", "TG-CD" -> CoreSystemSpec(
                prefSettings.preferredPceCdCoreFile ?: "mednafen_pce_fast_libretro_android.so",
                listOf("mednafen_pce_fast", "beetle_pce_fast", "pce_fast", "mednafen_pce", "mednafen_supergrafx", "pce"),
                "mednafen_pce_fast",
                "PC Engine CD (Beetle PCE Fast)"
            )
            "PCE" -> CoreSystemSpec(prefSettings.preferredPceCoreFile, listOf("mednafen_pce_fast", "beetle_pce_fast", "pce_fast", "mednafen_pce", "beetle_pce", "pce"), "mednafen_pce_fast", "PC Engine (Mednafen PCE Fast)")
            "SGX" -> CoreSystemSpec(prefSettings.preferredSgxCoreFile, listOf("mednafen_supergrafx", "beetle_supergrafx", "supergrafx", "mednafen_pce_fast", "beetle_pce_fast", "sgx", "pce"), "mednafen_supergrafx", "SuperGrafx (Mednafen SGX)")
            "NGP" -> CoreSystemSpec(prefSettings.preferredNgpCoreFile, listOf("mednafen_ngp", "beetle_ngp", "neopop", "ngp"), "mednafen_ngp", "Neo Geo Pocket (Mednafen NGP)")
            "NGPC" -> CoreSystemSpec(prefSettings.preferredNgpcCoreFile, listOf("mednafen_ngp", "beetle_ngp", "neopop", "ngpc", "ngp"), "mednafen_ngp", "Neo Geo Pocket Color (Mednafen NGP)")
            "WS" -> CoreSystemSpec(prefSettings.preferredWsCoreFile, listOf("mednafen_wswan", "beetle_wswan", "wswan", "wonderswan", "cygne"), "mednafen_wswan", "WonderSwan (Mednafen Swan)")
            "WSC" -> CoreSystemSpec(prefSettings.preferredWscCoreFile, listOf("mednafen_wswan", "beetle_wswan", "wswan", "wonderswan", "cygne"), "mednafen_wswan", "WonderSwan Color (Mednafen Swan)")
            "ATARI2600" -> CoreSystemSpec(prefSettings.preferredAtari2600CoreFile, listOf("stella2014", "stella", "atari2600", "a2600", "2600"), "stella2014", "Atari 2600 (Stella 2014)")
            "ATARI5200" -> CoreSystemSpec(prefSettings.preferredAtari5200CoreFile, listOf("a5200", "atari800", "5200", "atari5200"), "a5200", "Atari 5200 (a5200)")
            "ATARI7800" -> CoreSystemSpec(prefSettings.preferredAtari7800CoreFile, listOf("prosystem", "7800", "atari7800"), "prosystem", "Atari 7800 (ProSystem)")
            "LYNX" -> CoreSystemSpec(prefSettings.preferredAtariLynxCoreFile, listOf("handy", "mednafen_lynx", "beetle_lynx", "lynx"), "handy", "Atari Lynx (Handy)")
            "CPS1" -> CoreSystemSpec("fbneo_libretro_android.so", listOf("fbneo", "fbalpha"), "fbneo", "Capcom CPS1 (FinalBurn Neo)")
            "CPS2" -> CoreSystemSpec("fbneo_libretro_android.so", listOf("fbneo", "fbalpha"), "fbneo", "Capcom CPS2 (FinalBurn Neo)")
            "CPS3" -> CoreSystemSpec("fbneo_libretro_android.so", listOf("fbneo", "fbalpha"), "fbneo", "Capcom CPS3 (FinalBurn Neo)")
            "NEOGEO", "NEO_GEO", "NG" -> CoreSystemSpec(prefSettings.preferredNeoGeoCoreFile ?: "fbneo_libretro_android.so", listOf("fbneo", "fbalpha", "neogeo"), "fbneo", "SNK Neo Geo (FinalBurn Neo)")
            "NEOGEOCD", "NEO_GEO_CD", "NEOCD" -> CoreSystemSpec(prefSettings.preferredNeoGeoCdCoreFile ?: "neocd_libretro_android.so", listOf("neocd", "neocd_libretro", "fbneo", "fbalpha"), "neocd", "SNK Neo Geo CD (NeoCD)")
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> CoreSystemSpec(prefSettings.preferredNaomiCoreFile ?: "flycast_libretro_android.so", listOf("flycast", "reicast", "naomi"), "flycast", "Sega NAOMI (Flycast)")
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> CoreSystemSpec(prefSettings.preferredNaomi2CoreFile ?: "flycast_libretro_android.so", listOf("flycast", "reicast", "naomi2", "naomi"), "flycast", "Sega NAOMI 2 (Flycast)")
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" -> CoreSystemSpec(prefSettings.preferredAtomiswaveCoreFile ?: "flycast_libretro_android.so", listOf("flycast", "reicast", "atomiswave"), "flycast", "Sammy Atomiswave (Flycast)")
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> CoreSystemSpec(prefSettings.preferredGcCoreFile ?: "dolphin_libretro_android.so", listOf("dolphin", "gamecube", "gc"), "dolphin", "Nintendo GameCube (Dolphin)")
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> CoreSystemSpec(prefSettings.preferredGchdCoreFile ?: "dolphin_libretro_android.so", listOf("dolphin", "gamecube", "gc"), "dolphin", "Nintendo GameCube HD (Dolphin)")
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> CoreSystemSpec(prefSettings.preferredTriforceCoreFile ?: "dolphin_libretro_android.so", listOf("dolphin", "triforce", "gamecube", "gc"), "dolphin", "Sega Triforce (Dolphin)")
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> CoreSystemSpec(prefSettings.preferredWiiCoreFile ?: "dolphin_libretro_android.so", listOf("dolphin", "wii"), "dolphin", "Nintendo Wii (Dolphin)")
            "N64", "NINTENDO64", "NINTENDO_64" -> CoreSystemSpec(prefSettings.preferredN64CoreFile, listOf("parallel_n64", "mupen64plus_next", "mupen64plus", "n64"), "parallel_n64", "Nintendo 64 (ParaLLEl / GLideN64)")
            "PSX", "PLAYSTATION", "PS1" -> CoreSystemSpec(prefSettings.preferredPsxCoreFile ?: "pcsx_rearmed_libretro_android.so", listOf("pcsx_rearmed", "swanstation", "duckstation", "mednafen_psx", "beetle_psx", "pcsx"), "pcsx_rearmed", "PlayStation (PCSX ReARMed)")
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST", "SEGADREAMCAST" -> CoreSystemSpec(prefSettings.preferredDreamcastCoreFile ?: "flycast_libretro_android.so", listOf("flycast", "redream", "reicast", "dreamcast"), "flycast", "Sega Dreamcast (Flycast)")
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> CoreSystemSpec(prefSettings.preferredSaturnCoreFile ?: "yabasanshiro_libretro_android.so", listOf("yabasanshiro", "beetle_saturn", "mednafen_saturn", "kronos", "yabause", "saturn"), "yabasanshiro", "Sega Saturn (YabaSanshiro / Beetle Saturn / Kronos / Yabause)")
            "SEGACD", "SCD", "SEGA_CD", "SEGA CD", "MEGACD", "MEGA_CD" -> CoreSystemSpec(prefSettings.preferredSegaCdCoreFile ?: "genesis_plus_gx_libretro_android.so", listOf("genesis_plus_gx", "picodrive"), "genesis_plus_gx", "Sega CD (Genesis Plus GX / PicoDrive)")
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS" -> {
                val pref = prefSettings.preferredNdsCoreFile ?: "melonds_libretro_android.so"
                val defaultId = when {
                    pref.contains("melondsds") -> "melondsds"
                    pref.contains("desmume2015") -> "desmume2015"
                    pref.contains("desmume") -> "desmume"
                    else -> "melonds"
                }
                CoreSystemSpec(pref, listOf("melonds", "melondsds", "desmume2015", "desmume", "nds"), defaultId, "Nintendo DS (melonDS / DeSmuME)")
            }
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "CITRA" -> {
                val pref = prefSettings.preferredN3dsCoreFile ?: "citra_libretro_android.so"
                val defaultId = when {
                    pref.contains("azahar") -> "azahar"
                    pref.contains("panda3ds") -> "panda3ds"
                    pref.contains("citra2018") -> "citra2018"
                    pref.contains("canary") -> "citra_canary"
                    else -> "citra"
                }
                CoreSystemSpec(pref, listOf("citra", "citra_canary", "azahar", "panda3ds", "citra2018", "3ds"), defaultId, "Nintendo 3DS (Citra / Azahar)")
            }
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP" -> {
                val pref = prefSettings.preferredPspCoreFile ?: "ppsspp_libretro_android.so"
                CoreSystemSpec(pref, listOf("ppsspp", "psp"), "ppsspp", "Sony PSP (PPSSPP)")
            }
            else -> CoreSystemSpec(prefSettings.preferredGbCoreFile, listOf("gambatte", "sameboy", "gearboy", "mgba", "gb"), "gambatte", "Game Boy (Gambatte)")
        }

        val targetCore = findBestCoreForKeywords(spec.prefFile, available, spec.keywords)
        val skipBios = getSkipBiosValueForTag(sysTag)
        nativeLibretro.nativeSetSkipBios(skipBios)
        if (targetCore != null) {
            val loaded = withContext(emulationThreadDispatcher) {
                nativeLibretro.nativeLoadCore(targetCore.filePath)
            }
            if (loaded) {
                preferences.setLastCorePath(targetCore.filePath)
                preferences.setSelectedCoreFileName(targetCore.fileName)
                savePreferredCoreForSystem(targetCore.fileName, sysTag)
                updateCoreInfo()
                TelemetryLogger.log("CORE", "Auto-switched core: ${targetCore.displayName} (${targetCore.filePath})")
                return nativeLibretro.nativeGetCoreInfo() ?: _uiState.value.coreInfo
            }
        }

        // Automatic Core Downloader Fallback:
        // Try downloading preferred core if specified, before falling back to default coreOptionId
        _uiState.update { it.copy(statusMessage = "Descargando núcleo ${spec.statusLabel}...") }
        val prefClean = spec.prefFile?.removePrefix("lib")?.lowercase()?.substringBefore('.')
        val option = if (!prefClean.isNullOrBlank()) {
            coreUpdater.getAvailableCores().firstOrNull { opt ->
                val optClean = opt.coreFileName.removePrefix("lib").lowercase().substringBefore('.')
                opt.id.lowercase() == prefClean || optClean == prefClean || optClean.contains(prefClean) || prefClean.contains(optClean)
            } ?: coreUpdater.getAvailableCores().firstOrNull { it.id == spec.coreOptionId }
        } else {
            coreUpdater.getAvailableCores().firstOrNull { it.id == spec.coreOptionId }
                ?: coreUpdater.getAvailableCores().firstOrNull { opt -> spec.keywords.any { kw -> opt.id.contains(kw) || opt.coreFileName.contains(kw) } }
        }

        if (option != null) {
            val downloadRes = coreUpdater.downloadOrUpdateCore(option)
            downloadRes.getOrNull()?.let { path ->
                val loaded = withContext(emulationThreadDispatcher) {
                    nativeLibretro.nativeLoadCore(path)
                }
                if (loaded) {
                    preferences.setLastCorePath(path)
                    preferences.setSelectedCoreFileName(option.coreFileName)
                    savePreferredCoreForSystem(option.coreFileName, sysTag)
                    updateCoreInfo()
                    TelemetryLogger.log("CORE", "Downloaded and activated core: ${option.displayName} ($path)")
                    return nativeLibretro.nativeGetCoreInfo() ?: _uiState.value.coreInfo
                }
            }
        }

        updateCoreInfo()
        return nativeLibretro.nativeGetCoreInfo() ?: _uiState.value.coreInfo
    }

}
