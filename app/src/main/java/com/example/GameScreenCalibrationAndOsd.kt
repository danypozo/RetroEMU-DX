package com.example

import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

// -------------------------------------------------------------
// SCREEN / OVERLAY CALIBRATION DIALOG
// -------------------------------------------------------------
@Composable
fun ScreenCalibrationDialog(
    state: EmulatorState,
    onSetScreenScale: (Float) -> Unit,
    onSetScreenScaleX: (Float) -> Unit = {},
    onSetScreenScaleY: (Float) -> Unit = {},
    onSetBezelScaleX: (Float) -> Unit = {},
    onSetBezelScaleY: (Float) -> Unit = {},
    onSetAspectRatioMode: (AspectRatioMode) -> Unit = {},
    onSetScreenOffsetX: (Float) -> Unit,
    onSetScreenOffsetY: (Float) -> Unit,
    onResetScreenGeometry: () -> Unit,
    onDismiss: () -> Unit
) {
    var sliderValue by remember(state.screenScale) { mutableStateOf(state.screenScale) }
    var scaleXValue by remember(state.screenScaleX) { mutableStateOf(state.screenScaleX) }
    var scaleYValue by remember(state.screenScaleY) { mutableStateOf(state.screenScaleY) }
    var bezelXValue by remember(state.bezelScaleX) { mutableStateOf(state.bezelScaleX) }

    val config = LocalConfiguration.current
    val isLandscapeDialog = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp
    val maxCalibHeight = (config.screenHeightDp * 0.88f).dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xF2242933),
                border = BorderStroke(1.5.dp, Color(0xFF88C0D0)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth(if (isLandscapeDialog) 0.84f else 0.94f)
                    .widthIn(max = if (isLandscapeDialog) 600.dp else 480.dp)
                    .heightIn(max = maxCalibHeight)
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AspectRatio, contentDescription = null, tint = Color(0xFF88C0D0))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ajustar Pantalla y Bezel (16:9 / 4:3)", fontWeight = FontWeight.Black, color = Color(0xFFECEFF4), fontSize = 14.sp)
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // 1. Formato de Imagen y Encaje Rápido en Bezel (16:9 vs 4:3)
                    Text(
                        text = "Formato de imagen y encaje rápido dentro del Bezel:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF88C0D0)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val is169Clean = state.aspectRatioMode == AspectRatioMode.WIDESCREEN_16_9 && Math.abs(state.bezelScaleX - 1.0f) < 0.03f
                        val is43Fit = state.aspectRatioMode == AspectRatioMode.CRT_4_3
                        val is169WideBezel = state.aspectRatioMode == AspectRatioMode.WIDESCREEN_16_9 && state.bezelScaleX >= 1.15f
                        val isFull = state.aspectRatioMode == AspectRatioMode.FULL_SCREEN

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (is169Clean) Color(0xFF88C0D0) else Color(0xFF3B4252),
                            border = BorderStroke(1.dp, if (is169Clean) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSetAspectRatioMode(AspectRatioMode.WIDESCREEN_16_9)
                                    onSetScreenScale(1.0f)
                                    onSetScreenScaleX(1.0f)
                                    onSetScreenScaleY(1.0f)
                                    onSetBezelScaleX(1.0f)
                                    onSetBezelScaleY(1.0f)
                                }
                        ) {
                            Text(
                                text = "16:9 Sin Cortar",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (is169Clean) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (is43Fit) Color(0xFFA3BE8C) else Color(0xFF3B4252),
                            border = BorderStroke(1.dp, if (is43Fit) Color(0xFFA3BE8C) else Color(0xFF4C566A)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSetAspectRatioMode(AspectRatioMode.CRT_4_3)
                                    onSetScreenScale(1.0f)
                                    onSetScreenScaleX(1.0f)
                                    onSetScreenScaleY(1.0f)
                                    onSetBezelScaleX(1.0f)
                                    onSetBezelScaleY(1.0f)
                                }
                        ) {
                            Text(
                                text = "4:3 Perfecto",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (is43Fit) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (is169WideBezel) Color(0xFFEBCB8B) else Color(0xFF3B4252),
                            border = BorderStroke(1.dp, if (is169WideBezel) Color(0xFFEBCB8B) else Color(0xFF4C566A)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onSetAspectRatioMode(AspectRatioMode.WIDESCREEN_16_9)
                                    onSetBezelScaleX(1.22f)
                                    onSetBezelScaleY(1.0f)
                                    onSetScreenScale(1.0f)
                                    onSetScreenScaleX(1.0f)
                                    onSetScreenScaleY(1.0f)
                                }
                        ) {
                            Text(
                                text = "16:9 + Bezel Ancho",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (is169WideBezel) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isFull) Color(0xFFB48EAD) else Color(0xFF3B4252),
                            border = BorderStroke(1.dp, if (isFull) Color(0xFFB48EAD) else Color(0xFF4C566A)),
                            modifier = Modifier
                                .weight(0.85f)
                                .clickable {
                                    onSetAspectRatioMode(AspectRatioMode.FULL_SCREEN)
                                    onSetScreenScale(1.0f)
                                    onSetScreenScaleX(1.0f)
                                    onSetScreenScaleY(1.0f)
                                }
                        ) {
                            Text(
                                text = "Estirar",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFull) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                    // 2. Escala General de Imagen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Escala General de Imagen:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD8DEE9))
                        Text(
                            text = "${(sliderValue * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF88C0D0)
                        )
                    }

                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            sliderValue = it
                            onSetScreenScale(it)
                        },
                        valueRange = 0.40f..1.40f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF88C0D0),
                            activeTrackColor = Color(0xFF88C0D0),
                            inactiveTrackColor = Color(0xFF4C566A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Quick presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1.25f, 1.10f, 1.0f, 0.90f, 0.80f, 0.75f).forEach { preset ->
                            val isSelected = Math.abs(state.screenScale - preset) < 0.005f
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFF88C0D0) else Color(0xFF4C566A)),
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

                    // 3. Ancho (X) y Alto (Y) Independientes de la Imagen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Ancho Imagen (X):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA3BE8C))
                                Text("${(scaleXValue * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA3BE8C))
                            }
                            Slider(
                                value = scaleXValue,
                                onValueChange = {
                                    scaleXValue = it
                                    onSetScreenScaleX(it)
                                },
                                valueRange = 0.50f..1.40f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFFA3BE8C),
                                    activeTrackColor = Color(0xFFA3BE8C),
                                    inactiveTrackColor = Color(0xFF4C566A)
                                )
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Alto Imagen (Y):", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA3BE8C))
                                Text("${(scaleYValue * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFA3BE8C))
                            }
                            Slider(
                                value = scaleYValue,
                                onValueChange = {
                                    scaleYValue = it
                                    onSetScreenScaleY(it)
                                },
                                valueRange = 0.50f..1.40f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFFA3BE8C),
                                    activeTrackColor = Color(0xFFA3BE8C),
                                    inactiveTrackColor = Color(0xFF4C566A)
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                    // 4. Ajuste del Marco / Bezel (Abrir Ancho X y Alto Y para no cortar 16:9)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Apertura / Ancho del Bezel (X):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEBCB8B))
                        Text(
                            text = "${(bezelXValue * 100).toInt()}% (Más % = Marco más abierto)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEBCB8B)
                        )
                    }
                    Slider(
                        value = bezelXValue,
                        onValueChange = {
                            bezelXValue = it
                            onSetBezelScaleX(it)
                        },
                        valueRange = 0.70f..1.40f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFEBCB8B),
                            activeTrackColor = Color(0xFFEBCB8B),
                            inactiveTrackColor = Color(0xFF4C566A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            1.0f to "100% Original",
                            1.12f to "112% Semi-Ancho",
                            1.22f to "122% Ancho PSP",
                            1.34f to "134% Máx 16:9"
                        ).forEach { (preset, label) ->
                            val isSelected = Math.abs(state.bezelScaleX - preset) < 0.015f
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) Color(0xFFEBCB8B) else Color(0xFF3B4252),
                                border = BorderStroke(1.dp, if (isSelected) Color(0xFFEBCB8B) else Color(0xFF4C566A)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetBezelScaleX(preset) }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFF2E3440) else Color(0xFFECEFF4),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFF4C566A), thickness = 0.5.dp)

                    // Position Offset Controls (Nudge X / Y + Vertical Height Slider)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Altura / Posición Vertical (Y):", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.sp)
                            Text(
                                text = "Y: ${state.screenOffsetY.toInt()}dp (Negativo = Más Arriba)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEBCB8B)
                            )
                        }

                        Slider(
                            value = state.screenOffsetY.coerceIn(-350f, 350f),
                            onValueChange = { onSetScreenOffsetY(it) },
                            valueRange = -350f..350f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFEBCB8B),
                                activeTrackColor = Color(0xFFEBCB8B),
                                inactiveTrackColor = Color(0xFF4C566A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onSetScreenOffsetY(-180f) },
                                modifier = Modifier.weight(1f).height(28.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("⬆️ Subir Máx", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEBCB8B))
                            }
                            FilledTonalButton(
                                onClick = { onSetScreenOffsetY(state.screenOffsetY - 25f) },
                                modifier = Modifier.weight(1f).height(28.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("▲ Subir +25", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
                            }
                            FilledTonalButton(
                                onClick = {
                                    onSetScreenOffsetX(0f)
                                    onSetScreenOffsetY(0f)
                                },
                                modifier = Modifier.weight(1f).height(28.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("🎯 Centrar (0)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF88C0D0))
                            }
                            FilledTonalButton(
                                onClick = { onSetScreenOffsetY(state.screenOffsetY + 25f) },
                                modifier = Modifier.weight(1f).height(28.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("▼ Bajar +25", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Ajuste Fino X / Y:", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.sp)
                            Text("X: ${state.screenOffsetX.toInt()}dp • Y: ${state.screenOffsetY.toInt()}dp", fontSize = 10.sp, color = Color(0xFF88C0D0))
                        }

                        // Mini D-Pad for position
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onSetScreenOffsetY(state.screenOffsetY - 4f) },
                                modifier = Modifier.size(32.dp, 24.dp),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                            ) {
                                Text("▲", fontSize = 9.sp, color = Color.White)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                FilledTonalButton(
                                    onClick = { onSetScreenOffsetX(state.screenOffsetX - 4f) },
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
                                    onClick = { onSetScreenOffsetX(state.screenOffsetX + 4f) },
                                    modifier = Modifier.size(32.dp, 24.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                                ) {
                                    Text("▶", fontSize = 9.sp, color = Color.White)
                                }
                            }
                            FilledTonalButton(
                                onClick = { onSetScreenOffsetY(state.screenOffsetY + 4f) },
                                modifier = Modifier.size(32.dp, 24.dp),
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF434C5E))
                            ) {
                                Text("▼", fontSize = 9.sp, color = Color.White)
                            }
                        }
                    }

                    // Bottom Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetScreenGeometry,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                            border = BorderStroke(1.dp, Color(0xFFBF616A))
                        ) {
                            Text("Restablecer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1.2f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF88C0D0))
                        ) {
                            Text("Guardar y Listo", color = Color(0xFF2E3440), fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TELEMETRÍA OSD (ON-SCREEN DISPLAY) Y ESCALADO UNIVERSAL
// -------------------------------------------------------------

fun getNativeBaseHeight(systemId: String): Int {
    val sys = systemId.uppercase()
    return when {
        sys.contains("LYNX") -> 102
        sys.contains("GB") || sys.contains("GBC") || sys.contains("SGB") || sys.contains("WSWAN") || sys.contains("WONDERSWAN") -> 144
        sys.contains("NGP") || sys.contains("NEOGEOPOCKET") -> 152
        sys.contains("GBA") -> 160
        sys.contains("NDS") || sys.contains("DS") -> 192
        sys.contains("3DS") -> 240
        sys.contains("PSP") -> 272
        sys.contains("N64") || sys.contains("NINTENDO64") || sys.contains("NINTENDO_64") ||
        sys.contains("DC") || sys.contains("DREAMCAST") || sys.contains("NAOMI") ||
        sys.contains("ATOMISWAVE") || sys.contains("GC") || sys.contains("GAMECUBE") ||
        sys.contains("TRIFORCE") || sys.contains("WII") -> 480
        else -> 240 // NES, SNES, MD, SMS, PCE, PSX, SATURN, NEOGEO, ARCADE...
    }
}

fun supports3dInternalScaling(systemId: String): Boolean {
    if (systemId.isBlank()) return false
    val norm = SystemPathResolver.normalizeSystemId(systemId).lowercase()
    return norm in setOf(
        "psx", "n64", "saturn", "dreamcast",
        "naomi", "naomi2", "atomiswave",
        "psp", "nds", "n3ds",
        "gc", "gchd", "triforce", "wii"
    )
}

@Composable
fun TelemetryOsdOverlay(
    showOsd: Boolean,
    nativeLibretro: NativeLibretro?,
    systemTag: String,
    configuredScale: Int = 1,
    modifier: Modifier = Modifier
) {
    if (!showOsd || nativeLibretro == null) return

    val context = LocalContext.current
    var fps by remember { mutableFloatStateOf(0f) }
    var frameTimeMs by remember { mutableFloatStateOf(0f) }
    var fbWidth by remember { mutableIntStateOf(0) }
    var fbHeight by remember { mutableIntStateOf(0) }
    var coreLoadPct by remember { mutableFloatStateOf(0f) }
    var isHwRender by remember { mutableStateOf(false) }
    var ramUsedMb by remember { mutableLongStateOf(0L) }
    var batteryPct by remember { mutableIntStateOf(0) }
    var batteryTemp by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(showOsd) {
        while (isActive) {
            try {
                val metrics = nativeLibretro.nativeGetOsdMetrics()
                if (metrics != null && metrics.size >= 6) {
                    fps = metrics[0]
                    frameTimeMs = metrics[1]
                    fbWidth = metrics[2].toInt()
                    fbHeight = metrics[3].toInt()
                    coreLoadPct = metrics[4]
                    isHwRender = metrics[5] > 0.5f
                }

                // RAM calculations (Native Heap + Java Runtime)
                val nativeHeap = android.os.Debug.getNativeHeapAllocatedSize()
                val runtime = Runtime.getRuntime()
                val javaHeap = runtime.totalMemory() - runtime.freeMemory()
                ramUsedMb = (nativeHeap + javaHeap) / (1024L * 1024L)

                // Battery metrics (Sticky intent ACTION_BATTERY_CHANGED)
                val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (batteryIntent != null) {
                    val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    batteryPct = if (level >= 0 && scale > 0) ((level * 100) / scale) else 0
                    val tempRaw = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                    batteryTemp = tempRaw / 10.0f
                }
            } catch (_: Exception) {}

            delay(500L)
        }
    }

    val isScaleSupported = supports3dInternalScaling(systemTag)
    val baseHeight = getNativeBaseHeight(systemTag)
    val calculatedScale = if (fbHeight <= 0) {
        1
    } else if (fbHeight.toFloat() <= baseHeight.toFloat() * 1.25f) {
        1
    } else {
        maxOf(1, Math.round(fbHeight.toFloat() / baseHeight.toFloat()))
    }

    // Regla híbrida infalible para la etiqueta (${scaleFactor}x) del OSD:
    // Si el sistema no soporta escalado interno 3D (sistemas 2D puros) o el usuario tiene configurado 1x (Nativo),
    // se muestra siempre 1x en color normal (evitando que modos entrelazados como menús de 480i en PSX/Saturn marquen 2x erróneamente).
    // Si el usuario configuró 2x, 3x o 4x y el sistema es 3D, se refleja el factor respecto a la base o el multiplicador configurado en cian brillante.
    val effectiveScaleFactor = when {
        !isScaleSupported -> 1
        configuredScale <= 1 -> 1
        else -> maxOf(configuredScale, calculatedScale)
    }

    val fpsColor = when {
        fps >= 55f || (fps >= 48f && fps <= 52f) -> Color(0xFF4CAF50) // Green
        fps >= 35f -> Color(0xFFFFC107) // Yellow
        else -> Color(0xFFF44336) // Red
    }

    Surface(
        modifier = modifier.zIndex(100f),
        color = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, Color(0x33FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Line 1: FPS | FrameTime
            Text(
                text = "${String.format(java.util.Locale.US, "%.1f", fps)} FPS | ${String.format(java.util.Locale.US, "%.1f", frameTimeMs)} ms",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = fpsColor
            )

            // Line 2: RES & Scale & Pipeline
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "RES: ${fbWidth}x${fbHeight} ",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = Color.White
                )
                Text(
                    text = "(${effectiveScaleFactor}x) ",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (effectiveScaleFactor >= 2 && isScaleSupported && configuredScale >= 2) Color(0xFF00E5FF) else Color(0xFFA3BE8C)
                )
                Text(
                    text = "[${if (isHwRender) "GLES3" else "SW2D"}]",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = Color(0xFFD8DEE9)
                )
            }

            // Line 3: Core Load
            Text(
                text = "Core Load: ${String.format(java.util.Locale.US, "%.1f", coreLoadPct)}%",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                color = when {
                    coreLoadPct > 90f -> Color(0xFFF44336)
                    coreLoadPct > 70f -> Color(0xFFFFC107)
                    else -> Color(0xFFECEFF4)
                }
            )

            // Line 4: RAM
            Text(
                text = "RAM: ${ramUsedMb} MB",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                color = Color(0xFFECEFF4)
            )

            // Line 5: Battery
            Text(
                text = "BAT: ${batteryPct}% | ${String.format(java.util.Locale.US, "%.1f", batteryTemp)}°C",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                color = if (batteryPct <= 15) Color(0xFFF44336) else Color(0xFFECEFF4)
            )
        }
    }
}
