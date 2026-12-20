package com.example

import android.net.Uri
import java.io.File

enum class LibraryTab {
    NES,
    GAME_BOY_ADVANCE,
    SEGA_32X,
    SEGA_CD,
    RECENTS,
    GAME_BOY,
    GAME_BOY_COLOR,
    SNES,
    SNES_MSU1,
    SATELLAVIEW,
    SUFAMI_TURBO,
    SEGA_GENESIS,
    MEGADRIVE_MSU,
    SEGA_SG1000,
    SEGA_MASTER_SYSTEM,
    SEGA_GAME_GEAR,
    PC_ENGINE,
    PC_ENGINE_CD,
    SUPERGRAFX,
    NEO_GEO_POCKET,
    NEO_GEO_POCKET_COLOR,
    WONDERSWAN,
    WONDERSWAN_COLOR,
    ATARI_2600,
    ATARI_5200,
    ATARI_7800,
    ATARI_LYNX,
    CPS1,
    CPS2,
    CPS3,
    NINTENDO_64,
    PLAYSTATION,
    SATURN,
    DREAMCAST,
    NINTENDO_DS,
    NEO_GEO,
    NEO_GEO_CD,
    NAOMI,
    NAOMI_2,
    ATOMISWAVE,
    GAMECUBE,
    GAMECUBE_HD,
    TRIFORCE,
    WII,
    NINTENDO_3DS,
    SONY_PSP,
    FAVORITES
}

data class SaveSlotInfo(
    val slot: Int,
    val exists: Boolean,
    val timestamp: Long = 0L,
    val thumbnailFile: File? = null,
    val formattedDate: String = ""
)

data class SystemSavesFolderUris(
    val selectedSega32xSavesFolderUri: Uri? = null,
    val selectedGbSavesFolderUri: Uri? = null,
    val selectedGbcSavesFolderUri: Uri? = null,
    val selectedSnesSavesFolderUri: Uri? = null,
    val selectedSnesMsu1SavesFolderUri: Uri? = null,
    val selectedSatellaviewSavesFolderUri: Uri? = null,
    val selectedSufamiSavesFolderUri: Uri? = null,
    val selectedSegaGenesisSavesFolderUri: Uri? = null,
    val selectedMegadriveMsuSavesFolderUri: Uri? = null,
    val selectedSegaSg1000SavesFolderUri: Uri? = null,
    val selectedSegaMasterSystemSavesFolderUri: Uri? = null,
    val selectedSegaGameGearSavesFolderUri: Uri? = null,
    val selectedNesSavesFolderUri: Uri? = null,
    val selectedGbaSavesFolderUri: Uri? = null,
    val selectedPceSavesFolderUri: Uri? = null,
    val selectedPceCdSavesFolderUri: Uri? = null,
    val selectedSgxSavesFolderUri: Uri? = null,
    val selectedNgpSavesFolderUri: Uri? = null,
    val selectedNgpcSavesFolderUri: Uri? = null,
    val selectedWsSavesFolderUri: Uri? = null,
    val selectedWscSavesFolderUri: Uri? = null,
    val selectedAtari2600SavesFolderUri: Uri? = null,
    val selectedAtari5200SavesFolderUri: Uri? = null,
    val selectedAtari7800SavesFolderUri: Uri? = null,
    val selectedAtariLynxSavesFolderUri: Uri? = null,
    val selectedCps1SavesFolderUri: Uri? = null,
    val selectedCps2SavesFolderUri: Uri? = null,
    val selectedCps3SavesFolderUri: Uri? = null,
    val selectedN64SavesFolderUri: Uri? = null,
    val selectedPsxSavesFolderUri: Uri? = null,
    val selectedSaturnSavesFolderUri: Uri? = null,
    val selectedSegaCdSavesFolderUri: Uri? = null,
    val selectedDreamcastSavesFolderUri: Uri? = null,
    val selectedNdsSavesFolderUri: Uri? = null,
    val selectedN3dsSavesFolderUri: Uri? = null,
    val selectedNeoGeoSavesFolderUri: Uri? = null,
    val selectedNeoGeoCdSavesFolderUri: Uri? = null,
    val selectedNaomiSavesFolderUri: Uri? = null,
    val selectedNaomi2SavesFolderUri: Uri? = null,
    val selectedAtomiswaveSavesFolderUri: Uri? = null,
    val selectedGcSavesFolderUri: Uri? = null,
    val selectedGchdSavesFolderUri: Uri? = null,
    val selectedTriforceSavesFolderUri: Uri? = null,
    val selectedWiiSavesFolderUri: Uri? = null,
    val selectedPspSavesFolderUri: Uri? = null
)

data class StartupPreloadFlags(
    val isStartupPhase1Complete: Boolean = false,
    val startupPhase: Int = 1,
    val continuePreloadInBackground: Boolean = true,
    val isBackgroundLibraryPreloadActive: Boolean = false,
    val isStartupPreloadStoppedOnDemand: Boolean = false
)

enum class RaBannerKind {
    ACHIEVEMENT_UNLOCKED,
    GAME_LOADED,
    GAME_COMPLETED,
    WARNING
}

data class RaBannerNotification(
    val kind: RaBannerKind = RaBannerKind.GAME_LOADED,
    val title: String = "",
    val description: String = "",
    val points: Int = 0,
    val isHardcore: Boolean = false,
    val badgeLabel: String = ""
)

enum class RaGameMatchStatus {
    IDLE,
    LOADING,
    ACTIVE,
    NO_ACHIEVEMENTS,
    HASH_MISMATCH,
    UNSUPPORTED_SYSTEM,
    DISABLED,
    ERROR
}

data class RaGameAchievementItem(
    val id: Int,
    val title: String,
    val description: String,
    val titleEs: String = "",
    val descriptionEs: String = "",
    val points: Int,
    val unlocked: Boolean,
    val unlockedHardcore: Boolean,
    val unlockEpochSec: Long = 0L,
    val measuredProgress: String = "",
    val measuredPercent: Float = 0f,
    val bucketLabel: String = ""
)

data class RaUnlockedLogEntry(
    val timestampMs: Long,
    val formattedDateTime: String,
    val gameTitle: String,
    val gameId: Int,
    val achievementTitle: String,
    val achievementDescription: String,
    val achievementTitleEs: String = "",
    val achievementDescriptionEs: String = "",
    val points: Int,
    val isHardcore: Boolean,
    val systemTag: String = ""
)

data class RaRomInspectionResult(
    val romFileName: String = "",
    val systemTag: String = "",
    val consoleId: Int = 0,
    val hash: String = "",
    val matchStatus: RaGameMatchStatus = RaGameMatchStatus.IDLE,
    val statusDetail: String = "",
    val raGameId: Int = 0,
    val raGameTitle: String = "",
    val achievements: List<RaGameAchievementItem> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val earnedPoints: Int = 0,
    val totalPoints: Int = 0,
    val isLoggedIn: Boolean = false
)

