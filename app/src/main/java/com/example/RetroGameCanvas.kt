package com.example

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min

enum class AspectRatioMode(val displayName: String, val ratio: Float?) {
    ORIGINAL_10_9("Original 10:9 (160x144)", 160f / 144f),
    CRT_4_3("Retro TV 4:3", 4f / 3f),
    WIDESCREEN_16_9("Panorámico 16:9 (PSP)", 16f / 9f),
    SQUARE_1_1("Square 1:1", 1f),
    FULL_SCREEN("Full Screen (Stretch)", null),
    INTEGER_SCALE("Pixel Perfect (Integer)", null);

    companion object {
        fun fromString(value: String): AspectRatioMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ORIGINAL_10_9
        }
    }
}

enum class DisplayFilterMode(val displayName: String) {
    CRISP_PIXEL("Píxel Nítido Original (Pixel Art)"),
    BILINEAR_SMOOTH("Suavizado Bilineal (Bordes Suaves)"),
    CRT_SCANLINES("CRT Scanlines (TV Clásica de Tubo)"),
    CRT_CURVED("CRT Curvo Vintage (Fósforo y Curvatura)"),
    LCD_GRID("Matriz LCD Retro (Cuadrícula Portátiles)"),
    DMG_GHOSTING("Persistencia Retro (Efecto Fósforo)");

    companion object {
        fun fromString(value: String): DisplayFilterMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LCD_GRID
        }
    }
}

