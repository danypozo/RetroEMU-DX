package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GamepadDeviceManagerCard(
    state: EmulatorState,
    onToggleIgnoreDevice: (String) -> Unit,
    onRefreshHardwareGamepads: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var scanRevision by remember { mutableIntStateOf(0) }

    val detectedDevices = remember(scanRevision, state.ignoredGamepadDevices, state.isGamepadConnected, state.connectedGamepadName) {
        KeyMappingManager.scanDetectedInputDevices(context)
    }

    val detectedNamesLower = remember(detectedDevices) {
        detectedDevices.map { it.name.lowercase() }.toSet()
    }
    val disconnectedIgnoredDevices = remember(state.ignoredGamepadDevices, detectedNamesLower) {
        state.ignoredGamepadDevices
            .filter { it.trim().lowercase() !in detectedNamesLower }
            .sortedBy { it.lowercase() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Primary Physical Gamepad Status Card with 1-tap "Ignorar este dispositivo"
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                1.dp,
                if (state.isGamepadConnected) Color(0xFFA3BE8C).copy(alpha = 0.5f) else Color(0xFF3B4252)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.isGamepadConnected) Color(0xFFA3BE8C).copy(alpha = 0.18f)
                                    else Color(0xFF3B4252)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gamepad,
                                contentDescription = null,
                                tint = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isGamepadConnected) "Mando Físico: CONECTADO" else "Mando Físico: No detectado",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFFECEFF4)
                            )
                            Text(
                                text = if (state.isGamepadConnected && !state.connectedGamepadName.isNullOrBlank()) {
                                    "Dispositivo: ${state.connectedGamepadName}"
                                } else if (state.isGamepadConnected) {
                                    "Listo para jugar con botones físicos"
                                } else {
                                    "Conecta un mando Bluetooth o USB (Xbox, PS, Odín, Retroid)"
                                },
                                fontSize = 10.5.sp,
                                color = if (state.isGamepadConnected) Color(0xFF88C0D0) else Color(0xFFD8DEE9),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onRefreshHardwareGamepads()
                            scanRevision++
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_rescan_input_devices")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Volver a detectar dispositivos",
                            tint = Color(0xFF88C0D0),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Direct 1-tap ignore button if the currently detected device is NOT a gamepad (e.g. a watch)
                val activeDeviceName = state.connectedGamepadName
                if (state.isGamepadConnected && !activeDeviceName.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            onToggleIgnoreDevice(activeDeviceName)
                            scanRevision++
                        },
                        border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBF616A)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("btn_ignore_active_gamepad")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "¿No es un mando? Ignorar «$activeDeviceName»",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Detected & Ignored Input Devices Manager Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF3B4252))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DevicesOther,
                            contentDescription = null,
                            tint = Color(0xFF88C0D0),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Dispositivos Detectados e Ignorados",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFECEFF4),
                                fontSize = 12.5.sp
                            )
                            Text(
                                text = "Ignora relojes, auriculares o accesorios Bluetooth para que nunca se detecten como mando.",
                                color = Color(0xFFD8DEE9),
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                if (detectedDevices.isEmpty() && disconnectedIgnoredDevices.isEmpty()) {
                    Text(
                        text = "No hay dispositivos externos ni mandos Bluetooth/USB conectados ahora mismo.",
                        fontSize = 10.5.sp,
                        color = Color(0xFF81A1C1),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    detectedDevices.forEach { dev ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                dev.isUserIgnored -> Color(0xFF2F2329)
                                dev.isRecognizedAsGamepad -> Color(0xFF22302B)
                                else -> Color(0xFF1E222A)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    dev.isUserIgnored -> Color(0xFFBF616A).copy(alpha = 0.55f)
                                    dev.isRecognizedAsGamepad -> Color(0xFFA3BE8C).copy(alpha = 0.55f)
                                    else -> Color(0xFF3B4252)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        dev.isUserIgnored -> Icons.Default.Block
                                        dev.isRecognizedAsGamepad -> Icons.Default.CheckCircle
                                        else -> Icons.Default.DevicesOther
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        dev.isUserIgnored -> Color(0xFFBF616A)
                                        dev.isRecognizedAsGamepad -> Color(0xFFA3BE8C)
                                        else -> Color(0xFF81A1C1)
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dev.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFFECEFF4),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statusText = when {
                                        dev.isUserIgnored -> "Ignorado manualmente (nunca se usará como mando)"
                                        dev.isRecognizedAsGamepad -> "Activo como mando físico (${dev.supportedGamepadButtons} botones)"
                                        else -> "Filtrado automáticamente (no es un mando)"
                                    }
                                    Text(
                                        text = statusText,
                                        fontSize = 9.5.sp,
                                        color = when {
                                            dev.isUserIgnored -> Color(0xFFD08770)
                                            dev.isRecognizedAsGamepad -> Color(0xFFA3BE8C)
                                            else -> Color(0xFF81A1C1)
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        onToggleIgnoreDevice(dev.name)
                                        scanRevision++
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (dev.isUserIgnored) Color(0xFF5E81AC) else Color(0xFFBF616A),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .testTag("btn_toggle_ignore_${dev.id}")
                                ) {
                                    Text(
                                        text = if (dev.isUserIgnored) "Restaurar" else "Ignorar",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (disconnectedIgnoredDevices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "IGNORADOS GUARDADOS (DESCONECTADOS):",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF81A1C1)
                        )
                        disconnectedIgnoredDevices.forEach { ignoredName ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF2A2228),
                                border = BorderStroke(1.dp, Color(0xFFBF616A).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Block,
                                        contentDescription = null,
                                        tint = Color(0xFFBF616A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = ignoredName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFECEFF4),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            onToggleIgnoreDevice(ignoredName)
                                            scanRevision++
                                        },
                                        border = BorderStroke(1.dp, Color(0xFF88C0D0)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF88C0D0)),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Restaurar", fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
