package com.example

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import android.os.PowerManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat

@Composable
fun SettingsScreen(
    state: EmulatorState,
    paletteNames: List<String>,
    onSelectPalette: (Int) -> Unit,
    onSetDisplayFilter: (DisplayFilterMode) -> Unit,
    onSetAspectRatioMode: (AspectRatioMode) -> Unit,
    onSetShowBezel: (Boolean) -> Unit,
    onSetBezelLoadingMode: (String) -> Unit = {},
    onSetSkipBiosForSystem: (String, Boolean) -> Unit = { _, _ -> },
    onSetAutoHideControls: (Boolean) -> Unit,
    onToggleIgnoreInputDevice: (String) -> Unit = {},
    onRefreshHardwareGamepads: () -> Unit = {},
    onSetCpuOverclockForSystem: (String, Float) -> Unit = { _, _ -> },
    onSetPreferredCoreForSystem: (String, LocalCoreItem) -> Unit = { _, _ -> },
    onSelectRomsRootFolder: (Uri) -> Unit = {},
    onSelectSecondaryRomsRootFolder: (Uri) -> Unit = {},
    onClearSecondaryRomsRootFolder: () -> Unit = {},
    onSelectGbFolder: (Uri) -> Unit,
    onSelectGbcFolder: (Uri) -> Unit,
    onSelectSnesFolder: (Uri) -> Unit = {},
    onSelectSnesMsu1Folder: (Uri) -> Unit = {},
    onSelectMegadriveMsuFolder: (Uri) -> Unit = {},
    onSelectSega32xFolder: (Uri) -> Unit = {},
    onSelectNesFolder: (Uri) -> Unit = {},
    onSelectGbaFolder: (Uri) -> Unit = {},
    onSelectBiosFolder: (Uri) -> Unit = {},
    onImportBiosFiles: (List<Uri>) -> Unit = {},
    onRefreshBiosStatus: () -> Unit = {},
    onSelectActiveBios: (String, String) -> Unit = { _, _ -> },
    onSelectSegaGenesisFolder: (Uri) -> Unit = {},
    onSelectSegaSg1000Folder: (Uri) -> Unit = {},
    onSelectSegaMasterSystemFolder: (Uri) -> Unit = {},
    onSelectSegaGameGearFolder: (Uri) -> Unit = {},
    onSelectPceFolder: (Uri) -> Unit = {},
    onSelectSgxFolder: (Uri) -> Unit = {},
    onSelectNgpFolder: (Uri) -> Unit = {},
    onSelectNgpcFolder: (Uri) -> Unit = {},
    onSelectWsFolder: (Uri) -> Unit = {},
    onSelectWscFolder: (Uri) -> Unit = {},
    onSelectCoresFolder: (Uri) -> Unit,
    onSelectBezelsFolder: (Uri) -> Unit = {},
    onClearBezelsFolder: () -> Unit = {},
    onSelectCustomSystemFolder: (String, Uri) -> Unit = { _, _ -> },
    onResetSystemFolderToDefault: (String) -> Unit = {},
    onSelectCustomSavesFolder: (String, Uri?) -> Unit = { _, _ -> },
    onSelectActiveCore: (LocalCoreItem) -> Unit,
    onDownloadCore: (CoreDownloadOption) -> Unit = {},
    onSaveKeyMapping: (Int, Int) -> Unit,
    onSaveKeyMappingForSystem: (Int, Int, String?) -> Unit = { bit, code, sys -> onSaveKeyMapping(bit, code) },
    onResetKeyMappings: () -> Unit,
    onResetKeyMappingsForSystem: (String?) -> Unit = { onResetKeyMappings() },
    onSetWiiSensorBarPosition: (String) -> Unit = {},
    onSetWiiControllerMode: (String) -> Unit = {},
    onSetGcShowCStickOverlay: (Boolean) -> Unit = {},
    onSetMenuButton: (Int) -> Unit = {},
    menuButtonKeyCode: Int = 0,
    hotkeyButtonKeyCode: Int = KeyEvent.KEYCODE_BUTTON_SELECT,
    hotkeyMappingsJson: String? = null,
    onSetHotkeyButton: (Int) -> Unit = {},
    onSetHotkeyAction: (String, Int) -> Unit = { _, _ -> },
    onResetHotkeyMappings: () -> Unit = {},
    onSetTurboMultiplier: (Float) -> Unit = {},
    onSetRewindMultiplier: (Float) -> Unit = {},
    onToggleRewindHeavySystems: (Boolean) -> Unit = {},
    onAddCheat: (String, String, CheatType) -> Unit = { _, _, _ -> },
    onToggleCheat: (CheatItem, Boolean) -> Unit = { _, _ -> },
    onRemoveCheat: (CheatItem) -> Unit = {},
    onDeleteCore: (String) -> Unit = {},
    onRefreshRoms: () -> Unit = {},
    onSetScreenScale: (Float) -> Unit = {},
    onSetScreenOffsetX: (Float) -> Unit = {},
    onSetScreenOffsetY: (Float) -> Unit = {},
    onResetScreenGeometry: () -> Unit = {},
    onToggleSegaSixButtonLayout: () -> Unit = {},
    cleanRomTitles: Boolean = true,
    onToggleCleanRomTitles: (Boolean) -> Unit = {},
    onSetLibrarySortAscending: (Boolean) -> Unit = {},
    onSetShowRecentsTab: (Boolean) -> Unit = {},
    onSetAddExternalLaunchesToRecents: (Boolean) -> Unit = {},
    onSetDownloadBezelOnLaunch: (Boolean) -> Unit = {},
    onSetShowMarqueeInsteadOfName: (Boolean) -> Unit = {},
    onSetDisableMediaLoading: (Boolean) -> Unit = {},
    onSetPreloadLibrariesOnStartup: (Boolean) -> Unit = {},
    onSetCustomBackgroundFileName: (String) -> Unit = {},
    onSetSelectedThemeName: (String) -> Unit = {},
    onAddCustomBackground: (Uri, (Boolean, String?) -> Unit) -> Unit = { _, _ -> },
    onDeleteCustomBackground: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onClearRecentRoms: () -> Unit = {},
    onSetScreenRotation: (Int) -> Unit = {},
    onSetScreenOrientationMode: (String) -> Unit = {},
    onSetLibrarySystemSortMode: (String) -> Unit = {},
    onSetControlsOpacity: (Float) -> Unit = {},
    onSetLandscapeControlsOpacity: (Float) -> Unit = {},
    onSetControlsScale: (Float) -> Unit = {},
    onScrapeSelectedSystems: (
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean,
        Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean,
        Boolean, Boolean, Boolean
    ) -> Unit = {
        _, _, _, _, _, _, _, _, _, _,
        _, _, _, _, _, _, _, _, _, _,
        _, _, _, _, _, _, _, _, _, _,
        _, _, _, _, _, _, _, _, _, _,
        _, _, _, _, _ ->
    },
    onCancelScraping: () -> Unit = {},
    onSkipScrapingStep: () -> Unit = {},
    onSetScraperFallbackRegion: (String) -> Unit = {},
    onSetScrapeIncludeBoxarts: (Boolean) -> Unit = {},
    onSetScrapeIncludeWheels: (Boolean) -> Unit = {},
    onSetScrapeIncludeVideos: (Boolean) -> Unit = {},
    onSetScrapeIncludeDescriptions: (Boolean) -> Unit = {},
    onSetScrapeIncludeBezels: (Boolean) -> Unit = {},
    onSetScrapeOnlyMissingMedia: (Boolean) -> Unit = {},
    onDismissScraperSummaryDialog: () -> Unit = {},
    onSetScrapeLanguage: (String) -> Unit = {},
    onClearLogs: () -> Unit = {},
    onSetAutoAcceptRecommendedBoxart: (Boolean) -> Unit = {},
    onSetAutoDownloadBoxart: (Boolean) -> Unit = {},
    onClearIgnoredBoxartRoms: () -> Unit = {},
    onClearBoxartsForSystem: (String) -> Unit = {},
    onClearAllBoxarts: () -> Unit = {},
    onGenerateGamelist: ((selectedSystemIds: Set<String>?, progress: (String) -> Unit, onComplete: (String) -> Unit) -> Unit) = { _, _, _ -> },
    onDownloadLogos: () -> Unit = {},
    onSetHapticEnabled: (Boolean) -> Unit = {},
    onSetHapticIntensity: (Float) -> Unit = {},
    onBackToGame: () -> Unit,
    getNativeLogs: () -> String,
    onSetSaturnLanguage: (String) -> Unit = {},
    onSetBiosLanguage: (String) -> Unit = {},
    onSetN3dsLanguage: (String) -> Unit = {},
    onSetPspLanguage: (String) -> Unit = {},
    onSetDreamcastRegion: (String) -> Unit = {},
    onSetDreamcastLanguage: (String) -> Unit = {},
    onSetDreamcastBootToBios: (Boolean) -> Unit = {},
    onSetCoreResolutionScaleForSystem: (String, Int) -> Unit = { _, _ -> },
    onSelectUserConfigFolder: (Uri?) -> Unit = {},
    onExportUserConfigFavorites: ((Boolean, String) -> Unit) -> Unit = {},
    onImportUserConfigFavorites: ((Boolean, String) -> Unit) -> Unit = {},
    onExportUserConfigKeyMappings: ((Boolean, String) -> Unit) -> Unit = {},
    onImportUserConfigKeyMappings: ((Boolean, String) -> Unit) -> Unit = {},
    onExportUserConfigControlsLayout: ((Boolean, String) -> Unit) -> Unit = {},
    onImportUserConfigControlsLayout: ((Boolean, String) -> Unit) -> Unit = {},
    onExportUserConfigRetroAchievements: ((Boolean, String) -> Unit) -> Unit = {},
    onImportUserConfigRetroAchievements: ((Boolean, String) -> Unit) -> Unit = {},
    onExportAllUserConfig: ((Boolean, String) -> Unit) -> Unit = {},
    onImportAllUserConfig: ((Boolean, String) -> Unit) -> Unit = {},
    getUserConfigStatus: () -> UserConfigManager.UserConfigFolderStatus = { UserConfigManager.UserConfigFolderStatus() },
    onCreateUserConfigShareIntent: () -> Intent? = { null },
    onSetRaEnabled: (Boolean) -> Unit = {},
    onSetRaHardcoreMode: (Boolean) -> Unit = {},
    onLoginRa: (String, String) -> Unit = { _, _ -> },
    onLogoutRa: () -> Unit = {},
    onRefreshCurrentGameAchievements: () -> Unit = {},
    onClearRaUnlockedHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSubTab by remember(selectedTab) { mutableIntStateOf(0) }
    val tabTitles = listOf("📂 Rutas", "🎨 Pantalla", "🎮 Mandos", "🖼️ Scraper", "📊 Logs", "⚙️ Sistema", "⚡ Trucos", "🛡️ Permisos", "🏆 Logros")

    var permissionRefreshKey by remember { mutableIntStateOf(0) }
    var biosLocalRevision by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                permissionRefreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRefreshKey++
    }

    var showKeyMapDialog by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showAddCheatDialog by remember { mutableStateOf(false) }
    var showBackgroundPickerDialog by remember { mutableStateOf(false) }
    var coreToDelete by remember { mutableStateOf<LocalCoreItem?>(null) }
    var cheatToDelete by remember { mutableStateOf<CheatItem?>(null) }

    // Intercept physical Back button so user returns to Game/Home screen
    BackHandler {
        if (showKeyMapDialog) {
            showKeyMapDialog = false
        } else if (showLogsDialog) {
            showLogsDialog = false
        } else if (showBackgroundPickerDialog) {
            showBackgroundPickerDialog = false
        } else {
            onBackToGame()
        }
    }

    // SAF Pickers for Folders
    val romsRootFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectRomsRootFolder(uri)
    }

    val secondaryRomsRootFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSecondaryRomsRootFolder(uri)
    }

    val gbFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectGbFolder(uri)
    }

    val gbcFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectGbcFolder(uri)
    }

    val snesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSnesFolder(uri)
    }

    val snesMsu1FolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSnesMsu1Folder(uri)
    }

    val megadriveMsuFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectMegadriveMsuFolder(uri)
    }

    val sega32xFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSega32xFolder(uri)
    }

    val biosFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            onSelectBiosFolder(uri)
            biosLocalRevision++
        }
    }

    val biosFilesPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            onImportBiosFiles(uris)
            biosLocalRevision++
        }
    }

    val genesisFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSegaGenesisFolder(uri)
    }

    val sg1000FolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSegaSg1000Folder(uri)
    }

    var pendingCustomFolderSystemId by remember { mutableStateOf<String?>(null) }
    val customSystemFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        val sysId = pendingCustomFolderSystemId
        if (uri != null && sysId != null) {
            onSelectCustomSystemFolder(sysId, uri)
        }
    }

    val smsFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSegaMasterSystemFolder(uri)
    }

    val ggFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSegaGameGearFolder(uri)
    }

    val nesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectNesFolder(uri)
    }

    val gbaFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectGbaFolder(uri)
    }

    val coresFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCoresFolder(uri)
    }

    val bezelsFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectBezelsFolder(uri)
    }

    val pceFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectPceFolder(uri)
    }

    val sgxFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectSgxFolder(uri)
    }

    val ngpFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectNgpFolder(uri)
    }

    val ngpcFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectNgpcFolder(uri)
    }

    val wsFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectWsFolder(uri)
    }

    val wscFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectWscFolder(uri)
    }

    val globalSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GLOBAL", uri)
    }
    val gbSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GB", uri)
    }
    val gbcSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GBC", uri)
    }
    val snesSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SNES", uri)
    }
    val snesMsu1SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SNES_MSU1", uri)
    }
    val satellaviewSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SATELLAVIEW", uri)
    }
    val sufamiSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SUFAMI", uri)
    }
    val megadriveMsuSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("MEGADRIVE_MSU", uri)
    }
    val genesisSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GENESIS", uri)
    }
    val sg1000SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SG1000", uri)
    }
    val smsSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SMS", uri)
    }
    val ggSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GG", uri)
    }
    val nesSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NES", uri)
    }
    val gbaSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GBA", uri)
    }
    val sega32xSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("32X", uri)
    }

    val pceSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("PCE", uri)
    }
    val pceCdSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("PCECD", uri)
    }
    val sgxSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SGX", uri)
    }
    val ngpSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NGP", uri)
    }
    val ngpcSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NGPC", uri)
    }
    val wsSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("WS", uri)
    }
    val wscSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("WSC", uri)
    }
    val atari2600SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("ATARI2600", uri)
    }
    val atari5200SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("ATARI5200", uri)
    }
    val atari7800SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("ATARI7800", uri)
    }
    val atariLynxSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("LYNX", uri)
    }
    val cps1SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("CPS1", uri)
    }
    val cps2SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("CPS2", uri)
    }
    val cps3SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("CPS3", uri)
    }
    val n64SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("N64", uri)
    }
    val psxSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("PSX", uri)
    }
    val segacdSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SEGACD", uri)
    }
    val dreamcastSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("DREAMCAST", uri)
    }
    val neoGeoSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NEOGEO", uri)
    }
    val neoGeoCdSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NEOGEOCD", uri)
    }
    val naomiSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NAOMI", uri)
    }
    val naomi2SavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NAOMI2", uri)
    }
    val atomiswaveSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("ATOMISWAVE", uri)
    }
    val gcSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GC", uri)
    }
    val gchdSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("GCHD", uri)
    }
    val triforceSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("TRIFORCE", uri)
    }
    val wiiSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("WII", uri)
    }
    val saturnSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("SATURN", uri)
    }
    val ndsSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("NDS", uri)
    }
    val n3dsSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("N3DS", uri)
    }
    val pspSavesFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectCustomSavesFolder("PSP", uri)
    }

    val userConfigFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) onSelectUserConfigFolder(uri)
    }

    val coroutineScope = rememberCoroutineScope()
    var pendingSystemXmlToInject by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingRulesXmlToInject by remember { mutableStateOf<String?>(null) }

    val injectSystemXmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetPair = pendingSystemXmlToInject ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            coroutineScope.launch {
                val result = EsDeXmlManager.injectSystemSnippetToXmlFile(context, uri, targetPair.first, targetPair.second)
                if (result.isSuccess) {
                    Toast.makeText(context, result.getOrNull() ?: "Inyectado con éxito", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "❌ Error: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val injectRulesXmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val xmlCode = pendingRulesXmlToInject ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            coroutineScope.launch {
                val result = EsDeXmlManager.injectRulesSnippetToXmlFile(context, uri, xmlCode)
                if (result.isSuccess) {
                    Toast.makeText(context, result.getOrNull() ?: "Inyectado con éxito", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "❌ Error: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val injectAllSystemsXmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val result = EsDeXmlManager.injectAllSystemsToXmlFile(context, uri)
                if (result.isSuccess) {
                    Toast.makeText(context, result.getOrNull() ?: "Todos los sistemas inyectados con éxito", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "❌ Error: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val customBackgroundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddCustomBackground(uri) { success, msg ->
                Toast.makeText(context, msg ?: (if (success) "Fondo añadido con éxito" else "No se pudo añadir el fondo"), Toast.LENGTH_LONG).show()
            }
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1E222A))
    ) {
        // TOP HEADER BAR (Compact Header with Back Arrow)
        Surface(
            color = Color(0xFF282C37),
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToGame,
                    modifier = Modifier.size(36.dp).testTag("btn_settings_back")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column {
                    Text(
                        text = "Ajustes y Configuración",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4)
                    )
                    Text(
                        text = "Configura rutas, pantalla, mandos y emulador",
                        fontSize = 10.sp,
                        color = Color(0xFFD8DEE9)
                    )
                }
            }
        }

        if (!isLandscape) {
            // PORTRAIT: TOP NAVIGATION TABS (Scrollable for compact screens)
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 4.dp,
                containerColor = Color(0xFF242933),
                contentColor = Color(0xFF88C0D0),
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = Color(0xFF88C0D0)
                    )
                }
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            if (selectedTab != index) selectedSubTab = 0
                            selectedTab = index
                        },
                        text = {
                            Text(
                                title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }

        // MAIN BODY (Landscape: Left Rail + Right Content | Portrait: Full Content)
        Row(modifier = Modifier.fillMaxSize()) {
            if (isLandscape) {
                // LANDSCAPE NAVIGATION RAIL
                NavigationRail(
                    containerColor = Color(0xFF242933),
                    contentColor = Color(0xFF88C0D0),
                    modifier = Modifier.width(115.dp).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val tabIcons = listOf(
                            Icons.Default.Folder,
                            Icons.Default.Tv,
                            Icons.Default.Gamepad,
                            Icons.Default.Download,
                            Icons.Default.BugReport,
                            Icons.Default.Settings,
                            Icons.Default.Bolt,
                            Icons.Default.Security,
                            Icons.Default.EmojiEvents
                        )
                        tabTitles.forEachIndexed { index, title ->
                            val labelClean = title.substringAfter(" ")
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = {
                                    if (selectedTab != index) selectedSubTab = 0
                                    selectedTab = index
                                },
                                icon = {
                                    Icon(
                                        tabIcons.getOrElse(index) { Icons.Default.Settings },
                                        contentDescription = labelClean,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        labelClean,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF1E222A),
                                    selectedTextColor = Color(0xFF88C0D0),
                                    indicatorColor = Color(0xFF88C0D0),
                                    unselectedIconColor = Color(0xFFD8DEE9),
                                    unselectedTextColor = Color(0xFFD8DEE9)
                                )
                            )
                        }
                    }
                }
            }

            // TAB CONTENT AREA WITH SUB-TABS (Clean horizontal & vertical spacing)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                // SUB-TABS ROW FOR EACH CATEGORY
                val subTabs = when (selectedTab) {
                    0 -> listOf("🎮 Rutas de ROMs", "📁 Ubicación de Partidas", "📂 BIOS del Sistema", "💾 Carpeta de Usuario", "🕹️ ES-DE & Launchers", "🗜️ Conversor de ROMs")
                    1 -> listOf("📐 Aspecto & Overlay", "📺 Filtros y Paletas", "✨ Personalización")
                    2 -> listOf("🎮 Mandos & Bluetooth", "⌨️ Personalizar Botones", "🕹️ GameCube & Wii", "🎛️ HUD Táctil & Opacidad", "📳 Respuesta Háptica")
                    3 -> emptyList()
                    4 -> emptyList()
                    5 -> listOf(
                        "🔴 Nintendo NES",
                        "🎮 Nintendo Game Boy",
                        "🌈 Nintendo Game Boy Color",
                        "🟣 Nintendo Game Boy Advance",
                        "🕹️ Super Nintendo (SNES)",
                        "📀 SNES MSU-1 (Audio CD)",
                        "🕹️ Sega SG-1000",
                        "📟 Sega Master System",
                        "📺 Sega Game Gear",
                        "🌀 Sega Mega Drive",
                        "🌟 Sega 32X",
                        "💿 Sega CD / Mega CD",
                        "⚡ PC Engine / TurboGrafx-16",
                        "🚀 PC Engine SuperGrafx",
                        "💙 Neo Geo Pocket",
                        "💎 Neo Geo Pocket Color",
                        "🦢 Bandai WonderSwan",
                        "🌈 Bandai WonderSwan Color",
                        "🕹️ Atari 2600",
                        "🕹️ Atari 5200",
                        "🕹️ Atari 7800",
                        "🐱 Atari Lynx",
                        "🕹️ Capcom CPS1",
                        "🕹️ Capcom CPS2",
                        "🕹️ Capcom CPS3",
                        "🎮 Sony PlayStation",
                        "🌀 Sega Dreamcast",
                        "🪐 Sega Saturn",
                        "🕹️ Nintendo 64",
                        "📱 Nintendo DS",
                        "🕹️ SNK Neo Geo",
                        "💿 SNK Neo Geo CD",
                        "🕹️ Sega NAOMI",
                        "🕹️ Sega NAOMI 2",
                        "🕹️ Sammy Atomiswave",
                        "🧊 Nintendo GameCube",
                        "✨ Nintendo GameCube HD",
                        "🔱 Sega Triforce",
                        "🎮 Nintendo Wii",
                        "🕹️ Nintendo 3DS",
                        "🎮 Sony PSP",
                        "💿 Mega Drive MSU (Audio CD)",
                        "📡 Nintendo Satellaview (BS-X)",
                        "🧩 Sufami Turbo",
                        "💿 PC Engine CD / TurboGrafx-CD",
                        "🧩 Todos los Núcleos"
                    )
                    6 -> listOf("🚀 Modo Turbo / Rebobinado", "💉 Trucos y Códigos")
                    7 -> listOf("🛡️ Estado de Permisos", "ℹ️ Explicación SAF")
                    8 -> listOf("🔑 Inicio de sesión", "📜 Logros e Historial")
                    else -> emptyList()
                }

                val activeSubTab = selectedSubTab.coerceIn(0, (subTabs.size - 1).coerceAtLeast(0))
                var systemTabDropdownExpanded by remember { mutableStateOf(false) }
                var lastSelectedConsoleSubTab by remember { mutableIntStateOf(0) }
                if (selectedTab == 5 && activeSubTab < subTabs.lastIndex) {
                    lastSelectedConsoleSubTab = activeSubTab
                }

                if (subTabs.isNotEmpty()) {
                    if (selectedTab == 5) {
                        val isAllCoresSelected = activeSubTab == subTabs.lastIndex
                        val consoleIdx = if (isAllCoresSelected) lastSelectedConsoleSubTab.coerceIn(0, (subTabs.lastIndex - 1).coerceAtLeast(0)) else activeSubTab
                        val currentConsoleLabel = subTabs.getOrElse(consoleIdx) { subTabs.first() }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { systemTabDropdownExpanded = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (!isAllCoresSelected) Color(0xFF282C37) else Color(0xFF1E222A),
                                        contentColor = Color(0xFFECEFF4)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (!isAllCoresSelected) Color(0xFF88C0D0) else Color(0xFF4C566A)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(38.dp)
                                ) {
                                    Text(
                                        text = currentConsoleLabel,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isAllCoresSelected) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Seleccionar sistema",
                                        tint = Color(0xFF88C0D0),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = systemTabDropdownExpanded,
                                    onDismissRequest = { systemTabDropdownExpanded = false },
                                    modifier = Modifier
                                        .background(Color(0xFF1E222A))
                                        .heightIn(max = 360.dp)
                                ) {
                                    subTabs.dropLast(1).forEachIndexed { idx, title ->
                                        val isItemSelected = !isAllCoresSelected && activeSubTab == idx
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = title,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isItemSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isItemSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4)
                                                    )
                                                    if (isItemSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = Color(0xFFA3BE8C),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                selectedSubTab = idx
                                                lastSelectedConsoleSubTab = idx
                                                systemTabDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isAllCoresSelected) Color(0xFF88C0D0) else Color(0xFF282C37),
                                border = BorderStroke(
                                    1.dp,
                                    if (isAllCoresSelected) Color(0xFF88C0D0) else Color(0xFF4C566A)
                                ),
                                modifier = Modifier
                                    .height(38.dp)
                                    .clickable {
                                        selectedSubTab = if (isAllCoresSelected) consoleIdx else subTabs.lastIndex
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = subTabs.last(),
                                        color = if (isAllCoresSelected) Color(0xFF1E222A) else Color(0xFFECEFF4),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            subTabs.forEachIndexed { subIndex, subTitle ->
                                val isSubSelected = activeSubTab == subIndex
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSubSelected) Color(0xFF88C0D0) else Color(0xFF282C37),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSubSelected) Color(0xFF88C0D0) else Color(0xFF4C566A)
                                    ),
                                    modifier = Modifier.clickable { selectedSubTab = subIndex }
                                ) {
                                    Text(
                                        text = subTitle,
                                        color = if (isSubSelected) Color(0xFF1E222A) else Color(0xFFECEFF4),
                                        fontSize = 11.sp,
                                        fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // SCROLLABLE SUB-TAB CONTENT
                val isStickyPreviewSubTab = (selectedTab == 1 && activeSubTab == 1)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(if (selectedTab != 3 && selectedTab != 4 && !isStickyPreviewSubTab) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        // =========================================================
                        // TAB 0: RUTAS Y ALMACENAMIENTO
                        // =========================================================
                        0 -> {
                            when (activeSubTab) {
                                0 -> {
                                    // SUBTAB: CARPETAS SAF PRINCIPALES (DESPLEGABLE)
                                    val assignedSafCount = (if (state.selectedRomsRootPathUri != null) 1 else 0) +
                                        (if (state.selectedSecondaryRomsRootPathUri != null) 1 else 0)

                                    // CARD 1: CARPETA RAÍZ ÚNICA (EMULATIONSTATION / RETROBAT)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.FolderOpen,
                                                        contentDescription = null,
                                                        tint = Color(0xFF88C0D0),
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text(
                                                            "Carpeta Raíz de ROMs",
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFECEFF4),
                                                            fontSize = 14.sp
                                                        )
                                                        Text(
                                                            "Compatible con estructura de EmulationStation / RetroBat",
                                                            color = Color(0xFFD8DEE9),
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = { romsRootFolderPickerLauncher.launch(null) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(if (state.selectedRomsRootPathUri != null) "Cambiar" else "Elegir", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Surface(
                                                color = Color(0xFF1E222A),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(
                                                        "Ruta actual configurada:",
                                                        color = Color(0xFF81A1C1),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = state.selectedRomsRootPathUri?.toString() ?: "No configurada (usa el botón Elegir para configurar)",
                                                        color = if (state.selectedRomsRootPathUri != null) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // CARD 1B: RUTA ALTERNATIVA SECUNDARIA DE ROMS (OPCIONAL)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.FolderOpen,
                                                        contentDescription = null,
                                                        tint = Color(0xFFA3BE8C),
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text(
                                                            "Ruta Alternativa Secundaria de ROMs (Opcional)",
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFECEFF4),
                                                            fontSize = 14.sp
                                                        )
                                                        Text(
                                                            "Compatible con tarjeta SD u otra carpeta secundaria; los sistemas se combinan automáticamente",
                                                            color = Color(0xFFD8DEE9),
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (state.selectedSecondaryRomsRootPathUri != null) {
                                                        OutlinedButton(
                                                            onClick = onClearSecondaryRomsRootFolder,
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                                                            border = BorderStroke(1.dp, Color(0xFFBF616A)),
                                                            shape = RoundedCornerShape(6.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                            modifier = Modifier
                                                                .heightIn(min = 48.dp)
                                                                .testTag("btn_clear_secondary_roms_settings")
                                                        ) {
                                                            Text("Quitar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                    Button(
                                                        onClick = { secondaryRomsRootFolderPickerLauncher.launch(null) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                                        shape = RoundedCornerShape(6.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("btn_select_secondary_roms_settings")
                                                    ) {
                                                        Text(
                                                            if (state.selectedSecondaryRomsRootPathUri != null) "Cambiar" else "Elegir",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }

                                            Surface(
                                                color = Color(0xFF1E222A),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(
                                                        "Ruta secundaria configurada:",
                                                        color = Color(0xFF81A1C1),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = state.selectedSecondaryRomsRootPathUri?.let {
                                                            SystemPathResolver.formatUriForDisplay(it)
                                                        } ?: "Opcional: no configurada",
                                                        color = if (state.selectedSecondaryRomsRootPathUri != null) Color(0xFFA3BE8C) else Color(0xFF81A1C1),
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // CARD UNIFICADO: REFRESCAR BIBLIOTECA Y SINCRONIZAR GAMELIST.XML
                                    var isGeneratingGamelist by remember { mutableStateOf(false) }
                                    var gamelistStatusText by remember { mutableStateOf("") }
                                    var isGamelistFinished by remember { mutableStateOf(false) }
                                    var gamelistResultMessage by remember { mutableStateOf<String?>(null) }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.4f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.Refresh,
                                                        contentDescription = null,
                                                        tint = Color(0xFFA3BE8C),
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(
                                                            "Refrescar Biblioteca y Sincronizar gamelist.xml",
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFECEFF4),
                                                            fontSize = 14.sp
                                                        )
                                                        Text(
                                                            "Revisa cambios en tus carpetas (juegos añadidos o eliminados), actualiza la biblioteca al instante y crea o modifica el archivo gamelist.xml en cada sistema.",
                                                            color = Color(0xFFD8DEE9),
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                            }

                                            if (isGeneratingGamelist || state.isScanningLibrary || gamelistResultMessage != null) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color(0xFF1B2230))
                                                        .border(
                                                            1.dp,
                                                            if (isGamelistFinished) Color(0xFF4CAF50) else Color(0xFF00E5FF).copy(alpha = 0.5f),
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                        .padding(12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    GamelistLaserScanAnimation(
                                                        isFinished = isGamelistFinished,
                                                        isLandscape = isLandscape,
                                                        modifier = Modifier.padding(vertical = 4.dp)
                                                    )

                                                    Surface(
                                                        color = Color(0xFF141924),
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isGamelistFinished) Color(0xFF4CAF50).copy(alpha = 0.4f) else Color(0xFF00E5FF).copy(alpha = 0.3f)
                                                        ),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            if (!isGamelistFinished) {
                                                                CircularProgressIndicator(
                                                                    modifier = Modifier.size(16.dp),
                                                                    color = Color(0xFF00E5FF),
                                                                    strokeWidth = 2.dp
                                                                )
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                            } else {
                                                                Text("✓ ", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                            }
                                                            Text(
                                                                text = if (isGamelistFinished) {
                                                                    gamelistResultMessage ?: "¡Proceso finalizado con éxito!"
                                                                } else {
                                                                    gamelistStatusText.ifBlank { state.scanningStatusMessage ?: "Escaneando biblioteca..." }
                                                                },
                                                                color = if (isGamelistFinished) Color(0xFFA3BE8C) else Color(0xFF80D8FF),
                                                                fontSize = 11.sp,
                                                                fontFamily = FontFamily.Monospace,
                                                                lineHeight = 14.sp
                                                            )
                                                        }
                                                    }

                                                    if (isGamelistFinished) {
                                                        Button(
                                                            onClick = {
                                                                gamelistResultMessage = null
                                                                isGamelistFinished = false
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C566A)),
                                                            shape = RoundedCornerShape(6.dp),
                                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                                        ) {
                                                            Text("Aceptar", fontSize = 11.sp, color = Color.White)
                                                        }
                                                    }
                                                }
                                            } else {
                                                var showRefreshSelectorDialog by remember { mutableStateOf(false) }

                                                val startLibraryRefresh: (Set<String>?) -> Unit = { selectedIds ->
                                                    showRefreshSelectorDialog = false
                                                    isGeneratingGamelist = true
                                                    isGamelistFinished = false
                                                    gamelistStatusText = if (selectedIds == null) {
                                                        "Revisando cambios en todos los sistemas y sincronizando gamelist.xml..."
                                                    } else {
                                                        "Revisando ${selectedIds.size} sistema(s) seleccionado(s) y sincronizando gamelist.xml..."
                                                    }
                                                    gamelistResultMessage = null
                                                    onGenerateGamelist(
                                                        selectedIds,
                                                        { progressText ->
                                                            gamelistStatusText = progressText
                                                        },
                                                        { resultMessage ->
                                                            isGeneratingGamelist = false
                                                            isGamelistFinished = true
                                                            gamelistResultMessage = resultMessage
                                                        }
                                                    )
                                                }

                                                if (showRefreshSelectorDialog) {
                                                    LibraryRefreshSystemSelectorDialog(
                                                        state = state,
                                                        onDismiss = { showRefreshSelectorDialog = false },
                                                        onConfirmRefreshAll = { startLibraryRefresh(null) },
                                                        onConfirmRefreshSelected = { ids -> startLibraryRefresh(ids) }
                                                    )
                                                }

                                                Button(
                                                    onClick = { showRefreshSelectorDialog = true },
                                                    enabled = !isGeneratingGamelist && !state.isScanningLibrary,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFA3BE8C),
                                                        disabledContainerColor = Color(0xFF4C566A)
                                                    ),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("btn_open_refresh_library_selector"),
                                                    contentPadding = PaddingValues(vertical = 10.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Refresh,
                                                        contentDescription = null,
                                                        tint = Color(0xFF1E222A),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        "Refrescar Biblioteca y Actualizar gamelist.xml",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF1E222A)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // CARD 2: ESTADO DE SISTEMAS Y CARPETAS PERSONALIZABLES POR SISTEMA (MEMORIA INTERNA / TARJETA SD)
                                    var systemPathSearchQuery by rememberSaveable { mutableStateOf("") }
                                    var systemPathFilterMode by rememberSaveable { mutableStateOf("ALL") } // "ALL", "CUSTOM", "WITH_GAMES"

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Sistemas y Ubicación de Carpetas (Interna / SD)",
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFECEFF4),
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        "Por defecto usa la carpeta Principal ('RutaRaíz/sistema'). Puedes personalizar cada consola para leer desde memoria interna o tarjeta SD.",
                                                        color = Color(0xFF88C0D0),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }

                                            OutlinedTextField(
                                                value = systemPathSearchQuery,
                                                onValueChange = { systemPathSearchQuery = it },
                                                placeholder = {
                                                    Text(
                                                        "Buscar consola, carpeta o formato (ej. msu, .bin, .cue...)",
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF81A1C1),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                singleLine = true,
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = Color(0xFFECEFF4)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("input_search_system_paths"),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = Color(0xFFECEFF4),
                                                    unfocusedTextColor = Color(0xFFECEFF4),
                                                    focusedBorderColor = Color(0xFF88C0D0),
                                                    unfocusedBorderColor = Color(0xFF4C566A)
                                                )
                                            )

                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilterChip(
                                                    selected = systemPathFilterMode == "ALL",
                                                    onClick = { systemPathFilterMode = "ALL" },
                                                    label = { Text("Todas", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .testTag("chip_filter_all"),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = Color(0xFF5E81AC),
                                                        selectedLabelColor = Color.White,
                                                        containerColor = Color(0xFF3B4252),
                                                        labelColor = Color(0xFFD8DEE9)
                                                    )
                                                )
                                                FilterChip(
                                                    selected = systemPathFilterMode == "CUSTOM",
                                                    onClick = { systemPathFilterMode = "CUSTOM" },
                                                    label = { Text("Personalizadas (${state.customSystemFolderUris.size})", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .testTag("chip_filter_custom"),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = Color(0xFFA3BE8C),
                                                        selectedLabelColor = Color(0xFF1E222A),
                                                        containerColor = Color(0xFF3B4252),
                                                        labelColor = Color(0xFFD8DEE9)
                                                    )
                                                )
                                                FilterChip(
                                                    selected = systemPathFilterMode == "WITH_GAMES",
                                                    onClick = { systemPathFilterMode = "WITH_GAMES" },
                                                    label = { Text("Con juegos", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .testTag("chip_filter_with_games"),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = Color(0xFF88C0D0),
                                                        selectedLabelColor = Color(0xFF1E222A),
                                                        containerColor = Color(0xFF3B4252),
                                                        labelColor = Color(0xFFD8DEE9)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            val systemsList = RetroSystemRegistry.systems.sortedBy { it.displayName.lowercase() }
                                            systemsList.forEach { sys ->
                                                val normSysId = SystemPathResolver.normalizeSystemId(sys.id)
                                                val customUriStr = state.customSystemFolderUris[normSysId] ?: state.customSystemFolderUris[sys.id]
                                                val isCustom = !customUriStr.isNullOrBlank() || SystemPathResolver.hasExplicitCustomFolder(sys.id)
                                                val exists = SystemPathResolver.hasSystemDirectory(context, sys.id)
                                                val actualDirName = SystemPathResolver.getRomDirectory(context, sys.id, false)?.name
                                                    ?: if (sys.id == "n3ds") "3ds" else normSysId
                                                val resolvedFolder = if (isCustom && !customUriStr.isNullOrBlank()) {
                                                    SystemPathResolver.formatUriForDisplay(Uri.parse(customUriStr))
                                                } else {
                                                    "RutaRaíz/$actualDirName"
                                                }

                                                val romsCount = when (sys.id.lowercase()) {
                                                    "nes" -> state.nesRomList.size
                                                    "gb" -> state.gbRomList.size
                                                    "gbc" -> state.gbcRomList.size
                                                    "gba" -> state.gbaRomList.size
                                                    "snes" -> state.snesRomList.size
                                                    "snes_msu1" -> state.snesMsu1RomList.size
                                                    "satellaview" -> state.satellaviewRomList.size
                                                    "sufami" -> state.sufamiRomList.size
                                                    "megadrive_msu", "md_msu", "msumd" -> state.megadriveMsuRomList.size
                                                    "sg1000" -> state.segaSg1000RomList.size
                                                    "sms" -> state.segaMasterSystemRomList.size
                                                    "gamegear" -> state.segaGameGearRomList.size
                                                    "genesis", "megadrive" -> state.segaGenesisRomList.size
                                                    "sega32x" -> state.sega32xRomList.size
                                                    "pce" -> state.pceRomList.size
                                                    "pcenginecd", "pcecd", "pce-cd" -> state.pceCdRomList.size
                                                    "supergrafx" -> state.sgxRomList.size
                                                    "ngp" -> state.ngpRomList.size
                                                    "ngpc" -> state.ngpcRomList.size
                                                    "wonderswan" -> state.wsRomList.size
                                                    "wonderswancolor" -> state.wscRomList.size
                                                    "atari2600" -> state.atari2600RomList.size
                                                    "atari5200" -> state.atari5200RomList.size
                                                    "atari7800" -> state.atari7800RomList.size
                                                    "lynx", "atarilynx" -> state.atariLynxRomList.size
                                                    "cps1" -> state.cps1RomList.size
                                                    "cps2" -> state.cps2RomList.size
                                                    "cps3" -> state.cps3RomList.size
                                                    "segacd", "megacd" -> state.segacdRomList.size
                                                    "n64" -> state.n64RomList.size
                                                    "psx", "ps1" -> state.psxRomList.size
                                                    "saturn" -> state.saturnRomList.size
                                                    "dreamcast", "dc" -> state.dreamcastRomList.size
                                                    "nds" -> state.ndsRomList.size
                                                    "n3ds", "3ds" -> state.n3dsRomList.size
                                                    "psp", "playstationportable" -> state.pspRomList.size
                                                    "neogeo" -> state.neoGeoRomList.size
                                                    "neogeocd", "neocd" -> state.neoGeoCdRomList.size
                                                    "naomi" -> state.naomiRomList.size
                                                    "naomi2" -> state.naomi2RomList.size
                                                    "atomiswave" -> state.atomiswaveRomList.size
                                                    "gc", "gamecube" -> state.gcRomList.size
                                                    "gchd", "gamecubehd" -> state.gchdRomList.size
                                                    "triforce", "segatriforce" -> state.triforceRomList.size
                                                    "wii" -> state.wiiRomList.size
                                                    else -> 0
                                                }

                                                val formattedExtensions = remember(sys.id, sys.extensions) {
                                                    sys.extensions.joinToString("  ") { it.uppercase() }
                                                }
                                                val q = systemPathSearchQuery.trim().lowercase()
                                                val matchesSearch = q.isEmpty() ||
                                                    sys.displayName.lowercase().contains(q) ||
                                                    sys.id.lowercase().contains(q) ||
                                                    resolvedFolder.lowercase().contains(q) ||
                                                    sys.extensions.any { it.lowercase().contains(q) }
                                                val matchesFilter = when (systemPathFilterMode) {
                                                    "CUSTOM" -> isCustom
                                                    "WITH_GAMES" -> romsCount > 0
                                                    else -> true
                                                }

                                                if (matchesSearch && matchesFilter) {
                                                    if (isLandscape) {
                                                        // DISEÑO EN HORIZONTAL (LANDSCAPE)
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(vertical = 4.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                                                    Text(sys.emoji, modifier = Modifier.size(18.dp))
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Column {
                                                                        Row(
                                                                            verticalAlignment = Alignment.CenterVertically,
                                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                        ) {
                                                                            Text(
                                                                                sys.displayName,
                                                                                fontWeight = FontWeight.Bold,
                                                                                color = Color(0xFFECEFF4),
                                                                                fontSize = 12.sp,
                                                                                maxLines = 1,
                                                                                overflow = TextOverflow.Ellipsis,
                                                                                modifier = Modifier.weight(1f, fill = false)
                                                                            )
                                                                            Surface(
                                                                                shape = RoundedCornerShape(4.dp),
                                                                                color = if (isCustom) Color(0xFFA3BE8C).copy(alpha = 0.22f) else Color(0xFF81A1C1).copy(alpha = 0.22f)
                                                                            ) {
                                                                                Text(
                                                                                    text = if (isCustom) "Personalizada" else "Principal",
                                                                                    color = if (isCustom) Color(0xFFA3BE8C) else Color(0xFF81A1C1),
                                                                                    fontSize = 9.sp,
                                                                                    fontWeight = FontWeight.Bold,
                                                                                    maxLines = 1,
                                                                                    softWrap = false,
                                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                                )
                                                                            }
                                                                        }
                                                                        Text(
                                                                            text = resolvedFolder,
                                                                            color = if (isCustom) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                                                            fontSize = 10.sp,
                                                                            fontFamily = FontFamily.Monospace,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                        Text(
                                                                            text = "Formatos: $formattedExtensions",
                                                                            color = Color(0xFFEBCB8B).copy(alpha = 0.9f),
                                                                            fontSize = 9.5.sp,
                                                                            fontFamily = FontFamily.Monospace,
                                                                            maxLines = 2,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                    }
                                                                }

                                                                Spacer(modifier = Modifier.width(8.dp))

                                                                Surface(
                                                                    shape = RoundedCornerShape(4.dp),
                                                                    color = if (exists || romsCount > 0) Color(0xFF81A1C1).copy(alpha = 0.2f) else Color(0xFFEBCB8B).copy(alpha = 0.2f)
                                                                ) {
                                                                    Text(
                                                                        text = if (exists || romsCount > 0) "✓ Activo ($romsCount juegos)" else "✖ Ausente",
                                                                        color = if (exists || romsCount > 0) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }

                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.End,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                if (isCustom) {
                                                                    OutlinedButton(
                                                                        onClick = { onResetSystemFolderToDefault(sys.id) },
                                                                        shape = RoundedCornerShape(6.dp),
                                                                        border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.7f)),
                                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                                        modifier = Modifier
                                                                            .height(30.dp)
                                                                            .testTag("btn_reset_custom_folder_${sys.id}")
                                                                    ) {
                                                                        Icon(
                                                                            Icons.Default.Restore,
                                                                            contentDescription = "Restablecer ruta principal para ${sys.displayName}",
                                                                            tint = Color(0xFFBF616A),
                                                                            modifier = Modifier.size(13.dp)
                                                                        )
                                                                        Spacer(modifier = Modifier.width(4.dp))
                                                                        Text(
                                                                            "Restablecer",
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = Color(0xFFBF616A),
                                                                            maxLines = 1,
                                                                            softWrap = false
                                                                        )
                                                                    }
                                                                    Spacer(modifier = Modifier.width(8.dp))
                                                                }

                                                                Button(
                                                                    onClick = {
                                                                        pendingCustomFolderSystemId = sys.id
                                                                        customSystemFolderPickerLauncher.launch(null)
                                                                    },
                                                                    colors = ButtonDefaults.buttonColors(
                                                                        containerColor = if (isCustom) Color(0xFFA3BE8C) else Color(0xFF5E81AC)
                                                                    ),
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                                    modifier = Modifier
                                                                        .height(30.dp)
                                                                        .testTag("btn_pick_custom_folder_${sys.id}")
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.FolderOpen,
                                                                        contentDescription = "Elegir carpeta para ${sys.displayName}",
                                                                        tint = if (isCustom) Color(0xFF1E222A) else Color.White,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(4.dp))
                                                                    Text(
                                                                        text = if (isCustom) "Cambiar" else "Personalizar",
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = if (isCustom) Color(0xFF1E222A) else Color.White,
                                                                        maxLines = 1,
                                                                        softWrap = false
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        // DISEÑO EN VERTICAL (PORTRAIT) OPTIMIZADO EN LÍNEAS LIMPIAS
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(vertical = 5.dp),
                                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            // Línea 1: Icono + Nombre del sistema (1 línea limpia) | Estado Activo/Ausente
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(sys.emoji, fontSize = 13.sp)
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Text(
                                                                        text = sys.displayName,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = Color(0xFFECEFF4),
                                                                        fontSize = 12.sp,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                }

                                                                Spacer(modifier = Modifier.width(6.dp))

                                                                Surface(
                                                                    shape = RoundedCornerShape(4.dp),
                                                                    color = if (exists || romsCount > 0) Color(0xFF81A1C1).copy(alpha = 0.2f) else Color(0xFFEBCB8B).copy(alpha = 0.2f)
                                                                ) {
                                                                    Text(
                                                                        text = if (exists || romsCount > 0) "✓ Activo ($romsCount juegos)" else "✖ Ausente",
                                                                        color = if (exists || romsCount > 0) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                                        fontSize = 9.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }

                                                            // Línea 2: Etiqueta (Principal / Personalizada) + Ruta en 1 línea | Botones compactos a la derecha
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(start = 20.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                ) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = if (isCustom) Color(0xFFA3BE8C).copy(alpha = 0.22f) else Color(0xFF81A1C1).copy(alpha = 0.22f)
                                                                    ) {
                                                                        Text(
                                                                            text = if (isCustom) "Personalizada" else "Principal",
                                                                            color = if (isCustom) Color(0xFFA3BE8C) else Color(0xFF81A1C1),
                                                                            fontSize = 9.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                        )
                                                                    }

                                                                    Text(
                                                                        text = resolvedFolder,
                                                                        color = if (isCustom) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                                                        fontSize = 10.sp,
                                                                        fontFamily = FontFamily.Monospace,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                }

                                                                Spacer(modifier = Modifier.width(6.dp))

                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    if (isCustom) {
                                                                        OutlinedButton(
                                                                            onClick = { onResetSystemFolderToDefault(sys.id) },
                                                                            shape = RoundedCornerShape(6.dp),
                                                                            border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.7f)),
                                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                                            modifier = Modifier
                                                                                .height(27.dp)
                                                                                .testTag("btn_reset_custom_folder_${sys.id}")
                                                                        ) {
                                                                            Icon(
                                                                                Icons.Default.Restore,
                                                                                contentDescription = "Restablecer ruta principal para ${sys.displayName}",
                                                                                tint = Color(0xFFBF616A),
                                                                                modifier = Modifier.size(13.dp)
                                                                            )
                                                                        }
                                                                    }

                                                                    Button(
                                                                        onClick = {
                                                                            pendingCustomFolderSystemId = sys.id
                                                                            customSystemFolderPickerLauncher.launch(null)
                                                                        },
                                                                        colors = ButtonDefaults.buttonColors(
                                                                            containerColor = if (isCustom) Color(0xFFA3BE8C) else Color(0xFF5E81AC)
                                                                        ),
                                                                        shape = RoundedCornerShape(6.dp),
                                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                                        modifier = Modifier
                                                                            .height(27.dp)
                                                                            .testTag("btn_pick_custom_folder_${sys.id}")
                                                                    ) {
                                                                        Icon(
                                                                            Icons.Default.FolderOpen,
                                                                            contentDescription = "Elegir carpeta para ${sys.displayName}",
                                                                            tint = if (isCustom) Color(0xFF1E222A) else Color.White,
                                                                            modifier = Modifier.size(12.dp)
                                                                        )
                                                                        Spacer(modifier = Modifier.width(4.dp))
                                                                        Text(
                                                                            text = if (isCustom) "Cambiar" else "Personalizar",
                                                                            fontSize = 9.5.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = if (isCustom) Color(0xFF1E222A) else Color.White,
                                                                            maxLines = 1,
                                                                            softWrap = false
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            // Línea 3: Extensiones compatibles del sistema
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(start = 20.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                            ) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(4.dp),
                                                                    color = Color(0xFF4C566A).copy(alpha = 0.45f)
                                                                ) {
                                                                    Text(
                                                                        text = "EXT",
                                                                        color = Color(0xFFEBCB8B),
                                                                        fontSize = 8.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                                    )
                                                                }
                                                                Text(
                                                                    text = formattedExtensions,
                                                                    color = Color(0xFFEBCB8B).copy(alpha = 0.92f),
                                                                    fontSize = 9.5.sp,
                                                                    fontFamily = FontFamily.Monospace,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    HorizontalDivider(color = Color(0xFF3B4252).copy(alpha = 0.5f), thickness = 0.5.dp)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            // Cores Libretro (.so)
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Extension, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Cores Libretro (.so)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text(
                                                            if (state.selectedCoresFolderUri != null) "✓ Asignada" else "Interno / Descargas",
                                                            color = if (state.selectedCoresFolderUri != null) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = { coresFolderPickerLauncher.launch(null) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text("Elegir", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                }
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252).copy(alpha = 0.5f), thickness = 0.5.dp)

                                            // Carpeta Bezels (The Bezel Project)
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color(0xFFA3BE8C), modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Carpeta Bezels (The Bezel Project)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text(
                                                            if (state.bezelsFolderUri != null) "✓ Asignada" else "Opcional (busca en carpeta ROMs)",
                                                            color = if (state.bezelsFolderUri != null) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    if (state.bezelsFolderUri != null) {
                                                        IconButton(
                                                            onClick = { onClearBezelsFolder() },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Delete, contentDescription = "Limpiar", tint = Color(0xFFBF616A), modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    Button(
                                                        onClick = { bezelsFolderPickerLauncher.launch(null) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                                                        shape = RoundedCornerShape(6.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(if (state.bezelsFolderUri != null) "Cambiar" else "Elegir", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E3440))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Palette, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text("Limpieza de nombres en biblioteca", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                                                    Text(
                                                        "Ocultar etiquetas de regiones, extensión y símbolos [ ! ], (USA), etc.",
                                                        color = Color(0xFFD8DEE9),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = cleanRomTitles,
                                                onCheckedChange = { onToggleCleanRomTitles(it) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color(0xFF1E222A),
                                                    checkedTrackColor = Color(0xFFA3BE8C),
                                                    uncheckedThumbColor = Color(0xFFD8DEE9),
                                                    uncheckedTrackColor = Color(0xFF4C566A)
                                                )
                                            )
                                        }
                                    }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.5f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(20.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Ordenación de Biblioteca y Pestañas", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            // 1. Orden de Juegos por Nombre
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Orden de Juegos (por Nombre)", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 11.sp)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    FilterChip(
                                                        selected = state.librarySortAscending,
                                                        onClick = { onSetLibrarySortAscending(true) },
                                                        label = { Text("Ascendente (A - Z)", fontSize = 11.sp) },
                                                        leadingIcon = { Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = Color(0xFF5E81AC),
                                                            selectedLabelColor = Color.White,
                                                            containerColor = Color(0xFF3B4252),
                                                            labelColor = Color(0xFFD8DEE9)
                                                        )
                                                    )
                                                    FilterChip(
                                                        selected = !state.librarySortAscending,
                                                        onClick = { onSetLibrarySortAscending(false) },
                                                        label = { Text("Descendente (Z - A)", fontSize = 11.sp) },
                                                        leadingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = Color(0xFF5E81AC),
                                                            selectedLabelColor = Color.White,
                                                            containerColor = Color(0xFF3B4252),
                                                            labelColor = Color(0xFFD8DEE9)
                                                        )
                                                    )
                                                }
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            // 2. Activar / Desactivar Pestaña Recientes
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clickable { onSetShowRecentsTab(!state.showRecentsTab) },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Pestaña Recientes", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Activar o desactivar recientes. Cuando está activa, se sitúa siempre la primera en la lista.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = state.showRecentsTab,
                                                    onCheckedChange = { onSetShowRecentsTab(it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color(0xFF1E222A),
                                                        checkedTrackColor = Color(0xFFA3BE8C),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF4C566A)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            // 2b. Añadir lanzamientos de frontends externos a Recientes
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clickable { onSetAddExternalLaunchesToRecents(!state.addExternalLaunchesToRecents) },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Añadir lanzamientos externos a Recientes", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Guarda juegos lanzados desde ES-DE u otros lanzadores en la lista de Recientes.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = state.addExternalLaunchesToRecents,
                                                    onCheckedChange = { onSetAddExternalLaunchesToRecents(it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color(0xFF1E222A),
                                                        checkedTrackColor = Color(0xFFA3BE8C),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF4C566A)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            // 2c. Borrar lista de Recientes
                                            var showClearRecentsDialog by remember { mutableStateOf(false) }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Borrar lista de Recientes", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Elimina el historial de juegos jugados recientemente (${state.recentRomsList.size} juegos).", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Button(
                                                    onClick = { showClearRecentsDialog = true },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Borrar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                }
                                            }

                                            if (showClearRecentsDialog) {
                                                AlertDialog(
                                                    onDismissRequest = { showClearRecentsDialog = false },
                                                    title = { Text("¿Borrar historial de Recientes?", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4)) },
                                                    text = { Text("¿Estás seguro de que deseas vaciar la lista de juegos recientes? Esta acción no eliminará archivos de juegos ni partidas guardadas.", color = Color(0xFFD8DEE9)) },
                                                    confirmButton = {
                                                        Button(
                                                            onClick = {
                                                                showClearRecentsDialog = false
                                                                onClearRecentRoms()
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                                                        ) {
                                                            Text("Sí, borrar", color = Color.White, fontWeight = FontWeight.Bold)
                                                        }
                                                    },
                                                    dismissButton = {
                                                        OutlinedButton(onClick = { showClearRecentsDialog = false }) {
                                                            Text("Cancelar", color = Color(0xFFD8DEE9))
                                                        }
                                                    },
                                                    containerColor = Color(0xFF2E3440)
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            // 3. Orden de Pestañas de Sistemas / Consolas
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Orden de Pestañas de Sistemas", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 11.sp)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    FilterChip(
                                                        selected = state.librarySystemSortMode != "RELEASE_YEAR",
                                                        onClick = { onSetLibrarySystemSortMode("DEFAULT") },
                                                        label = { Text("Orden Estándar", fontSize = 11.sp) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = Color(0xFF5E81AC),
                                                            selectedLabelColor = Color.White,
                                                            containerColor = Color(0xFF3B4252),
                                                            labelColor = Color(0xFFD8DEE9)
                                                        )
                                                    )
                                                    FilterChip(
                                                        selected = state.librarySystemSortMode == "RELEASE_YEAR",
                                                        onClick = { onSetLibrarySystemSortMode("RELEASE_YEAR") },
                                                        label = { Text("Por Año de Lanzamiento", fontSize = 11.sp) },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = Color(0xFF5E81AC),
                                                            selectedLabelColor = Color.White,
                                                            containerColor = Color(0xFF3B4252),
                                                            labelColor = Color(0xFFD8DEE9)
                                                        )
                                                    )
                                                }
                                                Text(
                                                    text = if (state.librarySystemSortMode == "RELEASE_YEAR")
                                                        "Cronológico (45 sistemas): Atari 2600 (1977) ➔ NES (1983) ➔ ... ➔ Wii (2006) ➔ Nintendo 3DS (2011)"
                                                    else "Orden estándar por fabricante y familia (45 sistemas soportados)",
                                                    fontSize = 9.5.sp,
                                                    color = Color(0xFFA3BE8C)
                                                )
                                            }
                                        }
                                    }

                                }

                                1 -> {
                                    CloudSaveSyncSection(context = context, state = state)
                                    StorageCleanupSection(context = context, state = state)

                                    SavesLocationSettingsSection(
                                        state = state,
                                        onSelectCustomSavesFolder = onSelectCustomSavesFolder,
                                        globalSavesFolderPickerLauncher = globalSavesFolderPickerLauncher,
                                        nesSavesFolderPickerLauncher = nesSavesFolderPickerLauncher,
                                        gbaSavesFolderPickerLauncher = gbaSavesFolderPickerLauncher,
                                        gbSavesFolderPickerLauncher = gbSavesFolderPickerLauncher,
                                        gbcSavesFolderPickerLauncher = gbcSavesFolderPickerLauncher,
                                        snesSavesFolderPickerLauncher = snesSavesFolderPickerLauncher,
                                        snesMsu1SavesFolderPickerLauncher = snesMsu1SavesFolderPickerLauncher,
                                        satellaviewSavesFolderPickerLauncher = satellaviewSavesFolderPickerLauncher,
                                        sufamiSavesFolderPickerLauncher = sufamiSavesFolderPickerLauncher,
                                        megadriveMsuSavesFolderPickerLauncher = megadriveMsuSavesFolderPickerLauncher,
                                        genesisSavesFolderPickerLauncher = genesisSavesFolderPickerLauncher,
                                        sg1000SavesFolderPickerLauncher = sg1000SavesFolderPickerLauncher,
                                        smsSavesFolderPickerLauncher = smsSavesFolderPickerLauncher,
                                        ggSavesFolderPickerLauncher = ggSavesFolderPickerLauncher,
                                        sega32xSavesFolderPickerLauncher = sega32xSavesFolderPickerLauncher,
                                        pceSavesFolderPickerLauncher = pceSavesFolderPickerLauncher,
                                        pceCdSavesFolderPickerLauncher = pceCdSavesFolderPickerLauncher,
                                        sgxSavesFolderPickerLauncher = sgxSavesFolderPickerLauncher,
                                        ngpSavesFolderPickerLauncher = ngpSavesFolderPickerLauncher,
                                        ngpcSavesFolderPickerLauncher = ngpcSavesFolderPickerLauncher,
                                        wsSavesFolderPickerLauncher = wsSavesFolderPickerLauncher,
                                        wscSavesFolderPickerLauncher = wscSavesFolderPickerLauncher,
                                        atari2600SavesFolderPickerLauncher = atari2600SavesFolderPickerLauncher,
                                        atari5200SavesFolderPickerLauncher = atari5200SavesFolderPickerLauncher,
                                        atari7800SavesFolderPickerLauncher = atari7800SavesFolderPickerLauncher,
                                        atariLynxSavesFolderPickerLauncher = atariLynxSavesFolderPickerLauncher,
                                        cps1SavesFolderPickerLauncher = cps1SavesFolderPickerLauncher,
                                        cps2SavesFolderPickerLauncher = cps2SavesFolderPickerLauncher,
                                        cps3SavesFolderPickerLauncher = cps3SavesFolderPickerLauncher,
                                        n64SavesFolderPickerLauncher = n64SavesFolderPickerLauncher,
                                        psxSavesFolderPickerLauncher = psxSavesFolderPickerLauncher,
                                        saturnSavesFolderPickerLauncher = saturnSavesFolderPickerLauncher,
                                        dreamcastSavesFolderPickerLauncher = dreamcastSavesFolderPickerLauncher,
                                        segacdSavesFolderPickerLauncher = segacdSavesFolderPickerLauncher,
                                        ndsSavesFolderPickerLauncher = ndsSavesFolderPickerLauncher,
                                        n3dsSavesFolderPickerLauncher = n3dsSavesFolderPickerLauncher,
                                        pspSavesFolderPickerLauncher = pspSavesFolderPickerLauncher,
                                        neoGeoSavesFolderPickerLauncher = neoGeoSavesFolderPickerLauncher,
                                        neoGeoCdSavesFolderPickerLauncher = neoGeoCdSavesFolderPickerLauncher,
                                        naomiSavesFolderPickerLauncher = naomiSavesFolderPickerLauncher,
                                        naomi2SavesFolderPickerLauncher = naomi2SavesFolderPickerLauncher,
                                        atomiswaveSavesFolderPickerLauncher = atomiswaveSavesFolderPickerLauncher,
                                        gcSavesFolderPickerLauncher = gcSavesFolderPickerLauncher,
                                        gchdSavesFolderPickerLauncher = gchdSavesFolderPickerLauncher,
                                        triforceSavesFolderPickerLauncher = triforceSavesFolderPickerLauncher,
                                        wiiSavesFolderPickerLauncher = wiiSavesFolderPickerLauncher
                                    )
                                }

                                2 -> {
                                    BiosManagementSubTab(
                                        state = state,
                                        onSetSkipBiosForSystem = onSetSkipBiosForSystem,
                                        onSelectActiveBios = onSelectActiveBios,
                                        onRefreshBiosStatus = onRefreshBiosStatus,
                                        onImportBiosFiles = onImportBiosFiles,
                                        onSelectBiosFolder = onSelectBiosFolder,
                                        onSetBiosLanguage = onSetBiosLanguage,
                                        onSetN3dsLanguage = onSetN3dsLanguage,
                                        onSetPspLanguage = onSetPspLanguage
                                    )
                                }

                                3 -> {
                                    UserConfigSubTab(
                                        state = state,
                                        userConfigFolderPickerLauncher = userConfigFolderPickerLauncher,
                                        onSelectUserConfigFolder = onSelectUserConfigFolder,
                                        onExportUserConfigFavorites = onExportUserConfigFavorites,
                                        onImportUserConfigFavorites = onImportUserConfigFavorites,
                                        onExportUserConfigKeyMappings = onExportUserConfigKeyMappings,
                                        onImportUserConfigKeyMappings = onImportUserConfigKeyMappings,
                                        onExportUserConfigControlsLayout = onExportUserConfigControlsLayout,
                                        onImportUserConfigControlsLayout = onImportUserConfigControlsLayout,
                                        onExportUserConfigRetroAchievements = onExportUserConfigRetroAchievements,
                                        onImportUserConfigRetroAchievements = onImportUserConfigRetroAchievements,
                                        onExportAllUserConfig = onExportAllUserConfig,
                                        onImportAllUserConfig = onImportAllUserConfig,
                                        getUserConfigStatus = getUserConfigStatus,
                                        onCreateUserConfigShareIntent = onCreateUserConfigShareIntent
                                    )
                                }

                                4 -> {
                                    // SUBTAB 4: FRONTENDS Y CONFIGURACIÓN XML SEPARADA POR SISTEMA
                                    val pkgName = EsDeXmlManager.APP_PACKAGE_ID
                                    val xmlSystems = EsDeXmlManager.allSystemConfigs

                                    var selectedSystemIdx by remember { mutableIntStateOf(0) }
                                    var systemDropdownExpanded by remember { mutableStateOf(false) }
                                    var showEsSystemsXmlText by remember { mutableStateOf(false) }
                                    var showFindRulesXmlText by remember { mutableStateOf(false) }
                                    var showDaijishoJsonText by remember { mutableStateOf(false) }
                                    var showPegasusMetaText by remember { mutableStateOf(false) }

                                    val esFindRulesXml = EsDeXmlManager.buildDefaultFindRulesXml()
                                    val sys = xmlSystems[selectedSystemIdx.coerceIn(0, xmlSystems.lastIndex)]
                                    val sysEsCommandLine = EsDeXmlManager.buildCommandLineForSystem(sys)
                                    val sysEsXml = EsDeXmlManager.buildSystemXmlSnippet(sys)

                                    val sysDaijishoJson = """
{
  "name": "${sys.title} - RetroEMU",
  "uniqueID": "${sys.id}_retroemu",
  "playerList": [
    {
      "name": "RetroEMU",
      "amStart": "-n $pkgName/com.example.MainActivity -a android.intent.action.VIEW -d {file.uri} -e systemTag ${sys.systemTag} -e injected_source Daijisho --activity-clear-task --activity-clear-top"
    }
  ]
}
""".trimIndent()

                                    val sysPegasusMeta = """
collection: ${sys.title}
shortname: ${sys.id}
extensions: ${sys.ext.replace(".", "").replace(" ", ", ")}
launch: am start -n $pkgName/com.example.MainActivity -a android.intent.action.VIEW -d "{file.uri}" -e systemTag ${sys.systemTag} -e injected_source Pegasus --activity-clear-task --activity-clear-top
""".trimIndent()

                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        // Barra superior: Desplegable de sistema a la izquierda + Inyectar Reglas Globales al lado
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "🎯 Selector de Sistema y Reglas Globales ES-DE",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF88C0D0)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // Desplegable de sistemas
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        OutlinedButton(
                                                            onClick = { systemDropdownExpanded = true },
                                                            shape = RoundedCornerShape(8.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(
                                                                containerColor = Color(0xFF1E222A),
                                                                contentColor = Color(0xFFECEFF4)
                                                            ),
                                                            border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(38.dp)
                                                        ) {
                                                            Text(
                                                                text = "${sys.icon} ${sys.title}",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Default.ArrowDropDown,
                                                                contentDescription = "Seleccionar sistema",
                                                                tint = Color(0xFF88C0D0),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }

                                                        DropdownMenu(
                                                            expanded = systemDropdownExpanded,
                                                            onDismissRequest = { systemDropdownExpanded = false },
                                                            modifier = Modifier
                                                                .background(Color(0xFF1E222A))
                                                                .heightIn(max = 340.dp)
                                                        ) {
                                                            xmlSystems.forEachIndexed { idx, item ->
                                                                val isSelected = idx == selectedSystemIdx
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Row(
                                                                            verticalAlignment = Alignment.CenterVertically,
                                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                        ) {
                                                                            Text(
                                                                                text = "${item.icon} ${item.title}",
                                                                                fontSize = 12.sp,
                                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                                color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4)
                                                                            )
                                                                            if (isSelected) {
                                                                                Icon(
                                                                                    imageVector = Icons.Default.Check,
                                                                                    contentDescription = null,
                                                                                    tint = Color(0xFFA3BE8C),
                                                                                    modifier = Modifier.size(14.dp)
                                                                                )
                                                                            }
                                                                        }
                                                                    },
                                                                    onClick = {
                                                                        selectedSystemIdx = idx
                                                                        systemDropdownExpanded = false
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Al lado: Botón directo para inyectar las Reglas Globales (es_find_rules.xml)
                                                    Button(
                                                        onClick = {
                                                            pendingRulesXmlToInject = esFindRulesXml
                                                            injectRulesXmlLauncher.launch(arrayOf("*/*"))
                                                        },
                                                        shape = RoundedCornerShape(8.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier.height(38.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Bolt,
                                                            contentDescription = null,
                                                            tint = Color(0xFF1E222A),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "Inyectar Reglas",
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF1E222A)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Tarjeta del Sistema Seleccionado (es_systems.xml, Daijisho, Pegasus)
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    text = "📄 Configuración XML y Frontend: ${sys.icon} ${sys.title}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = Color(0xFF88C0D0)
                                                )

                                                // 1. ES-DE XML (es_systems.xml) — Botones de Inyectar ANTES que Copiar XML + Botón para mostrar/ocultar XML
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = "EmulationStation (es_systems.xml):",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFFEBCB8B)
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                                    ) {
                                                        Button(
                                                            onClick = {
                                                                pendingSystemXmlToInject = Pair(sys.id, sysEsXml)
                                                                injectSystemXmlLauncher.launch(arrayOf("*/*"))
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF1E222A), modifier = Modifier.size(11.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Inyectar", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E222A))
                                                        }

                                                        Button(
                                                            onClick = {
                                                                injectAllSystemsXmlLauncher.launch(arrayOf("*/*"))
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBCB8B)),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF1E222A), modifier = Modifier.size(11.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Inyectar TODOS (${xmlSystems.size})", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E222A))
                                                        }

                                                        OutlinedButton(
                                                            onClick = {
                                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("es_command_${sys.id}.xml", sysEsCommandLine))
                                                                Toast.makeText(context, "Línea <command> copiada", Toast.LENGTH_SHORT).show()
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA3BE8C)),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(11.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Copiar <command>", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }

                                                        OutlinedButton(
                                                            onClick = {
                                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("es_systems_${sys.id}.xml", sysEsXml))
                                                                Toast.makeText(context, "XML completo copiado", Toast.LENGTH_SHORT).show()
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF88C0D0)),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(11.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Copiar XML Completo", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }

                                                        OutlinedButton(
                                                            onClick = { showEsSystemsXmlText = !showEsSystemsXmlText },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD8DEE9)),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (showEsSystemsXmlText) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Text(
                                                                text = if (showEsSystemsXmlText) "Ocultar XML" else "Ver XML",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }

                                                    AnimatedVisibility(
                                                        visible = showEsSystemsXmlText,
                                                        enter = expandVertically() + fadeIn(),
                                                        exit = shrinkVertically() + fadeOut()
                                                    ) {
                                                        Surface(
                                                            color = Color(0xFF1E222A),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = sysEsXml,
                                                                fontFamily = FontFamily.Monospace,
                                                                fontSize = 8.5.sp,
                                                                color = Color(0xFFA3BE8C),
                                                                modifier = Modifier.padding(6.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                                // 2. Reglas de Búsqueda Globales (es_find_rules.xml) — Inyectar ANTES que Copiar XML + Botón Ver/Ocultar XML
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = "Reglas de Búsqueda Globales (es_find_rules.xml):",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = Color(0xFFEBCB8B)
                                                    )
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                                    ) {
                                                        Button(
                                                            onClick = {
                                                                pendingRulesXmlToInject = esFindRulesXml
                                                                injectRulesXmlLauncher.launch(arrayOf("*/*"))
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFF1E222A), modifier = Modifier.size(11.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Inyectar en es_find_rules.xml", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E222A))
                                                        }

                                                        OutlinedButton(
                                                            onClick = {
                                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("es_find_rules.xml", esFindRulesXml))
                                                                Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
                                                            },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF88C0D0)),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(11.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Copiar XML", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }

                                                        OutlinedButton(
                                                            onClick = { showFindRulesXmlText = !showFindRulesXmlText },
                                                            shape = RoundedCornerShape(4.dp),
                                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD8DEE9)),
                                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (showFindRulesXmlText) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(2.dp))
                                                            Text(
                                                                text = if (showFindRulesXmlText) "Ocultar XML" else "Ver XML",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }

                                                    AnimatedVisibility(
                                                        visible = showFindRulesXmlText,
                                                        enter = expandVertically() + fadeIn(),
                                                        exit = shrinkVertically() + fadeOut()
                                                    ) {
                                                        Surface(
                                                            color = Color(0xFF1E222A),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = esFindRulesXml,
                                                                fontFamily = FontFamily.Monospace,
                                                                fontSize = 8.5.sp,
                                                                color = Color(0xFF88C0D0),
                                                                modifier = Modifier.padding(6.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                                // 3. Daijisho Player JSON
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("Daijisho Player (JSON):", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFEBCB8B), modifier = Modifier.weight(1f))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("daijisho_${sys.id}.json", sysDaijishoJson))
                                                                    Toast.makeText(context, "JSON copiado", Toast.LENGTH_SHORT).show()
                                                                },
                                                                shape = RoundedCornerShape(4.dp),
                                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF88C0D0)),
                                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                                modifier = Modifier.height(28.dp)
                                                            ) {
                                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(11.dp))
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text("Copiar JSON", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                            OutlinedButton(
                                                                onClick = { showDaijishoJsonText = !showDaijishoJsonText },
                                                                shape = RoundedCornerShape(4.dp),
                                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD8DEE9)),
                                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                                modifier = Modifier.height(28.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (showDaijishoJsonText) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                Text(if (showDaijishoJsonText) "Ocultar" else "Ver JSON", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                    AnimatedVisibility(
                                                        visible = showDaijishoJsonText,
                                                        enter = expandVertically() + fadeIn(),
                                                        exit = shrinkVertically() + fadeOut()
                                                    ) {
                                                        Surface(
                                                            color = Color(0xFF1E222A),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = sysDaijishoJson,
                                                                fontFamily = FontFamily.Monospace,
                                                                fontSize = 8.5.sp,
                                                                color = Color(0xFFD8DEE9),
                                                                modifier = Modifier.padding(6.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                                // 4. Pegasus Launcher Meta
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("Pegasus Frontend (metadata.txt):", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFEBCB8B), modifier = Modifier.weight(1f))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("pegasus_${sys.id}.txt", sysPegasusMeta))
                                                                    Toast.makeText(context, "Metadata copiado", Toast.LENGTH_SHORT).show()
                                                                },
                                                                shape = RoundedCornerShape(4.dp),
                                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF88C0D0)),
                                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                                modifier = Modifier.height(28.dp)
                                                            ) {
                                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(11.dp))
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text("Copiar Meta", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                            OutlinedButton(
                                                                onClick = { showPegasusMetaText = !showPegasusMetaText },
                                                                shape = RoundedCornerShape(4.dp),
                                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD8DEE9)),
                                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                                modifier = Modifier.height(28.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (showPegasusMetaText) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                Text(if (showPegasusMetaText) "Ocultar" else "Ver Meta", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                    AnimatedVisibility(
                                                        visible = showPegasusMetaText,
                                                        enter = expandVertically() + fadeIn(),
                                                        exit = shrinkVertically() + fadeOut()
                                                    ) {
                                                        Surface(
                                                            color = Color(0xFF1E222A),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = sysPegasusMeta,
                                                                fontFamily = FontFamily.Monospace,
                                                                fontSize = 8.5.sp,
                                                                color = Color(0xFFB48EAD),
                                                                modifier = Modifier.padding(6.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                5 -> {
                                    RomConverterSubTab()
                                }
                            }
                        }

                        // =========================================================
                        // TAB 1: PANTALLA Y VIDEO
                        // =========================================================
                        1 -> {
                            when (activeSubTab) {
                                0 -> {
                                    // ASPECTO Y CHASIS (TARJETA UNIFICADA DE BEZELS Y OVERLAYS)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onSetShowBezel(!state.showBezel) },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text("🖼️ Activar Overlay y Bezels", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                                                    Text(
                                                        "Muestra el bezel del juego (-bezel), el marco del sistema (The Bezel Project) o el chasis nativo según disponibilidad.",
                                                        color = Color(0xFFD8DEE9),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                                Switch(
                                                    checked = state.showBezel,
                                                    onCheckedChange = { onSetShowBezel(it) },
                                                    modifier = Modifier.testTag("switch_show_bezel"),
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color.White,
                                                        checkedTrackColor = Color(0xFF88C0D0),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 10.dp),
                                                color = Color(0xFF434C5E)
                                            )

                                            if (state.showBezel) {
                                                // 1. Dos opciones de cargar Bezel
                                                Text(
                                                    text = "⚙️ Modo de Carga de Bezel:",
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF88C0D0),
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(bottom = 6.dp)
                                                )

                                                // Opción 1: Cargar Bezel de juego personalizado. (si no hay bezel de juego carga el de sistema)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onSetBezelLoadingMode("custom_first") }
                                                        .padding(vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = state.bezelLoadingMode == "custom_first" || state.bezelLoadingMode.isBlank(),
                                                        onClick = { onSetBezelLoadingMode("custom_first") },
                                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0), unselectedColor = Color(0xFFD8DEE9))
                                                    )
                                                    Column(modifier = Modifier.padding(start = 8.dp)) {
                                                        Text("Cargar Bezel de juego personalizado", color = Color(0xFFECEFF4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        Text("Si no hay Bezel de juego personalizado, carga el del sistema.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                    }
                                                }

                                                // Opción 2: Cargar Bezel del sistema.
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onSetBezelLoadingMode("system_only") }
                                                        .padding(vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = state.bezelLoadingMode == "system_only",
                                                        onClick = { onSetBezelLoadingMode("system_only") },
                                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0), unselectedColor = Color(0xFFD8DEE9))
                                                    )
                                                    Column(modifier = Modifier.padding(start = 8.dp)) {
                                                        Text("Cargar Bezel del sistema", color = Color(0xFFECEFF4), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        Text("Carga siempre el Bezel general del sistema ignorando el del juego.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                    }
                                                }

                                                HorizontalDivider(
                                                    modifier = Modifier.padding(vertical = 10.dp),
                                                    color = Color(0xFF434C5E)
                                                )
                                            } else {
                                                Text(
                                                    text = "Los overlays y bezels están desactivados arriba. Puedes descargar marcos de sistema igualmente para tenerlos listos.",
                                                    color = Color(0xFFA0AABB),
                                                    fontSize = 10.5.sp,
                                                    modifier = Modifier.padding(bottom = 10.dp)
                                                )
                                            }

                                            // 2. Descarga de Bezel de sistema / todos los sistemas
                                                Text(
                                                    text = "📥 The Bezel Project - Descarga de Bezels de Sistema:",
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF88C0D0),
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(bottom = 6.dp)
                                                )

                                                val context = LocalContext.current
                                                val scope = rememberCoroutineScope()
                                                val installedSystems = remember(state.activeSystems, state.systemGameCounts) {
                                                    val merged = LinkedHashSet<String>()
                                                    state.activeSystems.forEach { sys ->
                                                        merged.add(SystemPathResolver.normalizeSystemId(sys.id))
                                                    }
                                                    state.systemGameCounts.forEach { (id, count) ->
                                                        if (count > 0) merged.add(SystemPathResolver.normalizeSystemId(id))
                                                    }
                                                    BoxartManager.getInstalledSystemTags(context).forEach { tag ->
                                                        merged.add(SystemPathResolver.normalizeSystemId(tag))
                                                    }
                                                    merged.toList()
                                                }
                                                val allRegistrySystemIds = remember {
                                                    RetroSystemRegistry.systems.map { SystemPathResolver.normalizeSystemId(it.id) }.distinct()
                                                }
                                                val otherSystems = remember(installedSystems, allRegistrySystemIds) {
                                                    allRegistrySystemIds.filter { it !in installedSystems }
                                                }
                                                val systemDisplayLabel: (String) -> String = { sysId ->
                                                    val norm = SystemPathResolver.normalizeSystemId(sysId)
                                                    RetroSystemRegistry.systems.firstOrNull {
                                                        SystemPathResolver.normalizeSystemId(it.id) == norm
                                                    }?.displayName ?: sysId.uppercase()
                                                }
                                                var selectedSystemToDownload by remember { mutableStateOf("all") }
                                                var systemDropdownExpanded by remember { mutableStateOf(false) }
                                                var isDownloadingSystemBezels by remember { mutableStateOf(false) }
                                                var bezelDownloadStatus by remember { mutableStateOf("") }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                 ) {
                                                    // Dropdown Selector para sistemas
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .background(Color(0xFF3B4252), RoundedCornerShape(4.dp))
                                                            .clickable { systemDropdownExpanded = true }
                                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                                    ) {
                                                        val displayText = when (selectedSystemToDownload) {
                                                            "all" -> "Todos los instalados (${installedSystems.size})"
                                                            "all_supported" -> "Todos los sistemas (${allRegistrySystemIds.size})"
                                                            else -> systemDisplayLabel(selectedSystemToDownload)
                                                        }
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                displayText,
                                                                color = Color(0xFFECEFF4),
                                                                fontSize = 12.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Text("▼", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                        }

                                                        DropdownMenu(
                                                            expanded = systemDropdownExpanded,
                                                            onDismissRequest = { systemDropdownExpanded = false },
                                                            modifier = Modifier
                                                                .background(Color(0xFF2E3440))
                                                                .heightIn(max = 320.dp)
                                                        ) {
                                                            val isAllSelected = selectedSystemToDownload == "all"
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        "Todos los instalados (${installedSystems.size})",
                                                                        color = if (isAllSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal
                                                                    )
                                                                },
                                                                modifier = Modifier.heightIn(min = 32.dp, max = 36.dp),
                                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                                                onClick = {
                                                                    selectedSystemToDownload = "all"
                                                                    systemDropdownExpanded = false
                                                                }
                                                            )
                                                            val isAllSupportedSelected = selectedSystemToDownload == "all_supported"
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        "Todos los sistemas (${allRegistrySystemIds.size})",
                                                                        color = if (isAllSupportedSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = if (isAllSupportedSelected) FontWeight.Bold else FontWeight.Normal
                                                                    )
                                                                },
                                                                modifier = Modifier.heightIn(min = 32.dp, max = 36.dp),
                                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                                                onClick = {
                                                                    selectedSystemToDownload = "all_supported"
                                                                    systemDropdownExpanded = false
                                                                }
                                                            )
                                                            installedSystems.forEach { sys ->
                                                                val isSysSelected = selectedSystemToDownload == sys
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            "✓ ${systemDisplayLabel(sys)}",
                                                                            color = if (isSysSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                                            fontSize = 11.5.sp,
                                                                            fontWeight = if (isSysSelected) FontWeight.Bold else FontWeight.Normal
                                                                        )
                                                                    },
                                                                    modifier = Modifier.heightIn(min = 32.dp, max = 36.dp),
                                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                                                    onClick = {
                                                                        selectedSystemToDownload = sys
                                                                        systemDropdownExpanded = false
                                                                    }
                                                                )
                                                            }
                                                            otherSystems.forEach { sys ->
                                                                val isSysSelected = selectedSystemToDownload == sys
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            systemDisplayLabel(sys),
                                                                            color = if (isSysSelected) Color(0xFF88C0D0) else Color(0xFFA0AABB),
                                                                            fontSize = 11.5.sp,
                                                                            fontWeight = if (isSysSelected) FontWeight.Bold else FontWeight.Normal
                                                                        )
                                                                    },
                                                                    modifier = Modifier.heightIn(min = 32.dp, max = 36.dp),
                                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                                                    onClick = {
                                                                        selectedSystemToDownload = sys
                                                                        systemDropdownExpanded = false
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Botón de descargar
                                                    Button(
                                                        onClick = {
                                                            scope.launch(Dispatchers.IO) {
                                                                isDownloadingSystemBezels = true
                                                                if (selectedSystemToDownload == "all" || selectedSystemToDownload == "all_supported") {
                                                                    val targets = if (selectedSystemToDownload == "all_supported") {
                                                                        allRegistrySystemIds
                                                                    } else {
                                                                        installedSystems.ifEmpty { allRegistrySystemIds }
                                                                    }
                                                                    bezelDownloadStatus = "Iniciando descarga (${targets.size} sistemas)..."
                                                                    var count = 0
                                                                    for (sys in targets) {
                                                                        bezelDownloadStatus = "Descargando para ${systemDisplayLabel(sys)}..."
                                                                        val ok = BoxartManager.downloadSystemBezel(context, sys)
                                                                        if (ok) count++
                                                                    }
                                                                    BoxartManager.clearCoilCache(context)
                                                                    bezelDownloadStatus = "¡Hecho! Descargados $count/${targets.size} bezels generales."
                                                                } else {
                                                                    val label = systemDisplayLabel(selectedSystemToDownload)
                                                                    bezelDownloadStatus = "Descargando bezel para $label..."
                                                                    val ok = BoxartManager.downloadSystemBezel(context, selectedSystemToDownload)
                                                                    if (ok) BoxartManager.clearCoilCache(context)
                                                                    bezelDownloadStatus = if (ok) {
                                                                        "¡Descargado para $label!"
                                                                    } else {
                                                                        "Error al descargar bezel para $label."
                                                                    }
                                                                }
                                                                isDownloadingSystemBezels = false
                                                            }
                                                        },
                                                        enabled = !isDownloadingSystemBezels,
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF81A1C1)),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        if (isDownloadingSystemBezels) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(14.dp),
                                                                color = Color.White,
                                                                strokeWidth = 2.dp
                                                            )
                                                        } else {
                                                            Text("Descargar Bezel", color = Color(0xFF2E3440), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }

                                                if (bezelDownloadStatus.isNotBlank()) {
                                                    Text(
                                                        text = bezelDownloadStatus,
                                                        color = if (bezelDownloadStatus.contains("Error")) Color(0xFFBF616A) else Color(0xFFA3BE8C),
                                                        fontSize = 11.sp,
                                                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                                    )
                                                }
                                        }
                                    }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Relación de Aspecto / Proporción", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                                            AspectRatioMode.entries.forEach { mode ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onSetAspectRatioMode(mode) }
                                                        .background(
                                                            if (state.aspectRatioMode == mode) Color(0xFF3B4252) else Color.Transparent,
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = state.aspectRatioMode == mode,
                                                        onClick = { onSetAspectRatioMode(mode) },
                                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0))
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(mode.displayName, fontSize = 11.sp, color = Color(0xFFECEFF4))
                                                }
                                            }
                                        }
                                    }

                                    // ORIENTACIÓN DEL DISPOSITIVO (HORIZONTAL / VERTICAL / ES-DE)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                "Orientación de Pantalla (y lanzamiento desde ES-DE)",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF88C0D0)
                                            )
                                            Text(
                                                "Por defecto bloquea el giro si está desactivado en tu teléfono, pero si se lanza en horizontal (como desde ES-DE) carga directamente en horizontal.",
                                                fontSize = 10.5.sp,
                                                color = Color(0xFFD8DEE9)
                                            )
                                            val orientationOptions = listOf(
                                                "DEVICE_LOCK" to "Según el dispositivo (Bloquea si el giro está desactivado; Horizontal si se lanza en horizontal / ES-DE)",
                                                "LANDSCAPE" to "Forzar siempre Horizontal (Apaisado)",
                                                "PORTRAIT" to "Forzar siempre Vertical (Retrato)"
                                            )
                                            orientationOptions.forEach { (modeKey, label) ->
                                                val isSelected = state.screenOrientationMode.equals(modeKey, ignoreCase = true) ||
                                                    (modeKey == "DEVICE_LOCK" && state.screenOrientationMode !in listOf("LANDSCAPE", "PORTRAIT"))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onSetScreenOrientationMode(modeKey) }
                                                        .background(
                                                            if (isSelected) Color(0xFF3B4252) else Color.Transparent,
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = isSelected,
                                                        onClick = { onSetScreenOrientationMode(modeKey) },
                                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0))
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(label, fontSize = 11.sp, color = Color(0xFFECEFF4))
                                                }
                                            }
                                        }
                                    }

                                    // ROTACIÓN DE PANTALLA (WONDERSWAN / TATE)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Rotación de Pantalla (WonderSwan / Tate)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                                            val rotations = listOf(
                                                0 to "0° - Normal (Horizontal)",
                                                90 to "90° - Tate / Vertical",
                                                180 to "180° - Invertido",
                                                270 to "270° - Tate Invertido"
                                            )
                                            rotations.forEach { (rotDeg, label) ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onSetScreenRotation(rotDeg) }
                                                        .background(
                                                            if (state.screenRotation == rotDeg) Color(0xFF3B4252) else Color.Transparent,
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = state.screenRotation == rotDeg,
                                                        onClick = { onSetScreenRotation(rotDeg) },
                                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0))
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(label, fontSize = 11.sp, color = Color(0xFFECEFF4))
                                                }
                                            }
                                        }
                                    }

                                    // AJUSTE DE TAMAÑO / ESCALA PARA OVERLAYS
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        var sliderValue by remember(state.screenScale) { mutableStateOf(state.screenScale) }

                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Ajuste de Escala y Posición (Overlays)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                                                    Text("Escala seleccionada en tiempo real: ${(sliderValue * 100).toInt()}%", color = Color(0xFF88C0D0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(0xFF3B4252),
                                                    border = BorderStroke(1.dp, Color(0xFF88C0D0))
                                                ) {
                                                    Text(
                                                        text = "${(sliderValue * 100).toInt()}%",
                                                        color = Color(0xFF88C0D0),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Black,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }

                                            Slider(
                                                value = sliderValue,
                                                onValueChange = {
                                                    sliderValue = it
                                                    onSetScreenScale(it)
                                                },
                                                valueRange = 0.40f..1.25f,
                                                steps = 84,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = Color(0xFF88C0D0),
                                                    activeTrackColor = Color(0xFF88C0D0),
                                                    inactiveTrackColor = Color(0xFF4C566A)
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            // Presets
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                listOf(1.0f, 0.90f, 0.85f, 0.80f, 0.75f, 0.70f).forEach { preset ->
                                                    val isSelected = Math.abs(state.screenScale - preset) < 0.005f
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = if (isSelected) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { onSetScreenScale(preset) }
                                                    ) {
                                                        Text(
                                                            text = "${(preset * 100).toInt()}%",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                                            textAlign = TextAlign.Center,
                                                            modifier = Modifier.padding(vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Offsets & D-Pad
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text("Desplazamiento / Alineación:", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.sp)
                                                    Text("X: ${state.screenOffsetX.toInt()}dp • Y: ${state.screenOffsetY.toInt()}dp", fontSize = 10.sp, color = Color(0xFF88C0D0))
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    OutlinedButton(
                                                        onClick = onResetScreenGeometry,
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Text("Restablecer a 100%", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }

                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = { onSetScreenOffsetY(state.screenOffsetY - 2f) },
                                                        modifier = Modifier.size(32.dp, 24.dp),
                                                        contentPadding = PaddingValues(0.dp),
                                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                                                    ) {
                                                        Text("▲", fontSize = 9.sp, color = Color.White)
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        FilledTonalButton(
                                                            onClick = { onSetScreenOffsetX(state.screenOffsetX - 2f) },
                                                            modifier = Modifier.size(32.dp, 24.dp),
                                                            contentPadding = PaddingValues(0.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                                                        ) {
                                                            Text("◀", fontSize = 9.sp, color = Color.White)
                                                        }
                                                        FilledTonalButton(
                                                            onClick = {
                                                                onSetScreenOffsetX(0f)
                                                                onSetScreenOffsetY(0f)
                                                            },
                                                            modifier = Modifier.size(32.dp, 24.dp),
                                                            contentPadding = PaddingValues(0.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252))
                                                        ) {
                                                            Text("•", fontSize = 12.sp, color = Color(0xFF88C0D0))
                                                        }
                                                        FilledTonalButton(
                                                            onClick = { onSetScreenOffsetX(state.screenOffsetX + 2f) },
                                                            modifier = Modifier.size(32.dp, 24.dp),
                                                            contentPadding = PaddingValues(0.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                                                        ) {
                                                            Text("▶", fontSize = 9.sp, color = Color.White)
                                                        }
                                                    }
                                                    FilledTonalButton(
                                                        onClick = { onSetScreenOffsetY(state.screenOffsetY + 2f) },
                                                        modifier = Modifier.size(32.dp, 24.dp),
                                                        contentPadding = PaddingValues(0.dp),
                                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                                                    ) {
                                                        Text("▼", fontSize = 9.sp, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // SUBTAB 1: FILTROS, SHADERS Y PALETAS DE COLOR (PREVISUALIZACIÓN FIJA ARRIBA + 2 COLUMNAS EN HORIZONTAL)
                                    val isGbcActive = state.currentGameRom?.isColor == true
                                    val activePaletteLabel = paletteNames.getOrElse(state.currentPaletteIndex) { "Game Boy LCD Original" }

                                    val filtersCard: @Composable () -> Unit = {
                                        var filterDropdownExpanded by remember { mutableStateOf(false) }

                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("Filtros de Vídeo y Shaders Multi-Sistema", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                                                Text("Efectos visuales y shaders de pantalla optimizados para todos los sistemas (GB, GBC, SNES, Mega Drive, Master System, Game Gear)", fontSize = 10.sp, color = Color(0xFFD8DEE9))

                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    OutlinedButton(
                                                        onClick = { filterDropdownExpanded = true },
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            containerColor = Color(0xFF3B4252),
                                                            contentColor = Color(0xFFECEFF4)
                                                        ),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            Color(0xFF88C0D0).copy(alpha = 0.7f)
                                                        ),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .testTag("display_filter_dropdown_btn")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = state.displayFilter.displayName,
                                                                color = Color(0xFFECEFF4),
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Default.ArrowDropDown,
                                                                contentDescription = "Seleccionar filtro de vídeo",
                                                                tint = Color(0xFF88C0D0)
                                                            )
                                                        }
                                                    }

                                                    DropdownMenu(
                                                        expanded = filterDropdownExpanded,
                                                        onDismissRequest = { filterDropdownExpanded = false },
                                                        modifier = Modifier
                                                            .background(Color(0xFF2E3440))
                                                            .widthIn(min = 240.dp)
                                                            .heightIn(max = 320.dp)
                                                    ) {
                                                        DisplayFilterMode.entries.forEach { filter ->
                                                            val isSelected = state.displayFilter == filter
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text(
                                                                            text = filter.displayName,
                                                                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                            fontSize = 12.sp,
                                                                            modifier = Modifier.weight(1f, fill = false)
                                                                        )
                                                                        if (isSelected) {
                                                                            Spacer(modifier = Modifier.width(8.dp))
                                                                            Icon(
                                                                                imageVector = Icons.Default.Check,
                                                                                contentDescription = null,
                                                                                tint = Color(0xFFA3BE8C),
                                                                                modifier = Modifier.size(16.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                },
                                                                onClick = {
                                                                    filterDropdownExpanded = false
                                                                    onSetDisplayFilter(filter)
                                                                },
                                                                modifier = Modifier.testTag("display_filter_item_${filter.name}")
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    val palettesCard: @Composable () -> Unit = {
                                        var paletteDropdownExpanded by remember { mutableStateOf(false) }

                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("Paletas de Color DMG (Game Boy Clásica)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                                                Text("Personaliza los 4 tonos monocromáticos clásicos. Selecciona una paleta para ver el cambio arriba en tiempo real.", fontSize = 10.sp, color = Color(0xFFD8DEE9))

                                                if (isGbcActive) {
                                                    Surface(
                                                        color = Color(0x3388C0D0),
                                                        shape = RoundedCornerShape(6.dp),
                                                        border = BorderStroke(1.dp, Color(0xFF88C0D0))
                                                    ) {
                                                        Text(
                                                            text = "ℹ️ Los juegos Game Boy Color (.gbc) utilizan su paleta de color RGB nativa fiel y precisa de 15 bits.",
                                                            color = Color(0xFFECEFF4),
                                                            fontSize = 10.sp,
                                                            modifier = Modifier.padding(6.dp)
                                                        )
                                                    }
                                                }

                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    OutlinedButton(
                                                        onClick = { if (!isGbcActive) paletteDropdownExpanded = true },
                                                        enabled = !isGbcActive,
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            containerColor = if (isGbcActive) Color(0xFF242933) else Color(0xFF3B4252),
                                                            contentColor = Color(0xFFECEFF4),
                                                            disabledContainerColor = Color(0xFF242933),
                                                            disabledContentColor = Color(0xFF6A738A)
                                                        ),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isGbcActive) Color(0xFF4C566A) else Color(0xFF88C0D0).copy(alpha = 0.7f)
                                                        ),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .testTag("gb_palette_dropdown_btn")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = activePaletteLabel,
                                                                color = if (isGbcActive) Color(0xFF6A738A) else Color(0xFFECEFF4),
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Default.ArrowDropDown,
                                                                contentDescription = "Seleccionar paleta de Game Boy",
                                                                tint = if (isGbcActive) Color(0xFF6A738A) else Color(0xFF88C0D0)
                                                            )
                                                        }
                                                    }

                                                    DropdownMenu(
                                                        expanded = paletteDropdownExpanded,
                                                        onDismissRequest = { paletteDropdownExpanded = false },
                                                        modifier = Modifier
                                                            .background(Color(0xFF2E3440))
                                                            .widthIn(min = 240.dp)
                                                            .heightIn(max = 320.dp)
                                                    ) {
                                                        paletteNames.forEachIndexed { idx, name ->
                                                            val isSelected = state.currentPaletteIndex == idx
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Row(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text(
                                                                            text = name,
                                                                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                            fontSize = 12.sp,
                                                                            modifier = Modifier.weight(1f, fill = false)
                                                                        )
                                                                        if (isSelected) {
                                                                            Spacer(modifier = Modifier.width(8.dp))
                                                                            Icon(
                                                                                imageVector = Icons.Default.Check,
                                                                                contentDescription = null,
                                                                                tint = Color(0xFFA3BE8C),
                                                                                modifier = Modifier.size(16.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                },
                                                                onClick = {
                                                                    paletteDropdownExpanded = false
                                                                    onSelectPalette(idx)
                                                                },
                                                                modifier = Modifier.testTag("gb_palette_item_$idx")
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // PREVISUALIZACIÓN FIJA ARRIBA (SIEMPRE VISIBLE AL HACER SCROLL)
                                        LiveShaderPreview(
                                            selectedFilter = state.displayFilter,
                                            selectedPaletteIndex = state.currentPaletteIndex,
                                            selectedPaletteName = activePaletteLabel,
                                            isLandscape = isLandscape,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        if (isLandscape) {
                                            // MODO HORIZONTAL: DOS COLUMNAS LADO A LADO
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .verticalScroll(rememberScrollState()),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    filtersCard()
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .verticalScroll(rememberScrollState()),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    palettesCard()
                                                }
                                            }
                                        } else {
                                            // MODO VERTICAL: PREVISUALIZACIÓN FIJA ARRIBA Y LISTA DESPLAZABLE DEBAJO
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .verticalScroll(rememberScrollState()),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                filtersCard()
                                                palettesCard()
                                            }
                                        }
                                    }
                                }

                                2 -> {
                                    // PERSONALIZACIÓN
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("Personalización de Pantalla y Lanzamientos", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                                            Text("Ajusta opciones visuales adicionales para una experiencia adaptada y automatizada.", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                                            
                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 1: Precargar Gamelists y Bibliotecas al Arrancar (destacada al inicio)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onSetPreloadLibrariesOnStartup(!state.preloadLibrariesOnStartup) }
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text("Precargar Bibliotecas al Arrancar", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Al iniciar la app, carga y ordena a la vez los gamelists, carátulas, marquees y listas de juegos para entrar y salir al instante.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = state.preloadLibrariesOnStartup,
                                                    onCheckedChange = { onSetPreloadLibrariesOnStartup(it) },
                                                    modifier = Modifier.testTag("switch_preload_libraries_startup"),
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color.White,
                                                        checkedTrackColor = Color(0xFF88C0D0),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 2: Descargar bezel al vuelo (activado por defecto)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onSetDownloadBezelOnLaunch(!state.downloadBezelOnLaunch) },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text("Descargar Bezel al Lanzar", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Si no existe un bezel del juego, se descargará automáticamente en segundo plano al vuelo y se aplicará de inmediato. Compatible con ES-DE.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = state.downloadBezelOnLaunch,
                                                    onCheckedChange = { onSetDownloadBezelOnLaunch(it) },
                                                    modifier = Modifier.testTag("switch_download_bezel_on_launch"),
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color.White,
                                                        checkedTrackColor = Color(0xFF88C0D0),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 3: Inhabilitar Carga de Medias (Solo Bezel al Vuelo)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onSetDisableMediaLoading(!state.disableMediaLoading) },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text("Inhabilitar Carga de Medias (Solo Bezel)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Inhabilita la lectura y renderizado de carátulas, logos, vídeos y sinopsis. Mantiene únicamente la descarga y renderizado de Bezels al vuelo.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = state.disableMediaLoading,
                                                    onCheckedChange = { onSetDisableMediaLoading(it) },
                                                    modifier = Modifier.testTag("switch_disable_media_loading"),
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color.White,
                                                        checkedTrackColor = Color(0xFF88C0D0),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 4: Mostrar Marquee en lugar de nombre del juego
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onSetShowMarqueeInsteadOfName(!state.showMarqueeInsteadOfName) },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text("Mostrar Marquee en lugar de Nombre", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Muestra la imagen del logotipo (marquee) del juego en lugar de su título en texto en el carrusel de sistemas o la lista de juegos.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Switch(
                                                    checked = state.showMarqueeInsteadOfName,
                                                    onCheckedChange = { onSetShowMarqueeInsteadOfName(it) },
                                                    modifier = Modifier.testTag("switch_show_marquee_instead_of_name"),
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color.White,
                                                        checkedTrackColor = Color(0xFF88C0D0),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 3: Descargar colección de logos y fondos oficiales de GitHub
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Logos y Fondos Retro (GitHub)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text(
                                                        if (state.downloadedLogosCount > 0) {
                                                            "Colección de logos y fondos instalada (${state.downloadedLogosCount} archivos). Repositorio: github.com/danypozo/Logos-RetroEMU"
                                                        } else {
                                                            "Descarga y copia los logotipos y fondos oficiales (imágenes y videos) de consolas retro en logos/ y fondos/ (dentro de files/). Repositorio: github.com/danypozo/Logos-RetroEMU"
                                                        },
                                                        color = Color(0xFFD8DEE9),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Button(
                                                    onClick = onDownloadLogos,
                                                    enabled = !state.isDownloadingLogos,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFF88C0D0),
                                                        contentColor = Color(0xFF2E3440)
                                                    ),
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    if (state.isDownloadingLogos) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(14.dp),
                                                            color = Color(0xFF2E3440),
                                                            strokeWidth = 2.dp
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Descargando...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    } else {
                                                        Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(if (state.downloadedLogosCount > 0) "Actualizar" else "Descargar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 3.5: Tema Activo (Personalización)
                                            val availableThemes = remember(state.boxartRefreshTick) {
                                                BoxartManager.getAvailableThemeNames(context)
                                            }
                                            var showThemePickerDialog by remember { mutableStateOf(false) }

                                            Row(
                                                modifier = Modifier.fillMaxWidth().clickable { showThemePickerDialog = true },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Tema Activo (Personalización)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                    Text("Selecciona una carpeta de tema personalizada de Android/data/${context.packageName}/files/temas/ para logos, fondos y fondos_sistema específicos.", color = Color(0xFFD8DEE9), fontSize = 10.sp)
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    color = Color(0xFF3B4252),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(0.5.dp, Color(0xFF4C566A)),
                                                    modifier = Modifier.width(140.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = if (state.selectedThemeName == "DEFAULT") "Por Defecto" else state.selectedThemeName,
                                                            color = Color(0xFF88C0D0),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowDropDown,
                                                            contentDescription = null,
                                                            tint = Color(0xFF88C0D0),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (showThemePickerDialog) {
                                                AlertDialog(
                                                    onDismissRequest = { showThemePickerDialog = false },
                                                    title = { Text("Seleccionar Tema", color = Color.White) },
                                                    containerColor = Color(0xFF2E3440),
                                                    confirmButton = {
                                                        TextButton(onClick = { showThemePickerDialog = false }) {
                                                            Text("Cerrar", color = Color(0xFF88C0D0))
                                                        }
                                                    },
                                                    text = {
                                                        LazyColumn(
                                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)
                                                        ) {
                                                            items(availableThemes) { theme ->
                                                                val isSelected = state.selectedThemeName == theme
                                                                Surface(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .clickable {
                                                                            onSetSelectedThemeName(theme)
                                                                            showThemePickerDialog = false
                                                                        },
                                                                    color = if (isSelected) Color(0xFF434C5E) else Color(0xFF3B4252),
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF88C0D0) else Color(0xFF4C566A))
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        Text(
                                                                            text = if (theme == "DEFAULT") "Por Defecto (Oficial)" else theme,
                                                                            color = Color.White,
                                                                            fontSize = 12.sp,
                                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                                        )
                                                                        if (isSelected) {
                                                                            Icon(
                                                                                imageVector = Icons.Default.Check,
                                                                                contentDescription = null,
                                                                                tint = Color(0xFFA3BE8C),
                                                                                modifier = Modifier.size(16.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                                            // Opción 4: Fondo / Wallpaper Personalizado (Imágenes y Videos)
                                            val availableBackgrounds = remember(state.downloadedLogosCount, state.boxartRefreshTick) {
                                                BoxartManager.getAvailableBackgroundFiles(context)
                                            }

                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("Fondo de Pantalla (Imágenes y Videos)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text(
                                                            "Personaliza el fondo de la biblioteca. Compatible con imágenes (PNG, JPG, WEBP) y videos en bucle (MP4, WEBM).",
                                                            color = Color(0xFFD8DEE9),
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Button(
                                                            onClick = { showBackgroundPickerDialog = true },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = Color(0xFF88C0D0),
                                                                contentColor = Color(0xFF2E3440)
                                                            ),
                                                            shape = RoundedCornerShape(8.dp),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                        ) {
                                                            Icon(imageVector = Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(13.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Ver Fondos", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                        Button(
                                                            onClick = { customBackgroundPickerLauncher.launch(arrayOf("image/*", "video/*")) },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = Color(0xFF4C566A),
                                                                contentColor = Color(0xFFECEFF4)
                                                            ),
                                                            shape = RoundedCornerShape(8.dp),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                                        ) {
                                                            Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(13.dp))
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text("Añadir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(6.dp))

                                                val isAuto = state.customBackgroundFileName == "AUTO" || state.customBackgroundFileName.isBlank()
                                                val isCurrentVideo = !isAuto && BoxartManager.isVideoFileName(state.customBackgroundFileName)

                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { showBackgroundPickerDialog = true },
                                                    color = Color(0xFF3B4252),
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(0.5.dp, Color(0xFF4C566A))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(
                                                                imageVector = when {
                                                                    isAuto -> Icons.Default.Palette
                                                                    isCurrentVideo -> Icons.Default.Videocam
                                                                    else -> Icons.Default.Image
                                                                },
                                                                contentDescription = null,
                                                                tint = when {
                                                                    isAuto -> Color(0xFFA3BE8C)
                                                                    isCurrentVideo -> Color(0xFF8FBCBB)
                                                                    else -> Color(0xFF81A1C1)
                                                                },
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Column {
                                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                                    Text(
                                                                        text = if (isAuto) "Automático (Por Consola Retro)" else state.customBackgroundFileName,
                                                                        color = Color(0xFFECEFF4),
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Medium,
                                                                        maxLines = 1
                                                                    )
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Surface(
                                                                        color = when {
                                                                            isAuto -> Color(0xFFA3BE8C).copy(alpha = 0.2f)
                                                                            isCurrentVideo -> Color(0xFF8FBCBB).copy(alpha = 0.25f)
                                                                            else -> Color(0xFF81A1C1).copy(alpha = 0.25f)
                                                                        },
                                                                        shape = RoundedCornerShape(4.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = when {
                                                                                isAuto -> "DINÁMICO"
                                                                                isCurrentVideo -> "VIDEO"
                                                                                else -> "IMAGEN"
                                                                            },
                                                                            fontSize = 8.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = when {
                                                                                isAuto -> Color(0xFFA3BE8C)
                                                                                isCurrentVideo -> Color(0xFF8FBCBB)
                                                                                else -> Color(0xFF81A1C1)
                                                                            },
                                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    text = if (isAuto) "Cambia según la consola activa en la biblioteca" else "Fondo personalizado activo para todos los menús",
                                                                    color = Color(0xFFD8DEE9),
                                                                    fontSize = 9.sp
                                                                )
                                                            }
                                                        }
                                                        Icon(
                                                            imageVector = Icons.Default.KeyboardArrowDown,
                                                            contentDescription = null,
                                                            tint = Color(0xFFD8DEE9),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // =========================================================
                        // TAB 2: CONTROLES Y MANDOS
                        // =========================================================
                        2 -> {
                            when (activeSubTab) {
                                0 -> {
                                    // MANDO FÍSICO Y GESTOR DE DISPOSITIVOS IGNORADOS
                                    GamepadDeviceManagerCard(
                                        state = state,
                                        onToggleIgnoreDevice = onToggleIgnoreInputDevice,
                                        onRefreshHardwareGamepads = onRefreshHardwareGamepads
                                    )

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSetAutoHideControls(!state.autoHideControlsWithGamepad) }
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Ocultar Botones Táctiles con Mando (Solo Horizontal)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                                                Text("Oculta los controles táctiles solo en horizontal al detectar un mando físico (en vertical siempre se muestran)", color = Color(0xFFD8DEE9), fontSize = 10.sp)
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
                                    }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleSegaSixButtonLayout() }
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Mando Sega Mega Drive: 6 Botones", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 13.sp)
                                                Text(
                                                    if (state.segaSixButtonLayout) "Activo: 6 botones táctiles (X, Y, Z + A, B, C)" else "Activo: 3 botones táctiles clásicos (A, B, C)",
                                                    color = Color(0xFFD8DEE9),
                                                    fontSize = 10.sp
                                                )
                                            }
                                            Switch(
                                                checked = state.segaSixButtonLayout,
                                                onCheckedChange = { onToggleSegaSixButtonLayout() },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = Color(0xFFEBCB8B),
                                                    uncheckedThumbColor = Color(0xFFD8DEE9),
                                                    uncheckedTrackColor = Color(0xFF434C5E)
                                                )
                                            )
                                        }
                                    }

                                    ControllerProfilesAndHotkeysSection(
                                        state = state,
                                        hotkeyButtonKeyCode = hotkeyButtonKeyCode,
                                        hotkeyMappingsJson = hotkeyMappingsJson,
                                        onSetHotkeyButton = onSetHotkeyButton,
                                        onSetHotkeyAction = onSetHotkeyAction,
                                        onResetHotkeyMappings = onResetHotkeyMappings
                                    )
                                }

                                1 -> {
                                    // SUBTAB 1: PERSONALIZACIÓN VISIBLE DE BOTONES PARA TODOS LOS SISTEMAS
                                    CustomControlsSettingsSection(
                                        state = state,
                                        initialSystemTag = "GLOBAL",
                                        onSaveKeyMapping = onSaveKeyMappingForSystem,
                                        onResetKeyMappings = onResetKeyMappingsForSystem,
                                        onSetMenuButton = onSetMenuButton,
                                        menuButtonKeyCode = menuButtonKeyCode
                                    )
                                }

                                2 -> {
                                    // SUBTAB 2: CONTROLES GAMECUBE & WII (TÁCTIL, BLUETOOTH, WIIMOTE REAL Y BARRA IR)
                                    GameCubeWiiControlsSettingsSection(
                                        state = state,
                                        onSetWiiSensorBarPosition = onSetWiiSensorBarPosition,
                                        onSetWiiControllerMode = onSetWiiControllerMode,
                                        onSetGcShowCStickOverlay = onSetGcShowCStickOverlay,
                                        onNavigateToMappingForSystem = { sysTag ->
                                            selectedSubTab = 1
                                        }
                                    )
                                }

                                3 -> {
                                    // SUBTAB 3: EDITOR / OPACIDAD Y TAMAÑO DE CONTROLES TÁCTILES
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text("🎛️ Editor de Controles Táctiles (HUD)", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 13.sp)
                                            Text("Ajusta la transparencia y tamaño del D-Pad y botones en pantalla para no tapar el juego:", fontSize = 11.sp, color = Color(0xFFD8DEE9))

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Opacidad / Transparencia HUD", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFECEFF4))
                                                    Text("${(state.controlsOpacity * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFA3BE8C))
                                                }
                                                Slider(
                                                    value = state.controlsOpacity,
                                                    onValueChange = { onSetControlsOpacity(it) },
                                                    valueRange = 0.1f..1.0f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Color(0xFFA3BE8C),
                                                        activeTrackColor = Color(0xFFA3BE8C),
                                                        inactiveTrackColor = Color(0xFF4C566A)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("Opacidad Controles en Horizontal", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFECEFF4))
                                                        Text("Controles táctiles superpuestos muy transparentes en modo horizontal", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                                                    }
                                                    Text("${(state.landscapeControlsOpacity * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFEBCB8B))
                                                }
                                                Slider(
                                                    value = state.landscapeControlsOpacity,
                                                    onValueChange = { onSetLandscapeControlsOpacity(it) },
                                                    valueRange = 0.08f..1.0f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Color(0xFFEBCB8B),
                                                        activeTrackColor = Color(0xFFEBCB8B),
                                                        inactiveTrackColor = Color(0xFF4C566A)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Escala / Tamaño de Botones", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFECEFF4))
                                                    Text("${(state.controlsScale * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF88C0D0))
                                                }
                                                Slider(
                                                    value = state.controlsScale,
                                                    onValueChange = { onSetControlsScale(it) },
                                                    valueRange = 0.5f..1.5f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Color(0xFF88C0D0),
                                                        activeTrackColor = Color(0xFF88C0D0),
                                                        inactiveTrackColor = Color(0xFF4C566A)
                                                    )
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF1E222A),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Vista previa HUD Táctil:", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                                                    Button(
                                                        onClick = {
                                                            onSetControlsOpacity(1.0f)
                                                            onSetLandscapeControlsOpacity(0.25f)
                                                            onSetControlsScale(1.0f)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C566A)),
                                                        shape = RoundedCornerShape(6.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("Restablecer", fontSize = 10.sp, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                4 -> {
                                    // SUBTAB 4: RESPUESTA HÁPTICA Y VIBRACIÓN
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                "📳 Respuesta Háptica y Vibración",
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF88C0D0),
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                "Personaliza el feedback táctil al interactuar con los botones del mando virtual y joystick en el emulador:",
                                                fontSize = 11.sp,
                                                color = Color(0xFFD8DEE9)
                                            )

                                            // Toggle 1: Button haptics
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSetHapticEnabled(!state.hapticEnabled) }
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Vibración al Pulsar Botones",
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFECEFF4),
                                                        fontSize = 12.sp
                                                    )
                                                    Text(
                                                        "Produce una pulsación táctil breve al presionar A, B, X, Y, D-Pad o gatillos",
                                                        color = Color(0xFFD8DEE9),
                                                        fontSize = 10.sp
                                                    )
                                                }
                                                Switch(
                                                    checked = state.hapticEnabled,
                                                    onCheckedChange = { onSetHapticEnabled(it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color.White,
                                                        checkedTrackColor = Color(0xFFA3BE8C),
                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                    )
                                                )
                                            }

                                            HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                                            // Slider: Haptic intensity
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "Intensidad de Vibración Táctil",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFFECEFF4)
                                                    )
                                                    Text(
                                                        when {
                                                            state.hapticIntensity <= 0.3f -> "Suave (${(state.hapticIntensity * 100).toInt()}%)"
                                                            state.hapticIntensity <= 0.7f -> "Media (${(state.hapticIntensity * 100).toInt()}%)"
                                                            else -> "Fuerte (${(state.hapticIntensity * 100).toInt()}%)"
                                                        },
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFFEBCB8B)
                                                    )
                                                }
                                                Slider(
                                                    value = state.hapticIntensity,
                                                    onValueChange = { onSetHapticIntensity(it) },
                                                    valueRange = 0.1f..1.0f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Color(0xFFEBCB8B),
                                                        activeTrackColor = Color(0xFFEBCB8B),
                                                        inactiveTrackColor = Color(0xFF4C566A)
                                                    )
                                                )
                                            }

                                            // Test Button
                                            FilledTonalButton(
                                                onClick = {
                                                    HapticHelper.vibrateButton(context, true, state.hapticIntensity)
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Vibration,
                                                    contentDescription = null,
                                                    tint = Color(0xFFEBCB8B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    "⚡ Probar Vibración Táctil Ahora",
                                                    color = Color(0xFFECEFF4),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // =========================================================
                        // TAB 3: SCRAPER DE CARÁTULAS Y MEDIOS
                        // =========================================================
                        3 -> {
                            ScraperSettingsSection(
                                context = context,
                                state = state,
                                onScrapeSelectedSystems = onScrapeSelectedSystems,
                                onCancelScraping = onCancelScraping,
                                onSkipScrapingStep = onSkipScrapingStep,
                                onSetScrapeIncludeBoxarts = onSetScrapeIncludeBoxarts,
                                onSetScrapeIncludeWheels = onSetScrapeIncludeWheels,
                                onSetScrapeIncludeVideos = onSetScrapeIncludeVideos,
                                onSetScrapeIncludeDescriptions = onSetScrapeIncludeDescriptions,
                                onSetScrapeIncludeBezels = onSetScrapeIncludeBezels,
                                onSetScraperFallbackRegion = onSetScraperFallbackRegion,
                                onSetScrapeOnlyMissingMedia = onSetScrapeOnlyMissingMedia,
                                onSetAutoAcceptRecommendedBoxart = onSetAutoAcceptRecommendedBoxart,
                                onSetAutoDownloadBoxart = onSetAutoDownloadBoxart,
                                onSetScrapeLanguage = onSetScrapeLanguage,
                                onClearIgnoredBoxartRoms = onClearIgnoredBoxartRoms,
                                onClearBoxartsForSystem = onClearBoxartsForSystem,
                                onClearAllBoxarts = onClearAllBoxarts,
                                onDismissScraperSummaryDialog = onDismissScraperSummaryDialog,
                                onRefreshRoms = onRefreshRoms
                            )
                        }

                        // =========================================================
                        // TAB 4: REGISTROS (LOGS) Y TELEMETRÍA
                        // =========================================================
                        4 -> {
                            LogsSettingsSection(
                                context = context,
                                state = state,
                                getNativeLogs = getNativeLogs,
                                onClearLogs = onClearLogs
                            )
                        }

                        // =========================================================
                        // TAB 5: SISTEMA Y CORES RETRO
                        // =========================================================
                        5 -> {
                            ConsolesRetroTabContent(
                                activeSubTab = activeSubTab,
                                state = state,
                                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                                onSelectActiveCore = onSelectActiveCore,
                                onDownloadCore = onDownloadCore,
                                onDeleteCoreClick = { coreToDelete = it },
                                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                                onSetSaturnLanguage = onSetSaturnLanguage,
                                onSetN3dsLanguage = onSetN3dsLanguage,
                                onSetPspLanguage = onSetPspLanguage,
                                onSetDreamcastRegion = onSetDreamcastRegion,
                                onSetDreamcastLanguage = onSetDreamcastLanguage,
                                onSetDreamcastBootToBios = onSetDreamcastBootToBios,
                                onNavigateToTab = { tab, subTab ->
                                    selectedTab = tab
                                    selectedSubTab = subTab
                                }
                            )
                        }

                        // TAB 6: TRUCOS Y TURBO
                        // =========================================================
                        6 -> {
                            when (activeSubTab) {
                                0 -> {
                                    // TURBO & REBOBINADO
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Velocidad Turbo: ${String.format("%.1f", state.turboMultiplier)}x", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEBCB8B))
                                            Slider(
                                                value = state.turboMultiplier,
                                                onValueChange = { onSetTurboMultiplier(it) },
                                                valueRange = 1.5f..4.0f,
                                                steps = 4,
                                                colors = SliderDefaults.colors(thumbColor = Color(0xFFEBCB8B), activeTrackColor = Color(0xFFEBCB8B))
                                            )

                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Velocidad Rebobinado: ${String.format("%.1f", state.rewindMultiplier)}x", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                                            Slider(
                                                value = state.rewindMultiplier,
                                                onValueChange = { onSetRewindMultiplier(it) },
                                                valueRange = 1.0f..3.0f,
                                                steps = 3,
                                                colors = SliderDefaults.colors(thumbColor = Color(0xFF88C0D0), activeTrackColor = Color(0xFF88C0D0))
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)
                                            Spacer(modifier = Modifier.height(8.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        "Rebobinado en sistemas 3D pesados",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFD8DEE9)
                                                    )
                                                    Text(
                                                        "N64, PSX, Saturn y Dreamcast. Desactivado por defecto para asegurar 60 FPS estables. En 3D cada captura guarda hasta ~16 MB de memoria RAM en tiempo real, lo que ralentiza la emulación en la mayoría de teléfonos.",
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF9CA3AF),
                                                        lineHeight = 15.sp
                                                    )
                                                }
                                                Switch(
                                                    checked = state.enableRewindHeavySystems,
                                                    onCheckedChange = { onToggleRewindHeavySystems(it) },
                                                    colors = SwitchDefaults.colors(
                                                        checkedThumbColor = Color(0xFF88C0D0),
                                                        checkedTrackColor = Color(0xFF88C0D0).copy(alpha = 0.5f)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    // LISTA DE TRUCOS
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Códigos GameShark / Game Genie", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 13.sp)
                                                Button(
                                                    onClick = { showAddCheatDialog = true },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF1E222A), modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Añadir", color = Color(0xFF1E222A), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                                }
                                            }

                                            if (state.cheats.isEmpty()) {
                                                Text("No hay trucos configurados para este juego.", fontSize = 10.sp, color = Color(0xFF6A738A))
                                            } else {
                                                state.cheats.forEach { cheat ->
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = Color(0xFF1E222A),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(6.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(cheat.name, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.sp)
                                                                Text("${cheat.type.label}: ${cheat.code}", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = Color(0xFFA3BE8C))
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Switch(
                                                                    checked = cheat.isEnabled,
                                                                    onCheckedChange = { onToggleCheat(cheat, it) },
                                                                    colors = SwitchDefaults.colors(
                                                                        checkedThumbColor = Color.White,
                                                                        checkedTrackColor = Color(0xFF88C0D0),
                                                                        uncheckedThumbColor = Color(0xFFD8DEE9),
                                                                        uncheckedTrackColor = Color(0xFF434C5E)
                                                                    )
                                                                )
                                                                IconButton(onClick = { cheatToDelete = cheat }, modifier = Modifier.size(24.dp)) {
                                                                    Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = Color(0xFFBF616A), modifier = Modifier.size(14.dp))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // =========================================================
                        // TAB 7: PERMISOS Y PRIVACIDAD
                        // =========================================================
                        7 -> {
                            val isInternetGranted = remember(permissionRefreshKey) {
                                ContextCompat.checkSelfPermission(context, Manifest.permission.INTERNET) == PackageManager.PERMISSION_GRANTED
                            }
                            val isNetworkStateGranted = remember(permissionRefreshKey) {
                                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_NETWORK_STATE) == PackageManager.PERMISSION_GRANTED
                            }
                            val isVibrateGranted = remember(permissionRefreshKey) {
                                ContextCompat.checkSelfPermission(context, Manifest.permission.VIBRATE) == PackageManager.PERMISSION_GRANTED
                            }
                            val isNotificationsGranted = remember(permissionRefreshKey) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                } else true
                            }
                            val persistedUrisCount = remember(
                                permissionRefreshKey,
                                state.selectedRomsRootPathUri,
                                state.selectedSecondaryRomsRootPathUri,
                                state.customSystemFolderUris,
                                state.selectedFolderUri,
                                state.selectedGbFolderUri,
                                state.selectedGbcFolderUri
                            ) {
                                try {
                                    context.contentResolver.persistedUriPermissions.count { it.isReadPermission }
                                } catch (_: Exception) {
                                    0
                                }
                            }
                            val hasFoldersConfigured = persistedUrisCount > 0 ||
                                state.selectedRomsRootPathUri != null ||
                                state.selectedSecondaryRomsRootPathUri != null ||
                                state.selectedFolderUri != null ||
                                state.selectedGbFolderUri != null ||
                                state.selectedGbcFolderUri != null ||
                                state.activeSystems.isNotEmpty() ||
                                state.customSystemFolderUris.isNotEmpty()

                            when (activeSubTab) {
                                0 -> {
                                    // ESTADO DE PERMISOS
                                    val isStorageGranted = remember(permissionRefreshKey) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            android.os.Environment.isExternalStorageManager()
                                        } else {
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                                        }
                                    }

                                    // Storage Access Card (Acceso a ROMs y datos)
                                    val storageBadgeColor = when {
                                        isStorageGranted -> Color(0xFFA3BE8C)
                                        hasFoldersConfigured -> Color(0xFF88C0D0)
                                        else -> Color(0xFFEBCB8B)
                                    }
                                    val storageBadgeBg = when {
                                        isStorageGranted -> Color(0x33A3BE8C)
                                        hasFoldersConfigured -> Color(0x3388C0D0)
                                        else -> Color(0x33EBCB8B)
                                    }
                                    val storageBadgeLabel = when {
                                        isStorageGranted -> "ACCESO TOTAL"
                                        hasFoldersConfigured -> "SAF ACTIVO"
                                        else -> "PENDIENTE"
                                    }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        if (isStorageGranted || hasFoldersConfigured) Icons.Default.Folder else Icons.Default.Warning,
                                                        contentDescription = null,
                                                        tint = storageBadgeColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Acceso a ROMs y Datos (Almacenamiento)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text(
                                                            when {
                                                                isStorageGranted -> "Lectura directa activa (ES-DE, SD externa, ISOs/CHD grandes)"
                                                                hasFoldersConfigured -> "Carpetas SAF activas. Acceso directo opcional para ES-DE o ISOs"
                                                                else -> "Configura carpetas SAF o concede acceso directo al almacenamiento"
                                                            },
                                                            fontSize = 9.sp,
                                                            color = Color(0xFFD8DEE9)
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    color = storageBadgeBg,
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, storageBadgeColor)
                                                ) {
                                                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (isStorageGranted || hasFoldersConfigured) Icons.Default.CheckCircle else Icons.Default.Warning,
                                                            contentDescription = null,
                                                            tint = storageBadgeColor,
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            storageBadgeLabel,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = storageBadgeColor,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            if (!isStorageGranted) {
                                                Button(
                                                    onClick = {
                                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                                            try {
                                                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                                                    data = Uri.parse("package:${context.packageName}")
                                                                }
                                                                context.startActivity(intent)
                                                            } catch (e: Exception) {
                                                                try {
                                                                    context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                                                } catch (_: Exception) {}
                                                            }
                                                        } else {
                                                            permissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = if (hasFoldersConfigured) Color(0xFF88C0D0) else Color(0xFFEBCB8B)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier.align(Alignment.End),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        if (hasFoldersConfigured) "Acceso Directo (Opcional)" else "Conceder Acceso a Archivos",
                                                        color = Color(0xFF1E222A),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Notifications Card (Android 13+ POST_NOTIFICATIONS)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            Icons.Default.Notifications,
                                                            contentDescription = null,
                                                            tint = if (isNotificationsGranted) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Column {
                                                            Text("Notificaciones (Android 13+)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                            Text("Muestra el progreso de descargas de carátulas y núcleos en 2º plano", fontSize = 9.sp, color = Color(0xFFD8DEE9))
                                                        }
                                                    }
                                                    Surface(
                                                        color = if (isNotificationsGranted) Color(0x33A3BE8C) else Color(0x33EBCB8B),
                                                        shape = RoundedCornerShape(4.dp),
                                                        border = BorderStroke(1.dp, if (isNotificationsGranted) Color(0xFFA3BE8C) else Color(0xFFEBCB8B))
                                                    ) {
                                                        Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                if (isNotificationsGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                                                contentDescription = null,
                                                                tint = if (isNotificationsGranted) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                                modifier = Modifier.size(10.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                if (isNotificationsGranted) "CONCEDIDO" else "PENDIENTE",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isNotificationsGranted) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }
                                                    }
                                                }

                                                if (!isNotificationsGranted) {
                                                    Button(
                                                        onClick = {
                                                            permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBCB8B)),
                                                        shape = RoundedCornerShape(6.dp),
                                                        modifier = Modifier.align(Alignment.End),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("Permitir Notificaciones", color = Color(0xFF1E222A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Internet Card
                                    val networkOk = isInternetGranted && isNetworkStateGranted
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Wifi, contentDescription = null, tint = if (networkOk) Color(0xFF88C0D0) else Color(0xFFBF616A), modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Descarga de Cores y Scraper (INTERNET)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text("Descarga desde Libretro Buildbot, The Bezel Project y carátulas", fontSize = 9.sp, color = Color(0xFFD8DEE9))
                                                    }
                                                }
                                                Surface(
                                                    color = if (networkOk) Color(0x33A3BE8C) else Color(0x33BF616A),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, if (networkOk) Color(0xFFA3BE8C) else Color(0xFFBF616A))
                                                ) {
                                                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (networkOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                                            contentDescription = null,
                                                            tint = if (networkOk) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            if (networkOk) "CONCEDIDO" else "DENEGADO",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (networkOk) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Battery Optimization Card (Permite Scraping en 2º plano)
                                    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
                                    val isBatteryIgnoring = remember(permissionRefreshKey) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                                        } else true
                                    }

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        if (isBatteryIgnoring) Icons.Default.Bolt else Icons.Default.Warning,
                                                        contentDescription = null,
                                                        tint = if (isBatteryIgnoring) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Optimización de Batería (Scraper 2º Plano)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text("Evita que Android pause descargas si se apaga la pantalla", fontSize = 9.sp, color = Color(0xFFD8DEE9))
                                                    }
                                                }
                                                Surface(
                                                    color = if (isBatteryIgnoring) Color(0x33A3BE8C) else Color(0x33EBCB8B),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, if (isBatteryIgnoring) Color(0xFFA3BE8C) else Color(0xFFEBCB8B))
                                                ) {
                                                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (isBatteryIgnoring) Icons.Default.CheckCircle else Icons.Default.Warning,
                                                            contentDescription = null,
                                                            tint = if (isBatteryIgnoring) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            if (isBatteryIgnoring) "SIN RESTRICCIÓN" else "OPTIMIZADO",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isBatteryIgnoring) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            if (!isBatteryIgnoring) {
                                                Button(
                                                    onClick = {
                                                        try {
                                                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                                                data = Uri.parse("package:${context.packageName}")
                                                            }
                                                            context.startActivity(intent)
                                                        } catch (e: Exception) {
                                                            try {
                                                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                                            } catch (_: Exception) {}
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEBCB8B)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier.align(Alignment.End),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Desactivar Restricción", color = Color(0xFF1E222A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    // Vibración Card
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Vibration, contentDescription = null, tint = if (isVibrateGranted) Color(0xFFEBCB8B) else Color(0xFFBF616A), modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Respuesta Háptica (VIBRATE)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text("Vibración táctil al pulsar botones virtuales", fontSize = 9.sp, color = Color(0xFFD8DEE9))
                                                    }
                                                }
                                                Surface(
                                                    color = if (isVibrateGranted) Color(0x33A3BE8C) else Color(0x33BF616A),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, if (isVibrateGranted) Color(0xFFA3BE8C) else Color(0xFFBF616A))
                                                ) {
                                                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (isVibrateGranted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                                            contentDescription = null,
                                                            tint = if (isVibrateGranted) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            if (isVibrateGranted) "CONCEDIDO" else "NO DISPONIBLE",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isVibrateGranted) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // SAF Storage Card
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Folder, contentDescription = null, tint = if (hasFoldersConfigured) Color(0xFFA3BE8C) else Color(0xFFEBCB8B), modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Carpetas Autorizadas (SAF / Storage)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text(
                                                            if (persistedUrisCount > 0)
                                                                "$persistedUrisCount permiso(s) persistente(s) de carpeta activos"
                                                            else
                                                                "Selecciona tus carpetas de ROMs y BIOS en la pestaña Rutas",
                                                            fontSize = 9.sp,
                                                            color = Color(0xFFD8DEE9)
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    color = if (hasFoldersConfigured) Color(0x33A3BE8C) else Color(0x33EBCB8B),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, if (hasFoldersConfigured) Color(0xFFA3BE8C) else Color(0xFFEBCB8B))
                                                ) {
                                                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (hasFoldersConfigured) Icons.Default.CheckCircle else Icons.Default.Info,
                                                            contentDescription = null,
                                                            tint = if (hasFoldersConfigured) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            when {
                                                                persistedUrisCount > 0 -> "$persistedUrisCount CARPETAS"
                                                                hasFoldersConfigured -> "CONFIGURADO"
                                                                else -> "SIN CARPETAS"
                                                            },
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (hasFoldersConfigured) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Gamepad Card
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFFB48EAD), modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column {
                                                        Text("Mandos Físicos (InputDevice / Gamepad)", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 12.sp)
                                                        Text("Bluetooth, USB, Odín, Retroid, Xbox, PS", fontSize = 9.sp, color = Color(0xFFD8DEE9))
                                                    }
                                                }
                                                Surface(
                                                    color = if (state.isGamepadConnected) Color(0x33A3BE8C) else Color(0x335E81AC),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(1.dp, if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFF5E81AC))
                                                ) {
                                                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            if (state.isGamepadConnected) Icons.Default.CheckCircle else Icons.Default.Info,
                                                            contentDescription = null,
                                                            tint = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            if (state.isGamepadConnected) "CONECTADO" else "LISTO",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Action button to open settings
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD8DEE9)),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Abrir Ajustes de la App en Android", fontSize = 11.sp)
                                    }
                                }

                                1 -> {
                                    // EXPLICACIÓN CLARA SAF & PERMISOS ANDROID
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF88C0D0))
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Cómo funcionan los permisos en Android", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 12.sp)
                                            }

                                            Text(
                                                text = "Por defecto la app funciona de forma segura eligiendo carpetas individuales con SAF, por lo que en los ajustes básicos de Android puede figurar sin permisos de almacenamiento general.",
                                                fontSize = 11.sp,
                                                color = Color(0xFFECEFF4),
                                                lineHeight = 15.sp
                                            )

                                            Surface(
                                                color = Color(0xFF1E222A),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text("🔒 1. Carpetas SAF vs Acceso Directo:", fontWeight = FontWeight.Bold, color = Color(0xFFA3BE8C), fontSize = 10.sp)
                                                    Text("SAF basta para la mayoría de consolas. El permiso opcional de acceso total solo hace falta si lanzas juegos desde frontends externos (ES-DE) o lees discos grandes (.iso/.chd) directo desde SD.", fontSize = 10.sp, color = Color(0xFFD8DEE9))

                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text("🔔 2. Notificaciones y Batería:", fontWeight = FontWeight.Bold, color = Color(0xFFEBCB8B), fontSize = 10.sp)
                                                    Text("En Android 13+, Notificaciones permite ver el progreso del scraper. Quitar la optimización de batería evita que Android corte descargas largas con la pantalla apagada.", fontSize = 10.sp, color = Color(0xFFD8DEE9))

                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text("⚡ 3. Red y Vibración automáticos:", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 10.sp)
                                                    Text("Internet (para descargar núcleos Libretro, carátulas y bezels) y Vibración se conceden automáticamente al instalar la app.", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // =========================================================
                        // TAB 8: RETROACHIEVEMENTS (LOGROS)
                        // =========================================================
                        8 -> {
                            RetroAchievementsSettingsSection(
                                state = state,
                                activeSubTab = activeSubTab,
                                onSetRaEnabled = onSetRaEnabled,
                                onSetRaHardcoreMode = onSetRaHardcoreMode,
                                onLoginRa = onLoginRa,
                                onLogoutRa = onLogoutRa,
                                onRefreshCurrentGameAchievements = onRefreshCurrentGameAchievements,
                                onClearRaUnlockedHistory = onClearRaUnlockedHistory
                            )
                        }
                    }
                }
            }
        }
    }

    // Diálogo de progreso al sincronizar logos y fondos
    if (state.isDownloadingLogos) {
        LogosDownloadProgressDialog(state = state)
    }

    // Add Cheat Dialog
    if (showAddCheatDialog) {
        var cheatName by remember { mutableStateOf("") }
        var cheatCode by remember { mutableStateOf("") }
        var cheatType by remember { mutableStateOf(CheatType.GAMESHARK) }

        AlertDialog(
            onDismissRequest = { showAddCheatDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Extension, contentDescription = null, tint = Color(0xFF88C0D0))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Añadir Truco", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 15.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Introduce la descripción y el código de GameShark o Game Genie:", fontSize = 11.sp, color = Color(0xFFD8DEE9))

                    OutlinedTextField(
                        value = cheatName,
                        onValueChange = { cheatName = it },
                        label = { Text("Nombre / Descripción", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF88C0D0),
                            unfocusedBorderColor = Color(0xFF4C566A),
                            focusedTextColor = Color(0xFFECEFF4),
                            unfocusedTextColor = Color(0xFFECEFF4)
                        ),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = cheatCode,
                        onValueChange = { cheatCode = it.uppercase() },
                        label = { Text("Código (ej. 01FF16D0)", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF88C0D0),
                            unfocusedBorderColor = Color(0xFF4C566A),
                            focusedTextColor = Color(0xFFECEFF4),
                            unfocusedTextColor = Color(0xFFECEFF4)
                        ),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CheatType.entries.forEach { type ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { cheatType = type }
                                    .background(if (cheatType == type) Color(0xFF3B4252) else Color.Transparent, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                RadioButton(
                                    selected = cheatType == type,
                                    onClick = { cheatType = type },
                                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0))
                                )
                                Text(type.label, color = Color(0xFFECEFF4), fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cheatCode.isNotBlank()) {
                            val name = cheatName.ifBlank { "Truco ${cheatCode.take(8)}" }
                            onAddCheat(name, cheatCode.trim(), cheatType)
                            showAddCheatDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                    enabled = cheatCode.isNotBlank()
                ) {
                    Text("Guardar", color = Color(0xFF1E222A), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCheatDialog = false }) {
                    Text("Cancelar", color = Color(0xFFD8DEE9), fontSize = 11.sp)
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    // Modal Dialogs triggered from Settings
    if (showKeyMapDialog) {
        KeyMappingDialog(
            menuButtonKeyCode = menuButtonKeyCode,
            onSetMenuButton = onSetMenuButton,
            onDismiss = { showKeyMapDialog = false },
            onSaveMapping = onSaveKeyMapping,
            onResetDefaults = onResetKeyMappings
        )
    }

    if (showLogsDialog) {
        LogsViewerDialog(
            nativeLogs = getNativeLogs(),
            onDismiss = { showLogsDialog = false },
            onCopyLogs = { TelemetryLogger.copyToClipboard(context, getNativeLogs()) },
            onShareTelegram = { TelemetryLogger.shareToTelegramOrApps(context, getNativeLogs()) },
            onClearLogs = { onClearLogs() }
        )
    }

    // DIÁLOGO DE CONFIRMACIÓN PARA BORRAR NÚCLEO
    if (coreToDelete != null) {
        val core = coreToDelete!!
        AlertDialog(
            onDismissRequest = { coreToDelete = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFBF616A))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("¿Borrar núcleo '${core.displayName}'?", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 14.sp)
                }
            },
            text = {
                Text(
                    "Esta acción eliminará el archivo binario del núcleo (${core.fileName}) del almacenamiento del dispositivo.",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val fileName = core.fileName
                        coreToDelete = null
                        onDeleteCore(fileName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                ) {
                    Text("Borrar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { coreToDelete = null }) {
                    Text("Cancelar", color = Color(0xFFECEFF4), fontSize = 11.sp)
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    // DIÁLOGO DE CONFIRMACIÓN PARA BORRAR TRUCO
    if (cheatToDelete != null) {
        val cheat = cheatToDelete!!
        AlertDialog(
            onDismissRequest = { cheatToDelete = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFBF616A))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("¿Eliminar truco?", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 14.sp)
                }
            },
            text = {
                Text(
                    "¿Deseas eliminar el truco '${cheat.name}' (${cheat.code})?",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val c = cheat
                        cheatToDelete = null
                        onRemoveCheat(c)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                ) {
                    Text("Eliminar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { cheatToDelete = null }) {
                    Text("Cancelar", color = Color(0xFFECEFF4), fontSize = 11.sp)
                }
            },
            containerColor = Color(0xFF2E3440)
        )
    }

    if (showBackgroundPickerDialog) {
        val availableBgs = remember(state.downloadedLogosCount, state.boxartRefreshTick) {
            BoxartManager.getAvailableBackgroundFiles(context)
        }
        var selectedBgCandidate by remember {
            mutableStateOf(if (state.customBackgroundFileName.isBlank()) "AUTO" else state.customBackgroundFileName)
        }

        val bgConfig = LocalConfiguration.current
        val isBgLandscape = bgConfig.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            bgConfig.screenWidthDp > bgConfig.screenHeightDp
        val bgListMaxHeight = (bgConfig.screenHeightDp * 0.52f).dp.coerceIn(150.dp, 420.dp)

        AlertDialog(
            onDismissRequest = { showBackgroundPickerDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(if (isBgLandscape) 0.84f else 0.94f)
                .widthIn(max = 600.dp),
            containerColor = Color(0xFF2E3440),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Selector de Fondos",
                        color = Color(0xFFECEFF4),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = bgListMaxHeight)
                ) {
                    Text(
                        text = "Toca un fondo para seleccionarlo y pulsa 'Aplicar'. Admite imágenes (PNG, JPG, WEBP) y videos animados en bucle continuo (MP4, WEBM).",
                        fontSize = 11.sp,
                        color = Color(0xFFD8DEE9),
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            val isCandidate = selectedBgCandidate == "AUTO"
                            val isCurrentlyActive = state.customBackgroundFileName == "AUTO" || state.customBackgroundFileName.isBlank()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedBgCandidate = "AUTO" },
                                color = if (isCandidate) Color(0xFF434C5E) else Color(0xFF3B4252),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    if (isCandidate) 2.dp else 0.5.dp,
                                    if (isCandidate) Color(0xFF88C0D0) else Color(0xFF4C566A)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        RadioButton(
                                            selected = isCandidate,
                                            onClick = { selectedBgCandidate = "AUTO" },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = Color(0xFF88C0D0),
                                                unselectedColor = Color(0xFF4C566A)
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = null,
                                            tint = Color(0xFFA3BE8C),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Automático (Por Consola Retro)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFECEFF4)
                                            )
                                            Text(
                                                text = "Cambia según la consola retro en la biblioteca",
                                                fontSize = 10.sp,
                                                color = Color(0xFFD8DEE9)
                                            )
                                        }
                                    }
                                    if (isCurrentlyActive) {
                                        Surface(
                                            color = Color(0xFFA3BE8C).copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "ACTIVO",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFA3BE8C),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(availableBgs) { bgFile ->
                            val isCandidate = selectedBgCandidate.equals(bgFile.name, ignoreCase = true)
                            val isCurrentlyActive = state.customBackgroundFileName.equals(bgFile.name, ignoreCase = true)
                            val isVideo = BoxartManager.isVideoFile(bgFile)
                            val fileSizeKb = bgFile.length() / 1024L
                            val sizeStr = if (fileSizeKb > 1024L) "${fileSizeKb / 1024L} MB" else "$fileSizeKb KB"

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedBgCandidate = bgFile.name },
                                color = if (isCandidate) Color(0xFF434C5E) else Color(0xFF3B4252),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    if (isCandidate) 2.dp else 0.5.dp,
                                    if (isCandidate) (if (isVideo) Color(0xFF8FBCBB) else Color(0xFF88C0D0)) else Color(0xFF4C566A)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        RadioButton(
                                            selected = isCandidate,
                                            onClick = { selectedBgCandidate = bgFile.name },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = if (isVideo) Color(0xFF8FBCBB) else Color(0xFF88C0D0),
                                                unselectedColor = Color(0xFF4C566A)
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (isVideo) Icons.Default.Videocam else Icons.Default.Image,
                                            contentDescription = null,
                                            tint = if (isVideo) Color(0xFF8FBCBB) else Color(0xFF81A1C1),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = bgFile.name,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isCandidate) FontWeight.Bold else FontWeight.Medium,
                                                    color = Color(0xFFECEFF4),
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    color = if (isVideo) Color(0xFF8FBCBB).copy(alpha = 0.25f) else Color(0xFF81A1C1).copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = if (isVideo) "VIDEO" else "IMAGEN",
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isVideo) Color(0xFF8FBCBB) else Color(0xFF81A1C1),
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = sizeStr,
                                                fontSize = 10.sp,
                                                color = Color(0xFFD8DEE9)
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isCurrentlyActive) {
                                            Surface(
                                                color = Color(0xFFA3BE8C).copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "ACTIVO",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFA3BE8C),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                onDeleteCustomBackground(bgFile.name) { success ->
                                                    Toast.makeText(context, if (success) "Fondo eliminado" else "No se pudo eliminar", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Eliminar",
                                                tint = Color(0xFFBF616A),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            customBackgroundPickerLauncher.launch(arrayOf("image/*", "video/*"))
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFECEFF4)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Añadir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            onSetCustomBackgroundFileName(selectedBgCandidate)
                            showBackgroundPickerDialog = false
                            val msg = if (selectedBgCandidate == "AUTO") {
                                "Fondo configurado en Automático (por consola)"
                            } else {
                                "Fondo aplicado: $selectedBgCandidate"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF88C0D0),
                            contentColor = Color(0xFF2E3440)
                        ),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aplicar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBackgroundPickerDialog = false }
                ) {
                    Text("Cancelar", color = Color(0xFFD8DEE9), fontSize = 12.sp)
                }
            }
        )
    }
}

@Composable
private fun ConsolesRetroTabContent(
    activeSubTab: Int,
    state: EmulatorState,
    onSetCpuOverclockForSystem: (String, Float) -> Unit,
    onSetPreferredCoreForSystem: (String, LocalCoreItem) -> Unit,
    onSelectActiveCore: (LocalCoreItem) -> Unit,
    onDownloadCore: (CoreDownloadOption) -> Unit,
    onDeleteCoreClick: (LocalCoreItem) -> Unit,
    onSetCoreResolutionScaleForSystem: (String, Int) -> Unit = { _, _ -> },
    onSetSaturnLanguage: (String) -> Unit = {},
    onSetN3dsLanguage: (String) -> Unit = {},
    onSetPspLanguage: (String) -> Unit = {},
    onSetDreamcastRegion: (String) -> Unit = {},
    onSetDreamcastLanguage: (String) -> Unit = {},
    onSetDreamcastBootToBios: (Boolean) -> Unit = {},
    onNavigateToTab: (Int, Int) -> Unit = { _, _ -> }
) {
    when (activeSubTab) {
        0 -> {
            // 🔴 NINTENDO NES / FAMICOM
            SystemRetroSettingsSection(
                systemTitle = "Nintendo NES / Famicom",
                systemTag = "NES",
                cpuSpec = "Ricoh 2A03 (8-bit) • 1.79 MHz (NTSC) / 1.66 MHz (PAL)",
                nominalMhz = 1.79f,
                currentOverclock = state.cpuOverclockNes,
                preferredCoreFile = state.preferredNesCoreFile,
                accentColor = Color(0xFFE53935),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("fceumm") || n.contains("nestopia") || n.contains("mesen") || n.contains("quicknes")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("fceumm") || n.contains("nestopia") || n.contains("mesen") || n.contains("quicknes")
                }
            )
        }
        1 -> {
            // 🎮 GAME BOY (GB)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo Game Boy (GB)",
                systemTag = "GB",
                cpuSpec = "Sharp LR35902 (8-bit) • 4.19 MHz base",
                nominalMhz = 4.19f,
                currentOverclock = state.cpuOverclockGb,
                preferredCoreFile = state.preferredGbCoreFile,
                accentColor = Color(0xFF4C566A),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("gambatte") || n.contains("gearboy") || n.contains("sameboy") || n.contains("tgbdual")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("gambatte") || n.contains("gearboy") || n.contains("sameboy")
                }
            )
        }
        2 -> {
            // 🌈 GAME BOY COLOR (GBC)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo Game Boy Color (GBC)",
                systemTag = "GBC",
                cpuSpec = "Sharp LR35902 Dual Speed • 8.38 MHz base",
                nominalMhz = 8.38f,
                currentOverclock = state.cpuOverclockGbc,
                preferredCoreFile = state.preferredGbcCoreFile,
                accentColor = Color(0xFFBF616A),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("gambatte") || n.contains("gearboy") || n.contains("sameboy")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("gambatte") || n.contains("gearboy") || n.contains("sameboy")
                }
            )
        }
        3 -> {
            // 🟣 GAME BOY ADVANCE (GBA)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo Game Boy Advance (GBA)",
                systemTag = "GBA",
                cpuSpec = "ARM7TDMI 32-bit RISC @ 16.78 MHz + Z80 coprocessor",
                nominalMhz = 16.78f,
                currentOverclock = state.cpuOverclockGba,
                preferredCoreFile = state.preferredGbaCoreFile,
                accentColor = Color(0xFF8E24AA),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("mgba") || n.contains("vba") || n.contains("gpsp") || n.contains("meteor")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("mgba") || n.contains("vba") || n.contains("gpsp")
                }
            )
        }
        4 -> {
            // 🕹️ SUPER NINTENDO (SNES)
            SystemRetroSettingsSection(
                systemTitle = "Super Nintendo (SNES)",
                systemTag = "SNES",
                cpuSpec = "Ricoh 5A22 (16-bit 65C816) • 3.58 MHz base",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSnes,
                preferredCoreFile = state.preferredSnesCoreFile,
                accentColor = Color(0xFF5E81AC),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("snes") || n.contains("bsnes")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("snes") || n.contains("bsnes")
                }
            )
        }
        5 -> {
            // 📀 SNES MSU-1
            SystemRetroSettingsSection(
                systemTitle = "Super Nintendo MSU-1 (CD Audio/Video)",
                systemTag = "snes_msu1",
                cpuSpec = "Ricoh 5A22 + MSU-1 Co-Processor (Audio CD PCM + FMV)",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSnesMsu1,
                preferredCoreFile = state.preferredSnesMsu1CoreFile,
                accentColor = Color(0xFF88C0D0),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("bsnes") || n.contains("snes9x") || n.contains("snes")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("bsnes") || n.contains("snes9x") || n.contains("snes")
                }
            )
        }
        6 -> {
            // 🕹️ SEGA SG-1000 (GEARSYSTEM / GENESIS PLUS GX)
            SystemRetroSettingsSection(
                systemTitle = "Sega SG-1000",
                systemTag = "SG1000",
                cpuSpec = "Zilog Z80A (8-bit) • 3.58 MHz • Texas Instruments TMS9918A VDP",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSegaSg1000,
                preferredCoreFile = state.preferredSg1000CoreFile,
                accentColor = Color(0xFFE06C75),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("gearsystem") || n.contains("genesis") || n.contains("picodrive") || n.contains("sg1000")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("gearsystem") || n.contains("genesis") || n.contains("picodrive") || n.contains("sg-1000") || n.contains("sg1000")
                }
            )
        }
        7 -> {
            // 📺 SEGA MASTER SYSTEM (SMS)
            SystemRetroSettingsSection(
                systemTitle = "Sega Master System",
                systemTag = "SMS",
                cpuSpec = "Zilog Z80A (8-bit) • 3.58 MHz base",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSegaMasterSystem,
                preferredCoreFile = state.preferredMasterSystemCoreFile,
                accentColor = Color(0xFF0077EE),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("gearsystem") || n.contains("genesis") || n.contains("picodrive") || n.contains("sms")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("gearsystem") || n.contains("genesis") || n.contains("picodrive")
                }
            )
        }
        8 -> {
            // 👾 SEGA GAME GEAR (GG)
            SystemRetroSettingsSection(
                systemTitle = "Sega Game Gear",
                systemTag = "GG",
                cpuSpec = "Zilog Z80A (8-bit) • 3.58 MHz base",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSegaGameGear,
                preferredCoreFile = state.preferredGameGearCoreFile,
                accentColor = Color(0xFF00A2FF),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("gearsystem") || n.contains("genesis") || n.contains("picodrive") || n.contains("gear")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("gearsystem") || n.contains("genesis") || n.contains("picodrive")
                }
            )
        }
        9 -> {
            // ⚡ SEGA MEGA DRIVE / GENESIS (MD)
            SystemRetroSettingsSection(
                systemTitle = "Sega Mega Drive / Genesis",
                systemTag = "MD",
                cpuSpec = "Motorola 68000 @ 7.67 MHz + Z80 @ 3.58 MHz",
                nominalMhz = 7.67f,
                currentOverclock = state.cpuOverclockSegaGenesis,
                preferredCoreFile = state.preferredGenesisCoreFile,
                accentColor = Color(0xFF0066CC),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("genesis") || n.contains("picodrive") || n.contains("gx")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("genesis") || n.contains("picodrive")
                }
            )
        }
        10 -> {
            // 🌟 SEGA 32X
            SystemRetroSettingsSection(
                systemTitle = "Sega 32X (Genesis 32X / Mega Drive 32X)",
                systemTag = "32X",
                cpuSpec = "Dual Hitachi SH-2 32-bit RISC @ 23.01 MHz + M68000 @ 7.67 MHz",
                nominalMhz = 23.01f,
                currentOverclock = state.cpuOverclock32x,
                preferredCoreFile = state.preferred32xCoreFile,
                accentColor = Color(0xFFE04040),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("picodrive") || n.contains("32x")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("picodrive") || n.contains("32x")
                }
            )
        }
        11 -> {
            // 💿 SEGA CD / MEGA CD (SEGACD)
            SystemRetroSettingsSection(
                systemTitle = "Sega CD / Mega CD",
                systemTag = "SEGACD",
                cpuSpec = "Motorola 68000 @ 12.5 MHz + ASIC Graphics & CD-ROM Subsystem",
                nominalMhz = 12.5f,
                currentOverclock = state.cpuOverclockSegaCd,
                preferredCoreFile = state.preferredSegaCdCoreFile,
                accentColor = Color(0xFF1565C0),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("genesis") || n.contains("picodrive") || n.contains("gx") || n.contains("segacd")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("genesis") || n.contains("picodrive") || n.contains("segacd")
                }
            )
        }
        12 -> {
            // 🏎️ NEC PC ENGINE / TURBOGRAFX-16 (PCE)
            SystemRetroSettingsSection(
                systemTitle = "NEC PC Engine / TurboGrafx-16",
                systemTag = "PCE",
                cpuSpec = "HuC6280 (8-bit) • 7.16 MHz base",
                nominalMhz = 7.16f,
                currentOverclock = state.cpuOverclockPce,
                preferredCoreFile = state.preferredPceCoreFile,
                accentColor = Color(0xFFFF7043),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("pce") || n.contains("mednafen_pce")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("pce") || n.contains("mednafen_pce")
                }
            )
        }
        13 -> {
            // 🚀 NEC PC ENGINE SUPERGRAFX (SGX)
            SystemRetroSettingsSection(
                systemTitle = "NEC PC Engine SuperGrafx",
                systemTag = "SGX",
                cpuSpec = "HuC6280 (8-bit) Dual-VDC • 7.16 MHz base",
                nominalMhz = 7.16f,
                currentOverclock = state.cpuOverclockSgx,
                preferredCoreFile = state.preferredSgxCoreFile,
                accentColor = Color(0xFF26A69A),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("supergrafx") || n.contains("pce")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("supergrafx") || n.contains("pce")
                }
            )
        }
        14 -> {
            // 💎 SNK NEO GEO POCKET (NGP)
            SystemRetroSettingsSection(
                systemTitle = "SNK Neo Geo Pocket",
                systemTag = "NGP",
                cpuSpec = "Toshiba TLCS-900H (16-bit) • 6.14 MHz base",
                nominalMhz = 6.14f,
                currentOverclock = state.cpuOverclockNgp,
                preferredCoreFile = state.preferredNgpCoreFile,
                accentColor = Color(0xFF42A5F5),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("ngp") || n.contains("mednafen_ngp")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("ngp") || n.contains("mednafen_ngp")
                }
            )
        }
        15 -> {
            // 💎 SNK NEO GEO POCKET COLOR (NGPC)
            SystemRetroSettingsSection(
                systemTitle = "SNK Neo Geo Pocket Color",
                systemTag = "NGPC",
                cpuSpec = "Toshiba TLCS-900H (16-bit) • 6.14 MHz base",
                nominalMhz = 6.14f,
                currentOverclock = state.cpuOverclockNgpc,
                preferredCoreFile = state.preferredNgpcCoreFile,
                accentColor = Color(0xFF00B0FF),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("ngp") || n.contains("mednafen_ngp")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("ngp") || n.contains("mednafen_ngp")
                }
            )
        }
        16 -> {
            // 🦢 BANDAI WONDERSWAN (WS)
            SystemRetroSettingsSection(
                systemTitle = "Bandai WonderSwan",
                systemTag = "WS",
                cpuSpec = "NEC V30 MZ (16-bit) • 3.072 MHz base",
                nominalMhz = 3.072f,
                currentOverclock = state.cpuOverclockWs,
                preferredCoreFile = state.preferredWsCoreFile,
                accentColor = Color(0xFF78909C),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("wswan") || n.contains("mednafen_wswan")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("wswan") || n.contains("mednafen_wswan")
                }
            )
        }
        17 -> {
            // 🌈 BANDAI WONDERSWAN COLOR (WSC)
            SystemRetroSettingsSection(
                systemTitle = "Bandai WonderSwan Color",
                systemTag = "WSC",
                cpuSpec = "NEC V30 MZ (16-bit) • 3.072 MHz base",
                nominalMhz = 3.072f,
                currentOverclock = state.cpuOverclockWsc,
                preferredCoreFile = state.preferredWscCoreFile,
                accentColor = Color(0xFFAB47BC),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("wswan") || n.contains("mednafen_wswan")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("wswan") || n.contains("mednafen_wswan")
                }
            )
        }
        18 -> {
            // 🕹️ ATARI 2600 (STELLA)
            SystemRetroSettingsSection(
                systemTitle = "Atari 2600 (VCS)",
                systemTag = "ATARI2600",
                cpuSpec = "MOS Technology 6507 • 1.19 MHz base",
                nominalMhz = 1.19f,
                currentOverclock = state.cpuOverclockAtari2600,
                preferredCoreFile = state.preferredAtari2600CoreFile,
                accentColor = Color(0xFFD84315),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("stella") || n.contains("2600")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("stella") || n.contains("2600")
                }
            )
        }
        19 -> {
            // 🕹️ ATARI 5200 (ATARI800 / A5200)
            SystemRetroSettingsSection(
                systemTitle = "Atari 5200 SuperSystem",
                systemTag = "ATARI5200",
                cpuSpec = "Custom MOS 6502C 'Sally' • 1.79 MHz base",
                nominalMhz = 1.79f,
                currentOverclock = state.cpuOverclockAtari5200,
                preferredCoreFile = state.preferredAtari5200CoreFile,
                accentColor = Color(0xFFBF360C),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("a5200") || n.contains("atari800") || n.contains("5200")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("a5200") || n.contains("atari800") || n.contains("5200")
                }
            )
        }
        20 -> {
            // 🕹️ ATARI 7800 (PROSYSTEM)
            SystemRetroSettingsSection(
                systemTitle = "Atari 7800 ProSystem",
                systemTag = "ATARI7800",
                cpuSpec = "Custom Atari SALLY 6502 • 1.79 MHz base",
                nominalMhz = 1.79f,
                currentOverclock = state.cpuOverclockAtari7800,
                preferredCoreFile = state.preferredAtari7800CoreFile,
                accentColor = Color(0xFFE64A19),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("prosystem") || n.contains("7800")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("prosystem") || n.contains("7800")
                }
            )
        }
        21 -> {
            // 🐱 ATARI LYNX (HANDY / BEETLE LYNX)
            SystemRetroSettingsSection(
                systemTitle = "Atari Lynx",
                systemTag = "ATARILYNX",
                cpuSpec = "Mikey (Custom 65SC02) • 16.0 MHz base",
                nominalMhz = 16.0f,
                currentOverclock = state.cpuOverclockAtariLynx,
                preferredCoreFile = state.preferredAtariLynxCoreFile,
                accentColor = Color(0xFFFF8F00),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("handy") || n.contains("beetle_lynx") || n.contains("mednafen_lynx") || n.contains("lynx")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("handy") || n.contains("beetle_lynx") || n.contains("mednafen_lynx") || n.contains("lynx")
                }
            )
        }
        22 -> {
            // 🕹️ CAPCOM CPS1 (FINALBURN NEO)
            SystemRetroSettingsSection(
                systemTitle = "Capcom CPS1",
                systemTag = "CPS1",
                cpuSpec = "Motorola 68000 • 10.0 MHz base",
                nominalMhz = 10.0f,
                currentOverclock = state.cpuOverclockCps1,
                preferredCoreFile = state.preferredCps1CoreFile,
                accentColor = Color(0xFFE53935),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("fbneo") || n.contains("fbalpha")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("fbneo") || n.contains("fbalpha")
                }
            )
        }
        23 -> {
            // 🕹️ CAPCOM CPS2 (FINALBURN NEO)
            SystemRetroSettingsSection(
                systemTitle = "Capcom CPS2",
                systemTag = "CPS2",
                cpuSpec = "Motorola 68000 • 16.0 MHz base",
                nominalMhz = 16.0f,
                currentOverclock = state.cpuOverclockCps2,
                preferredCoreFile = state.preferredCps2CoreFile,
                accentColor = Color(0xFF1E88E5),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("fbneo") || n.contains("fbalpha")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("fbneo") || n.contains("fbalpha")
                }
            )
        }
        24 -> {
            // 🕹️ CAPCOM CPS3 (FINALBURN NEO)
            SystemRetroSettingsSection(
                systemTitle = "Capcom CPS3",
                systemTag = "CPS3",
                cpuSpec = "Hitachi SH-2 • 25.0 MHz base",
                nominalMhz = 25.0f,
                currentOverclock = state.cpuOverclockCps3,
                preferredCoreFile = state.preferredCps3CoreFile,
                accentColor = Color(0xFF8E24AA),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("fbneo") || n.contains("fbalpha")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("fbneo") || n.contains("fbalpha")
                }
            )
        }
        25 -> {
            // 🎮 SONY PLAYSTATION (SWANSTATION)
            SystemRetroSettingsSection(
                systemTitle = "Sony PlayStation",
                systemTag = "PSX",
                cpuSpec = "MIPS R3000A (32-bit RISC) • 33.8688 MHz • GPU 3D Geometry Transformation Engine (GTE)",
                nominalMhz = 33.87f,
                currentOverclock = state.cpuOverclockPsx,
                preferredCoreFile = state.preferredPsxCoreFile,
                accentColor = Color(0xFF003791),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("swanstation") || n.contains("duckstation") || n.contains("pcsx") || n.contains("beetle_psx") || n.contains("mednafen_psx") || (n.contains("psx") && !n.contains("pce") && !n.contains("wswan") && !n.contains("ngp") && !n.contains("vb") && !n.contains("saturn") && !n.contains("supergrafx"))
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("swanstation") || n.contains("duckstation") || n.contains("pcsx") || n.contains("beetle_psx") || n.contains("mednafen_psx") || (n.contains("psx") && !n.contains("pce") && !n.contains("wswan") && !n.contains("ngp") && !n.contains("vb") && !n.contains("saturn") && !n.contains("supergrafx"))
                }
            )
        }
        26 -> {
            // 🌀 SEGA DREAMCAST (FLYCAST)
            SystemRetroSettingsSection(
                systemTitle = "Sega Dreamcast",
                systemTag = "DREAMCAST",
                cpuSpec = "Hitachi SH-4 (200 MHz RISC) • PowerVR2 CLX2 GPU (100 MHz) • Yamaha AICA SPU (67 MHz)",
                nominalMhz = 200.0f,
                currentOverclock = state.cpuOverclockDreamcast,
                preferredCoreFile = state.preferredDreamcastCoreFile,
                accentColor = Color(0xFF1C3B87),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("flycast") || n.contains("reicast") || n.contains("redream") || n.contains("dreamcast")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("flycast") || n.contains("reicast") || n.contains("redream") || n.contains("dreamcast")
                }
            )

            // 🌀 INTRO ORIGINAL DE SEGA DREAMCAST (BIOS BOOT ANIMATION)
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1C3B87).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("dreamcast_bios_intro_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Text(text = "🌀", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Animación Intro Original (Boot to BIOS)",
                                    color = Color(0xFFECEFF4),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (state.dreamcastBootToBios) "Activada (Espiral y Chime original)" else "Desactivada (Arranque rápido)",
                                    color = if (state.dreamcastBootToBios) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = state.dreamcastBootToBios,
                            onCheckedChange = { onSetDreamcastBootToBios(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF88C0D0),
                                uncheckedThumbColor = Color(0xFFD8DEE9),
                                uncheckedTrackColor = Color(0xFF4C566A)
                            ),
                            modifier = Modifier.testTag("dreamcast_boot_to_bios_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Color(0xFF1E222A),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "ℹ️ Requisitos de BIOS para la intro:",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF88C0D0),
                                fontSize = 11.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "• Para ver la intro con la espiral animada y el chime de inicio, se necesitan los archivos reales de BIOS:\n   - dc_boot.bin (Boot ROM, 2.097.152 bytes / 2 MB)\n   - dc_flash.bin (Flash NVRAM, 131.072 bytes / 128 KB)\n• Deben colocarse en la carpeta 'dc/' de tu directorio de BIOS o sistema (/system/dc/).\n• Si no están presentes, Flycast usa la BIOS HLE interna (arranca los juegos directamente sin la intro).",
                                color = Color(0xFFD8DEE9),
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            // 🌐 REGIÓN E IDIOMA DE SEGA DREAMCAST
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1C3B87).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("dreamcast_region_lang_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌐", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Región e Idioma de Sega Dreamcast",
                            color = Color(0xFFECEFF4),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Configura la región geográfica emulada (PAL/NTSC) y el idioma nativo de la BIOS y juegos multilingües en Flycast.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // SELECTOR DE REGIÓN
                    Text(
                        text = "Región de la Consola:",
                        color = Color(0xFF81A1C1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    val dreamcastRegions = listOf(
                        "Default" to "🌐 Detección Automática (Según el Juego)",
                        "Europe" to "🇪🇺 Europa (PAL - 50/60 Hz)",
                        "USA" to "🇺🇸 Estados Unidos (NTSC - 60 Hz)",
                        "Japan" to "🇯🇵 Japón (NTSC-J - 60 Hz)"
                    )
                    var regionDropdownExpanded by remember { mutableStateOf(false) }
                    val currentRegionCode = state.dreamcastRegion.ifBlank { "Default" }
                    val currentRegionLabel = dreamcastRegions.firstOrNull { it.first.equals(currentRegionCode, ignoreCase = true) }?.second ?: "🌐 Detección Automática"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { regionDropdownExpanded = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF3B4252),
                                contentColor = Color(0xFFECEFF4)
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("dreamcast_region_dropdown_btn")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentRegionLabel,
                                    color = Color(0xFFECEFF4),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = regionDropdownExpanded,
                            onDismissRequest = { regionDropdownExpanded = false },
                            modifier = Modifier
                                .background(Color(0xFF2E3440))
                                .widthIn(min = 260.dp)
                        ) {
                            dreamcastRegions.forEach { (code, label) ->
                                val isSelected = code.equals(currentRegionCode, ignoreCase = true)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        )
                                    },
                                    onClick = {
                                        regionDropdownExpanded = false
                                        onSetDreamcastRegion(code)
                                    },
                                    modifier = Modifier.testTag("dc_region_item_$code")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // SELECTOR DE IDIOMA
                    Text(
                        text = "Idioma del Sistema (BIOS y Juegos):",
                        color = Color(0xFF81A1C1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    val dreamcastLanguages = listOf(
                        "Spanish" to "🇪🇸 Castellano / Español",
                        "English" to "🇬🇧 Inglés / English",
                        "French" to "🇫🇷 Francés / Français",
                        "German" to "🇩🇪 Alemán / Deutsch",
                        "Italian" to "🇮🇹 Italiano / Italiano",
                        "Japanese" to "🇯🇵 Japonés / 日本語",
                        "Default" to "🌐 Por defecto del sistema"
                    )
                    var dcLangDropdownExpanded by remember { mutableStateOf(false) }
                    val currentDcLangCode = state.dreamcastLanguage.ifBlank { "Spanish" }
                    val currentDcLangLabel = dreamcastLanguages.firstOrNull { it.first.equals(currentDcLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { dcLangDropdownExpanded = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF3B4252),
                                contentColor = Color(0xFFECEFF4)
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("dreamcast_language_dropdown_btn")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentDcLangLabel,
                                    color = Color(0xFFECEFF4),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = dcLangDropdownExpanded,
                            onDismissRequest = { dcLangDropdownExpanded = false },
                            modifier = Modifier
                                .background(Color(0xFF2E3440))
                                .widthIn(min = 260.dp)
                        ) {
                            dreamcastLanguages.forEach { (code, label) ->
                                val isSelected = code.equals(currentDcLangCode, ignoreCase = true)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label + if (code == "Spanish") " (Recomendado)" else "",
                                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.sp
                                        )
                                    },
                                    onClick = {
                                        dcLangDropdownExpanded = false
                                        onSetDreamcastLanguage(code)
                                    },
                                    modifier = Modifier.testTag("dc_lang_item_$code")
                                )
                            }
                        }
                    }
                }
            }
        }
        27 -> {
            // 🪐 SEGA SATURN (YABASANSHIRO / BEETLE SATURN / KRONOS / YABAUSE)
            SystemRetroSettingsSection(
                systemTitle = "Sega Saturn",
                systemTag = "SATURN",
                cpuSpec = "Dual Hitachi SH-2 (32-bit RISC @ 28.6 MHz) • Dual VDP1/VDP2 Video Processors • Motorola 68EC000 Sound CPU + SCSP",
                nominalMhz = 28.6f,
                currentOverclock = state.cpuOverclockSaturn,
                preferredCoreFile = state.preferredSaturnCoreFile,
                accentColor = Color(0xFF673AB7),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("yabasanshiro") || n.contains("beetle_saturn") || n.contains("mednafen_saturn") || n.contains("kronos") || n.contains("yabause") || (n.contains("saturn") && !n.contains("psx"))
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("yabasanshiro") || n.contains("beetle_saturn") || n.contains("mednafen_saturn") || n.contains("kronos") || n.contains("yabause") || n.contains("saturn")
                }
            )

            // 🌐 IDIOMA DEL SISTEMA SEGA SATURN (BIOS & JUEGOS MULTI-IDIOMA)
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF673AB7).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("saturn_language_card")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌐", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Idioma de la Consola Sega Saturn",
                            color = Color(0xFFECEFF4),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Configura el idioma nativo del sistema de la BIOS original y de los juegos multilingües (PAL/NTSC) en YabaSanshiro y Beetle Saturn.",
                        color = Color(0xFFD8DEE9),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val saturnLanguages = listOf(
                        "spanish" to "🇪🇸 Castellano / Español",
                        "english" to "🇬🇧 Inglés / English",
                        "french" to "🇫🇷 Francés / Français",
                        "deutsch" to "🇩🇪 Alemán / Deutsch",
                        "italian" to "🇮🇹 Italiano / Italiano",
                        "japanese" to "🇯🇵 Japonés / 日本語"
                    )
                    var langDropdownExpanded by remember { mutableStateOf(false) }
                    val currentLangCode = state.saturnLanguage.ifBlank { "spanish" }
                    val currentLabel = saturnLanguages.firstOrNull { it.first.equals(currentLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { langDropdownExpanded = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF3B4252),
                                contentColor = Color(0xFFECEFF4)
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("saturn_language_dropdown_btn")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentLabel,
                                    color = Color(0xFFECEFF4),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = langDropdownExpanded,
                            onDismissRequest = { langDropdownExpanded = false },
                            modifier = Modifier
                                .background(Color(0xFF2E3440))
                                .widthIn(min = 240.dp)
                        ) {
                            saturnLanguages.forEach { (code, label) ->
                                val isSelected = code.equals(currentLangCode, ignoreCase = true)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label + if (code == "spanish") " (Por defecto)" else "",
                                            color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.5.sp
                                        )
                                    },
                                    onClick = {
                                        langDropdownExpanded = false
                                        onSetSaturnLanguage(code)
                                    },
                                    modifier = Modifier.testTag("saturn_lang_item_$code")
                                )
                            }
                        }
                    }
                }
            }
        }
        28 -> {
            // 🕹️ NINTENDO 64 (PARALLEL N64 / MUPEN64PLUS-NEXT)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo 64 (N64)",
                systemTag = "N64",
                cpuSpec = "NEC VR4300 (64-bit MIPS RISC) @ 93.75 MHz • Reality Coprocessor (RCP) RSP + RDP @ 62.5 MHz",
                nominalMhz = 93.75f,
                currentOverclock = state.cpuOverclockN64,
                preferredCoreFile = state.preferredN64CoreFile,
                accentColor = Color(0xFF00AA13),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("parallel") || n.contains("mupen") || (n.contains("n64") && !n.contains("msu1"))
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("parallel") || n.contains("mupen") || n.contains("n64")
                }
            )
        }
        29 -> {
            // 📱 NINTENDO DS (MELONDS / MELONDS DS / DESMUME)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NdsTvQuickSettingsCard()
                SystemRetroSettingsSection(
                    systemTitle = "Nintendo DS (NDS)",
                    systemTag = "NDS",
                    cpuSpec = "ARM946E-S @ 67 MHz + ARM7TDMI @ 33 MHz • 4 MB Main RAM • Dual Screen 2D/3D Engine",
                    nominalMhz = 67.03f,
                    currentOverclock = state.cpuOverclockNds,
                    preferredCoreFile = state.preferredNdsCoreFile,
                    accentColor = Color(0xFF0288D1),
                    state = state,
                    onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                    onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                    onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                    onSelectActiveCore = onSelectActiveCore,
                    onDownloadCore = onDownloadCore,
                    onDeleteCoreClick = onDeleteCoreClick,
                    isLocalCoreForSystem = { c ->
                        val n = c.fileName.lowercase()
                        n.contains("melonds") || n.contains("desmume") || n.contains("nds")
                    },
                    isOnlineCoreForSystem = { c ->
                        val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                        n.contains("melonds") || n.contains("desmume") || n.contains("nintendo ds")
                    }
                )
            }
        }
        30 -> {
            // 🕹️ SNK NEO GEO (FINALBURN NEO)
            SystemRetroSettingsSection(
                systemTitle = "SNK Neo Geo (AES / MVS)",
                systemTag = "NEOGEO",
                cpuSpec = "Motorola 68000 @ 12.0 MHz + Zilog Z80 @ 4.0 MHz • Yamaha YM2610 Sound",
                nominalMhz = 12.0f,
                currentOverclock = state.cpuOverclockNeoGeo,
                preferredCoreFile = state.preferredNeoGeoCoreFile,
                accentColor = Color(0xFFD4AF37),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("fbneo") || n.contains("fbalpha") || n.contains("geolith")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("fbneo") || n.contains("fbalpha") || n.contains("geolith") || n.contains("neo geo")
                }
            )
        }
        31 -> {
            // 💿 SNK NEO GEO CD (FINALBURN NEO / NEOCD)
            SystemRetroSettingsSection(
                systemTitle = "SNK Neo Geo CD",
                systemTag = "NEOGEOCD",
                cpuSpec = "Motorola 68000 @ 12.0 MHz + Zilog Z80 @ 4.0 MHz • 7 MB RAM • CD-ROM 1X/2X + YM2610 CDDA",
                nominalMhz = 12.0f,
                currentOverclock = state.cpuOverclockNeoGeoCd,
                preferredCoreFile = state.preferredNeoGeoCdCoreFile,
                accentColor = Color(0xFF00ACC1),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("fbneo") || n.contains("neocd") || n.contains("fbalpha")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("fbneo") || n.contains("neocd") || n.contains("fbalpha") || n.contains("neo geo cd")
                }
            )
        }
        32 -> {
            // 🕹️ SEGA NAOMI (FLYCAST)
            SystemRetroSettingsSection(
                systemTitle = "Sega NAOMI (Arcade)",
                systemTag = "NAOMI",
                cpuSpec = "Hitachi SH-4 (200 MHz RISC) • PowerVR2 (CLX2) • 32 MB Main RAM + 16 MB VRAM • Yamaha AICA",
                nominalMhz = 200.0f,
                currentOverclock = state.cpuOverclockNaomi,
                preferredCoreFile = state.preferredNaomiCoreFile,
                accentColor = Color(0xFF00ACC1),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("flycast") || n.contains("reicast")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("flycast") || n.contains("reicast") || n.contains("naomi")
                }
            )
        }
        33 -> {
            // 🕹️ SEGA NAOMI 2 (FLYCAST)
            SystemRetroSettingsSection(
                systemTitle = "Sega NAOMI 2 (Arcade)",
                systemTag = "NAOMI2",
                cpuSpec = "Hitachi SH-4 (200 MHz RISC) • VideoLogic ELAN T&L + 2x PowerVR2 (CLX2) • 32 MB Main RAM + 32 MB VRAM",
                nominalMhz = 200.0f,
                currentOverclock = state.cpuOverclockNaomi2,
                preferredCoreFile = state.preferredNaomi2CoreFile,
                accentColor = Color(0xFFFF8F00),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("flycast") || n.contains("reicast")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("flycast") || n.contains("reicast") || n.contains("naomi")
                }
            )
        }
        34 -> {
            // 🕹️ SAMMY ATOMISWAVE (FLYCAST)
            SystemRetroSettingsSection(
                systemTitle = "Sammy Atomiswave (Arcade)",
                systemTag = "ATOMISWAVE",
                cpuSpec = "Hitachi SH-4 (200 MHz RISC) • PowerVR2 (CLX2) • 16 MB Main RAM + 16 MB VRAM • Yamaha ARM7 AICA",
                nominalMhz = 200.0f,
                currentOverclock = state.cpuOverclockAtomiswave,
                preferredCoreFile = state.preferredAtomiswaveCoreFile,
                accentColor = Color(0xFF00897B),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("flycast") || n.contains("reicast")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("flycast") || n.contains("reicast") || n.contains("atomiswave")
                }
            )
        }
        35 -> {
            // 🧊 NINTENDO GAMECUBE (DOLPHIN)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo GameCube",
                systemTag = "GC",
                cpuSpec = "IBM PowerPC Gekko (486 MHz) • ATI Flipper (162 MHz) • 24 MB 1T-SRAM + 16 MB ARAM • Macronix DSP",
                nominalMhz = 486.0f,
                currentOverclock = state.cpuOverclockGc,
                preferredCoreFile = state.preferredGcCoreFile,
                accentColor = Color(0xFF5E35B1),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("dolphin")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("dolphin") || n.contains("gamecube")
                }
            )
            FilledTonalButton(
                onClick = {
                    onNavigateToTab(2, 2)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF4A148C).copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFFB48EAD), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("🎯 Personalizar Controles de GameCube (Táctil, Bluetooth y C-Stick)", color = Color(0xFFECEFF4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        36 -> {
            // ✨ NINTENDO GAMECUBE HD (DOLPHIN + TEXTURAS HD)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo GameCube HD (Pack Texturas + ROM compartida de GC)",
                systemTag = "GCHD",
                cpuSpec = "IBM PowerPC Gekko (486 MHz) • ATI Flipper HD • Carga automática de texturas desde roms/gchd/ y ROM desde roms/gc/",
                nominalMhz = 486.0f,
                currentOverclock = state.cpuOverclockGchd,
                preferredCoreFile = state.preferredGchdCoreFile,
                accentColor = Color(0xFFAB47BC),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("dolphin")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("dolphin") || n.contains("gamecube")
                }
            )
        }
        37 -> {
            // 🔱 SEGA TRIFORCE (DOLPHIN ARCADE)
            SystemRetroSettingsSection(
                systemTitle = "Sega Triforce (Arcade Nintendo / Sega / Namco)",
                systemTag = "TRIFORCE",
                cpuSpec = "IBM PowerPC Gekko (486 MHz) • ATI Flipper • AM-Baseboard JVS I/O (48 MB 1T-SRAM)",
                nominalMhz = 486.0f,
                currentOverclock = state.cpuOverclockTriforce,
                preferredCoreFile = state.preferredTriforceCoreFile,
                accentColor = Color(0xFF1E88E5),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("dolphin")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("dolphin") || n.contains("triforce") || n.contains("gamecube")
                }
            )
            FilledTonalButton(
                onClick = {
                    onNavigateToTab(2, 2)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF1E88E5).copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("🎯 Personalizar Controles de Sega Triforce (Insert Coin, Test Menu y C-Stick)", color = Color(0xFFECEFF4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        38 -> {
            // 🎮 NINTENDO WII (DOLPHIN)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo Wii",
                systemTag = "WII",
                cpuSpec = "IBM PowerPC Broadway (729 MHz) • ATI Hollywood (243 MHz) • 24 MB 1T-SRAM + 64 MB GDDR3",
                nominalMhz = 729.0f,
                currentOverclock = state.cpuOverclockWii,
                preferredCoreFile = state.preferredWiiCoreFile,
                accentColor = Color(0xFF29B6F6),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("dolphin")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                    n.contains("dolphin") || n.contains("wii")
                }
            )
            FilledTonalButton(
                onClick = {
                    onNavigateToTab(2, 2)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF0277BD).copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFF81A1C1), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("🎯 Personalizar Controles Wii, Mando Original y Barra Infrarrojos", color = Color(0xFFECEFF4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        39 -> {
            // 🕹️ NINTENDO 3DS (CITRA / AZAHAR / PANDA3DS)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NdsTvQuickSettingsCard()
                SystemRetroSettingsSection(
                    systemTitle = "Nintendo 3DS (Citra / Azahar / Panda3DS)",
                    systemTag = "3DS",
                    cpuSpec = "Dual-Core ARM11 MPCore @ 268 MHz + DMP PICA200 GPU • 128 MB FCRAM • Dual Screen 3D/Touch",
                    nominalMhz = 268.0f,
                    currentOverclock = state.cpuOverclockN3ds,
                    preferredCoreFile = state.preferredN3dsCoreFile,
                    accentColor = Color(0xFFD32F2F),
                    state = state,
                    onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                    onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                    onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                    onSelectActiveCore = onSelectActiveCore,
                    onDownloadCore = onDownloadCore,
                    onDeleteCoreClick = onDeleteCoreClick,
                    isLocalCoreForSystem = { c ->
                        val n = c.fileName.lowercase()
                        n.contains("citra") || n.contains("azahar") || n.contains("panda3ds") || n.contains("3ds")
                    },
                    isOnlineCoreForSystem = { c ->
                        val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                        n.contains("citra") || n.contains("azahar") || n.contains("panda3ds") || n.contains("3ds")
                    }
                )

                // Selector dedicado de Idioma de la Consola Nintendo 3DS (Por defecto en Castellano)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "🌐 Idioma de Consola Nintendo 3DS",
                            color = Color(0xFF88C0D0),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Selecciona el idioma del sistema para los juegos multilingües de Nintendo 3DS (Europe/USA) en Citra, Azahar y Panda3DS. Por defecto en Castellano.",
                            color = Color(0xFFD8DEE9),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val n3dsLanguages = listOf(
                            "spanish" to "🇪🇸 Castellano / Español",
                            "english" to "🇬🇧 Inglés / English",
                            "french" to "🇫🇷 Francés / Français",
                            "german" to "🇩🇪 Alemán / Deutsch",
                            "italian" to "🇮🇹 Italiano / Italiano",
                            "portuguese" to "🇵🇹 Portugués / Português",
                            "dutch" to "🇳🇱 Neerlandés / Nederlands",
                            "russian" to "🇷🇺 Ruso / Русский",
                            "japanese" to "🇯🇵 Japonés / 日本語"
                        )
                        var n3dsLangDropdownExpanded by remember { mutableStateOf(false) }
                        val currentN3dsLangCode = state.n3dsLanguage.ifBlank { "spanish" }
                        val currentN3dsLabel = n3dsLanguages.firstOrNull { it.first.equals(currentN3dsLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español"

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { n3dsLangDropdownExpanded = true },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF3B4252),
                                    contentColor = Color(0xFFECEFF4)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("n3ds_language_dropdown_btn")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = currentN3dsLabel + if (currentN3dsLangCode.equals("spanish", ignoreCase = true)) " (Por defecto)" else "",
                                        color = Color(0xFFECEFF4),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = Color(0xFF88C0D0)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = n3dsLangDropdownExpanded,
                                onDismissRequest = { n3dsLangDropdownExpanded = false },
                                modifier = Modifier
                                    .background(Color(0xFF2E3440))
                                    .widthIn(min = 240.dp)
                            ) {
                                n3dsLanguages.forEach { (code, label) ->
                                    val isSelected = code.equals(currentN3dsLangCode, ignoreCase = true)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label + if (code == "spanish") " (Por defecto)" else "",
                                                color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 12.5.sp
                                            )
                                        },
                                        onClick = {
                                            n3dsLangDropdownExpanded = false
                                            onSetN3dsLanguage(code)
                                        },
                                        modifier = Modifier.testTag("n3ds_lang_item_$code")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        40 -> {
            // 🎮 SONY PSP (PPSSPP)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SystemRetroSettingsSection(
                    systemTitle = "Sony PlayStation Portable (PSP • PPSSPP)",
                    systemTag = "PSP",
                    cpuSpec = "MIPS R4000 32-bit @ 333 MHz + Sony GU Graphics Core @ 166 MHz • 64 MB RAM (PSP-2000/3000)",
                    nominalMhz = 333.0f,
                    currentOverclock = state.cpuOverclockPsp,
                    preferredCoreFile = state.preferredPspCoreFile,
                    accentColor = Color(0xFF1565C0),
                    state = state,
                    onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                    onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                    onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                    onSelectActiveCore = onSelectActiveCore,
                    onDownloadCore = onDownloadCore,
                    onDeleteCoreClick = onDeleteCoreClick,
                    isLocalCoreForSystem = { c ->
                        val n = c.fileName.lowercase()
                        n.contains("ppsspp") || n.contains("psp")
                    },
                    isOnlineCoreForSystem = { c ->
                        val n = (c.id + " " + c.displayName + " " + c.coreFileName).lowercase()
                        n.contains("ppsspp") || n.contains("psp")
                    }
                )

                // Selector dedicado de Idioma de la Consola Sony PSP (Por defecto en Castellano)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "🌐 Idioma de Consola Sony PSP",
                            color = Color(0xFF88C0D0),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Selecciona el idioma del sistema para los juegos multilingües de Sony PSP (Europe/USA) y menús de guardado PPGe en PPSSPP. Por defecto en Castellano.",
                            color = Color(0xFFD8DEE9),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val pspLanguages = listOf(
                            "spanish" to "🇪🇸 Castellano / Español",
                            "english" to "🇬🇧 Inglés / English",
                            "french" to "🇫🇷 Francés / Français",
                            "german" to "🇩🇪 Alemán / Deutsch",
                            "italian" to "🇮🇹 Italiano / Italiano",
                            "portuguese" to "🇵🇹 Portugués / Português",
                            "dutch" to "🇳🇱 Neerlandés / Nederlands",
                            "russian" to "🇷🇺 Ruso / Русский",
                            "japanese" to "🇯🇵 Japonés / 日本語"
                        )
                        var pspLangDropdownExpanded by remember { mutableStateOf(false) }
                        val currentPspLangCode = state.pspLanguage.ifBlank { "spanish" }
                        val currentPspLabel = pspLanguages.firstOrNull { it.first.equals(currentPspLangCode, ignoreCase = true) }?.second ?: "🇪🇸 Castellano / Español"

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { pspLangDropdownExpanded = true },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF3B4252),
                                    contentColor = Color(0xFFECEFF4)
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().testTag("psp_language_dropdown_btn")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = currentPspLabel + if (currentPspLangCode.equals("spanish", ignoreCase = true)) " (Por defecto)" else "",
                                        color = Color(0xFFECEFF4),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = Color(0xFF88C0D0)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = pspLangDropdownExpanded,
                                onDismissRequest = { pspLangDropdownExpanded = false },
                                modifier = Modifier
                                    .background(Color(0xFF2E3440))
                                    .widthIn(min = 240.dp)
                            ) {
                                pspLanguages.forEach { (code, label) ->
                                    val isSelected = code.equals(currentPspLangCode, ignoreCase = true)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label + if (code == "spanish") " (Por defecto)" else "",
                                                color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFECEFF4),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 12.5.sp
                                            )
                                        },
                                        onClick = {
                                            pspLangDropdownExpanded = false
                                            onSetPspLanguage(code)
                                        },
                                        modifier = Modifier.testTag("psp_lang_item_$code")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        41 -> {
            // 💿 SEGA MEGA DRIVE MSU (MSU-MD / MD+)
            SystemRetroSettingsSection(
                systemTitle = "Sega Mega Drive MSU (MSU-MD / Audio CD)",
                systemTag = "megadrive_msu",
                cpuSpec = "Motorola 68000 @ 7.67 MHz + Z80 + Audio CD MSU-MD / MD+",
                nominalMhz = 7.67f,
                currentOverclock = state.cpuOverclockMegadriveMsu,
                preferredCoreFile = state.preferredMegadriveMsuCoreFile,
                accentColor = Color(0xFF38BDF8),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("genesis") || n.contains("picodrive") || n.contains("gx")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("genesis") || n.contains("picodrive")
                }
            )
        }
        42 -> {
            // 📡 NINTENDO SATELLAVIEW (BS-X)
            SystemRetroSettingsSection(
                systemTitle = "Nintendo Satellaview (BS-X)",
                systemTag = "SATELLAVIEW",
                cpuSpec = "Ricoh 5A22 (16-bit) + Módem Satelital BS-X • BIOS: BS-X.bin",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSatellaview,
                preferredCoreFile = state.preferredSatellaviewCoreFile,
                accentColor = Color(0xFF7C4DFF),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("snes9x") || n.contains("bsnes") || n.contains("snes")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("snes9x") || n.contains("bsnes") || n.contains("snes")
                }
            )
        }
        43 -> {
            // 🧩 SUFAMI TURBO
            SystemRetroSettingsSection(
                systemTitle = "Sufami Turbo (Bandai / Super Famicom)",
                systemTag = "SUFAMI",
                cpuSpec = "Ricoh 5A22 (16-bit) + Adaptador Doble Ranura Sufami Turbo • BIOS: STBIOS.bin",
                nominalMhz = 3.58f,
                currentOverclock = state.cpuOverclockSufami,
                preferredCoreFile = state.preferredSufamiCoreFile,
                accentColor = Color(0xFFFF4081),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("snes9x") || n.contains("bsnes") || n.contains("snes")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("snes9x") || n.contains("bsnes") || n.contains("snes")
                }
            )
        }
        44 -> {
            // 💿 PC ENGINE CD / TURBOGRAFX-CD
            SystemRetroSettingsSection(
                systemTitle = "PC Engine CD / TurboGrafx-CD",
                systemTag = "PCECD",
                cpuSpec = "HuC6280 @ 7.16 MHz + Unidad CD-ROM² / Super CD-ROM² • BIOS: syscard3.pce",
                nominalMhz = 7.16f,
                currentOverclock = state.cpuOverclockPceCd,
                preferredCoreFile = state.preferredPceCdCoreFile,
                accentColor = Color(0xFFFF7043),
                state = state,
                onSetCpuOverclockForSystem = onSetCpuOverclockForSystem,
                onSetCoreResolutionScaleForSystem = onSetCoreResolutionScaleForSystem,
                onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                onSelectActiveCore = onSelectActiveCore,
                onDownloadCore = onDownloadCore,
                onDeleteCoreClick = onDeleteCoreClick,
                isLocalCoreForSystem = { c ->
                    val n = c.fileName.lowercase()
                    n.contains("pce") || n.contains("mednafen_pce") || n.contains("supergrafx")
                },
                isOnlineCoreForSystem = { c ->
                    val n = (c.id + " " + c.displayName).lowercase()
                    n.contains("pce") || n.contains("mednafen_pce") || n.contains("supergrafx")
                }
            )
        }
        45 -> {
            // 🧩 TODOS LOS NÚCLEOS INSTALADOS Y NÚCLEO EN MEMORIA
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Núcleo Libretro Cargado en Memoria:", fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0), fontSize = 13.sp)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E222A),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(state.coreInfo.name, fontWeight = FontWeight.Bold, color = Color(0xFFA3BE8C), fontSize = 12.sp)
                            Text("Versión: ${state.coreInfo.version} • Extensiones: ${state.coreInfo.validExtensions}", fontSize = 10.sp, color = Color(0xFFD8DEE9))
                        }
                    }

                    val activeNameLower = state.coreInfo.name.lowercase()
                    if (activeNameLower.contains("sameboy") || activeNameLower.contains("gearboy")) {
                        Surface(
                            color = Color(0x33BF616A),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFFBF616A))
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFBF616A), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "⚠️ Advertencia: El núcleo '$activeNameLower' presenta inestabilidades conocidas en Android. Se recomienda Gambatte para GB/GBC y Genesis Plus GX para Sega.",
                                    color = Color(0xFFECEFF4),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Text("Todos los Núcleos Instalados en el Dispositivo (${state.availableLocalCores.size}):", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.sp)
                    state.availableLocalCores.forEach { core ->
                        val isSelected = core.isSelected || core.fileName.equals(state.coreInfo.name, ignoreCase = true)
                        val isProblematic = core.fileName.lowercase().contains("sameboy") || core.fileName.lowercase().contains("gearboy")
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) Color(0xFF3B4252) else Color(0xFF1E222A),
                            border = BorderStroke(
                                1.dp,
                                if (isProblematic) Color(0xFFBF616A) else if (isSelected) Color(0xFFA3BE8C) else Color(0xFF4C566A)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectActiveCore(core) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { onSelectActiveCore(core) },
                                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFA3BE8C)),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = core.displayName,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color(0xFFA3BE8C) else Color(0xFFECEFF4),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isSelected) {
                                            Surface(shape = RoundedCornerShape(3.dp), color = Color(0xFFA3BE8C)) {
                                                Text("ACTIVO", fontSize = 7.sp, fontWeight = FontWeight.Black, color = Color(0xFF1E222A), modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                            }
                                        }
                                        IconButton(onClick = { onDeleteCoreClick(core) }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Borrar", tint = Color(0xFFBF616A), modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }

                                Text(
                                    text = core.fileName + if (isProblematic) " (⚠️ Inestable)" else "",
                                    fontSize = 9.sp,
                                    color = if (isProblematic) Color(0xFFBF616A) else Color(0xFF88C0D0),
                                    modifier = Modifier.padding(start = 30.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemRetroSettingsSection(
    systemTitle: String,
    systemTag: String,
    cpuSpec: String,
    nominalMhz: Float,
    currentOverclock: Float,
    preferredCoreFile: String?,
    accentColor: Color,
    state: EmulatorState,
    onSetCpuOverclockForSystem: (String, Float) -> Unit,
    onSetPreferredCoreForSystem: (String, LocalCoreItem) -> Unit,
    onSelectActiveCore: (LocalCoreItem) -> Unit,
    onDownloadCore: (CoreDownloadOption) -> Unit,
    onDeleteCoreClick: (LocalCoreItem) -> Unit,
    isLocalCoreForSystem: (LocalCoreItem) -> Boolean,
    isOnlineCoreForSystem: (CoreDownloadOption) -> Boolean,
    onSetCoreResolutionScaleForSystem: (String, Int) -> Unit = { _, _ -> }
) {
    val matchingLocalCores = remember(state.availableLocalCores, systemTag, preferredCoreFile) {
        val filtered = state.availableLocalCores.filter(isLocalCoreForSystem)
        filtered.sortedWith(compareByDescending<LocalCoreItem> { core ->
            val cleanPref = preferredCoreFile?.removePrefix("lib")?.lowercase()
            val cleanCore = core.fileName.removePrefix("lib").lowercase()
            if (cleanPref != null && (cleanCore == cleanPref || cleanCore.startsWith(cleanPref.removeSuffix(".so")))) 2
            else if (
                cleanCore.contains("fceumm") || cleanCore.contains("gambatte") ||
                cleanCore.contains("mgba") || (cleanCore.contains("snes9x") && !cleanCore.contains("snes9x20")) ||
                cleanCore.contains("gearsystem") || cleanCore.contains("genesis_plus_gx") ||
                cleanCore.contains("picodrive") || cleanCore.contains("mednafen_pce_fast") ||
                cleanCore.contains("mednafen_ngp") || cleanCore.contains("mednafen_wswan") ||
                cleanCore.contains("parallel_n64") || cleanCore.contains("mupen64plus") ||
                cleanCore.contains("flycast") || cleanCore.contains("pcsx_rearmed")
            ) 1
            else 0
        })
    }
    val context = LocalContext.current
    val matchingOnlineCores = remember(state.availableOnlineCores, systemTag) {
        state.availableOnlineCores.filter(isOnlineCoreForSystem)
    }
    val isSystemActiveInGame = state.isGameLoaded && (
        state.systemTag.equals(systemTag, ignoreCase = true) ||
            (systemTag == "MD" && state.isSegaGenesisMode) ||
            (systemTag == "SMS" && state.isSegaMasterSystemMode) ||
            (systemTag == "GG" && state.isSegaGameGearMode) ||
            (systemTag == "SNES" && state.isSnesMode && state.systemTag.uppercase() !in listOf("SATELLAVIEW", "SUFAMI", "SNES_MSU1", "MSU1")) ||
            (systemTag == "MSU1" && (state.systemTag.equals("MSU1", ignoreCase = true) || state.systemTag.equals("SNES_MSU1", ignoreCase = true))) ||
            (systemTag.equals("SATELLAVIEW", ignoreCase = true) && state.systemTag.uppercase() in listOf("SATELLAVIEW", "BSX", "BS-X")) ||
            (systemTag.equals("SUFAMI", ignoreCase = true) && state.systemTag.uppercase() in listOf("SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO")) ||
            (systemTag.equals("PCECD", ignoreCase = true) && state.systemTag.uppercase() in listOf("PCECD", "PCE-CD", "PCE_CD", "PCENGINECD", "TGCD")) ||
            (systemTag.equals("megadrive_msu", ignoreCase = true) && state.systemTag.uppercase() in listOf("MEGADRIVE_MSU", "MD_MSU", "MSUMD")) ||
            (systemTag == "GBC" && state.systemTag.equals("GBC", ignoreCase = true)) ||
            (systemTag == "GB" && state.systemTag.equals("GB", ignoreCase = true))
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // ENCABEZADO DEL SISTEMA Y HARDWARE
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = systemTag,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = systemTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFECEFF4)
                        )
                    }

                    if (isSystemActiveInGame) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0x33A3BE8C),
                            border = BorderStroke(0.5.dp, Color(0xFFA3BE8C))
                        ) {
                            Text(
                                text = "EN EJECUCIÓN",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA3BE8C),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Arquitectura CPU: $cpuSpec",
                    fontSize = 10.sp,
                    color = Color(0xFFD8DEE9)
                )
            }
        }

        // OVERCLOCK ESPECÍFICO DEL SISTEMA
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Overclock CPU:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF88C0D0),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF1E222A),
                        border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${String.format("%.2f", currentOverclock)}x (${String.format("%.2f", nominalMhz * currentOverclock)} MHz)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA3BE8C),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    "Multiplica la velocidad de reloj del procesador de $systemTitle para mitigar ralentizaciones:",
                    fontSize = 10.sp,
                    color = Color(0xFFD8DEE9)
                )

                Slider(
                    value = currentOverclock,
                    onValueChange = { onSetCpuOverclockForSystem(systemTag, it) },
                    valueRange = 1.0f..4.0f,
                    steps = 5,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF88C0D0),
                        activeTrackColor = Color(0xFF88C0D0),
                        inactiveTrackColor = Color(0xFF4C566A)
                    )
                )

                // Presets rápidos
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        1.0f to "1.0x (Nativo)",
                        1.5f to "1.5x",
                        2.0f to "2.0x",
                        3.0f to "3.0x",
                        4.0f to "4.0x (Máx)"
                    ).forEach { (mult, label) ->
                        val isSelected = Math.abs(currentOverclock - mult) < 0.05f
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) Color(0xFF434C5E) else Color(0xFF1E222A),
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFF88C0D0) else Color(0xFF3B4252)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSetCpuOverclockForSystem(systemTag, mult) }
                        ) {
                            Text(
                                text = label,
                                fontSize = 8.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                                modifier = Modifier.padding(vertical = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }

                val activeCoreLower = (preferredCoreFile ?: matchingLocalCores.firstOrNull()?.fileName ?: "").lowercase()
                val coreHasNativeOverclock = listOf(
                    "fceumm", "nestopia", "mesen",
                    "snes9x", "bsnes",
                    "genesis_plus_gx", "picodrive",
                    "mednafen_pce", "pce", "supergrafx",
                    "handy", "fbneo", "neocd",
                    "swanstation", "duckstation", "pcsx_rearmed", "beetle_psx", "mednafen_psx",
                    "flycast", "reicast",
                    "mupen64plus", "parallel_n64",
                    "dolphin", "citra", "azahar", "ppsspp",
                    "beetle_saturn", "desmume"
                ).any { activeCoreLower.contains(it) }
                if (!coreHasNativeOverclock && activeCoreLower.isNotBlank()) {
                    Text(
                        text = "ℹ️ El núcleo activo (${activeCoreLower.removePrefix("lib").removeSuffix("_libretro_android.so")}) funciona a reloj fijo exacto sin multiplicador interno; el ajuste se aplicará automáticamente si cambias a un núcleo compatible.",
                        fontSize = 9.sp,
                        color = Color(0xFFEBCB8B),
                        lineHeight = 12.sp
                    )
                }
            }
        }

        // ESCALADO DE RESOLUCIÓN Y RENDIMIENTO DEL CORE (SOLO SISTEMAS 3D COMPATIBLES)
        if (supports3dInternalScaling(systemTag)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val currentSystemScale = state.getResolutionScaleForSystem(systemTag)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📐 Escalado de Resolución 3D:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF88C0D0),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF1E222A),
                            border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "${currentSystemScale}x (${when(currentSystemScale) { 1 -> "Nativo" 2 -> "HD 480p" 3 -> "FHD 1080p" else -> "4K Ultra" }})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA3BE8C),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        "Multiplica la resolución interna exclusivamente para $systemTitle sin afectar a otros sistemas:",
                        fontSize = 10.sp,
                        color = Color(0xFFD8DEE9),
                        lineHeight = 14.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1 to "1x Nativo",
                            2 to "2x HD",
                            3 to "3x Full HD",
                            4 to "4x 4K"
                        ).forEach { (scale, label) ->
                            val isSelected = currentSystemScale == scale
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) Color(0xFF434C5E) else Color(0xFF1E222A),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFFA3BE8C) else Color(0xFF3B4252)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onSetCoreResolutionScaleForSystem(systemTag, scale)
                                    }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // NÚCLEO PREFERIDO / INSTALADO PARA ESTE SISTEMA
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Núcleo Libretro Asignado a $systemTag:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF88C0D0)
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1E222A),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (preferredCoreFile != null) "Núcleo Fijo: $preferredCoreFile" else "Modo Automático (Usa el núcleo recomendado)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (preferredCoreFile != null) Color(0xFFA3BE8C) else Color(0xFF88C0D0)
                            )
                            Text(
                                text = "Este núcleo se cargará automáticamente al abrir juegos de $systemTitle",
                                fontSize = 9.sp,
                                color = Color(0xFFD8DEE9)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF2E3440),
                    border = BorderStroke(0.5.dp, Color(0xFFEBCB8B).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "💡 Tip: Si algún juego o ROM no arranca o da pantalla negra, prueba a seleccionar otro núcleo abajo.",
                            fontSize = 9.sp,
                            color = Color(0xFFEBCB8B)
                        )
                    }
                }

                if (matchingLocalCores.isNotEmpty()) {
                    Text(
                        "Núcleos Instalados Compatibles (${matchingLocalCores.size}):",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        fontSize = 11.sp
                    )

                    matchingLocalCores.forEachIndexed { index, core ->
                        val cleanPref = preferredCoreFile?.removePrefix("lib")?.lowercase()
                        val cleanCore = core.fileName.removePrefix("lib").lowercase()
                        val isPreferred = cleanPref != null && (cleanCore == cleanPref || cleanCore.startsWith(cleanPref.removeSuffix(".so")))
                        val isDefaultRecommended = (preferredCoreFile == null && index == 0)
                        val isChosen = isPreferred || isDefaultRecommended
                        val isCurrentActive = core.fileName.equals(state.coreInfo.name, ignoreCase = true)

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isChosen) Color(0xFF2E3830) else Color(0xFF1E222A),
                            border = BorderStroke(
                                if (isChosen) 1.5.dp else 1.dp,
                                if (isChosen) Color(0xFFA3BE8C) else Color(0xFF4C566A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSetPreferredCoreForSystem(systemTag, core) }
                                    ) {
                                        RadioButton(
                                            selected = isChosen,
                                            onClick = { onSetPreferredCoreForSystem(systemTag, core) },
                                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFA3BE8C)),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))

                                        // PUNTO VERDE INDICADOR DE NÚCLEO ELEGIDO
                                        if (isChosen) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(Color(0xFFA3BE8C), CircleShape)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }

                                        Text(
                                            text = core.displayName,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isChosen) Color(0xFFA3BE8C) else Color(0xFFECEFF4),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )

                                        if (isChosen) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(3.dp),
                                                color = Color(0xFFA3BE8C).copy(alpha = 0.2f),
                                                border = BorderStroke(0.5.dp, Color(0xFFA3BE8C))
                                            ) {
                                                Text(
                                                    text = "✓ ELEGIDO",
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFFA3BE8C),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (isCurrentActive) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(3.dp),
                                                color = Color(0xFFA3BE8C)
                                            ) {
                                                Text(
                                                    text = "EN MEMORIA",
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFF1E222A),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onSelectActiveCore(core) },
                                            shape = RoundedCornerShape(4.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF4C566A)),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Text("Cargar", fontSize = 9.sp, color = Color(0xFFECEFF4))
                                        }
                                        IconButton(
                                            onClick = { onDeleteCoreClick(core) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Borrar núcleo",
                                                tint = Color(0xFFBF616A),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = core.fileName,
                                    fontSize = 9.sp,
                                    color = Color(0xFF88C0D0),
                                    modifier = Modifier.padding(start = 30.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E222A),
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No se encontraron núcleos instalados específicos para $systemTitle. Puedes descargar el recomendado en la lista inferior.",
                            fontSize = 10.sp,
                            color = Color(0xFFD8DEE9),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                // NÚCLEOS ONLINE DESCARGABLES PARA ESTE SISTEMA
                if (matchingOnlineCores.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "Núcleos Disponibles para Descargar / Actualizar:",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        fontSize = 11.sp
                    )

                    matchingOnlineCores.forEach { onlineCore ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E222A),
                            border = BorderStroke(1.dp, Color(0xFF4C566A)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(onlineCore.displayName, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.sp)
                                    Text(onlineCore.description, fontSize = 9.sp, color = Color(0xFFD8DEE9))
                                    if (onlineCore.isRecommended) {
                                        Surface(
                                            color = Color(0x33A3BE8C),
                                            border = BorderStroke(0.5.dp, Color(0xFFA3BE8C)),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Text(
                                                text = "⭐ ESTABLE Y RECOMENDADO",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFA3BE8C),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (onlineCore.isUnstable) {
                                        Surface(
                                            color = Color(0x33EBCB8B),
                                            border = BorderStroke(0.5.dp, Color(0xFFEBCB8B)),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier.padding(top = 2.dp)
                                        ) {
                                            Text(
                                                text = onlineCore.stabilityWarning ?: "⚠️ INESTABLE: Puede cerrar la app si falla el enlace JNI.",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFEBCB8B),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                val isInstalled = onlineCore.isInstalled
                                var isUpdatingThisCore by remember { mutableStateOf(false) }
                                Button(
                                    onClick = {
                                        isUpdatingThisCore = true
                                        val feedback = if (isInstalled) {
                                            "Comprobando actualizaciones para ${onlineCore.displayName}..."
                                        } else {
                                            "Iniciando descarga de ${onlineCore.displayName}..."
                                        }
                                        android.widget.Toast.makeText(context, feedback, android.widget.Toast.LENGTH_SHORT).show()
                                        onDownloadCore(onlineCore)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isInstalled) Color(0xFF5E81AC) else Color(0xFF88C0D0)
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        if (isInstalled) "Actualizar" else "Instalar",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isInstalled) Color.White else Color(0xFF1E222A)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ScraperSummaryDialog, LogosDownloadProgressDialog, SavesLocationSettingsSection, CloudSaveSyncSection,
// StorageCleanupSection moved to SettingsSavesAndBackupSections.kt
// ControllerProfilesAndHotkeysSection moved to SettingsControllerHotkeysSection.kt