@Composable
fun RetroGameCanvas(
    frameBitmap: Bitmap?,
    frameTick: Long = 0L,
    displayFilter: DisplayFilterMode = DisplayFilterMode.LCD_GRID,
    aspectRatioMode: AspectRatioMode = AspectRatioMode.ORIGINAL_10_9,
    showBezel: Boolean = true,
    screenScale: Float = 1.0f,
    screenScaleX: Float = 1.0f,
    screenScaleY: Float = 1.0f,
    insideCustomBezel: Boolean = false,
    bezelScaleX: Float = 1.0f,
    bezelScaleY: Float = 1.0f,
    screenOffsetX: Float = 0f,
    screenOffsetY: Float = 0f,
    screenRotation: Int = 0,
    coreRotation: Int = 0,
    coreVideoAspectRatio: Float = 0f,
    useHardwareSurface: Boolean = false,
    onSurfaceCreated: ((Surface) -> Unit)? = null,
    onSurfaceDestroyed: (() -> Unit)? = null,
    isNds: Boolean = false,
    isNdsTvMode: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    onPointerInput: ((Int, Int, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeBiosIntroPath by BiosIntroPlaybackManager.activeIntroVideoPath.collectAsState()
    val isBiosIntroMuted by BiosIntroPlaybackManager.isMuted.collectAsState()

    val autoTvSingleScreen = rememberNdsTvPresentationState(
        isNds = isNds,
        frameBitmap = frameBitmap,
        frameTick = frameTick,
        displayFilter = displayFilter,
        aspectRatioMode = aspectRatioMode
    )
    val effectiveNdsTvMode = isNdsTvMode || autoTvSingleScreen
    val swapScreens = NdsDualScreenConfig.swapTvAndPhoneScreens

    val srcRect = remember { Rect() }
    val dstRect = remember { Rect() }
    val paint = remember {
        Paint().apply {
            isFilterBitmap = false
            isDither = false
        }
    }

    val isSmooth = displayFilter == DisplayFilterMode.BILINEAR_SMOOTH
    paint.isFilterBitmap = isSmooth

    LaunchedEffect(Unit) {
        TelemetryLogger.log("SURFACE_LIFE", "surfaceCreated: Canvas de renderizado Compose inicializado en UI.")
    }

    DisposableEffect(Unit) {
        onDispose {
            TelemetryLogger.log("SURFACE_LIFE", "surfaceDestroyed: Canvas de renderizado Compose liberado de la jerarquía.")
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .testTag("retro_game_canvas_container")
            .onSizeChanged { size ->
                TelemetryLogger.log("SURFACE_LIFE", "surfaceChanged: Dimensiones del contenedor de renderizado Compose cambiadas a ${size.width}x${size.height}")
            },
        contentAlignment = contentAlignment
    ) {
        val effectiveScale = screenScale.coerceIn(0.40f, 1.40f)
        val effectiveScaleX = screenScaleX.coerceIn(0.50f, 1.40f)
        val effectiveScaleY = screenScaleY.coerceIn(0.50f, 1.40f)

        // Standard Bezel Project overlays (including Sony-PSP.png) are 1920x1080 (16:9) with a
        // 1432x1073 (74.6% width x 99.4% height) transparent cutout in the center.
        // Fitting inside that window ensures 16:9 systems never have their left/right edges cut off by the bezel.
        val stageMaxW = if (insideCustomBezel) {
            maxWidth.value * (0.746f * bezelScaleX).coerceIn(0.40f, 1.0f)
        } else {
            maxWidth.value
        }
        val stageMaxH = if (insideCustomBezel) {
            maxHeight.value * (0.994f * bezelScaleY).coerceIn(0.40f, 1.0f)
        } else {
            maxHeight.value
        }

        val rawBmpW = frameBitmap?.width ?: if (isNds) 256 else 160
        val rawFullBmpH = frameBitmap?.height ?: if (isNds) 384 else 144
        val isDualStacked = isNds && rawFullBmpH > rawBmpW
        val rawBmpH = if (effectiveNdsTvMode && isDualStacked) {
            (rawFullBmpH / 2).coerceAtLeast(1)
        } else if (isNds && !effectiveNdsTvMode && rawFullBmpH <= rawBmpW) {
            // Ensure dual-screen NDS placeholder before first frame uses 256x384 (2:3) instead of single screen
            rawBmpW * 3 / 2
        } else {
            rawFullBmpH
        }

        val normUserRotation = ((screenRotation % 360) + 360) % 360
        val normCoreRotation = ((coreRotation % 360) + 360) % 360
        val totalRotation = (normUserRotation + normCoreRotation) % 360
        val isUserRotated90or270 = normUserRotation == 90 || normUserRotation == 270
        val isCoreRotated90or270 = normCoreRotation == 90 || normCoreRotation == 270
        val isRotated90or270 = totalRotation == 90 || totalRotation == 270

        val coreOutW = if (isCoreRotated90or270) rawBmpH else rawBmpW
        val coreOutH = if (isCoreRotated90or270) rawBmpW else rawBmpH
        val effectiveBmpW = if (isRotated90or270) rawBmpH else rawBmpW
        val effectiveBmpH = if (isRotated90or270) rawBmpW else rawBmpH

        val hasRealBitmapDims = frameBitmap != null && rawBmpW > 0 && rawBmpH > 0
        val isCorePortraitBuffer = !isNds && hasRealBitmapDims && coreOutH > coreOutW
        val isCorePortraitAspect = !isNds && coreVideoAspectRatio in 0.1f..0.95f
        val isCoreVertical = !isNds && (isCorePortraitBuffer || isCorePortraitAspect)
        val isFinalVertical = !isNds && (isCoreVertical xor isUserRotated90or270)

        val orientedCoreDar = if (coreVideoAspectRatio > 0.1f) {
            val baseCoreDar = when {
                !isNds && isCoreVertical && coreVideoAspectRatio > 1.05f -> 1f / coreVideoAspectRatio
                !isNds && !isCoreVertical && coreVideoAspectRatio < 0.95f -> 1f / coreVideoAspectRatio
                else -> coreVideoAspectRatio
            }
            if (isUserRotated90or270) 1f / baseCoreDar else baseCoreDar
        } else {
            effectiveBmpW.toFloat() / effectiveBmpH.toFloat()
        }

        val (baseW, baseH) = when (aspectRatioMode) {
            AspectRatioMode.ORIGINAL_10_9 -> {
                val targetRatio = if ((isFinalVertical || !hasRealBitmapDims) && coreVideoAspectRatio > 0.1f) {
                    orientedCoreDar
                } else {
                    effectiveBmpW.toFloat() / effectiveBmpH.toFloat()
                }
                val containerRatio = if (stageMaxH > 0f) stageMaxW / stageMaxH else targetRatio
                if (containerRatio > targetRatio) {
                    (stageMaxH * targetRatio) to stageMaxH
                } else {
                    stageMaxW to (stageMaxW / targetRatio)
                }
            }

            AspectRatioMode.WIDESCREEN_16_9 -> {
                val baseRatio = 16f / 9f
                val targetRatio = if (isNds) {
                    if (isRotated90or270) (1f / baseRatio) else baseRatio
                } else {
                    if (isFinalVertical) (1f / baseRatio) else baseRatio
                }
                val containerRatio = if (stageMaxH > 0f) stageMaxW / stageMaxH else targetRatio
                if (containerRatio > targetRatio) {
                    (stageMaxH * targetRatio) to stageMaxH
                } else {
                    stageMaxW to (stageMaxW / targetRatio)
                }
            }

            AspectRatioMode.CRT_4_3 -> {
                val targetRatio = if (isNds) {
                    val baseRatio = if (!effectiveNdsTvMode) (2f / 3f) else (4f / 3f)
                    if (isRotated90or270) (1f / baseRatio) else baseRatio
                } else {
                    if (isFinalVertical) (3f / 4f) else (4f / 3f)
                }
                val containerRatio = if (stageMaxH > 0f) stageMaxW / stageMaxH else targetRatio
                if (containerRatio > targetRatio) {
                    (stageMaxH * targetRatio) to stageMaxH
                } else {
                    stageMaxW to (stageMaxW / targetRatio)
                }
            }

            AspectRatioMode.SQUARE_1_1 -> {
                if (isNds && !effectiveNdsTvMode) {
                    val targetRatio = if (isRotated90or270) 2f else 0.5f
                    val containerRatio = if (stageMaxH > 0f) stageMaxW / stageMaxH else targetRatio
                    if (containerRatio > targetRatio) {
                        (stageMaxH * targetRatio) to stageMaxH
                    } else {
                        stageMaxW to (stageMaxW / targetRatio)
                    }
                } else {
                    val minDim = min(stageMaxW, stageMaxH)
                    minDim to minDim
                }
            }

            AspectRatioMode.FULL_SCREEN -> stageMaxW to stageMaxH

            AspectRatioMode.INTEGER_SCALE -> {
                val maxScaleX = (stageMaxW / effectiveBmpW.toFloat()).toInt()
                val maxScaleY = (stageMaxH / effectiveBmpH.toFloat()).toInt()
                val intScale = min(maxScaleX, maxScaleY)
                if (intScale >= 1) {
                    (effectiveBmpW * intScale).toFloat() to (effectiveBmpH * intScale).toFloat()
                } else {
                    val targetRatio = effectiveBmpW.toFloat() / effectiveBmpH.toFloat()
                    val containerRatio = if (stageMaxH > 0f) stageMaxW / stageMaxH else targetRatio
                    if (containerRatio > targetRatio) {
                        (stageMaxH * targetRatio) to stageMaxH
                    } else {
                        stageMaxW to (stageMaxW / targetRatio)
                    }
                }
            }
        }

        val finalW = (baseW * effectiveScale * effectiveScaleX).coerceAtLeast(1f).dp
        val finalH = (baseH * effectiveScale * effectiveScaleY).coerceAtLeast(1f).dp
        val canvasModifier = Modifier.size(finalW, finalH)

        Box(
            modifier = canvasModifier
                .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                .then(
                    if (isNds && onPointerInput != null) {
                        Modifier.pointerInput(effectiveNdsTvMode) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val initCanvasH = size.height.toFloat()
                                if (!effectiveNdsTvMode && initCanvasH > 0f && (down.position.y / initCanvasH) < 0.49f) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                var lastNormX = 0
                                var lastNormY = 0

                                fun dispatchTouch(pos: Offset, pressed: Boolean) {
                                    val canvasW = size.width.toFloat()
                                    val canvasH = size.height.toFloat()
                                    if (canvasW > 0f && canvasH > 0f) {
                                        val relX = (pos.x / canvasW).coerceIn(0f, 1f)
                                        val relY = (pos.y / canvasH).coerceIn(0f, 1f)
                                        lastNormX = (relX * 65534f - 32767f).toInt().coerceIn(-32767, 32767)
                                        lastNormY = if (effectiveNdsTvMode) {
                                            // Full single canvas maps directly to the bottom touch screen (0..32767)
                                            (relY * 32767f).toInt().coerceIn(0, 32767)
                                        } else {
                                            val clampedRelY = relY.coerceIn(0.5f, 1f)
                                            (clampedRelY * 65534f - 32767f).toInt().coerceIn(0, 32767)
                                        }
                                        onPointerInput(lastNormX, lastNormY, pressed)
                                    }
                                }

                                dispatchTouch(down.position, true)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val activeChange = event.changes.firstOrNull { it.id == down.id }
                                    if (activeChange == null || !activeChange.pressed) break
                                    activeChange.consume()
                                    dispatchTouch(activeChange.position, true)
                                }

                                onPointerInput(lastNormX, lastNormY, false)
                            }
                        }
                    } else Modifier
                )
                .then(
                    if (useHardwareSurface) {
                        Modifier.background(Color.Transparent)
                    } else if (showBezel) {
                        Modifier
                            .shadow(elevation = 8.dp, shape = androidx.compose.ui.graphics.RectangleShape, clip = false)
                            .background(Color.Black, androidx.compose.ui.graphics.RectangleShape)
                            .border(2.dp, Color(0xFF181B20), androidx.compose.ui.graphics.RectangleShape)
                            .clip(androidx.compose.ui.graphics.RectangleShape)
                    } else {
                        Modifier.background(Color.Black)
                    }
                )
                .testTag("retro_game_canvas"),
            contentAlignment = Alignment.Center
        ) {
            if (useHardwareSurface && onSurfaceCreated != null) {
                AndroidView(
                    factory = { context ->
                        SurfaceView(context).apply {
                            setZOrderMediaOverlay(true) // Posicionada delante para que Compose no la tape
                            holder.setFormat(android.graphics.PixelFormat.RGBX_8888)
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(holder: SurfaceHolder) {
                                    TelemetryLogger.log("HW_SURFACE", "SurfaceCreated: ANativeWindow listo.")
                                    onSurfaceCreated(holder.surface)
                                }

                                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                                    TelemetryLogger.log("HW_SURFACE", "SurfaceChanged: ${width}x${height}")
                                }

                                override fun surfaceDestroyed(holder: SurfaceHolder) {
                                    TelemetryLogger.log("HW_SURFACE", "SurfaceDestroyed: Liberando ANativeWindow.")
                                    onSurfaceDestroyed?.invoke()
                                }
                            })
                        }
                    },
                    modifier = Modifier.fillMaxSize().testTag("retro_game_hardware_surface")
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTick // Track frame re-renders

                rotate(degrees = totalRotation.toFloat(), pivot = center) {
                    val drawW = if (isRotated90or270) size.height else size.width
                    val drawH = if (isRotated90or270) size.width else size.height
                    val rectLeft = (size.width - drawW) / 2f
                    val rectTop = (size.height - drawH) / 2f

                    if (frameBitmap != null) {
                        if (effectiveNdsTvMode && frameBitmap.height > frameBitmap.width) {
                            val h = frameBitmap.height
                            if (swapScreens) {
                                srcRect.set(0, 0, frameBitmap.width, h / 2)
                            } else {
                                srcRect.set(0, h / 2, frameBitmap.width, h)
                            }
                        } else {
                            srcRect.set(0, 0, frameBitmap.width, frameBitmap.height)
                        }
                        dstRect.set(
                            rectLeft.toInt(),
                            rectTop.toInt(),
                            (rectLeft + drawW).toInt(),
                            (rectTop + drawH).toInt()
                        )
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawBitmap(frameBitmap, srcRect, dstRect, paint)
                        }
                    } else {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(rectLeft, rectTop),
                            size = Size(drawW, drawH)
                        )
                    }

                    // Render Active Display Shader / Filter Effect
                    when (displayFilter) {
                        DisplayFilterMode.LCD_GRID -> {
                            if (rawBmpW <= 240) {
                                val gridW = if (rawBmpW > 0) rawBmpW.toFloat() else 160f
                                val gridH = if (rawBmpH > 0) rawBmpH.toFloat() else 144f
                                val stepX = drawW / gridW
                                val stepY = drawH / gridH
                                val gridColor = Color(0x33000000) // Subtle grid lines

                                var x = rectLeft
                                while (x <= rectLeft + drawW) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(x, rectTop),
                                        end = Offset(x, rectTop + drawH),
                                        strokeWidth = 1.2f
                                    )
                                    x += stepX
                                }
                                var y = rectTop
                                while (y <= rectTop + drawH) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(rectLeft, y),
                                        end = Offset(rectLeft + drawW, y),
                                        strokeWidth = 1.2f
                                    )
                                    y += stepY
                                }
                                // LCD panel contrast tint
                                drawRect(
                                    color = Color(0x22000000),
                                    topLeft = Offset(rectLeft, rectTop),
                                    size = Size(drawW, drawH)
                                )
                            } else if (rawBmpW <= 320) {
                                // Lightweight scanline pass for 304x224 / 320x224 home & arcade systems
                                val gridH = if (rawBmpH > 0) rawBmpH.toFloat() else 224f
                                val stepY = (drawH / gridH) * 2f
                                val gridColor = Color(0x28000000)
                                var y = rectTop
                                while (y <= rectTop + drawH) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(rectLeft, y),
                                        end = Offset(rectLeft + drawW, y),
                                        strokeWidth = 1.0f
                                    )
                                    y += stepY
                                }
                            }
                        }

                        DisplayFilterMode.CRT_SCANLINES -> {
                            val lineSpacing = (drawH / (if (rawBmpH > 0) rawBmpH.toFloat() else 144f)).coerceAtLeast(1.5f)
                            var y = rectTop
                            while (y < rectTop + drawH) {
                                drawLine(
                                    color = Color(0x77000000),
                                    start = Offset(rectLeft, y),
                                    end = Offset(rectLeft + drawW, y),
                                    strokeWidth = 1.5f
                                )
                                y += lineSpacing
                            }
                            // Rich horizontal phosphor glow
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color(0x44000000)),
                                    center = Offset(rectLeft + drawW / 2f, rectTop + drawH / 2f),
                                    radius = drawW * 0.8f
                                ),
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(drawW, drawH)
                            )
                        }

                        DisplayFilterMode.CRT_CURVED -> {
                            val lineSpacing = (drawH / (if (rawBmpH > 0) rawBmpH.toFloat() else 144f) * 1.2f).coerceAtLeast(2.0f)
                            var y = rectTop
                            while (y < rectTop + drawH) {
                                drawLine(
                                    color = Color(0x88000000),
                                    start = Offset(rectLeft, y),
                                    end = Offset(rectLeft + drawW, y),
                                    strokeWidth = 1.8f
                                )
                                y += lineSpacing
                            }
                            // Curved CRT Vignette border
                            drawRoundRect(
                                color = Color(0xB3000000),
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(drawW, drawH),
                                cornerRadius = CornerRadius(24f, 24f),
                                style = Stroke(width = 16f)
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color(0x66000000)),
                                    center = Offset(rectLeft + drawW / 2f, rectTop + drawH / 2f),
                                    radius = drawW * 0.7f
                                ),
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(drawW, drawH)
                            )
                        }

                        DisplayFilterMode.DMG_GHOSTING -> {
                            val gridW = if (rawBmpW > 0) rawBmpW.toFloat() else 256f
                            val gridH = if (rawBmpH > 0) rawBmpH.toFloat() else 224f
                            val stepX = drawW / gridW
                            val stepY = drawH / gridH
                            val gridColor = Color(0x33000000)

                            var x = rectLeft
                            while (x <= rectLeft + drawW) {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(x, rectTop),
                                    end = Offset(x, rectTop + drawH),
                                    strokeWidth = 1.0f
                                )
                                x += stepX
                            }
                            var y = rectTop
                            while (y <= rectTop + drawH) {
                                drawLine(
                                    color = gridColor,
                                    start = Offset(rectLeft, y),
                                    end = Offset(rectLeft + drawW, y),
                                    strokeWidth = 1.0f
                                )
                                y += stepY
                            }
                            drawRect(
                                color = Color(0x228B956D),
                                topLeft = Offset(rectLeft, rectTop),
                                size = Size(drawW, drawH)
                            )
                        }

                        DisplayFilterMode.BILINEAR_SMOOTH -> {
                            // Smooth bilinear interpolation active
                        }

                        DisplayFilterMode.CRISP_PIXEL -> {
                            // Pure unaltered crisp pixel art
                        }
                    }
                }
            }
            }

            if (activeBiosIntroPath != null) {
                BiosIntroVideoSurface(
                    videoPath = activeBiosIntroPath!!,
                    isMuted = isBiosIntroMuted,
                    onFinished = { BiosIntroPlaybackManager.stopIntro() },
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(50f)
                        .testTag("retro_game_bios_intro_surface")
                )
            }
        }
    }
}

