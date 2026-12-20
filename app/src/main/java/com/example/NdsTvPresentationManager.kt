package com.example

import android.app.Activity
import android.app.Presentation
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.media.MediaRouter
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

enum class NdsTvDisplayMode(val id: String, val title: String, val subtitle: String) {
    AUTO(
        id = "AUTO",
        title = "Automático (Al detectar TV / HDMI / Cast)",
        subtitle = "Al conectar el teléfono a la tele, envía automáticamente la pantalla superior a la TV y deja solo la pantalla táctil abajo en el móvil."
    ),
    FORCE_TV(
        id = "FORCE_TV",
        title = "Forzar Modo TV (Solo 1 Pantalla en el Móvil)",
        subtitle = "Muestra únicamente la pantalla táctil inferior en el teléfono (a tamaño completo 4:3) y envía la superior a la TV."
    ),
    OFF(
        id = "OFF",
        title = "Desactivado (2 Pantallas en el Móvil)",
        subtitle = "Mantiene siempre las dos pantallas apiladas en el teléfono incluso si hay una TV conectada."
    );

    companion object {
        fun fromId(id: String?): NdsTvDisplayMode {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
        }
    }
}

object NdsDualScreenConfig {
    private const val PREFS_NAME = "nds_dual_screen_prefs"
    private const val KEY_TV_MODE = "nds_tv_mode"
    private const val KEY_SWAP_SCREENS = "nds_swap_screens"
    private const val KEY_PORTRAIT_MAX_TOP = "nds_portrait_max_top"
    private const val KEY_COLLAPSE_TOP_BAR = "nds_collapse_top_bar"

    var tvMode by mutableStateOf(NdsTvDisplayMode.AUTO)
        private set

    var swapTvAndPhoneScreens by mutableStateOf(false)
        private set

    var portraitAlignTop by mutableStateOf(true)
        private set

    var collapsePortraitTopBar by mutableStateOf(false)
        private set

    var connectedTvDisplayName by mutableStateOf<String?>(null)
        internal set

    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        tvMode = NdsTvDisplayMode.fromId(prefs.getString(KEY_TV_MODE, NdsTvDisplayMode.AUTO.id))
        swapTvAndPhoneScreens = prefs.getBoolean(KEY_SWAP_SCREENS, false)
        portraitAlignTop = prefs.getBoolean(KEY_PORTRAIT_MAX_TOP, true)
        collapsePortraitTopBar = prefs.getBoolean(KEY_COLLAPSE_TOP_BAR, false)
    }

    fun setMode(context: Context, mode: NdsTvDisplayMode) {
        tvMode = mode
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TV_MODE, mode.id)
            .apply()
    }

    fun setSwapScreens(context: Context, swap: Boolean) {
        swapTvAndPhoneScreens = swap
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SWAP_SCREENS, swap)
            .apply()
    }

    fun setPortraitMaxTop(context: Context, alignTop: Boolean) {
        portraitAlignTop = alignTop
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PORTRAIT_MAX_TOP, alignTop)
            .apply()
    }

    fun setCollapseTopBar(context: Context, collapse: Boolean) {
        collapsePortraitTopBar = collapse
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COLLAPSE_TOP_BAR, collapse)
            .apply()
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun findExternalPresentationDisplay(
    displayManager: DisplayManager?,
    mediaRouter: MediaRouter?
): Display? {
    if (displayManager != null) {
        val presentationDisplays = displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        if (!presentationDisplays.isNullOrEmpty()) {
            return presentationDisplays.first()
        }
        val extraDisplay = displayManager.displays?.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
        if (extraDisplay != null) {
            return extraDisplay
        }
    }
    if (mediaRouter != null) {
        val route = runCatching { mediaRouter.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_VIDEO) }.getOrNull()
        val routeDisplay = route?.presentationDisplay
        if (routeDisplay != null && routeDisplay.displayId != Display.DEFAULT_DISPLAY) {
            return routeDisplay
        }
    }
    return null
}

private class NdsExternalScreenView(context: Context) : View(context) {
    private val srcRect = Rect()
    private val dstRect = Rect()
    private val paint = Paint().apply {
        isFilterBitmap = false
        isDither = false
    }

    private var currentBitmap: Bitmap? = null
    private var showBottomHalfOnTv: Boolean = false
    private var stretchFullScreen: Boolean = false

    init {
        setBackgroundColor(AndroidColor.BLACK)
        keepScreenOn = true
    }

