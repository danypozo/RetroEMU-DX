package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ventana flotante ocultable visible en cualquier pantalla de RetroEMU mientras hay una conversión
 * o compresión de ROMs en marcha. Incluye barra de progreso en tiempo real, botón para ocultar
 * (minimizar a una pastilla compacta) y botón de cancelar con confirmación obligatoria.
 */
@Composable
fun FloatingRomConversionOverlay(
    onConversionCompleted: () -> Unit = {}
) {
    val state by RomConversionStateHolder.state.collectAsState()
    var lastHandledToken by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.completionToken, state.status) {
        if (state.status == ConversionStatus.COMPLETED &&
            state.completionToken > 0L &&
            state.completionToken != lastHandledToken
        ) {
            lastHandledToken = state.completionToken
            onConversionCompleted()
        }
    }

    if (state.hasVisibleOverlay) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            AnimatedVisibility(
                visible = state.isOverlayHidden && state.isActive,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                val pct = (state.overallProgress * 100f).toInt().coerceIn(0, 100)
                Surface(
                    color = Color(0xEE2E3440),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.7f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { RomConversionStateHolder.setOverlayHidden(false) }
                        .testTag("rom_converter_mini_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { state.overallProgress.coerceIn(0.05f, 1f) },
                            modifier = Modifier.size(16.dp),
                            color = Color(0xFF88C0D0),
                            trackColor = Color(0xFF4C566A),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = "${state.formatBadge} · $pct%",
                            color = Color(0xFFECEFF4),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ver",
                            color = Color(0xFF88C0D0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !state.isOverlayHidden || !state.isActive,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                val pct = (state.overallProgress * 100f).toInt().coerceIn(0, 100)
                val accentColor = when (state.status) {
                    ConversionStatus.COMPLETED -> Color(0xFFA3BE8C)
                    ConversionStatus.FAILED -> Color(0xFFBF616A)
                    ConversionStatus.CANCELLED -> Color(0xFFEBCB8B)
                    else -> Color(0xFF88C0D0)
                }

                Surface(
                    color = Color(0xF2242933),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(0.92f)
                        .testTag("rom_converter_floating_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = accentColor.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = state.formatBadge.ifBlank { "ROM" },
                                        color = accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = when (state.status) {
                                        ConversionStatus.RUNNING -> "${state.jobTitle} (${state.currentFileIndex}/${state.totalFiles})"
                                        ConversionStatus.CANCELLING -> "Cancelando..."
                                        ConversionStatus.COMPLETED -> "Conversión completada"
                                        ConversionStatus.CANCELLED -> "Conversión cancelada"
                                        ConversionStatus.FAILED -> "Error al convertir"
                                        else -> state.jobTitle
                                    },
                                    color = Color(0xFFECEFF4),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (state.isActive) {
                                IconButton(
                                    onClick = { RomConversionStateHolder.setOverlayHidden(true) },
                                    modifier = Modifier.testTag("rom_converter_hide_button")
                                ) {
                                    Icon(
                                        Icons.Default.VisibilityOff,
                                        contentDescription = "Ocultar ventana de progreso",
                                        tint = Color(0xFFD8DEE9),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = { RomConversionStateHolder.dismissOverlay() },
                                    modifier = Modifier.testTag("rom_converter_dismiss_button")
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Cerrar resumen de conversión",
                                        tint = Color(0xFFD8DEE9),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (state.isActive) {
                            Text(
                                text = state.currentFileName,
                                color = Color(0xFFD8DEE9),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            LinearProgressIndicator(
                                progress = { state.overallProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = accentColor,
                                trackColor = Color(0xFF3B4252)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val savedTxt = if (state.bytesSavedSoFar > 0L) {
                                    " · Ahorro: ${formatRomBytes(state.bytesSavedSoFar)}"
                                } else ""
                                Text(
                                    text = "$pct%$savedTxt",
                                    color = Color(0xFFA3BE8C),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                OutlinedButton(
                                    onClick = { RomConversionStateHolder.requestCancelConfirmation() },
                                    enabled = state.status == ConversionStatus.RUNNING,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                                    border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("rom_converter_cancel_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancelar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when (state.status) {
                                        ConversionStatus.COMPLETED -> Icons.Default.CheckCircle
                                        ConversionStatus.FAILED -> Icons.Default.ErrorOutline
                                        else -> Icons.Default.WarningAmber
                                    },
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (state.status == ConversionStatus.FAILED && state.errorMessage.isNotBlank()) {
                                        state.errorMessage
                                    } else {
                                        state.summaryMessage
                                    },
                                    color = Color(0xFFD8DEE9),
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showCancelConfirmDialog) {
        RomConversionCancelConfirmDialog(
            fileName = state.currentFileName,
            onDismiss = { RomConversionStateHolder.dismissCancelConfirmation() },
            onConfirmCancel = { RomConversionStateHolder.confirmCancel() }
        )
    }
}

@Composable
fun RomConversionCancelConfirmDialog(
    fileName: String,
    onDismiss: () -> Unit,
    onConfirmCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2E3440),
        shape = RoundedCornerShape(14.dp),
        icon = {
            Icon(
                Icons.Default.WarningAmber,
                contentDescription = null,
                tint = Color(0xFFEBCB8B),
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "¿Cancelar conversión en curso?",
                color = Color(0xFFECEFF4),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Text(
                text = "Se detendrá el proceso actual (${fileName.ifBlank { "archivo en curso" }}) y se eliminarán los archivos temporales incompletos. Tus archivos originales permanecerán intactos.",
                color = Color(0xFFD8DEE9),
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmCancel,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBF616A)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rom_converter_confirm_cancel_button")
            ) {
                Text("Sí, cancelar", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, Color(0xFF4C566A)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rom_converter_keep_running_button")
            ) {
                Text("Seguir convirtiendo", color = Color(0xFFECEFF4), fontWeight = FontWeight.Medium)
            }
        }
    )
}