object BiosIntroPlaybackManager {
    private val _activeIntroVideoPath = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val activeIntroVideoPath: kotlinx.coroutines.flow.StateFlow<String?> = _activeIntroVideoPath

    private val _isMuted = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isMuted: kotlinx.coroutines.flow.StateFlow<Boolean> = _isMuted

    @Volatile
    var startTimestampMs: Long = 0L
        private set

    fun startIntro(videoPath: String, muted: Boolean = false) {
        startTimestampMs = System.currentTimeMillis()
        _isMuted.value = muted
        _activeIntroVideoPath.value = videoPath
    }

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
    }

    fun stopIntro() {
        _activeIntroVideoPath.value = null
    }
}

@Composable
private fun BiosIntroVideoSurface(
    videoPath: String,
    isMuted: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mediaPlayerRef = remember(videoPath) { arrayOfNulls<android.media.MediaPlayer>(1) }
    val surfaceRef = remember(videoPath) { arrayOfNulls<Surface>(1) }
    val isReleased = remember(videoPath) { AtomicBoolean(false) }
    val isMutedLatest = remember { booleanArrayOf(isMuted) }
    isMutedLatest[0] = isMuted

    fun releasePlayerSafely() {
        if (!isReleased.compareAndSet(false, true)) return
        val mp = mediaPlayerRef[0]
        mediaPlayerRef[0] = null
        if (mp != null) {
            try { mp.setSurface(null) } catch (_: Exception) {}
            try { if (mp.isPlaying) mp.stop() } catch (_: Exception) {}
            try { mp.release() } catch (_: Exception) {}
        }
        val surf = surfaceRef[0]
        surfaceRef[0] = null
        if (surf != null) {
            try { surf.release() } catch (_: Exception) {}
        }
    }

    fun applyVideoFitTransform(tv: TextureView, viewW: Int, viewH: Int, videoW: Int, videoH: Int) {
        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
        val viewRatio = viewW.toFloat() / viewH.toFloat()
        val videoRatio = videoW.toFloat() / videoH.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        } else {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        }
        tv.setTransform(matrix)
    }

    LaunchedEffect(isMuted) {
        val vol = if (isMuted) 0f else 1f
        try {
            mediaPlayerRef[0]?.setVolume(vol, vol)
        } catch (_: Exception) {}
    }

    DisposableEffect(videoPath) {
        onDispose {
            releasePlayerSafely()
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(videoPath) {
                detectTapGestures(onTap = {
                    TelemetryLogger.log("BIOS", "⏭️ Intro BIOS saltada por toque del usuario")
                    releasePlayerSafely()
                    onFinished()
                })
            }
    ) {
        AndroidView(
            factory = { ctx ->
                val videoDims = intArrayOf(0, 0)
                val startedOnce = AtomicBoolean(false)

                fun startPlaybackOnTexture(tv: TextureView, surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                    if (!startedOnce.compareAndSet(false, true) || isReleased.get()) return
                    try {
                        val surface = Surface(surfaceTexture)
                        surfaceRef[0] = surface
                        val mp = android.media.MediaPlayer()
                        mediaPlayerRef[0] = mp
                        mp.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                .build()
                        )
                        mp.setSurface(surface)

                        val fallbackAsset = if (videoPath.lowercase().contains("psp")) "psp_bios_intro.mp4" else "triforce_bios_intro.mp4"
                        val file = java.io.File(videoPath)
                        var sourceLoaded = false
                        if (file.exists() && file.length() > 0L) {
                            try {
                                java.io.FileInputStream(file).use { fis ->
                                    mp.setDataSource(fis.fd)
                                }
                                sourceLoaded = true
                            } catch (fileErr: Exception) {
                                TelemetryLogger.log("BIOS", "⚠️ Fallo leyendo intro desde archivo (${fileErr.message}), usando asset integrado $fallbackAsset")
                            }
                        }
                        if (!sourceLoaded) {
                            val afd = ctx.assets.openFd(fallbackAsset)
                            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                        }

                        val vol = if (isMutedLatest[0]) 0f else 1f
                        mp.setVolume(vol, vol)
                        mp.isLooping = false

                        mp.setOnVideoSizeChangedListener { _, vw, vh ->
                            if (vw > 0 && vh > 0) {
                                videoDims[0] = vw
                                videoDims[1] = vh
                                tv.post {
                                    applyVideoFitTransform(tv, tv.width.coerceAtLeast(width), tv.height.coerceAtLeast(height), vw, vh)
                                }
                            }
                        }
                        mp.setOnCompletionListener {
                            TelemetryLogger.log("BIOS", "✅ Intro BIOS finalizada correctamente")
                            releasePlayerSafely()
                            onFinished()
                        }
                        mp.setOnErrorListener { _, what, extra ->
                            TelemetryLogger.logError("BIOS", "Error reproduciendo vídeo intro BIOS (what=$what, extra=$extra)")
                            releasePlayerSafely()
                            onFinished()
                            true
                        }
                        mp.setOnPreparedListener { player ->
                            if (isReleased.get()) return@setOnPreparedListener
                            try {
                                val vw = player.videoWidth
                                val vh = player.videoHeight
                                if (vw > 0 && vh > 0) {
                                    videoDims[0] = vw
                                    videoDims[1] = vh
                                    tv.post {
                                        applyVideoFitTransform(tv, tv.width.coerceAtLeast(width), tv.height.coerceAtLeast(height), vw, vh)
                                    }
                                }
                                val currentVol = if (isMutedLatest[0]) 0f else 1f
                                player.setVolume(currentVol, currentVol)
                                TelemetryLogger.log("BIOS", "▶️ Vídeo intro BIOS iniciado (${vw}x${vh}, ${player.duration}ms, vista=${width}x${height})")
                                player.start()
                            } catch (startErr: Exception) {
                                TelemetryLogger.logError("BIOS", "Error al arrancar MediaPlayer de intro BIOS", startErr)
                                releasePlayerSafely()
                                onFinished()
                            }
                        }
                        mp.prepareAsync()
                    } catch (e: Exception) {
                        TelemetryLogger.logError("BIOS", "Excepción preparando vídeo intro BIOS: ${e.message}", e)
                        releasePlayerSafely()
                        onFinished()
                    }
                }

                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                            startPlaybackOnTexture(this@apply, surface, width, height)
                        }

                        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                            if (videoDims[0] > 0 && videoDims[1] > 0) {
                                applyVideoFitTransform(this@apply, width, height, videoDims[0], videoDims[1])
                            }
                        }

                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                            releasePlayerSafely()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                    }
                    if (isAvailable && surfaceTexture != null) {
                        startPlaybackOnTexture(this, surfaceTexture!!, width, height)
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}



