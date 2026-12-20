package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Interactive button customizer visible in Settings for ALL systems.
 * Provides system-specific action names and direct Bluetooth / physical gamepad button capture.
 */
@Composable
fun CustomControlsSettingsSection(
    state: EmulatorState,
    initialSystemTag: String = "GLOBAL",
    onSaveKeyMapping: (joypadBit: Int, keyCode: Int, systemTag: String?) -> Unit,
    onResetKeyMappings: (systemTag: String?) -> Unit,
    onSetMenuButton: (Int) -> Unit = {},
    menuButtonKeyCode: Int = 0
) {
    var selectedSystem by remember { mutableStateOf(initialSystemTag) }
    var capturingBit by remember { mutableStateOf<Int?>(null) }
    var capturingMenu by remember { mutableStateOf(false) }
    var countdownSeconds by remember { mutableIntStateOf(5) }
    var mappingState by remember(selectedSystem) {
        mutableStateOf(KeyMappingManager.getAllMappings(selectedSystem))
    }
    var currentMenuKey by remember { mutableIntStateOf(menuButtonKeyCode) }

    val systemOptions = remember {
        listOf(
            "GLOBAL" to "🌐 Todos los Sistemas",
            "GC" to "🟣 GameCube & Sega Triforce",
            "TRIFORCE" to "🔱 Sega Triforce (Arcade)",
            "WII" to "🕹️ Nintendo Wii",
            "PSX" to "🎮 PlayStation (PSX)",
            "SNES" to "🎮 Super Nintendo (SNES / GBA)",
            "DREAMCAST" to "🌀 Sega Dreamcast",
            "SATURN" to "🪐 Sega Saturn (6 Botones)",
            "GENESIS" to "🌀 Mega Drive & Arcade (CPS / Naomi)",
            "NEOGEO" to "💿 Neo Geo / CD (4 Botones)",
            "N64" to "🪐 Nintendo 64",
            "3DS" to "🕹️ Nintendo 3DS (Dual Screen & Stick)",
            "GBA" to "🟣 Game Boy Advance",
            "NES" to "🔴 Clásicos 2 Botones (NES / GB / PCE)"
        )
    }

    val actions = remember(selectedSystem) {
        KeyMappingManager.getSystemActionNames(selectedSystem)
    }

    // Capture lifecycle with 5-second countdown ticker
    LaunchedEffect(capturingBit, capturingMenu) {
        if (capturingBit != null || capturingMenu) {
            countdownSeconds = 5

            if (capturingBit != null) {
                val bit = capturingBit!!
                KeyMappingManager.startCapture { code ->
                    onSaveKeyMapping(bit, code, selectedSystem)
                    mappingState = KeyMappingManager.getAllMappings(selectedSystem)
                    capturingBit = null
                }
            } else if (capturingMenu) {
                KeyMappingManager.startCapture { code ->
                    onSetMenuButton(code)
                    currentMenuKey = code
                    capturingMenu = false
                }
            }

            while (countdownSeconds > 0 && (capturingBit != null || capturingMenu)) {
                delay(1000L)
                countdownSeconds -= 1
            }

            if (countdownSeconds <= 0 && (capturingBit != null || capturingMenu)) {
                KeyMappingManager.stopCapture()
                capturingBit = null
                capturingMenu = false
            }
        } else {
            KeyMappingManager.stopCapture()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(12.dp)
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF88C0D0).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = null,
                                tint = Color(0xFF88C0D0),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Personalizar Botones y Mandos",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFECEFF4),
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "Mapea botones físicos de mandos Bluetooth / USB por consola o de forma universal",
                                color = Color(0xFFD8DEE9),
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // Connected Status Badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (state.isGamepadConnected) Color(0x33A3BE8C) else Color(0x334C566A),
                        border = BorderStroke(1.dp, if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFF4C566A))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isGamepadConnected) Icons.Default.CheckCircle else Icons.Default.Gamepad,
                                contentDescription = null,
                                tint = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (state.isGamepadConnected) "MANDO CONECTADO" else "MANDO LISTO",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.isGamepadConnected) Color(0xFFA3BE8C) else Color(0xFFD8DEE9)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // Info banner for family groupings
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2E3440),
                    border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(14.dp))
                        Text(
                            text = "⚡ Agrupación de controles activa: Al personalizar controles para un estilo (ej. GameCube), se sincronizan automáticamente los sistemas que comparten esa disposición física (GameCube, Sega Triforce y GameCube HD).",
                            fontSize = 9.5.sp,
                            color = Color(0xFFECEFF4),
                            lineHeight = 13.sp
                        )
                    }
                }

                // Horizontal System Selector Chips
                Text(
                    text = "SELECCIONA EL SISTEMA A PERSONALIZAR:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF81A1C1)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    systemOptions.forEach { (tag, label) ->
                        val isSelected = selectedSystem.equals(tag, ignoreCase = true)
                        val chipBg by animateColorAsState(
                            if (isSelected) Color(0xFF88C0D0) else Color(0xFF3B4252),
                            label = "chipBg"
                        )
                        val chipText = if (isSelected) Color(0xFF1E222A) else Color(0xFFECEFF4)

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = chipBg,
                            modifier = Modifier
                                .clickable {
                                    selectedSystem = tag
                                    mappingState = KeyMappingManager.getAllMappings(tag)
                                }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                                color = chipText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Active Capture Countdown Alert
        AnimatedVisibility(visible = capturingBit != null || capturingMenu) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFB48EAD).copy(alpha = 0.25f)),
                border = BorderStroke(1.5.dp, Color(0xFFB48EAD)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            tint = Color(0xFFB48EAD),
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "¡PULSA UN BOTÓN EN TU MANDO AHORA!",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = Color(0xFFECEFF4)
                            )
                            Text(
                                text = "Pulsa el botón de tu mando Bluetooth, gatillo, D-Pad o teclado para asignarlo.",
                                fontSize = 10.sp,
                                color = Color(0xFFD8DEE9)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFB48EAD)
                    ) {
                        Text(
                            text = "${countdownSeconds}s",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Action Buttons Table / List
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(12.dp)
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
                    val systemTitle = systemOptions.find { it.first.equals(selectedSystem, ignoreCase = true) }?.second ?: selectedSystem
                    Column {
                        Text(
                            text = "Mapeo para: $systemTitle",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF88C0D0),
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Toca cualquier botón para capturar la pulsación de tu mando:",
                            color = Color(0xFFD8DEE9),
                            fontSize = 10.sp
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            onResetKeyMappings(selectedSystem)
                            mappingState = KeyMappingManager.getAllMappings(selectedSystem)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF3B4252)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restablecer", fontSize = 10.5.sp, color = Color(0xFFECEFF4))
                    }
                }

                HorizontalDivider(color = Color(0xFF3B4252), thickness = 0.5.dp)

                // List of Mappable Actions for the active console
                actions.forEach { (actionName, joypadBit) ->
                    val currentKey = mappingState[joypadBit] ?: KeyMappingManager.getMapping(joypadBit, selectedSystem)
                    val keyLabel = KeyMappingManager.getKeyName(currentKey)
                    val isCapturingThis = capturingBit == joypadBit

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCapturingThis) Color(0xFF4C566A) else Color(0xFF2E3440))
                            .border(
                                width = 1.dp,
                                color = if (isCapturingThis) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                capturingBit = joypadBit
                                capturingMenu = false
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = actionName,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFECEFF4),
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isCapturingThis) Color(0xFF88C0D0) else if (currentKey != 0) Color(0xFF434C5E) else Color(0xFF3B4252)
                            ) {
                                Text(
                                    text = if (isCapturingThis) "PULSA BOTÓN..." else keyLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCapturingThis) Color(0xFF1E222A) else if (currentKey != 0) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (currentKey != 0) {
                                IconButton(
                                    onClick = {
                                        onSaveKeyMapping(joypadBit, 0, selectedSystem)
                                        mappingState = KeyMappingManager.getAllMappings(selectedSystem)
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Borrar",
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
    }
}

/**
 * Dedicated section for Nintendo GameCube & Nintendo Wii controls:
 * 1. On-screen touch layout & C-Stick customization
 * 2. Bluetooth gamepad button mapping
 * 3. Original Wii Remote (Real Wiimote + Nunchuk) Bluetooth pairing & Infrared Sensor Bar Position (Top / Bottom)
 */
@Composable
fun GameCubeWiiControlsSettingsSection(
    state: EmulatorState,
    onSetWiiSensorBarPosition: (String) -> Unit,
    onSetWiiControllerMode: (String) -> Unit,
    onSetGcShowCStickOverlay: (Boolean) -> Unit,
    onNavigateToMappingForSystem: (String) -> Unit
) {
    val sensorBarPos = state.appSettings.wiiSensorBarPosition.lowercase()
    val isSensorBarTop = sensorBarPos == "top" || sensorBarPos == "arriba"
    val wiiMode = state.appSettings.wiiControllerMode.lowercase()
    val isRealWiimote = wiiMode == "real_wiimote" || wiiMode == "real"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Card: GameCube & Wii Dual Section
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF4A148C).copy(alpha = 0.35f), // GameCube Indigo
                                Color(0xFF0277BD).copy(alpha = 0.35f)  // Wii Sky Blue
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideogameAsset,
                            contentDescription = null,
                            tint = Color(0xFF88C0D0),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Controles GameCube y Wii",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = Color(0xFFECEFF4)
                        )
                        Text(
                            text = "Configuración integral de botones de la consola (táctiles), mandos Bluetooth y Mando Original de Wii con Nunchuk y barra infrarrojos.",
                            fontSize = 10.5.sp,
                            color = Color(0xFFD8DEE9)
                        )
                    }
                }
            }
        }

        // =========================================================
        // SECCIÓN 1: CONTROLES DE LA CONSOLA (PANTALLA TÁCTIL)
        // =========================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "1. Controles Táctiles en Pantalla (Consola)",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF88C0D0),
                        fontSize = 13.sp
                    )
                }

                Text(
                    text = "El emulador implementa la botonera auténtica de cada consola:",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9)
                )

                // GameCube Layout Features
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2E3440),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🟣 Nintendo GameCube (Disposición Oficial Indigo):", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFFB48EAD))
                        Text("• Botón A grande central (Verde)\n• Botón B satélite (Rojo)\n• Botones X e Y ergonómicos curvados\n• Gatillos analógicos L y R con click digital\n• Botón Z púrpura auxiliar\n• Stick analógico principal gris + C-Stick amarillo", fontSize = 10.sp, color = Color(0xFFECEFF4))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetGcShowCStickOverlay(!state.appSettings.gcShowCStickOverlay) }
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mostrar C-Stick Amarillo Táctil", fontWeight = FontWeight.Bold, color = Color(0xFFECEFF4), fontSize = 11.5.sp)
                                Text("Habilita el stick analógico derecho para cámaras en GameCube", color = Color(0xFFD8DEE9), fontSize = 9.5.sp)
                            }
                            Switch(
                                checked = state.appSettings.gcShowCStickOverlay,
                                onCheckedChange = { onSetGcShowCStickOverlay(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFFEBCB8B),
                                    checkedTrackColor = Color(0xFFD08770),
                                    uncheckedThumbColor = Color(0xFFD8DEE9),
                                    uncheckedTrackColor = Color(0xFF434C5E)
                                )
                            )
                        }
                    }
                }

                // Wii Layout Features
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2E3440),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("🕹️ Nintendo Wii (Wiimote + Nunchuk):", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF88C0D0))
                        Text("• Wiimote con botón frontal A y gatillo trasero B\n• Botones 1 y 2 para juegos clásicos / modo horizontal\n• Botones (+), (-), y botón HOME oficial\n• Botón táctil 'Shake' para sacudidas gestuales\n• Mini-pad táctil de puntero infrarrojo (IR Pointer)\n• Palanca y gatillos C y Z de Nunchuk", fontSize = 10.sp, color = Color(0xFFECEFF4))
                    }
                }
            }
        }

        // =========================================================
        // SECCIÓN 2: MANDOS BLUETOOTH Y USB
        // =========================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = null,
                        tint = Color(0xFF81A1C1),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "2. Mandos Bluetooth y USB (GameCube & Wii)",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF88C0D0),
                        fontSize = 13.sp
                    )
                }

                Text(
                    text = "Asigna los botones físicos de cualquier mando Bluetooth o USB (Xbox, PlayStation, Switch Pro, mandos retro o Android) a las acciones exactas de GameCube y Wii:",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onNavigateToMappingForSystem("GC") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF4A148C).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("🟣 Mapear GameCube", color = Color(0xFFECEFF4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = { onNavigateToMappingForSystem("WII") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0xFF0277BD).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("🕹️ Mapear Wii", color = Color(0xFFECEFF4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF2E3440)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(14.dp))
                        Text(
                            text = "En GameCube, el stick izquierdo mueve el personaje y el derecho controla el C-Stick. En Wii, el stick derecho mueve el cursor infrarrojo IR.",
                            fontSize = 9.5.sp,
                            color = Color(0xFFD8DEE9)
                        )
                    }
                }
            }
        }

        // =========================================================
        // SECCIÓN 3: MANDO ORIGINAL DE WII (WIIMOTE REAL) + NUNCHUK
        // =========================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            border = BorderStroke(1.dp, if (isRealWiimote) Color(0xFF88C0D0) else Color(0xFF3B4252)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            tint = Color(0xFFA3BE8C),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "3. Mando Original de Wii & Barra Infrarrojos",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA3BE8C),
                            fontSize = 13.sp
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isRealWiimote) Color(0xFFA3BE8C).copy(alpha = 0.2f) else Color(0xFF3B4252)
                    ) {
                        Text(
                            text = if (isRealWiimote) "WIIMOTE REAL ACTIVO" else "MODO EMULADO",
                            color = if (isRealWiimote) Color(0xFFA3BE8C) else Color(0xFFD8DEE9),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "Conecta un mando oficial de Nintendo Wii (Wiimote) por Bluetooth con Nunchuk y configura la posición de la barra de sensores:",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9)
                )

                // Modo de Mando Wii Selector
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2E3440),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "MODALIDAD DE MANDO WII EN DOLPHIN:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF81A1C1)
                        )

                        // Option 1: Emulated Gamepad
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSetWiiControllerMode("emulated") }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !isRealWiimote,
                                onClick = { onSetWiiControllerMode("emulated") },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF88C0D0))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("Mando Emulado (Gamepad Bluetooth / Pantalla Táctil)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFFECEFF4))
                                Text("Convierte las señales de tu mando estándar o táctil en controles de Wii", fontSize = 9.5.sp, color = Color(0xFFD8DEE9))
                            }
                        }

                        // Option 2: Real Wiimote
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSetWiiControllerMode("real_wiimote") }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isRealWiimote,
                                onClick = { onSetWiiControllerMode("real_wiimote") },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFA3BE8C))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("Mando Original de Wii (Real Wiimote + Nunchuk)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFFA3BE8C))
                                Text("Transmite giroscopios, acelerómetros y cámara infrarroja nativa de Nintendo", fontSize = 9.5.sp, color = Color(0xFFD8DEE9))
                            }
                        }
                    }
                }

                // Posición de la Barra de Infrarrojos (Sensor Bar)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF2E3440),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = Color(0xFFEBCB8B), modifier = Modifier.size(16.dp))
                            Text(
                                text = "POSICIÓN DE LA BARRA INFRARROJOS (SENSOR BAR):",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEBCB8B)
                            )
                        }

                        Text(
                            text = "Calibra la altura del puntero para que apunte con máxima precisión en tu pantalla:",
                            fontSize = 10.sp,
                            color = Color(0xFFD8DEE9)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Bottom Option
                            val isBottomSelected = !isSensorBarTop
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isBottomSelected) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetWiiSensorBarPosition("bottom") }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "⬇️ Abajo de la TV",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isBottomSelected) Color(0xFF1E222A) else Color(0xFFECEFF4)
                                    )
                                    Text(
                                        text = "Sobre el mueble o repisa",
                                        fontSize = 9.sp,
                                        color = if (isBottomSelected) Color(0xFF2E3440) else Color(0xFFD8DEE9)
                                    )
                                }
                            }

                            // Top Option
                            val isTopSelected = isSensorBarTop
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isTopSelected) Color(0xFF88C0D0) else Color(0xFF3B4252),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetWiiSensorBarPosition("top") }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "⬆️ Arriba de la TV",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isTopSelected) Color(0xFF1E222A) else Color(0xFFECEFF4)
                                    )
                                    Text(
                                        text = "Encima del marco superior",
                                        fontSize = 9.sp,
                                        color = if (isTopSelected) Color(0xFF2E3440) else Color(0xFFD8DEE9)
                                    )
                                }
                            }
                        }
                    }
                }

                // Instrucciones de Sincronización Bluetooth
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF222630),
                    border = BorderStroke(1.dp, Color(0xFF3B4252))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "📖 CÓMO CONECTAR EL MANDO ORIGINAL DE WII POR BLUETOOTH:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = Color(0xFFA3BE8C)
                        )
                        Text("1. Activa el Bluetooth de tu dispositivo Android o conecta tu barra USB (ej. Mayflash DolphinBar en Modo 4).", fontSize = 10.sp, color = Color(0xFFECEFF4))
                        Text("2. En el mando original de Wii, pulsa a la vez los botones 1 y 2 (o el botón rojo SYNC de las pilas).", fontSize = 10.sp, color = Color(0xFFECEFF4))
                        Text("3. Los 4 LEDs azules del Wiimote comenzarán a parpadear.", fontSize = 10.sp, color = Color(0xFFECEFF4))
                        Text("4. En los ajustes Bluetooth de Android, selecciona 'Nintendo RVL-CNT-01' para vincularlo.", fontSize = 10.sp, color = Color(0xFFECEFF4))
                        Text("5. Conecta el Nunchuk al puerto inferior del Wiimote para jugar a títulos como Super Mario Galaxy, Zelda Twilight Princess o Resident Evil 4 con control por movimiento 1:1.", fontSize = 10.sp, color = Color(0xFFECEFF4))
                    }
                }
            }
        }
    }
}
