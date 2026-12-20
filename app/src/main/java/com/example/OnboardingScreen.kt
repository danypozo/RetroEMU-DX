package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
fun OnboardingScreen(
    state: EmulatorState,
    onRootFolderSelected: (Uri) -> Unit,
    onSecondaryRootFolderSelected: (Uri) -> Unit = {},
    onClearSecondaryRootFolder: () -> Unit = {},
    onBiosFolderSelected: (Uri) -> Unit = {},
    onSetLoadGlobalOperations: (Boolean) -> Unit = {},
    onStartScan: (onComplete: () -> Unit) -> Unit,
    onFinishOnboarding: () -> Unit,
    onDownloadLogos: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    var currentStep by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var refreshPermissionsTrigger by remember { mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(state.isOnboardingCompleted, state.isScanningLibrary, state.startupProgress) {
        if (currentStep == 3 && !state.isScanningLibrary && state.startupProgress >= 0.99f) {
            onFinishOnboarding()
        }
    }

    // Live permission statuses
    var isStorageGranted by remember { mutableStateOf(false) }
    var isBatteryOptIgnored by remember { mutableStateOf(false) }
    var isNotificationsGranted by remember { mutableStateOf(false) }

    // Helper to check live permission states
    fun checkPermissions() {
        // Storage check
        isStorageGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        // Battery optimization check
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        isBatteryOptIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true

        // Notification check (API 33+)
        isNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    // Refresh permissions whenever resuming from system settings or dialogs
    DisposableEffect(lifecycleOwner, refreshPermissionsTrigger) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        checkPermissions()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Launchers for system permissions
    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        checkPermissions()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        checkPermissions()
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onRootFolderSelected(uri)
        }
    }

    val secondaryFolderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onSecondaryRootFolderSelected(uri)
        }
    }

    val biosFolderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onBiosFolderSelected(uri)
        }
    }

    // Main layout
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D1017),
                        Color(0xFF131826),
                        Color(0xFF090B10)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(
                    horizontal = if (isLandscape) 20.dp else 14.dp,
                    vertical = if (isLandscape) 10.dp else 6.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Top Steps Indicator
            OnboardingStepsIndicator(
                currentStep = currentStep,
                totalSteps = 4,
                isLandscape = isLandscape,
                modifier = Modifier.padding(bottom = if (isLandscape) 8.dp else 8.dp)
            )

            // Step Content with animated slide transition
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> -width } + fadeOut()
                        )
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                            slideOutHorizontally { width -> width } + fadeOut()
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "OnboardingStepTransition"
            ) { step ->
                when (step) {
                    0 -> WelcomeStep(
                        isLandscape = isLandscape,
                        onNext = { currentStep = 1 }
                    )
                    1 -> PermissionsStep(
                        isLandscape = isLandscape,
                        isStorageGranted = isStorageGranted,
                        isBatteryOptIgnored = isBatteryOptIgnored,
                        isNotificationsGranted = isNotificationsGranted,
                        onGrantStorage = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                try {
                                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
                                }
                            } else {
                                legacyStorageLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                            refreshPermissionsTrigger++
                        },
                        onGrantBattery = {
                            try {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                            refreshPermissionsTrigger++
                        },
                        onGrantNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onBack = { currentStep = 0 },
                        onNext = { currentStep = 2 }
                    )
                    2 -> FolderSelectionStep(
                        isLandscape = isLandscape,
                        state = state,
                        onOpenFolderPicker = { folderPickerLauncher.launch(null) },
                        onOpenSecondaryFolderPicker = { secondaryFolderPickerLauncher.launch(null) },
                        onClearSecondaryFolder = onClearSecondaryRootFolder,
                        onOpenBiosFolderPicker = { biosFolderPickerLauncher.launch(null) },
                        onSetLoadGlobalOperations = onSetLoadGlobalOperations,
                        onBack = { currentStep = 1 },
                        onSkip = {
                            onFinishOnboarding()
                        },
                        onNext = {
                            currentStep = 3
                            onStartScan {
                                onFinishOnboarding()
                            }
                        },
                        onDownloadLogos = onDownloadLogos
                    )
                    3 -> InitializingStep(
                        isLandscape = isLandscape,
                        state = state,
                        onComplete = {
                            onFinishOnboarding()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepsIndicator(
    currentStep: Int,
    totalSteps: Int,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val stepTitles = listOf("Bienvenida", "Permisos", "Carpeta ROMs", "Sincronización")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isLandscape) 16.dp else 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalSteps) {
            val isCompleted = i < currentStep
            val isCurrent = i == currentStep

            val circleBg = when {
                isCompleted -> Color(0xFF4CAF50)
                isCurrent -> Color(0xFF00E5FF)
                else -> Color(0xFF2C3246)
            }

            val textColor = when {
                isCurrent -> Color(0xFF00E5FF)
                isCompleted -> Color(0xFF81C784)
                else -> Color(0xFF8A93A8)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isLandscape) 22.dp else 24.dp)
                        .clip(CircleShape)
                        .background(circleBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (isLandscape) 14.dp else 14.dp)
                        )
                    } else {
                        Text(
                            text = "${i + 1}",
                            color = if (isCurrent) Color.Black else Color.White,
                            fontSize = if (isLandscape) 11.sp else 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (isLandscape) {
                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = stepTitles.getOrElse(i) { "Paso ${i + 1}" },
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            if (i < totalSteps - 1) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .padding(horizontal = 6.dp)
                        .background(
                            if (i < currentStep) Color(0xFF4CAF50) else Color(0xFF2C3246)
                        )
                )
            }
        }
    }
    if (!isLandscape) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stepTitles.getOrElse(currentStep) { "Paso ${currentStep + 1}" },
            color = Color(0xFF00E5FF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeStep(
    isLandscape: Boolean,
    onNext: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    if (isLandscape) {
        // Landscape layout: 2 Cards side-by-side filling one screen perfectly
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Card: Hero Branding & Action
            Card(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .shadow(
                                    elevation = 16.dp,
                                    shape = CircleShape,
                                    spotColor = Color(0xFF00E5FF).copy(alpha = glowAlpha)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFF1F2B4B), Color(0xFF0F1526))
                                    )
                                )
                                .border(2.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(42.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "RETRO EMULATOR",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.5.sp
                        )

                        Text(
                            text = "Frontend Multi-Sistema Libretro",
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("NES", "SNES", "GB", "GBA", "GENESIS", "PCE", "32X").forEach { tag ->
                                Surface(
                                    color = Color(0xFF1E2638),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        color = Color(0xFF8A93A8),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onNext,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("onboarding_start_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E5FF),
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Comenzar Configuración",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Right Card: Features List
            Card(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    FeatureRow(
                        icon = Icons.Default.SportsEsports,
                        iconTint = Color(0xFF00E5FF),
                        title = "Emulación Multi-Sistema Libretro",
                        description = "Soporte para consolas Nintendo, Sega, NEC y Bandai con núcleos optimizados."
                    )

                    FeatureRow(
                        icon = Icons.Default.Storage,
                        iconTint = Color(0xFFFFB74D),
                        title = "Estructura Estándar ES-DE & RetroBat",
                        description = "Lectura de gamelist.xml, carátulas 2D, wheels, vídeos y guardado automático."
                    )

                    FeatureRow(
                        icon = Icons.Default.Speed,
                        iconTint = Color(0xFF81C784),
                        title = "Máxima Fluidez y Baja Latencia",
                        description = "Filtros CRT/LCD, shaders, mapeo de gamepads físicos y respuesta instantánea."
                    )
                }
            }
        }
    } else {
        // Portrait Layout: Balanced and filled, removing unused black space
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Visual Section
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = CircleShape,
                                spotColor = Color(0xFF00E5FF).copy(alpha = glowAlpha)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF202C4E), Color(0xFF0E1424))
                                )
                            )
                            .border(2.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(56.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "RETRO EMULATOR",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )

                    Text(
                        text = "Frontend de Emulación de Alto Rendimiento",
                        color = Color(0xFF00E5FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Features Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161A28)),
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B334D))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        FeatureRow(
                            icon = Icons.Default.SportsEsports,
                            iconTint = Color(0xFF00E5FF),
                            title = "Emulación Multi-Sistema Libretro",
                            description = "NES, SNES, Game Boy, GBA, Genesis/Megadrive, 32X, PC Engine, WonderSwan y más."
                        )

                        FeatureRow(
                            icon = Icons.Default.Storage,
                            iconTint = Color(0xFFFFB74D),
                            title = "Estructura Estándar ES-DE & RetroBat",
                            description = "Lectura automática de gamelist.xml, carátulas 2D, wheels, vídeos y manuales."
                        )

                        FeatureRow(
                            icon = Icons.Default.Speed,
                            iconTint = Color(0xFF81C784),
                            title = "Máxima Fluidez y Baja Latencia",
                            description = "Filtros CRT/LCD de alta fidelidad, shaders, controles táctiles y gamepads físicos."
                        )
                    }
                }
            }

            // Action Button
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_start_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00E5FF),
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Comenzar Configuración",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = Color(0xFF9AA4BF),
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    isLandscape: Boolean,
    isStorageGranted: Boolean,
    isBatteryOptIgnored: Boolean,
    isNotificationsGranted: Boolean,
    onGrantStorage: () -> Unit,
    onGrantBattery: () -> Unit,
    onGrantNotifications: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val totalPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) 3 else 2
    val grantedPerms = (if (isStorageGranted) 1 else 0) + 
                       (if (isBatteryOptIgnored) 1 else 0) + 
                       (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { if (isNotificationsGranted) 1 else 0 } else 0)
    val allPermissionsGranted = isStorageGranted && isBatteryOptIgnored && 
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || isNotificationsGranted)

    if (isLandscape) {
        // Landscape: Left Card Summary & Nav, Right Card Permissions List
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Card
            Card(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Permisos & Rendimiento",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Para garantizar la máxima velocidad y compatibilidad, debes conceder los 3 requisitos del sistema.",
                            color = Color(0xFF9AA4BF),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            color = if (allPermissionsGranted) Color(0xFF1E3626) else Color(0xFF20283E),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (allPermissionsGranted) Color(0xFF4CAF50).copy(alpha = 0.6f) else Color(0xFF334268)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (allPermissionsGranted) "✓ Todos completados ($grantedPerms/$totalPerms)" else "Completados: $grantedPerms de $totalPerms",
                                    color = if (allPermissionsGranted) Color(0xFF81C784) else Color(0xFF00E5FF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .weight(0.8f)
                                .height(40.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Atrás", fontSize = 12.sp)
                        }

                        Button(
                            onClick = onNext,
                            enabled = allPermissionsGranted,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(40.dp)
                                .testTag("permissions_next_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (allPermissionsGranted) Color(0xFF00E5FF) else Color(0xFF232C3D),
                                contentColor = if (allPermissionsGranted) Color.Black else Color(0xFF636E85),
                                disabledContainerColor = Color(0xFF232C3D),
                                disabledContentColor = Color(0xFF636E85)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (allPermissionsGranted) "Continuar ($grantedPerms/$totalPerms)" else "Faltan permisos ($grantedPerms/$totalPerms)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }

            // Right Card: Permissions Items
            Card(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PermissionItemCard(
                        icon = Icons.Default.Storage,
                        iconTint = Color(0xFF00E5FF),
                        title = "1. Acceso a Todos los Archivos",
                        description = "Escanear ROMs, BIOS y guardar partidas en consola/SD.",
                        isGranted = isStorageGranted,
                        actionLabel = if (isStorageGranted) "Concedido" else "Conceder",
                        onAction = onGrantStorage,
                        testTag = "btn_grant_storage",
                        compact = true
                    )

                    PermissionItemCard(
                        icon = Icons.Default.BatteryChargingFull,
                        iconTint = Color(0xFFFFB74D),
                        title = "2. Batería sin Restricciones",
                        description = "Evita caídas de FPS, cierres o cortes de audio.",
                        isGranted = isBatteryOptIgnored,
                        actionLabel = if (isBatteryOptIgnored) "Activa" else "Desactivar",
                        onAction = onGrantBattery,
                        testTag = "btn_grant_battery",
                        compact = true
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionItemCard(
                            icon = Icons.Default.Notifications,
                            iconTint = Color(0xFFBA68C8),
                            title = "3. Notificaciones del Sistema",
                            description = "Avisos de descargas en segundo plano y guardado.",
                            isGranted = isNotificationsGranted,
                            actionLabel = if (isNotificationsGranted) "Concedido" else "Permitir",
                            onAction = onGrantNotifications,
                            testTag = "btn_grant_notifications",
                            compact = true
                        )
                    }
                }
            }
        }
    } else {
        // Portrait Layout: Sized to fit cleanly on a single S23 viewport without clipping
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Permisos & Rendimiento",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Concede los $totalPerms requisitos para operar a máxima velocidad:",
                    color = Color(0xFF9AA4BF),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                )

                Surface(
                    color = if (allPermissionsGranted) Color(0xFF1E3626) else Color(0xFF1A2238),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (allPermissionsGranted) Color(0xFF4CAF50).copy(alpha = 0.6f) else Color(0xFF334268)
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (allPermissionsGranted) Icons.Default.CheckCircle else Icons.Default.Security,
                            contentDescription = null,
                            tint = if (allPermissionsGranted) Color(0xFF81C784) else Color(0xFF00E5FF),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (allPermissionsGranted) "¡Los $totalPerms requisitos listos!" else "Progreso: $grantedPerms de $totalPerms completados",
                            color = if (allPermissionsGranted) Color(0xFF81C784) else Color(0xFF00E5FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionItemCard(
                        icon = Icons.Default.Storage,
                        iconTint = Color(0xFF00E5FF),
                        title = "1. Todos los Archivos",
                        description = "Escanear ROMs, BIOS y guardar en memoria o tarjeta SD.",
                        isGranted = isStorageGranted,
                        actionLabel = if (isStorageGranted) "Listo" else "Conceder",
                        onAction = onGrantStorage,
                        testTag = "btn_grant_storage",
                        compact = true
                    )

                    PermissionItemCard(
                        icon = Icons.Default.BatteryChargingFull,
                        iconTint = Color(0xFFFFB74D),
                        title = "2. Batería sin Límite",
                        description = "Evita cierres, caídas de FPS o cortes de audio.",
                        isGranted = isBatteryOptIgnored,
                        actionLabel = if (isBatteryOptIgnored) "Activa" else "Permitir",
                        onAction = onGrantBattery,
                        testTag = "btn_grant_battery",
                        compact = true
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionItemCard(
                            icon = Icons.Default.Notifications,
                            iconTint = Color(0xFFBA68C8),
                            title = "3. Notificaciones",
                            description = "Avisos de descargas, carátulas y sincronización.",
                            isGranted = isNotificationsGranted,
                            actionLabel = if (isNotificationsGranted) "Listo" else "Permitir",
                            onAction = onGrantNotifications,
                            testTag = "btn_grant_notifications",
                            compact = true
                        )
                    }
                }
            }

            // Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(0.75f)
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Atrás", maxLines = 1, softWrap = false, fontSize = 13.sp)
                }

                Button(
                    onClick = onNext,
                    enabled = allPermissionsGranted,
                    modifier = Modifier
                        .weight(1.45f)
                        .heightIn(min = 48.dp)
                        .testTag("permissions_next_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (allPermissionsGranted) Color(0xFF00E5FF) else Color(0xFF232C3D),
                        contentColor = if (allPermissionsGranted) Color.Black else Color(0xFF636E85),
                        disabledContainerColor = Color(0xFF232C3D),
                        disabledContentColor = Color(0xFF636E85)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (allPermissionsGranted) "Continuar ($grantedPerms/$totalPerms)" else "Faltan permisos ($grantedPerms/$totalPerms)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (allPermissionsGranted) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
    compact: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161A28)),
        shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isGranted) Color(0xFF4CAF50).copy(alpha = 0.5f) else Color(0xFF2B334D)
        )
    ) {
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isGranted) Color(0xFF4CAF50) else Color(0xFFFFB74D))
                        )
                    }
                    Text(
                        text = description,
                        color = Color(0xFF9AA4BF),
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 82.dp)
                        .testTag(testTag),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGranted) Color(0xFF1E3626) else Color(0xFF1C2744),
                        contentColor = if (isGranted) Color(0xFF81C784) else Color(0xFF00E5FF)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isGranted) Color(0xFF4CAF50).copy(alpha = 0.6f) else Color(0xFF00E5FF).copy(alpha = 0.5f)
                    )
                ) {
                    if (isGranted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(iconTint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isGranted) Color(0xFF4CAF50) else Color(0xFFFFB74D))
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isGranted) "Concedido y Activo" else "Pendiente",
                                color = if (isGranted) Color(0xFF81C784) else Color(0xFFFFB74D),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Text(
                    text = description,
                    color = Color(0xFF9AA4BF),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
                )

                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag(testTag),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGranted) Color(0xFF1E3626) else Color(0xFF1C2744),
                        contentColor = if (isGranted) Color(0xFF81C784) else Color(0xFF00E5FF)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isGranted) Color(0xFF4CAF50).copy(alpha = 0.6f) else Color(0xFF00E5FF).copy(alpha = 0.5f)
                    )
                ) {
                    if (isGranted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = actionLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderSelectionStep(
    isLandscape: Boolean,
    state: EmulatorState,
    onOpenFolderPicker: () -> Unit,
    onOpenSecondaryFolderPicker: () -> Unit = {},
    onClearSecondaryFolder: () -> Unit = {},
    onOpenBiosFolderPicker: () -> Unit,
    onSetLoadGlobalOperations: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onDownloadLogos: () -> Unit = {}
) {
    val hasFolderSelected = state.selectedRomsRootPathUri != null
    val hasSecondaryFolderSelected = state.selectedSecondaryRomsRootPathUri != null
    val hasBiosSelected = state.selectedBiosFolderUri != null
    val canProceed = hasFolderSelected
    val detectedSystems = state.onboardingDetectedSystems
    val biosCount = state.biosStatus?.presentCount ?: 0

    if (isLandscape) {
        // Landscape: Left Card Pickers & Nav, Right Card Detected Systems & BIOS
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Card: Pickers & Action
            Card(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Section 1: Primary ROMs Root Folder
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (hasFolderSelected) Icons.Default.FolderOpen else Icons.Default.Folder,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Carpeta Raíz de ROMs (Principal)",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (hasFolderSelected) {
                                SystemPathResolver.formatUriForDisplay(state.selectedRomsRootPathUri)
                            } else {
                                "Selecciona la carpeta principal (ej. /Roms)"
                            },
                            color = if (hasFolderSelected) Color(0xFF00E5FF) else Color(0xFF8A93A8),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 6.dp)
                        )

                        Button(
                            onClick = onOpenFolderPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("btn_select_roms_folder"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasFolderSelected) Color(0xFF1C2744) else Color(0xFF00E5FF),
                                contentColor = if (hasFolderSelected) Color(0xFF00E5FF) else Color.Black
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = if (hasFolderSelected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF)) else null
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasFolderSelected) "Cambiar Carpeta ROMs" else "Seleccionar Carpeta ROMs",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Section 1b: Secondary ROMs Root Folder (Optional)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (hasSecondaryFolderSelected) Icons.Default.FolderOpen else Icons.Default.Folder,
                                contentDescription = null,
                                tint = Color(0xFF81C784),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ruta Secundaria de ROMs (Opcional)",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (hasSecondaryFolderSelected) {
                                SystemPathResolver.formatUriForDisplay(state.selectedSecondaryRomsRootPathUri)
                            } else {
                                "Opcional: tarjeta SD o carpeta alternativa"
                            },
                            color = if (hasSecondaryFolderSelected) Color(0xFF81C784) else Color(0xFF8A93A8),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 6.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onOpenSecondaryFolderPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("btn_select_secondary_roms_folder"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasSecondaryFolderSelected) Color(0xFF1B2E23) else Color(0xFF232C3D),
                                    contentColor = if (hasSecondaryFolderSelected) Color(0xFF81C784) else Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (hasSecondaryFolderSelected) Color(0xFF81C784) else Color(0xFF3B4863)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasSecondaryFolderSelected) "Cambiar Ruta 2" else "Añadir Ruta Secundaria",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }

                            if (hasSecondaryFolderSelected) {
                                OutlinedButton(
                                    onClick = onClearSecondaryFolder,
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("btn_clear_secondary_roms_folder"),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBF616A)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF9A9A))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Quitar ruta secundaria",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Section 2: BIOS Folder (Optional)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Carpeta de BIOS (Opcional)",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (hasBiosSelected) {
                                state.selectedBiosFolderUri?.lastPathSegment?.substringAfterLast(':') ?: "BIOS (SAF)"
                            } else {
                                "Opcional: detecta BIOS para 32X, Mega CD, Atari, etc."
                            },
                            color = if (hasBiosSelected) Color(0xFFFFB74D) else Color(0xFF8A93A8),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 6.dp)
                        )

                        Button(
                            onClick = onOpenBiosFolderPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("btn_select_bios_folder"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasBiosSelected) Color(0xFF332515) else Color(0xFF232C3D),
                                contentColor = if (hasBiosSelected) Color(0xFFFFB74D) else Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (hasBiosSelected) Color(0xFFFFB74D) else Color(0xFF3B4863)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasBiosSelected) "Cambiar Carpeta BIOS" else "Seleccionar Carpeta BIOS (Opcional)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Section 3: Load Global Operations Toggle (Default ON)
                        Surface(
                            color = Color(0xFF101522),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (state.loadGlobalOperationsOnSetup) Color(0xFF00E5FF).copy(alpha = 0.45f) else Color(0xFF252F48)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetLoadGlobalOperations(!state.loadGlobalOperationsOnSetup) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = null,
                                    tint = if (state.loadGlobalOperationsOnSetup) Color(0xFF00E5FF) else Color(0xFF8A93A8),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cargar Operaciones Globales",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Restaura favoritos, mandos y controles guardados",
                                        color = Color(0xFF8A93A8),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = state.loadGlobalOperationsOnSetup,
                                    onCheckedChange = onSetLoadGlobalOperations,
                                    modifier = Modifier.testTag("switch_load_global_operations_setup"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.Black,
                                        checkedTrackColor = Color(0xFF00E5FF),
                                        uncheckedThumbColor = Color(0xFF9AA4BF),
                                        uncheckedTrackColor = Color(0xFF232C3D)
                                    )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .weight(0.7f)
                                .height(38.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text("Atrás", fontSize = 12.sp)
                        }

                        Button(
                            onClick = onNext,
                            enabled = canProceed,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(38.dp)
                                .testTag("btn_start_sync"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (canProceed) Color(0xFF00E5FF) else Color(0xFF232C3D),
                                contentColor = if (canProceed) Color.Black else Color(0xFF636E85),
                                disabledContainerColor = Color(0xFF232C3D),
                                disabledContentColor = Color(0xFF636E85)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = when {
                                    state.isDownloadingLogos -> "Descargando..."
                                    !hasFolderSelected -> "Selecciona ROMs"
                                    else -> "Sincronizar"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Right Card: Detected Systems & BIOS info
            Card(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Systems detected
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasFolderSelected) "Sistemas detectados (${detectedSystems.size}):" else "Detección de Sistemas:",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (detectedSystems.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (sys in detectedSystems) {
                                Surface(
                                    color = Color(0xFF1E2840),
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334268))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = sys.emoji, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = sys.displayName,
                                            color = Color.White,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (hasFolderSelected) {
                                "No se detectaron subcarpetas de inmediato. Podrás agregarlas en cualquier momento."
                            } else {
                                "Al seleccionar tu carpeta raíz de ROMs, se detectarán automáticamente consolas como nes, snes, gba, genesis, atari, etc."
                            },
                            color = Color(0xFF8A93A8),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // BIOS status summary
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasBiosSelected || biosCount > 0) Icons.Default.CheckCircle else Icons.Default.Storage,
                            contentDescription = null,
                            tint = if (hasBiosSelected || biosCount > 0) Color(0xFF81C784) else Color(0xFFFFB74D),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Estado de BIOS:",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (hasBiosSelected || biosCount > 0) {
                        Surface(
                            color = Color(0xFF1B2E23),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF388E3C).copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "✓ Carpeta BIOS vinculada. Los archivos compatibles se cargan automáticamente en /system/ para Sega 32X, Mega CD, GBA, Atari 5200/7800/Lynx, PC Engine CD y WonderSwan.",
                                color = Color(0xFF81C784),
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "💡 Las BIOS son opcionales durante la bienvenida. Si no seleccionas una carpeta ahora, podrás gestionarlas o importarlas desde Ajustes > BIOS en cualquier momento.",
                            color = Color(0xFF8A93A8),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    } else {
        // Portrait Layout: Organized into 2 uniform cards fitting on a single Galaxy S23 screen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Carpetas de Juegos & BIOS",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Elige la carpeta principal de ROMs y, opcionalmente, una ruta secundaria y tus BIOS.",
                    color = Color(0xFF9AA4BF),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                )

                // 1. Unified ROMs Folders Card (Divided side-by-side buttons: Principal + Secundaria)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161A28)),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (hasFolderSelected) Color(0xFF00E5FF).copy(alpha = 0.5f) else Color(0xFF2B334D)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF00E5FF).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hasFolderSelected) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1. Carpetas de ROMs",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Principal requerida · Ruta secundaria opcional",
                                    color = Color(0xFF9AA4BF),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            color = Color(0xFF101522),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF222A3F)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Principal: ",
                                        color = Color(0xFF9AA4BF),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (hasFolderSelected) {
                                            SystemPathResolver.formatUriForDisplay(state.selectedRomsRootPathUri)
                                        } else {
                                            "Ninguna seleccionada"
                                        },
                                        color = if (hasFolderSelected) Color(0xFF00E5FF) else Color(0xFF8A93A8),
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Secundaria: ",
                                        color = Color(0xFF9AA4BF),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (hasSecondaryFolderSelected) {
                                            SystemPathResolver.formatUriForDisplay(state.selectedSecondaryRomsRootPathUri)
                                        } else {
                                            "Opcional (tarjeta SD o 2ª ruta)"
                                        },
                                        color = if (hasSecondaryFolderSelected) Color(0xFF81C784) else Color(0xFF8A93A8),
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hasSecondaryFolderSelected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = Color(0xFF2B1B22),
                                            shape = RoundedCornerShape(6.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBF616A)),
                                            modifier = Modifier
                                                .clickable { onClearSecondaryFolder() }
                                                .testTag("btn_clear_secondary_roms_folder")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Quitar ruta secundaria",
                                                    tint = Color(0xFFEF9A9A),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Quitar",
                                                    color = Color(0xFFEF9A9A),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Divided uniform action buttons side-by-side
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onOpenFolderPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_select_roms_folder"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasFolderSelected) Color(0xFF1E2846) else Color(0xFF00E5FF),
                                    contentColor = if (hasFolderSelected) Color(0xFF00E5FF) else Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = if (hasFolderSelected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF)) else null
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasFolderSelected) "Principal ✓" else "Principal (Req.)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = onOpenSecondaryFolderPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_select_secondary_roms_folder"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasSecondaryFolderSelected) Color(0xFF1B2E23) else Color(0xFF222B3D),
                                    contentColor = if (hasSecondaryFolderSelected) Color(0xFF81C784) else Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (hasSecondaryFolderSelected) Color(0xFF81C784) else Color(0xFF3B4863)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasSecondaryFolderSelected) "Secundaria ✓" else "Secundaria (Opc.)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (hasFolderSelected && detectedSystems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Sistemas detectados (${detectedSystems.size}):",
                                    color = Color(0xFF81C784),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(detectedSystems) { sys ->
                                    Surface(
                                        color = Color(0xFF1A2238),
                                        shape = RoundedCornerShape(6.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2F3C63))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = sys.emoji, fontSize = 10.5.sp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = sys.displayName,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. BIOS Folder Card (Optional)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161A28)),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (hasBiosSelected) Color(0xFFFFB74D).copy(alpha = 0.5f) else Color(0xFF2B334D)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFB74D).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB74D),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "2. Carpeta de BIOS (Opcional)",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (hasBiosSelected) {
                                        SystemPathResolver.formatUriForDisplay(state.selectedBiosFolderUri)
                                    } else {
                                        "Opcional (no seleccionada)"
                                    },
                                    color = if (hasBiosSelected) Color(0xFFFFB74D) else Color(0xFF8A93A8),
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = "Detecta BIOS para Sega 32X, Mega CD, GBA, Atari, PCE CD y WonderSwan.",
                            color = Color(0xFF9AA4BF),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                        )

                        Button(
                            onClick = onOpenBiosFolderPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_select_bios_folder"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasBiosSelected) Color(0xFF332515) else Color(0xFF222B3D),
                                contentColor = if (hasBiosSelected) Color(0xFFFFB74D) else Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (hasBiosSelected) Color(0xFFFFB74D) else Color(0xFF3B4863)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasBiosSelected) "Cambiar Carpeta de BIOS" else "Seleccionar Carpeta de BIOS",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (hasBiosSelected || biosCount > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = Color(0xFF1B2E23),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF388E3C).copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF81C784),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Carpeta BIOS vinculada y lista para escanear.",
                                        color = Color(0xFF81C784),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 3. Global Operations Toggle Card (Default ON)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetLoadGlobalOperations(!state.loadGlobalOperationsOnSetup) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161A28)),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (state.loadGlobalOperationsOnSetup) Color(0xFF00E5FF).copy(alpha = 0.45f) else Color(0xFF2B334D)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.loadGlobalOperationsOnSetup) Color(0xFF00E5FF).copy(alpha = 0.15f)
                                    else Color(0xFF2B334D).copy(alpha = 0.4f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = if (state.loadGlobalOperationsOnSetup) Color(0xFF00E5FF) else Color(0xFF8A93A8),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cargar Operaciones Globales",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Favoritos, mandos y controles guardados",
                                color = Color(0xFF9AA4BF),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.loadGlobalOperationsOnSetup,
                            onCheckedChange = onSetLoadGlobalOperations,
                            modifier = Modifier.testTag("switch_load_global_operations_setup"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = Color(0xFF00E5FF),
                                uncheckedThumbColor = Color(0xFF9AA4BF),
                                uncheckedTrackColor = Color(0xFF232C3D)
                            )
                        )
                    }
                }
            }

            // Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(0.75f)
                        .heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Atrás", maxLines = 1, softWrap = false, fontSize = 13.sp)
                }

                Button(
                    onClick = onNext,
                    enabled = canProceed,
                    modifier = Modifier
                        .weight(1.45f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_start_sync"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canProceed) Color(0xFF00E5FF) else Color(0xFF232C3D),
                        contentColor = if (canProceed) Color.Black else Color(0xFF636E85),
                        disabledContainerColor = Color(0xFF232C3D),
                        disabledContentColor = Color(0xFF636E85)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = when {
                            state.isDownloadingLogos -> "Descargando..."
                            !hasFolderSelected -> "Selecciona ROMs"
                            else -> "Sincronizar"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasFolderSelected) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (state.isDownloadingLogos) {
        LogosDownloadProgressDialog(state = state)
    }
}

@Composable
fun GamelistLaserScanAnimation(
    modifier: Modifier = Modifier,
    isFinished: Boolean = false,
    isLandscape: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "LaserScanTransition")

    // Laser vertical oscillation across the gamelist document
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserVertical"
    )

    // Magnifying glass horizontal organic sway
    val lupaSway by infiniteTransition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.68f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lupaHorizontal"
    )

    // Pulse for laser glow / lens glint
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    val cardWidth = if (isLandscape) 224.dp else 260.dp
    val minCardHeight = if (isLandscape) 144.dp else 168.dp

    Box(
        modifier = modifier
            .widthIn(min = cardWidth, max = 290.dp)
            .defaultMinSize(minHeight = minCardHeight),
        contentAlignment = Alignment.Center
    ) {
        // 1. The Sheet of Paper (Hoja de fondo) representing gamelist.xml
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minCardHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF182032),
                            Color(0xFF101624),
                            Color(0xFF0C101A)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = if (isFinished) listOf(Color(0xFF4CAF50), Color(0xFF81C784))
                        else listOf(Color(0xFF00E5FF).copy(alpha = 0.8f), Color(0xFF1E88E5).copy(alpha = 0.4f))
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Document Header Tab & Simulated Content
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header bar: "<xml> gamelist.xml"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isFinished) Color(0xFF4CAF50) else Color(0xFF00E5FF))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "gamelist.xml",
                            color = if (isFinished) Color(0xFF81C784) else Color(0xFF80D8FF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = if (isFinished) "✓ OK" else "SCAN",
                        color = if (isFinished) Color(0xFF4CAF50) else Color(0xFF00E5FF),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isFinished) Color(0xFF4CAF50).copy(alpha = 0.2f)
                                else Color(0xFF00E5FF).copy(alpha = 0.15f)
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                // Simulated gamelist entry lines (XML tags & game metadata)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Line 1: <game>
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF00E5FF).copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .weight(0.7f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF5C6B8B).copy(alpha = 0.45f))
                        )
                    }

                    // Line 2: <name> (Game Title)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFFFB74D).copy(alpha = 0.6f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE2E8F0).copy(alpha = 0.65f))
                        )
                    }

                    // Line 3: <desc>
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF81C784).copy(alpha = 0.6f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .weight(0.6f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF64748B).copy(alpha = 0.4f))
                        )
                    }

                    // Line 4: <image>
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFBA68C8).copy(alpha = 0.6f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .weight(0.75f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF475569).copy(alpha = 0.45f))
                        )
                    }

                    // Line 5: </game>
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF00E5FF).copy(alpha = 0.5f))
                    )
                }

                // Footer metadata count indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isFinished) "Metadatos listos" else "Indexando registros...",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        softWrap = true,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF2C3954))
                    )
                }
            }
        }

        // 2. The Laser Beam & The Magnifying Glass (Lupa) drawn with Canvas
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val w = size.width
            val h = size.height

            if (!isFinished) {
                val currentLaserY = laserProgress * h

                // A. Laser Vertical Glow Zone
                val auraHeight = 28f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x4000E5FF),
                            Color(0x8000E5FF),
                            Color(0x4000E5FF),
                            Color.Transparent
                        ),
                        startY = currentLaserY - auraHeight,
                        endY = currentLaserY + auraHeight
                    ),
                    topLeft = Offset(0f, currentLaserY - auraHeight),
                    size = Size(w, auraHeight * 2f)
                )

                // B. Crisp Horizontal Laser Line
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF00E5FF),
                            Color.White,
                            Color(0xFF00E5FF),
                            Color.Transparent
                        )
                    ),
                    start = Offset(4f, currentLaserY),
                    end = Offset(w - 4f, currentLaserY),
                    strokeWidth = 2.5f * pulseGlow,
                    cap = StrokeCap.Round
                )

                // C. Side Emitter Notches
                drawCircle(
                    color = Color(0xFF00E5FF),
                    radius = 3.5f * pulseGlow,
                    center = Offset(6f, currentLaserY)
                )
                drawCircle(
                    color = Color(0xFF00E5FF),
                    radius = 3.5f * pulseGlow,
                    center = Offset(w - 6f, currentLaserY)
                )

                // D. Magnifying Glass (Lupa) inspecting the gamelist
                val lupaCenterX = lupaSway * w
                val lupaCenterY = (laserProgress * 0.75f + 0.12f) * h
                val lensRadius = if (isLandscape) 17f else 22f

                // Lens Glass Background (subtle magnification tint)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x5500E5FF),
                            Color(0x2200E5FF),
                            Color(0x05001020)
                        ),
                        center = Offset(lupaCenterX, lupaCenterY),
                        radius = lensRadius
                    ),
                    radius = lensRadius,
                    center = Offset(lupaCenterX, lupaCenterY)
                )

                // Lens Reticle / Crosshair (+)
                val crosshairSize = 6f
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.8f),
                    start = Offset(lupaCenterX - crosshairSize, lupaCenterY),
                    end = Offset(lupaCenterX + crosshairSize, lupaCenterY),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.8f),
                    start = Offset(lupaCenterX, lupaCenterY - crosshairSize),
                    end = Offset(lupaCenterX, lupaCenterY + crosshairSize),
                    strokeWidth = 1.2f
                )

                // Lens Glass Reflection Arc
                drawArc(
                    color = Color.White.copy(alpha = 0.55f),
                    startAngle = 190f,
                    sweepAngle = 75f,
                    useCenter = false,
                    topLeft = Offset(lupaCenterX - lensRadius + 2f, lupaCenterY - lensRadius + 2f),
                    size = Size((lensRadius - 2f) * 2f, (lensRadius - 2f) * 2f),
                    style = Stroke(width = 1.8f)
                )

                // Lens Rim (Metallic / Cyan Border)
                drawCircle(
                    color = Color(0xFF00E5FF),
                    radius = lensRadius,
                    center = Offset(lupaCenterX, lupaCenterY),
                    style = Stroke(width = 2.5f)
                )

                // Lens Handle (Angled down-right at ~45 degrees)
                val handleStartX = lupaCenterX + lensRadius * 0.707f
                val handleStartY = lupaCenterY + lensRadius * 0.707f
                val handleLength = if (isLandscape) 18f else 24f
                val handleEndX = handleStartX + handleLength * 0.707f
                val handleEndY = handleStartY + handleLength * 0.707f

                drawLine(
                    color = Color(0xFF78909C),
                    start = Offset(handleStartX, handleStartY),
                    end = Offset(handleEndX, handleEndY),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
                // Grip Accent on Handle
                drawLine(
                    color = Color(0xFF00E5FF),
                    start = Offset(handleStartX + 4f, handleStartY + 4f),
                    end = Offset(handleStartX + 10f, handleStartY + 10f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            } else {
                // Completed State: Subtle Green Scan Completion Glow
                drawRoundRect(
                    color = Color(0xFF4CAF50).copy(alpha = 0.12f),
                    topLeft = Offset(0f, 0f),
                    size = Size(w, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
                )
            }
        }
    }
}