data class RetroAchievementsUiState(
    val enabled: Boolean = false,
    val hardcoreMode: Boolean = false,
    val translateSpanish: Boolean = true,
    val isTranslating: Boolean = false,
    val translationError: String? = null,
    val username: String = "",
    val password: String = "",
    val token: String = "",
    val userScore: Int = 0,
    val softcoreScore: Int = 0,
    val isLoggedIn: Boolean = false,
    val isLoggingIn: Boolean = false,
    val statusMessage: String? = null,
    val gameId: Int = 0,
    val gameTitle: String = "",
    val gameHash: String = "",
    val matchStatus: RaGameMatchStatus = RaGameMatchStatus.IDLE,
    val matchStatusDetail: String? = null,
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val gameAchievements: List<RaGameAchievementItem> = emptyList(),
    val unlockedHistory: List<RaUnlockedLogEntry> = emptyList(),
    val activeBannerText: String? = null,
    val activeBanner: RaBannerNotification? = null,
    val emulatorWarning: String? = null,
    val romBadgeCache: Map<String, RaRomBadgeSummary> = emptyMap(),
    val inspectingRomKeys: Set<String> = emptySet(),
    val isScanningLibraryBadges: Boolean = false,
    val scanProgressCurrent: Int = 0,
    val scanProgressTotal: Int = 0
)

