package com.example

import android.content.res.Configuration
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.atan2
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline

internal data class ControlEditContext(
    val isEditing: Boolean = false,
    val offsets: ControlGroupOffsets = ControlGroupOffsets(),
    val onDragElement: (elementId: String, dx: Float, dy: Float) -> Unit = { _, _, _ -> },
    val onSetElementOffset: (elementId: String, x: Float, y: Float) -> Unit = { _, _, _ -> },
    val onSetMultipleElementOffsets: (Map<String, Pair<Float, Float>>) -> Unit = {},
    val selectedIds: Set<String> = emptySet(),
    val onToggleSelect: (elementId: String) -> Unit = {},
    val snapStepPx: Float = 0f
)

internal val LocalControlEditContext = compositionLocalOf { ControlEditContext() }

@Composable
fun Modifier.draggableControlItem(
    id: String,
    shape: Shape = CircleShape,
    accentColor: Color = Color(0xFF88C0D0)
): Modifier {
    val editCtx = LocalControlEditContext.current
    val view = LocalView.current
    val offsetX = editCtx.offsets.getButtonOffsetX(id)
    val offsetY = editCtx.offsets.getButtonOffsetY(id)
    val isSelected = id in editCtx.selectedIds
    val currentOnSetState = rememberUpdatedState(editCtx.onSetElementOffset)
    val currentOnSetMultipleState = rememberUpdatedState(editCtx.onSetMultipleElementOffsets)
    val currentOnToggleSelectState = rememberUpdatedState(editCtx.onToggleSelect)
    val currentSelectedIdsState = rememberUpdatedState(editCtx.selectedIds)
    val currentOffsetsState = rememberUpdatedState(editCtx.offsets)
    val currentSnapState = rememberUpdatedState(editCtx.snapStepPx)
    var currentScreenCenter by remember { mutableStateOf(Offset.Zero) }
    val latestScreenCenter = rememberUpdatedState(currentScreenCenter)
    val screenWidthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val screenCenterX = screenWidthPx / 2f
    val intenseYellow = Color(0xFFFFEA00)

    return this
        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
        .then(
            if (editCtx.isEditing) {
                Modifier
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        val sz = coords.size
                        currentScreenCenter = Offset(pos.x + sz.width / 2f, pos.y + sz.height / 2f)
                    }
                    .border(
                        width = if (isSelected) 2.5.dp else 1.5.dp,
                        color = if (isSelected) intenseYellow else accentColor.copy(alpha = 0.95f),
                        shape = shape
                    )
                    .drawWithContent {
                        drawContent()
                        if (isSelected) {
                            val outline = shape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                color = Color(0x66FFEA00)
                            )
                            drawOutline(
                                outline = outline,
                                color = intenseYellow,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val arm = 5.dp.toPx()
                        val crossColor = if (isSelected) intenseYellow else Color.White.copy(alpha = 0.85f)
                        drawLine(
                            color = crossColor,
                            start = Offset(cx - arm, cy),
                            end = Offset(cx + arm, cy),
                            strokeWidth = if (isSelected) 2.2f else 1.5f
                        )
                        drawLine(
                            color = crossColor,
                            start = Offset(cx, cy - arm),
                            end = Offset(cx, cy + arm),
                            strokeWidth = if (isSelected) 2.2f else 1.5f
                        )
                        drawCircle(
                            color = if (isSelected) intenseYellow else accentColor,
                            radius = if (isSelected) 3.2.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                    .pointerInput(id) {
                        val dragSlop = maxOf(viewConfiguration.touchSlop, 10.dp.toPx())
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            down.consume()
                            val downPos = down.position
                            var movedPastSlop = false
                            var releasedEarly = false
                            var initialDragDx = 0f
                            var initialDragDy = 0f

                            // Phase 1: Detect long-press (~380ms hold without dragging) vs immediate drag
                            val phaseResult = withTimeoutOrNull(380L) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) {
                                        releasedEarly = true
                                        break
                                    }
                                    change.consume()
                                    val moved = change.position - downPos
                                    if (moved.getDistance() > dragSlop) {
                                        movedPastSlop = true
                                        initialDragDx = moved.x
                                        initialDragDy = moved.y
                                        break
                                    }
                                }
                                true
                            }

                            if (phaseResult == null) {
                                // Long-press confirmed: toggle intense yellow multi-selection
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                currentOnToggleSelectState.value(id)
                                // Wait for finger lift cleanly so selecting multiple buttons never causes micro-shifts
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) break
                                    change.consume()
                                }
                                return@awaitEachGesture
                            }

                            if (releasedEarly || !movedPastSlop) {
                                return@awaitEachGesture
                            }

                            // Phase 2: Dragging (either the entire selected yellow group together or this single button)
                            val offsetsSnapshot = currentOffsetsState.value
                            val selectedNow = currentSelectedIdsState.value
                            val isGroupMove = id in selectedNow && selectedNow.size > 1
                            val startX = offsetsSnapshot.getButtonOffsetX(id)
                            val startY = offsetsSnapshot.getButtonOffsetY(id)
                            val groupStartOffsets = if (isGroupMove) {
                                selectedNow.associateWith { selId ->
                                    offsetsSnapshot.getButtonOffsetX(selId) to offsetsSnapshot.getButtonOffsetY(selId)
                                }
                            } else {
                                emptyMap()
                            }
                            val baseScreenCenterX = latestScreenCenter.value.x - startX
                            val baseScreenCenterY = latestScreenCenter.value.y - startY
                            var totalDx = initialDragDx
                            var totalDy = initialDragDy

                            fun applyDragPosition() {
                                val snap = currentSnapState.value
                                val rawX = startX + totalDx
                                val rawY = startY + totalDy
                                val (finalX, finalY) = if (snap > 1f && latestScreenCenter.value != Offset.Zero) {
                                    // Snap the anchor button's exact visual center onto the notebook grid lines
                                    val rawScreenCenterX = baseScreenCenterX + rawX
                                    val rawScreenCenterY = baseScreenCenterY + rawY
                                    val snappedScreenCenterX = screenCenterX + kotlin.math.round((rawScreenCenterX - screenCenterX) / snap) * snap
                                    val snappedScreenCenterY = kotlin.math.round(rawScreenCenterY / snap) * snap
                                    (snappedScreenCenterX - baseScreenCenterX) to (snappedScreenCenterY - baseScreenCenterY)
                                } else {
                                    val fx = if (snap > 1f) (kotlin.math.round(rawX / snap) * snap) else rawX
                                    val fy = if (snap > 1f) (kotlin.math.round(rawY / snap) * snap) else rawY
                                    fx to fy
                                }
                                if (isGroupMove) {
                                    val appliedDx = finalX - startX
                                    val appliedDy = finalY - startY
                                    val batch = groupStartOffsets.mapValues { (_, startPair) ->
                                        (startPair.first + appliedDx) to (startPair.second + appliedDy)
                                    }
                                    currentOnSetMultipleState.value(batch)
                                } else {
                                    currentOnSetState.value(id, finalX, finalY)
                                }
                            }

                            applyDragPosition()

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                val delta = change.position - change.previousPosition
                                if (delta.x != 0f || delta.y != 0f) {
                                    totalDx += delta.x
                                    totalDy += delta.y
                                    applyDragPosition()
                                }
                                change.consume()
                            }
                        }
                    }
            } else {
                Modifier
            }
        )
}

@Composable
internal fun shouldShowClusterHousing(vararg ids: String): Boolean {
    val editCtx = LocalControlEditContext.current
    if (editCtx.isEditing) return false
    return !editCtx.offsets.hasCustomOffsetForAny(*ids)
}