    fun updateFrame(
        bitmap: Bitmap?,
        showBottomOnTv: Boolean,
        smoothFilter: Boolean,
        fullScreenStretch: Boolean
    ) {
        currentBitmap = bitmap
        showBottomHalfOnTv = showBottomOnTv
        paint.isFilterBitmap = smoothFilter
        stretchFullScreen = fullScreenStretch
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(AndroidColor.BLACK)
        val bmp = currentBitmap ?: return
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return

        val viewW = width.toFloat()
        val viewH = height.toFloat()
        if (viewW <= 0f || viewH <= 0f) return

        val isDualStacked = bmp.height > bmp.width
        if (isDualStacked) {
            val halfH = bmp.height / 2
            if (showBottomHalfOnTv) {
                srcRect.set(0, halfH, bmp.width, bmp.height)
            } else {
                srcRect.set(0, 0, bmp.width, halfH)
            }
        } else {
            srcRect.set(0, 0, bmp.width, bmp.height)
        }

        if (stretchFullScreen) {
            dstRect.set(0, 0, width, height)
        } else {
            val targetRatio = 4f / 3f
            val containerRatio = viewW / viewH
            val drawW: Float
            val drawH: Float
            if (containerRatio > targetRatio) {
                drawH = viewH
                drawW = drawH * targetRatio
            } else {
                drawW = viewW
                drawH = drawW / targetRatio
            }
            val left = ((viewW - drawW) / 2f).toInt()
            val top = ((viewH - drawH) / 2f).toInt()
            dstRect.set(left, top, (left + drawW).toInt(), (top + drawH).toInt())
        }

        canvas.drawBitmap(bmp, srcRect, dstRect, paint)
    }
}

private class NdsTvPresentation(
    outerContext: Context,
    display: Display
) : Presentation(outerContext, display) {

    lateinit var screenView: NdsExternalScreenView
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        screenView = NdsExternalScreenView(context)
        setContentView(screenView)
    }

    fun updateFrame(
        bitmap: Bitmap?,
        showBottomOnTv: Boolean,
        smoothFilter: Boolean,
        fullScreenStretch: Boolean
    ) {
        if (::screenView.isInitialized) {
            screenView.updateFrame(bitmap, showBottomOnTv, smoothFilter, fullScreenStretch)
        }
    }
}

/**
 * Monitors external HDMI / Wireless Cast displays via Android DisplayManager and projects
 * the Nintendo DS Top Screen onto the TV using Android Presentation while returning true
 * when the phone should render only the single touch screen.
 */
