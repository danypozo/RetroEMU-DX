package com.example

import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    state: EmulatorState,
    frameBitmap: Bitmap?,
    frameTick: Long = 0L,
    onButtonChange: (Int) -> Unit,
    onSaveState: () -> Unit,
    onSaveStateSilent: () -> Unit = onSaveState,
    onLoadState: () -> Unit,
    onTogglePause: () -> Unit,
    onFastForwardToggle: () -> Unit,
    onReset: () -> Unit,
    onToggleMute: () -> Unit,
    onSetAspectRatioMode: (AspectRatioMode) -> Unit,
    onSetShowBezel: (Boolean) -> Unit,
    onSetAutoHideControls: (Boolean) -> Unit,
    onToggleIgnoreInputDevice: (String) -> Unit = {},
    onSetLandscapeControlsOpacity: (Float) -> Unit = {},
    onSelectSaveSlot: (Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onStopEmulation: () -> Unit,
    onSaveKeyMapping: (Int, Int) -> Unit,
    onResetKeyMappings: () -> Unit,
    onDismissCoreRequired: () -> Unit = {},
    onClearStatus: () -> Unit,
    onCycleAspectRatio: () -> Unit = {},
    onCycleDisplayFilter: () -> Unit = {},
    onSetMenuButton: (Int) -> Unit = {},
    menuButtonKeyCode: Int = 0,
    onPauseEmulation: () -> Unit = {},
    onResumeEmulation: () -> Unit = {},
    onClearLogs: () -> Unit = {},
    onSetScreenScale: (Float) -> Unit = {},
    onSetScreenScaleX: (Float) -> Unit = {},
    onSetScreenScaleY: (Float) -> Unit = {},
    onSetBezelScaleX: (Float) -> Unit = {},
    onSetBezelScaleY: (Float) -> Unit = {},
    onSetScreenOffsetX: (Float) -> Unit = {},
    onSetScreenOffsetY: (Float) -> Unit = {},
    onResetScreenGeometry: () -> Unit = {},
    onCycleScreenRotation: () -> Unit = {},
    onToggleDeviceOrientation: () -> Unit = {},
    onSetScreenOrientationMode: (String) -> Unit = {},
    onToggleSegaSixButtonLayout: () -> Unit = {},
    getNativeLogs: () -> String,
    onDismissSavestateBanner: () -> Unit = {},
    onLoadPendingSavestateBanner: () -> Unit = {},
    onExitApp: () -> Unit = {},
    onConfirmInGameResumeWithMode: (StartGameMode, Int?) -> Unit = { _, _ -> },
    onDismissInGameResumeDialog: () -> Unit = {},
    onAnalogStick: ((Int, Int, Float, Float) -> Unit)? = null,
    onSetSurface: (android.view.Surface?) -> Unit = {},
    isHwRenderActive: Boolean = false,
    onSetSkipBios: (Boolean) -> Unit = {},
    onSetSkipBiosForSystem: (String, Boolean) -> Unit = { _, _ -> },
    onSelectActiveBios: (String, String) -> Unit = { _, _ -> },
    onRefreshBiosStatus: () -> Unit = {},
    onImportBiosFiles: (List<Uri>) -> Unit = {},
    onSelectBiosFolder: (Uri) -> Unit = {},
    onToggleOsd: () -> Unit = {},
    onDismissPauseMenu: () -> Unit = {},
    nativeLibretro: NativeLibretro? = null,
    onSaveControlOffsets: (String, Boolean, ControlGroupOffsets, Boolean) -> Unit = { _, _, _, _ -> },
    onResetControlOffsets: (String, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onDeleteGameBezel: ((RomItem, String) -> Unit)? = null,
    onRefreshCurrentGameAchievements: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    var showLogsDialog by remember { mutableStateOf(false) }
    var showBiosDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showKeyMapDialog by remember { mutableStateOf(false) }
    var showPauseMenu by remember { mutableStateOf(false) }
    var showStopSavestateDialog by remember { mutableStateOf(false) }
    var showScreenCalibrationDialog by remember { mutableStateOf(false) }
    var showNdsTvDialog by remember { mutableStateOf(false) }
    var showGameAchievementsDialog by remember { mutableStateOf(false) }
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        NdsDualScreenConfig.ensureInitialized(context)
    }

    val baseStopEmulation = onStopEmulation
    val onStopEmulation: () -> Unit = {
        val hasSavestate = state.saveSlots.any { it.exists }
        if (hasSavestate) {
            showStopSavestateDialog = true
        } else {
            onSaveStateSilent()
            baseStopEmulation()
        }
    }

    val dismissPauseMenu: () -> Unit = {
        showPauseMenu = false
        onDismissPauseMenu()
        KeyMappingManager.reset()
    }

    val isAnyMenuOpen = showPauseMenu || state.showPauseMenu || showKeyMapDialog || showLogsDialog || showBiosDialog || showResetConfirmDialog || showExitConfirmDialog || showScreenCalibrationDialog || showStopSavestateDialog || showNdsTvDialog || showGameAchievementsDialog || state.showInGameResumeDialog

    // Automatically pause emulation when ANY menu/dialog is opened, and resume when closed
    LaunchedEffect(isAnyMenuOpen) {
        if (isAnyMenuOpen) {
            onPauseEmulation()
        } else {
            onResumeEmulation()
        }
    }

    // Intercept physical Back button on phone / Anbernic console
    androidx.activity.compose.BackHandler(
        enabled = true
    ) {
        if (state.showInGameResumeDialog) {
            onDismissInGameResumeDialog()
        } else if (showStopSavestateDialog) {
            showStopSavestateDialog = false
        } else if (showBiosDialog) {
            showBiosDialog = false
        } else if (showNdsTvDialog) {
            showNdsTvDialog = false
        } else if (showScreenCalibrationDialog) {
            showScreenCalibrationDialog = false
        } else if (showLogsDialog) {
            showLogsDialog = false
        } else if (showExitConfirmDialog) {
            showExitConfirmDialog = false
        } else if (showResetConfirmDialog) {
            showResetConfirmDialog = false
        } else if (showKeyMapDialog) {
            showKeyMapDialog = false
        } else if (state.isGameLoaded) {
            val now = System.currentTimeMillis()
            if (now - lastBackPressTime < 2000L) {
                lastBackPressTime = 0L
                dismissPauseMenu()
                onStopEmulation()
            } else {
                lastBackPressTime = now
                if (showPauseMenu || state.showPauseMenu) {
                    dismissPauseMenu()
                } else {
                    showPauseMenu = true
                }
            }
        } else {
            if (showPauseMenu || state.showPauseMenu) {
                dismissPauseMenu()
            } else {
                onOpenLibrary()
            }
        }
    }

    // Auto dismiss status message after 2.5 seconds (except when actively rewinding)
    LaunchedEffect(state.statusMessage, state.isRewinding) {
        if (state.statusMessage != null && !state.isRewinding) {
            delay(2500)
            onClearStatus()
        }
    }

    // Auto dismiss pending savestate banner after 8 seconds
    LaunchedEffect(state.pendingSavestateBanner) {
        if (state.pendingSavestateBanner != null) {
            delay(8000)
            onDismissSavestateBanner()
        }
    }

    // Determine if virtual touch controls should be hidden (Gamepad connected & auto-hide active)
    val currentSystemTag = remember(
        state.currentGameRom, state.isNesMode, state.isGbaMode, state.isSnesMode, state.isSegaGenesisMode, state.isSegaMasterSystemMode, state.isSegaSg1000Mode, state.isSegaGameGearMode, state.isSega32xMode,
        state.isPceMode, state.isSgxMode, state.isNgpcMode, state.isWsMode, state.isWscMode,
        state.selectedLibraryTab, state.nesRomList, state.gbaRomList, state.gbcRomList, state.segaGenesisRomList, state.segaMasterSystemRomList, state.segaSg1000RomList, state.segaGameGearRomList, state.sega32xRomList,
        state.pceRomList, state.pceCdRomList, state.sgxRomList, state.ngpcRomList, state.wsRomList, state.wscRomList,
        state.satellaviewRomList, state.sufamiRomList,
        state.systemTag, state.coreInfo.name
    ) {
        val ext = state.currentGameRom?.extension?.lowercase() ?: ""
        val fileNameLower = state.currentGameRom?.fileName?.lowercase() ?: ""
        val coreName = state.coreInfo.name.lowercase()
        val rom = state.currentGameRom

        val tagCandidate = (rom?.systemTag?.uppercase()?.trim()?.takeIf { it.isNotBlank() }
            ?: state.systemTag.uppercase().trim().takeIf { it.isNotBlank() })

        // 0. Preserve GCHD or TRIFORCE when launched as such even if shared or using Dolphin
        if (tagCandidate in listOf("GCHD", "GAMECUBEHD", "GAMECUBE_HD", "GAMECUBE HD", "NINTENDO GAMECUBE HD")) {
            return@remember "GCHD"
        }
        if (tagCandidate in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE")) {
            return@remember "TRIFORCE"
        }

        // 0b. Folder Path Priority from ROM URI
        val folderResolved = if (rom != null) SystemPathResolver.resolveFolderSystemFromPath(rom.uri.toString()) else null
        if (folderResolved != null) {
            return@remember when {
                folderResolved == "MD" -> "MEGADRIVE"
                folderResolved in listOf("NEOGEO", "NEOGEOCD", "NEOCD") -> {
                    when {
                        ext in listOf("chd", "cue", "ccd", "iso") -> "NEOCD"
                        ext in listOf("zip", "7z", "neo") -> "NEOGEO"
                        folderResolved == "NEOGEOCD" -> "NEOCD"
                        else -> folderResolved
                    }
                }
                else -> folderResolved
            }
        }

        // 1. Explicit system tag from ROM or State (highest priority)
        if (tagCandidate != null) {
            when (tagCandidate) {
                "NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO-GEO-CD", "NEOGEO_CD", "NEOGEO-CD", "NEO GEO CD", "NEOGEO CD", "SNK NEO GEO CD", "SNK_NEOGEOCD", "NGCD", "NEOCDZ" ->
                    return@remember if (ext in listOf("zip", "7z", "neo")) "NEOGEO" else "NEOCD"
                "NEOGEO", "NEO_GEO", "NEO-GEO", "NEO GEO", "SNK NEO GEO", "SNK_NEOGEO", "NG", "AES", "MVS" ->
                    return@remember if (ext in listOf("chd", "cue", "ccd", "iso")) "NEOCD" else "NEOGEO"
                "DREAMCAST", "DC", "SEGA DREAMCAST", "SEGA_DREAMCAST", "SEGADREAMCAST", "SEGA-DREAMCAST" -> return@remember "DREAMCAST"
                "SATURN", "SEGA SATURN", "SEGA_SATURN", "SEGASATURN", "SEGA-SATURN" -> return@remember "SATURN"
                "PSX", "PS1", "PLAYSTATION", "SONY PLAYSTATION", "PSONE" -> return@remember "PSX"
                "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATIONPORTABLE", "PPSSPP" -> return@remember "PSP"
                "N64", "NINTENDO64", "NINTENDO_64", "NINTENDO 64" -> return@remember "N64"
                "SEGACD", "SCD", "SEGA CD", "MEGACD", "SEGA_CD" -> return@remember "SEGACD"
                "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD", "MEGADRIVE MSU", "MEGA DRIVE MSU" -> return@remember "MEGADRIVE_MSU"
                "MD", "GENESIS", "MEGADRIVE", "SEGA GENESIS", "SEGA MEGA DRIVE" -> return@remember "MEGADRIVE"
                "SMS", "MASTERSYSTEM", "SEGA MASTER SYSTEM" -> return@remember "SMS"
                "SG1000", "SG-1000", "SEGA SG-1000", "SEGA_SG1000", "SEGA-SG1000", "SEGASG1000", "SC3000", "SC-3000" -> return@remember "SG1000"
                "GG", "GAMEGEAR", "SEGA GAME GEAR" -> return@remember "GG"
                "32X", "SEGA32X", "SEGA 32X" -> return@remember "32X"
                "SNES_MSU1", "MSU1", "SNES MSU-1" -> return@remember "SNES_MSU1"
                "SATELLAVIEW", "BSX", "BS-X", "NINTENDO SATELLAVIEW", "NINTENDO_SATELLAVIEW" -> return@remember "SATELLAVIEW"
                "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO", "SUFAMI TURBO" -> return@remember "SUFAMI"
                "SNES", "SFC", "SUPER NINTENDO" -> return@remember "SNES"
                "NES", "FAMICOM" -> return@remember "NES"
                "GBA", "GAME BOY ADVANCE" -> return@remember "GBA"
                "GBC", "GAME BOY COLOR" -> return@remember "GBC"
                "GB", "GAME BOY" -> return@remember "GB"
                "PCECD", "PCE-CD", "PCE_CD", "PCENGINECD", "TGCD", "TG-CD", "TURBOGRAFX-CD", "PC ENGINE CD" -> return@remember "PCECD"
                "PCE", "PC ENGINE", "PCENGINE", "TURBOGRAFX", "TG16" -> return@remember "PCE"
                "SGX", "SUPERGRAFX" -> return@remember "SGX"
                "NGPC" -> return@remember "NGPC"
                "NGP" -> return@remember "NGP"
                "WSC" -> return@remember "WSC"
                "WS" -> return@remember "WS"
                "ATARI2600" -> return@remember "ATARI2600"
                "ATARI5200" -> return@remember "ATARI5200"
                "ATARI7800" -> return@remember "ATARI7800"
                "LYNX" -> return@remember "LYNX"
                "CPS1", "CAPCOM CPS1", "CAPCOM_CPS1", "CAPCOM CPS-1", "CAPCOM-CPS-1" -> return@remember "CPS1"
                "CPS2", "CAPCOM CPS2", "CAPCOM_CPS2", "CAPCOM CPS-2", "CAPCOM-CPS-2" -> return@remember "CPS2"
                "CPS3", "CAPCOM CPS3", "CAPCOM_CPS3", "CAPCOM CPS-3", "CAPCOM-CPS-3" -> return@remember "CPS3"
                "NAOMI2", "SEGA NAOMI 2", "SEGA_NAOMI_2", "SEGANAOMI2" -> return@remember "NAOMI2"
                "NAOMI", "SEGA NAOMI", "SEGA_NAOMI", "SEGANAOMI" -> return@remember "NAOMI"
                "ATOMISWAVE", "SAMMY ATOMISWAVE", "SAMMY_ATOMISWAVE", "AW" -> return@remember "ATOMISWAVE"
                "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "GAMECUBE HD", "NINTENDO GAMECUBE HD" -> return@remember "GCHD"
                "TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE" -> return@remember "TRIFORCE"
                "GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE" -> return@remember "GC"
                "WII", "NINTENDO WII", "NINTENDO_WII", "NWII" -> return@remember "WII"
                "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS" -> return@remember "NDS"
            }
        }

        // 2. Mode Flags from ViewModel
        if (state.isSegaGenesisMode) return@remember "MEGADRIVE"
        if (state.isSegaCdMode) return@remember "SEGACD"
        if (state.isSega32xMode) return@remember "32X"
        if (state.isSegaGameGearMode) return@remember "GG"
        if (state.isSegaSg1000Mode) return@remember "SG1000"
        if (state.isSegaMasterSystemMode) return@remember "SMS"

        when {
            // Nintendo 3DS (.3ds, .cia, .cxi, .app, .3dsx, n3ds list, 3DS tab)
            ext in listOf("3ds", "cia", "cxi", "app", "3dsx") ||
                    (rom != null && state.n3dsRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.NINTENDO_3DS) ||
                    state.systemTag in listOf("3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "NINTENDO 3DS") ||
                    fileNameLower.contains(".3ds") || fileNameLower.contains(".cia") ||
                    coreName.contains("citra") -> "3DS"

            // Nintendo DS (.nds, .dsi, nds list, NDS tab)
            ext in listOf("nds", "dsi") ||
                    (rom != null && state.ndsRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.NINTENDO_DS) ||
                    state.systemTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS") ||
                    fileNameLower.contains(".nds") || fileNameLower.contains(".dsi") ||
                    coreName.contains("melonds") || coreName.contains("desmume") -> "NDS"

            // Sony PSP (.cso, .prx, psp list, PSP tab, PPSSPP core)
            ext in listOf("cso", "prx") ||
                    (rom != null && state.pspRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SONY_PSP) ||
                    state.systemTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATIONPORTABLE") ||
                    state.isPspMode ||
                    coreName.contains("ppsspp") -> "PSP"

            // Priority: Mega Drive MSU (Check BEFORE regular Mega Drive)
            (rom != null && state.megadriveMsuRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.MEGADRIVE_MSU) ||
                    (state.systemTag in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD")) -> "MEGADRIVE_MSU"

            // Priority: Mega Drive / Genesis (.md, .gen, .smd, MD list, MD tab) - Check BEFORE Master System
            ext in listOf("md", "gen", "smd") ||
                    (rom != null && state.segaGenesisRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_GENESIS) ||
                    (state.systemTag in listOf("MD", "GENESIS", "MEGADRIVE")) ||
                    fileNameLower.contains("genesis") || fileNameLower.contains("mega drive") || fileNameLower.contains("megadrive") -> "MEGADRIVE"

            // NES (.nes, .fds, .unf, .fc)
            ext in listOf("nes", "fds", "unf", "fc") ||
                    (rom != null && state.nesRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.NES) ||
                    state.systemTag == "NES" || state.systemTag == "nes" ||
                    fileNameLower.contains("(nes)") || fileNameLower.contains("[nes]") || fileNameLower.contains(".nes") || fileNameLower.contains("famicom") ||
                    state.isNesMode -> "NES"

            // GBA (.gba, .agb)
            ext in listOf("gba", "agb") ||
                    (rom != null && state.gbaRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.GAME_BOY_ADVANCE) ||
                    state.systemTag == "GBA" || state.systemTag == "gba" ||
                    fileNameLower.contains("gba") || fileNameLower.contains("advance") ||
                    state.isGbaMode -> "GBA"

            // Priority 0: Sega 32X (.32x, 32X list, 32X tab, or 32X mode)
            ext == "32x" ||
                    (rom != null && state.sega32xRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_32X) ||
                    (rom == null && state.systemTag == "32X") ||
                    state.systemTag == "32X" ||
                    fileNameLower.contains("32x") ||
                    state.isSega32xMode -> "32X"

            // Priority 1: Game Gear (.gg, GG list, GG tab, or GG tag when not a conflicting file ext)
            ext == "gg" ||
                    (rom != null && state.segaGameGearRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_GAME_GEAR) ||
                    (rom == null && state.systemTag == "GG") ||
                    (state.systemTag == "GG" && ext !in listOf("md", "gen", "smd", "sms", "sfc", "smc", "gb", "gbc")) ||
                    fileNameLower.contains("game gear") || fileNameLower.contains("gamegear") -> "GG"

            // Priority 1.5: Sega SG-1000 (.sg, .sc, .sf7, .mv, SG1000 list, SG1000 tab, or SG1000 tag)
            ext in listOf("sg", "sc", "sf7", "mv") ||
                    (rom != null && state.segaSg1000RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_SG1000) ||
                    (rom == null && state.systemTag == "SG1000") ||
                    (state.systemTag == "SG1000" && ext !in listOf("md", "gen", "smd", "sms", "gg", "sfc", "smc", "gb", "gbc")) ||
                    fileNameLower.contains("sg-1000") || fileNameLower.contains("sg1000") ||
                    state.isSegaSg1000Mode -> "SG1000"

            // Priority 2: Master System (.sms, SMS list, SMS tab, or SMS tag)
            ext == "sms" ||
                    (rom != null && state.segaMasterSystemRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_MASTER_SYSTEM) ||
                    (rom == null && state.systemTag == "SMS") ||
                    (state.systemTag == "SMS" && ext !in listOf("md", "gen", "smd", "gg", "sg", "sfc", "smc", "gb", "gbc")) ||
                    fileNameLower.contains("master system") || fileNameLower.contains("mastersystem") -> "SMS"

            // Priority 3.8: Nintendo Satellaview (BS-X) - Check BEFORE SNES
            ext == "bs" ||
                    (rom != null && state.satellaviewRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SATELLAVIEW) ||
                    state.systemTag in listOf("SATELLAVIEW", "BSX", "BS-X") -> "SATELLAVIEW"

            // Priority 3.9: Sufami Turbo - Check BEFORE SNES
            ext == "st" ||
                    (rom != null && state.sufamiRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SUFAMI_TURBO) ||
                    state.systemTag in listOf("SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO") -> "SUFAMI"

            // Priority 4: Super Nintendo (.sfc, .smc, .fig, .swc, SNES list, SNES tab, or SNES tag)
            ext in listOf("sfc", "smc", "fig", "swc") ||
                    (rom != null && state.snesRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SNES) ||
                    (rom == null && state.systemTag == "SNES") ||
                    (state.systemTag == "SNES" && ext !in listOf("gg", "sms", "md", "gen", "smd", "gb", "gbc")) ||
                    fileNameLower.contains("snes") || fileNameLower.contains("super nintendo") -> "SNES"

            // Priority 5: Game Boy Color (.gbc, GBC list, GBC tab, or GBC tag)
            ext == "gbc" ||
                    (rom != null && state.gbcRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.GAME_BOY_COLOR) ||
                    (rom == null && state.systemTag == "GBC") ||
                    (rom?.isColor == true) -> "GBC"

            // PC Engine CD / TurboGrafx-CD - Check BEFORE PC Engine & PlayStation
            (rom != null && state.pceCdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.PC_ENGINE_CD) ||
                    state.systemTag in listOf("PCECD", "PCE-CD", "PCE_CD", "PCENGINECD", "TGCD") -> "PCECD"

            // PC Engine / TurboGrafx-16 (.pce, .tg16)
            ext in listOf("pce", "tg16") ||
                    (rom != null && state.pceRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.PC_ENGINE) ||
                    state.systemTag == "PCE" || state.isPceMode -> "PCE"

            // SuperGrafx (.sgx)
            ext == "sgx" ||
                    (rom != null && state.sgxRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.SUPERGRAFX) ||
                    state.systemTag == "SGX" || state.isSgxMode -> "SGX"

            // Neo Geo Pocket Color (.ngc, .ngpc)
            ext in listOf("ngc", "ngpc") ||
                    (rom != null && state.ngpcRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET_COLOR) ||
                    state.systemTag == "NGPC" || state.isNgpcMode -> "NGPC"

            // Neo Geo Pocket (.ngp)
            ext == "ngp" ||
                    (rom != null && state.ngpRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET) ||
                    state.systemTag == "NGP" || state.isNgpMode -> "NGP"

            // WonderSwan (.ws)
            ext == "ws" ||
                    (rom != null && state.wsRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.WONDERSWAN) ||
                    state.systemTag == "WS" || state.isWsMode -> "WS"

            // WonderSwan Color (.wsc)
            ext == "wsc" ||
                    (rom != null && state.wscRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.WONDERSWAN_COLOR) ||
                    state.systemTag == "WSC" || state.isWscMode -> "WSC"

            // Atari 2600 (.a26)
            ext == "a26" ||
                    (rom != null && state.atari2600RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_2600) ||
                    state.systemTag in listOf("ATARI2600", "A2600", "A26", "2600") || state.isAtari2600Mode ||
                    fileNameLower.contains("2600") || fileNameLower.contains("a2600") -> "ATARI2600"

            // Atari 5200 (.a52)
            ext == "a52" ||
                    (rom != null && state.atari5200RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_5200) ||
                    state.systemTag in listOf("ATARI5200", "A5200", "A52", "5200") || state.isAtari5200Mode ||
                    fileNameLower.contains("5200") || fileNameLower.contains("a5200") -> "ATARI5200"

            // Atari 7800 (.a78)
            ext == "a78" ||
                    (rom != null && state.atari7800RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_7800) ||
                    state.systemTag in listOf("ATARI7800", "A7800", "A78", "7800") || state.isAtari7800Mode ||
                    fileNameLower.contains("7800") || fileNameLower.contains("a7800") -> "ATARI7800"

            // Atari Lynx (.lnx, .lyx)
            ext in listOf("lnx", "lyx") ||
                    (rom != null && state.atariLynxRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_LYNX) ||
                    state.systemTag in listOf("LYNX", "ATARILYNX", "ATARI_LYNX") || state.isAtariLynxMode ||
                    fileNameLower.contains("lynx") || fileNameLower.contains("atarilynx") -> "LYNX"

            // Sega NAOMI 2, NAOMI & Sammy Atomiswave (check BEFORE Dreamcast since both use Flycast)
            state.selectedLibraryTab == LibraryTab.NAOMI_2 ||
                    state.systemTag in listOf("NAOMI2", "SEGA NAOMI 2", "SEGA_NAOMI_2", "SEGANAOMI2") ||
                    (rom != null && state.naomi2RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "NAOMI2"

            state.isNaomiMode ||
                    state.selectedLibraryTab == LibraryTab.NAOMI ||
                    state.systemTag in listOf("NAOMI", "SEGA NAOMI", "SEGA_NAOMI", "SEGANAOMI") ||
                    (rom != null && state.naomiRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "NAOMI"

            state.isAtomiswaveMode ||
                    state.selectedLibraryTab == LibraryTab.ATOMISWAVE ||
                    state.systemTag in listOf("ATOMISWAVE", "SAMMY ATOMISWAVE", "SAMMY_ATOMISWAVE", "AW") ||
                    (rom != null && state.atomiswaveRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "ATOMISWAVE"

            // Nintendo GameCube HD, Sega Triforce, GameCube & Wii
            state.selectedLibraryTab == LibraryTab.GAMECUBE_HD ||
                    state.systemTag in listOf("GCHD", "GAMECUBEHD", "GAMECUBE_HD", "GAMECUBE HD") ||
                    ext == "gchd" -> "GCHD"

            state.selectedLibraryTab == LibraryTab.TRIFORCE ||
                    state.systemTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE") ||
                    (rom != null && state.triforceRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "TRIFORCE"

            ext in listOf("wbfs", "wad") ||
                    state.selectedLibraryTab == LibraryTab.WII ||
                    state.systemTag in listOf("WII", "NINTENDO_WII", "NINTENDO WII") ||
                    (rom != null && state.wiiRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "WII"

            ext in listOf("rvz", "gcz", "ciso", "gcm", "dol") ||
                    state.selectedLibraryTab == LibraryTab.GAMECUBE ||
                    state.systemTag in listOf("GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE") ||
                    (rom != null && state.gcRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    coreName.contains("dolphin") -> "GC"

            // Sega Dreamcast (.cdi, .gdi, .chd, .cue, .bin, .iso)
            ext in listOf("cdi", "gdi") ||
                    fileNameLower.contains("dreamcast") ||
                    (rom != null && (rom.uri.toString().lowercase().contains("dreamcast") || rom.uri.toString().lowercase().contains("/dc/") || rom.uri.toString().lowercase().contains("%2fdreamcast") || rom.uri.toString().lowercase().contains("%2fdc"))) ||
                    (ext in listOf("chd", "cue", "bin", "iso") && (fileNameLower.contains("dreamcast") || (rom != null && (rom.uri.toString().lowercase().contains("dreamcast") || rom.uri.toString().lowercase().contains("/dc/") || rom.uri.toString().lowercase().contains("%2fdreamcast") || rom.uri.toString().lowercase().contains("%2fdc"))) || (rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) || state.selectedLibraryTab == LibraryTab.DREAMCAST || state.systemTag in listOf("DREAMCAST", "DC", "SEGADREAMCAST", "SEGA DREAMCAST"))) ||
                    (rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.DREAMCAST) ||
                    state.systemTag in listOf("DREAMCAST", "DC", "SEGADREAMCAST", "SEGA DREAMCAST") ||
                    coreName.contains("flycast") || coreName.contains("reicast") || coreName.contains("redream") -> "DREAMCAST"

            // Sega CD / Mega-CD
            state.isSegaCdMode ||
                    state.selectedLibraryTab == LibraryTab.SEGA_CD ||
                    (rom != null && state.segacdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    state.systemTag in listOf("SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD") ||
                    fileNameLower.contains("segacd") || fileNameLower.contains("megacd") || fileNameLower.contains("sega cd") || fileNameLower.contains("mega cd") || fileNameLower.contains("sonic cd") ||
                    (ext in listOf("chd", "cue", "iso", "bin", "img", "m3u") && (fileNameLower.contains("cd") || (rom != null && (rom.uri.toString().lowercase().contains("segacd") || rom.uri.toString().lowercase().contains("sega_cd") || rom.uri.toString().lowercase().contains("scd") || rom.uri.toString().lowercase().contains("megacd"))))) -> "SEGACD"

            // SNK Neo Geo CD (.chd, .cue, .ccd, .iso)
            coreName.contains("neocd") ||
                    state.selectedLibraryTab == LibraryTab.NEO_GEO_CD ||
                    (rom != null && state.neoGeoCdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (ext in listOf("chd", "cue", "ccd", "iso") && (
                            state.isNeoGeoMode ||
                                    state.selectedLibraryTab == LibraryTab.NEO_GEO ||
                                    state.systemTag in listOf("NEOCD", "NEOGEOCD", "NEO_GEO_CD")
                            )) -> "NEOCD"

            // SNK Neo Geo AES/MVS (.zip, .7z, .neo)
            ext == "neo" ||
                    (ext in listOf("zip", "7z") && (
                            state.isNeoGeoMode ||
                                    state.selectedLibraryTab == LibraryTab.NEO_GEO ||
                                    (rom != null && state.neoGeoRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                                    state.systemTag in listOf("NEOGEO", "NEO_GEO")
                            )) -> "NEOGEO"

            // Sony PlayStation (.chd, .pbp, .cue, .iso, .img, .m3u)
            ext in listOf("pbp") ||
                    (ext in listOf("chd", "cue", "bin", "iso", "img", "m3u") &&
                            !state.isSegaCdMode &&
                            state.selectedLibraryTab != LibraryTab.SEGA_CD &&
                            (rom == null || !state.segacdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) &&
                            !fileNameLower.contains("sonic cd") &&
                            (fileNameLower.contains("psx") || fileNameLower.contains("ps1") || fileNameLower.contains("playstation") || (!fileNameLower.contains("sega cd") && !fileNameLower.contains("mega cd") && !fileNameLower.contains("pce") && !fileNameLower.contains("dreamcast") && !(rom != null && (rom.uri.toString().lowercase().contains("dreamcast") || rom.uri.toString().lowercase().contains("/dc/"))) && !(rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) && state.selectedLibraryTab != LibraryTab.DREAMCAST))) ||
                    (rom != null && state.psxRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) } && !(rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) && !(rom != null && state.segacdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) })) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.PLAYSTATION) ||
                    (state.systemTag in listOf("PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION") && !state.isSegaCdMode) ||
                    coreName.contains("swanstation") || coreName.contains("duckstation") || coreName.contains("pcsx") -> "PSX"

            // Nintendo 64 (.z64, .n64, .v64)
            ext in listOf("z64", "n64", "v64") ||
                    (rom != null && state.n64RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                    (rom == null && state.selectedLibraryTab == LibraryTab.NINTENDO_64) ||
                    state.systemTag in listOf("N64", "NINTENDO64", "NINTENDO_64") ||
                    coreName.contains("parallel") || coreName.contains("mupen") -> "N64"

            // Priority 6: Core Name Fallbacks (only if ROM file ext / tab didn't specify)
            coreName.contains("stella") -> "ATARI2600"
            coreName.contains("a5200") || coreName.contains("atari800") -> "ATARI5200"
            coreName.contains("prosystem") -> "ATARI7800"
            coreName.contains("handy") || coreName.contains("mednafen_lynx") -> "LYNX"
            coreName.contains("gearsystem") && state.systemTag == "GG" -> "GG"
            coreName.contains("gearsystem") && (state.isSegaSg1000Mode || state.systemTag == "SG1000") -> "SG1000"
            coreName.contains("gearsystem") -> "SMS"
            coreName.contains("picodrive") && state.systemTag == "32X" -> "32X"
            coreName.contains("picodrive") || coreName.contains("blastem") -> if (state.systemTag == "32X") "32X" else "MD"
            coreName.contains("snes") || coreName.contains("bsnes") -> when {
                state.systemTag.equals("SATELLAVIEW", ignoreCase = true) -> "SATELLAVIEW"
                state.systemTag.equals("SUFAMI", ignoreCase = true) -> "SUFAMI"
                else -> "SNES"
            }
            coreName.contains("supergrafx") -> "SGX"
            coreName.contains("pce") || coreName.contains("mednafen_pce") -> if (state.systemTag.equals("PCECD", ignoreCase = true)) "PCECD" else "PCE"
            coreName.contains("ngp") || coreName.contains("mednafen_ngp") -> if (state.isNgpMode || state.systemTag == "NGP") "NGP" else "NGPC"
            coreName.contains("wswan") && (ext == "wsc" || state.isWscMode) -> "WSC"
            coreName.contains("wswan") -> "WS"
            coreName.contains("citra") || coreName.contains("azahar") || coreName.contains("panda3ds") -> "3DS"
            coreName.contains("melonds") || coreName.contains("desmume") -> "NDS"
            coreName.contains("ppsspp") -> "PSP"

            // Priority 7: ViewModel State Mode Flags
            state.isSegaCdMode -> "SEGACD"
            state.isSegaGameGearMode -> "GG"
            state.isSegaSg1000Mode -> "SG1000"
            state.isSegaMasterSystemMode -> "SMS"
            state.isSegaGenesisMode -> "MD"
            state.isSnesMode -> when {
                state.systemTag.equals("SATELLAVIEW", ignoreCase = true) -> "SATELLAVIEW"
                state.systemTag.equals("SUFAMI", ignoreCase = true) -> "SUFAMI"
                else -> "SNES"
            }
            state.isPceMode -> if (state.systemTag.equals("PCECD", ignoreCase = true)) "PCECD" else "PCE"
            state.isSgxMode -> "SGX"
            state.isNgpMode -> "NGP"
            state.isNgpcMode -> "NGPC"
            state.isWsMode -> "WS"
            state.isWscMode -> "WSC"
            state.isPsxMode -> "PSX"
            state.isPspMode -> "PSP"
            state.isN64Mode -> "N64"

            state.systemTag.isNotBlank() && state.systemTag != "GB" -> state.systemTag
            else -> "GB"
        }
    }
    val isNdsSystem = currentSystemTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS") ||
        state.coreInfo.name.lowercase().let { it.contains("melonds") || it.contains("desmume") || it.contains("citra") || it.contains("azahar") || it.contains("panda3ds") }
    val hasCustomBezel = !isNdsSystem && state.showBezel && state.currentCustomBezelFile != null && state.currentCustomBezelFile.exists()
    // Never hide virtual controls in portrait (vertical) orientation; auto-hide only applies in landscape
    val hideVirtualControls = isLandscape && state.isGamepadConnected && state.autoHideControlsWithGamepad

    var isEditingControlsLayout by remember { mutableStateOf(false) }
    var isEditToolbarCollapsed by remember { mutableStateOf(false) }
    var selectedControlIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isTopActionBarHidden by remember { mutableStateOf(false) }
    var showGridOverlay by remember { mutableStateOf(true) }
    var enableGridSnap by remember { mutableStateOf(true) }
    var syncGroupControls by remember { mutableStateOf(true) }
    val gridSpacingDp = 16f
    var editingOffsets by remember(currentSystemTag, isLandscape, state.appSettings.customControlsPositionsJson) {
        mutableStateOf(ControlsLayoutManager.getOffsets(state.appSettings.customControlsPositionsJson, currentSystemTag, isLandscape))
    }
    val toggleControlSelection: (String) -> Unit = { elementId ->
        selectedControlIds = if (elementId in selectedControlIds) {
            selectedControlIds - elementId
        } else {
            selectedControlIds + elementId
        }
    }
    val currentDensity = LocalDensity.current
    val snapStepPx = if (enableGridSnap && isEditingControlsLayout) with(currentDensity) { gridSpacingDp.dp.toPx() } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!isLandscape) {
            if (isNdsSystem) {
                // -------------------------------------------------------------
                // PORTRAIT NINTENDO DS DUAL-SCREEN OVERLAY LAYOUT
                // (Pantalla dual completa alineada arriba al máximo con botones superpuestos)
                // -------------------------------------------------------------
                val alignTop = NdsDualScreenConfig.portraitAlignTop
                val collapseTopBar = NdsDualScreenConfig.collapsePortraitTopBar
                val topCanvasPadding = if (alignTop) 36.dp else 0.dp

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = if (alignTop) Alignment.TopCenter else Alignment.Center
                ) {
                    // 1. Full Dual-Screen Canvas (256x384 aspect ratio 2:3, or 4:3 single screen when TV connected) + Stylus Touch
                    RetroGameCanvas(
                        frameBitmap = frameBitmap,
                        frameTick = frameTick,
                        displayFilter = state.displayFilter,
                        aspectRatioMode = state.aspectRatioMode,
                        showBezel = false,
                        screenScale = state.screenScale,
                        screenScaleX = state.screenScaleX,
                        screenScaleY = state.screenScaleY,
                        screenOffsetX = state.screenOffsetX,
                        screenOffsetY = state.screenOffsetY,
                        screenRotation = state.screenRotation,
                        useHardwareSurface = false,
                        onSurfaceCreated = { surface -> onSetSurface(surface) },
                        onSurfaceDestroyed = { onSetSurface(null) },
                        isNds = true,
                        isNdsTvMode = false,
                        onPointerInput = { x, y, pressed -> nativeLibretro?.nativeSetPointerInput(x, y, pressed) },
                        contentAlignment = if (alignTop) Alignment.TopCenter else Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topCanvasPadding, bottom = 38.dp)
                    )

                    // 2. Floating Discreet Top Bar (hidden completely when collapsed; arrow is placed between L and R)
                    if (!collapseTopBar) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xCC000000), Color.Transparent)
                                    )
                                )
                        ) {
                            GameTopBar(
                                onOpenSearch = { onOpenLibrary() },
                                onOpenSettings = onOpenSettings,
                                onOpenLogs = { showLogsDialog = true },
                                onToggleOsd = onToggleOsd,
                                showOsd = state.showOsd,
                                onOpenPauseMenu = { showPauseMenu = true },
                                onCycleAspectRatio = onCycleAspectRatio,
                                onCycleDisplayFilter = onCycleDisplayFilter,
                                onOpenBios = { showBiosDialog = true },
                                onOpenLibrary = {
                                    if (state.isGameLoaded) {
                                        showExitConfirmDialog = true
                                    } else {
                                        onOpenLibrary()
                                    }
                                },
                                onToggleFastBoot = {
                                    val cTag = currentSystemTag.ifBlank { "NDS" }
                                    val currentSkip = state.skipBiosBySystem[cTag] == true || state.skipBiosBySystem[cTag.lowercase()] == true || state.skipBiosBySystem[cTag.uppercase()] == true
                                    onSetSkipBiosForSystem(cTag, !currentSkip)
                                },
                                isFastBootActive = run {
                                    val cTag = currentSystemTag.ifBlank { "NDS" }
                                    state.skipBiosBySystem[cTag] == true || state.skipBiosBySystem[cTag.lowercase()] == true || state.skipBiosBySystem[cTag.uppercase()] == true
                                },
                                onStopEmulation = onStopEmulation,
                                onExitApp = onExitApp,
                                isGameLoaded = state.isGameLoaded,
                                isGamepadConnected = state.isGamepadConnected,
                                systemTag = currentSystemTag,
                                onOpenNdsTvConfig = { showNdsTvDialog = true },
                                onCollapseNdsTopBar = { NdsDualScreenConfig.setCollapseTopBar(context, true) },
                                onToggleEditControls = { isEditingControlsLayout = !isEditingControlsLayout },
                                isEditingControls = isEditingControlsLayout
                            )
                        }
                    }

                    // 3. Superimposed Semi-Transparent Controls at the bottom
                    AnimatedVisibility(
                        visible = !hideVirtualControls,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        GameBoyController(
                            onButtonChange = onButtonChange,
                            onSaveState = onSaveState,
                            onLoadState = onLoadState,
                            onTogglePause = onTogglePause,
                            isPaused = state.isPaused,
                            onFastForwardToggle = onFastForwardToggle,
                            isFastForward = state.isFastForward,
                            onReset = {
                                if (state.isGameLoaded) {
                                    showResetConfirmDialog = true
                                } else {
                                    onReset()
                                }
                            },
                            onToggleMute = onToggleMute,
                            isMuted = state.isMuted,
                            onToggleOverlay = { onSetShowBezel(!state.showBezel) },
                            showBezel = state.showBezel,
                            isNes = false,
                            isGba = false,
                            isSnes = true,
                            isSega32x = false,
                            isSegaGenesis = false,
                            isSegaCd = false,
                            isSegaMasterSystem = false,
                            isSegaGameGear = false,
                            isPce = false,
                            isSgx = false,
                            isNgpc = false,
                            isWs = false,
                            isWsc = false,
                            isNds = true,
                            showQuickActionBar = !collapseTopBar,
                            onExpandBars = if (collapseTopBar) ({ NdsDualScreenConfig.setCollapseTopBar(context, false) }) else null,
                            systemTag = currentSystemTag,
                            segaSixButtonLayout = state.segaSixButtonLayout,
                            onToggleSegaSixButtonLayout = onToggleSegaSixButtonLayout,
                            onAnalogStick = onAnalogStick,
                            controlsOpacity = state.controlsOpacity.coerceIn(0.45f, 1.0f),
                            controlsScale = state.controlsScale,
                            hapticEnabled = state.hapticEnabled,
                            hapticIntensity = state.hapticIntensity,
                            showGcCStick = state.appSettings.gcShowCStickOverlay,
                            controlOffsets = editingOffsets,
                            isEditingControls = isEditingControlsLayout,
                            snapStepPx = snapStepPx,
                            onUpdateControlOffsets = { editingOffsets = it },
                            selectedControlIds = selectedControlIds,
                            onToggleControlSelection = toggleControlSelection,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (hideVirtualControls && !collapseTopBar) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xCC282C37),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4C566A))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFFA3BE8C), modifier = Modifier.size(15.dp))
                                    IconButton(onClick = onSaveState, modifier = Modifier.size(32.dp).testTag("btn_nds_gamepad_save")) {
                                        Icon(Icons.Default.Save, contentDescription = "Guardar Estado", tint = Color(0xFF88C0D0), modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = onLoadState, modifier = Modifier.size(32.dp).testTag("btn_nds_gamepad_load")) {
                                        Icon(Icons.Default.Download, contentDescription = "Cargar Estado", tint = Color(0xFFA3BE8C), modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = onTogglePause, modifier = Modifier.size(32.dp).testTag("btn_nds_gamepad_pause")) {
                                        Icon(
                                            if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                            contentDescription = "Pausar / Reanudar",
                                            tint = if (state.isPaused) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(onClick = onFastForwardToggle, modifier = Modifier.size(32.dp).testTag("btn_nds_gamepad_ff")) {
                                        Icon(Icons.Default.FastForward, contentDescription = "Avance Rápido", tint = if (state.isFastForward) Color(0xFFBF616A) else Color(0xFFD8DEE9), modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = onToggleMute, modifier = Modifier.size(32.dp).testTag("btn_nds_gamepad_mute")) {
                                        Icon(
                                            if (state.isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                                            contentDescription = "Silenciar / Sonido",
                                            tint = if (state.isMuted) Color(0xFFBF616A) else Color(0xFFA3BE8C),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        if (state.isGameLoaded) showResetConfirmDialog = true else onReset()
                                    }, modifier = Modifier.size(32.dp).testTag("btn_nds_gamepad_reset")) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reiniciar", tint = Color(0xFFD8DEE9), modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    } else if (hideVirtualControls && collapseTopBar) {
                        IconButton(
                            onClick = { NdsDualScreenConfig.setCollapseTopBar(context, false) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Mostrar barras",
                                tint = Color(0xFFEBCB8B),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    if (state.showOsd && nativeLibretro != null) {
                        TelemetryOsdOverlay(
                            showOsd = state.showOsd,
                            nativeLibretro = nativeLibretro,
                            systemTag = currentSystemTag,
                            configuredScale = state.getResolutionScaleForSystem(currentSystemTag),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 44.dp, start = 8.dp)
                                .zIndex(100f)
                        )
                    }
                }
            } else {
            // -------------------------------------------------------------
            // PORTRAIT HANDHELD LAYOUT
            // -------------------------------------------------------------
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Bar slot (fixed height so hiding the options bar never shifts the game screen upward)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isTopActionBarHidden) {
                        GameTopBar(
                            onOpenSearch = { onOpenLibrary() },
                            onOpenSettings = onOpenSettings,
                            onOpenLogs = { showLogsDialog = true },
                            onToggleOsd = onToggleOsd,
                            showOsd = state.showOsd,
                            onOpenPauseMenu = { showPauseMenu = true },
                            onCycleAspectRatio = onCycleAspectRatio,
                            onCycleDisplayFilter = onCycleDisplayFilter,
                            onOpenBios = { showBiosDialog = true },
                            onOpenLibrary = {
                                if (state.isGameLoaded) {
                                    showExitConfirmDialog = true
                                } else {
                                    onOpenLibrary()
                                }
                            },
                            onToggleFastBoot = {
                                val cTag = currentSystemTag.ifBlank { "PSX" }
                                val currentSkip = state.skipBiosBySystem[cTag] == true || state.skipBiosBySystem[cTag.lowercase()] == true || state.skipBiosBySystem[cTag.uppercase()] == true
                                onSetSkipBiosForSystem(cTag, !currentSkip)
                            },
                            isFastBootActive = run {
                                val cTag = currentSystemTag.ifBlank { "PSX" }
                                state.skipBiosBySystem[cTag] == true || state.skipBiosBySystem[cTag.lowercase()] == true || state.skipBiosBySystem[cTag.uppercase()] == true
                            },
                            onStopEmulation = onStopEmulation,
                            onExitApp = onExitApp,
                            isGameLoaded = state.isGameLoaded,
                            isGamepadConnected = state.isGamepadConnected,
                            systemTag = currentSystemTag,
                            onToggleEditControls = {
                                isEditingControlsLayout = !isEditingControlsLayout
                                if (!isEditingControlsLayout) selectedControlIds = emptySet()
                            },
                            isEditingControls = isEditingControlsLayout,
                            onCollapseTopBar = { isTopActionBarHidden = true }
                        )
                    }
                }

                // Screen Presentation Area (With Bezel or Borderless stage)
                val isHwActive = isHwRenderActive
                val hasActiveSession = state.isGameLoaded || state.currentGameRom != null || state.isLaunchingExternalRom || state.showInGameResumeDialog || state.showExternalResumeDialog
                val hasCustomBezel = state.showBezel && state.currentCustomBezelFile != null && BoxartManager.isValidBezelPngFile(state.currentCustomBezelFile)
                if (!hasActiveSession) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (hideVirtualControls) 2.5f else 1.0f)
                            .background(Color.Black)
                    )
                } else if (hasCustomBezel) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (hideVirtualControls) 2.5f else 1.0f)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val targetBezelRatio = 16f / 9f
                        val availW = maxWidth.value
                        val availH = maxHeight.value
                        val (bezelBoxW, bezelBoxH) = if (availH > 0f && (availW / availH) > targetBezelRatio) {
                            (availH * targetBezelRatio).dp to maxHeight
                        } else {
                            maxWidth to (availW / targetBezelRatio).dp
                        }
                        Box(
                            modifier = Modifier
                                .size(bezelBoxW, bezelBoxH)
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            RetroGameCanvas(
                                frameBitmap = frameBitmap,
                                frameTick = frameTick,
                                displayFilter = state.displayFilter,
                                aspectRatioMode = state.aspectRatioMode,
                                showBezel = false,
                                screenScale = state.screenScale,
                                screenScaleX = state.screenScaleX,
                                screenScaleY = state.screenScaleY,
                                insideCustomBezel = true,
                                bezelScaleX = state.bezelScaleX,
                                bezelScaleY = state.bezelScaleY,
                                screenOffsetX = state.screenOffsetX,
                                screenOffsetY = state.screenOffsetY,
                                screenRotation = state.screenRotation,
                                coreRotation = state.coreRotationDegrees,
                                coreVideoAspectRatio = state.coreVideoAspectRatio,
                                useHardwareSurface = isHwActive,
                                onSurfaceCreated = { surface -> onSetSurface(surface) },
                                onSurfaceDestroyed = { onSetSurface(null) },
                                modifier = Modifier.fillMaxSize()
                            )
                            val bezelCtx = LocalContext.current
                            val bezelModel = remember(state.currentCustomBezelFile?.absolutePath, state.currentCustomBezelFile?.lastModified(), state.boxartRefreshTick) {
                                coil.request.ImageRequest.Builder(bezelCtx)
                                    .data(state.currentCustomBezelFile)
                                    .memoryCacheKey("${state.currentCustomBezelFile?.absolutePath}_${state.currentCustomBezelFile?.lastModified()}_${state.boxartRefreshTick}")
                                    .crossfade(true)
                                    .build()
                            }
                            AsyncImage(
                                model = bezelModel,
                                contentDescription = "The Bezel Project Overlay",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = state.bezelScaleX
                                        scaleY = state.bezelScaleY
                                    }
                            )
                        }
                    }
                } else if (state.showBezel) {
                    if (currentSystemTag == "32X") {
                        Sega32xBezelOverlay(
                            screenScale = if (isHwActive) 1.0f else state.screenScale,
                            screenOffsetX = state.screenOffsetX,
                            screenOffsetY = state.screenOffsetY,
                            showBezel = true,
                            statusMessage = null,
                            isGameLoaded = state.isGameLoaded || state.currentGameRom != null || state.isLaunchingExternalRom,
                            onOpenLibrary = onOpenLibrary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (hideVirtualControls) 2.5f else 1.0f)
                        ) {
                            RetroGameCanvas(
                                frameBitmap = frameBitmap,
                                frameTick = frameTick,
                                displayFilter = state.displayFilter,
                                aspectRatioMode = state.aspectRatioMode,
                                showBezel = true,
                                screenScale = if (isHwActive) state.screenScale else 1.0f,
                                screenScaleX = state.screenScaleX,
                                screenScaleY = state.screenScaleY,
                                screenOffsetX = 0f,
                                screenOffsetY = 0f,
                                screenRotation = state.screenRotation,
                                coreRotation = state.coreRotationDegrees,
                                coreVideoAspectRatio = state.coreVideoAspectRatio,
                                useHardwareSurface = isHwActive,
                                onSurfaceCreated = { surface -> onSetSurface(surface) },
                                onSurfaceDestroyed = { onSetSurface(null) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else if (currentSystemTag !in listOf("GB", "DMG")) {
                        RetroSystemBezelOverlay(
                            systemTag = currentSystemTag,
                            screenScale = if (isHwActive) 1.0f else state.screenScale,
                            screenOffsetX = state.screenOffsetX,
                            screenOffsetY = state.screenOffsetY,
                            showBezel = true,
                            statusMessage = null,
                            isGameLoaded = state.isGameLoaded || state.currentGameRom != null || state.isLaunchingExternalRom,
                            onOpenLibrary = onOpenLibrary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (hideVirtualControls) 2.5f else 1.0f)
                        ) {
                            RetroGameCanvas(
                                frameBitmap = frameBitmap,
                                frameTick = frameTick,
                                displayFilter = state.displayFilter,
                                aspectRatioMode = state.aspectRatioMode,
                                showBezel = true,
                                screenScale = if (isHwActive) state.screenScale else 1.0f,
                                screenScaleX = state.screenScaleX,
                                screenScaleY = state.screenScaleY,
                                screenOffsetX = 0f,
                                screenOffsetY = 0f,
                                screenRotation = state.screenRotation,
                                coreRotation = state.coreRotationDegrees,
                                coreVideoAspectRatio = state.coreVideoAspectRatio,
                                useHardwareSurface = isHwActive,
                                onSurfaceCreated = { surface -> onSetSurface(surface) },
                                onSurfaceDestroyed = { onSetSurface(null) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(if (hideVirtualControls) 2.5f else 1.0f)
                        ) {
                            GameBoyScreenBezel(
                                gameTitle = state.currentGameTitle,
                                cpuOverclock = state.cpuOverclock,
                                isFastForward = state.isFastForward,
                                isPaused = state.isPaused,
                                isGameLoaded = state.isGameLoaded,
                                frameBitmap = frameBitmap,
                                frameTick = frameTick,
                                displayFilter = state.displayFilter,
                                aspectRatioMode = state.aspectRatioMode,
                                showBezel = true,
                                screenScale = state.screenScale,
                                screenOffsetX = state.screenOffsetX,
                                screenOffsetY = state.screenOffsetY,
                                screenRotation = state.screenRotation,
                                coreRotation = state.coreRotationDegrees,
                                coreVideoAspectRatio = state.coreVideoAspectRatio,
                                statusMessage = null,
                                isSnes = state.isSnesMode,
                                systemTag = currentSystemTag,
                                onOpenLibrary = onOpenLibrary,
                                useHardwareSurface = isHwActive,
                                onSurfaceCreated = { surface -> onSetSurface(surface) },
                                onSurfaceDestroyed = { onSetSurface(null) },
                                modifier = Modifier.fillMaxSize()
                            )

                            if (state.showOsd && nativeLibretro != null) {
                                TelemetryOsdOverlay(
                                    showOsd = state.showOsd,
                                    nativeLibretro = nativeLibretro,
                                    systemTag = currentSystemTag,
                                    configuredScale = state.getResolutionScaleForSystem(currentSystemTag),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                        .zIndex(100f)
                                )
                            }
                        }
                    }
                } else {
                    // Borderless Stage (No Bezel overlay)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(if (hideVirtualControls) 2.5f else 1.0f)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RetroGameCanvas(
                            frameBitmap = frameBitmap,
                            frameTick = frameTick,
                            displayFilter = state.displayFilter,
                            aspectRatioMode = state.aspectRatioMode,
                            showBezel = false,
                            screenScale = state.screenScale,
                            screenScaleX = state.screenScaleX,
                            screenScaleY = state.screenScaleY,
                            screenOffsetX = state.screenOffsetX,
                            screenOffsetY = state.screenOffsetY,
                            screenRotation = state.screenRotation,
                            coreRotation = state.coreRotationDegrees,
                            coreVideoAspectRatio = state.coreVideoAspectRatio,
                            useHardwareSurface = isHwActive,
                            onSurfaceCreated = { surface -> onSetSurface(surface) },
                            onSurfaceDestroyed = { onSetSurface(null) },
                            modifier = Modifier.fillMaxSize()
                        )



                        if (state.showOsd && nativeLibretro != null) {
                            TelemetryOsdOverlay(
                                showOsd = state.showOsd,
                                nativeLibretro = nativeLibretro,
                                systemTag = currentSystemTag,
                                configuredScale = state.getResolutionScaleForSystem(currentSystemTag),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .zIndex(100f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Virtual Touch Gamepad Controls — ALWAYS visible in portrait (vertical) orientation
                GameBoyController(
                    onButtonChange = onButtonChange,
                    onSaveState = onSaveState,
                    onLoadState = onLoadState,
                    onTogglePause = onTogglePause,
                    isPaused = state.isPaused,
                    onFastForwardToggle = onFastForwardToggle,
                    isFastForward = state.isFastForward,
                    onReset = {
                        if (state.isGameLoaded) {
                            showResetConfirmDialog = true
                        } else {
                            onReset()
                        }
                    },
                    onToggleMute = onToggleMute,
                    isMuted = state.isMuted,
                    onToggleOverlay = { onSetShowBezel(!state.showBezel) },
                    showBezel = state.showBezel,
                    isNes = currentSystemTag == "NES",
                    isGba = currentSystemTag == "GBA",
                    isSnes = currentSystemTag in listOf("SNES", "SNES_MSU1", "MSU1", "SATELLAVIEW", "SUFAMI"),
                    isSega32x = currentSystemTag == "32X",
                    isSegaGenesis = currentSystemTag in listOf("MD", "GENESIS", "MEGADRIVE", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD"),
                    isSegaCd = currentSystemTag in listOf("SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD") || state.isSegaCdMode,
                    isSegaMasterSystem = currentSystemTag == "SMS" || currentSystemTag == "SG1000",
                    isSegaGameGear = currentSystemTag == "GG",
                    isPce = currentSystemTag == "PCE" || currentSystemTag == "PCECD",
                    isSgx = currentSystemTag == "SGX",
                    isNgpc = currentSystemTag == "NGPC" || currentSystemTag == "NGP",
                    isWs = currentSystemTag == "WS",
                    isWsc = currentSystemTag == "WSC",
                    systemTag = currentSystemTag,
                    segaSixButtonLayout = state.segaSixButtonLayout,
                    onToggleSegaSixButtonLayout = onToggleSegaSixButtonLayout,
                    onAnalogStick = onAnalogStick,
                    controlsOpacity = state.controlsOpacity,
                    controlsScale = state.controlsScale,
                    hapticEnabled = state.hapticEnabled,
                    hapticIntensity = state.hapticIntensity,
                    showGcCStick = state.appSettings.gcShowCStickOverlay,
                    controlOffsets = editingOffsets,
                    isEditingControls = isEditingControlsLayout,
                    snapStepPx = snapStepPx,
                    onUpdateControlOffsets = { editingOffsets = it },
                    selectedControlIds = selectedControlIds,
                    onToggleControlSelection = toggleControlSelection,
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxWidth()
                )
            }
            }
        } else {
            // -------------------------------------------------------------
            // LANDSCAPE ARCADE / TABLET LAYOUT
            // -------------------------------------------------------------
            LandscapeGameLayout(
                state = state,
                frameBitmap = frameBitmap,
                frameTick = frameTick,
                hideVirtualControls = hideVirtualControls,
                onButtonChange = onButtonChange,
                onSaveState = onSaveState,
                onLoadState = onLoadState,
                onTogglePause = onTogglePause,
                onFastForwardToggle = onFastForwardToggle,
                onReset = {
                    if (state.isGameLoaded) {
                        showResetConfirmDialog = true
                    } else {
                        onReset()
                    }
                },
                onToggleMute = onToggleMute,
                onSetShowBezel = onSetShowBezel,
                onCycleAspectRatio = onCycleAspectRatio,
                onCycleDisplayFilter = onCycleDisplayFilter,
                onStopEmulation = onStopEmulation,
                onOpenSettings = onOpenSettings,
                onOpenLogs = { showLogsDialog = true },
                onOpenPauseMenu = { showPauseMenu = true },
                onOpenBios = { showBiosDialog = true },
                onOpenLibrary = {
                    if (state.isGameLoaded) {
                        showExitConfirmDialog = true
                    } else {
                        onOpenLibrary()
                    }
                },
                onToggleSegaSixButtonLayout = onToggleSegaSixButtonLayout,
                onAnalogStick = onAnalogStick,
                isHwRenderActive = isHwRenderActive,
                onSetSurface = onSetSurface,
                onToggleOsd = onToggleOsd,
                onOpenNdsTvConfig = { showNdsTvDialog = true },
                nativeLibretro = nativeLibretro,
                controlOffsets = editingOffsets,
                isEditingControls = isEditingControlsLayout,
                snapStepPx = snapStepPx,
                onUpdateControlOffsets = { editingOffsets = it },
                selectedControlIds = selectedControlIds,
                onToggleControlSelection = toggleControlSelection,
                isTopBarHidden = isTopActionBarHidden,
                onToggleTopBarHidden = { isTopActionBarHidden = !isTopActionBarHidden }
            )
        }

        // Right-edge restore arrow when portrait handheld top action bar is hidden
        if (!isLandscape && !isNdsSystem && isTopActionBarHidden) {
            Surface(
                onClick = { isTopActionBarHidden = false },
                shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                color = Color(0xC82E3440),
                border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 2.dp)
                    .size(width = 30.dp, height = 34.dp)
                    .zIndex(95f)
                    .testTag("btn_port_expand_topbar")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Mostrar barra superior",
                        tint = Color(0xFFEBCB8B),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // UNIVERSAL FLOATING HUD TOAST (Always visible in Landscape & Portrait)
        // -------------------------------------------------------------
        AnimatedVisibility(
            visible = state.statusMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isLandscape) 10.dp else 44.dp)
                .zIndex(999f)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xEE1E222A),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF88C0D0)),
                shadowElevation = 8.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    val icon = when {
                        state.isRewinding -> Icons.Default.FastRewind
                        state.isFastForward -> Icons.Default.Speed
                        state.statusMessage?.contains("Pausa", ignoreCase = true) == true -> Icons.Default.Pause
                        state.statusMessage?.contains("Filtro", ignoreCase = true) == true -> Icons.Default.Tune
                        state.statusMessage?.contains("Aspecto", ignoreCase = true) == true || state.statusMessage?.contains("Pantalla", ignoreCase = true) == true -> Icons.Default.AspectRatio
                        state.statusMessage?.contains("Paleta", ignoreCase = true) == true -> Icons.Default.Palette
                        state.statusMessage?.contains("Guardado", ignoreCase = true) == true || state.statusMessage?.contains("Savestate", ignoreCase = true) == true -> Icons.Default.Save
                        else -> Icons.Default.Info
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (state.isRewinding) Color(0xFFEBCB8B) else if (state.isFastForward) Color(0xFFBF616A) else Color(0xFF88C0D0),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.statusMessage ?: "",
                        color = Color(0xFFECEFF4),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        // -------------------------------------------------------------
        // SAVESTATE FOUND BANNER (Shows when savestates are available on game boot)
        // -------------------------------------------------------------
        AnimatedVisibility(
            visible = state.pendingSavestateBanner != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isLandscape) 12.dp else 52.dp)
                .zIndex(1000f)
        ) {
            val banner = state.pendingSavestateBanner
            if (banner != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFA2E3440),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFEBCB8B)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = Color(0xFFEBCB8B),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "Estado rápido encontrado (Ranura ${banner.slot})",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = banner.formattedDate,
                                color = Color(0xFFD8DEE9),
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { onLoadPendingSavestateBanner() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBCB8B), contentColor = Color(0xFF2E3440)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Cargar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { onDismissSavestateBanner() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = Color(0xFFD8DEE9),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // RETROACHIEVEMENTS OSD POPUP (Floats above both Canvas and hardware SurfaceView)
        // -------------------------------------------------------------
        val raBanner = state.retroAchievements.activeBanner
        if (raBanner != null) {
            val accentColor = when (raBanner.kind) {
                RaBannerKind.ACHIEVEMENT_UNLOCKED,
                RaBannerKind.GAME_COMPLETED -> Color(0xFFEBCB8B)
                RaBannerKind.GAME_LOADED -> Color(0xFF88C0D0)
                RaBannerKind.WARNING -> Color(0xFFD08770)
            }
            val topPadding = when {
                state.statusMessage != null && isLandscape -> 54.dp
                state.statusMessage != null -> 92.dp
                isLandscape -> 12.dp
                else -> 48.dp
            }
            Popup(
                alignment = Alignment.TopCenter,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                    clippingEnabled = false
                )
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = topPadding, start = 16.dp, end = 16.dp)
                        .widthIn(max = 430.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xF2181C24),
                        border = BorderStroke(1.8.dp, accentColor),
                        shadowElevation = 14.dp,
                        modifier = Modifier.testTag("ra_achievement_popup")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (raBanner.kind == RaBannerKind.WARNING) Icons.Default.Warning else Icons.Default.EmojiEvents,
                                        contentDescription = "Logro de RetroAchievements",
                                        tint = accentColor,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = raBanner.badgeLabel,
                                        color = accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp
                                    )
                                    if (raBanner.points > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accentColor.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = "+${raBanner.points} pts",
                                                color = accentColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (raBanner.title.isNotBlank()) {
                                    Text(
                                        text = raBanner.title,
                                        color = Color(0xFFECEFF4),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2
                                    )
                                }
                                if (raBanner.description.isNotBlank()) {
                                    Text(
                                        text = raBanner.description,
                                        color = Color(0xFFD8DEE9),
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp,
                                        maxLines = 3
                                    )
                                }
                            }
                            if (state.raTotalCount > 0 && (raBanner.kind == RaBannerKind.ACHIEVEMENT_UNLOCKED || raBanner.kind == RaBannerKind.GAME_COMPLETED)) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF2E3440),
                                    border = BorderStroke(1.dp, Color(0xFF4C566A))
                                ) {
                                    Text(
                                        text = "${state.raUnlockedCount}/${state.raTotalCount}",
                                        color = Color(0xFFA3BE8C),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isEditingControlsLayout) {
            if (showGridOverlay) {
                ControlsAlignmentGridOverlay(
                    gridSpacingDp = gridSpacingDp,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(90f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f),
                contentAlignment = Alignment.TopCenter
            ) {
                EditControlsOverlayToolbar(
                    systemTag = currentSystemTag,
                    isCollapsed = isEditToolbarCollapsed,
                    onToggleCollapse = { isEditToolbarCollapsed = !isEditToolbarCollapsed },
                    selectedCount = selectedControlIds.size,
                    onClearSelection = { selectedControlIds = emptySet() },
                    showGrid = showGridOverlay,
                    onToggleGrid = { showGridOverlay = !showGridOverlay },
                    enableSnap = enableGridSnap,
                    onToggleSnap = { enableGridSnap = !enableGridSnap },
                    syncGroup = syncGroupControls,
                    onToggleSyncGroup = { syncGroupControls = !syncGroupControls },
                    onSave = {
                        onSaveControlOffsets(currentSystemTag, isLandscape, editingOffsets, syncGroupControls)
                        isEditingControlsLayout = false
                        isEditToolbarCollapsed = false
                        selectedControlIds = emptySet()
                    },
                    onReset = {
                        onResetControlOffsets(currentSystemTag, isLandscape, syncGroupControls)
                        editingOffsets = ControlGroupOffsets()
                        selectedControlIds = emptySet()
                    },
                    onClose = {
                        isEditingControlsLayout = false
                        isEditToolbarCollapsed = false
                        selectedControlIds = emptySet()
                    },
                    modifier = Modifier.padding(top = if (isLandscape) 4.dp else 20.dp)
                )
            }
        }
    }

    // -------------------------------------------------------------
    // MODAL DIALOGS
    // -------------------------------------------------------------

    // 0. In-Game Pause Menu Dialog (Triggered by Back button on handhelds / Anbernic or UI button)
    if (showPauseMenu || state.showPauseMenu) {
        InGamePauseMenuDialog(
            state = state,
            onDismiss = dismissPauseMenu,
            onResume = dismissPauseMenu,
            onSaveState = onSaveState,
            onLoadState = {
                onLoadState()
                dismissPauseMenu()
            },
            onSelectSaveSlot = onSelectSaveSlot,
            onFastForwardToggle = onFastForwardToggle,
            onReset = {
                dismissPauseMenu()
                showResetConfirmDialog = true
            },
            onToggleMute = onToggleMute,
            onSetShowBezel = onSetShowBezel,
            onSetAutoHideControls = onSetAutoHideControls,
            onToggleIgnoreInputDevice = onToggleIgnoreInputDevice,
            onSetLandscapeControlsOpacity = onSetLandscapeControlsOpacity,
            onSetSkipBios = onSetSkipBios,
            onCycleScreenRotation = onCycleScreenRotation,
            onToggleDeviceOrientation = onToggleDeviceOrientation,
            onSetScreenOrientationMode = onSetScreenOrientationMode,
            onOpenScreenCalibration = {
                dismissPauseMenu()
                showScreenCalibrationDialog = true
            },
            onMoveControlsOverlay = {
                dismissPauseMenu()
                isEditToolbarCollapsed = false
                isEditingControlsLayout = true
            },
            onOpenLibrary = {
                dismissPauseMenu()
                if (state.isGameLoaded) {
                    showExitConfirmDialog = true
                } else {
                    onOpenLibrary()
                }
            },
            onOpenSettings = {
                dismissPauseMenu()
                onOpenSettings()
            },
            onOpenLogs = {
                dismissPauseMenu()
                showLogsDialog = true
            },
            onExitApp = {
                dismissPauseMenu()
                onExitApp()
            },
            onToggleOsd = onToggleOsd,
            isNdsSystem = isNdsSystem,
            onOpenNdsTvConfig = {
                dismissPauseMenu()
                showNdsTvDialog = true
            },
            onOpenAchievements = {
                dismissPauseMenu()
                onRefreshCurrentGameAchievements()
                showGameAchievementsDialog = true
            },
            onDeleteGameBezel = onDeleteGameBezel
        )
    }

    if (showGameAchievementsDialog) {
        GameAchievementsDialog(
            state = state,
            onRefresh = onRefreshCurrentGameAchievements,
            onDismiss = { showGameAchievementsDialog = false }
        )
    }

    // 1. Custom Key Mapping Dialog
    if (showKeyMapDialog) {
        KeyMappingDialog(
            menuButtonKeyCode = menuButtonKeyCode,
            onSetMenuButton = onSetMenuButton,
            onDismiss = { showKeyMapDialog = false },
            onSaveMapping = onSaveKeyMapping,
            onResetDefaults = onResetKeyMappings
        )
    }

    // 1.5. In-Game Resume Game Dialog (Savestate / Battery Save / Fresh Start)
    if (state.showInGameResumeDialog && state.inGameResumeStatus != null) {
        ResumeGameDialog(
            status = state.inGameResumeStatus,
            onDismiss = onDismissInGameResumeDialog,
            onResumeSavestate = { slotInfo -> onConfirmInGameResumeWithMode(StartGameMode.LOAD_SAVESTATE, slotInfo.slot) },
            onResumeSram = { onConfirmInGameResumeWithMode(StartGameMode.NORMAL, null) },
            onFreshStart = { onConfirmInGameResumeWithMode(StartGameMode.FRESH_START, null) }
        )
    }

    // 3. Telemetry Logs & Telegram Sharing Dialog
    if (showLogsDialog) {
        LogsViewerDialog(
            nativeLogs = getNativeLogs(),
            onDismiss = { showLogsDialog = false },
            onCopyLogs = { TelemetryLogger.copyToClipboard(context, getNativeLogs()) },
            onShareTelegram = { TelemetryLogger.shareToTelegramOrApps(context, getNativeLogs()) },
            onClearLogs = onClearLogs
        )
    }

    if (showBiosDialog) {
        BiosDialog(
            state = state,
            onDismiss = { showBiosDialog = false },
            onSetSkipBiosForSystem = onSetSkipBiosForSystem,
            onSelectActiveBios = onSelectActiveBios,
            onRefreshBiosStatus = onRefreshBiosStatus,
            onImportBiosFiles = onImportBiosFiles,
            onSelectBiosFolder = onSelectBiosFolder
        )
    }

    // 4. Exit Confirmation Dialog
    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.72f else 0.92f)
                .widthIn(max = 520.dp),
            title = {
                Text("¿Guardar partida antes de salir?", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
            },
            text = {
                Text(
                    "Estás jugando a '${state.currentGameTitle.ifBlank { "Juego actual" }}'. ¿Deseas guardar una partida rápida (savestate) antes de salir a la biblioteca?",
                    color = Color(0xFFD8DEE9),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        TelemetryLogger.log("STOP_FLOW", "Diálogo Salir: Guardar y Salir")
                        onSaveStateSilent()
                        showExitConfirmDialog = false
                        onOpenLibrary()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
                ) {
                    Text("Guardar y Salir", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            TelemetryLogger.log("STOP_FLOW", "Diálogo Salir: Salir sin Guardar")
                            showExitConfirmDialog = false
                            onOpenLibrary()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                    ) {
                        Text("Salir sin Guardar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showExitConfirmDialog = false }) {
                        Text("Cancelar", color = Color(0xFFECEFF4))
                    }
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    // Stop Savestate Overwrite Confirmation Dialog
    if (showStopSavestateDialog) {
        AlertDialog(
            onDismissRequest = { showStopSavestateDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.72f else 0.92f)
                .widthIn(max = 520.dp),
            title = {
                Text("¿Sobrescribir estado guardado?", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
            },
            text = {
                Text(
                    "Ya existe un estado guardado (savestate) para este juego. ¿Deseas sobrescribirlo al detener?",
                    color = Color(0xFFD8DEE9),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        TelemetryLogger.log("STOP_FLOW", "Diálogo Detener: Sobrescribir y Detener")
                        showStopSavestateDialog = false
                        onSaveStateSilent()
                        baseStopEmulation()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Sobrescribir y Detener", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            TelemetryLogger.log("STOP_FLOW", "Diálogo Detener: Detener sin Sobrescribir")
                            showStopSavestateDialog = false
                            baseStopEmulation()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                    ) {
                        Text("Detener sin Sobrescribir", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showStopSavestateDialog = false }) {
                        Text("Cancelar", color = Color(0xFFECEFF4))
                    }
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    // 5. Reset Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.72f else 0.92f)
                .widthIn(max = 520.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF88C0D0))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("¿Reiniciar juego?", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "¿Deseas guardar el estado actual antes de reiniciar '${state.currentGameTitle}'?",
                        color = Color(0xFFD8DEE9),
                        fontSize = 14.sp
                    )
                    Text(
                        "Si no guardas, volverás al inicio del juego y se perderá el progreso no almacenado.",
                        color = Color(0xFF88C0D0),
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveState()
                        showResetConfirmDialog = false
                        onReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar y Reiniciar", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            showResetConfirmDialog = false
                            onReset()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                    ) {
                        Text("Reiniciar sin Guardar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showResetConfirmDialog = false }) {
                        Text("Cancelar", color = Color(0xFFECEFF4))
                    }
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    // 6. Core Required Dialog
    if (state.showCoreRequiredDialog) {
        AlertDialog(
            onDismissRequest = onDismissCoreRequired,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.72f else 0.92f)
                .widthIn(max = 520.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFEBCB8B))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Núcleo Libretro Requerido", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
                }
            },
            text = {
                Text(
                    "Esta aplicación requiere un núcleo binario Libretro (.so) como Gambatte o SameBoy. Puedes descargarlo directamente desde el actualizador oficial de Libretro en Ajustes o cargar un archivo .so desde tu almacenamiento.",
                    color = Color(0xFFD8DEE9),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissCoreRequired()
                        onOpenSettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
                ) {
                    Text("Configurar Núcleo", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissCoreRequired) {
                    Text("Cerrar", color = Color(0xFFECEFF4))
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    // 7. Screen / Overlay Calibration Dialog
    if (showScreenCalibrationDialog) {
        ScreenCalibrationDialog(
            state = state,
            onSetScreenScale = onSetScreenScale,
            onSetScreenScaleX = onSetScreenScaleX,
            onSetScreenScaleY = onSetScreenScaleY,
            onSetBezelScaleX = onSetBezelScaleX,
            onSetBezelScaleY = onSetBezelScaleY,
            onSetAspectRatioMode = onSetAspectRatioMode,
            onSetScreenOffsetX = onSetScreenOffsetX,
            onSetScreenOffsetY = onSetScreenOffsetY,
            onResetScreenGeometry = onResetScreenGeometry,
            onDismiss = { showScreenCalibrationDialog = false }
        )
    }

    // 8. Nintendo DS TV / External Display Dual-Screen Dialog
    if (showNdsTvDialog) {
        NdsTvConfigDialog(
            onDismiss = { showNdsTvDialog = false }
        )
    }
}

// -------------------------------------------------------------
// TOP BAR
// -------------------------------------------------------------
@Composable
fun GameTopBar(
    onOpenSearch: () -> Unit = {},
    onOpenBios: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onToggleFastBoot: () -> Unit = {},
    isFastBootActive: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onExitApp: () -> Unit = {},
    onOpenLogs: () -> Unit = {},
    onToggleOsd: () -> Unit = {},
    showOsd: Boolean = false,
    onOpenPauseMenu: () -> Unit = {},
    onCycleAspectRatio: () -> Unit = {},
    onCycleDisplayFilter: () -> Unit = {},
    onStopEmulation: () -> Unit = {},
    isGameLoaded: Boolean = false,
    isGamepadConnected: Boolean = false,
    systemTag: String = "GB",
    onOpenNdsTvConfig: (() -> Unit)? = null,
    onCollapseNdsTopBar: (() -> Unit)? = null,
    onCollapseTopBar: (() -> Unit)? = null,
    onToggleEditControls: (() -> Unit)? = null,
    isEditingControls: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isGameLoaded) {
                // 1. Parar emulación
                IconButton(
                    onClick = onStopEmulation,
                    modifier = Modifier.size(38.dp).testTag("btn_top_stop")
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "Parar emulación",
                        tint = Color(0xFFBF616A),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 1.5. Si es Nintendo DS o 3DS: Botón TV Dual Screen + Subir pantalla al tope
                val isDualScreenTopBar = systemTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS")
                if (isDualScreenTopBar && onOpenNdsTvConfig != null) {
                    IconButton(
                        onClick = onOpenNdsTvConfig,
                        modifier = Modifier.size(36.dp).testTag("btn_top_nds_tv")
                    ) {
                        Icon(
                            Icons.Default.Tv,
                            contentDescription = "Modo TV Dual Screen NDS/3DS",
                            tint = if (NdsDualScreenConfig.connectedTvDisplayName != null) Color(0xFFA3BE8C) else Color(0xFF00E5FF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (isDualScreenTopBar && onCollapseNdsTopBar != null) {
                    IconButton(
                        onClick = onCollapseNdsTopBar,
                        modifier = Modifier.size(36.dp).testTag("btn_top_nds_collapse")
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "Subir pantalla al borde superior",
                            tint = Color(0xFFEBCB8B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 2. Aspect Ratio
                IconButton(
                    onClick = onCycleAspectRatio,
                    modifier = Modifier.size(38.dp).testTag("btn_top_aspect_ratio")
                ) {
                    Icon(
                        Icons.Default.AspectRatio,
                        contentDescription = "Aspect Ratio",
                        tint = Color(0xFFEBCB8B),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 3. Shaders / Filtros
                IconButton(
                    onClick = onCycleDisplayFilter,
                    modifier = Modifier.size(38.dp).testTag("btn_top_shader")
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = "Filtros y Shaders",
                        tint = Color(0xFFB48EAD),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 4. Logs y Telemetría
                IconButton(
                    onClick = onOpenLogs,
                    modifier = Modifier.size(38.dp).testTag("btn_top_logs")
                ) {
                    Icon(
                        Icons.Default.BugReport,
                        contentDescription = "Logs y Telemetría",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 5. OSD Telemetría en pantalla
                IconButton(
                    onClick = onToggleOsd,
                    modifier = Modifier.size(38.dp).testTag("btn_top_osd")
                ) {
                    Icon(
                        Icons.Default.Speed,
                        contentDescription = "Telemetría OSD",
                        tint = if (showOsd) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 4.5. Mover Overlay de Controles
                if (onToggleEditControls != null) {
                    IconButton(
                        onClick = onToggleEditControls,
                        modifier = Modifier.size(38.dp).testTag("btn_top_move_controls")
                    ) {
                        Icon(
                            Icons.Default.Gamepad,
                            contentDescription = "Mover Controles Overlay",
                            tint = if (isEditingControls) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // 5. Ajustes ⚙️
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(38.dp).testTag("btn_top_settings")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Ajustes",
                        tint = Color(0xFFD8DEE9),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 6. Menú de Emulación ≡
                IconButton(
                    onClick = onOpenPauseMenu,
                    modifier = Modifier.size(38.dp).testTag("btn_top_menu")
                ) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = "Menú de emulación",
                        tint = Color(0xFFD8DEE9),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 7. Ocultar barra superior hacia la derecha
                if (onCollapseTopBar != null) {
                    IconButton(
                        onClick = onCollapseTopBar,
                        modifier = Modifier.size(34.dp).testTag("btn_top_collapse_bar")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Ocultar barra superior",
                            tint = Color(0xFFEBCB8B),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                // 1. Buscador
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.size(38.dp).testTag("btn_top_search")
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Buscar juego",
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 2. Icono Rayo FastBoot
                IconButton(
                    onClick = onToggleFastBoot,
                    modifier = Modifier.size(38.dp).testTag("btn_top_fastboot")
                ) {
                    Icon(
                        if (isFastBootActive) Icons.Default.Bolt else Icons.Default.PlayArrow,
                        contentDescription = if (isFastBootActive) "Fast Boot Activado" else "Fast Boot Desactivado",
                        tint = if (isFastBootActive) Color(0xFF00E5FF) else Color(0xFF88C0D0),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 3. Ajustes ⚙️
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(38.dp).testTag("btn_top_settings")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Ajustes",
                        tint = Color(0xFFD8DEE9),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // 4. Biblioteca / Menú ≡
                IconButton(
                    onClick = onOpenLibrary,
                    modifier = Modifier.size(38.dp).testTag("btn_top_menu")
                ) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = "Biblioteca",
                        tint = Color(0xFFD8DEE9),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// GAME BOY SCREEN BEZEL
// -------------------------------------------------------------
@Composable
fun GameBoyScreenBezel(
    gameTitle: String,
    cpuOverclock: Float,
    isFastForward: Boolean,
    isPaused: Boolean,
    isGameLoaded: Boolean,
    frameBitmap: Bitmap?,
    frameTick: Long = 0L,
    displayFilter: DisplayFilterMode,
    aspectRatioMode: AspectRatioMode,
    showBezel: Boolean,
    screenScale: Float = 1.0f,
    screenOffsetX: Float = 0f,
    screenOffsetY: Float = 0f,
    screenRotation: Int = 0,
    coreRotation: Int = 0,
    coreVideoAspectRatio: Float = 0f,
    statusMessage: String?,
    isSnes: Boolean = false,
    systemTag: String = if (isSnes) "SNES" else "GB",
    onOpenLibrary: () -> Unit,
    useHardwareSurface: Boolean = false,
    onSurfaceCreated: ((android.view.Surface) -> Unit)? = null,
    onSurfaceDestroyed: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("gameboy_bezel_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF4C5260)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF565E6E), Color(0xFF3F4552))
                    )
                )
                .border(2.dp, Color(0xFF2E333D), RoundedCornerShape(16.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Bezel Top Serigraphy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 1.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Classic Dual Color Stripes & Header text
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(3.dp)
                            .background(
                                when (systemTag) {
                                    "32X" -> Color(0xFFD31027) // 32X Red
                                    "MD", "GENESIS" -> Color(0xFFC0392B) // Sega Red
                                    "SG1000" -> Color(0xFFE06C75) // SG-1000 Coral Red
                                    "SMS" -> Color(0xFFC0392B) // SMS Red stripe
                                    "GG" -> Color(0xFFE74C3C) // Game Gear Red
                                    "SNES" -> Color(0xFF2080E0)
                                    "CPS1" -> Color(0xFFE53935)
                                    "CPS2" -> Color(0xFF1E88E5)
                                    "CPS3" -> Color(0xFF8E24AA)
                                    else -> Color(0xFF8B1E4B)
                                },
                                RoundedCornerShape(1.dp)
                            )
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(3.dp)
                            .background(
                                when (systemTag) {
                                    "32X" -> Color(0xFFD4AF37) // 32X Gold
                                    "MD", "GENESIS" -> Color(0xFFE0B020) // Sega Gold
                                    "SG1000" -> Color(0xFF88C0D0) // SG-1000 Cyan stripe
                                    "SMS" -> Color(0xFFECEFF4) // SMS White/Silver stripe
                                    "GG" -> Color(0xFFF1C40F) // Game Gear Yellow
                                    "SNES" -> Color(0xFFE03030)
                                    "CPS1" -> Color(0xFFD4AF37)
                                    "CPS2" -> Color(0xFFECEFF4)
                                    "CPS3" -> Color(0xFFF1C40F)
                                    else -> Color(0xFF2B4C7E)
                                },
                                RoundedCornerShape(1.dp)
                            )
                    )
                    if (systemTag == "GG") {
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(3.dp)
                                .background(Color(0xFF3498DB), RoundedCornerShape(1.dp)) // Game Gear Blue
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (systemTag) {
                            "32X" -> "32-BIT RISC HIGH DEFINITION GRAPHICS"
                            "MD", "GENESIS" -> "16-BIT HIGH DEFINITION GRAPHICS"
                            "SG1000" -> "SEGA COMPUTER GAME"
                            "SMS" -> "POWER BASE SYSTEM"
                            "GG" -> "COLOR PORTABLE SYSTEM"
                            "SNES" -> "SUPER NINTENDO ENTERTAINMENT SYSTEM"
                            "GBC" -> "GAME BOY COLOR"
                            "CPS1" -> "CAPCOM PLAY SYSTEM - CP SYSTEM I"
                            "CPS2" -> "CAPCOM PLAY SYSTEM II - CP SYSTEM II"
                            "CPS3" -> "CAPCOM PLAY SYSTEM III - CP SYSTEM III"
                            else -> "DOT MATRIX WITH STEREO SOUND"
                        },
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1E222A),
                        letterSpacing = 0.5.sp
                    )
                }

                // Battery LED Indicator
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    if (isGameLoaded) Color(0xFFFF2A2A) else Color(0xFF4A1010),
                                    CircleShape
                                )
                                .border(0.5.dp, Color(0xFF200000), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "BATTERY",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E222A)
                        )
                    }
                }
            }

            // LCD Canvas Display Box (Center container)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val gbBezelAspect = when {
                    aspectRatioMode == AspectRatioMode.FULL_SCREEN -> AspectRatioMode.FULL_SCREEN
                    aspectRatioMode == AspectRatioMode.SQUARE_1_1 -> AspectRatioMode.SQUARE_1_1
                    systemTag in listOf("GB", "GBC", "DMG", "GBA", "WS", "WSC", "NGP", "NGPC") -> AspectRatioMode.ORIGINAL_10_9
                    else -> aspectRatioMode
                }
                RetroGameCanvas(
                    frameBitmap = frameBitmap,
                    frameTick = frameTick,
                    displayFilter = displayFilter,
                    aspectRatioMode = gbBezelAspect,
                    showBezel = false,
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    screenRotation = screenRotation,
                    coreRotation = coreRotation,
                    coreVideoAspectRatio = coreVideoAspectRatio,
                    useHardwareSurface = useHardwareSurface,
                    onSurfaceCreated = onSurfaceCreated,
                    onSurfaceDestroyed = onSurfaceDestroyed,
                    modifier = Modifier.fillMaxSize()
                )

                // OSD Notification Banner
                if (statusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xEE1E222A),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF88C0D0)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                    ) {
                        Text(
                            text = statusMessage,
                            color = Color(0xFFECEFF4),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Real-time HUD badges (Fast Forward, Overclock, Paused)
                if (isGameLoaded) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isFastForward) {
                            Surface(color = Color(0xCCBF616A), shape = RoundedCornerShape(3.dp)) {
                                Text("2.5X", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp))
                            }
                        }
                        if (cpuOverclock > 1.05f) {
                            Surface(color = Color(0xCC5E81AC), shape = RoundedCornerShape(3.dp)) {
                                Text("${cpuOverclock}x", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp))
                            }
                        }
                        if (isPaused) {
                            Surface(color = Color(0xCCEBCB8B), shape = RoundedCornerShape(3.dp)) {
                                Text("PAUSA", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.Black, modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp))
                            }
                        }
                    }
                }
            }

            // Bezel Bottom Brand Logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (systemTag) {
                    "32X" -> {
                        Text(
                            text = "SEGA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "32X",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFD31027),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = Color(0xFFD4AF37)
                        ) {
                            Text(
                                text = "32-BIT RISC",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF181B20),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    "MD", "GENESIS" -> {
                        Text(
                            text = "SEGA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MEGA DRIVE",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = Color(0xFFC0392B)
                        ) {
                            Text(
                                text = "16-BIT",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    "SG1000" -> {
                        Text(
                            text = "SEGA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SG-1000",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "SMS" -> {
                        Text(
                            text = "SEGA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MASTER SYSTEM",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "GG" -> {
                        Text(
                            text = "SEGA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GAME GEAR",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFE74C3C), CircleShape))
                            Box(modifier = Modifier.size(6.dp).background(Color(0xFFF1C40F), CircleShape))
                            Box(modifier = Modifier.size(6.dp).background(Color(0xFF3498DB), CircleShape))
                        }
                    }
                    "SNES" -> {
                        Text(
                            text = "Nintendo",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E222A),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "SUPER NINTENDO",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "GBC" -> {
                        Text(
                            text = "Nintendo",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E222A),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "GAME BOY",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("C", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFBF616A))
                        Text("O", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF5E81AC))
                        Text("L", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFEBCB8B))
                        Text("O", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFA3BE8C))
                        Text("R", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFB48EAD))
                    }
                    "CPS1" -> {
                        Text(
                            text = "Capcom",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE53935),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "PLAY SYSTEM",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "CPS2" -> {
                        Text(
                            text = "Capcom",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E88E5),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "PLAY SYSTEM II",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "CPS3" -> {
                        Text(
                            text = "Capcom",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8E24AA),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "PLAY SYSTEM III",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "NEOCD", "NEOGEOCD", "NEO_GEO_CD", "NEO GEO CD" -> {
                        Text(
                            text = "SNK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC2185B),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "NEO GEO CD",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    "NEOGEO", "NEO_GEO", "NEO GEO", "NG", "AES", "MVS" -> {
                        Text(
                            text = "SNK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD32F2F),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "NEO GEO",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                    else -> {
                        Text(
                            text = "Nintendo",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E222A),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "GAME BOY",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF1E222A),
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LANDSCAPE ADAPTIVE LAYOUT
// -------------------------------------------------------------
@Composable
fun LandscapeGameLayout(
    state: EmulatorState,
    frameBitmap: Bitmap?,
    frameTick: Long = 0L,
    hideVirtualControls: Boolean,
    onButtonChange: (Int) -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    onTogglePause: () -> Unit,
    onFastForwardToggle: () -> Unit,
    onReset: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleAspectRatio: () -> Unit = {},
    onCycleDisplayFilter: () -> Unit = {},
    onStopEmulation: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenPauseMenu: () -> Unit = {},
    onToggleSegaSixButtonLayout: () -> Unit = {},
    onSetShowBezel: (Boolean) -> Unit = {},
    onAnalogStick: ((Int, Int, Float, Float) -> Unit)? = null,
    isHwRenderActive: Boolean = false,
    onSetSurface: (android.view.Surface?) -> Unit = {},
    onOpenBios: () -> Unit = {},
    onToggleOsd: () -> Unit = {},
    onOpenNdsTvConfig: () -> Unit = {},
    nativeLibretro: NativeLibretro? = null,
    controlOffsets: ControlGroupOffsets = ControlGroupOffsets(),
    isEditingControls: Boolean = false,
    snapStepPx: Float = 0f,
    onUpdateControlOffsets: ((ControlGroupOffsets) -> Unit)? = null,
    selectedControlIds: Set<String> = emptySet(),
    onToggleControlSelection: (String) -> Unit = {},
    isTopBarHidden: Boolean = false,
    onToggleTopBarHidden: () -> Unit = {},
    onOpenLibrary: () -> Unit
) {
    val view = LocalView.current
    var currentMask by remember { mutableIntStateOf(0) }

    fun updateMask(newMask: Int) {
        if (isEditingControls) return
        if (currentMask != newMask) {
            currentMask = newMask
            onButtonChange(newMask)
        }
    }

    fun setButtonBit(bit: Int, pressed: Boolean) {
        if (isEditingControls) return
        val newMask = if (pressed) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            currentMask or bit
        } else {
            currentMask and bit.inv()
        }
        updateMask(newMask)
    }

    val latestOffsetsState = rememberUpdatedState(controlOffsets)
    val latestOnUpdateState = rememberUpdatedState(onUpdateControlOffsets)
    val latestOnToggleSelectState = rememberUpdatedState(onToggleControlSelection)
    val landscapeEditContext = ControlEditContext(
        isEditing = isEditingControls,
        offsets = controlOffsets,
        onDragElement = { elementId, dx, dy ->
            latestOnUpdateState.value?.invoke(
                latestOffsetsState.value.withButtonDelta(elementId, dx, dy)
            )
        },
        onSetElementOffset = { elementId, x, y ->
            latestOnUpdateState.value?.invoke(
                latestOffsetsState.value.withButtonOffset(elementId, x, y)
            )
        },
        onSetMultipleElementOffsets = { batchUpdates ->
            latestOnUpdateState.value?.invoke(
                latestOffsetsState.value.withMultipleButtonOffsets(batchUpdates)
            )
        },
        selectedIds = selectedControlIds,
        onToggleSelect = { elementId ->
            latestOnToggleSelectState.value.invoke(elementId)
        },
        snapStepPx = snapStepPx
    )

    val ext = state.currentGameRom?.extension?.lowercase() ?: ""
    val coreName = state.coreInfo.name.lowercase()

    val fileNameLower = state.currentGameRom?.fileName?.lowercase() ?: ""
    val rom = state.currentGameRom

    val folderResolvedLand = if (rom != null) SystemPathResolver.resolveFolderSystemFromPath(rom.uri.toString()) else null
    val rawLandTag = (rom?.systemTag?.uppercase()?.trim()?.takeIf { it.isNotBlank() } ?: state.systemTag.uppercase().trim().takeIf { it.isNotBlank() })

    val sysTag = when {
        rawLandTag in listOf("GCHD", "GAMECUBEHD", "GAMECUBE_HD", "GAMECUBE HD", "NINTENDO GAMECUBE HD") -> "GCHD"
        rawLandTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE") -> "TRIFORCE"
        folderResolvedLand != null -> when {
            folderResolvedLand in listOf("NEOGEO", "NEOGEOCD", "NEOCD") -> {
                when {
                    ext in listOf("chd", "cue", "ccd", "iso") -> "NEOCD"
                    ext in listOf("zip", "7z", "neo") -> "NEOGEO"
                    folderResolvedLand == "NEOGEOCD" -> "NEOCD"
                    else -> folderResolvedLand
                }
            }
            else -> folderResolvedLand
        }
        rawLandTag in listOf("NEOGEOCD", "NEOCD", "NEO_GEO_CD", "NEO-GEO-CD", "NEOGEO_CD", "NEOGEO-CD", "NEO GEO CD", "NEOGEO CD", "SNK NEO GEO CD", "SNK_NEOGEOCD", "NGCD", "NEOCDZ") ->
            if (ext in listOf("zip", "7z", "neo")) "NEOGEO" else "NEOCD"
        rawLandTag in listOf("NEOGEO", "NEO_GEO", "NEO-GEO", "NEO GEO", "SNK NEO GEO", "SNK_NEOGEO", "NG", "AES", "MVS") ->
            if (ext in listOf("chd", "cue", "ccd", "iso")) "NEOCD" else "NEOGEO"
        rawLandTag in listOf("CPS1", "CAPCOM CPS1", "CAPCOM_CPS1", "CAPCOM CPS-1", "CAPCOM-CPS-1") -> "CPS1"
        rawLandTag in listOf("CPS2", "CAPCOM CPS2", "CAPCOM_CPS2", "CAPCOM CPS-2", "CAPCOM-CPS-2") -> "CPS2"
        rawLandTag in listOf("CPS3", "CAPCOM CPS3", "CAPCOM_CPS3", "CAPCOM CPS-3", "CAPCOM-CPS-3") -> "CPS3"
        rawLandTag in listOf("NAOMI2", "SEGA NAOMI 2", "SEGA_NAOMI_2", "SEGANAOMI2") -> "NAOMI2"
        rawLandTag in listOf("NAOMI", "SEGA NAOMI", "SEGA_NAOMI", "SEGANAOMI") -> "NAOMI"
        rawLandTag in listOf("ATOMISWAVE", "SAMMY ATOMISWAVE", "SAMMY_ATOMISWAVE", "AW") -> "ATOMISWAVE"
        rawLandTag in listOf("GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE") -> "GC"
        rawLandTag in listOf("WII", "NINTENDO_WII", "NINTENDO WII") -> "WII"
        rawLandTag in listOf("DREAMCAST", "DC", "SEGA DREAMCAST", "SEGA_DREAMCAST", "SEGADREAMCAST") -> "DREAMCAST"
        rawLandTag in listOf("SATURN", "SEGA SATURN", "SEGA_SATURN", "SEGASATURN") -> "SATURN"
        rawLandTag in listOf("PSX", "PS1", "PLAYSTATION", "SONY PLAYSTATION", "PSONE") -> "PSX"
        rawLandTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATIONPORTABLE", "PPSSPP") -> "PSP"
        rawLandTag in listOf("N64", "NINTENDO64", "NINTENDO_64", "NINTENDO 64") -> "N64"
        rawLandTag in listOf("NDS", "DS", "NINTENDO DS", "NINTENDODS", "NINTENDO_DS") -> "NDS"
        rawLandTag in listOf("SG1000", "SG-1000", "SEGA SG-1000", "SEGA_SG1000", "SEGA-SG1000", "SEGASG1000", "SC3000", "SC-3000") -> "SG1000"

        // Nintendo DS (.nds, .dsi, nds list, NDS tab)
        ext in listOf("nds", "dsi") ||
                (rom != null && state.ndsRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.NINTENDO_DS) ||
                state.systemTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS", "NINTENDO DS") ||
                fileNameLower.contains(".nds") || fileNameLower.contains(".dsi") ||
                coreName.contains("melonds") || coreName.contains("desmume") -> "NDS"

        // Sony PSP (.cso, .prx, psp list, PSP tab, PPSSPP core)
        ext in listOf("cso", "prx") ||
                (rom != null && state.pspRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SONY_PSP) ||
                state.systemTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATIONPORTABLE") ||
                state.isPspMode ||
                coreName.contains("ppsspp") -> "PSP"

        // 0. Sega 32X Priority
        ext == "32x" ||
                (rom != null && state.sega32xRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_32X) ||
                (rom == null && state.systemTag == "32X") ||
                state.systemTag == "32X" ||
                fileNameLower.contains("32x") ||
                state.isSega32xMode -> "32X"

        // 1. Game Gear Priority
        ext == "gg" ||
                (rom != null && state.segaGameGearRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_GAME_GEAR) ||
                (rom == null && state.systemTag == "GG") ||
                (state.systemTag == "GG" && ext !in listOf("md", "gen", "smd", "sms", "sfc", "smc", "gb", "gbc")) ||
                fileNameLower.contains("game gear") || fileNameLower.contains("gamegear") ||
                state.isSegaGameGearMode -> "GG"

        // 1.5. Sega SG-1000 Priority
        ext in listOf("sg", "sc", "sf7", "mv") ||
                (rom != null && state.segaSg1000RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_SG1000) ||
                (rom == null && state.systemTag == "SG1000") ||
                (state.systemTag == "SG1000" && ext !in listOf("md", "gen", "smd", "sms", "gg", "sfc", "smc", "gb", "gbc")) ||
                fileNameLower.contains("sg-1000") || fileNameLower.contains("sg1000") ||
                state.isSegaSg1000Mode -> "SG1000"

        // 2. Master System Priority
        ext == "sms" ||
                (rom != null && state.segaMasterSystemRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_MASTER_SYSTEM) ||
                (rom == null && state.systemTag == "SMS") ||
                (state.systemTag == "SMS" && ext !in listOf("md", "gen", "smd", "gg", "sg", "sfc", "smc", "gb", "gbc")) ||
                fileNameLower.contains("master system") || fileNameLower.contains("mastersystem") ||
                state.isSegaMasterSystemMode -> "SMS"

        // 2b. Mega Drive MSU Priority
        (rom != null && state.megadriveMsuRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.MEGADRIVE_MSU) ||
                (state.systemTag in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD")) -> "MEGADRIVE_MSU"

        // 3. Mega Drive / Genesis Priority
        ext in listOf("md", "gen", "smd") ||
                (rom != null && state.segaGenesisRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SEGA_GENESIS) ||
                (rom == null && state.systemTag in listOf("MD", "GENESIS")) ||
                (state.systemTag in listOf("MD", "GENESIS") && ext !in listOf("gg", "sms", "sfc", "smc", "gb", "gbc")) ||
                fileNameLower.contains("genesis") || fileNameLower.contains("mega drive") || fileNameLower.contains("megadrive") ||
                state.isSegaGenesisMode -> "MD"

        // 3.8. Nintendo Satellaview (BS-X) Priority
        ext == "bs" ||
                (rom != null && state.satellaviewRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SATELLAVIEW) ||
                state.systemTag in listOf("SATELLAVIEW", "BSX", "BS-X") -> "SATELLAVIEW"

        // 3.9. Sufami Turbo Priority
        ext == "st" ||
                (rom != null && state.sufamiRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SUFAMI_TURBO) ||
                state.systemTag in listOf("SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO") -> "SUFAMI"

        // 4. Super Nintendo Priority
        ext in listOf("sfc", "smc", "fig", "swc") ||
                (rom != null && state.snesRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SNES) ||
                (rom == null && state.systemTag == "SNES") ||
                (state.systemTag == "SNES" && ext !in listOf("gg", "sms", "md", "gen", "smd", "gb", "gbc")) ||
                fileNameLower.contains("snes") || fileNameLower.contains("super nintendo") ||
                state.isSnesMode -> "SNES"

        // 5. Game Boy Color Priority
        ext == "gbc" ||
                state.selectedLibraryTab == LibraryTab.GAME_BOY_COLOR ||
                (rom != null && state.gbcRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom?.isColor == true) -> "GBC"

        // PC Engine CD / TurboGrafx-CD
        (rom != null && state.pceCdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.PC_ENGINE_CD) ||
                state.systemTag in listOf("PCECD", "PCE-CD", "PCE_CD", "PCENGINECD", "TGCD") -> "PCECD"

        // PC Engine / TurboGrafx-16
        ext in listOf("pce", "tg16") ||
                (rom != null && state.pceRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.PC_ENGINE) ||
                state.systemTag == "PCE" || state.isPceMode -> "PCE"

        // SuperGrafx
        ext == "sgx" ||
                (rom != null && state.sgxRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.SUPERGRAFX) ||
                state.systemTag == "SGX" || state.isSgxMode -> "SGX"

        // Neo Geo Pocket Color
        ext in listOf("ngc", "ngpc") ||
                (rom != null && state.ngpcRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET_COLOR) ||
                state.systemTag == "NGPC" || state.isNgpcMode -> "NGPC"

        // Neo Geo Pocket
        ext == "ngp" ||
                (rom != null && state.ngpRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.NEO_GEO_POCKET) ||
                state.systemTag == "NGP" || state.isNgpMode -> "NGP"

        // WonderSwan
        ext == "ws" ||
                (rom != null && state.wsRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.WONDERSWAN) ||
                state.systemTag == "WS" || state.isWsMode -> "WS"

        // WonderSwan Color
        ext == "wsc" ||
                (rom != null && state.wscRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.WONDERSWAN_COLOR) ||
                state.systemTag == "WSC" || state.isWscMode -> "WSC"

        // Atari 2600
        ext == "a26" ||
                (rom != null && state.atari2600RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_2600) ||
                state.systemTag in listOf("ATARI2600", "A2600", "A26", "2600") || state.isAtari2600Mode ||
                fileNameLower.contains("2600") || fileNameLower.contains("a2600") -> "ATARI2600"

        // Atari 5200
        ext == "a52" ||
                (rom != null && state.atari5200RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_5200) ||
                state.systemTag in listOf("ATARI5200", "A5200", "A52", "5200") || state.isAtari5200Mode ||
                fileNameLower.contains("5200") || fileNameLower.contains("a5200") -> "ATARI5200"

        // Atari 7800
        ext == "a78" ||
                (rom != null && state.atari7800RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_7800) ||
                state.systemTag in listOf("ATARI7800", "A7800", "A78", "7800") || state.isAtari7800Mode ||
                fileNameLower.contains("7800") || fileNameLower.contains("a7800") -> "ATARI7800"

        // Atari Lynx
        ext in listOf("lnx", "lyx") ||
                (rom != null && state.atariLynxRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.ATARI_LYNX) ||
                state.systemTag in listOf("LYNX", "ATARILYNX", "ATARI_LYNX") || state.isAtariLynxMode ||
                fileNameLower.contains("lynx") || fileNameLower.contains("atarilynx") -> "LYNX"

        // Sega NAOMI 2, NAOMI & Sammy Atomiswave (check BEFORE Dreamcast since both use Flycast)
        state.selectedLibraryTab == LibraryTab.NAOMI_2 ||
                state.systemTag in listOf("NAOMI2", "SEGA NAOMI 2", "SEGA_NAOMI_2", "SEGANAOMI2") ||
                (rom != null && state.naomi2RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "NAOMI2"

        state.isNaomiMode ||
                state.selectedLibraryTab == LibraryTab.NAOMI ||
                state.systemTag in listOf("NAOMI", "SEGA NAOMI", "SEGA_NAOMI", "SEGANAOMI") ||
                (rom != null && state.naomiRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "NAOMI"

        state.isAtomiswaveMode ||
                state.selectedLibraryTab == LibraryTab.ATOMISWAVE ||
                state.systemTag in listOf("ATOMISWAVE", "SAMMY ATOMISWAVE", "SAMMY_ATOMISWAVE", "AW") ||
                (rom != null && state.atomiswaveRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "ATOMISWAVE"

        // Nintendo GameCube HD, Sega Triforce, GameCube & Wii
        state.selectedLibraryTab == LibraryTab.GAMECUBE_HD ||
                state.systemTag in listOf("GCHD", "GAMECUBEHD", "GAMECUBE_HD", "GAMECUBE HD") ||
                ext == "gchd" -> "GCHD"

        state.selectedLibraryTab == LibraryTab.TRIFORCE ||
                state.systemTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA-TRIFORCE", "SEGA TRIFORCE", "SEGATRIFORCE") ||
                (rom != null && state.triforceRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "TRIFORCE"

        ext in listOf("wbfs", "wad") ||
                state.selectedLibraryTab == LibraryTab.WII ||
                state.systemTag in listOf("WII", "NINTENDO_WII", "NINTENDO WII") ||
                (rom != null && state.wiiRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) -> "WII"

        ext in listOf("rvz", "gcz", "ciso", "gcm", "dol") ||
                state.selectedLibraryTab == LibraryTab.GAMECUBE ||
                state.systemTag in listOf("GC", "GAMECUBE", "NGC", "NINTENDO GAMECUBE") ||
                (rom != null && state.gcRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                coreName.contains("dolphin") -> "GC"

        // Sega Dreamcast (.cdi, .gdi, .chd, .cue, .bin, .iso)
        ext in listOf("cdi", "gdi") ||
                fileNameLower.contains("dreamcast") ||
                (rom != null && (rom.uri.toString().lowercase().contains("dreamcast") || rom.uri.toString().lowercase().contains("/dc/") || rom.uri.toString().lowercase().contains("%2fdreamcast") || rom.uri.toString().lowercase().contains("%2fdc"))) ||
                (ext in listOf("chd", "cue", "bin", "iso") && (fileNameLower.contains("dreamcast") || (rom != null && (rom.uri.toString().lowercase().contains("dreamcast") || rom.uri.toString().lowercase().contains("/dc/") || rom.uri.toString().lowercase().contains("%2fdreamcast") || rom.uri.toString().lowercase().contains("%2fdc"))) || (rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) || state.selectedLibraryTab == LibraryTab.DREAMCAST || state.systemTag in listOf("DREAMCAST", "DC", "SEGADREAMCAST", "SEGA DREAMCAST"))) ||
                (rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.DREAMCAST) ||
                state.systemTag in listOf("DREAMCAST", "DC", "SEGADREAMCAST", "SEGA DREAMCAST") ||
                coreName.contains("flycast") || coreName.contains("reicast") || coreName.contains("redream") -> "DREAMCAST"

        // Sega CD / Mega-CD
        state.isSegaCdMode ||
                state.selectedLibraryTab == LibraryTab.SEGA_CD ||
                (rom != null && state.segacdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                state.systemTag in listOf("SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "MEGA_CD", "MCD") ||
                fileNameLower.contains("segacd") || fileNameLower.contains("megacd") || fileNameLower.contains("sega cd") || fileNameLower.contains("mega cd") || fileNameLower.contains("sonic cd") ||
                (ext in listOf("chd", "cue", "iso", "bin", "img", "m3u") && (fileNameLower.contains("cd") || (rom != null && (rom.uri.toString().lowercase().contains("segacd") || rom.uri.toString().lowercase().contains("sega_cd") || rom.uri.toString().lowercase().contains("scd") || rom.uri.toString().lowercase().contains("megacd"))))) -> "SEGACD"

        // SNK Neo Geo CD (.chd, .cue, .ccd, .iso)
        coreName.contains("neocd") ||
                state.selectedLibraryTab == LibraryTab.NEO_GEO_CD ||
                (rom != null && state.neoGeoCdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (ext in listOf("chd", "cue", "ccd", "iso") && (
                        state.isNeoGeoMode ||
                                state.selectedLibraryTab == LibraryTab.NEO_GEO ||
                                state.systemTag in listOf("NEOCD", "NEOGEOCD", "NEO_GEO_CD")
                        )) -> "NEOCD"

        // SNK Neo Geo AES/MVS (.zip, .7z, .neo)
        ext == "neo" ||
                (ext in listOf("zip", "7z") && (
                        state.isNeoGeoMode ||
                                state.selectedLibraryTab == LibraryTab.NEO_GEO ||
                                (rom != null && state.neoGeoRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                                state.systemTag in listOf("NEOGEO", "NEO_GEO")
                        )) -> "NEOGEO"

        // Sony PlayStation (.chd, .pbp, .cue, .iso, .img, .m3u)
        ext in listOf("pbp") ||
                (ext in listOf("chd", "cue", "bin", "iso", "img", "m3u") &&
                        !state.isSegaCdMode &&
                        state.selectedLibraryTab != LibraryTab.SEGA_CD &&
                        state.selectedLibraryTab != LibraryTab.PC_ENGINE_CD &&
                        (rom == null || !state.segacdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) &&
                        (rom == null || !state.pceCdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) &&
                        !fileNameLower.contains("sonic cd") &&
                        (fileNameLower.contains("psx") || fileNameLower.contains("ps1") || fileNameLower.contains("playstation") || (!fileNameLower.contains("sega cd") && !fileNameLower.contains("mega cd") && !fileNameLower.contains("pce") && !fileNameLower.contains("dreamcast") && !(rom != null && (rom.uri.toString().lowercase().contains("dreamcast") || rom.uri.toString().lowercase().contains("/dc/"))) && !(rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) && state.selectedLibraryTab != LibraryTab.DREAMCAST))) ||
                (rom != null && state.psxRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) } && !(rom != null && state.dreamcastRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) && !(rom != null && state.segacdRomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) })) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.PLAYSTATION) ||
                (state.systemTag in listOf("PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION") && !state.isSegaCdMode) ||
                coreName.contains("swanstation") || coreName.contains("duckstation") || coreName.contains("pcsx") -> "PSX"

        // Nintendo 64 (.z64, .n64, .v64)
        ext in listOf("z64", "n64", "v64") ||
                (rom != null && state.n64RomList.any { it.fileName.equals(rom.fileName, ignoreCase = true) }) ||
                (rom == null && state.selectedLibraryTab == LibraryTab.NINTENDO_64) ||
                state.systemTag in listOf("N64", "NINTENDO64", "NINTENDO_64") ||
                coreName.contains("parallel") || coreName.contains("mupen") -> "N64"

        // Core name fallbacks
        coreName.contains("stella") -> "ATARI2600"
        coreName.contains("a5200") || coreName.contains("atari800") -> "ATARI5200"
        coreName.contains("prosystem") -> "ATARI7800"
        coreName.contains("handy") || coreName.contains("mednafen_lynx") -> "LYNX"
        coreName.contains("citra") || coreName.contains("azahar") || coreName.contains("panda3ds") -> "3DS"
        coreName.contains("melonds") || coreName.contains("desmume") -> "NDS"
        coreName.contains("ppsspp") -> "PSP"
        state.isPsxMode -> "PSX"
        state.isPspMode -> "PSP"
        state.isN64Mode -> "N64"

        state.systemTag.isNotBlank() && state.systemTag != "GB" -> state.systemTag
        else -> "GB"
    }

    val isSega32x = sysTag == "32X"
    val isSegaGameGear = sysTag == "GG"
    val isSegaMasterSystem = sysTag == "SMS" || sysTag == "SG1000"
    val isSegaGenesis = sysTag in listOf("MD", "GENESIS", "MEGADRIVE", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD")
    val isSnes = sysTag in listOf("SNES", "SNES_MSU1", "MSU1", "SATELLAVIEW", "SUFAMI")
    val isGba = sysTag == "GBA"
    val isN64 = sysTag in listOf("N64", "NINTENDO64", "NINTENDO_64")
    val isPsx = sysTag in listOf("PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION")
    val isPsp = sysTag in listOf("PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE", "PLAYSTATIONPORTABLE") || coreName.contains("ppsspp")
    val isDreamcast = sysTag in listOf("DREAMCAST", "DC", "SEGADREAMCAST", "SEGA DREAMCAST")
    val isTriforce = sysTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE")
    val isGameCube = sysTag in listOf("GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD") || isTriforce
    val isWii = sysTag in listOf("WII", "NINTENDO_WII")
    val isSaturn = sysTag in listOf("SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN") || coreName.contains("yabasanshiro") || coreName.contains("yabause") || coreName.contains("beetle_saturn") || coreName.contains("mednafen_saturn") || coreName.contains("kronos")
    val is3ds = sysTag in listOf("3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS") || coreName.contains("citra") || coreName.contains("azahar") || coreName.contains("panda3ds")
    val isNds = sysTag in listOf("NDS", "DS", "NINTENDODS", "NINTENDO_DS") || is3ds || coreName.contains("melonds") || coreName.contains("desmume")
    val isPce = sysTag == "PCE" || sysTag == "PCECD" || sysTag == "TG16"
    val isSgx = sysTag == "SGX"
    val isNgpc = sysTag == "NGPC" || sysTag == "NGP"
    val isWs = sysTag == "WS" || sysTag == "WSWAN"
    val isWsc = sysTag == "WSC" || sysTag == "WSWANC"
    val isHwActive = isHwRenderActive

    val controlsAlpha = if (isEditingControls) 0.90f else state.landscapeControlsOpacity.coerceIn(0.08f, 1.0f)
    val toolbarAlpha = if (isEditingControls) 0.35f else (controlsAlpha + 0.15f).coerceIn(0.25f, 0.85f)

    // Unified Fullscreen Landscape Layout:
    // Game canvas + bezel ALWAYS fill the screen cleanly behind, and when virtual controls
    // are enabled (no physical gamepad or auto-hide disabled), very transparent controls overlay on top.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val hasActiveSession = state.isGameLoaded || state.currentGameRom != null || state.isLaunchingExternalRom || state.showInGameResumeDialog || state.showExternalResumeDialog
        val hasCustomBezel = !isNds && state.showBezel && state.currentCustomBezelFile != null && BoxartManager.isValidBezelPngFile(state.currentCustomBezelFile)
        if (!hasActiveSession) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        } else if (hasCustomBezel) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val targetBezelRatio = 16f / 9f
                val availW = maxWidth.value
                val availH = maxHeight.value
                val (bezelBoxW, bezelBoxH) = if (availH > 0f && (availW / availH) > targetBezelRatio) {
                    (availH * targetBezelRatio).dp to maxHeight
                } else {
                    maxWidth to (availW / targetBezelRatio).dp
                }
                Box(
                    modifier = Modifier
                        .size(bezelBoxW, bezelBoxH)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    RetroGameCanvas(
                        frameBitmap = frameBitmap,
                        frameTick = frameTick,
                        displayFilter = state.displayFilter,
                        aspectRatioMode = state.aspectRatioMode,
                        showBezel = false,
                        screenScale = state.screenScale,
                        screenScaleX = state.screenScaleX,
                        screenScaleY = state.screenScaleY,
                        insideCustomBezel = true,
                        bezelScaleX = state.bezelScaleX,
                        bezelScaleY = state.bezelScaleY,
                        screenOffsetX = state.screenOffsetX,
                        screenOffsetY = state.screenOffsetY,
                        screenRotation = state.screenRotation,
                        coreRotation = state.coreRotationDegrees,
                        coreVideoAspectRatio = state.coreVideoAspectRatio,
                        useHardwareSurface = isHwActive,
                        onSurfaceCreated = { surface -> onSetSurface(surface) },
                        onSurfaceDestroyed = { onSetSurface(null) },
                        modifier = Modifier.fillMaxSize()
                    )
                    val bezelCtx = LocalContext.current
                    val bezelModel = remember(state.currentCustomBezelFile?.absolutePath, state.currentCustomBezelFile?.lastModified(), state.boxartRefreshTick) {
                        coil.request.ImageRequest.Builder(bezelCtx)
                            .data(state.currentCustomBezelFile)
                            .memoryCacheKey("${state.currentCustomBezelFile?.absolutePath}_${state.currentCustomBezelFile?.lastModified()}_${state.boxartRefreshTick}")
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = bezelModel,
                        contentDescription = "The Bezel Project Overlay",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = state.bezelScaleX
                                scaleY = state.bezelScaleY
                            }
                    )
                }
            }
        } else if (!isNds && state.showBezel) {
            if (sysTag == "32X") {
                Sega32xBezelOverlay(
                    screenScale = if (isHwActive) 1.0f else state.screenScale,
                    screenOffsetX = state.screenOffsetX,
                    screenOffsetY = state.screenOffsetY,
                    showBezel = true,
                    statusMessage = null,
                    isGameLoaded = state.isGameLoaded || state.currentGameRom != null || state.isLaunchingExternalRom,
                    onOpenLibrary = onOpenLibrary,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    RetroGameCanvas(
                        frameBitmap = frameBitmap,
                        frameTick = frameTick,
                        displayFilter = state.displayFilter,
                        aspectRatioMode = state.aspectRatioMode,
                        showBezel = true,
                        screenScale = if (isHwActive) state.screenScale else 1.0f,
                        screenScaleX = state.screenScaleX,
                        screenScaleY = state.screenScaleY,
                        screenOffsetX = 0f,
                        screenOffsetY = 0f,
                        screenRotation = state.screenRotation,
                        coreRotation = state.coreRotationDegrees,
                        coreVideoAspectRatio = state.coreVideoAspectRatio,
                        useHardwareSurface = isHwActive,
                        onSurfaceCreated = { surface -> onSetSurface(surface) },
                        onSurfaceDestroyed = { onSetSurface(null) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (sysTag !in listOf("GB", "DMG")) {
                RetroSystemBezelOverlay(
                    systemTag = sysTag,
                    screenScale = if (isHwActive) 1.0f else state.screenScale,
                    screenOffsetX = state.screenOffsetX,
                    screenOffsetY = state.screenOffsetY,
                    showBezel = true,
                    statusMessage = null,
                    isGameLoaded = state.isGameLoaded || state.currentGameRom != null || state.isLaunchingExternalRom,
                    onOpenLibrary = onOpenLibrary,
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    RetroGameCanvas(
                        frameBitmap = frameBitmap,
                        frameTick = frameTick,
                        displayFilter = state.displayFilter,
                        aspectRatioMode = state.aspectRatioMode,
                        showBezel = true,
                        screenScale = if (isHwActive) state.screenScale else 1.0f,
                        screenScaleX = state.screenScaleX,
                        screenScaleY = state.screenScaleY,
                        screenOffsetX = 0f,
                        screenOffsetY = 0f,
                        screenRotation = state.screenRotation,
                        coreRotation = state.coreRotationDegrees,
                        coreVideoAspectRatio = state.coreVideoAspectRatio,
                        useHardwareSurface = isHwActive,
                        onSurfaceCreated = { surface -> onSetSurface(surface) },
                        onSurfaceDestroyed = { onSetSurface(null) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                GameBoyScreenBezel(
                    gameTitle = state.currentGameTitle,
                    cpuOverclock = state.cpuOverclock,
                    isFastForward = state.isFastForward,
                    isPaused = state.isPaused,
                    isGameLoaded = state.isGameLoaded,
                    frameBitmap = frameBitmap,
                    frameTick = frameTick,
                    displayFilter = state.displayFilter,
                    aspectRatioMode = state.aspectRatioMode,
                    showBezel = true,
                    screenScale = state.screenScale,
                    screenOffsetX = state.screenOffsetX,
                    screenOffsetY = state.screenOffsetY,
                    screenRotation = state.screenRotation,
                    coreRotation = state.coreRotationDegrees,
                    coreVideoAspectRatio = state.coreVideoAspectRatio,
                    statusMessage = null,
                    isSnes = isSnes,
                    systemTag = sysTag,
                    onOpenLibrary = onOpenLibrary,
                    useHardwareSurface = isHwActive,
                    onSurfaceCreated = { surface -> onSetSurface(surface) },
                    onSurfaceDestroyed = { onSetSurface(null) },
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                )
            }
        } else {
            RetroGameCanvas(
                frameBitmap = frameBitmap,
                frameTick = frameTick,
                displayFilter = state.displayFilter,
                aspectRatioMode = state.aspectRatioMode,
                showBezel = false,
                screenScale = state.screenScale,
                screenScaleX = state.screenScaleX,
                screenScaleY = state.screenScaleY,
                screenOffsetX = state.screenOffsetX,
                screenOffsetY = state.screenOffsetY,
                screenRotation = state.screenRotation,
                coreRotation = state.coreRotationDegrees,
                coreVideoAspectRatio = state.coreVideoAspectRatio,
                useHardwareSurface = if (isNds) false else isHwActive,
                onSurfaceCreated = { surface -> onSetSurface(surface) },
                onSurfaceDestroyed = { onSetSurface(null) },
                isNds = isNds,
                onPointerInput = { x, y, pressed -> nativeLibretro?.nativeSetPointerInput(x, y, pressed) },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Telemetry OSD Overlay
        if (state.showOsd && nativeLibretro != null) {
            TelemetryOsdOverlay(
                showOsd = state.showOsd,
                nativeLibretro = nativeLibretro,
                systemTag = sysTag,
                configuredScale = state.getResolutionScaleForSystem(sysTag),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .zIndex(100f)
            )
        }

        if (hideVirtualControls && !isEditingControls) {
            // Discreet floating Pause Menu button for touch access when gamepad hides virtual controls
            IconButton(
                onClick = onOpenPauseMenu,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(36.dp)
                    .background(Color(0x662E3440), CircleShape)
                    .testTag("btn_land_floating_pause")
            ) {
                Icon(Icons.Default.Menu, contentDescription = "Menú de Pausa", tint = Color(0xDDFFFFFF), modifier = Modifier.size(20.dp))
            }
        } else {
            // Landscape Overlaid Virtual Touch Controls (very transparent over full-screen game & bezel,
            // wrapped in LocalControlEditContext so every button supports dragging and saved positions)
            CompositionLocalProvider(LocalControlEditContext provides landscapeEditContext) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Side: Top toolbar + Shoulder L + D-Pad/Joystick + SELECT
                Column(
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!isTopBarHidden) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(toolbarAlpha),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onStopEmulation, modifier = Modifier.size(36.dp).testTag("btn_land_stop")) {
                                Icon(Icons.Default.Stop, contentDescription = "Parar emulación", tint = Color(0xFFBF616A), modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onCycleAspectRatio, modifier = Modifier.size(36.dp).testTag("btn_land_aspect")) {
                                Icon(Icons.Default.AspectRatio, contentDescription = "Aspect Ratio", tint = Color(0xFFEBCB8B), modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onCycleDisplayFilter, modifier = Modifier.size(36.dp).testTag("btn_land_shader")) {
                                Icon(Icons.Default.Tune, contentDescription = "Filtros y Shaders", tint = Color(0xFFB48EAD), modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onOpenLogs, modifier = Modifier.size(36.dp).testTag("btn_land_logs")) {
                                Icon(Icons.Default.BugReport, contentDescription = "Logs y Telemetría", tint = Color(0xFF00E5FF), modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onToggleOsd, modifier = Modifier.size(36.dp).testTag("btn_land_osd")) {
                                Icon(Icons.Default.Speed, contentDescription = "Telemetría OSD", tint = if (state.showOsd) Color(0xFFA3BE8C) else Color(0xFFD8DEE9), modifier = Modifier.size(20.dp))
                            }
                            if (isNds) {
                                IconButton(onClick = onOpenNdsTvConfig, modifier = Modifier.size(36.dp).testTag("btn_land_nds_tv")) {
                                    Icon(
                                        Icons.Default.Tv,
                                        contentDescription = "Modo TV Dual Screen NDS",
                                        tint = if (NdsDualScreenConfig.connectedTvDisplayName != null) Color(0xFFA3BE8C) else Color(0xFF00E5FF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp).testTag("btn_land_settings")) {
                                Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = Color(0xFFD8DEE9), modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onOpenPauseMenu, modifier = Modifier.size(36.dp).testTag("btn_land_library")) {
                                Icon(Icons.Default.Menu, contentDescription = "Menú de emulación", tint = Color(0xFFD8DEE9), modifier = Modifier.size(20.dp))
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .alpha(controlsAlpha)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isN64) {
                            N64ShoulderButtons(
                                onButtonL = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                                onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_L2, pressed) },
                                onButtonR = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) }
                            )
                        } else if (isGameCube) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShoulderButton(
                                    label = "L",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_L or NativeLibretro.BTN_L2, pressed) },
                                    testTag = "btn_land_gc_l",
                                    modifier = Modifier.width(68.dp)
                                )
                                ShoulderButton(
                                    label = "L½",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_L3, pressed) },
                                    testTag = "btn_land_gc_l_soft",
                                    modifier = Modifier.width(44.dp)
                                )
                            }
                        } else if (isWii) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShoulderButton(
                                    label = "Z",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    testTag = "btn_land_wii_z",
                                    modifier = Modifier.width(46.dp)
                                )
                                ShoulderButton(
                                    label = "C",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    testTag = "btn_land_wii_c",
                                    modifier = Modifier.width(46.dp)
                                )
                                ShoulderButton(
                                    label = "MODO",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_L3, pressed) },
                                    testTag = "btn_land_wii_mode",
                                    modifier = Modifier.width(56.dp)
                                )
                            }
                        } else if (isPsx || is3ds) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ShoulderButton(
                                    label = "L2",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_L2, pressed) },
                                    testTag = "btn_land_l2",
                                    modifier = Modifier.width(60.dp)
                                )
                                ShoulderButton(
                                    label = "L1",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                                    testTag = "btn_land_l1",
                                    modifier = Modifier.width(60.dp)
                                )
                            }
                        } else if (isSnes || isGba || isDreamcast || isSaturn || isNds || isPsp) {
                            ShoulderButton(
                                label = "L",
                                onPressed = { pressed -> setButtonBit(if (isSaturn || isDreamcast) (NativeLibretro.BTN_L or NativeLibretro.BTN_L2) else NativeLibretro.BTN_L, pressed) },
                                testTag = "btn_land_l"
                            )
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        if (isN64 || isPsx || isPsp || isDreamcast || isSaturn || isGameCube || isWii || is3ds || sysTag in listOf("NAOMI", "NAOMI2", "ATOMISWAVE")) {
                            VirtualJoystick(
                                hapticIntensity = state.hapticIntensity,
                                onDirectionChange = { dpadMask ->
                                    if (!isGameCube && !isWii && !is3ds && !isPsp) {
                                        val nonDpad = currentMask and (NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT).inv()
                                        updateMask(nonDpad or dpadMask)
                                    }
                                },
                                onAnalogChange = { x, y ->
                                    onAnalogStick?.invoke(0, 0, x, y)
                                }
                            )
                        } else {
                            DPadCross(
                                onDirectionChange = { dpadMask ->
                                    val nonDpad = currentMask and (NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT).inv()
                                    updateMask(nonDpad or dpadMask)
                                }
                            )
                        }

                        if (isGameCube) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiniCompactDpad(
                                    onDirectionChange = { dpadMask ->
                                        val nonDpad = currentMask and (NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT).inv()
                                        updateMask(nonDpad or dpadMask)
                                        val ax = when {
                                            (dpadMask and NativeLibretro.BTN_LEFT) != 0 -> -1f
                                            (dpadMask and NativeLibretro.BTN_RIGHT) != 0 -> 1f
                                            else -> 0f
                                        }
                                        val ay = when {
                                            (dpadMask and NativeLibretro.BTN_UP) != 0 -> -1f
                                            (dpadMask and NativeLibretro.BTN_DOWN) != 0 -> 1f
                                            else -> 0f
                                        }
                                        onAnalogStick?.invoke(0, 0, ax, ay)
                                    }
                                )
                                if (isTriforce) {
                                    PillButton(
                                        label = "COIN",
                                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                                        testTag = "btn_land_triforce_coin"
                                    )
                                }
                            }
                        } else if (isPsp) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiniCompactDpad(
                                    onDirectionChange = { dpadMask ->
                                        val nonDpad = currentMask and (NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT).inv()
                                        updateMask(nonDpad or dpadMask)
                                    }
                                )
                                PillButton(
                                    label = "SELECT",
                                    onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                                    testTag = "btn_land_select"
                                )
                            }
                        } else if (isWii) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiniCompactDpad(
                                    onDirectionChange = { dpadMask ->
                                        val nonDpad = currentMask and (NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT).inv()
                                        updateMask(nonDpad or dpadMask)
                                    }
                                )
                                WiiRoundSystemButton(
                                    symbol = "−",
                                    label = "MINUS",
                                    isHome = false,
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                                    testTag = "btn_land_wii_minus"
                                )
                            }
                        } else if (!isSegaMasterSystem && !isSegaGameGear) {
                            PillButton(
                                label = when {
                                    isSega32x || isSegaGenesis -> "MODE"
                                    sysTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NEO_GEO", "NG", "NAOMI", "NAOMI2", "ATOMISWAVE") -> "COIN"
                                    else -> "SELECT"
                                },
                                onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                                testTag = "btn_land_select"
                            )
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }

                // Transparent center pass-through so the fullscreen game canvas / NDS touch screen remains completely unobstructed
                Spacer(modifier = Modifier.weight(1.35f))

                // Right Side: Quick Action bar + Shoulder R + Action Buttons + START
                Column(
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!isTopBarHidden) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(toolbarAlpha),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSetShowBezel(!state.showBezel) },
                                modifier = Modifier.size(34.dp).testTag("btn_land_overlay")
                            ) {
                                Icon(
                                    if (state.showBezel) Icons.Default.Tv else Icons.Default.AspectRatio,
                                    contentDescription = if (state.showBezel) "Desactivar Overlay" else "Activar Overlay",
                                    tint = if (state.showBezel) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = onSaveState, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Save, contentDescription = "Save", tint = Color(0xFF88C0D0), modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = onLoadState, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Download, contentDescription = "Load", tint = Color(0xFFA3BE8C), modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = onFastForwardToggle, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Speed, contentDescription = "Speed", tint = if (state.isFastForward) Color(0xFFBF616A) else Color(0xFFD8DEE9), modifier = Modifier.size(19.dp))
                            }
                            var isLandRewindHeld by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(
                                        if (isLandRewindHeld) Color(0xFFEBCB8B) else Color.Transparent,
                                        CircleShape
                                    )
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onPress = {
                                                isLandRewindHeld = true
                                                setButtonBit(NativeLibretro.BTN_REWIND, true)
                                                tryAwaitRelease()
                                                isLandRewindHeld = false
                                                setButtonBit(NativeLibretro.BTN_REWIND, false)
                                            }
                                        )
                                    }
                                    .testTag("btn_land_rewind"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.FastRewind,
                                    contentDescription = "Retroceder tiempo",
                                    tint = if (isLandRewindHeld) Color(0xFF1E222A) else Color(0xFFEBCB8B),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = onReset, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = Color(0xFFD8DEE9), modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = onToggleTopBarHidden,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("btn_land_collapse_topbar")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Ocultar barra superior",
                                    tint = Color(0xFFEBCB8B),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .alpha(controlsAlpha)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isGameCube) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GcPurpleZButton(
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                                    testTag = "btn_land_gc_z"
                                )
                                ShoulderButton(
                                    label = "R½",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R3, pressed) },
                                    testTag = "btn_land_gc_r_soft",
                                    modifier = Modifier.width(42.dp)
                                )
                                ShoulderButton(
                                    label = "R",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R2, pressed) },
                                    testTag = "btn_land_gc_r",
                                    modifier = Modifier.width(62.dp)
                                )
                            }
                        } else if (isWii) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShoulderButton(
                                    label = "AGITAR",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R2 or NativeLibretro.BTN_L2, pressed) },
                                    testTag = "btn_land_wii_shake",
                                    modifier = Modifier.width(72.dp)
                                )
                                ShoulderButton(
                                    label = "B",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    testTag = "btn_land_wii_b_top",
                                    modifier = Modifier.width(56.dp)
                                )
                            }
                        } else if (isPsx || is3ds) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                ShoulderButton(
                                    label = "R1",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                                    testTag = "btn_land_r1",
                                    modifier = Modifier.width(60.dp)
                                )
                                ShoulderButton(
                                    label = "R2",
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R2, pressed) },
                                    testTag = "btn_land_r2",
                                    modifier = Modifier.width(60.dp)
                                )
                            }
                        } else if (isSnes || isGba || isDreamcast || isSaturn || isNds || isPsp) {
                            ShoulderButton(
                                label = "R",
                                onPressed = { pressed -> setButtonBit(if (isSaturn || isDreamcast) (NativeLibretro.BTN_R or NativeLibretro.BTN_R2) else NativeLibretro.BTN_R, pressed) },
                                testTag = "btn_land_r"
                            )
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        when {
                            isGameCube -> {
                                GameCubeActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onCStickChange = { cx, cy -> onAnalogStick?.invoke(0, 1, cx, cy) },
                                    isLandscape = true,
                                    showGcCStick = state.appSettings.gcShowCStickOverlay
                                )
                            }
                            isWii -> {
                                WiiActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButton1 = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                                    onButton2 = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                                    onIrPointerChange = { ix, iy -> onAnalogStick?.invoke(0, 1, ix, iy) },
                                    isLandscape = true
                                )
                            }
                            isSaturn -> {
                                SegaGenesisActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                                    onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                                    sixButtonMode = true,
                                    onToggleSixButtonMode = null,
                                    isLandscape = true
                                )
                            }
                            isN64 -> {
                                Nintendo64ActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonCUp = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonCDown = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonCLeft = { pressed -> setButtonBit(NativeLibretro.BTN_L2, pressed) },
                                    onButtonCRight = { pressed -> setButtonBit(NativeLibretro.BTN_R2, pressed) },
                                    isLandscape = true
                                )
                            }
                            isPsx || isPsp -> {
                                PlayStationActionButtons(
                                    onButtonTriangle = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonSquare = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonCircle = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonCross = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) }
                                )
                            }
                            sysTag in listOf("NEOGEO", "NEO_GEO", "NG", "NEOGEOCD", "NEO_GEO_CD", "NEOCD") -> {
                                NeoGeoActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonD = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    isLandscape = true
                                )
                            }
                            sysTag in listOf("CPS1", "CPS2", "CPS3", "NAOMI", "NAOMI2", "ATOMISWAVE") -> {
                                SegaGenesisActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                                    onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                                    sixButtonMode = true,
                                    onToggleSixButtonMode = null,
                                    isArcade = true,
                                    isLandscape = true
                                )
                            }
                            isSega32x || isSegaGenesis -> {
                                SegaGenesisActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                                    onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                                    sixButtonMode = state.segaSixButtonLayout,
                                    onToggleSixButtonMode = onToggleSegaSixButtonLayout,
                                    isArcade = false,
                                    isLandscape = true
                                )
                            }
                            isSegaMasterSystem || isSegaGameGear -> {
                                SegaMasterSystemActionButtons(
                                    onButton1 = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButton2 = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    isLandscape = true
                                )
                            }
                            isGba -> {
                                GbaActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    isLandscape = true
                                )
                            }
                            isSnes || isDreamcast || isNds -> {
                                SnesActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) }
                                )
                            }
                            isPce || isSgx -> {
                                PceActionButtons(
                                    onButtonII = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                                    onButtonI = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    isLandscape = true
                                )
                            }
                            isNgpc -> {
                                NgpcActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    isLandscape = true
                                )
                            }
                            isWs || isWsc -> {
                                WonderSwanActionButtons(
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    isLandscape = true
                                )
                            }
                            else -> {
                                GameBoyActionButtons(
                                    onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                                    onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                                    onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                                    onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) }
                                )
                            }
                        }

                        if (isWii) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WiiRoundSystemButton(
                                    symbol = "⌂",
                                    label = "HOME",
                                    isHome = true,
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R3, pressed) },
                                    testTag = "btn_land_wii_home"
                                )
                                WiiRoundSystemButton(
                                    symbol = "+",
                                    label = "PLUS",
                                    isHome = false,
                                    onPressed = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                                    testTag = "btn_land_wii_plus"
                                )
                            }
                        } else {
                            PillButton(
                                label = if (isTriforce) "START" else if (isGameCube) "START / PAUSE" else if (isSegaMasterSystem || isSegaGameGear) "PAUSE / START" else if (isPce || isSgx) "RUN" else if (isNgpc) "OPTION" else "START",
                                onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                                testTag = "btn_land_start"
                            )
                        }
                    }
                }
            }
            }
        }

        // Right-edge restore arrow tab when top status/action bar is hidden in Landscape
        if (isTopBarHidden && (!hideVirtualControls || isEditingControls)) {
            Surface(
                onClick = onToggleTopBarHidden,
                shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                color = Color(0xC82E3440),
                border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 2.dp)
                    .size(width = 30.dp, height = 34.dp)
                    .zIndex(95f)
                    .testTag("btn_land_expand_topbar")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Mostrar barra superior",
                        tint = Color(0xFFEBCB8B),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// KEY MAPPING DIALOG (In-Tree Overlay Modal for Direct Gamepad/Key Capture)
// -------------------------------------------------------------
@Composable
fun KeyMappingDialog(
    menuButtonKeyCode: Int = 0,
    onSetMenuButton: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onSaveMapping: (Int, Int) -> Unit,
    onResetDefaults: () -> Unit
) {
    var capturingBit by remember { mutableStateOf<Int?>(null) }
    var capturingMenu by remember { mutableStateOf(false) }
    var countdownSeconds by remember { mutableIntStateOf(5) }
    var mappingState by remember { mutableStateOf(KeyMappingManager.getAllMappings()) }
    var currentMenuKey by remember { mutableIntStateOf(menuButtonKeyCode) }

    val actions = remember {
        listOf(
            "Botón A" to NativeLibretro.BTN_A,
            "Botón B" to NativeLibretro.BTN_B,
            "Botón X" to NativeLibretro.BTN_X,
            "Botón Y" to NativeLibretro.BTN_Y,
            "Cruceta ARRIBA" to NativeLibretro.BTN_UP,
            "Cruceta ABAJO" to NativeLibretro.BTN_DOWN,
            "Cruceta IZQUIERDA" to NativeLibretro.BTN_LEFT,
            "Cruceta DERECHA" to NativeLibretro.BTN_RIGHT,
            "START" to NativeLibretro.BTN_START,
            "SELECT" to NativeLibretro.BTN_SELECT,
            "Gatillo L (L1)" to NativeLibretro.BTN_L,
            "Gatillo R (R1)" to NativeLibretro.BTN_R,
            "Gatillo L2" to NativeLibretro.BTN_L2,
            "Gatillo R2" to NativeLibretro.BTN_R2,
            "⚡ Turbo / Avance Rápido" to NativeLibretro.BTN_TURBO,
            "⏪ Rebobinar / Rewind" to NativeLibretro.BTN_REWIND
        )
    }

    // Capture lifecycle with 5-second countdown ticker
    LaunchedEffect(capturingBit, capturingMenu) {
        if (capturingBit != null || capturingMenu) {
            countdownSeconds = 5

            if (capturingBit != null) {
                val bit = capturingBit!!
                KeyMappingManager.startCapture { code ->
                    onSaveMapping(bit, code)
                    mappingState = KeyMappingManager.getAllMappings()
                    capturingBit = null
                }
            } else if (capturingMenu) {
                KeyMappingManager.startCapture { code ->
                    onSetMenuButton(code)
                    currentMenuKey = code
                    capturingMenu = false
                }
            }

            // 5 second countdown: ticks every 1 second
            while (countdownSeconds > 0 && (capturingBit != null || capturingMenu)) {
                delay(1000L)
                countdownSeconds -= 1
            }

            // If 5 seconds elapse without any key press, automatically cancel mapping
            if (countdownSeconds <= 0 && (capturingBit != null || capturingMenu)) {
                KeyMappingManager.stopCapture()
                capturingBit = null
                capturingMenu = false
            }
        } else {
            KeyMappingManager.stopCapture()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            KeyMappingManager.stopCapture()
        }
    }

    val config = LocalConfiguration.current
    val isLandscapeDialog = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxDialogHeight = (config.screenHeightDp * 0.90f).dp

    // Modal In-Tree Overlay (Guarantees MainActivity.dispatchKeyEvent receives all inputs directly)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (capturingBit != null || capturingMenu) {
                        KeyMappingManager.stopCapture()
                        capturingBit = null
                        capturingMenu = false
                    } else {
                        onDismiss()
                    }
                }
            )
            .zIndex(1000f)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(if (isLandscapeDialog) 0.84f else 0.94f)
                .widthIn(max = if (isLandscapeDialog) 620.dp else 520.dp)
                .heightIn(max = maxDialogHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
            border = BorderStroke(2.dp, Color(0xFF88C0D0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mapeo de Botones del Mando", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 16.sp)
                    }
                    IconButton(
                        onClick = {
                            if (capturingBit != null || capturingMenu) {
                                KeyMappingManager.stopCapture()
                                capturingBit = null
                                capturingMenu = false
                            }
                            onDismiss()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color(0xFFD8DEE9), modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Active Capture Banner
                    if (capturingBit != null || capturingMenu) {
                        val targetName = when {
                            capturingMenu -> "Botón para Menú"
                            capturingBit != null -> actions.find { it.second == capturingBit }?.first ?: "Acción"
                            else -> "Botón"
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF3B4252),
                            border = BorderStroke(2.dp, Color(0xFF88C0D0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "🎮 MAPEO ACTIVO: $targetName",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF88C0D0),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Presiona ahora el botón físico en tu mando o teclado (botones, gatillos L2/R2, sticks o cruceta)...",
                                    color = Color(0xFFD8DEE9),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = if (countdownSeconds <= 2) Color(0xFFBF616A) else Color(0xFFEBCB8B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tiempo restante: ${countdownSeconds}s",
                                        color = if (countdownSeconds <= 2) Color(0xFFBF616A) else Color(0xFFEBCB8B),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { countdownSeconds / 5f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = if (countdownSeconds <= 2) Color(0xFFBF616A) else Color(0xFF88C0D0),
                                    trackColor = Color(0xFF2E3440)
                                )
                                OutlinedButton(
                                    onClick = {
                                        KeyMappingManager.stopCapture()
                                        capturingBit = null
                                        capturingMenu = false
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                                    border = BorderStroke(1.dp, Color(0xFFBF616A)),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().height(32.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Cancelar Mapeo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Toca cualquier acción para capturar el botón físico de tu mando o teclado:",
                            fontSize = 11.sp,
                            color = Color(0xFFD8DEE9)
                        )
                    }

                    // Menu button row
                    val menuLabel = KeyMappingManager.getKeyName(currentMenuKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (capturingMenu) Color(0xFF4C566A) else Color(0xFF434C5E), RoundedCornerShape(8.dp))
                            .clickable { capturingMenu = true; capturingBit = null }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Botón para abrir el Menú", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 12.sp)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF2E3440),
                            border = BorderStroke(1.dp, if (capturingMenu) Color(0xFFA3BE8C) else Color(0xFF88C0D0))
                        ) {
                            Text(
                                text = if (capturingMenu) "PULSA..." else menuLabel,
                                color = if (capturingMenu) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    actions.forEach { (name, bit) ->
                        val isThisCapturing = (capturingBit == bit)
                        val currentKey = mappingState[bit] ?: KeyMappingManager.getMapping(bit)
                        val keyLabel = KeyMappingManager.getKeyName(currentKey)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isThisCapturing) Color(0xFF4C566A) else Color(0xFF3B4252), RoundedCornerShape(8.dp))
                                .clickable { capturingBit = bit; capturingMenu = false }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF2E3440),
                                border = BorderStroke(1.dp, if (isThisCapturing) Color(0xFFA3BE8C) else Color(0xFF88C0D0))
                            ) {
                                Text(
                                    text = if (isThisCapturing) "PULSA..." else keyLabel,
                                    color = if (isThisCapturing) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            onResetDefaults()
                            mappingState = KeyMappingManager.getAllMappings()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A))
                    ) {
                        Text("Restablecer a valores de Nintendo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
                ) {
                    Text("Aceptar", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


// -------------------------------------------------------------
// TELEMETRY LOGS VIEWER DIALOG
// -------------------------------------------------------------
@Composable
fun LogsViewerDialog(
    nativeLogs: String,
    onDismiss: () -> Unit,
    onCopyLogs: () -> Unit,
    onShareTelegram: () -> Unit,
    onClearLogs: () -> Unit = {}
) {
    val context = LocalContext.current
    var displayedLogs by remember(nativeLogs) { mutableStateOf(TelemetryLogger.getFullLogText(nativeLogs)) }
    var selectedTab by remember { mutableStateOf("TODOS") }
    val todayLogPath = remember {
        "${TelemetryLogger.getLogsDirectoryDisplayPath(context)}/${TelemetryLogger.getTodayLogFile(context).name}"
    }
    val filteredLines = remember(displayedLogs, selectedTab) {
        val allLines = displayedLogs.lines()
        when (selectedTab) {
            "🏆 Logros" -> allLines.filter { it.isNotBlank() && TelemetryLogger.isRaLogLine(it) }
            "💾 BIOS" -> allLines.filter { it.isNotBlank() && TelemetryLogger.isBiosLogLine(it) }
            "ERROR" -> allLines.filter {
                val u = it.uppercase()
                u.contains("[ERROR]") || u.contains("[WARN]") || u.contains("FALLO") || u.contains("CRASH") || u.contains("❌") || u.contains("⚠️")
            }
            else -> allLines
        }
    }
    val config = LocalConfiguration.current
    val isLandscapeDialog = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val logBoxHeight = (config.screenHeightDp * 0.42f).dp.coerceIn(130.dp, 310.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(if (isLandscapeDialog) 0.86f else 0.94f)
            .widthIn(max = 640.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.BugReport, contentDescription = null, tint = Color(0xFF88C0D0))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Registros y Telemetría", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Archivo diario: $todayLogPath (sigue guardándose al limpiar pantalla)",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFA3BE8C)
                )

                // Filter tabs: TODOS, Logros, BIOS, ERROR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("TODOS", "🏆 Logros", "💾 BIOS", "ERROR").forEach { tab ->
                        val isSelected = selectedTab == tab
                        val activeColor = when (tab) {
                            "🏆 Logros" -> Color(0xFFD08770)
                            "💾 BIOS" -> Color(0xFFB48EAD)
                            "ERROR" -> Color(0xFFBF616A)
                            else -> Color(0xFF5E81AC)
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            label = { Text(tab, fontSize = 10.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = activeColor,
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF242933),
                                labelColor = Color(0xFFD8DEE9)
                            ),
                            modifier = Modifier.height(26.dp).testTag("chip_dialog_logs_${tab.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                // Scrollable log text box
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E222A),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4C566A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(logBoxHeight)
                ) {
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (filteredLines.isEmpty() || (filteredLines.size == 1 && filteredLines[0].isBlank())) {
                                Text(
                                    text = when (selectedTab) {
                                        "🏆 Logros" -> "No hay eventos de RetroAchievements en pantalla todavía."
                                        "💾 BIOS" -> "No hay mensajes de BIOS en pantalla."
                                        else -> "No hay registros disponibles en pantalla."
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B778D)
                                )
                            } else {
                                filteredLines.forEach { line ->
                                    val lineColor = when {
                                        line.contains("[ERROR]", ignoreCase = true) || line.contains("FALLO", ignoreCase = true) || line.contains("❌") -> Color(0xFFBF616A)
                                        TelemetryLogger.isRaLogLine(line) -> Color(0xFFEBCB8B)
                                        TelemetryLogger.isBiosLogLine(line) -> Color(0xFFB48EAD)
                                        line.contains("[SUCCESS]", ignoreCase = true) || line.contains("✓") -> Color(0xFFA3BE8C)
                                        line.contains("[SCRAPER]", ignoreCase = true) || line.contains("[BOXART", ignoreCase = true) || line.contains("[BEZEL", ignoreCase = true) -> Color(0xFF88C0D0)
                                        line.contains("[SEARCH]", ignoreCase = true) || line.contains("🎯") -> Color(0xFF81A1C1)
                                        line.contains("[WARN]", ignoreCase = true) || line.contains("⚠️") -> Color(0xFFEBCB8B)
                                        line.contains("===") -> Color(0xFFD08770)
                                        else -> Color(0xFFD8DEE9)
                                    }
                                    Text(
                                        text = line,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = lineColor,
                                        softWrap = true,
                                        lineHeight = 14.sp,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onCopyLogs,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Copiar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onShareTelegram,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Enviar .log", color = Color(0xFF2E3440), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onClearLogs()
                            displayedLogs = TelemetryLogger.getFullLogText("")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Limpiar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF2E3440)
    )
}

// -------------------------------------------------------------
// IN-GAME PAUSE MENU DIALOG (HANDHELD CONSOLE / SMARTPHONE)
// -------------------------------------------------------------
@Composable
fun InGamePauseMenuDialog(
    state: EmulatorState,
    onDismiss: () -> Unit,
    onResume: () -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    onSelectSaveSlot: (Int) -> Unit,
    onFastForwardToggle: () -> Unit,
    onReset: () -> Unit,
    onToggleMute: () -> Unit,
    onSetShowBezel: (Boolean) -> Unit,
    onSetAutoHideControls: (Boolean) -> Unit = {},
    onToggleIgnoreInputDevice: (String) -> Unit = {},
    onSetLandscapeControlsOpacity: (Float) -> Unit = {},
    onSetSkipBios: (Boolean) -> Unit = {},
    onCycleScreenRotation: () -> Unit = {},
    onToggleDeviceOrientation: () -> Unit = {},
    onSetScreenOrientationMode: (String) -> Unit = {},
    onOpenScreenCalibration: () -> Unit = {},
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onExitApp: () -> Unit = {},
    onToggleOsd: () -> Unit = {},
    isNdsSystem: Boolean = false,
    onOpenNdsTvConfig: () -> Unit = {},
    onMoveControlsOverlay: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onDeleteGameBezel: ((RomItem, String) -> Unit)? = null
) {
    val config = LocalConfiguration.current
    val isLandscapeDialog = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxDialogHeight = (config.screenHeightDp * 0.94f).dp

    val gameInfoCard: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1E222A),
                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .background(if (state.isPaused) Color(0xFFEBCB8B) else Color(0xFFA3BE8C), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentGameTitle.ifBlank { "Partida en Curso" },
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFECEFF4),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.systemTag.uppercase()} • Núcleo: ${state.coreInfo.name} • Ranura #${state.saveSlot}",
                            color = Color(0xFFD8DEE9),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val raButtonColor = when (state.raMatchStatus) {
                RaGameMatchStatus.ACTIVE -> Color(0xFFEBCB8B)
                RaGameMatchStatus.HASH_MISMATCH, RaGameMatchStatus.ERROR -> Color(0xFFD08770)
                else -> Color(0xFF88C0D0)
            }
            val raButtonLabel = when (state.raMatchStatus) {
                RaGameMatchStatus.ACTIVE ->
                    "Logros del Juego (${state.raUnlockedCount}/${state.raTotalCount} · Hash OK)"
                RaGameMatchStatus.HASH_MISMATCH ->
                    "Logros: Hash no coincide (Ver detalle)"
                RaGameMatchStatus.LOADING ->
                    "Logros: Verificando hash..."
                RaGameMatchStatus.NO_ACHIEVEMENTS ->
                    "Logros: Juego sin logros disponibles"
                RaGameMatchStatus.UNSUPPORTED_SYSTEM ->
                    "Logros: Sistema sin soporte RA"
                RaGameMatchStatus.DISABLED ->
                    "Logros del Juego (RetroAchievements inactivo)"
                RaGameMatchStatus.ERROR ->
                    "Logros: Error de verificación"
                RaGameMatchStatus.IDLE ->
                    "Ver Logros del Juego"
            }
            OutlinedButton(
                onClick = onOpenAchievements,
                border = BorderStroke(1.dp, raButtonColor.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF1E222A),
                    contentColor = raButtonColor
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .testTag("pause_game_achievements_button")
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = raButtonColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = raButtonLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val primaryActionsBar: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Button(
                onClick = onResume,
                modifier = Modifier.weight(1f).height(38.dp).testTag("pause_resume_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C), contentColor = Color(0xFF2E3440)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("Reanudar", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, softWrap = false)
            }

            Button(
                onClick = onReset,
                modifier = Modifier.weight(1f).height(38.dp).testTag("pause_reset_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD08770), contentColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("Reiniciar", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, softWrap = false)
            }

            Button(
                onClick = {
                    onDismiss()
                    onOpenLibrary()
                },
                modifier = Modifier.weight(1.08f).height(38.dp).testTag("pause_library_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC), contentColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("Biblioteca", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, softWrap = false)
            }

            Button(
                onClick = {
                    onDismiss()
                    onExitApp()
                },
                modifier = Modifier.weight(1.05f).height(38.dp).testTag("pause_exit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A), contentColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("Salir App", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, softWrap = false)
            }
        }
    }

    val savestatesSection: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF3B4252), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "Ranuras de Guardado Rápido (Savestates):",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF88C0D0),
                fontSize = 12.sp
            )

            val slotList = if (state.saveSlots.isNotEmpty()) state.saveSlots else (1..5).map { SaveSlotInfo(it, false, 0L, null, "Sin datos") }

            slotList.forEach { slotInfo ->
                val isCurrentActiveSlot = state.saveSlot == slotInfo.slot
                val hasThumbnail = slotInfo.thumbnailFile != null && slotInfo.thumbnailFile.exists() && slotInfo.thumbnailFile.length() > 0

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isCurrentActiveSlot) Color(0xFF434C5E) else Color(0xFF2E3440),
                    border = BorderStroke(1.dp, if (isCurrentActiveSlot) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSaveSlot(slotInfo.slot) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp, 42.dp)
                                .background(Color(0xFF1E222A), RoundedCornerShape(4.dp))
                                .border(1.dp, Color(0xFF4C566A), RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasThumbnail) {
                                AsyncImage(
                                    model = slotInfo.thumbnailFile,
                                    contentDescription = "Captura ${slotInfo.slot}",
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Text("Vacía", fontSize = 9.sp, color = Color(0xFF6A738A), fontWeight = FontWeight.Bold)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Ranura #${slotInfo.slot}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isCurrentActiveSlot) Color(0xFF88C0D0) else Color(0xFFECEFF4)
                                )
                                if (isCurrentActiveSlot) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = Color(0xFF88C0D0),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            "ACTIVA",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF2E3440),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = slotInfo.formattedDate,
                                fontSize = 10.sp,
                                color = Color(0xFFD8DEE9),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Button(
                                onClick = {
                                    onSelectSaveSlot(slotInfo.slot)
                                    onSaveState()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Guardar", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    onSelectSaveSlot(slotInfo.slot)
                                    onLoadState()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF81A1C1)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("Cargar", fontSize = 9.sp, color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    val touchControlsQuickCard: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF242933),
            border = BorderStroke(1.dp, Color(0xFF4C566A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetAutoHideControls(!state.autoHideControlsWithGamepad) }
                        .testTag("pause_toggle_auto_hide_controls"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Desactivar Táctil con Mando (Solo Horizontal)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = Color(0xFFECEFF4)
                        )
                        Text(
                            text = if (state.isGamepadConnected) {
                                if (state.autoHideControlsWithGamepad) {
                                    if (isLandscapeDialog) "Mando conectado • Táctil oculto en horizontal"
                                    else "Mando conectado • En vertical siempre visible"
                                } else {
                                    "Mando conectado • Táctil visible"
                                }
                            } else {
                                "Sin mando físico • En vertical siempre visible"
                            },
                            fontSize = 9.5.sp,
                            color = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFFD8DEE9)
                        )
                    }
                    Switch(
                        checked = state.autoHideControlsWithGamepad,
                        onCheckedChange = { onSetAutoHideControls(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF88C0D0),
                            uncheckedThumbColor = Color(0xFFD8DEE9),
                            uncheckedTrackColor = Color(0xFF434C5E)
                        )
                    )
                }

                val pauseDetectedGamepad = state.connectedGamepadName
                if (state.isGamepadConnected && !pauseDetectedGamepad.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Detectado: $pauseDetectedGamepad",
                            fontSize = 10.sp,
                            color = Color(0xFFA3BE8C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OutlinedButton(
                            onClick = { onToggleIgnoreInputDevice(pauseDetectedGamepad) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            border = BorderStroke(1.dp, Color(0xFFBF616A)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("pause_ignore_connected_device_button")
                        ) {
                            Text(
                                text = "Ignorar",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Opacidad Controles Horizontal",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = Color(0xFFECEFF4)
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF3B4252)
                        ) {
                            Text(
                                text = "${(state.landscapeControlsOpacity * 100).toInt()}%",
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = Color(0xFFEBCB8B),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Slider(
                        value = state.landscapeControlsOpacity,
                        onValueChange = { onSetLandscapeControlsOpacity(it) },
                        valueRange = 0.08f..1.0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("pause_landscape_opacity_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFEBCB8B),
                            activeTrackColor = Color(0xFFEBCB8B),
                            inactiveTrackColor = Color(0xFF4C566A)
                        )
                    )
                }
            }
        }
    }

    val quickSettingsSection: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "Ajustes Rápidos y Controles:",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF88C0D0),
                fontSize = 12.sp
            )

            // Turbo & Audio row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onFastForwardToggle,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (state.isFastForward) Color(0x33BF616A) else Color.Transparent,
                        contentColor = if (state.isFastForward) Color(0xFFBF616A) else Color(0xFFECEFF4)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.isFastForward) "Turbo ON" else "Turbo OFF", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onToggleMute,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (state.isMuted) Color(0x33EBCB8B) else Color.Transparent,
                        contentColor = if (state.isMuted) Color(0xFFEBCB8B) else Color(0xFFECEFF4)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    Icon(if (state.isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (state.isMuted) "Silenciado" else "Sonido ON", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            // Touch Controls Auto-Hide & Landscape Transparency Card
            touchControlsQuickCard()

            // Skip BIOS Quick Toggle
            val currentSkip = state.skipBiosBySystem[state.systemTag] ?: false
            FilledTonalButton(
                onClick = { onSetSkipBios(!currentSkip) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (currentSkip) Color(0xFFA3BE8C) else Color(0xFF3B4252)
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    if (currentSkip) Icons.Default.Speed else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (currentSkip) Color(0xFF2E3440) else Color(0xFFA3BE8C),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (currentSkip) "Salto de BIOS (Skip BIOS): ACTIVADO" else "Salto de BIOS (Skip BIOS): DESACTIVADO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (currentSkip) Color(0xFF2E3440) else Color(0xFFECEFF4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Overlay & Bezel Quick Selector
            FilledTonalButton(
                onClick = { onSetShowBezel(!state.showBezel) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (state.showBezel) Color(0xFF242933) else Color(0xFF434C5E)
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(
                    if (state.showBezel) Icons.Default.Tv else Icons.Default.AspectRatio,
                    contentDescription = null,
                    tint = if (state.showBezel) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (state.showBezel) "Overlay / Bezel: ACTIVADO" else "Overlay: DESACTIVADO (Pantalla completa)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFECEFF4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val isGameSpecificBezel = state.currentCustomBezelFile != null &&
                !BoxartManager.isSystemBezelFile(state.currentCustomBezelFile, state.systemTag)
            if (state.showBezel && isGameSpecificBezel && onDeleteGameBezel != null && state.currentGameRom != null) {
                FilledTonalButton(
                    onClick = {
                        onDeleteGameBezel(state.currentGameRom, state.systemTag)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFFBF616A)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Eliminar Bezel del Juego (Usar de Sistema)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Device Orientation Quick Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isHoriz = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                FilledTonalButton(
                    onClick = onToggleDeviceOrientation,
                    modifier = Modifier.weight(1.05f),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Default.ScreenRotation,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isHoriz) "A Vertical" else "A Horizontal",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        maxLines = 1
                    )
                }

                val nextMode = when (state.screenOrientationMode.uppercase()) {
                    "DEVICE_LOCK" -> "LANDSCAPE"
                    "LANDSCAPE" -> "PORTRAIT"
                    else -> "DEVICE_LOCK"
                }
                val modeLabel = when (state.screenOrientationMode.uppercase()) {
                    "LANDSCAPE" -> "Modo: Horiz."
                    "PORTRAIT" -> "Modo: Vert."
                    else -> "Modo: Auto"
                }
                FilledTonalButton(
                    onClick = { onSetScreenOrientationMode(nextMode) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = modeLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA3BE8C),
                        maxLines = 1
                    )
                }
            }

            // Screen Rotation Quick Selector
            FilledTonalButton(
                onClick = onCycleScreenRotation,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.ScreenRotation, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (state.screenRotation) {
                        90 -> "Rotación Pantalla: 90° (Tate / Vertical)"
                        180 -> "Rotación Pantalla: 180° (Invertido)"
                        270 -> "Rotación Pantalla: 270° (Tate Invertido)"
                        else -> "Rotación Pantalla: 0° (Normal)"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFECEFF4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Nintendo DS TV Dual Screen & Top Screen Position Button
            if (isNdsSystem) {
                FilledTonalButton(
                    onClick = onOpenNdsTvConfig,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF0288D1).copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Default.Tv, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (NdsDualScreenConfig.connectedTvDisplayName != null) {
                            "Modo TV Conectado (${NdsDualScreenConfig.connectedTvDisplayName})"
                        } else {
                            "Conectar a TV y Posición Pantallas NDS"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Calibrate Screen Size & Overlay Fit
            FilledTonalButton(
                onClick = onOpenScreenCalibration,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ajustar Tamaño y Altura de Pantalla / Overlay",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFECEFF4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Mover Overlay de Controles y Cambiar Posición
            FilledTonalButton(
                onClick = {
                    onDismiss()
                    onMoveControlsOverlay()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E)),
                border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mover Overlay de Controles y Guardar Posición",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFECEFF4),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Navigation Actions (Ajustes, Logs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f).height(38.dp).testTag("pause_settings_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C566A)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ajustes", fontSize = 11.sp, color = Color.White, maxLines = 1, softWrap = false)
                }

                Button(
                    onClick = onOpenLogs,
                    modifier = Modifier.weight(1f).height(38.dp).testTag("pause_logs_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C566A)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Logs", fontSize = 11.sp, color = Color.White, maxLines = 1, softWrap = false)
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF2E3440),
            border = BorderStroke(1.5.dp, Color(0xFF4C566A)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .fillMaxWidth(if (isLandscapeDialog) 0.95f else 0.94f)
                .widthIn(max = if (isLandscapeDialog) 880.dp else 460.dp)
                .heightIn(max = maxDialogHeight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isLandscapeDialog) 12.dp else 16.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFF88C0D0))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Menú de Emulación",
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFECEFF4),
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLandscapeDialog) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (state.isGamepadConnected) Color(0x33A3BE8C) else Color(0xFF3B4252),
                                border = BorderStroke(
                                    1.dp,
                                    if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFF4C566A)
                                )
                            ) {
                                Text(
                                    text = if (state.isGamepadConnected) "Mando ON" else "Táctil",
                                    color = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF3B4252)
                        ) {
                            Text(
                                text = "${state.fps} FPS",
                                color = Color(0xFFA3BE8C),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (state.showOsd) Color(0xFF4C566A) else Color(0xFF3B4252),
                            modifier = Modifier.clickable { onToggleOsd() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Speed,
                                    contentDescription = "OSD Telemetría",
                                    tint = if (state.showOsd) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "OSD",
                                    color = if (state.showOsd) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isLandscapeDialog) {
                    // LANDSCAPE TWO-COLUMN BODY: Independent scrollable columns for fast access and maximum visibility
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // COLUMNA IZQUIERDA: Partida actual, acciones principales y Savestates
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gameInfoCard()
                            primaryActionsBar()
                            savestatesSection()
                        }

                        // COLUMNA DERECHA: Ajustes rápidos, controles táctiles/mando, pantalla y herramientas
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickSettingsSection()
                        }
                    }
                } else {
                    // PORTRAIT SINGLE-COLUMN BODY
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gameInfoCard()
                        primaryActionsBar()
                        savestatesSection()
                        quickSettingsSection()
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Footer Close Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLandscapeDialog) {
                        Text(
                            text = if (state.isGamepadConnected && state.autoHideControlsWithGamepad) {
                                "Mando físico activo • Táctil desactivado"
                            } else {
                                "Controles horizontales activos • Opacidad ${(state.landscapeControlsOpacity * 100).toInt()}%"
                            },
                            fontSize = 10.5.sp,
                            color = Color(0xFFD8DEE9).copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pause_close_button")
                    ) {
                        Text("Cerrar Menú", color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// CONTROLS ALIGNMENT & SYMMETRY GRID OVERLAY (NOTEBOOK GRID)
// ControlsAlignmentGridOverlay and EditControlsOverlayToolbar moved to GameScreenControlsOverlay.kt
// ScreenCalibrationDialog, getNativeBaseHeight, supports3dInternalScaling, and TelemetryOsdOverlay moved to GameScreenCalibrationAndOsd.kt