@Composable
fun GameBoyController(
    onButtonChange: (mask: Int) -> Unit,
    onSaveState: () -> Unit,
    onLoadState: () -> Unit,
    onTogglePause: () -> Unit,
    isPaused: Boolean,
    onFastForwardToggle: () -> Unit,
    isFastForward: Boolean,
    onReset: () -> Unit,
    onToggleMute: () -> Unit,
    isMuted: Boolean,
    onToggleOverlay: () -> Unit = {},
    showBezel: Boolean = true,
    isNes: Boolean = false,
    isGba: Boolean = false,
    isSnes: Boolean = false,
    isSega32x: Boolean = false,
    isSegaGenesis: Boolean = false,
    isSegaCd: Boolean = false,
    isSegaMasterSystem: Boolean = false,
    isSegaGameGear: Boolean = false,
    isPce: Boolean = false,
    isSgx: Boolean = false,
    isNgpc: Boolean = false,
    isWs: Boolean = false,
    isWsc: Boolean = false,
    isNds: Boolean = false,
    showQuickActionBar: Boolean = true,
    onExpandBars: (() -> Unit)? = null,
    systemTag: String = "32X",
    segaSixButtonLayout: Boolean = true,
    onToggleSegaSixButtonLayout: (() -> Unit)? = null,
    onAnalogStick: ((port: Int, stickId: Int, x: Float, y: Float) -> Unit)? = null,
    controlsOpacity: Float = 1.0f,
    controlsScale: Float = 1.0f,
    hapticEnabled: Boolean = true,
    hapticIntensity: Float = 1.0f,
    showGcCStick: Boolean = true,
    controlOffsets: ControlGroupOffsets = ControlGroupOffsets(),
    isEditingControls: Boolean = false,
    snapStepPx: Float = 0f,
    onUpdateControlOffsets: ((ControlGroupOffsets) -> Unit)? = null,
    selectedControlIds: Set<String> = emptySet(),
    onToggleControlSelection: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var currentMask by remember { mutableIntStateOf(0) }
    var useJoystick by remember(systemTag) { mutableStateOf(systemTag in listOf("N64", "NINTENDO64", "NINTENDO_64", "DREAMCAST", "DC", "SEGA DREAMCAST", "SEGADREAMCAST", "GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE", "WII", "NINTENDO_WII", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS", "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE")) }

    fun updateMask(newMask: Int) {
        if (currentMask != newMask) {
            currentMask = newMask
            onButtonChange(newMask)
        }
    }

    fun setButtonBit(bit: Int, pressed: Boolean) {
        if (isEditingControls) return
        val newMask = if (pressed) {
            HapticHelper.vibrateButton(context, hapticEnabled, hapticIntensity)
            currentMask or bit
        } else {
            currentMask and bit.inv()
        }
        updateMask(newMask)
    }

    val latestOffsetsState = rememberUpdatedState(controlOffsets)
    val latestOnUpdateState = rememberUpdatedState(onUpdateControlOffsets)
    val latestOnToggleSelectState = rememberUpdatedState(onToggleControlSelection)
    val editContext = ControlEditContext(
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

    CompositionLocalProvider(LocalControlEditContext provides editContext) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = controlsOpacity.coerceIn(0.1f, 1.0f)
                scaleX = controlsScale.coerceIn(0.5f, 1.5f)
                scaleY = controlsScale.coerceIn(0.5f, 1.5f)
            }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Quick Action Emulation Bar (Compact & responsive across all systems including NDS; hides when arrow collapses bars)
        if (showQuickActionBar) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(controlOffsets.quickBarX.roundToInt(), controlOffsets.quickBarY.roundToInt()) }
                    .draggableControlItem("quick_bar", RoundedCornerShape(12.dp), Color(0xFF88C0D0))
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF282C37),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Guardar Partida (Savestate)
                IconButton(
                    onClick = onSaveState,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_save")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Guardar Estado (Savestate)", tint = Color(0xFF88C0D0), modifier = Modifier.size(17.dp))
                }

                // Cargar Partida (Savestate)
                IconButton(
                    onClick = onLoadState,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_load")
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Cargar Estado (Savestate)", tint = Color(0xFFA3BE8C), modifier = Modifier.size(17.dp))
                }

                // Press and hold for fluid continuous rewind
                var isRewindPressed by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            if (isRewindPressed) Color(0xFFEBCB8B) else Color.Transparent,
                            CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isRewindPressed = true
                                    setButtonBit(NativeLibretro.BTN_REWIND, true)
                                    tryAwaitRelease()
                                    isRewindPressed = false
                                    setButtonBit(NativeLibretro.BTN_REWIND, false)
                                }
                            )
                        }
                        .testTag("btn_quick_rewind"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.FastRewind,
                        contentDescription = "Retroceder en el tiempo",
                        tint = if (isRewindPressed) Color(0xFF1E222A) else Color(0xFFEBCB8B),
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_pause")
                ) {
                    Icon(
                        if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pause / Resume",
                        tint = if (isPaused) Color(0xFFA3BE8C) else Color(0xFFEBCB8B),
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onFastForwardToggle,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_fastforward")
                ) {
                    Icon(
                        Icons.Default.FastForward,
                        contentDescription = "Fast Forward",
                        tint = if (isFastForward) Color(0xFFBF616A) else Color(0xFFD8DEE9),
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onToggleOverlay,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_overlay")
                ) {
                    Icon(
                        if (showBezel) Icons.Default.Tv else Icons.Default.AspectRatio,
                        contentDescription = if (showBezel) "Desactivar Overlay (Pantalla Completa)" else "Activar Overlay (Ver Bezel)",
                        tint = if (showBezel) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_sound")
                ) {
                    Icon(
                        if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                        contentDescription = "Mute / Unmute",
                        tint = if (isMuted) Color(0xFFBF616A) else Color(0xFFA3BE8C),
                        modifier = Modifier.size(17.dp)
                    )
                }

                IconButton(
                    onClick = onReset,
                    modifier = Modifier.size(34.dp).testTag("btn_quick_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset Game", tint = Color(0xFFD8DEE9), modifier = Modifier.size(17.dp))
                }
            }
        }
            }
        }

        // L and R Shoulder Buttons (For SNES, GBA, N64, PSX, GC, Wii)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(controlOffsets.shouldersX.roundToInt(), controlOffsets.shouldersY.roundToInt()) }
        ) {
        if (systemTag in listOf("N64", "NINTENDO64", "NINTENDO_64")) {
            N64ShoulderButtons(
                onButtonL = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_L2, pressed) },
                onButtonR = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) }
            )
        } else if (systemTag in listOf("GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE")) {
            GameCubeShoulderButtons(
                onButtonL = { pressed -> setButtonBit(NativeLibretro.BTN_L or NativeLibretro.BTN_L2, pressed) },
                onButtonLSoft = { pressed -> setButtonBit(NativeLibretro.BTN_L3, pressed) },
                onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                onButtonRSoft = { pressed -> setButtonBit(NativeLibretro.BTN_R3, pressed) },
                onButtonR = { pressed -> setButtonBit(NativeLibretro.BTN_R2, pressed) }
            )
        } else if (systemTag in listOf("WII", "NINTENDO_WII", "NINTENDOWII")) {
            WiiShoulderButtons(
                onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                onButtonSidewaysToggle = { pressed -> setButtonBit(NativeLibretro.BTN_L3, pressed) },
                onButtonShake = { pressed -> setButtonBit(NativeLibretro.BTN_R2 or NativeLibretro.BTN_L2, pressed) },
                onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) }
            )
        } else if (systemTag in listOf("PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS")) {
            PlayStationShoulderButtons(
                onButtonL1 = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                onButtonL2 = { pressed -> setButtonBit(NativeLibretro.BTN_L2, pressed) },
                onButtonR1 = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                onButtonR2 = { pressed -> setButtonBit(NativeLibretro.BTN_R2, pressed) },
                onExpandBars = onExpandBars
            )
        } else if (systemTag in listOf("SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN")) {
            ShoulderButtons(
                onButtonL = { pressed -> setButtonBit(NativeLibretro.BTN_L or NativeLibretro.BTN_L2, pressed) },
                onButtonR = { pressed -> setButtonBit(NativeLibretro.BTN_R or NativeLibretro.BTN_R2, pressed) }
            )
        } else if (systemTag in listOf("DREAMCAST", "DC", "SEGA DREAMCAST", "SEGADREAMCAST")) {
            ShoulderButtons(
                onButtonL = { pressed -> setButtonBit(NativeLibretro.BTN_L or NativeLibretro.BTN_L2, pressed) },
                onButtonR = { pressed -> setButtonBit(NativeLibretro.BTN_R or NativeLibretro.BTN_R2, pressed) }
            )
        } else if (isSnes || isGba || isNds || systemTag in listOf("SNES", "SNES_MSU1", "MSU1", "snes_msu1", "SATELLAVIEW", "SUFAMI", "GBA", "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE")) {
            ShoulderButtons(
                onButtonL = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                onButtonR = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                onExpandBars = onExpandBars
            )
        }
        }

        // Main Controls Area: D-Pad/Joystick (Left), Mode Switch (Centered), and Action Buttons (Right)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // D-Pad or Joystick
            Box(
                modifier = Modifier
                    .offset { IntOffset(controlOffsets.dpadX.roundToInt(), controlOffsets.dpadY.roundToInt()) },
                contentAlignment = Alignment.Center
            ) {
                val isGcOrWii = systemTag in listOf("GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE", "WII", "NINTENDO_WII", "NINTENDOWII", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS")
                if (useJoystick) {
                    VirtualJoystick(
                        hapticIntensity = hapticIntensity,
                        onDirectionChange = { dpadMask ->
                            // On GameCube, Wii and 3DS, keep Left Stick / Circle Pad purely analog so it doesn't simultaneously trigger D-Pad bits
                            if (!isGcOrWii) {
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
                            if (systemTag in listOf(
                                    "GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD",
                                    "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE",
                                    "WII", "NINTENDO_WII", "NINTENDOWII",
                                    "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS",
                                    "N64", "NINTENDO64", "NINTENDO_64",
                                    "DREAMCAST", "DC", "SEGA DREAMCAST", "SEGADREAMCAST",
                                    "PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION",
                                    "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN",
                                    "NAOMI", "SEGA NAOMI", "SEGA_NAOMI", "SEGANAOMI",
                                    "NAOMI2", "SEGA NAOMI 2", "SEGA_NAOMI_2", "SEGANAOMI2",
                                    "ATOMISWAVE", "SAMMY ATOMISWAVE", "SAMMY_ATOMISWAVE", "AW"
                                )
                            ) {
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
                        }
                    )
                }
            }

            // Action Buttons: System-specific layouts
            Box(
                modifier = Modifier
                    .offset { IntOffset(controlOffsets.actionX.roundToInt(), controlOffsets.actionY.roundToInt()) }
            ) {
            when {
                systemTag in listOf("GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE") -> {
                    GameCubeActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onCStickChange = { cx, cy -> onAnalogStick?.invoke(0, 1, cx, cy) },
                        isLandscape = isLandscape,
                        showGcCStick = showGcCStick,
                        cStickOffsetX = controlOffsets.cStickX,
                        cStickOffsetY = controlOffsets.cStickY,
                        isEditingControls = isEditingControls,
                        onUpdateCStickOffset = { dx, dy ->
                            onUpdateControlOffsets?.invoke(
                                controlOffsets.copy(
                                    cStickX = controlOffsets.cStickX + dx,
                                    cStickY = controlOffsets.cStickY + dy
                                )
                            )
                        }
                    )
                }
                systemTag in listOf("WII", "NINTENDO_WII", "NINTENDOWII") -> {
                    WiiActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButton1 = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        onButton2 = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        onIrPointerChange = { ix, iy -> onAnalogStick?.invoke(0, 1, ix, iy) },
                        isLandscape = isLandscape
                    )
                }
                systemTag in listOf("N64", "NINTENDO64", "NINTENDO_64") -> {
                    Nintendo64ActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonCUp = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonCDown = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonCLeft = { pressed -> setButtonBit(NativeLibretro.BTN_L2, pressed) },
                        onButtonCRight = { pressed -> setButtonBit(NativeLibretro.BTN_R2, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag in listOf("SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN") -> {
                    SegaGenesisActionButtons(
                        sixButtonMode = true,
                        onToggleSixButtonMode = null,
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                        onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag in listOf("NEOGEO", "NEO_GEO", "NG", "NEOGEOCD", "NEO_GEO_CD", "NEOCD") -> {
                    NeoGeoActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonD = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        isLandscape = isLandscape
                    )
                }
                isSega32x || isSegaGenesis || isSegaCd || systemTag in listOf("32X", "GENESIS", "MD", "MEGADRIVE", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD", "CPS1", "CPS2", "CPS3", "NAOMI", "NAOMI2", "ATOMISWAVE") -> {
                    val isArcade6Btn = systemTag in listOf("CPS1", "CPS2", "CPS3", "NAOMI", "NAOMI2", "ATOMISWAVE")
                    SegaGenesisActionButtons(
                        sixButtonMode = if (isArcade6Btn) true else segaSixButtonLayout,
                        onToggleSixButtonMode = if (isArcade6Btn) null else onToggleSegaSixButtonLayout,
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonC = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                        onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonZ = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) },
                        isArcade = isArcade6Btn,
                        isLandscape = isLandscape
                    )
                }
                isSegaMasterSystem || isSegaGameGear || systemTag == "SMS" || systemTag == "GG" -> {
                    SegaMasterSystemActionButtons(
                        onButton1 = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButton2 = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag in listOf("PSX", "PLAYSTATION", "PS1", "SONY PLAYSTATION", "PSP", "SONY_PSP", "SONY PSP", "PLAYSTATION PORTABLE") -> {
                    PlayStationActionButtons(
                        onButtonTriangle = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonSquare = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonCircle = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonCross = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) }
                    )
                }
                isSnes || isNds || systemTag in listOf("SNES", "SNES_MSU1", "MSU1", "snes_msu1", "SATELLAVIEW", "SUFAMI", "DREAMCAST", "DC", "SEGA DREAMCAST", "SEGADREAMCAST", "NDS", "DS", "NINTENDODS", "NINTENDO_DS", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS") -> {
                    SnesActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonX = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonY = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) }
                    )
                }
                isNes || systemTag == "NES" -> {
                    NesActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonTurboA = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        onButtonTurboB = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) }
                    )
                }
                isGba || systemTag == "GBA" -> {
                    GbaActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        isLandscape = isLandscape
                    )
                }
                isPce || isSgx || systemTag == "PCE" || systemTag == "PCECD" || systemTag == "SGX" || systemTag == "TG16" -> {
                    PceActionButtons(
                        onButtonII = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonI = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        isLandscape = isLandscape
                    )
                }
                isNgpc || systemTag == "NGPC" || systemTag == "NGP" -> {
                    NgpcActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) }
                    )
                }
                isWs || isWsc || systemTag == "WS" || systemTag == "WSC" || systemTag == "WSWAN" || systemTag == "WSWANC" -> {
                    WonderSwanActionButtons(
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag == "ATARI2600" -> {
                    Atari2600ActionButtons(
                        onButtonFire = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag == "ATARI5200" -> {
                    Atari5200ActionButtons(
                        onButtonFire1 = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonFire2 = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag == "ATARI7800" -> {
                    Atari7800ActionButtons(
                        onButton1 = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButton2 = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        isLandscape = isLandscape
                    )
                }
                systemTag == "LYNX" -> {
                    AtariLynxActionButtons(
                        onButtonA = { pressed -> setButtonBit(NativeLibretro.BTN_A, pressed) },
                        onButtonB = { pressed -> setButtonBit(NativeLibretro.BTN_B, pressed) },
                        onButtonOpt1 = { pressed -> setButtonBit(NativeLibretro.BTN_Y, pressed) },
                        onButtonOpt2 = { pressed -> setButtonBit(NativeLibretro.BTN_X, pressed) },
                        isLandscape = isLandscape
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
            }
        }

            // Compact Switch Button centered horizontally on the screen and smaller
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
                    .size(24.dp)
                    .draggableControlItem("btn_dpad_mode_switch", CircleShape, Color(0xFF88C0D0))
                    .background(Color(0xFF2E3440), CircleShape)
                    .border(1.dp, Color(0xFF4C566A), CircleShape)
                    .clickable(enabled = !isEditingControls) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onAnalogStick?.invoke(0, 0, 0f, 0f)
                        useJoystick = !useJoystick
                    }
                    .testTag("btn_dpad_mode_switch"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (useJoystick) Icons.Filled.Gamepad else Icons.Filled.Adjust,
                    contentDescription = "Cambiar control",
                    tint = Color(0xFF88C0D0),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Center control buttons adapted per system
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(controlOffsets.startSelectX.roundToInt(), controlOffsets.startSelectY.roundToInt()) }
        ) {
        when {
            systemTag in listOf("GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE") -> {
                val isTriforceCtrl = systemTag in listOf("TRIFORCE", "SEGA_TRIFORCE", "SEGA TRIFORCE")
                GameCubeCenterControls(
                    showMiniDpad = useJoystick,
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
                    },
                    onButtonStart = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                    onButtonCoin = if (isTriforceCtrl) ({ pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) }) else null
                )
            }
            systemTag in listOf("WII", "NINTENDO_WII", "NINTENDOWII") -> {
                WiiCenterControls(
                    showMiniDpad = useJoystick,
                    onDirectionChange = { dpadMask ->
                        val nonDpad = currentMask and (NativeLibretro.BTN_UP or NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT or NativeLibretro.BTN_RIGHT).inv()
                        updateMask(nonDpad or dpadMask)
                    },
                    onButtonMinus = { pressed -> setButtonBit(NativeLibretro.BTN_L, pressed) },
                    onButtonHome = { pressed -> setButtonBit(NativeLibretro.BTN_R3, pressed) },
                    onButtonPlus = { pressed -> setButtonBit(NativeLibretro.BTN_R, pressed) }
                )
            }
            systemTag in listOf("CPS1", "CPS2", "CPS3", "NEOGEO", "NEO_GEO", "NG", "NAOMI", "NAOMI2", "ATOMISWAVE") -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "COIN",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        testTag = "btn_coin"
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    PillButton(
                        label = "START",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_start"
                    )
                }
            }
            isSegaMasterSystem || isSegaGameGear || systemTag == "SMS" || systemTag == "GG" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "PAUSE / START",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_start"
                    )
                }
            }
            isSega32x || isSegaGenesis || isSegaCd || systemTag in listOf("32X", "GENESIS", "MD", "MEGADRIVE", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "SEGACD", "SCD", "MEGACD", "SEGA_CD", "SEGA CD") -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "MODE",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        testTag = "btn_mode"
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    PillButton(
                        label = "START",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_start"
                    )
                }
            }
            isPce || isSgx || systemTag == "PCE" || systemTag == "PCECD" || systemTag == "SGX" || systemTag == "TG16" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "SELECT",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        testTag = "btn_pce_select"
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    PillButton(
                        label = "RUN",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_pce_run"
                    )
                }
            }
            isNgpc || systemTag == "NGPC" || systemTag == "NGP" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "OPTION",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_ngpc_option"
                    )
                }
            }
            isWs || isWsc || systemTag == "WS" || systemTag == "WSC" || systemTag == "WSWAN" || systemTag == "WSWANC" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "START",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_ws_start"
                    )
                }
            }
            systemTag == "ATARI2600" || systemTag == "ATARI7800" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "SELECT",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        testTag = "btn_atari_select"
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    PillButton(
                        label = "RESET",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_atari_start"
                    )
                }
            }
            systemTag == "ATARI5200" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "RESET",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        testTag = "btn_atari_select"
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    PillButton(
                        label = "START",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_atari_start"
                    )
                }
            }
            systemTag == "LYNX" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "PAUSE",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_lynx_start"
                    )
                }
            }
            else -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton(
                        label = "SELECT",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_SELECT, pressed) },
                        testTag = "btn_select"
                    )

                    Spacer(modifier = Modifier.width(32.dp))

                    PillButton(
                        label = "START",
                        onPressedChange = { pressed -> setButtonBit(NativeLibretro.BTN_START, pressed) },
                        testTag = "btn_start"
                    )
                }
            }
        }
        }
    }
    }
}