@Composable
private fun InitializingStep(
    isLandscape: Boolean,
    state: EmulatorState,
    onComplete: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.startupProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "onboardingProgress"
    )

    val isFinished = animatedProgress >= 0.99f && !state.isScanningLibrary

    if (isLandscape) {
        // Landscape Layout
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Card: Status Icon & Title
            Card(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    GamelistLaserScanAnimation(
                        isFinished = isFinished,
                        isLandscape = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (isFinished) "¡Sistema Listo!" else "Configurando RetroEMU...",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "v${com.aistudio.sega32x.emulator.BuildConfig.VERSION_NAME} • ${RetroSystemRegistry.systems.size} SISTEMAS",
                        color = Color(0xFF81A1C1),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    )

                    Text(
                        text = state.startupStatusMessage.ifBlank { "Preparando recursos y biblioteca..." },
                        color = Color(0xFF00E5FF),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }
            }

            // Right Card: Progress & Live Details (auto-enters library at 100%)
            Card(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141926)),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF252F48))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Progreso de Configuración",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            softWrap = true,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            color = Color(0xFF00E5FF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = Color(0xFF00E5FF),
                        trackColor = Color(0xFF222B42)
                    )

                    if (state.startupDetailsMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = state.startupDetailsMessage,
                            color = Color(0xFFB0B8C8),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            softWrap = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (state.startupTotalGamesFound > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${state.startupTotalGamesFound} juegos detectados",
                            color = Color(0xFF81C784),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            softWrap = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    } else {
        // Portrait Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GamelistLaserScanAnimation(
                isFinished = isFinished,
                isLandscape = false
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (isFinished) "¡Sistema Listo para Jugar!" else "Configurando RetroEMU...",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                softWrap = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "v${com.aistudio.sega32x.emulator.BuildConfig.VERSION_NAME} • ${RetroSystemRegistry.systems.size} SISTEMAS",
                color = Color(0xFF81A1C1),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp)
            )

            Text(
                text = state.startupStatusMessage.ifBlank { "Descargando recursos e indexando..." },
                color = Color(0xFF00E5FF),
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                softWrap = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )

            if (state.startupDetailsMessage.isNotBlank()) {
                Text(
                    text = state.startupDetailsMessage,
                    color = Color(0xFFB0B8C8),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161A28)),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B334D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Progreso de Configuración",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            softWrap = true,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            color = Color(0xFF00E5FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = Color(0xFF00E5FF),
                        trackColor = Color(0xFF222B42)
                    )

                    if (state.startupTotalGamesFound > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${state.startupTotalGamesFound} juegos encontrados",
                            color = Color(0xFF81C784),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            softWrap = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