data class EmulatorState(
    val isGameLoaded: Boolean = false,
    val isLaunchingExternalRom: Boolean = false,
    val currentGameTitle: String = "",
    val currentGameRom: RomItem? = null,
    val isPaused: Boolean = false,
    val isFastForward: Boolean = false,
    val isRewinding: Boolean = false,
    val turboMultiplier: Float = 2.5f,
    val rewindMultiplier: Float = 2.0f,
    val enableRewindHeavySystems: Boolean = false,
    val isMuted: Boolean = false,
    val currentPaletteIndex: Int = 0,
    val displayFilter: DisplayFilterMode = DisplayFilterMode.LCD_GRID,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.ORIGINAL_10_9,
    val showBezel: Boolean = true,
    val bezelLoadingMode: String = "custom_first",
    val currentCustomBezelFile: File? = null,
    val bezelsFolderUri: String? = null,
    val showOsd: Boolean = false,
    val skipBiosBySystem: Map<String, Boolean> = emptyMap(),
    val resolutionScaleBySystem: Map<String, Int> = emptyMap(),
    val preferredDreamcastCoreFile: String? = "flycast_libretro_android.so",
    val autoHideControlsWithGamepad: Boolean = false,
    val controlsOpacity: Float = 1.0f,
    val landscapeControlsOpacity: Float = 0.25f,
    val controlsScale: Float = 1.0f,
    val hapticEnabled: Boolean = true,
    val hapticIntensity: Float = 1.0f,
    val cpuOverclock: Float = 1.0f,
    val fps: Int = 0,
    val coreInfo: CoreInfo = CoreInfo("No Core Loaded", "-", "gb|gbc|zip|7z", false),
    val romList: List<RomItem> = emptyList(),
    val sega32xRomList: List<RomItem> = emptyList(),
    val gbRomList: List<RomItem> = emptyList(),
    val gbcRomList: List<RomItem> = emptyList(),
    val snesRomList: List<RomItem> = emptyList(),
    val snesMsu1RomList: List<RomItem> = emptyList(),
    val satellaviewRomList: List<RomItem> = emptyList(),
    val sufamiRomList: List<RomItem> = emptyList(),
    val segaGenesisRomList: List<RomItem> = emptyList(),
    val megadriveMsuRomList: List<RomItem> = emptyList(),
    val segaSg1000RomList: List<RomItem> = emptyList(),
    val segaMasterSystemRomList: List<RomItem> = emptyList(),
    val segaGameGearRomList: List<RomItem> = emptyList(),
    val nesRomList: List<RomItem> = emptyList(),
    val gbaRomList: List<RomItem> = emptyList(),
    val pceRomList: List<RomItem> = emptyList(),
    val pceCdRomList: List<RomItem> = emptyList(),
    val sgxRomList: List<RomItem> = emptyList(),
    val ngpRomList: List<RomItem> = emptyList(),
    val ngpcRomList: List<RomItem> = emptyList(),
    val wsRomList: List<RomItem> = emptyList(),
    val wscRomList: List<RomItem> = emptyList(),
    val atari2600RomList: List<RomItem> = emptyList(),
    val atari5200RomList: List<RomItem> = emptyList(),
    val atari7800RomList: List<RomItem> = emptyList(),
    val atariLynxRomList: List<RomItem> = emptyList(),
    val cps1RomList: List<RomItem> = emptyList(),
    val cps2RomList: List<RomItem> = emptyList(),
    val cps3RomList: List<RomItem> = emptyList(),
    val n64RomList: List<RomItem> = emptyList(),
    val psxRomList: List<RomItem> = emptyList(),
    val saturnRomList: List<RomItem> = emptyList(),
    val dreamcastRomList: List<RomItem> = emptyList(),
    val segacdRomList: List<RomItem> = emptyList(),
    val ndsRomList: List<RomItem> = emptyList(),
    val neoGeoRomList: List<RomItem> = emptyList(),
    val neoGeoCdRomList: List<RomItem> = emptyList(),
    val naomiRomList: List<RomItem> = emptyList(),
    val naomi2RomList: List<RomItem> = emptyList(),
    val atomiswaveRomList: List<RomItem> = emptyList(),
    val gcRomList: List<RomItem> = emptyList(),
    val gchdRomList: List<RomItem> = emptyList(),
    val triforceRomList: List<RomItem> = emptyList(),
    val wiiRomList: List<RomItem> = emptyList(),
    val n3dsRomList: List<RomItem> = emptyList(),
    val pspRomList: List<RomItem> = emptyList(),
    val recentRomsList: List<RomItem> = emptyList(),
    val favoriteRoms: Set<String> = emptySet(),
    val activeSystems: List<RetroSystem> = emptyList(),
    val selectedLibraryTab: LibraryTab = LibraryTab.RECENTS,
    val selectedRomsRootPathUri: Uri? = null,
    val selectedSecondaryRomsRootPathUri: Uri? = null,
    val selectedUserConfigFolderUri: Uri? = null,
    val selectedFolderUri: Uri? = null,
    val selectedSega32xFolderUri: Uri? = null,
    val selectedSegacdFolderUri: Uri? = null,
    val selectedGbFolderUri: Uri? = null,
    val selectedGbcFolderUri: Uri? = null,
    val selectedSnesFolderUri: Uri? = null,
    val selectedSnesMsu1FolderUri: Uri? = null,
    val selectedSatellaviewFolderUri: Uri? = null,
    val selectedSufamiFolderUri: Uri? = null,
    val selectedSegaGenesisFolderUri: Uri? = null,
    val selectedMegadriveMsuFolderUri: Uri? = null,
    val selectedSegaSg1000FolderUri: Uri? = null,
    val selectedSegaMasterSystemFolderUri: Uri? = null,
    val selectedSegaGameGearFolderUri: Uri? = null,
    val selectedNesFolderUri: Uri? = null,
    val selectedGbaFolderUri: Uri? = null,
    val selectedPceFolderUri: Uri? = null,
    val selectedPceCdFolderUri: Uri? = null,
    val selectedSgxFolderUri: Uri? = null,
    val selectedNgpFolderUri: Uri? = null,
    val selectedNgpcFolderUri: Uri? = null,
    val selectedWsFolderUri: Uri? = null,
    val selectedWscFolderUri: Uri? = null,
    val selectedAtari2600FolderUri: Uri? = null,
    val selectedAtari5200FolderUri: Uri? = null,
    val selectedAtari7800FolderUri: Uri? = null,
    val selectedAtariLynxFolderUri: Uri? = null,
    val selectedCps1FolderUri: Uri? = null,
    val selectedCps2FolderUri: Uri? = null,
    val selectedCps3FolderUri: Uri? = null,
    val selectedN64FolderUri: Uri? = null,
    val selectedPsxFolderUri: Uri? = null,
    val selectedSaturnFolderUri: Uri? = null,
    val selectedDreamcastFolderUri: Uri? = null,
    val selectedNdsFolderUri: Uri? = null,
    val selectedNeoGeoFolderUri: Uri? = null,
    val selectedNeoGeoCdFolderUri: Uri? = null,
    val selectedNaomiFolderUri: Uri? = null,
    val selectedNaomi2FolderUri: Uri? = null,
    val selectedAtomiswaveFolderUri: Uri? = null,
    val selectedGcFolderUri: Uri? = null,
    val selectedGchdFolderUri: Uri? = null,
    val selectedTriforceFolderUri: Uri? = null,
    val selectedWiiFolderUri: Uri? = null,
    val selectedN3dsFolderUri: Uri? = null,
    val selectedPspFolderUri: Uri? = null,
    val customSystemFolderUris: Map<String, String> = emptyMap(),
    val selectedGlobalSavesFolderUri: Uri? = null,
    val selectedBiosFolderUri: Uri? = null,
    val biosStatus: BiosStatus? = null,
    val biosRefreshKey: Long = 0L,
    val selectedCoresFolderUri: Uri? = null,
    val selectedCoreFileName: String? = null,
    val availableLocalCores: List<LocalCoreItem> = emptyList(),
    val saveSlot: Int = 1,
    val saveSlots: List<SaveSlotInfo> = emptyList(),
    val cheats: List<CheatItem> = emptyList(),
    val statusMessage: String? = null,
    val isGamepadConnected: Boolean = false,
    val connectedGamepadName: String? = null,
    val ignoredGamepadDevices: Set<String> = emptySet(),
    val isDownloadingLogos: Boolean = false,
    val downloadedLogosCount: Int = 0,
    val logoDownloadProgress: String? = null,
    val logoDownloadCurrentFile: String? = null,
    val showCoreRequiredDialog: Boolean = false,
    val availableOnlineCores: List<CoreDownloadOption> = emptyList(),
    val pendingExternalResumeStatus: RomSavesStatus? = null,
    val showExternalResumeDialog: Boolean = false,
    val showPauseMenu: Boolean = false,
    val menuButtonKeyCode: Int = 0,
    val hotkeyButtonKeyCode: Int = android.view.KeyEvent.KEYCODE_BUTTON_SELECT,
    val hotkeyMappingsJson: String? = null,
    val screenScale: Float = 1.0f,
    val screenScaleX: Float = 1.0f,
    val screenScaleY: Float = 1.0f,
    val bezelScaleX: Float = 1.0f,
    val bezelScaleY: Float = 1.0f,
    val screenOffsetX: Float = 0f,
    val screenOffsetY: Float = 0f,
    val systemTag: String = "",
    val isScanningLibrary: Boolean = false,
    val scanningStatusMessage: String? = null,
    val isAppInitializing: Boolean = true,
    val startupFlags: StartupPreloadFlags = StartupPreloadFlags(),
    val isOnboardingCompleted: Boolean = true,
    val onboardingDetectedSystems: List<SystemPathResolver.DetectedSystemSummary> = emptyList(),
    val startupProgress: Float = 0f,
    val startupStatusMessage: String = "Iniciando sistema...",
    val startupCurrentSystem: String = "",
    val startupSystemIndex: Int = 0,
    val startupSystemTotal: Int = 0,
    val startupDetailsMessage: String = "",
    val startupTotalGamesFound: Int = 0,
    val isInSystemDetailView: Boolean = false,
    val segaSixButtonLayout: Boolean = false,
    val cleanRomTitles: Boolean = true,
    val pendingSavestateBanner: SaveSlotInfo? = null,
    val showInGameResumeDialog: Boolean = false,
    val inGameResumeStatus: RomSavesStatus? = null,
    val isScraping: Boolean = false,
    val scrapingCurrentSystem: String = "",
    val scrapingCurrentItem: String = "",
    val scrapingProgress: Float = 0f,
    val scrapingProcessedItems: Int = 0,
    val scrapingTotalItems: Int = 0,
    val scrapingItemStatus: String = "",
    val scrapingIsDownloading: Boolean = false,
    val scrapingFoundCount: Int = 0,
    val scrapingNotFoundCount: Int = 0,
    val scrapingAlreadyCachedCount: Int = 0,
    val scrapingCurrentFoundName: String = "",
    val scraperFallbackRegion: String = "USA, Europe",
    val autoAcceptRecommendedBoxart: Boolean = true,
    val librarySortAscending: Boolean = true,
    val showRecentsTab: Boolean = true,
    val librarySystemSortMode: String = "DEFAULT",
    val boxartRefreshTick: Long = 0L,
    val autoDownloadBoxart: Boolean = false,
    val ignoredBoxartRoms: Set<String> = emptySet(),
    val scrapeIncludeBoxarts: Boolean = true,
    val scrapeIncludeWheels: Boolean = true,
    val scrapeIncludeVideos: Boolean = true,
    val scrapeIncludeDescriptions: Boolean = true,
    val scrapeIncludeBezels: Boolean = true,
    val scrapeOnlyMissingMedia: Boolean = true,
    val scrapeLanguage: String = "es",
    val showScraperSummaryDialog: Boolean = false,
    val scraperSummaryList: List<SystemScrapeSummary> = emptyList(),
    val addExternalLaunchesToRecents: Boolean = true,
    val screenRotation: Int = 0,
    val downloadBezelOnLaunch: Boolean = true,
    val showMarqueeInsteadOfName: Boolean = true,
    val disableMediaLoading: Boolean = false,
    val preloadLibrariesOnStartup: Boolean = true,
    val loadGlobalOperationsOnSetup: Boolean = true,
    val customBackgroundFileName: String = "AUTO",
    val selectedThemeName: String = "DEFAULT",
    val lastPlayedRomFileName: String? = null,
    val systemGameCounts: Map<String, Int> = emptyMap(),
    val isLoadingSystemRoms: Boolean = false,
    val loadingSystemTab: LibraryTab? = null,
    val appSettings: AppSettings = AppSettings(),
    val savesFolders: SystemSavesFolderUris = SystemSavesFolderUris(),
    val isHwRenderActive: Boolean = false,
    val coreRotationDegrees: Int = 0,
    val coreVideoAspectRatio: Float = 0f,
    val retroAchievements: RetroAchievementsUiState = RetroAchievementsUiState()
) {
    // Delegating getters for startup preload phase flags
    val isStartupPhase1Complete: Boolean get() = startupFlags.isStartupPhase1Complete
    val startupPhase: Int get() = startupFlags.startupPhase
    val continuePreloadInBackground: Boolean get() = startupFlags.continuePreloadInBackground
    val isBackgroundLibraryPreloadActive: Boolean get() = startupFlags.isBackgroundLibraryPreloadActive
    val isStartupPreloadStoppedOnDemand: Boolean get() = startupFlags.isStartupPreloadStoppedOnDemand

    // Delegating getters for RetroAchievements state
    val raEnabled: Boolean get() = retroAchievements.enabled
    val raHardcoreMode: Boolean get() = retroAchievements.hardcoreMode
    val raUsername: String get() = retroAchievements.username
    val raPassword: String get() = retroAchievements.password
    val raToken: String get() = retroAchievements.token
    val raUserScore: Int get() = retroAchievements.userScore
    val raSoftcoreScore: Int get() = retroAchievements.softcoreScore
    val raIsLoggedIn: Boolean get() = retroAchievements.isLoggedIn
    val raIsLoggingIn: Boolean get() = retroAchievements.isLoggingIn
    val raStatusMessage: String? get() = retroAchievements.statusMessage
    val raGameId: Int get() = retroAchievements.gameId
    val raGameTitle: String get() = retroAchievements.gameTitle
    val raGameHash: String get() = retroAchievements.gameHash
    val raMatchStatus: RaGameMatchStatus get() = retroAchievements.matchStatus
    val raMatchStatusDetail: String? get() = retroAchievements.matchStatusDetail
    val raUnlockedCount: Int get() = retroAchievements.unlockedCount
    val raTotalCount: Int get() = retroAchievements.totalCount
    val raGameAchievements: List<RaGameAchievementItem> get() = retroAchievements.gameAchievements
    val raUnlockedHistory: List<RaUnlockedLogEntry> get() = retroAchievements.unlockedHistory
    val raActiveBannerText: String? get() = retroAchievements.activeBannerText

    fun getResolutionScaleForSystem(sysTag: String?): Int {
        if (sysTag.isNullOrBlank()) return 1
        if (!supports3dInternalScaling(sysTag)) return 1
        val normTag = SystemPathResolver.normalizeSystemId(sysTag)
        val mapVal = resolutionScaleBySystem[sysTag]
            ?: resolutionScaleBySystem[sysTag.lowercase()]
            ?: resolutionScaleBySystem[sysTag.uppercase()]
            ?: resolutionScaleBySystem[normTag]
            ?: resolutionScaleBySystem[normTag.lowercase()]
            ?: resolutionScaleBySystem[normTag.uppercase()]
        return mapVal ?: 1
    }

    // Delegating getters for orientation settings
    val screenOrientationMode: String get() = appSettings.screenOrientationMode
    val lastDeviceOrientation: String get() = appSettings.lastDeviceOrientation

    // Delegating getters for saves folder URIs
    val selectedSega32xSavesFolderUri: Uri? get() = savesFolders.selectedSega32xSavesFolderUri
    val selectedGbSavesFolderUri: Uri? get() = savesFolders.selectedGbSavesFolderUri
    val selectedGbcSavesFolderUri: Uri? get() = savesFolders.selectedGbcSavesFolderUri
    val selectedSnesSavesFolderUri: Uri? get() = savesFolders.selectedSnesSavesFolderUri
    val selectedSnesMsu1SavesFolderUri: Uri? get() = savesFolders.selectedSnesMsu1SavesFolderUri
    val selectedSatellaviewSavesFolderUri: Uri? get() = savesFolders.selectedSatellaviewSavesFolderUri
    val selectedSufamiSavesFolderUri: Uri? get() = savesFolders.selectedSufamiSavesFolderUri
    val selectedSegaGenesisSavesFolderUri: Uri? get() = savesFolders.selectedSegaGenesisSavesFolderUri
    val selectedMegadriveMsuSavesFolderUri: Uri? get() = savesFolders.selectedMegadriveMsuSavesFolderUri
    val selectedSegaSg1000SavesFolderUri: Uri? get() = savesFolders.selectedSegaSg1000SavesFolderUri
    val selectedSegaMasterSystemSavesFolderUri: Uri? get() = savesFolders.selectedSegaMasterSystemSavesFolderUri
    val selectedSegaGameGearSavesFolderUri: Uri? get() = savesFolders.selectedSegaGameGearSavesFolderUri
    val selectedNesSavesFolderUri: Uri? get() = savesFolders.selectedNesSavesFolderUri
    val selectedGbaSavesFolderUri: Uri? get() = savesFolders.selectedGbaSavesFolderUri
    val selectedPceSavesFolderUri: Uri? get() = savesFolders.selectedPceSavesFolderUri
    val selectedPceCdSavesFolderUri: Uri? get() = savesFolders.selectedPceCdSavesFolderUri
    val selectedSgxSavesFolderUri: Uri? get() = savesFolders.selectedSgxSavesFolderUri
    val selectedNgpSavesFolderUri: Uri? get() = savesFolders.selectedNgpSavesFolderUri
    val selectedNgpcSavesFolderUri: Uri? get() = savesFolders.selectedNgpcSavesFolderUri
    val selectedWsSavesFolderUri: Uri? get() = savesFolders.selectedWsSavesFolderUri
    val selectedWscSavesFolderUri: Uri? get() = savesFolders.selectedWscSavesFolderUri
    val selectedAtari2600SavesFolderUri: Uri? get() = savesFolders.selectedAtari2600SavesFolderUri
    val selectedAtari5200SavesFolderUri: Uri? get() = savesFolders.selectedAtari5200SavesFolderUri
    val selectedAtari7800SavesFolderUri: Uri? get() = savesFolders.selectedAtari7800SavesFolderUri
    val selectedAtariLynxSavesFolderUri: Uri? get() = savesFolders.selectedAtariLynxSavesFolderUri
    val selectedCps1SavesFolderUri: Uri? get() = savesFolders.selectedCps1SavesFolderUri
    val selectedCps2SavesFolderUri: Uri? get() = savesFolders.selectedCps2SavesFolderUri
    val selectedCps3SavesFolderUri: Uri? get() = savesFolders.selectedCps3SavesFolderUri
    val selectedN64SavesFolderUri: Uri? get() = savesFolders.selectedN64SavesFolderUri
    val selectedPsxSavesFolderUri: Uri? get() = savesFolders.selectedPsxSavesFolderUri
    val selectedSaturnSavesFolderUri: Uri? get() = savesFolders.selectedSaturnSavesFolderUri
    val selectedSegaCdSavesFolderUri: Uri? get() = savesFolders.selectedSegaCdSavesFolderUri
    val selectedDreamcastSavesFolderUri: Uri? get() = savesFolders.selectedDreamcastSavesFolderUri
    val selectedNdsSavesFolderUri: Uri? get() = savesFolders.selectedNdsSavesFolderUri
    val selectedN3dsSavesFolderUri: Uri? get() = savesFolders.selectedN3dsSavesFolderUri
    val selectedNeoGeoSavesFolderUri: Uri? get() = savesFolders.selectedNeoGeoSavesFolderUri
    val selectedNeoGeoCdSavesFolderUri: Uri? get() = savesFolders.selectedNeoGeoCdSavesFolderUri
    val selectedNaomiSavesFolderUri: Uri? get() = savesFolders.selectedNaomiSavesFolderUri
    val selectedNaomi2SavesFolderUri: Uri? get() = savesFolders.selectedNaomi2SavesFolderUri
    val selectedAtomiswaveSavesFolderUri: Uri? get() = savesFolders.selectedAtomiswaveSavesFolderUri
    val selectedGcSavesFolderUri: Uri? get() = savesFolders.selectedGcSavesFolderUri
    val selectedGchdSavesFolderUri: Uri? get() = savesFolders.selectedGchdSavesFolderUri
    val selectedTriforceSavesFolderUri: Uri? get() = savesFolders.selectedTriforceSavesFolderUri
    val selectedWiiSavesFolderUri: Uri? get() = savesFolders.selectedWiiSavesFolderUri
    val selectedPspSavesFolderUri: Uri? get() = savesFolders.selectedPspSavesFolderUri

    // Computed system modes
    val isPsxMode: Boolean get() = systemTag in listOf("PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION") || selectedLibraryTab == LibraryTab.PLAYSTATION
    val isN64Mode: Boolean get() = systemTag in listOf("N64", "NINTENDO64", "NINTENDO_64") || selectedLibraryTab == LibraryTab.NINTENDO_64
    val isNesMode: Boolean get() = systemTag == "NES" || selectedLibraryTab == LibraryTab.NES
    val isGbaMode: Boolean get() = systemTag == "GBA" || selectedLibraryTab == LibraryTab.GAME_BOY_ADVANCE
    val isSega32xMode: Boolean get() = systemTag == "32X" || selectedLibraryTab == LibraryTab.SEGA_32X
    val isSegaCdMode: Boolean get() = systemTag in listOf("SEGACD", "SEGA_CD", "MEGACD", "MEGA_CD", "SCD", "MCD") || selectedLibraryTab == LibraryTab.SEGA_CD
    val isSnesMode: Boolean get() = systemTag in listOf("SNES", "SNES_MSU1", "MSU1", "SATELLAVIEW", "SUFAMI") || selectedLibraryTab in listOf(LibraryTab.SNES, LibraryTab.SNES_MSU1, LibraryTab.SATELLAVIEW, LibraryTab.SUFAMI_TURBO)
    val isSegaGenesisMode: Boolean get() = systemTag == "MD" || selectedLibraryTab == LibraryTab.SEGA_GENESIS
    val isSegaSg1000Mode: Boolean get() = systemTag in listOf("SG1000", "SEGA_SG1000") || selectedLibraryTab == LibraryTab.SEGA_SG1000
    val isSegaMasterSystemMode: Boolean get() = systemTag == "SMS" || selectedLibraryTab == LibraryTab.SEGA_MASTER_SYSTEM
    val isSegaGameGearMode: Boolean get() = systemTag == "GG" || selectedLibraryTab == LibraryTab.SEGA_GAME_GEAR
    val isPceMode: Boolean get() = systemTag in listOf("PCE", "PCECD") || selectedLibraryTab in listOf(LibraryTab.PC_ENGINE, LibraryTab.PC_ENGINE_CD)
    val isSgxMode: Boolean get() = systemTag == "SGX" || selectedLibraryTab == LibraryTab.SUPERGRAFX
    val isNgpMode: Boolean get() = systemTag == "NGP" || selectedLibraryTab == LibraryTab.NEO_GEO_POCKET
    val isNgpcMode: Boolean get() = systemTag == "NGPC" || selectedLibraryTab == LibraryTab.NEO_GEO_POCKET_COLOR
    val isWsMode: Boolean get() = systemTag == "WS" || selectedLibraryTab == LibraryTab.WONDERSWAN
    val isWscMode: Boolean get() = systemTag == "WSC" || selectedLibraryTab == LibraryTab.WONDERSWAN_COLOR
    val isAtari2600Mode: Boolean get() = systemTag == "ATARI2600" || selectedLibraryTab == LibraryTab.ATARI_2600
    val isAtari5200Mode: Boolean get() = systemTag == "ATARI5200" || selectedLibraryTab == LibraryTab.ATARI_5200
    val isAtari7800Mode: Boolean get() = systemTag == "ATARI7800" || selectedLibraryTab == LibraryTab.ATARI_7800
    val isAtariLynxMode: Boolean get() = systemTag == "LYNX" || selectedLibraryTab == LibraryTab.ATARI_LYNX
    val isNeoGeoMode: Boolean get() = systemTag in listOf("NEOGEO", "NEO_GEO", "NG") || selectedLibraryTab == LibraryTab.NEO_GEO
    val isNaomiMode: Boolean get() = systemTag in listOf("NAOMI", "SEGA_NAOMI", "SEGANAOMI") || selectedLibraryTab == LibraryTab.NAOMI
    val isAtomiswaveMode: Boolean get() = systemTag in listOf("ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE") || selectedLibraryTab == LibraryTab.ATOMISWAVE
    val isPspMode: Boolean get() = systemTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP") || selectedLibraryTab == LibraryTab.SONY_PSP

    // Delegating getters for preferred core files
    val preferredSnesMsu1CoreFile: String? get() = appSettings.preferredSnesMsu1CoreFile
    val preferredSatellaviewCoreFile: String? get() = appSettings.preferredSatellaviewCoreFile
    val preferredSufamiCoreFile: String? get() = appSettings.preferredSufamiCoreFile
    val preferred32xCoreFile: String? get() = appSettings.preferred32xCoreFile
    val preferredSegaCdCoreFile: String? get() = appSettings.preferredSegaCdCoreFile
    val preferredGbCoreFile: String? get() = appSettings.preferredGbCoreFile
    val preferredGbcCoreFile: String? get() = appSettings.preferredGbcCoreFile
    val preferredSnesCoreFile: String? get() = appSettings.preferredSnesCoreFile
    val preferredGenesisCoreFile: String? get() = appSettings.preferredGenesisCoreFile
    val preferredMegadriveMsuCoreFile: String? get() = appSettings.preferredMegadriveMsuCoreFile
    val preferredSg1000CoreFile: String? get() = appSettings.preferredSg1000CoreFile
    val preferredMasterSystemCoreFile: String? get() = appSettings.preferredMasterSystemCoreFile
    val preferredGameGearCoreFile: String? get() = appSettings.preferredGameGearCoreFile
    val preferredNesCoreFile: String? get() = appSettings.preferredNesCoreFile
    val preferredGbaCoreFile: String? get() = appSettings.preferredGbaCoreFile
    val preferredPceCoreFile: String? get() = appSettings.preferredPceCoreFile
    val preferredPceCdCoreFile: String? get() = appSettings.preferredPceCdCoreFile
    val preferredSgxCoreFile: String? get() = appSettings.preferredSgxCoreFile
    val preferredNgpCoreFile: String? get() = appSettings.preferredNgpCoreFile
    val preferredNgpcCoreFile: String? get() = appSettings.preferredNgpcCoreFile
    val preferredWsCoreFile: String? get() = appSettings.preferredWsCoreFile
    val preferredWscCoreFile: String? get() = appSettings.preferredWscCoreFile
    val preferredAtari2600CoreFile: String? get() = appSettings.preferredAtari2600CoreFile
    val preferredAtari5200CoreFile: String? get() = appSettings.preferredAtari5200CoreFile
    val preferredAtari7800CoreFile: String? get() = appSettings.preferredAtari7800CoreFile
    val preferredAtariLynxCoreFile: String? get() = appSettings.preferredAtariLynxCoreFile
    val preferredCps1CoreFile: String? get() = "fbneo_libretro_android.so"
    val preferredCps2CoreFile: String? get() = "fbneo_libretro_android.so"
    val preferredCps3CoreFile: String? get() = "fbneo_libretro_android.so"
    val preferredNeoGeoCoreFile: String? get() = appSettings.preferredNeoGeoCoreFile
    val preferredNeoGeoCdCoreFile: String? get() = appSettings.preferredNeoGeoCdCoreFile
    val preferredNaomiCoreFile: String? get() = appSettings.preferredNaomiCoreFile
    val preferredNaomi2CoreFile: String? get() = appSettings.preferredNaomi2CoreFile
    val preferredAtomiswaveCoreFile: String? get() = appSettings.preferredAtomiswaveCoreFile
    val preferredGcCoreFile: String? get() = appSettings.preferredGcCoreFile
    val preferredGchdCoreFile: String? get() = appSettings.preferredGchdCoreFile
    val preferredTriforceCoreFile: String? get() = appSettings.preferredTriforceCoreFile
    val preferredWiiCoreFile: String? get() = appSettings.preferredWiiCoreFile
    val preferredN64CoreFile: String? get() = appSettings.preferredN64CoreFile
    val preferredPsxCoreFile: String? get() = appSettings.preferredPsxCoreFile
    val preferredSaturnCoreFile: String? get() = appSettings.preferredSaturnCoreFile
    val preferredNdsCoreFile: String? get() = appSettings.preferredNdsCoreFile
    val preferredN3dsCoreFile: String? get() = appSettings.preferredN3dsCoreFile
    val preferredPspCoreFile: String? get() = appSettings.preferredPspCoreFile
    val saturnLanguage: String get() = appSettings.saturnLanguage
    val biosLanguage: String get() = appSettings.biosLanguage
    val n3dsLanguage: String get() = appSettings.n3dsLanguage
    val pspLanguage: String get() = appSettings.pspLanguage
    val dreamcastRegion: String get() = appSettings.dreamcastRegion
    val dreamcastLanguage: String get() = appSettings.dreamcastLanguage
    val dreamcastBootToBios: Boolean get() = appSettings.dreamcastBootToBios
    val selectedPsxBios: String get() = appSettings.selectedPsxBios ?: "scph5501.bin"

    // Delegating getters for cpu overclock
    val cpuOverclock32x: Float get() = appSettings.cpuOverclock32x
    val cpuOverclockGb: Float get() = appSettings.cpuOverclockGb
    val cpuOverclockGbc: Float get() = appSettings.cpuOverclockGbc
    val cpuOverclockSnes: Float get() = appSettings.cpuOverclockSnes
    val cpuOverclockSegaGenesis: Float get() = appSettings.cpuOverclockGenesis
    val cpuOverclockSegaSg1000: Float get() = appSettings.cpuOverclockSg1000
    val cpuOverclockSegaMasterSystem: Float get() = appSettings.cpuOverclockMasterSystem
    val cpuOverclockSegaGameGear: Float get() = appSettings.cpuOverclockGameGear
    val cpuOverclockNes: Float get() = appSettings.cpuOverclockNes
    val cpuOverclockGba: Float get() = appSettings.cpuOverclockGba
    val cpuOverclockPce: Float get() = appSettings.cpuOverclockPce
    val cpuOverclockSgx: Float get() = appSettings.cpuOverclockSgx
    val cpuOverclockNgp: Float get() = appSettings.cpuOverclockNgp
    val cpuOverclockNgpc: Float get() = appSettings.cpuOverclockNgpc
    val cpuOverclockWs: Float get() = appSettings.cpuOverclockWs
    val cpuOverclockWsc: Float get() = appSettings.cpuOverclockWsc
    val cpuOverclockAtari2600: Float get() = appSettings.cpuOverclockAtari2600
    val cpuOverclockAtari5200: Float get() = appSettings.cpuOverclockAtari5200
    val cpuOverclockAtari7800: Float get() = appSettings.cpuOverclockAtari7800
    val cpuOverclockAtariLynx: Float get() = appSettings.cpuOverclockAtariLynx
    val cpuOverclockN64: Float get() = appSettings.cpuOverclockN64
    val cpuOverclockPsx: Float get() = appSettings.cpuOverclockPsx
    val cpuOverclockSaturn: Float get() = appSettings.cpuOverclockSaturn
    val cpuOverclockDreamcast: Float get() = appSettings.cpuOverclockDreamcast
    val cpuOverclockNds: Float get() = appSettings.cpuOverclockNds
    val cpuOverclockCps1: Float get() = appSettings.cpuOverclockCps1
    val cpuOverclockCps2: Float get() = appSettings.cpuOverclockCps2
    val cpuOverclockCps3: Float get() = appSettings.cpuOverclockCps3
    val cpuOverclockNeoGeo: Float get() = appSettings.cpuOverclockNeoGeo
    val cpuOverclockNeoGeoCd: Float get() = appSettings.cpuOverclockNeoGeoCd
    val cpuOverclockNaomi: Float get() = appSettings.cpuOverclockNaomi
    val cpuOverclockNaomi2: Float get() = appSettings.cpuOverclockNaomi2
    val cpuOverclockAtomiswave: Float get() = appSettings.cpuOverclockAtomiswave
    val cpuOverclockGc: Float get() = appSettings.cpuOverclockGc
    val cpuOverclockGchd: Float get() = appSettings.cpuOverclockGchd
    val cpuOverclockTriforce: Float get() = appSettings.cpuOverclockTriforce
    val cpuOverclockWii: Float get() = appSettings.cpuOverclockWii
    val cpuOverclockSnesMsu1: Float get() = appSettings.cpuOverclockSnesMsu1
    val cpuOverclockSatellaview: Float get() = appSettings.cpuOverclockSatellaview
    val cpuOverclockSufami: Float get() = appSettings.cpuOverclockSufami
    val cpuOverclockSegaCd: Float get() = appSettings.cpuOverclockSegaCd
    val cpuOverclockMegadriveMsu: Float get() = appSettings.cpuOverclockMegadriveMsu
    val cpuOverclockPceCd: Float get() = appSettings.cpuOverclockPceCd
    val cpuOverclockN3ds: Float get() = appSettings.cpuOverclockN3ds
    val cpuOverclockPsp: Float get() = appSettings.cpuOverclockPsp

    fun withSavesFolderUri(sysId: String, uri: Uri?): EmulatorState {
        val updated = when (sysId.lowercase()) {
            "nes" -> savesFolders.copy(selectedNesSavesFolderUri = uri)
            "gb" -> savesFolders.copy(selectedGbSavesFolderUri = uri)
            "gbc" -> savesFolders.copy(selectedGbcSavesFolderUri = uri)
            "gba" -> savesFolders.copy(selectedGbaSavesFolderUri = uri)
            "snes" -> savesFolders.copy(selectedSnesSavesFolderUri = uri)
            "snes_msu1", "msu1" -> savesFolders.copy(selectedSnesMsu1SavesFolderUri = uri)
            "satellaview", "bsx", "bs-x" -> savesFolders.copy(selectedSatellaviewSavesFolderUri = uri)
            "sufami", "sufamiturbo", "sufami_turbo" -> savesFolders.copy(selectedSufamiSavesFolderUri = uri)
            "megadrive_msu", "md_msu", "msumd", "msu-md", "mdplus", "md+" -> savesFolders.copy(selectedMegadriveMsuSavesFolderUri = uri)
            "genesis", "megadrive", "md" -> savesFolders.copy(selectedSegaGenesisSavesFolderUri = uri)
            "sg1000", "sega_sg1000", "sega-sg1000" -> savesFolders.copy(selectedSegaSg1000SavesFolderUri = uri)
            "sms", "mastersystem" -> savesFolders.copy(selectedSegaMasterSystemSavesFolderUri = uri)
            "gamegear", "gg" -> savesFolders.copy(selectedSegaGameGearSavesFolderUri = uri)
            "sega32x", "32x" -> savesFolders.copy(selectedSega32xSavesFolderUri = uri)
            "pcenginecd", "pcecd", "pce-cd", "pce_cd", "tgcd", "tg-cd" -> savesFolders.copy(selectedPceCdSavesFolderUri = uri)
            "pce" -> savesFolders.copy(selectedPceSavesFolderUri = uri)
            "sgx", "supergrafx" -> savesFolders.copy(selectedSgxSavesFolderUri = uri)
            "ngp" -> savesFolders.copy(selectedNgpSavesFolderUri = uri)
            "ngpc" -> savesFolders.copy(selectedNgpcSavesFolderUri = uri)
            "ws", "wswan" -> savesFolders.copy(selectedWsSavesFolderUri = uri)
            "wsc", "wswanc" -> savesFolders.copy(selectedWscSavesFolderUri = uri)
            "atari2600", "a2600" -> savesFolders.copy(selectedAtari2600SavesFolderUri = uri)
            "atari5200", "a5200" -> savesFolders.copy(selectedAtari5200SavesFolderUri = uri)
            "atari7800", "a7800" -> savesFolders.copy(selectedAtari7800SavesFolderUri = uri)
            "lynx", "atarilynx" -> savesFolders.copy(selectedAtariLynxSavesFolderUri = uri)
            "cps1" -> savesFolders.copy(selectedCps1SavesFolderUri = uri)
            "cps2" -> savesFolders.copy(selectedCps2SavesFolderUri = uri)
            "cps3" -> savesFolders.copy(selectedCps3SavesFolderUri = uri)
            "n64", "nintendo64" -> savesFolders.copy(selectedN64SavesFolderUri = uri)
            "psx", "playstation", "ps1" -> savesFolders.copy(selectedPsxSavesFolderUri = uri)
            "saturn", "sega_saturn", "segasaturn" -> savesFolders.copy(selectedSaturnSavesFolderUri = uri)
            "segacd", "scd", "megacd" -> savesFolders.copy(selectedSegaCdSavesFolderUri = uri)
            "dreamcast", "dc" -> savesFolders.copy(selectedDreamcastSavesFolderUri = uri)
            "nds", "ds", "nintendods", "nintendo_ds" -> savesFolders.copy(selectedNdsSavesFolderUri = uri)
            "n3ds", "3ds", "nintendo_3ds", "nintendo 3ds", "nintendo3ds" -> savesFolders.copy(selectedN3dsSavesFolderUri = uri)
            "neogeo", "ng" -> savesFolders.copy(selectedNeoGeoSavesFolderUri = uri)
            "neogeocd", "neocd" -> savesFolders.copy(selectedNeoGeoCdSavesFolderUri = uri)
            "naomi", "seganaomi", "sega_naomi" -> savesFolders.copy(selectedNaomiSavesFolderUri = uri)
            "naomi2", "naomi_2", "sega_naomi_2", "seganaomi2" -> savesFolders.copy(selectedNaomi2SavesFolderUri = uri)
            "atomiswave", "awave", "sammy_atomiswave" -> savesFolders.copy(selectedAtomiswaveSavesFolderUri = uri)
            "gc", "gamecube", "ngc" -> savesFolders.copy(selectedGcSavesFolderUri = uri)
            "gchd", "gamecube_hd", "gamecubehd", "gc_hd" -> savesFolders.copy(selectedGchdSavesFolderUri = uri)
            "triforce", "sega_triforce", "sega-triforce", "segatriforce", "namco_triforce" -> savesFolders.copy(selectedTriforceSavesFolderUri = uri)
            "wii", "nintendo_wii", "nintendowii", "rvl" -> savesFolders.copy(selectedWiiSavesFolderUri = uri)
            "psp", "sony_psp", "sony psp", "playstationportable", "playstation_portable" -> savesFolders.copy(selectedPspSavesFolderUri = uri)
            else -> savesFolders
        }
        return this.copy(savesFolders = updated)
    }

    fun updateCpuOverclock(sysTag: String, mult: Float): EmulatorState {
        val updated = when (sysTag.uppercase()) {
            "32X", "SEGA_32X" -> appSettings.copy(cpuOverclock32x = mult)
            "GB" -> appSettings.copy(cpuOverclockGb = mult)
            "GBC" -> appSettings.copy(cpuOverclockGbc = mult)
            "SNES", "SUPER_NINTENDO" -> appSettings.copy(cpuOverclockSnes = mult)
            "SNES_MSU1", "MSU1", "SNES_MSU" -> appSettings.copy(cpuOverclockSnesMsu1 = mult)
            "SATELLAVIEW", "BSX", "BS-X" -> appSettings.copy(cpuOverclockSatellaview = mult)
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> appSettings.copy(cpuOverclockSufami = mult)
            "SEGA_GENESIS", "GENESIS", "MD", "MEGADRIVE" -> appSettings.copy(cpuOverclockGenesis = mult)
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> appSettings.copy(cpuOverclockMegadriveMsu = mult)
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> appSettings.copy(cpuOverclockSegaCd = mult)
            "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> appSettings.copy(cpuOverclockSg1000 = mult)
            "SEGA_MASTER_SYSTEM", "SMS", "MASTER_SYSTEM" -> appSettings.copy(cpuOverclockMasterSystem = mult)
            "SEGA_GAME_GEAR", "GG", "GAME_GEAR" -> appSettings.copy(cpuOverclockGameGear = mult)
            "NES", "NINTENDO_NES", "FC" -> appSettings.copy(cpuOverclockNes = mult)
            "GBA", "GAME_BOY_ADVANCE", "AGB" -> appSettings.copy(cpuOverclockGba = mult)
            "PCE", "PC_ENGINE", "TURBOGRAFX" -> appSettings.copy(cpuOverclockPce = mult)
            "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> appSettings.copy(cpuOverclockPceCd = mult)
            "SGX", "SUPERGRAFX" -> appSettings.copy(cpuOverclockSgx = mult)
            "NGP", "NEO_GEO_POCKET" -> appSettings.copy(cpuOverclockNgp = mult)
            "NGPC", "NEO_GEO_POCKET_COLOR" -> appSettings.copy(cpuOverclockNgpc = mult)
            "WS", "WONDERSWAN" -> appSettings.copy(cpuOverclockWs = mult)
            "WSC", "WONDERSWAN_COLOR" -> appSettings.copy(cpuOverclockWsc = mult)
            "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> appSettings.copy(cpuOverclockAtari2600 = mult)
            "ATARI5200", "A5200", "ATARI 5200" -> appSettings.copy(cpuOverclockAtari5200 = mult)
            "ATARI7800", "A7800", "ATARI 7800" -> appSettings.copy(cpuOverclockAtari7800 = mult)
            "LYNX", "ATARILYNX", "ATARI LYNX" -> appSettings.copy(cpuOverclockAtariLynx = mult)
            "CPS1" -> appSettings.copy(cpuOverclockCps1 = mult)
            "CPS2" -> appSettings.copy(cpuOverclockCps2 = mult)
            "CPS3" -> appSettings.copy(cpuOverclockCps3 = mult)
            "NEOGEO", "NEO_GEO", "NG", "MVS", "AES" -> appSettings.copy(cpuOverclockNeoGeo = mult)
            "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NGCD" -> appSettings.copy(cpuOverclockNeoGeoCd = mult)
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "SEGA NAOMI" -> appSettings.copy(cpuOverclockNaomi = mult)
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> appSettings.copy(cpuOverclockNaomi2 = mult)
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "SAMMY ATOMISWAVE" -> appSettings.copy(cpuOverclockAtomiswave = mult)
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> appSettings.copy(cpuOverclockGc = mult)
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> appSettings.copy(cpuOverclockGchd = mult)
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> appSettings.copy(cpuOverclockTriforce = mult)
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> appSettings.copy(cpuOverclockWii = mult)
            "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> appSettings.copy(cpuOverclockPsx = mult)
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> appSettings.copy(cpuOverclockSaturn = mult)
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGADREAMCAST", "SEGA DREAMCAST" -> appSettings.copy(cpuOverclockDreamcast = mult)
            "N64", "NINTENDO64", "NINTENDO_64", "NINTENDO 64" -> appSettings.copy(cpuOverclockN64 = mult)
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> appSettings.copy(cpuOverclockNds = mult)
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS", "CITRA" -> appSettings.copy(cpuOverclockN3ds = mult)
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PLAYSTATION PORTABLE", "PPSSPP" -> appSettings.copy(cpuOverclockPsp = mult)
            else -> appSettings
        }
        return this.copy(appSettings = updated)
    }

    fun updatePreferredCore(sysTag: String, coreFile: String?): EmulatorState {
        val updated = when (sysTag.uppercase()) {
            "32X", "SEGA_32X" -> appSettings.copy(preferred32xCoreFile = coreFile)
            "GB" -> appSettings.copy(preferredGbCoreFile = coreFile)
            "GBC" -> appSettings.copy(preferredGbcCoreFile = coreFile)
            "SNES_MSU1", "MSU1", "SNES_MSU" -> appSettings.copy(preferredSnesMsu1CoreFile = coreFile)
            "SATELLAVIEW", "BSX", "BS-X" -> appSettings.copy(preferredSatellaviewCoreFile = coreFile)
            "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> appSettings.copy(preferredSufamiCoreFile = coreFile)
            "SNES" -> appSettings.copy(preferredSnesCoreFile = coreFile)
            "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MDPLUS", "MD+" -> appSettings.copy(preferredMegadriveMsuCoreFile = coreFile)
            "SEGA_GENESIS", "GENESIS", "MD" -> appSettings.copy(preferredGenesisCoreFile = coreFile)
            "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD" -> appSettings.copy(preferredSegaCdCoreFile = coreFile)
            "SG1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> appSettings.copy(preferredSg1000CoreFile = coreFile)
            "SEGA_MASTER_SYSTEM", "SMS", "MASTER_SYSTEM" -> appSettings.copy(preferredMasterSystemCoreFile = coreFile)
            "SEGA_GAME_GEAR", "GG", "GAME_GEAR" -> appSettings.copy(preferredGameGearCoreFile = coreFile)
            "NES", "NINTENDO_NES", "FAMICOM" -> appSettings.copy(preferredNesCoreFile = coreFile)
            "GBA", "GAME_BOY_ADVANCE" -> appSettings.copy(preferredGbaCoreFile = coreFile)
            "PCECD", "PCENGINECD", "PCE-CD", "PCE_CD", "TGCD", "TG-CD" -> appSettings.copy(preferredPceCdCoreFile = coreFile)
            "PCE", "PC_ENGINE", "TURBOGRAFX" -> appSettings.copy(preferredPceCoreFile = coreFile)
            "SGX", "SUPERGRAFX" -> appSettings.copy(preferredSgxCoreFile = coreFile)
            "NGP", "NEO_GEO_POCKET" -> appSettings.copy(preferredNgpCoreFile = coreFile)
            "NGPC" -> appSettings.copy(preferredNgpcCoreFile = coreFile)
            "WS", "WONDERSWAN" -> appSettings.copy(preferredWsCoreFile = coreFile)
            "WSC", "WONDERSWAN_COLOR" -> appSettings.copy(preferredWscCoreFile = coreFile)
            "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> appSettings.copy(preferredAtari2600CoreFile = coreFile)
            "ATARI5200", "A5200", "ATARI 5200" -> appSettings.copy(preferredAtari5200CoreFile = coreFile)
            "ATARI7800", "A7800", "ATARI 7800" -> appSettings.copy(preferredAtari7800CoreFile = coreFile)
            "LYNX", "ATARILYNX", "ATARI LYNX" -> appSettings.copy(preferredAtariLynxCoreFile = coreFile)
            "NEOGEO", "NG" -> appSettings.copy(preferredNeoGeoCoreFile = coreFile)
            "NEOGEOCD", "NEOCD" -> appSettings.copy(preferredNeoGeoCdCoreFile = coreFile)
            "NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> appSettings.copy(preferredNaomiCoreFile = coreFile)
            "NAOMI2", "NAOMI_2", "SEGA_NAOMI_2", "SEGANAOMI2" -> appSettings.copy(preferredNaomi2CoreFile = coreFile)
            "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" -> appSettings.copy(preferredAtomiswaveCoreFile = coreFile)
            "GC", "GAMECUBE", "NGC", "NINTENDO_GAMECUBE" -> appSettings.copy(preferredGcCoreFile = coreFile)
            "GCHD", "GAMECUBE_HD", "GAMECUBEHD", "GC_HD" -> appSettings.copy(preferredGchdCoreFile = coreFile)
            "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE", "NAMCO_TRIFORCE" -> appSettings.copy(preferredTriforceCoreFile = coreFile)
            "WII", "NINTENDO_WII", "NINTENDOWII", "RVL" -> appSettings.copy(preferredWiiCoreFile = coreFile)
            "N64", "NINTENDO64", "NINTENDO_64" -> appSettings.copy(preferredN64CoreFile = coreFile)
            "PSX", "PLAYSTATION", "PS1" -> appSettings.copy(preferredPsxCoreFile = coreFile)
            "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> appSettings.copy(preferredSaturnCoreFile = coreFile)
            "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST" -> appSettings.copy(preferredDreamcastCoreFile = coreFile)
            "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> appSettings.copy(preferredNdsCoreFile = coreFile)
            "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS" -> appSettings.copy(preferredN3dsCoreFile = coreFile)
            "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION_PORTABLE", "PPSSPP" -> appSettings.copy(preferredPspCoreFile = coreFile)
            else -> appSettings
        }
        return this.copy(appSettings = updated)
    }
}

data class SystemScrapeSummary(
    val systemName: String,
    val totalGames: Int,
    val completedGames: Int,
    val missingGames: List<MissingGameInfo>
)

data class MissingGameInfo(
    val gameTitle: String,
    val missingItems: List<String>
)

enum class StartGameMode {
    NORMAL,
    LOAD_SAVESTATE,
    FRESH_START,
    CONFIRMED_NORMAL
}

data class RomSavesStatus(
    val rom: RomItem,
    val hasSram: Boolean,
    val sramDate: String?,
    val latestSaveSlot: SaveSlotInfo?,
    val availableSlots: List<SaveSlotInfo>
)