@Composable
fun DPadCross(
    onDirectionChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dpadSize = 132.dp
    val armWidth = 44.dp
    val view = LocalView.current
    val editCtx = LocalControlEditContext.current

    val currentOnDirectionChange by rememberUpdatedState(onDirectionChange)

    Box(
        modifier = modifier
            .size(dpadSize)
            .draggableControlItem("left_dpad_stick", CircleShape, Color(0xFF88C0D0))
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var activeMask = calculateDpadMask(down.position, size.width.toFloat(), size.height.toFloat())
                            if (activeMask != 0) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            currentOnDirectionChange(activeMask)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                change.consume()
                                val nextMask = calculateDpadMask(change.position, size.width.toFloat(), size.height.toFloat())
                                if (nextMask != activeMask) {
                                    activeMask = nextMask
                                    currentOnDirectionChange(nextMask)
                                }
                            }

                            currentOnDirectionChange(0)
                        }
                    }
                } else Modifier
            )
            .testTag("gameboy_dpad"),
        contentAlignment = Alignment.Center
    ) {
        // Outer D-Pad Base Indentation (Circle)
        Box(
            modifier = Modifier
                .size(dpadSize)
                .background(Color(0xFF1E222A), CircleShape)
                .border(1.5.dp, Color(0xFF14171D), CircleShape)
        )

        // Seamless Custom D-Pad Cross Drawing
        Canvas(modifier = Modifier.size(dpadSize)) {
            val w = size.width
            val h = size.height
            val arm = armWidth.toPx()
            val corner = 8.dp.toPx()

            val hLeft = 0f
            val hTop = (h - arm) / 2f
            val hRight = w
            val hBottom = (h + arm) / 2f

            val vLeft = (w - arm) / 2f
            val vTop = 0f
            val vRight = (w + arm) / 2f
            val vBottom = h

            // Draw Cross Shadow / Border
            drawRoundRect(
                color = Color(0xFF2E3440),
                topLeft = Offset(hLeft, hTop),
                size = Size(w, arm),
                cornerRadius = CornerRadius(corner, corner)
            )
            drawRoundRect(
                color = Color(0xFF2E3440),
                topLeft = Offset(vLeft, vTop),
                size = Size(arm, h),
                cornerRadius = CornerRadius(corner, corner)
            )

            // Inner Gradient Fill
            val dpadGradient = Brush.verticalGradient(
                listOf(Color(0xFF3B4252), Color(0xFF282C34)),
                startY = 0f,
                endY = h
            )
            drawRoundRect(
                brush = dpadGradient,
                topLeft = Offset(hLeft + 2, hTop + 2),
                size = Size(w - 4, arm - 4),
                cornerRadius = CornerRadius(corner - 2, corner - 2)
            )
            drawRoundRect(
                brush = dpadGradient,
                topLeft = Offset(vLeft + 2, vTop + 2),
                size = Size(arm - 4, h - 4),
                cornerRadius = CornerRadius(corner - 2, corner - 2)
            )

            // Directional Chevrons (Up, Down, Left, Right)
            val triColor = Color(0xFF88C0D0).copy(alpha = 0.5f)
            val triSize = 6.dp.toPx()

            // UP
            val upPath = Path().apply {
                moveTo(w / 2f, vTop + 8.dp.toPx())
                lineTo(w / 2f - triSize, vTop + 8.dp.toPx() + triSize)
                lineTo(w / 2f + triSize, vTop + 8.dp.toPx() + triSize)
                close()
            }
            drawPath(upPath, triColor)

            // DOWN
            val downPath = Path().apply {
                moveTo(w / 2f, vBottom - 8.dp.toPx())
                lineTo(w / 2f - triSize, vBottom - 8.dp.toPx() - triSize)
                lineTo(w / 2f + triSize, vBottom - 8.dp.toPx() - triSize)
                close()
            }
            drawPath(downPath, triColor)

            // LEFT
            val leftPath = Path().apply {
                moveTo(hLeft + 8.dp.toPx(), h / 2f)
                lineTo(hLeft + 8.dp.toPx() + triSize, h / 2f - triSize)
                lineTo(hLeft + 8.dp.toPx() + triSize, h / 2f + triSize)
                close()
            }
            drawPath(leftPath, triColor)

            // RIGHT
            val rightPath = Path().apply {
                moveTo(hRight - 8.dp.toPx(), h / 2f)
                lineTo(hRight - 8.dp.toPx() - triSize, h / 2f - triSize)
                lineTo(hRight - 8.dp.toPx() - triSize, h / 2f + triSize)
                close()
            }
            drawPath(rightPath, triColor)

            // Center Concave Dimple
            drawCircle(
                color = Color(0xFF1E222A),
                radius = 12.dp.toPx(),
                center = Offset(w / 2f, h / 2f)
            )
        }
    }
}

private fun calculateDpadMask(pos: Offset, width: Float, height: Float): Int {
    val cx = width / 2f
    val cy = height / 2f
    val dx = pos.x - cx
    val dy = pos.y - cy
    val dist = kotlin.math.sqrt(dx * dx + dy * dy)

    if (dist < 12f || dist > width * 0.75f) return 0

    val angle = atan2(dy.toDouble(), dx.toDouble()) * (180.0 / Math.PI)

    var mask = 0
    if (angle >= -112.5 && angle <= -67.5) {
        mask = NativeLibretro.BTN_UP
    } else if (angle >= -67.5 && angle <= -22.5) {
        mask = NativeLibretro.BTN_UP or NativeLibretro.BTN_RIGHT
    } else if (angle >= -22.5 && angle <= 22.5) {
        mask = NativeLibretro.BTN_RIGHT
    } else if (angle >= 22.5 && angle <= 67.5) {
        mask = NativeLibretro.BTN_DOWN or NativeLibretro.BTN_RIGHT
    } else if (angle >= 67.5 && angle <= 112.5) {
        mask = NativeLibretro.BTN_DOWN
    } else if (angle >= 112.5 && angle <= 157.5) {
        mask = NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT
    } else if (angle >= 157.5 || angle <= -157.5) {
        mask = NativeLibretro.BTN_LEFT
    } else if (angle >= -157.5 && angle <= -112.5) {
        mask = NativeLibretro.BTN_UP or NativeLibretro.BTN_LEFT
    }
    return mask
}

@Composable
fun GameBoyActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonX: (pressed: Boolean) -> Unit = {},
    onButtonY: (pressed: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val showHousing = shouldShowClusterHousing("btn_action_a", "btn_action_b")
    Box(
        modifier = modifier
            .width(132.dp)
            .height(98.dp)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF282C37), RoundedCornerShape(36.dp))
                        .border(1.5.dp, Color(0xFF1E222A), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // B Button (Bottom-Left)
        ActionButton(
            label = "B",
            onPressed = onButtonB,
            elementId = "btn_action_b",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .testTag("btn_b")
        )

        // A Button (Top-Right)
        ActionButton(
            label = "A",
            onPressed = onButtonA,
            elementId = "btn_action_a",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("btn_a")
        )
    }
}

@Composable
fun SnesActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonX: (pressed: Boolean) -> Unit,
    onButtonY: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val showHousing = shouldShowClusterHousing("btn_action_a", "btn_action_b", "btn_action_x", "btn_action_y")
    Box(
        modifier = modifier
            .size(138.dp)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF282C37), CircleShape)
                        .border(2.dp, Color(0xFF1E222A), CircleShape)
                } else Modifier
            )
            .padding(4.dp)
    ) {
        // X Button (Top - Blue)
        ActionButton(
            label = "X",
            colorTop = Color(0xFF2080E0),
            colorBottom = Color(0xFF1050A0),
            textColor = Color.White,
            onPressed = onButtonX,
            elementId = "btn_action_x",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .testTag("btn_x")
        )

        // Y Button (Left - Green)
        ActionButton(
            label = "Y",
            colorTop = Color(0xFF00B060),
            colorBottom = Color(0xFF007038),
            textColor = Color.White,
            onPressed = onButtonY,
            elementId = "btn_action_y",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag("btn_y")
        )

        // A Button (Right - Red)
        ActionButton(
            label = "A",
            colorTop = Color(0xFFE03030),
            colorBottom = Color(0xFF901818),
            textColor = Color.White,
            onPressed = onButtonA,
            elementId = "btn_action_a",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .testTag("btn_a")
        )

        // B Button (Bottom - Yellow)
        ActionButton(
            label = "B",
            colorTop = Color(0xFFE0A000),
            colorBottom = Color(0xFF906000),
            textColor = Color(0xFF1E1E1E),
            onPressed = onButtonB,
            elementId = "btn_action_b",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("btn_b")
        )
    }
}

@Composable
fun PlayStationActionButtons(
    onButtonTriangle: (pressed: Boolean) -> Unit,
    onButtonCircle: (pressed: Boolean) -> Unit,
    onButtonCross: (pressed: Boolean) -> Unit,
    onButtonSquare: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val showHousing = shouldShowClusterHousing("btn_psx_triangle", "btn_psx_square", "btn_psx_circle", "btn_psx_cross")
    Box(
        modifier = modifier
            .size(142.dp)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF282C37), CircleShape)
                        .border(2.dp, Color(0xFF1E222A), CircleShape)
                } else Modifier
            )
            .padding(4.dp)
    ) {
        // Triangle △ (Top - Green) -> BTN_X
        ActionButton(
            label = "△",
            colorTop = Color(0xFF00E676),
            colorBottom = Color(0xFF00897B),
            textColor = Color.White,
            onPressed = onButtonTriangle,
            elementId = "btn_psx_triangle",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .testTag("btn_psx_triangle")
        )

        // Square □ (Left - Pink) -> BTN_Y
        ActionButton(
            label = "□",
            colorTop = Color(0xFFFF4081),
            colorBottom = Color(0xFFC2185B),
            textColor = Color.White,
            onPressed = onButtonSquare,
            elementId = "btn_psx_square",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag("btn_psx_square")
        )

        // Circle ○ (Right - Red) -> BTN_A
        ActionButton(
            label = "○",
            colorTop = Color(0xFFFF1744),
            colorBottom = Color(0xFFB71C1C),
            textColor = Color.White,
            onPressed = onButtonCircle,
            elementId = "btn_psx_circle",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .testTag("btn_psx_circle")
        )

        // Cross ✕ (Bottom - Blue) -> BTN_B
        ActionButton(
            label = "✕",
            colorTop = Color(0xFF2979FF),
            colorBottom = Color(0xFF0D47A1),
            textColor = Color.White,
            onPressed = onButtonCross,
            elementId = "btn_psx_cross",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("btn_psx_cross")
        )
    }
}

@Composable
fun PlayStationShoulderButtons(
    onButtonL1: (pressed: Boolean) -> Unit,
    onButtonL2: (pressed: Boolean) -> Unit,
    onButtonR1: (pressed: Boolean) -> Unit,
    onButtonR2: (pressed: Boolean) -> Unit,
    onExpandBars: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ShoulderButton(
                label = "L2",
                onPressed = onButtonL2,
                testTag = "btn_l2",
                modifier = Modifier.width(62.dp)
            )
            ShoulderButton(
                label = "L1",
                onPressed = onButtonL1,
                testTag = "btn_l1",
                modifier = Modifier.width(62.dp)
            )
        }
        if (onExpandBars != null) {
            IconButton(
                onClick = onExpandBars,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("btn_expand_bars_between_lr")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Mostrar barras",
                    tint = Color(0xFFEBCB8B),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ShoulderButton(
                label = "R1",
                onPressed = onButtonR1,
                testTag = "btn_r1",
                modifier = Modifier.width(62.dp)
            )
            ShoulderButton(
                label = "R2",
                onPressed = onButtonR2,
                testTag = "btn_r2",
                modifier = Modifier.width(62.dp)
            )
        }
    }
}

@Composable
fun N64ShoulderButtons(
    onButtonL: (pressed: Boolean) -> Unit,
    onButtonZ: (pressed: Boolean) -> Unit,
    onButtonR: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShoulderButton(
            label = "L",
            onPressed = onButtonL,
            testTag = "btn_l",
            modifier = Modifier.width(80.dp)
        )
        ShoulderButton(
            label = "Z",
            onPressed = onButtonZ,
            testTag = "btn_z",
            modifier = Modifier.width(80.dp)
        )
        ShoulderButton(
            label = "R",
            onPressed = onButtonR,
            testTag = "btn_r",
            modifier = Modifier.width(80.dp)
        )
    }
}

