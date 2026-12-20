package com.example

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.theme.MyApplicationTheme
import java.io.File

enum class Screen {
    ONBOARDING,
    STARTUP,
    GAME,
    LIBRARY,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private val viewModel: GameBoyViewModel by viewModels()
    private var inputManager: InputManager? = null

    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) {
            checkHardwareGamepads()
        }

        override fun onInputDeviceRemoved(deviceId: Int) {
            checkHardwareGamepads()
        }

        override fun onInputDeviceChanged(deviceId: Int) {
            checkHardwareGamepads()
        }
    }

    private fun checkHardwareGamepads() {
        viewModel.refreshHardwareGamepads()
    }

    private var currentScreenState: Screen = Screen.LIBRARY
    private var isLaunchedFromExternalFrontend by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        inputManager = getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
        checkHardwareGamepads()

        // Process incoming ROM intent (e.g. from ES-DE or file manager)
        handleIntent(intent)

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsState()
                val frameBitmap by viewModel.currentBitmap.collectAsState()
                val frameTick by viewModel.frameTick.collectAsState()
                var currentScreen by rememberSaveable {
                    mutableStateOf(
                        if (!viewModel.uiState.value.isOnboardingCompleted && !viewModel.uiState.value.isLaunchingExternalRom) Screen.ONBOARDING
                        else if (viewModel.uiState.value.isGameLoaded || viewModel.uiState.value.isLaunchingExternalRom) Screen.GAME
                        else if (viewModel.uiState.value.isAppInitializing) Screen.STARTUP
                        else Screen.LIBRARY
                    )
                }

                SideEffect {
                    currentScreenState = currentScreen
                }

                var showExitAppDialog by remember { mutableStateOf(false) }

                val configuration = LocalConfiguration.current
                val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
                    configuration.screenWidthDp > configuration.screenHeightDp

                // Permanent Immersive Fullscreen Controller across all screens
                LaunchedEffect(Unit) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }

                // Force landscape orientation when launched externally from ES-DE or another frontend
                LaunchedEffect(isLaunchedFromExternalFrontend, uiState.isLaunchingExternalRom, uiState.showExternalResumeDialog) {
                    if (isLaunchedFromExternalFrontend || uiState.isLaunchingExternalRom || uiState.showExternalResumeDialog) {
                        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                }

                // Handle onboarding completion and transitions (never interrupt an external ROM launch intent)
                LaunchedEffect(
                    uiState.isOnboardingCompleted,
                    uiState.isScanningLibrary,
                    uiState.isLaunchingExternalRom,
                    uiState.isGameLoaded,
                    uiState.showExternalResumeDialog
                ) {
                    if (!uiState.isOnboardingCompleted &&
                        !uiState.isLaunchingExternalRom &&
                        !uiState.isGameLoaded &&
                        !uiState.showExternalResumeDialog &&
                        currentScreen != Screen.ONBOARDING
                    ) {
                        currentScreen = Screen.ONBOARDING
                    } else if (uiState.isOnboardingCompleted &&
                        !uiState.isScanningLibrary &&
                        currentScreen == Screen.ONBOARDING
                    ) {
                        currentScreen = Screen.LIBRARY
                    }
                }

                // Recover cleanly if Android killed the process in background while on Screen.GAME:
                // rememberSaveable may restore currentScreen = Screen.GAME even though the new ViewModel has no game loaded.
                LaunchedEffect(
                    currentScreen,
                    uiState.isGameLoaded,
                    uiState.isLaunchingExternalRom,
                    uiState.showExternalResumeDialog,
                    uiState.currentGameRom,
                    uiState.isAppInitializing,
                    uiState.isOnboardingCompleted
                ) {
                    if (currentScreen == Screen.GAME &&
                        !uiState.isGameLoaded &&
                        !uiState.isLaunchingExternalRom &&
                        !uiState.showExternalResumeDialog &&
                        uiState.currentGameRom == null
                    ) {
                        currentScreen = if (!uiState.isOnboardingCompleted) {
                            Screen.ONBOARDING
                        } else if (uiState.isAppInitializing) {
                            Screen.STARTUP
                        } else {
                            Screen.LIBRARY
                        }
                    }
                }

                // Automatically transition from startup splash to library or game when initialization completes
                LaunchedEffect(uiState.isAppInitializing) {
                    if (!uiState.isAppInitializing && currentScreen == Screen.STARTUP) {
                        currentScreen = if (uiState.isGameLoaded || uiState.isLaunchingExternalRom) Screen.GAME else Screen.LIBRARY
                    }
                }

                // Automatically bring player to game screen whenever a game is loaded or when external resume dialog is showing
                LaunchedEffect(uiState.isGameLoaded, uiState.currentGameRom, uiState.showExternalResumeDialog, uiState.isLaunchingExternalRom) {
                    if (uiState.isGameLoaded || uiState.showExternalResumeDialog || uiState.isLaunchingExternalRom) {
                        currentScreen = Screen.GAME
                    }
                }

                // Safety watchdog: return to library if game load fails with an error
                val context = androidx.compose.ui.platform.LocalContext.current
                val appScope = rememberCoroutineScope()
                LaunchedEffect(uiState.statusMessage) {
                    uiState.statusMessage?.let { msg ->
                        if (msg.startsWith("Error") || msg.startsWith("⚠️") || msg.contains("No se pudo leer") || msg.contains("no pudo iniciar") || msg.contains("Error al iniciar")) {
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            if (currentScreen == Screen.GAME && !uiState.isGameLoaded) {
                                currentScreen = Screen.LIBRARY
                            }
                        }
                    }
                }

                // Setup Hotkey combo actions (SELECT + R1/L1/X/Y/B/Dpad)
                LaunchedEffect(Unit) {
                    KeyMappingManager.onHotkeyTriggered = { action ->
                        when (action) {
                            "SAVE_STATE" -> viewModel.saveState()
                            "LOAD_STATE" -> viewModel.loadState()
                            "PAUSE_MENU" -> viewModel.togglePauseMenu()
                            "REWIND" -> viewModel.setRewinding(!viewModel.uiState.value.isRewinding)
                            "TURBO" -> viewModel.toggleFastForward()
                            "SLOT_UP" -> {
                                val currentSlot = viewModel.uiState.value.saveSlot
                                val nextSlot = if (currentSlot >= 5) 1 else currentSlot + 1
                                viewModel.selectSaveSlot(nextSlot)
                            }
                            "SLOT_DOWN" -> {
                                val currentSlot = viewModel.uiState.value.saveSlot
                                val nextSlot = if (currentSlot <= 1) 5 else currentSlot - 1
                                viewModel.selectSaveSlot(nextSlot)
                            }
                        }
                    }
                }

                // Automatically pause/resume emulation based on active screen and game loaded state
                LaunchedEffect(currentScreen, uiState.isGameLoaded) {
                    if (uiState.isGameLoaded) {
                        if (currentScreen == Screen.GAME) {
                            if (!uiState.showInGameResumeDialog && !uiState.showExternalResumeDialog && !uiState.showPauseMenu) {
                                viewModel.resumeEmulation()
                            }
                        } else {
                            viewModel.pauseEmulation()
                        }
                    }
                    if (currentScreen == Screen.LIBRARY && uiState.isGameLoaded) {
                        viewModel.setInSystemDetailView(true)
                    }
                }

                BackHandler(enabled = currentScreen == Screen.ONBOARDING) {
                    showExitAppDialog = true
                }

                BackHandler(enabled = currentScreen == Screen.STARTUP) {
                    if (uiState.isStartupPhase1Complete || !uiState.isAppInitializing) {
                        viewModel.dismissStartupSplash()
                        currentScreen = if (uiState.isGameLoaded) Screen.GAME else Screen.LIBRARY
                    }
                }

                LaunchedEffect(currentScreen, uiState.isAppInitializing, uiState.startupProgress) {
                    if (currentScreen == Screen.STARTUP && !uiState.isAppInitializing && uiState.startupProgress >= 0.999f) {
                        kotlinx.coroutines.delay(500)
                        viewModel.dismissStartupSplash()
                        currentScreen = if (uiState.isGameLoaded) Screen.GAME else Screen.LIBRARY
                    }
                }

                // Intercept Android Back Button:
                BackHandler(enabled = currentScreen == Screen.LIBRARY) {
                    if (uiState.isGameLoaded) {
                        currentScreen = Screen.GAME
                    } else {
                        showExitAppDialog = true
                    }
                }

                BackHandler(enabled = currentScreen == Screen.SETTINGS) {
                    currentScreen = if (uiState.isGameLoaded) Screen.GAME else Screen.LIBRARY
                }

                BackHandler(enabled = currentScreen == Screen.GAME && !uiState.isGameLoaded) {
                    viewModel.setInSystemDetailView(false)
                    currentScreen = if (uiState.isAppInitializing) Screen.STARTUP else Screen.LIBRARY
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Black,
                    contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                ) { _ ->
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            if (initialState == Screen.GAME) {
                                fadeIn(animationSpec = tween(140)) togetherWith ExitTransition.None
                            } else {
                                fadeIn() togetherWith fadeOut()
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "ScreenTransition"
                    ) { target ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                when (target) {
                                    Screen.ONBOARDING -> MainOnboardingScreen(
                                        viewModel = viewModel,
                                        uiState = uiState,
                                        onNavigateToLibrary = { currentScreen = Screen.LIBRARY }
                                    )
                                    Screen.STARTUP -> MainStartupScreen(
                                        viewModel = viewModel,
                                        uiState = uiState,
                                        onDismiss = { currentScreen = it }
                                    )
                                    Screen.GAME -> MainGameScreen(
                                        viewModel = viewModel,
                                        uiState = uiState,
                                        frameBitmap = frameBitmap,
                                        frameTick = frameTick,
                                        onNavigate = { currentScreen = it },
                                        onExitApp = { showExitAppDialog = true }
                                    )
                                    Screen.LIBRARY -> MainLibraryScreen(
                                        viewModel = viewModel,
                                        uiState = uiState,
                                        onNavigate = { currentScreen = it },
                                        onExitApp = { showExitAppDialog = true }
                                    )
                                    Screen.SETTINGS -> MainSettingsScreen(
                                        viewModel = viewModel,
                                        uiState = uiState,
                                        onNavigate = { currentScreen = it }
                                    )
                                }
                    }
                }
            }
        }

                // DIÁLOGO DE INICIO INTELIGENTE / REANUDAR PARA LANZAMIENTOS EXTERNOS (ES-DE, ETC.)
                if (uiState.showExternalResumeDialog && uiState.pendingExternalResumeStatus != null) {
                    val status = uiState.pendingExternalResumeStatus!!
                    ResumeGameDialog(
                        status = status,
                        onDismiss = { 
                            viewModel.dismissExternalResumeDialog() 
                            currentScreen = Screen.LIBRARY
                        },
                        onResumeSavestate = { slotInfo ->
                            viewModel.confirmExternalResumeWithMode(
                                StartGameMode.LOAD_SAVESTATE,
                                slotInfo.slot
                            )
                            currentScreen = Screen.GAME
                        },
                        onResumeSram = {
                            viewModel.confirmExternalResumeWithMode(
                                StartGameMode.NORMAL,
                                null
                            )
                            currentScreen = Screen.GAME
                        },
                        onFreshStart = {
                            viewModel.confirmExternalResumeWithMode(
                                StartGameMode.FRESH_START,
                                null
                            )
                            currentScreen = Screen.GAME
                        }
                    )
                }

                // DIÁLOGO GENERAL DE CONFIRMACIÓN PARA SALIR DE LA APP
                if (showExitAppDialog) {
                    AlertDialog(
                        onDismissRequest = { showExitAppDialog = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false),
                        modifier = Modifier
                            .fillMaxWidth(if (isLandscape) 0.72f else 0.92f)
                            .widthIn(max = 520.dp),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = null,
                                    tint = Color(0xFF88C0D0),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.isGameLoaded) "¿Salir de la Aplicación?" else "¿Cerrar Emulador?",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFECEFF4),
                                    fontSize = 16.sp
                                )
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (uiState.isGameLoaded) {
                                    Text(
                                        text = "Tienes una partida en curso:",
                                        color = Color(0xFFD8DEE9),
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "🎮 ${uiState.currentGameTitle}",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA3BE8C),
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "¿Deseas guardar el estado de la partida antes de salir?",
                                        color = Color(0xFFD8DEE9),
                                        fontSize = 13.sp
                                    )
                                } else {
                                    Text(
                                        text = "¿Estás seguro de que deseas salir del emulador?",
                                        color = Color(0xFFD8DEE9),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            if (uiState.isGameLoaded) {
                                Button(
                                    onClick = {
                                        viewModel.saveState(silentOnFailure = true)
                                        viewModel.stopEmulation()
                                        showExitAppDialog = false
                                        appScope.launch {
                                            withTimeoutOrNull(1800L) {
                                                viewModel.awaitStopCleanup()
                                            }
                                            finish()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Guardar y Salir", color = Color(0xFF2E3440), fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        showExitAppDialog = false
                                        finish()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                                ) {
                                    Text("Salir", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        },
                        dismissButton = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.isGameLoaded) {
                                    Button(
                                        onClick = {
                                            viewModel.stopEmulation()
                                            showExitAppDialog = false
                                            appScope.launch {
                                                withTimeoutOrNull(1500L) {
                                                    viewModel.awaitStopCleanup()
                                                }
                                                finish()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A))
                                    ) {
                                        Text("Salir sin Guardar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                TextButton(onClick = { showExitAppDialog = false }) {
                                    Text("Cancelar", color = Color(0xFFECEFF4))
                                }
                            }
                        },
                        containerColor = Color(0xFF2E3440)
                    )
                }

                FloatingRomConversionOverlay(
                    onConversionCompleted = {
                        viewModel.triggerFullStartupScan(forceRefreshStorage = true)
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        GamepadManager.reset()
        viewModel.clearPhysicalGamepadInput()
        if (viewModel.uiState.value.isGameLoaded) {
            viewModel.pauseEmulation()
        }
        viewModel.onAppBackgrounded()
    }

    override fun onResume() {
        super.onResume()
        checkHardwareGamepads()
        viewModel.onAppForegrounded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(RomConversionService.EXTRA_OPEN_CANCEL_DIALOG, false)) {
            intent.removeExtra(RomConversionService.EXTRA_OPEN_CANCEL_DIALOG)
            RomConversionStateHolder.requestCancelConfirmation()
            return
        }
        val uri = extractRomUriFromIntent(intent)
        if (uri == null) {
            if (intent.action == Intent.ACTION_MAIN && !viewModel.uiState.value.isGameLoaded && !viewModel.uiState.value.isLaunchingExternalRom) {
                isLaunchedFromExternalFrontend = false
                requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            return
        }

        // Force horizontal (landscape) orientation immediately when launched from ES-DE or external frontend
        isLaunchedFromExternalFrontend = true
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        val extraSystemTag = listOf(
            "systemTag", "system_tag", "system", "SYSTEM", "core", "CORE",
            "platform", "PLATFORM", "injectedSystem", "injected_system"
        ).firstNotNullOfOrNull { key -> intent.getStringExtra(key)?.takeIf { it.isNotBlank() } }

        val injectedSource = listOf(
            "injected_source", "injected", "source", "injected_by"
        ).firstNotNullOfOrNull { key -> intent.getStringExtra(key)?.takeIf { it.isNotBlank() } }

        TelemetryLogger.log("INTENT", "Received external ROM launch intent: $uri (System: $extraSystemTag, InjectedSource: $injectedSource, Action: ${intent.action})")
        viewModel.onExternalRomLaunched(uri, extraSystemTag)
    }

    private fun extractRomUriFromIntent(intent: Intent): Uri? {
        try {
            // 1. Check intent.data (Standard ACTION_VIEW %DATA%=%ROMSAF% / %DATA%=%ROM%)
            intent.data?.let { return it }

            // 1b. Check dataString in case direct URI parsing was skipped
            val dataStr = intent.dataString
            if (!dataStr.isNullOrBlank()) {
                val parsed = if (dataStr.startsWith("content://") || dataStr.startsWith("file://")) {
                    Uri.parse(dataStr)
                } else {
                    Uri.fromFile(File(dataStr))
                }
                return parsed
            }

            // 2. Check clipData (File managers & SAF choosers)
            intent.clipData?.let { clip ->
                if (clip.itemCount > 0) {
                    clip.getItemAt(0)?.uri?.let { return it }
                }
            }

            // 3. Check EXTRA_STREAM
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let { return it }
                } else {
                    @Suppress("DEPRECATION")
                    (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)?.let { return it }
                }
            } catch (e: Exception) {
                // Ignore parcelable errors
            }

            // 4. Check String extras commonly used by frontends like ES-DE, Pegasus, Daijishō, Beacon, RetroArch launcher
            val extraKeys = listOf(
                "ROM", "ROMSAF", "ROMRAW", "ROMFILE", "PATH", "file", "rom", "path",
                "rom_path", "uri", "filepath", "filePath", "fileUri", "uri_string", "GAME", "game_path"
            )
            for (key in extraKeys) {
                val str = intent.getStringExtra(key)
                if (!str.isNullOrBlank()) {
                    return try {
                        if (str.startsWith("content://") || str.startsWith("file://")) {
                            Uri.parse(str)
                        } else {
                            Uri.fromFile(File(str))
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            // 5. Fallback scan across all intent extras for any Uri or path-like string
            val bundle = intent.extras
            if (bundle != null) {
                for (key in bundle.keySet()) {
                    @Suppress("DEPRECATION")
                    val rawVal = bundle.get(key)
                    if (rawVal is Uri) return rawVal
                    if (rawVal is String && (rawVal.startsWith("content://") || rawVal.startsWith("file://") || rawVal.startsWith("/storage/") || rawVal.startsWith("/sdcard/"))) {
                        return if (rawVal.startsWith("/")) Uri.fromFile(File(rawVal)) else Uri.parse(rawVal)
                    }
                }
            }
        } catch (e: Throwable) {
            TelemetryLogger.logError("INTENT", "Exception extracting ROM URI from Intent", e)
        }

        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        inputManager?.unregisterInputDeviceListener(inputDeviceListener)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            GamepadManager.reset()
            viewModel.clearPhysicalGamepadInput()
        }
    }

    private fun isGamepadOrDpadKeyCode(keyCode: Int): Boolean {
        return (keyCode in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE) ||
            (keyCode in KeyEvent.KEYCODE_DPAD_UP..KeyEvent.KEYCODE_DPAD_CENTER)
    }

    // Physical Gamepad and Keyboard Input Handling
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (KeyMappingManager.isDeviceUserIgnored(event.device?.name)) {
            return super.dispatchKeyEvent(event)
        }
        // 1. If currently capturing a key for custom button mapping, capture it directly and block all emulator actions
        if (KeyMappingManager.isCapturing()) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                KeyMappingManager.captureKey(event.keyCode)
            }
            return true // Strictly consume all events during capture to prevent any system shortcut or focus shift
        }

        // 2. Route gamepad/keyboard navigation when on Library screen
        if (currentScreenState == Screen.LIBRARY) {
            val navAction = KeyMappingManager.getLibraryNavAction(event)
            if (navAction != null) {
                viewModel.onLibraryNavAction(navAction)
                return true
            }
            if (KeyMappingManager.isLibraryNavigationKey(event.keyCode)) {
                return true
            }
        }

        val stateSnapshot = viewModel.uiState.value

        // 2b. While loading a ROM into GameScreen (no resume dialog open yet), absorb leftover gamepad/DPAD
        // events so pressing A/Start/Select/B in Library doesn't trigger menus or focus jumps mid-launch
        if (currentScreenState == Screen.GAME &&
            !stateSnapshot.isGameLoaded &&
            !stateSnapshot.showInGameResumeDialog &&
            !stateSnapshot.showExternalResumeDialog
        ) {
            if (event.keyCode != KeyEvent.KEYCODE_BACK && isGamepadOrDpadKeyCode(event.keyCode)) {
                return true
            }
        }

        // 3. Only route keys as joypad input to libretro core when actively playing the game screen
        // and no resume dialog or in-game pause menu is open
        if (currentScreenState == Screen.GAME &&
            stateSnapshot.isGameLoaded &&
            !stateSnapshot.showInGameResumeDialog &&
            !stateSnapshot.showExternalResumeDialog &&
            !stateSnapshot.showPauseMenu
        ) {
            val fromRealGamepad = KeyMappingManager.isRealPhysicalGamepad(event.device)
            val deviceName = event.device?.name
            val handled = GamepadManager.onKeyEvent(
                event = event,
                onMaskChanged = { newMask ->
                    viewModel.onPhysicalGamepadMaskChange(newMask, fromRealGamepad = fromRealGamepad, deviceName = deviceName)
                },
                onMenuTriggered = {
                    viewModel.togglePauseMenu()
                }
            )
            if (handled) return true
        }

        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        // If capturing, capture analog triggers/axes without sending joypad input to emulator
        if (KeyMappingManager.isCapturing()) {
            val detectedKey = KeyMappingManager.detectKeyCodeFromMotionEvent(event)
            if (detectedKey != 0) {
                KeyMappingManager.captureKey(detectedKey)
            }
            return true
        }

        // Ignore generic motion events from non-gamepads (e.g. smartwatches, rotary bezels, sensors)
        if (event.device != null && !KeyMappingManager.isRealPhysicalGamepad(event.device)) {
            return super.dispatchGenericMotionEvent(event)
        }

        if (currentScreenState == Screen.LIBRARY) {
            val navAction = KeyMappingManager.getLibraryNavActionFromMotionEvent(event)
            if (navAction != null) {
                viewModel.onLibraryNavAction(navAction)
                return true
            }
            if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
                return true
            }
        }

        val stateSnapshot = viewModel.uiState.value

        if (currentScreenState == Screen.GAME &&
            !stateSnapshot.isGameLoaded &&
            !stateSnapshot.showInGameResumeDialog &&
            !stateSnapshot.showExternalResumeDialog
        ) {
            if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            ) {
                return true
            }
        }

        if (currentScreenState == Screen.GAME &&
            stateSnapshot.isGameLoaded &&
            !stateSnapshot.showInGameResumeDialog &&
            !stateSnapshot.showExternalResumeDialog &&
            !stateSnapshot.showPauseMenu
        ) {
            if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
                event.action == MotionEvent.ACTION_MOVE
            ) {
                val dev = event.device
                val lxRange = dev?.getMotionRange(MotionEvent.AXIS_X, event.source)
                val lyRange = dev?.getMotionRange(MotionEvent.AXIS_Y, event.source)
                val rxRange = dev?.getMotionRange(MotionEvent.AXIS_Z, event.source)
                val ryRange = dev?.getMotionRange(MotionEvent.AXIS_RZ, event.source)
                val lx = if (lxRange != null) event.getAxisValue(MotionEvent.AXIS_X) else 0f
                val ly = if (lyRange != null) event.getAxisValue(MotionEvent.AXIS_Y) else 0f
                val rx = if (rxRange != null) event.getAxisValue(MotionEvent.AXIS_Z) else 0f
                val ry = if (ryRange != null) event.getAxisValue(MotionEvent.AXIS_RZ) else 0f
                val lxDead = maxOf(0.15f, (lxRange?.flat ?: 0f) + 0.05f)
                val lyDead = maxOf(0.15f, (lyRange?.flat ?: 0f) + 0.05f)
                val rxDead = maxOf(0.15f, (rxRange?.flat ?: 0f) + 0.05f)
                val ryDead = maxOf(0.15f, (ryRange?.flat ?: 0f) + 0.05f)
                viewModel.onAnalogStick(0, 0, if (kotlin.math.abs(lx) > lxDead) lx else 0f, if (kotlin.math.abs(ly) > lyDead) ly else 0f)
                viewModel.onAnalogStick(0, 1, if (kotlin.math.abs(rx) > rxDead) rx else 0f, if (kotlin.math.abs(ry) > ryDead) ry else 0f)
            }
            val handled = GamepadManager.onGenericMotionEvent(event) { newMask ->
                viewModel.onPhysicalGamepadMaskChange(newMask, fromRealGamepad = true, deviceName = event.device?.name)
            }
            if (handled) return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (KeyMappingManager.isCapturing()) {
            val detectedKey = KeyMappingManager.detectKeyCodeFromMotionEvent(event)
            if (detectedKey != 0) {
                KeyMappingManager.captureKey(detectedKey)
            }
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (KeyMappingManager.isCapturing()) {
            KeyMappingManager.captureKey(keyCode)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun MainOnboardingScreen(
    viewModel: GameBoyViewModel,
    uiState: EmulatorState,
    onNavigateToLibrary: () -> Unit
) {
    OnboardingScreen(
        state = uiState,
        onRootFolderSelected = { uri -> viewModel.onOnboardingRootFolderSelected(uri) },
        onSecondaryRootFolderSelected = { uri -> viewModel.onOnboardingSecondaryRootFolderSelected(uri) },
        onClearSecondaryRootFolder = { viewModel.onOnboardingClearSecondaryRootFolder() },
        onBiosFolderSelected = { uri -> viewModel.onBiosFolderSelected(uri) },
        onSetLoadGlobalOperations = { enabled -> viewModel.setLoadGlobalOperationsOnSetup(enabled) },
        onStartScan = { onComplete -> viewModel.onboardingScanAndInitialize(onComplete) },
        onFinishOnboarding = {
            viewModel.completeOnboarding()
            onNavigateToLibrary()
        },
        onDownloadLogos = { viewModel.downloadLogosFromGitHub() }
    )
}

@Composable
private fun MainStartupScreen(
    viewModel: GameBoyViewModel,
    uiState: EmulatorState,
    onDismiss: (Screen) -> Unit
) {
    StartupSplashScreen(
        state = uiState,
        onToggleContinuePreloadInBackground = { enabled ->
            viewModel.setContinuePreloadInBackground(enabled)
        },
        onDismiss = {
            viewModel.dismissStartupSplash()
            onDismiss(if (uiState.isGameLoaded) Screen.GAME else Screen.LIBRARY)
        }
    )
}

@Composable
private fun MainGameScreen(
    viewModel: GameBoyViewModel,
    uiState: EmulatorState,
    frameBitmap: Bitmap?,
    frameTick: Long,
    onNavigate: (Screen) -> Unit,
    onExitApp: () -> Unit
) {
    GameScreen(
        state = uiState,
        frameBitmap = frameBitmap,
        frameTick = frameTick,
        onButtonChange = { mask -> viewModel.onJoypadButtonChange(mask) },
        onSaveState = { viewModel.saveState() },
        onSaveStateSilent = { viewModel.saveState(silentOnFailure = true) },
        onLoadState = { viewModel.loadState() },
        onTogglePause = { viewModel.togglePause() },
        onFastForwardToggle = { viewModel.toggleFastForward() },
        onReset = { viewModel.resetGame() },
        onToggleMute = { viewModel.toggleMute() },
        onSetAspectRatioMode = { mode -> viewModel.setAspectRatioMode(mode) },
        onSetShowBezel = { show -> viewModel.setShowBezel(show) },
        onSetAutoHideControls = { autoHide -> viewModel.setAutoHideControlsWithGamepad(autoHide) },
        onToggleIgnoreInputDevice = { deviceName -> viewModel.toggleIgnoreInputDevice(deviceName) },
        onSetLandscapeControlsOpacity = { opacity -> viewModel.setLandscapeControlsOpacity(opacity) },
        onSelectSaveSlot = { slot -> viewModel.selectSaveSlot(slot) },
        onOpenLibrary = {
            val wasLoaded = uiState.isGameLoaded
            TelemetryLogger.log("NAV", "onOpenLibrary presionado (wasLoaded=$wasLoaded, sys=${uiState.systemTag})")
            if (wasLoaded) {
                viewModel.stopEmulation()
            } else {
                viewModel.cancelPendingLoadIfAny()
            }
            viewModel.setInSystemDetailView(wasLoaded)
            onNavigate(if (uiState.isAppInitializing && !wasLoaded) Screen.STARTUP else Screen.LIBRARY)
        },
        onOpenSettings = { onNavigate(Screen.SETTINGS) },
        onStopEmulation = {
            TelemetryLogger.log("NAV", "onStopEmulation presionado (sys=${uiState.systemTag})")
            viewModel.stopEmulation()
            viewModel.setInSystemDetailView(true)
            onNavigate(Screen.LIBRARY)
        },
        onSaveKeyMapping = { bit, code -> viewModel.saveKeyMapping(bit, code) },
        onResetKeyMappings = { viewModel.resetKeyMappings() },
        onDismissCoreRequired = { viewModel.dismissCoreRequiredDialog() },
        onClearStatus = { viewModel.clearStatusMessage() },
        onCycleAspectRatio = { viewModel.cycleAspectRatio() },
        onCycleDisplayFilter = { viewModel.cycleDisplayFilter() },
        onSetMenuButton = { code -> viewModel.setMenuButtonKeyCode(code) },
        menuButtonKeyCode = uiState.menuButtonKeyCode,
        onPauseEmulation = { viewModel.pauseEmulation() },
        onResumeEmulation = { viewModel.resumeEmulation() },
        onSetScreenScale = { scale -> viewModel.setScreenScale(scale) },
        onSetScreenScaleX = { scaleX -> viewModel.setScreenScaleX(scaleX) },
        onSetScreenScaleY = { scaleY -> viewModel.setScreenScaleY(scaleY) },
        onSetBezelScaleX = { scaleX -> viewModel.setBezelScaleX(scaleX) },
        onSetBezelScaleY = { scaleY -> viewModel.setBezelScaleY(scaleY) },
        onSetScreenOffsetX = { offset -> viewModel.setScreenOffsetX(offset) },
        onSetScreenOffsetY = { offset -> viewModel.setScreenOffsetY(offset) },
        onResetScreenGeometry = { viewModel.resetScreenGeometry() },
        onCycleScreenRotation = { viewModel.cycleScreenRotation() },
        onClearLogs = { viewModel.clearLogs() },
        onToggleSegaSixButtonLayout = { viewModel.toggleSegaSixButtonLayout() },
        getNativeLogs = { viewModel.getNativeLogs() },
        onDismissSavestateBanner = { viewModel.dismissSavestateBanner() },
        onLoadPendingSavestateBanner = { viewModel.loadPendingSavestateBanner() },
        onExitApp = onExitApp,
        onConfirmInGameResumeWithMode = { mode, slot -> viewModel.confirmInGameResumeWithMode(mode, slot) },
        onDismissInGameResumeDialog = { viewModel.dismissInGameResumeDialog() },
        onAnalogStick = { port, stickId, x, y -> viewModel.onAnalogStick(port, stickId, x, y) },
        isHwRenderActive = uiState.isHwRenderActive,
        onSetSurface = { surface -> viewModel.setHardwareSurface(surface) },
        onSetSkipBios = { skip -> viewModel.setSkipBiosForSystem(uiState.systemTag, skip) },
        onSetSkipBiosForSystem = { sys, skip -> viewModel.setSkipBiosForSystem(sys, skip) },
        onSelectActiveBios = { sysKey, biosName -> viewModel.onSelectActiveBios(sysKey, biosName) },
        onRefreshBiosStatus = { viewModel.refreshBiosStatus() },
        onImportBiosFiles = { uris -> viewModel.onImportBiosFiles(uris) },
        onSelectBiosFolder = { uri -> viewModel.onBiosFolderSelected(uri) },
        onToggleOsd = { viewModel.toggleOsd() },
        onDismissPauseMenu = { viewModel.closePauseMenu() },
        nativeLibretro = viewModel.nativeLibretro,
        onDeleteGameBezel = { rom, sys -> viewModel.deleteGameBezel(rom, sys) },
        onSaveControlOffsets = { sys, land, off, sync -> viewModel.saveControlOffsets(sys, land, off, sync) },
        onResetControlOffsets = { sys, land, sync -> viewModel.resetControlOffsets(sys, land, sync) },
        onRefreshCurrentGameAchievements = { viewModel.refreshCurrentGameAchievements() }
    )
}

@Composable
private fun MainLibraryScreen(
    viewModel: GameBoyViewModel,
    uiState: EmulatorState,
    onNavigate: (Screen) -> Unit,
    onExitApp: () -> Unit
) {
    LibraryScreen(
        state = uiState,
        selectedLibraryTab = uiState.selectedLibraryTab,
        isInSystemDetailView = uiState.isInSystemDetailView,
        onSetInSystemDetailView = { viewModel.setInSystemDetailView(it) },
        onSelectLibraryTab = { tab -> viewModel.onSelectLibraryTab(tab) },
        onSelectBiosFolder = { uri -> viewModel.onBiosFolderSelected(uri) },
        onSelectActiveBios = { sysKey, biosName -> viewModel.onSelectActiveBios(sysKey, biosName) },
        onRefreshBiosStatus = { viewModel.refreshBiosStatus() },
        onImportBiosFiles = { uris -> viewModel.onImportBiosFiles(uris) },
        skipBiosBySystem = uiState.skipBiosBySystem,
        onSetSkipBiosForSystem = { sys, skip -> viewModel.setSkipBiosForSystem(sys, skip) },
        systemTag = uiState.systemTag,
        onPlayRom = { rom ->
            android.util.Log.i("ROM_LAUNCH", "MainActivity: onPlayRom invocado para ${rom.fileName}. Navegando a Screen.GAME")
            viewModel.loadGame(rom)
            onNavigate(Screen.GAME)
        },
        onPlayRomWithMode = { rom, mode, slot ->
            android.util.Log.i("ROM_LAUNCH", "MainActivity: onPlayRomWithMode ($mode, slot=$slot) para ${rom.fileName}. Navegando a Screen.GAME")
            viewModel.loadGame(rom, mode, slot)
            onNavigate(Screen.GAME)
        },
        getRomSavesStatus = { rom -> viewModel.getRomSavesStatus(rom) },
        onToggleFavorite = { rom -> viewModel.toggleFavorite(rom) },
        onBackToGame = {
            if (uiState.isGameLoaded) {
                onNavigate(Screen.GAME)
            } else {
                onExitApp()
            }
        },
        onOpenSettings = { onNavigate(Screen.SETTINGS) },
        onClearIndividualLibrary = { tab -> viewModel.clearLibrary(tab) },
        onClearAllLibraries = { viewModel.clearAllLibraries() },
        isGameLoaded = uiState.isGameLoaded,
        cleanRomTitles = uiState.cleanRomTitles,
        librarySortAscending = uiState.librarySortAscending,
        showRecentsTab = uiState.showRecentsTab,
        showMarqueeInsteadOfName = uiState.showMarqueeInsteadOfName,
        librarySystemSortMode = uiState.librarySystemSortMode,
        customBackgroundFileName = uiState.customBackgroundFileName,
        boxartRefreshTick = uiState.boxartRefreshTick,
        isScanningLibrary = uiState.isScanningLibrary,
        lastPlayedRomFileName = uiState.lastPlayedRomFileName,
        systemGameCounts = uiState.systemGameCounts,
        isLoadingSystemRoms = uiState.isLoadingSystemRoms,
        onScrapeSingleRom = { rom, sysTag, provider, onProgress, onResult -> viewModel.scrapeSingleRom(rom, sysTag, provider, onProgress, onResult) },
        onCancelScraping = { viewModel.cancelScraping() },
        onSkipScrapingStep = { viewModel.skipCurrentScrapeStep() },
        onDeleteSingleBoxart = { rom, sysTag -> viewModel.deleteBoxartForRom(rom, sysTag) },
        onDeleteAllMediasForRom = { rom, sysTag -> viewModel.deleteAllMediasForRom(rom, sysTag) },
        onSearchSimilarBoxarts = { rom, sysTag, query, provider, onResult -> viewModel.searchSimilarBoxarts(rom, sysTag, query, provider, onResult) },
        onDownloadSpecificBoxartUrl = { rom, sysTag, url, onResult -> viewModel.downloadSpecificBoxartUrl(rom, sysTag, url, onResult) },
        onSearchSimilarWheels = { rom, sysTag, query, provider, onResult -> viewModel.searchSimilarWheels(rom, sysTag, query, provider, onResult) },
        onDownloadSpecificWheelUrl = { rom, sysTag, url, onResult -> viewModel.downloadSpecificWheelUrl(rom, sysTag, url, onResult) },
        onSearchSimilarVideos = { rom, sysTag, query, onResult -> viewModel.searchSimilarVideos(rom, sysTag, query, onResult) },
        onDownloadSpecificVideoUrl = { rom, sysTag, url, onResult -> viewModel.downloadSpecificVideoUrl(rom, sysTag, url, onResult) },
        onSearchSimilarDescriptions = { rom, sysTag, query, onResult -> viewModel.searchSimilarDescriptions(rom, sysTag, query, onResult) },
        onApplySpecificDescription = { rom, sysTag, text, onResult -> viewModel.applySpecificDescription(rom, sysTag, text, onResult) },
        onSearchSimilarBezels = { rom, sysTag, query, onResult -> viewModel.searchSimilarBezels(rom, sysTag, query, onResult) },
        onDownloadSpecificBezelUrl = { rom, sysTag, url, onResult -> viewModel.downloadSpecificBezelUrl(rom, sysTag, url, onResult) },
        onNotifyBoxartsChanged = { viewModel.notifyBoxartsChanged() },
        onStopBackgroundPreload = { viewModel.stopBackgroundLibraryPreload() },
        onInspectRomRetroAchievements = { rom, sys, force -> viewModel.inspectRomRetroAchievements(rom, sys, force) },
        libraryNavEvents = viewModel.libraryNavEvents
    )
}

@Composable
private fun MainSettingsScreen(
    viewModel: GameBoyViewModel,
    uiState: EmulatorState,
    onNavigate: (Screen) -> Unit
) {
    SettingsScreen(
        state = uiState,
        onClearRecentRoms = { viewModel.clearRecentRoms() },
        cleanRomTitles = uiState.cleanRomTitles,
        onToggleCleanRomTitles = { clean -> viewModel.setCleanRomTitles(clean) },
        onSetLibrarySortAscending = { ascending -> viewModel.setLibrarySortAscending(ascending) },
        onSetShowRecentsTab = { show -> viewModel.setShowRecentsTab(show) },
        onSetLibrarySystemSortMode = { mode -> viewModel.setLibrarySystemSortMode(mode) },
        onSetDownloadBezelOnLaunch = { enabled -> viewModel.setDownloadBezelOnLaunch(enabled) },
        onSetShowMarqueeInsteadOfName = { enabled -> viewModel.setShowMarqueeInsteadOfName(enabled) },
        onSetDisableMediaLoading = { enabled -> viewModel.setDisableMediaLoading(enabled) },
        onSetPreloadLibrariesOnStartup = { enabled -> viewModel.setPreloadLibrariesOnStartup(enabled) },
        onSetCustomBackgroundFileName = { name -> viewModel.setCustomBackgroundFileName(name) },
        onSetSelectedThemeName = { name -> viewModel.setSelectedThemeName(name) },
        onAddCustomBackground = { uri, callback -> viewModel.addCustomBackground(uri, callback) },
        onDeleteCustomBackground = { name, callback -> viewModel.deleteCustomBackground(name, callback) },
        onSetAddExternalLaunchesToRecents = { enabled -> viewModel.setAddExternalLaunchesToRecents(enabled) },
        onSetScrapeIncludeBoxarts = { inc -> viewModel.setScrapeIncludeBoxarts(inc) },
        onSetScrapeIncludeWheels = { inc -> viewModel.setScrapeIncludeWheels(inc) },
        onSetScrapeIncludeVideos = { inc -> viewModel.setScrapeIncludeVideos(inc) },
        onSetScrapeIncludeDescriptions = { inc -> viewModel.setScrapeIncludeDescriptions(inc) },
        onSetScrapeIncludeBezels = { inc -> viewModel.setScrapeIncludeBezels(inc) },
        onSetScrapeOnlyMissingMedia = { enabled -> viewModel.setScrapeOnlyMissingMedia(enabled) },
        onDismissScraperSummaryDialog = { viewModel.dismissScraperSummaryDialog() },
        onSetScrapeLanguage = { lang -> viewModel.setScrapeLanguage(lang) },
        onClearLogs = { viewModel.clearLogs() },
        onSetScreenRotation = { rotation -> viewModel.setScreenRotation(rotation) },
        paletteNames = viewModel.paletteNames,
        onSelectPalette = { idx -> viewModel.selectPalette(idx) },
        onSetDisplayFilter = { filter -> viewModel.setDisplayFilter(filter) },
        onSetAspectRatioMode = { mode -> viewModel.setAspectRatioMode(mode) },
        onSetCoreResolutionScaleForSystem = { sys, scale -> viewModel.setCoreResolutionScaleForSystem(sys, scale) },
        onSetShowBezel = { show -> viewModel.setShowBezel(show) },
        onSetSkipBiosForSystem = { sys, skip -> viewModel.setSkipBiosForSystem(sys, skip) },
        onSetAutoHideControls = { autoHide -> viewModel.setAutoHideControlsWithGamepad(autoHide) },
        onToggleIgnoreInputDevice = { deviceName -> viewModel.toggleIgnoreInputDevice(deviceName) },
        onRefreshHardwareGamepads = { viewModel.refreshHardwareGamepads() },
        onSetLandscapeControlsOpacity = { opacity -> viewModel.setLandscapeControlsOpacity(opacity) },
        onSetHapticEnabled = { enabled -> viewModel.setHapticEnabled(enabled) },
        onSetHapticIntensity = { intensity -> viewModel.setHapticIntensity(intensity) },
        onSelectRomsRootFolder = { uri -> viewModel.onRomsRootFolderSelected(uri) },
        onSelectSecondaryRomsRootFolder = { uri -> viewModel.onSecondaryRomsRootFolderSelected(uri) },
        onClearSecondaryRomsRootFolder = { viewModel.clearSecondaryRomsRootFolder() },
        onSelectGbFolder = { uri -> viewModel.onGbFolderSelected(uri) },
        onSelectGbcFolder = { uri -> viewModel.onGbcFolderSelected(uri) },
        onSelectSnesFolder = { uri -> viewModel.onSnesFolderSelected(uri) },
        onSelectSnesMsu1Folder = { uri -> viewModel.onSnesMsu1FolderSelected(uri) },
        onSelectMegadriveMsuFolder = { uri -> viewModel.onMegadriveMsuFolderSelected(uri) },
        onSelectSega32xFolder = { uri -> viewModel.onSega32xFolderSelected(uri) },
        onSelectNesFolder = { uri -> viewModel.onNesFolderSelected(uri) },
        onSelectGbaFolder = { uri -> viewModel.onGbaFolderSelected(uri) },
        onSelectBiosFolder = { uri -> viewModel.onBiosFolderSelected(uri) },
        onImportBiosFiles = { uris -> viewModel.onImportBiosFiles(uris) },
        onRefreshBiosStatus = { viewModel.refreshBiosStatus() },
        onSelectActiveBios = { sys, bios -> viewModel.onSelectActiveBios(sys, bios) },
        onSelectPceFolder = { uri -> viewModel.onPceFolderSelected(uri) },
        onSelectSgxFolder = { uri -> viewModel.onSgxFolderSelected(uri) },
        onSelectNgpFolder = { uri -> viewModel.onNgpFolderSelected(uri) },
        onSelectNgpcFolder = { uri -> viewModel.onNgpcFolderSelected(uri) },
        onSelectWsFolder = { uri -> viewModel.onWsFolderSelected(uri) },
        onSelectWscFolder = { uri -> viewModel.onWscFolderSelected(uri) },
        onSelectSegaGenesisFolder = { uri -> viewModel.onSegaGenesisFolderSelected(uri) },
        onSelectSegaMasterSystemFolder = { uri -> viewModel.onSegaMasterSystemFolderSelected(uri) },
        onSelectSegaSg1000Folder = { uri -> viewModel.onSegaSg1000FolderSelected(uri) },
        onSelectSegaGameGearFolder = { uri -> viewModel.onSegaGameGearFolderSelected(uri) },
        onSelectCustomSystemFolder = { sysId, uri -> viewModel.onCustomSystemFolderSelected(sysId, uri) },
        onResetSystemFolderToDefault = { sysId -> viewModel.onResetSystemFolderToDefault(sysId) },
        onSelectCoresFolder = { uri -> viewModel.onCoresFolderSelected(uri) },
        onSelectBezelsFolder = { uri -> viewModel.onBezelsFolderSelected(uri) },
        onClearBezelsFolder = { viewModel.clearBezelsFolder() },
        onSetBezelLoadingMode = { mode -> viewModel.setBezelLoadingMode(mode) },
        onSelectCustomSavesFolder = { sysTag, uri -> viewModel.onCustomSavesFolderSelected(sysTag, uri) },
        onSelectActiveCore = { core -> viewModel.onSelectActiveCore(core) },
        onDownloadCore = { core -> viewModel.downloadAndUpdateCore(core) },
        onSaveKeyMapping = { bit, code -> viewModel.saveKeyMapping(bit, code) },
        onSaveKeyMappingForSystem = { bit, code, sys -> viewModel.saveKeyMapping(bit, code, sys) },
        onResetKeyMappings = { viewModel.resetKeyMappings() },
        onResetKeyMappingsForSystem = { sys -> viewModel.resetKeyMappings(sys) },
        onSetWiiSensorBarPosition = { pos -> viewModel.setWiiSensorBarPosition(pos) },
        onSetWiiControllerMode = { mode -> viewModel.setWiiControllerMode(mode) },
        onSetGcShowCStickOverlay = { show -> viewModel.setGcShowCStickOverlay(show) },
        onSetMenuButton = { code -> viewModel.setMenuButtonKeyCode(code) },
        menuButtonKeyCode = uiState.menuButtonKeyCode,
        hotkeyButtonKeyCode = uiState.hotkeyButtonKeyCode,
        hotkeyMappingsJson = uiState.hotkeyMappingsJson,
        onSetHotkeyButton = { code -> viewModel.setHotkeyButtonKeyCode(code) },
        onSetHotkeyAction = { action, code -> viewModel.setHotkeyActionKeyCode(action, code) },
        onResetHotkeyMappings = { viewModel.resetHotkeyMappings() },
        onSetTurboMultiplier = { mult -> viewModel.setTurboMultiplier(mult) },
        onSetRewindMultiplier = { mult -> viewModel.setRewindMultiplier(mult) },
        onToggleRewindHeavySystems = { enabled -> viewModel.setEnableRewindHeavySystems(enabled) },
        onAddCheat = { name, code, type -> viewModel.addCheat(name, code, type) },
        onToggleCheat = { cheat, isEnabled -> viewModel.toggleCheat(cheat, isEnabled) },
        onRemoveCheat = { cheat -> viewModel.removeCheat(cheat) },
        onDeleteCore = { coreFileName -> viewModel.deleteCore(coreFileName) },
        onRefreshRoms = {
            onNavigate(Screen.STARTUP)
            viewModel.triggerFullStartupScan(forceRefreshStorage = true)
        },
        onSetScreenScale = { scale -> viewModel.setScreenScale(scale) },
        onSetScreenOffsetX = { offset -> viewModel.setScreenOffsetX(offset) },
        onSetScreenOffsetY = { offset -> viewModel.setScreenOffsetY(offset) },
        onResetScreenGeometry = { viewModel.resetScreenGeometry() },
        onToggleSegaSixButtonLayout = { viewModel.toggleSegaSixButtonLayout() },
        onSetCpuOverclockForSystem = { sys, mult -> viewModel.setCpuOverclockForSystem(sys, mult) },
        onSetPreferredCoreForSystem = { sys, core -> viewModel.setPreferredCoreForSystem(sys, core) },
        onScrapeSelectedSystems = { incNes, incGba, inc32x, incGb, incGbc, incSnes, incMsu1, incSatellaview, incSufami, incMdMsu, incGenesis, incSms, incSg1000, incGg, incPce, incPceCd, incSgx, incNgp, incNgpc, incWs, incWsc, incAtari2600, incAtari5200, incAtari7800, incAtariLynx, incCps1, incCps2, incCps3, incSegacd, incN64, incPsx, incSaturn, incDreamcast, incNds, inc3ds, incNeoGeo, incNeoGeoCd, incNaomi, incNaomi2, incAtomiswave, incGc, incGchd, incTriforce, incWii, incPsp ->
            viewModel.scrapeSelectedSystems(
                includeNes = incNes,
                includeGba = incGba,
                include32x = inc32x,
                includeGb = incGb,
                includeGbc = incGbc,
                includeSnes = incSnes,
                includeMsu1 = incMsu1,
                includeSatellaview = incSatellaview,
                includeSufami = incSufami,
                includeMdMsu = incMdMsu,
                includeGenesis = incGenesis,
                includeSms = incSms,
                includeSg1000 = incSg1000,
                includeGg = incGg,
                includePce = incPce,
                includePceCd = incPceCd,
                includeSgx = incSgx,
                includeNgp = incNgp,
                includeNgpc = incNgpc,
                includeWs = incWs,
                includeWsc = incWsc,
                includeAtari2600 = incAtari2600,
                includeAtari5200 = incAtari5200,
                includeAtari7800 = incAtari7800,
                includeAtariLynx = incAtariLynx,
                includeCps1 = incCps1,
                includeCps2 = incCps2,
                includeCps3 = incCps3,
                includeSegacd = incSegacd,
                includeN64 = incN64,
                includePsx = incPsx,
                includeSaturn = incSaturn,
                includeDreamcast = incDreamcast,
                includeNds = incNds,
                includeN3ds = inc3ds,
                includeNeoGeo = incNeoGeo,
                includeNeoGeoCd = incNeoGeoCd,
                includeNaomi = incNaomi,
                includeNaomi2 = incNaomi2,
                includeAtomiswave = incAtomiswave,
                includeGc = incGc,
                includeGchd = incGchd,
                includeTriforce = incTriforce,
                includeWii = incWii,
                includePsp = incPsp
            )
        },
        onCancelScraping = { viewModel.cancelScraping() },
        onSkipScrapingStep = { viewModel.skipCurrentScrapeStep() },
        onSetScraperFallbackRegion = { region -> viewModel.setScraperFallbackRegion(region) },
        onSetAutoAcceptRecommendedBoxart = { enabled -> viewModel.setAutoAcceptRecommendedBoxart(enabled) },
        onSetAutoDownloadBoxart = { enabled -> viewModel.setAutoDownloadBoxart(enabled) },
        onClearIgnoredBoxartRoms = { viewModel.clearIgnoredBoxartRoms() },
        onClearBoxartsForSystem = { sys -> viewModel.clearBoxartsForSystem(sys) },
        onClearAllBoxarts = { viewModel.clearAllBoxarts() },
        onBackToGame = {
            onNavigate(if (uiState.isGameLoaded) Screen.GAME else Screen.LIBRARY)
        },
        onGenerateGamelist = { selectedSystemIds, onProgress, onComplete ->
            viewModel.forceGenerateGamelists(selectedSystemIds, onProgress, onComplete)
        },
        onDownloadLogos = { viewModel.downloadLogosFromGitHub() },
        getNativeLogs = { viewModel.getNativeLogs() },
        onSetSaturnLanguage = { lang -> viewModel.setSaturnLanguage(lang) },
        onSetBiosLanguage = { lang -> viewModel.setBiosLanguage(lang) },
        onSetN3dsLanguage = { lang -> viewModel.setN3dsLanguage(lang) },
        onSetPspLanguage = { lang -> viewModel.setPspLanguage(lang) },
        onSetDreamcastRegion = { region -> viewModel.setDreamcastRegion(region) },
        onSetDreamcastLanguage = { lang -> viewModel.setDreamcastLanguage(lang) },
        onSetDreamcastBootToBios = { bootToBios -> viewModel.setDreamcastBootToBios(bootToBios) },
        onSelectUserConfigFolder = { uri -> viewModel.setUserConfigFolderUri(uri) },
        onExportUserConfigFavorites = { callback -> viewModel.exportUserConfigFavorites(callback) },
        onImportUserConfigFavorites = { callback -> viewModel.importUserConfigFavorites(callback) },
        onExportUserConfigKeyMappings = { callback -> viewModel.exportUserConfigKeyMappings(callback) },
        onImportUserConfigKeyMappings = { callback -> viewModel.importUserConfigKeyMappings(callback) },
        onExportUserConfigControlsLayout = { callback -> viewModel.exportUserConfigControlsLayout(callback) },
        onImportUserConfigControlsLayout = { callback -> viewModel.importUserConfigControlsLayout(callback) },
        onExportUserConfigRetroAchievements = { callback -> viewModel.exportUserConfigRetroAchievements(callback) },
        onImportUserConfigRetroAchievements = { callback -> viewModel.importUserConfigRetroAchievements(callback) },
        onExportAllUserConfig = { callback -> viewModel.exportAllUserConfig(callback) },
        onImportAllUserConfig = { callback -> viewModel.importAllUserConfig(callback) },
        getUserConfigStatus = { viewModel.getUserConfigStatus() },
        onCreateUserConfigShareIntent = { viewModel.createUserConfigShareIntent() },
        onSetRaEnabled = { viewModel.setRaEnabled(it) },
        onSetRaHardcoreMode = { viewModel.setRaHardcoreMode(it) },
        onLoginRa = { username, password -> viewModel.loginRetroAchievements(username, password) },
        onLogoutRa = { viewModel.logoutRetroAchievements() },
        onRefreshCurrentGameAchievements = { viewModel.refreshCurrentGameAchievements() },
        onClearRaUnlockedHistory = { viewModel.clearRaUnlockedHistory() }
    )
}



