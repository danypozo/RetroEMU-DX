package com.example

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gameboy_preferences")

data class AppRomFolderSettings(
    val lastFolderUri: String? = null,
    val lastGbFolderUri: String? = null,
    val lastGbcFolderUri: String? = null,
    val lastSnesFolderUri: String? = null,
    val lastSnesMsu1FolderUri: String? = null,
    val lastSatellaviewFolderUri: String? = null,
    val lastSufamiFolderUri: String? = null,
    val lastSegaGenesisFolderUri: String? = null,
    val lastMegadriveMsuFolderUri: String? = null,
    val lastSegaMasterSystemFolderUri: String? = null,
    val lastSegaSg1000FolderUri: String? = null,
    val lastSegaGameGearFolderUri: String? = null,
    val lastNesFolderUri: String? = null,
    val lastGbaFolderUri: String? = null,
    val lastPceFolderUri: String? = null,
    val lastPceCdFolderUri: String? = null,
    val lastSgxFolderUri: String? = null,
    val lastNgpFolderUri: String? = null,
    val lastNgpcFolderUri: String? = null,
    val lastWsFolderUri: String? = null,
    val lastWscFolderUri: String? = null,
    val lastAtari2600FolderUri: String? = null,
    val lastAtari5200FolderUri: String? = null,
    val lastAtari7800FolderUri: String? = null,
    val lastAtariLynxFolderUri: String? = null,
    val lastN64FolderUri: String? = null,
    val lastPsxFolderUri: String? = null,
    val lastDreamcastFolderUri: String? = null,
    val lastSaturnFolderUri: String? = null,
    val lastNdsFolderUri: String? = null,
    val lastN3dsFolderUri: String? = null,
    val lastPspFolderUri: String? = null,
    val lastNeoGeoFolderUri: String? = null,
    val lastNeoGeoCdFolderUri: String? = null,
    val lastNaomiFolderUri: String? = null,
    val lastNaomi2FolderUri: String? = null,
    val lastAtomiswaveFolderUri: String? = null,
    val lastGcFolderUri: String? = null,
    val lastGchdFolderUri: String? = null,
    val lastTriforceFolderUri: String? = null,
    val lastWiiFolderUri: String? = null,
    val lastCoresFolderUri: String? = null,
    val lastSegacdFolderUri: String? = null,
    val last32xFolderUri: String? = null,
    val lastBiosFolderUri: String? = null,
    val lastBezelsFolderUri: String? = null
)

data class AppSaveFolderSettings(
    val lastGlobalSavesFolderUri: String? = null,
    val lastGbSavesFolderUri: String? = null,
    val lastGbcSavesFolderUri: String? = null,
    val lastSnesSavesFolderUri: String? = null,
    val lastSnesMsu1SavesFolderUri: String? = null,
    val lastSatellaviewSavesFolderUri: String? = null,
    val lastSufamiSavesFolderUri: String? = null,
    val lastGenesisSavesFolderUri: String? = null,
    val lastMegadriveMsuSavesFolderUri: String? = null,
    val lastMasterSystemSavesFolderUri: String? = null,
    val lastSg1000SavesFolderUri: String? = null,
    val lastGameGearSavesFolderUri: String? = null,
    val last32xSavesFolderUri: String? = null,
    val lastNesSavesFolderUri: String? = null,
    val lastGbaSavesFolderUri: String? = null,
    val lastPceSavesFolderUri: String? = null,
    val lastPceCdSavesFolderUri: String? = null,
    val lastSgxSavesFolderUri: String? = null,
    val lastNgpSavesFolderUri: String? = null,
    val lastNgpcSavesFolderUri: String? = null,
    val lastWsSavesFolderUri: String? = null,
    val lastWscSavesFolderUri: String? = null,
    val lastAtari2600SavesFolderUri: String? = null,
    val lastAtari5200SavesFolderUri: String? = null,
    val lastAtari7800SavesFolderUri: String? = null,
    val lastAtariLynxSavesFolderUri: String? = null,
    val lastCps1SavesFolderUri: String? = null,
    val lastCps2SavesFolderUri: String? = null,
    val lastCps3SavesFolderUri: String? = null,
    val lastN64SavesFolderUri: String? = null,
    val lastPsxSavesFolderUri: String? = null,
    val lastSaturnSavesFolderUri: String? = null,
    val lastSegaCdSavesFolderUri: String? = null,
    val lastDreamcastSavesFolderUri: String? = null,
    val lastNdsSavesFolderUri: String? = null,
    val lastN3dsSavesFolderUri: String? = null,
    val lastNeoGeoSavesFolderUri: String? = null,
    val lastNeoGeoCdSavesFolderUri: String? = null,
    val lastNaomiSavesFolderUri: String? = null,
    val lastNaomi2SavesFolderUri: String? = null,
    val lastAtomiswaveSavesFolderUri: String? = null,
    val lastGcSavesFolderUri: String? = null,
    val lastGchdSavesFolderUri: String? = null,
    val lastTriforceSavesFolderUri: String? = null,
    val lastWiiSavesFolderUri: String? = null,
    val lastPspSavesFolderUri: String? = null
)

data class AppSettings(
    val paletteId: Int = 0,
    val displayFilter: String = "LCD_GRID", // LCD_GRID, CRT_SCANLINES, CRT_CURVED, DMG_GHOSTING, BILINEAR_SMOOTH, CRISP_PIXEL
    val aspectRatioMode: String = "ORIGINAL_10_9", // ORIGINAL_10_9, CRT_4_3, SQUARE_1_1, FULL_SCREEN, INTEGER_SCALE
    val showBezel: Boolean = true,
    val bezelLoadingMode: String = "custom_first", // "custom_first" or "system_only"
    val showOsd: Boolean = false,
    val autoHideControlsWithGamepad: Boolean = false,
    val ignoredGamepadDevices: Set<String> = emptySet(),
    val cpuOverclockGb: Float = 1.0f,
    val cpuOverclockGbc: Float = 1.0f,
    val cpuOverclockSnes: Float = 1.0f,
    val cpuOverclockGenesis: Float = 1.0f,
    val cpuOverclockMasterSystem: Float = 1.0f,
    val cpuOverclockSg1000: Float = 1.0f,
    val cpuOverclockGameGear: Float = 1.0f,
    val cpuOverclock32x: Float = 1.0f,
    val cpuOverclockNes: Float = 1.0f,
    val cpuOverclockGba: Float = 1.0f,
    val cpuOverclockN64: Float = 1.0f,
    val cpuOverclockPsx: Float = 1.0f,
    val cpuOverclockDreamcast: Float = 1.0f,
    val cpuOverclockCps1: Float = 1.0f,
    val cpuOverclockCps2: Float = 1.0f,
    val cpuOverclockCps3: Float = 1.0f,
    val cpuOverclockPce: Float = 1.0f,
    val cpuOverclockSgx: Float = 1.0f,
    val cpuOverclockNgp: Float = 1.0f,
    val cpuOverclockNgpc: Float = 1.0f,
    val cpuOverclockWs: Float = 1.0f,
    val cpuOverclockWsc: Float = 1.0f,
    val cpuOverclockAtari2600: Float = 1.0f,
    val cpuOverclockAtari5200: Float = 1.0f,
    val cpuOverclockAtari7800: Float = 1.0f,
    val cpuOverclockAtariLynx: Float = 1.0f,
    val cpuOverclockSaturn: Float = 1.0f,
    val cpuOverclockNds: Float = 1.0f,
    val cpuOverclockNeoGeo: Float = 1.0f,
    val cpuOverclockNeoGeoCd: Float = 1.0f,
    val cpuOverclockNaomi: Float = 1.0f,
    val cpuOverclockNaomi2: Float = 1.0f,
    val cpuOverclockAtomiswave: Float = 1.0f,
    val cpuOverclockSnesMsu1: Float = 1.0f,
    val cpuOverclockSatellaview: Float = 1.0f,
    val cpuOverclockSufami: Float = 1.0f,
    val cpuOverclockSegaCd: Float = 1.0f,
    val cpuOverclockMegadriveMsu: Float = 1.0f,
    val cpuOverclockPceCd: Float = 1.0f,
    val cpuOverclockN3ds: Float = 1.0f,
    val cpuOverclockPsp: Float = 1.0f,
    val cpuOverclockGc: Float = 1.0f,
    val cpuOverclockGchd: Float = 1.0f,
    val cpuOverclockTriforce: Float = 1.0f,
    val cpuOverclockWii: Float = 1.0f,
    val turboMultiplier: Float = 2.5f,
    val rewindMultiplier: Float = 2.0f,
    val enableRewindHeavySystems: Boolean = false,
    val isMuted: Boolean = false,
    val saveSlot: Int = 1,
    val romFolderSettings: AppRomFolderSettings = AppRomFolderSettings(),
    val saveFolderSettings: AppSaveFolderSettings = AppSaveFolderSettings(),
    val selectedCoreFileName: String? = null,
    val lastCorePath: String? = null,
    val keyMappingJson: String? = null,
    val favoriteRoms: Set<String> = emptySet(),
    val userConfigFolderUri: String? = null,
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
    val preferredGbCoreFile: String? = "gambatte_libretro_android.so",
    val preferredGbcCoreFile: String? = "gambatte_libretro_android.so",
    val preferredSnesCoreFile: String? = "snes9x2010_libretro_android.so",
    val preferredSnesMsu1CoreFile: String? = "snes9x_libretro_android.so",
    val preferredSatellaviewCoreFile: String? = "snes9x_libretro_android.so",
    val preferredSufamiCoreFile: String? = "snes9x_libretro_android.so",
    val preferredGenesisCoreFile: String? = "genesis_plus_gx_libretro_android.so",
    val preferredMegadriveMsuCoreFile: String? = "genesis_plus_gx_libretro_android.so",
    val preferredMasterSystemCoreFile: String? = "gearsystem_libretro_android.so",
    val preferredSg1000CoreFile: String? = "gearsystem_libretro_android.so",
    val preferredGameGearCoreFile: String? = "gearsystem_libretro_android.so",
    val preferred32xCoreFile: String? = "picodrive_libretro_android.so",
    val preferredNesCoreFile: String? = "fceumm_libretro_android.so",
    val preferredGbaCoreFile: String? = "mgba_libretro_android.so",
    val preferredPceCoreFile: String? = "mednafen_pce_fast_libretro_android.so",
    val preferredPceCdCoreFile: String? = "mednafen_pce_fast_libretro_android.so",
    val preferredSgxCoreFile: String? = "mednafen_pce_fast_libretro_android.so",
    val preferredNgpCoreFile: String? = "mednafen_ngp_libretro_android.so",
    val preferredNgpcCoreFile: String? = "mednafen_ngp_libretro_android.so",
    val preferredWsCoreFile: String? = "mednafen_wswan_libretro_android.so",
    val preferredWscCoreFile: String? = "mednafen_wswan_libretro_android.so",
    val preferredAtari2600CoreFile: String? = "stella2014_libretro_android.so",
    val preferredAtari5200CoreFile: String? = "a5200_libretro_android.so",
    val preferredAtari7800CoreFile: String? = "prosystem_libretro_android.so",
    val preferredAtariLynxCoreFile: String? = "handy_libretro_android.so",
    val preferredN64CoreFile: String? = "parallel_n64_libretro_android.so",
    val preferredPsxCoreFile: String? = "pcsx_rearmed_libretro_android.so",
    val preferredDreamcastCoreFile: String? = "flycast_libretro_android.so",
    val dreamcastRegion: String = "Default",
    val dreamcastLanguage: String = "Spanish",
    val dreamcastBootToBios: Boolean = true,
    val preferredSaturnCoreFile: String? = "yabasanshiro_libretro_android.so",
    val saturnLanguage: String = "spanish",
    val biosLanguage: String = "spanish",
    val preferredSegaCdCoreFile: String? = "genesis_plus_gx_libretro_android.so",
    val preferredNdsCoreFile: String? = "melonds_libretro_android.so",
    val preferredN3dsCoreFile: String? = "citra_libretro_android.so",
    val n3dsLanguage: String = "spanish",
    val preferredPspCoreFile: String? = "ppsspp_libretro_android.so",
    val pspLanguage: String = "spanish",
    val preferredNeoGeoCoreFile: String? = "fbneo_libretro_android.so",
    val preferredNeoGeoCdCoreFile: String? = "neocd_libretro_android.so",
    val preferredNaomiCoreFile: String? = "flycast_libretro_android.so",
    val preferredNaomi2CoreFile: String? = "flycast_libretro_android.so",
    val preferredAtomiswaveCoreFile: String? = "flycast_libretro_android.so",
    val preferredGcCoreFile: String? = "dolphin_libretro_android.so",
    val preferredGchdCoreFile: String? = "dolphin_libretro_android.so",
    val preferredTriforceCoreFile: String? = "dolphin_libretro_android.so",
    val preferredWiiCoreFile: String? = "dolphin_libretro_android.so",
    val selectedPsxBios: String? = "scph5501.bin",
    val segaSixButtonLayout: Boolean = true,
    val cleanRomTitles: Boolean = true,
    val controlsOpacity: Float = 1.0f,
    val landscapeControlsOpacity: Float = 0.25f,
    val controlsScale: Float = 1.0f,
    val scraperFallbackRegion: String = "USA, Europe",
    val autoAcceptRecommendedBoxart: Boolean = true,
    val librarySortAscending: Boolean = true,
    val showRecentsTab: Boolean = true,
    val librarySystemSortMode: String = "DEFAULT", // "DEFAULT" or "RELEASE_YEAR"
    val recentRomsJson: String? = null,
    val autoDownloadBoxart: Boolean = false,
    val ignoredBoxartRoms: Set<String> = emptySet(),
    val scrapeIncludeBoxarts: Boolean = true,
    val scrapeIncludeWheels: Boolean = true,
    val scrapeIncludeVideos: Boolean = true,
    val scrapeIncludeDescriptions: Boolean = true,
    val scrapeIncludeBezels: Boolean = true,
    val scrapeOnlyMissingMedia: Boolean = true,
    val scrapeLanguage: String = "es",
    val addExternalLaunchesToRecents: Boolean = true,
    val screenRotation: Int = 0,
    val isOnboardingCompleted: Boolean = false,
    val romsRootPath: String? = null,
    val secondaryRomsRootPath: String? = null,
    val downloadBezelOnLaunch: Boolean = true,
    val showMarqueeInsteadOfName: Boolean = true,
    val disableMediaLoading: Boolean = false,
    val preloadLibrariesOnStartup: Boolean = true,
    val customBackgroundFileName: String = "AUTO",
    val selectedThemeName: String = "DEFAULT",
    val systemGameCountsJson: String? = null,
    val skipBiosBySystemJson: String? = null,
    val resolutionScaleBySystemJson: String? = null,
    val hapticEnabled: Boolean = true,
    val hapticIntensity: Float = 1.0f,
    val hasCompletedFirstRunScan: Boolean = false,
    val wiiSensorBarPosition: String = "bottom",
    val wiiControllerMode: String = "emulated",
    val perSystemKeyMappingJson: String? = null,
    val gcShowCStickOverlay: Boolean = true,
    val customControlsPositionsJson: String? = null,
    val customSystemFolderUris: Map<String, String> = emptyMap(),
    val screenOrientationMode: String = "DEVICE_LOCK", // "DEVICE_LOCK", "LANDSCAPE", "PORTRAIT"
    val lastDeviceOrientation: String = "PORTRAIT", // "LANDSCAPE" or "PORTRAIT"
    val raEnabled: Boolean = false,
    val raHardcoreMode: Boolean = false,
    val raTranslateSpanish: Boolean = true,
    val raUsername: String = "",
    val raPassword: String = "",
    val raToken: String = "",
    val raUserScore: Int = 0,
    val raSoftcoreScore: Int = 0
) {
    val lastFolderUri: String? get() = romFolderSettings.lastFolderUri
    val lastGbFolderUri: String? get() = romFolderSettings.lastGbFolderUri
    val lastGbcFolderUri: String? get() = romFolderSettings.lastGbcFolderUri
    val lastSnesFolderUri: String? get() = romFolderSettings.lastSnesFolderUri
    val lastSnesMsu1FolderUri: String? get() = romFolderSettings.lastSnesMsu1FolderUri
    val lastSatellaviewFolderUri: String? get() = romFolderSettings.lastSatellaviewFolderUri
    val lastSufamiFolderUri: String? get() = romFolderSettings.lastSufamiFolderUri
    val lastSegaGenesisFolderUri: String? get() = romFolderSettings.lastSegaGenesisFolderUri
    val lastMegadriveMsuFolderUri: String? get() = romFolderSettings.lastMegadriveMsuFolderUri
    val lastSegaMasterSystemFolderUri: String? get() = romFolderSettings.lastSegaMasterSystemFolderUri
    val lastSegaSg1000FolderUri: String? get() = romFolderSettings.lastSegaSg1000FolderUri
    val lastSegaGameGearFolderUri: String? get() = romFolderSettings.lastSegaGameGearFolderUri
    val lastNesFolderUri: String? get() = romFolderSettings.lastNesFolderUri
    val lastGbaFolderUri: String? get() = romFolderSettings.lastGbaFolderUri
    val lastPceFolderUri: String? get() = romFolderSettings.lastPceFolderUri
    val lastPceCdFolderUri: String? get() = romFolderSettings.lastPceCdFolderUri
    val lastSgxFolderUri: String? get() = romFolderSettings.lastSgxFolderUri
    val lastNgpFolderUri: String? get() = romFolderSettings.lastNgpFolderUri
    val lastNgpcFolderUri: String? get() = romFolderSettings.lastNgpcFolderUri
    val lastWsFolderUri: String? get() = romFolderSettings.lastWsFolderUri
    val lastWscFolderUri: String? get() = romFolderSettings.lastWscFolderUri
    val lastAtari2600FolderUri: String? get() = romFolderSettings.lastAtari2600FolderUri
    val lastAtari5200FolderUri: String? get() = romFolderSettings.lastAtari5200FolderUri
    val lastAtari7800FolderUri: String? get() = romFolderSettings.lastAtari7800FolderUri
    val lastAtariLynxFolderUri: String? get() = romFolderSettings.lastAtariLynxFolderUri
    val lastN64FolderUri: String? get() = romFolderSettings.lastN64FolderUri
    val lastPsxFolderUri: String? get() = romFolderSettings.lastPsxFolderUri
    val lastDreamcastFolderUri: String? get() = romFolderSettings.lastDreamcastFolderUri
    val lastSaturnFolderUri: String? get() = romFolderSettings.lastSaturnFolderUri
    val lastNdsFolderUri: String? get() = romFolderSettings.lastNdsFolderUri
    val lastN3dsFolderUri: String? get() = romFolderSettings.lastN3dsFolderUri
    val lastPspFolderUri: String? get() = romFolderSettings.lastPspFolderUri
    val lastNeoGeoFolderUri: String? get() = romFolderSettings.lastNeoGeoFolderUri
    val lastNeoGeoCdFolderUri: String? get() = romFolderSettings.lastNeoGeoCdFolderUri
    val lastNaomiFolderUri: String? get() = romFolderSettings.lastNaomiFolderUri
    val lastNaomi2FolderUri: String? get() = romFolderSettings.lastNaomi2FolderUri
    val lastAtomiswaveFolderUri: String? get() = romFolderSettings.lastAtomiswaveFolderUri
    val lastGcFolderUri: String? get() = romFolderSettings.lastGcFolderUri
    val lastGchdFolderUri: String? get() = romFolderSettings.lastGchdFolderUri
    val lastTriforceFolderUri: String? get() = romFolderSettings.lastTriforceFolderUri
    val lastWiiFolderUri: String? get() = romFolderSettings.lastWiiFolderUri
    val lastCoresFolderUri: String? get() = romFolderSettings.lastCoresFolderUri
    val lastSegacdFolderUri: String? get() = romFolderSettings.lastSegacdFolderUri
    val last32xFolderUri: String? get() = romFolderSettings.last32xFolderUri
    val lastBiosFolderUri: String? get() = romFolderSettings.lastBiosFolderUri
    val lastBezelsFolderUri: String? get() = romFolderSettings.lastBezelsFolderUri

    val lastGlobalSavesFolderUri: String? get() = saveFolderSettings.lastGlobalSavesFolderUri
    val lastGbSavesFolderUri: String? get() = saveFolderSettings.lastGbSavesFolderUri
    val lastGbcSavesFolderUri: String? get() = saveFolderSettings.lastGbcSavesFolderUri
    val lastSnesSavesFolderUri: String? get() = saveFolderSettings.lastSnesSavesFolderUri
    val lastSnesMsu1SavesFolderUri: String? get() = saveFolderSettings.lastSnesMsu1SavesFolderUri
    val lastSatellaviewSavesFolderUri: String? get() = saveFolderSettings.lastSatellaviewSavesFolderUri
    val lastSufamiSavesFolderUri: String? get() = saveFolderSettings.lastSufamiSavesFolderUri
    val lastGenesisSavesFolderUri: String? get() = saveFolderSettings.lastGenesisSavesFolderUri
    val lastMegadriveMsuSavesFolderUri: String? get() = saveFolderSettings.lastMegadriveMsuSavesFolderUri
    val lastMasterSystemSavesFolderUri: String? get() = saveFolderSettings.lastMasterSystemSavesFolderUri
    val lastSg1000SavesFolderUri: String? get() = saveFolderSettings.lastSg1000SavesFolderUri
    val lastGameGearSavesFolderUri: String? get() = saveFolderSettings.lastGameGearSavesFolderUri
    val last32xSavesFolderUri: String? get() = saveFolderSettings.last32xSavesFolderUri
    val lastNesSavesFolderUri: String? get() = saveFolderSettings.lastNesSavesFolderUri
    val lastGbaSavesFolderUri: String? get() = saveFolderSettings.lastGbaSavesFolderUri
    val lastPceSavesFolderUri: String? get() = saveFolderSettings.lastPceSavesFolderUri
    val lastPceCdSavesFolderUri: String? get() = saveFolderSettings.lastPceCdSavesFolderUri
    val lastSgxSavesFolderUri: String? get() = saveFolderSettings.lastSgxSavesFolderUri
    val lastNgpSavesFolderUri: String? get() = saveFolderSettings.lastNgpSavesFolderUri
    val lastNgpcSavesFolderUri: String? get() = saveFolderSettings.lastNgpcSavesFolderUri
    val lastWsSavesFolderUri: String? get() = saveFolderSettings.lastWsSavesFolderUri
    val lastWscSavesFolderUri: String? get() = saveFolderSettings.lastWscSavesFolderUri
    val lastAtari2600SavesFolderUri: String? get() = saveFolderSettings.lastAtari2600SavesFolderUri
    val lastAtari5200SavesFolderUri: String? get() = saveFolderSettings.lastAtari5200SavesFolderUri
    val lastAtari7800SavesFolderUri: String? get() = saveFolderSettings.lastAtari7800SavesFolderUri
    val lastAtariLynxSavesFolderUri: String? get() = saveFolderSettings.lastAtariLynxSavesFolderUri
    val lastCps1SavesFolderUri: String? get() = saveFolderSettings.lastCps1SavesFolderUri
    val lastCps2SavesFolderUri: String? get() = saveFolderSettings.lastCps2SavesFolderUri
    val lastCps3SavesFolderUri: String? get() = saveFolderSettings.lastCps3SavesFolderUri
    val lastN64SavesFolderUri: String? get() = saveFolderSettings.lastN64SavesFolderUri
    val lastPsxSavesFolderUri: String? get() = saveFolderSettings.lastPsxSavesFolderUri
    val lastSaturnSavesFolderUri: String? get() = saveFolderSettings.lastSaturnSavesFolderUri
    val lastSegaCdSavesFolderUri: String? get() = saveFolderSettings.lastSegaCdSavesFolderUri
    val lastDreamcastSavesFolderUri: String? get() = saveFolderSettings.lastDreamcastSavesFolderUri
    val lastNdsSavesFolderUri: String? get() = saveFolderSettings.lastNdsSavesFolderUri
    val lastN3dsSavesFolderUri: String? get() = saveFolderSettings.lastN3dsSavesFolderUri
    val lastNeoGeoSavesFolderUri: String? get() = saveFolderSettings.lastNeoGeoSavesFolderUri
    val lastNeoGeoCdSavesFolderUri: String? get() = saveFolderSettings.lastNeoGeoCdSavesFolderUri
    val lastNaomiSavesFolderUri: String? get() = saveFolderSettings.lastNaomiSavesFolderUri
    val lastNaomi2SavesFolderUri: String? get() = saveFolderSettings.lastNaomi2SavesFolderUri
    val lastAtomiswaveSavesFolderUri: String? get() = saveFolderSettings.lastAtomiswaveSavesFolderUri
    val lastGcSavesFolderUri: String? get() = saveFolderSettings.lastGcSavesFolderUri
    val lastGchdSavesFolderUri: String? get() = saveFolderSettings.lastGchdSavesFolderUri
    val lastTriforceSavesFolderUri: String? get() = saveFolderSettings.lastTriforceSavesFolderUri
    val lastWiiSavesFolderUri: String? get() = saveFolderSettings.lastWiiSavesFolderUri
    val lastPspSavesFolderUri: String? get() = saveFolderSettings.lastPspSavesFolderUri
}