@Composable
fun ShoulderButtons(
    onButtonL: (pressed: Boolean) -> Unit,
    onButtonR: (pressed: Boolean) -> Unit,
    onExpandBars: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShoulderButton(
            label = "L",
            onPressed = onButtonL,
            testTag = "btn_l"
        )
        if (onExpandBars != null) {
            IconButton(
                onClick = onExpandBars,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("btn_expand_bars_between_lr")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Mostrar barras",
                    tint = Color(0xFFEBCB8B),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        ShoulderButton(
            label = "R",
            onPressed = onButtonR,
            testTag = "btn_r"
        )
    }
}

@Composable
fun Nintendo64ActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonCUp: (pressed: Boolean) -> Unit,
    onButtonCDown: (pressed: Boolean) -> Unit,
    onButtonCLeft: (pressed: Boolean) -> Unit,
    onButtonCRight: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Main Action A (Green) and B (Blue)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActionButton(
                label = "B",
                colorTop = Color(0xFF1E88E5),
                colorBottom = Color(0xFF0D47A1),
                textColor = Color.White,
                onPressed = onButtonB,
                elementId = "btn_n64_b",
                modifier = Modifier.testTag("btn_n64_b")
            )
            ActionButton(
                label = "A",
                colorTop = Color(0xFF43A047),
                colorBottom = Color(0xFF1B5E20),
                textColor = Color.White,
                onPressed = onButtonA,
                elementId = "btn_n64_a",
                modifier = Modifier.testTag("btn_n64_a")
            )
        }

        // 4 Yellow C-Buttons Diamond
        val showCHousing = shouldShowClusterHousing("btn_c_up", "btn_c_down", "btn_c_left", "btn_c_right")
        Box(
            modifier = Modifier
                .size(if (isLandscape) 90.dp else 105.dp)
                .then(
                    if (showCHousing) {
                        Modifier
                            .background(Color(0xFF2E3440).copy(alpha = 0.6f), CircleShape)
                            .border(1.dp, Color(0xFF4C566A), CircleShape)
                    } else Modifier
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            MiniCButton(
                label = "▲",
                onPressed = onButtonCUp,
                elementId = "btn_c_up",
                modifier = Modifier.align(Alignment.TopCenter).testTag("btn_c_up")
            )
            MiniCButton(
                label = "▼",
                onPressed = onButtonCDown,
                elementId = "btn_c_down",
                modifier = Modifier.align(Alignment.BottomCenter).testTag("btn_c_down")
            )
            MiniCButton(
                label = "◀",
                onPressed = onButtonCLeft,
                elementId = "btn_c_left",
                modifier = Modifier.align(Alignment.CenterStart).testTag("btn_c_left")
            )
            MiniCButton(
                label = "▶",
                onPressed = onButtonCRight,
                elementId = "btn_c_right",
                modifier = Modifier.align(Alignment.CenterEnd).testTag("btn_c_right")
            )
        }
    }
}

@Composable
fun MiniCButton(
    label: String,
    onPressed: (pressed: Boolean) -> Unit,
    elementId: String = "btn_c_$label",
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    Box(
        modifier = modifier
            .size(28.dp)
            .draggableControlItem(elementId, CircleShape, Color(0xFFFBC02D))
            .shadow(if (isDown) 1.dp else 2.dp, CircleShape)
            .background(
                if (isDown) Color(0xFFF57F17) else Color(0xFFFBC02D),
                CircleShape
            )
            .border(1.dp, Color(0xFFE65100), CircleShape)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFF212121),
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun ShoulderButton(
    label: String,
    onPressed: (pressed: Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)

    Box(
        modifier = modifier
            .width(110.dp)
            .height(26.dp)
            .draggableControlItem(testTag.ifBlank { "btn_shoulder_${label.lowercase()}" }, shape, Color(0xFFB48EAD))
            .shadow(if (isDown) 1.dp else 3.dp, shape)
            .background(
                if (isDown) Color(0xFF4C566A) else Color(0xFFD8DEE9),
                shape
            )
            .border(1.dp, Color(0xFF2E3440), shape)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isDown) Color(0xFFECEFF4) else Color(0xFF2E3440),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun ActionButton(
    label: String,
    onPressed: (pressed: Boolean) -> Unit,
    colorTop: Color = Color(0xFFA62A5A),
    colorBottom: Color = Color(0xFF8B1E4B),
    textColor: Color = Color.White,
    elementId: String = "btn_action_${label.lowercase()}",
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current

    Box(
        modifier = modifier
            .size(42.dp)
            .draggableControlItem(elementId, CircleShape, Color(0xFFA3BE8C))
            .shadow(if (isDown) 2.dp else 4.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        if (isDown) colorBottom else colorTop,
                        colorBottom
                    )
                ),
                CircleShape
            )
            .border(1.5.dp, colorBottom, CircleShape)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        // Convex button subtle highlight ring
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(Color(0x18FFFFFF), CircleShape)
        )

        Text(
            text = label,
            color = textColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif
        )
    }
}

@Composable
fun PillButton(
    label: String,
    onPressedChange: (pressed: Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current

    Column(
        modifier = modifier
            .draggableControlItem(testTag.ifBlank { "btn_pill_${label.lowercase()}" }, RoundedCornerShape(10.dp), Color(0xFFEBCB8B))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .rotate(-25f)
                .width(44.dp)
                .height(14.dp)
                .shadow(if (isDown) 1.dp else 2.dp, RoundedCornerShape(7.dp))
                .background(
                    if (isDown) Color(0xFF434C5E) else Color(0xFF707888),
                    RoundedCornerShape(7.dp)
                )
                .border(1.dp, Color(0xFF2E3440), RoundedCornerShape(7.dp))
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isDown = true
                                    onPressedChange(true)
                                    tryAwaitRelease()
                                    isDown = false
                                    onPressedChange(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag(testTag)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            color = Color(0xFFD8DEE9),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

// -------------------------------------------------------------
// SEGA 3-BUTTON & 6-BUTTON CONTROLLER (Mega Drive / Genesis)
// -------------------------------------------------------------
@Composable
fun SegaGenesisActionButtons(
    sixButtonMode: Boolean = false,
    onToggleSixButtonMode: (() -> Unit)? = null,
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonC: (pressed: Boolean) -> Unit,
    onButtonX: (pressed: Boolean) -> Unit,
    onButtonY: (pressed: Boolean) -> Unit,
    onButtonZ: (pressed: Boolean) -> Unit,
    isArcade: Boolean = false,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val grayTop = Color(0xFF3B4048)
    val grayBottom = Color(0xFF1E2126)
    val grayHighlight = Color(0xFF64748B)
    val textColor = Color(0xFFF1F5F9)

    val editCtx = LocalControlEditContext.current

    if (sixButtonMode) {
        // 6-BUTTON LAYOUT (Diagonal slant: X, Y, Z above, A, B, C below)
        val topSize = if (isLandscape) 34.dp else 37.dp
        val botSize = if (isLandscape) 40.dp else 44.dp
        val containerWidth = if (isLandscape) 162.dp else 168.dp
        val containerHeight = if (isLandscape) 100.dp else 110.dp

        Box(
            modifier = modifier
                .width(containerWidth)
                .height(containerHeight)
        ) {
            // Quick 3B/6B toggle pill
            if (onToggleSixButtonMode != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x33000000),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x44FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .draggableControlItem("btn_sega_mode_toggle", RoundedCornerShape(8.dp), Color(0xFF38BDF8))
                        .then(
                            if (!editCtx.isEditing) {
                                Modifier.clickable { onToggleSixButtonMode() }
                            } else Modifier
                        )
                ) {
                    Text(
                        text = "6B",
                        color = Color(0xFF38BDF8),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            // Top Row (X, Y, Z) - Slanted upward to the right
            SegaActionButton(
                label = "X",
                onPressed = onButtonX,
                size = topSize,
                colorTop = if (isArcade) Color(0xFF2196F3) else grayTop,
                colorBottom = if (isArcade) Color(0xFF0D47A1) else grayBottom,
                borderHighlight = if (isArcade) Color(0xFF64B5F6) else grayHighlight,
                textColor = if (isArcade) Color.White else textColor,
                testTag = "btn_sega_x",
                modifier = Modifier.offset(x = 24.dp, y = 14.dp)
            )
            SegaActionButton(
                label = "Y",
                onPressed = onButtonY,
                size = topSize,
                colorTop = if (isArcade) Color(0xFFFFCA28) else grayTop,
                colorBottom = if (isArcade) Color(0xFFF57F17) else grayBottom,
                borderHighlight = if (isArcade) Color(0xFFFFEE58) else grayHighlight,
                textColor = if (isArcade) Color(0xFF1A1C1E) else textColor,
                testTag = "btn_sega_y",
                modifier = Modifier.offset(x = 68.dp, y = 7.dp)
            )
            SegaActionButton(
                label = "Z",
                onPressed = onButtonZ,
                size = topSize,
                colorTop = if (isArcade) Color(0xFF43A047) else grayTop,
                colorBottom = if (isArcade) Color(0xFF1B5E20) else grayBottom,
                borderHighlight = if (isArcade) Color(0xFF81C784) else grayHighlight,
                textColor = if (isArcade) Color.White else textColor,
                testTag = "btn_sega_z",
                modifier = Modifier.offset(x = 112.dp, y = 0.dp)
            )

            // Bottom Row (A, B, C) - Slanted upward to the right
            SegaActionButton(
                label = "A",
                onPressed = onButtonA,
                size = botSize,
                colorTop = if (isArcade) Color(0xFFE53935) else grayTop,
                colorBottom = if (isArcade) Color(0xFFB71C1C) else grayBottom,
                borderHighlight = if (isArcade) Color(0xFFEF5350) else grayHighlight,
                textColor = if (isArcade) Color.White else textColor,
                testTag = "btn_sega_a",
                modifier = Modifier.offset(x = 16.dp, y = 56.dp)
            )
            SegaActionButton(
                label = "B",
                onPressed = onButtonB,
                size = botSize,
                colorTop = if (isArcade) Color(0xFFFF7043) else grayTop,
                colorBottom = if (isArcade) Color(0xFFD84315) else grayBottom,
                borderHighlight = if (isArcade) Color(0xFFFFAB91) else grayHighlight,
                textColor = if (isArcade) Color.White else textColor,
                testTag = "btn_sega_b",
                modifier = Modifier.offset(x = 64.dp, y = 47.dp)
            )
            SegaActionButton(
                label = "C",
                onPressed = onButtonC,
                size = botSize,
                colorTop = if (isArcade) Color(0xFFAB47BC) else grayTop,
                colorBottom = if (isArcade) Color(0xFF4A148C) else grayBottom,
                borderHighlight = if (isArcade) Color(0xFFCE93D8) else grayHighlight,
                textColor = if (isArcade) Color.White else textColor,
                testTag = "btn_sega_c",
                modifier = Modifier.offset(x = 112.dp, y = 38.dp)
            )
        }
    } else {
        // 3-BUTTON LAYOUT: Ergonomic diagonal arc [A] [B] [C]
        val btnSize = if (isLandscape) 46.dp else 50.dp
        val containerWidth = if (isLandscape) 164.dp else 170.dp
        val containerHeight = if (isLandscape) 88.dp else 94.dp

        Box(
            modifier = modifier
                .width(containerWidth)
                .height(containerHeight)
        ) {
            // Quick 3B/6B toggle pill
            if (onToggleSixButtonMode != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x33000000),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x44FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .draggableControlItem("btn_sega_mode_toggle", RoundedCornerShape(8.dp), Color(0xFF38BDF8))
                        .then(
                            if (!editCtx.isEditing) {
                                Modifier.clickable { onToggleSixButtonMode() }
                            } else Modifier
                        )
                ) {
                    Text(
                        text = "3B",
                        color = Color(0xFF94A3B8),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            // Button A (Left, lowest)
            SegaActionButton(
                label = "A",
                onPressed = onButtonA,
                size = btnSize,
                colorTop = grayTop,
                colorBottom = grayBottom,
                borderHighlight = grayHighlight,
                textColor = textColor,
                testTag = "btn_sega_a",
                modifier = Modifier.offset(x = 8.dp, y = 34.dp)
            )

            // Button B (Center, middle height)
            SegaActionButton(
                label = "B",
                onPressed = onButtonB,
                size = btnSize,
                colorTop = grayTop,
                colorBottom = grayBottom,
                borderHighlight = grayHighlight,
                textColor = textColor,
                testTag = "btn_sega_b",
                modifier = Modifier.offset(x = 60.dp, y = 17.dp)
            )

            // Button C (Right, highest)
            SegaActionButton(
                label = "C",
                onPressed = onButtonC,
                size = btnSize,
                colorTop = grayTop,
                colorBottom = grayBottom,
                borderHighlight = grayHighlight,
                textColor = textColor,
                testTag = "btn_sega_c",
                modifier = Modifier.offset(x = 112.dp, y = 0.dp)
            )
        }
    }
}

// -------------------------------------------------------------
// SEGA 2-BUTTON CONTROLLER (Master System / Game Gear)
// -------------------------------------------------------------
@Composable
fun SegaMasterSystemActionButtons(
    onButton1: (pressed: Boolean) -> Unit,
    onButton2: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val boxWidth = if (isLandscape) 124.dp else 130.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp

    val blueTop = Color(0xFF0070F3)
    val blueBottom = Color(0xFF003DA5)
    val blueHighlight = Color(0xFF38BDF8)

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
    ) {
        // Button 1 (Bottom-Left)
        SegaActionButton(
            label = "1",
            onPressed = onButton1,
            size = btnSize,
            colorTop = blueTop,
            colorBottom = blueBottom,
            borderHighlight = blueHighlight,
            textColor = Color.White,
            testTag = "btn_sega_1",
            modifier = Modifier.offset(x = 4.dp, y = 30.dp)
        )

        // Button 2 (Top-Right)
        SegaActionButton(
            label = "2",
            onPressed = onButton2,
            size = btnSize,
            colorTop = blueTop,
            colorBottom = blueBottom,
            borderHighlight = blueHighlight,
            textColor = Color.White,
            testTag = "btn_sega_2",
            modifier = Modifier.offset(x = 64.dp, y = 0.dp)
        )
    }
}

// -------------------------------------------------------------
// SEGA ACTION BUTTON
// -------------------------------------------------------------
@Composable
fun SegaActionButton(
    label: String,
    onPressed: (pressed: Boolean) -> Unit,
    colorTop: Color = Color(0xFF3B4048),
    colorBottom: Color = Color(0xFF1E2126),
    borderHighlight: Color = Color(0xFF64748B),
    textColor: Color = Color.White,
    size: androidx.compose.ui.unit.Dp = 44.dp,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    val resolvedId = testTag.ifEmpty { "btn_sega_${label.lowercase()}" }

    Box(
        modifier = modifier
            .draggableControlItem(resolvedId, CircleShape, borderHighlight)
            .size(size)
            .shadow(if (isDown) 2.dp else 5.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        if (isDown) colorBottom else colorTop,
                        colorBottom
                    )
                ),
                CircleShape
            )
            .border(2.dp, if (isDown) Color(0xFF94A3B8) else borderHighlight, CircleShape)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        // Specular highlight crescent at top
        Box(
            modifier = Modifier
                .size(size * 0.72f)
                .background(Color(0x22FFFFFF), CircleShape)
        )

        Text(
            text = label,
            color = textColor,
            fontSize = if (size < 40.dp) 14.sp else 17.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif
        )
    }
}

// -------------------------------------------------------------
// SNK NEO GEO / NEO GEO CD 4-BUTTON ACTION CLUSTER (A, B, C, D)
// -------------------------------------------------------------
@Composable
fun NeoGeoActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonC: (pressed: Boolean) -> Unit,
    onButtonD: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 46.dp else 50.dp
    val showHousing = !isLandscape && shouldShowClusterHousing("btn_neogeo_a", "btn_neogeo_b", "btn_neogeo_c", "btn_neogeo_d")
    Box(
        modifier = modifier
            .width(if (isLandscape) 154.dp else 164.dp)
            .height(if (isLandscape) 120.dp else 128.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showHousing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1F222A), RoundedCornerShape(28.dp))
                    .border(1.5.dp, Color(0xFF333947), RoundedCornerShape(28.dp))
            )
        }

        // C (Green - Top Left)
        SegaActionButton(
            label = "C",
            onPressed = onButtonC,
            colorTop = Color(0xFF2E7D32),
            colorBottom = Color(0xFF1B5E20),
            borderHighlight = Color(0xFF66BB6A),
            textColor = Color.White,
            size = btnSize,
            testTag = "btn_neogeo_c",
            modifier = Modifier.offset(x = (-30).dp, y = (-26).dp)
        )

        // D (Blue - Top Right)
        SegaActionButton(
            label = "D",
            onPressed = onButtonD,
            colorTop = Color(0xFF1565C0),
            colorBottom = Color(0xFF0D47A1),
            borderHighlight = Color(0xFF42A5F5),
            textColor = Color.White,
            size = btnSize,
            testTag = "btn_neogeo_d",
            modifier = Modifier.offset(x = 32.dp, y = (-26).dp)
        )

        // A (Red - Bottom Left)
        SegaActionButton(
            label = "A",
            onPressed = onButtonA,
            colorTop = Color(0xFFD32F2F),
            colorBottom = Color(0xFF9A0007),
            borderHighlight = Color(0xFFEF5350),
            textColor = Color.White,
            size = btnSize,
            testTag = "btn_neogeo_a",
            modifier = Modifier.offset(x = (-32).dp, y = 26.dp)
        )

        // B (Yellow - Bottom Right)
        SegaActionButton(
            label = "B",
            onPressed = onButtonB,
            colorTop = Color(0xFFFBC02D),
            colorBottom = Color(0xFFC49000),
            borderHighlight = Color(0xFFFFEE58),
            textColor = Color(0xFF1A1C1E),
            size = btnSize,
            testTag = "btn_neogeo_b",
            modifier = Modifier.offset(x = 30.dp, y = 26.dp)
        )
    }
}