@Composable
fun rememberNdsTvPresentationState(
    isNds: Boolean,
    frameBitmap: Bitmap?,
    frameTick: Long,
    displayFilter: DisplayFilterMode,
    aspectRatioMode: AspectRatioMode
): Boolean {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        NdsDualScreenConfig.ensureInitialized(context)
    }

    val displayManager = remember(context) {
        context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    }
    val mediaRouter = remember(context) {
        context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter
    }

    var externalDisplay by remember {
        mutableStateOf(findExternalPresentationDisplay(displayManager, mediaRouter))
    }

    DisposableEffect(displayManager, mediaRouter) {
        fun refreshExternalDisplay() {
            val ext = findExternalPresentationDisplay(displayManager, mediaRouter)
            val prevId = externalDisplay?.displayId
            externalDisplay = ext
            NdsDualScreenConfig.connectedTvDisplayName = ext?.name
            if (ext != null && ext.displayId != prevId) {
                TelemetryLogger.log("NDS_TV", "Pantalla externa detectada: ${ext.name} (ID=${ext.displayId})")
            } else if (ext == null && prevId != null) {
                TelemetryLogger.log("NDS_TV", "Pantalla externa desconectada (ID=$prevId)")
            }
        }

        refreshExternalDisplay()

        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = refreshExternalDisplay()
            override fun onDisplayRemoved(displayId: Int) = refreshExternalDisplay()
            override fun onDisplayChanged(displayId: Int) = refreshExternalDisplay()
        }

        val mediaCallback = object : MediaRouter.SimpleCallback() {
            override fun onRouteSelected(router: MediaRouter?, type: Int, info: MediaRouter.RouteInfo?) {
                refreshExternalDisplay()
            }
            override fun onRouteUnselected(router: MediaRouter?, type: Int, info: MediaRouter.RouteInfo?) {
                refreshExternalDisplay()
            }
            override fun onRoutePresentationDisplayChanged(router: MediaRouter?, info: MediaRouter.RouteInfo?) {
                refreshExternalDisplay()
            }
            override fun onRouteChanged(router: MediaRouter?, info: MediaRouter.RouteInfo?) {
                refreshExternalDisplay()
            }
        }

        displayManager?.registerDisplayListener(listener, null)
        runCatching {
            mediaRouter?.addCallback(MediaRouter.ROUTE_TYPE_LIVE_VIDEO, mediaCallback)
        }
        onDispose {
            displayManager?.unregisterDisplayListener(listener)
            runCatching {
                mediaRouter?.removeCallback(mediaCallback)
            }
        }
    }

    val mode = NdsDualScreenConfig.tvMode
    val shouldProjectToTv = isNds && mode != NdsTvDisplayMode.OFF && externalDisplay != null
    val isSingleScreenOnPhone = isNds && (
        mode == NdsTvDisplayMode.FORCE_TV ||
            (mode == NdsTvDisplayMode.AUTO && externalDisplay != null)
        )

    var activePresentation by remember { mutableStateOf<NdsTvPresentation?>(null) }

    DisposableEffect(shouldProjectToTv, externalDisplay?.displayId) {
        var createdPresentation: NdsTvPresentation? = null
        val targetDisplay = externalDisplay
        if (shouldProjectToTv && targetDisplay != null) {
            try {
                val hostContext = context.findHostActivity() ?: context
                createdPresentation = NdsTvPresentation(hostContext, targetDisplay).also { pres ->
                    pres.show()
                    TelemetryLogger.log("NDS_TV", "Presentación de Pantalla Superior NDS iniciada en TV: ${targetDisplay.name}")
                }
                activePresentation = createdPresentation
            } catch (e: Exception) {
                TelemetryLogger.logError("NDS_TV", "No se pudo abrir Presentation en pantalla externa", e)
                activePresentation = null
            }
        } else {
            activePresentation = null
        }

        onDispose {
            try {
                createdPresentation?.dismiss()
            } catch (_: Exception) {
            }
            if (activePresentation === createdPresentation) {
                activePresentation = null
            }
        }
    }

    // Push every new Libretro video frame to the TV Presentation at 60 FPS
    val swapScreens = NdsDualScreenConfig.swapTvAndPhoneScreens
    val isSmooth = displayFilter == DisplayFilterMode.BILINEAR_SMOOTH
    val isFullScreen = aspectRatioMode == AspectRatioMode.FULL_SCREEN

    LaunchedEffect(frameTick, frameBitmap, swapScreens, isSmooth, isFullScreen, activePresentation) {
        activePresentation?.updateFrame(
            bitmap = frameBitmap,
            showBottomOnTv = swapScreens,
            smoothFilter = isSmooth,
            fullScreenStretch = isFullScreen
        )
    }

    return isSingleScreenOnPhone
}