class AppPreferences(private val context: Context) {

    companion object {
        val KEY_HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val KEY_HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val KEY_SKIP_BIOS_JSON = stringPreferencesKey("skip_bios_json")
        val KEY_RESOLUTION_SCALE_BY_SYSTEM_JSON = stringPreferencesKey("resolution_scale_by_system_json")
        val KEY_CUSTOM_BACKGROUND_FILE_NAME = stringPreferencesKey("custom_background_file_name")
        val KEY_SELECTED_THEME_NAME = stringPreferencesKey("selected_theme_name")
        val KEY_SYSTEM_GAME_COUNTS_JSON = stringPreferencesKey("system_game_counts_json")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_PALETTE_ID = intPreferencesKey("palette_id")
        val KEY_DISPLAY_FILTER = stringPreferencesKey("display_filter")
        val KEY_ASPECT_RATIO_MODE = stringPreferencesKey("aspect_ratio_mode")
        val KEY_SHOW_BEZEL = booleanPreferencesKey("show_bezel")
        val KEY_SHOW_OSD = booleanPreferencesKey("show_osd")
        val KEY_AUTO_HIDE_CONTROLS = booleanPreferencesKey("auto_hide_controls")
        val KEY_IGNORED_GAMEPAD_DEVICES = stringSetPreferencesKey("ignored_gamepad_devices")
        val KEY_SEGA_SIX_BUTTON_LAYOUT = booleanPreferencesKey("sega_six_button_layout")
        val KEY_CPU_OVERCLOCK_GB = floatPreferencesKey("cpu_overclock_gb")
        val KEY_CPU_OVERCLOCK_GBC = floatPreferencesKey("cpu_overclock_gbc")
        val KEY_CPU_OVERCLOCK_SNES = floatPreferencesKey("cpu_overclock_snes")
        val KEY_CPU_OVERCLOCK_GENESIS = floatPreferencesKey("cpu_overclock_genesis")
        val KEY_CPU_OVERCLOCK_MASTER_SYSTEM = floatPreferencesKey("cpu_overclock_master_system")
        val KEY_CPU_OVERCLOCK_SG1000 = floatPreferencesKey("cpu_overclock_sg1000")
        val KEY_CPU_OVERCLOCK_GAME_GEAR = floatPreferencesKey("cpu_overclock_game_gear")
        val KEY_CPU_OVERCLOCK_32X = floatPreferencesKey("cpu_overclock_32x")
        val KEY_CPU_OVERCLOCK_NES = floatPreferencesKey("cpu_overclock_nes")
        val KEY_CPU_OVERCLOCK_GBA = floatPreferencesKey("cpu_overclock_gba")
        val KEY_CPU_OVERCLOCK_N64 = floatPreferencesKey("cpu_overclock_n64")
        val KEY_CPU_OVERCLOCK_PSX = floatPreferencesKey("cpu_overclock_psx")
        val KEY_CPU_OVERCLOCK_DREAMCAST = floatPreferencesKey("cpu_overclock_dreamcast")
        val KEY_CPU_OVERCLOCK_SATURN = floatPreferencesKey("cpu_overclock_saturn")
        val KEY_CPU_OVERCLOCK_NDS = floatPreferencesKey("cpu_overclock_nds")
        val KEY_CPU_OVERCLOCK_CPS1 = floatPreferencesKey("cpu_overclock_cps1")
        val KEY_CPU_OVERCLOCK_CPS2 = floatPreferencesKey("cpu_overclock_cps2")
        val KEY_CPU_OVERCLOCK_CPS3 = floatPreferencesKey("cpu_overclock_cps3")
        val KEY_CPU_OVERCLOCK_NEOGEO = floatPreferencesKey("cpu_overclock_neogeo")
        val KEY_CPU_OVERCLOCK_NEOGEOCD = floatPreferencesKey("cpu_overclock_neogeocd")
        val KEY_CPU_OVERCLOCK_NAOMI = floatPreferencesKey("cpu_overclock_naomi")
        val KEY_CPU_OVERCLOCK_NAOMI2 = floatPreferencesKey("cpu_overclock_naomi2")
        val KEY_CPU_OVERCLOCK_ATOMISWAVE = floatPreferencesKey("cpu_overclock_atomiswave")
        val KEY_CPU_OVERCLOCK_GC = floatPreferencesKey("cpu_overclock_gc")
        val KEY_CPU_OVERCLOCK_GCHD = floatPreferencesKey("cpu_overclock_gchd")
        val KEY_CPU_OVERCLOCK_TRIFORCE = floatPreferencesKey("cpu_overclock_triforce")
        val KEY_CPU_OVERCLOCK_WII = floatPreferencesKey("cpu_overclock_wii")
        val KEY_CPU_OVERCLOCK_SNES_MSU1 = floatPreferencesKey("cpu_overclock_snes_msu1")
        val KEY_CPU_OVERCLOCK_SATELLAVIEW = floatPreferencesKey("cpu_overclock_satellaview")
        val KEY_CPU_OVERCLOCK_SUFAMI = floatPreferencesKey("cpu_overclock_sufami")
        val KEY_CPU_OVERCLOCK_SEGACD = floatPreferencesKey("cpu_overclock_segacd")
        val KEY_CPU_OVERCLOCK_MEGADRIVE_MSU = floatPreferencesKey("cpu_overclock_megadrive_msu")
        val KEY_CPU_OVERCLOCK_PCECD = floatPreferencesKey("cpu_overclock_pcecd")
        val KEY_CPU_OVERCLOCK_N3DS = floatPreferencesKey("cpu_overclock_n3ds")
        val KEY_CPU_OVERCLOCK_PSP = floatPreferencesKey("cpu_overclock_psp")
        val KEY_TURBO_MULTIPLIER = floatPreferencesKey("turbo_multiplier")
        val KEY_REWIND_MULTIPLIER = floatPreferencesKey("rewind_multiplier")
        val KEY_ENABLE_REWIND_HEAVY_SYSTEMS = booleanPreferencesKey("enable_rewind_heavy_systems")
        val KEY_MUTED = booleanPreferencesKey("is_muted")
        val KEY_SAVE_SLOT = intPreferencesKey("save_slot")
        val KEY_LAST_FOLDER_URI = stringPreferencesKey("last_folder_uri")
        val KEY_LAST_GB_FOLDER_URI = stringPreferencesKey("last_gb_folder_uri")
        val KEY_LAST_GBC_FOLDER_URI = stringPreferencesKey("last_gbc_folder_uri")
        val KEY_LAST_SNES_FOLDER_URI = stringPreferencesKey("last_snes_folder_uri")
        val KEY_LAST_SNES_MSU1_FOLDER_URI = stringPreferencesKey("last_snes_msu1_folder_uri")
        val KEY_LAST_SATELLAVIEW_FOLDER_URI = stringPreferencesKey("last_satellaview_folder_uri")
        val KEY_LAST_SUFAMI_FOLDER_URI = stringPreferencesKey("last_sufami_folder_uri")
        val KEY_LAST_SEGA_GENESIS_FOLDER_URI = stringPreferencesKey("last_sega_genesis_folder_uri")
        val KEY_LAST_MEGADRIVE_MSU_FOLDER_URI = stringPreferencesKey("last_megadrive_msu_folder_uri")
        val KEY_LAST_SEGA_MASTER_SYSTEM_FOLDER_URI = stringPreferencesKey("last_sega_master_system_folder_uri")
        val KEY_LAST_SEGA_SG1000_FOLDER_URI = stringPreferencesKey("last_sega_sg1000_folder_uri")
        val KEY_LAST_SEGA_GAME_GEAR_FOLDER_URI = stringPreferencesKey("last_sega_game_gear_folder_uri")
        val KEY_LAST_32X_FOLDER_URI = stringPreferencesKey("last_32x_folder_uri")
        val KEY_LAST_NES_FOLDER_URI = stringPreferencesKey("last_nes_folder_uri")
        val KEY_LAST_GBA_FOLDER_URI = stringPreferencesKey("last_gba_folder_uri")
        val KEY_LAST_PCE_FOLDER_URI = stringPreferencesKey("last_pce_folder_uri")
        val KEY_LAST_PCECD_FOLDER_URI = stringPreferencesKey("last_pcecd_folder_uri")
        val KEY_LAST_SGX_FOLDER_URI = stringPreferencesKey("last_sgx_folder_uri")
        val KEY_LAST_NGP_FOLDER_URI = stringPreferencesKey("last_ngp_folder_uri")
        val KEY_LAST_NGPC_FOLDER_URI = stringPreferencesKey("last_ngpc_folder_uri")
        val KEY_LAST_WS_FOLDER_URI = stringPreferencesKey("last_ws_folder_uri")
        val KEY_LAST_WSC_FOLDER_URI = stringPreferencesKey("last_wsc_folder_uri")
        val KEY_LAST_ATARI2600_FOLDER_URI = stringPreferencesKey("last_atari2600_folder_uri")
        val KEY_LAST_ATARI5200_FOLDER_URI = stringPreferencesKey("last_atari5200_folder_uri")
        val KEY_LAST_ATARI7800_FOLDER_URI = stringPreferencesKey("last_atari7800_folder_uri")
        val KEY_LAST_LYNX_FOLDER_URI = stringPreferencesKey("last_lynx_folder_uri")
        val KEY_LAST_N64_FOLDER_URI = stringPreferencesKey("last_n64_folder_uri")
        val KEY_LAST_PSX_FOLDER_URI = stringPreferencesKey("last_psx_folder_uri")
        val KEY_LAST_DREAMCAST_FOLDER_URI = stringPreferencesKey("last_dreamcast_folder_uri")
        val KEY_LAST_SATURN_FOLDER_URI = stringPreferencesKey("last_saturn_folder_uri")
        val KEY_LAST_NDS_FOLDER_URI = stringPreferencesKey("last_nds_folder_uri")
        val KEY_LAST_N3DS_FOLDER_URI = stringPreferencesKey("last_n3ds_folder_uri")
        val KEY_LAST_PSP_FOLDER_URI = stringPreferencesKey("last_psp_folder_uri")
        val KEY_LAST_NEOGEO_FOLDER_URI = stringPreferencesKey("last_neogeo_folder_uri")
        val KEY_LAST_NEOGEOCD_FOLDER_URI = stringPreferencesKey("last_neogeocd_folder_uri")
        val KEY_LAST_NAOMI_FOLDER_URI = stringPreferencesKey("last_naomi_folder_uri")
        val KEY_LAST_NAOMI2_FOLDER_URI = stringPreferencesKey("last_naomi2_folder_uri")
        val KEY_LAST_ATOMISWAVE_FOLDER_URI = stringPreferencesKey("last_atomiswave_folder_uri")
        val KEY_LAST_GC_FOLDER_URI = stringPreferencesKey("last_gc_folder_uri")
        val KEY_LAST_GCHD_FOLDER_URI = stringPreferencesKey("last_gchd_folder_uri")
        val KEY_LAST_TRIFORCE_FOLDER_URI = stringPreferencesKey("last_triforce_folder_uri")
        val KEY_LAST_WII_FOLDER_URI = stringPreferencesKey("last_wii_folder_uri")
        val KEY_LAST_BIOS_FOLDER_URI = stringPreferencesKey("last_bios_folder_uri")
        val KEY_LAST_CORES_FOLDER_URI = stringPreferencesKey("last_cores_folder_uri")
        val KEY_SELECTED_CORE_FILE_NAME = stringPreferencesKey("selected_core_file_name")
        val KEY_SELECTED_PSX_BIOS = stringPreferencesKey("selected_psx_bios")
        val KEY_LAST_CORE_PATH = stringPreferencesKey("last_core_path")
        val KEY_KEY_MAPPING_JSON = stringPreferencesKey("key_mapping_json")
        val KEY_FAVORITE_ROMS = stringSetPreferencesKey("favorite_roms")
        val KEY_USER_CONFIG_FOLDER_URI = stringPreferencesKey("user_config_folder_uri")
        val KEY_MENU_BUTTON_KEY_CODE = intPreferencesKey("menu_button_key_code")
        val KEY_HOTKEY_BUTTON_KEY_CODE = intPreferencesKey("hotkey_button_key_code")
        val KEY_HOTKEY_MAPPINGS_JSON = stringPreferencesKey("hotkey_mappings_json")
        val KEY_SCREEN_SCALE = floatPreferencesKey("screen_scale")
        val KEY_SCREEN_SCALE_X = floatPreferencesKey("screen_scale_x")
        val KEY_SCREEN_SCALE_Y = floatPreferencesKey("screen_scale_y")
        val KEY_BEZEL_SCALE_X = floatPreferencesKey("bezel_scale_x")
        val KEY_BEZEL_SCALE_Y = floatPreferencesKey("bezel_scale_y")
        val KEY_SCREEN_OFFSET_X = floatPreferencesKey("screen_offset_x")
        val KEY_SCREEN_OFFSET_Y = floatPreferencesKey("screen_offset_y")
        val KEY_PREFERRED_GB_CORE_FILE = stringPreferencesKey("preferred_gb_core_file")
        val KEY_PREFERRED_GBC_CORE_FILE = stringPreferencesKey("preferred_gbc_core_file")
        val KEY_PREFERRED_SNES_CORE_FILE = stringPreferencesKey("preferred_snes_core_file")
        val KEY_PREFERRED_SNES_MSU1_CORE_FILE = stringPreferencesKey("preferred_snes_msu1_core_file")
        val KEY_PREFERRED_SATELLAVIEW_CORE_FILE = stringPreferencesKey("preferred_satellaview_core_file")
        val KEY_PREFERRED_SUFAMI_CORE_FILE = stringPreferencesKey("preferred_sufami_core_file")
        val KEY_PREFERRED_GENESIS_CORE_FILE = stringPreferencesKey("preferred_genesis_core_file")
        val KEY_PREFERRED_MEGADRIVE_MSU_CORE_FILE = stringPreferencesKey("preferred_megadrive_msu_core_file")
        val KEY_PREFERRED_MASTER_SYSTEM_CORE_FILE = stringPreferencesKey("preferred_master_system_core_file")
        val KEY_PREFERRED_SG1000_CORE_FILE = stringPreferencesKey("preferred_sg1000_core_file")
        val KEY_PREFERRED_GAME_GEAR_CORE_FILE = stringPreferencesKey("preferred_game_gear_core_file")
        val KEY_PREFERRED_32X_CORE_FILE = stringPreferencesKey("preferred_32x_core_file")
        val KEY_PREFERRED_NES_CORE_FILE = stringPreferencesKey("preferred_nes_core_file")
        val KEY_PREFERRED_GBA_CORE_FILE = stringPreferencesKey("preferred_gba_core_file")
        val KEY_PREFERRED_PCE_CORE_FILE = stringPreferencesKey("preferred_pce_core_file")
        val KEY_PREFERRED_PCECD_CORE_FILE = stringPreferencesKey("preferred_pcecd_core_file")
        val KEY_PREFERRED_SGX_CORE_FILE = stringPreferencesKey("preferred_sgx_core_file")
        val KEY_PREFERRED_NGP_CORE_FILE = stringPreferencesKey("preferred_ngp_core_file")
        val KEY_PREFERRED_NGPC_CORE_FILE = stringPreferencesKey("preferred_ngpc_core_file")
        val KEY_PREFERRED_WS_CORE_FILE = stringPreferencesKey("preferred_ws_core_file")
        val KEY_PREFERRED_WSC_CORE_FILE = stringPreferencesKey("preferred_wsc_core_file")
        val KEY_PREFERRED_ATARI2600_CORE_FILE = stringPreferencesKey("preferred_atari2600_core_file")
        val KEY_PREFERRED_ATARI5200_CORE_FILE = stringPreferencesKey("preferred_atari5200_core_file")
        val KEY_PREFERRED_ATARI7800_CORE_FILE = stringPreferencesKey("preferred_atari7800_core_file")
        val KEY_PREFERRED_LYNX_CORE_FILE = stringPreferencesKey("preferred_lynx_core_file")
        val KEY_PREFERRED_N64_CORE_FILE = stringPreferencesKey("preferred_n64_core_file")
        val KEY_PREFERRED_PSX_CORE_FILE = stringPreferencesKey("preferred_psx_core_file")
        val KEY_PREFERRED_DREAMCAST_CORE_FILE = stringPreferencesKey("preferred_dreamcast_core_file")
        val KEY_PREFERRED_SATURN_CORE_FILE = stringPreferencesKey("preferred_saturn_core_file")
        val KEY_PREFERRED_SEGACD_CORE_FILE = stringPreferencesKey("preferred_segacd_core_file")
        val KEY_PREFERRED_NDS_CORE_FILE = stringPreferencesKey("preferred_nds_core_file")
        val KEY_PREFERRED_N3DS_CORE_FILE = stringPreferencesKey("preferred_n3ds_core_file")
        val KEY_PREFERRED_PSP_CORE_FILE = stringPreferencesKey("preferred_psp_core_file")
        val KEY_PREFERRED_NEOGEO_CORE_FILE = stringPreferencesKey("preferred_neogeo_core_file")
        val KEY_PREFERRED_NEOGEOCD_CORE_FILE = stringPreferencesKey("preferred_neogeocd_core_file_v2")
        val KEY_PREFERRED_NAOMI_CORE_FILE = stringPreferencesKey("preferred_naomi_core_file")
        val KEY_PREFERRED_NAOMI2_CORE_FILE = stringPreferencesKey("preferred_naomi2_core_file")
        val KEY_PREFERRED_ATOMISWAVE_CORE_FILE = stringPreferencesKey("preferred_atomiswave_core_file")
        val KEY_PREFERRED_GC_CORE_FILE = stringPreferencesKey("preferred_gc_core_file")
        val KEY_PREFERRED_GCHD_CORE_FILE = stringPreferencesKey("preferred_gchd_core_file")
        val KEY_PREFERRED_TRIFORCE_CORE_FILE = stringPreferencesKey("preferred_triforce_core_file")
        val KEY_PREFERRED_WII_CORE_FILE = stringPreferencesKey("preferred_wii_core_file")
        val KEY_LAST_SEGACD_FOLDER_URI = stringPreferencesKey("last_segacd_folder_uri")
        val KEY_CLEAN_ROM_TITLES = booleanPreferencesKey("clean_rom_titles")
        val KEY_RECENT_ROMS_JSON = stringPreferencesKey("recent_roms_json")
        val KEY_LAST_GLOBAL_SAVES_FOLDER_URI = stringPreferencesKey("last_global_saves_folder_uri")
        val KEY_LAST_GB_SAVES_FOLDER_URI = stringPreferencesKey("last_gb_saves_folder_uri")
        val KEY_LAST_GBC_SAVES_FOLDER_URI = stringPreferencesKey("last_gbc_saves_folder_uri")
        val KEY_LAST_SNES_SAVES_FOLDER_URI = stringPreferencesKey("last_snes_saves_folder_uri")
        val KEY_LAST_SNES_MSU1_SAVES_FOLDER_URI = stringPreferencesKey("last_snes_msu1_saves_folder_uri")
        val KEY_LAST_SATELLAVIEW_SAVES_FOLDER_URI = stringPreferencesKey("last_satellaview_saves_folder_uri")
        val KEY_LAST_SUFAMI_SAVES_FOLDER_URI = stringPreferencesKey("last_sufami_saves_folder_uri")
        val KEY_LAST_GENESIS_SAVES_FOLDER_URI = stringPreferencesKey("last_genesis_saves_folder_uri")
        val KEY_LAST_MEGADRIVE_MSU_SAVES_FOLDER_URI = stringPreferencesKey("last_megadrive_msu_saves_folder_uri")
        val KEY_LAST_SMS_SAVES_FOLDER_URI = stringPreferencesKey("last_sms_saves_folder_uri")
        val KEY_LAST_SG1000_SAVES_FOLDER_URI = stringPreferencesKey("last_sg1000_saves_folder_uri")
        val KEY_LAST_GG_SAVES_FOLDER_URI = stringPreferencesKey("last_gg_saves_folder_uri")
        val KEY_LAST_32X_SAVES_FOLDER_URI = stringPreferencesKey("last_32x_saves_folder_uri")
        val KEY_LAST_NES_SAVES_FOLDER_URI = stringPreferencesKey("last_nes_saves_folder_uri")
        val KEY_LAST_GBA_SAVES_FOLDER_URI = stringPreferencesKey("last_gba_saves_folder_uri")
        val KEY_LAST_PCE_SAVES_FOLDER_URI = stringPreferencesKey("last_pce_saves_folder_uri")
        val KEY_LAST_PCECD_SAVES_FOLDER_URI = stringPreferencesKey("last_pcecd_saves_folder_uri")
        val KEY_LAST_SGX_SAVES_FOLDER_URI = stringPreferencesKey("last_sgx_saves_folder_uri")
        val KEY_LAST_NGP_SAVES_FOLDER_URI = stringPreferencesKey("last_ngp_saves_folder_uri")
        val KEY_LAST_NGPC_SAVES_FOLDER_URI = stringPreferencesKey("last_ngpc_saves_folder_uri")
        val KEY_LAST_WS_SAVES_FOLDER_URI = stringPreferencesKey("last_ws_saves_folder_uri")
        val KEY_LAST_WSC_SAVES_FOLDER_URI = stringPreferencesKey("last_wsc_saves_folder_uri")
        val KEY_LAST_ATARI2600_SAVES_FOLDER_URI = stringPreferencesKey("last_atari2600_saves_folder_uri")
        val KEY_LAST_ATARI5200_SAVES_FOLDER_URI = stringPreferencesKey("last_atari5200_saves_folder_uri")
        val KEY_LAST_ATARI7800_SAVES_FOLDER_URI = stringPreferencesKey("last_atari7800_saves_folder_uri")
        val KEY_LAST_LYNX_SAVES_FOLDER_URI = stringPreferencesKey("last_lynx_saves_folder_uri")
        val KEY_LAST_CPS1_SAVES_FOLDER_URI = stringPreferencesKey("last_cps1_saves_folder_uri")
        val KEY_LAST_CPS2_SAVES_FOLDER_URI = stringPreferencesKey("last_cps2_saves_folder_uri")
        val KEY_LAST_CPS3_SAVES_FOLDER_URI = stringPreferencesKey("last_cps3_saves_folder_uri")
        val KEY_LAST_N64_SAVES_FOLDER_URI = stringPreferencesKey("last_n64_saves_folder_uri")
        val KEY_LAST_PSX_SAVES_FOLDER_URI = stringPreferencesKey("last_psx_saves_folder_uri")
        val KEY_LAST_SATURN_SAVES_FOLDER_URI = stringPreferencesKey("last_saturn_saves_folder_uri")
        val KEY_LAST_SEGACD_SAVES_FOLDER_URI = stringPreferencesKey("last_segacd_saves_folder_uri")
        val KEY_LAST_DREAMCAST_SAVES_FOLDER_URI = stringPreferencesKey("last_dreamcast_saves_folder_uri")
        val KEY_LAST_NDS_SAVES_FOLDER_URI = stringPreferencesKey("last_nds_saves_folder_uri")
        val KEY_LAST_N3DS_SAVES_FOLDER_URI = stringPreferencesKey("last_n3ds_saves_folder_uri")
        val KEY_LAST_NEOGEO_SAVES_FOLDER_URI = stringPreferencesKey("last_neogeo_saves_folder_uri")
        val KEY_LAST_NEOGEOCD_SAVES_FOLDER_URI = stringPreferencesKey("last_neogeocd_saves_folder_uri")
        val KEY_LAST_NAOMI_SAVES_FOLDER_URI = stringPreferencesKey("last_naomi_saves_folder_uri")
        val KEY_LAST_NAOMI2_SAVES_FOLDER_URI = stringPreferencesKey("last_naomi2_saves_folder_uri")
        val KEY_LAST_ATOMISWAVE_SAVES_FOLDER_URI = stringPreferencesKey("last_atomiswave_saves_folder_uri")
        val KEY_LAST_GC_SAVES_FOLDER_URI = stringPreferencesKey("last_gc_saves_folder_uri")
        val KEY_LAST_GCHD_SAVES_FOLDER_URI = stringPreferencesKey("last_gchd_saves_folder_uri")
        val KEY_LAST_TRIFORCE_SAVES_FOLDER_URI = stringPreferencesKey("last_triforce_saves_folder_uri")
        val KEY_LAST_WII_SAVES_FOLDER_URI = stringPreferencesKey("last_wii_saves_folder_uri")
        val KEY_LAST_PSP_SAVES_FOLDER_URI = stringPreferencesKey("last_psp_saves_folder_uri")
        val KEY_CPU_OVERCLOCK_PCE = floatPreferencesKey("cpu_overclock_pce")
        val KEY_CPU_OVERCLOCK_SGX = floatPreferencesKey("cpu_overclock_sgx")
        val KEY_CPU_OVERCLOCK_NGP = floatPreferencesKey("cpu_overclock_ngp")
        val KEY_CPU_OVERCLOCK_NGPC = floatPreferencesKey("cpu_overclock_ngpc")
        val KEY_CPU_OVERCLOCK_WS = floatPreferencesKey("cpu_overclock_ws")
        val KEY_CPU_OVERCLOCK_WSC = floatPreferencesKey("cpu_overclock_wsc")
        val KEY_CPU_OVERCLOCK_ATARI2600 = floatPreferencesKey("cpu_overclock_atari2600")
        val KEY_CPU_OVERCLOCK_ATARI5200 = floatPreferencesKey("cpu_overclock_atari5200")
        val KEY_CPU_OVERCLOCK_ATARI7800 = floatPreferencesKey("cpu_overclock_atari7800")
        val KEY_CPU_OVERCLOCK_ATARI_LYNX = floatPreferencesKey("cpu_overclock_atari_lynx")
        val KEY_CONTROLS_OPACITY = floatPreferencesKey("controls_opacity")
        val KEY_LANDSCAPE_CONTROLS_OPACITY = floatPreferencesKey("landscape_controls_opacity")
        val KEY_CONTROLS_SCALE = floatPreferencesKey("controls_scale")
        val KEY_SCRAPER_FALLBACK_REGION = stringPreferencesKey("scraper_fallback_region")
        val KEY_AUTO_ACCEPT_RECOMMENDED_BOXART = booleanPreferencesKey("auto_accept_recommended_boxart")
        val KEY_LIBRARY_SORT_ASCENDING = booleanPreferencesKey("library_sort_ascending")
        val KEY_SHOW_RECENTS_TAB = booleanPreferencesKey("show_recents_tab")
        val KEY_LIBRARY_SYSTEM_SORT_MODE = stringPreferencesKey("library_system_sort_mode")
        val KEY_AUTO_DOWNLOAD_BOXART = booleanPreferencesKey("auto_download_boxart")
        val KEY_IGNORED_BOXART_ROMS = stringSetPreferencesKey("ignored_boxart_roms")
        val KEY_SCRAPE_INCLUDE_BOXARTS = booleanPreferencesKey("scrape_include_boxarts")
        val KEY_SCRAPE_INCLUDE_WHEELS = booleanPreferencesKey("scrape_include_wheels")
        val KEY_SCRAPE_INCLUDE_VIDEOS = booleanPreferencesKey("scrape_include_videos")
        val KEY_SCRAPE_INCLUDE_DESCRIPTIONS = booleanPreferencesKey("scrape_include_descriptions")
        val KEY_SCRAPE_INCLUDE_BEZELS = booleanPreferencesKey("scrape_include_bezels")
        val KEY_SCRAPE_ONLY_MISSING_MEDIA = booleanPreferencesKey("scrape_only_missing_media")
        val KEY_SCRAPE_LANGUAGE = stringPreferencesKey("scrape_language")
        val KEY_BEZEL_LOADING_MODE = stringPreferencesKey("bezel_loading_mode")
        val KEY_LAST_BEZELS_FOLDER_URI = stringPreferencesKey("last_bezels_folder_uri")
        val KEY_ADD_EXTERNAL_LAUNCHES_TO_RECENTS = booleanPreferencesKey("add_external_launches_to_recents")
        val KEY_SCREEN_ROTATION = intPreferencesKey("screen_rotation")
        val KEY_ROMS_ROOT_PATH = stringPreferencesKey("roms_root_path")
        val KEY_SECONDARY_ROMS_ROOT_PATH = stringPreferencesKey("secondary_roms_root_path")
        val KEY_DOWNLOAD_BEZEL_ON_LAUNCH = booleanPreferencesKey("download_bezel_on_launch")
        val KEY_SHOW_MARQUEE_INSTEAD_OF_NAME = booleanPreferencesKey("show_marquee_instead_of_name")
        val KEY_DISABLE_MEDIA_LOADING = booleanPreferencesKey("disable_media_loading")
        val KEY_PRELOAD_LIBRARIES_ON_STARTUP = booleanPreferencesKey("preload_libraries_on_startup")
        val KEY_SATURN_LANGUAGE = stringPreferencesKey("saturn_language")
        val KEY_BIOS_LANGUAGE = stringPreferencesKey("bios_language")
        val KEY_N3DS_LANGUAGE = stringPreferencesKey("n3ds_language")
        val KEY_PSP_LANGUAGE = stringPreferencesKey("psp_language")
        val KEY_DREAMCAST_REGION = stringPreferencesKey("dreamcast_region")
        val KEY_DREAMCAST_LANGUAGE = stringPreferencesKey("dreamcast_language")
        val KEY_DREAMCAST_BOOT_TO_BIOS = booleanPreferencesKey("dreamcast_boot_to_bios")
        val KEY_HAS_COMPLETED_FIRST_RUN_SCAN = booleanPreferencesKey("has_completed_first_run_scan")
        val KEY_WII_SENSOR_BAR_POSITION = stringPreferencesKey("wii_sensor_bar_position")
        val KEY_WII_CONTROLLER_MODE = stringPreferencesKey("wii_controller_mode")
        val KEY_PER_SYSTEM_KEY_MAPPING_JSON = stringPreferencesKey("per_system_key_mapping_json")
        val KEY_GC_SHOW_CSTICK_OVERLAY = booleanPreferencesKey("gc_show_cstick_overlay")
        val KEY_CUSTOM_CONTROLS_POSITIONS_JSON = stringPreferencesKey("custom_controls_positions_json")
        val KEY_CUSTOM_SYSTEM_FOLDERS_JSON = stringPreferencesKey("custom_system_folders_json")
        val KEY_SCREEN_ORIENTATION_MODE = stringPreferencesKey("screen_orientation_mode")
        val KEY_LAST_DEVICE_ORIENTATION = stringPreferencesKey("last_device_orientation")
        val KEY_RA_ENABLED = booleanPreferencesKey("ra_enabled")
        val KEY_RA_HARDCORE = booleanPreferencesKey("ra_hardcore")
        val KEY_RA_TRANSLATE_ES = booleanPreferencesKey("ra_translate_es")
        val KEY_RA_USERNAME = stringPreferencesKey("ra_username")
        val KEY_RA_PASSWORD = stringPreferencesKey("ra_password")
        val KEY_RA_TOKEN = stringPreferencesKey("ra_token")
        val KEY_RA_USER_SCORE = intPreferencesKey("ra_user_score")
        val KEY_RA_SOFTCORE_SCORE = intPreferencesKey("ra_softcore_score")

        private const val SYNC_ORIENTATION_PREFS = "retroemu_orientation_sync"

        fun saveSyncOrientationSettings(
            context: Context,
            mode: String? = null,
            lastOrientation: String? = null
        ) {
            try {
                val sp = context.getSharedPreferences(SYNC_ORIENTATION_PREFS, Context.MODE_PRIVATE)
                sp.edit().apply {
                    if (mode != null) putString("screen_orientation_mode", mode)
                    if (lastOrientation != null) putString("last_device_orientation", lastOrientation)
                    apply()
                }
            } catch (_: Exception) {}
        }
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { pref ->
        val legacyFolder = pref[KEY_LAST_FOLDER_URI]
        val gbFolder = pref[KEY_LAST_GB_FOLDER_URI] ?: legacyFolder
        val gbcFolder = pref[KEY_LAST_GBC_FOLDER_URI]
        val snesFolder = pref[KEY_LAST_SNES_FOLDER_URI]
        val snesMsu1Folder = pref[KEY_LAST_SNES_MSU1_FOLDER_URI]
        val satellaviewFolder = pref[KEY_LAST_SATELLAVIEW_FOLDER_URI]
        val sufamiFolder = pref[KEY_LAST_SUFAMI_FOLDER_URI]
        val genesisFolder = pref[KEY_LAST_SEGA_GENESIS_FOLDER_URI]
        val megadriveMsuFolder = pref[KEY_LAST_MEGADRIVE_MSU_FOLDER_URI]
        val smsFolder = pref[KEY_LAST_SEGA_MASTER_SYSTEM_FOLDER_URI]
        val sg1000Folder = pref[KEY_LAST_SEGA_SG1000_FOLDER_URI]
        val ggFolder = pref[KEY_LAST_SEGA_GAME_GEAR_FOLDER_URI]
        val sega32xFolder = pref[KEY_LAST_32X_FOLDER_URI]
        val nesFolder = pref[KEY_LAST_NES_FOLDER_URI]
        val gbaFolder = pref[KEY_LAST_GBA_FOLDER_URI]
        val customFoldersMap: Map<String, String> = try {
            val jsonStr = pref[KEY_CUSTOM_SYSTEM_FOLDERS_JSON]
            if (jsonStr.isNullOrBlank()) {
                emptyMap()
            } else {
                val obj = org.json.JSONObject(jsonStr)
                val map = mutableMapOf<String, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "")
                    if (v.isNotBlank()) {
                        map[SystemPathResolver.normalizeSystemId(k)] = v
                    }
                }
                map
            }
        } catch (_: Exception) {
            emptyMap()
        }