@Composable
fun NesActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonTurboA: (pressed: Boolean) -> Unit = {},
    onButtonTurboB: (pressed: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val showHousing = shouldShowClusterHousing("btn_nes_a", "btn_nes_b")
    Box(
        modifier = modifier
            .width(138.dp)
            .height(98.dp)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF282C37), RoundedCornerShape(36.dp))
                        .border(1.5.dp, Color(0xFF1E222A), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // B Button (Bottom-Left - Classic NES Red)
        ActionButton(
            label = "B",
            colorTop = Color(0xFFD32F2F),
            colorBottom = Color(0xFF9A0007),
            textColor = Color.White,
            onPressed = onButtonB,
            elementId = "btn_nes_b",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .testTag("btn_nes_b")
        )

        // A Button (Top-Right - Classic NES Red)
        ActionButton(
            label = "A",
            colorTop = Color(0xFFD32F2F),
            colorBottom = Color(0xFF9A0007),
            textColor = Color.White,
            onPressed = onButtonA,
            elementId = "btn_nes_a",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("btn_nes_a")
        )
    }
}

@Composable
fun GbaActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val boxWidth = if (isLandscape) 128.dp else 134.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val showHousing = shouldShowClusterHousing("btn_gba_a", "btn_gba_b")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF282C37), RoundedCornerShape(34.dp))
                        .border(1.5.dp, Color(0xFF1E222A), RoundedCornerShape(34.dp))
                } else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // B Button (Bottom-Left - Purple/Indigo GBA style)
        SegaActionButton(
            label = "B",
            size = btnSize,
            colorTop = Color(0xFF512DA8),
            colorBottom = Color(0xFF311B92),
            textColor = Color.White,
            onPressed = onButtonB,
            testTag = "btn_gba_b",
            modifier = Modifier.offset(x = 4.dp, y = if (isLandscape) 24.dp else 26.dp)
        )

        // A Button (Top-Right - Purple/Indigo GBA style)
        SegaActionButton(
            label = "A",
            size = btnSize,
            colorTop = Color(0xFF673AB7),
            colorBottom = Color(0xFF4527A0),
            textColor = Color.White,
            onPressed = onButtonA,
            testTag = "btn_gba_a",
            modifier = Modifier.offset(x = if (isLandscape) 64.dp else 68.dp, y = 0.dp)
        )
    }
}

// -------------------------------------------------------------
// PC ENGINE / SUPERGRAFX 2-BUTTON CONTROLLER (No Turbo)
// -------------------------------------------------------------
@Composable
fun PceActionButtons(
    onButtonII: (pressed: Boolean) -> Unit,
    onButtonI: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val boxWidth = if (isLandscape) 128.dp else 134.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp

    val pceOrangeTop = Color(0xFFFF5722)
    val pceOrangeBottom = Color(0xFFD84315)
    val pceHighlight = Color(0xFFFF8A65)
    val showHousing = shouldShowClusterHousing("btn_pce_ii", "btn_pce_i")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF232730), RoundedCornerShape(36.dp))
                        .border(1.5.dp, Color(0xFF181B22), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // Button II (Bottom-Left)
        SegaActionButton(
            label = "II",
            onPressed = onButtonII,
            size = btnSize,
            colorTop = pceOrangeTop,
            colorBottom = pceOrangeBottom,
            borderHighlight = pceHighlight,
            textColor = Color.White,
            testTag = "btn_pce_ii",
            modifier = Modifier.offset(x = 4.dp, y = if (isLandscape) 26.dp else 30.dp)
        )

        // Button I (Top-Right)
        SegaActionButton(
            label = "I",
            onPressed = onButtonI,
            size = btnSize,
            colorTop = pceOrangeTop,
            colorBottom = pceOrangeBottom,
            borderHighlight = pceHighlight,
            textColor = Color.White,
            testTag = "btn_pce_i",
            modifier = Modifier.offset(x = if (isLandscape) 66.dp else 70.dp, y = 0.dp)
        )
    }
}

// -------------------------------------------------------------
// SNK NEO GEO POCKET COLOR 2-BUTTON CONTROLLER (No Turbo)
// -------------------------------------------------------------
@Composable
fun NgpcActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val boxWidth = if (isLandscape) 128.dp else 134.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp

    val snkBlueTop = Color(0xFF1976D2)
    val snkBlueBottom = Color(0xFF0D47A1)
    val snkHighlight = Color(0xFF42A5F5)
    val showHousing = shouldShowClusterHousing("btn_ngpc_a", "btn_ngpc_b")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF222B38), RoundedCornerShape(36.dp))
                        .border(1.5.dp, Color(0xFF181F28), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // Button A (Bottom-Left)
        SegaActionButton(
            label = "A",
            onPressed = onButtonA,
            size = btnSize,
            colorTop = snkBlueTop,
            colorBottom = snkBlueBottom,
            borderHighlight = snkHighlight,
            textColor = Color.White,
            testTag = "btn_ngpc_a",
            modifier = Modifier.offset(x = 4.dp, y = if (isLandscape) 26.dp else 30.dp)
        )

        // Button B (Top-Right)
        SegaActionButton(
            label = "B",
            onPressed = onButtonB,
            size = btnSize,
            colorTop = snkBlueTop,
            colorBottom = snkBlueBottom,
            borderHighlight = snkHighlight,
            textColor = Color.White,
            testTag = "btn_ngpc_b",
            modifier = Modifier.offset(x = if (isLandscape) 66.dp else 70.dp, y = 0.dp)
        )
    }
}

// -------------------------------------------------------------
// BANDAI WONDERSWAN / WONDERSWAN COLOR CONTROLLER (No Turbo)
// -------------------------------------------------------------
@Composable
fun WonderSwanActionButtons(
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonA: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val boxWidth = if (isLandscape) 128.dp else 134.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp

    val wsSlateTop = Color(0xFF546E7A)
    val wsSlateBottom = Color(0xFF37474F)
    val wsHighlight = Color(0xFF78909C)
    val showHousing = shouldShowClusterHousing("btn_ws_b", "btn_ws_a")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF262C36), RoundedCornerShape(36.dp))
                        .border(1.5.dp, Color(0xFF1C2028), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        // Button B (Bottom-Left)
        SegaActionButton(
            label = "B",
            onPressed = onButtonB,
            size = btnSize,
            colorTop = wsSlateTop,
            colorBottom = wsSlateBottom,
            borderHighlight = wsHighlight,
            textColor = Color.White,
            testTag = "btn_ws_b",
            modifier = Modifier.offset(x = 4.dp, y = if (isLandscape) 26.dp else 30.dp)
        )

        // Button A (Top-Right)
        SegaActionButton(
            label = "A",
            onPressed = onButtonA,
            size = btnSize,
            colorTop = wsSlateTop,
            colorBottom = wsSlateBottom,
            borderHighlight = wsHighlight,
            textColor = Color.White,
            testTag = "btn_ws_a",
            modifier = Modifier.offset(x = if (isLandscape) 66.dp else 70.dp, y = 0.dp)
        )
    }
}

// -------------------------------------------------------------
// ATARI ACTION BUTTON COMPOSABLES
// -------------------------------------------------------------
@Composable
fun Atari2600ActionButtons(
    onButtonFire: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 64.dp else 72.dp
    val boxWidth = if (isLandscape) 110.dp else 120.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp
    val showHousing = shouldShowClusterHousing("btn_atari_fire")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF1A1A1A), RoundedCornerShape(24.dp))
                        .border(2.dp, Color(0xFFE65100), RoundedCornerShape(24.dp))
                } else Modifier
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        SegaActionButton(
            label = "FIRE",
            onPressed = onButtonFire,
            size = btnSize,
            colorTop = Color(0xFFFF1744),
            colorBottom = Color(0xFFB71C1C),
            borderHighlight = Color(0xFFFF5252),
            textColor = Color.White,
            testTag = "btn_atari_fire",
            modifier = Modifier
        )
    }
}

@Composable
fun Atari5200ActionButtons(
    onButtonFire1: (pressed: Boolean) -> Unit,
    onButtonFire2: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val boxWidth = if (isLandscape) 128.dp else 134.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp
    val showHousing = shouldShowClusterHousing("btn_atari5200_f1", "btn_atari5200_f2")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF212121), RoundedCornerShape(36.dp))
                        .border(2.dp, Color(0xFFFFB300), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(6.dp)
    ) {
        SegaActionButton(
            label = "F1",
            onPressed = onButtonFire1,
            size = btnSize,
            colorTop = Color(0xFFFF6D00),
            colorBottom = Color(0xFFD84315),
            borderHighlight = Color(0xFFFFAB40),
            textColor = Color.White,
            testTag = "btn_atari5200_f1",
            modifier = Modifier.offset(x = 4.dp, y = if (isLandscape) 26.dp else 30.dp)
        )

        SegaActionButton(
            label = "F2",
            onPressed = onButtonFire2,
            size = btnSize,
            colorTop = Color(0xFFFF6D00),
            colorBottom = Color(0xFFD84315),
            borderHighlight = Color(0xFFFFAB40),
            textColor = Color.White,
            testTag = "btn_atari5200_f2",
            modifier = Modifier.offset(x = if (isLandscape) 66.dp else 70.dp, y = 0.dp)
        )
    }
}