@Composable
fun NdsTvQuickSettingsCard(
    modifier: Modifier = Modifier,
    onOpenCastSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        NdsDualScreenConfig.ensureInitialized(context)
    }

    val tvName = NdsDualScreenConfig.connectedTvDisplayName
    val isTvConnected = tvName != null
    val currentMode = NdsDualScreenConfig.tvMode

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E222A)),
        border = BorderStroke(1.dp, if (isTvConnected) Color(0xFFA3BE8C) else Color(0xFF0288D1))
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = if (isTvConnected) Color(0xFFA3BE8C) else Color(0xFF0288D1),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "📺 Modo TV Doble Pantalla (Nintendo DS)",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = Color(0xFFECEFF4)
                        )
                        Text(
                            text = if (isTvConnected) {
                                "Conectado a TV: $tvName"
                            } else {
                                "TV no detectada • Conecta por Cable USB-C HDMI o Smart View"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTvConnected) Color(0xFFA3BE8C) else Color(0xFFEBCB8B)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(if (isTvConnected) Color(0xFFA3BE8C) else Color(0xFFEBCB8B), CircleShape)
                )
            }

            // Mode Selection Radio Rows
            NdsTvDisplayMode.entries.forEach { mode ->
                val selected = currentMode == mode
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) Color(0xFF2E3948) else Color(0xFF252A34),
                    border = BorderStroke(1.dp, if (selected) Color(0xFF0288D1) else Color(0xFF3B4252)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { NdsDualScreenConfig.setMode(context, mode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { NdsDualScreenConfig.setMode(context, mode) },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF0288D1)),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = if (selected) Color(0xFF88C0D0) else Color(0xFFECEFF4)
                            )
                            Text(
                                text = mode.subtitle,
                                fontSize = 10.sp,
                                color = Color(0xFFD8DEE9),
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }

            // Swap Top/Bottom Screens toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF252A34), RoundedCornerShape(8.dp))
                    .clickable {
                        NdsDualScreenConfig.setSwapScreens(context, !NdsDualScreenConfig.swapTvAndPhoneScreens)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Intercambiar Pantallas (TV ↔ Teléfono)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color(0xFFECEFF4)
                    )
                    Text(
                        text = if (NdsDualScreenConfig.swapTvAndPhoneScreens) {
                            "Actual: Pantalla Inferior en TV • Pantalla Superior en Móvil"
                        } else {
                            "Actual: Pantalla Superior en TV • Pantalla Táctil Inferior en Móvil"
                        },
                        fontSize = 10.sp,
                        color = Color(0xFF88C0D0)
                    )
                }
                Switch(
                    checked = NdsDualScreenConfig.swapTvAndPhoneScreens,
                    onCheckedChange = { NdsDualScreenConfig.setSwapScreens(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF0288D1)
                    )
                )
            }

            // Portrait Top Position toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF252A34), RoundedCornerShape(8.dp))
                    .clickable {
                        NdsDualScreenConfig.setPortraitMaxTop(context, !NdsDualScreenConfig.portraitAlignTop)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Modo Vertical: Subir Pantallas al Máximo (Arriba)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color(0xFFECEFF4)
                    )
                    Text(
                        text = if (NdsDualScreenConfig.portraitAlignTop) {
                            "Activado: Las pantallas se sitúan arriba del todo con proporción real 4:3 sin aplastarse"
                        } else {
                            "Desactivado: Pantallas centradas verticalmente"
                        },
                        fontSize = 10.sp,
                        color = Color(0xFFA3BE8C)
                    )
                }
                Switch(
                    checked = NdsDualScreenConfig.portraitAlignTop,
                    onCheckedChange = { NdsDualScreenConfig.setPortraitMaxTop(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFFA3BE8C)
                    )
                )
            }

            // Button to open Android Cast / Wireless Display settings directly
            Button(
                onClick = {
                    try {
                        val castIntent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(castIntent)
                    } catch (_: Exception) {
                        try {
                            val displayIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(displayIntent)
                        } catch (_: Exception) {
                        }
                    }
                    onOpenCastSettings()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Default.Tv, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Conectar a TV Inalámbrica (Smart View / Cast)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Step-by-step instructions
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF161920),
                border = BorderStroke(1.dp, Color(0xFF3B4252)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "¿Cómo conectar el móvil a la TV para jugar tipo Wii U?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFFEBCB8B)
                        )
                    }
                    Text(
                        text = "1️⃣ Por Cable ( Cero lag ): Conecta un adaptador USB-C a HDMI del teléfono al televisor.\n" +
                            "2️⃣ Sin Cables ( Smart View / Miracast ): Pulsa el botón azul de arriba o abre el panel rápido de tu móvil y activa 'Smart View' / 'Transmitir pantalla' hacia tu TV.\n" +
                            "3️⃣ Importante en Samsung Galaxy: Si al conectar se abre 'Samsung DeX', sal de DeX para usar el modo espejo normal (HDMI/Smart View). La app detectará la TV como Segunda Pantalla automáticamente y enviará SOLO la pantalla de arriba a la tele mientras usas la pantalla táctil abajo en tu móvil.",
                        fontSize = 10.sp,
                        color = Color(0xFFD8DEE9),
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
fun NdsTvConfigDialog(
    onDismiss: () -> Unit
) {
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxDialogHeight = (config.screenHeightDp * 0.88f).dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xF5242933),
                border = BorderStroke(1.5.dp, Color(0xFF0288D1)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth(if (isLandscape) 0.84f else 0.94f)
                    .widthIn(max = if (isLandscape) 600.dp else 480.dp)
                    .heightIn(max = maxDialogHeight)
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = Color(0xFF0288D1))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Configuración de Pantallas NDS y Modo TV",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = Color(0xFFECEFF4)
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color(0xFFD8DEE9))
                        }
                    }

                    NdsTvQuickSettingsCard()

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Listo", color = Color(0xFF2E3440), fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