        AppSettings(
            paletteId = pref[KEY_PALETTE_ID] ?: 0,
            displayFilter = pref[KEY_DISPLAY_FILTER] ?: "LCD_GRID",
            aspectRatioMode = pref[KEY_ASPECT_RATIO_MODE] ?: "ORIGINAL_10_9",
            showBezel = pref[KEY_SHOW_BEZEL] ?: true,
            bezelLoadingMode = pref[KEY_BEZEL_LOADING_MODE] ?: "custom_first",
            showOsd = pref[KEY_SHOW_OSD] ?: false,
            autoHideControlsWithGamepad = pref[KEY_AUTO_HIDE_CONTROLS] ?: false,
            ignoredGamepadDevices = pref[KEY_IGNORED_GAMEPAD_DEVICES] ?: emptySet(),
            cpuOverclockGb = pref[KEY_CPU_OVERCLOCK_GB] ?: 1.0f,
            cpuOverclockGbc = pref[KEY_CPU_OVERCLOCK_GBC] ?: 1.0f,
            cpuOverclockSnes = pref[KEY_CPU_OVERCLOCK_SNES] ?: 1.0f,
            cpuOverclockGenesis = pref[KEY_CPU_OVERCLOCK_GENESIS] ?: 1.0f,
            cpuOverclockMasterSystem = pref[KEY_CPU_OVERCLOCK_MASTER_SYSTEM] ?: 1.0f,
            cpuOverclockSg1000 = pref[KEY_CPU_OVERCLOCK_SG1000] ?: 1.0f,
            cpuOverclockGameGear = pref[KEY_CPU_OVERCLOCK_GAME_GEAR] ?: 1.0f,
            cpuOverclock32x = pref[KEY_CPU_OVERCLOCK_32X] ?: 1.0f,
            cpuOverclockNes = pref[KEY_CPU_OVERCLOCK_NES] ?: 1.0f,
            cpuOverclockGba = pref[KEY_CPU_OVERCLOCK_GBA] ?: 1.0f,
            cpuOverclockN64 = pref[KEY_CPU_OVERCLOCK_N64] ?: 1.0f,
            cpuOverclockPsx = pref[KEY_CPU_OVERCLOCK_PSX] ?: 1.0f,
            cpuOverclockDreamcast = pref[KEY_CPU_OVERCLOCK_DREAMCAST] ?: 1.0f,
            cpuOverclockCps1 = pref[KEY_CPU_OVERCLOCK_CPS1] ?: 1.0f,
            cpuOverclockCps2 = pref[KEY_CPU_OVERCLOCK_CPS2] ?: 1.0f,
            cpuOverclockCps3 = pref[KEY_CPU_OVERCLOCK_CPS3] ?: 1.0f,
            cpuOverclockPce = pref[KEY_CPU_OVERCLOCK_PCE] ?: 1.0f,
            cpuOverclockSgx = pref[KEY_CPU_OVERCLOCK_SGX] ?: 1.0f,
            cpuOverclockNgpc = pref[KEY_CPU_OVERCLOCK_NGPC] ?: 1.0f,
            cpuOverclockNgp = pref[KEY_CPU_OVERCLOCK_NGP] ?: 1.0f,
            cpuOverclockWs = pref[KEY_CPU_OVERCLOCK_WS] ?: 1.0f,
            cpuOverclockWsc = pref[KEY_CPU_OVERCLOCK_WSC] ?: 1.0f,
            cpuOverclockAtari2600 = pref[KEY_CPU_OVERCLOCK_ATARI2600] ?: 1.0f,
            cpuOverclockAtari5200 = pref[KEY_CPU_OVERCLOCK_ATARI5200] ?: 1.0f,
            cpuOverclockAtari7800 = pref[KEY_CPU_OVERCLOCK_ATARI7800] ?: 1.0f,
            cpuOverclockAtariLynx = pref[KEY_CPU_OVERCLOCK_ATARI_LYNX] ?: 1.0f,
            cpuOverclockSaturn = pref[KEY_CPU_OVERCLOCK_SATURN] ?: 1.0f,
            cpuOverclockNds = pref[KEY_CPU_OVERCLOCK_NDS] ?: 1.0f,
            cpuOverclockNeoGeo = pref[KEY_CPU_OVERCLOCK_NEOGEO] ?: 1.0f,
            cpuOverclockNeoGeoCd = pref[KEY_CPU_OVERCLOCK_NEOGEOCD] ?: 1.0f,
            cpuOverclockNaomi = pref[KEY_CPU_OVERCLOCK_NAOMI] ?: 1.0f,
            cpuOverclockNaomi2 = pref[KEY_CPU_OVERCLOCK_NAOMI2] ?: 1.0f,
            cpuOverclockAtomiswave = pref[KEY_CPU_OVERCLOCK_ATOMISWAVE] ?: 1.0f,
            cpuOverclockGc = pref[KEY_CPU_OVERCLOCK_GC] ?: 1.0f,
            cpuOverclockGchd = pref[KEY_CPU_OVERCLOCK_GCHD] ?: 1.0f,
            cpuOverclockTriforce = pref[KEY_CPU_OVERCLOCK_TRIFORCE] ?: 1.0f,
            cpuOverclockWii = pref[KEY_CPU_OVERCLOCK_WII] ?: 1.0f,
            cpuOverclockSnesMsu1 = pref[KEY_CPU_OVERCLOCK_SNES_MSU1] ?: pref[KEY_CPU_OVERCLOCK_SNES] ?: 1.0f,
            cpuOverclockSatellaview = pref[KEY_CPU_OVERCLOCK_SATELLAVIEW] ?: pref[KEY_CPU_OVERCLOCK_SNES] ?: 1.0f,
            cpuOverclockSufami = pref[KEY_CPU_OVERCLOCK_SUFAMI] ?: pref[KEY_CPU_OVERCLOCK_SNES] ?: 1.0f,
            cpuOverclockSegaCd = pref[KEY_CPU_OVERCLOCK_SEGACD] ?: pref[KEY_CPU_OVERCLOCK_GENESIS] ?: 1.0f,
            cpuOverclockMegadriveMsu = pref[KEY_CPU_OVERCLOCK_MEGADRIVE_MSU] ?: pref[KEY_CPU_OVERCLOCK_GENESIS] ?: 1.0f,
            cpuOverclockPceCd = pref[KEY_CPU_OVERCLOCK_PCECD] ?: pref[KEY_CPU_OVERCLOCK_PCE] ?: 1.0f,
            cpuOverclockN3ds = pref[KEY_CPU_OVERCLOCK_N3DS] ?: 1.0f,
            cpuOverclockPsp = pref[KEY_CPU_OVERCLOCK_PSP] ?: 1.0f,
            turboMultiplier = pref[KEY_TURBO_MULTIPLIER] ?: 2.5f,
            rewindMultiplier = pref[KEY_REWIND_MULTIPLIER] ?: 2.0f,
            enableRewindHeavySystems = pref[KEY_ENABLE_REWIND_HEAVY_SYSTEMS] ?: false,
            isMuted = pref[KEY_MUTED] ?: false,
            saveSlot = pref[KEY_SAVE_SLOT] ?: 1,
            romFolderSettings = AppRomFolderSettings(
                lastFolderUri = legacyFolder,
                lastGbFolderUri = gbFolder,
                lastGbcFolderUri = gbcFolder,
                lastSnesFolderUri = snesFolder,
                lastSnesMsu1FolderUri = snesMsu1Folder,
                lastSatellaviewFolderUri = satellaviewFolder,
                lastSufamiFolderUri = sufamiFolder,
                lastSegaGenesisFolderUri = genesisFolder,
                lastMegadriveMsuFolderUri = megadriveMsuFolder,
                lastSegaMasterSystemFolderUri = smsFolder,
                lastSegaSg1000FolderUri = sg1000Folder,
                lastSegaGameGearFolderUri = ggFolder,
                lastNesFolderUri = nesFolder,
                lastGbaFolderUri = gbaFolder,
                lastPceFolderUri = pref[KEY_LAST_PCE_FOLDER_URI],
                lastPceCdFolderUri = pref[KEY_LAST_PCECD_FOLDER_URI],
                lastSgxFolderUri = pref[KEY_LAST_SGX_FOLDER_URI],
                lastNgpFolderUri = pref[KEY_LAST_NGP_FOLDER_URI],
                lastNgpcFolderUri = pref[KEY_LAST_NGPC_FOLDER_URI],
                lastWsFolderUri = pref[KEY_LAST_WS_FOLDER_URI],
                lastWscFolderUri = pref[KEY_LAST_WSC_FOLDER_URI],
                lastAtari2600FolderUri = pref[KEY_LAST_ATARI2600_FOLDER_URI],
                lastAtari5200FolderUri = pref[KEY_LAST_ATARI5200_FOLDER_URI],
                lastAtari7800FolderUri = pref[KEY_LAST_ATARI7800_FOLDER_URI],
                lastAtariLynxFolderUri = pref[KEY_LAST_LYNX_FOLDER_URI],
                lastN64FolderUri = pref[KEY_LAST_N64_FOLDER_URI],
                lastPsxFolderUri = pref[KEY_LAST_PSX_FOLDER_URI],
                lastDreamcastFolderUri = pref[KEY_LAST_DREAMCAST_FOLDER_URI],
                lastSaturnFolderUri = pref[KEY_LAST_SATURN_FOLDER_URI],
                lastNdsFolderUri = pref[KEY_LAST_NDS_FOLDER_URI],
                lastN3dsFolderUri = pref[KEY_LAST_N3DS_FOLDER_URI],
                lastPspFolderUri = pref[KEY_LAST_PSP_FOLDER_URI],
                lastNeoGeoFolderUri = pref[KEY_LAST_NEOGEO_FOLDER_URI],
                lastNeoGeoCdFolderUri = pref[KEY_LAST_NEOGEOCD_FOLDER_URI],
                lastNaomiFolderUri = pref[KEY_LAST_NAOMI_FOLDER_URI],
                lastNaomi2FolderUri = pref[KEY_LAST_NAOMI2_FOLDER_URI],
                lastAtomiswaveFolderUri = pref[KEY_LAST_ATOMISWAVE_FOLDER_URI],
                lastGcFolderUri = pref[KEY_LAST_GC_FOLDER_URI],
                lastGchdFolderUri = pref[KEY_LAST_GCHD_FOLDER_URI],
                lastTriforceFolderUri = pref[KEY_LAST_TRIFORCE_FOLDER_URI],
                lastWiiFolderUri = pref[KEY_LAST_WII_FOLDER_URI],
                lastCoresFolderUri = pref[KEY_LAST_CORES_FOLDER_URI],
                lastSegacdFolderUri = pref[KEY_LAST_SEGACD_FOLDER_URI],
                last32xFolderUri = sega32xFolder,
                lastBiosFolderUri = pref[KEY_LAST_BIOS_FOLDER_URI],
                lastBezelsFolderUri = pref[KEY_LAST_BEZELS_FOLDER_URI]
            ),
            saveFolderSettings = AppSaveFolderSettings(
                lastGlobalSavesFolderUri = pref[KEY_LAST_GLOBAL_SAVES_FOLDER_URI],
                lastGbSavesFolderUri = pref[KEY_LAST_GB_SAVES_FOLDER_URI],
                lastGbcSavesFolderUri = pref[KEY_LAST_GBC_SAVES_FOLDER_URI],
                lastSnesSavesFolderUri = pref[KEY_LAST_SNES_SAVES_FOLDER_URI],
                lastSnesMsu1SavesFolderUri = pref[KEY_LAST_SNES_MSU1_SAVES_FOLDER_URI],
                lastSatellaviewSavesFolderUri = pref[KEY_LAST_SATELLAVIEW_SAVES_FOLDER_URI],
                lastSufamiSavesFolderUri = pref[KEY_LAST_SUFAMI_SAVES_FOLDER_URI],
                lastGenesisSavesFolderUri = pref[KEY_LAST_GENESIS_SAVES_FOLDER_URI],
                lastMegadriveMsuSavesFolderUri = pref[KEY_LAST_MEGADRIVE_MSU_SAVES_FOLDER_URI],
                lastMasterSystemSavesFolderUri = pref[KEY_LAST_SMS_SAVES_FOLDER_URI],
                lastSg1000SavesFolderUri = pref[KEY_LAST_SG1000_SAVES_FOLDER_URI],
                lastGameGearSavesFolderUri = pref[KEY_LAST_GG_SAVES_FOLDER_URI],
                last32xSavesFolderUri = pref[KEY_LAST_32X_SAVES_FOLDER_URI],
                lastNesSavesFolderUri = pref[KEY_LAST_NES_SAVES_FOLDER_URI],
                lastGbaSavesFolderUri = pref[KEY_LAST_GBA_SAVES_FOLDER_URI],
                lastPceSavesFolderUri = pref[KEY_LAST_PCE_SAVES_FOLDER_URI],
                lastPceCdSavesFolderUri = pref[KEY_LAST_PCECD_SAVES_FOLDER_URI],
                lastSgxSavesFolderUri = pref[KEY_LAST_SGX_SAVES_FOLDER_URI],
                lastNgpSavesFolderUri = pref[KEY_LAST_NGP_SAVES_FOLDER_URI],
                lastNgpcSavesFolderUri = pref[KEY_LAST_NGPC_SAVES_FOLDER_URI],
                lastWsSavesFolderUri = pref[KEY_LAST_WS_SAVES_FOLDER_URI],
                lastWscSavesFolderUri = pref[KEY_LAST_WSC_SAVES_FOLDER_URI],
                lastAtari2600SavesFolderUri = pref[KEY_LAST_ATARI2600_SAVES_FOLDER_URI],
                lastAtari5200SavesFolderUri = pref[KEY_LAST_ATARI5200_SAVES_FOLDER_URI],
                lastAtari7800SavesFolderUri = pref[KEY_LAST_ATARI7800_SAVES_FOLDER_URI],
                lastAtariLynxSavesFolderUri = pref[KEY_LAST_LYNX_SAVES_FOLDER_URI],
                lastCps1SavesFolderUri = pref[KEY_LAST_CPS1_SAVES_FOLDER_URI],
                lastCps2SavesFolderUri = pref[KEY_LAST_CPS2_SAVES_FOLDER_URI],
                lastCps3SavesFolderUri = pref[KEY_LAST_CPS3_SAVES_FOLDER_URI],
                lastN64SavesFolderUri = pref[KEY_LAST_N64_SAVES_FOLDER_URI],
                lastPsxSavesFolderUri = pref[KEY_LAST_PSX_SAVES_FOLDER_URI],
                lastSaturnSavesFolderUri = pref[KEY_LAST_SATURN_SAVES_FOLDER_URI],
                lastSegaCdSavesFolderUri = pref[KEY_LAST_SEGACD_SAVES_FOLDER_URI],
                lastDreamcastSavesFolderUri = pref[KEY_LAST_DREAMCAST_SAVES_FOLDER_URI],
                lastNdsSavesFolderUri = pref[KEY_LAST_NDS_SAVES_FOLDER_URI],
                lastN3dsSavesFolderUri = pref[KEY_LAST_N3DS_SAVES_FOLDER_URI],
                lastNeoGeoSavesFolderUri = pref[KEY_LAST_NEOGEO_SAVES_FOLDER_URI],
                lastNeoGeoCdSavesFolderUri = pref[KEY_LAST_NEOGEOCD_SAVES_FOLDER_URI],
                lastNaomiSavesFolderUri = pref[KEY_LAST_NAOMI_SAVES_FOLDER_URI],
                lastNaomi2SavesFolderUri = pref[KEY_LAST_NAOMI2_SAVES_FOLDER_URI],
                lastAtomiswaveSavesFolderUri = pref[KEY_LAST_ATOMISWAVE_SAVES_FOLDER_URI],
                lastGcSavesFolderUri = pref[KEY_LAST_GC_SAVES_FOLDER_URI],
                lastGchdSavesFolderUri = pref[KEY_LAST_GCHD_SAVES_FOLDER_URI],
                lastTriforceSavesFolderUri = pref[KEY_LAST_TRIFORCE_SAVES_FOLDER_URI],
                lastWiiSavesFolderUri = pref[KEY_LAST_WII_SAVES_FOLDER_URI],
                lastPspSavesFolderUri = pref[KEY_LAST_PSP_SAVES_FOLDER_URI]
            ),
            selectedCoreFileName = pref[KEY_SELECTED_CORE_FILE_NAME],
            lastCorePath = pref[KEY_LAST_CORE_PATH],
            keyMappingJson = pref[KEY_KEY_MAPPING_JSON],
            favoriteRoms = pref[KEY_FAVORITE_ROMS] ?: emptySet(),
            userConfigFolderUri = pref[KEY_USER_CONFIG_FOLDER_URI],
            menuButtonKeyCode = pref[KEY_MENU_BUTTON_KEY_CODE] ?: 0,
            hotkeyButtonKeyCode = pref[KEY_HOTKEY_BUTTON_KEY_CODE] ?: android.view.KeyEvent.KEYCODE_BUTTON_SELECT,
            hotkeyMappingsJson = pref[KEY_HOTKEY_MAPPINGS_JSON],
            screenScale = pref[KEY_SCREEN_SCALE] ?: 1.0f,
            screenScaleX = pref[KEY_SCREEN_SCALE_X] ?: 1.0f,
            screenScaleY = pref[KEY_SCREEN_SCALE_Y] ?: 1.0f,
            bezelScaleX = pref[KEY_BEZEL_SCALE_X] ?: 1.0f,
            bezelScaleY = pref[KEY_BEZEL_SCALE_Y] ?: 1.0f,
            screenOffsetX = pref[KEY_SCREEN_OFFSET_X] ?: 0f,
            screenOffsetY = pref[KEY_SCREEN_OFFSET_Y] ?: 0f,
            preferredGbCoreFile = pref[KEY_PREFERRED_GB_CORE_FILE] ?: "gambatte_libretro_android.so",
            preferredGbcCoreFile = pref[KEY_PREFERRED_GBC_CORE_FILE] ?: "gambatte_libretro_android.so",
            preferredSnesCoreFile = pref[KEY_PREFERRED_SNES_CORE_FILE] ?: "snes9x2010_libretro_android.so",
            preferredSnesMsu1CoreFile = pref[KEY_PREFERRED_SNES_MSU1_CORE_FILE] ?: "snes9x_libretro_android.so",
            preferredSatellaviewCoreFile = pref[KEY_PREFERRED_SATELLAVIEW_CORE_FILE] ?: "snes9x_libretro_android.so",
            preferredSufamiCoreFile = pref[KEY_PREFERRED_SUFAMI_CORE_FILE] ?: "snes9x_libretro_android.so",
            preferredGenesisCoreFile = pref[KEY_PREFERRED_GENESIS_CORE_FILE] ?: "genesis_plus_gx_libretro_android.so",
            preferredMegadriveMsuCoreFile = pref[KEY_PREFERRED_MEGADRIVE_MSU_CORE_FILE] ?: "genesis_plus_gx_libretro_android.so",
            preferredMasterSystemCoreFile = pref[KEY_PREFERRED_MASTER_SYSTEM_CORE_FILE] ?: "gearsystem_libretro_android.so",
            preferredSg1000CoreFile = pref[KEY_PREFERRED_SG1000_CORE_FILE] ?: "gearsystem_libretro_android.so",
            preferredGameGearCoreFile = pref[KEY_PREFERRED_GAME_GEAR_CORE_FILE] ?: "gearsystem_libretro_android.so",
            preferred32xCoreFile = pref[KEY_PREFERRED_32X_CORE_FILE] ?: "picodrive_libretro_android.so",
            preferredNesCoreFile = pref[KEY_PREFERRED_NES_CORE_FILE] ?: "fceumm_libretro_android.so",
            preferredGbaCoreFile = pref[KEY_PREFERRED_GBA_CORE_FILE] ?: "mgba_libretro_android.so",
            preferredPceCoreFile = pref[KEY_PREFERRED_PCE_CORE_FILE] ?: "mednafen_pce_fast_libretro_android.so",
            preferredPceCdCoreFile = pref[KEY_PREFERRED_PCECD_CORE_FILE] ?: "mednafen_pce_fast_libretro_android.so",
            preferredSgxCoreFile = pref[KEY_PREFERRED_SGX_CORE_FILE] ?: "mednafen_pce_fast_libretro_android.so",
            preferredNgpCoreFile = pref[KEY_PREFERRED_NGP_CORE_FILE] ?: "mednafen_ngp_libretro_android.so",
            preferredNgpcCoreFile = pref[KEY_PREFERRED_NGPC_CORE_FILE] ?: "mednafen_ngp_libretro_android.so",
            preferredWsCoreFile = pref[KEY_PREFERRED_WS_CORE_FILE] ?: "mednafen_wswan_libretro_android.so",
            preferredWscCoreFile = pref[KEY_PREFERRED_WSC_CORE_FILE] ?: "mednafen_wswan_libretro_android.so",
            preferredAtari2600CoreFile = pref[KEY_PREFERRED_ATARI2600_CORE_FILE] ?: "stella2014_libretro_android.so",
            preferredAtari5200CoreFile = pref[KEY_PREFERRED_ATARI5200_CORE_FILE] ?: "a5200_libretro_android.so",
            preferredAtari7800CoreFile = pref[KEY_PREFERRED_ATARI7800_CORE_FILE] ?: "prosystem_libretro_android.so",
            preferredAtariLynxCoreFile = pref[KEY_PREFERRED_LYNX_CORE_FILE] ?: "handy_libretro_android.so",
            preferredN64CoreFile = pref[KEY_PREFERRED_N64_CORE_FILE] ?: "parallel_n64_libretro_android.so",
            preferredPsxCoreFile = pref[KEY_PREFERRED_PSX_CORE_FILE] ?: "pcsx_rearmed_libretro_android.so",
            preferredDreamcastCoreFile = pref[KEY_PREFERRED_DREAMCAST_CORE_FILE] ?: "flycast_libretro_android.so",
            dreamcastRegion = pref[KEY_DREAMCAST_REGION] ?: "Default",
            dreamcastLanguage = pref[KEY_DREAMCAST_LANGUAGE] ?: "Spanish",
            dreamcastBootToBios = pref[KEY_DREAMCAST_BOOT_TO_BIOS] ?: true,
            preferredSaturnCoreFile = pref[KEY_PREFERRED_SATURN_CORE_FILE] ?: "yabasanshiro_libretro_android.so",
            saturnLanguage = pref[KEY_SATURN_LANGUAGE] ?: "spanish",
            biosLanguage = pref[KEY_BIOS_LANGUAGE] ?: "spanish",
            preferredSegaCdCoreFile = pref[KEY_PREFERRED_SEGACD_CORE_FILE] ?: "genesis_plus_gx_libretro_android.so",
            preferredNdsCoreFile = pref[KEY_PREFERRED_NDS_CORE_FILE] ?: "melonds_libretro_android.so",
            preferredN3dsCoreFile = pref[KEY_PREFERRED_N3DS_CORE_FILE] ?: "citra_libretro_android.so",
            n3dsLanguage = pref[KEY_N3DS_LANGUAGE] ?: "spanish",
            preferredPspCoreFile = pref[KEY_PREFERRED_PSP_CORE_FILE] ?: "ppsspp_libretro_android.so",
            pspLanguage = pref[KEY_PSP_LANGUAGE] ?: "spanish",
            preferredNeoGeoCoreFile = pref[KEY_PREFERRED_NEOGEO_CORE_FILE] ?: "fbneo_libretro_android.so",
            preferredNeoGeoCdCoreFile = pref[KEY_PREFERRED_NEOGEOCD_CORE_FILE] ?: "neocd_libretro_android.so",
            preferredNaomiCoreFile = pref[KEY_PREFERRED_NAOMI_CORE_FILE] ?: "flycast_libretro_android.so",
            preferredNaomi2CoreFile = pref[KEY_PREFERRED_NAOMI2_CORE_FILE] ?: "flycast_libretro_android.so",
            preferredAtomiswaveCoreFile = pref[KEY_PREFERRED_ATOMISWAVE_CORE_FILE] ?: "flycast_libretro_android.so",
            preferredGcCoreFile = pref[KEY_PREFERRED_GC_CORE_FILE] ?: "dolphin_libretro_android.so",
            preferredGchdCoreFile = pref[KEY_PREFERRED_GCHD_CORE_FILE] ?: "dolphin_libretro_android.so",
            preferredTriforceCoreFile = pref[KEY_PREFERRED_TRIFORCE_CORE_FILE] ?: "dolphin_libretro_android.so",
            preferredWiiCoreFile = pref[KEY_PREFERRED_WII_CORE_FILE] ?: "dolphin_libretro_android.so",
            selectedPsxBios = pref[KEY_SELECTED_PSX_BIOS] ?: "scph5501.bin",
            segaSixButtonLayout = pref[KEY_SEGA_SIX_BUTTON_LAYOUT] ?: true,
            cleanRomTitles = pref[KEY_CLEAN_ROM_TITLES] ?: true,
            controlsOpacity = pref[KEY_CONTROLS_OPACITY] ?: 1.0f,
            landscapeControlsOpacity = pref[KEY_LANDSCAPE_CONTROLS_OPACITY] ?: 0.25f,
            controlsScale = pref[KEY_CONTROLS_SCALE] ?: 1.0f,
            scraperFallbackRegion = pref[KEY_SCRAPER_FALLBACK_REGION] ?: "USA, Europe",
            autoAcceptRecommendedBoxart = pref[KEY_AUTO_ACCEPT_RECOMMENDED_BOXART] ?: true,
            librarySortAscending = pref[KEY_LIBRARY_SORT_ASCENDING] ?: true,
            showRecentsTab = pref[KEY_SHOW_RECENTS_TAB] ?: true,
            librarySystemSortMode = pref[KEY_LIBRARY_SYSTEM_SORT_MODE] ?: "DEFAULT",
            recentRomsJson = pref[KEY_RECENT_ROMS_JSON],
            autoDownloadBoxart = pref[KEY_AUTO_DOWNLOAD_BOXART] ?: false,
            ignoredBoxartRoms = pref[KEY_IGNORED_BOXART_ROMS] ?: emptySet(),
            scrapeIncludeBoxarts = pref[KEY_SCRAPE_INCLUDE_BOXARTS] ?: true,
            scrapeIncludeWheels = pref[KEY_SCRAPE_INCLUDE_WHEELS] ?: true,
            scrapeIncludeVideos = pref[KEY_SCRAPE_INCLUDE_VIDEOS] ?: true,
            scrapeIncludeDescriptions = pref[KEY_SCRAPE_INCLUDE_DESCRIPTIONS] ?: true,
            scrapeIncludeBezels = pref[KEY_SCRAPE_INCLUDE_BEZELS] ?: true,
            scrapeOnlyMissingMedia = pref[KEY_SCRAPE_ONLY_MISSING_MEDIA] ?: true,
            scrapeLanguage = pref[KEY_SCRAPE_LANGUAGE] ?: "es",
            addExternalLaunchesToRecents = pref[KEY_ADD_EXTERNAL_LAUNCHES_TO_RECENTS] ?: true,
            screenRotation = pref[KEY_SCREEN_ROTATION] ?: 0,
            isOnboardingCompleted = pref[KEY_ONBOARDING_COMPLETED] ?: false,
            romsRootPath = pref[KEY_ROMS_ROOT_PATH],
            secondaryRomsRootPath = pref[KEY_SECONDARY_ROMS_ROOT_PATH],
            downloadBezelOnLaunch = pref[KEY_DOWNLOAD_BEZEL_ON_LAUNCH] ?: true,
            showMarqueeInsteadOfName = pref[KEY_SHOW_MARQUEE_INSTEAD_OF_NAME] ?: true,
            disableMediaLoading = pref[KEY_DISABLE_MEDIA_LOADING] ?: false,
            preloadLibrariesOnStartup = pref[KEY_PRELOAD_LIBRARIES_ON_STARTUP] ?: true,
            customBackgroundFileName = pref[KEY_CUSTOM_BACKGROUND_FILE_NAME] ?: "AUTO",
            selectedThemeName = pref[KEY_SELECTED_THEME_NAME] ?: "DEFAULT",
            systemGameCountsJson = pref[KEY_SYSTEM_GAME_COUNTS_JSON],
            skipBiosBySystemJson = pref[KEY_SKIP_BIOS_JSON],
            resolutionScaleBySystemJson = pref[KEY_RESOLUTION_SCALE_BY_SYSTEM_JSON],
            hapticEnabled = pref[KEY_HAPTIC_ENABLED] ?: true,
            hapticIntensity = pref[KEY_HAPTIC_INTENSITY] ?: 1.0f,
            hasCompletedFirstRunScan = pref[KEY_HAS_COMPLETED_FIRST_RUN_SCAN] ?: false,
            wiiSensorBarPosition = pref[KEY_WII_SENSOR_BAR_POSITION] ?: "bottom",
            wiiControllerMode = pref[KEY_WII_CONTROLLER_MODE] ?: "emulated",
            perSystemKeyMappingJson = pref[KEY_PER_SYSTEM_KEY_MAPPING_JSON],
            gcShowCStickOverlay = pref[KEY_GC_SHOW_CSTICK_OVERLAY] ?: true,
            customControlsPositionsJson = pref[KEY_CUSTOM_CONTROLS_POSITIONS_JSON],
            customSystemFolderUris = customFoldersMap,
            screenOrientationMode = (pref[KEY_SCREEN_ORIENTATION_MODE] ?: "DEVICE_LOCK").let {
                if (it == "REMEMBER" || it == "AUTO") "DEVICE_LOCK" else it
            },
            lastDeviceOrientation = pref[KEY_LAST_DEVICE_ORIENTATION] ?: "PORTRAIT",
            raEnabled = pref[KEY_RA_ENABLED] ?: false,
            raHardcoreMode = pref[KEY_RA_HARDCORE] ?: false,
            raTranslateSpanish = pref[KEY_RA_TRANSLATE_ES] ?: true,
            raUsername = pref[KEY_RA_USERNAME] ?: "",
            raPassword = pref[KEY_RA_PASSWORD] ?: "",
            raToken = pref[KEY_RA_TOKEN] ?: "",
            raUserScore = pref[KEY_RA_USER_SCORE] ?: 0,
            raSoftcoreScore = pref[KEY_RA_SOFTCORE_SCORE] ?: 0
        )
    }

    suspend fun setHasCompletedFirstRunScan(completed: Boolean) {
        context.dataStore.edit { pref -> pref[KEY_HAS_COMPLETED_FIRST_RUN_SCAN] = completed }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.dataStore.edit { pref -> pref[KEY_HAPTIC_ENABLED] = enabled }
    }

    suspend fun setHapticIntensity(intensity: Float) {
        context.dataStore.edit { pref -> pref[KEY_HAPTIC_INTENSITY] = intensity }
    }

    suspend fun setCustomBackgroundFileName(name: String) {
        context.dataStore.edit { it[KEY_CUSTOM_BACKGROUND_FILE_NAME] = name }
    }

    suspend fun setDisableMediaLoading(disabled: Boolean) {
        context.dataStore.edit { it[KEY_DISABLE_MEDIA_LOADING] = disabled }
    }

    suspend fun setPreloadLibrariesOnStartup(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PRELOAD_LIBRARIES_ON_STARTUP] = enabled }
    }

    suspend fun setSelectedThemeName(name: String) {
        context.dataStore.edit { it[KEY_SELECTED_THEME_NAME] = name }
    }

    private fun getSystemCountsCacheFile(): File = File(context.filesDir, "system_game_counts.json")

    fun loadSystemGameCountsFromFile(): Map<String, Int> {
        return try {
            val file = getSystemCountsCacheFile()
            if (!file.exists() || !file.isFile || file.length() == 0L) return emptyMap()
            val json = org.json.JSONObject(file.readText(Charsets.UTF_8))
            val result = HashMap<String, Int>(json.length())
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result[key] = json.optInt(key, 0)
            }
            result
        } catch (e: Exception) {
            Log.w("AppPreferences", "Error reading system_game_counts.json cache", e)
            emptyMap()
        }
    }

    suspend fun saveSystemGameCounts(counts: Map<String, Int>) {
        try {
            val json = org.json.JSONObject()
            counts.forEach { (k, v) -> json.put(k, v) }
            val jsonText = json.toString()
            // Write dedicated lightweight JSON cache file atomically for instant O(1) wheel reads
            try {
                val targetFile = getSystemCountsCacheFile()
                val tmpFile = File(context.filesDir, "system_game_counts.json.tmp")
                tmpFile.writeText(jsonText, Charsets.UTF_8)
                if (!tmpFile.renameTo(targetFile)) {
                    targetFile.writeText(jsonText, Charsets.UTF_8)
                    tmpFile.delete()
                }
            } catch (fe: Exception) {
                Log.w("AppPreferences", "Error writing system_game_counts.json cache", fe)
            }
            context.dataStore.edit { it[KEY_SYSTEM_GAME_COUNTS_JSON] = jsonText }
        } catch (e: Exception) {
            Log.e("AppPreferences", "Error saving system game counts", e)
        }
    }

    suspend fun setSkipBiosJson(json: String) {
        context.dataStore.edit { it[KEY_SKIP_BIOS_JSON] = json }
    }

    suspend fun setResolutionScaleBySystemJson(json: String) {
        context.dataStore.edit { it[KEY_RESOLUTION_SCALE_BY_SYSTEM_JSON] = json }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setRomsRootPath(uriStr: String?) {
        context.dataStore.edit {
            if (uriStr != null) {
                it[KEY_ROMS_ROOT_PATH] = uriStr
            } else {
                it.remove(KEY_ROMS_ROOT_PATH)
            }
        }
    }

    suspend fun setSecondaryRomsRootPath(uriStr: String?) {
        context.dataStore.edit {
            if (!uriStr.isNullOrBlank()) {
                it[KEY_SECONDARY_ROMS_ROOT_PATH] = uriStr
            } else {
                it.remove(KEY_SECONDARY_ROMS_ROOT_PATH)
            }
        }
    }

    suspend fun setUserConfigFolderUri(uriStr: String?) {
        context.dataStore.edit {
            if (!uriStr.isNullOrBlank()) {
                it[KEY_USER_CONFIG_FOLDER_URI] = uriStr
            } else {
                it.remove(KEY_USER_CONFIG_FOLDER_URI)
            }
        }
    }

    suspend fun setScreenRotation(rotation: Int) {
        context.dataStore.edit { it[KEY_SCREEN_ROTATION] = rotation }
    }

    suspend fun setScrapeIncludeBoxarts(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCRAPE_INCLUDE_BOXARTS] = enabled }
    }

    suspend fun setScrapeIncludeWheels(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCRAPE_INCLUDE_WHEELS] = enabled }
    }

    suspend fun setScrapeIncludeVideos(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCRAPE_INCLUDE_VIDEOS] = enabled }
    }

    suspend fun setScrapeIncludeDescriptions(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCRAPE_INCLUDE_DESCRIPTIONS] = enabled }
    }

    suspend fun setScrapeIncludeBezels(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCRAPE_INCLUDE_BEZELS] = enabled }
    }

    suspend fun setScrapeOnlyMissingMedia(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SCRAPE_ONLY_MISSING_MEDIA] = enabled }
    }

    suspend fun setScrapeLanguage(language: String) {
        context.dataStore.edit { it[KEY_SCRAPE_LANGUAGE] = language }
    }

    suspend fun setRecentRomsJson(jsonStr: String) {
        context.dataStore.edit { it[KEY_RECENT_ROMS_JSON] = jsonStr }
    }

    suspend fun setCustomSavesFolderUri(sysTag: String, uriString: String?) {
        context.dataStore.edit { pref ->
            val key = when (sysTag.uppercase()) {
                "GLOBAL" -> KEY_LAST_GLOBAL_SAVES_FOLDER_URI
                "GB" -> KEY_LAST_GB_SAVES_FOLDER_URI
                "GBC" -> KEY_LAST_GBC_SAVES_FOLDER_URI
                "SNES" -> KEY_LAST_SNES_SAVES_FOLDER_URI
                "SNES_MSU1", "MSU1", "SNES MSU-1" -> KEY_LAST_SNES_MSU1_SAVES_FOLDER_URI
                "SATELLAVIEW", "BSX", "BS-X" -> KEY_LAST_SATELLAVIEW_SAVES_FOLDER_URI
                "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO" -> KEY_LAST_SUFAMI_SAVES_FOLDER_URI
                "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MEGA DRIVE MSU" -> KEY_LAST_MEGADRIVE_MSU_SAVES_FOLDER_URI
                "GENESIS" -> KEY_LAST_GENESIS_SAVES_FOLDER_URI
                "MASTERSYSTEM", "SMS" -> KEY_LAST_SMS_SAVES_FOLDER_URI
                "SG1000", "SG-1000", "SEGA_SG1000", "SEGA-SG1000", "SEGA SG-1000" -> KEY_LAST_SG1000_SAVES_FOLDER_URI
                "GAMEGEAR", "GG" -> KEY_LAST_GG_SAVES_FOLDER_URI
                "32X", "SEGA_32X" -> KEY_LAST_32X_SAVES_FOLDER_URI
                "NES", "FC" -> KEY_LAST_NES_SAVES_FOLDER_URI
                "GBA", "GAME_BOY_ADVANCE" -> KEY_LAST_GBA_SAVES_FOLDER_URI
                "PCECD", "PCENGINECD", "PCE-CD", "TGCD", "TG-CD", "TURBOGRAFXCD" -> KEY_LAST_PCECD_SAVES_FOLDER_URI
                "PCE", "PCENGINE", "TG16" -> KEY_LAST_PCE_SAVES_FOLDER_URI
                "SGX", "SUPERGRAFX" -> KEY_LAST_SGX_SAVES_FOLDER_URI
                "NGPC" -> KEY_LAST_NGPC_SAVES_FOLDER_URI
                "NGP" -> KEY_LAST_NGP_SAVES_FOLDER_URI
                "WS", "WSWAN", "WONDERSWAN" -> KEY_LAST_WS_SAVES_FOLDER_URI
                "WSC", "WSWANC", "WONDERSWAN_COLOR" -> KEY_LAST_WSC_SAVES_FOLDER_URI
                "ATARI2600", "A2600", "ATARI 2600", "ATARI" -> KEY_LAST_ATARI2600_SAVES_FOLDER_URI
                "ATARI5200", "A5200", "ATARI 5200" -> KEY_LAST_ATARI5200_SAVES_FOLDER_URI
                "ATARI7800", "A7800", "ATARI 7800" -> KEY_LAST_ATARI7800_SAVES_FOLDER_URI
                "LYNX", "ATARILYNX", "ATARI LYNX" -> KEY_LAST_LYNX_SAVES_FOLDER_URI
                "CPS1" -> KEY_LAST_CPS1_SAVES_FOLDER_URI
                "CPS2" -> KEY_LAST_CPS2_SAVES_FOLDER_URI
                "CPS3" -> KEY_LAST_CPS3_SAVES_FOLDER_URI
                "NEOGEO", "NG" -> KEY_LAST_NEOGEO_SAVES_FOLDER_URI
                "NEOGEOCD", "NEOCD" -> KEY_LAST_NEOGEOCD_SAVES_FOLDER_URI
                "NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> KEY_LAST_NAOMI_SAVES_FOLDER_URI
                "NAOMI2", "SEGA_NAOMI2", "SEGA_NAOMI_2", "NAOMI 2" -> KEY_LAST_NAOMI2_SAVES_FOLDER_URI
                "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE" -> KEY_LAST_ATOMISWAVE_SAVES_FOLDER_URI
                "GC", "GAMECUBE", "NINTENDO_GAMECUBE", "NINTENDO GAMECUBE" -> KEY_LAST_GC_SAVES_FOLDER_URI
                "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "GAMECUBE HD" -> KEY_LAST_GCHD_SAVES_FOLDER_URI
                "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE" -> KEY_LAST_TRIFORCE_SAVES_FOLDER_URI
                "WII", "NINTENDO_WII", "NINTENDO WII" -> KEY_LAST_WII_SAVES_FOLDER_URI
                "N64", "NINTENDO64", "NINTENDO 64" -> KEY_LAST_N64_SAVES_FOLDER_URI
                "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION" -> KEY_LAST_PSX_SAVES_FOLDER_URI
                "PSP", "SONY PSP", "SONY_PSP", "PLAYSTATIONPORTABLE", "PLAYSTATION PORTABLE" -> KEY_LAST_PSP_SAVES_FOLDER_URI
                "SEGACD", "SCD", "MEGACD" -> KEY_LAST_SEGACD_SAVES_FOLDER_URI
                "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> KEY_LAST_SATURN_SAVES_FOLDER_URI
                "DREAMCAST", "DC", "SEGA_DREAMCAST", "SEGA DREAMCAST", "SEGADREAMCAST" -> KEY_LAST_DREAMCAST_SAVES_FOLDER_URI
                "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> KEY_LAST_NDS_SAVES_FOLDER_URI
                "N3DS", "3DS", "NINTENDO_3DS", "NINTENDO 3DS", "NINTENDO3DS" -> KEY_LAST_N3DS_SAVES_FOLDER_URI
                else -> KEY_LAST_GLOBAL_SAVES_FOLDER_URI
            }
            if (uriString != null) {
                pref[key] = uriString
            } else {
                pref.remove(key)
            }
        }
    }

    suspend fun setCpuOverclock32x(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_32X] = multiplier }
    }

    suspend fun setCleanRomTitles(clean: Boolean) {
        context.dataStore.edit { it[KEY_CLEAN_ROM_TITLES] = clean }
    }

    suspend fun setLibrarySortAscending(ascending: Boolean) {
        context.dataStore.edit { it[KEY_LIBRARY_SORT_ASCENDING] = ascending }
    }

    suspend fun setShowRecentsTab(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_RECENTS_TAB] = show }
    }

    suspend fun setLibrarySystemSortMode(mode: String) {
        context.dataStore.edit { it[KEY_LIBRARY_SYSTEM_SORT_MODE] = mode }
    }

    suspend fun setControlsOpacity(opacity: Float) {
        context.dataStore.edit { it[KEY_CONTROLS_OPACITY] = opacity.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setLandscapeControlsOpacity(opacity: Float) {
        context.dataStore.edit { it[KEY_LANDSCAPE_CONTROLS_OPACITY] = opacity.coerceIn(0.08f, 1.0f) }
    }

    suspend fun setControlsScale(scale: Float) {
        context.dataStore.edit { it[KEY_CONTROLS_SCALE] = scale.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setPaletteId(id: Int) {
        context.dataStore.edit { it[KEY_PALETTE_ID] = id }
    }

    suspend fun setDisplayFilter(filter: String) {
        context.dataStore.edit { it[KEY_DISPLAY_FILTER] = filter }
    }

    suspend fun setAspectRatioMode(mode: String) {
        context.dataStore.edit { it[KEY_ASPECT_RATIO_MODE] = mode }
    }

    suspend fun setShowBezel(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_BEZEL] = show }
    }

    suspend fun setShowOsd(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_OSD] = show }
    }

    suspend fun setBezelLoadingMode(mode: String) {
        context.dataStore.edit { it[KEY_BEZEL_LOADING_MODE] = mode }
    }

    suspend fun setBezelsFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri.isNullOrBlank()) {
                it.remove(KEY_LAST_BEZELS_FOLDER_URI)
            } else {
                it[KEY_LAST_BEZELS_FOLDER_URI] = uri
            }
        }
    }

    suspend fun setAutoHideControlsWithGamepad(autoHide: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_HIDE_CONTROLS] = autoHide }
    }

    suspend fun setIgnoredGamepadDevices(devices: Set<String>) {
        context.dataStore.edit { it[KEY_IGNORED_GAMEPAD_DEVICES] = devices }
    }

    suspend fun setTurboMultiplier(multiplier: Float) {
        context.dataStore.edit { it[KEY_TURBO_MULTIPLIER] = multiplier }
    }

    suspend fun setRewindMultiplier(multiplier: Float) {
        context.dataStore.edit { it[KEY_REWIND_MULTIPLIER] = multiplier }
    }

    suspend fun setEnableRewindHeavySystems(enabled: Boolean) {
        context.dataStore.edit { it[KEY_ENABLE_REWIND_HEAVY_SYSTEMS] = enabled }
    }

    suspend fun setMuted(muted: Boolean) {
        context.dataStore.edit { it[KEY_MUTED] = muted }
    }

    suspend fun setSaveSlot(slot: Int) {
        context.dataStore.edit { it[KEY_SAVE_SLOT] = slot }
    }

    suspend fun setLastFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_FOLDER_URI] = uri else it.remove(KEY_LAST_FOLDER_URI)
        }
    }

    suspend fun setLastGbFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_GB_FOLDER_URI] = uri else it.remove(KEY_LAST_GB_FOLDER_URI)
        }
    }

    suspend fun setLastGbcFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_GBC_FOLDER_URI] = uri else it.remove(KEY_LAST_GBC_FOLDER_URI)
        }
    }

    suspend fun setLastSnesFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SNES_FOLDER_URI] = uri else it.remove(KEY_LAST_SNES_FOLDER_URI)
        }
    }

    suspend fun setLastSnesMsu1FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SNES_MSU1_FOLDER_URI] = uri else it.remove(KEY_LAST_SNES_MSU1_FOLDER_URI)
        }
    }

    suspend fun setLastSatellaviewFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SATELLAVIEW_FOLDER_URI] = uri else it.remove(KEY_LAST_SATELLAVIEW_FOLDER_URI)
        }
    }

    suspend fun setLastSufamiFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SUFAMI_FOLDER_URI] = uri else it.remove(KEY_LAST_SUFAMI_FOLDER_URI)
        }
    }

    suspend fun setLastSegaGenesisFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SEGA_GENESIS_FOLDER_URI] = uri else it.remove(KEY_LAST_SEGA_GENESIS_FOLDER_URI)
        }
    }

    suspend fun setLastMegadriveMsuFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_MEGADRIVE_MSU_FOLDER_URI] = uri else it.remove(KEY_LAST_MEGADRIVE_MSU_FOLDER_URI)
        }
    }

    suspend fun setLastSegaMasterSystemFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SEGA_MASTER_SYSTEM_FOLDER_URI] = uri else it.remove(KEY_LAST_SEGA_MASTER_SYSTEM_FOLDER_URI)
        }
    }

    suspend fun setLastSegaSg1000FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SEGA_SG1000_FOLDER_URI] = uri else it.remove(KEY_LAST_SEGA_SG1000_FOLDER_URI)
        }
    }

    suspend fun setLastSegaGameGearFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SEGA_GAME_GEAR_FOLDER_URI] = uri else it.remove(KEY_LAST_SEGA_GAME_GEAR_FOLDER_URI)
        }
    }

    suspend fun setLastSegacdFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SEGACD_FOLDER_URI] = uri else it.remove(KEY_LAST_SEGACD_FOLDER_URI)
        }
    }

    suspend fun setLastNdsFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NDS_FOLDER_URI] = uri else it.remove(KEY_LAST_NDS_FOLDER_URI)
        }
    }

    suspend fun setLastN3dsFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_N3DS_FOLDER_URI] = uri else it.remove(KEY_LAST_N3DS_FOLDER_URI)
        }
    }

    suspend fun setLastPspFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_PSP_FOLDER_URI] = uri else it.remove(KEY_LAST_PSP_FOLDER_URI)
        }
    }

    suspend fun setPreferredSegaCdCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_SEGACD_CORE_FILE] = fileName else it.remove(KEY_PREFERRED_SEGACD_CORE_FILE)
        }
    }

    suspend fun setLastCoresFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_CORES_FOLDER_URI] = uri else it.remove(KEY_LAST_CORES_FOLDER_URI)
        }
    }

    suspend fun setSelectedCoreFileName(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_SELECTED_CORE_FILE_NAME] = fileName else it.remove(KEY_SELECTED_CORE_FILE_NAME)
        }
    }

    suspend fun setSelectedPsxBios(biosName: String?) {
        context.dataStore.edit {
            if (!biosName.isNullOrBlank()) it[KEY_SELECTED_PSX_BIOS] = biosName else it.remove(KEY_SELECTED_PSX_BIOS)
        }
    }

    suspend fun setLastCorePath(path: String?) {
        context.dataStore.edit {
            if (path != null) it[KEY_LAST_CORE_PATH] = path else it.remove(KEY_LAST_CORE_PATH)
        }
    }

    suspend fun setKeyMappingJson(json: String?) {
        context.dataStore.edit {
            if (json != null) it[KEY_KEY_MAPPING_JSON] = json else it.remove(KEY_KEY_MAPPING_JSON)
        }
    }

    suspend fun setMenuButtonKeyCode(keyCode: Int) {
        context.dataStore.edit { it[KEY_MENU_BUTTON_KEY_CODE] = keyCode }
    }

    suspend fun setHotkeyButtonKeyCode(keyCode: Int) {
        context.dataStore.edit { it[KEY_HOTKEY_BUTTON_KEY_CODE] = keyCode }
    }

    suspend fun setHotkeyMappingsJson(json: String?) {
        context.dataStore.edit {
            if (json != null) it[KEY_HOTKEY_MAPPINGS_JSON] = json else it.remove(KEY_HOTKEY_MAPPINGS_JSON)
        }
    }

    suspend fun setFavoriteRoms(favorites: Set<String>) {
        context.dataStore.edit { pref ->
            pref[KEY_FAVORITE_ROMS] = favorites
        }
    }

    suspend fun setScreenScale(scale: Float) {
        context.dataStore.edit { it[KEY_SCREEN_SCALE] = scale }
    }

    suspend fun setScreenScaleX(scaleX: Float) {
        context.dataStore.edit { it[KEY_SCREEN_SCALE_X] = scaleX }
    }

    suspend fun setScreenScaleY(scaleY: Float) {
        context.dataStore.edit { it[KEY_SCREEN_SCALE_Y] = scaleY }
    }

    suspend fun setBezelScaleX(scaleX: Float) {
        context.dataStore.edit { it[KEY_BEZEL_SCALE_X] = scaleX }
    }

    suspend fun setBezelScaleY(scaleY: Float) {
        context.dataStore.edit { it[KEY_BEZEL_SCALE_Y] = scaleY }
    }

    suspend fun setScreenOffsetX(offset: Float) {
        context.dataStore.edit { it[KEY_SCREEN_OFFSET_X] = offset }
    }

    suspend fun setScreenOffsetY(offset: Float) {
        context.dataStore.edit { it[KEY_SCREEN_OFFSET_Y] = offset }
    }

    suspend fun setPreferredGbCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_GB_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_GB_CORE_FILE)
        }
    }

    suspend fun setPreferredGbcCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_GBC_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_GBC_CORE_FILE)
        }
    }

    suspend fun setPreferredSnesCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_SNES_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_SNES_CORE_FILE)
        }
    }

    suspend fun setPreferredSnesMsu1CoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_SNES_MSU1_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_SNES_MSU1_CORE_FILE)
        }
    }

    suspend fun setPreferredSatellaviewCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_SATELLAVIEW_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_SATELLAVIEW_CORE_FILE)
        }
    }

    suspend fun setPreferredSufamiCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_SUFAMI_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_SUFAMI_CORE_FILE)
        }
    }

    suspend fun setPreferredGenesisCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_GENESIS_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_GENESIS_CORE_FILE)
        }
    }

    suspend fun setPreferredMegadriveMsuCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_MEGADRIVE_MSU_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_MEGADRIVE_MSU_CORE_FILE)
        }
    }

    suspend fun setPreferredMasterSystemCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_MASTER_SYSTEM_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_MASTER_SYSTEM_CORE_FILE)
        }
    }

    suspend fun setPreferredSg1000CoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_SG1000_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_SG1000_CORE_FILE)
        }
    }

    suspend fun setPreferredGameGearCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_GAME_GEAR_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_GAME_GEAR_CORE_FILE)
        }
    }

    suspend fun setCpuOverclockGb(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GB] = multiplier }
    }

    suspend fun setCpuOverclockGbc(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GBC] = multiplier }
    }

    suspend fun setCpuOverclockSnes(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SNES] = multiplier }
    }

    suspend fun setCpuOverclockGenesis(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GENESIS] = multiplier }
    }

    suspend fun setCpuOverclockMasterSystem(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_MASTER_SYSTEM] = multiplier }
    }

    suspend fun setCpuOverclockSg1000(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SG1000] = multiplier }
    }

    suspend fun setCpuOverclockGameGear(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GAME_GEAR] = multiplier }
    }

    suspend fun setSegaSixButtonLayout(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SEGA_SIX_BUTTON_LAYOUT] = enabled }
    }

    suspend fun setLast32xFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_32X_FOLDER_URI] = uri
            else it.remove(KEY_LAST_32X_FOLDER_URI)
        }
    }

    suspend fun setLastBiosFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_BIOS_FOLDER_URI] = uri
            else it.remove(KEY_LAST_BIOS_FOLDER_URI)
        }
    }

    suspend fun setPreferred32xCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_32X_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_32X_CORE_FILE)
        }
    }

    suspend fun setLastNesFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NES_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NES_FOLDER_URI)
        }
    }

    suspend fun setLastGbaFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_GBA_FOLDER_URI] = uri
            else it.remove(KEY_LAST_GBA_FOLDER_URI)
        }
    }

    suspend fun setPreferredNesCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_NES_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_NES_CORE_FILE)
        }
    }

    suspend fun setPreferredGbaCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_GBA_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_GBA_CORE_FILE)
        }
    }

    suspend fun setLastPceFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_PCE_FOLDER_URI] = uri
            else it.remove(KEY_LAST_PCE_FOLDER_URI)
        }
    }

    suspend fun setLastPceCdFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_PCECD_FOLDER_URI] = uri
            else it.remove(KEY_LAST_PCECD_FOLDER_URI)
        }
    }

    suspend fun setLastSgxFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SGX_FOLDER_URI] = uri
            else it.remove(KEY_LAST_SGX_FOLDER_URI)
        }
    }

    suspend fun setLastNgpcFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NGPC_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NGPC_FOLDER_URI)
        }
    }

    suspend fun setLastNgpFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NGP_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NGP_FOLDER_URI)
        }
    }

    suspend fun setLastWsFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_WS_FOLDER_URI] = uri
            else it.remove(KEY_LAST_WS_FOLDER_URI)
        }
    }

    suspend fun setLastWscFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_WSC_FOLDER_URI] = uri
            else it.remove(KEY_LAST_WSC_FOLDER_URI)
        }
    }

    suspend fun setLastAtari2600FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_ATARI2600_FOLDER_URI] = uri
            else it.remove(KEY_LAST_ATARI2600_FOLDER_URI)
        }
    }

    suspend fun setLastAtari5200FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_ATARI5200_FOLDER_URI] = uri
            else it.remove(KEY_LAST_ATARI5200_FOLDER_URI)
        }
    }

    suspend fun setLastAtari7800FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_ATARI7800_FOLDER_URI] = uri
            else it.remove(KEY_LAST_ATARI7800_FOLDER_URI)
        }
    }

    suspend fun setLastAtariLynxFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_LYNX_FOLDER_URI] = uri
            else it.remove(KEY_LAST_LYNX_FOLDER_URI)
        }
    }

    suspend fun setLastNeoGeoFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NEOGEO_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NEOGEO_FOLDER_URI)
        }
    }

    suspend fun setLastNeoGeoCdFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NEOGEOCD_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NEOGEOCD_FOLDER_URI)
        }
    }

    suspend fun setLastNaomiFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NAOMI_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NAOMI_FOLDER_URI)
        }
    }

    suspend fun setLastNaomi2FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_NAOMI2_FOLDER_URI] = uri
            else it.remove(KEY_LAST_NAOMI2_FOLDER_URI)
        }
    }

    suspend fun setLastAtomiswaveFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_ATOMISWAVE_FOLDER_URI] = uri
            else it.remove(KEY_LAST_ATOMISWAVE_FOLDER_URI)
        }
    }

    suspend fun setLastGcFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_GC_FOLDER_URI] = uri
            else it.remove(KEY_LAST_GC_FOLDER_URI)
        }
    }

    suspend fun setLastGchdFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_GCHD_FOLDER_URI] = uri
            else it.remove(KEY_LAST_GCHD_FOLDER_URI)
        }
    }

    suspend fun setLastTriforceFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_TRIFORCE_FOLDER_URI] = uri
            else it.remove(KEY_LAST_TRIFORCE_FOLDER_URI)
        }
    }

    suspend fun setLastWiiFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_WII_FOLDER_URI] = uri
            else it.remove(KEY_LAST_WII_FOLDER_URI)
        }
    }

    suspend fun setLastN64FolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_N64_FOLDER_URI] = uri
            else it.remove(KEY_LAST_N64_FOLDER_URI)
        }
    }

    suspend fun setLastPsxFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_PSX_FOLDER_URI] = uri
            else it.remove(KEY_LAST_PSX_FOLDER_URI)
        }
    }

    suspend fun setLastDreamcastFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_DREAMCAST_FOLDER_URI] = uri
            else it.remove(KEY_LAST_DREAMCAST_FOLDER_URI)
        }
    }

    suspend fun setPreferredDreamcastCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_DREAMCAST_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_DREAMCAST_CORE_FILE)
        }
    }

    suspend fun setPreferredSaturnCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_SATURN_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_SATURN_CORE_FILE)
        }
    }

    suspend fun setSaturnLanguage(language: String) {
        context.dataStore.edit {
            it[KEY_SATURN_LANGUAGE] = language
        }
    }

    suspend fun setBiosLanguage(language: String) {
        context.dataStore.edit {
            it[KEY_BIOS_LANGUAGE] = language
        }
    }

    suspend fun setN3dsLanguage(language: String) {
        context.dataStore.edit {
            it[KEY_N3DS_LANGUAGE] = language
        }
    }

    suspend fun setPspLanguage(language: String) {
        context.dataStore.edit {
            it[KEY_PSP_LANGUAGE] = language
        }
    }

    suspend fun setDreamcastRegion(region: String) {
        context.dataStore.edit {
            it[KEY_DREAMCAST_REGION] = region
        }
    }

    suspend fun setDreamcastLanguage(language: String) {
        context.dataStore.edit {
            it[KEY_DREAMCAST_LANGUAGE] = language
        }
    }

    suspend fun setDreamcastBootToBios(bootToBios: Boolean) {
        context.dataStore.edit {
            it[KEY_DREAMCAST_BOOT_TO_BIOS] = bootToBios
        }
    }

    suspend fun setLastSaturnFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[KEY_LAST_SATURN_FOLDER_URI] = uri
            else it.remove(KEY_LAST_SATURN_FOLDER_URI)
        }
    }

    suspend fun setPreferredNdsCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_NDS_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_NDS_CORE_FILE)
        }
    }

    suspend fun setPreferredN3dsCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_N3DS_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_N3DS_CORE_FILE)
        }
    }

    suspend fun setPreferredPspCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_PSP_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_PSP_CORE_FILE)
        }
    }

    suspend fun setPreferredN64CoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_N64_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_N64_CORE_FILE)
        }
    }

    suspend fun setPreferredPsxCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_PSX_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_PSX_CORE_FILE)
        }
    }

    suspend fun setPreferredAtari2600CoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_ATARI2600_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_ATARI2600_CORE_FILE)
        }
    }

    suspend fun setPreferredAtari5200CoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_ATARI5200_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_ATARI5200_CORE_FILE)
        }
    }

    suspend fun setPreferredAtari7800CoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_ATARI7800_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_ATARI7800_CORE_FILE)
        }
    }

    suspend fun setPreferredAtariLynxCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_LYNX_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_LYNX_CORE_FILE)
        }
    }

    suspend fun setCpuOverclockAtari2600(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_ATARI2600] = multiplier }
    }

    suspend fun setCpuOverclockAtari5200(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_ATARI5200] = multiplier }
    }

    suspend fun setCpuOverclockAtari7800(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_ATARI7800] = multiplier }
    }

    suspend fun setCpuOverclockAtariLynx(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_ATARI_LYNX] = multiplier }
    }

    suspend fun setPreferredPceCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_PCE_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_PCE_CORE_FILE)
        }
    }

    suspend fun setPreferredPceCdCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_PCECD_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_PCECD_CORE_FILE)
        }
    }

    suspend fun setPreferredSgxCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_SGX_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_SGX_CORE_FILE)
        }
    }

    suspend fun setPreferredNgpcCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_NGPC_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_NGPC_CORE_FILE)
        }
    }

    suspend fun setPreferredNgpCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_NGP_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_NGP_CORE_FILE)
        }
    }

    suspend fun setPreferredWsCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_WS_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_WS_CORE_FILE)
        }
    }

    suspend fun setPreferredWscCoreFile(fileName: String?) {
        context.dataStore.edit {
            if (fileName != null) it[KEY_PREFERRED_WSC_CORE_FILE] = fileName
            else it.remove(KEY_PREFERRED_WSC_CORE_FILE)
        }
    }

    suspend fun setCpuOverclockPce(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_PCE] = multiplier }
    }

    suspend fun setCpuOverclockSgx(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SGX] = multiplier }
    }

    suspend fun setCpuOverclockNgpc(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NGPC] = multiplier }
    }

    suspend fun setCpuOverclockWs(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_WS] = multiplier }
    }

    suspend fun setCpuOverclockWsc(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_WSC] = multiplier }
    }

    suspend fun setCpuOverclockNes(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NES] = multiplier }
    }

    suspend fun setCpuOverclockGba(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GBA] = multiplier }
    }

    suspend fun setCpuOverclockN64(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_N64] = multiplier }
    }

    suspend fun setCpuOverclockPsx(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_PSX] = multiplier }
    }

    suspend fun setCpuOverclockDreamcast(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_DREAMCAST] = multiplier }
    }

    suspend fun setCpuOverclockCps1(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_CPS1] = multiplier }
    }

    suspend fun setCpuOverclockCps2(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_CPS2] = multiplier }
    }

    suspend fun setCpuOverclockCps3(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_CPS3] = multiplier }
    }

    suspend fun setPreferredNeoGeoCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_NEOGEO_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_NEOGEO_CORE_FILE)
        }
    }

    suspend fun setPreferredNeoGeoCdCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_NEOGEOCD_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_NEOGEOCD_CORE_FILE)
        }
    }

    suspend fun setCpuOverclockNgp(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NGP] = multiplier }
    }

    suspend fun setCpuOverclockSaturn(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SATURN] = multiplier }
    }

    suspend fun setCpuOverclockNds(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NDS] = multiplier }
    }

    suspend fun setCpuOverclockNeoGeo(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NEOGEO] = multiplier }
    }

    suspend fun setCpuOverclockNeoGeoCd(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NEOGEOCD] = multiplier }
    }

    suspend fun setCpuOverclockNaomi(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NAOMI] = multiplier }
    }

    suspend fun setCpuOverclockNaomi2(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_NAOMI2] = multiplier }
    }

    suspend fun setCpuOverclockAtomiswave(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_ATOMISWAVE] = multiplier }
    }

    suspend fun setCpuOverclockGc(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GC] = multiplier }
    }

    suspend fun setCpuOverclockGchd(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_GCHD] = multiplier }
    }

    suspend fun setCpuOverclockTriforce(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_TRIFORCE] = multiplier }
    }

    suspend fun setCpuOverclockWii(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_WII] = multiplier }
    }

    suspend fun setCpuOverclockSnesMsu1(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SNES_MSU1] = multiplier }
    }

    suspend fun setCpuOverclockSatellaview(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SATELLAVIEW] = multiplier }
    }

    suspend fun setCpuOverclockSufami(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SUFAMI] = multiplier }
    }

    suspend fun setCpuOverclockSegaCd(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_SEGACD] = multiplier }
    }

    suspend fun setCpuOverclockMegadriveMsu(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_MEGADRIVE_MSU] = multiplier }
    }

    suspend fun setCpuOverclockPceCd(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_PCECD] = multiplier }
    }

    suspend fun setCpuOverclockN3ds(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_N3DS] = multiplier }
    }

    suspend fun setCpuOverclockPsp(multiplier: Float) {
        context.dataStore.edit { it[KEY_CPU_OVERCLOCK_PSP] = multiplier }
    }

    suspend fun setPreferredNaomiCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_NAOMI_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_NAOMI_CORE_FILE)
        }
    }

    suspend fun setPreferredNaomi2CoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_NAOMI2_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_NAOMI2_CORE_FILE)
        }
    }

    suspend fun setPreferredAtomiswaveCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_ATOMISWAVE_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_ATOMISWAVE_CORE_FILE)
        }
    }

    suspend fun setPreferredGcCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_GC_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_GC_CORE_FILE)
        }
    }

    suspend fun setPreferredGchdCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_GCHD_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_GCHD_CORE_FILE)
        }
    }

    suspend fun setPreferredTriforceCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_TRIFORCE_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_TRIFORCE_CORE_FILE)
        }
    }

    suspend fun setPreferredWiiCoreFile(fileName: String?) {
        context.dataStore.edit { pref ->
            if (fileName != null) pref[KEY_PREFERRED_WII_CORE_FILE] = fileName else pref.remove(KEY_PREFERRED_WII_CORE_FILE)
        }
    }

    suspend fun setScraperFallbackRegion(region: String) {
        context.dataStore.edit { it[KEY_SCRAPER_FALLBACK_REGION] = region }
    }

    suspend fun setAutoAcceptRecommendedBoxart(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_ACCEPT_RECOMMENDED_BOXART] = enabled }
    }

    suspend fun setAutoDownloadBoxart(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_DOWNLOAD_BOXART] = enabled }
    }

    suspend fun addIgnoredBoxartRom(fileName: String) {
        if (fileName.isBlank()) return
        context.dataStore.edit { pref ->
            val current = pref[KEY_IGNORED_BOXART_ROMS] ?: emptySet()
            pref[KEY_IGNORED_BOXART_ROMS] = current + fileName
        }
    }

    suspend fun removeIgnoredBoxartRom(fileName: String) {
        if (fileName.isBlank()) return
        context.dataStore.edit { pref ->
            val current = pref[KEY_IGNORED_BOXART_ROMS] ?: emptySet()
            pref[KEY_IGNORED_BOXART_ROMS] = current - fileName
        }
    }

    suspend fun clearIgnoredBoxartRoms() {
        context.dataStore.edit { pref ->
            pref.remove(KEY_IGNORED_BOXART_ROMS)
        }
    }

    suspend fun setAddExternalLaunchesToRecents(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ADD_EXTERNAL_LAUNCHES_TO_RECENTS] = enabled
        }
    }

    suspend fun setDownloadBezelOnLaunch(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DOWNLOAD_BEZEL_ON_LAUNCH] = enabled
        }
    }

    suspend fun setShowMarqueeInsteadOfName(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_MARQUEE_INSTEAD_OF_NAME] = enabled
        }
    }

    suspend fun setWiiSensorBarPosition(pos: String) {
        context.dataStore.edit { it[KEY_WII_SENSOR_BAR_POSITION] = pos }
    }

    suspend fun setWiiControllerMode(mode: String) {
        context.dataStore.edit { it[KEY_WII_CONTROLLER_MODE] = mode }
    }

    suspend fun setPerSystemKeyMappingJson(json: String?) {
        context.dataStore.edit {
            if (json != null) it[KEY_PER_SYSTEM_KEY_MAPPING_JSON] = json
            else it.remove(KEY_PER_SYSTEM_KEY_MAPPING_JSON)
        }
    }

    suspend fun setGcShowCStickOverlay(show: Boolean) {
        context.dataStore.edit { it[KEY_GC_SHOW_CSTICK_OVERLAY] = show }
    }

    suspend fun setCustomControlsPositionsJson(json: String?) {
        context.dataStore.edit {
            if (json != null) it[KEY_CUSTOM_CONTROLS_POSITIONS_JSON] = json
            else it.remove(KEY_CUSTOM_CONTROLS_POSITIONS_JSON)
        }
    }

    suspend fun setCustomSystemFolderUri(systemId: String, uri: String?) {
        val canonId = SystemPathResolver.normalizeSystemId(systemId)
        context.dataStore.edit { pref ->
            val currentJson = pref[KEY_CUSTOM_SYSTEM_FOLDERS_JSON]
            val obj = try {
                if (!currentJson.isNullOrBlank()) org.json.JSONObject(currentJson) else org.json.JSONObject()
            } catch (_: Exception) {
                org.json.JSONObject()
            }
            if (!uri.isNullOrBlank()) {
                obj.put(canonId, uri)
            } else {
                obj.remove(canonId)
                val legacyKey = when (canonId) {
                    "gb" -> KEY_LAST_GB_FOLDER_URI
                    "gbc" -> KEY_LAST_GBC_FOLDER_URI
                    "snes" -> KEY_LAST_SNES_FOLDER_URI
                    "snes_msu1" -> KEY_LAST_SNES_MSU1_FOLDER_URI
                    "satellaview" -> KEY_LAST_SATELLAVIEW_FOLDER_URI
                    "sufami" -> KEY_LAST_SUFAMI_FOLDER_URI
                    "genesis" -> KEY_LAST_SEGA_GENESIS_FOLDER_URI
                    "megadrive_msu" -> KEY_LAST_MEGADRIVE_MSU_FOLDER_URI
                    "sms" -> KEY_LAST_SEGA_MASTER_SYSTEM_FOLDER_URI
                    "sg1000" -> KEY_LAST_SEGA_SG1000_FOLDER_URI
                    "gamegear" -> KEY_LAST_SEGA_GAME_GEAR_FOLDER_URI
                    "sega32x" -> KEY_LAST_32X_FOLDER_URI
                    "segacd" -> KEY_LAST_SEGACD_FOLDER_URI
                    "nes" -> KEY_LAST_NES_FOLDER_URI
                    "gba" -> KEY_LAST_GBA_FOLDER_URI
                    "pce" -> KEY_LAST_PCE_FOLDER_URI
                    "pcenginecd" -> KEY_LAST_PCECD_FOLDER_URI
                    "supergrafx" -> KEY_LAST_SGX_FOLDER_URI
                    "ngp" -> KEY_LAST_NGP_FOLDER_URI
                    "ngpc" -> KEY_LAST_NGPC_FOLDER_URI
                    "wonderswan" -> KEY_LAST_WS_FOLDER_URI
                    "wonderswancolor" -> KEY_LAST_WSC_FOLDER_URI
                    "atari2600" -> KEY_LAST_ATARI2600_FOLDER_URI
                    "atari5200" -> KEY_LAST_ATARI5200_FOLDER_URI
                    "atari7800" -> KEY_LAST_ATARI7800_FOLDER_URI
                    "lynx" -> KEY_LAST_LYNX_FOLDER_URI
                    "n64" -> KEY_LAST_N64_FOLDER_URI
                    "psx" -> KEY_LAST_PSX_FOLDER_URI
                    "dreamcast" -> KEY_LAST_DREAMCAST_FOLDER_URI
                    "saturn" -> KEY_LAST_SATURN_FOLDER_URI
                    "nds" -> KEY_LAST_NDS_FOLDER_URI
                    "n3ds" -> KEY_LAST_N3DS_FOLDER_URI
                    "psp" -> KEY_LAST_PSP_FOLDER_URI
                    "neogeo" -> KEY_LAST_NEOGEO_FOLDER_URI
                    "neogeocd" -> KEY_LAST_NEOGEOCD_FOLDER_URI
                    "naomi" -> KEY_LAST_NAOMI_FOLDER_URI
                    "naomi2" -> KEY_LAST_NAOMI2_FOLDER_URI
                    "atomiswave" -> KEY_LAST_ATOMISWAVE_FOLDER_URI
                    "gc" -> KEY_LAST_GC_FOLDER_URI
                    "gchd" -> KEY_LAST_GCHD_FOLDER_URI
                    "triforce" -> KEY_LAST_TRIFORCE_FOLDER_URI
                    "wii" -> KEY_LAST_WII_FOLDER_URI
                    else -> null
                }
                if (legacyKey != null) pref.remove(legacyKey)
            }
            if (obj.length() == 0) {
                pref.remove(KEY_CUSTOM_SYSTEM_FOLDERS_JSON)
            } else {
                pref[KEY_CUSTOM_SYSTEM_FOLDERS_JSON] = obj.toString()
            }
        }
    }

    suspend fun clearCustomSystemFolders() {
        context.dataStore.edit { pref ->
            pref.remove(KEY_CUSTOM_SYSTEM_FOLDERS_JSON)
        }
    }

    suspend fun setScreenOrientationMode(mode: String) {
        saveSyncOrientationSettings(context, mode = mode)
        context.dataStore.edit { pref ->
            pref[KEY_SCREEN_ORIENTATION_MODE] = mode
        }
    }

    suspend fun setLastDeviceOrientation(orientation: String) {
        saveSyncOrientationSettings(context, lastOrientation = orientation)
        context.dataStore.edit { pref ->
            pref[KEY_LAST_DEVICE_ORIENTATION] = orientation
        }
    }

    suspend fun setRaEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_RA_ENABLED] = enabled }
    }

    suspend fun setRaHardcoreMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_RA_HARDCORE] = enabled }
    }

    suspend fun setRaTranslateSpanish(enabled: Boolean) {
        context.dataStore.edit { it[KEY_RA_TRANSLATE_ES] = enabled }
    }

    suspend fun saveRaCredentials(
        username: String,
        password: String,
        token: String,
        score: Int,
        softcoreScore: Int
    ) {
        context.dataStore.edit { pref ->
            pref[KEY_RA_USERNAME] = username
            pref[KEY_RA_PASSWORD] = password
            pref[KEY_RA_TOKEN] = token
            pref[KEY_RA_USER_SCORE] = score
            pref[KEY_RA_SOFTCORE_SCORE] = softcoreScore
        }
    }

    suspend fun clearRaSession() {
        context.dataStore.edit { pref ->
            pref.remove(KEY_RA_ENABLED)
            pref.remove(KEY_RA_USERNAME)
            pref.remove(KEY_RA_PASSWORD)
            pref.remove(KEY_RA_TOKEN)
            pref.remove(KEY_RA_USER_SCORE)
            pref.remove(KEY_RA_SOFTCORE_SCORE)
        }
    }
}