@Composable
fun Atari7800ActionButtons(
    onButton1: (pressed: Boolean) -> Unit,
    onButton2: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 48.dp else 52.dp
    val boxWidth = if (isLandscape) 128.dp else 134.dp
    val boxHeight = if (isLandscape) 84.dp else 90.dp
    val showHousing = shouldShowClusterHousing("btn_atari7800_1", "btn_atari7800_2")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF1E1E1E), RoundedCornerShape(36.dp))
                        .border(2.dp, Color(0xFFD32F2F), RoundedCornerShape(36.dp))
                } else Modifier
            )
            .padding(6.dp)
    ) {
        SegaActionButton(
            label = "I",
            onPressed = onButton1,
            size = btnSize,
            colorTop = Color(0xFFD32F2F),
            colorBottom = Color(0xFF8B0000),
            borderHighlight = Color(0xFFFF5252),
            textColor = Color.White,
            testTag = "btn_atari7800_1",
            modifier = Modifier.offset(x = 4.dp, y = if (isLandscape) 26.dp else 30.dp)
        )

        SegaActionButton(
            label = "II",
            onPressed = onButton2,
            size = btnSize,
            colorTop = Color(0xFFD32F2F),
            colorBottom = Color(0xFF8B0000),
            borderHighlight = Color(0xFFFF5252),
            textColor = Color.White,
            testTag = "btn_atari7800_2",
            modifier = Modifier.offset(x = if (isLandscape) 66.dp else 70.dp, y = 0.dp)
        )
    }
}

@Composable
fun AtariLynxActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonOpt1: (pressed: Boolean) -> Unit,
    onButtonOpt2: (pressed: Boolean) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val btnSize = if (isLandscape) 44.dp else 48.dp
    val optBtnSize = if (isLandscape) 26.dp else 28.dp
    val boxWidth = if (isLandscape) 154.dp else 164.dp
    val boxHeight = if (isLandscape) 96.dp else 102.dp
    val showHousing = shouldShowClusterHousing("btn_lynx_opt1", "btn_lynx_opt2", "btn_lynx_b", "btn_lynx_a")

    Box(
        modifier = modifier
            .width(boxWidth)
            .height(boxHeight)
            .then(
                if (showHousing) {
                    Modifier
                        .background(Color(0xFF2E2E2E), RoundedCornerShape(28.dp))
                        .border(2.dp, Color(0xFF757575), RoundedCornerShape(28.dp))
                } else Modifier
            )
            .padding(6.dp)
    ) {
        SegaActionButton(
            label = "O1",
            onPressed = onButtonOpt1,
            size = optBtnSize,
            colorTop = Color(0xFF9E9E9E),
            colorBottom = Color(0xFF424242),
            borderHighlight = Color(0xFFE0E0E0),
            textColor = Color.Black,
            testTag = "btn_lynx_opt1",
            modifier = Modifier.align(Alignment.TopStart).offset(x = 4.dp, y = 4.dp)
        )

        SegaActionButton(
            label = "O2",
            onPressed = onButtonOpt2,
            size = optBtnSize,
            colorTop = Color(0xFF9E9E9E),
            colorBottom = Color(0xFF424242),
            borderHighlight = Color(0xFFE0E0E0),
            textColor = Color.Black,
            testTag = "btn_lynx_opt2",
            modifier = Modifier.align(Alignment.BottomStart).offset(x = 4.dp, y = (-4).dp)
        )

        SegaActionButton(
            label = "B",
            onPressed = onButtonB,
            size = btnSize,
            colorTop = Color(0xFF5E5E5E),
            colorBottom = Color(0xFF212121),
            borderHighlight = Color(0xFF9E9E9E),
            textColor = Color.White,
            testTag = "btn_lynx_b",
            modifier = Modifier.align(Alignment.BottomCenter).offset(x = 10.dp, y = (-2).dp)
        )

        SegaActionButton(
            label = "A",
            onPressed = onButtonA,
            size = btnSize,
            colorTop = Color(0xFF7E7E7E),
            colorBottom = Color(0xFF2E2E2E),
            borderHighlight = Color(0xFFBDBDBD),
            textColor = Color.White,
            testTag = "btn_lynx_a",
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = 2.dp)
        )
    }
}

@Composable
fun VirtualJoystick(
    onDirectionChange: (Int) -> Unit,
    onAnalogChange: ((Float, Float) -> Unit)? = null,
    hapticIntensity: Float = 0.01f,
    glowColor: Color = Color(0xFF00E5FF),
    modifier: Modifier = Modifier
) {
    val dpadSize = 136.dp
    val radiusPx = with(LocalDensity.current) { (dpadSize / 2).toPx() }
    val maxOffsetPx = radiusPx * 0.72f

    var joystickOffset by remember { mutableStateOf(Offset.Zero) }
    var currentMask by remember { mutableIntStateOf(0) }
    val currentOnDirectionChange by rememberUpdatedState(onDirectionChange)
    val currentOnAnalogChange by rememberUpdatedState(onAnalogChange)

    fun updateDirectionFromOffset(offset: Offset) {
        val dx = offset.x
        val dy = offset.y
        val dist = kotlin.math.sqrt(dx * dx + dy * dy)

        if (dist < 12f) {
            if (currentMask != 0) {
                currentMask = 0
            }
            currentOnDirectionChange(0)
            currentOnAnalogChange?.invoke(0f, 0f)
            return
        }

        val normX = (dx / maxOffsetPx).coerceIn(-1f, 1f)
        val normY = (dy / maxOffsetPx).coerceIn(-1f, 1f)
        currentOnAnalogChange?.invoke(normX, normY)

        val angle = atan2(dy.toDouble(), dx.toDouble()) * (180.0 / Math.PI)
        var mask = 0
        if (angle >= -112.5 && angle <= -67.5) {
            mask = NativeLibretro.BTN_UP
        } else if (angle >= -67.5 && angle <= -22.5) {
            mask = NativeLibretro.BTN_UP or NativeLibretro.BTN_RIGHT
        } else if (angle >= -22.5 && angle <= 22.5) {
            mask = NativeLibretro.BTN_RIGHT
        } else if (angle >= 22.5 && angle <= 67.5) {
            mask = NativeLibretro.BTN_DOWN or NativeLibretro.BTN_RIGHT
        } else if (angle >= 67.5 && angle <= 112.5) {
            mask = NativeLibretro.BTN_DOWN
        } else if (angle >= 112.5 && angle <= 157.5) {
            mask = NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT
        } else if (angle >= 157.5 || angle <= -157.5) {
            mask = NativeLibretro.BTN_LEFT
        } else if (angle >= -157.5 && angle <= -112.5) {
            mask = NativeLibretro.BTN_UP or NativeLibretro.BTN_LEFT
        }

        if (mask != currentMask) {
            currentMask = mask
        }
        currentOnDirectionChange(mask)
    }

    val dist = kotlin.math.sqrt(joystickOffset.x * joystickOffset.x + joystickOffset.y * joystickOffset.y)
    val tiltRatio = (dist / maxOffsetPx).coerceIn(0f, 1f)
    val isUp = (currentMask and NativeLibretro.BTN_UP) != 0
    val isDown = (currentMask and NativeLibretro.BTN_DOWN) != 0
    val isLeft = (currentMask and NativeLibretro.BTN_LEFT) != 0
    val isRight = (currentMask and NativeLibretro.BTN_RIGHT) != 0

    val editCtx = LocalControlEditContext.current

    Box(
        modifier = modifier
            .draggableControlItem("left_dpad_stick", CircleShape, glowColor)
            .size(dpadSize)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            fun applyPoint(pt: Offset) {
                                val relative = pt - Offset(radiusPx, radiusPx)
                                val d = kotlin.math.sqrt(relative.x * relative.x + relative.y * relative.y)
                                joystickOffset = if (d <= maxOffsetPx) {
                                    relative
                                } else {
                                    Offset(relative.x / d * maxOffsetPx, relative.y / d * maxOffsetPx)
                                }
                                updateDirectionFromOffset(joystickOffset)
                            }

                            applyPoint(down.position)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                change.consume()
                                applyPoint(change.position)
                            }

                            joystickOffset = Offset.Zero
                            currentMask = 0
                            currentOnDirectionChange(0)
                            currentOnAnalogChange?.invoke(0f, 0f)
                        }
                    }
                } else Modifier
            )
            .background(Color(0xFF1B1E26), CircleShape)
            .border(
                1.5.dp,
                if (tiltRatio > 0.1f) glowColor.copy(alpha = 0.5f + 0.5f * tiltRatio) else Color(0xFF282E3A),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Dynamic Directional Glow Canvas
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val centerPt = Offset(size.width / 2f, size.height / 2f)

            // Draw radial illuminated beam towards active drag offset
            if (tiltRatio > 0.05f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.45f * tiltRatio),
                            glowColor.copy(alpha = 0.15f * tiltRatio),
                            Color.Transparent
                        ),
                        center = centerPt + joystickOffset,
                        radius = size.width * 0.45f
                    ),
                    radius = size.width / 2f
                )
            }

            // Draw Directional Notch LEDs (N, S, E, W)
            val indicatorRadius = size.width * 0.40f
            val dotRadius = 4.5.dp.toPx()

            val topPos = Offset(centerPt.x, centerPt.y - indicatorRadius)
            val bottomPos = Offset(centerPt.x, centerPt.y + indicatorRadius)
            val leftPos = Offset(centerPt.x - indicatorRadius, centerPt.y)
            val rightPos = Offset(centerPt.x + indicatorRadius, centerPt.y)

            // Top LED
            drawCircle(
                color = if (isUp) glowColor else Color(0x4088C0D0),
                radius = if (isUp) dotRadius * 1.4f else dotRadius,
                center = topPos
            )
            if (isUp) {
                drawCircle(
                    color = Color.White,
                    radius = dotRadius * 0.6f,
                    center = topPos
                )
            }

            // Bottom LED
            drawCircle(
                color = if (isDown) glowColor else Color(0x4088C0D0),
                radius = if (isDown) dotRadius * 1.4f else dotRadius,
                center = bottomPos
            )
            if (isDown) {
                drawCircle(
                    color = Color.White,
                    radius = dotRadius * 0.6f,
                    center = bottomPos
                )
            }

            // Left LED
            drawCircle(
                color = if (isLeft) glowColor else Color(0x4088C0D0),
                radius = if (isLeft) dotRadius * 1.4f else dotRadius,
                center = leftPos
            )
            if (isLeft) {
                drawCircle(
                    color = Color.White,
                    radius = dotRadius * 0.6f,
                    center = leftPos
                )
            }

            // Right LED
            drawCircle(
                color = if (isRight) glowColor else Color(0x4088C0D0),
                radius = if (isRight) dotRadius * 1.4f else dotRadius,
                center = rightPos
            )
            if (isRight) {
                drawCircle(
                    color = Color.White,
                    radius = dotRadius * 0.6f,
                    center = rightPos
                )
            }
        }

        // Inner guidelines/ring
        Box(
            modifier = Modifier
                .size(dpadSize * 0.58f)
                .border(
                    0.8.dp,
                    if (tiltRatio > 0.1f) glowColor.copy(alpha = 0.3f + 0.4f * tiltRatio) else Color(0x2088C0D0),
                    CircleShape
                )
        )

        // The movable joystick thumb knob (Illuminated metallic cap with dynamic glow)
        Box(
            modifier = Modifier
                .offset(
                    x = with(LocalDensity.current) { joystickOffset.x.toDp() },
                    y = with(LocalDensity.current) { joystickOffset.y.toDp() }
                )
                .size(54.dp)
                .background(
                    Brush.radialGradient(
                        colors = if (tiltRatio > 0.1f) {
                            listOf(
                                Color.White.copy(alpha = 0.9f),
                                glowColor.copy(alpha = 0.9f),
                                Color(0xFF434C5E),
                                Color(0xFF2E3440)
                            )
                        } else {
                            listOf(
                                Color(0xFF99B2C6),
                                Color(0xFF5E81AC),
                                Color(0xFF3B4252)
                            )
                        }
                    ),
                    CircleShape
                )
                .border(
                    1.5.dp,
                    if (tiltRatio > 0.1f) glowColor else Color(0xFF4C566A),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // Thumb cap center jewel / indent ring
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        if (tiltRatio > 0.1f) glowColor.copy(alpha = 0.8f) else Color(0xFF2E3440),
                        CircleShape
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
            )
        }
    }
}

// -------------------------------------------------------------
// NINTENDO GAMECUBE CONTROLLER (Authentic Indigo/Emerald/C-Stick Layout)
// -------------------------------------------------------------
@Composable
fun GameCubeShoulderButtons(
    onButtonL: (pressed: Boolean) -> Unit,
    onButtonLSoft: (pressed: Boolean) -> Unit,
    onButtonZ: (pressed: Boolean) -> Unit,
    onButtonRSoft: (pressed: Boolean) -> Unit,
    onButtonR: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Analog Trigger L + Soft Press L½
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShoulderButton(
                label = "L",
                onPressed = onButtonL,
                testTag = "btn_gc_l",
                modifier = Modifier.width(68.dp)
            )
            GcSoftTriggerButton(
                label = "L½",
                onPressed = onButtonLSoft,
                testTag = "btn_gc_l_soft"
            )
        }

        // Iconic Purple Z Bumper
        GcPurpleZButton(
            onPressed = onButtonZ,
            testTag = "btn_gc_z"
        )

        // Right Soft Press R½ + Analog Trigger R
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GcSoftTriggerButton(
                label = "R½",
                onPressed = onButtonRSoft,
                testTag = "btn_gc_r_soft"
            )
            ShoulderButton(
                label = "R",
                onPressed = onButtonR,
                testTag = "btn_gc_r",
                modifier = Modifier.width(68.dp)
            )
        }
    }
}

@Composable
private fun GcSoftTriggerButton(
    label: String,
    onPressed: (pressed: Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    Box(
        modifier = modifier
            .draggableControlItem(testTag, RoundedCornerShape(8.dp))
            .width(38.dp)
            .height(24.dp)
            .shadow(if (isDown) 1.dp else 2.dp, RoundedCornerShape(8.dp))
            .background(
                if (isDown) Color(0xFF4C566A) else Color(0xFF94A3B8),
                RoundedCornerShape(8.dp)
            )
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isDown) Color.White else Color(0xFF1E293B),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun GcPurpleZButton(
    onPressed: (pressed: Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    val zShape = RoundedCornerShape(topStart = 6.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    Box(
        modifier = modifier
            .draggableControlItem(testTag, zShape, Color(0xFFB39DDB))
            .width(74.dp)
            .height(26.dp)
            .shadow(if (isDown) 1.dp else 4.dp, zShape)
            .background(
                Brush.verticalGradient(
                    if (isDown) listOf(Color(0xFF4A148C), Color(0xFF311B92))
                    else listOf(Color(0xFF7E57C2), Color(0xFF512DA8))
                ),
                zShape
            )
            .border(
                1.5.dp,
                Color(0xFFB39DDB),
                zShape
            )
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Z",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif
        )
    }
}

@Composable
fun GameCubeActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButtonX: (pressed: Boolean) -> Unit,
    onButtonY: (pressed: Boolean) -> Unit,
    onCStickChange: (x: Float, y: Float) -> Unit,
    isLandscape: Boolean = false,
    showGcCStick: Boolean = true,
    cStickOffsetX: Float = 0f,
    cStickOffsetY: Float = 0f,
    isEditingControls: Boolean = false,
    onUpdateCStickOffset: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val editCtx = LocalControlEditContext.current
    val clusterWidth = if (isLandscape) 172.dp else 164.dp
    val clusterHeight = if (isLandscape) 128.dp else 160.dp

    var isADown by remember { mutableStateOf(false) }
    var isBDown by remember { mutableStateOf(false) }
    var isXDown by remember { mutableStateOf(false) }
    var isYDown by remember { mutableStateOf(false) }
    val showHousing = shouldShowClusterHousing("btn_gc_y", "btn_gc_x", "btn_gc_a", "btn_gc_b")

    Box(
        modifier = modifier
            .width(clusterWidth)
            .height(clusterHeight)
    ) {
        // Subtle Indigo GameCube right-pod housing ring
        if (showHousing) {
            Box(
                modifier = Modifier
                    .size(if (isLandscape) 114.dp else 122.dp)
                    .align(Alignment.TopEnd)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFF4527A0).copy(alpha = 0.28f),
                                Color(0xFF2E3440).copy(alpha = 0.65f)
                            )
                        ),
                        CircleShape
                    )
                    .border(1.5.dp, Color(0xFF7E57C2).copy(alpha = 0.5f), CircleShape)
            )
        }

        // Y Button (Top Kidney Bean - Grey) -> BTN_Y
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-32).dp, y = 6.dp)
                .draggableControlItem("btn_gc_y", RoundedCornerShape(14.dp))
                .width(if (isLandscape) 50.dp else 54.dp)
                .height(if (isLandscape) 24.dp else 26.dp)
                .rotate(-12f)
                .shadow(if (isYDown) 1.dp else 4.dp, RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        if (isYDown) listOf(Color(0xFF64748B), Color(0xFF475569))
                        else listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8))
                    ),
                    RoundedCornerShape(14.dp)
                )
                .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(14.dp))
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isYDown = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onButtonY(true)
                                    tryAwaitRelease()
                                    isYDown = false
                                    onButtonY(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag("btn_gc_y"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Y",
                color = Color(0xFF1E293B),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
        }

        // X Button (Right Vertical Kidney Bean - Grey) -> BTN_X
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-4).dp, y = if (isLandscape) 34.dp else 38.dp)
                .draggableControlItem("btn_gc_x", RoundedCornerShape(14.dp))
                .width(if (isLandscape) 24.dp else 26.dp)
                .height(if (isLandscape) 50.dp else 54.dp)
                .rotate(14f)
                .shadow(if (isXDown) 1.dp else 4.dp, RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        if (isXDown) listOf(Color(0xFF64748B), Color(0xFF475569))
                        else listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8))
                    ),
                    RoundedCornerShape(14.dp)
                )
                .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(14.dp))
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isXDown = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onButtonX(true)
                                    tryAwaitRelease()
                                    isXDown = false
                                    onButtonX(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag("btn_gc_x"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "X",
                color = Color(0xFF1E293B),
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Large Central A Button (Iconic Emerald/Teal Green Circle) -> BTN_A
        val aSize = if (isLandscape) 56.dp else 60.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-32).dp, y = if (isLandscape) 34.dp else 38.dp)
                .draggableControlItem("btn_gc_a", CircleShape, Color(0xFF26A69A))
                .size(aSize)
                .shadow(if (isADown) 2.dp else 6.dp, CircleShape)
                .background(
                    Brush.radialGradient(
                        if (isADown) listOf(Color(0xFF00897B), Color(0xFF004D40))
                        else listOf(Color(0xFF26A69A), Color(0xFF00897B), Color(0xFF00695C))
                    ),
                    CircleShape
                )
                .border(2.dp, Color(0xFF80CBC4), CircleShape)
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isADown = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onButtonA(true)
                                    tryAwaitRelease()
                                    isADown = false
                                    onButtonA(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag("btn_gc_a"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(aSize * 0.76f)
                    .background(Color(0x22FFFFFF), CircleShape)
            )
            Text(
                text = "A",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Red B Button (Bottom-Left of A) -> BTN_B
        val bSize = if (isLandscape) 38.dp else 40.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-80).dp, y = if (isLandscape) 48.dp else 46.dp)
                .draggableControlItem("btn_gc_b", CircleShape, Color(0xFFEF5350))
                .size(bSize)
                .shadow(if (isBDown) 1.dp else 5.dp, CircleShape)
                .background(
                    Brush.radialGradient(
                        if (isBDown) listOf(Color(0xFFB71C1C), Color(0xFF7F0000))
                        else listOf(Color(0xFFEF5350), Color(0xFFD32F2F), Color(0xFFB71C1C))
                    ),
                    CircleShape
                )
                .border(1.5.dp, Color(0xFFFFCDD2), CircleShape)
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isBDown = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onButtonB(true)
                                    tryAwaitRelease()
                                    isBDown = false
                                    onButtonB(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag("btn_gc_b"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "B",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Yellow C-Stick (dispatches Right Analog index=1)
        if (showGcCStick) {
            val cStickSize = 64.dp
            val cBaseX = if (isLandscape) 4.dp else (-78).dp
            val cBaseY = if (isLandscape) 4.dp else 94.dp
            Box(
                modifier = Modifier
                    .align(if (isLandscape) Alignment.BottomStart else Alignment.TopEnd)
                    .offset(x = cBaseX, y = cBaseY)
                    .draggableControlItem("gc_c_stick", CircleShape, Color(0xFFFBC02D))
            ) {
                GameCubeYellowCStick(
                    onCStickChange = onCStickChange,
                    size = cStickSize
                )
            }
        }
    }
}

@Composable
fun GameCubeYellowCStick(
    onCStickChange: (x: Float, y: Float) -> Unit,
    size: androidx.compose.ui.unit.Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    val editCtx = LocalControlEditContext.current
    var stickOffset by remember { mutableStateOf(Offset.Zero) }
    val knobSize = size * 0.56f
    val currentOnCStickChange by rememberUpdatedState(onCStickChange)

    Box(
        modifier = modifier
            .size(size)
            .shadow(4.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF374151), Color(0xFF1F2937))
                ),
                CircleShape
            )
            .border(1.5.dp, Color(0xFFFBC02D).copy(alpha = 0.75f), CircleShape)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val center = Offset(this.size.width / 2f, this.size.height / 2f)
                            val maxRadius = (this.size.width / 2f) * 0.72f

                            fun updateFromPoint(pt: Offset) {
                                val raw = pt - center
                                val dist = kotlin.math.sqrt(raw.x * raw.x + raw.y * raw.y)
                                val clamped = if (dist > maxRadius && dist > 0f) {
                                    Offset(raw.x / dist * maxRadius, raw.y / dist * maxRadius)
                                } else {
                                    raw
                                }
                                stickOffset = clamped
                                val nx = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                                val ny = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                                currentOnCStickChange(nx, ny)
                            }

                            updateFromPoint(down.position)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                change.consume()
                                updateFromPoint(change.position)
                            }

                            stickOffset = Offset.Zero
                            currentOnCStickChange(0f, 0f)
                        }
                    }
                } else Modifier
            )
            .testTag("gc_c_stick"),
        contentAlignment = Alignment.Center
    ) {
        // Octagonal gate subtle ring
        Box(
            modifier = Modifier
                .size(size * 0.78f)
                .border(1.dp, Color(0x55FBC02D), CircleShape)
        )

        // Yellow C-Stick Cap
        Box(
            modifier = Modifier
                .offset(
                    x = with(LocalDensity.current) { stickOffset.x.toDp() },
                    y = with(LocalDensity.current) { stickOffset.y.toDp() }
                )
                .size(knobSize)
                .shadow(3.dp, CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFEE58), Color(0xFFFBC02D), Color(0xFFF57F17))
                    ),
                    CircleShape
                )
                .border(1.5.dp, Color(0xFFFFF59D), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "C",
                color = Color(0xFF3E2723),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun GameCubeCenterControls(
    showMiniDpad: Boolean,
    onDirectionChange: (Int) -> Unit,
    onButtonStart: (pressed: Boolean) -> Unit,
    onButtonCoin: ((pressed: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var startDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showMiniDpad) {
            MiniCompactDpad(
                onDirectionChange = onDirectionChange,
                modifier = Modifier.padding(end = if (onButtonCoin != null) 14.dp else 24.dp)
            )
        }

        if (onButtonCoin != null) {
            PillButton(
                label = "COIN",
                onPressedChange = onButtonCoin,
                testTag = "btn_triforce_coin"
            )
            Spacer(modifier = Modifier.width(16.dp))
        }

        // Authentic GameCube Grey Central START / PAUSE Button
        Column(
            modifier = Modifier.draggableControlItem("btn_gc_start", RoundedCornerShape(10.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(if (startDown) 1.dp else 4.dp, CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (startDown) listOf(Color(0xFF64748B), Color(0xFF334155))
                            else listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF64748B))
                        ),
                        CircleShape
                    )
                    .border(1.5.dp, Color(0xFF334155), CircleShape)
                    .then(
                        if (!editCtx.isEditing) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        startDown = true
                                        onButtonStart(true)
                                        tryAwaitRelease()
                                        startDown = false
                                        onButtonStart(false)
                                    }
                                )
                            }
                        } else Modifier
                    )
                    .testTag("btn_gc_start"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(Color(0x33FFFFFF), CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (onButtonCoin != null) "START" else "START / PAUSE",
                color = Color(0xFFD8DEE9),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun MiniCompactDpad(
    onDirectionChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMask by remember { mutableIntStateOf(0) }
    val currentOnDirectionChange by rememberUpdatedState(onDirectionChange)
    val view = LocalView.current
    val editCtx = LocalControlEditContext.current
    val size = 68.dp

    val isUp = (activeMask and NativeLibretro.BTN_UP) != 0
    val isDown = (activeMask and NativeLibretro.BTN_DOWN) != 0
    val isLeft = (activeMask and NativeLibretro.BTN_LEFT) != 0
    val isRight = (activeMask and NativeLibretro.BTN_RIGHT) != 0

    Box(
        modifier = modifier
            .draggableControlItem("mini_compact_dpad", CircleShape)
            .size(size)
            .background(Color(0xFF2E3440).copy(alpha = 0.90f), CircleShape)
            .border(
                1.2.dp,
                if (activeMask != 0) Color(0xFF88C0D0) else Color(0xFF4C566A),
                CircleShape
            )
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val w = this.size.width.toFloat()
                            val h = this.size.height.toFloat()
                            val cx = w / 2f
                            val cy = h / 2f
                            val minDeadzone = w * 0.10f

                            fun calcMask(pt: Offset): Int {
                                val dx = pt.x - cx
                                val dy = pt.y - cy
                                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                if (dist < minDeadzone) return 0
                                val angle = atan2(dy.toDouble(), dx.toDouble()) * (180.0 / Math.PI)
                                return when {
                                    angle >= -120.0 && angle <= -60.0 -> NativeLibretro.BTN_UP
                                    angle > -60.0 && angle < -30.0 -> NativeLibretro.BTN_UP or NativeLibretro.BTN_RIGHT
                                    angle >= -30.0 && angle <= 30.0 -> NativeLibretro.BTN_RIGHT
                                    angle > 30.0 && angle < 60.0 -> NativeLibretro.BTN_DOWN or NativeLibretro.BTN_RIGHT
                                    angle >= 60.0 && angle <= 120.0 -> NativeLibretro.BTN_DOWN
                                    angle > 120.0 && angle < 150.0 -> NativeLibretro.BTN_DOWN or NativeLibretro.BTN_LEFT
                                    angle >= 150.0 || angle <= -150.0 -> NativeLibretro.BTN_LEFT
                                    else -> NativeLibretro.BTN_UP or NativeLibretro.BTN_LEFT
                                }
                            }

                            val firstMask = calcMask(down.position)
                            activeMask = firstMask
                            if (firstMask != 0) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                            currentOnDirectionChange(firstMask)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                change.consume()
                                val newMask = calcMask(change.position)
                                if (newMask != activeMask) {
                                    activeMask = newMask
                                    currentOnDirectionChange(newMask)
                                }
                            }

                            activeMask = 0
                            currentOnDirectionChange(0)
                        }
                    }
                } else Modifier
            )
            .testTag("mini_compact_dpad"),
        contentAlignment = Alignment.Center
    ) {
        // Horizontal Cross Bar
        Box(
            modifier = Modifier
                .width(size * 0.78f)
                .height(size * 0.28f)
                .background(
                    if (isLeft || isRight) Color(0xFF88C0D0) else Color(0xFF94A3B8),
                    RoundedCornerShape(4.dp)
                )
        )
        // Vertical Cross Bar
        Box(
            modifier = Modifier
                .width(size * 0.28f)
                .height(size * 0.78f)
                .background(
                    if (isUp || isDown) Color(0xFF88C0D0) else Color(0xFF94A3B8),
                    RoundedCornerShape(4.dp)
                )
        )
        Text(
            text = "✚",
            color = Color(0xFF1E293B),
            fontSize = 14.sp,
            fontWeight = FontWeight.Black
        )
    }
}

// -------------------------------------------------------------
// NINTENDO WII CONTROLLER (Wiimote + Nunchuk & Sideways Mode)
// -------------------------------------------------------------
@Composable
fun WiiShoulderButtons(
    onButtonZ: (pressed: Boolean) -> Unit,
    onButtonC: (pressed: Boolean) -> Unit,
    onButtonSidewaysToggle: (pressed: Boolean) -> Unit,
    onButtonShake: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isSidewaysMode by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Nunchuk Z & C buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WiiGlossyShoulderPill(
                label = "Z",
                subLabel = "NUNCHUK",
                accentColor = Color(0xFF00ACC1),
                onPressed = onButtonZ,
                testTag = "btn_wii_z",
                width = 56.dp
            )
            WiiGlossyShoulderPill(
                label = "C",
                subLabel = "NUNCHUK",
                accentColor = Color(0xFF00ACC1),
                onPressed = onButtonC,
                testTag = "btn_wii_c",
                width = 48.dp
            )
        }

        // Center: Wiimote Orientation Toggle (Vertical+Nunchuk <-> Sideways Horizontal via Dolphin L3 hotkey)
        WiiGlossyShoulderPill(
            label = if (isSidewaysMode) "↔ HORIZ" else "↕ NUNCHUK",
            subLabel = "MODO",
            accentColor = if (isSidewaysMode) Color(0xFFFF8F00) else Color(0xFF0288D1),
            onPressed = { pressed ->
                if (pressed) isSidewaysMode = !isSidewaysMode
                onButtonSidewaysToggle(pressed)
            },
            testTag = "btn_wii_mode_toggle",
            width = 76.dp
        )

        // Right: Motion Shake + Rear Trigger B
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WiiGlossyShoulderPill(
                label = "AGITAR",
                subLabel = "SHAKE",
                accentColor = Color(0xFF7B1FA2),
                onPressed = onButtonShake,
                testTag = "btn_wii_shake",
                width = 58.dp
            )
            WiiGlossyShoulderPill(
                label = "B",
                subLabel = "GATILLO",
                accentColor = Color(0xFF0288D1),
                onPressed = onButtonB,
                testTag = "btn_wii_b_top",
                width = 50.dp
            )
        }
    }
}

@Composable
private fun WiiGlossyShoulderPill(
    label: String,
    subLabel: String,
    accentColor: Color,
    onPressed: (pressed: Boolean) -> Unit,
    testTag: String,
    width: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    Box(
        modifier = modifier
            .draggableControlItem(testTag, RoundedCornerShape(10.dp), accentColor)
            .width(width)
            .height(28.dp)
            .shadow(if (isDown) 1.dp else 3.dp, RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    if (isDown) listOf(accentColor, accentColor.copy(alpha = 0.8f))
                    else listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0))
                ),
                RoundedCornerShape(10.dp)
            )
            .border(1.5.dp, accentColor, RoundedCornerShape(10.dp))
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isDown = true
                                onPressed(true)
                                tryAwaitRelease()
                                isDown = false
                                onPressed(false)
                            }
                        )
                    }
                } else Modifier
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = if (isDown) Color.White else Color(0xFF0F172A),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = subLabel,
                color = if (isDown) Color(0xFFE0F2FE) else accentColor,
                fontSize = 6.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun WiiActionButtons(
    onButtonA: (pressed: Boolean) -> Unit,
    onButtonB: (pressed: Boolean) -> Unit,
    onButton1: (pressed: Boolean) -> Unit,
    onButton2: (pressed: Boolean) -> Unit,
    onIrPointerChange: (x: Float, y: Float) -> Unit,
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val editCtx = LocalControlEditContext.current
    val clusterWidth = if (isLandscape) 174.dp else 186.dp
    val clusterHeight = if (isLandscape) 128.dp else 138.dp

    var isADown by remember { mutableStateOf(false) }
    var isBDown by remember { mutableStateOf(false) }
    var is1Down by remember { mutableStateOf(false) }
    var is2Down by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .width(clusterWidth)
            .height(clusterHeight)
    ) {
        // Wiimote IR Pointer Mini-Stick (Bottom-Left of right cluster, sends Right Analog index=1)
        WiiIrPointerPad(
            onIrPointerChange = onIrPointerChange,
            size = if (isLandscape) 62.dp else 68.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 2.dp, y = 0.dp)
        )

        // Wiimote B Trigger Button (Top-Left of A)
        val bSize = if (isLandscape) 42.dp else 46.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 18.dp, y = 4.dp)
                .draggableControlItem("btn_wii_b", RoundedCornerShape(14.dp), Color(0xFF0288D1))
                .size(bSize)
                .shadow(if (isBDown) 1.dp else 5.dp, RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(
                        if (isBDown) listOf(Color(0xFF0277BD), Color(0xFF01579B))
                        else listOf(Color(0xFF4FC3F7), Color(0xFF0288D1), Color(0xFF01579B))
                    ),
                    RoundedCornerShape(14.dp)
                )
                .border(1.5.dp, Color(0xFFB3E5FC), RoundedCornerShape(14.dp))
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isBDown = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onButtonB(true)
                                    tryAwaitRelease()
                                    isBDown = false
                                    onButtonB(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag("btn_wii_b"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "B",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Iconic Glossy White Wiimote A Button (Large Central Circle)
        val aSize = if (isLandscape) 56.dp else 60.dp
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = 10.dp, y = 14.dp)
                .draggableControlItem("btn_wii_a", CircleShape, Color(0xFF00ACC1))
                .size(aSize)
                .shadow(if (isADown) 2.dp else 6.dp, CircleShape)
                .background(
                    Brush.radialGradient(
                        if (isADown) listOf(Color(0xFFB3E5FC), Color(0xFF81D4FA))
                        else listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1))
                    ),
                    CircleShape
                )
                .border(2.dp, Color(0xFF00ACC1), CircleShape)
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isADown = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onButtonA(true)
                                    tryAwaitRelease()
                                    isADown = false
                                    onButtonA(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag("btn_wii_a"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "A",
                color = Color(0xFF0288D1),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Wiimote 1 & 2 Buttons (Right vertical/ergonomic pair for both Nunchuk & Sideways games)
        val numBtnSize = if (isLandscape) 42.dp else 46.dp
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Button 1 (BTN_START in Dolphin Wiimote)
            Box(
                modifier = Modifier
                    .draggableControlItem("btn_wii_1", CircleShape, Color(0xFF0288D1))
                    .size(numBtnSize)
                    .shadow(if (is1Down) 1.dp else 4.dp, CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (is1Down) listOf(Color(0xFF81D4FA), Color(0xFF29B6F6))
                            else listOf(Color.White, Color(0xFFE2E8F0))
                        ),
                        CircleShape
                    )
                    .border(1.5.dp, Color(0xFF0288D1), CircleShape)
                    .then(
                        if (!editCtx.isEditing) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        is1Down = true
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onButton1(true)
                                        tryAwaitRelease()
                                        is1Down = false
                                        onButton1(false)
                                    }
                                )
                            }
                        } else Modifier
                    )
                    .testTag("btn_wii_1"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1",
                    color = Color(0xFF0F172A),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Button 2 (BTN_SELECT in Dolphin Wiimote)
            Box(
                modifier = Modifier
                    .draggableControlItem("btn_wii_2", CircleShape, Color(0xFF0288D1))
                    .size(numBtnSize)
                    .shadow(if (is2Down) 1.dp else 4.dp, CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (is2Down) listOf(Color(0xFF81D4FA), Color(0xFF29B6F6))
                            else listOf(Color.White, Color(0xFFE2E8F0))
                        ),
                        CircleShape
                    )
                    .border(1.5.dp, Color(0xFF0288D1), CircleShape)
                    .then(
                        if (!editCtx.isEditing) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        is2Down = true
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        onButton2(true)
                                        tryAwaitRelease()
                                        is2Down = false
                                        onButton2(false)
                                    }
                                )
                            }
                        } else Modifier
                    )
                    .testTag("btn_wii_2"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "2",
                    color = Color(0xFF0F172A),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun WiiIrPointerPad(
    onIrPointerChange: (x: Float, y: Float) -> Unit,
    size: androidx.compose.ui.unit.Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val editCtx = LocalControlEditContext.current
    var stickOffset by remember { mutableStateOf(Offset.Zero) }
    val knobSize = size * 0.54f

    Box(
        modifier = modifier
            .draggableControlItem("wii_ir_stick", CircleShape, Color(0xFF00E5FF))
            .size(size)
            .shadow(3.dp, CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                ),
                CircleShape
            )
            .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), CircleShape)
            .then(
                if (!editCtx.isEditing) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val center = Offset(this.size.width / 2f, this.size.height / 2f)
                            val maxRadius = (this.size.width / 2f) * 0.72f

                            fun updateFromPoint(pt: Offset) {
                                val raw = pt - center
                                val dist = kotlin.math.sqrt(raw.x * raw.x + raw.y * raw.y)
                                val clamped = if (dist > maxRadius && dist > 0f) {
                                    Offset(raw.x / dist * maxRadius, raw.y / dist * maxRadius)
                                } else {
                                    raw
                                }
                                stickOffset = clamped
                                val nx = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                                val ny = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                                onIrPointerChange(nx, ny)
                            }

                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            updateFromPoint(down.position)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                change.consume()
                                updateFromPoint(change.position)
                            }

                            stickOffset = Offset.Zero
                            onIrPointerChange(0f, 0f)
                        }
                    }
                } else Modifier
            )
            .testTag("wii_ir_stick"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset(
                    x = with(LocalDensity.current) { stickOffset.x.toDp() },
                    y = with(LocalDensity.current) { stickOffset.y.toDp() }
                )
                .size(knobSize)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF84FFFF), Color(0xFF00ACC1), Color(0xFF006064))
                    ),
                    CircleShape
                )
                .border(1.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "IR",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun WiiCenterControls(
    showMiniDpad: Boolean,
    onDirectionChange: (Int) -> Unit,
    onButtonMinus: (pressed: Boolean) -> Unit,
    onButtonHome: (pressed: Boolean) -> Unit,
    onButtonPlus: (pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showMiniDpad) {
            MiniCompactDpad(
                onDirectionChange = onDirectionChange,
                modifier = Modifier.padding(end = 18.dp)
            )
        }

        // Authentic Wiimote [ - ]  [ HOME ]  [ + ] Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WiiRoundSystemButton(
                symbol = "−",
                label = "MINUS",
                isHome = false,
                onPressed = onButtonMinus,
                testTag = "btn_wii_minus"
            )
            WiiRoundSystemButton(
                symbol = "⌂",
                label = "HOME",
                isHome = true,
                onPressed = onButtonHome,
                testTag = "btn_wii_home"
            )
            WiiRoundSystemButton(
                symbol = "+",
                label = "PLUS",
                isHome = false,
                onPressed = onButtonPlus,
                testTag = "btn_wii_plus"
            )
        }
    }
}

@Composable
fun WiiRoundSystemButton(
    symbol: String,
    label: String,
    isHome: Boolean,
    onPressed: (pressed: Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var isDown by remember { mutableStateOf(false) }
    val editCtx = LocalControlEditContext.current
    Column(
        modifier = modifier.draggableControlItem(testTag, RoundedCornerShape(10.dp), if (isHome) Color(0xFF38BDF8) else Color(0xFF88C0D0)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .shadow(if (isDown) 1.dp else 3.dp, CircleShape)
                .background(
                    if (isHome) {
                        Brush.radialGradient(
                            if (isDown) listOf(Color(0xFF0277BD), Color(0xFF01579B))
                            else listOf(Color(0xFF29B6F6), Color(0xFF0288D1))
                        )
                    } else {
                        Brush.radialGradient(
                            if (isDown) listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8))
                            else listOf(Color.White, Color(0xFFE2E8F0))
                        )
                    },
                    CircleShape
                )
                .border(
                    1.5.dp,
                    if (isHome) Color(0xFF81D4FA) else Color(0xFF64748B),
                    CircleShape
                )
                .then(
                    if (!editCtx.isEditing) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isDown = true
                                    onPressed(true)
                                    tryAwaitRelease()
                                    isDown = false
                                    onPressed(false)
                                }
                            )
                        }
                    } else Modifier
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                color = if (isHome) Color.White else Color(0xFF1E293B),
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (isHome) Color(0xFF38BDF8) else Color(0xFFD8DEE9),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

